# 合成表生成器 · Android

把 Minecraft 基岩版附加包的配方渲染成**和游戏内界面一致**的 PNG 图片。

- **界面**：Kotlin + Jetpack Compose（Material 3），底部三个页面：主页（出图）/ 设置（外观与出图选项）/ 关于（版本、更新、许可）
- **外观**：跟随系统 / 浅色 / 深色，跟随系统时随系统深浅色切换
- **日志**：主页默认是 32dp 高的单行滚动条，最新一行贴底、上面露出上一行下半截；点按在剩余高度内展开，不撑长页面
- **版本号**：与桌面端保持一致；在线更新同样读取 release 的 tag 作最新版本
- **渲染核心**：与桌面端**共用同一份** `mcrender/`（Python），经 Chaquopy 在应用内运行
- **文件访问**：系统 Storage Access Framework
  （`ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`），tree URI 还原成真实路径，
  选中的文件先复制到应用私有目录再交给核心

## 构建

```bash
# 需要 Android SDK(platform 34 + build-tools 34)、JDK 17、Gradle 8.7
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleRelease      # 输出 app/build/outputs/apk/release/
```

签名信息在 `app/build.gradle.kts`（`brr-release.jks`）。

## 目录

| 路径 | 说明 |
|---|---|
| `app/src/main/java/…/MainActivity.kt` | 唯一 Activity：解析外观、挂上 `BrrApp` |
| `app/src/main/java/…/AppController.kt` | 界面共享状态：路径、参数、日志、出图、更新 |
| `app/src/main/java/…/Core.kt` | 偏好记忆（含外观模式迁移）、SAF 文件访问 |
| `app/src/main/java/…/Py.kt` | Chaquopy 桥（只做参数传递） |
| `app/src/main/java/…/Updater.kt` | 读取 GitHub Release，只下载 `.apk` |
| `app/src/main/java/…/ui/Theme.kt` | 配色与 `BrrTheme` |
| `app/src/main/java/…/ui/Components.kt` | 卡片、设置项、下拉选择等通用组件 |
| `app/src/main/java/…/ui/HomeScreen.kt` | 主页：选择文件 / 输出目录 / 开始出图 / 日志 |
| `app/src/main/java/…/ui/SettingsScreen.kt` | 设置页：外观、版式、缩放、阴影、Wiki 图标、只用本地、原版包 |
| `app/src/main/java/…/ui/AboutScreen.kt` | 关于页：版本、检查更新、GitHub 仓库、开源许可 |
| `app/src/main/java/…/ui/BrrApp.kt` | 底部导航 + 三个页面 + SAF 选择器 |
| `app/src/main/python/brr_core.py` | 核心适配层（不含生图逻辑） |
| `app/src/main/python/mcrender/` | **共用**的渲染核心（由同步脚本复制） |

`python/` 下的核心与素材由 `../sync_to_compose.py` 从 Kivy 版目录同步，保证两端一致。

## JVM 界面测试

```bash
gradle :app:testDebugUnitTest     # Robolectric 渲染三个页面并断言控件，另附界面截图
```

截图输出到 `app/build/ui-<page>-<light|dark>.png`。
