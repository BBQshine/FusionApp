# 🏗 逆向还原方案

> 本文档由原 README 拆分而来，详细内容保持原样。返回 [README](../README.md)。

官方包被 R8 混淆 / 裁剪，jadx 反编译出的类有一半无法直接编译（checked 异常未声明、包私有 Kotlin 内部类、`??` 残留、重复简单类名导入等）。逐个硬修成本高且容易改坏语义，因此采用以下策略。

### 1. 源码 + 字节码混合编译

1. `apktool` 解包 → 资源 / 清单 / assets 原样进入 `app/src/main`。
2. `jadx` 反编译；`dex2jar` 把 dex 合成 `fusionapp-libs-full.jar`。
3. 用 `javac` 迭代编译 jadx 源码：能编译的留在 `app/src/main/java`（现为 440 个 `.java`，其中 #242–#250 新增从 jar 还原的高价值源码类及内部类，#264–#270 新增 IdePreviewGuard / ModuleImporter / ProjectSectionDecoration；#272 新增 SigningSecretCipher；#285–#290 新增 ui/e/l,m,o,r,s、AboutActions、AboutHtmlActivity、MaxHeightNestedScrollView），编不过的移到 `decompiled/java/`（254 个，仅参考）。
4. 从全量 jar 中删除已重编的 class 与 R 类，得到 `app/libs/fusionapp-libs.jar`，作为“其余所有类”的字节码来源参与 dex。

这样产物中每个类只出现一次：没有 duplicate class，也不需要为几千个三方类补源码。jar 里的 `R$styleable` 以私有类 `net.fusionapp.RStyleable` 的形式保留（避免与 AGP 生成的 `R$styleable` 冲突，Release 构建也不会重复定义），自定义 View 运行期使用它。

### 2. 资源 ID 对齐（关键）

原包字节码里的 `R.id.xxx` 已被烧成数字常量，重复编号会指向别的资源。工程通过 aapt2 的 `--stable-ids` 强制使用原包 ID：

```kotlin
androidResources {
    additionalParameters += listOf(
        "--stable-ids", rootProject.file("tools/stable-ids.txt").absolutePath
    )
}
```

- `app`：`tools/stable-ids.txt`（4510 条，来自原包 `resources.arsc` / `public.xml`）
- `template`：`template/stable-ids.txt`（3063 项）

### 3. 字节码链接修复

jadx 会给混淆成员起新名字，而保留的 jar 字节码仍按原名字引用，直接编译会在运行期触发 `NoSuchFieldError` / `NoSuchMethodError`。已补回字段、桥接方法与枚举别名（8 个文件、12 处），并用 （历史校验工具 MemberDiff / VerifyLinks 已在 #253 清理，当前以完整构建与主机测试为回归）。

早期 jadx 反编译失败留下的 `Method not decompiled` 桩逐步由手写源码替代（如 `LuaInvocationHandler.invoke` 在 #248 已还原为源码）；`tools/check_stubs.py` 仍作为回归闸门。`decompiled/java/` 保留为参考。

### 4. 全量 ASM 补丁退役与 jar 源码化（#242–#250）

- r40 前 `app/libs/fusionapp-libs.jar` 还提供大量未重编类，并靠 ASM 补丁修改其中的 `EditorActivity` / `ProjectBuilder` / `core.h` / `MainActivity` 等。r40 前累计的 37 个活动补丁已全部退役：原补丁目标与其余可还原类逐步反编译为 `app/src/main/java` 源码（`tools/compiled-classes.txt` 记录 532 个被剥离的类名），`tools/rebuild_jar.py` 的 `steps = []`，不再向 jar 注入任何字节码补丁。
- `tools/rebuild_jar.py` 现在的流程：编译 `PatchSoraEdgeScroll.java`（供 `patch_editor_aar.py` 复用）与 `RenameStyleable.java`；按 `tools/compiled-classes.txt` 从 `fusionapp-libs-full.jar` 剥离已由源码实现的 532 个类、21 个 R 类、39 个与 sora-editor 重复的 kotlin 类、12 个旧图标设计类；保留并重命名 `net.fusionapp.RStyleable`。当前产物 10,164 条目 / 10,742,839 字节，`MainActivity` 已不在 jar 中。
- 源码化涉及（按批次）：设置页 Fragment（`ui.f.f.a`）→ MineFragment / MineViewModel → 新建工程对话框 → ProjectFragment / ProjectAdapter → `LuaDexLoader` / `RSASecurity` / 权限桥接 Receiver → `project.b` / `project.g` → `ProjectBuilder` / `LuaInvocationHandler` → `EditorActivity` / 默认包 `d` / `FusionActivity` / `d.b.n` / `DexMaker` / AgentWeb `o` / `v0` / `FusionUiCoreManger` / about / SSL fragment `m` / `core.h` / EditorRestoreGuard → 最后 `MainActivity` 与 `PatchStorageAccess`。所有旧 `Patch*.java` 与一次性脚本已在 #253 清理（只保留被 AAR 脚本复用的 `PatchSoraEdgeScroll.java`）。
- `tools/PATCHES.md` 保留退役清单；历史 37 个补丁（EngineToast、RsaSecurity、打包 / 签名 / 页面校验、EditorTabs、ProjectPin、StorageAccess 等）的功能现在都在对应 Java 源码中实现或在后续版本被替换。旧 `README.old.md` #240–#253 记录逐步迁移与真机回归。

