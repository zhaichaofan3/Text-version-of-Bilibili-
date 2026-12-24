package com.example.bilitext

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 视频卡片右侧“快捷按钮”的功能，可在设置中切换。 */
internal enum class QuickVideoAction(val id: String, val label: String) {
    PIN("pin", "放到首页"),
    WATCH_LATER("watch_later", "稍后再看"),
    FAVOURITE("favourite", "收藏");

    fun actionDescription(): String = when (this) {
        PIN -> "放到首页 / 从首页移除"
        WATCH_LATER -> "加入 / 移出稍后再看"
        FAVOURITE -> "加入 / 移出收藏"
    }

    companion object {
        fun fromId(id: String?): QuickVideoAction = entries.firstOrNull { it.id == id } ?: PIN
    }
}

internal fun loadQuickVideoAction(context: Context): QuickVideoAction = QuickVideoAction.fromId(
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("quick_video_action", null)
)

internal fun saveQuickVideoAction(context: Context, action: QuickVideoAction) {
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putString("quick_video_action", action.id).apply()
}

/**
 * 所有视频列表共用的操作状态：完整菜单、快捷按钮、放到首页、稍后再看和收藏。
 * 由 BiliTextApp 创建一次，各列表读取同一份状态，操作结果立即在所有列表生效。
 */
@Stable
internal class VideoActionState(
    private val context: Context,
    private val scope: CoroutineScope,
    private val cookieProvider: () -> String,
    private val onAppendAudio: (VideoItem) -> Unit
) {
    var pins by mutableStateOf(HomePinStore.load(context))
        private set
    var quickAction by mutableStateOf(loadQuickVideoAction(context))
        private set
    var watchLaterIds by mutableStateOf(emptySet<String>())
        private set
    var watchLaterPending by mutableStateOf(emptyList<VideoItem>())
        private set
    var favouriteOverrides by mutableStateOf(emptyMap<String, Boolean>())
        private set
    var target by mutableStateOf<VideoItem?>(null)
        private set
    var targetFavourite by mutableStateOf<Boolean?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    val canUseAccount: Boolean get() = cookieProvider().isNotBlank()

    fun updateQuickAction(action: QuickVideoAction) {
        quickAction = action
        saveQuickVideoAction(context, action)
    }

    fun syncWatchLater(items: List<VideoItem>) {
        val ids = items.mapTo(mutableSetOf()) { it.id }
        watchLaterIds = ids
        watchLaterPending = watchLaterPending.filterNot { it.id in ids }
    }

    fun openMenu(video: VideoItem) {
        target = video
        targetFavourite = favouriteOverrides[video.id]
        val cookie = cookieProvider()
        if (cookie.isBlank()) return
        scope.launch {
            val known = runCatching { BiliApi.isFavoured(video.id, cookie) }.getOrNull()
            if (known != null) {
                favouriteOverrides = favouriteOverrides + (video.id to known)
                if (target?.id == video.id) targetFavourite = known
            } else if (target?.id == video.id) {
                targetFavourite = favouriteOverrides[video.id] ?: false
            }
        }
    }

    fun dismissMenu() {
        if (!busy) target = null
    }

    fun togglePin(video: VideoItem) {
        if (busy) return
        val nowPinned = pins.none { it.id == video.id }
        pins = toggleHomePin(pins, video)
        HomePinStore.save(context, pins)
        Toast.makeText(context, if (nowPinned) tr("已放到首页") else tr("已从首页移除"),
            Toast.LENGTH_SHORT).show()
        if (target?.id == video.id) target = null
    }

    fun toggleWatchLater(video: VideoItem) {
        if (busy) return
        val cookie = cookieProvider()
        if (cookie.isBlank()) {
            Toast.makeText(context, tr("登录后可使用稍后再看和收藏。"), Toast.LENGTH_SHORT).show()
            return
        }
        val inList = video.id in watchLaterIds
        busy = true
        scope.launch {
            try {
                if (inList) {
                    BiliApi.removeWatchLater(cookie, video)
                    watchLaterIds = watchLaterIds - video.id
                    watchLaterPending = watchLaterPending.filterNot { it.id == video.id }
                    Toast.makeText(context, tr("已移出稍后再看"), Toast.LENGTH_SHORT).show()
                } else {
                    BiliApi.addWatchLater(cookie, video)
                    watchLaterIds = watchLaterIds + video.id
                    watchLaterPending = listOf(video) + watchLaterPending.filterNot { it.id == video.id }
                    Toast.makeText(context, tr("已加入稍后再看"), Toast.LENGTH_SHORT).show()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Toast.makeText(context, failure.message ?: tr("稍后再看操作失败，请重试"),
                    Toast.LENGTH_SHORT).show()
            } finally {
                busy = false
                if (target?.id == video.id) target = null
            }
        }
    }

    fun toggleFavourite(video: VideoItem) {
        if (busy) return
        val cookie = cookieProvider()
        if (cookie.isBlank()) {
            Toast.makeText(context, tr("登录后可使用稍后再看和收藏。"), Toast.LENGTH_SHORT).show()
            return
        }
        busy = true
        scope.launch {
            try {
                val current = favouriteOverrides[video.id]
                    ?: BiliApi.isFavoured(video.id, cookie)
                if (current) {
                    BiliApi.removeFavorite(cookie, video)
                    favouriteOverrides = favouriteOverrides + (video.id to false)
                    Toast.makeText(context, tr("已移出收藏"), Toast.LENGTH_SHORT).show()
                } else {
                    val folder = BiliApi.addFavorite(cookie, video)
                    favouriteOverrides = favouriteOverrides + (video.id to true)
                    Toast.makeText(context, tr("已加入收藏夹《%s》", folder), Toast.LENGTH_SHORT).show()
                }
                if (target?.id == video.id) targetFavourite = !current
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Toast.makeText(context, failure.message ?: tr("收藏操作失败，请重试"),
                    Toast.LENGTH_SHORT).show()
            } finally {
                busy = false
                if (target?.id == video.id) target = null
            }
        }
    }

    fun appendAudio(video: VideoItem) {
        if (busy) return
        if (target?.id == video.id) target = null
        onAppendAudio(video)
    }

    /** 快捷按钮：按设置执行放到首页、稍后再看或收藏。 */
    fun runQuick(video: VideoItem) {
        when (quickAction) {
            QuickVideoAction.PIN -> togglePin(video)
            QuickVideoAction.WATCH_LATER -> toggleWatchLater(video)
            QuickVideoAction.FAVOURITE -> toggleFavourite(video)
        }
    }
}

/** 视频卡片右侧的两个按钮：上面是“扩展”（完整菜单），下面是“快捷”（设置中选择的操作）。 */
@Composable
internal fun VideoRowActionButtons(video: VideoItem, actions: VideoActionState?) {
    if (actions == null) return
    val action = actions.quickAction
    val active = when (action) {
        QuickVideoAction.PIN -> actions.pins.any { it.id == video.id }
        QuickVideoAction.WATCH_LATER -> video.id in actions.watchLaterIds
        QuickVideoAction.FAVOURITE -> actions.favouriteOverrides[video.id] == true
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = { actions.openMenu(video) }, enabled = !actions.busy,
            modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.MoreHoriz, contentDescription = tr("更多操作"), tint = Muted,
                modifier = Modifier.size(22.dp))
        }
        IconButton(onClick = { actions.runQuick(video) }, enabled = !actions.busy,
            modifier = Modifier.size(36.dp)) {
            val icon = when (action) {
                QuickVideoAction.PIN -> Icons.Default.PushPin
                QuickVideoAction.WATCH_LATER -> Icons.Default.WatchLater
                QuickVideoAction.FAVOURITE -> if (active) Icons.Default.Favorite else Icons.Default.FavoriteBorder
            }
            Icon(icon, contentDescription = tr("快捷操作：%s", tr(action.label)),
                tint = if (active) Signal else Muted, modifier = Modifier.size(19.dp))
        }
    }
}

