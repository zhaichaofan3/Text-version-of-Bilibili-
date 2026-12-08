package com.example.bilitext

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

internal enum class DownloadKind(val label: String, val extension: String, val mime: String) {
    VIDEO("视频", "mp4", "video/mp4"), AUDIO("音频", "m4a", "audio/mp4")
}
internal enum class DownloadStatus { QUEUED, DOWNLOADING, READY, FAILED, CANCELLED }

internal data class DownloadEntry(
    val id: String, val bvid: String, val title: String, val author: String, val page: Int,
    val partTitle: String, val kind: DownloadKind, val workId: String,
    val status: DownloadStatus = DownloadStatus.QUEUED, val progress: Int = 0,
    val bytes: Long = 0, val fileName: String = "", val message: String = "等待下载"
) {
    val label: String get() = "P$page · $partTitle"
    fun video() = VideoItem(bvid, title, author, "", "", "", "", "本地缓存")
}

internal object DownloadPaths {
    fun key(bvid: String, page: Int, kind: DownloadKind): String {
        require(AudioAddress.parse("bilitext://audio/$bvid/$page") != null)
        return "${bvid}_p${page}_${kind.name.lowercase()}"
    }

    fun child(root: File, name: String): File {
        require(name.isNotBlank() && name == File(name).name && name !in setOf(".", ".."))
        val file = File(root, name).canonicalFile
        require(file.parentFile == root.canonicalFile)
        return file
    }

    fun exportName(entry: DownloadEntry): String {
        val base = "${entry.title} - P${entry.page} ${entry.partTitle}".replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(80).trim().ifBlank { entry.bvid }
        return "$base.${entry.kind.extension}"
    }
}

internal class DownloadStore private constructor(private val context: android.app.Application) {
    private val prefs = context.getSharedPreferences("downloads", Context.MODE_PRIVATE)
    private val mutableEntries = MutableStateFlow(read())
    val entries: StateFlow<List<DownloadEntry>> = mutableEntries
    val root: File = File(context.filesDir, "downloads").apply { mkdirs() }

    private fun read(): List<DownloadEntry> = runCatching {
        val array = JSONArray(prefs.getString("entries", "[]"))
        (0 until array.length()).map { index -> array.getJSONObject(index).let {
            DownloadEntry(it.getString("id"), it.getString("bvid"), it.getString("title"), it.getString("author"),
                it.getInt("page"), it.getString("part"), DownloadKind.valueOf(it.getString("kind")), it.getString("work"),
                DownloadStatus.valueOf(it.getString("status")), it.optInt("progress"), it.optLong("bytes"), it.optString("file"), it.optString("message"))
        } }
    }.getOrDefault(emptyList())

    private fun write(entries: List<DownloadEntry>) {
        val array = JSONArray().apply { entries.forEach { e -> put(JSONObject().apply {
            put("id", e.id); put("bvid", e.bvid); put("title", e.title); put("author", e.author)
            put("page", e.page); put("part", e.partTitle); put("kind", e.kind.name); put("work", e.workId)
            put("status", e.status.name); put("progress", e.progress); put("bytes", e.bytes)
            put("file", e.fileName); put("message", e.message)
        }) } }
        prefs.edit().putString("entries", array.toString()).apply()
        mutableEntries.value = entries
    }

    @Synchronized fun find(id: String): DownloadEntry? = entries.value.firstOrNull { it.id == id }
    @Synchronized fun update(id: String, workId: String, transform: (DownloadEntry) -> DownloadEntry): Boolean {
        if (find(id)?.workId != workId) return false
        write(entries.value.map { if (it.id == id) transform(it) else it })
        return true
    }

    fun file(entry: DownloadEntry): File? = runCatching {
        if (entry.status != DownloadStatus.READY || entry.fileName.isBlank()) return null
        DownloadPaths.child(root, entry.fileName).takeIf { it.isFile && it.length() > 0 }
    }.getOrNull()

    fun audioFile(bvid: String, page: Int): File? = entries.value
        .filter { it.bvid == bvid && it.page == page }.sortedBy { if (it.kind == DownloadKind.AUDIO) 0 else 1 }
        .firstNotNullOfOrNull { file(it) }

    fun cachedPages(bvid: String): List<VideoPage> = entries.value.filter { it.bvid == bvid && file(it) != null }
        .distinctBy { it.page }.sortedBy { it.page }.map { VideoPage(it.page, it.partTitle, "", 0L) }

    @Synchronized fun enqueue(video: VideoItem, page: Int, partTitle: String, kind: DownloadKind): String {
        val id = DownloadPaths.key(video.id, page, kind)
        val existing = find(id)
        if (existing != null && (existing.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING) || file(existing) != null)) return id
        val request = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .addTag("media-download")
            .setInputData(workDataOf("downloadId" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS).build()
        val entry = DownloadEntry(id, video.id, video.title, video.author, page, partTitle, kind, request.id.toString(), message = trIn(context, "等待下载"))
        write(listOf(entry) + entries.value.filterNot { it.id == id })
        WorkManager.getInstance(context).enqueueUniqueWork("download:$id", ExistingWorkPolicy.REPLACE, request)
        return id
    }

    @Synchronized fun cancel(entry: DownloadEntry) {
        if (find(entry.id)?.let { it.workId == entry.workId && it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING) } != true) return
        update(entry.id, entry.workId) { it.copy(status = DownloadStatus.CANCELLED, message = trIn(context, "已取消，可重新下载")) }
        WorkManager.getInstance(context).cancelWorkById(UUID.fromString(entry.workId))
    }

    @Synchronized fun delete(entry: DownloadEntry) {
        val current = find(entry.id) ?: return
        write(entries.value.filterNot { it.id == entry.id })
        WorkManager.getInstance(context).cancelWorkById(UUID.fromString(current.workId))
        file(current)?.delete()
        DownloadPaths.child(root, current.workId).deleteRecursively()
    }

    @Synchronized fun reconcile(info: androidx.work.WorkInfo) {
        val entry = entries.value.firstOrNull { it.workId == info.id.toString() } ?: return
        if (entry.status !in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)) return
        when (info.state) {
            androidx.work.WorkInfo.State.CANCELLED -> update(entry.id, entry.workId) { it.copy(status = DownloadStatus.CANCELLED, message = trIn(context, "已取消，可重新下载")) }
            androidx.work.WorkInfo.State.FAILED, androidx.work.WorkInfo.State.SUCCEEDED -> update(entry.id, entry.workId) { it.copy(status = DownloadStatus.FAILED, message = trIn(context, "下载未完成，请重试")) }
            else -> Unit
        }
    }

    @Synchronized fun complete(entry: DownloadEntry, staging: File): Boolean {
        val current = find(entry.id)
        if (current?.workId != entry.workId || current.status == DownloadStatus.CANCELLED) return false
        val destination = DownloadPaths.child(root, "${entry.id}_${entry.workId}.${entry.kind.extension}")
        check(staging.renameTo(destination)) { "缓存保存失败" }
        update(entry.id, entry.workId) { it.copy(status = DownloadStatus.READY, progress = 100, bytes = destination.length(), fileName = destination.name, message = trIn(context, "已完成")) }
        return true
    }

    companion object {
        @Volatile private var instance: DownloadStore? = null
        fun get(context: Context): DownloadStore = instance ?: synchronized(this) {
            instance ?: DownloadStore(context.applicationContext as android.app.Application).also { instance = it }
        }
    }
}
