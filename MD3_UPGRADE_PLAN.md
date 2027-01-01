# FusionApp 2.1.14 → Material Design 3 完整升级方案

> **执行状态（2027-01-01）：已完成并产出可安装 APK（含 T2 全量模板 MD3）。** 本文件保留原始调研 / 方案；实际落地结果如下：
> - 阶段 0–5 已执行：修正 `verify_stable_ids.py` 名称归一化与 `gen_core_r.py` styleable 合并；基线 ID 4510 项 0 变化，旧字节码引用的 ID 全部可解析。
> - `:app` 已引入 Material 1.13.0，`:checkDebugDuplicateClasses` 通过；`fusionapp-libs.jar` 由 9994 类裁剪到 6163 类，Material/AppCompat/Core 等被替换库包 0 残留。旧 AAR 归属结果在 `build/resource_ownership.csv`，仍被保留旧类引用的 Preference/Navigation 等旧资源保留；新闭包移除的 13 个旧 AppCompat 资源以同名占位恢复。
> - M3 色板 / 主题 / `MaterialSwitch` / 动态取色（默认关，IDE 专用）/ 对话框与 BottomSheet 28dp / 按钮 20dp / FAB 16dp / 默认主题 JSON 均已落地；`template/stable-ids.txt` 3,063 项未改动，模板资源清理后既有 ID 0 变化。
> - **T2 已执行**：`:template` 引入 Material 1.13.0 及 AppCompat/Core/Lifecycle 等闭包，保留旧引擎业务 / Lua / WebView 类（过滤后 2,426 类）并替换旧 Material/AppCompat/Core 库类；D8 产出 `classes.dex` + `classes2.dex`（12,550,512 字节）；模板主题改为 `Theme.Material3.*`。设备端打包 MD3Layout 工程验证成功，生成应用浅色 / 深色截图、M3 对话框、MaterialSwitch、LinearProgressIndicator 均正常；`templatebaselineprofile` 已重采（startup 2,745 条 / page 2,681 条，2/2 测试通过）。旧工程 manifest 的 `ProcessLifecycleOwnerInitializer` provider 由模板兼容 shim + 打包器注入的 `InitializationProvider` 兼容。
> - **theme JSON → M3 角色联动（补丁）**：theme JSON 的 `colorAccent` 作为种子派生完整 M3 色板，`windowBackground` / 文本色约束 surface / on-surface；Android 11+ 通过 `ResourcesLoader` 覆盖 `md3_light_*` / `md3_dark_*` 共 74 个颜色资源。IDE 预览与生成应用共用 `M3ThemeColors`，真机验证 teal 主题下按钮、单选、开关、滑块、加载动画与 M3 对话框全部同步变色；预览中修改 theme JSON 后重新运行即可实时更新。Android 10 及以下退回静态 M3 色板 + 既有 accent 着色。
> - **切换主题修复（补丁）**：主题编辑页“切换编辑主题”现同时激活所选主题（写入 `app.json` 与内存 `AppConfig`，由 `tools/PatchThemeEditorSwitch.java` 对 theme editor Fragment 注入 `ThemeActivation` 调用）。真机验证：Default_Light → Night 后 `app.json` 变为 `Night.json`，IDE 预览与重新打包的生成应用均进入深色主题；再切回 Default_Light 立即恢复浅色。
> - **弹窗透明窗口修复（补丁）**：`BottomSheetDialog` 风格的 `android:windowBackground` 恢复为透明（`AlertDialogStyle` 移除不透明的 `windowBackground` 覆盖）；真机验证“创建应用”底部弹窗显示为半透明遮罩下的 BottomSheetDialog，底层工程列表可见，`net.fusionapp.ui.e.m/p` 系列弹窗均为 BottomSheetDialog。
> - **手势导航区适配（补丁）**：`BottomSheetDialog` / `AppBottomSheetDialogTheme` 开启 `enableEdgeToEdge`、透明 `navigationBarColor`、自适应 `windowLightNavigationBar`；`FusionUiCoreManger.F()` 与模板 `ThemeJsonInitializer` 在运行时主题切换后按 theme JSON `windowBackground` 重设导航栏颜色和明暗手势线。真机验证深色“创建应用”弹窗的底部弹层延伸至屏幕底部、手势线沉浸浮在弹层背景上；Night 测试主题预览的手势区不再出现白色条。
> - **底部弹层内容底色统一（补丁）**：`ic_bottom_sheet_dialog_bg` 改用 `?attr/colorSurfaceContainerLow`，与 M3 Modal BottomSheet 容器同色，消除“创建应用”等自定义底部弹窗在边缘到边缘时的底部色差带；真机验证与“打包配置”底部观感一致。
> - **“注意”提示卡深色适配（补丁）**：`net.fusionapp.ui.view.AlertMessageView` 改由源码实现并采用 M3 主题属性（surfaceContainerHigh/onSurface/onSurfaceVariant/colorPrimary），替代旧 jar 中白底硬编码；真机验证“菜单项”弹窗的注意卡在深色下清晰可读。
> - **动态取色失效修复（补丁）**：原实现只调用 `DynamicColors.applyToActivitiesIfAvailable`，仅改写 `colorPrimary` 等主题属性，而应用大量界面直接读取 `@color/md3_*` 静态资源；同时 `AppTheme` 固定 Light 父主题，动态 overlay 始终取浅色方案，与深色界面不匹配，因此开关实际看不出效果。现新增 `IdeDynamicColors`：按 Activity 当前深浅配置应用对应 DynamicColors overlay，并用 `ResourcesLoader` 把动态角色色写入 `md3_light_*` / `md3_dark_*` 74 个资源（seed / ripple / scrim 由 primary 派生），旧 jar 的 `R.color` 引用同样跟随；关闭开关时移除 loader 恢复静态色板，Activity 重新进入前台且状态变化时自动重建以刷新视图。真机 Android 15 验证：浅色/深色下 FAB、底部导航选中态、页面背景等随动态色变化，开关双向生效；预览仍保持工程 theme JSON 的 teal 配色，生成应用不启用动态取色。
> - 版本号升到 versionCode 55 / versionName 2.1.15；修改过的关键文件、备份与真机截图见 `build/md3-backup/`、`build/md3-backup/screens/` 与 `build/md3-generated/`。
> - 已知偏差：模板保留旧引擎业务 DEX（2,426 类，Material/AppCompat/Core 等旧库类已由新闭包替换）；Material 闭包之外的旧库资源/类为兼容而保留；动态取色仅 IDE，生成应用不支持；真机验证为 Android 15，未覆盖 Android 6 / 10。

> 调研日期：2027-01-01　基线：`f77ddaf`（r44，2.1.14）；工作区另有 `app/src/main/java/net/fusionapp/core/h.java` 的未提交改动（Glide/Lua 退出清理），升级全程不要覆盖。
> 本文件只做方案，不改业务代码。文中的命令均在仓库根目录执行。

## 0. 结论（先看这里）

这个项目不能靠“把主题 parent 改成 `Theme.Material3.*` + 加一行 Maven 依赖”完成升级，原因有三层：

