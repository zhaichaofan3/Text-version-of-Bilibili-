package com.example.bilitext

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

private const val COVER_USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36"
private const val COVER_MAX_BYTES = 4 * 1024 * 1024
private const val COVER_DISK_LIMIT = 64L * 1024 * 1024
private const val COVER_DISK_TARGET = 48L * 1024 * 1024

/** 只接受 B 站图片域名的 HTTPS 地址，避免列表加载任意外部地址。 */
internal object CoverUrls {
    private val allowedHosts = listOf("hdslb.com", "biliimg.com")

    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val absolute = when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
            trimmed.startsWith("https://") -> trimmed
            else -> return ""
        }
        val uri = runCatching { URI(absolute) }.getOrNull() ?: return ""
        if (uri.rawUserInfo != null) return ""
        val host = uri.host?.lowercase() ?: return ""
        val allowed = allowedHosts.any { host == it || host.endsWith(".$it") }
        return if (allowed) absolute else ""
    }
}

private object CoverLoader {
    private val memory = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 8).toInt().coerceAtLeast(4 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private var lastPrune = 0L

    fun peek(url: String): Bitmap? = if (url.isBlank()) null else memory.get(url)

    suspend fun load(context: Context, url: String, targetWidth: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            if (url.isBlank()) return@withContext null
            memory.get(url)?.let { return@withContext it }
            val file = diskFile(context, url)
            val bytes = file.takeIf { it.isFile && it.length() > 0L }?.readBytes()
                ?: download(url)?.also { data -> writeDisk(file, data) }
                ?: return@withContext null
            val bitmap = decode(bytes, targetWidth) ?: return@withContext null
            memory.put(url, bitmap)
            bitmap
        }

    private fun diskFile(context: Context, url: String): File {
        val digest = MessageDigest.getInstance("MD5").digest(url.toByteArray(Charsets.UTF_8))
        val name = digest.joinToString("") { ((it.toInt() and 0xff) + 0x100).toString(16).substring(1) } + ".img"
        return File(File(context.cacheDir, "covers"), name)
    }

    private fun writeDisk(file: File, data: ByteArray) {
        runCatching {
            file.parentFile?.mkdirs()
            val temp = File(file.parentFile, file.name + ".tmp")
            temp.writeBytes(data)
            if (!temp.renameTo(file)) {
                file.writeBytes(data)
                temp.delete()
            }
            pruneDisk(file.parentFile)
        }
    }

    private fun download(url: String): ByteArray? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 12_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", COVER_USER_AGENT)
            connection.setRequestProperty("Referer", "https://www.bilibili.com/")
            connection.setRequestProperty("Accept", "image/*")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { stream ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > COVER_MAX_BYTES) return null
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun decode(bytes: ByteArray, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val target = targetWidth.coerceAtLeast(1)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= target) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) }.getOrNull()
    }

    private fun pruneDisk(directory: File?) {
        directory ?: return
        val now = System.currentTimeMillis()
        if (now - lastPrune < 10 * 60_000L) return
        lastPrune = now
        runCatching {
            val files = directory.listFiles()?.filter { it.isFile }?.ifEmpty { return } ?: return
            var total = files.sumOf { it.length() }
            if (total <= COVER_DISK_LIMIT) return
            files.sortedBy { it.lastModified() }.forEach { file ->
                if (total <= COVER_DISK_TARGET) return
                total -= file.length()
                file.delete()
            }
        }
    }
}

/** 供桌面快捷方式等场景复用的封面／头像位图加载，复用现有内存和磁盘缓存。 */
internal suspend fun loadCoverBitmap(context: Context, url: String, targetWidth: Int): Bitmap? =
    CoverLoader.load(context, CoverUrls.normalize(url), targetWidth)

@Composable
internal fun VideoCover(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = CoverLoader.peek(url), url) {
        if (value == null && url.isNotBlank()) value = CoverLoader.load(context, url, 480)
    }
    Box(modifier.clip(RoundedCornerShape(6.dp)).background(SignalSoft), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dim, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun UpAvatar(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = CoverLoader.peek(url), url) {
        if (value == null && url.isNotBlank()) value = CoverLoader.load(context, url, 160)
    }
    Box(modifier.clip(CircleShape).background(SignalSoft), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Default.Person, contentDescription = null, tint = Dim, modifier = Modifier.size(22.dp))
        }
    }
}
