package com.example.bilitext

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 关注列表中置顶的 UP 主，按账号 UID 分开保存，应用升级后保留。 */
internal object FollowingPinStore {
    private const val PREFS = "following_pins"

    private fun key(ownerMid: Long): String = "ups_$ownerMid"

    fun load(context: Context, ownerMid: Long): List<FollowedUp> {
        if (ownerMid <= 0L) return emptyList()
        return runCatching {
            decodeFollowingPins(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(key(ownerMid), "[]").orEmpty())
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, ownerMid: Long, ups: List<FollowedUp>) {
        if (ownerMid <= 0L) return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(ownerMid), encodeFollowingPins(ups)).apply()
    }
}

/** 已在置顶时取消，否则放到最前面。 */
internal fun toggleFollowingPin(pins: List<FollowedUp>, up: FollowedUp): List<FollowedUp> {
    if (pins.any { it.mid == up.mid }) return pins.filterNot { it.mid == up.mid }
    return listOf(up) + pins.filterNot { it.mid == up.mid }
}

internal fun mergePinnedFollowings(pins: List<FollowedUp>, items: List<FollowedUp>): List<FollowedUp> {
    val pinnedIds = pins.mapTo(mutableSetOf()) { it.mid }
    val itemsById = items.associateBy { it.mid }
    val pinned = pins.map { itemsById[it.mid] ?: it }
    val rest = items.filterNot { it.mid in pinnedIds }
    return (pinned + rest).distinctBy { it.mid }
}

internal fun upMatchesQuery(up: FollowedUp, query: String): Boolean {
    val keyword = query.trim()
    if (keyword.isEmpty()) return true
    return up.name.contains(keyword, ignoreCase = true) ||
        up.mid.toString().contains(keyword) ||
        up.sign.contains(keyword, ignoreCase = true)
}

/** 置顶的 UP 主排在最前；搜索时只保留与关键词匹配的置顶项。 */
internal fun arrangeFollowedUps(pins: List<FollowedUp>, items: List<FollowedUp>, query: String = ""): List<FollowedUp> {
    val visiblePins = if (query.isBlank()) pins else pins.filter { upMatchesQuery(it, query) }
    return mergePinnedFollowings(visiblePins, items)
}

internal fun encodeFollowingPins(ups: List<FollowedUp>): String {
    val array = JSONArray()
    for (up in ups) {
        array.put(JSONObject().apply {
            put("mid", up.mid)
            put("name", up.name)
            put("face", up.face)
            put("sign", up.sign)
            put("official", up.official)
        })
    }
    return array.toString()
}

internal fun decodeFollowingPins(raw: String): List<FollowedUp> = runCatching {
    val array = JSONArray(raw)
    buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val mid = item.optLong("mid", 0L)
            if (mid <= 0L) continue
            add(FollowedUp(
                mid = mid,
                name = item.optString("name").ifBlank { trOffMain("UP 主") },
                face = item.optString("face"),
                sign = item.optString("sign"),
                official = item.optBoolean("official", false)
            ))
        }
    }.distinctBy { it.mid }
}.getOrDefault(emptyList())