1. **Material / AndroidX 是“预编译字节码 + 源码化资源”的混合体**：`app/libs/fusionapp-libs.jar` 里有 668 个 Material、389 个 AppCompat、577 个 Core 类，资源也被展开进 `app/src/main/res`（`abc_*` 332 个文件、`mtrl_*` 102 个……）。不先做“资源归属拆分 + 依赖替换”，加新库必然 duplicate class 或旧资源盖住新资源。
2. **资源 ID 被锁死**：`tools/stable-ids.txt`（4510 项）与 `template/stable-ids.txt`（3063 项）把名称钉在原包 ID 上；jar 里剩余类、以及预编译的模板引擎 `template/engine/classes.dex`（5173 类）都把 R 值烧进了字节码。升级必须保持“旧名称 = 旧 ID”，只能追加新 ID。
3. **项目里有三个运行面**：IDE 本体（`:app`）、IDE 预览引擎（`app` 源码里的 `net.fusionapp.core.*`）、打包模板引擎（`template/engine/classes.dex`，**不能重编译**）。IDE 升到 MD3 后，如果模板不动，预览与打包产物会分叉。

**推荐路线（B → 决策门 → C）**

- **一期（IDE 全量 MD3）**：Material Components 1.13.0（或回退 1.12.0）+ 新版 AppCompat/Core，真 M3 主题与组件，只动 `:app`；模板暂留 MD2，但必须决定预览一致性策略（见 §5 阶段 4）。
- **二期（模板/生成应用）**：先做 **模板 MD3-lite**（只加 M3 色彩/形状/字体令牌并重挂主题名，不换引擎里的旧控件类），再视产品需要决定是否 **重建引擎 DEX 做全量 MD3**（重活、风险最高）。
- 粗估：IDE 全量 MD3 约 **2–4 周**（1 名熟悉本工程的开发者）；模板 MD3-lite 额外 **3–5 天**；重建引擎额外 **3–6 周+**，且应在 IDE 侧稳定后再立项。

---

## 1. 项目现状盘点

### 1.1 模块与构建

| 项 | 现状 |
| --- | --- |
| 模块 | `:app`（IDE，`net.fusionapp`）、`:template`（打包模板 `net.fusionapp.core`）、`:baselineprofile`、`:templatebaselineprofile` |
| 版本 | 2.1.14 / versionCode 54 / targetSdk 34 / compileSdk 35 / minSdk 23 |
| 工具 | JDK 17（本机 17.0.17）、Gradle 8.13、AGP 8.13.2、SDK 在 `D:\Android\Sdk`（build-tools 34/35/36/37 都在） |
| 本地依赖 | `app/libs/fusionapp-libs.jar`（1076 万字节、9450 个类）是绝对主角；另有 sora-editor AAR、Kotlin stdlib 2.2.21 等 |
| Maven 依赖 | 仅 `profileinstaller:1.4.1`；**从没用 Maven 引过 Material / AppCompat**（本机 Gradle 缓存里也没有对应 AAR，首次升级需要联网或预置仓库） |
| 源码 | `app` 432 个 `.java`；`template` 14 个 `.java`（崩溃页 / PageEntry / 配置解码等） |
| 基线构建 | 本次已实测：`gradlew.bat :app:assembleDebug --offline` 成功（1m12s，含模板重建注入，日志在 `build/md3-baseline-build.log`） |

### 1.2 被内置的 Material / AndroidX（升级的真正对象）

`fusionapp-libs.jar` 中按包统计（含 R 类）：

| 包 | 类数 | 其中 R 类 |
| --- | ---: | ---: |
| `com.google.android.material.*` | 668 | 17 |
| `androidx.appcompat.*` | 389 | 25 |
| `androidx.core.*` | 577 | 22 |
| `androidx.fragment.*` | 123 | 24 |
| `androidx.activity.*` | 39 | 22 |
| `androidx.lifecycle.*` | 123 | 22 |
| `androidx.recyclerview.*` | 186 | 11 |
| `androidx.preference.*` | 129 | 28 |
| `androidx.coordinatorlayout.*` | 25 | 11 |
| `androidx.constraintlayout.*` | 250 | 14 |
| `androidx.transition.*` | 149 | 13 |
| `androidx.navigation.*` | 240 | 98 |
| `com.google.android.gms.*` / `firebase.*` | 831 / 487 | 7 / 65 |
| `net.fusionapp.*`（尚未源码化，仍在 jar 里） | 644 | 16 |

版本判定：类里**没有** `DynamicColors`（Material 1.4 才有）、`MaterialSwitch`（1.7）、`SearchBar`（1.8），但已有 `Slider`、`ShapeableImageView`（1.2+）与 `MaterialToolbar`，即 **Material Components 1.2–1.3 世代（约 2020 年，MD2 全盛期）**。三条硬事实：

- 每个库的 `R$*` 类也都在这只 jar 里；换库时必须**连同 R 类一起剥离**，否则会和 AGP 生成的库 R 冲突。
- jar 里还有 644 个 `net.fusionapp.*` 类和 Glide、GMS/Firebase、AgentWeb、Matisse 等第三方类；它们编译时依赖旧 AndroidX 的签名，换库后靠二进制兼容兜底，需要真机回归。
- 因为依赖闭包会带来 `emoji2`、`dynamicanimation`、`cursoradapter`、`savedstate` 等一批新传递依赖，**凡是新闭包里出现的包名，都必须从 jar 里剥掉**，否则 `checkDebugDuplicateClasses` 直接失败。

### 1.3 资源也是“源码化”的库资源

`app/src/main/res` 共 1214 个文件：

| 前缀 | 文件数 | 归属 |
| --- | ---: | --- |
| `abc_*` | 332 | AppCompat（布局 / drawable / 动画） |
| `mtrl_*` | 102 | Material |
| `design_*` | 32 | Material（旧 design 前缀） |
| `notification_*` | 32 | 通知模板（库） |
| `material_*` | 23 | Material 颜色 / 字符串等 |
| `preference_*` | 17 | AndroidX Preference |
| `tooltip_*` / `select_dialog*` 等 | — | AppCompat |
| values | — | `styles.xml` 3619 行 / 275 KB 是**库样式与自定义样式的混合大文件**；`attrs.xml` 76 KB（4510 项里 attr 占 980 个）；`colors.xml` 17 KB；`dimens.xml` 30 KB；`strings.xml` 59 KB |
| 多语言 | 107 个 `values-*` 目录 | 绝大多数是库的多语言字符串（`template` 侧 105 个） |

也就是说：**资源是旧版本库的一份快照**（还是被原包 R8 shrink 过的子集）。升级 AAR 后，新库自带同名资源；如果旧副本留在 app 源码里，会以“app 资源优先”覆盖新库资源——新代码配旧布局，轻则样式错乱、重则 `InflateException`。所以“资源归属拆分”是阶段 1 的主要工作量。

### 1.4 主题体系现状

| 主题名 | 定义位置 | parent | 实际用途 |
| --- | --- | --- | --- |
| `FusionDefaultTheme` | `app/src/main/res/values/styles.xml` L1589（night 版在 `values-night/styles.xml`） | `Theme.MaterialComponents.DayNight.NoActionBar` | IDE 本体；`net/fusionapp/c/d.java` 的 `ThemeManager.c()` 返回它 |
| `AppTheme` | app styles L36 | `Theme.MaterialComponents.Light.NoActionBar` | 清单默认主题；预览 / 项目页（`FusionUiCoreManger.F()` 按 `ThemeConfig.nightMode` 切换） |
| `NightAppTheme` | app styles L1723 | `Theme.MaterialComponents.NoActionBar` | 同上（夜间） |
| `ApplicationTheme` | app styles L56；模板 `template/src/main/res/values/styles.xml` L40 | `Theme.MaterialComponents.Light.NoActionBar` | 打包应用清单 `android:theme`（模板 `AndroidManifest.xml`） |
| `TransparentTheme` | L2699 | `Theme.MaterialComponents.DayNight.NoActionBar` | 透明页 |
| `BottomSheetDialog` | L1565 | `Theme.Design.Light.BottomSheetDialog` | BottomSheet（旧 Design 主题） |
| `AppMaterialAlertDialogTheme` / `AppAlertDialogTheme` | L3 / L7 | `ThemeOverlay.MaterialComponents.*` | MaterialAlertDialogBuilder 默认 |

