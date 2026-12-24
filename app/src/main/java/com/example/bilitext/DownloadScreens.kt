@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.example.bilitext

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun DownloadChooser(video: VideoItem, page: Int, partTitle: String, onDismiss: () -> Unit, onOpenDownloads: () -> Unit) {
    val context = LocalContext.current
    var error by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel,
        title = { Text(tr("下载当前分集"), color = Ink) },
        text = {
            Column {
                Text("P$page · $partTitle", color = Muted)
                Spacer(Modifier.height(12.dp))
                Text(tr("视频保存为 MP4，音频保存为 M4A。下载完成后可离线播放，也可另存到手机目录。"), color = Muted)
                Spacer(Modifier.height(12.dp))
                DownloadKind.entries.forEach { kind ->
                    Button(onClick = {
                        runCatching { DownloadStore.get(context).enqueue(video, page, partTitle, kind) }
                            .onSuccess { onDismiss(); onOpenDownloads() }
                            .onFailure { error = tr("暂时无法添加下载，请重试") }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (kind == DownloadKind.VIDEO) tr("下载视频（含声音）") else tr("仅下载音频")) }
                }
                if (error.isNotEmpty()) Text(error, color = Warning)
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text(tr("取消")) } })
}

@Composable
internal fun DownloadsScreen(onBack: () -> Unit, onBeforeVideo: () -> Unit, autoBackgroundAudio: Boolean,
    actions: VideoActionState, onPlayAudio: (DownloadEntry, Long, Float) -> Boolean) {
    val context = LocalContext.current
    val store = remember { DownloadStore.get(context) }
    val entries by store.entries.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(store) {
        androidx.work.WorkManager.getInstance(context).getWorkInfosByTagFlow("media-download").collect { infos ->
            infos.forEach { store.reconcile(it) }
        }
    }
    var exportId by rememberSaveable { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var videoId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf("全部") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val record = exportId?.let { store.find(it) }
        val uri = result.data?.data
        exportId = null
        if (result.resultCode == Activity.RESULT_OK && uri != null && record != null) {
            exporting = true
            scope.launch {
                val success = withContext(Dispatchers.IO) { runCatching {
                    val file = store.file(record) ?: error("文件不存在")
                    val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("无法写入")
                    output.use { target -> file.inputStream().use { it.copyTo(target) } }
                }.isSuccess }
                exporting = false
                Toast.makeText(context, if (success) tr("已保存到所选位置") else tr("保存失败，请检查目标目录空间后重试"), Toast.LENGTH_LONG).show()
            }
        }
    }
    val playingVideo = entries.firstOrNull { it.id == videoId }
    if (playingVideo != null && store.file(playingVideo) != null) {
        CachedVideoScreen(playingVideo, onBack = { videoId = null }, autoBackgroundAudio = autoBackgroundAudio,
            onBackgroundAudio = { position, rate -> onPlayAudio(playingVideo, position, rate).also { if (it) videoId = null } })
        return
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("返回"), tint = Ink) }
            Text(tr("下载缓存"), color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        HorizontalDivider(color = Line)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("全部", "视频", "音频").forEach { label ->
                FilterChip(selected = filter == label, onClick = { filter = label }, label = { Text(tr(label)) })
            }
        }
        if (exporting) LinearProgressIndicator(Modifier.fillMaxWidth())
        val filtered = entries.filter { filter == "全部" || it.kind.label == filter }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (filtered.isEmpty()) item { Text(tr("暂无下载。在视频详情页选择“下载当前分集”，可保存视频或仅保存音频。"), color = Muted) }
            items(filtered, key = { it.id }) { entry ->
                val pinned = actions.pins.any { it.id == entry.bvid }
                Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${tr(entry.kind.label)} · ${tr(entry.message)}", color = if (entry.status == DownloadStatus.FAILED) Warning else Signal,
                                style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            if (entry.status == DownloadStatus.READY) {
                                TextButton(onClick = { actions.togglePin(entry.video()) }) {
                                    Icon(Icons.Default.PushPin, contentDescription = null,
                                        tint = if (pinned) Signal else Muted, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pinned) tr("从首页移除") else tr("放到首页"),
                                        color = if (pinned) Signal else Ink)
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(entry.title, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(entry.label, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (entry.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(progress = { entry.progress / 100f }, modifier = Modifier.fillMaxWidth())
                        }
                        Text(formatDownloadSize(entry.bytes), color = Dim, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (entry.status == DownloadStatus.READY) {
                                TextButton(enabled = store.file(entry) != null, onClick = { if (entry.kind == DownloadKind.VIDEO) { onBeforeVideo(); videoId = entry.id } else onPlayAudio(entry, 0L, 1f) }) { Text(tr("播放")) }
                                if (entry.kind == DownloadKind.VIDEO) TextButton(onClick = { onPlayAudio(entry, 0L, 1f) }) { Text(tr("听音频")) }
                                TextButton(enabled = !exporting && exportId == null && store.file(entry) != null, onClick = {
                                    exportId = entry.id
                                    runCatching { export.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE); type = entry.kind.mime
                                        putExtra(Intent.EXTRA_TITLE, DownloadPaths.exportName(entry))
                                    }) }.onFailure { exportId = null; Toast.makeText(context, tr("无法打开保存位置"), Toast.LENGTH_SHORT).show() }
                                }) { Text(tr("另存为")) }
                            } else if (entry.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING)) {
                                TextButton(onClick = { store.cancel(entry) }) { Text(tr("取消")) }
                            } else {
                                TextButton(onClick = { store.enqueue(entry.video(), entry.page, entry.partTitle, entry.kind) }) { Text(tr("重试")) }
                            }
                            TextButton(enabled = !exporting, onClick = { deleteId = entry.id }) { Text(tr("删除")) }
                        }
                        if (entry.status == DownloadStatus.READY && store.file(entry) == null) Text(tr("缓存文件已丢失，请删除后重新下载"), color = Warning)
                    }
                }
            }
            item { Text(tr("缓存保存在应用内，卸载应用会清除。需要长期保存，请使用“另存为”。"), color = Dim, style = MaterialTheme.typography.bodyMedium) }
        }
    }
    deleteId?.let { id -> AlertDialog(onDismissRequest = { deleteId = null }, containerColor = Panel,
        title = { Text(tr("删除这项缓存？")) }, text = { Text(tr("只删除应用内的缓存，已另存的文件会保留。")) },
        confirmButton = { TextButton(onClick = { entries.firstOrNull { it.id == id }?.let { entry -> scope.launch { withContext(Dispatchers.IO) { store.delete(entry) } } }; deleteId = null }) { Text(tr("删除")) } },
        dismissButton = { TextButton(onClick = { deleteId = null }) { Text(tr("取消")) } }) }
}

