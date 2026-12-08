package com.example.bilitext

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

/** Range validation is separate so a server cannot silently append a full response to a partial file. */
internal object DownloadRange {
    fun total(header: String?, offset: Long): Long {
        val match = Regex("bytes (\\d+)-(\\d+)/(\\d+)").matchEntire(header.orEmpty()) ?: throw IOException("下载范围无效")
        val (start, end, total) = match.destructured
        if (start.toLong() != offset || end.toLong() < offset || total.toLong() <= end.toLong()) throw IOException("下载范围不匹配")
        return total.toLong()
    }
}

class MediaDownloadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    private val store = DownloadStore.get(context)
    private var lastProgressAt = 0L

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val key = inputData.getString("downloadId") ?: return@withContext Result.failure()
        val entry = store.find(key)?.takeIf { it.workId == id.toString() } ?: return@withContext Result.success()
        val folder = DownloadPaths.child(store.root, entry.workId)
        try {
            setForeground(notification(entry, 0))
            downloadSlots.withPermit {
                checkCurrent(entry)
                folder.mkdirs()
                store.update(key, entry.workId) { it.copy(status = DownloadStatus.DOWNLOADING, message = trIn(applicationContext, "正在获取下载地址")) }
                val cookie = applicationContext.getSharedPreferences("bili_text", Context.MODE_PRIVATE).getString("cookie", "").orEmpty()
                val source = BiliApi.playback(entry.bvid, cookie, entry.page)
                val audio = File(folder, "audio.part")
                val video = File(folder, "video.part")
                if (entry.kind == DownloadKind.VIDEO) {
                    transferAny(listOf(source.videoUrl) + source.videoBackups, video, entry, 0, 70)
                    if (source.audioUrl != source.videoUrl) transferAny(listOf(source.audioUrl) + source.audioBackups, audio, entry, 70, 24)
                } else transferAny(listOf(source.audioUrl) + source.audioBackups, audio, entry, 0, 94)
                checkCurrent(entry)
                store.update(key, entry.workId) { it.copy(progress = 95, message = trIn(applicationContext, "正在保存文件")) }
                val output = File(folder, "output.${entry.kind.extension}")
                mux(if (entry.kind == DownloadKind.VIDEO) listOf(video, audio).filter { it.isFile } else listOf(audio), output, entry)
                checkCurrent(entry)
                if (!store.complete(entry, output)) throw CancellationException()
                folder.deleteRecursively()
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                val explicitlyCancelled = store.find(key)?.status == DownloadStatus.CANCELLED || runCatching {
                    WorkManager.getInstance(applicationContext).getWorkInfoById(id).get(5, java.util.concurrent.TimeUnit.SECONDS)?.state == androidx.work.WorkInfo.State.CANCELLED
                }.getOrDefault(false)
                store.update(key, entry.workId) {
                    if (it.status == DownloadStatus.READY) it else it.copy(
                        status = if (explicitlyCancelled) DownloadStatus.CANCELLED else DownloadStatus.QUEUED,
                        message = if (explicitlyCancelled) trIn(applicationContext, "已取消，可重新下载") else trIn(applicationContext, "等待网络恢复后继续下载"))
                }
                if (explicitlyCancelled || store.find(key)?.workId != entry.workId) folder.deleteRecursively()
            }
            throw cancelled
        } catch (error: Exception) {
            val detail = error.message.orEmpty().replace(Regex("https?://\\S+"), "[media]").take(160)
            android.util.Log.w("BiliTextDownload", "${error.javaClass.simpleName}: $detail")
            if (store.find(key)?.let { it.workId != entry.workId || it.status == DownloadStatus.CANCELLED } != false) {
                folder.deleteRecursively()
                return@withContext Result.failure()
            }
            val retry = error is IOException && error !is BiliApiException && runAttemptCount < 2
            store.update(key, entry.workId) { it.copy(status = if (retry) DownloadStatus.QUEUED else DownloadStatus.FAILED,
                message = if (retry) trIn(applicationContext, "连接中断，等待自动重试") else trIn(applicationContext, "下载失败，请检查网络、账号权限或存储空间后重试")) }
            if (!retry) folder.deleteRecursively()
            if (retry) Result.retry() else Result.failure()
        }
    }

    private suspend fun checkCurrent(entry: DownloadEntry) {
        currentCoroutineContext().ensureActive()
        if (store.find(entry.id)?.let { it.workId != entry.workId || it.status == DownloadStatus.CANCELLED } != false) throw CancellationException()
    }

    private suspend fun transferAny(addresses: List<String>, file: File, entry: DownloadEntry, startPercent: Int, span: Int) {
        var lastError: Exception? = null
        for (address in addresses.distinct()) {
            try { transfer(address, file, entry, startPercent, span); return }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: IOException) { lastError = error }
            catch (error: IllegalArgumentException) { lastError = error }
        }
        throw lastError ?: IOException("暂无可用的下载地址")
    }

    private suspend fun transfer(address: String, file: File, entry: DownloadEntry, startPercent: Int, span: Int) {
        var url = address
        repeat(6) { redirect ->
            checkCurrent(entry)
            require(PlaybackPolicy.allows(url)) { "不支持的媒体主机：${URL(url).host}:${URL(url).port}" }
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000; connection.readTimeout = 20_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Referer", "https://www.bilibili.com/")
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 BiliText/0.1")
                connection.setRequestProperty("Accept-Encoding", "identity")
                val offset = file.takeIf { it.isFile }?.length() ?: 0L
                if (offset > 0) connection.setRequestProperty("Range", "bytes=$offset-")
                val code = connection.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location") ?: throw IOException("缺少媒体地址")
                    url = URL(URL(url), location).toString()
                    if (redirect == 5) throw IOException("媒体重定向过多")
                    return@repeat
                }
                if (code !in listOf(200, 206)) throw IOException("下载连接失败（$code）")
                val append = code == 206
                val total = if (append) DownloadRange.total(connection.getHeaderField("Content-Range"), offset) else connection.contentLengthLong
                var downloaded = if (append) offset else 0L
                connection.inputStream.use { input -> FileOutputStream(file, append).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        checkCurrent(entry)
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count); downloaded += count
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (now - lastProgressAt > 700) {
                            lastProgressAt = now
                            val percent = startPercent + if (total > 0) (downloaded * span / total).toInt().coerceIn(0, span) else 0
                            store.update(entry.id, entry.workId) { it.copy(progress = percent, bytes = downloaded, message = trIn(applicationContext, "正在下载%s · %s", trIn(applicationContext, entry.kind.label), "$percent%")) }
                            setForeground(notification(entry, percent))
                        }
                    }
                    output.fd.sync()
                } }
                if (downloaded <= 0 || total > 0 && downloaded != total) throw IOException("下载未完成")
                return
            } finally { connection.disconnect() }
        }
        throw IOException("下载地址不可用")
    }

    private suspend fun mux(inputs: List<File>, output: File, entry: DownloadEntry) {
        val extractors = mutableListOf<MediaExtractor>()
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started = false
        try {
            val tracks = mutableListOf<Triple<MediaExtractor, Int, Int>>()
            val seen = mutableSetOf<String>()
            inputs.forEach { file ->
                val extractor = MediaExtractor().also { extractors.add(it); it.setDataSource(file.absolutePath) }
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    val type = format.getString(MediaFormat.KEY_MIME).orEmpty().substringBefore('/')
                    if (type !in setOf("audio", "video") || type == "video" && entry.kind == DownloadKind.AUDIO || type in seen) continue
                    if (type == "video" && format.containsKey(MediaFormat.KEY_ROTATION)) {
                        val rotation = format.getInteger(MediaFormat.KEY_ROTATION)
                        if (rotation in listOf(0, 90, 180, 270)) muxer.setOrientationHint(rotation)
                    }
                    seen.add(type)
                    tracks.add(Triple(extractor, index, muxer.addTrack(format)))
                }
            }
            check("audio" in seen && (entry.kind == DownloadKind.AUDIO || "video" in seen)) { "媒体缺少可保存的音视频轨道" }
            muxer.start(); started = true
            val buffer = ByteBuffer.allocateDirect(8 * 1024 * 1024)
            val info = MediaCodec.BufferInfo()
            tracks.forEach { (extractor, sourceIndex, targetIndex) ->
                extractor.selectTrack(sourceIndex)
                extractor.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                while (true) {
                    checkCurrent(entry)
                    buffer.clear()
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    info.set(0, size, extractor.sampleTime.coerceAtLeast(0),
                        if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                    muxer.writeSampleData(targetIndex, buffer, info)
                    extractor.advance()
                }
                extractor.unselectTrack(sourceIndex)
            }
            muxer.stop(); started = false
        } finally {
            if (started) runCatching { muxer.stop() }
            muxer.release(); extractors.forEach { it.release() }
        }
    }

    private fun notification(entry: DownloadEntry, progress: Int): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("downloads", trIn(applicationContext, "下载缓存"), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(applicationContext, 0, Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(applicationContext, "downloads")
            .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(trIn(applicationContext, "正在下载%s", trIn(applicationContext, entry.kind.label)))
            .setContentText("${entry.title} · P${entry.page}").setContentIntent(open)
            .setProgress(100, progress, progress == 0).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, trIn(applicationContext, "取消"), WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)).build()
        val notificationId = 2000 + (id.hashCode() and 0x3fffffff)
        return if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(notificationId, notification)
    }

    companion object { private val downloadSlots = Semaphore(2) }
}
