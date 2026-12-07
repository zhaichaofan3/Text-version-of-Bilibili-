package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class RecommendationFeedsTest {
    private fun video(id: String, publishedAt: Long) = VideoItem(
        id = id, title = id, author = "UP", description = "", duration = "1:00",
        views = "1", date = "", tag = "视频", publishedAt = publishedAt
    )

    @Test fun mergeSortsByPublishTimeAndDeduplicates() {
        val merged = mergeRecommendationVideos(
            listOf(
                listOf(video("a", 10L), video("b", 30L)),
                listOf(video("b", 30L), video("c", 20L), video("d", 5L))
            ),
            limit = 3
        )
        assertEquals(listOf("b", "c", "a"), merged.map { it.id })
    }

    @Test fun mergeKeepsSingleCopyPerVideo() {
        val merged = mergeRecommendationVideos(listOf(listOf(video("a", 1L)), listOf(video("a", 1L))))
        assertEquals(1, merged.size)
    }

    @Test fun sourceLabelsAndEmptyMessagesMatchSources() {
        assertEquals("综合推荐", recommendationSourceLabel(RecommendationSource.ALL))
        assertEquals("关注动态", recommendationSourceLabel(RecommendationSource.FOLLOWING))
        assertEquals("指定 UP", recommendationSourceLabel(RecommendationSource.SELECTED))
        assertEquals("关注的 UP 主最近没有新视频", recommendationEmptyMessage(RecommendationSource.FOLLOWING))
        assertEquals("还没有选择 UP 主，请到设置中选择", recommendationEmptyMessage(RecommendationSource.SELECTED))
    }
}
