package com.example.bilitext

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class AppNavigationTest {
    private val first = VideoItem("BV-first", "First", "Author", "Description", "1:00", "10", "Today", "Video")
    private val second = first.copy(id = "BV-second", title = "Second")

    @Test fun authorReturnKeepsOriginalDetailAndSearch() {
        val detail = AppNavigation().push(Screen.DETAIL, first)
        val author = detail.push(Screen.AUTHOR_VIDEOS, first)
        assertEquals(detail, author.back())
        assertEquals(Screen.SEARCH, author.back().back().current.screen)
    }

    @Test fun nestedVideoReturnPreservesBothVideoIdentities() {
        val stack = AppNavigation().push(Screen.DETAIL, first).push(Screen.AUTHOR_VIDEOS, first).push(Screen.DETAIL, second)
        assertEquals(second, stack.current.video)
        assertEquals(Screen.AUTHOR_VIDEOS, stack.back().current.screen)
        assertEquals(first, stack.back().back().current.video)
        assertEquals(Screen.SEARCH, stack.back().back().back().current.screen)
    }

    @Test fun libraryAndAudioReturnToTheirOwnOrigins() {
        val stack = AppNavigation().root(Screen.PROFILE).push(Screen.FAVORITES).push(Screen.DETAIL, first).push(Screen.AUDIO_PLAYER, first)
        assertEquals(Screen.DETAIL, stack.back().current.screen)
        assertEquals(Screen.FAVORITES, stack.back().back().current.screen)
        assertEquals(Screen.PROFILE, stack.back().back().back().current.screen)
    }

    @Test fun serializedStateRetainsVideoAndBackStack() {
        val stack = AppNavigation().push(Screen.DETAIL, second).push(Screen.AUTHOR_VIDEOS, second)
        val bytes = ByteArrayOutputStream().apply { ObjectOutputStream(this).use { it.writeObject(stack) } }.toByteArray()
        val restored = ObjectInputStream(ByteArrayInputStream(bytes)).use { it.readObject() as AppNavigation }
        assertEquals(stack, restored)
        assertEquals(second, restored.back().current.video)
    }

    @Test fun rootNavigationClearsDetailStack() {
        val state = AppNavigation().push(Screen.DETAIL, first).root(Screen.PROFILE)
        assertEquals(1, state.entries.size)
        assertEquals(Screen.SEARCH, state.back().current.screen)
    }

    @Test fun followedUpAuthorEntryKeepsMidNameAndBackStack() {
        val stack = AppNavigation().root(Screen.PROFILE)
            .push(Screen.FOLLOWINGS)
            .push(Screen.AUTHOR_VIDEOS, authorMid = 42L, authorName = "UP 主")
        assertEquals(42L, stack.current.authorMid)
        assertEquals("UP 主", stack.current.authorName)
        assertEquals("mid:42", stack.current.authorTargetKey())
        assertEquals(Screen.FOLLOWINGS, stack.back().current.screen)
    }

    @Test fun videoAuthorTargetKeyUsesBvid() {
        val entry = AppNavigation().push(Screen.AUTHOR_VIDEOS, first).current
        assertEquals("bvid:BV-first", entry.authorTargetKey())
        assertEquals(0L, entry.authorMid)
    }

    @Test fun collectionEntryKeepsIdKindAndBackStack() {
        val stack = AppNavigation().root(Screen.PROFILE)
            .push(Screen.FOLLOWINGS)
            .push(Screen.AUTHOR_VIDEOS, authorMid = 42L, authorName = "UP 主")
            .push(Screen.COLLECTION_VIDEOS, authorMid = 42L, authorName = "UP 主",
                collectionId = 7L, collectionKind = "season", collectionName = "合集", collectionCount = 9)
        assertEquals("season:7", stack.current.collectionKey())
        assertEquals(9, stack.current.collectionCount)
        assertEquals(Screen.AUTHOR_VIDEOS, stack.back().current.screen)
        assertEquals(Screen.FOLLOWINGS, stack.back().back().current.screen)
    }

    @Test fun historyEntryKeepsResumePageAndPosition() {
        val stack = AppNavigation().root(Screen.PROFILE)
            .push(Screen.HISTORY)
            .push(Screen.DETAIL, first, startPage = 2, startPositionMs = 90_000L)
        assertEquals(Screen.DETAIL, stack.current.screen)
        assertEquals(2, stack.current.startPage)
        assertEquals(90_000L, stack.current.startPositionMs)
        assertEquals(Screen.HISTORY, stack.back().current.screen)
        assertEquals(Screen.PROFILE, stack.back().back().current.screen)
    }

    @Test fun defaultDetailEntryStartsFromBeginning() {
        val entry = AppNavigation().push(Screen.DETAIL, first).current
        assertEquals(1, entry.startPage)
        assertEquals(0L, entry.startPositionMs)
    }
}