关键点：

- 主题在代码里被**硬编码切换**：`FusionUiCoreManger.F()`（app 源码，约 L186–206）读取 `ThemeConfig.nightMode` 后 `setTheme(R.style.AppTheme / NightAppTheme)`；IDE 夜间由 `g.j` 的 AppCompatDelegate 控制。
- 预览和打包应用的配色来自工程里的 `theme/*.json`：`ThemeConfig.ColorsBean` 只有 `colorPrimary / colorAccent / textColorPrimary / textColorSecondary / windowBackground` 五个色 + `nightMode / statusBarDark`，`FusionUiCoreManger` 用它们**程序化**给控件上色（如 L261、337、379、607、691）。这就是生成应用的主题数据契约，MD3 升级不能破坏它。
- `styles.xml` 中大量自定义样式直接引用 `?colorAccent` / `?colorPrimary`（XML 里两类合计 120+ 处，含库资源），`DefaultButtonStyle` 仍继承 `Widget.MaterialComponents.Button`、圆角 4dp、`backgroundTint=colorAccent`——都是典型 MD2。
- 已有 MD3 预研痕迹：`app/src/main/java/net/fusionapp/ui/view/Material3Switch.java`（注释明确写“bundled Material Components predates MaterialSwitch”，自绘 52×32dp 轨道），被 `McpSettingsActivity`、`IconDesignerActivity`、`ProjectBuildUi`、`EditorColorActivity` 使用；`ProjectBuildUi` 里还有动态创建的实例（16 处 java 引用 / 13 处 XML 引用）。

### 1.5 资源 ID 锁定机制

- `app/build.gradle.kts` 的 `androidResources.additionalParameters += ["--stable-ids", tools/stable-ids.txt]`；`template/build.gradle.kts` 用 `template/stable-ids.txt`。aapt2 保证“同名 = 同 ID”，新资源追加新 ID。
- `tools/stable-ids.txt`（4510 项）按类型：attr 980、style 787、id 667、string 577、dimen 463、color 315、drawable 300、layout 257……；`template/stable-ids.txt` 3063 项（原模板 APK 的 3063 项）。
- **两份表不可互换**：同名的 3063 项里有 2787 项 ID 不同（例如 `attr/helperTextEnabled`：app `0x7f04019a`，模板 `0x7f04016e`）；`app` 还比模板多 1447 项。
- `app/src/main/java/net/fusionapp/core/R.java` 是**检入源码的 ID 快照**（399 KB，package `net.fusionapp.core`），值等于 app 的 stable-ids 表（不是模板的）。app 源码里 111 个 `net.fusionapp.core.*` 类（预览引擎 + 配置模型）导入的是它，而不是 AGP 生成的 `net.fusionapp.R`。资源 ID 变化后必须从 AGP 产物重新生成它，否则新资源引用全是错的。
- 每次构建可拿到完整实际 ID：`app/build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt`（当前 5340 行，含 styleable）。
- 模板侧 `template/engine/classes.dex` 的 R 常量在编译期已经写进字节码，只能靠 `template/stable-ids.txt` 保持不变来保证不崩。

### 1.6 模板引擎不可重编

- `template/build.gradle.kts` 把 `src/main/java`（14 个类）+ `engine/classes.dex`（5,712,588 字节、**5173 个类**）+ hiddenapibypass 用 d8 合成单 `classes.dex`；引擎类**不参与编译**，修改靠 `tools/patch_template_*.py` 打补丁。
- 引擎 dex 里含 `MaterialButton`、`MaterialToolbar`、`AppCompatActivity`、`MaterialComponentsViewInflater`、`FusionUiCoreManger` 等（同样是 1.x 世代），**没有** `MaterialSwitch` / `DynamicColors`。
- 预览侧：app 源码里的 `net.fusionapp.core.FusionActivity`（L422 起用 `FusionUiCoreManger.G(this)`）等 111 个类以**源码**编进 IDE，用的是 app 资源；打包产物才用 `template/engine/classes.dex`。两套 `theme` 资源树（app 107 个 values-*、template 105 个）各自维护。
- 生成应用页面由 `loadlayout.lua` 动态建 View，里面只绑定了 `AppBarLayout.LayoutParams` / `ScrollingViewBehavior` 等少量 Material 类，大多数是 `android.widget.*` + 主题属性；也就是说**生成应用的 MD3 观感主要取决于引擎里的 Material 类 + 主题资源 + ThemeConfig 的 JSON 配色**，而不是用户页面 XML。
- 主题 JSON 的落点：`app/src/main/assets/fusionproject/theme/Default_Light.json`、`app/src/main/assets/project/Default_Light.json`、`app/src/main/assets/templates.zip` 内 `drawer/theme/Default_Light.json` 与 `Night.json`。改默认主题要同步这几处。

---

## 2. 为什么不能“只改主题 parent”

1. `Theme.Material3.*` 在 Material 1.5+ 才存在；当前 jar 是 1.2/1.3 世代，AAPT 直接找不到父样式。
2. 即便手写一份 M3 样式，旧 `MaterialButton / Chip / TextInputLayout` 类不认 M3 的新属性与样式层级，得不到真正的 M3 行为（水波纹形态、选中指示器、按钮高度/字距、FAB 形状等）。
3. 加新库会与 jar 里同名的 668 + 389 + 577 … 个类冲突；就算只加 `material`，它拖来的 AppCompat/Core/Emoji2 也会冲突。
4. 旧库资源留在 `app/src/main/res` 会覆盖新库同名资源（尤其 `abc_*` 布局被新 AppCompat 代码引用时）。
5. 资源 ID 一旦漂移，jar 里的 644 个 `net.fusionapp.*` 类、现存第三方类、模板 5173 类都会 `Resources$NotFoundException` 或加载到别的资源上。
6. 生成应用的主题是 `theme/*.json` 五个颜色 + 引擎程序化上色，**没有** color roles / surface container / 形状 / 字体 token，必须扩 schema 并改引擎侧代码（预览侧可改源码，模板侧要打 DEX 补丁或重建）。

所以“升级到 MD3”= 依赖手术 + 资源归属拆分 + ID 守卫 + 主题令牌 + 组件/页面改造 + （可选）模板引擎改造，六件事一件都不能少。

---

## 3. 路线选择

| 方案 | 范围与做法 | 结果 | 风险 / 工期 |
| --- | --- | --- | --- |
| **A. 主题皮** | 不动依赖；在现有 `Theme.MaterialComponents` 上叠 M3 色板、圆角、字体，继续用旧控件和自绘控件 | 神似 M3，不是真 M3；`MaterialSwitch`、M3 指示器、动态取色等拿不到 | 低；1–2 周，但技术债仍在，**不建议**作为终态 |
| **B. IDE 全量 MD3（推荐一期）** | 剥离旧库类/资源 → 引入 Material 1.13.0 及其 AndroidX 闭包 → 改写主题/组件/页面；模板不动 | IDE 真 MD3；预览会跟新库走（见 §5 阶段 4 一致性说明） | 中高；**2–4 周** |
| **C. 全项目 MD3（IDE + 模板/生成应用）** | B + 模板资源升级 + 引擎 DEX 改造（先 MD3-lite，必要时重建引擎） | 预览=打包产物，生成应用也是 MD3 | 高；B 之外再 **3–6 周+** |

