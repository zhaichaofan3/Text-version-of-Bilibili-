# 哔哩文字

哔哩文字是一个 Android 文字化哔哩哔哩客户端。搜索、收藏、稍后再看和 UP 主视频列表只展示文字信息，进入详情后使用 B 站官方播放器播放视频。

## 功能

- 搜索视频，支持分页加载
- 视频详情支持官方播放器、全屏、横屏、弹幕、清晰度、倍速和多分集切换
- 播放器设置支持 360P 到 1080P 画质档位、0.5x 到 2x 倍速、字幕开关和弹幕透明度
- 视频画面支持双击快进/快退 10 秒，长按临时 2 倍速，松手恢复当前倍速
- 评论从 B 站接口加载
- 点击 UP 主查看其视频，并在 UP 主页面搜索视频
- 个人资料、收藏和稍后再看
- Media3 后台听视频，支持通知栏、锁屏、播放控制、单曲循环、列表循环和定时关闭
- 设置普通视频进入后台后是否继续播放
- 官方网页登录，Cookie 仅保存在本机

## 构建

使用 Android Studio 打开项目，安装 Android SDK 35。项目包含 Gradle Wrapper：

```text
gradlew.bat :app:assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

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
- `app/src/main/AndroidManifest.xml`：权限、Activity 和媒体服务配置

## 许可

本项目使用 MIT License。B 站名称、接口和视频内容的权利归其各自权利人所有。
