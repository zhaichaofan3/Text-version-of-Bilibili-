package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** 账号观看历史中的一条记录。 */
internal data class HistoryEntry(
    val video: VideoItem,
    val page: Int,
    val totalPages: Int,
    val progressSeconds: Int,
    val durationSeconds: Int,
    val viewedAt: Long,
    val finished: Boolean
)

/** 观看历史的一次分页结果，翻页时回传 cursor。 */
internal data class HistoryPage(
    val items: List<HistoryEntry>,
    val cursorMax: Long,
    val cursorViewAt: Long,
    val hasMore: Boolean
)

internal fun historyProgressFraction(entry: HistoryEntry): Float {
    if (entry.durationSeconds <= 0) return 0f
    return (entry.progressSeconds.toFloat() / entry.durationSeconds).coerceIn(0f, 1f)
}

internal fun historyProgressLabel(entry: HistoryEntry): String {
    if (entry.finished) return tr("已看完")
    if (entry.progressSeconds <= 0) return tr("尚未开始")
    val watched = formatDuration(entry.progressSeconds)
    if (entry.durationSeconds <= 0) return tr("已看 %s", watched)
    return tr("已看 %s / %s", watched, formatDuration(entry.durationSeconds))
}

/** 按标题或 UP 主筛选已加载的观看记录；空关键词返回全部。 */
internal fun filterHistory(items: List<HistoryEntry>, query: String): List<HistoryEntry> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return items
    return items.filter {
        it.video.title.contains(keyword, ignoreCase = true) ||
            it.video.author.contains(keyword, ignoreCase = true)
    }
}

@Composable
internal fun HistoryScreen(
    items: List<HistoryEntry>,
    isLoading: Boolean,
    errorText: String,
    hasMore: Boolean,
    showCovers: Boolean,
    onBack: () -> Unit,
    onOpenEntry: (HistoryEntry) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    actions: VideoActionState? = null
) {
    val focusManager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(items, query) { filterHistory(items, query) }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Text(tr("观看历史"), color = Ink, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f))
            if (isLoading && items.isNotEmpty()) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Signal, strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
        }
        HorizontalDivider(color = Line)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            singleLine = true,
            placeholder = { Text(tr("搜索历史记录"), color = Dim) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = tr("清空"), tint = Muted)
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Signal,
                unfocusedBorderColor = Line,
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                cursorColor = Signal
            ),
            shape = RoundedCornerShape(8.dp)
        )
        when {
            isLoading && items.isEmpty() -> Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText, onRetry) }
                if (filtered.isEmpty() && errorText.isBlank()) item {
                    Text(
                        if (query.isBlank()) tr("这里暂时没有内容") else tr("没有匹配的历史记录"),
                        color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
                itemsIndexed(filtered, key = { _, entry -> "${entry.video.id}:${entry.page}" }) { index, entry ->
                    HistoryCard(index + 1, entry, showCovers, actions) { onOpenEntry(entry) }
                }
                if (hasMore) item { LoadMoreButton(isLoading, onLoadMore) }
                item { Spacer(Modifier.height(18.dp)) }
            }
        }
    }
}

@Composable
private fun HistoryCard(index: Int, entry: HistoryEntry, showCover: Boolean, actions: VideoActionState? = null, onClick: () -> Unit) {
    val withCover = showCover && entry.video.cover.isNotBlank()
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp).clickable(onClick = onClick),
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(if (withCover) 10.dp else 14.dp), verticalAlignment = Alignment.Top) {
            if (withCover) {
                VideoCover(entry.video.cover, Modifier.width(112.dp).aspectRatio(16f / 9f))
                Spacer(Modifier.width(12.dp))
            } else {
                Text(String.format(java.util.Locale.CHINA, "%02d", index), color = Dim,
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(30.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(entry.video.title, color = Ink, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(entry.video.author, color = Signal, style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (entry.totalPages > 1) {
                        Text(tr("第%d集", entry.page), color = Dim, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { historyProgressFraction(entry) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Signal,
                    trackColor = Line
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${historyProgressLabel(entry)} · ${formatRelativeDate(entry.viewedAt)}",
                    color = Dim, style = MaterialTheme.typography.labelMedium
                )
            }
            if (actions != null) {
                Spacer(Modifier.width(4.dp))
                VideoRowActionButtons(entry.video, actions)
            }
        }
    }
}
