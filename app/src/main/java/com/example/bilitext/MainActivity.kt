@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.example.bilitext

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.Context
import android.content.ContextWrapper
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

private const val BROWSER_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

internal data class UserProfile(
    val mid: Long,
    val name: String,
    val level: Int,
    val following: Int,
    val followers: Int,
    val coins: String
)

internal data class VideoComment(
    val text: String,
    val author: String,
    val likes: Int
)

internal data class VideoPage(
    val page: Int,
    val title: String,
    val duration: String,
    val cid: Long,
    val aspectRatio: Float? = null
)

internal data class FavoriteFolder(val id: Long, val title: String, val selected: Boolean = false)
internal data class FavoriteSelection(val aid: Long, val folders: List<FavoriteFolder>)
internal data class VideoResults(val items: List<VideoItem>, val hasMore: Boolean)

internal data class AuthorVideos(
    val mid: Long,
    val name: String,
    val videos: List<VideoItem>,
    val hasMore: Boolean = false
)

internal data class PlaybackSource(
    val videoUrl: String,
    val audioUrl: String,
    val videoBackups: List<String> = emptyList(),
    val audioBackups: List<String> = emptyList()
)

internal data class PlayerQuality(val label: String, val qn: Int)

internal val playerQualities = listOf(
    PlayerQuality("自动", 0),
    PlayerQuality("4K", 120),
    PlayerQuality("1080P", 80),
    PlayerQuality("720P", 64),
    PlayerQuality("480P", 32),
    PlayerQuality("360P", 16)
)

private val playerRates = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)


class MainActivity : ComponentActivity() {
    internal var onVideoBackground: (() -> Unit)? = null
    internal var shortcutAuthor by mutableStateOf<AuthorShortcut?>(null)
    internal var pendingLauncherIcon: LauncherIconStyle? = null
    private val screenOffReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) onVideoBackground?.invoke()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readAuthorShortcut(intent)?.let { shortcutAuthor = it }
    }

    override fun onUserLeaveHint() { onVideoBackground?.invoke(); super.onUserLeaveHint() }
    private val statsHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val statsTick = object : Runnable {
        override fun run() { UsageStatsStore.get(this@MainActivity).tick(); statsHandler.postDelayed(this, 1000L) }
    }

    override fun onResume() {
        super.onResume()
        UsageStatsStore.get(this).setForeground(true)
        statsHandler.post(statsTick)
    }

    override fun onPause() {
        if (!isChangingConfigurations && !isFinishing) onVideoBackground?.invoke()
        statsHandler.removeCallbacks(statsTick)
        UsageStatsStore.get(this).setForeground(false)
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        // 在应用退到后台后再切换入口，避免禁用当前任务所用的别名时把界面直接送回桌面。
        val pending = pendingLauncherIcon ?: return
        pendingLauncherIcon = null
        val appContext = applicationContext
        Thread { applyLauncherIcon(appContext, pending) }.start()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initAppLanguage(this)
        // 组件状态查询走后台线程，避免启动阶段阻塞主线程。
        val savedLauncherIcon = loadLauncherIconStyle(this)
        Thread { applyLauncherIcon(applicationContext, savedLauncherIcon) }.start()
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        // 息屏广播通常早于 Activity.onPause，先触发一次转换，避免 WebView 先被系统暂停。
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            android.content.IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (savedInstanceState == null) shortcutAuthor = readAuthorShortcut(intent)
        setContent {
            var theme by remember { mutableStateOf(loadAppTheme(this)) }
            BiliTextTheme(theme) {
                BiliTextApp(
                    theme = theme,
                    shortcutAuthor = shortcutAuthor,
                    onShortcutHandled = { shortcutAuthor = null }
                ) {
                    theme = it
                    saveAppTheme(this, it)
                }
            }
        }
    }
}

@Composable
private fun BiliTextTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val colors = theme.colors
    val activity = LocalContext.current.findActivity()
    SideEffect {
        activity?.window?.let { window ->
            window.statusBarColor = colors.canvas.toArgb()
            window.navigationBarColor = colors.canvas.toArgb()
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !theme.dark
                isAppearanceLightNavigationBars = !theme.dark
            }
        }
    }
    val scheme = if (theme.dark) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = scheme.copy(
                primary = colors.signal, onPrimary = colors.onSignal,
                primaryContainer = colors.soft, onPrimaryContainer = colors.ink,
                secondary = colors.signal, onSecondary = colors.onSignal,
                secondaryContainer = colors.soft, onSecondaryContainer = colors.ink,
                tertiary = colors.signal, onTertiary = colors.onSignal,
                background = colors.canvas, onBackground = colors.ink,
                surface = colors.panel, onSurface = colors.ink,
                surfaceVariant = colors.raised, onSurfaceVariant = colors.muted,
                surfaceTint = colors.signal, outline = colors.line, outlineVariant = colors.line,
                error = colors.warning, onError = colors.canvas
            ),
            typography = androidx.compose.material3.Typography(
                headlineLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp),
                headlineSmall = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp),
                titleLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                titleMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                bodyLarge = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 23.sp),
                bodyMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, lineHeight = 20.sp),
                labelMedium = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            ),
            content = content
        )
    }
}

