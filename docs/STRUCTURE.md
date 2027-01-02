# 🧱 工程结构

> 本文档由原 README 拆分而来，详细内容保持原样。返回 [README](../README.md)。

```text
FusionApp/
├── app/                          # IDE 本体（:app，net.fusionapp）
│   ├── libs/
│   │   ├── fusionapp-libs.jar    # 未重编类字节码（参与编译；532 个源码类已剥离，0 个 ASM 补丁）
│   │   ├── fusionapp-libs-full.jar  # 原始全量 jar（工具基准，不参与编译）
│   │   ├── editor-0.24.4.aar     # sora-editor（已补丁选择柄滚动速度）
│   │   ├── editor-0.24.4-original.aar # 上游原始 AAR（patch 基准）
│   │   ├── kotlin-stdlib-2.2.21.jar
│   │   ├── collection-1.5.0.jar
│   │   ├── antlr4-runtime-4.9.1.jar # SoraEditor HTML/Java 语言模块运行时依赖
│   │   ├── apksig-8.13.2.jar     # Android 官方 APK 签名库（中文文件名 / v1 + v2 签名）
│   │   ├── hiddenapibypass-6.2.jar # LSPosed HiddenApiBypass（targetSdk 34 隐藏 API 豁免）
│   │   ├── dalvik-dx-16.0.1.jar  # AOSP dx DexMerger（DEX 合并迁移）
│   │   └── ARSCLib-1.4.0.jar    # ARSCLib（项目 AndroidManifest.xml 编译为二进制 AXML）
│   └── src/main/
│       ├── java/                 # 可编译的还原源码（LuaJava / 编辑器 / 调试台 / MCP 等，440 个 .java）
│       ├── res/                  # 全量资源（资源 ID 与原包对齐）
│       ├── assets/               # fusionproject、lua、preloadjs、project、manual/code.zip、pm/AndroidManifest.xml、lua_to_so/loader-arm64-v8a.so + loader-armeabi-v7a.so、dexmod.zip、code_editor/snippets.json 及 templates/modules/material-icons.zip
│       ├── jniLibs/               # arm64-v8a + armeabi-v7a 各 14 个 .so（共 28 个；新 lib.zip）
│       └── resources/lua/        # ★ 原包根目录的 22 个 lua，打包后回到 APK 根目录 lua/
├── template/                     # 打包模板（:template，net.fusionapp.core）
│   ├── engine/
│   │   ├── classes.dex           # 引擎字节码（已打补丁，不重编）
│   │   ├── classes-original.dex  # 原始引擎备份
│   │   └── original-app.apk      # 原始模板备份
│   ├── src/main/                 # CrashLogger / ErrorActivity / RuntimeCrashHandler / CrashReportFiles / PageEntryActivity / ConfigJsonBase64 / LuaCallbackFallback / HttpGuard / WebMediaPermission* / HiddenApiCompat / DexReadOnlyCompat 等源码 + 资源（含 lua/modules/class.lua）/ 清单 / lua / so
│   └── stable-ids.txt            # 模板资源 ID 表（3063 项）
├── decompiled/java/              # 无法编译的 jadx 参考源码（254 个 .java，不参与编译）
├── tools/                        # 逆向、补丁与校验脚本
├── gradle/ gradlew gradlew.bat   # Gradle 8.13 wrapper
├── build.gradle.kts              # AGP 8.13.2
├── settings.gradle.kts           # include(":app", ":template")
├── gradle.properties             # 关闭 release 资源优化等
├── docs/                         # 详细文档（功能 / MD3 / 版本 / 架构 / 验证 / 限制 / 工具）
└── README.md
```

> `app/src/main/assets/app.apk` **不再入库**：每次构建都由 `:template` 重新生成到
> `build/generated/templateAssets/` 后合并进 IDE。`app/src/main/resources/lua/` 必须保留在
> `resources`（复数）目录下，AGP 才会把内容打进 APK 根目录 `lua/`；`LuaActivity` 通过
> `getPackageCodePath()` 读取 zip 中的 `lua/...` 条目，位置不能改。