推荐：**先 B，设置阶段 4 决策门；模板先做 MD3-lite，只有在产品明确要求生成应用也用真 M3 组件时才做引擎重建。**

---

## 4. 目标技术基线

| 项 | 建议值 | 说明 |
| --- | --- | --- |
| Material Components | **1.13.0**（回退 1.12.0） | 1.13.0 要求 compileSdk 35 / AGP 8.7.3+ / minSdk 21+，与本工程基线匹配；1.12.0 更保守。不要一步跳到 1.14 alpha |
| AppCompat | 由 Material 传递决定（1.13 带 1.7.x，1.12 带 1.6.1） | 不手写死版本，先跑 `dependencies` 看解析结果并锁定 |
| AndroidX 闭包 | Gradle 解析（core / activity / fragment / lifecycle / recyclerview / transition / emoji2 / constraintlayout …） | **解析进 runtimeClasspath 的每个包都要从 fusionapp-libs.jar 剥掉** |
| Kotlin stdlib | 保持 `2.2.21` 本地 jar | 排除新依赖拖来的旧 kotlin-stdlib / kotlin-stdlib-common |
| compileSdk / targetSdk / minSdk | 35 / 34 / 23（不变） | Material 1.13 的 minSdk 21 要求满足 |
| JDK / Gradle / AGP | 17 / 8.13 / 8.13.2（不变） | |
| `android.useAndroidX` / `nonTransitiveRClass` | `true` / `false`（一期不改） | 1.13 库自身用 `nonTransitiveRClass=true` 构建，但消费方仍可 false；切换 true 是另一场独立重构，别混在一起 |
| `android.enableResourceOptimizations` | `false`（保持） | Windows 上关闭发布资源优化是既有约束（README 有说明） |
| `--stable-ids` | 两个模块都保持 | 只增不改；老表不手工编辑 |

后续每次升级动作的固定顺序：**先用 `gradlew :app:dependencies --configuration debugRuntimeClasspath` 导出闭包 → 写排除清单 → 剥 jar → 删旧库资源 → 引依赖 → 编译 → 跑 ID 守卫**。

---

## 5. 分阶段实施

### 阶段 0：基线固化（0.5–1 天）

1. 建分支（如 `feature/md3`），**先提交/暂存 `h.java` 现有未提交改动**，避免混进升级 diff。
2. 记录基线：当前 debug APK 26,700,981 字节、模板注入包 3,809,529 字节（本次构建产物）；拍照记录主要页面（首页、项目页、设置、清单页、代码页、打包配置/日志、新建工程对话框、夜间）。
3. 跑一次 `powershell -File tools/host-tests/run-host-tests.ps1` 和 `python tools/check_stubs.py` 留档。
4. 保存一份当前 `app/build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt` 作为 ID 对照；保存 `app/libs/fusionapp-libs-full.jar` 作为回滚基准（已入库）。
5. 写/固化 ID 守卫脚本（建议新增 `tools/verify_stable_ids.py`，见阶段 1）。

验收：基线构建、主机测试全绿，截图与日志归档。

### 阶段 1：库替换与资源归属（3–5 天，最大风险段）

#### 1.1 给资源“定籍”

- 准备旧库 AAR 对照集（Material 1.3.0、AppCompat 1.2/1.3、core、fragment、preference 等，版本按 jar 特征选）。用脚本按文件名 + values 内 `<style>/<attr>/<color>/<string>/<dimen>/<id>` 的 `name` 与旧 AAR 对照，把 app 资源分成：
  - `library`：旧库带入、可删，由新 AAR 交付；
  - `app`：自定义，保留（主题、布局、`ic_*`、`bg_*`、`dialog_*`、`activity_*`、`project_*` 等）；
  - `override`：名字撞库但内容被 app 改过的，逐个人工确认保留还是丢弃。
- 文件级可直接按前缀清理（`abc_`、`mtrl_`、`design_`、`material_`、`notification_`、`preference_`、`tooltip_`、`select_dialog`、`cardview_`、`common_*` 等，以对照结果为准）；**`values*/` 是最费工的**：要从 `styles.xml` / `attrs.xml` / `colors.xml` / `dimens.xml` / `strings.xml` 及 107 个 `values-*` 里拆出库条目，只保留 app 条目。`strings.xml` 多语言尤其要注意：只删库条目，别误删 app 自有翻译。
- `values-night/styles.xml` 里那一批 `Theme.AppCompat.DayNight.*` / `Theme.MaterialComponents.DayNight.*` 重定义本身就是旧库的夜间覆盖（把 DayNight 映射到 Light 版本），必须删掉，交给新 AAR 的 DayNight 机制。
- 保留的 app 资源若引用了将被删除的旧库样式（如 `@style/Widget.Design.TextInputLayout`、`Theme.Design.Light.BottomSheetDialog`），在阶段 2 统一重写 parent，不要在阶段 1 临时复制旧样式。

#### 1.2 剥 jar、引依赖

- 在 `tools/rebuild_jar.py` 增加“库包排除表”（或新配置文件 `tools/vendor-excludes.txt`）：凡 Material 1.13 依赖闭包内的包名（含 `R` / `R$*`）全部从 `fusionapp-libs.jar` 剥离，保留 `net.fusionapp.*`、Lua/AndroLua、Glide、GMS 等其余类；这 644 个 `net.fusionapp` 类先原样保留（不源码化）。
- `app/build.gradle.kts` 增加 `implementation("com.google.android.material:material:1.13.0")`（或 1.12.0）。需要访问 Google Maven；当前 Gradle 缓存没有 Material AAR，首次要联网，之后可 `--offline`。
- 沿用现有 `configurations.configureEach { exclude(group="com.google.guava", module="listenablefuture") }`；新增排除旧版 kotlin-stdlib / collection 等与现有本地 jar 重叠的传递依赖（以 duplicate 报错为准逐个处理）。
- 跑 `gradlew :app:checkDebugDuplicateClasses`，把重复类清单清零。
- 资源合并后要确认：旧库资源真的删干净了；用 `aapt2 dump resources` / APK 内 `resources.arsc` 抽查 `abc_*`、`mtrl_*` 来自新库（数量、内容变新），而不是旧副本。

#### 1.3 资源 ID 守卫与 `core/R.java` 重生成

- 不改 `tools/stable-ids.txt` / `template/stable-ids.txt` 的既有行。构建后用新增的 `tools/verify_stable_ids.py` 校验：旧表每个 `type/name` 在新 `R.txt` 里 ID 不变；报告删除/新增清单。**任何旧 ID 变化都视为阻断**。
- 旧库被删除后，新库可能不再提供某些旧名字（或改名）。做法：
  - 先清理阶段 2 会重写的 app 样式引用；
  - 对仍被 jar 字节码引用、但新库已没有的旧资源 ID，补“占位别名资源”（同名、同类型，内容可简化），保住 ID；
  - 建议再加一个扫描：解析剩余 jar 类与模板引擎 dex 中的常量池，收集落在 `0x7f000000–0x7f200000` 且属于旧表的值，核对最终 `R.txt` 都还存在（可作为 `verify_stable_ids.py` 第二部分）。
