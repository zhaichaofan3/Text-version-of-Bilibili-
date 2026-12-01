@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.example.bilitext

import android.os.SystemClock
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@Composable
internal fun TrackWebVideoWatching(view: WebView?, bvid: String) {
    val context = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(view, bvid, lifecycle) {
        if (view == null) return@LaunchedEffect
        val store = UsageStatsStore.get(context)
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val counter = ActiveTimeCounter()
            try {
                while (true) {
                    val playing = withTimeoutOrNull(1500L) { suspendCancellableCoroutine<Boolean> { continuation ->
                        if (!view.isAttachedToWindow) { continuation.resume(false); return@suspendCancellableCoroutine }
                        view.evaluateJavascript("(function(){var v=document.querySelector('video');return !!(v&&!v.paused&&!v.ended&&v.readyState>=3);})()") { value ->
                            if (continuation.isActive) continuation.resume(value == "true")
                        }
                    } } ?: false
                    store.addWatching(bvid, counter.update(playing, SystemClock.elapsedRealtime()))
                    delay(1000L)
                }
            } finally {
                store.addWatching(bvid, counter.update(false, SystemClock.elapsedRealtime()))
                store.tick(forceSave = true)
            }
        }
    }
}

@Composable
internal fun TrackNativeVideoWatching(player: Player, bvid: String) {
    val context = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, bvid, lifecycle) {
        val store = UsageStatsStore.get(context)
        val counter = ActiveTimeCounter()
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        fun update() {
            store.addWatching(bvid, counter.update(player.isPlaying && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED), SystemClock.elapsedRealtime()))
        }
        val tick = object : Runnable { override fun run() { update(); handler.postDelayed(this, 1000L) } }
        val observer = LifecycleEventObserver { _, _ -> update(); store.tick(forceSave = true) }
        val listener = object : Player.Listener { override fun onIsPlayingChanged(isPlaying: Boolean) = update() }
        lifecycle.addObserver(observer); player.addListener(listener); handler.post(tick)
        onDispose {
            handler.removeCallbacks(tick); lifecycle.removeObserver(observer); player.removeListener(listener)
            store.addWatching(bvid, counter.update(false, SystemClock.elapsedRealtime())); store.tick(forceSave = true)
        }
    }
}
