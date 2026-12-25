# BiliText AI 交接说明

> 给下一个接手本项目的 AI／协作者。先读这一份，再按需读 `README.md`（用户文档）和 `CHANGELOG.md`（最近改动与验证记录）。
> 最后更新：2026-12-24。

## 1. 项目是什么

- 哔哩哔哩的“文字化”Android 客户端：搜索、推荐、收藏、稍后再看、关注、合集、观看历史、影视（番剧／电影）等以文字列表呈现，可选显示封面。
- 视频播放使用 B 站官方网页播放器（WebView iframe），音频使用 Media3 后台播放，支持下载缓存、后台小窗、区间循环、定时关闭。
- 单 Activity + Jetpack Compose，包名 `com.example.bilitext`，`minSdk 26`、`compileSdk/targetSdk 35`，版本 `0.1.0`。
- 不绕过大会员、版权、登录或地区限制；媒体 CDN 请求不携带登录 Cookie。接口字段由 B 站控制，可能随时变化。

## 2. 快速开始

### 环境

| 项 | 值 |
| --- | --- |
| Gradle Wrapper | 8.7 |
| Android Gradle Plugin | 8.5.2 |
| Kotlin | 1.9.24 |
| Compose BOM | 2024.09.03 |
| JDK | **17（必须）** |

本机（Windows）Android Studio 自带的 JBR 是 Java 25，Gradle 8.7 不兼容，会直接失败。构建前指定 IntelliJ 的 JDK 17：

```powershell
$env:JAVA_HOME="C:\Program Files\JetBrains\IntelliJ IDEA 2024.1.7\jbr"  # 17.0.12
cd "c:\Users\Administrator\Documents\ChatGPT\应用开发\BiliText"
powershell -ExecutionPolicy Bypass -File tools\verify.ps1
```

### 构建与验证

```powershell
gradlew.bat :app:assembleDebug          # 只构建
powershell -ExecutionPolicy Bypass -File tools\verify.ps1   # 构建 + Lint + 单元测试
```

- `tools/verify.ps1` 会为含中文的路径临时 `subst` 到 `Z:` 再运行，结束后删除盘符，因此报错路径会显示 `Z:\...`，属于正常现象。
- 通过标准：`BUILD SUCCESSFUL`，Lint 0 错误（仅有 2 条既有 JavaScript 警告），全部单元测试通过（当前 123 项）。
- APK：`app/build/outputs/apk/debug/app-debug.apk`；本地副本 `dist/BiliText-debug.apk`（不入库）。
- CI：`.github/workflows/android.yml`，Ubuntu + JDK 17，执行 `assembleDebug + lintDebug + testDebugUnitTest`。

## 3. 代码地图

源码全部在 `app/src/main/java/com/example/bilitext/`。行号会随改动漂移，建议按函数名／关键字搜索。

