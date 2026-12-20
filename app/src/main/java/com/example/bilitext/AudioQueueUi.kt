@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController

internal fun playAudio(controller: MediaController) {
    if (controller.playbackState == Player.STATE_ENDED) controller.seekToDefaultPosition()
    if (controller.playbackState == Player.STATE_IDLE || controller.playerError != null) controller.prepare()
    controller.play()
}

/** 拖动小窗后把位置限制在可视区域内。 */
internal fun clampMiniPosition(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    margin: Float,
    bottomReserve: Float = 0f
): Pair<Float, Float> {
    val maxX = (viewportWidth - width - margin).coerceAtLeast(margin)
    val maxY = (viewportHeight - height - margin - bottomReserve).coerceAtLeast(margin)
    return x.coerceIn(margin, maxX) to y.coerceIn(margin, maxY)
}

/** 音频播放页返回后保留的小窗，可继续播放或点按展开。 */
@Composable
internal fun MiniAudioPlayer(
    video: VideoItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onContinueVideo: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(308.dp).clickable(onClick = onClick),
        color = PanelRaised,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Line),
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(start = 13.dp, end = 3.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(video.title, color = Ink, style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (isPlaying) tr("正在播放 · 小窗") else tr("已暂停 · 小窗"),
                    color = Muted, style = MaterialTheme.typography.labelMedium
                )
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(38.dp)) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) tr("暂停音频") else tr("播放音频"), tint = Signal,
                    modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onContinueVideo, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Movie, contentDescription = tr("继续观看视频"), tint = Muted,
                    modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onMinimize, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = tr("最小化"), tint = Muted,
                    modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Default.Close, contentDescription = tr("关闭小窗"), tint = Muted,
                    modifier = Modifier.size(19.dp))
            }
        }
    }
}

/** 最小化后的圆形悬浮入口，点按恢复小窗。 */
@Composable
internal fun MinimizedAudioPlayer(
    isPlaying: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(54.dp).clickable(onClick = onExpand),
        color = PanelRaised,
        shape = CircleShape,
        border = BorderStroke(1.dp, Line),
        shadowElevation = 10.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.MusicNote, contentDescription = tr("展开小窗"), tint = Signal,
                modifier = Modifier.size(25.dp))
            Box(
                Modifier.align(Alignment.BottomEnd).padding(7.dp).size(7.dp)
                    .background(if (isPlaying) Signal else Muted, CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AudioQueuePanel(controller: MediaController?) {
    var items by remember(controller) { mutableStateOf(emptyList<MediaItem>()) }
    var index by remember(controller) { mutableStateOf(-1) }
    var repeatMode by remember(controller) { mutableStateOf(Player.REPEAT_MODE_OFF) }
    var show by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val downloadStore = remember { DownloadStore.get(context) }
    val downloads by downloadStore.entries.collectAsState()
    val sessionExtras = rememberAudioSessionExtras(controller)
    val loopingRange = sessionExtras.getBoolean(AudioPlaybackService.EXTRA_RANGE_ENABLED)
    DisposableEffect(controller) {
        fun refresh() {
            items = if (controller == null) emptyList() else (0 until controller.mediaItemCount).map { controller.getMediaItemAt(it) }
            index = controller?.currentMediaItemIndex ?: -1
            repeatMode = controller?.repeatMode ?: Player.REPEAT_MODE_OFF
        }
        val listener = object : Player.Listener {
            override fun onTimelineChanged(timeline: Timeline, reason: Int) = refresh()
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = refresh()
            override fun onRepeatModeChanged(repeatMode: Int) = refresh()
        }
        controller?.addListener(listener); refresh()
        onDispose { controller?.removeListener(listener) }
    }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(enabled = controller != null && index > 0, onClick = {
                controller?.let { it.seekToDefaultPosition(index - 1); playAudio(it) }
            }) { Icon(Icons.Default.SkipPrevious, tr("上一集"), tint = if (index > 0) Ink else Dim) }
            TextButton(onClick = { show = true }, enabled = items.isNotEmpty()) {
                Icon(Icons.Default.QueueMusic, contentDescription = null)
                Spacer(Modifier.width(6.dp)); Text(tr("播放列表 · %d", items.size))
            }
            IconButton(enabled = controller != null && index >= 0 && index < items.lastIndex, onClick = {
                controller?.let { it.seekToDefaultPosition(index + 1); playAudio(it) }
            }) { Icon(Icons.Default.SkipNext, tr("下一集"), tint = if (index < items.lastIndex) Ink else Dim) }
        }
        val next = if (repeatMode == Player.REPEAT_MODE_ONE) items.getOrNull(index)
            else items.getOrNull(index + 1) ?: if (repeatMode == Player.REPEAT_MODE_ALL) items.firstOrNull() else null
        val preview = if (loopingRange) tr("区间循环：%s – %s",
                AudioRangePolicy.format(sessionExtras.getLong(AudioPlaybackService.EXTRA_RANGE_START)),
                AudioRangePolicy.format(sessionExtras.getLong(AudioPlaybackService.EXTRA_RANGE_END)))
            else next?.let { tr(if (repeatMode == Player.REPEAT_MODE_ONE) "单曲循环：%s" else "接下来：%s", it.mediaMetadata.title) }
                ?: tr("已到播放列表末尾")
        Text(preview,
            color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    if (show) ModalBottomSheet(onDismissRequest = { show = false }, containerColor = Panel, contentColor = Ink) {
        Text(tr("播放列表 · %d 集", items.size), color = Ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        Text(tr("按分集顺序播放，点击可切换"), color = Muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = index.coerceAtLeast(0))
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).navigationBarsPadding()) {
            itemsIndexed(items, key = { _, item -> item.mediaId }) { row, item ->
                Column(Modifier.fillMaxWidth().background(if (row == index) SignalSoft else Panel)
                    .clickable { controller?.let { it.seekToDefaultPosition(row); playAudio(it) }; show = false }
                    .padding(horizontal = 20.dp, vertical = 14.dp)) {
                    Text(when { row == index -> tr("正在播放"); row > index -> tr("接下来 · %d", row - index); else -> tr("之前的分集") },
                        color = if (row == index) Signal else Dim, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(item.mediaMetadata.title?.toString().orEmpty(), color = if (row == index) Signal else Ink,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val bvid = item.mediaMetadata.extras?.getString(AudioPlaybackService.EXTRA_BVID).orEmpty()
                    val page = item.mediaMetadata.extras?.getInt(AudioPlaybackService.EXTRA_PAGE, 1) ?: 1
                    if (downloads.any { it.bvid == bvid && it.page == page && downloadStore.file(it) != null }) {
                        Text(tr("已缓存 · 可离线播放"), color = Signal, style = MaterialTheme.typography.labelMedium)
                    }
                    Text(item.mediaMetadata.extras?.getString(AudioPlaybackService.EXTRA_VIDEO_TITLE).orEmpty(),
                        color = Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
