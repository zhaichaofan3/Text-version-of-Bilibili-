package com.example.bilitext

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController

@Composable
internal fun AudioSpeedButton(controller: MediaController?) {
    var rate by remember(controller) { mutableStateOf(controller?.playbackParameters?.speed ?: 1f) }
    var open by remember { mutableStateOf(false) }
    var hasMedia by remember(controller) { mutableStateOf(controller?.mediaItemCount?.let { it > 0 } == true) }
    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onPlaybackParametersChanged(parameters: PlaybackParameters) { rate = parameters.speed }
            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) { hasMedia = (controller?.mediaItemCount ?: 0) > 0 }
        }
        controller?.addListener(listener)
        onDispose { controller?.removeListener(listener) }
    }
    Box {
        TextButton(enabled = controller != null && hasMedia, onClick = { open = true },
            modifier = Modifier.semantics { contentDescription = tr("音频倍速") }) {
            Text("${rate}x", color = Signal)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { speed ->
                DropdownMenuItem(text = { Text(if (speed == rate) tr("%sx · 当前", speed) else "${speed}x") }, onClick = {
                    controller?.setPlaybackSpeed(speed); open = false
                })
            }
        }
    }
}
