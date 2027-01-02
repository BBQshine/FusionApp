# 🔧 构建

> 本文档由原 README 拆分而来，详细内容保持原样。返回 [README](../README.md)。

### 环境要求

| 项 | 版本 |
| --- | --- |
| JDK | 17 |
| Android SDK Platform | 35 |
| Android SDK Build-Tools | 35.0.0（模板脚本直接调用 `d8.bat` / `zipalign.exe` / `apksigner.bat`） |
| Gradle | 8.13（wrapper） |
| Android Gradle Plugin | 8.13.2 |

在根目录创建 `local.properties`（不要提交）：

```properties
sdk.dir=D\:\\Android\\Sdk
```

### 命令行构建

```bash
# Windows
gradlew.bat :app:assembleDebug

# macOS / Linux
./gradlew :app:assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（多 dex，未做 R8 裁剪；MD3 Debug 约 30MB）。

发布包：

```bash
gradlew.bat :app:assembleRelease
```

`app` 模块默认未配置签名，release 产物需要自行签名（Android Studio 的 `signingConfigs` 或 `apksigner`）。
模板模块的 release 包由脚本自动用 debug key 重签，无需额外配置。

也可以直接用 Android Studio 打开本目录 → Sync → Run。

### 构建链路

```text
:template:assembleRelease  ─►  template-release.apk（仅模块，不含引擎）
:template:injectEngineDex  ─►  template-release-injected.apk（过滤旧引擎 + 模块类 + 新 M3 闭包 → classes.dex/classes2.dex，重签）
:app:syncCoreTemplate      ─►  build/generated/templateAssets/app.apk
:app:mergeDebugAssets / packageDebug ─►  app-debug.apk（内嵌模板）
```

- `:app:preBuild` 与所有 `merge*Assets` 任务都依赖 `syncCoreTemplate`，因此无论从 Android Studio 还是命令行构建，都会先重建模板。
- 模板产物 `template-release.apk` 是“模块 APK”，**不能单独当模板用**；可安装 / 可打包的模板是 `template-release-injected.apk`，`assets/app.apk` 与它逐字节一致。
- 首次构建或切换分支后若报 `template-release.apk has no classes.dex`，先执行 `:template:clean`。
- T2 的 `template/engine/classes-filtered.dex` 由 `tools/FilterTemplateEngineDex.java` 生成：先构建 raw `template-release.apk`，把其中全部 `classes*.dex` 提取到临时目录，再以 `<engine/classes.dex> <agp-dex-dir> <output.dex>` 三个参数运行该工具（依赖 `app/libs/smali-dexlib2-3.0.9.jar` 与 `guava-31.1-android.jar`）；`injectEngineDex` 使用过滤后的 DEX。
