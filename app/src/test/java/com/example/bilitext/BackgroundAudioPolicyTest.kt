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

    @Test fun usesRecentCachedPlaybackWhenWebViewWasPausedBySystem() {
        assertTrue(BackgroundAudioPolicy.shouldUseCachedPlayback(false, 900, false))
        assertFalse(BackgroundAudioPolicy.shouldUseCachedPlayback(true, 900, false))
        assertFalse(BackgroundAudioPolicy.shouldUseCachedPlayback(false, 3000, false))
        assertFalse(BackgroundAudioPolicy.shouldUseCachedPlayback(false, -1, false))
        assertFalse(BackgroundAudioPolicy.shouldUseCachedPlayback(false, 900, true))
    }

    @Test fun convertsOnlyImmediatelyPausedVideo() {
        assertTrue(BackgroundAudioPolicy.shouldConvertSystemPause(true, true, 300, false))
        assertFalse(BackgroundAudioPolicy.shouldConvertSystemPause(false, true, 300, false))
        assertFalse(BackgroundAudioPolicy.shouldConvertSystemPause(true, false, 300, false))
        assertFalse(BackgroundAudioPolicy.shouldConvertSystemPause(true, true, 1800, false))
        assertFalse(BackgroundAudioPolicy.shouldConvertSystemPause(true, true, -1, false))
        assertFalse(BackgroundAudioPolicy.shouldConvertSystemPause(true, true, 300, true))
    }

    @Test fun lightHandoffHidesMiniPlayer() {
        assertTrue(LightAudioPolicy.shouldShowMiniPlayer(true, false, false))
        assertFalse(LightAudioPolicy.shouldShowMiniPlayer(false, false, false))
        assertFalse(LightAudioPolicy.shouldShowMiniPlayer(true, true, false))
        assertFalse(LightAudioPolicy.shouldShowMiniPlayer(true, false, true))
    }

    @Test fun restoresVideoOnlyForLightHandoffOnDetailWhenResumed() {
        assertTrue(LightAudioPolicy.shouldRestoreVideo(true, true, true))
        assertFalse(LightAudioPolicy.shouldRestoreVideo(false, true, true))
        assertFalse(LightAudioPolicy.shouldRestoreVideo(true, false, true))
        assertFalse(LightAudioPolicy.shouldRestoreVideo(true, true, false))
    }
}
