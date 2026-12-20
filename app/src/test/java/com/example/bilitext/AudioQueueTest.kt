package com.example.bilitext

import org.junit.Assert.*
import org.junit.Test

class AudioQueueTest {
    private val video = VideoItem("BV1PTHS6MEC5", "Video", "Author", "", "", "", "", "")
    private val pages = listOf(VideoPage(1, "One", "", 1), VideoPage(2, "Two", "", 2), VideoPage(3, "Three", "", 3))

    @Test fun selectedPartPlaysBeforeFollowingParts() {
        val queue = AudioQueuePlan.fromPages(video, pages, 2)
        assertEquals(1, queue.index)
        assertEquals(listOf(2, 3), queue.tracks.drop(queue.index).map { it.page })
        assertEquals("One", queue.tracks.first().partTitle)
    }

    @Test fun cachedNonConsecutivePartsKeepTheirActualPageNumbers() {
        val queue = AudioQueuePlan.fromPages(video, listOf(pages[2], pages[0], pages[0]), 3)
        assertEquals(listOf(1, 3), queue.tracks.map { it.page })
        assertEquals(1, queue.index)
    }

    @Test(expected = IllegalArgumentException::class) fun missingSelectedPartDoesNotPlayTheWrongPart() {
        AudioQueuePlan.fromPages(video, pages.take(1), 2)
    }

    @Test fun onlyInternalAudioAddressesAreAccepted() {
        assertEquals(video.id to 2, AudioAddress.parse("bilitext://audio/${video.id}/2"))
        listOf("https://example.com/audio", "file:///data/secret", "bilitext://audio/../2", "bilitext://audio/${video.id}/0",
            "bilitext://audio/${video.id}/2?url=bad", "bilitext://user@audio/${video.id}/2", "bilitext://audio/${video.id}/2/extra",
            "bilitext://audio/${video.id}/2001", "bilitext://audio/${video.id}/2/",
            "bilitext://audio/${video.id}/02").forEach { assertNull(it, AudioAddress.parse(it)) }
    }

    @Test fun appendedQueueKeepsExistingOrderAndSkipsDuplicates() {
        val existing = listOf(
            AudioTrack("BV1PTHS6MEC5", "Video", "Author", 1, "One"),
            AudioTrack("BV1PTHS6MEC5", "Video", "Author", 2, "Two")
        )
        val additions = listOf(
            AudioTrack("BV1PTHS6MEC5", "Video", "Author", 2, "Two"),
            AudioTrack("BV1xx411c7mD", "Other", "Other UP", 1, "Part")
        )
        assertEquals(listOf("BV1PTHS6MEC5:1", "BV1PTHS6MEC5:2", "BV1xx411c7mD:1"),
            AudioQueuePlan.append(existing, additions).map { it.id })
    }

    @Test fun appendingTheSameVideoTwiceDoesNotGrowTheQueue() {
        val existing = AudioQueuePlan.fromPages(video, pages, 1).tracks
        assertEquals(existing, AudioQueuePlan.append(existing, existing))
    }
}