- 重生成 `app/src/main/java/net/fusionapp/core/R.java`：用 `app/build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt` 生成同包同字段的 Java 快照（可写 `tools/gen_core_r.py`）。不重生成的话，新加的资源在 `net.fusionapp.core.*` 里根本无法引用；旧的引用只要名称仍在 ID 就不会错。
- 模板的 `stable-ids.txt` 阶段 1 完全不动。

#### 1.4 修编译错误

资源引用消失会暴露一批源码（主要在 `net.fusionapp.core.*`、自定义控件、主题引用处）。逐个改成新库的资源名或阶段 2 的新样式。到此阶段**先不追求好看，只求编译过、装得上、点得开**。

验收：`:app:assembleDebug` 成功；duplicate 清零；`verify_stable_ids` 全绿（旧 ID 0 漂移）；APK 能启动到首页并打开项目页。

### 阶段 2：设计令牌与主题重写（2–3 天）

#### 2.1 颜色角色

- 新建 `res/values/colors_m3.xml` + `values-night/colors_m3.xml`（或直接扩展现有 `colors.xml`），定义完整 M3 色板：`colorPrimary / onPrimary / primaryContainer / onPrimaryContainer`、`secondary*`、`tertiary*`、`error*`、`surface / onSurface / surfaceVariant / onSurfaceVariant / outline / outlineVariant`、`surfaceContainerLowest…Highest`、`inverse*`；深色单独一份。
- 品牌种子：现有主色 `#4477e0`（`colorAccent`）、浅色 `windowBackground #FAFAFA`、夜间 `#202020/#1C1C1C`、`night_theme_primary #1C1C1C` 等。建议以 `#4477e0` 为 seed 生成 tonal palette（`MaterialColorUtilities` 或手算），不要直接把旧色硬塞进所有角色；至少保证 primary/surface/onSurface 的对比度达 M3 基准。
- 旧 token 兼容映射（保留旧名字，值指向新角色，避免大量存量 XML 一次性改完）：

| 旧名 | 新值来源 |
| --- | --- |
| `colorAccent` | `colorPrimary`（个别强调场景可改 `colorSecondary`） |
| `colorPrimary` | `colorPrimary` |
| `colorPrimaryDark` | 深色可用 `colorSurface` / 夜间 `colorSurfaceContainer`；并检查 `actionModeBackground` |
| `windowBackground` | `colorSurface` |
| `textColorPrimary` | `colorOnSurface` |
| `textColorSecondary` | `colorOnSurfaceVariant` |
| `toolbarTextColor` | `colorOnSurface`（夜间用 `colorOnSurface` 浅色） |
| `ItemBackground / dialogBackground / confirm_* / project_card_bg …` | 对应 `colorSurfaceContainer*` / `colorSurface` 等 |

- 应用内仍大量硬编码色的自绘控件（ConfirmDialog、项目卡片、置顶标签、语法配色、工具页卡片等，`values-night/colors.xml` 里能看到几十个自定义色名）逐项换成角色或保留为品牌扩展色，避免只有主题变了、控件还是旧色。

#### 2.2 主题 parent 映射（app 侧）

| 旧主题 | 新 parent | 备注 |
| --- | --- | --- |
| `FusionDefaultTheme` | `Theme.Material3.DayNight.NoActionBar` | IDE 本体；`values` 与 `values-night` 两份都改（或合并为一份 + 颜色用 -night） |
| `AppTheme` | `Theme.Material3.Light.NoActionBar` | 预览 / 项目默认 |
| `NightAppTheme` | `Theme.Material3.Dark.NoActionBar` | 预览 / 项目夜间；`FusionUiCoreManger.F()` 名称不变 |
| `ApplicationTheme` | `Theme.Material3.DayNight.NoActionBar` | app 清单与模板清单都要各改各的 |
| `TransparentTheme` | `Theme.Material3.DayNight.NoActionBar` | 保持透明窗口属性 |
| `BottomSheetDialog` | `Theme.Material3.DayNight.BottomSheetDialog`（或 `ThemeOverlay.Material3.BottomSheetDialog` 叠加） | 去掉 `Theme.Design.*` |
| `AppMaterialAlertDialogTheme` / `AppAlertDialogTheme` | `ThemeOverlay.Material3.MaterialAlertDialog` / `ThemeOverlay.Material3.Dialog.Alert` | theme 里 `materialAlertDialogTheme` 指新 overlay |
| `SplashTheme` / `ErrorTheme` / `ManifestPresetTheme` / `Permission.Theme.*` | 按各自用途换 Material3/AppCompat 父类 | 逐个打开确认（Splash 可后续再评估 `androidx.core:core-splashscreen`，非必须） |
| `AlertDialogStyle` | `ThemeOverlay.Material3.MaterialAlertDialog` 或 `Theme.Material3.*.Dialog.Alert` | 原 parent 是 M2 Dialog |

主题 item 清理与改写：

- 删掉 `textInputStyle = @style/Widget.Design.TextInputLayout`（旧 M2），改设 `Widget.Material3.TextInputLayout.OutlinedBox` 或 `FilledBox`（二选一，与视觉走查定）；
- `materialButtonStyle = @style/DefaultButtonStyle`（旧 4dp、`colorAccent`）改为 M3 按钮父样式（Filled 用 `Widget.Material3.Button`，如需保留小圆角则新建 `DefaultButtonStyle` 继承 `Widget.Material3.Button` 并只改 `cornerRadius`/高度）；
- `popupMenuStyle = @style/Widget.AppCompat.PopupMenu` → `Widget.Material3.PopupMenu`（确认 M3 主题已默认绑定）；
- `actionModeBackground` / `actionModeSplitBackground` 等旧 M2 action mode 项按 M3 主题内置值处理或删除；
- 保留窗口透明、`windowActionBar/windowNoTitle=false` 等纯系统项；`android:windowLightStatusBar` 与 `IdeEdgeToEdge` 的明暗联动要复核；
- `values-night/styles.xml` 中 app 自定义的 `FusionDefaultTheme` 夜间版同步换成 M3 Dark 语义（或合并到 DayNight）。

#### 2.3 字型与形状

- Typography：默认跟随 M3 type scale（DisplayLarge…LabelSmall）；app 里硬编码 `textSize` 大量存在，这类不改也能用，只把系统级 `textAppearance*` 与关键标题/正文接到 `?textAppearanceTitleLarge/BodyMedium/…`；中文环境下仍用系统 sans-serif，无需额外字体文件。
- Shape：M3 圆角梯度 `ShapeAppearance.Material3.Corner.ExtraSmall 4 / Small 8 / Medium 12 / Large 16 / ExtraLarge 28`。对照现状：卡片 16dp（项目卡片、左滑接缝 16dp）、按钮 4dp、BottomSheet/对话框等；**项目卡片 16dp 可保留为品牌特性**（M3 允许自定义 shape），但按钮、FAB（16dp）、Chip（8dp）、对话框（28dp）、BottomSheet（顶部 28dp）按 M3。
- `ProjectSwipeLayout` 的左滑圆角（16dp + clipPath）与 `bg_project_action_*` 的圆角联动要保留；若改卡片圆角，同步改这几处常量。

#### 2.4 动态取色（可选但建议）

