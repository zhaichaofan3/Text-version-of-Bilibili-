package com.example.bilitext

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 设置页的桌面快捷方式管理入口，负责加载列表、头像预览和更新图标。 */
@Composable
internal fun ShortcutManagerRoute(cookie: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var shortcuts by remember { mutableStateOf<List<PinnedAuthorShortcut>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<PinnedAuthorShortcut?>(null) }
    var editAvatar by remember { mutableStateOf("") }
    var editStyle by remember { mutableStateOf(ShortcutIconStyle.DEFAULT) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(refresh) {
        loading = true
        val loaded = withContext(Dispatchers.IO) { loadPinnedAuthorShortcuts(context) }
        shortcuts = loaded
        loading = false
        for (shortcut in loaded) {
            val icon = withContext(Dispatchers.IO) {
                when (shortcut.style) {
                    ShortcutIconStyle.AVATAR -> {
                        val face = runCatching { BiliApi.authorFace(shortcut.mid, cookie) }.getOrDefault("")
                        if (face.isBlank()) null
                        else runCatching { loadCoverBitmap(context, face, 128) }.getOrNull()
                    }
                    else -> shortcutStyleBitmap(context, shortcut.style)
                }
            }
            shortcuts = shortcuts.map { if (it.id == shortcut.id) it.copy(icon = icon) else it }
        }
    }
    LaunchedEffect(editing) {
        val target = editing ?: return@LaunchedEffect
        editAvatar = ""
        editAvatar = runCatching { BiliApi.authorFace(target.mid, cookie) }.getOrDefault("")
        if (editStyle == ShortcutIconStyle.AVATAR && editAvatar.isBlank()) {
            editStyle = ShortcutIconStyle.DEFAULT
        }
    }

    ShortcutManagerScreen(
        shortcuts = shortcuts,
        loading = loading,
        onBack = onBack,
        onRefresh = { refresh++ },
        onEdit = { shortcut ->
            editStyle = loadShortcutIconStyle(context, shortcut.mid)
            editing = shortcut
        }
    )

    val target = editing
    if (target != null) AuthorShortcutDialog(
        authorName = target.label,
        avatarUrl = editAvatar,
        selected = editStyle,
        saving = saving,
        title = tr("更换桌面图标"),
        confirmLabel = tr("更新"),
        onSelect = { editStyle = it },
        onDismiss = { if (!saving) editing = null },
        onConfirm = {
            val requestedStyle = editStyle
            saving = true
            scope.launch {
                val avatar = if (requestedStyle == ShortcutIconStyle.AVATAR) {
                    runCatching { loadCoverBitmap(context, editAvatar, 256) }.getOrNull()
                } else null
                val effectiveStyle =
                    if (requestedStyle == ShortcutIconStyle.AVATAR && avatar == null) ShortcutIconStyle.DEFAULT
                    else requestedStyle
                val updated = updatePinnedAuthorShortcut(context, target.id, effectiveStyle, avatar)
                if (updated) {
                    saveShortcutIconStyle(context, target.mid, effectiveStyle)
                    refresh++
                }
                saving = false
                editing = null
                val message = when {
                    !updated -> tr("更新失败，请重新添加该 UP 主")
                    requestedStyle == ShortcutIconStyle.AVATAR && avatar == null ->
                        tr("头像加载失败，已使用默认图标")
                    else -> tr("桌面图标已更新")
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    )
}

/** 设置页的桌面快捷方式图标管理：查看已添加的 UP 主并更换图标。 */
@Composable
internal fun ShortcutManagerScreen(
    shortcuts: List<PinnedAuthorShortcut>,
    loading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: (PinnedAuthorShortcut) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Text(tr("UP 主桌面图标"), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onRefresh, enabled = !loading) {
                Icon(Icons.Default.Refresh, contentDescription = tr("刷新"), tint = Muted)
            }
        }
        Divider(color = Line)
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Signal)
            }
            shortcuts.isEmpty() -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = Muted, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(tr("还没有添加到桌面的 UP 主"), color = Ink, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("在 UP 主视频页右上角点击添加，之后可以在这里更换图标。"),
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item {
                    Text(tr("已添加的 UP 主"), color = Signal, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        tr("点按条目可更换桌面图标；如需移除，请在桌面长按快捷方式删除。"),
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                }
                items(shortcuts, key = { it.id }) { shortcut ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onEdit(shortcut) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = PanelRaised, shape = CircleShape, modifier = Modifier.size(46.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                val icon = shortcut.icon
                                if (icon != null) {
                                    Image(
                                        icon.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(Icons.Default.Person, contentDescription = null,
                                        tint = Muted, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                shortcut.label.ifBlank { tr("UP 主主页") },
                                color = Ink,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(tr("UID %d", shortcut.mid), color = Muted,
                                style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { onEdit(shortcut) }) {
                            Text(tr("更换图标"), color = Signal)
                        }
                    }
                    Divider(color = Line)
                }
                item {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        tr("桌面快捷方式由系统桌面管理，应用只能更新图标和名称。"),
                        color = Dim,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