| 文件 | 职责 |
| --- | --- |
| `MainActivity.kt`（约 3840 行） | 单 Activity、全部页面与全局状态、WebView 播放器、`BiliApi`、偏好读写辅助 |
| `AppNavigation.kt` | `Screen` 枚举、`VideoItem`、`NavigationEntry`、页面栈 `AppNavigation`（Serializable） |
| `AudioPlaybackService.kt` | Media3 `MediaSessionService` + ExoPlayer，通知栏／锁屏、定时、循环、区间、队列恢复 |
| `AudioUrlCache.kt` / `LightHandoffRestore.kt` | 音频地址内存预取（30 分钟）与轻量后台声音回前台时交还视频进度 |
| `AudioQueue.kt` | 音频条目、内部地址 `bilitext://audio/<bvid>/<page>`、队列计划与持久化 |
| `AudioQueueUi.kt` | 播放列表面板、可拖动完整小窗、最小化圆球、`clampMiniPosition` |
| `MiniPlayerOverlay.kt` | 悬浮小窗的拖动与位置状态：拖动只更新布局，松手后回调页面保存 |
| `AudioRangeLoop.kt` / `AudioRepeatUi.kt` / `AudioSpeedButton.kt` | 区间循环规则、循环菜单、倍速菜单 |
| `VideoBackgroundHandoff.kt` | 视频切出／息屏时自动转为后台音频 |
| `PgcScreens.kt` | 影视首页、番剧／电影卡片、搜索、详情与选集 |
| `HistoryScreen.kt` / `FollowingScreen.kt` / `CollectionScreen.kt` | 观看历史、关注列表（含搜索与置顶）、合集／系列 |
| `FollowingPins.kt` | 关注列表置顶 UP 的本地存储（`following_pins`，按账号 UID 分开）、合并排序与搜索匹配 |
| `RecommendationFeed.kt` / `RecommendationFeeds.kt` / `RecommendationSelection*.kt` | 首页推荐、来源合并、指定 UP |
| `UsageDashboard.kt` / `UsageStatsStore.kt` / `UsagePeriods.kt` | 首屏使用概览、本地按天统计与日／周／月／季周期汇总 |
| `HomePins.kt` / `VideoActionMenu.kt` | 放到首页的自选视频存储（`home_pins`），以及旧版长按菜单组件 |
| `VideoActions.kt` | 视频列表共享操作状态 `VideoActionState`、右侧扩展／快捷按钮 `VideoRowActionButtons`、完整菜单对话框 `VideoActionDialogHost`、设置项 `QuickActionSettings`；`QuickVideoAction` 保存在 `appearance` 的 `quick_video_action` |
| `DownloadStore.kt` / `MediaDownloadWorker.kt` / `DownloadScreens.kt` | 下载索引、WorkManager 合成 MP4/M4A、缓存页与另存为 |
| `LoginWebScreen.kt` / `LoginPolicy.kt` / `LoginSessionValidator.kt` | 官方网页登录、跳转策略、会话校验 |
| `AuthorShortcut.kt` / `AuthorShortcutUi.kt` | UP 主桌面快捷方式：图标样式、头像裁切、固定与更新、图标选择框 |
| `ShortcutManagerScreen.kt` | 设置中的桌面图标管理页，以及独立的 `ShortcutManagerRoute` 状态与更新逻辑 |
| `res/drawable/shortcut_icon_*.xml` | 六种内置快捷方式图标（播放／星星／爱心／闪电／书签／音乐） |
| `AppTheme.kt` / `AppLanguage.kt` / `LauncherIcon.kt` / `HomeDisplayOptions.kt` | 主题、语言、桌面图标、首屏显示选项 |
| `SettingsScreen.kt` | 分类设置页：设置首页与五个二级页面（外观与语言、首页与导航、视频列表与快捷按钮、播放设置、桌面快捷方式） |
| `EnglishStrings*.kt` | 中文到英文的文案映射，按模块拆分后汇总到 `EnglishStrings.kt` |
| `PlayerScripts.kt` / `PlaybackPolicy.kt` / `WbiSigner.kt` | 播放器注入脚本、媒体地址校验、WBI 签名 |
| `app/src/test/java/com/example/bilitext/*Test.kt` | 纯 JVM 单元测试（JUnit 4，无 Robolectric／Mockito） |

### `MainActivity.kt` 内部定位

| 位置（约） | 内容 |
| --- | --- |
| 342 | `BiliTextApp`：导航、Cookie、搜索／推荐／历史／PGC／关注／下载等页面状态，音频小窗状态 |
| 1314 | `AppScaffold`：根页面切换与底部导航 |
| 1516 / 1802 / 1894 | `SearchScreen` / `ProfileScreen` / `SettingsScreen` |
| 2086 / 2387 / 2628 / 2792 | `DetailScreen` / `PgcPlayerScreen` / `AudioPlayerScreen` / `OfficialVideoPlayer` |
| 3088 | `BiliApi`：所有 B 站 HTTP 接口（search、recommend、pgc、pages、playback、audioUrl、history、profile 等） |
| 3859 | `startBackgroundPlayback`：通过 `AudioQueueStore.request` + 服务 Intent 启动后台音频 |

## 4. 架构与关键数据流

### 导航

- 没有使用 Navigation 库。`AppNavigation` 是 `Serializable` 的页面栈，用 `rememberSaveable` 保存，进程重建后可恢复。
- 每个 `NavigationEntry` 有唯一 `key`，配合 `stateHolder.SaveableStateProvider(key)` 保存每页滚动位置和输入内容。
- 根页面只有 `SEARCH`、`PROFILE`、`PGC_HOME`；`back()` 会处理“听视频页返回详情”的续播，`navigateRoot()` 重置栈。
- 新增页面要同步：`Screen` 枚举、`NavigationEntry` 参数、`AppNavigation.push`、`BiliTextApp` 的 `when (screen)`、返回／标题逻辑。