- 在 `FusionAppApplication` 或基类 Activity 调 `DynamicColors.applyToActivitiesIfAvailable(application)`（1.13 提供 `DynamicColorsOptions` 可控制）；仅 Android 12+ 生效，低版本自动落回静态 M3 色板；同时要处理 `IdeEdgeToEdge` 对系统栏图标明暗的适配与 `ThemeConfig` 夜间预览的冲突（动态取色只在 IDE 本体启用，预览/生成应用仍走工程主题）。
- 加一个设置开关（默认值需产品确认，建议默认开、失败静默回退静态色板）。

验收：浅色 / 深色 / 系统跟随三态截图；关键页对比度肉眼与工具检查；`FusionDefaultTheme`、`AppTheme`、`NightAppTheme` 均能正常解析（`aapt2 dump resources` 抽查 parent）；IDE 与预览主题切换正常。

### 阶段 3：组件与页面迁移（4–8 天）

#### 3.1 组件映射（app 代码 + XML）

| 现状（用量：java 引用 / XML 引用） | 迁移目标 |
| --- | --- |
| `MaterialButton`（48 / 34） | 使用 `Widget.Material3.Button` 系列；实心/ tonal/outline/text 按语义选；默认高 40dp、圆角 20dp、字距按 M3（`DefaultButtonStyle` 重写） |
| `MaterialCardView`（14 / 24） | M3 Card：12dp 圆角、`colorSurfaceContainer*` 背景；项目卡片圆角是否保留另定 |
| `MaterialToolbar`（5 / 16） | 保持类；主题切 M3 后核对背景（surface）与标题字色，去阴影用 surface 层色 |
| `MaterialAlertDialogBuilder`（64） | 默认跟随 `materialAlertDialogTheme`；核对圆角 28dp、按钮区与标题字重；自定义 `dialog_base.xml` 同步改造 |
| `BottomSheetDialog`（27 / 23）、`BottomSheetDialogFragment`（8） | M3 bottom sheet：顶部 28dp 圆角、拖拽条；`scan` 所有 `bottomSheetStyle`/圆角背景 drawable（如 `ic_bottom_sheet_dialog_bg`） |
| `Snackbar`（39 / 37） | M3 默认样式（`colorInverseSurface` 等）；核对 action 文本与底部 inset |
| `TextInputLayout`（24 / 125）、`TextInputEditText`（27 / 64） | theme `textInputStyle` 改 M3（OutlinedBox 建议）；M2 的 `boxBackgroundMode`/helper 属性名有变化，逐个页面查 `TextInputLayout` 密集页（登录/注册/改密、新建工程、签名、页面对话框） |
| `TabLayout`（2 / 16） | M3 主色指示器：默认 `TabLayoutMediator`/TabLayout 由 theme `tabStyle` 接管；自定义 `EditorTabIndicator`/MagicIndicator 的滚动条颜色改角色 |
| `BottomNavigationView`（22 / 14）、`BottomAppBar`（3 / 11） | `Widget.Material3.BottomNavigationView`（active indicator 胶囊、label 行为）；底部栏 64dp 自定义高度与手势区避让回归 |
| `FloatingActionButton`（33 / 16） | M3 FAB：16dp 圆角、`colorPrimaryContainer`/`colorOnPrimaryContainer`、尺寸（FAB_SMALL/REGULAR/LARGE 按场景） |
| `Chip`（32 / 25）、`ChipGroup`（2 / 7） | M3 Filter/Assist/Input/Suggestion chip 样式；设置页与编辑器快捷功能管理页复核 |
| `MaterialCheckBox/RadioButton/SwitchMaterial` | 交给 M3 主题默认样式；**`Material3Switch` 自绘类换成 `MaterialSwitch`** |
| `Slider`（4 / 6）、`RangeSlider`（2）、`MaterialDatePicker`（1） | M3 默认即可，核对颜色与手柄 |
| `SearchView`（16 / 17） | M3 SearchView 样式或 `SearchBar`（可选）；先确认焦点/输入框外观 |
| `NavigationView`（8 / 11） | M3 Drawer 样式；抽屉头部/图标 tint/分割线按角色 |
| `ShapeableImageView`、`CoordinatorLayout`、`AppBarLayout` 等 | 基本无须改类；核对 behavior/insets |

#### 3.2 页面与热点文件（优先顺序）

1. **首页**：项目卡片（`MaterialCardView` + 左滑 + 置顶标签 + 分组装饰）、BottomBar、FAB/溢出菜单、溢出弹窗。
2. **项目编辑页**：`EditorActivity` Toolbar（`noScroll` 折叠改版）、`TabLayout`/`EditorTabIndicator`、清单页权限侧栏、签名页底部栏。
3. **对话框体系**：`dialog_base.xml`、`ConfirmDialog`、`MaterialAlertDialogBuilder` 的 64 处调用（批量确认框尤其多：删除/清空回收站/签名等）；统一 M3 圆角与按钮样式。
4. **BottomSheet 体系**：打包配置、打包日志、代码片段、新建工程、颜色选择、JSON 可视化等 27 处 `BottomSheetDialog`。
5. **设置页**：`Preference` 主题自动吃 M3；核对 `SwitchPreferenceCompat`（改由 M3 theme 提供 MaterialSwitch 外观）、搜索设置高亮、`SettingsToolbarCompat`。
6. **编辑器相关**：sora-editor 工具条/符号栏/搜索条/文件树弹窗色板（`LuaEditor`、`EditorColorActivity`、`LuaCodeEditor` 等自绘部分）。
7. **工具页与我的**：MCP 服务（4 个 `Material3Switch`）、图标设计器/仓库、代码手册、教学手册 HTML 内嵌配色、备份/还原。
8. **登录/注册/找回密码**：`TextInputLayout` 密集页。
9. **边缘避让**：`IdeEdgeToEdge`、手势导航、键盘 inset 与 M3 surface 色一致。

#### 3.3 自绘控件处理原则

- 能用 M3 官方控件的全部换掉（`Material3Switch` → `MaterialSwitch`；确认框优先 `MaterialAlertDialogBuilder` 或自绘但完全按 M3 dialog 规范）。
- 必须自绘的（项目卡片光晕/缩放、左滑、分组标题、`EditorTabIndicator`、签名页底部栏）保留交互细节，只把颜色/圆角/字重/高度对齐 M3 令牌；`Material3Switch.java` 的 4 个调用点（`McpSettingsActivity:28/40-43`、`IconDesignerActivity:32/939`、`ProjectBuildUi:52/134/409`、`EditorColorActivity:22/160`）全部迁移后删除该类。

验收：逐页截图对照（浅/深）、`hierarchy` 无未知类异常、无明显 clipped/对比度问题；大规模对话框抽检。

### 阶段 4：模板与生成应用（决策门）

**先明确一致性**：IDE 预览用 app 编译出来的 `net.fusionapp.core.FusionActivity/FusionUiCoreManger` + app 资源（`core.R.java` 快照）；打包产物用 `template/engine/classes.dex` + template 资源。两者资源名相同但 ID 表不同（§1.5）。IDE 换 Material 1.13 后，预览的 `AppTheme` 会按 app 新资源渲染，而打包产物仍是模板的旧 1.x 主题——**预览与成品会分叉**。所以阶段 4 不是“可永远跳过”，至少要在以下选项里选一个：

