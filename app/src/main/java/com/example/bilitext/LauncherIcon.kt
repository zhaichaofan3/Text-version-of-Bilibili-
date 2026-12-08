package com.example.bilitext

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** 桌面图标样式，每个样式对应 AndroidManifest 中的一个 activity-alias。 */
internal enum class LauncherIconStyle(
    val key: String,
    val label: String,
    val description: String,
    val aliasClassName: String,
    @DrawableRes val backgroundRes: Int,
    @DrawableRes val foregroundRes: Int
) {
    INK(
        "ink", "墨夜金", "黑金质感", "com.example.bilitext.LauncherInk",
        R.drawable.ic_launcher_bg_ink, R.drawable.ic_launcher_fg_ink
    ),
    SKY(
        "sky", "晴空蓝", "清爽蓝色", "com.example.bilitext.LauncherSky",
        R.drawable.ic_launcher_bg_sky, R.drawable.ic_launcher_fg_sky
    ),
    SAKURA(
        "sakura", "樱粉", "哔哩粉色", "com.example.bilitext.LauncherSakura",
        R.drawable.ic_launcher_bg_sakura, R.drawable.ic_launcher_fg_sakura
    ),
    MINT(
        "mint", "薄荷绿", "清新绿色", "com.example.bilitext.LauncherMint",
        R.drawable.ic_launcher_bg_mint, R.drawable.ic_launcher_fg_mint
    ),
    VIOLET(
        "violet", "紫罗兰", "柔和紫色", "com.example.bilitext.LauncherViolet",
        R.drawable.ic_launcher_bg_violet, R.drawable.ic_launcher_fg_violet
    );

    companion object {
        const val PREFS_KEY = "launcher_icon"

        fun fromKey(key: String?): LauncherIconStyle =
            LauncherIconStyle.entries.firstOrNull { it.key == key } ?: INK
    }
}

internal fun loadLauncherIconStyle(context: Context): LauncherIconStyle {
    val key = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
        .getString(LauncherIconStyle.PREFS_KEY, null)
    return LauncherIconStyle.fromKey(key)
}

internal fun saveLauncherIconStyle(context: Context, style: LauncherIconStyle) {
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putString(LauncherIconStyle.PREFS_KEY, style.key).apply()
}

/** 启用目标样式对应的入口，并禁用其他入口；只会在状态确实不一致时调用系统接口。 */
internal fun applyLauncherIcon(context: Context, style: LauncherIconStyle) {
    val manager = context.packageManager
    val components = LauncherIconStyle.entries.associateWith {
        ComponentName(context.packageName, it.aliasClassName)
    }
    val targetEnabled = manager.getComponentEnabledSetting(components.getValue(style)) ==
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    val othersDisabled = LauncherIconStyle.entries.filter { it != style }.all { option ->
        manager.getComponentEnabledSetting(components.getValue(option)) ==
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }
    if (targetEnabled && othersDisabled) return

    runCatching {
        // 先启用目标入口，避免短暂出现没有可用桌面入口的瞬间。
        manager.setComponentEnabledSetting(
            components.getValue(style), PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        LauncherIconStyle.entries.filter { it != style }.forEach { option ->
            val component = components.getValue(option)
            if (manager.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                manager.setComponentEnabledSetting(
                    component, PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}

@Composable
internal fun LauncherIconSettings(
    selected: LauncherIconStyle,
    onSelect: (LauncherIconStyle) -> Unit
) {
    Column {
        Text(tr("应用图标"), color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(tr("选择桌面上的图标样式，返回桌面后生效；部分桌面可能需要几秒才会刷新。"),
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(LauncherIconStyle.entries, key = { it.key }) { option ->
                val active = option == selected
                Column(
                    Modifier.width(84.dp)
                        .selectable(selected = active, role = Role.RadioButton,
                            onClick = { if (!active) onSelect(option) })
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) Signal else Line,
                                shape = RoundedCornerShape(18.dp)
                            )
                    ) {
                        Image(painterResource(option.backgroundRes), contentDescription = null,
                            modifier = Modifier.fillMaxSize())
                        Image(painterResource(option.foregroundRes), contentDescription = null,
                            modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(tr(option.label), color = if (active) Ink else Muted,
                        style = MaterialTheme.typography.labelMedium)
                    Text(if (active) tr("使用中") else tr(option.description),
                        color = if (active) Signal else Muted,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
