package com.example.bilitext

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal object LoginSessionValidator {
    suspend fun validate(cookie: String): LoginValidation = withContext(Dispatchers.IO) {
        val connection = URL("https://api.bilibili.com/x/web-interface/nav").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000; connection.readTimeout = 5_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Cookie", cookie)
            connection.setRequestProperty("Referer", "https://www.bilibili.com/")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 BiliText/0.1")
            if (connection.responseCode != 200) return@withContext LoginValidation.UNAVAILABLE
            val response = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
            val data = response.optJSONObject("data")
            when {
                response.optInt("code", -1) == 0 && data?.optBoolean("isLogin") == true && data.optLong("mid") > 0 -> LoginValidation.VALID
                response.optInt("code") == -101 || data?.optBoolean("isLogin") == false -> LoginValidation.LOGGED_OUT
                else -> LoginValidation.UNAVAILABLE
            }
        } catch (_: Exception) { LoginValidation.UNAVAILABLE }
        finally { connection.disconnect() }
    }
}
