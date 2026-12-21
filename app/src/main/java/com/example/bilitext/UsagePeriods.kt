package com.example.bilitext

import java.time.DayOfWeek
import java.time.LocalDate

internal enum class UsagePeriod(val label: String) {
    DAY("日"),
    WEEK("周"),
    MONTH("月"),
    QUARTER("季")
}

internal data class UsageBar(val label: String, val usageMs: Long, val audioMs: Long)

internal data class UsagePeriodSummary(
    val usageMs: Long,
    val audioMs: Long,
    val activeDays: Int,
    val elapsedDays: Int,
    val previousUsageMs: Long,
    val bars: List<UsageBar>,
    val categories: List<Pair<String, Long>>,
    val peakLabel: String
) {
    val averageDailyMs: Long get() = if (elapsedDays <= 0) 0L else usageMs / elapsedDays
}

/** 汇总当前日／周／月／季的数据，图表固定显示完整周期，统计只计算到今天。 */
internal fun usagePeriodSummary(
    days: Map<LocalDate, DailyUsage>,
    period: UsagePeriod,
    today: LocalDate = LocalDate.now()
): UsagePeriodSummary {
    val start = when (period) {
        UsagePeriod.DAY -> today
        UsagePeriod.WEEK -> today.with(DayOfWeek.MONDAY)
        UsagePeriod.MONTH -> today.withDayOfMonth(1)
        UsagePeriod.QUARTER -> LocalDate.of(today.year, ((today.monthValue - 1) / 3) * 3 + 1, 1)
    }
    val end = when (period) {
        UsagePeriod.DAY -> today
        UsagePeriod.WEEK -> start.plusDays(6)
        UsagePeriod.MONTH -> start.withDayOfMonth(start.lengthOfMonth())
        UsagePeriod.QUARTER -> start.plusMonths(3).minusDays(1)
    }
    val previousStart = when (period) {
        UsagePeriod.DAY -> today.minusDays(1)
        UsagePeriod.WEEK -> start.minusWeeks(1)
        UsagePeriod.MONTH -> start.minusMonths(1)
        UsagePeriod.QUARTER -> start.minusMonths(3)
    }
    val previousEnd = when (period) {
        UsagePeriod.DAY -> previousStart
        UsagePeriod.WEEK, UsagePeriod.MONTH, UsagePeriod.QUARTER -> start.minusDays(1)
    }
    val elapsed = dates(start, minOf(end, today))
    val elapsedDays = elapsed.map { days[it] ?: DailyUsage() }
    val bars = when (period) {
        UsagePeriod.DAY -> {
            val day = days[today] ?: DailyUsage()
            (0 until 24).map { hour ->
                UsageBar(
                    label = "%02d:00".format(hour),
                    usageMs = day.hourlyUsage[hour],
                    audioMs = day.hourlyAudio[hour]
                )
            }
        }
        UsagePeriod.WEEK, UsagePeriod.MONTH -> dates(start, end).map { date ->
            val day = days[date] ?: DailyUsage()
            UsageBar(
                label = if (period == UsagePeriod.WEEK) "${date.monthValue}/${date.dayOfMonth}" else date.dayOfMonth.toString(),
                usageMs = day.usageMs,
                audioMs = day.audioMs
            )
        }
        UsagePeriod.QUARTER -> (0 until 3).map { offset ->
            val month = start.plusMonths(offset.toLong())
            val monthDays = dates(month, month.withDayOfMonth(month.lengthOfMonth())).map { days[it] ?: DailyUsage() }
            UsageBar(
                label = "${month.monthValue} 月",
                usageMs = monthDays.sumOf { it.usageMs },
                audioMs = monthDays.sumOf { it.audioMs }
            )
        }
    }
    val categories = elapsedDays.flatMap { it.categories.entries }
        .groupBy({ it.key }, { it.value })
        .map { (category, values) -> category to values.sum() }
        .filter { it.second > 0L }
        .sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
    val peak = bars.maxByOrNull { it.usageMs }?.takeIf { it.usageMs > 0L }
    return UsagePeriodSummary(
        usageMs = elapsedDays.sumOf { it.usageMs },
        audioMs = elapsedDays.sumOf { it.audioMs },
        activeDays = elapsedDays.count { it.usageMs > 0L },
        elapsedDays = elapsedDays.size,
        previousUsageMs = dates(previousStart, previousEnd).sumOf { days[it]?.usageMs ?: 0L },
        bars = bars,
        categories = categories,
        peakLabel = peak?.label.orEmpty()
    )
}

private fun dates(start: LocalDate, end: LocalDate): List<LocalDate> {
    if (end.isBefore(start)) return emptyList()
    return generateSequence(start) { it.plusDays(1) }
        .takeWhile { !it.isAfter(end) }
        .toList()
}
