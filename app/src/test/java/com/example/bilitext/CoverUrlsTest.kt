package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverUrlsTest {
    @Test fun protocolRelativeCoverBecomesHttps() {
        assertEquals("https://i0.hdslb.com/bfs/archive/a.jpg",
            CoverUrls.normalize("//i0.hdslb.com/bfs/archive/a.jpg"))
    }

    @Test fun insecureCoverUpgradedToHttps() {
        assertEquals("https://i1.hdslb.com/a.jpg", CoverUrls.normalize("http://i1.hdslb.com/a.jpg"))
    }

    @Test fun foreignOrInvalidHostsRejected() {
        assertEquals("", CoverUrls.normalize("https://example.com/a.jpg"))
        assertEquals("", CoverUrls.normalize("//evil-hdslb.com/a.jpg"))
        assertEquals("", CoverUrls.normalize(""))
        assertEquals("", CoverUrls.normalize("ftp://i0.hdslb.com/a.jpg"))
    }

    @Test fun emptyAndMalformedValuesStayBlank() {
        assertEquals("", CoverUrls.normalize("   "))
        assertEquals("", CoverUrls.normalize("not a url"))
    }
}
