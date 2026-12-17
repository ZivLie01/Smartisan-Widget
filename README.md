<div align="center">
<img src="docs/images/icon.png" width="112" alt="朱红折尺 W">

# Smartisan Widgets

**把天气、待办、习惯和三座城市的时间，放在 Android 桌面。**

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-238354)](docs/TESTING.md)
[![Beta](https://img.shields.io/badge/1.0.3-Beta%201-cc3929)](https://github.com/ZivLie01/Smartisan-Widget/releases/tag/v1.0.3-beta.1)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-6653ac)](CONTRIBUTING.md)
[![Code MIT](https://img.shields.io/badge/Code-MIT-426ca8)](NOTICE.md)

**[下载 Android APK](https://github.com/ZivLie01/Smartisan-Widget/releases/download/v1.0.3-beta.1/Smartisan-Widgets-1.0.3-beta.1.apk)　·　[浏览四款卡片](https://zivlie01.github.io/Smartisan-Widget/widgets/)　·　[下载 HTML 包](https://github.com/ZivLie01/Smartisan-Widget/releases/download/v1.0.3-beta.1/Smartisan-Widgets-HTML.zip)**

[安装指南](#安装与添加)　/　[版本记录](CHANGELOG.md)　/　[隐私与权限](docs/PRIVACY.md)　/　[反馈问题](https://github.com/ZivLie01/Smartisan-Widget/issues/new/choose)

</div>

## 桌面上能做什么

早上出门前看一眼天气和倒计时，点天气直接打开惯用的天气应用。工作中把下一件事记进清单，完成后勾掉。需要跨时区约会时，把三座城市放在同一张实时钟上。

Smartisan Widgets 是一款受 Smartisan OS 启发的独立 Android 桌面组件应用。支持 4×2 起始布局和桌面缩放。应用提供两种入口，**轻拟物小组件**可以更换网页或本地 HTML，**实时世界时钟**由系统逐分钟走时。无需创建项目账号。

## 组件预览

<table>
<tr><td width="50%"><a href="https://zivlie01.github.io/Smartisan-Widget/"><img src="docs/images/dashboard.png" width="100%" alt="开发与天气，广州天气、项目进度和 GitHub 动态"></a><br><b>开发与天气</b>　<a href="https://zivlie01.github.io/Smartisan-Widget/">打开</a><br>自定项目、进度和截止日。切换工作状态，查看天气与公开提交，随手速记。</td>
<td width="50%"><a href="https://zivlie01.github.io/Smartisan-Widget/widgets/tasks.html"><img src="docs/images/tasks.png" width="100%" alt="随手清单与完成进度环"></a><br><b>随手清单</b>　<a href="https://zivlie01.github.io/Smartisan-Widget/widgets/tasks.html">打开</a><br>每页四条，圆环显示整体进度。点方框完成，点文字编辑或删除。</td></tr>
<tr><td><a href="https://zivlie01.github.io/Smartisan-Widget/widgets/habits.html"><img src="docs/images/habits.png" width="100%" alt="三项习惯的整周记录"></a><br><b>一周打卡</b>　<a href="https://zivlie01.github.io/Smartisan-Widget/widgets/habits.html">打开</a><br>点名称改习惯，点圆格打卡或撤销。可翻周补记，未来日期不可选。</td>
<td><a href="https://zivlie01.github.io/Smartisan-Widget/widgets/world-clock.html"><img src="docs/images/world-clock.png" width="100%" alt="北京、伦敦和纽约三地网页时钟"></a><br><b>世界时钟</b>　<a href="https://zivlie01.github.io/Smartisan-Widget/widgets/world-clock.html">打开</a><br>25 座城市任选三座，显示当地时间、跨日和时差。桌面需要逐分钟更新时选原生版。</td></tr>
</table>

上图为真实 HTML 使用示例数据渲染的快照。网页可在浏览器中试用，安装桌面组件需要 Android。

### Android 应用与原生时钟

| 管理卡片与定位权限 | 选择三个城市 | 固定到系统桌面 |
|:---:|:---:|:---:|
| ![应用首页](docs/images/android.png) | ![配置城市](docs/images/cities.png) | ![东京、伦敦、纽约](docs/images/live.png) |

截图来自 Android 17 模拟器。原生时钟的城市设置由全部原生时钟实例共享。

## 安装与添加

1. 在 Android 8.0 或更新系统下载 [Beta 1 APK](https://github.com/ZivLie01/Smartisan-Widget/releases/download/v1.0.3-beta.1/Smartisan-Widgets-1.0.3-beta.1.apk)，核对 [SHA-256](https://github.com/ZivLie01/Smartisan-Widget/releases/download/v1.0.3-beta.1/SHA256SUMS.txt)。仅在系统要求时为当前下载来源允许安装，完成后可关闭。GitHub 自动生成的 Source code 是源码。
2. 打开应用，点「添加到桌面」。若桌面不支持快捷添加，长按空白处，从小组件列表拖出「Smartisan 轻拟物小组件 (4×2)」。首次加载默认仪表盘需要联网。
3. 回到应用，在已放置的卡片下点「换源」。从上表复制「打开」的链接，或解压 [HTML 包](https://github.com/ZivLie01/Smartisan-Widget/releases/download/v1.0.3-beta.1/Smartisan-Widgets-HTML.zip) 导入其中一个文件。保留原文件名，无需手加 `?widget=1`。
4. 试着添加一条待办，再返回桌面查看快照。点「重绘」可立即请求更新。要看多张卡片，重复添加并分别换源。
5. 实时时钟单独点「添加实时时钟」。点桌面时钟或应用内「选城市」，依次选择行和城市，点「保存并同步桌面」。

> **预发布提醒**　应用内显示 1.0.3（4）。此 APK 为 Release 构建，使用 Android 测试证书签名。正式版可能更换证书。签名不同无法直接覆盖安装，请先另存重要记录，卸载会清除本地数据。[校验方法与测试范围](docs/TESTING.md)

## 选择来源和刷新方式

| 来源 | 更新方式 | 点击行为 |
|---|---|---|
| 在线仪表盘 / `dashboard.html` | 天气、GitHub 需联网，可显示缓存 | 左下打开日历，右侧天气区打开天气，其余区域进入交互页 |
| `tasks.html` / `habits.html` | 本地导入后可离线使用 | 默认整卡打开，返回后重绘 |
| `world-clock.html` | 交互页走时，桌面显示截图时刻 | 整卡进入网页时钟 |
| 原生实时世界时钟 | 系统时钟控件逐分钟走时 | 打开城市设置 |

在「换源」里可手动调整热区。HTML 支持 15、30、60 分钟和手动刷新，后台任务受系统调度和省电策略影响。在线地址会跟随 Pages 更新，导入的文件保持导入时的版本。

## 常见问题

**天气应用里选了广州，为什么桌面没有跟着换？**

快捷跳转只负责打开应用。仪表盘独立使用 Open-Meteo。在「设置」中搜索广州、选地区并保存，或恢复自动定位。拒绝定位后可能按 IP 估算。

**为什么「已激活」亮着，GitHub 却没有新提交？**

绿灯表示组件已启动。检查设置里的 GitHub 用户名，点 GitHub 面板重试。仅显示公开动态，网络故障或 API 限流会导致延迟。

**浏览器里的记录没有出现在手机里？**

浏览器和应用 WebView 分开保存。相同来源的多个实例可能共享记录，换文件名或网址可能切换存储空间。当前没有账号同步或内置数据导出。

**卡片空白或字体不同？**

先在应用里点「交互」检查链接，更新 Android System WebView 后重绘。离线使用请解压整包，单下载的网页缺少相对路径字体时会使用系统字体。只导入可信 HTML。

## 技术与开发

| 目录 | 职责 |
|---|---|
| [android/](android/) | Kotlin、Jetpack Compose、AppWidget、RemoteViews、WorkManager 与系统 WebView |
| [index.html](index.html) · [widgets/](widgets/) | 无构建步骤的 HTML、CSS、JavaScript 卡片及产品预览页 |
| [fonts/](fonts/) · [android/art/](android/art/) | 可变字体与折尺 W 图标资源，见[资产声明](NOTICE.md) |
| [docs/](docs/) | 预览、测试、权限与数据说明 |

HTML 源进入离屏 WebView，脚本发送就绪通知后生成透明快照，桌面通过 RemoteViews 显示。点卡片进入可交互的 WebView，离开时重新渲染。原生时钟使用 TextClock，独立于网页刷新周期。

```sh
# 在仓库根目录预览，打开 http://127.0.0.1:8000/widgets/
python -m http.server 8000 --bind 127.0.0.1
```

Android 构建需要 JDK 21、Android SDK Platform 37.2 和项目自带的 Gradle Wrapper。配置本机 SDK 后进入 `android/`，运行 `./gradlew assembleDebug`，Windows 使用 `.\gradlew.bat assembleDebug`。产物位于 `app/build/outputs/apk/debug/app-debug.apk`。[开发与贡献](CONTRIBUTING.md) · [验证清单](docs/TESTING.md)

## 后续计划与反馈

Beta 阶段优先验证不同桌面的缩放、定位回退、跨日时差和后台更新。后续候选包括数据备份与迁移、更多卡片和无障碍适配。欢迎附上 Android 版本、桌面名称和脱敏截图提交[问题或建议](https://github.com/ZivLie01/Smartisan-Widget/issues/new/choose)。安全问题请按[安全政策](SECURITY.md)私下报告。

## 致谢与许可

感谢 [锤子天气复刻](https://github.com/Mangi-11/SmartisanWeather-Revived) 和 [锤子时钟复刻](https://github.com/Mangi-11/SmartisanClock-Revived) 提供视觉参考。天气由 [Open-Meteo](https://open-meteo.com/) 提供，位置与公开动态服务见[隐私说明](docs/PRIVACY.md)。

原创代码采用 [MIT](LICENSE)。字体、图标、商标和第三方资源除外，详见 [NOTICE](NOTICE.md)。本项目与 Smartisan 官方无隶属或授权关系。
