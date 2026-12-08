package com.example.bilitext

import android.app.Activity
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

internal const val EXTRA_AUTHOR_MID = "shortcut_author_mid"
internal const val EXTRA_AUTHOR_NAME = "shortcut_author_name"

internal data class AuthorShortcut(val mid: Long, val name: String)

internal enum class PinShortcutResult { REQUESTED, ALREADY_PINNED, UNSUPPORTED }

internal fun readAuthorShortcut(intent: Intent?): AuthorShortcut? {
    val mid = intent?.getLongExtra(EXTRA_AUTHOR_MID, 0L) ?: 0L
    if (mid <= 0L) return null
    return AuthorShortcut(mid, intent?.getStringExtra(EXTRA_AUTHOR_NAME).orEmpty())
}

/** 请求系统把该 UP 主的应用内主页固定到桌面。 */
internal fun pinAuthorShortcut(activity: Activity, mid: Long, name: String): PinShortcutResult {
    if (mid <= 0L) return PinShortcutResult.UNSUPPORTED
    val manager = activity.getSystemService(ShortcutManager::class.java) ?: return PinShortcutResult.UNSUPPORTED
    if (!manager.isRequestPinShortcutSupported) return PinShortcutResult.UNSUPPORTED
    val shortcutId = "author_$mid"
    if (manager.pinnedShortcuts.any { it.id == shortcutId }) return PinShortcutResult.ALREADY_PINNED
    val target = Intent(activity, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        putExtra(EXTRA_AUTHOR_MID, mid)
        putExtra(EXTRA_AUTHOR_NAME, name)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val label = name.trim().ifBlank { tr("UP 主主页") }
    val requested = runCatching {
        manager.requestPinShortcut(
            ShortcutInfo.Builder(activity, shortcutId)
                .setShortLabel(label.take(10))
                .setLongLabel(label)
                .setIcon(Icon.createWithResource(activity, R.drawable.ic_launcher))
                .setIntent(target)
                .build(),
            null
        )
    }.getOrDefault(false)
    return if (requested) PinShortcutResult.REQUESTED else PinShortcutResult.UNSUPPORTED
}
