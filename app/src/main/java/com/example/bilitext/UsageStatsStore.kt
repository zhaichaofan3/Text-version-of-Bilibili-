package com.example.bilitext

import android.app.Application
import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Monotonic wall time; seeking, playback speed and loops cannot inflate elapsed time. */
internal class ActiveTimeCounter {
    private var since: Long? = null

    fun update(active: Boolean, now: Long): Long {
        val elapsed = since?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        since = if (active) now else null
        return elapsed
    }
}

/** 单日统计：按小时的使用/音频时长，以及按分类的实际观看时长。 */
internal data class DailyUsage(
    val usageMs: Long = 0L,
    val audioMs: Long = 0L,
    val hourlyUsage: List<Long> = List(24) { 0L },
    val hourlyAudio: List<Long> = List(24) { 0L },
    val categories: Map<String, Long> = emptyMap()
)

internal data class UsageSnapshot(
    val usageMs: Long = 0L,
    val audioMs: Long = 0L,
    val watched: Map<String, Long> = emptyMap(),
    val videoCategories: Map<String, String> = emptyMap(),
    val days: Map<LocalDate, DailyUsage> = emptyMap()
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
    private var lastSavedDate: LocalDate? = null
    private val mutableStats = MutableStateFlow(read())
    val stats: StateFlow<UsageSnapshot> = mutableStats

    private fun read(): UsageSnapshot = runCatching {
        val watched = JSONObject(prefs.getString("watched", "{}").orEmpty())
        val categories = JSONObject(prefs.getString("categories", "{}").orEmpty())
        val days = linkedMapOf<LocalDate, DailyUsage>()
        for ((key, raw) in prefs.all) {
            if (!key.startsWith(DAY_PREFIX) || raw !is String) continue
            val date = runCatching { LocalDate.parse(key.removePrefix(DAY_PREFIX), DATE_FORMAT) }.getOrNull() ?: continue
            val data = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            days[date] = decodeDay(data)
        }
        UsageSnapshot(
            usageMs = prefs.getLong("usage_ms", 0L).coerceAtLeast(0),
            audioMs = prefs.getLong("audio_ms", 0L).coerceAtLeast(0),
            watched = watched.keys().asSequence().associateWith { watched.optLong(it).coerceAtLeast(0) },
            videoCategories = categories.keys().asSequence().associateWith { categories.optString(it) },
            days = days.toSortedMap()
        )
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
        val usageDelta = usage.update(foreground, now)
        val audioDelta = audio.update(listening, now)
        if (usageDelta > 0L || audioDelta > 0L) {
            val today = LocalDate.now()
            val hour = LocalTime.now().hour.coerceIn(0, 23)
            val day = old.days[today] ?: DailyUsage()
            val hourlyUsage = day.hourlyUsage.toMutableList()
            val hourlyAudio = day.hourlyAudio.toMutableList()
            if (usageDelta > 0L) hourlyUsage[hour] = hourlyUsage[hour] + usageDelta
            if (audioDelta > 0L) hourlyAudio[hour] = hourlyAudio[hour] + audioDelta
            val updatedDay = day.copy(
                usageMs = day.usageMs + usageDelta,
                audioMs = day.audioMs + audioDelta,
                hourlyUsage = hourlyUsage,
                hourlyAudio = hourlyAudio
            )
            mutableStats.value = old.copy(
                usageMs = old.usageMs + usageDelta,
                audioMs = old.audioMs + audioDelta,
                days = old.days + (today to updatedDay)
            )
        }
        saveIfNeeded(now, forceSave)
    }

    @Synchronized fun addWatching(bvid: String, milliseconds: Long) {
        if (milliseconds <= 0) return
        val old = mutableStats.value
        val today = LocalDate.now()
        val day = old.days[today] ?: DailyUsage()
        val category = old.videoCategories[bvid].orEmpty().ifBlank { UNCATEGORIZED }
        val updatedDay = day.copy(
            categories = day.categories + (category to ((day.categories[category] ?: 0L) + milliseconds))
        )
        mutableStats.value = old.copy(
            watched = old.watched + (bvid to ((old.watched[bvid] ?: 0L) + milliseconds)),
            days = old.days + (today to updatedDay)
        )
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
        val editor = prefs.edit()
            .putLong("usage_ms", value.usageMs)
            .putLong("audio_ms", value.audioMs)
            .putString("watched", JSONObject(value.watched).toString())
            .putString("categories", JSONObject(value.videoCategories).toString())
            .putInt("schema", SCHEMA_VERSION)
        val today = LocalDate.now()
        value.days[today]?.let { day -> editor.putString(DAY_PREFIX + today.format(DATE_FORMAT), encodeDay(day)) }
        if (lastSavedDate != today) {
            lastSavedDate = today
            val cutoff = today.minusDays(RETENTION_DAYS)
            for (key in prefs.all.keys) {
                if (!key.startsWith(DAY_PREFIX)) continue
                val date = runCatching { LocalDate.parse(key.removePrefix(DAY_PREFIX), DATE_FORMAT) }.getOrNull()
                if (date != null && date.isBefore(cutoff)) editor.remove(key)
            }
        }
        editor.apply()
    }

    private fun decodeDay(data: JSONObject): DailyUsage {
        val usageHours = LongArray(24)
        val audioHours = LongArray(24)
        data.optJSONArray("h")?.let { array ->
            for (i in 0 until minOf(24, array.length())) usageHours[i] = array.optLong(i).coerceAtLeast(0L)
        }
        data.optJSONArray("ha")?.let { array ->
            for (i in 0 until minOf(24, array.length())) audioHours[i] = array.optLong(i).coerceAtLeast(0L)
        }
        val categories = linkedMapOf<String, Long>()
        data.optJSONObject("c")?.let { objectValue ->
            for (key in objectValue.keys()) categories[key] = objectValue.optLong(key).coerceAtLeast(0L)
        }
        return DailyUsage(
            usageMs = data.optLong("u").coerceAtLeast(0L),
            audioMs = data.optLong("a").coerceAtLeast(0L),
            hourlyUsage = usageHours.toList(),
            hourlyAudio = audioHours.toList(),
            categories = categories
        )
    }

    private fun encodeDay(day: DailyUsage): String = JSONObject()
        .put("u", day.usageMs)
        .put("a", day.audioMs)
        .put("h", JSONArray(day.hourlyUsage))
        .put("ha", JSONArray(day.hourlyAudio))
        .put("c", JSONObject(day.categories))
        .toString()

    companion object {
        private const val DAY_PREFIX = "day_"
        private const val RETENTION_DAYS = 400L
        private const val SCHEMA_VERSION = 2
        private const val UNCATEGORIZED = "未分类"
        private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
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
