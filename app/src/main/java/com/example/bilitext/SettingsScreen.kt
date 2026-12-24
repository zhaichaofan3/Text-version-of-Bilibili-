package com.example.bilitext

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private enum class SettingsPage(val title: String, val subtitle: String) {
    APPEARANCE("外观与语言", "主题、界面语言和应用图标"),
    HOME("首页与导航", "首屏内容、推荐来源和底部导航"),
    VIDEO_LIST("视频列表与快捷按钮", "封面显示和视频右侧的快捷操作"),
    PLAYBACK("播放设置", "默认画质和后台播放方式"),
    SHORTCUTS("桌面快捷方式", "管理已添加到桌面的 UP 主图标")
}

@Composable
internal fun SettingsScreen(
    theme: AppTheme,
    onThemeChanged: (AppTheme) -> Unit,
    homeDisplayOptions: HomeDisplayOptions,
    onHomeDisplayOptionsChanged: (HomeDisplayOptions) -> Unit,
    recommendationUpsCount: Int,
    onOpenRecommendationUps: () -> Unit,
    onOpenShortcutManager: () -> Unit,
    launcherIcon: LauncherIconStyle,
    onLauncherIconChanged: (LauncherIconStyle) -> Unit,
    continueVideoInBackground: Boolean,
    autoBackgroundAudio: Boolean,
    onAutoBackgroundAudioChanged: (Boolean) -> Unit,
    defaultQuality: Int,
    onDefaultQualityChanged: (Int) -> Unit,
    showPgcTab: Boolean,
    onShowPgcTabChanged: (Boolean) -> Unit,
    quickAction: QuickVideoAction,
    onQuickActionChanged: (QuickVideoAction) -> Unit,
    onBack: () -> Unit,
    onContinueVideoInBackgroundChanged: (Boolean) -> Unit
) {
    var pageKey by rememberSaveable { mutableStateOf("") }
    val page = SettingsPage.entries.firstOrNull { it.name == pageKey }
    BackHandler(enabled = page != null) { pageKey = "" }
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (page != null) pageKey = "" else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("返回"), tint = Ink)
            }
            Text(if (page == null) tr("设置") else tr(page.title), color = Ink, style = MaterialTheme.typography.titleMedium)
        }
        Divider(color = Line)
        when (page) {
            null -> SettingsHome { pageKey = it.name }
            SettingsPage.APPEARANCE -> AppearanceSettings(
                theme = theme,
                onThemeChanged = onThemeChanged,
                launcherIcon = launcherIcon,
                onLauncherIconChanged = onLauncherIconChanged
            )
            SettingsPage.HOME -> HomeNavigationSettings(
                options = homeDisplayOptions,
                onOptionsChanged = onHomeDisplayOptionsChanged,
                recommendationUpsCount = recommendationUpsCount,
                onOpenRecommendationUps = onOpenRecommendationUps,
                showPgcTab = showPgcTab,
                onShowPgcTabChanged = onShowPgcTabChanged
            )
            SettingsPage.VIDEO_LIST -> VideoListGroupSettings(
                options = homeDisplayOptions,
                onOptionsChanged = onHomeDisplayOptionsChanged,
                quickAction = quickAction,
                onQuickActionChanged = onQuickActionChanged
            )
            SettingsPage.PLAYBACK -> PlaybackSettings(
                defaultQuality = defaultQuality,
                onDefaultQualityChanged = onDefaultQualityChanged,
                autoBackgroundAudio = autoBackgroundAudio,
                onAutoBackgroundAudioChanged = onAutoBackgroundAudioChanged,
                continueVideoInBackground = continueVideoInBackground,
                onContinueVideoInBackgroundChanged = onContinueVideoInBackgroundChanged
            )
            SettingsPage.SHORTCUTS -> ShortcutSettings(onOpenShortcutManager = onOpenShortcutManager)
        }
    }
}

