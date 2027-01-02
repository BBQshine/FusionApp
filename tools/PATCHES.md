# ASM / DEX 补丁说明与最小回归清单

> 当前状态：活动补丁 **2** 个——`PatchGlideRecycledCache`（`tools/rebuild_jar.py`
> 的 `steps`，修改 app 内 vendored Glide）与 `PatchTemplateGlide`（模板引擎
> `template/engine/classes-filtered.dex`，并已接入 `FilterTemplateEngineDex`
> 重新生成流程）；其余 ASM 补丁均已退役。`tools/rebuild_jar.py` 每次重建都会校验
> 每个 step 至少改变一个条目。仅保留 `PatchSoraEdgeScroll.java` 供
> `patch_editor_aar.py` 修改 sora 编辑器 AAR。
>
> 2027-01-02 追加：`PatchGlideRecycledCache` / `PatchTemplateGlide` 让
> `LruResourceCache.put(Key, Resource)` 捕获 `RuntimeException` 并返回 null，
> 修复 Glide 释放请求时将已被 Lua 运行时回收的 Bitmap 写入内存缓存而抛
> `Cannot obtain size for recycled Bitmap` 导致 Activity `onDestroy` 崩溃的问题
> （app 预览引擎与模板生成的应用都会触发）。
>
> 2026-12-31 追加：固定图标文件名适配把
> `net.fusionapp.editor.ui.fragment.x.g0`（含 `g0$a..g0$c`）与
> `net.fusionapp.core.loader.StorageLoader` 还原为源码，`compiled-classes.txt`
> 变为 512 个类名；活动 ASM 补丁仍为 0 个。

`app/libs/fusionapp-libs.jar` 仍由 `tools/rebuild_jar.py` 从
`app/libs/fusionapp-libs-full.jar` 重建：

1. 按 `tools/compiled-classes.txt`（当前 512 个类名）剥离已有 Java 源码实现的类；
2. 剥离 R 类和与 sora 重复的 kotlin 类；
3. 注入完整 `R$styleable` 并重命名为 `net.fusionapp.RStyleable`。

`compiled-classes.txt` 已从被 Git 忽略的 `build/` 移到受版本管理的 `tools/`；
不要改回 `build/compiled-classes.txt`。

重建命令（JDK 17 在 PATH）：

```powershell
$py = 'C:\Users\Administrator\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'
& $py tools\rebuild_jar.py
```

`rebuild_jar.py` 的 `steps` 和历史补丁检查流程保留用于兼容/回溯：若未来重新启用
ASM 补丁，仍必须把补丁加到 `steps`，并保留“补丁必须至少改变一个条目”的校验。
当前保留的两个补丁类源文件 `PatchSoraEdgeScroll.java`（供 AAR 脚本复用）与
`RenameStyleable.java` 会编译进 `build/tools`，但只有后者参与 jar 重建。
纯逻辑回归可在主机运行 `tools/host-tests/run-host-tests.ps1`。

已退役的补丁（源码已清理；以下仅为历史记录，不再加入 `steps`）：

- `PatchSettingsToolbar`：设置页 Fragment（`net.fusionapp.ui.f.f.a` 及内部类 `a$a`）
  已还原为 `app/src/main/java/net/fusionapp/ui/f/f/a.java`。
- `PatchMineManualRedirect`、`PatchMcpEntry`、`PatchMineNightModeSync`：Mine 页
  `net.fusionapp.ui.f.d.a` / `net.fusionapp.ui.f.d.b` 及内部类 `a$a..a$e` 已还原为
  `app/src/main/java/net/fusionapp/ui/f/d/a.java` 与 `b.java`（LuaManualActivity 跳转、
  MCP 入口和 onResume 的开关同步都已写入源码）。