@Composable
private fun BiliTextApp(
    theme: AppTheme,
    shortcutAuthor: AuthorShortcut?,
    onShortcutHandled: () -> Unit,
    onThemeChanged: (AppTheme) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stateHolder = rememberSaveableStateHolder()
    var navigation by rememberSaveable { mutableStateOf(AppNavigation()) }
    val screen = navigation.current.screen
    var cookie by remember { mutableStateOf(loadSession(context)) }
    val isLoggedIn = cookie.isNotBlank()
    var showLoginDialog by remember { mutableStateOf(false) }
    val videoActions = remember {
        VideoActionState(context, scope, { cookie }) { video ->
            val requestCookie = cookie
            scope.launch {
                val pages = runCatching { BiliApi.pages(video.id, requestCookie) }.rethrowCancellation().getOrNull()
                if (pages == null) {
                    Toast.makeText(context, tr("加入播放列表失败"), Toast.LENGTH_SHORT).show()
                } else {
                    val queue = AudioQueuePlan.fromPages(video, pages, 1)
                    runCatching {
                        val token = AudioQueueStore.request(context, queue)
                        val intent = Intent(context, AudioPlaybackService::class.java).apply {
                            action = AudioPlaybackService.ACTION_APPEND
                            putExtra(AudioPlaybackService.EXTRA_QUEUE_REQUEST, token)
                            putExtra(AudioPlaybackService.EXTRA_TITLE, video.title)
                            putExtra(AudioPlaybackService.EXTRA_AUTHOR, video.author)
                        }
                        ContextCompat.startForegroundService(context, intent)
                        Toast.makeText(context, tr("已加入播放列表"), Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        Toast.makeText(context, tr("加入播放列表失败"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    var videos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    var searchPage by remember { mutableStateOf(1) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchHasMore by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var profileError by remember { mutableStateOf("") }
    var profileJob by remember { mutableStateOf<Job?>(null) }
    var libraryVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var libraryLoading by remember { mutableStateOf(false) }
    var libraryError by remember { mutableStateOf("") }
    var libraryTarget by remember { mutableStateOf<Screen?>(null) }
    var libraryPage by remember { mutableStateOf(1) }
    var libraryHasMore by remember { mutableStateOf(false) }
    var libraryFolders by remember { mutableStateOf(emptyList<FavoriteFolder>()) }
    var libraryFolderId by remember { mutableStateOf(0L) }
    var libraryJob by remember { mutableStateOf<Job?>(null) }
    var historyEntries by remember { mutableStateOf(emptyList<HistoryEntry>()) }
    var historyLoading by remember { mutableStateOf(false) }
    var historyError by remember { mutableStateOf("") }
    var historyHasMore by remember { mutableStateOf(false) }
    var historyCursor by remember { mutableStateOf(0L to 0L) }
    var historyJob by remember { mutableStateOf<Job?>(null) }
    var pgcType by rememberSaveable { mutableStateOf(1) }
    var pgcItems by remember { mutableStateOf(emptyList<PgcItem>()) }
    var pgcLoading by remember { mutableStateOf(false) }
    var pgcError by remember { mutableStateOf("") }
    var pgcPage by remember { mutableStateOf(1) }
    var pgcHasMore by remember { mutableStateOf(false) }
    var pgcText by rememberSaveable { mutableStateOf("") }
    var pgcSubmittedQuery by rememberSaveable { mutableStateOf("") }
    var pgcJob by remember { mutableStateOf<Job?>(null) }
    var authorVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var authorName by remember { mutableStateOf("") }
    var authorQuery by rememberSaveable { mutableStateOf("") }
    var authorSubmittedQuery by rememberSaveable { mutableStateOf("") }
    var authorPage by remember { mutableStateOf(1) }
    var authorHasMore by remember { mutableStateOf(false) }
    var authorLoading by remember { mutableStateOf(false) }
    var authorError by remember { mutableStateOf("") }
    var authorLoadedKey by remember { mutableStateOf("") }
    var authorMid by remember { mutableStateOf(0L) }
    var authorCollections by remember { mutableStateOf(emptyList<AuthorCollection>()) }
    var authorCollectionsLoading by remember { mutableStateOf(false) }
    var authorCollectionsError by remember { mutableStateOf("") }
    var authorCollectionsMid by remember { mutableStateOf(0L) }
    var authorCollectionsJob by remember { mutableStateOf<Job?>(null) }
    var authorScrollReset by remember { mutableStateOf(false) }
    var authorJob by remember { mutableStateOf<Job?>(null) }
    var authorFace by remember { mutableStateOf("") }
    var authorFaceMid by remember { mutableStateOf(0L) }
    var collectionVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var collectionLoading by remember { mutableStateOf(false) }
    var collectionError by remember { mutableStateOf("") }
    var collectionPage by remember { mutableStateOf(1) }
    var collectionHasMore by remember { mutableStateOf(false) }
    var collectionLoadedKey by remember { mutableStateOf("") }
    var collectionJob by remember { mutableStateOf<Job?>(null) }
    var followingUps by remember { mutableStateOf(emptyList<FollowedUp>()) }
    var followingLoading by remember { mutableStateOf(false) }
    var followingError by remember { mutableStateOf("") }
    var followingPage by remember { mutableStateOf(1) }
    var followingHasMore by remember { mutableStateOf(false) }
    var followingLoaded by remember { mutableStateOf(false) }
    var followingJob by remember { mutableStateOf<Job?>(null) }
    var isAudioLoading by remember { mutableStateOf(false) }
    var audioStatus by remember { mutableStateOf("") }
    var lastAudioPage by rememberSaveable { mutableStateOf(1) }
    var lastAudioPosition by rememberSaveable { mutableStateOf(0L) }
    var lastAudioRate by rememberSaveable { mutableStateOf(1f) }
    var audioJob by remember { mutableStateOf<Job?>(null) }
    var continueVideoInBackground by rememberSaveable { mutableStateOf(loadContinueVideoInBackground(context)) }
    var autoBackgroundAudio by rememberSaveable { mutableStateOf(context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getBoolean("auto_background_audio", false)) }
    var launcherIcon by remember { mutableStateOf(loadLauncherIconStyle(context)) }
    var homeDisplayOptions by remember { mutableStateOf(loadHomeDisplayOptions(context)) }
    var defaultQuality by rememberSaveable { mutableStateOf(loadDefaultQuality(context)) }
    var showPgcTab by rememberSaveable { mutableStateOf(loadShowPgcTab(context)) }
    var recommendVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var recommendLoading by remember { mutableStateOf(false) }
    var recommendError by remember { mutableStateOf("") }
    var recommendPage by remember { mutableStateOf(0) }
    var recommendJob by remember { mutableStateOf<Job?>(null) }
    var recommendationUps by remember { mutableStateOf(loadRecommendationUps(context)) }
    var followingFeedOffset by remember { mutableStateOf("") }
    var selectedFeedPage by remember { mutableStateOf(0) }
    val controller = rememberAudioController(cookie)
    var playingVideo by remember { mutableStateOf<VideoItem?>(null) }
    var audioPlaying by remember { mutableStateOf(false) }
    var miniMinimized by rememberSaveable { mutableStateOf(false) }
    var miniX by rememberSaveable { mutableStateOf(-1f) }
    var miniY by rememberSaveable { mutableStateOf(-1f) }
    var audioResume by rememberSaveable { mutableStateOf<Map<String, Pair<Int, Long>>>(emptyMap()) }
    var keepAudioOnBack by remember { mutableStateOf(false) }
    var lightHandoff by remember { mutableStateOf(false) }
    var shortcutDialogVisible by remember { mutableStateOf(false) }
    var shortcutIconStyle by remember { mutableStateOf(ShortcutIconStyle.DEFAULT) }
    var shortcutSaving by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(controller, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                playingVideo = controller?.currentMediaItem?.let { item ->
                    val metadata = item.mediaMetadata
                    val bvid = metadata.extras?.getString(AudioPlaybackService.EXTRA_BVID).orEmpty()
                    if (bvid.isBlank()) null else VideoItem(bvid,
                        metadata.extras?.getString(AudioPlaybackService.EXTRA_VIDEO_TITLE) ?: metadata.title?.toString().orEmpty(), metadata.artist?.toString().orEmpty(),
                        "", formatMillis(controller?.duration ?: 0L), "", "", "视频")
                }
                audioPlaying = controller?.isPlaying == true
                if (controller?.currentMediaItem != null) {
                    lastAudioPage = controller.mediaMetadata.extras?.getInt(AudioPlaybackService.EXTRA_PAGE, 1) ?: 1
                    lastAudioPosition = controller.currentPosition.coerceAtLeast(0L)
                    lastAudioRate = controller.playbackParameters.speed
                    if (navigation.current.screen == Screen.AUDIO_PLAYER && playingVideo != null && navigation.current.video?.id != playingVideo?.id) {
                        navigation = navigation.copy(entries = navigation.entries.dropLast(1) + navigation.current.copy(video = playingVideo))
                    }
                }
                delay(500L)
            }
        }
    }
    fun back() {
        val leavingAudio = screen == Screen.AUDIO_PLAYER
        val target = navigation.back()
        if (screen == Screen.AUDIO_PLAYER && target.current.screen == Screen.DETAIL) {
            val metadata = controller?.mediaMetadata
            if (metadata?.extras?.getString(AudioPlaybackService.EXTRA_BVID) == target.current.video?.id) {
                audioResume = HashMap(audioResume).apply {
                    put(target.current.key, (metadata?.extras?.getInt(AudioPlaybackService.EXTRA_PAGE, 1) ?: 1) to
                        (controller?.currentPosition ?: 0L).coerceAtLeast(0L))
                }
            }
        }
        if (navigation.entries.size > 1) stateHolder.removeState(navigation.current.key)
        navigation = target
        if (leavingAudio) keepAudioOnBack = true
    }
    fun stopBackgroundAudio() {
        controller?.let { player ->
            runCatching {
                player.stop()
                player.clearMediaItems()
            }
        }
        runCatching {
            context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                action = AudioPlaybackService.ACTION_STOP
            })
        }.onFailure {
            context.stopService(Intent(context, AudioPlaybackService::class.java))
            AudioQueueStore.clear(context)
        }
        playingVideo = null
        audioPlaying = false
        isAudioLoading = false
        audioStatus = ""
        miniMinimized = false
    }
    LightHandoffRestoreEffect(
        active = lightHandoff,
        controller = controller,
        lastPage = lastAudioPage,
        lastPosition = lastAudioPosition,
        onRestore = { page, position ->
            val target = navigation.current
            if (target.screen == Screen.DETAIL && target.video?.id == playingVideo?.id) {
                audioResume = HashMap(audioResume).apply { put(target.key, page to position) }
            }
        },
        onStop = {
            stopBackgroundAudio()
            lightHandoff = false
        }
    )
    fun continueVideoPlayback() {
        val video = playingVideo ?: navigation.current.video ?: return
        val metadata = controller?.mediaMetadata
        val page = metadata?.extras?.getInt(AudioPlaybackService.EXTRA_PAGE, 1) ?: lastAudioPage
        val position = (controller?.currentPosition ?: lastAudioPosition).coerceAtLeast(0L)
        val previous = navigation.entries.dropLast(1).lastOrNull()
        val revealPrevious = navigation.current.screen == Screen.AUDIO_PLAYER &&
            previous?.screen == Screen.DETAIL && previous.video?.id == video.id
        stopBackgroundAudio()
        keepAudioOnBack = false
        if (revealPrevious && previous != null) {
            audioResume = HashMap(audioResume).apply { put(previous.key, page to position) }
            stateHolder.removeState(navigation.current.key)
            navigation = navigation.copy(entries = navigation.entries.dropLast(1))
        } else {
            navigation = navigation.push(Screen.DETAIL, video, startPage = page, startPositionMs = position)
        }
    }
    fun navigateRoot(target: Screen) {
        if (target == Screen.PGC_HOME && !showPgcTab) return
        navigation.entries.filter { it.screen != Screen.SEARCH && it.screen != Screen.PROFILE && it.screen != Screen.PGC_HOME }
            .forEach { stateHolder.removeState(it.key) }
        navigation = navigation.root(target)
    }
    fun refreshProfile() {
        profileJob?.cancel()
        val requestCookie = cookie
        profileError = ""
        profileJob = scope.launch {
            runCatching { BiliApi.profile(requestCookie) }.rethrowCancellation()
                .onSuccess { if (cookie == requestCookie) profile = it }
                .onFailure { if (cookie == requestCookie) profileError = it.message ?: tr("资料加载失败") }
        }
    }
    fun search(query: String, page: Int = 1, navigate: Boolean = true) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            searchJob?.cancel(); searchText = ""; submittedQuery = ""; videos = emptyList()
            isLoading = false; searchLoadingMore = false; searchHasMore = false; errorText = ""
            return
        }
        if (page > 1 && (searchLoadingMore || isLoading)) return
        searchJob?.cancel()
        val requestCookie = cookie
        submittedQuery = cleanQuery
        searchText = cleanQuery
        if (navigate) navigateRoot(Screen.SEARCH)
        isLoading = page == 1
        searchLoadingMore = page > 1
        if (page == 1) searchHasMore = false
        errorText = ""
        searchJob = scope.launch {
            runCatching { BiliApi.search(cleanQuery, requestCookie, page) }.rethrowCancellation()
                .onSuccess {
                    videos = if (page == 1) it else (videos + it).distinctBy { item -> item.id }
                    searchPage = page
                    searchHasMore = it.size >= 20
                    if (videos.isEmpty()) errorText = tr("没有找到相关内容")
                }.onFailure {
                    if (page == 1) videos = emptyList()
                    errorText = it.message ?: tr("加载失败，请重试")
                }
            isLoading = false
            searchLoadingMore = false
        }
    }
    fun loadLibrary(target: Screen, page: Int = 1, folderId: Long = libraryFolderId) {
        libraryJob?.cancel()
        val requestCookie = cookie
        libraryTarget = target
        libraryLoading = true
        libraryError = ""
        if (page == 1) libraryVideos = emptyList()
        libraryJob = scope.launch {
            runCatching {
                if (target == Screen.FAVORITES) {
                    if (libraryFolders.isEmpty()) {
                        val user = profile ?: BiliApi.profile(requestCookie)
                        libraryFolders = BiliApi.favoriteFolders(requestCookie, user.mid)
                    }
                    val selected = folderId.takeIf { id -> libraryFolders.any { it.id == id } }
                        ?: libraryFolders.firstOrNull()?.id ?: 0L
                    libraryFolderId = selected
                    if (selected == 0L) VideoResults(emptyList(), false)
                    else BiliApi.favoriteVideos(requestCookie, selected, page)
                } else VideoResults(BiliApi.watchLater(requestCookie), false)
            }.rethrowCancellation().onSuccess {
                libraryVideos = if (page == 1) it.items else (libraryVideos + it.items).distinctBy { item -> item.id }
                libraryHasMore = it.hasMore
                libraryPage = page
                if (target == Screen.WATCH_LATER) videoActions.syncWatchLater(it.items)
                if (libraryVideos.isEmpty()) libraryError = tr("这里暂时没有内容")
            }.onFailure { libraryError = it.message ?: tr("加载失败，请重试") }
            libraryLoading = false
        }
    }
    fun openLibrary(target: Screen) {
        navigation = navigation.push(target)
        loadLibrary(target)
    }
    fun loadHistory(nextPage: Boolean = false) {
        historyJob?.cancel()
        val requestCookie = cookie
        if (!nextPage) {
            historyEntries = emptyList()
            historyCursor = 0L to 0L
            historyHasMore = false
        }
        historyLoading = true
        historyError = ""
        val cursor = historyCursor
        historyJob = scope.launch {
            runCatching { BiliApi.history(requestCookie, cursor.first, cursor.second) }
                .rethrowCancellation()
                .onSuccess { page ->
                    if (cookie != requestCookie) return@onSuccess
                    historyEntries = if (nextPage) {
                        (historyEntries + page.items).distinctBy { "${it.video.id}:${it.page}" }
                    } else page.items
                    historyCursor = page.cursorMax to page.cursorViewAt
                    historyHasMore = page.hasMore
                    if (historyEntries.isEmpty()) historyError = tr("这里暂时没有内容")
                }.onFailure {
                    if (cookie == requestCookie) historyError = it.message ?: tr("加载失败，请重试")
                }
            if (cookie == requestCookie) historyLoading = false
        }
    }
    fun loadPgc(page: Int = 1) {
        pgcJob?.cancel()
        val requestCookie = cookie
        val keyword = pgcSubmittedQuery.trim()
        pgcLoading = true
        pgcError = ""
        if (page == 1) pgcItems = emptyList()
        pgcJob = scope.launch {
            runCatching {
                if (keyword.isNotBlank()) BiliApi.searchPgc(keyword, requestCookie)
                else BiliApi.pgcList(pgcType, page, requestCookie).items
            }.rethrowCancellation().onSuccess { list ->
                if (cookie != requestCookie) return@onSuccess
                pgcItems = if (page == 1) list else (pgcItems + list).distinctBy { it.seasonId }
                pgcPage = page
                pgcHasMore = keyword.isBlank() && list.size >= 20
                if (pgcItems.isEmpty()) pgcError = tr("这里暂时没有内容")
            }.onFailure {
                if (cookie == requestCookie) pgcError = it.message ?: tr("加载失败，请重试")
            }
            if (cookie == requestCookie) pgcLoading = false
        }
    }
    fun searchPgc() {
        pgcSubmittedQuery = pgcText.trim()
        pgcHasMore = false
        loadPgc(1)
    }
    fun loadRecommendations(refresh: Boolean = false) {
        recommendJob?.cancel()
        val requestCookie = cookie
        val source = homeDisplayOptions.recommendSource
        recommendLoading = true
        recommendError = ""
        if (!refresh) recommendVideos = emptyList()
        recommendJob = scope.launch {
            try {
                val items = when (source) {
                    RecommendationSource.FOLLOWING -> {
                        if (requestCookie.isBlank()) error(tr("登录后才能查看关注动态"))
                        val page = BiliApi.followingFeed(requestCookie, if (refresh) followingFeedOffset else "")
                        if (cookie == requestCookie) followingFeedOffset = page.nextOffset
                        page.items
                    }
                    RecommendationSource.SELECTED -> {
                        val ups = recommendationUps
                        if (ups.isEmpty()) emptyList()
                        else {
                            val nextPage = if (refresh) (selectedFeedPage % 5) + 1 else 1
                            val results = coroutineScope {
                                ups.map { up ->
                                    async { runCatching { BiliApi.authorVideosByMid(up.mid, up.name, requestCookie, nextPage) } }
                                }.awaitAll()
                            }
                            val feeds = results.mapNotNull { it.getOrNull() }
                            if (feeds.isEmpty()) {
                                throw results.firstNotNullOfOrNull { it.exceptionOrNull() } ?: error(tr("指定 UP 暂时没有视频"))
                            }
                            if (cookie == requestCookie) selectedFeedPage = nextPage
                            mergeRecommendationVideos(feeds.map { it.videos })
                        }
                    }
                    else -> {
                        val nextPage = if (refresh) (recommendPage % 50) + 1 else 1
                        val result = BiliApi.recommendations(requestCookie, nextPage)
                        if (cookie == requestCookie) recommendPage = nextPage
                        result
                    }
                }
                if (cookie == requestCookie) recommendVideos = items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (cookie == requestCookie) recommendError = error.message ?: tr("推荐加载失败，请重试")
            } finally {
                if (cookie == requestCookie) recommendLoading = false
            }
        }
    }
    fun loadAuthorCollections(mid: Long) {
        if (mid <= 0L) return
        if (authorCollectionsMid == mid && (authorCollectionsLoading || authorCollectionsError.isBlank())) return
        authorCollectionsJob?.cancel()
        val requestCookie = cookie
        authorCollectionsMid = mid
        authorCollections = emptyList()
        authorCollectionsError = ""
        authorCollectionsLoading = true
        authorCollectionsJob = scope.launch {
            runCatching { BiliApi.authorCollections(requestCookie, mid) }.rethrowCancellation()
                .onSuccess { if (authorCollectionsMid == mid) authorCollections = it }
                .onFailure { if (authorCollectionsMid == mid) authorCollectionsError = tr("合集和系列暂时无法加载") }
            if (authorCollectionsMid == mid) authorCollectionsLoading = false
        }
    }
    fun loadAuthor(entry: NavigationEntry, query: String = "", page: Int = 1) {
        if (page > 1 && authorLoading) return
        val cleanQuery = query.trim()
        authorJob?.cancel()
        val requestCookie = cookie
        val fallbackName = entry.authorName.ifBlank { entry.video?.author.orEmpty() }
        authorName = fallbackName
        authorQuery = cleanQuery
        authorSubmittedQuery = cleanQuery
        authorLoading = true
        authorError = ""
        authorMid = entry.authorMid.coerceAtLeast(0L)
        if (page == 1) {
            authorVideos = emptyList()
            if (authorLoadedKey != entry.authorTargetKey()) {
                authorCollections = emptyList()
                authorCollectionsError = ""
            }
        }
        authorJob = scope.launch {
            runCatching {
                if (entry.authorMid > 0L) {
                    BiliApi.authorVideosByMid(entry.authorMid, fallbackName, requestCookie, page, cleanQuery)
                } else {
                    BiliApi.authorVideos(entry.video?.id ?: error(tr("无法获取视频信息")), requestCookie, page, cleanQuery)
                }
            }.rethrowCancellation()
                .onSuccess {
                    authorName = it.name.ifBlank { fallbackName }
                    authorVideos = if (page == 1) it.videos else (authorVideos + it.videos).distinctBy { item -> item.id }
                    authorPage = page
                    authorHasMore = it.hasMore
                    authorLoadedKey = entry.authorTargetKey()
                    authorMid = it.mid
                    if (page == 1) loadAuthorCollections(it.mid)
                    if (authorVideos.isEmpty() && cleanQuery.isNotBlank()) authorError = tr("没有匹配的视频")
                }.onFailure { authorError = it.message ?: tr("加载失败，请重试") }
            authorLoading = false
        }
    }
    fun loadCollection(entry: NavigationEntry, page: Int = 1) {
        if (page > 1 && collectionLoading) return
        val collectionId = entry.collectionId
        val kind = CollectionKind.fromId(entry.collectionKind)
        if (collectionId <= 0L || kind == null) return
        val key = entry.collectionKey()
        collectionJob?.cancel()
        val requestCookie = cookie
        val requestMid = entry.authorMid
        val requestName = entry.authorName
        collectionLoading = true
        collectionError = ""
        if (page == 1) collectionVideos = emptyList()
        collectionJob = scope.launch {
            runCatching {
                if (kind == CollectionKind.SEASON) {
                    BiliApi.seasonArchives(requestCookie, requestMid, requestName, collectionId, page)
                } else {
                    BiliApi.seriesArchives(requestCookie, requestMid, requestName, collectionId, page)
                }
            }.rethrowCancellation()
                .onSuccess {
                    collectionVideos = if (page == 1) it.items else (collectionVideos + it.items).distinctBy { video -> video.id }
                    collectionPage = page
                    collectionHasMore = it.hasMore
                    collectionLoadedKey = key
                }.onFailure { collectionError = it.message ?: tr("合集内容加载失败，请重试") }
            collectionLoading = false
        }
    }
    fun loadFollowings(page: Int = 1) {
        if (page > 1 && (followingLoading || !followingHasMore)) return
        followingJob?.cancel()
        val requestCookie = cookie
        followingLoading = true
        followingError = ""
        if (page == 1) followingUps = emptyList()
        followingJob = scope.launch {
            runCatching {
                val mid = profile?.mid?.takeIf { it > 0L }
                    ?: BiliApi.profile(requestCookie).also { if (cookie == requestCookie) profile = it }.mid
                BiliApi.followings(requestCookie, mid, page)
            }.rethrowCancellation()
                .onSuccess {
                    if (cookie == requestCookie) {
                        followingUps = if (page == 1) it.items else (followingUps + it.items).distinctBy { up -> up.mid }
                        followingPage = page
                        followingHasMore = it.hasMore
                        followingLoaded = true
                    }
                }
                .onFailure { if (cookie == requestCookie) followingError = it.message ?: tr("关注列表加载失败，请重试") }
            if (cookie == requestCookie) followingLoading = false
        }
    }
    LaunchedEffect(cookie) {
        profile = null
        followingJob?.cancel()
        followingUps = emptyList()
        followingPage = 1
        followingHasMore = false
        followingLoaded = false
        followingError = ""
        followingLoading = false
        if (cookie.isNotBlank()) refreshProfile()
        if (submittedQuery.isNotBlank()) search(submittedQuery, navigate = false)
    }
    LaunchedEffect(
        homeDisplayOptions.recommend, homeDisplayOptions.recommendSource,
        recommendationUps.map { it.mid }, cookie
    ) {
        if (homeDisplayOptions.recommend) {
            followingFeedOffset = ""
            selectedFeedPage = 0
            recommendPage = 0
            loadRecommendations()
        }
    }
    LaunchedEffect(navigation.current.key) {
        when (screen) {
            Screen.AUTHOR_VIDEOS -> {
                val entry = navigation.current
                if ((entry.authorMid > 0L || entry.video != null) && authorLoadedKey != entry.authorTargetKey()) {
                    loadAuthor(entry, if (authorLoadedKey.isBlank()) authorSubmittedQuery else "")
                }
            }
            Screen.COLLECTION_VIDEOS -> {
                val entry = navigation.current
                if (collectionLoadedKey != entry.collectionKey()) loadCollection(entry)
            }
            Screen.FAVORITES, Screen.WATCH_LATER ->
                if (libraryTarget != screen || (!libraryLoading && libraryVideos.isEmpty())) loadLibrary(screen)
            Screen.HISTORY -> loadHistory()
            Screen.PGC_HOME -> if (pgcItems.isEmpty() && !pgcLoading) loadPgc()
            Screen.FOLLOWINGS, Screen.RECOMMEND_SELECTION ->
                if (!followingLoaded && !followingLoading) loadFollowings()
            else -> Unit
        }
    }
    LaunchedEffect(authorMid, screen) {
        if (screen == Screen.AUTHOR_VIDEOS && authorMid > 0L && authorFaceMid != authorMid) {
            authorFaceMid = authorMid
            authorFace = ""
            authorFace = runCatching { BiliApi.authorFace(authorMid, cookie) }.getOrDefault("")
        }
    }
    LaunchedEffect(shortcutDialogVisible) {
        if (shortcutDialogVisible && authorFace.isBlank() && authorMid > 0L) {
            runCatching { BiliApi.authorFace(authorMid, cookie) }.getOrDefault("")
                .let { if (it.isNotBlank()) authorFace = it }
        }
    }
    LaunchedEffect(shortcutAuthor) {
        val target = shortcutAuthor ?: return@LaunchedEffect
        authorLoadedKey = ""
        authorCollectionsJob?.cancel()
        authorCollections = emptyList()
        authorCollectionsMid = 0L
        authorCollectionsError = ""
        authorCollectionsLoading = false
        authorScrollReset = true
        navigation = AppNavigation().root(Screen.PROFILE).push(
            Screen.AUTHOR_VIDEOS, authorMid = target.mid, authorName = target.name
        )
        onShortcutHandled()
    }
    LaunchedEffect(screen, controller) {
        if (screen == Screen.DETAIL) {
            if (keepAudioOnBack) keepAudioOnBack = false else controller?.pause()
        } else {
            keepAudioOnBack = false
            if (screen == Screen.PGC_PLAYER) controller?.pause()
        }
    }
    LaunchedEffect(showPgcTab, screen) {
        if (!showPgcTab && screen == Screen.PGC_HOME) navigateRoot(Screen.SEARCH)
    }
    BackHandler(enabled = navigation.entries.size > 1 || screen == Screen.PROFILE || screen == Screen.PGC_HOME) { back() }
    fun completeLogin(newCookie: String) {
        profileJob?.cancel()
        cookie = newCookie
        saveSession(context, newCookie)
        BiliApi.clearCache()
        navigateRoot(Screen.PROFILE)
    }
    fun logout() {
        searchJob?.cancel()
        profileJob?.cancel()
        libraryJob?.cancel()
        historyJob?.cancel()
        pgcJob?.cancel()
        authorJob?.cancel()
        authorCollectionsJob?.cancel()
        collectionJob?.cancel()
        followingJob?.cancel()
        audioJob?.cancel()
        recommendJob?.cancel()
        controller?.pause()
        controller?.clearMediaItems()
        context.stopService(Intent(context, AudioPlaybackService::class.java))
        cookie = ""
        saveSession(context, "")
        CookieManager.getInstance().removeAllCookies { CookieManager.getInstance().flush() }
        android.webkit.WebStorage.getInstance().deleteAllData()
        BiliApi.clearCache()
        videoActions.syncWatchLater(emptyList())
        profile = null
        libraryVideos = emptyList()
        libraryFolders = emptyList()
        libraryFolderId = 0L
        libraryTarget = null
        historyEntries = emptyList()
        historyError = ""
        historyLoading = false
        historyHasMore = false
        historyCursor = 0L to 0L
        pgcItems = emptyList()
        pgcError = ""
        pgcLoading = false
        pgcHasMore = false
        pgcPage = 1
        pgcSubmittedQuery = ""
        pgcText = ""
        authorVideos = emptyList()
        authorLoadedKey = ""
        authorMid = 0L
        authorFace = ""
        authorFaceMid = 0L
        shortcutDialogVisible = false
        authorCollections = emptyList()
        authorCollectionsMid = 0L
        authorCollectionsError = ""
        authorCollectionsLoading = false
        collectionVideos = emptyList()
        collectionLoadedKey = ""
        collectionError = ""
        collectionLoading = false
        authorSubmittedQuery = ""
        authorQuery = ""
        followingUps = emptyList()
        followingPage = 1
        followingHasMore = false
        followingLoaded = false
        followingError = ""
        followingLoading = false
        playingVideo = null
        isAudioLoading = false
        isLoading = false
        searchLoadingMore = false
        recommendVideos = emptyList()
        recommendPage = 0
        recommendError = ""
        recommendLoading = false
        followingFeedOffset = ""
        selectedFeedPage = 0
        navigateRoot(Screen.PROFILE)
    }
    fun playInBackground(video: VideoItem, page: Int, positionMs: Long, rate: Float, pages: List<VideoPage>? = null) {
        if (isAudioLoading) return
        isAudioLoading = true
        audioStatus = ""
        miniMinimized = false
        lightHandoff = false
        val origin = navigation.current.key
        val requestCookie = cookie
        audioJob = scope.launch {
            runCatching {
                val cached = DownloadStore.get(context).cachedPages(video.id)
                val resolved = pages?.takeIf { it.isNotEmpty() }
                    ?: runCatching { BiliApi.pages(video.id, requestCookie) }.rethrowCancellation()
                        .getOrElse { if (cached.isNotEmpty()) cached else throw it }
                AudioQueuePlan.fromPages(video, resolved, page).copy(position = positionMs, rate = rate)
            }.rethrowCancellation()
                .onSuccess { queue ->
                    if (navigation.current.key == origin && cookie == requestCookie) {
                        runCatching { startBackgroundPlayback(context, queue) }
                            .onSuccess {
                                lastAudioPage = page
                                lastAudioPosition = positionMs
                                lastAudioRate = rate
                                if (screen != Screen.AUDIO_PLAYER) navigation = navigation.push(Screen.AUDIO_PLAYER, video)
                            }
                            .onFailure { audioStatus = tr("后台播放启动失败，请重试") }
                    }
                }.onFailure { audioStatus = it.message ?: tr("音频地址获取失败，请重试") }
            isAudioLoading = false
        }
    }
    fun appendToBackgroundQueue(video: VideoItem, page: Int, pages: List<VideoPage>) {
        val queue = runCatching { AudioQueuePlan.fromPages(video, pages, page) }.getOrNull() ?: return
        runCatching {
            val token = AudioQueueStore.request(context, queue)
            val intent = Intent(context, AudioPlaybackService::class.java).apply {
                action = AudioPlaybackService.ACTION_APPEND
                putExtra(AudioPlaybackService.EXTRA_QUEUE_REQUEST, token)
                putExtra(AudioPlaybackService.EXTRA_TITLE, video.title)
                putExtra(AudioPlaybackService.EXTRA_AUTHOR, video.author)
            }
            ContextCompat.startForegroundService(context, intent)
            Toast.makeText(context, tr("已加入播放列表"), Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, tr("加入播放列表失败"), Toast.LENGTH_SHORT).show()
        }
    }
    Box(Modifier.fillMaxSize()) {
    stateHolder.SaveableStateProvider(navigation.current.key) {
        when (screen) {
            Screen.DOWNLOADS -> DownloadsScreen(onBack = ::back, onBeforeVideo = { controller?.pause() },
                autoBackgroundAudio = autoBackgroundAudio, onPlayAudio = { entry, position, rate ->
                runCatching {
                    val queue = AudioQueuePlan.fromPages(entry.video(), DownloadStore.get(context).cachedPages(entry.bvid), entry.page)
                        .copy(position = position, rate = rate)
                    startBackgroundPlayback(context, queue)
                    navigation = navigation.push(Screen.AUDIO_PLAYER, entry.video())
                }.onFailure { Toast.makeText(context, tr("本地音频暂时无法播放，请重试"), Toast.LENGTH_SHORT).show() }.isSuccess
            })
            Screen.LOGIN_WEB -> LoginWebScreen(onClose = ::back, onLoggedIn = ::completeLogin)
            Screen.FAVORITES, Screen.WATCH_LATER -> LibraryScreen(
                title = if (screen == Screen.FAVORITES) tr("收藏的视频") else tr("稍后再看"),
                videos = if (screen == Screen.WATCH_LATER) libraryVideos.filter { it.id in videoActions.watchLaterIds } else libraryVideos,
                isLoading = libraryLoading, errorText = libraryError,
                onBack = ::back, onOpenVideo = { navigation = navigation.push(Screen.DETAIL, it) },
                folders = if (screen == Screen.FAVORITES) libraryFolders else emptyList(),
                selectedFolderId = libraryFolderId,
                onSelectFolder = { loadLibrary(screen, folderId = it) },
                hasMore = libraryHasMore, onLoadMore = { loadLibrary(screen, libraryPage + 1) },
                onRetry = { loadLibrary(screen) }, showCovers = homeDisplayOptions.covers, actions = videoActions)
            Screen.HISTORY -> HistoryScreen(
                items = historyEntries, isLoading = historyLoading, errorText = historyError,
                hasMore = historyHasMore, showCovers = homeDisplayOptions.covers,
                onBack = ::back,
                onOpenEntry = { entry ->
                    navigation = navigation.push(
                        Screen.DETAIL, entry.video,
                        startPage = entry.page,
                        startPositionMs = if (entry.finished) 0L else entry.progressSeconds * 1000L
                    )
                },
                onLoadMore = { loadHistory(nextPage = true) },
                onRetry = { loadHistory() }, actions = videoActions)
            Screen.AUTHOR_VIDEOS -> AuthorVideosScreen(
                title = authorName.ifBlank { tr("UP 主视频") }, videos = authorVideos,
                isLoading = authorLoading, errorText = authorError, onBack = ::back,
                onOpenVideo = { navigation = navigation.push(Screen.DETAIL, it) },
                query = authorQuery, onQueryChanged = { authorQuery = it },
                onSearch = { loadAuthor(navigation.current, authorQuery) },
                hasMore = authorHasMore,
                onLoadMore = { loadAuthor(navigation.current, authorSubmittedQuery, authorPage + 1) },
                showCovers = homeDisplayOptions.covers,
                canPin = authorMid > 0L && authorName.isNotBlank(),
                onPinShortcut = {
                    shortcutIconStyle = loadShortcutIconStyle(context, authorMid)
                    if (shortcutIconStyle == ShortcutIconStyle.AVATAR && authorFace.isBlank()) {
                        shortcutIconStyle = ShortcutIconStyle.DEFAULT
                    }
                    shortcutDialogVisible = true
                },
                resetScrollToTop = authorScrollReset,
                onResetScrollHandled = { authorScrollReset = false },
                collections = authorCollections, collectionsLoading = authorCollectionsLoading,
                collectionsError = authorCollectionsError,
                onRetryCollections = { loadAuthorCollections(authorMid) },
                onOpenCollection = { collection ->
                    navigation = navigation.push(
                        Screen.COLLECTION_VIDEOS, authorMid = authorMid, authorName = authorName,
                        collectionId = collection.id, collectionKind = collection.kind.id,
                        collectionName = collection.name, collectionCount = collection.count
                    )
                }, actions = videoActions)
            Screen.COLLECTION_VIDEOS -> CollectionVideosScreen(
                title = navigation.current.collectionName.ifBlank { tr("合集") },
                kindLabel = CollectionKind.fromId(navigation.current.collectionKind)?.label.orEmpty(),
                count = navigation.current.collectionCount,
                videos = collectionVideos, isLoading = collectionLoading, errorText = collectionError,
                hasMore = collectionHasMore, onBack = ::back,
                onOpenVideo = { navigation = navigation.push(Screen.DETAIL, it) },
                onLoadMore = { loadCollection(navigation.current, collectionPage + 1) },
                onRetry = { loadCollection(navigation.current) },
                showCovers = homeDisplayOptions.covers, actions = videoActions)
            Screen.FOLLOWINGS -> FollowingScreen(
                items = followingUps, isLoading = followingLoading, errorText = followingError,
                hasMore = followingHasMore, onBack = ::back,
                onOpenUp = { up -> navigation = navigation.push(Screen.AUTHOR_VIDEOS, authorMid = up.mid, authorName = up.name) },
                onLoadMore = { loadFollowings(followingPage + 1) },
                onRetry = { loadFollowings(if (followingUps.isEmpty()) 1 else followingPage + 1) })
            Screen.RECOMMEND_SELECTION -> RecommendationSelectionScreen(
                selected = recommendationUps, ups = followingUps, isLoading = followingLoading,
                errorText = followingError, hasMore = followingHasMore, onBack = ::back,
                onSave = { ups ->
                    recommendationUps = ups
                    saveRecommendationUps(context, ups)
                    back()
                },
                onLoadMore = { loadFollowings(followingPage + 1) },
                onRetry = { loadFollowings(if (followingUps.isEmpty()) 1 else followingPage + 1) })
            Screen.SHORTCUT_MANAGER -> ShortcutManagerRoute(cookie = cookie, onBack = ::back)
            Screen.SETTINGS -> SettingsScreen(
                theme = theme, onThemeChanged = onThemeChanged,
                homeDisplayOptions = homeDisplayOptions, onHomeDisplayOptionsChanged = {
                    homeDisplayOptions = it
                    saveHomeDisplayOptions(context, it)
                },
                recommendationUpsCount = recommendationUps.size,
                onOpenRecommendationUps = { navigation = navigation.push(Screen.RECOMMEND_SELECTION) },
                onOpenShortcutManager = { navigation = navigation.push(Screen.SHORTCUT_MANAGER) },
                launcherIcon = launcherIcon,
                onLauncherIconChanged = { option ->
                    if (option != launcherIcon) {
                        launcherIcon = option
                        saveLauncherIconStyle(context, option)
                        (context as? MainActivity)?.pendingLauncherIcon = option
                        Toast.makeText(context, tr("已选择「%s」图标，返回桌面后生效", tr(option.label)), Toast.LENGTH_SHORT).show()
                    }
                },
                autoBackgroundAudio = autoBackgroundAudio, onAutoBackgroundAudioChanged = {
                    autoBackgroundAudio = it
                    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit().putBoolean("auto_background_audio", it).apply()
                },
                defaultQuality = defaultQuality, onDefaultQualityChanged = { qn ->
                    defaultQuality = qn
                    saveDefaultQuality(context, qn)
                },
                showPgcTab = showPgcTab, onShowPgcTabChanged = { show ->
                    showPgcTab = show
                    saveShowPgcTab(context, show)
                },
                continueVideoInBackground = continueVideoInBackground, onBack = ::back,
                onContinueVideoInBackgroundChanged = {
                    continueVideoInBackground = it
                    saveContinueVideoInBackground(context, it)
                },
                quickAction = videoActions.quickAction, onQuickActionChanged = { videoActions.updateQuickAction(it) })
            Screen.PGC_DETAIL -> PgcDetailScreen(
                seasonId = navigation.current.pgcSeasonId,
                fallbackTitle = navigation.current.pgcTitle,
                cookie = cookie,
                onBack = ::back,
                onOpenEpisode = { season, episode ->
                    navigation = navigation.push(
                        Screen.PGC_PLAYER,
                        pgcSeasonId = season.seasonId,
                        pgcEpisodeId = episode.epId,
                        pgcCid = episode.cid,
                        pgcTitle = season.title,
                        pgcEpisodeTitle = pgcEpisodeLabel(episode)
                    )
                })
            Screen.PGC_PLAYER -> PgcPlayerScreen(
                seasonTitle = navigation.current.pgcTitle,
                seasonId = navigation.current.pgcSeasonId,
                episodeId = navigation.current.pgcEpisodeId,
                episodeCid = navigation.current.pgcCid,
                episodeTitle = navigation.current.pgcEpisodeTitle,
                cookie = cookie,
                defaultQuality = defaultQuality,
                onBack = ::back)
            Screen.DETAIL -> navigation.current.video?.let { video ->
                DetailScreen(video = video, cookie = cookie, onBack = ::back,
                    audioResume = audioResume[navigation.current.key],
                    startPage = navigation.current.startPage,
                    startPositionMs = navigation.current.startPositionMs,
                    onPlayInBackground = { page, position, rate, pageItems -> playInBackground(video, page, position, rate, pageItems) },
                    autoBackgroundAudio = autoBackgroundAudio,
                    onAutoPlayInBackground = { page, position, rate, pageItems ->
                        runCatching {
                            val queue = AudioQueuePlan.fromPages(video, pageItems, page).copy(position = position, rate = rate)
                            startBackgroundPlayback(context, queue)
                            lastAudioPage = page; lastAudioPosition = position; lastAudioRate = rate
                            // 自动转换只接续声音，不进入后台播放界面；返回应用时交还视频。
                            lightHandoff = true
                        }.onFailure { audioStatus = tr("自动转为听视频失败，可手动点击后台听视频重试") }.isSuccess
                    },
                    onOpenAuthor = { navigation = navigation.push(Screen.AUTHOR_VIDEOS, video) },
                    onOpenDownloads = { navigation = navigation.push(Screen.DOWNLOADS) },
                    continueVideoInBackground = continueVideoInBackground,
                    isAudioLoading = isAudioLoading, audioStatus = audioStatus,
                    defaultQuality = defaultQuality,
                    canAppendToQueue = playingVideo != null,
                    onAppendToQueue = { page, pageItems -> appendToBackgroundQueue(video, page, pageItems) },
                    audioPlaying = audioPlaying)
            }
            Screen.AUDIO_PLAYER -> {
                val video = playingVideo ?: navigation.current.video
                if (video != null) AudioPlayerScreen(video, controller, ::back,
                    onContinueVideo = ::continueVideoPlayback,
                    isPreparing = isAudioLoading, preparationError = audioStatus,
                    onRetry = { playInBackground(video, lastAudioPage, lastAudioPosition, lastAudioRate) })
                else Column(Modifier.padding(20.dp)) {
                    Text(tr("当前没有播放内容"), color = Muted)
                    TextButton(onClick = ::back) { Text(tr("返回")) }
                }
            }
            else -> AppScaffold(
                selected = screen, isLoggedIn = isLoggedIn,
                onNavigate = ::navigateRoot,
                onSearch = ::search, onLoadMore = { search(submittedQuery, searchPage + 1) },
                onOpenVideo = { navigation = navigation.push(Screen.DETAIL, it) },
                videoActions = videoActions,
                videos = videos, searchText = searchText, onSearchTextChanged = { searchText = it; if (it.isBlank()) search("") },
                submittedQuery = submittedQuery, dashboardCookie = cookie, homeDisplayOptions = homeDisplayOptions,
                recommendVideos = recommendVideos, recommendLoading = recommendLoading, recommendError = recommendError,
                onRefreshRecommendations = { loadRecommendations(refresh = true) },
                isLoading = isLoading, isLoadingMore = searchLoadingMore,
                hasMore = searchHasMore, errorText = errorText,
                onLogin = { navigation = navigation.push(Screen.LOGIN_WEB) },
                onShowLoginDialog = { showLoginDialog = true },
                profile = profile, profileError = profileError, onRefreshProfile = ::refreshProfile,
                onLogout = ::logout, onOpenLibrary = ::openLibrary,
                onOpenSettings = { navigation = navigation.push(Screen.SETTINGS) },
                onOpenDownloads = { navigation = navigation.push(Screen.DOWNLOADS) },
                onOpenFollowings = { navigation = navigation.push(Screen.FOLLOWINGS) },
                onOpenHistory = { navigation = navigation.push(Screen.HISTORY) },
                showPgcTab = showPgcTab,
                pgcType = pgcType, pgcItems = pgcItems, pgcLoading = pgcLoading, pgcError = pgcError,
                pgcHasMore = pgcHasMore, pgcText = pgcText, pgcSubmittedQuery = pgcSubmittedQuery,
                onPgcTextChanged = { pgcText = it },
                onPgcSearch = ::searchPgc,
                onPgcClear = {
                    pgcText = ""
                    pgcSubmittedQuery = ""
                    loadPgc(1)
                },
                onPgcTypeChanged = { type ->
                    if (type != pgcType) {
                        pgcType = type
                        pgcSubmittedQuery = ""
                        pgcText = ""
                        loadPgc(1)
                    }
                },
                onOpenPgc = { item ->
                    navigation = navigation.push(
                        Screen.PGC_DETAIL,
                        pgcSeasonId = item.seasonId,
                        pgcTitle = item.title
                    )
                },
                onPgcLoadMore = { loadPgc(pgcPage + 1) },
                onPgcRetry = { loadPgc(if (pgcItems.isEmpty()) 1 else pgcPage) })
        }
    }
        val miniVideo = playingVideo
        val showMiniPlayer = LightAudioPolicy.shouldShowMiniPlayer(miniVideo != null, screen == Screen.AUDIO_PLAYER, lightHandoff)
        if (showMiniPlayer && miniVideo != null) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val navBottomPx = with(density) {
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx()
                }
                val miniWidthPx = with(density) { (if (miniMinimized) 54.dp else 308.dp).toPx() }
                val miniHeightPx = with(density) { (if (miniMinimized) 54.dp else 64.dp).toPx() }
                val marginPx = with(density) { 8.dp.toPx() }
                val isRoot = screen == Screen.SEARCH || screen == Screen.PROFILE || screen == Screen.PGC_HOME
                val rootBottomPx = with(density) { (if (isRoot) 78.dp else 12.dp).toPx() }
                val defaultX = constraints.maxWidth - miniWidthPx - with(density) { 14.dp.toPx() }
                val defaultY = constraints.maxHeight - miniHeightPx - navBottomPx - rootBottomPx
                MiniPlayerOverlay(
                    video = miniVideo,
                    isPlaying = audioPlaying,
                    minimized = miniMinimized,
                    initialX = miniX,
                    initialY = miniY,
                    defaultX = defaultX,
                    defaultY = defaultY,
                    widthPx = miniWidthPx,
                    heightPx = miniHeightPx,
                    viewportWidth = constraints.maxWidth.toFloat(),
                    viewportHeight = constraints.maxHeight.toFloat() - navBottomPx,
                    marginPx = marginPx,
                    bottomReservePx = 0f,
                    onPositionChanged = { x, y -> miniX = x; miniY = y },
                    onClick = { navigation = navigation.push(Screen.AUDIO_PLAYER, miniVideo) },
                    onToggle = { controller?.let { if (it.isPlaying) it.pause() else playAudio(it) } },
                    onContinueVideo = ::continueVideoPlayback,
                    onMinimize = { miniMinimized = true },
                    onClose = ::stopBackgroundAudio,
                    onExpand = { miniMinimized = false }
                )
            }
        }
    }
    VideoActionDialogHost(videoActions)
    if (showLoginDialog) LoginDialog(
        onDismiss = { showLoginDialog = false },
        onOpenWebLogin = {
            showLoginDialog = false
            navigation = navigation.push(Screen.LOGIN_WEB)
        })
    if (shortcutDialogVisible) AuthorShortcutDialog(
        authorName = authorName,
        avatarUrl = authorFace,
        selected = shortcutIconStyle,
        saving = shortcutSaving,
        title = tr("桌面快捷方式"),
        confirmLabel = tr("添加"),
        onSelect = { shortcutIconStyle = it },
        onDismiss = { if (!shortcutSaving) shortcutDialogVisible = false },
        onConfirm = {
            val activity = context.findActivity()
            if (activity == null) {
                Toast.makeText(context, tr("当前桌面无法添加快捷方式"), Toast.LENGTH_SHORT).show()
                shortcutDialogVisible = false
            } else {
                val requestedStyle = shortcutIconStyle
                shortcutSaving = true
                scope.launch {
                    val avatar = if (requestedStyle == ShortcutIconStyle.AVATAR) {
                        runCatching { loadCoverBitmap(context, authorFace, 256) }.getOrNull()
                    } else null
                    val effectiveStyle =
                        if (requestedStyle == ShortcutIconStyle.AVATAR && avatar == null) ShortcutIconStyle.DEFAULT
                        else requestedStyle
                    val result = pinAuthorShortcut(activity, authorMid, authorName, effectiveStyle, avatar)
                    if (result == PinShortcutResult.REQUESTED || result == PinShortcutResult.UPDATED) {
                        saveShortcutIconStyle(context, authorMid, effectiveStyle)
                    }
                    shortcutSaving = false
                    shortcutDialogVisible = false
                    val message = when {
                        requestedStyle == ShortcutIconStyle.AVATAR && avatar == null ->
                            tr("头像加载失败，已使用默认图标")
                        result == PinShortcutResult.REQUESTED -> tr("已发送添加到桌面的请求")
                        result == PinShortcutResult.UPDATED -> tr("已请求更新桌面图标；若未变化，请移除后重新添加")
                        result == PinShortcutResult.ALREADY_PINNED -> tr("该 UP 主已在桌面")
                        else -> tr("当前桌面无法添加快捷方式")
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        })
}

@Composable
private fun AppScaffold(
    selected: Screen,
    isLoggedIn: Boolean,
    onNavigate: (Screen) -> Unit,
    onSearch: (String) -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    videoActions: VideoActionState,
    videos: List<VideoItem>,
    searchText: String,
    onSearchTextChanged: (String) -> Unit,
    submittedQuery: String,
    dashboardCookie: String,
    homeDisplayOptions: HomeDisplayOptions,
    recommendVideos: List<VideoItem>,
    recommendLoading: Boolean,
    recommendError: String,
    onRefreshRecommendations: () -> Unit,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorText: String,
    onLogin: () -> Unit,
    onShowLoginDialog: () -> Unit,
    profile: UserProfile?,
    profileError: String,
    onRefreshProfile: () -> Unit,
    onLogout: () -> Unit,
    onOpenLibrary: (Screen) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFollowings: () -> Unit,
    onOpenHistory: () -> Unit,
    showPgcTab: Boolean,
    pgcType: Int,
    pgcItems: List<PgcItem>,
    pgcLoading: Boolean,
    pgcError: String,
    pgcHasMore: Boolean,
    pgcText: String,
    pgcSubmittedQuery: String,
    onPgcTextChanged: (String) -> Unit,
    onPgcSearch: () -> Unit,
    onPgcClear: () -> Unit,
    onPgcTypeChanged: (Int) -> Unit,
    onOpenPgc: (PgcItem) -> Unit,
    onPgcLoadMore: () -> Unit,
    onPgcRetry: () -> Unit
) {
    Scaffold(
        containerColor = Canvas,
        bottomBar = {
            BottomNav(selected = selected, showPgcTab = showPgcTab, onNavigate = onNavigate)
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selected) {
                Screen.SEARCH -> SearchScreen(
                    submittedQuery = submittedQuery, dashboardCookie = dashboardCookie, homeDisplayOptions = homeDisplayOptions,
                    recommendVideos = recommendVideos, recommendLoading = recommendLoading, recommendError = recommendError,
                    onRefreshRecommendations = onRefreshRecommendations,
                    onOpenWatchLater = { onOpenLibrary(Screen.WATCH_LATER) }, onLogin = onLogin,
                    videoActions = videoActions,
                    text = searchText,
                    onTextChanged = onSearchTextChanged,
                    onSearch = onSearch,
                    onLoadMore = onLoadMore,
                    onOpenVideo = onOpenVideo,
                    videos = videos,
                    isLoading = isLoading,
                    isLoadingMore = isLoadingMore,
                    hasMore = hasMore,
                    errorText = errorText
                )
                Screen.PGC_HOME -> PgcHomeScreen(
                    seasonType = pgcType, items = pgcItems, isLoading = pgcLoading,
                    errorText = pgcError, hasMore = pgcHasMore, text = pgcText,
                    submittedQuery = pgcSubmittedQuery,
                    onTextChanged = onPgcTextChanged, onSearch = onPgcSearch,
                    onClearSearch = onPgcClear, onTypeChanged = onPgcTypeChanged,
                    onOpenItem = onOpenPgc, onLoadMore = onPgcLoadMore, onRetry = onPgcRetry
                )
                Screen.PROFILE -> ProfileScreen(
                    isLoggedIn = isLoggedIn,
                    profile = profile,
                    profileError = profileError,
                    onLogin = onLogin,
                    onShowLoginDialog = onShowLoginDialog,
                    onRefresh = onRefreshProfile,
                    onLogout = onLogout,
                    onOpenLibrary = onOpenLibrary,
                    onOpenSettings = onOpenSettings,
                    onOpenDownloads = onOpenDownloads,
                    onOpenFollowings = onOpenFollowings,
                    onOpenHistory = onOpenHistory
                )
                else -> Unit
            }
        }
    }
}

@Composable
internal fun RetryMessage(message: String, onRetry: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr(message), color = Warning, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = onRetry) { Icon(Icons.Default.Refresh, contentDescription = tr("重试"), tint = Signal) }
    }
}

@Composable
internal fun LoadMoreButton(isLoading: Boolean, onLoadMore: () -> Unit) {
    OutlinedButton(onClick = onLoadMore, enabled = !isLoading,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (isLoading) CircularProgressIndicator(Modifier.size(18.dp), color = Signal, strokeWidth = 2.dp)
        else Text(tr("加载更多"), color = Ink)
    }
}

@Composable
private fun Header(title: String, action: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).background(Signal, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, color = Ink)
        }
        action?.invoke()
    }
}


