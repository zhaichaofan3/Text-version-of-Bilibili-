package com.example.bilitext

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private const val WATCH_LATER_BATCH = 4

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun UsageDashboard(cookie: String, options: HomeDisplayOptions, onOpenVideo: (VideoItem) -> Unit, onOpenWatchLater: () -> Unit, onLogin: () -> Unit, onAppendAudio: (VideoItem) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val statistics by remember { UsageStatsStore.get(context) }.stats.collectAsState()
    var videos by remember(cookie) { mutableStateOf(emptyList<VideoItem>()) }
    var loading by remember(cookie) { mutableStateOf(false) }
    var error by remember(cookie) { mutableStateOf("") }
    var refresh by remember { mutableStateOf(0) }
    var visibleCount by rememberSaveable { mutableStateOf(WATCH_LATER_BATCH) }
    var pins by remember { mutableStateOf(HomePinStore.load(context)) }
    var actionTarget by remember { mutableStateOf<VideoItem?>(null) }
    var actionFavourite by remember { mutableStateOf<Boolean?>(null) }
    var actionBusy by remember { mutableStateOf(false) }
    var periodName by rememberSaveable { mutableStateOf(UsagePeriod.WEEK.name) }
    var chartAudio by rememberSaveable { mutableStateOf(false) }
    val period = runCatching { UsagePeriod.valueOf(periodName) }.getOrDefault(UsagePeriod.WEEK)
    val today = LocalDate.now()
    val summary = remember(statistics.days, period, today) {
        usagePeriodSummary(statistics.days, period, today)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(cookie, refresh, options.watchLater, lifecycle) {
        if (cookie.isBlank() || !options.watchLater) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            loading = true; error = ""
            try {
                videos = BiliApi.watchLater(cookie)
                visibleCount = WATCH_LATER_BATCH
            }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { error = tr("稍后再看暂时无法加载") }
            finally { loading = false }
            awaitCancellation()
        }
    }

    fun openActions(video: VideoItem) {
        actionTarget = video
        actionFavourite = null
        if (cookie.isNotBlank()) {
            scope.launch {
                runCatching { BiliApi.isFavoured(video.id, cookie) }
                    .onSuccess { if (actionTarget?.id == video.id) actionFavourite = it }
                    .onFailure { if (actionTarget?.id == video.id) actionFavourite = false }
            }
        }
    }

    fun finishAction(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        actionBusy = false
        actionTarget = null
    }

    fun toggleWatchLater(video: VideoItem) {
        if (actionBusy) return
        actionBusy = true
        scope.launch {
            try {
                if (videos.any { it.id == video.id }) {
                    BiliApi.removeWatchLater(cookie, video)
                    videos = videos.filterNot { it.id == video.id }
                    finishAction(tr("已移出稍后再看"))
                } else {
                    BiliApi.addWatchLater(cookie, video)
                    videos = listOf(video) + videos.filterNot { it.id == video.id }
                    finishAction(tr("已加入稍后再看"))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                actionBusy = false
                Toast.makeText(context, failure.message ?: tr("稍后再看操作失败，请重试"),
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun togglePin(video: VideoItem) {
        val nowPinned = pins.none { it.id == video.id }
        pins = toggleHomePin(pins, video)
        HomePinStore.save(context, pins)
        Toast.makeText(context, if (nowPinned) tr("已放到首页") else tr("已从首页移除"),
            Toast.LENGTH_SHORT).show()
        actionTarget = null
    }

    fun toggleFavourite(video: VideoItem) {
        if (actionBusy) return
        actionBusy = true
        val removing = actionFavourite == true
        scope.launch {
            try {
                if (removing) {
                    BiliApi.removeFavorite(cookie, video)
                    actionFavourite = false
                    finishAction(tr("已移出收藏"))
                } else {
                    val folder = BiliApi.addFavorite(cookie, video)
                    actionFavourite = true
                    finishAction(tr("已加入收藏夹《%s》", folder))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                actionBusy = false
                Toast.makeText(context, failure.message ?: tr("收藏操作失败，请重试"),
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (options.usage || options.categories) item(key = "overview") {
            Text(tr("你的使用概览"), color = Ink, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(5.dp))
            Text(tr("本机存档 · 应用升级后保留"), color = Dim, style = MaterialTheme.typography.labelMedium)
            if (statistics.days.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(tr("按天明细从本版本开始记录，原有累计数据会保留。"), color = Muted,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        if (options.usage) item(key = "period") {
            UsagePeriodSelector(period) { periodName = it.name }
        }
        if (options.usage) item(key = "summary") {
            DashboardPanel {
                UsageSummaryContent(summary)
            }
        }
        if (options.usage) item(key = "trend") {
            DashboardPanel {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("使用趋势"), color = Ink, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    MetricChip(tr("使用"), !chartAudio) { chartAudio = false }
                    Spacer(Modifier.width(6.dp))
                    MetricChip(tr("听音频"), chartAudio) { chartAudio = true }
                }
                Spacer(Modifier.height(10.dp))
                UsageBarChart(
                    bars = summary.bars,
                    audio = chartAudio,
                    labelEvery = when {
                        summary.bars.size >= 28 -> 5
                        summary.bars.size >= 20 -> 3
                        else -> 1
                    }
                )
                val peak = summary.bars.maxByOrNull { if (chartAudio) it.audioMs else it.usageMs }
                    ?.takeIf { (if (chartAudio) it.audioMs else it.usageMs) > 0L }
                if (peak != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("高峰：%s · %s", peak.label,
                            usageDuration(if (chartAudio) peak.audioMs else peak.usageMs)),
                        color = Dim, style = MaterialTheme.typography.labelMedium
                    )
                }
                if (summary.bars.size > 12) {
                    Spacer(Modifier.height(4.dp))
                    Text(tr("左右滑动查看完整趋势"), color = Dim, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (options.categories) item(key = "categories") {
            DashboardPanel {
                Text(tr("分类占比"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                UsageCategoryContent(summary.categories)
            }
        }
        if (options.usage) item(key = "lifetime") {
            DashboardPanel {
                Text(tr("累计数据"), color = Ink, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    StatCell(tr("累计使用"), usageDuration(statistics.usageMs), Ink, Modifier.weight(1f))
                    StatCell(tr("累计听音频"), usageDuration(statistics.audioMs), Signal, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(tr("统计保存在本机应用存档中，升级应用不会清空；卸载或清除应用数据会删除。"),
                    color = Dim, style = MaterialTheme.typography.labelMedium)
            }
        }
        if (options.pinned && pins.isNotEmpty()) {
            item(key = "pins_title") {
                Column {
                    Text(tr("放到首页"), color = Ink, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(tr("长按视频可使用更多操作。"), color = Dim,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            itemsIndexed(pins, key = { _, video -> "pin_${video.id}" }) { index, video ->
                DashboardVideoRow(index, video, options.covers,
                    onClick = { onOpenVideo(video) }, onLongClick = { openActions(video) })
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
                else -> {
                    itemsIndexed(videos.take(visibleCount), key = { _, video -> video.id }) { index, video ->
                        DashboardVideoRow(index, video, options.covers,
                            onClick = { onOpenVideo(video) }, onLongClick = { openActions(video) })
                    }
                    if (visibleCount < videos.size) item(key = "watch_later_more") {
                        TextButton(onClick = { visibleCount += WATCH_LATER_BATCH }, modifier = Modifier.fillMaxWidth()) {
                            Text(tr("下一批 · 还有 %d 个", videos.size - visibleCount))
                        }
                    }
                    item(key = "watch_later_hint") {
                        Text(tr("长按视频可使用更多操作。"), color = Dim,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
    actionTarget?.let { target ->
        VideoActionDialog(
            video = target,
            inWatchLater = videos.any { it.id == target.id },
            pinned = pins.any { it.id == target.id },
            favourite = actionFavourite,
            busy = actionBusy,
            canUseAccount = cookie.isNotBlank(),
            onToggleWatchLater = { toggleWatchLater(target) },
            onAppendAudio = { actionTarget = null; onAppendAudio(target) },
            onTogglePin = { togglePin(target) },
            onToggleFavourite = { toggleFavourite(target) },
            onDismiss = { if (!actionBusy) actionTarget = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DashboardVideoRow(
    index: Int,
    video: VideoItem,
    showCover: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val withCover = showCover && video.cover.isNotBlank()
    Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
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

@Composable
private fun UsageSummaryContent(summary: UsagePeriodSummary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        StatCell(tr("使用时长"), usageDuration(summary.usageMs), Signal, Modifier.weight(1f))
        StatCell(tr("听音频"), usageDuration(summary.audioMs), Ink, Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        StatCell(tr("活跃天数"), tr("%d 天", summary.activeDays), Ink, Modifier.weight(1f))
        StatCell(tr("日均使用"), usageDuration(summary.averageDailyMs), Ink, Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    val delta = summary.usageMs - summary.previousUsageMs
    val comparison = when {
        summary.previousUsageMs <= 0L && summary.usageMs <= 0L -> tr("暂无上期数据")
        summary.previousUsageMs <= 0L -> tr("较上期新增 %s", usageDuration(summary.usageMs))
        delta >= 0L -> tr("较上期 +%d%%", (delta * 100.0 / summary.previousUsageMs).roundToInt())
        else -> tr("较上期 -%d%%", (-delta * 100.0 / summary.previousUsageMs).roundToInt())
    }
    Text(comparison, color = if (delta >= 0L) Signal else Muted, style = MaterialTheme.typography.labelMedium)
    Spacer(Modifier.height(6.dp))
    Text(tr("使用时长按前台停留计算；听音频只统计实际播放，包含后台和离线播放。"),
        color = Dim, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun StatCell(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = Muted, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(3.dp))
        Text(value, color = valueColor, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun UsagePeriodSelector(selected: UsagePeriod, onSelect: (UsagePeriod) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UsagePeriod.entries.forEach { period ->
            val active = period == selected
            Surface(
                color = if (active) SignalSoft else Panel,
                border = BorderStroke(1.dp, if (active) Signal else Line),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.clickable { onSelect(period) }
            ) {
                Text(
                    tr(period.label),
                    color = if (active) Signal else Muted,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) SignalSoft else Panel,
        border = BorderStroke(1.dp, if (active) Signal else Line),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            color = if (active) Signal else Muted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun UsageBarChart(bars: List<UsageBar>, audio: Boolean, labelEvery: Int) {
    val values = bars.map { if (audio) it.audioMs else it.usageMs }
    val max = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val barWidth = when {
        bars.size >= 20 -> 8.dp
        bars.size >= 10 -> 12.dp
        else -> 26.dp
    }
    val columnWidth = barWidth + if (bars.size >= 20) 14.dp else 22.dp
    Row(
        Modifier.fillMaxWidth().height(154.dp).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(if (bars.size >= 20) 2.dp else 6.dp)
    ) {
        bars.forEachIndexed { index, bar ->
            val value = values[index]
            Column(Modifier.width(columnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(barWidth).height(116.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.fillMaxSize()
                            .background(Line.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                    )
                    if (value > 0L) {
                        Box(
                            Modifier.fillMaxWidth()
                                .height(maxOf(3.dp, (116f * value / max).dp))
                                .background(
                                    Brush.verticalGradient(listOf(Signal, Signal.copy(alpha = 0.55f))),
                                    RoundedCornerShape(4.dp)
                                )
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    if (index % labelEvery == 0 || index == bars.lastIndex) bar.label else "",
                    color = Dim,
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun UsageCategoryContent(categories: List<Pair<String, Long>>) {
    val known = categories.filter { it.first != "未分类" }
    val shown = (if (known.isNotEmpty()) known else categories).take(6)
    if (shown.isEmpty()) {
        Text(tr("还没有视频观看记录，播放视频后会显示。"), color = Muted)
        return
    }
    val total = shown.sumOf { it.second }.coerceAtLeast(1L)
    shown.forEachIndexed { index, (category, time) ->
        Row(Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(category, color = if (index == 0) Signal else Ink, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Text(usageDuration(time), color = Muted, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(8.dp))
            Text("${(time * 100.0 / total).roundToInt()}%", color = Dim,
                style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(38.dp))
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).background(Line.copy(alpha = 0.35f), RoundedCornerShape(3.dp))) {
            Box(Modifier.fillMaxWidth((time.toFloat() / total).coerceIn(0f, 1f)).fillMaxHeight()
                .background(Signal, RoundedCornerShape(3.dp)))
        }
    }
    Spacer(Modifier.height(4.dp))
    Text(tr("按实际视频观看时长统计，暂停不计入。"), color = Dim, style = MaterialTheme.typography.labelMedium)
}

@Composable
private fun DashboardPanel(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), content = content)
    }
}