- `PatchDefaultProjectPackage`、`PatchDefaultProjectPackageFallback`：新建工程对话框
  `net.fusionapp.ui.f.e.a` 及内部类 `a$a..a$c` 已还原为
  `app/src/main/java/net/fusionapp/ui/f/e/a.java`（默认前缀 `com.example.%s` 与空名回退
  `com.example.app` 都在源码里）。

- `PatchProjectListRefresh`、`PatchProjectPin`：`net.fusionapp.ui.f.e.b`（ProjectFragment）
  及内部类 `b$a..b$f`、`b$e$a`，以及 `net.fusionapp.ui.adapter.f` 已还原为
  `app/src/main/java/net/fusionapp/ui/f/e/b.java` 与 `ui/adapter/f.java`
  （列表刷新、置顶菜单/排序、卡片“置顶”标记与底色都在源码里；导出改用手动工作线程，
  不再依赖 Kotlin 协程内部类）。

- `PatchRsaSecurity`、`PatchDexReadOnlyJar`、`PatchPermissionReceiverFlags`：
  `com.androlua.util.RSASecurity`、`com.androlua.LuaDexLoader`、
  `com.yanzhenjie.permission.bridge.c`（及内部接口 `c$a`）已分别还原为
  `app/src/main/java/com/androlua/util/RSASecurity.java`、
  `app/src/main/java/com/androlua/LuaDexLoader.java`、
  `app/src/main/java/com/yanzhenjie/permission/bridge/c.java`。

- `PatchProjectPermissionBootstrap`：`net.fusionapp.project.b`（新建工程）与
  `net.fusionapp.project.g`（工程模型）已还原为
  `app/src/main/java/net/fusionapp/project/b.java`、`g.java`；权限文件初始化直接调用
  `PermissionXml.ensureDefault/ensure`。

- `PatchBuilderAssetsIcon`、`PatchPackagingPermissionXml`、`PatchPackagingGuard`、
  `PatchDexMigration`、`PatchLuaToSoHook`、`PatchApkV2Signing`、
  `PatchPackagingManifestPreset`、`PatchPackagingModuleCleanup`：
  `net.fusionapp.project.c`（ProjectBuilder）及内部类 `c$a..c$f` 已还原为
  `app/src/main/java/net/fusionapp/project/c.java`，上述打包 hook 全部写入源码。

- `PatchLuaCallbackFallback`：`com.luajava.LuaInvocationHandler` 已还原为
  `app/src/main/java/com/luajava/LuaInvocationHandler.java`，异常路径直接调用
  `LuaCallbackFallback.fallback(returnType, args)`。

- `PatchEditorPageState`、`PatchEditorTabs`、`PatchProjectBuildUi`：
  `net.fusionapp.editor.ui.activity.EditorActivity` 及旧内部类已还原为
  `app/src/main/java/net/fusionapp/editor/ui/activity/EditorActivity.java`。页面切换直接调用
  `EditorPageState.onPageChanged`，页签显示/当前页/清除直接调用
  `EditorTabs`/`EditorTabIndicator`，打包入口直接调用 `ProjectBuildUi.open`。
  默认包 `d` 因 Java 命名包不能直接引用，源码通过已有的 `d.r` 伴生对象反射创建并调用其
  `w(File)`/`x(File)`。

- `PatchManifestPermissionEntry`、`PatchProjectSigningFeature`、`PatchAppConfigManifestSync`：
  默认包 `d`（项目清单/App 配置 Fragment）及旧内部类已还原为
  `app/src/main/java/d.java`。权限入口直接打开 `PermissionEditorActivity`，签名入口直接
  `SigningKeyEntryBinder.bind`，保存时同步 `AndroidManifest.xml`，退出时写回 `app.json`
  并刷新主页。原 jar 中无调用方的权限清单 `r()` 与旧 `d$e` 未保留。

