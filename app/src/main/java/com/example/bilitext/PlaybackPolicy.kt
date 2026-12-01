package com.example.bilitext

import java.net.URI

internal object PlaybackPolicy {
    const val SEEK_INCREMENT_MS = 10_000L

    fun allows(url: String): Boolean = runCatching {
        val uri = URI(url)
        val host = uri.host?.lowercase() ?: return false
        uri.scheme.equals("https", true) && uri.rawUserInfo == null &&
            (uri.port == -1 || uri.port == 443) &&
            listOf("bilivideo.com", "bilivideo.cn", "biliapi.net").any { host == it || host.endsWith(".$it") }
    }.getOrDefault(false)
}
