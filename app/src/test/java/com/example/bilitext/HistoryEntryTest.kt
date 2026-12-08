package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryEntryTest {
    private fun entry(progress: Int, duration: Int, finished: Boolean = false) = HistoryEntry(
        video = VideoItem("BV-history", "Title", "Author", "", "10:00", "", "刚刚", "视频"),
        page = 1,
        totalPages = 1,
        progressSeconds = progress,
        durationSeconds = duration,
        viewedAt = 0L,
        finished = finished
    )

    @Test fun finishedEntryShowsFinishedLabel() {
        assertEquals("已看完", historyProgressLabel(entry(600, 600, finished = true)))
    }

    @Test fun progressLabelIncludesTotalDuration() {
        assertEquals("已看 1:30 / 10:00", historyProgressLabel(entry(90, 600)))
    }

    @Test fun progressLabelWithoutDurationOnlyShowsWatchedTime() {
        assertEquals("已看 1:30", historyProgressLabel(entry(90, 0)))
    }

    @Test fun untouchedEntryShowsNotStarted() {
        assertEquals("尚未开始", historyProgressLabel(entry(0, 600)))
    }

    @Test fun progressFractionIsClamped() {
        assertEquals(0.5f, historyProgressFraction(entry(300, 600)), 0.001f)
        assertEquals(0f, historyProgressFraction(entry(0, 0)), 0.001f)
        assertEquals(1f, historyProgressFraction(entry(900, 600)), 0.001f)
    }
}
