package com.example.bilitext

import android.os.SystemClock
import android.content.Context
import android.content.Intent
import android.webkit.WebView
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.json.JSONObject

internal fun armBackgroundAudio(context: Context) {
    androidx.core.content.ContextCompat.startForegroundService(context,
        Intent(context, AudioPlaybackService::class.java).setAction(AudioPlaybackService.ACTION_ARM_HANDOFF))
}

internal fun disarmBackgroundAudio(context: Context) {
    context.startService(Intent(context, AudioPlaybackService::class.java).setAction(AudioPlaybackService.ACTION_DISARM_HANDOFF))
}

internal object BackgroundAudioPolicy {
    fun shouldConvert(enabled: Boolean, playing: Boolean, hasSelectedPage: Boolean, snapshotAgeMs: Long,
        alreadyConverted: Boolean): Boolean = enabled && playing && hasSelectedPage && snapshotAgeMs in 0..2500 && !alreadyConverted
}

/** Reads and pauses the video atomically; starting the service needs no network request. */
@Composable
internal fun VideoBackgroundHandoff(view: WebView?, enabled: Boolean, selectedPage: Int, pages: List<VideoPage>,
    onConvert: (Long, Float) -> Boolean) {
    val activity = LocalContext.current.findActivity() as? MainActivity
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val currentConvert by rememberUpdatedState(onConvert)
    val currentEnabled by rememberUpdatedState(enabled)
    val hasPage by rememberUpdatedState(pages.any { it.page == selectedPage })
    DisposableEffect(activity, lifecycle, view, enabled) {
        var disposed = false
        var inFlight = false
        var converted = false
        var generation = 0
        var armed = false
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var timeout: Runnable? = null
        fun arm() {
            if (!armed && currentEnabled && activity != null && view != null)
                armed = runCatching { armBackgroundAudio(activity) }.isSuccess
        }
        fun disarm() {
            if (armed && activity != null) runCatching { disarmBackgroundAudio(activity) }
            armed = false
        }
        val callback: () -> Unit = {
            if (currentEnabled && hasPage && !converted && !inFlight && view?.isAttachedToWindow == true) {
                inFlight = true
                val requestGeneration = generation
                val requestedAt = SystemClock.elapsedRealtime()
                timeout = Runnable {
                    if (!disposed && generation == requestGeneration) {
                        generation++; inFlight = false
                        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) disarm()
                    }
                }.also { handler.postDelayed(it, 2000L) }
                view.evaluateJavascript("""(function(){var v=document.querySelector('video');
                    if(!v)return null;var s={position:Math.round(v.currentTime*1000),rate:v.playbackRate,
                    playing:!v.paused&&!v.ended&&v.readyState>=2};
                    if(s.playing){v.__biliTextWasPlaying=false;v.pause();}return s;})()""") { value ->
                    if (generation == requestGeneration) {
                        inFlight = false
                        timeout?.let(handler::removeCallbacks); timeout = null
                    }
                    val state = runCatching { JSONObject(value) }.getOrNull()
                    val wasPlaying = state?.optBoolean("playing") == true
                    if (!disposed && requestGeneration == generation &&
                        BackgroundAudioPolicy.shouldConvert(currentEnabled, wasPlaying, hasPage,
                            SystemClock.elapsedRealtime() - requestedAt, converted)) {
                        converted = currentConvert(state!!.optLong("position").coerceAtLeast(0L),
                            state.optDouble("rate", 1.0).toFloat().coerceIn(0.25f, 4f))
                    }
                    if (!disposed && wasPlaying && !converted && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                        view.evaluateJavascript("document.querySelector('video')?.play()?.catch(function(){})", null)
                    }
                    if (!disposed && !converted && !inFlight && !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) disarm()
                }
            }
        }
        activity?.onVideoBackground = callback
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) { converted = false; generation++; inFlight = false; arm() }
            if (event == Lifecycle.Event.ON_STOP && !converted && !inFlight) disarm()
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) arm()
        onDispose {
            disposed = true
            timeout?.let(handler::removeCallbacks)
            lifecycle.removeObserver(observer)
            disarm()
            if (activity?.onVideoBackground === callback) activity.onVideoBackground = null
        }
    }
}
