# MT 统一管理器

把四个「MT 管理器开源平替」项目的能力整合进**一个自包含全中文 APK**，并做一个**统一权限中心**。

## 整合方式
MP-Manager / Strata / FreeFileManager / OpenManager 技术栈（Java、Kotlin·Compose）与许可证（GPL-3.0、AGPL-3.0）不同，二进制无法整体合并。本工程是能力整合的独立实现：纯 Java + Android SDK，动态 UI，零第三方库、无网络权限、无广告无追踪、不主动安装应用，不内嵌上游二进制。

## 八个中文页签
- **双栏文件**：左右双栏、进入目录/上级、点文件菜单、栏间复制/移动、覆盖确认、重命名、回收站式删除、路径跳转、隐藏文件切换、按名排序
- **源码库**：四份完整源码快照原样收录在 APK 的 assets（约 62MB、11000+ 文件），可浏览 ZIP 内文件树、按文件名过滤、读取任意源码文本、一键导出完整 ZIP 到 Download
- **APK 分析**：只读解析包名/版本、v1/v2/v3/v3.1 签名块、dex 数、so 架构、AXML 字符串池权限清单、ZIP 条目；可提取 APK 内文件
- **归档**：ZIP 浏览（防 Zip Slip）、解压到目录、把选中文件打包成 ZIP
- **编辑器**：文本查看/编辑/保存、十六进制查看（含 ASCII 侧栏）
- **权限中心**：所有文件访问 / 通知 / 安装未知应用 / 电池优化白名单 / Shizuku·Root 状态，逐项写明对应能力、就绪状态与一键跳转；Shizuku/Root 仅探测不提权
- **项目档案**：四张来源卡，含仓库、许可证、能力、本 APK 落点、边界
- **设置**：浅/深主题、隐藏文件、回收站清空、版本与边界说明

## 构建
GitHub Actions：aapt2 + d8 + zipalign + apksigner，固定密钥 `signing/mtunified.jks`（避免每次构建换证书导致覆盖安装冲突）。minSdk 26 / targetSdk 34，arm64 与全架构通用（纯 Java 无 native 库）。

## 边界
smali 回编译、ARSC/AXML 编辑、DEX 修改、7z/RAR/加密保险库、FTP/SMB/WebDAV、APK 签名与插件 SDK 需各自原生引擎，本 APK 只做只读分析与本地文件管理。逆向修改请仅针对自己拥有或获授权的安装包；GPL/AGPL 条款以上游仓库原文为准。


## v2.0 修复
1. **启动闪退**：根因是启动即走双栏页，`refresh()` 直接调 `listFiles()`，在未授权「所有文件访问」的 vivo/国内 ROM 上抛 `SecurityException` 且无兜底。现对所有文件访问做 `try/catch(SecurityException|Throwable)`，`onCreate`/`showPage`/`renderPage`/`PermCenter.check` 层层兜底，任何异常降级为友好提示页与「去权限中心」按钮，不再崩溃；无权限时双栏页顶部直接显示开启引导。
2. **体积落差**：v1 只有 37KB 的界面壳，不含上游内容；v2 把四份完整源码快照（main 分支，不含 .git 历史）原样收进 assets，APK 约 62MB，App 内可直接访问全部源码。

技术说明：四家是两套构建系统（Java / Kotlin·Compose）与 GPL-3.0/AGPL-3.0 许可证的完整 Android 工程，源码无法编译成同一个 App（资源、Manifest、许可证均冲突），故采用「完整源码收录 + 统一整合界面 + 应用内浏览/导出」，不内嵌上游二进制。

## v3.0.0 修复
1. **启动即显示「界面初始化被系统拦截」**：根因是 UI 工具方法 `button()` 内部已经 `content.addView`，而 22 处调用又套了一层 `content.addView(button(...))`，首次渲染必抛 `IllegalStateException: The specified child already has a parent`；更糟的是 `showPage()` 的兜底分支里也有同样写法，导致兜底再次抛异常、落到全局兜底页。与存储权限无关（截图里「管理所有文件」已是允许）。现 `button()` 只负责创建，统一由调用方挂载；兜底分支再加内层 try/catch，任何异常都不会二次抛出。
2. **签名冲突**：CI 现在对密钥指纹与 APK 证书做硬校验，期望值 `3a79e1338496ce7b765ff087dfd56b46c7fe06a255b3cfb0802455b6dd6bf00b`，不一致直接让构建失败，避免以后又生成换证书的包。版本升至 3.0.0 (versionCode 3)，并补 `requestLegacyExternalStorage` 兼容 Android 10。
