<div align="center">

![visitors](https://visitor-badge.laobi.icu/badge?page_id=BBQshine.FusionApp)

# FusionApp 3.0.0

**Material Design 3 版 · 逆向重建的 Android Studio 工程**

[![Release](https://img.shields.io/github/v/release/BBQshine/FusionApp?style=flat-square&label=release)](https://github.com/BBQshine/FusionApp/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%206.0%2B%20%C2%B7%20arm64--v8a%20%2F%20armeabi--v7a-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/BBQshine/FusionApp)
![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![Gradle](https://img.shields.io/badge/Gradle-8.13-02303A?style=flat-square&logo=gradle&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-8.13.2-4285F4?style=flat-square)

</div>

---

## 简介

FusionApp 是一款运行在 Android 手机上的 **Lua 应用开发 IDE**：在手机上新建工程、编写 Lua 代码与界面配置，然后一键打包成独立的 APK。

本仓库是 **FusionApp 3.0.0**（`net.fusionapp`，versionCode 60，minSdk 23 / targetSdk 34 / compileSdk 35）的完整逆向重建工程，当前主线已完成 **Material Design 3** 升级（IDE 与模板均使用 Material 1.13.0）。最初基于官方 **2.0.0-beta8.7.2**（versionCode 27）APK 还原；官方包经过 R8 混淆与裁剪，本项目以原版 APK 为基准，还原了资源、清单、Lua 脚本与可编译 Java 源码，目标是 **能直接用 Android Studio 打开、Sync、编译、安装运行**。

- 🧱 两个模块：`app`（IDE 本体）+ `template`（打包模板）
- ✅ 37 个历史 ASM 补丁全部退役，原补丁目标已源码化；`rebuild_jar.py` 当前 steps 为空
- 🧪 真机（Android 15）验证：预览、调试台、打包、安装、MD3 主题等
- 📱 支持 **arm64-v8a / armeabi-v7a**，Android 6.0（API 23）及以上

> 📌 本仓库仅用于学习、研究 Android 逆向与工程重建，请勿用于商业分发。详见[声明与致谢](#-声明与致谢)。

> **版本提示**：`main` 为 **3.0.0（MD3）**，最新 Release 为 `v3.0.0-r46`（3.0.0 / versionCode 60）；上一版 `v2.1.15-r45`（2.1.15，MD2 主线）保留作历史版本。旧版 main 归档在 `archive/main-2.1.15`。

---

## ✨ 主要特性（摘要）

- **工程管理**：新建 / 打开 / 导入工程；首页置顶、左滑操作与「置顶 N / 全部 M」分组；项目回收站（可撤销 / 恢复 / 清空）；主页「导入模块」（目录 / `.fam` / `.zip` / `.module`）。
- **Lua 代码编辑器**：sora-editor 0.24.4；语法高亮 / 补全 / 格式化 / 缩进参考线；文件树、内联搜索、选中区交互、底部留白、自定义配色；可自定义快捷符号栏。
- **界面与清单**：页面 / 布局可视化配置；完整 `AndroidManifest.xml` 预设编辑，ARSCLib 编译为最终二进制清单；签名密钥（默认证书 / 项目 JKS，密码经 Android Keystore 加密）。
- **打包**：每工程独立打包配置（9 项开关）；实时日志（进度、自动滚动、保存并分享）；APK 输出文件夹（SAF）；DEX 迁移 / DEX 重新划分；模板 T2 全量 MD3。
- **预览与调试**：项目预览 / 单文件预览（携带工程 libs）、调试台、IDE 预览安全拦截（设置可关闭）、MCP 服务（41 个工具）。
- **工具页**：代码手册、独立代码编辑器、DEX 仓库、源码备份 / 还原（`.fap`，不包含 `.signing`）、Lua 教学手册。
- **Material Design 3**：Material 1.13.0、M3 主题 / 色板 / 组件、动态取色（Android 12+，默认关闭、仅 IDE）、theme JSON → M3 角色联动、模板 MD3。
- **设置**：搜索设置、主题模式（跟随系统 / 浅色 / 深色）、恢复默认、回收站位置、APK 输出文件夹、IDE 预览安全拦截、动态取色等。

> 完整的逐项功能说明见 [docs/FEATURES.md](docs/FEATURES.md)，MD3 升级细节见 [docs/MD3.md](docs/MD3.md)。

---

## 📥 下载与安装

- **当前版本**：`3.0.0` / versionCode 60（`main`，MD3 主线）
- **最新 Release**：`v3.0.0-r46` — `FusionApp-3.0.0-r46-arm64.apk`，30,287,926 字节，SHA-256 `be5564cb831e8772b398c15c962c979c1ade67da58214c6d609d0ca2bffd8368`
- **上一 Release**：`v2.1.15-r45`（2.1.15 / versionCode 55，旧 MD2 主线）
- Releases 页面：<https://github.com/BBQshine/FusionApp/releases>
- 历史版本 APK、大小、SHA-256 与 tag 对照见 [docs/RELEASES.md](docs/RELEASES.md)

安装要求：Android 6.0（API 23）及以上。本仓库签名与官方不同，**无法覆盖安装官方 FusionApp**（如已安装官方版请先卸载）；可覆盖安装本仓库此前的同签名版本（versionCode 更高时）。需要 3.0.0 可直接下载最新 Release（`v3.0.0-r46`）或本地构建（见下文「构建」）。

---

## 🔧 构建

| 项 | 版本 |
| --- | --- |
| JDK | 17 |
| Android SDK Platform | 35 |
| Android SDK Build-Tools | 35.0.0 |
| Gradle | 8.13（wrapper） |
| Android Gradle Plugin | 8.13.2 |

根目录创建 `local.properties`（不要提交）：

```properties
sdk.dir=D\:\Android\Sdk
```

```bash
# Windows
gradlew.bat :app:assembleDebug

# macOS / Linux
./gradlew :app:assembleDebug
```

- Debug 产物：`app/build/outputs/apk/debug/app-debug.apk`（多 dex，未做 R8 裁剪）
- Release：`gradlew.bat :app:assembleRelease`；`app` 模块未配置 `signingConfigs`，release 包需自行签名（Android Studio 或 `apksigner`）
- 打包模板由构建自动生成：`:template:assembleRelease` → `:template:injectEngineDex` → `:app:syncCoreTemplate` → 内嵌到 IDE；`app/src/main/assets/app.apk` 不入库，也不要手改
- 首次构建或切换分支后若报 `template-release.apk has no classes.dex`，先执行 `:template:clean`
- 也可以直接用 Android Studio 打开目录 → Sync → Run

更详细的构建链路与模板机制见 [docs/BUILD.md](docs/BUILD.md)。

---

## 🧱 工程结构

```text
FusionApp/
├── app/                    # IDE 本体（:app，net.fusionapp）
│   ├── libs/               # fusionapp-libs.jar / full jar、sora-editor AAR、本地依赖库
│   └── src/main/           # java / res / assets / jniLibs / resources/lua
├── template/               # 打包模板（:template，net.fusionapp.core，T2 全量 MD3）
│   ├── engine/             # classes.dex / classes-original.dex / classes-filtered.dex / original-app.apk
│   └── src/main/           # 模板 Java 兼容源码 / 资源 / 清单 / lua / so
├── baselineprofile/        # IDE Baseline Profile
├── templatebaselineprofile/# 模板 Baseline Profile 采集
├── decompiled/java/        # 无法编译的 jadx 参考源码（不参与编译）
├── tools/                  # 逆向 / 构建 / 校验 / host-tests（见 docs/TOOLS.md）
├── docs/                   # 详细文档（功能 / MD3 / 版本 / 架构 / 验证 / 限制 / 工具）
├── README.md
└── ...
```

完整目录说明见 [docs/STRUCTURE.md](docs/STRUCTURE.md)。

---

## 🏗 逆向与实现（摘要）

- **源码 + 字节码混合**：`apktool` 解包资源 / 清单 / assets；`jadx` 还原可编译源码；`dex2jar` 生成 `fusionapp-libs-full.jar` 作为未源码化类的字节码来源。
- **资源 ID 对齐**：`aapt2 --stable-ids` 固定资源 ID；`tools/stable-ids.txt`（4510 项）与 `template/stable-ids.txt`（3063 项）。
- **ASM 补丁退役**：37 个历史补丁全部还原为 Java 源码；`rebuild_jar.py` 仅剥离源码类、R 类、sora 重复类与旧库，保留 `RStyleable`。
- **MD3**：`app` 使用 Material 1.13.0 Maven 依赖，旧 Material / AppCompat / Core 资源与类从仓库剥离；模板 T2 保留旧引擎业务 DEX，用新 Material 闭包重建。
- **模板引擎**：`template/engine/classes.dex` 是预编译的引擎 DEX，不重编译；`classes-filtered.dex` 为 T2 过滤后的引擎 DEX。

详细说明见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

---

## ⚠️ 已知限制（摘要）

- **真机验证范围**：主要在 Android 15（API 35）验证，未覆盖 Android 6 / 10 等旧系统的全量回归。
- **动态取色仅 IDE**：生成应用不启用系统动态取色，配色由工程 `theme.json` 派生 M3 色板；`theme.json` → M3 资源覆盖依赖 Android 11+，Android 10 及以下使用静态 M3 色板与 accent。
- **模板 MD3 边界**：模板保留旧引擎业务 / Lua / WebView DEX，Material 闭包之外的旧 AndroidX 库（Preference / Navigation / Media / WebKit 等）仍保留旧类与资源。
- **Release 签名**：`app` 模块未配置 `signingConfigs`，release 产物需自行签名。
- **jar 与历史**：`app/libs/fusionapp-libs.jar` 仍包含未源码化的混淆 / 第三方类；`fusionapp-libs-full.jar` 是字节码基准。原版基准 APK 已不再收录于仓库。

完整清单见 [docs/LIMITATIONS.md](docs/LIMITATIONS.md)。

---

## ❓ 常见问题

**Android Studio 打开后 Sync 失败 / 找不到 SDK？**  
在根目录创建 `local.properties` 写入本机 `sdk.dir`；确保已安装 SDK Platform 35 与 Build-Tools 35.0.0。

**构建时报 `template-release.apk has no classes.dex`？**  
模板产物被旧构建污染，执行 `gradlew :template:clean` 后重新构建。

**`app-release.apk` 安装不上？**  
`app` 模块未配置签名，需要自行签名；并注意 `versionName` / `applicationId`。

**打包出来的 App 闪退 / 白屏？**  
查看 `Android/data/<包名>/files/crash/`：Lua / 引擎错误为 `lua-*.log`，Java 崩溃为 `crash-*.log`。

**为什么 IDE 预览有“调试”药丸，打包 App 没有？**  
调试台（`net.fusionapp.debug.*`）只编译进 IDE，打包 App 使用模板引擎。

**为什么仓库里有 20+ MB 的 jar？**  
`fusionapp-libs-full.jar` 是字节码基准，用于重建 / 校验 `fusionapp-libs.jar`；原版基准 APK 已不再入库。

**需要改 `assets/app.apk` 吗？**  
不需要，也不应该手改；修改模板请改 `template/src/main/...`，构建时自动生成并同步。

---

## 📚 详细文档

| 文档 | 内容 |
| --- | --- |
| [功能特性](docs/FEATURES.md) | 全部功能清单与细节 |
| [Material Design 3 升级](docs/MD3.md) | M3 主题 / 组件 / 模板 / 动态取色 / 迁移说明 |
| [下载与版本](docs/RELEASES.md) | 历史 Release、SHA-256、tag 对照 |
| [工程结构](docs/STRUCTURE.md) | 完整目录树与资源说明 |
| [构建](docs/BUILD.md) | 构建环境 / 链路 / 产物 |
| [逆向与还原方案](docs/ARCHITECTURE.md) | 技术实现细节 |
| [验证结果](docs/VERIFICATION.md) | 历史验证记录 |
| [修复与改进记录](docs/CHANGELOG.md) | 版本变更日志 |
| [已知限制](docs/LIMITATIONS.md) | 完整限制清单 |
| [工具脚本](docs/TOOLS.md) | `tools/` 说明 |

---

## 📄 声明与致谢

- **版权**：FusionApp 的版权归原作者所有。本仓库是对公开 APK 的逆向学习与工程重建，不提供任何商业授权，请勿用于商业分发；如相关权利人认为不妥，请联系删除。
- **第三方组件**：
  - [sora-editor](https://github.com/Rosemoe/sora-editor) — LGPL-2.1（以 AAR 形式链接使用）
  - Kotlin stdlib、androidx.collection — Apache-2.0
  - [HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) — Apache-2.0（IDE 与模板内置 `hiddenapibypass-6.2.jar`）
  - Material Components 1.13.0 / AndroidX 等 — Apache-2.0 等各自许可
  - 其余 AndroidX / Material / Firebase 等类来自原始 APK，版权归各自作者所有
- **许可证**：本仓库未声明开源许可证（没有 `LICENSE` 文件）。
- **工具**：本项目使用了 apktool、jadx、dex2jar、D8、ASM 等开源工具完成还原与校验，在此致谢。
- **说明**：逐轮修复日志保存在本地 `README.old.md` / `README_MD3.md`（不随仓库提交）；历史版本当时共 52 节的 README 保留在 git 历史中（[396f9bf 的 README.md](https://github.com/BBQshine/FusionApp/blob/396f9bf/README.md)）；本 README 为整理精简版，详细内容见 `docs/`。
