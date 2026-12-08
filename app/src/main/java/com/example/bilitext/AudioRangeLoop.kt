package com.example.bilitext

import java.util.Locale
import kotlin.math.roundToLong

internal data class AudioRangeLoop(val mediaId: String, val startMs: Long, val endMs: Long, val previousRepeat: Int = 0)

internal object AudioRangePolicy {
    const val MIN_LENGTH_MS = 1_000L

    /** Slider values use whole seconds, keeping the moved handle at least one second from the other. */
    fun drag(startSeconds: Float, endSeconds: Float, durationMs: Long, movingStart: Boolean): Pair<Long, Long> {
        val lastSecond = (durationMs / 1000L).coerceAtLeast(1)
        val start = startSeconds.roundToLong().coerceIn(0, lastSecond - 1)
        val end = endSeconds.roundToLong().coerceIn(1, lastSecond)
        return if (movingStart) start.coerceAtMost(end - 1) * 1000L to end * 1000L
        else start * 1000L to end.coerceAtLeast(start + 1) * 1000L
    }

    /** The first component of mm:ss may exceed 59, e.g. 60:44. */
    fun parse(text: String): Long? {
        val parts = text.trim().replace('：', ':').split(':')
        if (parts.size !in 2..3 || parts.any { !it.matches(Regex("[0-9]{1,6}")) }) return null
        val numbers = parts.map { it.toLong() }
        if (numbers.last() > 59 || numbers.size == 3 && numbers[1] > 59) return null
        val seconds = if (numbers.size == 2) numbers[0] * 60 + numbers[1]
            else numbers[0] * 3600 + numbers[1] * 60 + numbers[2]
        return seconds * 1000
    }

    fun format(timeMs: Long): String {
        val seconds = timeMs.coerceAtLeast(0) / 1000
        return if (seconds >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
        else String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
    }

    fun error(startMs: Long?, endMs: Long?, duration: Long): String? = when {
        startMs == null || endMs == null -> tr("请输入有效时间，例如 50:33 或 1:00:44")
        duration <= 0 -> tr("音频时长尚未加载，请准备好音频后再设置")
        startMs < 0 || endMs < 0 -> tr("时间不能小于零")
        startMs >= endMs -> tr("结束时间必须晚于开始时间")
        endMs - startMs < MIN_LENGTH_MS -> tr("循环区间至少为 1 秒")
        endMs > duration -> tr("结束时间不能超过当前分集时长（%s）", format(duration))
        else -> null
    }

    fun target(loop: AudioRangeLoop?, mediaId: String?, positionMs: Long): Long? =
        if (loop != null && loop.mediaId == mediaId && (positionMs < loop.startMs || positionMs >= loop.endMs)) loop.startMs else null
}
