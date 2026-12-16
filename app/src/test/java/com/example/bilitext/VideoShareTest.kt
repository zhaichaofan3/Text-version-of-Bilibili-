package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoShareTest {
    private val video = VideoItem("BV1xx411c7mD", "测试视频", "UP 主", "", "1:00", "", "", "视频")

    @Test fun shareTextContainsTitleAndLink() {
        assertEquals("测试视频\nhttps://www.bilibili.com/video/BV1xx411c7mD", videoShareText(video))
    }

    @Test fun shareTextFallsBackToBvidLink() {
        val entry = video.copy(url = "")
        assertEquals("https://www.bilibili.com/video/BV1xx411c7mD", videoShareText(entry).substringAfter('\n'))
    }
}
