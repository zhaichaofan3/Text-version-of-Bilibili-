package com.example.bilitext

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Icon
import androidx.annotation.DrawableRes

internal const val EXTRA_AUTHOR_MID = "shortcut_author_mid"
internal const val EXTRA_AUTHOR_NAME = "shortcut_author_name"

internal data class AuthorShortcut(val mid: Long, val name: String)

internal enum class PinShortcutResult { REQUESTED, UPDATED, ALREADY_PINNED, UNSUPPORTED }

/** 桌面快捷方式可选图标：内置样式或 UP 主头像。 */
internal enum class ShortcutIconStyle(
    val key: String,
    @DrawableRes val iconRes: Int,
    val label: String
) {
    DEFAULT("default", R.drawable.ic_launcher, "默认"),
    AVATAR("avatar", 0, "头像"),
    PLAY("play", R.drawable.shortcut_icon_play, "播放"),
    STAR("star", R.drawable.shortcut_icon_star, "星星"),
    HEART("heart", R.drawable.shortcut_icon_heart, "爱心"),
    BOLT("bolt", R.drawable.shortcut_icon_bolt, "闪电"),
    BOOKMARK("bookmark", R.drawable.shortcut_icon_bookmark, "书签"),
    MUSIC("music", R.drawable.shortcut_icon_music, "音乐");

    companion object {
        fun fromKey(key: String?): ShortcutIconStyle =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

internal fun loadShortcutIconStyle(context: Context, mid: Long): ShortcutIconStyle {
    val key = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString("shortcut_icon_$mid", null)
    return ShortcutIconStyle.fromKey(key)
}

internal fun saveShortcutIconStyle(context: Context, mid: Long, style: ShortcutIconStyle) {
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putString("shortcut_icon_$mid", style.key).apply()
}

internal fun readAuthorShortcut(intent: Intent?): AuthorShortcut? {
    val mid = intent?.getLongExtra(EXTRA_AUTHOR_MID, 0L) ?: 0L
    if (mid <= 0L) return null
    return AuthorShortcut(mid, intent?.getStringExtra(EXTRA_AUTHOR_NAME).orEmpty())
}

/** 请求系统把该 UP 主的应用内主页固定到桌面，可指定内置图标或头像。 */
internal fun pinAuthorShortcut(
    activity: Activity,
    mid: Long,
    name: String,
    style: ShortcutIconStyle = ShortcutIconStyle.DEFAULT,
    avatar: Bitmap? = null
): PinShortcutResult {
    if (mid <= 0L) return PinShortcutResult.UNSUPPORTED
    val manager = activity.getSystemService(ShortcutManager::class.java) ?: return PinShortcutResult.UNSUPPORTED
    if (!manager.isRequestPinShortcutSupported) return PinShortcutResult.UNSUPPORTED
    val shortcutId = "author_$mid"
    val target = Intent(activity, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        putExtra(EXTRA_AUTHOR_MID, mid)
        putExtra(EXTRA_AUTHOR_NAME, name)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val label = name.trim().ifBlank { tr("UP 主主页") }
    val icon = if (style == ShortcutIconStyle.AVATAR && avatar != null) {
        Icon.createWithBitmap(circularAvatar(avatar))
    } else {
        Icon.createWithResource(activity, style.iconRes.takeIf { it != 0 } ?: R.drawable.ic_launcher)
    }
    val shortcut = ShortcutInfo.Builder(activity, shortcutId)
        .setShortLabel(label.take(10))
        .setLongLabel(label)
        .setIcon(icon)
        .setIntent(target)
        .build()
    if (manager.pinnedShortcuts.any { it.id == shortcutId }) {
        val updated = runCatching { manager.updateShortcuts(listOf(shortcut)) }.getOrDefault(false)
        return if (updated) PinShortcutResult.UPDATED else PinShortcutResult.ALREADY_PINNED
    }
    val requested = runCatching { manager.requestPinShortcut(shortcut, null) }.getOrDefault(false)
    return if (requested) PinShortcutResult.REQUESTED else PinShortcutResult.UNSUPPORTED
}

/** 把头像裁成正方形并做成圆形图标，避免不同桌面显示成拉伸的方形。 */
private fun circularAvatar(source: Bitmap, size: Int = 256): Bitmap {
    val side = minOf(source.width, source.height)
    if (side <= 0) return source
    val square = Bitmap.createBitmap(
        source,
        (source.width - side) / 2,
        (source.height - side) / 2,
        side,
        side
    )
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    Canvas(output).drawCircle(size / 2f, size / 2f, size / 2f, paint)
    return output
}
