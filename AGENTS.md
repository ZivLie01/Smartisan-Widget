# AGENTS.md - Smartisan Widgets 项目全局开发规范

本项目采用 **Antigravity + GPT 6.3 跨模型协同模式**：
- **Antigravity**：负责整体架构设计、Android 原生底层引擎（离屏 WebView 渲染、WorkManager 调度、存储与本地 HTML 托管）、Gradle 构建打包、GitHub Pages 部署运维与代码审查。
- **GPT 6.3**：负责 Web 小组件前端（HTML/CSS/JS）、视觉质感打磨、交互动效、Android Compose UI 视觉美化以及应用图标（Icon）创作。

---

## 一、 技术栈

### 1. Web 小组件端（托管于 GitHub Pages）
- **形态**：零构建单文件 HTML / CSS / Vanilla JS（根目录 `index.html`，后续可扩展更多卡片 `.html`）。
- **字体**：自托管可变字体 `MiSansGoogleFlex-VF-CenteredColon-85`（两级 WOFF2 加载：首屏 `1.32 MB` 常用字子集 + 按需 `11.37 MB` 全量兜底）。
- **外部接口（免 Key）**：
  - 气象定位：`navigator.geolocation` → `https://get.geojs.io/v1/ip/geo.json` → `https://api.open-meteo.com/v1/forecast`
  - GitHub 动态：`https://api.github.com/users/{user}/events/public`（降级 `/repos?sort=pushed&per_page=1`）
- **持久化**：`localStorage`（同时被 Android App 内的 `WidgetViewerActivity` 与 `WebSnapshotRenderer` 共享）。

### 2. Android 外壳端（`android/`）
- **语言与框架**：Kotlin `2.3.20` + AGP `9.0.1` + Jetpack Compose（Compose BOM `2026.03.01`）+ Material 3（仅作为底座，视觉严格遵循 Smartisan OS 风格）。
- **核心原生库**：`androidx.work:work-runtime-ktx`（定时/即时调度）、`androidx.webkit:webkit`（`WebViewAssetLoader` 本地 HTML 同源托管）。
- **SDK 规格**：`minSdk = 26`、`compileSdk = 37.2`、`targetSdk = 37`（Android 17），当前版本 `1.0.3`（`versionCode = 4`），包名 `com.zivlie.smartisanwidgets`。

---

## 二、 目录结构与职责划分

```text
Smartisan Widgets/
├── AGENTS.md                         # [共享只读规范] 本文件
├── DESIGN.md                         # [视觉规范] Smartisan OS 视觉、交互与图标红线
├── HANDOFF.md                        # [动态交接单] 每次切换模型前必更新
├── _config.yml                       # [Antigravity] GitHub Pages / Jekyll 排除规则
├── index.html                        # [GPT 6.3 主工作区] 主桌面小组件单文件 HTML
├── fonts/                            # [只读资产] WOFF2 可变字体文件（请勿误删或重命名）
└── android/
    ├── art/                          # [GPT 6.3 主工作区] 图标母版 SVG / 1024px 主图 / 预览图
    └── app/src/main/
        ├── AndroidManifest.xml       # [Antigravity 保护区]
        ├── res/
        │   ├── mipmap-*/             # [GPT 6.3 可更新] 各密度桌面图标与 Adaptive 前景
        │   ├── drawable/ic_launcher_background.xml # [GPT 6.3 可更新] Adaptive 图标背景
        │   ├── layout/widget_smartisan.xml         # [Antigravity 保护区]
        │   └── xml/smartisan_widget_info.xml       # [Antigravity 保护区]
        └── kotlin/com/zivlie/smartisanwidgets/
            ├── ui/theme/             # [GPT 6.3 可更新] Color.kt / Theme.kt / Type.kt
            ├── ui/components/        # [GPT 6.3 可更新] SmartisanComponents.kt
            ├── MainActivity.kt       # [协作区] GPT 6.3 可调整 Compose UI，保留状态/回调签名
            ├── WidgetViewerActivity.kt # [协作区] GPT 6.3 可调整顶栏/底栏 UI，保留 WebView 与 onPause 同步逻辑
            ├── SmartisanWidgetsApp.kt  # [Antigravity 保护区]
            ├── WidgetStore.kt          # [Antigravity 保护区]
            ├── WebSnapshotRenderer.kt  # [Antigravity 保护区]
            ├── SmartisanWidgetProvider.kt # [Antigravity 保护区]
            └── SmartisanWorldClockProvider.kt # [Antigravity 保护区] 原生实时走时世界时钟
```

---

## 三、 严格边界与防误改约束

1. **禁止前端任务直接修改原生引擎与构建配置**：
   - 未经在 `HANDOFF.md` 登记并由 Antigravity 确认，**严禁修改** `SmartisanWidgetsApp.kt`、`WidgetStore.kt`、`WebSnapshotRenderer.kt`、`SmartisanWidgetProvider.kt`、`AndroidManifest.xml`、`android/app/build.gradle.kts`、`android/gradle/*`、`_config.yml` 及 `fonts/*.woff2`。
2. **禁止破坏原生 ↔ 网页契约**：
   - 所有 HTML 小组件必须继续支持 `?widget=1` 参数（透明背景、去网格底纹、零外边距、双向等比防裁切）。
   - 页面数据与字体渲染完成后，继续保留 `window.SmartisanWidget?.onReady?.()` 回调（供安卓离屏渲染器精准截图）。
   - 不要破坏 `localStorage` 的读写逻辑，以确保在 `WidgetViewerActivity` 中修改进度/速记后，返回桌面能立即同步。
3. **图标资产交付规范**：
   - 如重绘 App 图标，需保持 **2× 超采样抗锯齿**（禁止 1-bit 硬边遮罩产生毛边），并同步更新 `android/art/` 母版与 `mipmap-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi` 全密度文件（含 Adaptive Icon `108dp` 安全区前景与 `drawable/ic_launcher_background.xml`）。
4. **Git 强制存档**：
   - 每次模型交接前必须保持工作区干净并执行 `git commit`，严禁把 `android/.gradle/`、`android/app/build/`、`android/local.properties` 等构建产物提交进仓库。
