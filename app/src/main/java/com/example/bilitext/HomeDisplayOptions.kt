package com.example.bilitext

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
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
    val watchLater: Boolean = true,
    val recommend: Boolean = false,
    val covers: Boolean = false
) {
    /** 推荐视频与使用概览互斥，开启推荐时关闭统计、分类和稍后再看预览。 */
    fun normalized(): HomeDisplayOptions =
        if (recommend) copy(usage = false, categories = false, watchLater = false) else this
}

internal fun loadHomeDisplayOptions(context: Context): HomeDisplayOptions {
    val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    return HomeDisplayOptions(prefs.getBoolean("home_usage", true),
        prefs.getBoolean("home_categories", true), prefs.getBoolean("home_watch_later", true),
        prefs.getBoolean("home_recommend", false), prefs.getBoolean("show_covers", false)).normalized()
}

internal fun saveHomeDisplayOptions(context: Context, options: HomeDisplayOptions) {
    val saved = options.normalized()
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putBoolean("home_usage", saved.usage).putBoolean("home_categories", saved.categories)
        .putBoolean("home_watch_later", saved.watchLater).putBoolean("home_recommend", saved.recommend)
        .putBoolean("show_covers", saved.covers).apply()
}

@Composable
internal fun HomeDisplaySettings(options: HomeDisplayOptions, onChanged: (HomeDisplayOptions) -> Unit) {
    Column {
        Text("视频列表", color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("控制搜索结果、收藏、稍后再看和推荐列表的展示方式。",
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        HomeDisplaySwitch("显示视频封面", "在视频列表左侧显示封面图；关闭时保持纯文字列表。",
            options.covers) { onChanged(options.copy(covers = it).normalized()) }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(22.dp))
        Text("首屏显示", color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("分别选择要显示的内容。开启推荐视频会关闭使用统计、常看分类和稍后再看预览。",
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        HomeDisplaySwitch("推荐视频", "首页展示推荐视频，可随时换一批；开启后会关闭下面三项。",
            options.recommend) {
            onChanged(options.copy(recommend = it, usage = false, categories = false, watchLater = false).normalized())
        }
        HomeDisplaySwitch("使用统计", "应用使用时长和听音频时长", options.usage,
            enabled = !options.recommend) { onChanged(options.copy(usage = it).normalized()) }
        HomeDisplaySwitch("常看分类", "按实际观看时长排序的视频分类", options.categories,
            enabled = !options.recommend) { onChanged(options.copy(categories = it).normalized()) }
        HomeDisplaySwitch("稍后再看预览", "展示全部视频，可向下滚动查看", options.watchLater,
            enabled = !options.recommend) { onChanged(options.copy(watchLater = it).normalized()) }
        if (options.recommend) {
            Text("推荐视频开启时，使用统计、常看分类和稍后再看预览暂不显示；关闭推荐后可重新开启。",
                color = Signal, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun HomeDisplaySwitch(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChanged: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChanged)
        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) Ink else Dim, style = MaterialTheme.typography.titleMedium)
            Text(description, color = if (enabled) Muted else Dim, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
