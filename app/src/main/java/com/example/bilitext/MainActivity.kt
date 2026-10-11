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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import java.io.IOException
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

private val Ink = Color(0xFFF2EEE5)
private val Muted = Color(0xFF9A9A98)
private val Dim = Color(0xFF676966)
private val Canvas = Color(0xFF0D0F11)
private val Panel = Color(0xFF15181B)
private val PanelRaised = Color(0xFF1B1F23)
private val Line = Color(0xFF2B3034)
private val Signal = Color(0xFFF4D35E)
private val SignalSoft = Color(0xFF352F1B)
private const val BROWSER_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"

private enum class Screen { HOME, SEARCH, PROFILE, DETAIL, AUDIO_PLAYER, AUTHOR_VIDEOS, SETTINGS, LOGIN_WEB, FAVORITES, WATCH_LATER }

private data class VideoItem(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val duration: String,
    val views: String,
    val date: String,
    val tag: String,
    val url: String = "https://www.bilibili.com/video/$id"
)

private data class UserProfile(
    val mid: Long,
    val name: String,
    val level: Int,
    val following: Int,
    val followers: Int,
    val coins: String
)

private data class VideoComment(
    val text: String,
    val author: String,
    val likes: Int
)

private data class VideoPage(
    val page: Int,
    val title: String,
    val duration: String
)

private data class AuthorVideos(
    val mid: Long,
    val name: String,
    val videos: List<VideoItem>
)

private data class PlaybackSource(
    val videoUrl: String,
    val audioUrl: String
)

private data class PlayerQuality(val label: String, val qn: Int)

private val playerQualities = listOf(
    PlayerQuality("自动", 0),
    PlayerQuality("1080P", 80),
    PlayerQuality("720P", 64),
    PlayerQuality("480P", 32),
    PlayerQuality("360P", 16)
)

private val playerRates = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

private val demoVideos = listOf(
    VideoItem("BV1PTHS6MEC5", "极限战场首曝：首测实机展示", "极限战场", "热门视频，打开后可直接在应用内播放。", "08:26", "447.3万", "刚刚", "热门"),
    VideoItem("BV1rAp46vEaB", "《绝区零》3.3 版本 PV：重返天空的旅程", "绝区零", "热门视频，打开后可直接在应用内播放。", "01:42", "热门", "近期", "游戏"),
    VideoItem("BV1h4pb6oEWC", "《绝区零》3.3 版本前瞻特别节目", "绝区零", "热门视频，打开后可直接在应用内播放。", "52:18", "热门", "近期", "游戏"),
    VideoItem("BV1DRHU6LELy", "2026 英雄联盟全球总决赛主题曲《KNOW MY NAME》", "英雄联盟", "热门视频，打开后可直接在应用内播放。", "04:08", "热门", "近期", "音乐"),
    VideoItem("BV12gpt6UER4", "三年之期已到，恭迎世一上归位！", "哔哩哔哩", "热门视频，打开后可直接在应用内播放。", "10:36", "热门", "近期", "赛事")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.rgb(13, 15, 17)
        window.navigationBarColor = AndroidColor.rgb(13, 15, 17)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        setContent { BiliTextTheme { BiliTextApp() } }
    }
}

@Composable
private fun BiliTextTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Signal,
            onPrimary = Color(0xFF17140A),
            background = Canvas,
            surface = Panel,
            onSurface = Ink,
            onBackground = Ink,
            outline = Line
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

