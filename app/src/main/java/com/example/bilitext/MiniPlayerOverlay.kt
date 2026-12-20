package com.example.bilitext

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * 后台音频悬浮小窗。拖动位置由小窗自己持有，只有手指抬起时才回传页面保存，
 * 因此拖动过程中只发生布局更新，不会重组整棵页面。
 */
@Composable
internal fun MiniPlayerOverlay(
    video: VideoItem,
    isPlaying: Boolean,
    minimized: Boolean,
    initialX: Float,
    initialY: Float,
    defaultX: Float,
    defaultY: Float,
    widthPx: Float,
    heightPx: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    marginPx: Float,
    bottomReservePx: Float,
    onPositionChanged: (Float, Float) -> Unit,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onContinueVideo: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onExpand: () -> Unit
) {
    fun clamp(position: IntOffset): IntOffset {
        val (x, y) = clampMiniPosition(
            position.x.toFloat(), position.y.toFloat(), widthPx, heightPx,
            viewportWidth, viewportHeight, marginPx, bottomReservePx
        )
        return IntOffset(x.roundToInt(), y.roundToInt())
    }
    var offset by remember {
        mutableStateOf(
            clamp(
                IntOffset(
                    (if (initialX >= 0f) initialX else defaultX).roundToInt(),
                    (if (initialY >= 0f) initialY else defaultY).roundToInt()
                )
            )
        )
    }
    LaunchedEffect(defaultX, defaultY, initialX, initialY) {
        if (initialX < 0f || initialY < 0f) {
            offset = clamp(IntOffset(defaultX.roundToInt(), defaultY.roundToInt()))
        }
    }
    LaunchedEffect(minimized, widthPx, heightPx, viewportWidth, viewportHeight) {
        val next = clamp(offset)
        if (next != offset) {
            offset = next
            onPositionChanged(next.x.toFloat(), next.y.toFloat())
        }
    }
    Box(
        Modifier
            .offset { offset }
            .pointerInput(minimized, widthPx, heightPx, viewportWidth, viewportHeight) {
                detectDragGestures(
                    onDragEnd = { onPositionChanged(offset.x.toFloat(), offset.y.toFloat()) },
                    onDragCancel = { onPositionChanged(offset.x.toFloat(), offset.y.toFloat()) }
                ) { change, drag ->
                    change.consume()
                    offset = clamp(IntOffset((offset.x + drag.x).roundToInt(), (offset.y + drag.y).roundToInt()))
                }
            }
    ) {
        if (minimized) {
            MinimizedAudioPlayer(isPlaying = isPlaying, onExpand = onExpand)
        } else {
            MiniAudioPlayer(
                video = video,
                isPlaying = isPlaying,
                onClick = onClick,
                onToggle = onToggle,
                onContinueVideo = onContinueVideo,
                onMinimize = onMinimize,
                onClose = onClose
            )
        }
    }
}
