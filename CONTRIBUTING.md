# 参与开发

先查阅 [现有问题](https://github.com/ZivLie01/Smartisan-Widget/issues)，说明想改进的场景。建议每个 PR 解决一个问题，涉及界面时附宽、窄两种预览与复现步骤。

## 本地运行

1. 克隆仓库，创建功能分支。在根目录运行 `python -m http.server 8000 --bind 127.0.0.1`，打开 [组件库](http://127.0.0.1:8000/widgets/)。
2. 网页同时检查普通交互页和 `?widget=1`。截图模式应透明、无外边距、等比适配。等待字体和必要数据就绪后调用 `window.SmartisanWidget?.onReady?.()`。新增卡片使用独立存储键，避免覆盖用户数据。
3. Android Studio 打开 android 目录，安装 JDK 21 和 SDK Platform 37.2。用 SDK Manager 配置本机路径。在该目录运行 `./gradlew assembleDebug lintDebug`，Windows 使用 `.\gradlew.bat assembleDebug lintDebug`。
4. 安装 debug APK，按[测试清单](docs/TESTING.md)回归。不要提交密钥、本机配置、个人数据和构建目录。不要用测试签名代替正式分发签名。

遵守 [视觉规范](DESIGN.md)，说明引入资产的来源及授权。提交原创代码即同意按本项目 MIT 条款授权。讨论请针对问题和证据，尊重参与者隐私。