### 视频播放

- 详情页把官方播放器 iframe 放进 `SafeWebView`：`https://player.bilibili.com/player.html?bvid=...&page=...`，影视使用 `ep_id`／`cid`。
- `PlayerScripts` 注入手势、画质、倍速、字幕、弹幕透明度和画面比例；页面通过 `postMessage` 回传错误和状态。
- 切换画质／分集前先用 `readPlayerSnapshot` / `readPlayerPosition` 读取当前位置；`SafeWebView.released` 用于防止页面销毁后继续执行 JS。
- 竖向视频按竖屏比例显示，全屏保持竖屏；横向视频全屏为横屏。

### 后台音频

- 队列条目地址是内部 scheme `bilitext://audio/<bvid>/<page>`，不含真实 CDN 地址。
- `AudioPlaybackService` 用 `ResolvingDataSource` 解析：优先 `DownloadStore` 缓存文件，其次 `AudioUrlCache` 的内存预取，最后调用 `BiliApi.audioUrl`；请求头带 `Referer`／`Origin` 和非浏览器 UA。
- 自动切出与手动“后台听视频”区分：自动切出只启动声音并把 `lightHandoff` 设为 true，不跳转 `AUDIO_PLAYER`、不显示小窗；返回前台由 `LightHandoffRestoreEffect` 把进度写入 `audioResume` 并停止音频。手动按钮才进入完整后台播放页（选集、队列、区间、定时）。
- 详情页在播放期间调用 `BiliApi.audioUrl` 预取当前分集地址到 `AudioUrlCache`（30 分钟），避免切出瞬间等待接口；手动按钮复用已加载分集，省去分集请求。
- 启动流程：`AudioQueueStore.request()` 把队列写入 `filesDir/audio-request.json`（AtomicFile），Intent 只带 token；服务用 `takeRequest` 取队列。这样避免跨进程传递大对象。
- 服务动作：`ACTION_PLAY`、`ACTION_APPEND`、`ACTION_STOP`、`ACTION_ARM/DISARM_HANDOFF`、`ACTION_SET_TIMER`、`ACTION_SET_REPEAT`、`ACTION_SET_RANGE`、`ACTION_CLEAR_RANGE`。
- 手动关闭必须同时：`controller.stop() + clearMediaItems()`，并发送 `ACTION_STOP`（服务内部停止、清队列、停前台）。只发其中一个会出现“小窗关了但音频还在”或“音频停了但小窗还在”。
- 小窗：`LightAudioPolicy.shouldShowMiniPlayer` 决定是否显示（有音频、不在 `AUDIO_PLAYER`、且不是轻量自动会话）。`MiniPlayerOverlay` 自己持有像素位置，用 `Modifier.offset { }` 在布局阶段更新，松手后才把坐标回传给 `BiliTextApp`；因此拖动不会重组整页。`clampMiniPosition` 限制在可视区域；`playInBackground`／`stopBackgroundAudio` 会重置最小化状态。
- 息屏切后台：`MainActivity` 注册 `ACTION_SCREEN_OFF`，在 Activity 暂停前主动触发 `VideoBackgroundHandoff`；它每秒采样一次播放状态，WebView 被系统挂起时用最近 2.5 秒的缓存兜底，并通过暂停时长（≤1.2 秒）区分系统暂停与手动暂停。
- 网络缓存：`BiliApi` 对视频详情缓存 60 秒、分集 5 分钟、评论 60 秒、WBI 密钥 10 分钟；同一视频的并发详情请求会用 `viewLocks` 合并。登录／退出调用 `clearCache()`。评论“重试”通过 `force = true` 绕过缓存。

### 登录

- 登录走 B 站官方网页（`LoginWebScreen`），Cookie 保存在 `SharedPreferences("bili_text")` 的 `cookie`。
- 退出账号会清理本地会话和 WebView 数据；媒体 CDN 请求不带 Cookie。
- 需要登录的页面：个人资料、收藏、稍后再看、关注、观看历史、关注动态；指定 UP 推荐可用公开接口。

## 5. 本地数据

