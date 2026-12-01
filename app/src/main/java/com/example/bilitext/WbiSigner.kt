package com.example.bilitext

import java.net.URLEncoder
import java.security.MessageDigest

internal object WbiSigner {
    private val permutation = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13
    )

    fun mixinKey(imgKey: String, subKey: String): String {
        val source = imgKey + subKey
        require(source.length == 64) { "Invalid WBI keys" }
        return permutation.map { source[it] }.joinToString("")
    }

    fun sign(params: Map<String, String>, imgKey: String, subKey: String): String {
        val query = params.toSortedMap().entries.joinToString("&") { (key, value) ->
            val clean = value.filterNot { it in "!'()*" }
            "$key=${URLEncoder.encode(clean, "UTF-8").replace("+", "%20") }"
        }
        val digest = MessageDigest.getInstance("MD5").digest((query + mixinKey(imgKey, subKey)).toByteArray(Charsets.UTF_8))
        val signature = digest.joinToString("") { "%02x".format(it) }
        return "$query&w_rid=$signature"
    }
}
