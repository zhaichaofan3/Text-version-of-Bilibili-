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
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setHandleAudioBecomingNoisy(true)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setSeekBackIncrementMs(PlaybackPolicy.SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(PlaybackPolicy.SEEK_INCREMENT_MS)
            .build()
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
            val url = intent.getStringExtra(EXTRA_URL).orEmpty()
            if (PlaybackPolicy.allows(url)) {
                val bvid = intent.getStringExtra(EXTRA_BVID).orEmpty()
                val page = intent.getIntExtra(EXTRA_PAGE, 1).coerceAtLeast(1)
                val item = MediaItem.Builder()
                    .setMediaId("$bvid:$page")
                    .setUri(url)
                    .setMimeType(MimeTypes.AUDIO_MP4)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(author)
                            .setExtras(Bundle().apply {
                                putString(EXTRA_BVID, bvid)
                                putInt(EXTRA_PAGE, page)
                            })
                            .build()
                    )
                    .build()
                player?.let { activePlayer ->
                    val existing = (0 until activePlayer.mediaItemCount).firstOrNull {
                        activePlayer.getMediaItemAt(it).mediaId == item.mediaId
                    }
                    if (existing != null) activePlayer.replaceMediaItem(existing, item) else activePlayer.addMediaItem(item)
                    val index = existing ?: activePlayer.mediaItemCount - 1
                    activePlayer.seekTo(index, intent.getLongExtra(EXTRA_POSITION_MS, 0L).coerceAtLeast(0L))
                    activePlayer.setPlaybackSpeed(intent.getFloatExtra(EXTRA_RATE, 1f).coerceIn(0.5f, 2f))
                    activePlayer.prepare()
                    activePlayer.play()
                }
            } else {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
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
        const val EXTRA_URL = "audio_url"
        const val EXTRA_TITLE = "audio_title"
        const val EXTRA_AUTHOR = "audio_author"
        const val EXTRA_MINUTES = "timer_minutes"
        const val EXTRA_REPEAT_MODE = "repeat_mode"
        const val EXTRA_BVID = "bvid"
        const val EXTRA_PAGE = "page"
        const val EXTRA_POSITION_MS = "position_ms"
        const val EXTRA_RATE = "playback_rate"
        const val EXTRA_TIMER_DEADLINE = "timer_deadline"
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
