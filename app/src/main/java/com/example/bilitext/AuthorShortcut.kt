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
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import androidx.annotation.DrawableRes

internal const val EXTRA_AUTHOR_MID = "shortcut_author_mid"
internal const val EXTRA_AUTHOR_NAME = "shortcut_author_name"

internal data class AuthorShortcut(val mid: Long, val name: String)

/** 已固定到桌面的 UP 主快捷方式，用于设置页的图标管理。 */
internal data class PinnedAuthorShortcut(
    val id: String,
    val mid: Long,
    val label: String,
    val style: ShortcutIconStyle,
    val icon: Bitmap?
)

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
    val icon = shortcutIcon(activity, style, avatar)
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

/** 读取桌面上已固定的 UP 主快捷方式，供设置页管理图标。 */
internal fun loadPinnedAuthorShortcuts(context: Context): List<PinnedAuthorShortcut> {
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return emptyList()
    return manager.pinnedShortcuts
        .filter { it.id.startsWith("author_") }
        .mapNotNull { info ->
            val mid = info.id.removePrefix("author_").toLongOrNull() ?: return@mapNotNull null
            val label = info.longLabel?.toString().orEmpty().ifBlank { info.shortLabel?.toString().orEmpty() }
            PinnedAuthorShortcut(info.id, mid, label, loadShortcutIconStyle(context, mid), null)
        }
        .sortedBy { it.label }
}

/** 获取内置图标样式的预览位图；头像样式返回 null，由调用方按头像地址加载。 */
internal fun shortcutStyleBitmap(context: Context, style: ShortcutIconStyle): Bitmap? {
    if (style == ShortcutIconStyle.AVATAR) return null
    return runCatching {
        androidx.core.content.ContextCompat.getDrawable(context, style.iconRes)?.let { drawableToBitmap(it) }
    }.getOrNull()
}

/** 只更新已固定快捷方式的图标，保留原有名称和跳转目标。 */
internal fun updatePinnedAuthorShortcut(
    context: Context,
    shortcutId: String,
    style: ShortcutIconStyle,
    avatar: Bitmap? = null
): Boolean {
    if (style == ShortcutIconStyle.AVATAR && avatar == null) return false
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return false
    val existing = manager.pinnedShortcuts.firstOrNull { it.id == shortcutId } ?: return false
    val mid = shortcutId.removePrefix("author_").toLongOrNull() ?: return false
    val label = existing.longLabel?.toString().orEmpty()
        .ifBlank { existing.shortLabel?.toString().orEmpty() }
        .ifBlank { tr("UP 主主页") }
    val target = Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        putExtra(EXTRA_AUTHOR_MID, mid)
        putExtra(EXTRA_AUTHOR_NAME, label)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val updatedInfo = ShortcutInfo.Builder(context, shortcutId)
        .setShortLabel(existing.shortLabel ?: label.take(10))
        .setLongLabel(label)
        .setIcon(shortcutIcon(context, style, avatar))
        .setIntent(target)
        .build()
    return runCatching { manager.updateShortcuts(listOf(updatedInfo)) }.getOrDefault(false)
}

private fun shortcutIcon(context: Context, style: ShortcutIconStyle, avatar: Bitmap?): Icon =
    if (style == ShortcutIconStyle.AVATAR && avatar != null) {
        Icon.createWithBitmap(circularAvatar(avatar))
    } else {
        Icon.createWithResource(context, style.iconRes.takeIf { it != 0 } ?: R.drawable.ic_launcher)
    }

private fun drawableToBitmap(source: Drawable): Bitmap {
    val width = source.intrinsicWidth.takeIf { it > 0 } ?: 108
    val height = source.intrinsicHeight.takeIf { it > 0 } ?: 108
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    source.setBounds(0, 0, canvas.width, canvas.height)
    source.draw(canvas)
    return bitmap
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
