package com.example.bilitext

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** 添加 UP 主桌面快捷方式前选择图标：内置样式或 UP 主头像。 */
@Composable
internal fun AuthorShortcutDialog(
    authorName: String,
    avatarUrl: String,
    selected: ShortcutIconStyle,
    saving: Boolean,
    title: String = "桌面快捷方式",
    confirmLabel: String = "添加",
    onSelect: (ShortcutIconStyle) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val avatarAvailable = avatarUrl.isNotBlank()
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                Text(
                    authorName.ifBlank { tr("UP 主主页") },
                    color = Ink,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    tr("选择一个图标，之后重新添加或更新即可更换。"),
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ShortcutIconStyle.entries, key = { it.key }) { style ->
                        val enabled = style != ShortcutIconStyle.AVATAR || avatarAvailable
                        val active = style == selected
                        Column(
                            Modifier.width(62.dp)
                                .selectable(
                                    selected = active,
                                    enabled = enabled,
                                    role = Role.RadioButton,
                                    onClick = { onSelect(style) }
                                )
                                .alpha(if (enabled) 1f else 0.35f)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier.size(52.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (active) 2.dp else 1.dp,
                                        color = if (active) Signal else Line,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    style == ShortcutIconStyle.AVATAR -> {
                                        if (avatarAvailable) UpAvatar(avatarUrl, Modifier.fillMaxSize())
                                        else Icon(Icons.Default.Person, contentDescription = null,
                                            tint = Muted, modifier = Modifier.size(24.dp))
                                    }
                                    style == ShortcutIconStyle.DEFAULT -> Image(
                                        painterResource(style.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape)
                                    )
                                    else -> Image(
                                        painterResource(style.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                tr(style.label),
                                color = if (active) Signal else Muted,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                if (!avatarAvailable) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("头像暂时无法获取，可先使用内置图标。"),
                        color = Dim,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !saving) {
                if (saving) CircularProgressIndicator(Modifier.size(16.dp), color = Signal, strokeWidth = 2.dp)
                else Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text(tr("取消")) }
        },
        containerColor = Panel,
        titleContentColor = Ink,
        textContentColor = Ink
    )
}
