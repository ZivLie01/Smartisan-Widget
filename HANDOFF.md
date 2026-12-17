# HANDOFF.md - 跨模型任务交接单

## 一、 当前状态

- 最新提交见 git log -1
- **Android 基线**：已升至 **1.0.3**（`versionCode = 4`，`compileSdk = 37.2` / `targetSdk = 37` / `minSdk = 26`），最新 Debug APK 已编译至 `android/app/build/outputs/apk/debug/app-debug.apk`。
- **GitHub Pages 线上状态**：已上线并验证 `HTTP 200`
  - 预览地址：`https://zivlie01.github.io/Smartisan-Widget/`
  - 安卓离屏渲染地址：`https://zivlie01.github.io/Smartisan-Widget/?widget=1`

### 已完成模块
1. **Web 小组件（`index.html`）**：
   - Smartisan OS 7.0–8.0 陶瓷白轻拟物仪表盘卡片（540×250 至 540×332 自适应）；
   - 自托管 OPPO Serif 双层可变字体。
   - 天气可固定城市，也可自动定位（设备定位 → IP 估算 → Open-Meteo）、`ZivLie01` GitHub 公开动态、`localStorage` 状态/进度/倒计时/速记持久化；
   - 支持 `?widget=1` 透明双向自适应模式与 `window.SmartisanWidget?.onReady()` 原生就绪回调。
2. **Android 外壳 App（`android/`）**：
   - `SmartisanWidgetsApp`：启动前启用 `WebView.enableSlowWholeDocumentDraw()`；
   - `WidgetStore`：多实例 `appWidgetId ↔ URL / 本地离线 HTML` 存储（通过 `WebViewAssetLoader` 映射到 `https://appassets.androidplatform.net/local-widgets/`）；
   - `WebSnapshotRenderer`：离屏软件图层透明渲染、`postVisualStateCallback` + JS Bridge 就绪截图、`RemoteViews` 安全分辨率控制；
   - `SmartisanWidgetProvider` & `WidgetRefreshWorker`：4×2 默认尺寸、缩放重绘、WorkManager 定时/即时刷新；
   - `WidgetViewerActivity`：点击桌面卡片弹出真实 WebView 交互页（共享 `localStorage`），离开页面（`onPause`）立刻重绘同步桌面；
   - `MainActivity`：Smartisan 轻拟物管理首页，支持一键固定到桌面、修改默认源、查看桌面快照、单独重绘与导入本地 `.html`。
3. **当前 App 图标**：
   - 折尺 W，朱红烤漆、银色铆钉、透明异形轮廓。SVG 内嵌透明位图，预览见 android/art/icon_preview.png。

---

## 二、 本次前端 / 图标开发目标（交由 GPT 6.3）

> 用户已决定由 **GPT 6.3** 负责后续**前端界面、交互动效与 App 图标视觉设计**。

- **方向 1（App 图标进一步精修或重设计）**：
  - 在 `DESIGN.md` 的 Smartisan OS 低饱和质感规范下，参考 `android/art/icon_preview.png` 与用户的进一步视觉偏好，打磨更令人惊艳的 Smartisan Widgets 专属图标；
  - 交付时更新 `android/art/` 源文件与 `android/app/src/main/res/mipmap-*`（含 `ic_launcher_foreground.png`、`ic_launcher.webp`、`ic_launcher_round.webp`）及 `drawable/ic_launcher_background.xml`。
- **方向 2（Web 小组件前端与组件库扩展）**：
  - 打磨现有 `index.html` 的视觉质感、微交互动画或细节；
  - 按需新增更多 Smartisan OS 风格单文件 HTML 卡片（如拟物时钟、时间胶囊速记、图钉快捷工作台等，放于根目录或 `widgets/` 并在 `HANDOFF.md` 登记路径）。
- **方向 3（Android Compose 界面视觉精细化）**：
  - 如需提升 `MainActivity` / `WidgetViewerActivity` / `SmartisanComponents.kt` 的 Smartisan 拟物触感（如按下态反色/下沉、顶栏阴影、卡片层级），请仅编辑 `ui/theme/*`、`ui/components/*` 及两个 Activity 的 Composable UI 部分，不要改动底层状态与生命周期回调。

