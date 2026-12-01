package com.example.bilitext

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackPolicyTest {
    @Test fun signedHttpsCdnUrlsAreAllowed() {
        assertTrue(PlaybackPolicy.allows("https://upos-sz-mirror.bilivideo.com/upgcxcode/audio.m4s?deadline=123&sign=abc"))
        assertTrue(PlaybackPolicy.allows("https://cn-server.bilivideo.cn:443/audio.m4s"))
        assertTrue(PlaybackPolicy.allows("https://media.biliapi.net/audio.m4s"))
    }

    @Test fun deceptiveHostsAreRejected() {
        assertFalse(PlaybackPolicy.allows("https://bilivideo.com.attacker.example/audio"))
        assertFalse(PlaybackPolicy.allows("https://fakebilivideo.com/audio"))
        assertFalse(PlaybackPolicy.allows("https://localhost/audio"))
        assertFalse(PlaybackPolicy.allows("https://127.0.0.1/audio"))
    }

    @Test fun nonHttpsAndUserInfoAreRejected() {
        assertFalse(PlaybackPolicy.allows("http://upos.bilivideo.com/audio"))
        assertFalse(PlaybackPolicy.allows("file:///audio.mp4"))
        assertFalse(PlaybackPolicy.allows("https://user@upos.bilivideo.com/audio"))
        assertFalse(PlaybackPolicy.allows("https://upos.bilivideo.com:444/audio"))
    }

    @Test fun malformedAndEmptyUrlsAreRejected() {
        assertFalse(PlaybackPolicy.allows(""))
        assertFalse(PlaybackPolicy.allows("https://"))
        assertFalse(PlaybackPolicy.allows("https://upos.bilivideo.com/has a space"))
    }
}
