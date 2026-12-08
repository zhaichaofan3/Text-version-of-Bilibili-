@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.example.bilitext

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun rememberAudioSessionExtras(controller: MediaController?): android.os.Bundle {
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    var extras by remember(controller) { mutableStateOf(android.os.Bundle()) }
    LaunchedEffect(controller, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (controller != null) { extras = controller.sessionExtras; delay(250L) }
        }
    }
    return extras
}

@Composable
internal fun AudioRepeatButton(controller: MediaController?) {
    val context = LocalContext.current
    var repeat by remember(controller) { mutableStateOf(Player.REPEAT_MODE_OFF) }
    val extra = rememberAudioSessionExtras(controller)
    val range = if (extra.getBoolean(AudioPlaybackService.EXTRA_RANGE_ENABLED))
        AudioRangeLoop(extra.getString(AudioPlaybackService.EXTRA_RANGE_MEDIA_ID).orEmpty(),
            extra.getLong(AudioPlaybackService.EXTRA_RANGE_START), extra.getLong(AudioPlaybackService.EXTRA_RANGE_END)) else null
    val serviceError = extra.getString(AudioPlaybackService.EXTRA_RANGE_ERROR).orEmpty()
    var mediaId by remember(controller) { mutableStateOf<String?>(null) }
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showRange by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(controller) {
        fun refresh() {
            repeat = controller?.repeatMode ?: Player.REPEAT_MODE_OFF
            mediaId = controller?.currentMediaItem?.mediaId
        }
        val listener = object : Player.Listener {
            override fun onRepeatModeChanged(repeatMode: Int) = refresh()
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = refresh()
        }
        controller?.addListener(listener)
        refresh()
        onDispose { controller?.removeListener(listener) }
    }

    fun command(action: String, mode: Int? = null) {
        context.startService(Intent(context, AudioPlaybackService::class.java).apply {
            this.action = action
            mode?.let { putExtra(AudioPlaybackService.EXTRA_REPEAT_MODE, it) }
        })
    }
    val label = when {
        range != null -> tr("区间循环")
        repeat == Player.REPEAT_MODE_ONE -> tr("单曲循环")
        repeat == Player.REPEAT_MODE_ALL -> tr("列表循环")
        else -> tr("循环关闭")
    }
    Column {
        TextButton(enabled = controller != null && mediaId != null, onClick = { showMenu = true }) {
            Icon(if (repeat == Player.REPEAT_MODE_ONE && range == null) Icons.Default.RepeatOne else Icons.Default.Repeat,
                contentDescription = tr("循环模式"), tint = if (repeat == Player.REPEAT_MODE_OFF && range == null) Muted else Signal)
            Spacer(Modifier.width(6.dp)); Text(label, color = if (repeat == Player.REPEAT_MODE_OFF && range == null) Muted else Signal)
        }
    }
    if (showMenu) AlertDialog(onDismissRequest = { showMenu = false }, containerColor = Panel,
        title = { Text(tr("循环模式"), color = Ink) }, text = {
            Column {
                listOf(tr("循环关闭") to Player.REPEAT_MODE_OFF, tr("单曲循环") to Player.REPEAT_MODE_ONE, tr("列表循环") to Player.REPEAT_MODE_ALL).forEach { (name, mode) ->
                    TextButton(onClick = { command(AudioPlaybackService.ACTION_SET_REPEAT, mode); showMenu = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (range == null && repeat == mode) tr("%s · 已选", name) else name)
                    }
                }
                TextButton(onClick = { showMenu = false; showRange = true }, modifier = Modifier.fillMaxWidth()) { Text(tr("区间循环 · 设置起止时间")) }
                range?.let { loop ->
                    Text("${AudioRangePolicy.format(loop.startMs)} – ${AudioRangePolicy.format(loop.endMs)}", color = Signal)
                    TextButton(onClick = { command(AudioPlaybackService.ACTION_CLEAR_RANGE); showMenu = false }) { Text(tr("关闭区间循环")) }
                }
            }
        }, confirmButton = { TextButton(onClick = { showMenu = false }) { Text(tr("取消")) } })
    if (showRange && controller != null) {
        AudioRangeDialog(controller, range, mediaId, onDismiss = { showRange = false }) { id, start, end ->
            context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                action = AudioPlaybackService.ACTION_SET_RANGE
                putExtra(AudioPlaybackService.EXTRA_RANGE_MEDIA_ID, id)
                putExtra(AudioPlaybackService.EXTRA_RANGE_START, start)
                putExtra(AudioPlaybackService.EXTRA_RANGE_END, end)
            })
            showRange = false
        }
    }
    if (serviceError.isNotEmpty()) AlertDialog(onDismissRequest = { command(AudioPlaybackService.ACTION_CLEAR_RANGE) }, containerColor = Panel,
        title = { Text(tr("区间设置未生效")) }, text = { Text(serviceError) },
        confirmButton = { TextButton(onClick = { command(AudioPlaybackService.ACTION_CLEAR_RANGE) }) { Text(tr("知道了")) } })
}

