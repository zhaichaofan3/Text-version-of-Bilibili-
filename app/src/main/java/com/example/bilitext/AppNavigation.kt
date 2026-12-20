package com.example.bilitext

import java.io.Serializable
import java.util.UUID

internal enum class Screen { SEARCH, PROFILE, DETAIL, AUDIO_PLAYER, AUTHOR_VIDEOS, SETTINGS, LOGIN_WEB, FAVORITES, WATCH_LATER, DOWNLOADS, FOLLOWINGS, COLLECTION_VIDEOS, RECOMMEND_SELECTION, HISTORY, PGC_HOME, PGC_DETAIL, PGC_PLAYER, SHORTCUT_MANAGER }

internal data class VideoItem(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val duration: String,
    val views: String,
    val date: String,
    val tag: String,
    val cover: String = "",
    val publishedAt: Long = 0L,
    val url: String = "https://www.bilibili.com/video/$id"
) : Serializable

internal data class NavigationEntry(
    val screen: Screen,
    val video: VideoItem? = null,
    val key: String = UUID.randomUUID().toString(),
    val authorMid: Long = 0L,
    val authorName: String = "",
    val collectionId: Long = 0L,
    val collectionKind: String = "",
    val collectionName: String = "",
    val collectionCount: Int = 0,
    val startPage: Int = 1,
    val startPositionMs: Long = 0L,
    val pgcSeasonId: Long = 0L,
    val pgcEpisodeId: Long = 0L,
    val pgcCid: Long = 0L,
    val pgcTitle: String = "",
    val pgcEpisodeTitle: String = ""
) : Serializable {
    /** 作者页的稳定标识：从视频进入用 bvid，从关注列表进入用 mid。 */
    fun authorTargetKey(): String =
        if (authorMid > 0L) "mid:$authorMid" else "bvid:${video?.id.orEmpty()}"

    fun collectionKey(): String = "$collectionKind:$collectionId"
}

internal data class AppNavigation(
    val entries: List<NavigationEntry> = listOf(NavigationEntry(Screen.SEARCH, key = "search"))
) : Serializable {
    val current: NavigationEntry get() = entries.last()

    fun push(
        screen: Screen,
        video: VideoItem? = null,
        authorMid: Long = 0L,
        authorName: String = "",
        collectionId: Long = 0L,
        collectionKind: String = "",
        collectionName: String = "",
        collectionCount: Int = 0,
        startPage: Int = 1,
        startPositionMs: Long = 0L,
        pgcSeasonId: Long = 0L,
        pgcEpisodeId: Long = 0L,
        pgcCid: Long = 0L,
        pgcTitle: String = "",
        pgcEpisodeTitle: String = ""
    ): AppNavigation = copy(entries = entries + NavigationEntry(
        screen, video, authorMid = authorMid, authorName = authorName,
        collectionId = collectionId, collectionKind = collectionKind,
        collectionName = collectionName, collectionCount = collectionCount,
        startPage = startPage, startPositionMs = startPositionMs,
        pgcSeasonId = pgcSeasonId, pgcEpisodeId = pgcEpisodeId, pgcCid = pgcCid,
        pgcTitle = pgcTitle, pgcEpisodeTitle = pgcEpisodeTitle
    ))

    fun back(): AppNavigation = if (entries.size > 1) copy(entries = entries.dropLast(1)) else root(Screen.SEARCH)

    fun root(screen: Screen): AppNavigation {
        require(screen == Screen.SEARCH || screen == Screen.PROFILE || screen == Screen.PGC_HOME)
        return AppNavigation(listOf(NavigationEntry(screen, key = screen.name.lowercase())))
    }
}
