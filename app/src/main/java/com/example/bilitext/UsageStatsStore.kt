package com.example.bilitext

import android.app.Application
import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

/** Monotonic wall time; seeking, playback speed and loops cannot inflate elapsed time. */
internal class ActiveTimeCounter {
    private var since: Long? = null

    fun update(active: Boolean, now: Long): Long {
        val elapsed = since?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        since = if (active) now else null
        return elapsed
    }
}

internal data class UsageSnapshot(
    val usageMs: Long = 0L,
    val audioMs: Long = 0L,
    val watched: Map<String, Long> = emptyMap(),
    val videoCategories: Map<String, String> = emptyMap()
) {
    val favoriteCategories: List<Pair<String, Long>> get() = watched.entries
        .mapNotNull { (bvid, time) -> videoCategories[bvid]?.takeIf { it.isNotBlank() }?.let { it to time } }
        .groupBy({ it.first }, { it.second }).map { (category, times) -> category to times.sum() }
        .filter { it.second > 0 }.sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
}

internal class UsageStatsStore private constructor(private val application: Application) {
    private val prefs = application.getSharedPreferences("usage_statistics", Context.MODE_PRIVATE)
    private val usage = ActiveTimeCounter()
    private val audio = ActiveTimeCounter()
    private var foreground = false
    private var listening = false
    private var lastSave = SystemClock.elapsedRealtime()
    private val mutableStats = MutableStateFlow(read())
    val stats: StateFlow<UsageSnapshot> = mutableStats

    private fun read(): UsageSnapshot = runCatching {
        val watched = JSONObject(prefs.getString("watched", "{}").orEmpty())
        val categories = JSONObject(prefs.getString("categories", "{}").orEmpty())
        UsageSnapshot(prefs.getLong("usage_ms", 0L).coerceAtLeast(0), prefs.getLong("audio_ms", 0L).coerceAtLeast(0),
            watched.keys().asSequence().associateWith { watched.optLong(it).coerceAtLeast(0) },
            categories.keys().asSequence().associateWith { categories.optString(it) })
    }.getOrDefault(UsageSnapshot())

    @Synchronized fun setForeground(active: Boolean) {
        foreground = active
        tick(forceSave = true)
    }

    @Synchronized fun setListening(active: Boolean) {
        listening = active
        tick(forceSave = true)
    }

    @Synchronized fun tick(forceSave: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        val old = mutableStats.value
        mutableStats.value = old.copy(usageMs = old.usageMs + usage.update(foreground, now),
            audioMs = old.audioMs + audio.update(listening, now))
        saveIfNeeded(now, forceSave)
    }

    @Synchronized fun addWatching(bvid: String, milliseconds: Long) {
        if (milliseconds <= 0) return
        val old = mutableStats.value
        mutableStats.value = old.copy(watched = old.watched + (bvid to ((old.watched[bvid] ?: 0L) + milliseconds)))
        saveIfNeeded(SystemClock.elapsedRealtime(), false)
    }

    @Synchronized fun registerCategory(bvid: String, category: String) {
        val clean = category.trim()
        if (clean.isBlank()) return
        val old = mutableStats.value
        if (old.videoCategories[bvid] == clean) return
        mutableStats.value = old.copy(videoCategories = old.videoCategories + (bvid to clean))
        saveIfNeeded(SystemClock.elapsedRealtime(), true)
    }

    private fun saveIfNeeded(now: Long, force: Boolean) {
        if (!force && now - lastSave < 5_000L) return
        lastSave = now
        val value = mutableStats.value
        prefs.edit().putLong("usage_ms", value.usageMs).putLong("audio_ms", value.audioMs)
            .putString("watched", JSONObject(value.watched).toString())
            .putString("categories", JSONObject(value.videoCategories).toString()).apply()
    }

    companion object {
        @Volatile private var instance: UsageStatsStore? = null
        fun get(context: Context): UsageStatsStore = instance ?: synchronized(this) {
            instance ?: UsageStatsStore(context.applicationContext as Application).also { instance = it }
        }
    }
}

internal fun usageDuration(milliseconds: Long): String {
    val seconds = milliseconds.coerceAtLeast(0L) / 1000
    if (currentUiLanguage() == AppLanguage.ENGLISH) {
        return when {
            seconds >= 3600 -> "${seconds / 3600}h ${seconds / 60 % 60}m"
            seconds >= 60 -> "${seconds / 60}m ${seconds % 60}s"
            else -> "${seconds}s"
        }
    }
    return when {
        seconds >= 3600 -> "${seconds / 3600} 小时 ${seconds / 60 % 60} 分钟"
        seconds >= 60 -> "${seconds / 60} 分钟 ${seconds % 60} 秒"
        else -> "$seconds 秒"
    }
}
