package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackSettingsTest {
    @Test fun qualityListIncludes4KAndAuto() {
        assertTrue(playerQualities.any { it.qn == 120 && it.label == "4K" })
        assertEquals(0, playerQualities.first().qn)
        assertTrue(playerQualities.none { it.qn == 0 && it.label != "自动" })
    }

    @Test fun requestedPageWinsOverSavedPage() {
        assertEquals(3, resolveStartPage(1, 3))
        assertEquals(2, resolveStartPage(2, 3))
        assertEquals(1, resolveStartPage(1, 0))
        assertEquals(1, resolveStartPage(0, -5))
    }
}