@Composable
private fun LoginStrip(onLogin: () -> Unit) {
    Surface(
        color = SignalSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onLogin)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Signal, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("登录你的哔哩哔哩账号"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Text(tr("同步关注、收藏和个人信息"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Default.Login, contentDescription = tr("登录"), tint = Signal, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun VideoCard(index: Int, video: VideoItem, showCover: Boolean = false, actions: VideoActionState? = null, onClick: () -> Unit) {
    val withCover = showCover && video.cover.isNotBlank()
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(if (withCover) 10.dp else 14.dp), verticalAlignment = Alignment.Top) {
            if (withCover) {
                VideoCover(video.cover, Modifier.width(112.dp).aspectRatio(16f / 9f))
                Spacer(Modifier.width(12.dp))
            } else {
                Text(String.format(Locale.CHINA, "%02d", index), color = Dim, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(30.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(video.title, color = Ink, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!withCover && video.description.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    Text(video.description, color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(if (withCover) 6.dp else 10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(video.tag, color = Signal, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(10.dp))
                    Text(video.author, color = Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (withCover) Modifier.weight(1f) else Modifier)
                    if (!withCover) {
                        Spacer(Modifier.width(10.dp))
                        Text(tr("%s 播放", video.views), color = Dim, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(10.dp))
                        Text(video.duration, color = Dim, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (withCover) {
                    Spacer(Modifier.height(4.dp))
                    Text(tr("%s 播放 · %s", video.views, video.duration), color = Dim, style = MaterialTheme.typography.labelMedium)
                }
            }
            if (actions != null) {
                Spacer(Modifier.width(4.dp))
                VideoRowActionButtons(video, actions)
            }
        }
    }
}

@Composable
private fun SearchScreen(
    submittedQuery: String,
    dashboardCookie: String,
    homeDisplayOptions: HomeDisplayOptions,
    recommendVideos: List<VideoItem>,
    recommendLoading: Boolean,
    recommendError: String,
    onRefreshRecommendations: () -> Unit,
    onOpenWatchLater: () -> Unit,
    onLogin: () -> Unit,
    videoActions: VideoActionState,
    text: String,
    onTextChanged: (String) -> Unit,
    onSearch: (String) -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    videos: List<VideoItem>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorText: String
) {
    val focusManager = LocalFocusManager.current
    val showCovers = homeDisplayOptions.covers
    Column(Modifier.fillMaxSize()) {
        Header(tr("搜索"))
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChanged,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(tr("搜索视频标题、UP 主或关键词"), color = Dim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
                trailingIcon = { if (text.isNotEmpty()) IconButton(onClick = { focusManager.clearFocus(); onSearch("") }) {
                    Icon(Icons.Default.Close, contentDescription = tr("清空搜索，返回概览"), tint = Muted)
                } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); onSearch(text) }),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Signal,
                    unfocusedBorderColor = Line,
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    cursorColor = Signal
                ),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = { focusManager.clearFocus(); onSearch(text) }) {
                Icon(Icons.Default.Search, contentDescription = tr("开始搜索"), tint = Signal)
            }
        }
        if (submittedQuery.isBlank()) {
            if (homeDisplayOptions.recommend) {
                RecommendationFeed(
                    videos = recommendVideos, isLoading = recommendLoading, errorText = recommendError,
                    showCovers = homeDisplayOptions.covers, source = homeDisplayOptions.recommendSource,
                    onRefresh = onRefreshRecommendations, onOpenVideo = onOpenVideo, actions = videoActions
                )
            } else {
                UsageDashboard(dashboardCookie, homeDisplayOptions, videoActions, onOpenVideo, onOpenWatchLater, onLogin)
            }
        } else if (isLoading) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在查找文字结果…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("“%s” 的结果", submittedQuery), style = MaterialTheme.typography.titleLarge, color = Ink,
                    modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(10.dp))
                Text(tr("%d 条", videos.size), color = Signal, style = MaterialTheme.typography.labelMedium)
            }
            if (errorText.isNotBlank()) {
                Text(errorText, color = Warning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp))
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, showCover = showCovers, actions = videoActions, onClick = { onOpenVideo(video) })
                }
                if (videos.isNotEmpty() && hasMore) {
                    item {
                        OutlinedButton(
                            onClick = onLoadMore,
                            enabled = !isLoadingMore,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                            border = BorderStroke(1.dp, Line),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            if (isLoadingMore) {
                                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr("正在加载下一页…"), color = Muted)
                            } else {
                                Text(tr("加载下一页"), color = Ink)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    title: String,
    videos: List<VideoItem>,
    isLoading: Boolean,
    errorText: String,
    onBack: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    folders: List<FavoriteFolder>,
    selectedFolderId: Long,
    onSelectFolder: (Long) -> Unit,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    showCovers: Boolean,
    actions: VideoActionState? = null
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Divider(color = Line)
        if (folders.isNotEmpty()) LazyRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(folders, key = { it.id }) { folder ->
                TextButton(onClick = { onSelectFolder(folder.id) }) {
                    Text(folder.title, color = if (folder.id == selectedFolderId) Signal else Muted, maxLines = 1)
                }
            }
        }
        when {
            isLoading && videos.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, showCover = showCovers, actions = actions, onClick = { onOpenVideo(video) })
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun AuthorVideosScreen(
    title: String,
    videos: List<VideoItem>,
    isLoading: Boolean,
    errorText: String,
    onBack: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    query: String,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
    showCovers: Boolean,
    canPin: Boolean,
    onPinShortcut: () -> Unit,
    resetScrollToTop: Boolean,
    onResetScrollHandled: () -> Unit,
    collections: List<AuthorCollection>,
    collectionsLoading: Boolean,
    collectionsError: String,
    onRetryCollections: () -> Unit,
    onOpenCollection: (AuthorCollection) -> Unit,
    actions: VideoActionState? = null
) {
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    LaunchedEffect(resetScrollToTop) {
        if (resetScrollToTop) {
            listState.scrollToItem(0)
            onResetScrollHandled()
        }
    }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onPinShortcut, enabled = canPin) {
                Icon(Icons.AutoMirrored.Filled.AddToHomeScreen, contentDescription = tr("添加到桌面"),
                    tint = if (canPin) Signal else Dim)
            }
        }
        Divider(color = Line)
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(tr("搜索该 UP 主的视频"), color = Dim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); onSearch() }),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Signal,
                    unfocusedBorderColor = Line,
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    cursorColor = Signal
                ),
                shape = RoundedCornerShape(8.dp)
            )
            IconButton(onClick = { focusManager.clearFocus(); onSearch() }) {
                Icon(Icons.Default.Search, contentDescription = tr("搜索 UP 主视频"), tint = Signal)
            }
        }
        when {
            isLoading && videos.isEmpty() -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载 UP 主视频…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                if (collections.isNotEmpty()) item(key = "collections") {
                    Column(Modifier.padding(bottom = 10.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("合集和系列"), color = Ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Text(tr("%d 个", collections.size), color = Signal, style = MaterialTheme.typography.labelMedium)
                        }
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(collections, key = { "${it.kind.id}:${it.id}" }) { collection ->
                                CollectionCard(collection, showCover = showCovers, onClick = { onOpenCollection(collection) })
                            }
                        }
                    }
                } else if (collectionsLoading) item(key = "collections_loading") {
                    Text(tr("正在加载合集和系列…"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                } else if (collectionsError.isNotBlank()) item(key = "collections_error") {
                    RetryMessage(collectionsError, onRetryCollections)
                }
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onSearch) }
                if (videos.isEmpty() && errorText.isBlank()) item {
                    Text(if (query.isBlank()) tr("暂无视频") else tr("没有匹配的视频"), color = Muted,
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                }
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, showCover = showCovers, actions = actions, onClick = { onOpenVideo(video) })
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun CollectionCard(collection: AuthorCollection, showCover: Boolean, onClick: () -> Unit) {
    val withCover = showCover && collection.cover.isNotBlank()
    Surface(
        modifier = Modifier.width(190.dp).clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line)
    ) {
        Column {
            if (withCover) {
                VideoCover(collection.cover, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
            }
            Column(Modifier.padding(12.dp)) {
                Text(tr(collection.kind.label), color = Signal, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Text(collection.name, color = Ink, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text(if (collection.count > 0) tr("%d 个视频", collection.count) else tr("查看内容"),
                    color = Dim, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    isLoggedIn: Boolean,
    profile: UserProfile?,
    profileError: String,
    onLogin: () -> Unit,
    onShowLoginDialog: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenLibrary: (Screen) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFollowings: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { Header(tr("个人"), action = { IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = tr("刷新"), tint = Muted) } }) }
        if (!isLoggedIn) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(30.dp))
                    Text(tr("把你的哔哩哔哩"), style = MaterialTheme.typography.headlineLarge, color = Ink)
                    Text(tr("带进一个更安静的界面。"), style = MaterialTheme.typography.headlineLarge, color = Signal)
                    Spacer(Modifier.height(14.dp))
                    Text(tr("使用原账号网页登录，个人信息、关注和收藏会通过会话同步。"), color = Muted, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(28.dp))
                    Button(onClick = onLogin, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = OnSignal), shape = RoundedCornerShape(7.dp)) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("使用哔哩哔哩账号登录"))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onShowLoginDialog, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(7.dp)) {
                        Text(tr("登录说明"), color = Muted)
                    }
                    Spacer(Modifier.height(32.dp))
                    InfoLine(tr("账号会话"), tr("只保存在本机"))
                    InfoLine(tr("视频展示"), tr("文字列表，可在设置中显示封面"))
                    InfoLine(tr("播放方式"), tr("点击后打开原视频"))
                    ProfileAction(tr("设置"), tr("颜色主题与播放设置"), Icons.Default.Settings, onOpenSettings)
                    ProfileAction(tr("下载缓存"), tr("离线播放视频或音频"), Icons.Default.Download, onOpenDownloads)
                }
            }
        } else {
            val data = profile ?: UserProfile(0L, tr("已登录用户"), -1, -1, -1, "—")
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(62.dp).background(Signal, RoundedCornerShape(31.dp)), contentAlignment = Alignment.Center) {
                            Text(data.name.take(1), color = OnSignal, style = MaterialTheme.typography.headlineSmall)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(data.name, color = Ink, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (data.level >= 0) "Lv.${data.level}" else "—", color = Signal, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Surface(color = Panel, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat(tr("关注"), if (data.following >= 0) data.following.toString() else "—")
                            Stat(tr("粉丝"), if (data.followers >= 0) formatCount(data.followers) else "—")
                            Stat(tr("硬币"), data.coins)
                        }
                    }
                    if (profileError.isNotBlank()) RetryMessage(profileError, onRefresh)
                    Spacer(Modifier.height(22.dp))
                    Text(tr("我的空间"), color = Ink, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    ProfileAction(tr("我的关注"), tr("查看关注的 UP 主和他们的投稿分类"), Icons.Default.Person, onOpenFollowings)
                    ProfileAction(tr("观看历史"), tr("继续上次没看完的视频"), Icons.Default.History, onOpenHistory)
                    ProfileAction(tr("收藏的视频"), tr("在这里继续阅读标题"), Icons.Default.BookmarkBorder) { onOpenLibrary(Screen.FAVORITES) }
                    ProfileAction(tr("稍后再看"), tr("保留想看的内容"), Icons.Default.PlayArrow) { onOpenLibrary(Screen.WATCH_LATER) }
                    ProfileAction(tr("下载缓存"), tr("离线播放视频或音频"), Icons.Default.Download, onOpenDownloads)
                    ProfileAction(tr("设置"), tr("颜色主题与播放设置"), Icons.Default.Settings, onOpenSettings)
                    ProfileAction(tr("账号设置"), tr("通过哔哩哔哩官方页面管理"), Icons.Default.Launch) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://account.bilibili.com/account/home"))) }
                            .onFailure { Toast.makeText(context, tr("无法打开浏览器"), Toast.LENGTH_SHORT).show() }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onLogout) {
                        Text(tr("退出当前账号"), color = Muted)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
    }
}