- `PatchIdeFusionActivityState`：`net.fusionapp.core.FusionActivity` 已还原为
  `app/src/main/java/net/fusionapp/core/FusionActivity.java`，`onCreate` 仍向父类传
  `null`，预览界面的动态 fragment 不会走旧 FragmentStore 恢复。原 `u/v/w` 入口因顶层
  辅助类 `core.a`/`core.b` 仍会调用而保留，内部改用 lambda；原 `LuaException`/解析异常的
  checked 声明在当前编译 API 中不存在，源码用 `catch (Exception)` 判定后只处理原类型。

- `PatchDeleteFileConfirm`：`net.fusionapp.d.b.n`（文件浏览器）及其内部类已还原为
  `app/src/main/java/net/fusionapp/d/b/n.java`。删除确认改用
  `DeleteFileConfirmText.message`、`R.string.delete`，并将原算术验证标志固定为 false。
  原 jar 的 `n$c` 类名和公开 `b/d/f` 回调方法保留（jar 内三个辅助类仍引用它）；
  它们尝试构造的 jar 内辅助类构造器在当前编译 API 中不可见，因此行为已直接写在源码里。

- `PatchCglibDexReadOnlyJar`：`com.android.cglib.dx.DexMaker` 及内部声明类已还原为
  `app/src/main/java/com/android/cglib/dx/DexMaker.java`；
  `generateClassLoader` 在加载前调用 `jar.setReadOnly()`。旧 `access$` 合成访问器
  无需保留（源码嵌套类可直接访问私有字段）；`generateAndLoad` 的旧字节码在没有 throws
  声明时直接抛 IOException，当前源码补齐了 `throws IOException`，方法描述符不变。

- `PatchAgentWebPermission`、`PatchAgentWebVideoFullscreen`：
  `net.fusionapp.core.webcore.o`（AgentWeb 默认 ChromeClient）及旧的
  `o$a`/`o$b` 回调，以及 `net.fusionapp.core.webcore.v0` 已还原为
  `o.java`、`v0.java`。`onPermissionRequest` 直接调用
  `WebMediaPermissionHelper.request`，`onShowCustomView` 在委派前调用
  `WebVideoFullscreenHelper.enter`，`v0.b()` 最后调用
  `WebVideoFullscreenHelper.exit`。原点击监听/地理权限已改为源码内联回调，
  但 `o.k(...)` 等仍被 jar 内辅助类引用的入口保留。

- `PatchFusionUiCoreManager`：`net.fusionapp.core.ui.FusionUiCoreManger` 及
  `ParserException` 已还原为
  `app/src/main/java/net/fusionapp/core/ui/FusionUiCoreManger.java`。
  `getFragment()` 在 pager/adapter 为空、非引擎 adapter、下标越界或 item 不是
  `IFusionPage` 时返回 null。为适配当前编译 API，`t/s/r` 的旧字节码直接抛
  `ParserException` 但无 throws 声明，源码补上了 `throws ParserException`。

- `PatchAboutProjectUrl`：`net.fusionapp.ui.fragment.about.a` 及其内部类已还原为
  `app/src/main/java/net/fusionapp/ui/fragment/about/a.java`。首项“加入群组”沿用已打补丁的
  公共图标，并在 `h()` 中直接调用 `ProjectUrl.open(requireActivity())`，不再进入群组下载
  分支。Java 不允许成员类型与外围类同名，原嵌套枚举 `a` 改名为 `Action`（仅包内可见，
  旧外部类只引用 `about.a.j.a()`，不受影响）；旧 switch-map 类 `about.b` 一并剥离。

- `PatchSslErrorMessage`：`net.fusionapp.core.ui.fragment.m`（AgentWeb 页面）及
  `m$a`/`m$b`/`m$b$a..`/`m$c` 已还原为
  `app/src/main/java/net/fusionapp/core/ui/fragment/m.java`。SSL 对话框使用
  `String.valueOf(sslError.getPrimaryError())` 调用 `setMessage(CharSequence)`。
  由于 `fragment.a` 仍以 `m$b` 为实现类型、`fragment.b/c` 仍调用 `m$c` 的静态
   `d/e` 处理器，源码保留这两个具名嵌套类及其公开/包内方法；其余匿名回调改为
   lambda/匿名类，`fragment.d/e` 使用的 `m.t/r` 入口也保留。

