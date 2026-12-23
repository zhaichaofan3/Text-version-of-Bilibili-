package com.example.bilitext

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.session.MediaController
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/**
 * 轻量后台声音回到前台时，把播放器进度交还视频并停止音频。
 * 抽成独立 Composable，避免主界面组合函数因新增逻辑过大而触发 DEX 校验失败。
 */
@Composable
internal fun LightHandoffRestoreEffect(
    active: Boolean,
    controller: MediaController?,
    lastPage: Int,
    lastPosition: Long,
    onRestore: (Int, Long) -> Unit,
    onStop: () -> Unit
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentActive by rememberUpdatedState(active)
    val currentController by rememberUpdatedState(controller)
    val currentPage by rememberUpdatedState(lastPage)
    val currentPosition by rememberUpdatedState(lastPosition)
    val currentRestore by rememberUpdatedState(onRestore)
    val currentStop by rememberUpdatedState(onStop)
    LaunchedEffect(active, lifecycle) {
        if (!currentActive) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // 等播放器拿到当前媒体，再把后台声音的进度交还视频。
            val deadline = SystemClock.elapsedRealtime() + 1200
            while (currentController?.currentMediaItem == null && SystemClock.elapsedRealtime() < deadline) {
                delay(100)
            }
            val metadata = currentController?.mediaMetadata
            val page = metadata?.extras?.getInt(AudioPlaybackService.EXTRA_PAGE, currentPage) ?: currentPage
            val position = currentController?.currentPosition?.coerceAtLeast(0L)?.takeIf { it > 0L }
                ?: currentPosition
            currentRestore(page, position)
            currentStop()
            awaitCancellation()
        }
    }
}
