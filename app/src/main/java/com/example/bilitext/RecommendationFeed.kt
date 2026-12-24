package com.example.bilitext

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun RecommendationFeed(
    videos: List<VideoItem>,
    isLoading: Boolean,
    errorText: String,
    showCovers: Boolean,
    source: String,
    onRefresh: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    actions: VideoActionState? = null
) {
    val listState = rememberLazyListState()
    var lastFirstId by remember { mutableStateOf(videos.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(videos.firstOrNull()?.id) {
        val firstId = videos.firstOrNull()?.id.orEmpty()
        if (firstId.isNotEmpty() && lastFirstId.isNotEmpty() && firstId != lastFirstId) {
            listState.scrollToItem(0)
        }
        lastFirstId = firstId
    }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("推荐视频"), color = Ink, style = MaterialTheme.typography.titleLarge)
                Text(tr("%s · 可随时换一批", recommendationSourceLabel(source)), color = Dim,
                    style = MaterialTheme.typography.labelMedium)
            }
            if (isLoading) {
                CircularProgressIndicator(Modifier.size(20.dp), color = Signal, strokeWidth = 2.dp)
            } else {
                TextButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Signal,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("换一批"), color = Ink)
                }
            }
        }
        if (errorText.isNotBlank()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(errorText, color = Warning, style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = onRefresh) { Text(tr("重试")) }
            }
        }
        when {
            isLoading && videos.isEmpty() -> Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载推荐…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            videos.isEmpty() -> Text(recommendationEmptyMessage(source), color = Muted,
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(20.dp))
            else -> LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                itemsIndexed(videos, key = { _, item -> item.id }) { index, video ->
                    VideoCard(index = index + 1, video = video, showCover = showCovers,
                        actions = actions, onClick = { onOpenVideo(video) })
                }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}
