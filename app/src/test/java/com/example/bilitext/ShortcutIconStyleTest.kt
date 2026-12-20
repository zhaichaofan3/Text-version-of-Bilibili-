package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ShortcutIconStyleTest {
    @Test fun unknownOrMissingKeyFallsBackToDefault() {
        assertEquals(ShortcutIconStyle.DEFAULT, ShortcutIconStyle.fromKey(null))
        assertEquals(ShortcutIconStyle.DEFAULT, ShortcutIconStyle.fromKey(""))
        assertEquals(ShortcutIconStyle.DEFAULT, ShortcutIconStyle.fromKey("missing"))
    }

    @Test fun everyStyleHasUniqueKey() {
        assertEquals(
            ShortcutIconStyle.entries.size,
            ShortcutIconStyle.entries.map { it.key }.distinct().size
        )
    }

    @Test fun builtInStylesHaveDrawableResources() {
        ShortcutIconStyle.entries.filter { it != ShortcutIconStyle.AVATAR }.forEach { style ->
            assertNotEquals("${style.key} has no icon", 0, style.iconRes)
        }
    }

    @Test fun avatarStyleUsesBitmapInsteadOfResource() {
        assertEquals(0, ShortcutIconStyle.AVATAR.iconRes)
    }

    @Test fun savedKeysRoundTrip() {
        ShortcutIconStyle.entries.forEach { style ->
            assertEquals(style, ShortcutIconStyle.fromKey(style.key))
        }
    }
}
