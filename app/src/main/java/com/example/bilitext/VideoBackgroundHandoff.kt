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

    /** 系统可能在息屏瞬间先暂停 WebView，允许用刚缓存到的“正在播放”状态兜底。 */
    fun shouldUseCachedPlayback(playingNow: Boolean, cachedAgeMs: Long, alreadyConverted: Boolean): Boolean =
        !playingNow && !alreadyConverted && cachedAgeMs in 0..2500L

    /** 刚被系统暂停的 WebView 视频仍应转成后台音频；手动暂停超过 1.2 秒则不转换。 */
    fun shouldConvertSystemPause(enabled: Boolean, hasSelectedPage: Boolean, pausedForMs: Long,
        alreadyConverted: Boolean): Boolean =
        enabled && hasSelectedPage && !alreadyConverted && pausedForMs in 0..1200L
}

/** 自动转为后台声音是轻量会话：不进入后台播放界面，返回应用时把进度交还视频。 */
internal object LightAudioPolicy {
    fun shouldShowMiniPlayer(hasAudio: Boolean, onAudioScreen: Boolean, lightHandoff: Boolean): Boolean =
        hasAudio && !onAudioScreen && !lightHandoff

    fun shouldRestoreVideo(hasLightHandoff: Boolean, isResumed: Boolean, onDetail: Boolean): Boolean =
        hasLightHandoff && isResumed && onDetail
}

private const val SNAPSHOT_SCRIPT = """(function(){var v=document.querySelector('video');
    if(!v)return null;
    if(!v.__biliTextHooked){v.__biliTextHooked=true;
    v.addEventListener('pause',function(){v.__biliTextPausedAt=Date.now();});
    v.addEventListener('play',function(){v.__biliTextPausedAt=0;});}
    return {position:Math.round(v.currentTime*1000),rate:v.playbackRate,
    pausedFor:v.__biliTextPausedAt?Date.now()-v.__biliTextPausedAt:-1,
    playing:!v.paused&&!v.ended&&v.readyState>=2};})()"""