### 5. 模板引擎不重新编译

把引擎 dex 经 dex2jar 转回 jar 再交给 D8 会破坏个别类的校验器语义（实测 `WindowInsetsCompat$BuilderImpl29` 在 Android 15 上 `VerifyError`，模板一启动就崩）。因此：

- 引擎保留原始 dex（`template/engine/classes.dex`，未被改写），T2 用 `tools/FilterTemplateEngineDex.java` 在 DEX 层只过滤掉被新 Material 3 闭包 / 模板模块覆盖的旧库类（保留旧引擎业务类 2,426 类）；补丁仍通过 apktool 改 smali 生成，不把引擎 dex 转回 jar 重编。
- 模板模块编译 `CrashLogger` / `LuaErrorRecovery` / `LuaCallbackFallback` / `HttpGuard` / `WebMediaPermission*` / `WebVideoFullscreenHelper` 等类。
- `injectEngineDex` 用 build-tools 的 `d8.bat` 把过滤后的引擎 dex、AGP 生成的 Material 3 依赖闭包 dex 与模块 class 合并成 `classes.dex` / `classes2.dex`（当前 2 个 DEX；raw `template-release.apk` 中全部 `classes*.dex` 都参与合并）。
- D8 合并不会重新编译引擎类（合并前后引擎指令一致），只替换被新闭包覆盖的库类并新增模板模块自己的类（`CrashLogger`、`LuaErrorRecovery`、`LuaCallbackFallback`、`HttpGuard`、`WebMediaPermission*`、`WebVideoFullscreenHelper` 等）。

引擎补丁记录（由 `tools/patch_template_*.py` 生成）：

| 补丁 | 效果 |
| --- | --- |
| `patch_template_luaapp.py` | `LuaApplication` 不再在手机根目录创建 `/sdcard/AndroLua`，改用 App 私有目录 |
| `patch_template_crash.py` | Lua / 引擎错误写入 `files/crash/lua-*.log`，不再弹 Toast；`Invalid base64 text` 时自愈 |
| `patch_template_webview.py` | WebView 渲染进程被杀后重建页面，避免回到前台白屏 / 卡死 |
| `patch_template_ssl.py` | SSL 错误弹窗把错误码转成字符串 |
| `patch_template_pager_cast.py` | `getFragment` 适配器类型 / 越界保护 |
| `patch_template_lua_callback.py` | Lua 回调异常时回退 WindowInsets 实例 |
| `patch_template_http_guard.py` | 模板 HttpTask 在建立连接前调用 `HttpGuard`；检测命中后请求直接失败（不再改写 URL 为百度） |
| `patch_template_webview_guard.py` | 模板 WebView（LuaWebView / FusionCoreWebView / AgentWeb / WebInterface）注册与请求预检；阻断时返回本地 503 并停止加载 / 禁止联网 |
| `patch_template_video_fullscreen.py` | 模板 WebView 视频全屏：隐藏系统栏、退出恢复方向 |
| `patch_template_webview_permissions.py` | 模板 WebView `onPermissionRequest`：处理相机 / 麦克风权限 |
| `patch_template_dex_readonly.py` | 模板 `LuaDexLoader.loadDex` 在 `new LuaDexClassLoader` 前调用 `DexReadOnlyCompat.prepare` 并替换为内部只读副本（targetSdk 34） |
| `patch_template_luajava_compat.py` | `FusionApplication.onCreate` 调用 `HiddenApiCompat.install()`；`DexMaker.generateClassLoader` 开头 `File.setReadOnly()` |
| `patch_template_welcome_settings.py` | 移除 `WelcomeActivity.onCreate` 的 `isTaskRoot()` early-finish 分支，修复系统设置入口可能白屏 |

### 6. 关闭 release 资源优化

`gradle.properties` 中必须保留：

```properties
android.enableResourceOptimizations=false
```

否则 aapt2 的 `--shorten-resource-paths` 在 Windows 上会把不同资源压成仅大小写不同的短名（`res/FU.xml` 与 `res/fu.xml`），导致 drawable 指向错误文件、打包出的 App 启动白屏。

### 7. 模板 assets 构建时生成

`assets/app.apk` 不再是源码文件：`syncCoreTemplate` 每次构建先清空 `build/generated/templateAssets`，
再把 `template-release-injected.apk` 复制为 `app.apk`，由 AGP 作为额外 assets 源合并进 IDE。
