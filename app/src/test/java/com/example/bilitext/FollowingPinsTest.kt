package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowingPinsTest {
    private fun up(mid: Long, name: String = "UP$mid", sign: String = "") =
        FollowedUp(mid = mid, name = name, sign = sign)

    @Test
    fun `置顶的新 UP 排在最前`() {
        val result = toggleFollowingPin(listOf(up(2), up(3)), up(1))
        assertEquals(listOf(1L, 2L, 3L), result.map { it.mid })
    }

    @Test
    fun `再次置顶会取消置顶`() {
        val result = toggleFollowingPin(listOf(up(1), up(2)), up(1))
        assertEquals(listOf(2L), result.map { it.mid })
        assertFalse(result.any { it.mid == 1L })
    }

    @Test
    fun `合并时置顶项优先并使用最新资料`() {
        val pins = listOf(up(2, name = "旧名字"), up(9, name = "未加载页的 UP"))
        val items = listOf(up(1), up(2, name = "新名字"), up(3))
        val merged = mergePinnedFollowings(pins, items)
        assertEquals(listOf(2L, 9L, 1L, 3L), merged.map { it.mid })
        assertEquals("新名字", merged.first().name)
    }

    @Test
    fun `搜索时只显示匹配的置顶项`() {
        val pins = listOf(up(1, name = "电影解说"), up(2, name = "游戏频道"))
        val items = listOf(up(3, name = "电影工厂"))
        val result = arrangeFollowedUps(pins, items, query = "电影")
        assertEquals(listOf(1L, 3L), result.map { it.mid })
        assertTrue(upMatchesQuery(up(9, name = "测试", sign = "签名"), "签名"))
        assertTrue(upMatchesQuery(up(12345, name = "测试"), "234"))
    }
}
