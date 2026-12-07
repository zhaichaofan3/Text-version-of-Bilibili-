package com.example.bilitext

import org.json.JSONObject

internal data class VideoCategory(val tid: Int, val name: String, val count: Int = 0)

/** 解析 UP 主投稿接口返回的分类统计（tlist），按视频数从多到少排列。 */
internal fun parseAuthorCategories(tlist: JSONObject?): List<VideoCategory> {
    tlist ?: return emptyList()
    val result = buildList {
        for (key in tlist.keys()) {
            val item = tlist.optJSONObject(key) ?: continue
            val tid = item.optInt("tid", key.toIntOrNull() ?: 0)
            val name = item.optString("name").trim()
            if (tid <= 0 || name.isBlank()) continue
            add(VideoCategory(tid, name, item.optInt("count", 0).coerceAtLeast(0)))
        }
    }
    return result.sortedWith(compareByDescending<VideoCategory> { it.count }.thenBy { it.name })
}
