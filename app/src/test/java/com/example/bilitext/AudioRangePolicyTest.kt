package com.example.bilitext

import org.junit.Assert.*
import org.junit.Test

class AudioRangePolicyTest {
    @Test fun parsesExampleWithMinutesBeyondOneHour() {
        assertEquals(3_033_000L, AudioRangePolicy.parse("50:33"))
        assertEquals(3_644_000L, AudioRangePolicy.parse("60:44"))
        assertEquals(3_644_000L, AudioRangePolicy.parse("1:00:44"))
        assertEquals(83_000L, AudioRangePolicy.parse(" 1：23 "))
    }

    @Test fun rejectsAmbiguousOrInvalidTimes() {
        listOf("", "50", "1:60", "1:60:00", "-1:20", "1.5:20", "1:2:3:4", "one:20", "9999999:00").forEach {
            assertNull(it, AudioRangePolicy.parse(it))
        }
    }

    @Test fun validatesOrderLengthAndDurationBeforeEnabling() {
        assertNull(AudioRangePolicy.error(3_033_000L, 3_644_000L, 4_000_000L))
        assertNull(AudioRangePolicy.error(0L, 1000L, 1000L))
        assertNotNull(AudioRangePolicy.error(null, 1000L, 2000L))
        assertNotNull(AudioRangePolicy.error(1000L, 1000L, 2000L))
        assertNotNull(AudioRangePolicy.error(2000L, 1000L, 3000L))
        assertNotNull(AudioRangePolicy.error(0L, 999L, 2000L))
        assertNotNull(AudioRangePolicy.error(-1L, 1000L, 2000L))
        assertNotNull(AudioRangePolicy.error(1000L, 3000L, 2000L))
        assertNotNull(AudioRangePolicy.error(0L, 1000L, -1L))
    }

    @Test fun jumpsOnlyOutsideTheSelectedIntervalOnTheSamePart() {
        val loop = AudioRangeLoop("video:2", 10_000L, 15_000L)
        assertEquals(10_000L, AudioRangePolicy.target(loop, "video:2", 15_000L))
        assertEquals(10_000L, AudioRangePolicy.target(loop, "video:2", 9_999L))
        assertNull(AudioRangePolicy.target(loop, "video:2", 10_000L))
        assertNull(AudioRangePolicy.target(loop, "video:2", 14_999L))
        assertNull(AudioRangePolicy.target(loop, "video:1", 20_000L))
        assertNull(AudioRangePolicy.target(null, "video:2", 20_000L))
    }

    @Test fun formatsHoursWithoutLosingMeaning() {
        assertEquals("0:00", AudioRangePolicy.format(0))
        assertEquals("50:33", AudioRangePolicy.format(3_033_000L))
        assertEquals("1:00:44", AudioRangePolicy.format(3_644_000L))
        listOf(0L, 1_000L, 3_033_000L, 3_644_000L, 90_000_000L).forEach { assertEquals(it, AudioRangePolicy.parse(AudioRangePolicy.format(it))) }
    }

    @Test fun draggedHandlesKeepOneSecondGapAtBothEdges() {
        assertEquals(8_000L to 9_000L, AudioRangePolicy.drag(9f, 9f, 100_000L, true))
        assertEquals(10_000L to 11_000L, AudioRangePolicy.drag(10f, 10f, 100_000L, false))
        assertEquals(0L to 1_000L, AudioRangePolicy.drag(-5f, 0f, 100_000L, true))
        assertEquals(99_000L to 100_000L, AudioRangePolicy.drag(100f, 150f, 100_000L, false))
    }

    @Test fun sliderRoundsToSecondsAndStaysInsideFractionalDuration() {
        assertEquals(3_033_000L to 3_644_000L, AudioRangePolicy.drag(3033.1f, 3643.9f, 4_000_000L, true))
        assertEquals(105_000L to 107_000L, AudioRangePolicy.drag(105f, 108f, 107_072L, false))
    }
}