@Composable
private fun BiliTextApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screenName by rememberSaveable { mutableStateOf(Screen.SEARCH.name) }
    var previousScreenName by rememberSaveable { mutableStateOf(Screen.SEARCH.name) }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var selectedVideo by remember { mutableStateOf<VideoItem?>(null) }
    var isLoggedIn by rememberSaveable { mutableStateOf(loadSession(context).isNotBlank()) }
    var cookie by remember { mutableStateOf(loadSession(context)) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var videos by remember { mutableStateOf(demoVideos) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    var searchRequestId by remember { mutableStateOf(0) }
    var searchPage by rememberSaveable { mutableStateOf(1) }
    var searchLoadingMore by remember { mutableStateOf(false) }
    var searchHasMore by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var libraryVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var libraryLoading by remember { mutableStateOf(false) }
    var libraryError by remember { mutableStateOf("") }
    var authorVideos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var authorMid by remember { mutableStateOf(0L) }
    var authorName by remember { mutableStateOf("") }
    var authorLoading by remember { mutableStateOf(false) }
    var authorError by remember { mutableStateOf("") }
    var isAudioLoading by remember { mutableStateOf(false) }
    var audioStatus by remember { mutableStateOf("") }
    var audioVideo by remember { mutableStateOf<VideoItem?>(null) }
    var audioPreviousScreen by rememberSaveable { mutableStateOf(Screen.DETAIL.name) }
    var continueVideoInBackground by rememberSaveable { mutableStateOf(loadContinueVideoInBackground(context)) }

    fun openVideo(video: VideoItem) {
        previousScreenName = screenName
        selectedId = video.id
        selectedVideo = video
        screenName = Screen.DETAIL.name
    }

    fun search(query: String, page: Int = 1) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return
        searchText = cleanQuery
        screenName = Screen.SEARCH.name
        if (page == 1) {
            isLoading = true
            searchPage = 1
        } else {
            searchLoadingMore = true
        }
        errorText = ""
        val requestId = ++searchRequestId
        scope.launch {
            val result = runCatching { BiliApi.search(cleanQuery, cookie, page) }.rethrowCancellation()
            if (requestId != searchRequestId) return@launch
            result.onSuccess {
                val localResults = demoVideos.filter { item -> item.title.contains(cleanQuery, true) || item.description.contains(cleanQuery, true) }
                if (page == 1) {
                    videos = if (it.isEmpty()) localResults else it
                    searchPage = 1
                } else {
                    val existingIds = videos.asSequence().map { item -> item.id }.toSet()
                    videos = videos + it.filterNot { item -> item.id in existingIds }
                    searchPage = page
                }
                searchHasMore = it.size >= 20
                if (videos.isEmpty()) errorText = "没有找到相关内容"
            }.onFailure {
                if (page == 1) {
                    videos = demoVideos.filter { item -> item.title.contains(cleanQuery, true) || item.description.contains(cleanQuery, true) }
                    errorText = if (videos.isEmpty()) "暂时无法连接，换个关键词试试" else "网络暂不可用，已显示本地示例"
                } else {
                    errorText = "下一页加载失败，请重试"
                }
            }
            isLoading = false
            searchLoadingMore = false
        }
    }

    fun openLibrary(target: Screen) {
        screenName = target.name
        libraryLoading = true
        libraryError = ""
        scope.launch {
            val result = runCatching {
                when (target) {
                    Screen.FAVORITES -> {
                        val currentProfile = profile ?: BiliApi.profile(cookie).also { profile = it }
                        BiliApi.favoriteVideos(cookie, currentProfile.mid)
                    }
                    Screen.WATCH_LATER -> BiliApi.watchLater(cookie)
                    else -> emptyList()
                }
            }.rethrowCancellation()
            result.onSuccess { items ->
                libraryVideos = items
                if (items.isEmpty()) libraryError = "这里暂时没有内容"
            }.onFailure { libraryError = it.message ?: "暂时无法加载内容" }
            libraryLoading = false
        }
    }

    fun openAuthor(video: VideoItem) {
        previousScreenName = screenName
        screenName = Screen.AUTHOR_VIDEOS.name
        authorName = video.author
        authorLoading = true
        authorError = ""
        scope.launch {
            runCatching { BiliApi.authorVideos(video.id, cookie) }
                .onSuccess { result ->
                    authorMid = result.mid
                    authorName = result.name.ifBlank { video.author }
                    authorVideos = result.videos
                    if (result.videos.isEmpty()) authorError = "这个 UP 主暂时没有可显示的视频"
                }
                .onFailure { authorError = it.message ?: "UP 主视频暂时无法加载" }
            authorLoading = false
        }
    }

    LaunchedEffect(isLoggedIn, cookie) {
        if (isLoggedIn && cookie.isNotBlank() && profile == null) {
            profile = runCatching { BiliApi.profile(cookie) }.rethrowCancellation().getOrNull()
        }
    }

    BackHandler(enabled = screenName != Screen.SEARCH.name && screenName != Screen.PROFILE.name) {
        screenName = when (runCatching { Screen.valueOf(screenName) }.getOrDefault(Screen.SEARCH)) {
            Screen.DETAIL -> previousScreenName
            Screen.AUDIO_PLAYER -> audioPreviousScreen
            Screen.AUTHOR_VIDEOS -> previousScreenName
            Screen.SETTINGS -> Screen.PROFILE.name
            Screen.LOGIN_WEB, Screen.FAVORITES, Screen.WATCH_LATER -> Screen.PROFILE.name
            else -> Screen.SEARCH.name
        }
    }

    fun completeLogin(newCookie: String) {
        cookie = newCookie
        isLoggedIn = true
        saveSession(context, newCookie)
        screenName = Screen.PROFILE.name
        scope.launch {
            profile = runCatching { BiliApi.profile(newCookie) }.rethrowCancellation().getOrNull()
        }
    }

    fun logout() {
        cookie = ""
        isLoggedIn = false
        profile = null
        saveSession(context, "")
        screenName = Screen.PROFILE.name
    }

    fun playInBackground(video: VideoItem) {
        isAudioLoading = true
        audioStatus = ""
        scope.launch {
            val result = runCatching { BiliApi.audioUrl(video.id, cookie) }.rethrowCancellation()
            result.onSuccess { audioUrl ->
                startBackgroundPlayback(context, video, audioUrl)
                audioVideo = video
                audioPreviousScreen = screenName
                screenName = Screen.AUDIO_PLAYER.name
                audioStatus = "后台播放已启动，可在通知栏或锁屏控制"
            }.onFailure {
                audioStatus = "音频地址获取失败，请先登录或打开原视频播放"
            }
            isAudioLoading = false
        }
    }

    val screen = runCatching { Screen.valueOf(screenName) }.getOrDefault(Screen.SEARCH).let {
        if (it == Screen.HOME) Screen.SEARCH else it
    }
    when (screen) {
        Screen.LOGIN_WEB -> LoginWebScreen(
            onClose = { screenName = Screen.PROFILE.name },
            onLoggedIn = ::completeLogin
        )
        Screen.FAVORITES, Screen.WATCH_LATER -> LibraryScreen(
            title = if (screen == Screen.FAVORITES) "收藏的视频" else "稍后再看",
            videos = libraryVideos,
            isLoading = libraryLoading,
            errorText = libraryError,
            onBack = { screenName = Screen.PROFILE.name },
            onOpenVideo = ::openVideo
        )
        Screen.AUTHOR_VIDEOS -> AuthorVideosScreen(
            title = if (authorName.isBlank()) "UP 主视频" else authorName,
            videos = authorVideos,
            isLoading = authorLoading,
            errorText = authorError,
            onBack = { screenName = previousScreenName },
            onOpenVideo = ::openVideo
        )
        Screen.SETTINGS -> SettingsScreen(
            continueVideoInBackground = continueVideoInBackground,
            onBack = { screenName = Screen.PROFILE.name },
            onContinueVideoInBackgroundChanged = {
                continueVideoInBackground = it
                saveContinueVideoInBackground(context, it)
            }
        )
        Screen.DETAIL -> {
            val video = selectedVideo ?: videos.firstOrNull { it.id == selectedId } ?: demoVideos.first()
            DetailScreen(
                video = video,
                cookie = cookie,
                onBack = { screenName = previousScreenName },
                onPlayInBackground = { playInBackground(video) },
                onOpenAuthor = { openAuthor(video) },
                continueVideoInBackground = continueVideoInBackground,
                isAudioLoading = isAudioLoading,
                audioStatus = audioStatus
            )
        }
        Screen.AUDIO_PLAYER -> {
            val video = audioVideo
            if (video != null) {
                AudioPlayerScreen(
                    video = video,
                    onBack = { screenName = audioPreviousScreen }
                )
            } else {
                screenName = Screen.SEARCH.name
            }
        }
        else -> AppScaffold(
            selected = screen,
            isLoggedIn = isLoggedIn,
            onNavigate = { target -> screenName = target.name },
            onSearch = ::search,
            onLoadMore = { search(searchText, searchPage + 1) },
            onOpenVideo = ::openVideo,
            videos = videos,
            searchText = searchText,
            onSearchTextChanged = { searchText = it },
            isLoading = isLoading,
            isLoadingMore = searchLoadingMore,
            hasMore = searchHasMore,
            errorText = errorText,
            onLogin = { screenName = Screen.LOGIN_WEB.name },
            onShowLoginDialog = { showLoginDialog = true },
            profile = profile,
            onRefreshProfile = {
                scope.launch { profile = runCatching { BiliApi.profile(cookie) }.rethrowCancellation().getOrNull() }
            },
            onLogout = ::logout,
            onOpenLibrary = ::openLibrary,
            onOpenSettings = { screenName = Screen.SETTINGS.name }
        )
    }

    if (showLoginDialog) {
        LoginDialog(
            onDismiss = { showLoginDialog = false },
            onOpenWebLogin = {
                showLoginDialog = false
                screenName = Screen.LOGIN_WEB.name
            }
        )
    }
}

