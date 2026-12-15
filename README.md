# MT 统一管理器

把四个「MT 管理器开源平替」项目的能力整合进**一个自包含全中文 APK**，并做一个**统一权限中心**。

## 整合方式
MP-Manager / Strata / FreeFileManager / OpenManager 技术栈（Java、Kotlin·Compose）与许可证（GPL-3.0、AGPL-3.0）不同，二进制无法整体合并。本工程是能力整合的独立实现：纯 Java + Android SDK，动态 UI，零第三方库、无网络权限、无广告无追踪、不主动安装应用，不内嵌上游二进制。

## 七个中文页签
- **双栏文件**：左右双栏、进入目录/上级、点文件菜单、栏间复制/移动、覆盖确认、重命名、回收站式删除、路径跳转、隐藏文件切换、按名排序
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