| 存储 | 内容 |
| --- | --- |
| `SharedPreferences("bili_text")` | Cookie、是否继续后台视频、默认画质、是否显示影视页、自动转后台音频 |
| `SharedPreferences("appearance")` | 颜色主题、界面语言、桌面图标、首屏显示选项（统计／分类／稍后再看／推荐／封面／推荐来源／放到首页开关）、视频快捷按钮 `quick_video_action`（`pin`／`watch_later`／`favourite`） |
| `SharedPreferences("audio_queue")` | 后台音频队列 JSON：分集、索引、进度、倍速、循环、区间 |
| `SharedPreferences("video_pages")` | 每个 bvid 上次观看的分集 |
| `SharedPreferences("usage_statistics")` | 累计使用／听音频（`usage_ms`／`audio_ms`）、分类统计，以及按天 key `day_yyyy-MM-dd`（使用、音频、24 小时分布、分类，保留 400 天）；`schema=2` |
| `SharedPreferences("home_pins")` | 用户放到首页的自选视频 JSON 数组（最多 20 个），升级保留 |
| `SharedPreferences("downloads")` | 下载任务与完成文件索引 |
| 应用内部文件 | 下载的 MP4/M4A、封面缓存、`audio-request.json` |

没有 Room／数据库；都是 SharedPreferences + 文件。卸载应用会清除全部缓存，用户可用“另存为”导出。

## 6. 编码约定

- **文案**：所有界面文字必须走 `tr("中文", ...)`，并在 `EnglishStrings*.kt` 补英文映射；未映射时回退中文。音频通知文案用 `trIn(context, "中文")`。
- **语言**：对话、注释、文档用中文；代码标识符用英文；不要给未改动的代码补注释。
- **纯逻辑**：边界计算、解析、校验抽成 `internal` 纯函数，并在 `app/src/test/` 加 JUnit 4 测试。现有测试是纯 JVM，不依赖 Android 框架。
- **Compose**：颜色使用主题里的 `Signal`／`Ink`／`Muted`／`Line`／`PanelRaised` 等，不硬编码；图标用 `material-icons-extended`。
- **依赖**：不随意新增依赖或升级 AGP／Kotlin／Compose；优先沿用现有 API 和风格。
- **Media3**：`MainActivity` 与 `AudioPlaybackService` 文件级 `@OptIn(UnstableApi::class)`；不要移除。
- **Android 15 前台服务**：`ACTION_PLAY` 必须先 `startForegroundCompat` 再 `play()`，否则后台起播会被系统拒绝，不要调整顺序。
- **改动范围**：只做用户要求的事，保留工作区里其他未完成修改。

## 7. 验证流程

### 自动检查

```powershell
$env:JAVA_HOME="C:\Program Files\JetBrains\IntelliJ IDEA 2024.1.7\jbr"
powershell -ExecutionPolicy Bypass -File tools\verify.ps1
```

预期：构建成功、Lint 0 错误、123 项测试 0 失败。新增纯逻辑时同步补测试，并更新 CHANGELOG 里的测试数量。

### 本地模拟器

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd BiliText_API35   # 可在后台运行
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n com.example.bilitext/.MainActivity
```

- 首次启动需要允许通知权限，后台播放的通知栏／锁屏控制才会出现。
- 用 `am start -n ...` 直接打开主界面；`monkey -p` 可能落到 `LauncherInk` 别名，行为不完全一致。
- 截图：`adb shell screencap -p /sdcard/s.png` 再 `adb pull`。AVD 实际分辨率是 **1080x1920、density 420**；如果查看工具把图片缩成 576x1024，换算点击坐标要乘以 **1.875**（例如截图 `(240,160)` → `adb input tap 450 300`）。
- `uiautomator dump` 偶发拿不到根节点或 ANR，优先用截图判断状态。
- 想快速出现后台小窗：设置 → 首屏显示 → 开启“推荐视频”（会关闭统计等卡片）→ 回搜索页打开第一条推荐 → 详情页点“后台听视频” → 返回。验证完把推荐开关恢复为关闭。
- B 站搜索接口经常返回 **412 限流**，不要用搜索作为冒烟测试的前提；推荐流、PGC 列表通常可用。
- 崩溃日志：`adb logcat -d | Select-String "FATAL|AndroidRuntime"`。

## 8. Git 工作流

- 仓库：`https://github.com/zhaichaofan3/Text-version-of-Bilibili-`，远程 `origin`，分支 `main`。
- 用户已长期授权：每次修改完成并验证后，直接提交并推送，无需再次询问。
- 提交前检查 `git status`，只包含本次任务的改动；`dist/`、`local-artifacts/`、`local.properties`、`build/`、`.gradle/` 不入库。
- 提交信息用简洁英文，例如 `Add drag and minimize support to background mini player`。
- 推送后核对 `git rev-parse HEAD` 与 `git rev-parse origin/main` 一致；若网络失败可重试，仍失败则在回复中说明未上传原因。
- 纯文档改动只需检查 diff；代码改动必须跑 `tools/verify.ps1`。

