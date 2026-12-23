package com.example.bilitext

import java.util.concurrent.ConcurrentHashMap

/**
 * 详情页播放时预取的音频地址，切到后台或手动进入后台听视频时直接复用，
 * 避开播放地址接口的往返等待。地址只在内存中保存，应用进程结束即清空。
 */
internal object AudioUrlCache {
    private const val TTL_MS = 30 * 60 * 1000L
    private data class Entry(val url: String, val at: Long)
    private val entries = ConcurrentHashMap<String, Entry>()

    fun get(bvid: String, page: Int): String? {
        val key = "$bvid:$page"
        val entry = entries[key] ?: return null
        if (System.currentTimeMillis() - entry.at > TTL_MS) {
            entries.remove(key)
            return null
        }
        return entry.url
    }

    fun put(bvid: String, page: Int, url: String) {
        if (url.isNotBlank()) entries["$bvid:$page"] = Entry(url, System.currentTimeMillis())
    }
}
