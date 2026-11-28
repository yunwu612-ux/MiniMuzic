# MiniMusic — 阶段一工程

包名固定：`com.example.minimusic`。主题跟随系统（浅色/深色）。

## 已实现（阶段一）
- Kotlin、Jetpack Compose、Material 3
- Media3 ExoPlayer + MediaSessionService 后台播放
- minSdk 24 / compileSdk 34 / targetSdk 34
- MediaStore 本地音乐扫描与 Room 缓存
- MP3、FLAC、M4A、WAV、OGG（受设备解码器及 MediaStore MIME 类型影响）
- 搜索歌曲/歌手/专辑
- 播放、暂停、上一首、下一首、进度拖动
- 列表循环、单曲循环、随机播放
- Room 歌单：创建、重命名、删除、添加歌曲
- SharedPreferences 保存最近播放歌曲和进度，重新扫描后恢复为暂停状态
- 系统深浅色主题

## 尚未在阶段一实现
动态歌词、歌词/封面导入、内嵌封面提取显示、动效强化、固定 Release 签名 CI、GitHub Releases 更新器将在后续阶段完成。歌单详情/移除歌曲界面也将在后续完善；本阶段数据层已具备歌曲关联与移除接口。

## 构建环境
- JDK 17
- Android SDK Platform 34
- Gradle 8.7
- Android Gradle Plugin 8.5.2
- Kotlin 1.9.24
- Compose Compiler 1.5.14

在 Android Studio 中打开项目根目录并等待 Gradle Sync，然后运行 `app`。也可在已安装 Gradle 8.7 的环境执行：

```bash
gradle assembleDebug
```

APK：`app/build/outputs/apk/debug/app-debug.apk`。

> 本 ZIP 不含 Gradle Wrapper JAR。请用 Android Studio 的 Gradle 8.7，或安装 Gradle 8.7 后执行上面的命令。首次构建需要联网下载依赖。

## 权限
- Android 13+：`READ_MEDIA_AUDIO`
- Android 7–12L：`READ_EXTERNAL_STORAGE`
- 前台播放：`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `POST_NOTIFICATIONS` 已声明，并在 Android 13+ 启动时请求；拒绝后系统可能限制通知在通知抽屉中的可见性。

## 数据保留与正式更新
Room 数据存储在 App 私有目录。覆盖安装保留数据的条件是 applicationId 相同、签名证书相同、新版本 versionCode 更高。卸载应用会删除私有数据。本阶段尚未配置固定 Release Keystore 和发布工作流；不要将 Debug APK 当作正式升级包。

## GitHub
仓库建议：`yunwu612-ux/MiniMusic`。将 ZIP 解压后，把所有文件（包括隐藏文件）上传到仓库根目录。
