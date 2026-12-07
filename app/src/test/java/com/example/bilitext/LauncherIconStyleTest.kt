package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherIconStyleTest {
    @Test fun unknownOrMissingKeyFallsBackToInk() {
        assertEquals(LauncherIconStyle.INK, LauncherIconStyle.fromKey(null))
        assertEquals(LauncherIconStyle.INK, LauncherIconStyle.fromKey(""))
        assertEquals(LauncherIconStyle.INK, LauncherIconStyle.fromKey("unknown"))
    }

    @Test fun everyStyleResolvesFromItsKey() {
        LauncherIconStyle.entries.forEach { style ->
            assertEquals(style, LauncherIconStyle.fromKey(style.key))
        }
    }

    @Test fun keysAndAliasNamesAreUnique() {
        assertEquals(
            LauncherIconStyle.entries.size,
            LauncherIconStyle.entries.map { it.key }.toSet().size
        )
        assertEquals(
            LauncherIconStyle.entries.size,
            LauncherIconStyle.entries.map { it.aliasClassName }.toSet().size
        )
    }

    @Test fun aliasNamesUseApplicationPackage() {
        LauncherIconStyle.entries.forEach { style ->
            assertTrue(style.aliasClassName, style.aliasClassName.startsWith("com.example.bilitext."))
        }
    }
}