---

## 三、 原生 ↔ 前端契约（请勿破坏）

### 1. URL 参数约定
- `?widget=1`：由 `WidgetStore.buildWidgetRenderUrl()` 自动追加。页面检测到该参数后必须：
  - 将 `html` / `body` 背景设为 `transparent`，关闭滚动条，清除 `.widget-stage` 外边距；
  - 让主卡片按 `Math.min(vw / designW, vh / designH)` 完整居中适配任意视口比例，避免被桌面裁切。

### 2. JS Bridge 就绪回调与原生能力
```javascript
// 原生端通过 WebView.addJavascriptInterface(..., "SmartisanWidget") 注入
window.SmartisanWidget?.onReady?.();         // 页面字体与异步数据就绪后通知精准截图
window.SmartisanWidget?.getBatteryJson?.();  // 返回真实手机电量 JSON: {"level":78,"charging":false}
window.SmartisanWidget?.openCalendar?.();    // 跳转用户自定义的日历应用（默认自动识别 Google/系统日历）
window.SmartisanWidget?.openWeather?.();     // 跳转用户自定义的天气应用（默认自动识别系统/已安装天气）
```
- 四张卡片均以 540px 为设计宽度。普通预览高 332px。快照高度取 540 × 视口高 / 视口宽，限制在 250–332px，然后双向等比居中。300px 起进入宽松布局。外圆角 36px，内槽圆角 24px。
- 桌面 `widget_smartisan.xml` 叠加了对应比例的透明热区（左下角 `46% × 34%` 直达日历、右中左 `54% × 43% × 40%` 直达天气）。

### 3. 本地持久化与字体资源
- `index.html` 使用 `localStorage` 键：`smartisan_os8_zivlie01_widget_v2`（用户配置/进度/速记）与 `smartisan_os8_zivlie01_cache_v2`（天气/GitHub 缓存）。
- 字体路径固定为相对路径：
  - `./fonts/OPPO-Serif-VF-fast.woff2`（当前主字体首屏常用字 `2.48 MB`，`wght: 150–700`）
  - `./fonts/OPPO-Serif-VF.woff2`（当前主字体全量 29,251 字形兜底 `21.96 MB`）
  - `./fonts/MiSansGoogleFlex-VF-CenteredColon-85-fast.woff2` / `.woff2`（后备无衬线可变字体）
  - 本地完整原始 TTF 位于 `fonts/raw/OPPO-Serif-VF.ttf` 与 `fonts/raw/OPPO-Serif-Latin-VF.ttf`（已 gitignore，不随 Pages 发布）

### 4. Android 图标密度规格
| 目录 | `ic_launcher.webp` / `ic_launcher_round.webp` | `ic_launcher_foreground.png` (Adaptive 108dp) |
| --- | --- | --- |
| `mipmap-mdpi` | `48 × 48` | `108 × 108` |
| `mipmap-hdpi` | `72 × 72` | `162 × 162` |
| `mipmap-xhdpi` | `96 × 96` | `216 × 216` |
| `mipmap-xxhdpi` | `144 × 144` | `324 × 324` |
| `mipmap-xxxhdpi` | `192 × 192` | `432 × 432` |

---

## 四、 注意事项与回流验证

1. **不要改动 Antigravity 保护区文件**：详见 `AGENTS.md` 第三节。如果前端需要新增原生 Bridge 方法（例如原生震动反馈、系统电量/日历读取、打开指定 App），请在本文件底部追加需求，交由 Antigravity 实现。
2. **避免毛边**：若通过脚本导出 PNG/WebP 图标，务必启用 **2× 超采样渲染** 与 **4× 抗锯齿圆角/圆形遮罩**，不要直接用 Pillow `ImageDraw` 1-bit 硬边遮罩。
3. **GitHub Pages 同步**：根目录 `_config.yml` 已排除 `android/`、`AGENTS.md`、`DESIGN.md`、`HANDOFF.md`、`README.md`，修改 `index.html` 并推送 `main` 分支后约 1 分钟线上生效。
4. **回流给 Antigravity 时的打包命令**：
   ```powershell
   Set-Location ".\android"; .\gradlew.bat assembleDebug --no-daemon
   ```

