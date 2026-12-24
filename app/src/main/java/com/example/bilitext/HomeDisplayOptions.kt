package com.example.bilitext

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal object RecommendationSource {
    const val ALL = "all"
    const val FOLLOWING = "following"
    const val SELECTED = "selected"

    private val values = listOf(ALL, FOLLOWING, SELECTED)

    fun normalize(value: String?): String = value?.takeIf { it in values } ?: ALL
}

internal data class HomeDisplayOptions(
    val usage: Boolean = true,
    val categories: Boolean = true,
    val watchLater: Boolean = true,
    val recommend: Boolean = false,
    val covers: Boolean = false,
    val recommendSource: String = RecommendationSource.ALL,
    val pinned: Boolean = true
) {
    /** 推荐视频与使用概览互斥，开启推荐时关闭统计、分类、稍后再看和放到首页的预览。 */
    fun normalized(): HomeDisplayOptions =
        if (recommend) copy(usage = false, categories = false, watchLater = false, pinned = false) else this
}

internal fun loadHomeDisplayOptions(context: Context): HomeDisplayOptions {
    val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    return HomeDisplayOptions(
        usage = prefs.getBoolean("home_usage", true),
        categories = prefs.getBoolean("home_categories", true),
        watchLater = prefs.getBoolean("home_watch_later", true),
        recommend = prefs.getBoolean("home_recommend", false),
        covers = prefs.getBoolean("show_covers", false),
        recommendSource = RecommendationSource.normalize(prefs.getString("recommend_source", null)),
        pinned = prefs.getBoolean("home_pinned", true)
    ).normalized()
}

internal fun saveHomeDisplayOptions(context: Context, options: HomeDisplayOptions) {
    val saved = options.normalized()
    context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
        .putBoolean("home_usage", saved.usage).putBoolean("home_categories", saved.categories)
        .putBoolean("home_watch_later", saved.watchLater).putBoolean("home_recommend", saved.recommend)
        .putBoolean("home_pinned", saved.pinned)
        .putBoolean("show_covers", saved.covers).putString("recommend_source", saved.recommendSource).apply()
}

@Composable
internal fun HomeDisplaySettings(
    options: HomeDisplayOptions,
    selectedRecommendationCount: Int,
    onOpenRecommendationUps: () -> Unit,
    onChanged: (HomeDisplayOptions) -> Unit,
    quickAction: QuickVideoAction,
    onQuickActionChanged: (QuickVideoAction) -> Unit
) {
    Column {
        Text(tr("视频列表"), color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(tr("控制搜索结果、收藏、稍后再看和推荐列表的展示方式。"),
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        HomeDisplaySwitch(tr("显示视频封面"), tr("在视频列表左侧显示封面图；关闭时保持纯文字列表。"),
            options.covers) { onChanged(options.copy(covers = it).normalized()) }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(22.dp))
        Text(tr("首屏显示"), color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(tr("分别选择要显示的内容。开启推荐视频会关闭使用统计、常看分类、稍后再看和放到首页的预览。"),
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        HomeDisplaySwitch(tr("推荐视频"), tr("首页展示推荐视频，可随时换一批；开启后会关闭下面三项。"),
            options.recommend) {
            onChanged(options.copy(recommend = it, usage = false, categories = false, watchLater = false).normalized())
        }
        HomeDisplaySwitch(tr("使用统计"), tr("应用使用时长和听音频时长"), options.usage,
            enabled = !options.recommend) { onChanged(options.copy(usage = it).normalized()) }
        HomeDisplaySwitch(tr("常看分类"), tr("按实际观看时长排序的视频分类"), options.categories,
            enabled = !options.recommend) { onChanged(options.copy(categories = it).normalized()) }
        HomeDisplaySwitch(tr("稍后再看预览"), tr("每次展示 4 个，点“下一批”继续；点右侧按钮可移出"), options.watchLater,
            enabled = !options.recommend) { onChanged(options.copy(watchLater = it).normalized()) }
        HomeDisplaySwitch(tr("放到首页的视频"), tr("用视频右侧的快捷或扩展按钮放到首页，最多 20 个"), options.pinned,
            enabled = !options.recommend) { onChanged(options.copy(pinned = it).normalized()) }
        if (options.recommend) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Line)
            Spacer(Modifier.height(16.dp))
            Text(tr("推荐来源"), color = Ink, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(tr("关注和指定 UP 需要登录账号。"), color = Dim, style = MaterialTheme.typography.labelMedium)
            SourceOption(tr("综合推荐"), tr("使用 B 站个性化推荐，接口异常时回退到热门"), options.recommendSource == RecommendationSource.ALL) {
                onChanged(options.copy(recommendSource = RecommendationSource.ALL))
            }
            SourceOption(tr("只看关注"), tr("只展示我关注的 UP 主的最近投稿"), options.recommendSource == RecommendationSource.FOLLOWING) {
                onChanged(options.copy(recommendSource = RecommendationSource.FOLLOWING))
            }
            SourceOption(tr("指定 UP"), tr("只展示我选择的几个 UP 主的视频"), options.recommendSource == RecommendationSource.SELECTED) {
                onChanged(options.copy(recommendSource = RecommendationSource.SELECTED))
            }
            if (options.recommendSource == RecommendationSource.SELECTED) {
                Row(Modifier.fillMaxWidth().clickable(onClick = onOpenRecommendationUps).padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("选择 UP 主"), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Text(if (selectedRecommendationCount > 0) tr("已选择 %d 个（最多 20 个）", selectedRecommendationCount)
                        else tr("尚未选择，点此添加"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(tr("修改"), color = Signal, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(tr("推荐视频开启时，使用统计、常看分类和稍后再看预览暂不显示；关闭推荐后可重新开启。"),
                color = Signal, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = Line)
        Spacer(Modifier.height(22.dp))
        QuickActionSettings(quickAction, onQuickActionChanged)
    }
}

@Composable
private fun SourceOption(title: String, description: String, selected: Boolean, onSelect: () -> Unit) {
    Row(Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
        .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (selected) Ink else Muted, style = MaterialTheme.typography.titleMedium)
            Text(description, color = Dim, style = MaterialTheme.typography.bodyMedium)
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