@Composable
private fun SettingsHome(onOpen: (SettingsPage) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(tr("按分类调整设置"), color = Ink, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(tr("外观、首页、视频列表、播放和桌面快捷方式分别放在独立页面。"), color = Muted,
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }
        items(SettingsPage.entries, key = { it.name }) { page ->
            Surface(color = Panel, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth().clickable { onOpen(page) }) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(page.title), color = Ink, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(3.dp))
                        Text(tr(page.subtitle), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Dim, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettings(
    theme: AppTheme,
    onThemeChanged: (AppTheme) -> Unit,
    launcherIcon: LauncherIconStyle,
    onLauncherIconChanged: (LauncherIconStyle) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize().selectableGroup(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
        item {
            Text(tr("颜色主题"), color = Signal, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
        }
        items(AppTheme.entries) { option ->
            Row(Modifier.fillMaxWidth().selectable(selected = theme == option,
                role = Role.RadioButton, onClick = { onThemeChanged(option) }).padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Surface(color = option.colors.canvas, shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, option.colors.line), modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(color = option.colors.signal, shape = RoundedCornerShape(50), modifier = Modifier.size(20.dp)) {}
                    }
                }
                Spacer(Modifier.width(14.dp))
                Text(tr(option.label), color = Ink, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                RadioButton(selected = theme == option, onClick = null)
            }
        }
        item {
            SectionDivider()
            Text(tr("界面语言"), color = Signal, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(tr("切换后整个应用界面立即使用所选语言。"),
                color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            AppLanguage.entries.forEach { option ->
                Row(Modifier.fillMaxWidth().selectable(selected = appLanguage == option,
                    role = Role.RadioButton, onClick = { setAppLanguage(context, option) })
                    .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(option.label, color = Ink, style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    RadioButton(selected = appLanguage == option, onClick = null)
                }
            }
            SectionDivider()
            LauncherIconSettings(launcherIcon, onLauncherIconChanged)
        }
    }
}

@Composable
private fun HomeNavigationSettings(
    options: HomeDisplayOptions,
    onOptionsChanged: (HomeDisplayOptions) -> Unit,
    recommendationUpsCount: Int,
    onOpenRecommendationUps: () -> Unit,
    showPgcTab: Boolean,
    onShowPgcTabChanged: (Boolean) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().selectableGroup(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
        item {
            HomeScreenSettings(options, recommendationUpsCount, onOpenRecommendationUps, onOptionsChanged)
        }
        item {
            SectionDivider()
            Text(tr("底部导航"), color = Signal, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("显示影视页"), color = Ink, style = MaterialTheme.typography.titleMedium)
                    Text(tr("在底部导航显示番剧和电影入口。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = showPgcTab, onCheckedChange = onShowPgcTabChanged)
            }
        }
    }
}

@Composable
private fun VideoListGroupSettings(
    options: HomeDisplayOptions,
    onOptionsChanged: (HomeDisplayOptions) -> Unit,
    quickAction: QuickVideoAction,
    onQuickActionChanged: (QuickVideoAction) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().selectableGroup(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
        item {
            VideoListSettings(options, onOptionsChanged)
        }
        item {
            SectionDivider()
            QuickActionSettings(quickAction, onQuickActionChanged)
        }
    }
}

@Composable
private fun PlaybackSettings(
    defaultQuality: Int,
    onDefaultQualityChanged: (Int) -> Unit,
    autoBackgroundAudio: Boolean,
    onAutoBackgroundAudioChanged: (Boolean) -> Unit,
    continueVideoInBackground: Boolean,
    onContinueVideoInBackgroundChanged: (Boolean) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)) {
        item {
            Text(tr("普通视频播放"), color = Signal, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(tr("默认播放画质"), color = Ink, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(tr("进入视频时使用该画质，可在播放器设置中临时调整；4K 需要账号和视频支持。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(playerQualities, key = { it.qn }) { option ->
                    OutlinedButton(
                        onClick = { onDefaultQualityChanged(option.qn) },
                        border = BorderStroke(1.dp, if (defaultQuality == option.qn) Signal else Line),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(tr(option.label), color = if (defaultQuality == option.qn) Signal else Muted,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("退到后台自动听视频"), color = Ink, style = MaterialTheme.typography.titleMedium)
                    Text(tr("切出应用或息屏时立即接续声音，只在后台播声音，不进入后台播放界面；返回应用会自动回到视频。需要选集、区间等请点详情页的“后台听视频”。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = autoBackgroundAudio, onCheckedChange = onAutoBackgroundAudioChanged)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("离开应用后继续播放"), color = Ink, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(5.dp))
                    Text(tr("普通视频进入后台时保持视频和声音播放；关闭后进入后台会暂停。"), color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = continueVideoInBackground, enabled = !autoBackgroundAudio,
                    onCheckedChange = onContinueVideoInBackgroundChanged)
            }
            if (autoBackgroundAudio) Text(tr("已启用自动听视频，上方选项优先于普通视频后台播放。"), color = Signal,
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ShortcutSettings(onOpenShortcutManager: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp)) {
        Text(tr("UP 主桌面图标"), color = Signal, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(tr("查看已添加到桌面的 UP 主，并更换快捷方式图标。"),
            color = Muted, style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.fillMaxWidth()
            .clickable(onClick = onOpenShortcutManager)
            .padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("管理桌面图标"), color = Ink, style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f))
            Text(tr("管理"), color = Signal, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Dim, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SectionDivider() {
    Spacer(Modifier.height(20.dp))
    Divider(color = Line)
    Spacer(Modifier.height(22.dp))
}
