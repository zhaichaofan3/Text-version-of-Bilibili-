package com.example.bilitext

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal const val HOME_PIN_LIMIT = 20

/** 放到首页的自选视频：保存在本机，应用升级后保留，卸载或清除数据后删除。 */
internal object HomePinStore {
    private const val PREFS = "home_pins"
    private const val KEY = "videos"

    fun load(context: Context): List<VideoItem> = runCatching {
        decodeHomePins(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]").orEmpty())
    }.getOrDefault(emptyList())

    fun save(context: Context, videos: List<VideoItem>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encodeHomePins(videos)).apply()
    }
}

/** 已在首页时移除，否则放到最前面；最多保留 [limit] 个。 */
internal fun toggleHomePin(videos: List<VideoItem>, video: VideoItem, limit: Int = HOME_PIN_LIMIT): List<VideoItem> {
    if (videos.any { it.id == video.id }) return videos.filterNot { it.id == video.id }
    return (listOf(video) + videos).take(limit)
}

internal fun encodeHomePins(videos: List<VideoItem>): String {
    val array = JSONArray()
    for (video in videos) {
        array.put(JSONObject().apply {
            put("id", video.id)
            put("title", video.title)
            put("author", video.author)
            put("duration", video.duration)
            put("cover", video.cover)
            put("tag", video.tag)
            put("views", video.views)
            put("date", video.date)
            put("url", video.url)
            put("publishedAt", video.publishedAt)
        })
    }
    return array.toString()
}

internal fun decodeHomePins(raw: String): List<VideoItem> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id")
            if (id.isBlank()) continue
            add(VideoItem(
                id = id,
                title = item.optString("title"),
                author = item.optString("author"),
                description = "",
                duration = item.optString("duration"),
                views = item.optString("views"),
                date = item.optString("date"),
                tag = item.optString("tag"),
                cover = item.optString("cover"),
                publishedAt = item.optLong("publishedAt", 0L),
                url = item.optString("url").ifBlank { "https://www.bilibili.com/video/$id" }
            ))
        }
    }
}.getOrDefault(emptyList())
