# Android 1.0.3 Beta 1 · 验证记录

## 下载校验

下载同一版本的 APK、HTML ZIP 与 SHA256SUMS.txt。Windows 运行 `Get-FileHash .\Smartisan-Widgets-1.0.3-beta.1.apk -Algorithm SHA256`，与清单对应行比较。Linux 在附件目录执行 `sha256sum -c SHA256SUMS.txt`。

Android SDK Build Tools 可执行 `apksigner verify --print-certs Smartisan-Widgets-1.0.3-beta.1.apk`。本次 Android 测试证书 SHA-256 为 `ffccb1b86bb142b513bc9770280642d42763d8c6d88d70ce7364ede3dfb0aaef`。不一致时请停止安装并复查来源。

## 已验证

| 环境 | 检查结果 |
|---|---|
| JDK 21、Gradle 9.1、SDK 37.2 | assembleRelease 与 lintRelease 完成。Lint 0 错误、75 警告，包括布局变体、硬编码文字、小字号、依赖和 SDK 工具兼容性提示。AGP 9.0.1 对 37.2 有兼容提示。 |
| APK | 签名通过。包名 com.zivlie.smartisanwidgets，版本 1.0.3（4），最低 API 26，目标 API 37。含 arm64-v8a、armeabi-v7a、x86、x86_64。 |
| Android 17 模拟器 | 安装、冷启动、固定原生时钟、打开城市面板、首行从北京换成东京并返回桌面核对时间和时差。 |
| Chromium | 四款网页就绪回调、嵌入字体、宽窄屏预览、状态切换、速记持久化与缓存重试。预览使用示例数据，网络服务不保证随时可用。 |

## 真机回归清单

- [ ] 在不同厂商桌面添加两张 4×2 卡片，缩放后核对四边和文字。
- [ ] 分别导入清单与打卡，修改后退出，确认桌面同步，重新打开核对记录。
- [ ] 固定城市、拒绝和允许粗略定位各测一次。切换飞行模式核对缓存与重试。
- [ ] 检查仪表盘日历、天气跳转和整卡模式，确认其他卡片不会误跳转。
- [ ] 测试时区跨日、夏令时、重启和省电模式，附桌面名称与系统版本反馈。

## 已知限制

- HTML 为快照，后台任务由系统统一调度。多个实例的刷新间隔可能相互影响，无法保证准点。
- 原生数字时钟跟随系统，时差与日期标签依赖组件更新。Android 12 以下的表盘布局有差异。
- 系统 WebView 版本也影响网页兼容性。API 26 是安装下限，尚未完成全版本真机测试。项目未配置可运行的 Release 单元测试任务。
- 测试证书与未来正式证书可能不同。卸载前请备份重要记录。
