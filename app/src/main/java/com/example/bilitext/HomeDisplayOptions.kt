package com.example.bilitext

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal data class HomeDisplayOptions(
    val usage: Boolean = true,
    val categories: Boolean = true,
    val watchLater: Boolean = true
)

internal fun loadHomeDisplayOptions(context: Context): HomeDisplayOptions {
    val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    return HomeDisplayOptions(prefs.getBoolean("home_usage", true),
        prefs.getBoolean("home_categories", true), prefs.getBoolean("home_watch_later", true))
}

internal fun saveHomeDisplayOptions(context: Context, options: HomeDisplayOptions) {
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putBoolean("home_usage", options.usage).putBoolean("home_categories", options.categories)
        .putBoolean("home_watch_later", options.watchLater).apply()
}

@Composable
internal fun HomeDisplaySettings(options: HomeDisplayOptions, onChanged: (HomeDisplayOptions) -> Unit) {
    Column {
        Text("首屏显示", color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("分别选择要显示的内容，也可以全部隐藏。隐藏不会清除统计数据或稍后再看列表。",
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        HomeDisplaySwitch("使用统计", "应用使用时长和听音频时长", options.usage) { onChanged(options.copy(usage = it)) }
        HomeDisplaySwitch("常看分类", "按实际观看时长排序的视频分类", options.categories) { onChanged(options.copy(categories = it)) }
        HomeDisplaySwitch("稍后再看预览", "展示全部视频，可向下滚动查看", options.watchLater) { onChanged(options.copy(watchLater = it)) }
    }
}

@Composable
private fun HomeDisplaySwitch(title: String, description: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChanged)
        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, style = MaterialTheme.typography.titleMedium)
            Text(description, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
