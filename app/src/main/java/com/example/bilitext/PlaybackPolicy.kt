package com.example.bilitext

import java.net.URI

internal object PlaybackPolicy {
    const val SEEK_INCREMENT_MS = 10_000L

    fun mediaUrls(primary: String, backups: List<String>): List<String> = (listOf(primary) + backups)
        .map { if (it.startsWith("http://")) "https://" + it.removePrefix("http://") else it }
        .filter { allows(it) }.distinct()

    fun mediaUrl(primary: String, backups: List<String>): String = mediaUrls(primary, backups).firstOrNull().orEmpty()

    fun allows(url: String): Boolean = runCatching {
        val uri = URI(url)
        val host = uri.host?.lowercase() ?: return false
        uri.scheme.equals("https", true) && uri.rawUserInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            listOf("bilivideo.com", "bilivideo.cn", "biliapi.net").any { host == it || host.endsWith(".$it") }
    }.getOrDefault(false)
}
