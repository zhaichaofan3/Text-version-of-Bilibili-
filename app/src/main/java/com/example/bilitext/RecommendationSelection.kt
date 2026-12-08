package com.example.bilitext

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_NAME = "appearance"
private const val SELECTION_KEY = "recommend_ups"

internal fun loadRecommendationUps(context: Context): List<FollowedUp> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(SELECTION_KEY, null)
        ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val mid = item.optLong("mid", 0L)
                if (mid <= 0L) continue
                add(FollowedUp(
                    mid = mid,
                    name = item.optString("name").ifBlank { trOffMain("UP 主") },
                    face = item.optString("face")
                ))
            }
        }
    }.getOrDefault(emptyList())
}

internal fun saveRecommendationUps(context: Context, ups: List<FollowedUp>) {
    val array = JSONArray()
    ups.forEach { up ->
        array.put(JSONObject().apply {
            put("mid", up.mid)
            put("name", up.name)
            put("face", up.face)
        })
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putString(SELECTION_KEY, array.toString()).apply()
}
