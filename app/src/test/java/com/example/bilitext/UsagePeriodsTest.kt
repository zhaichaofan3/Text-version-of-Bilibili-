package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class UsagePeriodsTest {
    private fun day(
        usageMs: Long = 0L,
        audioMs: Long = 0L,
        categories: Map<String, Long> = emptyMap()
    ) = DailyUsage(usageMs = usageMs, audioMs = audioMs, categories = categories)

    @Test fun daySummaryUsesHourlyBucketsAndYesterdayForComparison() {
        val today = LocalDate.of(2026, 12, 23)
        val hourlyUsage = MutableList(24) { 0L }.apply { this[20] = 3_600_000L }
        val hourlyAudio = MutableList(24) { 0L }.apply { this[21] = 600_000L }
        val days = mapOf(
            today to DailyUsage(
                usageMs = 3_600_000L,
                audioMs = 600_000L,
                hourlyUsage = hourlyUsage,
                hourlyAudio = hourlyAudio,
                categories = mapOf("动画" to 1_200_000L)
            ),
            today.minusDays(1) to day(1_800_000L)
        )
        val summary = usagePeriodSummary(days, UsagePeriod.DAY, today)

        assertEquals(3_600_000L, summary.usageMs)
        assertEquals(600_000L, summary.audioMs)
        assertEquals(1, summary.activeDays)
        assertEquals(1, summary.elapsedDays)
        assertEquals(3_600_000L, summary.averageDailyMs)
        assertEquals(1_800_000L, summary.previousUsageMs)
        assertEquals(24, summary.bars.size)
        assertEquals(3_600_000L, summary.bars[20].usageMs)
        assertEquals(600_000L, summary.bars[21].audioMs)
        assertEquals("20:00", summary.peakLabel)
    }

    @Test fun weekSummaryCountsElapsedDaysAndPreviousWeek() {
        val today = LocalDate.of(2026, 12, 23) // Wednesday
        val monday = LocalDate.of(2026, 12, 21)
        val days = mapOf(
            monday to day(600_000L),
            today to day(1_200_000L, categories = mapOf("知识" to 900_000L)),
            monday.minusWeeks(1) to day(300_000L)
        )
        val summary = usagePeriodSummary(days, UsagePeriod.WEEK, today)

        assertEquals(1_800_000L, summary.usageMs)
        assertEquals(2, summary.activeDays)
        assertEquals(3, summary.elapsedDays)
        assertEquals(600_000L, summary.averageDailyMs)
        assertEquals(300_000L, summary.previousUsageMs)
        assertEquals(7, summary.bars.size)
        assertEquals("12/23", summary.peakLabel)
        assertEquals(listOf("知识" to 900_000L), summary.categories)
    }

    @Test fun monthSummaryKeepsFullMonthBarsButAveragesElapsedDays() {
        val today = LocalDate.of(2026, 12, 23)
        val days = mapOf(
            today.withDayOfMonth(1) to day(300_000L),
            today to day(900_000L)
        )
        val summary = usagePeriodSummary(days, UsagePeriod.MONTH, today)

        assertEquals(1_200_000L, summary.usageMs)
        assertEquals(2, summary.activeDays)
        assertEquals(23, summary.elapsedDays)
        assertEquals(1_200_000L / 23, summary.averageDailyMs)
        assertEquals(31, summary.bars.size)
        assertEquals("23", summary.peakLabel)
    }

    @Test fun quarterSummaryGroupsByMonthAndComparesPreviousQuarter() {
        val today = LocalDate.of(2026, 12, 23)
        val days = mapOf(
            LocalDate.of(2026, 10, 1) to day(600_000L),
            LocalDate.of(2026, 11, 1) to day(1_200_000L),
            LocalDate.of(2026, 12, 1) to day(1_800_000L),
            LocalDate.of(2026, 9, 1) to day(360_000L)
        )
        val summary = usagePeriodSummary(days, UsagePeriod.QUARTER, today)

        assertEquals(3_600_000L, summary.usageMs)
        assertEquals(3, summary.activeDays)
        assertEquals(3, summary.bars.size)
        assertEquals(listOf("10 月", "11 月", "12 月"), summary.bars.map { it.label })
        assertEquals(1_800_000L, summary.bars[2].usageMs)
        assertEquals(360_000L, summary.previousUsageMs)
        assertEquals("12 月", summary.peakLabel)
    }

    @Test fun categoriesAggregateAndSortWithinPeriod() {
        val today = LocalDate.of(2026, 12, 23)
        val days = mapOf(
            LocalDate.of(2026, 12, 21) to day(1_000L, categories = mapOf("动画" to 500L, "音乐" to 100L)),
            today to day(1_000L, categories = mapOf("动画" to 300L, "知识" to 900L))
        )
        val summary = usagePeriodSummary(days, UsagePeriod.WEEK, today)

        assertEquals(listOf("知识" to 900L, "动画" to 800L, "音乐" to 100L), summary.categories)
    }

    @Test fun sundayStillBelongsToThePreviousMondayWeek() {
        val sunday = LocalDate.of(2026, 12, 27)
        assertTrue(sunday.dayOfWeek.value == 7)
        val summary = usagePeriodSummary(mapOf(sunday to day(60_000L)), UsagePeriod.WEEK, sunday)

        assertEquals(7, summary.elapsedDays)
        assertEquals(7, summary.bars.size)
        assertEquals("12/27", summary.peakLabel)
    }
}