@Composable
private fun AudioRangeDialog(controller: MediaController, existing: AudioRangeLoop?, currentMediaId: String?,
    onDismiss: () -> Unit, onConfirm: (String, Long, Long) -> Unit) {
    val originalId = rememberSaveable { currentMediaId.orEmpty() }
    var startText by rememberSaveable { mutableStateOf(AudioRangePolicy.format(existing?.startMs ?: controller.currentPosition)) }
    var endText by rememberSaveable { mutableStateOf(AudioRangePolicy.format(existing?.endMs ?: minOf(controller.currentPosition + 30_000L, controller.duration.coerceAtLeast(0L)))) }
    var error by remember { mutableStateOf("") }
    var duration by remember(controller) { mutableStateOf(controller.duration.coerceAtLeast(0L)) }
    LaunchedEffect(controller) {
        while (true) { duration = controller.duration.coerceAtLeast(0L); delay(500L) }
    }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel,
        title = { Text(tr("区间循环"), color = Ink) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("拖动两端选择循环区间，也可输入 分:秒 或 时:分:秒。"), color = Muted)
                AudioRangeHandles(AudioRangePolicy.parse(startText) ?: 0L,
                    AudioRangePolicy.parse(endText) ?: duration, duration,
                    onChange = { start, end ->
                        startText = AudioRangePolicy.format(start); endText = AudioRangePolicy.format(end); error = ""
                    })
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = startText, onValueChange = { startText = it.take(16); error = "" }, label = { Text(tr("开始时间")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                TextButton(onClick = { startText = AudioRangePolicy.format(controller.currentPosition); error = "" }) { Text(tr("当前位置设为起点")) }
                OutlinedTextField(value = endText, onValueChange = { endText = it.take(16); error = "" }, label = { Text(tr("结束时间")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii))
                TextButton(onClick = { endText = AudioRangePolicy.format(controller.currentPosition); error = "" }) { Text(tr("当前位置设为终点")) }
                Text(tr("当前分集时长：%s\n到终点后返回起点，切换分集会关闭区间循环。", AudioRangePolicy.format(duration)), color = Muted)
                if (error.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text(error, color = Warning) }
            }
        }, confirmButton = { TextButton(onClick = {
            val start = AudioRangePolicy.parse(startText)
            val end = AudioRangePolicy.parse(endText)
            error = if (originalId.isEmpty() || originalId != currentMediaId) tr("分集已切换，请关闭后重新设置") else AudioRangePolicy.error(start, end, controller.duration).orEmpty()
            if (error.isEmpty() && start != null && end != null) onConfirm(originalId, start, end)
        }) { Text(tr("启用区间循环")) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(tr("取消")) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioRangeHandles(startMs: Long, endMs: Long, durationMs: Long,
    onChange: (Long, Long) -> Unit, onFinish: () -> Unit = {}) {
    val durationSeconds = (durationMs / 1000L).coerceAtLeast(1).toFloat()
    val selection = AudioRangePolicy.drag(startMs / 1000f, endMs / 1000f, durationMs, movingStart = false)
    val startSeconds = selection.first / 1000f
    val endSeconds = selection.second / 1000f
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("起点 %s", AudioRangePolicy.format(selection.first)), color = Signal, style = MaterialTheme.typography.labelMedium)
            Text(tr("终点 %s", AudioRangePolicy.format(selection.second)), color = Signal, style = MaterialTheme.typography.labelMedium)
        }
        RangeSlider(value = startSeconds..endSeconds,
            onValueChange = { values ->
                val selected = AudioRangePolicy.drag(values.start, values.endInclusive, durationMs,
                    movingStart = values.start != startSeconds)
                onChange(selected.first, selected.second)
            }, onValueChangeFinished = onFinish, valueRange = 0f..durationSeconds,
            enabled = durationMs >= AudioRangePolicy.MIN_LENGTH_MS,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = tr("拖动循环起止点") },
            colors = SliderDefaults.colors(thumbColor = Signal, activeTrackColor = Signal, inactiveTrackColor = Line))
    }
}

@Composable
internal fun AudioRangeQuickAdjust(controller: MediaController?, durationMs: Long) {
    val context = LocalContext.current
    val extras = rememberAudioSessionExtras(controller)
    if (controller == null || !extras.getBoolean(AudioPlaybackService.EXTRA_RANGE_ENABLED)) return
    val id = extras.getString(AudioPlaybackService.EXTRA_RANGE_MEDIA_ID).orEmpty()
    val savedStart = extras.getLong(AudioPlaybackService.EXTRA_RANGE_START)
    val savedEnd = extras.getLong(AudioPlaybackService.EXTRA_RANGE_END)
    var start by remember(id, savedStart, savedEnd) { mutableStateOf(savedStart) }
    var end by remember(id, savedStart, savedEnd) { mutableStateOf(savedEnd) }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        AudioRangeHandles(start, end, durationMs, onChange = { first, last -> start = first; end = last }, onFinish = {
            if (id == controller.currentMediaItem?.mediaId && AudioRangePolicy.error(start, end, controller.duration) == null &&
                (start != savedStart || end != savedEnd)) {
                context.startService(Intent(context, AudioPlaybackService::class.java).apply {
                    action = AudioPlaybackService.ACTION_SET_RANGE
                    putExtra(AudioPlaybackService.EXTRA_RANGE_MEDIA_ID, id)
                    putExtra(AudioPlaybackService.EXTRA_RANGE_START, start)
                    putExtra(AudioPlaybackService.EXTRA_RANGE_END, end)
                })
            }
        })
        Text(tr("拖动两端调整区间，松手生效"), color = Muted, style = MaterialTheme.typography.labelMedium)
    }
}
