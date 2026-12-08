package com.example.bilitext

import android.graphics.Bitmap
import android.net.http.SslError
import android.os.SystemClock
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LoginWebScreen(onClose: () -> Unit, onLoggedIn: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val complete by rememberUpdatedState(onLoggedIn)
    var page by remember { mutableStateOf<LoginWebView?>(null) }
    var instance by remember { mutableStateOf(0) }
    var epoch by remember { mutableStateOf(0) }
    var gate by remember { mutableStateOf(LoginAttemptGate()) }
    var guard by remember { mutableStateOf(LoginRedirectGuard()) }
    var loading by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf(0) }
    var pageError by remember { mutableStateOf("") }
    var sessionNotice by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var alive by remember { mutableStateOf(true) }
    var loadStartedAt by remember { mutableStateOf(SystemClock.elapsedRealtime()) }

    fun candidate(): String {
        val cookies = CookieManager.getInstance()
        return LoginPolicy.mergeCookies(listOf("https://www.bilibili.com/", "https://api.bilibili.com/",
            "https://passport.bilibili.com/", "https://bilibili.com/").map { cookies.getCookie(it).orEmpty() })
    }

    fun checkSession(force: Boolean = false) {
        if (!alive || finished || checking || page?.released != false) return
        val cookie = candidate()
        if (!LoginPolicy.hasSession(cookie)) {
            if (force) sessionNotice = tr("请先在下方完成网页登录，完成后会自动确认")
            return
        }
        val attemptGate = gate
        if (!attemptGate.begin(cookie, SystemClock.elapsedRealtime(), force)) return
        val attemptEpoch = epoch
        checking = true
        sessionNotice = tr("正在确认登录状态…")
        scope.launch {
            val result = LoginSessionValidator.validate(cookie)
            if (!alive || attemptEpoch != epoch || finished) return@launch
            // Cookies may have changed while the request was running; never save the old account.
            val currentCookie = candidate()
            val stillCurrent = LoginPolicy.sessionKey(currentCookie) == LoginPolicy.sessionKey(cookie)
            val accepted = attemptGate.finish(cookie, if (stillCurrent) result else LoginValidation.UNAVAILABLE, SystemClock.elapsedRealtime())
            checking = false
            if (accepted) {
                finished = true
                page?.takeIf { !it.released }?.stopLoading()
                withContext(Dispatchers.IO) { runCatching { CookieManager.getInstance().flush() } }
                if (alive && attemptEpoch == epoch) complete(currentCookie)
            } else sessionNotice = when {
                !stillCurrent -> tr("登录状态正在更新…")
                result == LoginValidation.LOGGED_OUT -> tr("会话尚未生效，请继续完成登录或验证")
                else -> tr("暂时无法确认登录，页面已保留，可稍后点击“检查登录状态”")
            }
        }
    }

    fun reopen() {
        if (!alive || finished) return
        epoch++; checking = false; gate = LoginAttemptGate(); guard = LoginRedirectGuard()
        pageError = ""; sessionNotice = ""; loading = true; progress = 0
        loadStartedAt = SystemClock.elapsedRealtime()
        val current = page
        if (current == null || current.released) { page = null; instance++ }
        else { current.stopLoading(); current.clearHistory(); current.loadUrl(LoginPolicy.LOGIN_URL) }
    }

    DisposableEffect(Unit) { onDispose { alive = false } }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                checkSession()
                if (loading && !checking && SystemClock.elapsedRealtime() - loadStartedAt > 25_000 && pageError.isBlank()) {
                    pageError = tr("页面加载较慢，可以继续等待或重新打开")
                }
                delay(750L)
            }
        }
    }
    BackHandler { epoch++; alive = false; page?.takeIf { !it.released }?.stopLoading(); onClose() }
    Column(Modifier.fillMaxSize().background(Canvas).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { epoch++; alive = false; page?.takeIf { !it.released }?.stopLoading(); onClose() }) {
                Icon(Icons.Default.Close, tr("关闭"), tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text(tr("官方登录"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Text(if (checking) tr("正在确认账号…") else tr("哔哩哔哩账号"), color = Muted, style = MaterialTheme.typography.labelMedium)
            }
            Icon(Icons.Default.Lock, tr("安全连接"), tint = Signal, modifier = Modifier.padding(end = 12.dp).size(18.dp))
        }
        HorizontalDivider(color = Line)
        if (loading) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        if (pageError.isNotEmpty()) Text(pageError, color = Warning, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        if (sessionNotice.isNotEmpty()) Text(sessionNotice, color = Muted, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(enabled = !checking && !finished, onClick = { checkSession(true) }) { Text(tr("检查登录状态")) }
            TextButton(enabled = !finished, onClick = ::reopen) { Text(tr("重新打开")) }
        }
        key(instance) {
            AndroidView(modifier = Modifier.fillMaxWidth().weight(1f), factory = { context ->
                LoginWebView(context).apply {
                    page = this
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false; settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    // Use the installed WebView's browser version instead of an outdated hard-coded Chrome version.
                    settings.userAgentString = WebSettings.getDefaultUserAgent(context).replace("; wv", "").replace("Version/4.0 ", "")
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (alive && !released && !finished) progress = newProgress
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            if (!alive || released || finished || guard.blocked) return true
                            val uri = request?.url ?: return true
                            // Returning false lets Chromium handle the navigation once, preserving POST/redirect state.
                            return !LoginPolicy.allowNavigation(uri.toString(), request.isForMainFrame)
                        }
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (!alive || released || finished || url == null || url == "about:blank") return
                            if (!guard.visit(url, SystemClock.elapsedRealtime())) {
                                stopLoading(); loading = false
                                pageError = tr("页面反复跳转，已暂停加载。请点击“重新打开”后继续登录")
                                checkSession(); return
                            }
                            loading = true; progress = 0; loadStartedAt = SystemClock.elapsedRealtime()
                            pageError = ""
                            checkSession()
                        }
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!alive || released || finished || url == "about:blank") return
                            loading = false; progress = 100
                            checkSession()
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (alive && !released && !finished && request?.isForMainFrame == true && error?.errorCode != ERROR_UNSUPPORTED_SCHEME) {
                                loading = false; pageError = tr("登录页面加载失败，已保留会话，请检查网络后重新打开")
                            }
                        }
                        override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, response: WebResourceResponse?) {
                            if (alive && !released && !finished && request?.isForMainFrame == true) {
                                loading = false; pageError = tr("登录页面暂不可用（%s），可稍后重新打开", response?.statusCode)
                            }
                        }
                        override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                            handler?.cancel()
                            if (alive && !released && !finished) { loading = false; pageError = tr("安全连接失败，请检查网络和手机时间后重新打开") }
                        }
                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            release(rendererGone = true)
                            if (alive && !finished) { loading = false; pageError = tr("登录页面已停止，点击“重新打开”恢复，会话会保留") }
                            return true
                        }
                    }
                    loadUrl(LoginPolicy.LOGIN_URL)
                }
            }, onRelease = { it.release() })
        }
    }
}

private class LoginWebView(context: android.content.Context) : WebView(context) {
    var released = false
        private set

    fun release(rendererGone: Boolean = false) {
        if (released) return
        released = true
        if (!rendererGone) { stopLoading(); webViewClient = WebViewClient(); webChromeClient = null }
        (parent as? ViewGroup)?.removeView(this)
        removeAllViews(); destroy()
    }
}
