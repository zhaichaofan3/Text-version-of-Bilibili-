# 哔哩文字

哔哩文字是一个 Android 文字化哔哩哔哩客户端。搜索、收藏、稍后再看和 UP 主视频列表默认只展示文字信息，可在设置中开启封面图，进入详情后使用 B 站官方播放器播放视频。

## 功能

- 搜索视频，支持分页加载
- 搜索首屏展示本机使用时长、听音频时长、最常观看分类和稍后再看预览；也可切换为推荐视频列表并随时换一批
- 首页推荐可选择“综合推荐”“只看关注”或“指定 UP”；指定模式可在关注列表中多选 UP 主（最多 20 个）
- UP 主视频页右上角可请求添加到桌面，快捷方式直接打开该 UP 主的应用内主页
- 设置可开启视频封面，封面使用内存和磁盘缓存，不随源码打包图片
- 视频详情支持官方播放器、全屏、弹幕、清晰度、倍速和多分集切换；横向视频全屏为横屏，竖向视频使用竖向播放区域和竖屏全屏
- 视频详情可分享视频标题和哔哩哔哩链接，通过系统分享面板发送到其他应用
- 播放器设置支持 360P 到 1080P 画质档位、0.5x 到 2x 倍速、字幕开关和弹幕透明度
- 视频画面支持双击快进/快退 10 秒，长按临时 2 倍速，松手恢复当前倍速
- 评论从 B 站接口加载
- 点击 UP 主查看其视频，支持接口搜索和分页
- 个人页“我的关注”可浏览关注的 UP 主；进入某位 UP 后可查看其“合集和系列”，并进入合集查看其中的视频
- 个人页“观看历史”读取账号观看记录，显示观看进度和最近观看时间，点击从上次进度续播，支持分页加载和按标题／UP 主搜索
- 个人资料、收藏夹选择与分页、稍后再看；详情页可选择收藏夹并保存收藏
- Media3 后台听视频，支持通知栏、锁屏、播放控制、0.5～2 倍速、单曲循环、列表循环和定时关闭
- 音频循环菜单支持区间循环，可输入 `50:33–60:44` 等起止时间，或用当前位置设置起点／终点，支持后台与离线播放
- 后台音频默认按当前视频的分集顺序续播；播放列表显示当前、之前及接下来的分集，支持点选、上一集／下一集，并保存队列和进度
- 详情页可下载当前分集的视频（含声音的 MP4）或仅下载音频（M4A）；个人页“下载缓存”支持离线播放、取消、失败重试和删除
- 下载完成后可“另存为”到手机选择的目录；缓存音频和已缓存视频的音轨均可用于后台听视频
- 设置普通视频进入后台后是否继续播放，也可开启切出应用／息屏时自动转为后台音频
- 个人页设置可切换原色深黑、雾白天蓝、樱花浅粉、清新薄荷、浅紫罗兰、深夜青六套颜色主题，自动保存选择
- 设置可选择墨夜金、晴空蓝、樱粉、薄荷绿、紫罗兰五套桌面图标，选择保存在本机
- 设置可在中文和 English 之间切换应用界面，选择保存在本机，切换即时生效
- 视频与音频切换保留分集、进度和倍速，搜索及个人页提供音频快捷控制
- 进程重启后保留页面和视频信息，音频停止时可重新获取播放地址继续播放
- 官方网页登录；退出账号清理本地会话和网页数据，媒体请求不携带登录 Cookie

## 构建

使用 Android Studio 打开项目，安装 Android SDK 35。项目包含 Gradle Wrapper：

