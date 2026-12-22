package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePinsTest {
    private fun video(id: String): VideoItem = VideoItem(
        id = id,
        title = "标题 $id",
        author = "作者",
        description = "",
        duration = "1:00",
        views = "1",
        date = "刚刚",
        tag = "视频"
    )

    @Test
    fun `放到首页时插到最前面`() {
        val result = toggleHomePin(listOf(video("BV2"), video("BV3")), video("BV1"))
        assertEquals(listOf("BV1", "BV2", "BV3"), result.map { it.id })
    }

    @Test
    fun `已在首页时再次切换会移除`() {
        val source = listOf(video("BV1"), video("BV2"))
        val result = toggleHomePin(source, video("BV1"))
        assertEquals(listOf("BV2"), result.map { it.id })
        assertFalse(result.any { it.id == "BV1" })
    }

    @Test
    fun `超过上限时保留最近的视频`() {
        val source = (1..20).map { video("BV$it") }
        val result = toggleHomePin(source, video("NEW"), limit = 20)
        assertEquals(20, result.size)
        assertEquals("NEW", result.first().id)
        assertFalse(result.any { it.id == "BV20" })
    }

    @Test
    fun `未达到上限时不会丢弃已有视频`() {
        val result = toggleHomePin(listOf(video("BV1")), video("BV2"), limit = 20)
        assertEquals(2, result.size)
        assertTrue(result.any { it.id == "BV1" })
    }
}
