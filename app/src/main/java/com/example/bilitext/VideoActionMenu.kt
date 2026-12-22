package com.example.bilitext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** 首屏视频长按菜单：稍后再看、后台播放列表、放到首页和收藏。 */
@Composable
internal fun VideoActionDialog(
    video: VideoItem,
    inWatchLater: Boolean,
    pinned: Boolean,
    favourite: Boolean?,
    busy: Boolean,
    canUseAccount: Boolean,
    onToggleWatchLater: () -> Unit,
    onAppendAudio: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavourite: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(video.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                ActionRow(
                    label = if (inWatchLater) tr("移出稍后再看") else tr("加入稍后再看"),
                    enabled = canUseAccount && !busy,
                    onClick = onToggleWatchLater
                )
                ActionRow(label = tr("加入后台播放列表"), enabled = !busy, onClick = onAppendAudio)
                ActionRow(
                    label = if (pinned) tr("从首页移除") else tr("放到首页"),
                    enabled = !busy,
                    onClick = onTogglePin
                )
                ActionRow(
                    label = when (favourite) {
                        null -> tr("收藏状态加载中…")
                        true -> tr("移出收藏")
                        false -> tr("加入收藏")
                    },
                    enabled = canUseAccount && favourite != null && !busy,
                    onClick = onToggleFavourite
                )
                if (!canUseAccount) {
                    Text(tr("登录后可使用稍后再看和收藏。"), color = Dim,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text(tr("取消")) }
        }
    )
}

@Composable
private fun ActionRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = if (enabled) Ink else Dim, style = MaterialTheme.typography.titleMedium)
    }
}
