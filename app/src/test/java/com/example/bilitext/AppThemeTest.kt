package com.example.bilitext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeTest {
    private fun contrast(first: Color, second: Color): Float {
        val a = first.luminance()
        val b = second.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    @Test fun textRemainsReadableOnEveryThemeSurface() {
        AppTheme.entries.forEach { theme ->
            val colors = theme.colors
            listOf(colors.canvas, colors.panel, colors.raised, colors.soft).forEach { background ->
                listOf(colors.ink, colors.muted, colors.dim, colors.signal).forEach { foreground ->
                    assertTrue("${theme.id}: text contrast ${contrast(foreground, background)}",
                        contrast(foreground, background) >= 4.5f)
                }
            }
        }
    }

    @Test fun primaryButtonLabelsRemainReadable() {
        AppTheme.entries.forEach { theme ->
            assertTrue("${theme.id}: button label contrast",
                contrast(theme.colors.signal, theme.colors.onSignal) >= 4.5f)
        }
    }
}