```text
gradlew.bat :app:assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

项目独立保存在 `BiliText` 文件夹，构建和 Git 命令均从此目录执行。本地另存的 APK 位于 `dist/BiliText-debug.apk`，历史截图和调试数据位于 `local-artifacts/`，这些本地文件不随源码提交。

Windows 完整验证（构建、Lint、单元测试）：

```powershell
.\tools\verify.ps1
```

脚本为中文路径创建临时盘符，验证结束后自动移除。CI 也运行这三项检查。

## 下载与离线播放

在详情页选中分集，点击“下载当前分集”，选择视频或仅音频。下载任务由 WorkManager 保存，有网络时在前台通知中显示进度，临时网络故障会重试并校验断点范围。视频的画面和声音合成为一个 MP4；仅音频生成 M4A。实际可下载内容由当前账号的接口权限决定。

在“个人 → 下载缓存”可查看进度和已完成文件。视频可看画面或只听声音，音频可后台播放；本地音频会优先读取缓存。由详情页启动音频时，队列包含该视频的全部分集，从当前集接着播放后续集；由缓存页启动时，队列只包含该视频已缓存的分集，按原始分集编号播放。

缓存保存在应用内部，卸载应用会清除。需要长期保存或交给其他播放器时，请点击“另存为”，在系统文件选择器中指定位置，不需要申请所有文件访问权限。删除缓存不会删除已经另存的文件。

## 使用概览与自动后台音频

搜索页未提交关键词时显示使用概览：应用前台停留时长、实际听音频时长、观看时间最多的三个视频分类，以及账号稍后再看的全部视频。稍后再看可直接在首屏向下滚动浏览，点击视频进入详情；清空搜索即可回到概览，“查看全部”入口仍可打开独立列表页。

在“个人 → 设置 → 首屏显示”可分别显示／隐藏“使用统计”“常看分类”“稍后再看预览”，默认全部显示。支持任意组合或全部隐藏，选择保存在本机，重启后仍有效。隐藏不会清除统计记录，也不会修改账号的稍后再看列表；隐藏稍后再看预览时不加载这部分内容，仍可从个人页打开完整列表。

同一设置页可开启“推荐视频”：首屏改为展示推荐列表，点击“换一批”加载新的推荐。推荐视频与使用概览互斥，开启时会关闭使用统计、常看分类和稍后再看预览，关闭推荐后可重新开启这几项。

推荐开启后可选择来源：

- **综合推荐**：使用账号个性化接口，接口异常时回退到热门列表。
- **只看关注**：使用关注动态，只展示关注 UP 主最近发布的视频；“换一批”继续向后加载。
- **指定 UP**：只展示你选择的 UP 主视频。在设置中点“选择 UP 主”，从关注列表中多选，最多 20 个；选择保存在本机。该模式会并行读取每位所选 UP 的投稿并按发布时间排序。

关注和关注动态需要登录账号；未登录时页面会提示登录。“指定 UP”使用公开投稿接口，未登录也可以使用。

## 桌面快捷方式

在任意 UP 主视频页（从关注列表或视频作者进入）点击右上角的“添加到桌面”图标，系统会弹出确认框，确认后主屏幕会出现该 UP 主的快捷方式。点击快捷方式会直接打开应用内该 UP 主的主页，并回到页面顶部，可继续查看合集、系列和投稿视频；返回键回到个人页。若该 UP 主的快捷方式已存在，会提示“已在桌面”而不会重复创建。是否支持固定快捷方式取决于手机桌面，部分桌面可能不提供该功能。

“视频列表”中的“显示视频封面”默认关闭。开启后搜索结果、收藏、稍后再看、UP 主视频和推荐列表会显示 16:9 封面，仅加载哔哩哔哩图片域名的 HTTPS 地址；封面缓存在应用内部，可在系统设置中清除应用缓存。

## 我的关注与合集、系列

在“个人 → 我的关注”查看当前账号关注的 UP 主，列表显示头像、昵称、认证标识和签名，可向下加载更多。点击某位 UP 主进入其视频页，顶部优先展示该 UP 主的“合集和系列”，与哔哩哔哩空间页一致：每个合集或系列显示名称和视频数量，横向滑动查看。

点击某个合集或系列进入内容页，按分集顺序列出其中的视频，支持分页加载；返回后保留 UP 主页面和原位置，再返回回到关注列表。合集内容页同样遵循“显示视频封面”开关。

关注列表需要账号登录；如果账号在哔哩哔哩隐私设置中隐藏了关注列表，接口可能返回错误或空列表，页面会给出提示。合集和系列加载失败时会在 UP 主页面显示重试入口；没有合集和系列时该区域自动隐藏。

## 观看历史与竖屏视频

在“个人 → 观看历史”查看当前账号的哔哩哔哩观看记录。列表按最近观看时间排序，显示标题、UP 主、所属分集、观看进度和最近观看时间；点击记录进入详情并从上次看到的位置继续播放，已看完的视频从头播放。向下滚动可分页加载更多记录，加载失败时可重试。

顶部的搜索框可按标题或 UP 主筛选已加载的记录；继续向下加载后，新记录也会参与筛选。搜索没有结果时会显示提示，点击右侧按钮可清空关键词。

观看历史来自账号接口，需要登录；记录的内容、进度和分页由哔哩哔哩服务返回，接口字段调整后可能需要同步更新。

视频详情会根据视频尺寸适配播放区域。竖向视频使用居中的窄高画面，页面布局和播放器比例同步调整；进入全屏时保持竖屏方向，横向视频仍使用横屏。多分集视频切换分集后会按当前分集重新适配，宽高比接近 1:1 的视频按横向播放器处理。

统计保存在本机，从此版本开始累计，不回填历史记录，也不按账号分开。应用时长仅计算前台停留；听音频时长计算实际播放，包含后台及离线播放，暂停和缓冲不计入。分类按前台实际观看视频的时间排序，使用接口返回的分类，分类未知时暂不参与排序。倍速、拖动和循环不会增加虚假的使用时长。

音频播放页的倍速按钮提供 0.5、0.75、1、1.25、1.5、1.75 和 2 倍速，立即应用并随播放队列保存。

在“个人 → 设置 → 普通视频播放”开启“退到后台自动听视频”（默认关闭）。播放视频时切出应用或息屏，会转为音频服务接着播放，保留分集、进度和倍速；已暂停的视频不会自动开始。在线和已缓存的视频均支持，返回应用后显示音频播放页，可通过返回键回到视频。此选项优先于原有的“离开应用后继续播放”。在线音频仍需可用网络和账号对应的播放权限，切换加载时可能有短暂缓冲。

开启后，视频页会显示准备自动转为后台音频的通知；离开视频页或暂停后进入后台会解除准备状态。

## 音频区间循环

在“听视频”页面点击循环按钮，选择“区间循环 · 设置起止时间”。输入开始、结束时间后启用，例如开始 `50:33`、结束 `60:44`；也支持 `1:00:44` 格式。两个时间均相对于当前分集，区间至少一秒，结束时间不能超过该分集时长。

也可直接拖动区间条的左右滑块设置起点、终点，时间输入框同步更新。启用区间循环后，播放页会显示同样的双滑块，拖动两端、松手即应用新范围；按秒调整并保持至少一秒间隔。长音频需要更精确定位时可继续使用时间输入。

启用时跳至起点，保留原有播放／暂停状态；到终点后返回起点，页面离开和后台播放时也有效。进度拖到区间外会返回起点。区间和播放队列一起保存，应用重启后可以继续使用。切换其他分集会关闭区间循环，恢复原先的循环模式；也可从循环菜单关闭区间或选择其他循环模式。

## 界面语言

在“个人 → 设置 → 界面语言”选择“中文”或“English”。切换会立即应用到整个应用界面并保存在本机，重启后保持选择。

英文模式覆盖搜索首屏、推荐、个人页、设置、视频详情、评论、收藏、关注与合集、下载缓存、登录提示、音频播放、播放器设置，以及下载和音频通知等界面文案；播放量会使用 K/M/B 单位，相对时间使用 h/d 单位。

视频标题、UP 主昵称、分类标签和评论正文来自哔哩哔哩内容本身，保持原始语言；本模式不包含标题或评论的机器翻译，也不改变 B 站官方播放器内的字幕和音轨。官方播放器中的英文字幕仍需在播放器内手动开启（仅支持提供字幕的视频）。

## 应用图标

在“个人 → 设置 → 应用图标”选择桌面图标，提供墨夜金、晴空蓝、樱粉、薄荷绿、紫罗兰五套配色。选择保存在本机，返回桌面后生效；桌面图标会在几秒内更新，部分桌面需要重新进入桌面或重启桌面后才会显示新图标。

图标切换只改变桌面的应用入口，不影响应用内已有的颜色主题、账号、下载、快捷方式或播放记录。系统“应用信息”页中的图标可能仍显示默认样式。

## 本地模拟器

```text
%LOCALAPPDATA%\Android\Sdk\emulator\emulator.exe -avd BiliText_API35
%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe shell monkey -p com.example.bilitext 1
```

首次启动需要允许通知权限，后台播放的通知栏和锁屏控制才会显示。登录使用哔哩哔哩官方网页，接口字段和登录流程由 B 站服务控制，官方接口调整后可能需要同步更新。

登录页会自动检查网页会话，并向 B 站接口确认登录有效后返回个人页。页面内部完成登录时也能检测；网络异常时保留页面，提供“检查登录状态”和“重新打开”。连续跳转过多会暂停加载，手动重新打开后可继续；验证码或账号验证仍由官方页面完成。

## 目录

- `app/src/main/java/com/example/bilitext/MainActivity.kt`：界面、播放器、登录和 B 站 API
- `app/src/main/java/com/example/bilitext/AudioPlaybackService.kt`：Media3 后台音频服务
- `app/src/main/java/com/example/bilitext/AudioSpeedButton.kt`：音频倍速菜单
- `app/src/main/java/com/example/bilitext/VideoBackgroundHandoff.kt`：视频切出时接续后台音频
- `app/src/main/java/com/example/bilitext/UsageStatsStore.kt`：本机使用与收听统计
- `app/src/main/java/com/example/bilitext/UsageDashboard.kt`：搜索首屏概览与稍后再看预览
- `app/src/main/java/com/example/bilitext/FollowingScreen.kt`：关注列表与 UP 主条目
- `app/src/main/java/com/example/bilitext/HistoryScreen.kt`：观看历史列表、观看进度与续播入口
- `app/src/main/java/com/example/bilitext/AuthorCollections.kt`：合集和系列的数据模型
- `app/src/main/java/com/example/bilitext/CollectionScreen.kt`：合集和系列的内容页
- `app/src/main/java/com/example/bilitext/RecommendationFeed.kt`：首页推荐视频列表与换一批
- `app/src/main/java/com/example/bilitext/RecommendationFeeds.kt`：关注动态、指定 UP 合并与来源文案
- `app/src/main/java/com/example/bilitext/RecommendationSelection.kt`：指定推荐 UP 的本地保存
- `app/src/main/java/com/example/bilitext/RecommendationSelectionScreen.kt`：选择推荐 UP 主界面
- `app/src/main/java/com/example/bilitext/AuthorShortcut.kt`：UP 主桌面快捷方式
- `app/src/main/java/com/example/bilitext/VideoCover.kt`：封面地址校验、缓存加载和列表封面组件
- `app/src/main/java/com/example/bilitext/WatchingTracker.kt`：在线和缓存视频的实际观看计时
- `app/src/main/java/com/example/bilitext/AudioQueue.kt`：分集队列、内部音频地址和播放状态保存
- `app/src/main/java/com/example/bilitext/AudioQueueUi.kt`：播放列表及上一集／下一集
- `app/src/main/java/com/example/bilitext/AudioRangeLoop.kt`：区间时间解析、校验和跳转规则
- `app/src/main/java/com/example/bilitext/AudioRepeatUi.kt`：循环模式选择及区间设置
- `app/src/main/java/com/example/bilitext/DownloadStore.kt`：缓存索引和持久下载任务
- `app/src/main/java/com/example/bilitext/MediaDownloadWorker.kt`：后台下载、断点校验、MP4/M4A 保存
- `app/src/main/java/com/example/bilitext/DownloadScreens.kt`：下载管理、本地视频播放和文件另存
- `app/src/main/java/com/example/bilitext/AppNavigation.kt`：可恢复的页面栈和视频信息
- `app/src/main/java/com/example/bilitext/AppTheme.kt`：主题配色与本地主题偏好
- `app/src/main/java/com/example/bilitext/AppLanguage.kt`：界面语言、语言偏好与中英文文案查询
- `app/src/main/java/com/example/bilitext/EnglishStrings.kt`：英文文案映射入口
- `app/src/main/java/com/example/bilitext/LauncherIcon.kt`：桌面图标样式、切换与应用图标设置
- `app/src/main/res/mipmap-anydpi/`：五套自适应桌面图标
- `app/src/main/java/com/example/bilitext/LoginWebScreen.kt`：保留页面状态的登录界面、加载及异常恢复
- `app/src/main/java/com/example/bilitext/LoginPolicy.kt`：登录导航、会话识别、验证限流及跳转保护
- `app/src/main/java/com/example/bilitext/LoginSessionValidator.kt`：登录会话有效性校验
- `app/src/main/java/com/example/bilitext/PlayerScripts.kt`：播放器设置、手势与横竖屏画面比例
- `app/src/main/java/com/example/bilitext/PlaybackPolicy.kt`：媒体地址校验
- `app/src/main/java/com/example/bilitext/WbiSigner.kt`：WBI 接口签名
- `app/src/test/`：导航、媒体地址与签名单元测试
- `tools/verify.ps1`：Windows 验证入口
- `tools/inspect-player.mjs`：调试播放器状态（仅调试版启用 WebView 检查）
- `app/src/main/AndroidManifest.xml`：权限、Activity 和媒体服务配置
- `CHANGELOG.md`：历史改动、本轮优化及验证记录
- `APP_REVIEW_2026-10-11.md`：优化前检查报告

## 许可

本项目使用 MIT License。B 站名称、接口和视频内容的权利归其各自权利人所有。
