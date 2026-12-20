package com.example.bilitext

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.UUID

internal data class AudioTrack(val bvid: String, val videoTitle: String, val author: String,
    val page: Int, val partTitle: String) {
    val id: String get() = "$bvid:$page"
    val address: String get() = "bilitext://audio/$bvid/$page"
    val label: String get() = "P$page · $partTitle"
}

internal object AudioAddress {
    fun parse(value: String): Pair<String, Int>? = runCatching {
        val uri = URI(value)
        val segments = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
        if (uri.scheme != "bilitext" || uri.host != "audio" || uri.rawUserInfo != null ||
            uri.port != -1 || uri.query != null || uri.fragment != null || segments.size != 2) return null
        val page = segments[1].toIntOrNull() ?: return null
        if (!segments[0].matches(Regex("BV[0-9A-Za-z]{10}")) || page !in 1..2000) return null
        if (uri.rawPath != "/${segments[0]}/$page") return null
        segments[0] to page
    }.getOrNull()
}

internal data class SavedAudioQueue(val tracks: List<AudioTrack>, val index: Int, val position: Long,
    val rate: Float = 1f, val repeat: Int = 0, val range: AudioRangeLoop? = null)

internal object AudioQueuePlan {
    fun fromPages(video: VideoItem, pages: List<VideoPage>, selectedPage: Int): SavedAudioQueue {
        val tracks = pages.distinctBy { it.page }.sortedBy { it.page }.map {
            AudioTrack(video.id, video.title, video.author, it.page, it.title)
        }
        require(tracks.isNotEmpty()) { "暂无可播放分集" }
        val index = tracks.indexOfFirst { it.page == selectedPage }
        require(index >= 0) { "所选分集不可用" }
        return SavedAudioQueue(tracks, index, 0L)
    }

    /** 追加播放列表时按 bvid:page 去重，保持已有条目的顺序。 */
    fun append(existing: List<AudioTrack>, additions: List<AudioTrack>): List<AudioTrack> {
        val known = existing.mapTo(mutableSetOf()) { it.id }
        return existing + additions.filter { known.add(it.id) }
    }
}

/** Persists metadata and progress, never signed CDN URLs or login credentials. */
internal object AudioQueueStore {
    private fun encode(queue: SavedAudioQueue): JSONObject = JSONObject().apply {
        put("index", queue.index); put("position", queue.position); put("rate", queue.rate); put("repeat", queue.repeat)
        queue.range?.let { loop -> put("range", JSONObject().apply {
            put("mediaId", loop.mediaId); put("start", loop.startMs); put("end", loop.endMs); put("previousRepeat", loop.previousRepeat)
        }) }
        put("tracks", JSONArray().apply { queue.tracks.forEach { t -> put(JSONObject().apply {
            put("bvid", t.bvid); put("title", t.videoTitle); put("author", t.author)
            put("page", t.page); put("part", t.partTitle)
        }) } })
    }

    private fun decode(json: JSONObject): SavedAudioQueue {
        val array = json.getJSONArray("tracks")
        require(array.length() <= 2000)
        val tracks = (0 until array.length()).map { i -> array.getJSONObject(i).let {
            AudioTrack(it.getString("bvid"), it.getString("title"), it.getString("author"), it.getInt("page"), it.getString("part"))
        } }
        require(tracks.all { AudioAddress.parse(it.address) != null })
        require(tracks.distinctBy { it.id }.size == tracks.size)
        val index = json.optInt("index").coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
        val range = json.optJSONObject("range")?.let {
            AudioRangeLoop(it.optString("mediaId"), it.optLong("start", -1), it.optLong("end", -1), it.optInt("previousRepeat").coerceIn(0, 2))
        }?.takeIf { it.mediaId == tracks.getOrNull(index)?.id && it.startMs >= 0 && it.endMs > it.startMs && it.endMs - it.startMs >= AudioRangePolicy.MIN_LENGTH_MS }
        return SavedAudioQueue(tracks, index, json.optLong("position").coerceAtLeast(0),
            json.optDouble("rate", 1.0).toFloat().coerceIn(0.5f, 2f), json.optInt("repeat").coerceIn(0, 2), range)
    }

    fun load(context: Context): SavedAudioQueue? = runCatching {
        val text = context.getSharedPreferences("audio_queue", Context.MODE_PRIVATE).getString("state", null) ?: return null
        decode(JSONObject(text)).takeIf { it.tracks.isNotEmpty() }
    }.getOrNull()

    fun save(context: Context, queue: SavedAudioQueue) {
        context.getSharedPreferences("audio_queue", Context.MODE_PRIVATE).edit().putString("state", encode(queue).toString()).apply()
    }

    /** 手动关闭后台播放时清除队列，避免下次启动自动恢复。 */
    fun clear(context: Context) {
        context.getSharedPreferences("audio_queue", Context.MODE_PRIVATE).edit().remove("state").apply()
    }

    @Synchronized fun request(context: Context, queue: SavedAudioQueue): String {
        val token = UUID.randomUUID().toString()
        val file = AtomicFile(File(context.filesDir, "audio-request.json"))
        val output = file.startWrite()
        try {
            output.write(encode(queue).put("token", token).toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(output)
        } catch (error: Exception) { file.failWrite(output); throw error }
        return token
    }

    @Synchronized fun takeRequest(context: Context, token: String): SavedAudioQueue? = runCatching {
        val file = AtomicFile(File(context.filesDir, "audio-request.json"))
        val json = file.openRead().bufferedReader().use { JSONObject(it.readText()) }
        if (json.optString("token") != token) return null
        val queue = decode(json)
        file.delete()
        queue.takeIf { it.tracks.isNotEmpty() }
    }.getOrNull()
}
