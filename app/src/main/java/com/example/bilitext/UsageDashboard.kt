package com.example.bilitext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle

@Composable
internal fun UsageDashboard(cookie: String, options: HomeDisplayOptions, onOpenVideo: (VideoItem) -> Unit, onOpenWatchLater: () -> Unit, onLogin: () -> Unit) {
    val context = LocalContext.current
    val statistics by remember { UsageStatsStore.get(context) }.stats.collectAsState()
    var videos by remember(cookie) { mutableStateOf(emptyList<VideoItem>()) }
    var loading by remember(cookie) { mutableStateOf(false) }
    var error by remember(cookie) { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(cookie, refresh, options.watchLater, lifecycle) {
        if (cookie.isBlank() || !options.watchLater) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            loading = true; error = ""
            try { videos = BiliApi.watchLater(cookie) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { error = tr("稍后再看暂时无法加载") }
            finally { loading = false }
            awaitCancellation()
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (options.usage || options.categories) item(key = "overview") {
            Text(tr("你的使用概览"), color = Ink, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(5.dp))
            Text(tr("本机累计 · 从本次更新开始记录"), color = Dim, style = MaterialTheme.typography.labelMedium)
        }
        if (options.usage) item(key = "usage") {
            DashboardPanel {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("使用时长"), color = Muted, style = MaterialTheme.typography.labelMedium)
                        Text(usageDuration(statistics.usageMs), color = Ink, style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(tr("听音频时长"), color = Muted, style = MaterialTheme.typography.labelMedium)
                        Text(usageDuration(statistics.audioMs), color = Signal, style = MaterialTheme.typography.titleLarge)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(tr("使用时长按前台停留计算；听音频只统计实际播放，包含后台和离线播放。"), color = Dim, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (options.categories) item(key = "categories") {
            DashboardPanel {
                Text(tr("最常看的分类"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val categories = statistics.favoriteCategories.take(3)
                if (categories.isEmpty()) Text(tr("还没有观看记录，播放视频后会显示。"), color = Muted)
                else categories.forEachIndexed { index, (category, time) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}", color = Dim, modifier = Modifier.width(24.dp))
                        Text(category, color = if (index == 0) Signal else Ink, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        Text(usageDuration(time), color = Muted, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(tr("按实际视频观看时长排序，暂停不计入。"), color = Dim, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (options.watchLater) {
            item(key = "watch_later_title") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("稍后再看"), color = Ink, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (cookie.isNotBlank()) TextButton(onClick = onOpenWatchLater) { Text(tr("查看全部")) }
                }
            }
            when {
                cookie.isBlank() -> item { DashboardPanel {
                    Text(tr("登录后展示你的稍后再看视频。"), color = Muted)
                    TextButton(onClick = onLogin) { Text(tr("登录账号")) }
                } }
                loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                error.isNotEmpty() -> item { DashboardPanel {
                    Text(error, color = Warning)
                    TextButton(onClick = { refresh++ }) { Text(tr("重试")) }
                } }
                videos.isEmpty() -> item { Text(tr("暂时没有稍后再看视频"), color = Muted) }
                else -> itemsIndexed(videos, key = { _, video -> video.id }) { index, video ->
                    val withCover = options.covers && video.cover.isNotBlank()
                    Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenVideo(video) }) {
                        Row(Modifier.padding(if (withCover) 10.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (withCover) {
                                VideoCover(video.cover, Modifier.width(96.dp).aspectRatio(16f / 9f))
                                Spacer(Modifier.width(10.dp))
                            } else {
                                Text("${index + 1}", color = Dim, modifier = Modifier.width(26.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(video.title, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Text(video.author, color = Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(video.duration, color = Dim, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), content = content)
    }
}
