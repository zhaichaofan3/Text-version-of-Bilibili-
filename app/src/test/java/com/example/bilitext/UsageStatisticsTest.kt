package com.example.bilitext

import org.junit.Assert.*
import org.junit.Test

class UsageStatisticsTest {
    @Test fun startsAtFirstActiveEventAndNeverCountsIdleTime() {
        val counter = ActiveTimeCounter()
        assertEquals(0L, counter.update(false, 1000))
        assertEquals(0L, counter.update(true, 5000))
        assertEquals(1000L, counter.update(true, 6000))
        assertEquals(500L, counter.update(false, 6500))
        assertEquals(0L, counter.update(false, 99_000))
        assertEquals(0L, counter.update(true, 100_000))
        assertEquals(1000L, counter.update(false, 101_000))
    }

    @Test fun overlappingHeartbeatCallsDoNotCountTheSameTimeTwice() {
        val counter = ActiveTimeCounter()
        counter.update(true, 0)
        val elapsed = counter.update(true, 1000) + counter.update(true, 1000) + counter.update(true, 1500) + counter.update(false, 2000)
        assertEquals(2000L, elapsed)
        assertEquals(0L, counter.update(false, 4000))
    }

    @Test fun foregroundAndAudioCanBeCountedIndependently() {
        val foreground = ActiveTimeCounter()
        val audio = ActiveTimeCounter()
        foreground.update(true, 0); audio.update(true, 0)
        assertEquals(5000L, foreground.update(false, 5000))
        assertEquals(10_000L, audio.update(false, 10_000))
        assertEquals(0L, foreground.update(false, 10_000))
    }

    @Test fun categoriesAggregateRealWatchTimeAndIgnoreUnknownMetadata() {
        val snapshot = UsageSnapshot(watched = mapOf("a" to 2000L, "b" to 4000L, "c" to 5000L, "unknown" to 99_000L),
            videoCategories = mapOf("a" to "知识", "b" to "知识", "c" to "音乐"))
        assertEquals(listOf("知识" to 6000L, "音乐" to 5000L), snapshot.favoriteCategories)
        assertTrue(UsageSnapshot().favoriteCategories.isEmpty())
    }

    @Test fun durationLabelsShowActualSecondsWithoutInventingMinutes() {
        assertEquals("0 秒", usageDuration(0))
        assertEquals("59 秒", usageDuration(59_999))
        assertEquals("1 分钟 1 秒", usageDuration(61_000))
        assertEquals("1 小时 1 分钟", usageDuration(3_660_000))
    }
}