/** 完整操作菜单，由根界面统一渲染一次。 */
@Composable
internal fun VideoActionDialogHost(actions: VideoActionState) {
    val target = actions.target ?: return
    VideoActionDialog(
        video = target,
        inWatchLater = target.id in actions.watchLaterIds,
        pinned = actions.pins.any { it.id == target.id },
        favourite = actions.targetFavourite,
        busy = actions.busy,
        canUseAccount = actions.canUseAccount,
        onToggleWatchLater = { actions.toggleWatchLater(target) },
        onAppendAudio = { actions.appendAudio(target) },
        onTogglePin = { actions.togglePin(target) },
        onToggleFavourite = { actions.toggleFavourite(target) },
        onDismiss = { actions.dismissMenu() }
    )
}

/** 设置中的“视频快捷按钮”选择。 */
@Composable
internal fun QuickActionSettings(selected: QuickVideoAction, onSelect: (QuickVideoAction) -> Unit) {
    Text(tr("视频快捷按钮"), color = Signal, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    Text(tr("每个视频右侧有两个按钮：上面的“…”打开完整菜单（稍后再看、后台播放列表、放到首页、收藏），下面的快捷按钮执行这里选择的操作。"),
        color = Muted, style = MaterialTheme.typography.bodyMedium)
    QuickVideoAction.entries.forEach { action ->
        Row(Modifier.fillMaxWidth().selectable(selected = selected == action, role = Role.RadioButton,
            onClick = { onSelect(action) }).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected == action, onClick = null)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(tr(action.label), color = if (selected == action) Ink else Muted,
                    style = MaterialTheme.typography.titleMedium)
                Text(tr(action.actionDescription()), color = Dim, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