| 选项 | 做法 | 预览=成品？ | 风险/工期 |
| --- | --- | --- | --- |
| **T0 只在 IDE 内部升，接受分叉** | 预览样式暂时保留旧规范（在 app 里为预览单独保留一套 M2 `AppTheme/NightAppTheme` 资源，不随 IDE 主题升级） | 是（但预览与 IDE 新组件无关，项目页仍是旧观感） | 最小；但产品上等于生成应用 MD2 定位，需明确 |
| **T1 模板 MD3-lite** | 只改 template 资源：保留旧 `Theme.MaterialComponents` 父类（引擎里也是旧类），叠 M3 色板/圆角/字体令牌，把 `AppTheme/NightAppTheme/ApplicationTheme` 重挂到 M3 语义；**不引入 Material 1.13 的库资源/类进模板**，避免新样式配旧类 | 接近（颜色/圆角/基础控件统一，但仍是旧控件行为，无 M3 新组件） | 中；额外 3–5 天，需回归打包产物所有动态 UI |
| **T2 模板全量 MD3** | 模板引擎 DEX 换新库类 + 新资源：重建引擎（或替换闭包类） | 是（真 M3） | 高；3–6 周+，最高风险，仅在明确需要时做 |

#### T1（MD3-lite）要点

- `template/src/main/res/values/styles.xml` 的 L27/L40/L1603 三个主题名**保持名字不变**（引擎 DEX 里 `FusionUiCoreManger.F()` 用 `R.style.AppTheme/NightAppTheme`，模板清单用 `ApplicationTheme`），只换 parent / item；`template/stable-ids.txt` 只增不改，新资源由 aapt2 追加新 ID。
- 复制 app 侧阶段 2 的色板（light/night）到 template 资源，注意模板资源是独立一份；新增的 `colors_m3.xml` 等不会影响旧 ID。
- `ThemeConfig` 扩展字段（如 `"material3": {"seedColor": "...", "dynamicColor": false, ...}`）必须在 JSON 解析层**向后兼容**：旧工程缺字段时用默认值（由现有 5 色推导或品牌默认），不能 crash。改动落点：`ThemeConfig.java`（app 源码，预览用）+ `template/engine/classes.dex` 里的同名类（打包用，需补丁或重建）。默认主题 JSON 同步更新 `assets/fusionproject/theme/Default_Light.json`、`assets/project/Default_Light.json`、`templates.zip` 内 `drawer/theme/*.json`。
- 动态取色在生成应用里默认不做（需要引擎侧改动 + API 31+）；IDE 侧可以先有。
- 模板侧回归：用 IDE 打包一个测试工程，在真机验证日/夜、主题切换、对话框/底部栏/导航/WebView 与工程页；`template:injectEngineDex` 产物大小与稳定 ID 回归。

#### T2（引擎重建）要点（若立项）

- 目标：用 `app/src/main/java/net/fusionapp/core/**` 等已还原引擎源码（111 个 core 包类，加上其余已源码化类）+ 新版 AndroidX/Material 编译出新的 `engine/classes.dex`，替换旧引擎里被升级的类；无法源码化的引擎专用类（androlua/luajava/旧第三方）从旧 dex 带过来，需要二进制兼容验证。
- 资源 ID 继续用 `template/stable-ids.txt`（3063 项）锁定；新引擎的 R 必须按模板 R 编译（namespace `net.fusionapp.core` 生成），不能直接用 app 表的 `core.R.java`。
- 构建链：新增独立 `engine` 编译产物 → d8 合并 → 注入 `template/build/outputs/apk/release/template-release-injected.apk` → app 打包嵌入；同步更新 `tools/patch_template_*.py` 的基线或退役已源码化的补丁。
- 验证：5173 类中所有被替换/保留的类能加载；模板冷启动、页面渲染、打包产物安装启动、Baseline Profile 重采（`templatebaselineprofile`）。
- 这是独立大工程，不要和一期 IDE 升级同一发布窗口混做。

### 阶段 5：回归测试与发布（2–4 天）

- **设备矩阵**：API 23（老机/模拟器，无动态取色）、API 29、API 31+（动态取色）、API 34/35（target 行为）；arm64-v8a 与 armeabi-v7a（32 位进程有历史强制验证）。
- **主题矩阵**：浅色 / 深色 / 跟随系统；工程主题 `nightMode` 切换；动态取色开/关；字体缩放 0.85/1.3；横屏。
- **流程清单**：首页（置顶/分组/左滑/删除进回收站）、新建/导入工程、项目页与页面/代码/清单三页签、清单权限与签名、编辑器（sora 高亮/搜索/选区/自动保存）、预览调试台、打包配置 → 打包日志 → 成功安装/分享、设置全项、MCP 服务、图标设计器/仓库、代码手册、教学手册、备份/还原、检查更新。
- **构建门禁**：`:app:assembleDebug`、`:app:assembleRelease`、`:template:injectEngineDex`；`checkDebugDuplicateClasses`；`verify_stable_ids`；`check_stubs.py`；`tools/host-tests/run-host-tests.ps1`；打包冒烟（生成 APK 安装启动 + 生成应用日夜切换）。
- 重新生成 Baseline Profile（`app` 与 `template`，需设备）：`app/src/main/generated/baselineProfiles/*` 会因类/资源变化而失效；体积与冷启动对比基线记录。
- 收尾：版本号 +1、README 更新（新特性/已知限制：生成应用是否 MD3）、`MD3_UPGRADE_PLAN.md` 状态更新、Git tag。

---

## 6. 验证门禁与命令汇总

| 门禁 | 命令 / 方式 | 通过标准 |
| --- | --- | --- |
| 基线构建 | `gradlew.bat :app:assembleDebug --offline` | BUILD SUCCESSFUL（本次已验证 1m12s） |
| 重复类 | `gradlew.bat :app:checkDebugDuplicateClasses` | 无 duplicate class |
| 资源 ID 守卫 | 待新增 `python tools/verify_stable_ids.py` | 旧 4510 / 3063 项 ID 0 变化；被引用 ID 全部存在 |
| core R 快照 | 待新增 `python tools/gen_core_r.py` + git diff 审查 | 与 AGP `R.txt` 实际 ID 一致 |
| 源码桩检查 | `python tools/check_stubs.py` | 无 `Method not decompiled` 桩 |
| 主机测试 | `powershell -File tools/host-tests/run-host-tests.ps1` | 全绿（建议把 ID 守卫也接入该脚本） |
| jar 重建 | `python tools/rebuild_jar.py` | 库包/库 R 全部剥离，net.fusionapp 等保留类数量符合预期 |
| 发布构建 | `gradlew.bat :app:assembleRelease` | 成功；记录 APK 大小 / 与基线对比 |
| 模板注入 | `gradlew.bat :template:injectEngineDex` | 生成 `template-release-injected.apk`；模板侧 ID 守卫通过 |
| 真机冒烟 | 安装 debug / release APK | 启动、首页、项目页、预览、打包、生成 APK 启动，无 `FATAL EXCEPTION` / `InflateException` |

---

## 7. 风险清单