private const val PAUSE_SCRIPT = """(function(){var v=document.querySelector('video');
    if(!v)return null;var s={position:Math.round(v.currentTime*1000),rate:v.playbackRate,
    pausedFor:v.__biliTextPausedAt?Date.now()-v.__biliTextPausedAt:-1,
    playing:!v.paused&&!v.ended&&v.readyState>=2};
    if(s.playing){v.__biliTextWasPlaying=false;v.pause();}return s;})()"""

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
        // 息屏时 WebView 可能先被系统暂停，提前一秒采样一次“正在播放”，用于兜底。
        var lastPlayingAt = 0L
        var lastPlayingPosition = 0L
        var lastPlayingRate = 1f
        var sampling = false
        var sampleInFlight = false

        fun arm() {
            if (!armed && currentEnabled && activity != null && view != null)
                armed = runCatching { armBackgroundAudio(activity) }.isSuccess
        }
        fun disarm() {
            if (armed && activity != null) runCatching { disarmBackgroundAudio(activity) }
            armed = false
        }
        val sampleRunnable = object : Runnable {
            override fun run() {
                if (!sampling || disposed) return
                val target = view
                if (!sampleInFlight && target != null && target.isAttachedToWindow) {
                    sampleInFlight = true
                    target.evaluateJavascript(SNAPSHOT_SCRIPT) { value ->
                        sampleInFlight = false
                        if (disposed || !sampling) return@evaluateJavascript
                        val state = runCatching { JSONObject(value) }.getOrNull()
                        if (state?.optBoolean("playing") == true) {
                            lastPlayingAt = SystemClock.elapsedRealtime()
                            lastPlayingPosition = state.optLong("position").coerceAtLeast(0L)
                            lastPlayingRate = state.optDouble("rate", 1.0).toFloat().coerceIn(0.25f, 4f)
                        }
                    }
                }
                if (sampling && !disposed) handler.postDelayed(this, 1000L)
            }
        }
        fun startSampling() {
            if (!sampling) {
                sampling = true
                handler.post(sampleRunnable)
            }
        }
        fun stopSampling() {
            sampling = false
            handler.removeCallbacks(sampleRunnable)
        }
        fun cachedPlayback(): Pair<Long, Float>? {
            val age = SystemClock.elapsedRealtime() - lastPlayingAt
            return if (lastPlayingAt > 0L && age in 0..2500L) lastPlayingPosition to lastPlayingRate else null
        }
        fun convert(position: Long, rate: Float): Boolean {
            if (converted) return true
            val success = currentConvert(position, rate)
            if (success) converted = true
            return success
        }
        val callback: () -> Unit = {
            if (currentEnabled && hasPage && !converted && !inFlight && view?.isAttachedToWindow == true) {
                stopSampling()
                inFlight = true
                val requestGeneration = generation
                val requestedAt = SystemClock.elapsedRealtime()
                timeout = Runnable {
                    if (!disposed && generation == requestGeneration) {
                        generation++; inFlight = false
                        val cached = cachedPlayback()
                        if (cached != null && !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            convert(cached.first, cached.second)
                        }
                        if (!converted && !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) disarm()
                    }
                }.also { handler.postDelayed(it, 1500L) }
                view.evaluateJavascript(PAUSE_SCRIPT) { value ->
                    if (generation == requestGeneration) {
                        inFlight = false
                        timeout?.let(handler::removeCallbacks); timeout = null
                    }
                    val state = runCatching { JSONObject(value) }.getOrNull()
                    val wasPlaying = state?.optBoolean("playing") == true
                    val pausedFor = state?.optLong("pausedFor", Long.MAX_VALUE) ?: Long.MAX_VALUE
                    if (!disposed && requestGeneration == generation &&
                        BackgroundAudioPolicy.shouldConvert(currentEnabled, wasPlaying, hasPage,
                            SystemClock.elapsedRealtime() - requestedAt, converted)) {
                        convert(state!!.optLong("position").coerceAtLeast(0L),
                            state.optDouble("rate", 1.0).toFloat().coerceIn(0.25f, 4f))
                    } else if (!disposed && requestGeneration == generation && state != null &&
                        BackgroundAudioPolicy.shouldConvertSystemPause(currentEnabled, hasPage, pausedFor, converted)) {
                        // 系统在息屏瞬间暂停了视频：当前位置仍然有效，直接用当前快照转换。
                        convert(state.optLong("position").coerceAtLeast(0L),
                            state.optDouble("rate", 1.0).toFloat().coerceIn(0.25f, 4f))
                    } else if (!disposed && requestGeneration == generation && state == null &&
                        BackgroundAudioPolicy.shouldUseCachedPlayback(
                            wasPlaying,
                            if (lastPlayingAt > 0L) SystemClock.elapsedRealtime() - lastPlayingAt else Long.MAX_VALUE,
                            converted
                        ) && !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                    ) {
                        // 只有拿不到 JS 快照（WebView 被系统挂起）时才用缓存兜底，
                        // 能拿到暂停时长时交给 shouldConvertSystemPause 判断，避免误播手动暂停的视频。
                        cachedPlayback()?.let { convert(it.first, it.second) }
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
            if (event == Lifecycle.Event.ON_RESUME) {
                converted = false; generation++; inFlight = false
                lastPlayingAt = 0L
                startSampling()
                arm()
            }
            if (event == Lifecycle.Event.ON_STOP) {
                stopSampling()
                if (!converted && !inFlight) disarm()
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startSampling()
            arm()
        }
        onDispose {
            disposed = true
            stopSampling()
            timeout?.let(handler::removeCallbacks)
            lifecycle.removeObserver(observer)
            disarm()
            if (activity?.onVideoBackground === callback) activity.onVideoBackground = null
        }
    }
}