- `PatchEngineToast`、`PatchLuaDestroyGuard`：`net.fusionapp.core.h` 及其 Handler/JavaFunction
  辅助类已还原为 `app/src/main/java/net/fusionapp/core/h.java`。
  `n(String, Exception)` 直接调用 `DebugConsole.showEngineError`，生命周期 `ON_DESTROY`
  清理使用 `LuaStateGcGuard`。`LuaException` 的 checked throws 在当前编译 API 中不再声明，
  脚本执行源码用显式 `LuaException` 处理非零状态并在相应边界捕获；`loadLib` 采用受控的
  unchecked rethrow 保持原异常类型。Vineflower 输出的 `d`/`e`/`runFunction` 与 `doFile`
  已结合字节码修正（尤其 `doFile(String)` 委托给变参重载）。

- `PatchEditorRestoreGuard`：`net.fusionapp.editor.ui.fragment.x.h0`、
  `j0` 与 `net.fusionapp.e.c.a` 已还原为
  `app/src/main/java/net/fusionapp/editor/ui/fragment/x/h0.java`、
  `j0.java`、`app/src/main/java/net/fusionapp/e/c/a.java`。
  `h0.G()` 使用 `ViewConfigRestoreGuard.preferConfig/safeViewPager`，末尾安装
  `observeWhenReady`；`j0` 通过 `ProjectPageStateBridge.install/restore` 保存/恢复
  page info，标题使用 `setTitleIfPresent/setSubtitleAndApplyTitle`；编辑模型构造函数
  `takePendingProject()`。旧包内 lambda 辅助类已改为等价 lambda，同时保留旧辅助类
  仍调用的 `h0.t/v/x/z/B/D/F` 和 `j0.u/w/y/A` 入口。

- `PatchStorageAccess`：最后一个活动补丁，`net.fusionapp.MainActivity` 及
  `MainActivity$a..m`（含嵌套内部类）已还原为
  `app/src/main/java/net/fusionapp/MainActivity.java`。`I()` 开头保留
  `StorageAccessCompat.requestIfNeeded(this)`，`x()` 与 `onOptionsItemSelected`
  的两处权限门直接使用 `StorageAccessCompat.hasStorageAccess`；启动后台线程、
  权限请求、`.fap` 导入、协议弹窗与 Snackbar 回调均保留。原 Kotlin 协程导入状态机
  改为等价的后台线程 + `runOnUiThread`，旧 `MainActivity$*` 全部从重建 jar 剥离。

上述类都通过 `tools/compiled-classes.txt` 从重建的 jar 中剥离。当前实际应用 0 个补丁。

当前没有活动补丁，因此没有最小回归表项。

## 主机测试

纯逻辑的主机测试在 `tools/host-tests/`，不依赖设备：

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools\host-tests\run-host-tests.ps1 -SkipDexTests
powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools\host-tests\run-host-tests.ps1
```

- `ProjectPinOrderTest`：置顶排序（置顶按置顶顺序在前，其余保持相对顺序）。
- `PageGuardScriptTest`：fail-closed 页面校验脚本文本与转义。
- `ProjectBuildConfigTest`：DEX 迁移/重新划分依赖、配置复制与激活快照。
- `SingleDexSkipTest`：只含一个 classes.dex 时不改动 DEX。
- `LibsRepartitionTest`：根目录 DEX + assets/libs DEX 重新划分，类不丢失、libs 被吸收删除、进度日志存在。

完整的 DEX 测试会读取当前 `app/build/outputs/apk/debug/app-debug.apk` 作为真实输入，
APK 不存在时自动跳过并提示；需要先执行一次 Debug 构建。
