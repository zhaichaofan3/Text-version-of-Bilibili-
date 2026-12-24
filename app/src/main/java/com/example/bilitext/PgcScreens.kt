package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal data class PgcItem(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val indexShow: String,
    val badge: String,
    val rating: String,
    val seasonType: Int
)

internal data class PgcPage(val items: List<PgcItem>, val hasMore: Boolean)

internal data class PgcSeason(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val summary: String,
    val rating: String,
    val subtitle: String,
    val episodes: List<PgcEpisode>
)

internal data class PgcEpisode(
    val epId: Long,
    val cid: Long,
    val title: String,
    val longTitle: String,
    val duration: String,
    val cover: String,
    val badge: String
)

internal fun pgcEpisodeLabel(episode: PgcEpisode): String =
    if (episode.longTitle.isBlank()) episode.title else "${episode.title} · ${episode.longTitle}"

internal fun pgcPlayerUrl(episodeId: Long, episodeCid: Long, seasonId: Long, common: String): String {
    val season = if (seasonId > 0L) "&seasonId=$seasonId" else ""
    return "https://player.bilibili.com/player.html?episodeId=$episodeId&cid=$episodeCid$season$common"
}

internal fun pgcShareText(title: String, seasonId: Long, episodeId: Long = 0L): String {
    val url = if (episodeId > 0L) "https://www.bilibili.com/bangumi/play/ep$episodeId"
    else "https://www.bilibili.com/bangumi/play/ss$seasonId"
    return "$title\n$url"
}

internal fun pgcTypeLabel(seasonType: Int): String = tr(if (seasonType == 2) "电影" else "番剧")

@Composable
internal fun PgcHomeScreen(
    seasonType: Int,
    items: List<PgcItem>,
    isLoading: Boolean,
    errorText: String,
    hasMore: Boolean,
    text: String,
    submittedQuery: String,
    onTextChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onTypeChanged: (Int) -> Unit,
    onOpenItem: (PgcItem) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(tr("影视"), color = Ink, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(tr("番剧与电影，按哔哩哔哩热度排列。"), color = Dim,
                style = MaterialTheme.typography.labelMedium)
        }
        OutlinedTextField(
            value = text,
            onValueChange = onTextChanged,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            singleLine = true,
            placeholder = { Text(tr("搜索电影、番剧"), color = Dim) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Muted) },
            trailingIcon = if (text.isNotBlank()) {
                {
                    IconButton(onClick = onClearSearch) {
                        Icon(Icons.Default.Close, contentDescription = tr("清空"), tint = Muted)
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus(); onSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Signal,
                unfocusedBorderColor = Line,
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                cursorColor = Signal
            ),
            shape = RoundedCornerShape(8.dp)
        )
        Spacer(Modifier.height(10.dp))
        if (submittedQuery.isBlank()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "番剧", 2 to "电影").forEach { (type, label) ->
                    val active = seasonType == type
                    Surface(
                        color = if (active) SignalSoft else Panel,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, if (active) Signal else Line),
                        modifier = Modifier.clickable { onTypeChanged(type) }
                    ) {
                        Text(tr(label), color = if (active) Signal else Muted,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("搜索结果"), color = Ink, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                Text(tr("“%s”", submittedQuery), color = Dim, style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            isLoading && items.isEmpty() -> Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (errorText.isNotBlank()) item(span = { GridItemSpan(maxLineSpan) }) {
                    RetryMessage(errorText, onRetry)
                }
                if (items.isEmpty() && errorText.isBlank() && !isLoading) item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(tr("这里暂时没有内容"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp))
                }
                items(items, key = { it.seasonId }) { item ->
                    PgcCard(item) { onOpenItem(item) }
                }
                if (hasMore) item(span = { GridItemSpan(maxLineSpan) }) {
                    LoadMoreButton(isLoading, onLoadMore)
                }
                item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun PgcCard(item: PgcItem, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        VideoCover(item.cover, Modifier.fillMaxWidth().aspectRatio(3f / 4f))
        Spacer(Modifier.height(6.dp))
        Text(item.title, color = Ink, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        val meta = listOf(pgcTypeLabel(item.seasonType), item.indexShow, item.rating, tr(item.badge))
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        if (meta.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(meta, color = Dim, style = MaterialTheme.typography.labelMedium,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun PgcDetailScreen(
    seasonId: Long,
    fallbackTitle: String,
    cookie: String,
    onBack: () -> Unit,
    onOpenEpisode: (PgcSeason, PgcEpisode) -> Unit
) {
    val context = LocalContext.current
    var season by remember(seasonId) { mutableStateOf<PgcSeason?>(null) }
    var isLoading by remember(seasonId) { mutableStateOf(true) }
    var errorText by remember(seasonId) { mutableStateOf("") }
    var retry by remember(seasonId) { mutableStateOf(0) }
    LaunchedEffect(seasonId, cookie, retry) {
        isLoading = true
        errorText = ""
        runCatching { BiliApi.pgcSeason(seasonId, cookie) }
            .onSuccess { season = it }
            .onFailure { errorText = it.message ?: tr("加载失败，请重试") }
        isLoading = false
    }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Text(season?.title ?: fallbackTitle, color = Ink, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = {
                shareLink(context, season?.title ?: fallbackTitle,
                    pgcShareText(season?.title ?: fallbackTitle, seasonId))
            }) {
                Icon(Icons.Default.Share, contentDescription = tr("分享视频"), tint = Muted)
            }
        }
        HorizontalDivider(color = Line)
        when {
            isLoading && season == null -> Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(color = Signal, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("正在加载…"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (errorText.isNotBlank()) item { RetryMessage(errorText) { retry++ } }
                val data = season
                if (data != null) {
                    item {
                        Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                            VideoCover(data.cover, Modifier.width(112.dp).aspectRatio(3f / 4f))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(data.title, color = Ink, style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (data.rating.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(tr("评分 %s", data.rating), color = Signal,
                                        style = MaterialTheme.typography.bodyMedium)
                                }
                                if (data.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(data.subtitle, color = Dim, style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(tr("大会员内容需账号具备对应权益"), color = Muted,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (data.summary.isNotBlank()) item {
                        Text(data.summary, color = Muted, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 20.dp))
                    }
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("选集"), color = Ink, style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f))
                            Text(tr("%d 集", data.episodes.size), color = Signal,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (data.episodes.isEmpty()) item {
                        Text(tr("暂无剧集"), color = Muted, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 20.dp))
                    }
                    listItems(data.episodes, key = { it.epId }) { episode ->
                        PgcEpisodeRow(episode) { onOpenEpisode(data, episode) }
                    }
                    item { Spacer(Modifier.height(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PgcEpisodeRow(episode: PgcEpisode, onClick: () -> Unit) {
    Surface(
        color = Panel,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Line),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(pgcEpisodeLabel(episode), color = Ink, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                val meta = listOf(episode.duration, tr(episode.badge)).filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(meta, color = Dim, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.width(10.dp))
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Signal, modifier = Modifier.size(20.dp))
        }
    }
}