| 风险 | 影响 | 缓解 |
| --- | --- | --- |
| 库类重复 / R 类冲突 | 构建失败 | 用 `dependencies` 导出闭包，整包剥离 jar（含 R 类），CI 跑 `checkDebugDuplicateClasses` |
| 旧库资源残留覆盖新库 | 运行期样式错乱、`InflateException` | 资源归属拆分 + 清理 `values-*` 库条目；APK `resources.arsc` 抽查来源 |
| 资源 ID 漂移 | jar 里 644 个 `net.fusionapp` 类、第三方类、模板引擎全崩 | 双 stable-ids 守卫 + 被引用 ID 扫描 + 对消失的旧名字加占位别名 |
| `core/R.java` 快照过期 | `net.fusionapp.core.*` 编译不过或引用错 ID | 每次资源变化从 AGP `R.txt` 重新生成并提交 |
| 新 AndroidX 与旧第三方（Glide/GMS/Matisse/AgentWeb/Navigation/Preference）不兼容 | 运行时 `NoSuchMethodError` | 一期尽量只替换必需闭包，保留其余旧类；逐页真机回归；必要时同步升级对应库 |
| 模板引擎与 IDE 预览分叉 | 用户“预览好看、打包变样” | 阶段 4 强制决策 T0/T1/T2；T1 至少统一颜色/圆角/主题名 |
| 自绘控件与新主题配色不协调 | 视觉割裂 | 阶段 3 中逐页走查，把硬编码色换成角色 token |
| APK 体积 / 冷启动上升 | 体验回退 | 记录基线，靠 release 资源 shrink + Baseline Profile 重采；必要时裁剪新库未用资源 |
| 模板引擎 DEX 补丁/重建失败 | 阻止 T2 | T2 单独立项、独立分支，保留 `template/engine/classes-original.dex` 回滚 |

---

## 8. 工期粗估（1 名熟悉本工程的开发者）

| 阶段 | 内容 | 估时 |
| --- | --- | ---: |
| 0 | 基线固化 | 0.5–1 天 |
| 1 | 库替换 + 资源归属 + ID 守卫 + core/R 重生成 | 3–5 天 |
| 2 | 色板/主题/字型/形状/动态取色 | 2–3 天 |
| 3 | 组件与页面迁移（含自绘控件） | 4–8 天 |
| 4 | 模板决策：T0 0 天 / T1 3–5 天 / T2 3–6 周+ | 视选项 |
| 5 | 回归、Baseline Profile、发布 | 2–4 天 |
| **合计（IDE 全量，不含 T1/T2）** | | **12–21 人天（约 2–4 周）** |
| **含模板 MD3-lite** | | **再加 3–5 天** |
| **含模板全量重建引擎** | | **再加 3–6 周+（高风险）** |

> 估算未含视觉设计评审与产品反复。资源归属拆分（阶段 1）最容易超时，因为 `values*/` 要把库条目从 107 个 locale 目录里拆出来且不能误删 app 自有翻译。

---

## 9. 立即可以开始的第一步（建议拆成小 PR）

1. **PR-0 守卫与基线**：新增 `tools/verify_stable_ids.py`、`tools/gen_core_r.py`、把 ID 校验接进 `tools/host-tests/run-host-tests.ps1`；提交当前 `h.java` 改动到独立 commit；归档基线截图。
2. **PR-1 资源归属报告（只读脚本）**：对照旧库 AAR 产出 `build/resource_ownership.csv`（library / app / override 三类 + 计数），人工只审 override 与 `values` 残余；先不改资源。
3. **PR-2 引依赖 + 剥 jar（编译通过即可）**：`app/build.gradle.kts` 加 Material 1.13.0（或 1.12.0）；`rebuild_jar.py` 排除闭包包；删除明显库资源；跑通编译与 duplicate 检查；此 PR 允许 UI 暂时“半残”，但 ID 守卫必须绿。
4. **PR-3 主题令牌与 parent 切换**（阶段 2）。
5. **PR-4 组件/页面分批迁移**（阶段 3，按首页→对话框→设置→编辑器→工具页拆）。
6. **阶段 4 决策点**：演示 T1 的模板主题草案与 T2 的重建引擎工作量评估，由产品拍板。

### 需要产品/负责人先拍板的 5 个问题

1. 范围：只升级 IDE 本体，还是也要求“打包出来的应用”变成 MD3？（决定要不要做阶段 4 的 T1/T2）
2. 预览一致性：能否接受 IDE 升级后、模板未升级期间预览与成品外观分叉？若不能，是否同步做 T1？
3. 动态取色（Material You）：默认开还是默认关？是否只对 IDE 生效？
4. 品牌保留：项目卡片 16dp 圆角、左滑操作区、置顶标签、底部 64dp 栏等自有交互，是保留品牌特征还是完全按 M3 规范改？（建议保留交互，颜色/形状对齐 M3）
5. 目标版本：Material 1.13.0（新，需 compileSdk 35，本工程满足）还是 1.12.0（更保守）？是否允许升级期间必要时同步升级 Navigation/Preference 等旧 AndroidX 库？

---

## 附：关键文件索引

| 文件 | 作用 |
| --- | --- |
| `app/build.gradle.kts` | app 依赖、compileSdk 35、`--stable-ids tools/stable-ids.txt`、模板注入任务 |
| `template/build.gradle.kts` | 模板注入（engine dex + 14 源类 + hiddenapibypass）、`--stable-ids template/stable-ids.txt`、localeFilters |
| `app/libs/fusionapp-libs.jar` / `fusionapp-libs-full.jar` | 预编译类（9450 类）与原始全量基准 |
| `tools/rebuild_jar.py` | 从 full jar 重建参与编译的 jar（排除清单、R 处理） |
| `tools/stable-ids.txt` / `template/stable-ids.txt` | 资源 ID 锁表（4510 / 3063） |
| `app/src/main/java/net/fusionapp/core/R.java` | app 侧 ID 快照（package `net.fusionapp.core`） |
| `app/src/main/res/values/styles.xml` / `values-night/styles.xml` | IDE 主题与库样式混合大文件 |
| `template/src/main/res/values/styles.xml` | 模板主题（引擎引用 AppTheme / NightAppTheme / ApplicationTheme） |
| `app/src/main/java/net/fusionapp/core/ui/FusionUiCoreManger.java` | 预览引擎主题切换（`F()`）与 ThemeConfig 程序化上色 |
| `app/src/main/java/net/fusionapp/core/config/ThemeConfig.java` | 生成应用主题 schema（5 色 + drawer/indicator/toolbar） |
| `app/src/main/java/net/fusionapp/c/d.java` | IDE `ThemeManager`（返回 `FusionDefaultTheme`） |
| `app/src/main/java/net/fusionapp/ui/IdeEdgeToEdge.java` | 系统栏/手势区避让 |
| `app/src/main/java/net/fusionapp/ui/view/Material3Switch.java` | M3 预研自绘开关（待替换为 MaterialSwitch） |
| `template/engine/classes.dex` | 预编译引擎（5173 类，不重编，补丁脚本维护） |
| `app/src/main/assets/fusionproject/theme/Default_Light.json`、`assets/project/Default_Light.json`、`assets/templates.zip` | 默认/模板主题 JSON |
| `app/src/main/resources/lua/loadlayout.lua`、`template/src/main/resources/lua/loadlayout.lua` | 生成页面布局解析（双份，注意同步；当前仅绑定 AppBarLayout 等少量 Material 类） |

> 官方参考：[Material Components for Android – Getting started / Migration](https://github.com/material-components/material-components-android/blob/master/docs/getting-started.md)、[Material 3 迁移指南](https://m3.material.io/)；Material 1.13.0 要求 compileSdk 35、AGP 8.7.3+、minSdk 21（[release notes 摘要](https://github.com/thoser666/Vivid/pull/59)）。
