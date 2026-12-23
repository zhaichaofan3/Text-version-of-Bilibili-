package com.example.bilitext

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.os.SystemClock
import android.app.PendingIntent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import android.net.Uri
import kotlinx.coroutines.runBlocking
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.PlayerMessage
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.DefaultMediaNotificationProvider

/** Keeps the selected Bilibili audio alive after the activity is backgrounded. */
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class AudioPlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val timerHandler = Handler(Looper.getMainLooper())
    private var timerTask: Runnable? = null
    private var activeTracks: List<AudioTrack> = emptyList()
    private var rangeLoop: AudioRangeLoop? = null
    private var rangeMessage: PlayerMessage? = null
    private var startingPlayback = false
    private var handoffArmed = false
    private val rangeCheck = object : Runnable {
        override fun run() {
            enforceRange()
            if (rangeLoop != null && player?.isPlaying == true) timerHandler.postDelayed(this, 100L)
        }
    }
    private val progressTask = object : Runnable {
        override fun run() { UsageStatsStore.get(this@AudioPlaybackService).tick(); persistQueue(); timerHandler.postDelayed(this, 5_000L) }
    }

    override fun onCreate() {
        super.onCreate()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PLAYBACK_CHANNEL_ID)
                .setChannelName(com.example.bilitext.R.string.playback_channel_name)
                .build()
        notificationProvider.setSmallIcon(android.R.drawable.ic_media_play)
        setMediaNotificationProvider(notificationProvider)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(PLAYBACK_CHANNEL_ID, trIn(this, "哔哩文字播放"), NotificationManager.IMPORTANCE_LOW).apply {
                    setShowBadge(false)
                }
            )
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(
                buildMap {
                    put("Referer", "https://www.bilibili.com/")
                    put("Origin", "https://www.bilibili.com/")
                    // Bilibili's media CDN rejects browser Chrome identifiers for direct media URLs.
                    put("User-Agent", "Mozilla/5.0 BiliText/0.1")
                }
            )
        val resolvingFactory = ResolvingDataSource.Factory(DefaultDataSource.Factory(this, dataSourceFactory)) { spec ->
            val (bvid, page) = AudioAddress.parse(spec.uri.toString()) ?: throw java.io.IOException("无效的音频条目")
            val cached = DownloadStore.get(this).audioFile(bvid, page)
            val uri = if (cached != null) Uri.fromFile(cached) else {
                val cookie = getSharedPreferences("bili_text", MODE_PRIVATE).getString("cookie", "").orEmpty()
                val url = AudioUrlCache.get(bvid, page)
                    ?: runBlocking { BiliApi.audioUrl(bvid, cookie, page) }.also { AudioUrlCache.put(bvid, page, it) }
                Uri.parse(url)
            }
            spec.withUri(uri)
        }
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(resolvingFactory))
            .setHandleAudioBecomingNoisy(true)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setSeekBackIncrementMs(PlaybackPolicy.SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(PlaybackPolicy.SEEK_INCREMENT_MS)
            .build()
        player?.let { current ->
            current.trackSelectionParameters = current.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
            AudioQueueStore.load(this)?.let { saved -> setQueue(saved, false) }
            current.addListener(object : Player.Listener {
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    if (rangeLoop?.mediaId != null && rangeLoop?.mediaId != mediaItem?.mediaId) clearRange()
                    enforceRange(); persistQueue()
                }
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) startingPlayback = false
                    UsageStatsStore.get(this@AudioPlaybackService).setListening(isPlaying)
                    monitorRange(); persistQueue()
                }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                    enforceRange(); persistQueue()
                }
                override fun onPlaybackStateChanged(playbackState: Int) { validateRangeDuration(); monitorRange() }
                override fun onRepeatModeChanged(repeatMode: Int) {
                    if (rangeLoop != null && repeatMode != Player.REPEAT_MODE_ONE) clearRange(restoreRepeat = false)
                    persistQueue()
                }
                override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                    if (current.mediaItemCount == 0) { activeTracks = emptyList(); persistQueue() }
                }
                override fun onPlayerError(error: PlaybackException) { startingPlayback = false; persistQueue() }
                override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) = persistQueue()
            })
        }
        timerHandler.postDelayed(progressTask, 5_000L)
        mediaSession = MediaSession.Builder(this, player!!)
            .setSessionActivity(sessionActivity())
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                    if (controller.uid != applicationInfo.uid && !controller.isTrusted) {
                        return MediaSession.ConnectionResult.reject()
                    }
                    val commands = if (controller.uid == applicationInfo.uid) MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                    else MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                            .remove(Player.COMMAND_SET_MEDIA_ITEM)
                            .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS).build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailablePlayerCommands(commands).build()
                }
            }).build()
        publishRange()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SET_TIMER -> setTimer(intent.getIntExtra(EXTRA_MINUTES, 0))
            ACTION_SET_REPEAT -> {
                clearRange(restoreRepeat = false)
                player?.repeatMode = when (intent.getIntExtra(EXTRA_REPEAT_MODE, 0)) {
                    1 -> Player.REPEAT_MODE_ONE
                    2 -> Player.REPEAT_MODE_ALL
                    else -> Player.REPEAT_MODE_OFF
                }
            }
            ACTION_SET_RANGE -> setRange(intent)
            ACTION_CLEAR_RANGE -> clearRange()
            ACTION_STOP -> { startingPlayback = false; handoffArmed = false; player?.pause() }
        }
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { getString(R.string.app_name) }
        val author = intent?.getStringExtra(EXTRA_AUTHOR).orEmpty()
        // Let Media3 process media-session intents so its foreground notification is kept in sync.
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_ARM_HANDOFF) {
            handoffArmed = true
            startForegroundCompat(buildStartupNotification(title, trIn(this, "已准备自动转为后台音频")))
        }
        if (intent?.action == ACTION_DISARM_HANDOFF) {
            handoffArmed = false
            mediaSession?.let { onUpdateNotification(it, player?.playWhenReady == true) }
        }
        if (intent?.action == ACTION_STOP) {
            player?.let {
                it.stop()
                it.clearMediaItems()
            }
            activeTracks = emptyList()
            handoffArmed = false
            clearRange(restoreRepeat = true)
            AudioQueueStore.clear(this)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_PLAY) {
            // Media3 can demote an idle session while processing the intent. Promote after that,
            // before play(): Android 15 only grants background audio focus to a foreground service.
            startForegroundCompat(buildStartupNotification(title, author))
            val queue = AudioQueueStore.takeRequest(this, intent.getStringExtra(EXTRA_QUEUE_REQUEST).orEmpty())
            if (queue != null) {
                setQueue(queue, true)
                handoffArmed = false
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        if (intent?.action == ACTION_APPEND) {
            startForegroundCompat(buildStartupNotification(title, author))
            AudioQueueStore.takeRequest(this, intent.getStringExtra(EXTRA_QUEUE_REQUEST).orEmpty())?.let(::appendQueue)
        }
        return START_NOT_STICKY
    }

    private fun buildMediaItems(tracks: List<AudioTrack>): List<MediaItem> = tracks.map { track ->
        MediaItem.Builder().setMediaId(track.id)
            .setUri(track.address).setMimeType(MimeTypes.AUDIO_MP4)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(track.label).setArtist(track.author)
                .setExtras(Bundle().apply {
                    putString(EXTRA_BVID, track.bvid); putInt(EXTRA_PAGE, track.page)
                    putString(EXTRA_VIDEO_TITLE, track.videoTitle); putString(EXTRA_PART_TITLE, track.partTitle)
                }).build()).build()
    }

    /** 把新视频的分集追加到当前队列，保持当前播放位置和播放状态。 */
    private fun appendQueue(addition: SavedAudioQueue) {
        val current = player ?: return
        if (activeTracks.isEmpty()) {
            setQueue(addition, true)
            return
        }
        val merged = AudioQueuePlan.append(activeTracks, addition.tracks)
        if (merged.size == activeTracks.size) {
            persistQueue()
            return
        }
        val index = current.currentMediaItemIndex.coerceIn(0, activeTracks.lastIndex)
        val position = if (current.playbackState == Player.STATE_ENDED) 0L else current.currentPosition.coerceAtLeast(0L)
        val speed = current.playbackParameters.speed
        val wasPlaying = current.playWhenReady
        activeTracks = merged
        current.setMediaItems(buildMediaItems(merged), index, position)
        current.setPlaybackSpeed(speed)
        if (wasPlaying) {
            current.prepare()
            current.play()
        }
        rangeLoop?.let { scheduleRangeMessage(); enforceRange() }
        persistQueue()
    }

    private fun setQueue(queue: SavedAudioQueue, play: Boolean) {
        val current = player ?: return
        startingPlayback = play
        clearRange(restoreRepeat = false)
        activeTracks = queue.tracks
        val items = buildMediaItems(queue.tracks)
        current.setMediaItems(items, queue.index, queue.position)
        current.setPlaybackSpeed(queue.rate)
        current.repeatMode = queue.repeat
        queue.range?.takeIf { it.mediaId == current.currentMediaItem?.mediaId }?.let { loop ->
            rangeLoop = loop
            current.repeatMode = Player.REPEAT_MODE_ONE
            scheduleRangeMessage()
            enforceRange()
        }
        if (play) {
            current.prepare()
            // Preparing/replacing an idle queue can make Media3 remove its notification.
            // Restore foreground status immediately before requesting audio focus.
            val track = queue.tracks[queue.index]
            startForegroundCompat(buildStartupNotification(track.videoTitle, track.author))
            current.play()
        }
        startingPlayback = false
        publishRange()
        persistQueue()
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if ((startingPlayback || handoffArmed) && !startInForegroundRequired) return
        super.onUpdateNotification(session, startInForegroundRequired)
    }

    private fun persistQueue() {
        val current = player ?: return
        AudioQueueStore.save(this, SavedAudioQueue(activeTracks, current.currentMediaItemIndex.coerceAtLeast(0),
            if (current.playbackState == Player.STATE_ENDED) 0L else current.currentPosition.coerceAtLeast(0), current.playbackParameters.speed, current.repeatMode, rangeLoop))
    }

    private fun setRange(intent: Intent) {
        val current = player ?: return
        val mediaId = intent.getStringExtra(EXTRA_RANGE_MEDIA_ID)
        if (mediaId == null || mediaId != current.currentMediaItem?.mediaId) {
            publishRange(trIn(this, "分集已切换，请重新设置区间")); return
        }
        val start = intent.getLongExtra(EXTRA_RANGE_START, -1)
        val end = intent.getLongExtra(EXTRA_RANGE_END, -1)
        val error = AudioRangePolicy.error(start, end, current.duration)
        if (error != null) { publishRange(error); return }
        val previous = rangeLoop?.previousRepeat ?: current.repeatMode
        rangeLoop = AudioRangeLoop(mediaId, start, end, previous)
        current.repeatMode = Player.REPEAT_MODE_ONE
        scheduleRangeMessage()
        current.seekTo(start)
        if (current.playbackState == Player.STATE_ENDED) current.prepare()
        monitorRange(); publishRange(); persistQueue()
    }

    private fun scheduleRangeMessage() {
        rangeMessage?.cancel(); rangeMessage = null
        val current = player ?: return
        val loop = rangeLoop ?: return
        rangeMessage = current.createMessage { _, _ ->
            if (rangeLoop == loop && current.playWhenReady && current.currentMediaItem?.mediaId == loop.mediaId) current.seekTo(loop.startMs)
        }.setLooper(Looper.getMainLooper()).setPosition(current.currentMediaItemIndex, loop.endMs)
            .setDeleteAfterDelivery(false).send()
    }

    private fun monitorRange() {
        timerHandler.removeCallbacks(rangeCheck)
        if (rangeLoop != null && player?.isPlaying == true) timerHandler.post(rangeCheck)
    }

    private fun enforceRange() {
        val current = player ?: return
        AudioRangePolicy.target(rangeLoop, current.currentMediaItem?.mediaId, current.currentPosition)?.let { current.seekTo(it) }
    }

    private fun validateRangeDuration() {
        val current = player ?: return
        val loop = rangeLoop ?: return
        if (current.duration > 0 && AudioRangePolicy.error(loop.startMs, loop.endMs, current.duration) != null) {
            clearRange()
            publishRange(trIn(this, "音频时长已变化，区间循环已关闭"))
        }
    }

    private fun clearRange(restoreRepeat: Boolean = true) {
        val old = rangeLoop
        rangeLoop = null
        rangeMessage?.cancel(); rangeMessage = null
        timerHandler.removeCallbacks(rangeCheck)
        if (restoreRepeat && old != null) player?.repeatMode = old.previousRepeat
        publishRange(); persistQueue()
    }

    private fun publishRange(error: String = "") {
        val session = mediaSession ?: return
        session.setSessionExtras(Bundle(session.sessionExtras).apply {
            putBoolean(EXTRA_RANGE_ENABLED, rangeLoop != null)
            putString(EXTRA_RANGE_MEDIA_ID, rangeLoop?.mediaId.orEmpty())
            putLong(EXTRA_RANGE_START, rangeLoop?.startMs ?: 0L)
            putLong(EXTRA_RANGE_END, rangeLoop?.endMs ?: 0L)
            putString(EXTRA_RANGE_ERROR, error)
        })
    }

    private fun sessionActivity() = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildStartupNotification(title: String, author: String) = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_media_play)
        .setContentTitle(title)
        .setContentText(author.ifBlank { trIn(this, "哔哩文字播放") })
        .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setShowWhen(false)
        .setContentIntent(sessionActivity())
        .setStyle(MediaStyle().setMediaSession(mediaSession?.sessionCompatToken))
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .build()

    private fun startForegroundCompat(notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        UsageStatsStore.get(this).setListening(false)
        persistQueue()
        timerHandler.removeCallbacks(progressTask)
        timerHandler.removeCallbacks(rangeCheck)
        rangeMessage?.cancel(); rangeMessage = null
        timerTask?.let(timerHandler::removeCallbacks)
        timerTask = null
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private const val PLAYBACK_CHANNEL_ID = "bili_text_playback"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_PLAY = "com.example.bilitext.action.PLAY"
        const val ACTION_APPEND = "com.example.bilitext.action.APPEND"
        const val ACTION_STOP = "com.example.bilitext.action.STOP"
        const val ACTION_ARM_HANDOFF = "com.example.bilitext.action.ARM_HANDOFF"
        const val ACTION_DISARM_HANDOFF = "com.example.bilitext.action.DISARM_HANDOFF"
        const val ACTION_SET_TIMER = "com.example.bilitext.action.SET_TIMER"
        const val ACTION_SET_REPEAT = "com.example.bilitext.action.SET_REPEAT"
        const val ACTION_SET_RANGE = "com.example.bilitext.action.SET_RANGE"
        const val ACTION_CLEAR_RANGE = "com.example.bilitext.action.CLEAR_RANGE"
        const val EXTRA_TITLE = "audio_title"
        const val EXTRA_AUTHOR = "audio_author"
        const val EXTRA_MINUTES = "timer_minutes"
        const val EXTRA_REPEAT_MODE = "repeat_mode"
        const val EXTRA_BVID = "bvid"
        const val EXTRA_PAGE = "page"
        const val EXTRA_TIMER_DEADLINE = "timer_deadline"
        const val EXTRA_QUEUE_REQUEST = "queue_request"
        const val EXTRA_VIDEO_TITLE = "video_title"
        const val EXTRA_PART_TITLE = "part_title"
        const val EXTRA_RANGE_ENABLED = "range_enabled"
        const val EXTRA_RANGE_MEDIA_ID = "range_media_id"
        const val EXTRA_RANGE_START = "range_start"
        const val EXTRA_RANGE_END = "range_end"
        const val EXTRA_RANGE_ERROR = "range_error"
    }

    private fun setTimer(minutes: Int) {
        timerTask?.let(timerHandler::removeCallbacks)
        timerTask = null
        val deadline = if (minutes in 1..180) SystemClock.elapsedRealtime() + minutes * 60_000L else 0L
        mediaSession?.let { it.setSessionExtras(Bundle(it.sessionExtras).apply { putLong(EXTRA_TIMER_DEADLINE, deadline) }) }
        if (deadline == 0L) return
        timerTask = Runnable {
            player?.pause()
            timerTask = null
            mediaSession?.let { it.setSessionExtras(Bundle(it.sessionExtras).apply { putLong(EXTRA_TIMER_DEADLINE, 0L) }) }
        }.also { timerHandler.postDelayed(it, minutes * 60_000L) }
    }
}
