# 哔哩文字

哔哩文字是一个 Android 文字化哔哩哔哩客户端。搜索、收藏、稍后再看和 UP 主视频列表只展示文字信息，进入详情后使用 B 站官方播放器播放视频。

## 功能

- 搜索视频，支持分页加载
- 视频详情支持官方播放器、全屏、横屏、弹幕、清晰度、倍速和多分集切换
- 播放器设置支持 360P 到 1080P 画质档位、0.5x 到 2x 倍速、字幕开关和弹幕透明度
- 视频画面支持双击快进/快退 10 秒，长按临时 2 倍速，松手恢复当前倍速
- 评论从 B 站接口加载
- 点击 UP 主查看其视频，支持接口搜索和分页
- 个人资料、收藏夹选择与分页、稍后再看；详情页可选择收藏夹并保存收藏
- Media3 后台听视频，支持通知栏、锁屏、播放控制、单曲循环、列表循环和定时关闭
- 设置普通视频进入后台后是否继续播放
- 个人页设置可切换原色深黑、雾白天蓝、樱花浅粉、清新薄荷、浅紫罗兰、深夜青六套颜色主题，自动保存选择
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

## 本地模拟器

```text
%LOCALAPPDATA%\Android\Sdk\emulator\emulator.exe -avd BiliText_API35
%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe shell monkey -p com.example.bilitext 1
```

首次启动需要允许通知权限，后台播放的通知栏和锁屏控制才会显示。登录使用哔哩哔哩官方网页，接口字段和登录流程由 B 站服务控制，官方接口调整后可能需要同步更新。

## 目录

- `app/src/main/java/com/example/bilitext/MainActivity.kt`：界面、播放器、登录和 B 站 API
- `app/src/main/java/com/example/bilitext/AudioPlaybackService.kt`：Media3 后台音频服务
- `app/src/main/java/com/example/bilitext/AppNavigation.kt`：可恢复的页面栈和视频信息
- `app/src/main/java/com/example/bilitext/AppTheme.kt`：主题配色与本地主题偏好
- `app/src/main/java/com/example/bilitext/PlayerScripts.kt`：播放器设置与手势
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