---

## 五、 给 Antigravity 的待处理原生需求（GPT 6.3 填写区）

- （v1.0.3 已全部处理完此前 3 条需求，如后续有新原生需求请继续按条登记）
  1. ✅ **按源动态热区**：`WidgetStore.inferDefaultHotspots()` 自动识别卡片来源——主仪表盘默认开启日历/天气热区，清单（`tasks.html`）、打卡（`habits.html`）、世界时钟（`world-clock.html`）及其他自定义卡片自动关闭热区并整卡打开交互页，且支持在「换源 / 配置」对话框内手动切换。
  2. ✅ **运行时粗略定位按需授权 + 慢网截图优化**：`WidgetViewerActivity` 在网页发起定位请求时按需弹出系统 `ACCESS_COARSE_LOCATION` 权限申请，`MainActivity` 同步提供授权状态与一键授权；离屏渲染器未获权限时直接快速回退 IP 估算避免空等，慢网兜底延时提升至 `5500ms`（硬超时 `16000ms`）。
  3. ✅ **原生实时走时世界时钟小组件**：新增 `SmartisanWorldClockProvider`（`widget_world_clock.xml` / `layout-v31`），使用原生 `TextClock` + `AnalogClock` 按系统分钟节拍零耗电实时走时，内置全部 25 个坚果 R2 城市，可在 `MainActivity` 一键添加到桌面或点击桌面时钟自定义 3 城市。

## 六、前端交互

- 首页设置与速记改用独立的对话框。宽松布局的按钮沿用同心圆角，热区扩展到可见按钮以外。已移除充电栏。「运行正常」与「GITHUB LIVE · 已激活」共用细描边胶囊，分别用对勾与电源符号。电源符号表示组件已启动，独立于电量和网络状态。红色胶囊按本地日期显示 ISO 周数。

## 七、2026-12-17 组件扩展

- v1.0.3-beta.1 将四款网页统一列入 `widgets/index.html`。可直接导入 `widgets/tasks.html`、`widgets/habits.html`、`widgets/world-clock.html`，每个文件内嵌样式和脚本，离线使用系统字体。新组件的 localStorage 键按组件名和 URL 路径区分，快照参数不影响读取。同一在线 URL 的多个实例共享数据。
- 主卡保留原存储键，增加 weatherPlace。设置中搜城市、选地区后保存，点“自动”再保存可恢复定位。移除天气更新时间。点 GitHub 区可同时刷新天气，回前台重取天气。天气区只显示城市、温度和天气图标，IP 估算与缓存提示在激活胶囊旁显示。
- 锤子天气 v0.6.6 的公开清单和客户端中未发现读取所选城市的跨应用接口。小组件继续使用 Open-Meteo，不能保证与锤子天气的数值一致。
- Chromium 已检查宽窄视口、透明快照与就绪回调、保存重载、跨年与夏令时、断网缓存、城市切换竞态和状态胶囊。仍需 Android 真机验收桌面尺寸、热区与定位授权。
- 世界时钟参考基于坚果 R2 时钟 7.1.1 的 [SmartisanClock-Revived](https://github.com/Mangi-11/SmartisanClock-Revived) 城市列表，自绘日夜表盘，按城市显示当地时间和相对本地时差。

- 本地四张卡片统一使用 OPPO Serif，含胶囊、编号和表单控件。独立导入包内嵌字库子集。仓库中的 HTML 直接导入时无法访问相对路径字体，仍依赖系统字体。发布包使用 dashboard.html 匹配原生热区识别。

## 八、Android 1.0.3 Beta 1

- 原生基线 9b7fb8a，版本 1.0.3（4）。测试证书签署 Release APK，未上传密钥。正式分发前确定正式签名与迁移方案。
- 发布物、搭建与验证范围见 README.md、CHANGELOG.md 和 docs/TESTING.md。仓库首页使用 docs/images 实际截图，Pages 默认源保留在根路径。
