package com.example.bilitext

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.app.PendingIntent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.DefaultMediaNotificationProvider

/** Keeps the selected Bilibili audio alive after the activity is backgrounded. */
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(PLAYBACK_CHANNEL_ID, getString(R.string.playback_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
                    setShowBadge(false)
                }
            )
        }
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(
                buildMap {
                    put("Referer", "https://www.bilibili.com/")
                    put("Origin", "https://www.bilibili.com/")
                    // Bilibili's media CDN rejects browser Chrome identifiers for direct media URLs.
                    put("User-Agent", "Mozilla/5.0 BiliText/0.1")
                    val cookie = getSharedPreferences("bili_text", MODE_PRIVATE).getString("cookie", "").orEmpty()
                    if (cookie.isNotBlank()) put("Cookie", cookie)
                }
            )
        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setHandleAudioBecomingNoisy(true)
            .build()
        mediaSession = MediaSession.Builder(this, player!!).build()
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
            if (url.isNotBlank()) {
                val item = MediaItem.Builder()
                    .setUri(url)
                    .setMimeType(MimeTypes.AUDIO_MP4)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(author)
                            .build()
                    )
                    .build()
                player?.setMediaItem(item)
                player?.prepare()
                player?.play()
            }
        }
        return START_STICKY
    }

    private fun buildStartupNotification(title: String, author: String) = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_media_play)
        .setContentTitle(title)
        .setContentText(author.ifBlank { getString(R.string.playback_channel_name) })
        .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .setShowWhen(false)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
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
        player?.playWhenReady = true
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
    }

    private fun setTimer(minutes: Int) {
        timerTask?.let(timerHandler::removeCallbacks)
        timerTask = null
        if (minutes <= 0) return
        timerTask = Runnable {
            player?.pause()
            timerTask = null
        }.also { timerHandler.postDelayed(it, minutes * 60_000L) }
    }
}
