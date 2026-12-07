package com.example.bilitext

internal data class FollowingFeedPage(val items: List<VideoItem>, val nextOffset: String)

internal fun mergeRecommendationVideos(feeds: List<List<VideoItem>>, limit: Int = 40): List<VideoItem> =
    feeds.flatten().distinctBy { it.id }.sortedByDescending { it.publishedAt }.take(limit)

internal fun recommendationSourceLabel(source: String): String = when (source) {
    RecommendationSource.FOLLOWING -> "关注动态"
    RecommendationSource.SELECTED -> "指定 UP"
    else -> "综合推荐"
}

internal fun recommendationEmptyMessage(source: String): String = when (source) {
    RecommendationSource.FOLLOWING -> "关注的 UP 主最近没有新视频"
    RecommendationSource.SELECTED -> "还没有选择 UP 主，请到设置中选择"
    else -> "暂时没有推荐内容"
}