## 9. 已知坑与注意事项

- **搜索 412**：`BiliApi.search` 会被限流，错误会显示“网络请求失败（412）”。不是代码回归。
- **官方播放器限制**：大会员、4K、地区限制由 B 站官方 iframe 决定，应用只做承载，不要尝试绕过。
- **影视播放参数**：`player.bilibili.com/player.html` 只识别 `episodeId`／`seasonId`，不识别旧参数 `ep_id`；移动端 UA 还会跳转到 `www.bilibili.com/blackboard/webplayer/mbplayer.html`，同样只认 `episodeId`。影视地址统一用 `pgcPlayerUrl(episodeId, cid, seasonId, common)` 生成，否则播放器会显示“无法播放”。
- **`MainActivity.kt` 很大**：编辑时用唯一上下文定位，避免大范围替换；新增功能优先放独立文件。`BiliTextApp` 已经接近方法体上限，新增较多状态和对话框时要拆成独立的 `@Composable` 路由函数，否则可能在运行时触发 `VerifyError: Verifier rejected class MainActivityKt`（编译仍会通过）。
- **小窗坐标是像素**：拖动时坐标由 `MiniPlayerOverlay` 本地持有，松手才写回 `BiliTextApp` 的 `miniX`／`miniY`（`rememberSaveable`）；旋转或尺寸变化由 `clampMiniPosition` 重新限制。根页面底部额外预留 78dp，其他页面 12dp，避免压住底部导航。
- **拖动与点击**：`detectDragGestures` 只在拖动时消费事件，卡片内按钮的点击仍可用；改动小窗时不要在主卡片上包一层拦截所有事件的 `clickable`。
- **音频服务与小窗不同步**：关闭／续播要同时处理 MediaController 和服务 Intent，见第 4 节。
- **WebView 息屏**：不要只依赖 `Activity.onPause` 触发后台音频，系统可能先把 WebView 暂停；`ACTION_SCREEN_OFF` 广播和最近播放缓存不要删，否则息屏时会被判定为“未播放”而直接停下。
- **JDK**：Android Studio JBR（Java 25）会让 Gradle 8.7 失败；始终用 JDK 17。
- **非 ASCII 路径**：`verify.ps1` 用 `subst Z:` 规避 Gradle 测试 worker 的中文路径问题；脱离脚本直接跑测试可能失败。

## 10. 当前状态与接续方式

- 最新提交用 `git log -1 --oneline` 查看；当前工作区干净，本地与远端一致。
- 已实现：搜索／推荐／关注／合集／历史／影视（PGC）／收藏／稍后再看／下载与离线播放（下载缓存可放到首页）／后台音频与播放列表／区间循环／多集记忆／分享／双语／主题／桌面图标／后台小窗（可拖动、可最小化、关闭、回到视频）／UP 主桌面快捷方式（可选内置图标或头像，设置中可统一管理）／使用统计（日／周／月／季、趋势与分类图表、本机按天存档升级保留）／视频列表右侧扩展与快捷按钮（所有列表共用 `VideoActionState`，快捷操作可在设置中选择）／设置分类二级菜单。
- 详细功能与操作说明见 `README.md`；每轮改动、验证方式和实测结论见 `CHANGELOG.md` 顶部。
- 接到新需求时的固定流程：读相关文件与 README 对应章节 → 实现 → 补纯逻辑测试 → `tools/verify.ps1` → 模拟器实测并截图确认 → 更新 README／CHANGELOG → 复制 APK 到 `dist/` → 提交推送并核对远端。
- 可选的技术改进（未被要求，不要主动做）：拆分过大的 `MainActivity.kt`、增加 Compose UI 测试、为搜索 412 增加更友好的重试／提示。