@Composable
private fun CachedVideoScreen(entry: DownloadEntry, onBack: () -> Unit, autoBackgroundAudio: Boolean,
    onBackgroundAudio: (Long, Float) -> Boolean) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var error by remember { mutableStateOf("") }
    val player = remember(entry.id) {
        ExoPlayer.Builder(context).setAudioAttributes(AudioAttributes.DEFAULT, true).setHandleAudioBecomingNoisy(true).build().apply {
            DownloadStore.get(context).file(entry)?.let { setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(it))) }
            prepare(); playWhenReady = true
        }
    }
    BackHandler(onBack = onBack)
    val activity = context.findActivity() as? MainActivity
    val currentBackgroundAudio by rememberUpdatedState(onBackgroundAudio)
    val currentAutoBackground by rememberUpdatedState(autoBackgroundAudio)
    DisposableEffect(activity, lifecycle, autoBackgroundAudio) {
        if (activity == null || !autoBackgroundAudio) return@DisposableEffect onDispose { }
        var armed = false
        fun arm() { if (!armed) armed = runCatching { armBackgroundAudio(activity) }.isSuccess }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) arm()
            if (event == Lifecycle.Event.ON_STOP && armed) { runCatching { disarmBackgroundAudio(activity) }; armed = false }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) arm()
        onDispose { lifecycle.removeObserver(observer); if (armed) runCatching { disarmBackgroundAudio(activity) } }
    }
    DisposableEffect(activity, player) {
        val callback: () -> Unit = {
            if (currentAutoBackground && player.isPlaying) {
                val position = player.currentPosition.coerceAtLeast(0L)
                val rate = player.playbackParameters.speed
                player.pause()
                if (!currentBackgroundAudio(position, rate) && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) player.play()
            }
        }
        activity?.onVideoBackground = callback
        onDispose { if (activity?.onVideoBackground === callback) activity.onVideoBackground = null }
    }
    DisposableEffect(player, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) player.pause() }
        val listener = object : Player.Listener { override fun onPlayerError(playbackError: androidx.media3.common.PlaybackException) { error = tr("本地视频播放失败") } }
        lifecycle.addObserver(observer); player.addListener(listener)
        onDispose { lifecycle.removeObserver(observer); player.removeListener(listener); player.release() }
    }
    TrackNativeVideoWatching(player, entry.bvid)
    LaunchedEffect(entry.bvid) {
        val cookie = context.getSharedPreferences("bili_text", android.content.Context.MODE_PRIVATE).getString("cookie", "").orEmpty()
        try { UsageStatsStore.get(context).registerCategory(entry.bvid, BiliApi.category(entry.bvid, cookie)) }
        catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (_: Exception) { /* Offline playback uses previously recorded category metadata. */ }
    }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("返回"), tint = Ink) }
            Text(tr("离线视频"), color = Ink)
        }
        Text(entry.title, color = Ink, modifier = Modifier.padding(horizontal = 20.dp))
        Text(entry.label, color = Muted, modifier = Modifier.padding(20.dp))
        AndroidView(factory = { PlayerView(it).apply { this.player = player } }, modifier = Modifier.fillMaxWidth().weight(1f),
            onRelease = { it.player = null })
        if (error.isNotEmpty()) Text(error, color = Warning, modifier = Modifier.padding(20.dp))
    }
}

private fun formatDownloadSize(bytes: Long): String = String.format(Locale.CHINA, "%.1f MB", bytes / 1048576.0)
