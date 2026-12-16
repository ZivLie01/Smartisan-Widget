# HANDOFF.md - 跨模型任务交接单

## 一、 当前状态

- 最新提交见 git log -1
- **Android 版本号**：`1.0.1`（`versionCode = 2`），最新可安装 Debug APK 位于 `android/app/build/outputs/apk/debug/app-debug.apk`（`18.60 MB`，`BUILD SUCCESSFUL` 零告警）。
- **GitHub Pages 线上状态**：已上线并验证 `HTTP 200`
  - 预览地址：`https://zivlie01.github.io/Smartisan-Widget/`
  - 安卓离屏渲染地址：`https://zivlie01.github.io/Smartisan-Widget/?widget=1`

### 已完成模块
1. **Web 小组件（`index.html`）**：
   - Smartisan OS 7.0–8.0 陶瓷白轻拟物 4×2 仪表盘卡片（`684×312` 等比缩放）；
   - 自托管两级 `MiSansGoogleFlex-VF-CenteredColon-85` 可变字体（`1.32 MB` 常用字首屏子集 + `11.37 MB` 全量按需兜底）；
   - 自动定位气象（浏览器定位 → IP 降级 → Open-Meteo）、`ZivLie01` GitHub 公开动态、电量读取、`localStorage` 状态/进度/倒计时/速记持久化；
   - 支持 `?widget=1` 透明双向自适应模式与 `window.SmartisanWidget?.onReady()` 原生就绪回调。
2. **Android 外壳 App（`android/`）**：
   - `SmartisanWidgetsApp`：启动前启用 `WebView.enableSlowWholeDocumentDraw()`；
   - `WidgetStore`：多实例 `appWidgetId ↔ URL / 本地离线 HTML` 存储（通过 `WebViewAssetLoader` 映射到 `https://appassets.androidplatform.net/local-widgets/`）；
   - `WebSnapshotRenderer`：离屏软件图层透明渲染、`postVisualStateCallback` + JS Bridge 就绪截图、`RemoteViews` 安全分辨率控制；
   - `SmartisanWidgetProvider` & `WidgetRefreshWorker`：4×2 默认尺寸、缩放重绘、WorkManager 定时/即时刷新；
   - `WidgetViewerActivity`：点击桌面卡片弹出真实 WebView 交互页（共享 `localStorage`），离开页面（`onPause`）立刻重绘同步桌面；
   - `MainActivity`：Smartisan 轻拟物管理首页，支持一键固定到桌面、修改默认源、查看桌面快照、单独重绘与导入本地 `.html`。
3. **当前 App 图标（`v1.0.1`）**：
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
- `index.html` 当前标准画布为 `540 × 250`（外圆角 `36px` / 内凹圆角 `24px`，附经典 Smartisan 细白竖条纹）。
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

- （当前无待处理后端/原生改动；如需新增 Bridge 接口或原生能力，请在此按条列出）

## 六、前端交互

- index.html 仅调整按压内阴影、键盘焦点及减少动态效果偏好。原生契约无变化。
