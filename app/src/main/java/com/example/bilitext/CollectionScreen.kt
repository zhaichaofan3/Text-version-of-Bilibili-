package com.example.bilitext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun CollectionVideosScreen(
    title: String,
    kindLabel: String,
    count: Int,
    videos: List<VideoItem>,
    isLoading: Boolean,
    errorText: String,
    hasMore: Boolean,
    onBack: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    showCovers: Boolean,
    actions: VideoActionState? = null
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val subtitle = buildString {
                    if (kindLabel.isNotBlank()) append(tr(kindLabel))
                    if (count > 0) {
                        if (isNotEmpty()) append(" · ")
                        append(tr("%d 个视频", count))
                    }
                }
                if (subtitle.isNotBlank()) Text(subtitle, color = Dim, style = MaterialTheme.typography.labelMedium)
            }
        }
        Divider(color = Line)
        when {
            isLoading && videos.isEmpty() -> Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载合集内容…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                if (videos.isEmpty() && errorText.isBlank()) item {
                    Text(tr("这个合集暂时没有视频"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp))
                }
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, showCover = showCovers, actions = actions, onClick = { onOpenVideo(video) })
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