@Composable
private fun AppScaffold(
    selected: Screen,
    isLoggedIn: Boolean,
    onNavigate: (Screen) -> Unit,
    onSearch: (String) -> Unit,
    onLoadMore: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    videos: List<VideoItem>,
    searchText: String,
    onSearchTextChanged: (String) -> Unit,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorText: String,
    onLogin: () -> Unit,
    onShowLoginDialog: () -> Unit,
    profile: UserProfile?,
    onRefreshProfile: () -> Unit,
    onLogout: () -> Unit,
    onOpenLibrary: (Screen) -> Unit,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        containerColor = Canvas,
        bottomBar = {
            BottomNav(selected = selected, onNavigate = onNavigate)
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selected) {
                Screen.SEARCH -> SearchScreen(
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
                Screen.PROFILE -> ProfileScreen(
                    isLoggedIn = isLoggedIn,
                    profile = profile,
                    onLogin = onLogin,
                    onShowLoginDialog = onShowLoginDialog,
                    onRefresh = onRefreshProfile,
                    onLogout = onLogout,
                    onOpenLibrary = onOpenLibrary,
                    onOpenSettings = onOpenSettings
                )
                else -> Unit
            }
        }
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
private fun HomeScreen(
    isLoggedIn: Boolean,
    onNavigate: (Screen) -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onLogin: () -> Unit,
    videos: List<VideoItem>,
    isRefreshing: Boolean,
    refreshMessage: String,
    onRefresh: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Header("哔哩文字", action = {
                Row {
                    IconButton(onClick = onRefresh, enabled = !isRefreshing) {
                        if (isRefreshing) {
                            CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(19.dp))
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "刷新推荐", tint = Ink)
                        }
                    }
                    IconButton(onClick = { onNavigate(Screen.SEARCH) }) {
                        Icon(Icons.Default.Search, contentDescription = "搜索", tint = Ink)
                    }
                    IconButton(onClick = { onNavigate(Screen.PROFILE) }) {
                        Icon(Icons.Default.Person, contentDescription = "个人", tint = Ink)
                    }
                }
            })
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("今天想看什么？", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Spacer(Modifier.height(8.dp))
                Text("纯文字浏览，先读标题，再决定要不要播放。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(22.dp))
                if (!isLoggedIn) LoginStrip(onLogin)
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("为你推荐", style = MaterialTheme.typography.titleLarge, color = Ink)
                    Spacer(Modifier.width(10.dp))
                    Text("${videos.size} 条", style = MaterialTheme.typography.labelMedium, color = Signal)
                }
                if (refreshMessage.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(refreshMessage, color = Dim, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
        itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
            VideoCard(index = index + 1, video = video, onClick = { onOpenVideo(video) })
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun LoginStrip(onLogin: () -> Unit) {
    Surface(
        color = SignalSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0xFF6B5D27)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onLogin)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = Signal, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("登录你的哔哩哔哩账号", color = Ink, style = MaterialTheme.typography.titleMedium)
                Text("同步关注、收藏和个人信息", color = Color(0xFFC7B977), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(Icons.Default.Login, contentDescription = "登录", tint = Signal, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun VideoCard(index: Int, video: VideoItem, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Text(String.format(Locale.CHINA, "%02d", index), color = Dim, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(30.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, color = Ink, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(7.dp))
                Text(video.description, color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(video.tag, color = Signal, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(10.dp))
                    Text(video.author, color = Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(10.dp))
                    Text(video.views + " 播放", color = Dim, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(video.duration, color = Muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SearchScreen(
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
    Column(Modifier.fillMaxSize()) {
        Header("搜索")
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChanged,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("搜索视频标题、UP 主或关键词", color = Dim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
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
                Icon(Icons.Default.Search, contentDescription = "开始搜索", tint = Signal)
            }
        }
        if (isLoading) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("正在查找文字结果…", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (text.isBlank()) "搜索结果" else "“$text” 的结果", style = MaterialTheme.typography.titleLarge, color = Ink)
                Spacer(Modifier.width(10.dp))
                Text("${videos.size} 条", color = Signal, style = MaterialTheme.typography.labelMedium)
            }
            if (errorText.isNotBlank()) {
                Text(errorText, color = Color(0xFFC9A96B), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp))
            }
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, onClick = { onOpenVideo(video) })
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
                                Text("正在加载下一页…", color = Muted)
                            } else {
                                Text("加载下一页", color = Ink)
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
    onOpenVideo: (VideoItem) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Divider(color = Line)
        when {
            isLoading -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("正在加载…", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { Text(errorText, color = Color(0xFFC9A96B), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp)) }
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, onClick = { onOpenVideo(video) })
                }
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
    onOpenVideo: (VideoItem) -> Unit
) {
    var query by rememberSaveable(title) { mutableStateOf("") }
    val filteredVideos = remember(videos, query) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) videos else videos.filter {
            it.title.contains(cleanQuery, ignoreCase = true) || it.description.contains(cleanQuery, ignoreCase = true)
        }
    }
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Divider(color = Line)
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("搜索该 UP 主的视频", color = Dim) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Signal,
                    unfocusedBorderColor = Line,
                    focusedTextColor = Ink,
                    unfocusedTextColor = Ink,
                    cursorColor = Signal
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
        when {
            isLoading -> Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("正在加载 UP 主视频…", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { Text(errorText, color = Color(0xFFC9A96B), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp)) }
                if (filteredVideos.isEmpty() && errorText.isBlank()) item {
                    Text(if (query.isBlank()) "暂无视频" else "没有匹配的视频", color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
                }
                itemsIndexed(filteredVideos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, onClick = { onOpenVideo(video) })
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    isLoggedIn: Boolean,
    profile: UserProfile?,
    onLogin: () -> Unit,
    onShowLoginDialog: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onOpenLibrary: (Screen) -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Header("个人", action = { IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = Muted) } }) }
        if (!isLoggedIn) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(30.dp))
                    Text("把你的哔哩哔哩", style = MaterialTheme.typography.headlineLarge, color = Ink)
                    Text("带进一个更安静的界面。", style = MaterialTheme.typography.headlineLarge, color = Signal)
                    Spacer(Modifier.height(14.dp))
                    Text("使用原账号网页登录，个人信息、关注和收藏会通过会话同步。", color = Muted, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(28.dp))
                    Button(onClick = onLogin, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = Color(0xFF17140A)), shape = RoundedCornerShape(7.dp)) {
                        Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("使用哔哩哔哩账号登录")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onShowLoginDialog, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(7.dp)) {
                        Text("登录说明", color = Muted)
                    }
                    Spacer(Modifier.height(32.dp))
                    InfoLine("账号会话", "只保存在本机")
                    InfoLine("视频展示", "不加载封面图片")
                    InfoLine("播放方式", "点击后打开原视频")
                }
            }
        } else {
            val data = profile ?: UserProfile(0L, "已登录用户", 6, 128, 2460, "—")
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(62.dp).background(Signal, RoundedCornerShape(31.dp)), contentAlignment = Alignment.Center) {
                            Text(data.name.take(1), color = Color(0xFF17140A), style = MaterialTheme.typography.headlineSmall)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(data.name, color = Ink, style = MaterialTheme.typography.headlineSmall)
                            Text("Lv.${data.level} · 文字模式已开启", color = Signal, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Surface(color = Panel, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat("关注", data.following.toString())
                            Stat("粉丝", formatCount(data.followers))
                            Stat("硬币", data.coins)
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Text("我的空间", color = Ink, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    ProfileAction("收藏的视频", "在这里继续阅读标题", Icons.Default.BookmarkBorder) { onOpenLibrary(Screen.FAVORITES) }
                    ProfileAction("稍后再看", "保留想看的内容", Icons.Default.PlayArrow) { onOpenLibrary(Screen.WATCH_LATER) }
                    ProfileAction("播放设置", "普通视频离开应用后的播放行为", Icons.Default.Settings, onOpenSettings)
                    ProfileAction("账号设置", "通过哔哩哔哩官方页面管理", Icons.Default.Launch)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onLogout) {
                        Text("退出当前账号", color = Muted)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(22.dp)) }
    }
}

