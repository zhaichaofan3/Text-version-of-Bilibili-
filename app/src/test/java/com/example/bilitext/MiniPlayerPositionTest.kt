package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class MiniPlayerPositionTest {
    @Test fun positionInsideViewportIsUnchanged() {
        val (x, y) = clampMiniPosition(200f, 300f, 308f, 64f, 1080f, 2000f, 16f)
        assertEquals(200f, x, 0.01f)
        assertEquals(300f, y, 0.01f)
    }

    @Test fun negativePositionStopsAtMargin() {
        val (x, y) = clampMiniPosition(-500f, -20f, 308f, 64f, 1080f, 2000f, 16f)
        assertEquals(16f, x, 0.01f)
        assertEquals(16f, y, 0.01f)
    }

    @Test fun draggedPastEdgeStaysVisible() {
        val (x, y) = clampMiniPosition(5000f, 5000f, 308f, 64f, 1080f, 2000f, 16f)
        assertEquals(1080f - 308f - 16f, x, 0.01f)
        assertEquals(2000f - 64f - 16f, y, 0.01f)
    }

    @Test fun bottomReserveKeepsPlayerAboveNavigation() {
        val (_, y) = clampMiniPosition(0f, 5000f, 54f, 54f, 1080f, 2000f, 8f, 120f)
        assertEquals(2000f - 54f - 8f - 120f, y, 0.01f)
    }

    @Test fun viewportSmallerThanPlayerKeepsMargin() {
        val (x, y) = clampMiniPosition(500f, 500f, 308f, 64f, 200f, 50f, 16f)
        assertEquals(16f, x, 0.01f)
        assertEquals(16f, y, 0.01f)
    }

    @Test fun minimizedSizeUsesItsOwnBounds() {
        val (x, y) = clampMiniPosition(5000f, 5000f, 54f, 54f, 1080f, 2000f, 8f)
        assertEquals(1080f - 54f - 8f, x, 0.01f)
        assertEquals(2000f - 54f - 8f, y, 0.01f)
    }
}
