package com.example.bilitext

import java.io.Serializable
import java.util.UUID

internal enum class Screen { SEARCH, PROFILE, DETAIL, AUDIO_PLAYER, AUTHOR_VIDEOS, SETTINGS, LOGIN_WEB, FAVORITES, WATCH_LATER, DOWNLOADS }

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
    val url: String = "https://www.bilibili.com/video/$id"
) : Serializable

internal data class NavigationEntry(
    val screen: Screen,
    val video: VideoItem? = null,
    val key: String = UUID.randomUUID().toString()
) : Serializable

internal data class AppNavigation(
    val entries: List<NavigationEntry> = listOf(NavigationEntry(Screen.SEARCH, key = "search"))
) : Serializable {
    val current: NavigationEntry get() = entries.last()

    fun push(screen: Screen, video: VideoItem? = null): AppNavigation =
        copy(entries = entries + NavigationEntry(screen, video))

    fun back(): AppNavigation = if (entries.size > 1) copy(entries = entries.dropLast(1)) else root(Screen.SEARCH)

    fun root(screen: Screen): AppNavigation {
        require(screen == Screen.SEARCH || screen == Screen.PROFILE)
        return AppNavigation(listOf(NavigationEntry(screen, key = screen.name.lowercase())))
    }
}
