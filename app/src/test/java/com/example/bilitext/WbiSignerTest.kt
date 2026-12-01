package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WbiSignerTest {
    private val img = "7cd084941338484aae1ad9425b84077c"
    private val sub = "4932caff0ff746eab6f01bf08b70ac45"

    @Test fun knownWbiKeyPermutation() {
        assertEquals("ea1db124af3c7062474693fa704f4ff8", WbiSigner.mixinKey(img, sub))
    }

    @Test fun knownSignedRequest() {
        val params = mapOf("foo" to "114", "bar" to "514", "baz" to "1919810", "wts" to "1702204169")
        assertEquals("bar=514&baz=1919810&foo=114&wts=1702204169&w_rid=6149fdadf571698ca7e6a567265cd0ee", WbiSigner.sign(params, img, sub))
    }

    @Test fun queryFiltersReservedCharactersAndEncodesSpace() {
        val query = WbiSigner.sign(mapOf("keyword" to "a b!'()*中文", "wts" to "1"), img, sub)
        assertTrue(query.startsWith("keyword=a%20b%E4%B8%AD%E6%96%87&wts=1&w_rid="))
        assertFalse(query.contains("+"))
    }
}
