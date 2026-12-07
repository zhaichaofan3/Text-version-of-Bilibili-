package com.example.bilitext

internal enum class CollectionKind(val id: String, val label: String) {
    SEASON("season", "合集"),
    SERIES("series", "系列");

    companion object {
        fun fromId(id: String?): CollectionKind? = entries.firstOrNull { it.id == id }
    }
}

internal data class AuthorCollection(
    val id: Long,
    val kind: CollectionKind,
    val name: String,
    val count: Int,
    val cover: String = "",
    val description: String = ""
)

internal data class CollectionVideos(val items: List<VideoItem>, val hasMore: Boolean)
