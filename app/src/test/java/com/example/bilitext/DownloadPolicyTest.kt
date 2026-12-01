package com.example.bilitext

import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class DownloadPolicyTest {
    @Test fun resumedResponseMustStartAtExactSavedOffset() {
        assertEquals(1000L, DownloadRange.total("bytes 200-999/1000", 200))
        listOf("bytes 0-999/1000", "bytes 200-1000/1000", "bytes 300-999/1000", "bytes */1000", "").forEach { header ->
            try { DownloadRange.total(header, 200); fail("Accepted corrupt range $header") } catch (_: IOException) { }
        }
    }

    @Test fun cachePathsCannotEscapeTheirOwnDirectory() {
        val root = File(System.getProperty("java.io.tmpdir"), "bilitext-download-paths")
        assertEquals(root.canonicalFile, DownloadPaths.child(root, "audio.m4a").parentFile)
        listOf("../secret", "..", ".", "", File(root.parentFile, "secret").absolutePath).forEach { name ->
            try { DownloadPaths.child(root, name); fail("Accepted unsafe path $name") } catch (_: IllegalArgumentException) { }
        }
    }

    @Test fun exportNameSanitizesTitleAndUsesCorrectMediaExtension() {
        val entry = DownloadEntry("id", "BV1PTHS6MEC5", "a/b:c\n", "author", 2, "track?", DownloadKind.AUDIO, "work")
        val name = DownloadPaths.exportName(entry)
        assertTrue(name.endsWith(".m4a"))
        assertFalse(name.contains('/') || name.contains(':') || name.contains('\n') || name.contains('?'))
        assertTrue(DownloadPaths.exportName(entry.copy(kind = DownloadKind.VIDEO)).endsWith(".mp4"))
    }

    @Test fun cacheIdentitySeparatesPartsAndAudioFromVideo() {
        val first = DownloadPaths.key("BV1PTHS6MEC5", 1, DownloadKind.AUDIO)
        assertNotEquals(first, DownloadPaths.key("BV1PTHS6MEC5", 2, DownloadKind.AUDIO))
        assertNotEquals(first, DownloadPaths.key("BV1PTHS6MEC5", 1, DownloadKind.VIDEO))
    }

    @Test fun downloadSelectsTrustedBackupWhenPrimaryUsesUnsupportedPort() {
        assertEquals("https://upos.bilivideo.com/video.m4s", PlaybackPolicy.mediaUrl(
            "https://p2p.bilivideo.cn:4483/video.m4s", listOf("https://example.com/bad", "http://upos.bilivideo.com/video.m4s")))
        assertEquals("", PlaybackPolicy.mediaUrl("https://example.com/video", emptyList()))
    }

    @Test fun allTrustedBackupsRemainAvailableForRedirectOrNetworkFailure() {
        assertEquals(listOf("https://upos.bilivideo.com/a", "https://backup.bilivideo.com/a"),
            PlaybackPolicy.mediaUrls("https://upos.bilivideo.com/a", listOf("https://example.com/a",
                "http://backup.bilivideo.com/a", "https://upos.bilivideo.com/a")))
    }
}
