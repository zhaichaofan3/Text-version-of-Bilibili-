package com.example.bilitext

import java.net.URI
import java.util.ArrayDeque

internal object LoginPolicy {
    const val LOGIN_URL = "https://passport.bilibili.com/h5-app/passport/login?gourl=https%3A%2F%2Fwww.bilibili.com%2F"

    fun allowNavigation(address: String, mainFrame: Boolean): Boolean = runCatching {
        val uri = URI(address)
        val host = uri.host?.lowercase() ?: return false
        if (!uri.scheme.equals("https", true) || uri.rawUserInfo != null || uri.port !in listOf(-1, 443)) return false
        !mainFrame || listOf("bilibili.com", "geetest.com", "geevisit.com").any { host == it || host.endsWith(".$it") }
    }.getOrDefault(false)

    fun cookiePairs(cookie: String): Map<String, String> = cookie.split(';').mapNotNull { item ->
        val key = item.substringBefore('=').trim()
        val value = item.substringAfter('=', "").trim()
        if (key.matches(Regex("[A-Za-z0-9_]+")) && value.isNotEmpty() && '\r' !in value && '\n' !in value) key to value else null
    }.toMap()

    fun hasSession(cookie: String): Boolean = cookiePairs(cookie)["SESSDATA"]?.let { it != "deleted" && it != "null" } == true

    fun sessionKey(cookie: String): String {
        val pairs = cookiePairs(cookie)
        return listOf("SESSDATA", "bili_jct", "DedeUserID").joinToString("\u0000") { pairs[it].orEmpty() }
    }

    fun mergeCookies(sources: List<String>): String {
        val sessionSource = sources.firstOrNull { hasSession(it) } ?: return ""
        val pairs = linkedMapOf<String, String>()
        sources.asReversed().forEach { pairs.putAll(cookiePairs(it)) }
        // Keep the session and accompanying user/CSRF values from the same preferred origin.
        pairs.putAll(cookiePairs(sessionSource))
        return pairs.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }
}

internal enum class LoginValidation { VALID, LOGGED_OUT, UNAVAILABLE }

/** Only one request at a time; stale callbacks and repeated page finishes cannot complete login twice. */
internal class LoginAttemptGate {
    private var candidate = ""
    private var attempts = 0
    private var nextAttemptAt = 0L
    private var pending: String? = null
    var completed = false
        private set

    fun begin(cookie: String, now: Long, force: Boolean = false): Boolean {
        if (completed || pending != null || !LoginPolicy.hasSession(cookie)) return false
        val key = LoginPolicy.sessionKey(cookie)
        if (key != candidate) { candidate = key; attempts = 0; nextAttemptAt = 0 }
        if (!force && (attempts >= 3 || now < nextAttemptAt)) return false
        pending = key; attempts++
        return true
    }

    fun finish(cookie: String, result: LoginValidation, now: Long): Boolean {
        if (pending != LoginPolicy.sessionKey(cookie) || completed) return false
        pending = null
        if (result == LoginValidation.VALID) { completed = true; return true }
        nextAttemptAt = now + if (result == LoginValidation.LOGGED_OUT) 30_000L else 8_000L
        return false
    }
}

internal class LoginRedirectGuard {
    private val visits = ArrayDeque<Pair<Long, String>>()
    var blocked = false
        private set

    fun visit(address: String, now: Long): Boolean {
        if (blocked) return false
        val key = runCatching { URI(address).let { "${it.host}${it.path}" } }.getOrDefault(address)
        while (visits.isNotEmpty() && now - visits.first.first > 20_000L) visits.removeFirst()
        visits.addLast(now to key)
        blocked = visits.size > 12 || visits.count { it.second == key } > 5
        return !blocked
    }
}
