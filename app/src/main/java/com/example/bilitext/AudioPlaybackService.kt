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
    private val progressTask = object : Runnable {
        override fun run() { persistQueue(); timerHandler.postDelayed(this, 5_000L) }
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
                NotificationChannel(PLAYBACK_CHANNEL_ID, getString(R.string.playback_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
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
                Uri.parse(runBlocking { BiliApi.audioUrl(bvid, cookie, page) })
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
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = persistQueue()
                override fun onIsPlayingChanged(isPlaying: Boolean) = persistQueue()
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) = persistQueue()
                override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                    if (current.mediaItemCount == 0) { activeTracks = emptyList(); persistQueue() }
                }
                override fun onPlayerError(error: PlaybackException) = persistQueue()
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
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SET_TIMER -> setTimer(intent.getIntExtra(EXTRA_MINUTES, 0))
            ACTION_SET_REPEAT -> player?.repeatMode = when (intent.getIntExtra(EXTRA_REPEAT_MODE, 0)) {
                1 -> androidx.media3.common.Player.REPEAT_MODE_ONE
                2 -> androidx.media3.common.Player.REPEAT_MODE_ALL
                else -> androidx.media3.common.Player.REPEAT_MODE_OFF
            }
            ACTION_STOP -> player?.pause()
        }
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { getString(R.string.app_name) }
        val author = intent?.getStringExtra(EXTRA_AUTHOR).orEmpty()
        if (intent?.action == ACTION_PLAY) {
            // Android 15 requires a foreground service notification immediately after startForegroundService().
            startForegroundCompat(buildStartupNotification(title, author))
        }
        // Let Media3 process media-session intents so its foreground notification is kept in sync.
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_PLAY) {
            val queue = AudioQueueStore.takeRequest(this, intent.getStringExtra(EXTRA_QUEUE_REQUEST).orEmpty())
            if (queue != null) {
                setQueue(queue, true)
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun setQueue(queue: SavedAudioQueue, play: Boolean) {
        val current = player ?: return
        activeTracks = queue.tracks
        val items = queue.tracks.map { track -> MediaItem.Builder().setMediaId(track.id)
            .setUri(track.address).setMimeType(MimeTypes.AUDIO_MP4)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(track.label).setArtist(track.author)
                .setExtras(Bundle().apply {
                    putString(EXTRA_BVID, track.bvid); putInt(EXTRA_PAGE, track.page)
                    putString(EXTRA_VIDEO_TITLE, track.videoTitle); putString(EXTRA_PART_TITLE, track.partTitle)
                }).build()).build() }
        current.setMediaItems(items, queue.index, queue.position)
        current.setPlaybackSpeed(queue.rate)
        current.repeatMode = queue.repeat
        if (play) { current.prepare(); current.play() }
        persistQueue()
    }

    private fun persistQueue() {
        val current = player ?: return
        AudioQueueStore.save(this, SavedAudioQueue(activeTracks, current.currentMediaItemIndex.coerceAtLeast(0),
            if (current.playbackState == Player.STATE_ENDED) 0L else current.currentPosition.coerceAtLeast(0), current.playbackParameters.speed, current.repeatMode))
    }

    private fun sessionActivity() = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun buildStartupNotification(title: String, author: String) = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_media_play)
        .setContentTitle(title)
        .setContentText(author.ifBlank { getString(R.string.playback_channel_name) })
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
        persistQueue()
        timerHandler.removeCallbacks(progressTask)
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
        const val ACTION_SET_TIMER = "com.example.bilitext.action.SET_TIMER"
        const val ACTION_SET_REPEAT = "com.example.bilitext.action.SET_REPEAT"
        const val ACTION_STOP = "com.example.bilitext.action.STOP"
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
    }

    private fun setTimer(minutes: Int) {
        timerTask?.let(timerHandler::removeCallbacks)
        timerTask = null
        val deadline = if (minutes in 1..180) SystemClock.elapsedRealtime() + minutes * 60_000L else 0L
        mediaSession?.setSessionExtras(Bundle().apply { putLong(EXTRA_TIMER_DEADLINE, deadline) })
        if (deadline == 0L) return
        timerTask = Runnable {
            player?.pause()
            timerTask = null
            mediaSession?.setSessionExtras(Bundle().apply { putLong(EXTRA_TIMER_DEADLINE, 0L) })
        }.also { timerHandler.postDelayed(it, minutes * 60_000L) }
    }
}
