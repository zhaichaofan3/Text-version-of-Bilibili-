package com.example.bilitext

import org.junit.Assert.assertEquals
import org.junit.Test

class PgcShareTest {
    @Test fun seasonShareUsesSeasonLink() {
        assertEquals("哈利波特\nhttps://www.bilibili.com/bangumi/play/ss28302",
            pgcShareText("哈利波特", 28302L))
    }

    @Test fun episodeShareUsesEpisodeLink() {
        assertEquals("第1话 · 出发\nhttps://www.bilibili.com/bangumi/play/ep7515928",
            pgcShareText("第1话 · 出发", 348190L, 7515928L))
    }

    @Test fun playerUrlUsesEpisodeIdNotEpId() {
        val url = pgcPlayerUrl(746940L, 859428722L, 43349L, "&autoplay=1")
        assertEquals(
            "https://player.bilibili.com/player.html?episodeId=746940&cid=859428722&seasonId=43349&autoplay=1",
            url
        )
    }

    @Test fun playerUrlOmitsMissingSeason() {
        assertEquals(
            "https://player.bilibili.com/player.html?episodeId=746940&cid=859428722",
            pgcPlayerUrl(746940L, 859428722L, 0L, ""),
        )
    }

    @Test fun episodeLabelCombinesTitleAndLongTitle() {
        val episode = PgcEpisode(7515928L, 1L, "第1话", "出发", "24:00", "", "会员")
        assertEquals("第1话 · 出发", pgcEpisodeLabel(episode))
        assertEquals("全片", pgcEpisodeLabel(episode.copy(title = "全片", longTitle = "")))
    }
}
