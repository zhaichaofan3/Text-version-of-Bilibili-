package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoAspectTest {
    @Test fun landscapeDimensionsKeepRatio() {
        val aspect = videoAspectRatio(1920, 1080)
        assertEquals(16f / 9f, aspect!!, 0.001f)
        assertFalse(isPortraitAspect(aspect))
    }

    @Test fun portraitDimensionsAreNarrow() {
        val aspect = videoAspectRatio(1080, 1920)
        assertEquals(9f / 16f, aspect!!, 0.001f)
        assertTrue(isPortraitAspect(aspect))
    }

    @Test fun rotatedDimensionsSwapAxes() {
        assertEquals(9f / 16f, videoAspectRatio(1920, 1080, 90)!!, 0.001f)
        assertEquals(16f / 9f, videoAspectRatio(1920, 1080, 180)!!, 0.001f)
    }

    @Test fun invalidDimensionsHaveNoAspect() {
        assertNull(videoAspectRatio(0, 1080))
        assertNull(videoAspectRatio(1920, 0))
        assertFalse(isPortraitAspect(null))
    }

    @Test fun nearlySquareVideosStayLandscape() {
        assertFalse(isPortraitAspect(1f))
        assertFalse(isPortraitAspect(0.96f))
        assertTrue(isPortraitAspect(0.94f))
    }
}
