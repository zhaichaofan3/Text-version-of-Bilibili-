package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickVideoActionTest {
    @Test fun `未知或空值回退到放到首页`() {
        assertEquals(QuickVideoAction.PIN, QuickVideoAction.fromId(null))
        assertEquals(QuickVideoAction.PIN, QuickVideoAction.fromId(""))
        assertEquals(QuickVideoAction.PIN, QuickVideoAction.fromId("unknown"))
    }

    @Test fun `每个快捷操作 id 可往返映射`() {
        QuickVideoAction.entries.forEach { action ->
            assertEquals(action, QuickVideoAction.fromId(action.id))
        }
    }
}
