# 🛠 工具脚本（`tools/`）

> 本文档由原 README 拆分而来，详细内容保持原样。返回 [README](../README.md)。

> #253 精简后共 36 个文件，r44 新增 `host-tests/IdePreviewGuardTest.java` 后共 **37 个**（26 个顶层 + `host-tests/` 7 个 + `lib/` 3 个 + `native/` 1 个）；39 个退役 ASM 补丁源码与 11 个一次性脚本已删除。当前 **活动 ASM 补丁为 0**。

| 脚本 | 作用 |
| --- | --- |
| `rebuild_jar.py` | 从 `fusionapp-libs-full.jar` 重建当前 jar：按 `tools/compiled-classes.txt`（532 类）剥离源码类、R / sora 重复 / 旧图标设计类，重命名 `RStyleable`；`steps=[]`（0 个活动 ASM 补丁） |
| `compiled-classes.txt` | 532 个已由 `app/src/main/java` 实现、需从 jar 剥离的类名清单（已受 Git 管理） |
| `RenameStyleable.java` | 处理 `R$styleable` 被 AGP 生成类遮蔽：jar 的 styleable 重命名保留为 `net.fusionapp.RStyleable` |
| `PatchSoraEdgeScroll.java` | 仅供 `patch_editor_aar.py` 复用：sora-editor `EditorTouchEventHandler` 阈值 / 初始步长 |
| `patch_editor_aar.py` | 用 ASM 修补 sora-editor AAR，输出 `editor-0.24.4.aar` |
| `make_stable_ids.py` / `original-public.xml` / `stable-ids.txt` | 从原包资源生成 / 固定资源 ID 表（4510 条） |
| `setup_template.py` | 从原始模板 APK 重建 `template/` 模块（资源 / 清单 / lua / so / 引擎 dex / stable-ids） |
| `patch_template_crash.py` | 模板引擎补丁：Lua / 引擎错误写 `CrashLogger`、Toast 抑制、base64 自愈；配置 ErrorActivity / RuntimeCrashHandler / CrashReportFiles |
| `patch_template_luaapp.py` | 模板 `LuaApplication` 改用 App 私有目录 |
| `patch_template_webview.py` | 模板 WebView 渲染进程被杀后重建页面 |
| `patch_template_ssl.py` | 模板 SSL 弹窗错误码转字符串 |
| `patch_template_pager_cast.py` | 模板 `getFragment` 适配器类型 / 越界保护 |
| `patch_template_lua_callback.py` | 模板 Lua 回调异常时回退 WindowInsets 实例 |
| `patch_template_project_json.py` | 模板引擎补丁：`a.a.a.b.a.H(Context,String)` 改走 `ConfigJsonBase64.readAssetText`，在 Application 绑定阶段内存解码 app / theme JSON（可复跑幂等） |
| `patch_template_http_guard.py` | 模板 HttpTask 调用 HttpGuard，命中阻断后请求直接失败 |
| `patch_template_webview_guard.py` | 模板 WebView 注册与请求预检，阻断后返回 503 / 停止加载 |
| `patch_template_video_fullscreen.py` | 模板视频全屏隐藏系统栏 / 恢复方向 |
| `patch_template_webview_permissions.py` | 模板 WebView 相机 / 麦克风权限 |
| `patch_template_dex_readonly.py` | 模板 `LuaDexLoader.loadDex` 使用 `DexReadOnlyCompat` 的只读 DEX 副本 |
| `patch_template_luajava_compat.py` | 模板 `HiddenApiCompat.install()` 与 `DexMaker.generateClassLoader` 置只读 |
| `patch_template_welcome_settings.py` | 模板 `WelcomeActivity` 移除 `isTaskRoot()` early-finish 分支 |
| `build_lua_to_so_loader.ps1` | NDK 编译 LuaToSo 双 ABI loader（arm64-v8a 6,896B / armeabi-v7a 5,264B），链接 `jniLibs/<abi>/libluajava.so` |
| `native/lua_to_so_loader.c` | LuaToSo loader C 源码（ELF 尾部读取 payload + `luaL_loadbufferx` 加载） |
| `check_stubs.py` | 回归闸门：编译源码集中不得残留 jadx `Method not decompiled` 桩 |
| `PATCHES.md` | 补丁历史 / 退役说明（活动补丁 0，退役源码已清理）及当前重建 / 主机测试说明 |
| `lib/asm-9.5.jar` 等 | `PatchSoraEdgeScroll` / `RenameStyleable` 编译依赖的 ASM |
| `host-tests/run-host-tests.ps1` + 6 个 Java 测试 | 主机回归：ProjectPinOrderTest 5 checks、PageGuardScriptTest 11 checks、ProjectBuildConfigTest 14 checks、IdePreviewGuardTest 15 checks、SingleDexSkipTest、LibsRepartitionTest（需当前 debug APK）；连同 `run-host-tests.ps1` 共 7 个文件 |

`build/` 下的 apktool、jadx、dex2jar 输出与日志都是逆向中间产物，可随时删除，不影响构建。
