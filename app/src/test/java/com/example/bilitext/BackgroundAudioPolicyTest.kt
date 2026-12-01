package com.example.bilitext

import org.junit.Assert.*
import org.junit.Test

class BackgroundAudioPolicyTest {
    @Test fun convertsOnlyFreshActivelyPlayingVideoWithKnownPart() {
        assertTrue(BackgroundAudioPolicy.shouldConvert(true, true, true, 400, false))
        assertFalse(BackgroundAudioPolicy.shouldConvert(false, true, true, 400, false))
        assertFalse(BackgroundAudioPolicy.shouldConvert(true, false, true, 400, false))
        assertFalse(BackgroundAudioPolicy.shouldConvert(true, true, false, 400, false))
        assertFalse(BackgroundAudioPolicy.shouldConvert(true, true, true, 3000, false))
        assertFalse(BackgroundAudioPolicy.shouldConvert(true, true, true, 400, true))
    }
}