@Composable
private fun SettingsScreen(
    continueVideoInBackground: Boolean,
    onBack: () -> Unit,
    onContinueVideoInBackgroundChanged: (Boolean) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
            Text("播放设置", color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Divider(color = Line)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
            Text("普通视频播放", color = Signal, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Surface(color = Panel, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("离开应用后继续播放", color = Ink, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(5.dp))
                        Text("普通视频进入后台时保持视频和声音播放；关闭后进入后台会暂停。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = continueVideoInBackground, onCheckedChange = onContinueVideoInBackgroundChanged)
                }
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
private fun BottomNav(selected: Screen, onNavigate: (Screen) -> Unit) {
    Surface(color = Canvas, tonalElevation = 0.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(68.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            NavItem("搜索", Icons.Default.Search, selected == Screen.SEARCH) { onNavigate(Screen.SEARCH) }
            NavItem("个人", Icons.Default.Person, selected == Screen.PROFILE) { onNavigate(Screen.PROFILE) }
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
    onPlayInBackground: () -> Unit,
    onOpenAuthor: () -> Unit,
    continueVideoInBackground: Boolean,
    isAudioLoading: Boolean,
    audioStatus: String
) {
    var bookmarked by rememberSaveable(video.id) { mutableStateOf(false) }
    var pages by remember(video.id) { mutableStateOf(emptyList<VideoPage>()) }
    var selectedPage by rememberSaveable(video.id) { mutableStateOf(1) }
    var comments by remember(video.id) { mutableStateOf(emptyList<VideoComment>()) }
    var commentsLoading by remember(video.id) { mutableStateOf(true) }
    var commentsError by remember(video.id) { mutableStateOf("") }
    var playbackRate by rememberSaveable(video.id) { mutableStateOf(1f) }
    var quality by rememberSaveable(video.id) { mutableStateOf(0) }
    var danmakuEnabled by rememberSaveable(video.id) { mutableStateOf(true) }
    var subtitlesEnabled by rememberSaveable(video.id) { mutableStateOf(true) }
    var danmakuOpacity by rememberSaveable(video.id) { mutableStateOf(1f) }
    var showPlayerSettings by remember { mutableStateOf(false) }
    LaunchedEffect(video.id, cookie) {
        runCatching { BiliApi.pages(video.id, cookie) }
            .onSuccess {
                pages = it
                if (selectedPage > it.size && it.isNotEmpty()) selectedPage = 1
            }
        
        commentsLoading = true
        commentsError = ""
        runCatching { BiliApi.comments(video.id, cookie) }
            .onSuccess { comments = it }
            .onFailure { commentsError = it.message ?: "评论暂时无法加载" }
        commentsLoading = false
    }

    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
            Text("视频详情", color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { bookmarked = !bookmarked }) { Icon(if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "收藏", tint = if (bookmarked) Signal else Muted) }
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
                        Text(video.author, color = Signal, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.clickable(onClick = onOpenAuthor))
                        Spacer(Modifier.width(12.dp))
                        Text(video.views + " 播放", color = Dim, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.width(12.dp))
                        Text(video.date, color = Dim, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(22.dp))
                    if (pages.size > 1) {
                        Text("分集 · ${pages.size} 集", color = Signal, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pages, key = { it.page }) { page ->
                                val active = page.page == selectedPage
                                Surface(
                                    color = if (active) SignalSoft else Panel,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(1.dp, if (active) Signal else Line),
                                    modifier = Modifier.clickable { selectedPage = page.page }
                                ) {
                                    Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                        Text("第${page.page}集", color = if (active) Signal else Ink, style = MaterialTheme.typography.labelMedium)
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
                        danmakuOpacity = danmakuOpacity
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
                    Text("双击画面快进或快退 10 秒，长按画面临时 2 倍速", color = Dim, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(26.dp))
                    Surface(color = PanelRaised, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("内容简介", color = Signal, style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(9.dp))
                            Text(video.description, color = Ink, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    Button(
                        onClick = onPlayInBackground,
                        enabled = !isAudioLoading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = Color(0xFF17140A)),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAudioLoading) "正在准备音频…" else "后台听视频 · ${video.duration}")
                    }
                    Spacer(Modifier.height(9.dp))
                    if (audioStatus.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(audioStatus, color = if (audioStatus.startsWith("后台")) Signal else Color(0xFFC9A96B), style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(32.dp))
                    Text("评论", color = Ink, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    when {
                        commentsLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(9.dp))
                            Text("正在加载评论…", color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                        commentsError.isNotBlank() -> Text(commentsError, color = Color(0xFFC9A96B), style = MaterialTheme.typography.bodyMedium)
                        comments.isEmpty() -> Text("暂时没有评论", color = Muted, style = MaterialTheme.typography.bodyMedium)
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
            onQualityChanged = { quality = it },
            onDanmakuChanged = { danmakuEnabled = it },
            onSubtitlesChanged = { subtitlesEnabled = it },
            onDanmakuOpacityChanged = { danmakuOpacity = it },
            onDismiss = { showPlayerSettings = false }
        )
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
            Icon(Icons.Default.Settings, contentDescription = "播放器设置", tint = Signal, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("设置", color = Ink)
        }
        TextButton(onClick = onToggleDanmaku) {
            Text(if (danmakuEnabled) "弹幕开" else "弹幕关", color = if (danmakuEnabled) Signal else Muted)
        }
        Text("${playbackRate}x", color = Muted, style = MaterialTheme.typography.labelMedium)
        Text(playerQualities.firstOrNull { it.qn == quality }?.label ?: "自动", color = Muted, style = MaterialTheme.typography.labelMedium)
        if (!subtitlesEnabled) Text("字幕关", color = Muted, style = MaterialTheme.typography.labelMedium)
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
        title = { Text("播放器设置", color = Ink) },
        text = {
            Column {
                Text("画质", color = Signal, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(7.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(playerQualities, key = { it.qn }) { option ->
                        OutlinedButton(
                            onClick = { onQualityChanged(option.qn) },
                            border = BorderStroke(1.dp, if (quality == option.qn) Signal else Line),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) { Text(option.label, color = if (quality == option.qn) Signal else Muted, style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Spacer(Modifier.height(15.dp))
                Text("播放速度", color = Signal, style = MaterialTheme.typography.labelMedium)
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
                        Text("弹幕", color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text("显示、隐藏和调节透明度", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = danmakuEnabled, onCheckedChange = onDanmakuChanged)
                }
                if (danmakuEnabled) {
                    Text("弹幕透明度", color = Muted, style = MaterialTheme.typography.labelMedium)
                    Slider(value = danmakuOpacity, onValueChange = onDanmakuOpacityChanged, valueRange = 0.2f..1f, steps = 7)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("字幕", color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text("使用视频提供的字幕轨道", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = subtitlesEnabled, onCheckedChange = onSubtitlesChanged)
                }
                Spacer(Modifier.height(9.dp))
                Text("长按视频画面会临时切换到 2 倍速，松手恢复当前速度。", color = Dim, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成", color = Signal) } }
    )
}

@Composable
private fun AudioPlayerScreen(video: VideoItem, onBack: () -> Unit) {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var position by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }
    var timerMinutes by remember { mutableStateOf(0) }
    var showTimerMenu by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, AudioPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = runCatching { future.get() }.getOrNull()
        }, MoreExecutors.directExecutor())
        onDispose {
            controller?.release()
            future.cancel(false)
        }
    }

    LaunchedEffect(controller) {
        while (controller != null) {
            controller?.let { player ->
                isPlaying = player.isPlaying
                position = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.takeIf { it > 0L } ?: 0L
                repeatMode = player.repeatMode
            }
            delay(400L)
        }
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
            Column(Modifier.weight(1f)) {
                Text("听视频", color = Ink, style = MaterialTheme.typography.titleMedium)
                Text("后台播放", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { showTimerMenu = !showTimerMenu }) {
                Icon(Icons.Default.Timer, contentDescription = "定时关闭", tint = if (timerMinutes > 0) Signal else Muted)
            }
        }
        Divider(color = Line)
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                    Surface(color = PanelRaised, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(22.dp)) {
                            Text("正在播放", color = Signal, style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(24.dp))
                            Text(video.title, color = Ink, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(10.dp))
                            Text(video.author, color = Muted, style = MaterialTheme.typography.bodyMedium)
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
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { controller?.seekBack() }, enabled = controller != null) {
                            Icon(Icons.Default.Replay10, contentDescription = "后退十秒", tint = Ink, modifier = Modifier.size(31.dp))
                        }
                        Spacer(Modifier.width(18.dp))
                        Surface(color = Signal, shape = RoundedCornerShape(28.dp), modifier = Modifier.size(64.dp).clickable {
                            controller?.let { if (it.isPlaying) it.pause() else it.play() }
                        }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "暂停" else "播放", tint = Color(0xFF17140A), modifier = Modifier.size(31.dp))
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        IconButton(onClick = { controller?.seekForward() }, enabled = controller != null) {
                            Icon(Icons.Default.Forward10, contentDescription = "前进十秒", tint = Ink, modifier = Modifier.size(31.dp))
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(onClick = {
                            repeatMode = when (repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                                else -> Player.REPEAT_MODE_OFF
                            }
                            controller?.repeatMode = repeatMode
                            sendAudioCommand(context, AudioPlaybackService.ACTION_SET_REPEAT, repeatMode)
                        }) {
                            Icon(if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat, contentDescription = "循环模式", tint = if (repeatMode == Player.REPEAT_MODE_OFF) Muted else Signal)
                            Spacer(Modifier.width(6.dp))
                            Text(when (repeatMode) {
                                Player.REPEAT_MODE_ONE -> "单曲循环"
                                Player.REPEAT_MODE_ALL -> "列表循环"
                                else -> "循环关闭"
                            }, color = if (repeatMode == Player.REPEAT_MODE_OFF) Muted else Signal)
                        }
                        TextButton(onClick = { showTimerMenu = !showTimerMenu }) {
                            Icon(Icons.Default.Timer, contentDescription = "定时关闭", tint = if (timerMinutes > 0) Signal else Muted)
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerMinutes > 0) "${timerMinutes}分钟后" else "定时关闭", color = if (timerMinutes > 0) Signal else Muted)
                        }
                    }
                    if (showTimerMenu) {
                        Surface(color = Panel, shape = RoundedCornerShape(9.dp), border = BorderStroke(1.dp, Line), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text("定时关闭", color = Ink, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(10.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    listOf(0, 15, 30, 60, 90).forEach { minutes ->
                                        OutlinedButton(
                                            onClick = {
                                                timerMinutes = minutes
                                                showTimerMenu = false
                                                sendAudioCommand(context, AudioPlaybackService.ACTION_SET_TIMER, minutes)
                                            },
                                            border = BorderStroke(1.dp, if (timerMinutes == minutes) Signal else Line),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                                            shape = RoundedCornerShape(7.dp)
                                        ) { Text(if (minutes == 0) "关闭" else "${minutes}分", color = if (timerMinutes == minutes) Signal else Muted) }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("后台听视频会继续显示在通知栏和锁屏媒体控件中。", color = Dim, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private const val LONG_PRESS_PLAYER_TAG = "bili_text_long_press"

private fun playerControlScript(rate: Float, danmaku: Boolean, subtitles: Boolean, opacity: Float): String {
    val safeRate = rate.coerceIn(0.25f, 4f)
    val safeOpacity = opacity.coerceIn(0.1f, 1f)
    return """(function(){
        var v=document.querySelector('video');
        if(v){v.__biliTextBaseRate=$safeRate;v.playbackRate=$safeRate;}
        var dmSelectors='[class*="danmaku"],[id*="danmaku"],[class*="dm-layer"],[class*="dm-item"],[id*="dm-layer"]';
        document.querySelectorAll(dmSelectors).forEach(function(el){
            el.style.display=${if (danmaku) "''" else "'none'"};
            el.style.opacity='$safeOpacity';
        });
        if(v&&v.textTracks){Array.prototype.forEach.call(v.textTracks,function(track){track.mode=${if (subtitles) "'showing'" else "'disabled'"};});}
        document.querySelectorAll('[class*="subtitle"],[class*="caption"]').forEach(function(el){el.style.opacity=${if (subtitles) "'1'" else "'0'"};});
    })();""".trimIndent()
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
    danmakuOpacity: Float = 1f
) {
    val playerUrl = remember(video.id, pageNumber, quality) {
         val page = pageNumber.coerceAtLeast(1)
         val qualityParam = if (quality > 0) "&quality=$quality" else ""
         "https://player.bilibili.com/player.html?bvid=${URLEncoder.encode(video.id, "UTF-8")}&page=$page&p=$page$qualityParam&high_quality=1&danmaku=${if (danmakuEnabled) 1 else 0}&autoplay=1"
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember(video.id, pageNumber) { mutableStateOf<WebView?>(null) }
    var isFullscreen by remember(video.id, pageNumber) { mutableStateOf(false) }
    var chromeClient by remember(video.id, pageNumber) { mutableStateOf<OfficialPlayerChromeClient?>(null) }
    BackHandler(enabled = isFullscreen) { chromeClient?.hideCustomView() }
    LaunchedEffect(webViewRef, playbackRate, danmakuEnabled, subtitlesEnabled, danmakuOpacity) {
        webViewRef?.evaluateJavascript(
            playerControlScript(playbackRate, danmakuEnabled, subtitlesEnabled, danmakuOpacity),
            null
        )
    }
    DisposableEffect(lifecycleOwner, webViewRef, continueVideoInBackground) {
        val observer = LifecycleEventObserver { _, event ->
            val webView = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> webView.evaluateJavascript(
                    if (continueVideoInBackground) {
                        "(function(){var v=document.querySelector('video');if(v){v.__biliTextWasPlaying=!v.paused;}})()"
                    } else {
                        "(function(){var v=document.querySelector('video');if(v){v.__biliTextWasPlaying=false;v.pause();}})()"
                    }, null
                )
                Lifecycle.Event.ON_START -> if (continueVideoInBackground) webView.evaluateJavascript(
                    "(function(){var v=document.querySelector('video');if(v&&v.__biliTextWasPlaying){v.play().catch(function(){});v.__biliTextWasPlaying=false;}})()", null
                )
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    key(playerUrl) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(232.dp).background(Color.Black, RoundedCornerShape(8.dp)),
            factory = { viewContext ->
            installBilibiliCookies(cookie)
            WebView(viewContext).apply {
                webViewRef = this
                tag = playerUrl
                setBackgroundColor(AndroidColor.BLACK)
                // Keep WebView's default compositor so HTML5 video frames are
                // composited into the Compose surface on Android 15.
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
                // Let the official player own CDN requests. WebView's media pipeline
                // handles signed URLs and byte ranges more reliably than an app proxy.
                webViewClient = BiliPlayerWebViewClient()
                OfficialPlayerChromeClient(viewContext) { isFullscreen = it }.also {
                    chromeClient = it
                    webChromeClient = it
                }
                setOnTouchListener { touchedView, event ->
                    val playerView = touchedView as? WebView
                    when (event.action) {
                        android.view.MotionEvent.ACTION_UP,
                        android.view.MotionEvent.ACTION_CANCEL -> {
                            if (playerView?.tag == LONG_PRESS_PLAYER_TAG) {
                                playerView.tag = playerUrl
                                playerView.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){v.playbackRate=v.__biliTextBaseRate||1;}})()", null)
                            }
                            playerView?.evaluateJavascript(
                                "document.querySelector('video')?.play().catch(()=>{})",
                                null
                            )
                        }
                    }
                    false
                }
                isLongClickable = true
                setOnLongClickListener { touchedView ->
                    val playerView = touchedView as? WebView ?: return@setOnLongClickListener false
                    playerView.tag = LONG_PRESS_PLAYER_TAG
                    playerView.evaluateJavascript("(function(){var v=document.querySelector('video');if(v){v.playbackRate=2;v.play().catch(function(){});}})()", null)
                    true
                }
                loadUrl(playerUrl)
            }
        },
        update = { webView ->
            if (webView.tag != playerUrl) {
                webView.tag = playerUrl
                webView.loadUrl(playerUrl)
            }
        },
        onRelease = { webView ->
            val client = webView.webChromeClient as? OfficialPlayerChromeClient
            client?.dispose()
            if (chromeClient === client) chromeClient = null
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
        )
    }
}

private class OfficialPlayerChromeClient(
    private val context: Context,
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
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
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

/** Observes the official player without changing its media requests. */
private class BiliPlayerWebViewClient : StableWebViewClient() {
    override fun onPageFinished(view: WebView?, url: String?) {
        // Keep the play call inside the page's own input event so Chromium
        // treats it as a real user gesture and allows media playback.
        view?.evaluateJavascript(
            """(function(){
                if (window.__biliTextPlayHook) return;
                window.__biliTextPlayHook = true;
                function playVideo(){
                    var video = document.querySelector('video');
                    if (!video) return;
                    // Chromium permits muted playback without a prior gesture;
                    // unmute immediately while this handler still has the gesture.
                    video.muted = true;
                    var promise = video.play();
                    video.muted = false;
                    if (promise && promise.catch) {
                        promise.catch(function(){});
                    }
                }
                document.addEventListener('touchend', playVideo, true);
                document.addEventListener('click', playVideo, true);
            })();""".trimIndent(),
            null
        )
        view?.evaluateJavascript(
            """(function(){
                if (window.__biliTextGestureHook) return;
                window.__biliTextGestureHook = true;
                var lastTap = 0;
                document.addEventListener('touchend', function(event){
                    var now = Date.now();
                    if (now - lastTap < 320) {
                        var video = document.querySelector('video');
                        var touch = event.changedTouches && event.changedTouches[0];
                        if (video && touch) {
                            var half = window.innerWidth / 2;
                            video.currentTime = Math.max(0, Math.min(video.duration || Infinity, video.currentTime + (touch.clientX < half ? -10 : 10)));
                        }
                        lastTap = 0;
                    } else {
                        lastTap = now;
                    }
                }, true);
            })();""".trimIndent(),
            null
        )
        fun tryStartVideo() {
            view?.evaluateJavascript(
                """(function(){
                    var video = document.querySelector('video');
                    if (!video) return 'no-video';
                    if (!document.getElementById('biliTextLayoutFix')) {
                        var style = document.createElement('style');
                        style.id = 'biliTextLayoutFix';
                        style.textContent = 'html,body{width:100%!important;height:56.25vw!important;min-height:200px!important;margin:0!important;overflow:hidden!important} .gsl-wrap,.gsl-area{width:100%!important;height:100%!important;min-height:200px!important} video{display:block!important;width:100%!important;height:100%!important;object-fit:contain!important}';
                        (document.head || document.documentElement).appendChild(style);
                    }
                    video.autoplay = true;
                    try {
                        var promise = video.play();
                        if (promise && promise.catch) promise.catch(function(){});
                    } catch (error) { }
                })();""".trimIndent(),
                null
            )
        }
        view?.postDelayed({ tryStartVideo() }, 1_500)
        view?.postDelayed({ tryStartVideo() }, 5_000)
        view?.postDelayed({ tryStartVideo() }, 10_000)
    }

    override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: android.webkit.WebResourceError?) {
        if (request?.isForMainFrame == true) {
            Log.e("BiliPlayer", "Player page failed: ${error?.errorCode} ${error?.description}")
        }
    }

    override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, response: WebResourceResponse?) {
        if (request?.isForMainFrame == true) {
            Log.e("BiliPlayer", "Player page HTTP ${response?.statusCode}")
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun Comment(comment: VideoComment) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(comment.text, color = Muted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text("@${comment.author} · ${comment.likes} 赞", color = Dim, style = MaterialTheme.typography.labelMedium)
    }
    Divider(color = Line)
}

@Composable
private fun LoginDialog(onDismiss: () -> Unit, onOpenWebLogin: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelRaised,
        title = { Text("关于账号登录", color = Ink) },
        text = {
            Column {
                Text("通过哔哩哔哩官方网页完成登录，哔哩文字只读取当前会话来请求公开内容。", color = Muted, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text("登录信息保存在本机，不会上传到其他服务器。", color = Color(0xFFC7B977), style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { Button(onClick = onOpenWebLogin, colors = ButtonDefaults.buttonColors(containerColor = Signal, contentColor = Color(0xFF17140A))) { Text("打开官方登录") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("稍后", color = Muted) } }
    )
}

@Composable
private fun LoginWebScreen(onClose: () -> Unit, onLoggedIn: (String) -> Unit) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "关闭", tint = Ink) }
            Column(Modifier.weight(1f)) {
                Text("官方登录", color = Ink, style = MaterialTheme.typography.titleMedium)
                Text("哔哩哔哩账号", color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            Icon(Icons.Default.Lock, contentDescription = "安全连接", tint = Signal, modifier = Modifier.padding(end = 12.dp).size(18.dp))
        }
        Divider(color = Line)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.userAgentString = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                    webViewClient = object : StableWebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            val cookies = CookieManager.getInstance().getCookie("https://bilibili.com").orEmpty()
                            if (cookies.contains("SESSDATA=")) onLoggedIn(cookies)
                        }
                    }
                    loadUrl("https://passport.bilibili.com/h5-app/passport/login")
                }
            },
            update = { },
            onRelease = { webView ->
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.removeAllViews()
                webView.destroy()
            }
        )
    }
}

private open class StableWebViewClient : WebViewClient() {
    override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
        Log.e("WebView", "Renderer process gone; crashed=${detail?.didCrash()}")
        return true
    }
}

private object BiliApi {
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
    private const val REFERER = "https://www.bilibili.com/"

    suspend fun recommendations(cookie: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val json = request("https://api.bilibili.com/x/web-interface/popular?ps=20&pn=1", cookie)
        val items = json.optJSONObject("data")?.optJSONArray("list") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val bvid = item.optString("bvid")
                if (bvid.isBlank()) continue
                val owner = item.optJSONObject("owner")
                val stat = item.optJSONObject("stat")
                val seconds = item.optIntFlexible("duration")
                add(
                    VideoItem(
                        id = bvid,
                        title = cleanHtml(item.optString("title")).ifBlank { "无标题视频" },
                        author = owner?.optString("name", "未知 UP 主") ?: "未知 UP 主",
                        description = cleanHtml(item.optString("desc")).ifBlank { "暂无简介" },
                        duration = formatDuration(seconds),
                        views = formatCount(stat?.optIntFlexible("view") ?: 0),
                        date = formatRelativeDate(item.optLong("pubdate", 0L)),
                        tag = item.optString("tname", "热门")
                    )
                )
            }
        }
    }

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
                    author = item.optString("author", "未知 UP 主"),
                    description = cleanHtml(item.optString("description")).ifBlank { "暂无简介" },
                    duration = item.optString("duration", "--:--"),
                    views = formatCount(item.optIntFlexible("play")),
                    date = item.optString("pubdate", ""),
                    tag = item.optString("typename", "视频")
                ))
            }
        }
    }

    suspend fun authorVideos(bvid: String, cookie: String): AuthorVideos = withContext(Dispatchers.IO) {
        val view = request("https://api.bilibili.com/x/web-interface/view?bvid=${URLEncoder.encode(bvid, "UTF-8")}", cookie)
            .optJSONObject("data") ?: error("视频信息暂时不可用")
        val owner = view.optJSONObject("owner")
        val mid = owner?.optLong("mid", 0L) ?: 0L
        if (mid == 0L) error("无法获取 UP 主信息")
        val name = owner?.optString("name", "") ?: ""
        val data = runCatching {
            requestAuthorVideosWbi(mid, cookie)
        }.getOrElse {
            request("https://api.bilibili.com/x/space/arc/search?mid=$mid&pn=1&ps=30&order=pubdate", cookie)
        }.optJSONObject("data")
        val list = data?.optJSONObject("list")?.optJSONArray("vlist")
            ?: return@withContext AuthorVideos(mid, name, emptyList())
        val videos = buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val itemBvid = item.optString("bvid")
                if (itemBvid.isBlank()) continue
                add(VideoItem(
                    id = itemBvid,
                    title = cleanHtml(item.optString("title")).ifBlank { "无标题视频" },
                    author = item.optString("author", name).ifBlank { name },
                    description = cleanHtml(item.optString("description")).ifBlank { "暂无简介" },
                    duration = item.optString("length", "--:--"),
                    views = formatCount(item.optIntFlexible("play")),
                    date = formatRelativeDate(item.optLong("created", 0L)),
                    tag = "视频"
                ))
            }
        }
        AuthorVideos(mid, name, videos)
    }

    private fun requestAuthorVideosWbi(mid: Long, cookie: String): JSONObject {
        val nav = request("https://api.bilibili.com/x/web-interface/nav", cookie)
            .optJSONObject("data") ?: error("登录信息暂时不可用")
        val wbiImage = nav.optJSONObject("wbi_img") ?: error("WBI 信息不可用")
        val imgKey = wbiImage.optString("img_url").substringAfterLast('/').substringBeforeLast('.')
        val subKey = wbiImage.optString("sub_url").substringAfterLast('/').substringBeforeLast('.')
        if (imgKey.isBlank() || subKey.isBlank()) error("WBI 密钥不可用")
        val mixinKey = mixinKey(imgKey + subKey)
        val params = sortedMapOf(
            "mid" to mid.toString(),
            "order" to "pubdate",
            "platform" to "web",
            "pn" to "1",
            "ps" to "30",
            "web_location" to "1550101",
            "wts" to (System.currentTimeMillis() / 1000L).toString()
        )
        val query = params.entries.joinToString("&") { (key, value) ->
            "$key=${URLEncoder.encode(value.replace(Regex("[!'()*]"), ""), "UTF-8") }"
        }
        val rid = md5(query + mixinKey)
        return request("https://api.bilibili.com/x/space/wbi/arc/search?$query&w_rid=$rid", cookie, "https://space.bilibili.com/$mid/video")
    }

    private fun mixinKey(source: String): String {
        val table = intArrayOf(46, 31, 24, 30, 1, 6, 36, 15, 25, 11, 3, 12, 29, 21, 17, 2, 35, 22, 13, 19, 10, 8, 23, 0, 28, 16, 34, 14, 32, 27, 9, 18, 5, 26, 33, 7, 20, 4)
        return buildString { table.forEach { index -> source.getOrNull(index)?.let(::append) } }.take(32)
    }

    private fun md5(value: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    suspend fun comments(bvid: String, cookie: String): List<VideoComment> = withContext(Dispatchers.IO) {
        val viewData = request("https://api.bilibili.com/x/web-interface/view?bvid=${URLEncoder.encode(bvid, "UTF-8")}", cookie)
            .optJSONObject("data") ?: error("视频信息暂时不可用")
        val aid = viewData.optLong("aid", 0L)
        if (aid == 0L) return@withContext emptyList()
        val replies = request("https://api.bilibili.com/x/v2/reply?type=1&oid=$aid&pn=1&ps=20&sort=2", cookie)
            .optJSONObject("data")?.optJSONArray("replies") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until replies.length()) {
                val item = replies.optJSONObject(i) ?: continue
                val message = cleanHtml(item.optJSONObject("content")?.optString("message").orEmpty())
                if (message.isBlank()) continue
                add(VideoComment(
                    text = message,
                    author = item.optJSONObject("member")?.optString("uname", "用户") ?: "用户",
                    likes = item.optIntFlexible("like")
                ))
            }
        }
    }

    suspend fun pages(bvid: String, cookie: String): List<VideoPage> = withContext(Dispatchers.IO) {
        val data = request("https://api.bilibili.com/x/web-interface/view?bvid=${URLEncoder.encode(bvid, "UTF-8")}", cookie)
            .optJSONObject("data") ?: return@withContext emptyList()
        val pageItems = data.optJSONArray("pages") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until pageItems.length()) {
                val item = pageItems.optJSONObject(i) ?: continue
                val page = item.optInt("page", i + 1).coerceAtLeast(1)
                add(VideoPage(
                    page = page,
                    title = cleanHtml(item.optString("part")).ifBlank { "第${page}集" },
                    duration = formatDuration(item.optIntFlexible("duration"))
                ))
            }
        }
    }

    suspend fun favoriteVideos(cookie: String, mid: Long): List<VideoItem> = withContext(Dispatchers.IO) {
        if (mid == 0L) return@withContext emptyList()
        val folders = request("https://api.bilibili.com/x/v3/fav/folder/created/list?up_mid=$mid&ps=20&pn=1", cookie)
            .optJSONObject("data")?.optJSONArray("list") ?: return@withContext emptyList()
        val folder = (0 until folders.length()).mapNotNull { folders.optJSONObject(it) }
            .firstOrNull { it.optLong("media_count", 0L) > 0L }
            ?: folders.optJSONObject(0)
            ?: return@withContext emptyList()
        val mediaId = folder.optLong("id", 0L)
        if (mediaId == 0L) return@withContext emptyList()
        val medias = request("https://api.bilibili.com/x/v3/fav/resource/list?media_id=$mediaId&pn=1&ps=20&platform=web", cookie)
            .optJSONObject("data")?.optJSONArray("medias") ?: return@withContext emptyList()
        buildList { for (i in 0 until medias.length()) mediaToVideo(medias.optJSONObject(i))?.let(::add) }
    }

    suspend fun watchLater(cookie: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val items = request("https://api.bilibili.com/x/v2/history/toview?ps=20", cookie)
            .optJSONObject("data")?.optJSONArray("list") ?: return@withContext emptyList()
        buildList { for (i in 0 until items.length()) mediaToVideo(items.optJSONObject(i))?.let(::add) }
    }

    private fun mediaToVideo(item: JSONObject?): VideoItem? {
        item ?: return null
        val bvid = item.optString("bvid").ifBlank { item.optString("bv_id") }
        if (bvid.isBlank()) return null
        val owner = item.optJSONObject("upper") ?: item.optJSONObject("owner")
        val stats = item.optJSONObject("cnt_info") ?: item.optJSONObject("stat")
        return VideoItem(
            id = bvid,
            title = cleanHtml(item.optString("title")).ifBlank { "无标题视频" },
            author = owner?.optString("name", "未知 UP 主") ?: item.optString("author", "未知 UP 主"),
            description = cleanHtml(item.optString("intro").ifBlank { item.optString("desc") }).ifBlank { "暂无简介" },
            duration = formatDuration(item.optIntFlexible("duration")),
            views = formatCount(stats?.optIntFlexible("play") ?: item.optIntFlexible("play")),
            date = formatRelativeDate(item.optLong("pubtime", item.optLong("pubdate", 0L))),
            tag = item.optString("tname").ifBlank { "视频" }
        )
    }

    suspend fun profile(cookie: String): UserProfile = withContext(Dispatchers.IO) {
        val data = request("https://api.bilibili.com/x/web-interface/nav", cookie).optJSONObject("data") ?: error("profile unavailable")
        UserProfile(
            mid = data.optLong("mid", 0L),
            name = data.optString("uname", "哔哩哔哩用户"),
            level = data.optInt("level_info", 0).takeIf { it > 0 } ?: data.optJSONObject("level_info")?.optInt("current_level", 0) ?: 0,
            following = data.optInt("following", 0),
            followers = data.optInt("follower", 0),
            coins = data.optDouble("money", 0.0).let { String.format(Locale.CHINA, "%.1f", it) }
        )
    }

    suspend fun playback(bvid: String, cookie: String): PlaybackSource = withContext(Dispatchers.IO) {
        val view = request("https://api.bilibili.com/x/web-interface/view?bvid=${URLEncoder.encode(bvid, "UTF-8")}", cookie)
        val pages = view.optJSONObject("data")?.optJSONArray("pages") ?: error("video pages unavailable")
        val cid = pages.optJSONObject(0)?.optLong("cid", 0L) ?: 0L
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
        val videoUrl = videoItem?.optString("baseUrl").orEmpty().ifBlank {
            videoItem?.optJSONArray("backupUrl")?.optString(0).orEmpty()
        }
        val dashAudio = data.optJSONObject("dash")?.optJSONArray("audio")
        val audioCandidates = dashAudio?.let { array -> (0 until array.length()).mapNotNull { array.optJSONObject(it) } }.orEmpty()
        val dashItem = audioCandidates.filter { it.optString("codecs").startsWith("mp4a", ignoreCase = true) }
            .maxByOrNull { it.optInt("bandwidth", 0) }
            ?: audioCandidates.maxByOrNull { it.optInt("bandwidth", 0) }
        val dashUrl = dashItem?.optString("baseUrl").orEmpty().ifBlank {
            dashItem?.optJSONArray("backupUrl")?.optString(0).orEmpty()
        }
        val durl = data.optJSONArray("durl")?.optJSONObject(0)?.optString("url").orEmpty()
        if (videoUrl.isBlank() && durl.isBlank()) error("video url unavailable")
        val safeVideoUrl = videoUrl.ifBlank { durl }
        val safeAudioUrl = dashUrl.ifBlank { durl.ifBlank { videoUrl } }
        PlaybackSource(
            videoUrl = safeVideoUrl.replace("http://", "https://"),
            audioUrl = safeAudioUrl.replace("http://", "https://")
        )
    }

    suspend fun audioUrl(bvid: String, cookie: String): String {
        return playback(bvid, cookie).audioUrl
    }

    private fun request(url: String, cookie: String, referer: String = REFERER): JSONObject {
        var lastError: IOException? = null
        repeat(2) { attempt ->
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = true
                connection.requestMethod = "GET"
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", USER_AGENT)
                connection.setRequestProperty("Referer", referer)
                if (cookie.isNotBlank()) connection.setRequestProperty("Cookie", cookie)

                val responseCode = connection.responseCode
                val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (responseCode !in 200..299) {
                    throw BiliApiException("网络请求失败（$responseCode）")
                }
                val json = JSONObject(body)
                val apiCode = json.optInt("code", 0)
                if (apiCode != 0) {
                    throw BiliApiException(json.optString("message").ifBlank { "哔哩哔哩接口暂不可用（$apiCode）" })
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
        throw lastError ?: IOException("网络连接失败")
    }
}

private class BiliApiException(message: String) : IOException(message)

private fun <T> Result<T>.rethrowCancellation(): Result<T> {
    exceptionOrNull()?.let { if (it is CancellationException) throw it }
    return this
}

private fun startBackgroundPlayback(context: Context, video: VideoItem, audioUrl: String) {
    val intent = Intent(context, AudioPlaybackService::class.java).apply {
        action = AudioPlaybackService.ACTION_PLAY
        putExtra(AudioPlaybackService.EXTRA_URL, audioUrl)
        putExtra(AudioPlaybackService.EXTRA_TITLE, video.title)
        putExtra(AudioPlaybackService.EXTRA_AUTHOR, video.author)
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
    ContextCompat.startForegroundService(context, intent)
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

private fun formatCount(value: Int): String = when {
    value >= 100_000_000 -> String.format(Locale.CHINA, "%.1f亿", value / 100_000_000f)
    value >= 10_000 -> String.format(Locale.CHINA, "%.1f万", value / 10_000f)
    else -> value.toString()
}

private fun formatDuration(seconds: Int): String {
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

private fun formatRelativeDate(timestamp: Long): String {
    if (timestamp <= 0L) return "最新"
    val elapsed = (System.currentTimeMillis() / 1000L - timestamp).coerceAtLeast(0L)
    return when {
        elapsed < 3600L -> "刚刚"
        elapsed < 86_400L -> "${elapsed / 3600L} 小时前"
        elapsed < 2_592_000L -> "${elapsed / 86_400L} 天前"
        else -> "近期"
    }
}

private fun loadSession(context: Context): String = context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getString("cookie", "").orEmpty()

private fun saveSession(context: Context, cookie: String) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit().putString("cookie", cookie).apply()
}

private fun loadContinueVideoInBackground(context: Context): Boolean =
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getBoolean("continue_video_in_background", false)

private fun saveContinueVideoInBackground(context: Context, enabled: Boolean) {
    context.getSharedPreferences("bili_text", Context.MODE_PRIVATE).edit()
        .putBoolean("continue_video_in_background", enabled)
        .apply()
}
