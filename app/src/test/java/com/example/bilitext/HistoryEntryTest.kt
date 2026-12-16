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

    private fun titled(id: String, title: String, author: String) = entry(0, 100).copy(
        video = entry(0, 100).video.copy(id = id, title = title, author = author)
    )

    @Test fun filterMatchesTitleOrAuthorIgnoringCase() {
        val items = listOf(
            titled("BV1", "Cooking Show", "Alice"),
            titled("BV2", "Daily Vlog", "Bob"),
            titled("BV3", "旅行记录", "小米")
        )
        assertEquals(listOf("BV1"), filterHistory(items, "cooking").map { it.video.id })
        assertEquals(listOf("BV2"), filterHistory(items, "BOB").map { it.video.id })
        assertEquals(listOf("BV3"), filterHistory(items, "小米").map { it.video.id })
    }

    @Test fun blankQueryKeepsAllAndUnknownQueryFindsNothing() {
        val items = listOf(titled("BV1", "A", "B"))
        assertEquals(items, filterHistory(items, "  "))
        assertEquals(emptyList<HistoryEntry>(), filterHistory(items, "missing"))
    }
}