@Composable
private fun SettingsScreen(
    theme: AppTheme,
    onThemeChanged: (AppTheme) -> Unit,
    homeDisplayOptions: HomeDisplayOptions,
    onHomeDisplayOptionsChanged: (HomeDisplayOptions) -> Unit,
    recommendationUpsCount: Int,
    onOpenRecommendationUps: () -> Unit,
    onOpenShortcutManager: () -> Unit,
    launcherIcon: LauncherIconStyle,
    onLauncherIconChanged: (LauncherIconStyle) -> Unit,
    continueVideoInBackground: Boolean,
    autoBackgroundAudio: Boolean,
    onAutoBackgroundAudioChanged: (Boolean) -> Unit,
    defaultQuality: Int,
    onDefaultQualityChanged: (Int) -> Unit,
    showPgcTab: Boolean,
    onShowPgcTabChanged: (Boolean) -> Unit,
    quickAction: QuickVideoAction,
    onQuickActionChanged: (QuickVideoAction) -> Unit,
    onBack: () -> Unit,
    onContinueVideoInBackgroundChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(tr("设置"), color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Divider(color = Line)
        LazyColumn(Modifier.fillMaxSize().selectableGroup(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
            item {
                HomeDisplaySettings(homeDisplayOptions, recommendationUpsCount, onOpenRecommendationUps,
                    onHomeDisplayOptionsChanged, quickAction, onQuickActionChanged)
                Spacer(Modifier.height(20.dp))
                Divider(color = Line)
                Spacer(Modifier.height(22.dp))
            }
            item {
                Text(tr("颜色主题"), color = Signal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
            }
            items(AppTheme.entries) { option ->
                Row(Modifier.fillMaxWidth().selectable(selected = theme == option,
                    role = Role.RadioButton, onClick = { onThemeChanged(option) }).padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = option.colors.canvas, shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, option.colors.line), modifier = Modifier.size(42.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(color = option.colors.signal, shape = RoundedCornerShape(50), modifier = Modifier.size(20.dp)) {}
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(tr(option.label), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    RadioButton(selected = theme == option, onClick = null)
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Divider(color = Line)
                Spacer(Modifier.height(22.dp))
                Text(tr("界面语言"), color = Signal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(tr("切换后整个应用界面立即使用所选语言。"),
                    color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                AppLanguage.entries.forEach { option ->
                    Row(Modifier.fillMaxWidth().selectable(selected = appLanguage == option,
                        role = Role.RadioButton, onClick = { setAppLanguage(context, option) })
                        .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(option.label, color = Ink, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f))
                        RadioButton(selected = appLanguage == option, onClick = null)
                    }
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Divider(color = Line)
                Spacer(Modifier.height(22.dp))
                Text(tr("底部导航"), color = Signal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("显示影视页"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text(tr("在底部导航显示番剧和电影入口。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = showPgcTab, onCheckedChange = onShowPgcTabChanged)
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Divider(color = Line)
                Spacer(Modifier.height(22.dp))
                LauncherIconSettings(launcherIcon, onLauncherIconChanged)
                Spacer(Modifier.height(18.dp))
                Text(tr("UP 主桌面图标"), color = Signal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(tr("查看已添加到桌面的 UP 主，并更换快捷方式图标。"),
                    color = Muted, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth()
                    .clickable(onClick = onOpenShortcutManager)
                    .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("管理桌面图标"), color = Ink, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    Text(tr("管理"), color = Signal, style = MaterialTheme.typography.labelLarge)
                }
            }
            item {
                Spacer(Modifier.height(20.dp))
                Divider(color = Line)
                Spacer(Modifier.height(22.dp))
                Text(tr("普通视频播放"), color = Signal, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(tr("默认播放画质"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(tr("进入视频时使用该画质，可在播放器设置中临时调整；4K 需要账号和视频支持。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playerQualities, key = { it.qn }) { option ->
                        OutlinedButton(
                            onClick = { onDefaultQualityChanged(option.qn) },
                            border = BorderStroke(1.dp, if (defaultQuality == option.qn) Signal else Line),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(tr(option.label), color = if (defaultQuality == option.qn) Signal else Muted,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("退到后台自动听视频"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text(tr("切出应用或息屏时立即接续声音，只在后台播声音，不进入后台播放界面；返回应用会自动回到视频。需要选集、区间等请点详情页的“后台听视频”。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = autoBackgroundAudio, onCheckedChange = onAutoBackgroundAudioChanged)
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("离开应用后继续播放"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(5.dp))
                        Text(tr("普通视频进入后台时保持视频和声音播放；关闭后进入后台会暂停。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = continueVideoInBackground, enabled = !autoBackgroundAudio, onCheckedChange = onContinueVideoInBackgroundChanged)
                }
                if (autoBackgroundAudio) Text(tr("已启用自动听视频，上方选项优先于普通视频后台播放。"), color = Signal, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = Ink, style = MaterialTheme.typography.bodyMedium)
    }
    Divider(color = Line)
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Ink, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(3.dp))
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ProfileAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clickable(enabled = onClick != null, onClick = { onClick?.invoke() }).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Signal, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = Dim, modifier = Modifier.size(18.dp))
    }
    Divider(color = Line)
}

@Composable
private fun BottomNav(selected: Screen, showPgcTab: Boolean, onNavigate: (Screen) -> Unit) {
    Surface(color = Canvas, tonalElevation = 0.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            NavItem(tr("搜索"), Icons.Default.Search, selected == Screen.SEARCH) { onNavigate(Screen.SEARCH) }
            if (showPgcTab) {
                NavItem(tr("影视"), Icons.Default.Movie, selected == Screen.PGC_HOME) { onNavigate(Screen.PGC_HOME) }
            }
            NavItem(tr("个人"), Icons.Default.Person, selected == Screen.PROFILE) { onNavigate(Screen.PROFILE) }
        }
    }
}

@Composable
private fun NavItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 28.dp, vertical = 7.dp)) {
        Icon(icon, contentDescription = label, tint = if (active) Signal else Dim, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (active) Ink else Dim, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun DetailScreen(
    video: VideoItem,
    cookie: String,
    onBack: () -> Unit,
    onPlayInBackground: (Int, Long, Float, List<VideoPage>) -> Unit,
    autoBackgroundAudio: Boolean,
    onAutoPlayInBackground: (Int, Long, Float, List<VideoPage>) -> Boolean,
    audioResume: Pair<Int, Long>?,
    onOpenAuthor: () -> Unit,
    onOpenDownloads: () -> Unit,
    continueVideoInBackground: Boolean,
    isAudioLoading: Boolean,
    audioStatus: String,
    startPage: Int = 1,
    startPositionMs: Long = 0L,
    defaultQuality: Int = 0,
    canAppendToQueue: Boolean = false,
    onAppendToQueue: (Int, List<VideoPage>) -> Unit = { _, _ -> },
    audioPlaying: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bookmarked by rememberSaveable(video.id) { mutableStateOf(false) }
    var pages by remember(video.id) { mutableStateOf(emptyList<VideoPage>()) }
    var selectedPage by rememberSaveable(video.id) {
        mutableStateOf(resolveStartPage(startPage, loadLastVideoPage(context, video.id)))
    }
    var comments by remember(video.id) { mutableStateOf(emptyList<VideoComment>()) }
    var commentsLoading by remember(video.id) { mutableStateOf(true) }
    var commentsError by remember(video.id) { mutableStateOf("") }
    var playbackRate by rememberSaveable(video.id) { mutableStateOf(1f) }
    var quality by rememberSaveable(video.id) { mutableStateOf(defaultQuality) }
    var danmakuEnabled by rememberSaveable(video.id) { mutableStateOf(true) }
    var subtitlesEnabled by rememberSaveable(video.id) { mutableStateOf(true) }
    var danmakuOpacity by rememberSaveable(video.id) { mutableStateOf(1f) }
    var showPlayerSettings by remember { mutableStateOf(false) }
    var showDownload by remember { mutableStateOf(false) }
    var playerView by remember { mutableStateOf<WebView?>(null) }
    VideoBackgroundHandoff(playerView, autoBackgroundAudio, selectedPage, pages) { position, rate ->
        onAutoPlayInBackground(selectedPage, position, rate, pages)
    }
    var resumePosition by rememberSaveable(video.id) { mutableStateOf(startPositionMs.coerceAtLeast(0L)) }
    var autoplay by rememberSaveable(video.id) { mutableStateOf(true) }
    var showFavorites by remember { mutableStateOf(false) }
    var favoriteSelection by remember { mutableStateOf<FavoriteSelection?>(null) }
    var selectedFolders by remember { mutableStateOf(emptySet<Long>()) }
    var favoriteError by remember { mutableStateOf("") }
    var favoriteSaving by remember { mutableStateOf(false) }
    var commentsRefresh by remember { mutableStateOf(0) }
    LaunchedEffect(video.id, cookie) {
        runCatching { BiliApi.category(video.id, cookie, video.tag) }.rethrowCancellation()
            .onSuccess { UsageStatsStore.get(context).registerCategory(video.id, it) }
    }
    LaunchedEffect(audioResume) {
        audioResume?.let { (page, position) ->
            if (page != selectedPage) {
                selectedPage = page; resumePosition = position; autoplay = true
            } else if (position > 0L) {
                resumePosition = position
                autoplay = true
                playerView?.takeUnless { (it as? SafeWebView)?.released == true }?.evaluateJavascript(
                    "(function(){var v=document.querySelector('video');if(v){try{v.currentTime=${position / 1000.0}}catch(e){};v.play().catch(function(){})}})()",
                    null
                )
            }
        }
    }
    LaunchedEffect(video.id, selectedPage, pages.isNotEmpty(), cookie) {
        // 视频播放期间预取音频地址，切到后台或手动进入后台听视频时可直接起播。
        if (pages.isEmpty()) return@LaunchedEffect
        runCatching { BiliApi.audioUrl(video.id, cookie, selectedPage) }.rethrowCancellation()
            .onSuccess { AudioUrlCache.put(video.id, selectedPage, it) }
    }
    LaunchedEffect(video.id, selectedPage) {
        saveLastVideoPage(context, video.id, selectedPage)
    }
    LaunchedEffect(audioPlaying, playerView) {
        if (audioPlaying) {
            playerView?.takeUnless { (it as? SafeWebView)?.released == true }
                ?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.pause();})()", null)
        }
    }
    LaunchedEffect(video.id, cookie, commentsRefresh) {
        commentsLoading = true
        commentsError = ""
        coroutineScope {
            val pagesRequest = async {
                runCatching { BiliApi.pages(video.id, cookie) }.rethrowCancellation()
            }
            val commentsRequest = async {
                runCatching { BiliApi.comments(video.id, cookie, force = commentsRefresh > 0) }.rethrowCancellation()
            }
            val favouriteRequest = if (cookie.isNotBlank()) async {
                runCatching { BiliApi.isFavoured(video.id, cookie) }.rethrowCancellation()
            } else null
            // 分集、评论和收藏状态并行请求，评论不再等待分集解析完成。
            pagesRequest.await().onSuccess {
                pages = it
                if (selectedPage > it.size && it.isNotEmpty()) selectedPage = 1
            }
            commentsRequest.await()
                .onSuccess { comments = it }
                .onFailure { commentsError = it.message ?: tr("评论暂时无法加载") }
            favouriteRequest?.await()?.onSuccess { bookmarked = it }
        }
        commentsLoading = false
    }
    LaunchedEffect(showFavorites, cookie) {
        if (showFavorites) {
            favoriteSelection = null
            favoriteError = ""
            runCatching { BiliApi.favoriteSelection(video.id, cookie) }.rethrowCancellation()
                .onSuccess { selection ->
                    favoriteSelection = selection
                    selectedFolders = selection.folders.filter { it.selected }.map { it.id }.toSet()
                }.onFailure { favoriteError = it.message ?: tr("收藏夹加载失败") }
        }
    }

    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Text(tr("视频详情"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { shareVideo(context, video) }) {
                Icon(Icons.Default.Share, contentDescription = tr("分享视频"), tint = Muted)
            }
            IconButton(onClick = {
                if (cookie.isBlank()) Toast.makeText(context, tr("请先登录再收藏"), Toast.LENGTH_SHORT).show()
                else showFavorites = true
            }) { Icon(if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = tr("收藏"), tint = if (bookmarked) Signal else Muted) }
        }
        Divider(color = Line)
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 26.dp)) {
                    Text(video.tag.uppercase(Locale.CHINA), color = Signal, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(12.dp))
                    Text(video.title, color = Ink, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(video.author, color = Signal, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).clickable(onClick = onOpenAuthor), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (video.views.isNotBlank()) {
                            Spacer(Modifier.width(12.dp))
                            Text(tr("%s 播放", video.views), color = Dim, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(video.date, color = Dim, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(22.dp))
                    if (pages.size > 1) {
                        Text(tr("分集 · %d 集", pages.size), color = Signal, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pages, key = { it.page }) { page ->
                                val active = page.page == selectedPage
                                Surface(
                                    color = if (active) SignalSoft else Panel,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, if (active) Signal else Line),
                                    modifier = Modifier.width(230.dp).clickable { resumePosition = 0L; autoplay = true; selectedPage = page.page }
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Text(tr("第%d集", page.page), color = if (active) Signal else Ink, style = MaterialTheme.typography.labelMedium)
                                        Text(page.title, color = if (active) Ink else Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    OfficialVideoPlayer(
                        video = video,
                        cookie = cookie,
                        pageNumber = selectedPage,
                        continueVideoInBackground = continueVideoInBackground,
                        quality = quality,
                        playbackRate = playbackRate,
                        danmakuEnabled = danmakuEnabled,
                        subtitlesEnabled = subtitlesEnabled,
                        danmakuOpacity = danmakuOpacity,
                        initialPositionMs = resumePosition,
                        autoplay = autoplay && !audioPlaying,
                        aspectRatio = pages.firstOrNull { it.page == selectedPage }?.aspectRatio,
                        onPlayerReady = { playerView = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    PlayerControlBar(
                        playbackRate = playbackRate,
                        quality = quality,
                        danmakuEnabled = danmakuEnabled,
                        subtitlesEnabled = subtitlesEnabled,
                        onOpenSettings = { showPlayerSettings = true },
                        onToggleDanmaku = { danmakuEnabled = !danmakuEnabled }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(tr("双击画面快进或快退 10 秒，长按画面临时 2 倍速"), color = Dim, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(26.dp))
                    Surface(color = PanelRaised, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(tr("内容简介"), color = Signal, style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(9.dp))
                            Text(video.description, color = Ink, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    Button(
                        onClick = { readPlayerPosition(playerView, resumePosition) { position ->
                            resumePosition = position
                            onPlayInBackground(selectedPage, position, playbackRate, pages)
                        } },
                        enabled = !isAudioLoading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = OnSignal),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAudioLoading) tr("正在准备音频…") else tr("后台听视频 · %s", video.duration))
                    }
                    if (canAppendToQueue) {
                        Spacer(Modifier.height(9.dp))
                        OutlinedButton(
                            onClick = { onAppendToQueue(selectedPage, pages) },
                            enabled = pages.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Line),
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("加入播放列表"))
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    OutlinedButton(onClick = { showDownload = true }, modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(7.dp)) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp)); Text(tr("下载当前分集"))
                    }
                    if (audioStatus.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(audioStatus, color = if (audioStatus.startsWith("后台")) Signal else Warning, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(32.dp))
                    Text(tr("评论"), color = Ink, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    when {
                        commentsLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(9.dp))
                            Text(tr("正在加载评论…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        commentsError.isNotBlank() -> RetryMessage(commentsError) { commentsRefresh++ }
                        comments.isEmpty() -> Text(tr("暂时没有评论"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                        else -> comments.forEach { comment -> Comment(comment) }
                    }
                }
            }
        }
    }

    if (showPlayerSettings) {
        PlayerSettingsDialog(
            playbackRate = playbackRate,
            quality = quality,
            danmakuEnabled = danmakuEnabled,
            subtitlesEnabled = subtitlesEnabled,
            danmakuOpacity = danmakuOpacity,
            onPlaybackRateChanged = { playbackRate = it },
            onQualityChanged = { newQuality ->
                if (newQuality != quality) readPlayerSnapshot(playerView, resumePosition) { position, wasPlaying ->
                    resumePosition = position
                    autoplay = wasPlaying
                    quality = newQuality
                }
            },
            onDanmakuChanged = { danmakuEnabled = it },
            onSubtitlesChanged = { subtitlesEnabled = it },
            onDanmakuOpacityChanged = { danmakuOpacity = it },
            onDismiss = { showPlayerSettings = false }
        )
    }
    if (showDownload) DownloadChooser(video, selectedPage, pages.firstOrNull { it.page == selectedPage }?.title ?: video.title,
        onDismiss = { showDownload = false }, onOpenDownloads = {
            readPlayerSnapshot(playerView, resumePosition) { position, playing ->
                resumePosition = position; autoplay = playing; onOpenDownloads()
            }
        })
    if (showFavorites) AlertDialog(
        onDismissRequest = { if (!favoriteSaving) showFavorites = false },
        title = { Text(tr("收藏到")) },
        text = {
            Column {
                if (favoriteError.isNotBlank()) Text(tr(favoriteError), color = Signal)
                val selection = favoriteSelection
                if (selection == null && favoriteError.isBlank()) CircularProgressIndicator(Modifier.size(24.dp), color = Signal)
                if (selection != null) LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    if (selection.folders.isEmpty()) item { Text(tr("暂无收藏夹")) }
                    items(selection.folders, key = { it.id }) { folder ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = folder.id in selectedFolders, enabled = !favoriteSaving,
                                onCheckedChange = { checked -> selectedFolders = if (checked) selectedFolders + folder.id else selectedFolders - folder.id })
                            Text(folder.title, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = favoriteSelection != null && !favoriteSaving, onClick = {
            val selection = favoriteSelection ?: return@TextButton
            favoriteSaving = true
            scope.launch {
                runCatching { BiliApi.updateFavorites(selection, selectedFolders, cookie) }.rethrowCancellation()
                    .onSuccess { bookmarked = selectedFolders.isNotEmpty(); showFavorites = false }
                    .onFailure { favoriteError = it.message ?: tr("收藏保存失败") }
                favoriteSaving = false
            }
        }) { Text(if (favoriteSaving) tr("保存中…") else tr("保存")) } },
        dismissButton = { TextButton(enabled = !favoriteSaving, onClick = { showFavorites = false }) { Text(tr("取消")) } }
    )
}

@Composable
private fun PgcPlayerScreen(
    seasonTitle: String,
    seasonId: Long,
    episodeId: Long,
    episodeCid: Long,
    episodeTitle: String,
    cookie: String,
    defaultQuality: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var quality by rememberSaveable(episodeId) { mutableStateOf(defaultQuality) }
    var playbackRate by rememberSaveable(episodeId) { mutableStateOf(1f) }
    var danmakuEnabled by rememberSaveable(episodeId) { mutableStateOf(true) }
    var subtitlesEnabled by rememberSaveable(episodeId) { mutableStateOf(true) }
    var danmakuOpacity by rememberSaveable(episodeId) { mutableStateOf(1f) }
    var showPlayerSettings by remember { mutableStateOf(false) }
    val title = episodeTitle.ifBlank { tr("视频") }
    val shareTitle = if (episodeTitle.isBlank()) seasonTitle else "$seasonTitle · $episodeTitle"
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = { shareLink(context, shareTitle, pgcShareText(shareTitle, 0L, episodeId)) }) {
                Icon(Icons.Default.Share, contentDescription = tr("分享视频"), tint = Muted)
            }
        }
        Divider(color = Line)
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(seasonTitle, color = Signal, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(title, color = Ink, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(14.dp))
                    OfficialVideoPlayer(
                        video = VideoItem("ep$episodeId", title, seasonTitle, "", "", "", "", "影视"),
                        cookie = cookie,
                        quality = quality,
                        playbackRate = playbackRate,
                        danmakuEnabled = danmakuEnabled,
                        subtitlesEnabled = subtitlesEnabled,
                        danmakuOpacity = danmakuOpacity,
                        episodeId = episodeId,
                        episodeCid = episodeCid,
                        episodeSeasonId = seasonId,
                        onPlayerReady = {}
                    )
                    Spacer(Modifier.height(10.dp))
                    PlayerControlBar(
                        playbackRate = playbackRate,
                        quality = quality,
                        danmakuEnabled = danmakuEnabled,
                        subtitlesEnabled = subtitlesEnabled,
                        onOpenSettings = { showPlayerSettings = true },
                        onToggleDanmaku = { danmakuEnabled = !danmakuEnabled }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(tr("双击画面快进或快退 10 秒，长按画面临时 2 倍速"), color = Dim,
                        style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(16.dp))
                    Text(tr("大会员内容需账号具备对应权益"), color = Muted,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    if (showPlayerSettings) PlayerSettingsDialog(
        playbackRate = playbackRate,
        quality = quality,
        danmakuEnabled = danmakuEnabled,
        subtitlesEnabled = subtitlesEnabled,
        danmakuOpacity = danmakuOpacity,
        onPlaybackRateChanged = { playbackRate = it },
        onQualityChanged = { quality = it },
        onDanmakuChanged = { danmakuEnabled = it },
        onSubtitlesChanged = { subtitlesEnabled = it },
        onDanmakuOpacityChanged = { danmakuOpacity = it },
        onDismiss = { showPlayerSettings = false }
    )
}

private fun readPlayerPosition(view: WebView?, fallback: Long, onPosition: (Long) -> Unit) {
    readPlayerSnapshot(view, fallback) { position, _ -> onPosition(position) }
}

internal fun videoShareText(video: VideoItem): String {
    val link = video.url.ifBlank { "https://www.bilibili.com/video/${video.id}" }
    return "${video.title}\n$link"
}

private fun shareVideo(context: Context, video: VideoItem) {
    shareLink(context, video.title, videoShareText(video))
}

internal fun shareLink(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, tr("分享视频"))) }
        .onFailure { Toast.makeText(context, tr("无法分享视频"), Toast.LENGTH_SHORT).show() }
}

private fun readPlayerSnapshot(view: WebView?, fallback: Long, onSnapshot: (Long, Boolean) -> Unit) {
    if (view == null || (view as? SafeWebView)?.released == true) onSnapshot(fallback, true)
    else view.evaluateJavascript("(function(){var v=document.querySelector('video');return v?{position:Math.round(v.currentTime*1000)||0,playing:!v.paused}:null;})()") {
        val state = runCatching { JSONObject(it) }.getOrNull()
        onSnapshot(state?.optLong("position", fallback)?.coerceAtLeast(0L) ?: fallback, state?.optBoolean("playing", true) ?: true)
    }
}

@Composable
private fun PlayerControlBar(
    playbackRate: Float,
    quality: Int,
    danmakuEnabled: Boolean,
    subtitlesEnabled: Boolean,
    onOpenSettings: () -> Unit,
    onToggleDanmaku: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onOpenSettings,
            border = BorderStroke(1.dp, Line),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 0.dp),
            shape = RoundedCornerShape(7.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = tr("播放器设置"), tint = Signal, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(tr("设置"), color = Ink)
        }
        TextButton(onClick = onToggleDanmaku) {
            Text(if (danmakuEnabled) tr("弹幕开") else tr("弹幕关"), color = if (danmakuEnabled) Signal else Muted)
        }
        Text("${playbackRate}x", color = Muted, style = MaterialTheme.typography.labelMedium)
        Text(tr(playerQualities.firstOrNull { it.qn == quality }?.label ?: "自动"), color = Muted, style = MaterialTheme.typography.labelMedium)
        if (!subtitlesEnabled) Text(tr("字幕关"), color = Muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun PlayerSettingsDialog(
    playbackRate: Float,
    quality: Int,
    danmakuEnabled: Boolean,
    subtitlesEnabled: Boolean,
    danmakuOpacity: Float,
    onPlaybackRateChanged: (Float) -> Unit,
    onQualityChanged: (Int) -> Unit,
    onDanmakuChanged: (Boolean) -> Unit,
    onSubtitlesChanged: (Boolean) -> Unit,
    onDanmakuOpacityChanged: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelRaised,
        title = { Text(tr("播放器设置"), color = Ink) },
        text = {
            Column {
                Text(tr("画质"), color = Signal, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(7.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playerQualities, key = { it.qn }) { option ->
                        OutlinedButton(
                            onClick = { onQualityChanged(option.qn) },
                            border = BorderStroke(1.dp, if (quality == option.qn) Signal else Line),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text(tr(option.label), color = if (quality == option.qn) Signal else Muted, style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Spacer(Modifier.height(15.dp))
                Text(tr("播放速度"), color = Signal, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(7.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playerRates, key = { it }) { rate ->
                        OutlinedButton(
                            onClick = { onPlaybackRateChanged(rate) },
                            border = BorderStroke(1.dp, if (playbackRate == rate) Signal else Line),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text("${rate}x", color = if (playbackRate == rate) Signal else Muted, style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Spacer(Modifier.height(15.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("弹幕"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text(tr("显示、隐藏和调节透明度"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = danmakuEnabled, onCheckedChange = onDanmakuChanged)
                }
                if (danmakuEnabled) {
                    Text(tr("弹幕透明度"), color = Muted, style = MaterialTheme.typography.labelMedium)
                    Slider(value = danmakuOpacity, onValueChange = onDanmakuOpacityChanged, valueRange = 0.2f..1f, steps = 7)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("字幕"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text(tr("使用视频提供的字幕轨道"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = subtitlesEnabled, onCheckedChange = onSubtitlesChanged)
                }
                Spacer(Modifier.height(9.dp))
                Text(tr("长按视频画面会临时切换到 2 倍速，松手恢复当前速度。"), color = Dim, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("完成"), color = Signal) } }
    )
}

@Composable
private fun rememberAudioController(sessionKey: String): MediaController? {
    val context = LocalContext.current
    var controller by remember(sessionKey) { mutableStateOf<MediaController?>(null) }
    DisposableEffect(sessionKey) {
        var disposed = false
        val token = SessionToken(context, ComponentName(context, AudioPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            if (!disposed && !future.isCancelled) controller = runCatching { future.get() }.getOrNull()
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            MediaController.releaseFuture(future)
            controller = null
        }
    }
    return controller
}

@Composable
private fun AudioPlayerScreen(video: VideoItem, controller: MediaController?, onBack: () -> Unit,
    onContinueVideo: () -> Unit,
    isPreparing: Boolean, preparationError: String, onRetry: () -> Unit) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(true) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var timerMinutes by remember { mutableStateOf(0) }
    var showTimerMenu by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf("") }
    var hasMedia by remember { mutableStateOf(false) }
    var partTitle by remember { mutableStateOf("") }
    var locallyCached by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(controller, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var mediaKey = ""
            while (controller != null) {
                controller.let { player ->
                    isPlaying = player.isPlaying
                    position = player.currentPosition.coerceAtLeast(0L)
                    duration = player.duration.takeIf { it > 0L } ?: 0L
                    hasMedia = player.currentMediaItem != null
                    val extra = player.mediaMetadata.extras
                    val page = extra?.getInt(AudioPlaybackService.EXTRA_PAGE, 1) ?: 1
                    val bvid = extra?.getString(AudioPlaybackService.EXTRA_BVID).orEmpty()
                    val key = "$bvid:$page"
                    if (key != mediaKey) {
                        mediaKey = key
                        partTitle = "P$page · ${extra?.getString(AudioPlaybackService.EXTRA_PART_TITLE).orEmpty()}"
                        // 缓存检查会访问文件系统，只在分集变化时执行，避免每 500 毫秒阻塞主线程。
                        locallyCached = withContext(Dispatchers.IO) {
                            DownloadStore.get(context).audioFile(bvid, page) != null
                        }
                    }
                    val deadline = player.sessionExtras.getLong(AudioPlaybackService.EXTRA_TIMER_DEADLINE, 0L)
                    timerMinutes = ((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0L) + 59_999L).div(60_000L).toInt()
                    playbackError = if (player.playerError != null) tr("音频播放失败，请返回视频重试") else ""
                }
                delay(500L)
            }
        }
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink) }
            Column(Modifier.weight(1f)) {
                Text(tr("听视频"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Text(tr("后台播放"), color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { showTimerMenu = !showTimerMenu }) {
                Icon(Icons.Default.Timer, contentDescription = tr("定时关闭"), tint = if (timerMinutes > 0) Signal else Muted)
            }
        }
        Divider(color = Line)
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                    if (preparationError.isNotBlank()) RetryMessage(preparationError, onRetry)
                    else if (playbackError.isNotBlank()) RetryMessage(playbackError, onRetry)
                    if (controller != null && !hasMedia) {
                        TextButton(onClick = onRetry, enabled = !isPreparing) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPreparing) tr("正在准备音频…") else tr("重新播放"))
                        }
                    }
                    Surface(color = PanelRaised, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(22.dp)) {
                            Text(
                                if (hasMedia) {
                                    val playbackState = if (isPlaying) tr("正在播放") else tr("已暂停")
                                    if (locallyCached) playbackState + tr(" · 本地缓存") else playbackState
                                } else tr("音频已停止"),
                                color = Signal, style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(24.dp))
                            Text(video.title, color = Ink, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            Text(video.author, color = Muted, style = MaterialTheme.typography.bodyMedium)
                            if (hasMedia) Text(partTitle, color = Signal, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(26.dp))
                            Slider(
                                value = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                                onValueChange = { fraction ->
                                    if (duration > 0L) controller?.seekTo((duration * fraction).toLong())
                                },
                                enabled = controller != null && duration > 0L,
                                colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Signal, activeTrackColor = Signal)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatMillis(position), color = Dim, style = MaterialTheme.typography.labelMedium)
                                Text(formatMillis(duration), color = Dim, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onContinueVideo,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Signal),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Signal)
                        Spacer(Modifier.width(8.dp))
                        Text(tr("继续观看视频"), color = Ink)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tr("退出后台播放，从当前进度继续视频"), color = Dim,
                        style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { controller?.seekBack() }, enabled = controller != null && hasMedia) {
                            Icon(Icons.Default.Replay10, contentDescription = tr("后退十秒"), tint = Ink, modifier = Modifier.size(31.dp))
                        }
                        Spacer(Modifier.width(18.dp))
                        Surface(color = Signal, shape = RoundedCornerShape(28.dp), modifier = Modifier.size(64.dp).clickable(enabled = controller != null && hasMedia) {
                            controller?.let { if (it.isPlaying) it.pause() else playAudio(it) }
                        }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) tr("暂停") else tr("播放"), tint = OnSignal, modifier = Modifier.size(31.dp))
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        IconButton(onClick = { controller?.seekForward() }, enabled = controller != null && hasMedia) {
                            Icon(Icons.Default.Forward10, contentDescription = tr("前进十秒"), tint = Ink, modifier = Modifier.size(31.dp))
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    AudioQueuePanel(controller)
                    AudioRangeQuickAdjust(controller, duration)
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        AudioRepeatButton(controller)
                        AudioSpeedButton(controller)
                        TextButton(onClick = { showTimerMenu = !showTimerMenu }) {
                            Icon(Icons.Default.Timer, contentDescription = tr("定时关闭"), tint = if (timerMinutes > 0) Signal else Muted)
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerMinutes > 0) tr("%d分钟后", timerMinutes) else tr("定时关闭"), color = if (timerMinutes > 0) Signal else Muted)
                        }
                    }
                    if (showTimerMenu) {
                        Surface(color = Panel, shape = RoundedCornerShape(9.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(tr("定时关闭"), color = Ink, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(10.dp))
                                LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(0, 15, 30, 60, 90)) { minutes ->
                                        OutlinedButton(
                                            onClick = {
                                                timerMinutes = minutes
                                                showTimerMenu = false
                                                sendAudioCommand(context, AudioPlaybackService.ACTION_SET_TIMER, minutes)
                                            },
                                            border = BorderStroke(1.dp, if (timerMinutes == minutes) Signal else Line),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(7.dp)
                                        ) { Text(if (minutes == 0) tr("关闭定时") else tr("%d分", minutes), color = if (timerMinutes == minutes) Signal else Muted) }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(tr("后台听视频会继续显示在通知栏和锁屏媒体控件中。"), color = Dim, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun OfficialVideoPlayer(
    video: VideoItem,
    cookie: String,
    pageNumber: Int = 1,
    continueVideoInBackground: Boolean = false,
    quality: Int = 0,
    playbackRate: Float = 1f,
    danmakuEnabled: Boolean = true,
    subtitlesEnabled: Boolean = true,
    danmakuOpacity: Float = 1f,
    initialPositionMs: Long = 0L,
    autoplay: Boolean = true,
    aspectRatio: Float? = null,
    episodeId: Long = 0L,
    episodeCid: Long = 0L,
    episodeSeasonId: Long = 0L,
    onPlayerReady: (WebView?) -> Unit
) {
    val portrait = isPortraitAspect(aspectRatio)
    val playerHeight = if (portrait) 420.dp else 232.dp
    // autoplay 只决定首次加载或切换分集时的播放参数；之后由 JS 控制，避免切到后台时重建页面。
    val initialAutoplay = remember(video.id, episodeId, episodeCid, pageNumber) { autoplay }
    val playerUrl = remember(video.id, episodeId, episodeCid, episodeSeasonId, pageNumber, quality) {
        val qualityParam = if (quality > 0) "&quality=$quality" else ""
        val common = "$qualityParam&high_quality=1&danmaku=${if (danmakuEnabled) 1 else 0}&autoplay=${if (initialAutoplay) 1 else 0}"
        if (episodeId > 0L) {
            pgcPlayerUrl(episodeId, episodeCid, episodeSeasonId, common)
        } else {
            "https://player.bilibili.com/player.html?bvid=${URLEncoder.encode(video.id, "UTF-8")}&page=$pageNumber&p=$pageNumber$common"
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<SafeWebView?>(null) }
    if (episodeId <= 0L) TrackWebVideoWatching(webViewRef, video.id)
    var isFullscreen by remember { mutableStateOf(false) }
    var chromeClient by remember { mutableStateOf<OfficialPlayerChromeClient?>(null) }
    var playerError by remember(playerUrl) { mutableStateOf("") }
    var reload by remember { mutableStateOf(0) }
    val settingsScript by rememberUpdatedState(PlayerScripts.settings(playbackRate, danmakuEnabled, subtitlesEnabled, danmakuOpacity, initialPositionMs, autoplay))
    val layoutScript by rememberUpdatedState(PlayerScripts.layout(aspectRatio))
    val forceLandscapeState = rememberUpdatedState(!portrait)
    BackHandler(enabled = isFullscreen) { chromeClient?.hideCustomView() }
    LaunchedEffect(webViewRef, settingsScript) {
        webViewRef?.takeUnless { it.released }?.evaluateJavascript(settingsScript, null)
    }
    LaunchedEffect(webViewRef, layoutScript) {
        webViewRef?.takeUnless { it.released }?.evaluateJavascript(layoutScript, null)
    }
    DisposableEffect(lifecycleOwner, webViewRef, continueVideoInBackground) {
        val view = webViewRef
        val observer = LifecycleEventObserver { _, event ->
            if (view == null || view.released) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> view.evaluateJavascript(
                    "(function(){var v=document.querySelector('video');if(v){v.__biliTextWasPlaying=!v.paused;${if (continueVideoInBackground) "" else "v.pause();"}}})()", null)
                Lifecycle.Event.ON_START -> view.evaluateJavascript(
                    "(function(){var v=document.querySelector('video');if(v&&v.__biliTextWasPlaying){v.__biliTextWasPlaying=false;v.play().catch(function(){});}})()", null)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    if (playerError.isNotBlank()) {
        Column(Modifier.fillMaxWidth().height(180.dp).background(Panel), verticalArrangement = Arrangement.Center) {
            RetryMessage(playerError) { playerError = ""; reload++ }
        }
    } else key(playerUrl, reload) {
        Box(
            modifier = Modifier.fillMaxWidth().height(playerHeight).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = if (portrait) {
                    Modifier.fillMaxHeight().aspectRatio((aspectRatio ?: 0.5625f).coerceIn(0.4f, 1f))
                } else Modifier.fillMaxSize(),
                factory = { viewContext ->
                    installBilibiliCookies(cookie)
                    SafeWebView(viewContext).apply {
                        webViewRef = this
                        onPlayerReady(this)
                        setBackgroundColor(AndroidColor.BLACK)
                        setLayerType(View.LAYER_TYPE_NONE, null)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        settings.userAgentString = BROWSER_USER_AGENT
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                        webViewClient = BiliPlayerWebViewClient({ settingsScript }, { layoutScript }) { message ->
                            chromeClient?.dispose()
                            playerError = message
                        }
                        OfficialPlayerChromeClient(viewContext, forceLandscape = { forceLandscapeState.value }) { isFullscreen = it }.also {
                            chromeClient = it
                            webChromeClient = it
                        }
                        loadUrl(playerUrl)
                    }
                },
                update = {
                    if (!it.released) {
                        it.evaluateJavascript(settingsScript, null)
                        it.evaluateJavascript(layoutScript, null)
                    }
                },
                onRelease = { view ->
                    if (!view.released) (view.webChromeClient as? OfficialPlayerChromeClient)?.dispose()
                    if (webViewRef === view) {
                        chromeClient?.dispose()
                        chromeClient = null
                        webViewRef = null
                        onPlayerReady(null)
                    }
                    view.release()
                }
            )
        }
    }
}

private class SafeWebView(context: Context) : WebView(context) {
    var released = false
        private set

    fun release(rendererGone: Boolean = false) {
        if (released) return
        released = true
        if (!rendererGone) {
            stopLoading()
            loadUrl("about:blank")
        }
        (parent as? ViewGroup)?.removeView(this)
        removeAllViews()
        destroy()
    }
}

private class OfficialPlayerChromeClient(
    private val context: Context,
    private val forceLandscape: () -> Boolean,
    private val onFullscreenChanged: (Boolean) -> Unit
) : WebChromeClient() {
    private var customView: View? = null
    private var customViewCallback: CustomViewCallback? = null
    private var previousSystemUiVisibility: Int? = null
    private var previousOrientation: Int? = null

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        val activity = view.context.findActivity() ?: context.findActivity()
        if (activity == null) {
            Log.e("BiliPlayer", "Unable to attach fullscreen view: no Activity context")
            callback.onCustomViewHidden()
            return
        }
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback
        val decor = activity.window.decorView as FrameLayout
        previousSystemUiVisibility = decor.systemUiVisibility
        previousOrientation = activity.requestedOrientation
        activity.requestedOrientation = if (forceLandscape()) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        decor.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        view.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        onFullscreenChanged(true)
    }

    override fun onHideCustomView() {
        if (customView == null) return
        val activity = context.findActivity()
        if (activity != null) {
            val decor = activity.window.decorView as FrameLayout
            customView?.let { decor.removeView(it) }
            decor.systemUiVisibility = previousSystemUiVisibility ?: View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            previousOrientation?.let { activity.requestedOrientation = it }
        }
        customView = null
        previousSystemUiVisibility = null
        previousOrientation = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        onFullscreenChanged(false)
    }

    fun hideCustomView() = onHideCustomView()

    fun dispose() = onHideCustomView()
}

/** Leaves signed media requests and byte ranges with Chromium. */
private class BiliPlayerWebViewClient(
    private val settingsScript: () -> String,
    private val layoutScript: () -> String,
    onFailure: (String) -> Unit
) : StableWebViewClient(onFailure) {
    override fun onPageFinished(view: WebView?, url: String?) {
        val player = view as? SafeWebView ?: return
        if (player.released || url == "about:blank") return
        player.evaluateJavascript(PlayerScripts.gestures, null)
        player.evaluateJavascript(layoutScript(), null)
        player.evaluateJavascript(settingsScript(), null)
        listOf(500L, 1_500L, 5_000L).forEach { delayMs ->
            player.postDelayed({
                if (!player.released) {
                    player.evaluateJavascript(layoutScript(), null)
                    player.evaluateJavascript(settingsScript(), null)
                }
            }, delayMs)
        }
    }

    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
        if (request?.isForMainFrame == true && (view as? SafeWebView)?.released == false) {
            fail(tr("播放器加载失败，请检查网络后重试"))
        }
    }

    override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, response: WebResourceResponse?) {
        if (request?.isForMainFrame == true && (view as? SafeWebView)?.released == false) {
            fail(tr("播放器加载失败（%s）", response?.statusCode))
        }
    }
}

private fun installBilibiliCookies(cookie: String) {
    val manager = CookieManager.getInstance()
    manager.setAcceptCookie(true)
    cookie.split(';').map { it.trim() }.filter { it.contains('=') }.forEach { pair ->
        manager.setCookie("https://player.bilibili.com", "$pair; Domain=.bilibili.com; Path=/; Secure")
    }
    manager.flush()
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun Comment(comment: VideoComment) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(comment.text, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(tr("@%s · %s 赞", comment.author, comment.likes), color = Dim, style = MaterialTheme.typography.labelMedium)
    }
    Divider(color = Line)
}

@Composable
private fun LoginDialog(onDismiss: () -> Unit, onOpenWebLogin: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelRaised,
        title = { Text(tr("关于账号登录"), color = Ink) },
        text = {
            Column {
                Text(tr("通过哔哩哔哩官方网页完成登录，哔哩文字只读取当前会话来请求公开内容。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(tr("登录信息保存在本机，不会上传到其他服务器。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { Button(onClick = onOpenWebLogin, colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = OnSignal)) { Text(tr("打开官方登录")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("稍后"), color = Muted) } }
    )
}


private open class StableWebViewClient(private val onFailure: (String) -> Unit = {}) : WebViewClient() {
    protected fun fail(message: String) = onFailure(message)

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return true
        val host = uri.host.orEmpty().lowercase(Locale.ROOT)
        return uri.scheme != "https" || !(host == "bilibili.com" || host.endsWith(".bilibili.com"))
    }

    override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
        Log.e("WebView", "Renderer process gone; crashed=${detail?.didCrash()}")
        (view as? SafeWebView)?.release(rendererGone = true)
        fail(tr("页面渲染已停止，请重试"))
        return true
    }
}

internal object BiliApi {
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
    private const val REFERER = "https://www.bilibili.com/"
    private const val VIEW_CACHE_MS = 60_000L
    private const val PAGES_CACHE_MS = 5 * 60_000L
    private const val COMMENTS_CACHE_MS = 60_000L
    private const val WBI_CACHE_MS = 10 * 60_000L
    private const val FACE_CACHE_MS = 10 * 60_000L
    private const val CACHE_ENTRIES = 32
    private data class CachedView(val time: Long, val data: String)
    private data class CachedPages(val time: Long, val pages: List<VideoPage>)
    private data class CachedComments(val time: Long, val comments: List<VideoComment>)
    private data class CachedWbi(val time: Long, val imgKey: String, val subKey: String)
    private data class CachedFace(val time: Long, val url: String)
    private val viewCache = linkedMapOf<String, CachedView>()
    private val pagesCache = linkedMapOf<String, CachedPages>()
    private val commentsCache = linkedMapOf<String, CachedComments>()
    private val faceCache = linkedMapOf<String, CachedFace>()
    private val viewLocks = java.util.concurrent.ConcurrentHashMap<String, Any>()
    @Volatile private var wbiCache: CachedWbi? = null
    @Volatile private var guestBuvid: String? = null

    fun clearCache() {
        synchronized(viewCache) { viewCache.clear() }
        synchronized(pagesCache) { pagesCache.clear() }
        synchronized(commentsCache) { commentsCache.clear() }
        synchronized(faceCache) { faceCache.clear() }
        wbiCache = null
    }

    suspend fun category(bvid: String, cookie: String, fallback: String = ""): String = withContext(Dispatchers.IO) {
        val data = videoView(bvid, cookie).optJSONObject("data")
        data?.optString("tname_v2").orEmpty().ifBlank { data?.optString("tname").orEmpty() }
            .ifBlank { fallback.takeUnless { it in setOf("视频", "热门", "缓存", "") }.orEmpty() }
    }

    suspend fun authorFace(mid: Long, cookie: String): String = withContext(Dispatchers.IO) {
        if (mid <= 0L) return@withContext ""
        val key = "$mid\u0000$cookie"
        synchronized(faceCache) {
            faceCache[key]?.takeIf { SystemClock.elapsedRealtime() - it.time < FACE_CACHE_MS }?.let { return@withContext it.url }
        }
        val url = CoverUrls.normalize(
            request("https://api.bilibili.com/x/web-interface/card?mid=$mid", cookie)
                .optJSONObject("data")?.optJSONObject("card")?.optString("face").orEmpty()
        )
        if (url.isNotBlank()) synchronized(faceCache) {
            if (faceCache.size >= CACHE_ENTRIES) faceCache.remove(faceCache.keys.first())
            faceCache[key] = CachedFace(SystemClock.elapsedRealtime(), url)
        }
        url
    }

    private fun cachedView(key: String): JSONObject? = synchronized(viewCache) {
        viewCache[key]?.takeIf { SystemClock.elapsedRealtime() - it.time < VIEW_CACHE_MS }?.let { JSONObject(it.data) }
    }

    private fun videoView(bvid: String, cookie: String): JSONObject {
        val key = "$bvid\u0000$cookie"
        cachedView(key)?.let { return it }
        // 详情页会同时请求分类和分集，合并同一视频的并发请求，避免重复访问接口。
        val lock = viewLocks.getOrPut(key) { Any() }
        try {
            synchronized(lock) {
                cachedView(key)?.let { return it }
                val result = request("https://api.bilibili.com/x/web-interface/view?bvid=${URLEncoder.encode(bvid, "UTF-8")}", cookie)
                synchronized(viewCache) {
                    if (viewCache.size >= CACHE_ENTRIES) viewCache.remove(viewCache.keys.first())
                    viewCache[key] = CachedView(SystemClock.elapsedRealtime(), result.toString())
                }
                return result
            }
        } finally {
            viewLocks.remove(key, lock)
        }
    }

    suspend fun recommendations(cookie: String, page: Int = 1): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching { recommendFeed(cookie, page) }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: popular(cookie, page)
    }

    private fun wbiKeys(cookie: String): Pair<String, String> {
        val now = SystemClock.elapsedRealtime()
        wbiCache?.takeIf { now - it.time < WBI_CACHE_MS }?.let { return it.imgKey to it.subKey }
        val nav = request("https://api.bilibili.com/x/web-interface/nav", cookie, allowLoggedOut = true)
            .optJSONObject("data") ?: error(trOffMain("WBI 信息暂时不可用"))
        val wbiImage = nav.optJSONObject("wbi_img") ?: error(trOffMain("WBI 信息不可用"))
        val imgKey = wbiImage.optString("img_url").substringAfterLast('/').substringBeforeLast('.')
        val subKey = wbiImage.optString("sub_url").substringAfterLast('/').substringBeforeLast('.')
        if (imgKey.isBlank() || subKey.isBlank()) error(trOffMain("WBI 密钥不可用"))
        wbiCache = CachedWbi(now, imgKey, subKey)
        return imgKey to subKey
    }

    private fun recommendFeed(cookie: String, page: Int): List<VideoItem> {
        val (imgKey, subKey) = wbiKeys(cookie)
        val index = page.coerceAtLeast(1)
        val params = sortedMapOf(
            "web_location" to "1430654",
            "y_num" to "10",
            "fresh_type" to "4",
            "feed_version" to "V8",
            "fresh_idx" to index.toString(),
            "fresh_idx_1h" to index.toString(),
            "brush" to ((index - 1) * 20).toString(),
            "homepage_ver" to "1",
            "ps" to "20",
            "wts" to (System.currentTimeMillis() / 1000L).toString()
        )
        val query = WbiSigner.sign(params, imgKey, subKey)
        val items = request("https://api.bilibili.com/x/web-interface/wbi/index/top/feed/rcmd?$query", cookie)
            .optJSONObject("data")?.optJSONArray("item") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                if (bvid.isBlank()) continue
                val owner = item.optJSONObject("owner")
                val stat = item.optJSONObject("stat")
                add(VideoItem(
                    id = bvid,
                    title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
                    author = owner?.optString("name", trOffMain("未知 UP 主")) ?: trOffMain("未知 UP 主"),
                    description = "",
                    duration = formatDuration(item.optIntFlexible("duration")),
                    views = formatCount(stat?.optIntFlexible("view") ?: 0),
                    date = formatRelativeDate(item.optLong("pubdate", 0L)),
                    tag = item.optString("tname").ifBlank { trOffMain("推荐") },
                    cover = coverUrl(item),
                    publishedAt = item.optLong("pubdate", 0L)
                ))
            }
        }
    }

    private fun popular(cookie: String, page: Int): List<VideoItem> {
        val json = request("https://api.bilibili.com/x/web-interface/popular?ps=20&pn=${page.coerceAtLeast(1)}", cookie)
        val items = json.optJSONObject("data")?.optJSONArray("list") ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                if (bvid.isBlank()) continue
                val owner = item.optJSONObject("owner")
                val stat = item.optJSONObject("stat")
                add(
                    VideoItem(
                        id = bvid,
                        title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
                        author = owner?.optString("name", trOffMain("未知 UP 主")) ?: trOffMain("未知 UP 主"),
                        description = cleanHtml(item.optString("desc")).ifBlank { trOffMain("暂无简介") },
                        duration = formatDuration(item.optIntFlexible("duration")),
                        views = formatCount(stat?.optIntFlexible("view") ?: 0),
                        date = formatRelativeDate(item.optLong("pubdate", 0L)),
                        tag = item.optString("tname", trOffMain("热门")),
                        cover = coverUrl(item),
                        publishedAt = item.optLong("pubdate", 0L)
                    )
                )
            }
        }
    }

    private fun coverUrl(item: JSONObject): String =
        CoverUrls.normalize(item.optString("pic").ifBlank { item.optString("cover") })

    suspend fun search(keyword: String, cookie: String, page: Int = 1): List<VideoItem> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        val json = request("https://api.bilibili.com/x/web-interface/search/type?search_type=video&keyword=$encoded&page=${page.coerceAtLeast(1)}&pagesize=20", cookie)
        val data = json.optJSONObject("data") ?: return@withContext emptyList()
        val results = data.optJSONArray("result") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid").ifBlank { item.optString("arcurl").substringAfterLast("/") }
                if (bvid.isBlank()) continue
                add(VideoItem(
                    id = bvid,
                    title = cleanHtml(item.optString("title")),
                    author = item.optString("author", trOffMain("未知 UP 主")),
                    description = cleanHtml(item.optString("description")).ifBlank { trOffMain("暂无简介") },
                    duration = item.optString("duration", "--:--"),
                    views = formatCount(item.optIntFlexible("play")),
                    date = item.optString("pubdate", ""),
                    tag = item.optString("typename", "视频"),
                    cover = coverUrl(item),
                    publishedAt = item.optLong("pubdate", 0L)
                ))
            }
        }
    }

    suspend fun authorVideos(bvid: String, cookie: String, page: Int = 1, keyword: String = ""): AuthorVideos = withContext(Dispatchers.IO) {
        val view = videoView(bvid, cookie)
            .optJSONObject("data") ?: error(trOffMain("视频信息暂时不可用"))
        val owner = view.optJSONObject("owner")
        val mid = owner?.optLong("mid", 0L) ?: 0L
        if (mid == 0L) error(trOffMain("无法获取 UP 主信息"))
        spaceVideos(mid, owner?.optString("name", "") ?: "", cookie, page, keyword)
    }

    suspend fun authorVideosByMid(mid: Long, name: String, cookie: String, page: Int = 1, keyword: String = ""): AuthorVideos = withContext(Dispatchers.IO) {
        if (mid <= 0L) error(trOffMain("无法获取 UP 主信息"))
        spaceVideos(mid, name, cookie, page, keyword)
    }

    private fun spaceVideos(mid: Long, name: String, cookie: String, page: Int, keyword: String): AuthorVideos {
        val data = runCatching {
            requestAuthorVideosWbi(mid, cookie, page, keyword)
        }.getOrElse {
            request("https://api.bilibili.com/x/space/arc/search?mid=$mid&pn=$page&ps=30&order=pubdate&keyword=${URLEncoder.encode(keyword, "UTF-8")}", cookie)
        }.optJSONObject("data")
        val list = data?.optJSONObject("list")
        val vlist = list?.optJSONArray("vlist")
            ?: return AuthorVideos(mid, name, emptyList())
        val videos = buildList {
            for (i in 0 until vlist.length()) {
                val item = vlist.optJSONObject(i) ?: continue
                val itemBvid = item.optString("bvid")
                if (itemBvid.isBlank()) continue
                add(VideoItem(
                    id = itemBvid,
                    title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
                    author = item.optString("author", name).ifBlank { name },
                    description = cleanHtml(item.optString("description")).ifBlank { trOffMain("暂无简介") },
                    duration = item.optString("length", "--:--"),
                    views = formatCount(item.optIntFlexible("play")),
                    date = formatRelativeDate(item.optLong("created", 0L)),
                    tag = trOffMain("视频"),
                    cover = coverUrl(item),
                    publishedAt = item.optLong("created", 0L)
                ))
            }
        }
        val count = data?.optJSONObject("page")?.optInt("count", 0) ?: 0
        return AuthorVideos(mid, name, videos, page * 30 < count)
    }

    private fun requestAuthorVideosWbi(mid: Long, cookie: String, page: Int, keyword: String): JSONObject {
        val (imgKey, subKey) = wbiKeys(cookie)
        val params = mutableMapOf(
            "mid" to mid.toString(),
            "order" to "pubdate",
            "platform" to "web",
            "pn" to page.coerceAtLeast(1).toString(),
            "keyword" to keyword.trim(),
            "ps" to "30",
            "web_location" to "1550101",
            "wts" to (System.currentTimeMillis() / 1000L).toString()
        )
        val query = WbiSigner.sign(params, imgKey, subKey)
        return request("https://api.bilibili.com/x/space/wbi/arc/search?$query", cookie, "https://space.bilibili.com/$mid/video")
    }

    suspend fun authorCollections(cookie: String, mid: Long): List<AuthorCollection> = withContext(Dispatchers.IO) {
        val lists = request(
            "https://api.bilibili.com/x/polymer/web-space/seasons_series_list?mid=$mid&page_num=1&page_size=20&web_location=333.1387",
            cookie, "https://space.bilibili.com/$mid/video"
        ).optJSONObject("data")?.optJSONObject("items_lists") ?: return@withContext emptyList()
        buildList {
            addAll(parseCollectionList(lists.optJSONArray("seasons_list"), CollectionKind.SEASON))
            addAll(parseCollectionList(lists.optJSONArray("series_list"), CollectionKind.SERIES))
        }
    }

    private fun parseCollectionList(items: JSONArray?, kind: CollectionKind): List<AuthorCollection> {
        items ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val meta = item.optJSONObject("meta") ?: continue
                val id = if (kind == CollectionKind.SEASON) meta.optLong("season_id", 0L)
                else meta.optLong("series_id", 0L)
                if (id <= 0L) continue
                val name = cleanHtml(meta.optString("name")).trim()
                    .removePrefix("合集·").removePrefix("系列·").trim()
                    .ifBlank { trOffMain("未命名%s", trOffMain(kind.label)) }
                val count = meta.optInt("total", 0).takeIf { it > 0 }
                    ?: (item.optJSONArray("archives")?.length() ?: 0)
                add(AuthorCollection(
                    id = id, kind = kind, name = name, count = count,
                    cover = CoverUrls.normalize(meta.optString("cover")),
                    description = cleanHtml(meta.optString("description")).trim()
                ))
            }
        }
    }

    suspend fun seasonArchives(cookie: String, mid: Long, name: String, seasonId: Long, page: Int = 1): CollectionVideos = withContext(Dispatchers.IO) {
        val current = page.coerceAtLeast(1)
        val data = request(
            "https://api.bilibili.com/x/polymer/web-space/seasons_archives_list?mid=$mid&season_id=$seasonId&sort_reverse=false&page_num=$current&page_size=30&web_location=333.1387",
            cookie, "https://space.bilibili.com/$mid/video"
        ).optJSONObject("data") ?: return@withContext CollectionVideos(emptyList(), false)
        val archives = data.optJSONArray("archives") ?: return@withContext CollectionVideos(emptyList(), false)
        val videos = buildList {
            for (i in 0 until archives.length()) archiveVideo(archives.optJSONObject(i), name)?.let(::add)
        }
        val total = data.optJSONObject("page")?.optInt("total", 0) ?: data.optInt("total", 0)
        CollectionVideos(videos, current * 30 < total)
    }

    suspend fun seriesArchives(cookie: String, mid: Long, name: String, seriesId: Long, page: Int = 1): CollectionVideos = withContext(Dispatchers.IO) {
        val current = page.coerceAtLeast(1)
        val data = request(
            "https://api.bilibili.com/x/series/archives?mid=$mid&series_id=$seriesId&only_normal=true&sort=desc&pn=$current&ps=30",
            cookie, "https://space.bilibili.com/$mid/video"
        ).optJSONObject("data") ?: return@withContext CollectionVideos(emptyList(), false)
        val archives = data.optJSONArray("archives") ?: return@withContext CollectionVideos(emptyList(), false)
        val videos = buildList {
            for (i in 0 until archives.length()) archiveVideo(archives.optJSONObject(i), name)?.let(::add)
        }
        val total = data.optJSONObject("page")?.optInt("total", 0) ?: data.optInt("total", 0)
        CollectionVideos(videos, current * 30 < total)
    }

    private fun archiveVideo(item: JSONObject?, author: String): VideoItem? {
        item ?: return null
        val bvid = item.optString("bvid")
        if (bvid.isBlank()) return null
        val stat = item.optJSONObject("stat")
        return VideoItem(
            id = bvid,
            title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
            author = item.optJSONObject("owner")?.optString("name").orEmpty().ifBlank { author },
            description = cleanHtml(item.optString("description")).trim(),
            duration = formatDuration(item.optIntFlexible("duration")),
            views = formatCount(stat?.optIntFlexible("view") ?: 0),
            date = formatRelativeDate(item.optLong("pubdate", item.optLong("ctime", 0L))),
            tag = trOffMain("视频"),
            cover = coverUrl(item),
            publishedAt = item.optLong("pubdate", item.optLong("ctime", 0L))
        )
    }

    suspend fun followings(cookie: String, mid: Long, page: Int = 1): FollowingPage = withContext(Dispatchers.IO) {
        val data = request(
            "https://api.bilibili.com/x/relation/followings?vmid=$mid&pn=${page.coerceAtLeast(1)}&ps=30&order=desc&order_type=attention&type=0",
            cookie, "https://space.bilibili.com/$mid/relation/follow"
        ).optJSONObject("data") ?: return@withContext FollowingPage(emptyList(), false)
        val list = data.optJSONArray("list") ?: return@withContext FollowingPage(emptyList(), false)
        val items = buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val upMid = item.optLong("mid", 0L)
                if (upMid <= 0L) continue
                add(FollowedUp(
                    mid = upMid,
                    name = cleanHtml(item.optString("uname")).ifBlank { trOffMain("UP 主") },
                    face = CoverUrls.normalize(item.optString("face")),
                    sign = cleanHtml(item.optString("sign")).ifBlank { trOffMain("这个人很神秘，什么都没有写") },
                    official = (item.optJSONObject("official_verify")?.optInt("type", -1) ?: -1) >= 0
                ))
            }
        }
        val total = data.optInt("total", 0)
        FollowingPage(items, page * 30 < total)
    }

    suspend fun followingFeed(cookie: String, offset: String = ""): FollowingFeedPage = withContext(Dispatchers.IO) {
        val url = buildString {
            append("https://api.bilibili.com/x/polymer/web-dynamic/v1/feed/all?type=video")
            append("&page_size=20&timezone_offset=-480&features=itemOpusStyle")
            if (offset.isNotBlank()) append("&offset=").append(URLEncoder.encode(offset, "UTF-8"))
        }
        val data = request(url, cookie, "https://t.bilibili.com/").optJSONObject("data")
            ?: return@withContext FollowingFeedPage(emptyList(), "")
        val items = data.optJSONArray("items") ?: return@withContext FollowingFeedPage(emptyList(), "")
        val nextOffset = if (data.optBoolean("has_more", true)) data.optString("offset") else ""
        val videos = buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val modules = item.optJSONObject("modules") ?: continue
                val archive = modules.optJSONObject("module_dynamic")
                    ?.optJSONObject("major")?.optJSONObject("archive") ?: continue
                val bvid = archive.optString("bvid")
                if (bvid.isBlank()) continue
                val author = modules.optJSONObject("module_author")
                val play = archive.optJSONObject("stat")?.opt("play")
                val views = when (play) {
                    is Number -> formatCount(play.toInt())
                    is String -> play.ifBlank { "0" }
                    else -> "0"
                }
                val publishedAt = author?.optLong("pub_ts", 0L) ?: 0L
                add(VideoItem(
                    id = bvid,
                    title = cleanHtml(archive.optString("title")).ifBlank { trOffMain("无标题视频") },
                    author = author?.optString("name").orEmpty().ifBlank { trOffMain("未知 UP 主") },
                    description = cleanHtml(archive.optString("desc")).trim(),
                    duration = archive.optString("duration_text").ifBlank { "--:--" },
                    views = views,
                    date = formatRelativeDate(publishedAt),
                    tag = trOffMain("关注"),
                    cover = coverUrl(archive),
                    publishedAt = publishedAt
                ))
            }
        }.distinctBy { it.id }
        FollowingFeedPage(videos, nextOffset)
    }

    suspend fun comments(bvid: String, cookie: String, force: Boolean = false): List<VideoComment> {
        val key = "$bvid\u0000$cookie"
        if (!force) synchronized(commentsCache) {
            commentsCache[key]?.takeIf { SystemClock.elapsedRealtime() - it.time < COMMENTS_CACHE_MS }?.let { return it.comments }
        }
        return withContext(Dispatchers.IO) {
            val viewData = videoView(bvid, cookie)
                .optJSONObject("data") ?: error(trOffMain("视频信息暂时不可用"))
            val aid = viewData.optLong("aid", 0L)
            if (aid == 0L) return@withContext emptyList()
            val replies = request("https://api.bilibili.com/x/v2/reply?type=1&oid=$aid&pn=1&ps=20&sort=2", cookie)
                .optJSONObject("data")?.optJSONArray("replies") ?: return@withContext emptyList()
            val result = buildList {
                for (i in 0 until replies.length()) {
                    val item = replies.optJSONObject(i) ?: continue
                    val message = cleanHtml(item.optJSONObject("content")?.optString("message").orEmpty())
                    if (message.isBlank()) continue
                    add(VideoComment(
                        text = message,
                        author = item.optJSONObject("member")?.optString("uname", trOffMain("用户")) ?: trOffMain("用户"),
                        likes = item.optIntFlexible("like")
                    ))
                }
            }
            synchronized(commentsCache) {
                if (commentsCache.size >= CACHE_ENTRIES) commentsCache.remove(commentsCache.keys.first())
                commentsCache[key] = CachedComments(SystemClock.elapsedRealtime(), result)
            }
            result
        }
    }

    suspend fun pages(bvid: String, cookie: String): List<VideoPage> {
        val key = "$bvid\u0000$cookie"
        synchronized(pagesCache) {
            pagesCache[key]?.takeIf { SystemClock.elapsedRealtime() - it.time < PAGES_CACHE_MS }?.let { return it.pages }
        }
        return withContext(Dispatchers.IO) {
            val data = videoView(bvid, cookie)
                .optJSONObject("data") ?: return@withContext emptyList()
            val pageItems = data.optJSONArray("pages") ?: return@withContext emptyList()
            val defaultDimension = data.optJSONObject("dimension")
            val result = buildList {
                for (i in 0 until pageItems.length()) {
                    val item = pageItems.optJSONObject(i) ?: continue
                    val page = item.optInt("page", i + 1).coerceAtLeast(1)
                    val dimension = item.optJSONObject("dimension") ?: defaultDimension
                    add(VideoPage(
                        page = page,
                        title = cleanHtml(item.optString("part")).ifBlank { trOffMain("第%d集", page) },
                        duration = formatDuration(item.optIntFlexible("duration")),
                        cid = item.optLong("cid"),
                        aspectRatio = dimension?.let {
                            videoAspectRatio(it.optInt("width", 0), it.optInt("height", 0), it.optInt("rotate", 0))
                        }
                    ))
                }
            }
            if (result.isNotEmpty()) synchronized(pagesCache) {
                if (pagesCache.size >= CACHE_ENTRIES) pagesCache.remove(pagesCache.keys.first())
                pagesCache[key] = CachedPages(SystemClock.elapsedRealtime(), result)
            }
            result
        }
    }

    suspend fun favoriteFolders(cookie: String, mid: Long, aid: Long = 0L): List<FavoriteFolder> = withContext(Dispatchers.IO) {
        val folders = request("https://api.bilibili.com/x/v3/fav/folder/created/list-all?up_mid=$mid&rid=$aid&type=2", cookie)
            .optJSONObject("data")?.optJSONArray("list") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until folders.length()) {
                val item = folders.optJSONObject(i) ?: continue
                val id = item.optLong("id")
                if (id > 0L) add(FavoriteFolder(id, item.optString("title", trOffMain("收藏夹")), item.optInt("fav_state") == 1))
            }
        }
    }

    suspend fun favoriteVideos(cookie: String, mediaId: Long, page: Int = 1): VideoResults = withContext(Dispatchers.IO) {
        val data = request("https://api.bilibili.com/x/v3/fav/resource/list?media_id=$mediaId&pn=$page&ps=20&platform=web", cookie)
            .optJSONObject("data") ?: return@withContext VideoResults(emptyList(), false)
        val medias = data.optJSONArray("medias")
        val videos = buildList {
            if (medias != null) for (i in 0 until medias.length()) mediaToVideo(medias.optJSONObject(i))?.let(::add)
        }
        VideoResults(videos, data.optBoolean("has_more"))
    }

    suspend fun isFavoured(bvid: String, cookie: String): Boolean = withContext(Dispatchers.IO) {
        val aid = videoView(bvid, cookie).optJSONObject("data")?.optLong("aid") ?: 0L
        request("https://api.bilibili.com/x/v2/fav/video/favoured?aid=$aid", cookie)
            .optJSONObject("data")?.optBoolean("favoured") ?: false
    }

    suspend fun favoriteSelection(bvid: String, cookie: String): FavoriteSelection = withContext(Dispatchers.IO) {
        val aid = videoView(bvid, cookie).optJSONObject("data")?.optLong("aid") ?: 0L
        check(aid > 0L) { trOffMain("无法获取视频信息") }
        val user = profile(cookie)
        FavoriteSelection(aid, favoriteFolders(cookie, user.mid, aid))
    }

    suspend fun updateFavorites(selection: FavoriteSelection, selected: Set<Long>, cookie: String) = withContext(Dispatchers.IO) {
        val before = selection.folders.filter { it.selected }.map { it.id }.toSet()
        val add = selected - before
        val remove = before - selected
        if (add.isEmpty() && remove.isEmpty()) return@withContext
        val csrf = cookie.split(';').map { it.trim() }.firstOrNull { it.startsWith("bili_jct=") }
            ?.substringAfter('=').orEmpty()
        check(csrf.isNotBlank()) { trOffMain("登录已失效，请重新登录") }
        val params = mapOf("rid" to selection.aid.toString(), "type" to "2",
            "add_media_ids" to add.joinToString(","), "del_media_ids" to remove.joinToString(","), "csrf" to csrf)
        val body = params.entries.joinToString("&") { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
        request("https://api.bilibili.com/x/v3/fav/resource/deal", cookie, postBody = body)
    }

    suspend fun watchLater(cookie: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val items = request("https://api.bilibili.com/x/v2/history/toview", cookie)
            .optJSONObject("data")?.optJSONArray("list") ?: return@withContext emptyList()
        buildList { for (i in 0 until items.length()) mediaToVideo(items.optJSONObject(i))?.let(::add) }
    }

    /** 把视频移出稍后再看：先按 bvid 查询 aid，再调用删除接口。 */
    suspend fun removeWatchLater(cookie: String, video: VideoItem) = withContext(Dispatchers.IO) {
        val csrf = cookie.split(';').map { it.trim() }.firstOrNull { it.startsWith("bili_jct=") }
            ?.substringAfter('=').orEmpty()
        check(csrf.isNotBlank()) { trOffMain("登录已失效，请重新登录") }
        val aid = videoView(video.id, cookie).optJSONObject("data")?.optLong("aid", 0L)?.takeIf { it > 0L }
            ?: error(trOffMain("无法获取视频信息"))
        val body = "aid=$aid&csrf=${URLEncoder.encode(csrf, "UTF-8")}"
        request("https://api.bilibili.com/x/v2/history/toview/del", cookie, postBody = body)
    }

    /** 把视频加入稍后再看。 */
    suspend fun addWatchLater(cookie: String, video: VideoItem) = withContext(Dispatchers.IO) {
        val csrf = cookie.split(';').map { it.trim() }.firstOrNull { it.startsWith("bili_jct=") }
            ?.substringAfter('=').orEmpty()
        check(csrf.isNotBlank()) { trOffMain("登录已失效，请重新登录") }
        val aid = videoView(video.id, cookie).optJSONObject("data")?.optLong("aid", 0L)?.takeIf { it > 0L }
            ?: error(trOffMain("无法获取视频信息"))
        val body = "aid=$aid&csrf=${URLEncoder.encode(csrf, "UTF-8")}"
        request("https://api.bilibili.com/x/v2/history/toview/add", cookie, postBody = body)
    }

    /** 加入默认收藏夹（第一个）；已收藏在其他收藏夹时保留原选择。返回收藏夹名称。 */
    suspend fun addFavorite(cookie: String, video: VideoItem): String = withContext(Dispatchers.IO) {
        val selection = favoriteSelection(video.id, cookie)
        val folder = selection.folders.firstOrNull() ?: error(trOffMain("暂无收藏夹"))
        val selected = selection.folders.filter { it.selected }.map { it.id }.toSet() + folder.id
        updateFavorites(selection, selected, cookie)
        folder.title
    }

    /** 把视频移出所有收藏夹。 */
    suspend fun removeFavorite(cookie: String, video: VideoItem) = withContext(Dispatchers.IO) {
        updateFavorites(favoriteSelection(video.id, cookie), emptySet(), cookie)
    }

    /** 读取账号观看历史；max/viewAt 为上一页返回的 cursor，第一页传 0。 */
    suspend fun history(cookie: String, max: Long = 0L, viewAt: Long = 0L): HistoryPage = withContext(Dispatchers.IO) {
        val data = request(
            "https://api.bilibili.com/x/web-interface/history/cursor?max=$max&view_at=$viewAt&business=archive&ps=30",
            cookie, "https://www.bilibili.com/account/history"
        ).optJSONObject("data") ?: error(trOffMain("观看历史加载失败，请重试"))
        val cursor = data.optJSONObject("cursor")
        val list = data.optJSONArray("list") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val record = item.optJSONObject("history") ?: continue
                val bvid = record.optString("bvid")
                if (bvid.isBlank()) continue
                val duration = item.optIntFlexible("duration").coerceAtLeast(0)
                val progress = item.optIntFlexible("progress").coerceAtLeast(0)
                val viewedAt = item.optLong("view_at", 0L)
                add(HistoryEntry(
                    video = VideoItem(
                        id = bvid,
                        title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
                        author = item.optString("author_name").ifBlank { trOffMain("未知 UP 主") },
                        description = "",
                        duration = formatDuration(duration),
                        views = "",
                        date = formatRelativeDate(viewedAt),
                        tag = trOffMain("视频"),
                        cover = coverUrl(item)
                    ),
                    page = record.optInt("page", 1).coerceAtLeast(1),
                    totalPages = item.optInt("videos", 1).coerceAtLeast(1),
                    progressSeconds = progress,
                    durationSeconds = duration,
                    viewedAt = viewedAt,
                    finished = item.optInt("is_finish", 0) == 1 ||
                        (duration > 0 && progress >= duration - 5)
                ))
            }
        }
        HistoryPage(
            items = entries,
            cursorMax = cursor?.optLong("max", 0L) ?: 0L,
            cursorViewAt = cursor?.optLong("view_at", 0L) ?: 0L,
            hasMore = list.length() >= 30
        )
    }

    private fun guestBuvidCookie(): String {
        guestBuvid?.let { return it }
        synchronized(this) {
            guestBuvid?.let { return it }
            val data = runCatching {
                request("https://api.bilibili.com/x/frontend/finger/spi", "", allowLoggedOut = true)
                    .optJSONObject("data")
            }.getOrNull()
            val value = listOfNotNull(
                data?.optString("b_3")?.takeIf { it.isNotBlank() }?.let { "buvid3=$it" },
                data?.optString("b_4")?.takeIf { it.isNotBlank() }?.let { "buvid4=$it" }
            ).joinToString("; ")
            guestBuvid = value
            return value
        }
    }

    /** 影视搜索需要访客 buvid；账号 Cookie 已包含时不重复添加。 */
    private fun searchCookie(cookie: String): String =
        if (cookie.contains("buvid3=")) cookie
        else listOf(cookie, guestBuvidCookie()).filter { it.isNotBlank() }.joinToString("; ")

    suspend fun pgcList(seasonType: Int, page: Int, cookie: String): PgcPage = withContext(Dispatchers.IO) {
        val type = if (seasonType == 2) 2 else 1
        val url = "https://api.bilibili.com/pgc/season/index/result?season_type=$type&order=3&st=1&sort=0" +
            "&page=${page.coerceAtLeast(1)}&season_version=-1&area=-1&is_finish=-1&copyright=-1" +
            "&season_status=-1&season_month=-1&year=-1&style_id=-1&spell=&vmid=&page_size=20&type=1"
        val data = request(url, cookie).optJSONObject("data")
            ?: return@withContext PgcPage(emptyList(), false)
        val list = data.optJSONArray("list") ?: return@withContext PgcPage(emptyList(), false)
        val items = buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val seasonId = item.optLong("season_id", 0L)
                if (seasonId <= 0L) continue
                add(PgcItem(
                    seasonId = seasonId,
                    title = cleanHtml(item.optString("title")).ifBlank { trOffMain("未命名%s", trOffMain(if (type == 1) "番剧" else "电影")) },
                    cover = coverUrl(item),
                    indexShow = item.optString("index_show").trim(),
                    badge = item.optString("badge").trim(),
                    rating = item.optString("rating").trim(),
                    seasonType = type
                ))
            }
        }
        PgcPage(items, list.length() >= 20)
    }

    suspend fun searchPgc(keyword: String, cookie: String): List<PgcItem> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        val requestCookie = searchCookie(cookie)
        var lastError: Exception? = null
        var succeeded = false
        val items = buildList {
            for (type in listOf("media_bangumi", "media_ft")) {
                try {
                    val data = request(
                        "https://api.bilibili.com/x/web-interface/search/type?search_type=$type&keyword=$encoded&page=1",
                        requestCookie, "https://search.bilibili.com/"
                    ).optJSONObject("data") ?: continue
                    val result = data.optJSONArray("result") ?: continue
                    succeeded = true
                    val seasonType = if (type == "media_ft") 2 else 1
                    for (i in 0 until result.length()) {
                        val item = result.optJSONObject(i) ?: continue
                        val seasonId = item.optLong("season_id", 0L)
                        if (seasonId <= 0L) continue
                        val badge = item.optJSONArray("badges")?.optJSONObject(0)?.optString("text").orEmpty()
                        val score = item.optJSONObject("media_score")?.optDouble("score", 0.0) ?: 0.0
                        add(PgcItem(
                            seasonId = seasonId,
                            title = cleanHtml(item.optString("title")).ifBlank {
                                trOffMain("未命名%s", trOffMain(if (seasonType == 2) "电影" else "番剧"))
                            },
                            cover = coverUrl(item),
                            indexShow = item.optString("index_show").trim(),
                            badge = badge,
                            rating = if (score > 0.0) String.format(Locale.CHINA, "%.1f", score) else "",
                            seasonType = seasonType
                        ))
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    lastError = error
                }
            }
        }.distinctBy { it.seasonId }
        if (!succeeded && lastError != null) throw lastError!!
        items
    }

    suspend fun pgcSeason(seasonId: Long, cookie: String): PgcSeason = withContext(Dispatchers.IO) {
        val result = request("https://api.bilibili.com/pgc/view/web/season?season_id=$seasonId", cookie)
            .optJSONObject("result") ?: error(trOffMain("视频信息暂时不可用"))
        val episodeItems = result.optJSONArray("episodes") ?: JSONArray()
        val episodes = buildList {
            for (i in 0 until episodeItems.length()) {
                val item = episodeItems.optJSONObject(i) ?: continue
                val epId = item.optLong("id", 0L)
                if (epId <= 0L) continue
                add(PgcEpisode(
                    epId = epId,
                    cid = item.optLong("cid", 0L),
                    title = cleanHtml(item.optString("title")).ifBlank { trOffMain("第%d集", i + 1) },
                    longTitle = cleanHtml(item.optString("long_title")),
                    duration = formatDuration((item.optLong("duration", 0L) / 1000L).toInt()),
                    cover = coverUrl(item),
                    badge = item.optString("badge").ifBlank {
                        item.optJSONArray("badges")?.optJSONObject(0)?.optString("text").orEmpty()
                    }
                ))
            }
        }
        val areas = buildList {
            val array = result.optJSONArray("areas") ?: return@buildList
            for (i in 0 until array.length()) {
                array.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let(::add)
            }
        }
        val styles = buildList {
            val array = result.optJSONArray("styles")
            if (array != null) {
                for (i in 0 until array.length()) {
                    array.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            } else {
                addAll(result.optString("styles").split('/').map { it.trim() }.filter { it.isNotBlank() })
            }
        }
        val score = result.optJSONObject("rating")?.optDouble("score", 0.0) ?: 0.0
        PgcSeason(
            seasonId = result.optLong("season_id", seasonId),
            title = cleanHtml(result.optString("title")).ifBlank { trOffMain("未命名%s", trOffMain("视频")) },
            cover = CoverUrls.normalize(result.optString("cover")),
            summary = cleanHtml(result.optString("evaluate")).trim(),
            rating = if (score > 0.0) String.format(Locale.CHINA, "%.1f", score) else "",
            subtitle = (areas + styles).distinct().joinToString(" · "),
            episodes = episodes
        )
    }

    private fun mediaToVideo(item: JSONObject?): VideoItem? {
        item ?: return null
        val bvid = item.optString("bvid").ifBlank { item.optString("bv_id") }
        if (bvid.isBlank()) return null
        val owner = item.optJSONObject("upper") ?: item.optJSONObject("owner")
        val stats = item.optJSONObject("cnt_info") ?: item.optJSONObject("stat")
        return VideoItem(
            id = bvid,
            title = cleanHtml(item.optString("title")).ifBlank { trOffMain("无标题视频") },
            author = owner?.optString("name", trOffMain("未知 UP 主")) ?: item.optString("author", trOffMain("未知 UP 主")),
            description = cleanHtml(item.optString("intro").ifBlank { item.optString("desc") }).ifBlank { trOffMain("暂无简介") },
            duration = formatDuration(item.optIntFlexible("duration")),
            views = formatCount(if (stats?.has("view") == true) stats.optIntFlexible("view") else stats?.optIntFlexible("play") ?: item.optIntFlexible("play")),
            date = formatRelativeDate(item.optLong("pubtime", item.optLong("pubdate", 0L))),
            tag = item.optString("tname").ifBlank { "视频" },
            cover = coverUrl(item),
            publishedAt = item.optLong("pubtime", item.optLong("pubdate", 0L))
        )
    }

    suspend fun profile(cookie: String): UserProfile = withContext(Dispatchers.IO) {
        val data = request("https://api.bilibili.com/x/web-interface/nav", cookie).optJSONObject("data") ?: error("profile unavailable")
        val mid = data.optLong("mid", 0L)
        val stats = runCatching { request("https://api.bilibili.com/x/relation/stat?vmid=$mid", cookie).optJSONObject("data") }
            .rethrowCancellation().getOrNull()
        UserProfile(
            mid = data.optLong("mid", 0L),
            name = data.optString("uname", trOffMain("哔哩哔哩用户")),
            level = data.optInt("level_info", 0).takeIf { it > 0 } ?: data.optJSONObject("level_info")?.optInt("current_level", 0) ?: 0,
            following = stats?.optInt("following", -1) ?: -1,
            followers = stats?.optInt("follower", -1) ?: -1,
            coins = data.optDouble("money", 0.0).let { String.format(Locale.CHINA, "%.1f", it) }
        )
    }

    suspend fun playback(bvid: String, cookie: String, page: Int = 1): PlaybackSource = withContext(Dispatchers.IO) {
        val view = videoView(bvid, cookie)
        val pages = view.optJSONObject("data")?.optJSONArray("pages") ?: error("video pages unavailable")
        val cid = pages.optJSONObject(page.coerceAtLeast(1) - 1)?.optLong("cid", 0L) ?: 0L
        if (cid == 0L) error("video cid unavailable")

        val playUrl = request(
            "https://api.bilibili.com/x/player/playurl?bvid=${URLEncoder.encode(bvid, "UTF-8")}&cid=$cid&qn=64&fnval=16&fnver=0&fourk=0",
            cookie
        )
        val data = playUrl.optJSONObject("data") ?: error("play url unavailable")
        val dashVideo = data.optJSONObject("dash")?.optJSONArray("video")
        val videoCandidates = dashVideo?.let { array -> (0 until array.length()).mapNotNull { array.optJSONObject(it) } }.orEmpty()
        val videoItem = videoCandidates.filter { it.optString("codecs").startsWith("avc1", ignoreCase = true) }
            .maxByOrNull { it.optInt("height", 0) }
            ?: videoCandidates.maxByOrNull { it.optInt("height", 0) }
        fun mediaAddresses(item: JSONObject?): List<String> {
            val backups = item?.optJSONArray("backupUrl") ?: item?.optJSONArray("backup_url")
            return PlaybackPolicy.mediaUrls(item?.optString("baseUrl").orEmpty().ifBlank { item?.optString("base_url").orEmpty() },
                backups?.let { array -> (0 until array.length()).map { array.optString(it) } }.orEmpty())
        }
        val videoAddresses = mediaAddresses(videoItem)
        val videoUrl = videoAddresses.firstOrNull().orEmpty()
        val dashAudio = data.optJSONObject("dash")?.optJSONArray("audio")
        val audioCandidates = dashAudio?.let { array -> (0 until array.length()).mapNotNull { array.optJSONObject(it) } }.orEmpty()
        val dashItem = audioCandidates.filter { it.optString("codecs").startsWith("mp4a", ignoreCase = true) }
            .maxByOrNull { it.optInt("bandwidth", 0) }
            ?: audioCandidates.maxByOrNull { it.optInt("bandwidth", 0) }
        val audioAddresses = mediaAddresses(dashItem)
        val dashUrl = audioAddresses.firstOrNull().orEmpty()
        val durl = PlaybackPolicy.mediaUrl(data.optJSONArray("durl")?.optJSONObject(0)?.optString("url").orEmpty(), emptyList())
        if (videoUrl.isBlank() && durl.isBlank()) error(trOffMain("视频暂无可用的下载地址"))
        val safeVideoUrl = videoUrl.ifBlank { durl }
        val safeAudioUrl = dashUrl.ifBlank { durl.ifBlank { videoUrl } }
        PlaybackSource(
            videoUrl = safeVideoUrl.replace("http://", "https://"),
            audioUrl = safeAudioUrl.replace("http://", "https://"),
            videoBackups = videoAddresses.drop(1), audioBackups = audioAddresses.drop(1)
        )
    }

    suspend fun audioUrl(bvid: String, cookie: String, page: Int): String {
        return playback(bvid, cookie, page).audioUrl.also { check(PlaybackPolicy.allows(it)) { trOffMain("音频地址不可用") } }
    }

    private fun request(url: String, cookie: String, referer: String = REFERER, allowLoggedOut: Boolean = false, postBody: String? = null): JSONObject {
        var lastError: IOException? = null
        repeat(if (postBody == null) 2 else 1) { attempt ->
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = false
                connection.requestMethod = if (postBody == null) "GET" else "POST"
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Referer", referer)
                if (cookie.isNotBlank()) connection.setRequestProperty("Cookie", cookie)
                if (postBody != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    connection.outputStream.use { it.write(postBody.toByteArray(Charsets.UTF_8)) }
                }

                val responseCode = connection.responseCode
                val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (responseCode !in 200..299) {
                    throw BiliApiException(trOffMain("网络请求失败（%s）", responseCode))
                }
                val json = JSONObject(body)
                val apiCode = json.optInt("code", 0)
                if (apiCode != 0 && !(allowLoggedOut && apiCode == -101)) {
                    throw BiliApiException(json.optString("message").ifBlank { trOffMain("哔哩哔哩接口暂不可用（%s）", apiCode) })
                }
                return json
            } catch (error: BiliApiException) {
                throw error
            } catch (error: IOException) {
                lastError = error
                if (attempt == 0) Thread.sleep(250L)
            } finally {
                connection.disconnect()
            }
        }
        throw lastError ?: IOException(trOffMain("网络连接失败"))
    }
}

internal class BiliApiException(message: String) : IOException(message)

private fun <T> Result<T>.rethrowCancellation(): Result<T> {
    exceptionOrNull()?.let { if (it is CancellationException) throw it }
    return this
}

private fun startBackgroundPlayback(context: Context, queue: SavedAudioQueue) {
    val track = queue.tracks[queue.index]
    val token = AudioQueueStore.request(context, queue)
    val intent = Intent(context, AudioPlaybackService::class.java).apply {
        action = AudioPlaybackService.ACTION_PLAY
        putExtra(AudioPlaybackService.EXTRA_QUEUE_REQUEST, token)
        putExtra(AudioPlaybackService.EXTRA_TITLE, "${track.videoTitle} · P${track.page}")
        putExtra(AudioPlaybackService.EXTRA_AUTHOR, track.author)
    }
    ContextCompat.startForegroundService(context, intent)
}

private fun sendAudioCommand(context: Context, action: String, value: Int) {
    val intent = Intent(context, AudioPlaybackService::class.java).apply {
        this.action = action
        when (action) {
            AudioPlaybackService.ACTION_SET_TIMER -> putExtra(AudioPlaybackService.EXTRA_MINUTES, value)
            AudioPlaybackService.ACTION_SET_REPEAT -> putExtra(AudioPlaybackService.EXTRA_REPEAT_MODE, value)
        }
    }
    context.startService(intent)
}

private fun JSONObject.optIntFlexible(key: String): Int {
    val value = opt(key)
    return when (value) {
        is Number -> value.toInt()
        else -> value?.toString()?.replace(",", "")?.toIntOrNull() ?: 0
    }
}

private fun cleanHtml(value: String): String = value
    .replace(Regex("<[^>]*>"), "")
    .replace("&amp;", "&")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .trim()

private fun formatCount(value: Int): String {
    if (currentUiLanguage() == AppLanguage.ENGLISH) {
        return when {
            value >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", value / 1_000_000_000f)
            value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
            value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000f)
            else -> value.toString()
        }
    }
    return when {
        value >= 100_000_000 -> String.format(Locale.CHINA, "%.1f亿", value / 100_000_000f)
        value >= 10_000 -> String.format(Locale.CHINA, "%.1f万", value / 10_000f)
        else -> value.toString()
    }
}

internal fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "--:--"
    val minutes = seconds / 60
    val remaining = seconds % 60
    return String.format(Locale.CHINA, "%d:%02d", minutes, remaining)
}

private fun formatMillis(value: Long): String {
    if (value <= 0L) return "0:00"
    val totalSeconds = value / 1000L
    return String.format(Locale.CHINA, "%d:%02d", totalSeconds / 60L, totalSeconds % 60L)
}

internal fun formatRelativeDate(timestamp: Long): String {
    if (timestamp <= 0L) return trOffMain("最新")
    val elapsed = (System.currentTimeMillis() / 1000L - timestamp).coerceAtLeast(0L)
    return when {
        elapsed < 3600L -> trOffMain("刚刚")
        elapsed < 86_400L -> trOffMain("%d 小时前", elapsed / 3600L)
        elapsed < 2_592_000L -> trOffMain("%d 天前", elapsed / 86_400L)
        else -> trOffMain("近期")
    }
}

private fun loadSession(context: Context): String = context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getString("cookie", "").orEmpty()

private fun saveSession(context: Context, cookie: String) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit().putString("cookie", cookie).apply()
}

private fun loadContinueVideoInBackground(context: Context): Boolean =
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getBoolean("continue_video_in_background", false)

private fun loadDefaultQuality(context: Context): Int =
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getInt("default_player_quality", 0)

internal fun loadShowPgcTab(context: Context): Boolean =
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getBoolean("show_pgc_tab", true)

private fun saveShowPgcTab(context: Context, show: Boolean) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit()
        .putBoolean("show_pgc_tab", show)
        .apply()
}

private fun saveDefaultQuality(context: Context, quality: Int) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit()
        .putInt("default_player_quality", quality)
        .apply()
}

internal fun resolveStartPage(requestedStartPage: Int, savedPage: Int): Int =
    if (requestedStartPage > 1) requestedStartPage else savedPage.coerceAtLeast(1)

private fun loadLastVideoPage(context: Context, bvid: String): Int =
    context.getSharedPreferences("video_pages", Context.MODE_PRIVATE).getInt(bvid, 1)

private fun saveLastVideoPage(context: Context, bvid: String, page: Int) {
    context.getSharedPreferences("video_pages", Context.MODE_PRIVATE).edit().putInt(bvid, page).apply()
}

private fun saveContinueVideoInBackground(context: Context, enabled: Boolean) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit()
        .putBoolean("continue_video_in_background", enabled)
        .apply()
}
