<div align="center">

![visitors](https://visitor-badge.laobi.icu/badge?page_id=BBQshine.FusionApp)

# FusionApp 3.0.0

**逆向重建的 Android Studio 工程** — 从官方混淆 APK 还原出可编译、可安装、可运行的完整 Gradle 项目

[![Release](https://img.shields.io/github/v/release/BBQshine/FusionApp?style=flat-square&label=release)](https://github.com/BBQshine/FusionApp/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%206.0%2B%20%C2%B7%20arm64--v8a%20%2F%20armeabi--v7a-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/BBQshine/FusionApp)
![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square)
![Gradle](https://img.shields.io/badge/Gradle-8.13-02303A?style=flat-square&logo=gradle&logoColor=white)
![AGP](https://img.shields.io/badge/AGP-8.13.2-4285F4?style=flat-square)

</div>

---

## Material Design 3 升级（3.0.0）

- **IDE（`:app`）真 MD3**：引入 `com.google.android.material:material:1.13.0` 及 Gradle 解析到的 AppCompat / Core / Activity / Fragment / Lifecycle / RecyclerView / ConstraintLayout / Transition / Emoji2 等闭包；`tools/rebuild_jar.py` 将旧 `fusionapp-libs.jar` 中这些库包（含各自 `R` / `R$*`）全部剥离，仅保留 `net.fusionapp.*` 与未替换的第三方旧类。
- **资源归属**：`tools/classify_resources.py` 用旧 AAR 对照集生成 `build/resource_ownership.csv`，删除由新 Maven 闭包提供的旧库资源副本；仍被保留的旧字节码引用的旧资源（例如 AndroidX Preference / Navigation 及旧 R 类常量）留在 app 资源中。新闭包已移除的 13 个旧 AppCompat 资源（1 bool + 12 drawable）以同名占位恢复，因此全部旧 ID 仍可解析。
- **ID 守卫**：`tools/verify_stable_ids.py` 现在对 stable-ids 的点号名称与 `R.txt` 下划线字段做归一化；`tools/gen_core_r.py` 从 AGP `R.txt` 生成完整 `net.fusionapp.core.R` 并合并旧 `build/R_old.java` 中只在预览缓存使用的 styleable。`tools/stable-ids.txt` 既有 4510 行未改写，`tools/stable-ids-removed.txt` 登记 4 项（2 个历史缺失字符串，以及合并 r45 #290 时随旧底弹布局重写而删除、无任何引用的 `drawable/ic_bottom_sheet_dialog_bg` 与 `layout/dialog_project_add_page`）；`template/stable-ids.txt` 完全未动。
- **主题与令牌**：`values/colors_m3.xml` / `values-night/colors_m3.xml` 提供以 `#4477e0` 为 seed 的完整 light/dark M3 色板；`FusionDefaultTheme`、`AppTheme`、`NightAppTheme`、`ApplicationTheme`、`TransparentTheme`、`BottomSheetDialog`、`AlertDialogStyle`、`SplashTheme`、`ErrorTheme`、`Permission.Theme.*` 已迁移到 Material3/DayNight 主题，旧颜色名保留并映射到 M3 角色。按钮 20dp / 高 40dp、FAB 16dp、对话框与 BottomSheet 28dp、Chip 使用 M3 默认 8dp，项目卡片保留 16dp 及 `ProjectSwipeLayout` 的 16dp 圆角 / 右侧直角接缝。
- **组件**：`Material3Switch` 已删除，全部调用点（Java 与 XML）改为官方 `com.google.android.material.materialswitch.MaterialSwitch`；应用自有布局中的 `Widget.MaterialComponents.*` / `Widget.Design.*` 父样式引用已替换为 Material3 对应项；对话框、BottomSheet、项目操作区文字色改用 `md3_on_primary` / `md3_on_error` 等角色色。
- **动态取色（仅 IDE，Material You）**：设置 → 通用 → 动态取色（`md3_dynamic_color`，Android 12+，**默认关闭**）。`FusionAppApplication` 安装 `IdeDynamicColors`：按 Activity 当前深浅配置选择 `ThemeOverlay.Material3.DynamicColors.Dark/Light` 覆盖 M3 主题属性，并把解析出的动态角色色通过 Material 的 `ColorResourcesLoaderCreator` + `ResourcesLoader` 同步写入 `md3_light_*` / `md3_dark_*` 共 74 个资源（`md3_seed` / `md3_ripple` / `md3_scrim` 由 primary 派生），因此原生布局、drawable 以及旧 jar 中以 `@color/md3_*` / `@color/colorAccent` / `@color/windowBackground` 读取的界面都会跟随壁纸配色，而不只是主题属性驱动的组件。`net.fusionapp.core.*` 预览页不参与，工程 theme JSON 仍由 `M3ThemeColors` 控制；切换开关后重新进入页面时，Activity 检测到状态变化会自动 `recreate()` 刷新已加载的视图，关闭开关会移除资源覆盖层并恢复静态 M3 色板。Android 12 以下自动回退静态色板；生成应用不启用动态取色。真机（Android 15）验证浅色/深色下 FAB、底部导航选中态、页面背景等均随动态色变化，开关双向生效，预览和生成应用保持工程主题配色。
- **模板（`:template`）T2 全量 MD3**：`:template` 引入 Material 1.13.0 及 AppCompat / Core / Lifecycle / Fragment / RecyclerView 等依赖闭包（本地 Kotlin stdlib 2.2.21 + collection 1.5.0，并排除传递 Kotlin 依赖去重）；保留旧引擎 DEX 中的业务 / Lua / WebView 类（过滤后 2,426 类），剥离被新闭包或模板模块覆盖的旧库类（2,747 类）；D8 将过滤后旧引擎 DEX、模板模块类与 AGP 生成的新库闭包合并为 `classes.dex` + `classes2.dex`（共 12,550,512 字节，9,389 类）。`AppTheme` / `NightAppTheme` / `ApplicationTheme` 的 parent 分别改为 `Theme.Material3.Light.NoActionBar` / `Theme.Material3.Dark.NoActionBar` / `Theme.Material3.DayNight.NoActionBar`，对话框 / BottomSheet / 按钮改为 Material3 parent；`template/stable-ids.txt` 3,063 项未改动（恢复 13 个旧 AppCompat 占位资源），模板 APK 6,826,702 字节。
- **老工程 manifest 兼容**：新增模板侧 `androidx.lifecycle.ProcessLifecycleOwnerInitializer` 兼容 shim（转调 androidx.startup 的 `ProcessLifecycleInitializer`）；`ProjectManifestPackager.ensureStartupProvider` 在打包编译副本中为旧工程注入 `androidx.startup.InitializationProvider`（EmojiCompat / ProcessLifecycle / ProfileInstaller 三个 initializer），不修改工程自身的 `AndroidManifest.xml`；新工程的 pm 预设已内置同一 provider。
- **theme JSON 驱动 M3 角色**：新增 `M3ThemeColors`（`:app` 与 `:template` 各一份共享实现）。以工程 theme JSON 的 `colorAccent` 为种子（Material `SchemeTonalSpot` + `MaterialDynamicColors`）生成完整 M3 色板，并用 `colorPrimary` / `textColorPrimary` / `textColorSecondary` / `windowBackground` 约束 surface / text 角色；Android 11+ 通过 Material 1.13 的 `ColorResourcesLoaderCreator` 与 `ResourcesLoader` 在 Activity 资源上覆盖 `md3_light_*` / `md3_dark_*`（74 个颜色资源），因此 Switch / Slider / RadioButton / CheckBox / Chip / 进度指示器 / Material 对话框都会跟随 theme JSON 配色，修改主题 JSON 后重新预览或重新打包即可生效（无需重装 IDE）。IDE 预览在 `FusionUiCoreManger` 解析主题后应用；生成应用由模板 `CrashLogger.init` 注册的 `ThemeJsonInitializer` 在 `FusionActivity.onActivityPreCreate` 应用。Android 10 及以下保留静态 M3 色板与原有 accent 着色。
- **切换主题即生效**：主题编辑页的“切换编辑主题”此前只切换正在编辑的 JSON 文件，预览/打包仍使用 `app.json` 里的旧 `theme`。现在通过 `tools/PatchThemeEditorSwitch.java` 给 `fusionapp-libs.jar` / `fusionapp-libs-full.jar` 的主题编辑 Fragment 注入 `ThemeActivation.onThemeSelected` → `EditorActivity.applyThemeFromEditor`，选中主题时同步更新内存 `AppConfig` 与工程 `app.json` 的 `theme`，预览和下一次打包立即使用新主题；工程设置里原有的主题选择保持兼容。
- **弹窗透明窗口修复**：M3 主题迁移误把 `BottomSheetDialog` 风格的 `android:windowBackground` 设成 `@color/md3_surface`（`AlertDialogStyle` 同样被覆盖），使“创建应用”等 `net.fusionapp.ui.e.m/p` 系列旧式 BottomSheetDialog 变成全屏不透明窗口、底层工程列表不可见。现将 `BottomSheetDialog` 恢复为 `@android:color/transparent`，并移除 `AlertDialogStyle` 的 `windowBackground` 覆盖（继承 Material3 父主题）；这些旧式弹窗全部是透明窗体的底部 M3 BottomSheetDialog。
- **手势导航区适配**：`BottomSheetDialog` 样式与新增的 `AppBottomSheetDialogTheme`（各主主题的 `bottomSheetDialogTheme`）显式设置 `enableEdgeToEdge=true`、`android:navigationBarColor=@android:color/transparent`、`android:windowLightNavigationBar=@bool/window_light_navigation_bar`、`android:enforceNavigationBarContrast=false`，使“创建应用”等底部弹窗及直接 `new BottomSheetDialog(activity)` 的底部弹层真正绘制到手势导航栏下方，手势线浮在弹层背景上（不再是一条独立色带）。另外 `FusionActivity` 在运行时 `setTheme(AppTheme/NightAppTheme)` 后不会刷新 manifest 主题里已解析的导航栏颜色，因此 `FusionUiCoreManger.F()`（IDE 预览）与模板 `ThemeJsonInitializer`（生成应用）都会按 theme JSON 的 `windowBackground` 调用 `M3ThemeColors.applyNavigationBar`，重新设置导航栏背景色与明暗手势线（Android 8+ 设置 `SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR`，Android 10+ 关闭导航栏对比度强制）。Android 15 真机验证“创建应用”深色弹窗的弹层背景延伸至屏幕底部、手势线沉浸显示；深色主题预览的手势区域也与背景一致。
- **底部弹层内容底色统一**：`dialog_base.xml` 使用的 `ic_bottom_sheet_dialog_bg` 原先填充 `@color/dialogBackground`（`md3_surface_container_high`），与 M3 Modal BottomSheet 容器（`colorSurfaceContainerLow`）颜色不同，导致 `创建应用` 等自定义底弹在底部露出一条色差带。现改为 `?attr/colorSurfaceContainerLow` 与弹层容器同色；真机验证“创建应用”整张弹层到屏幕底部为同一底色，与“打包配置”一致。合并 r45 #290（全局旧底部弹窗统一）后 `dialog_base.xml` 等旧底弹布局已重写为统一 BottomSheet 结构，`ic_bottom_sheet_dialog_bg` 不再被引用并随 #290 删除，其 ID 列入 `tools/stable-ids-removed.txt` 白名单。
- **“注意”提示卡深色适配**：`AlertMessageView` 从旧 `fusionapp-libs.jar` 字节码恢复为源码，改用主题属性配色：卡片 `colorSurfaceContainerHigh`、标题 `colorOnSurface`、正文 `colorOnSurfaceVariant`、操作按钮 `colorPrimary`；错误类型使用 `colorErrorContainer` / `colorOnErrorContainer`。旧字节码把 warning 卡片背景硬编码为白色、正文用主题亮色，深色模式下几乎不可读；真机验证“菜单项”弹层里的“注意”卡片在深色下为深色卡片、正文/按钮清晰可读，黄色警告图标保留。
- **默认主题 JSON**：`assets/fusionproject/theme/Default_Light.json`、`assets/project/Default_Light.json`、`assets/templates.zip` 内 `drawer/theme/Default_Light.json` 与 `Night.json` 更新为 M3 色值；旧工程缺少新字段时仍按原有默认值解析，兼容旧主题文件。
- **Baseline Profile 重采**：在 Android 15 真机重采模板 profile（`:templatebaselineprofile:collectNonMinifiedReleaseBaselineProfile`，模板交互用例 2/2 通过）：startup 规则 2,745 条 / 212,351B、page 规则 2,681 条 / 205,496B；app profile 保持 14,663 条 / 1,147,484B。
- **已知限制**：生成应用现在是真 Material 3（`MaterialSwitch`、Chip、Slider、真正 `LinearProgressIndicator`、M3 配色 / 形状 / 对话框），配色来自工程 theme JSON 派生（不使用系统动态取色）；theme JSON → M3 角色的运行时资源覆盖依赖 Android 11+（API 30+），更早系统保留静态 M3 色板与既有 accent 着色；Material 闭包之外的旧 AndroidX 库（Preference / Navigation / Media / WebKit 等）仍保留旧类与资源；真机验证机型为 Android 15（API 35），未覆盖 API 23 / 29 设备。

---

## 📖 这是什么

FusionApp 是一款运行在 Android 手机上的 **Lua 应用开发 IDE**：在手机上新建工程、编写 Lua 代码与界面配置，然后一键打包成独立的 APK。

本仓库是 **FusionApp 3.0.0**（包名 `net.fusionapp`，versionCode 60，targetSdk 34，Material Design 3 版）的完整逆向重建工程。最初基于官方 **2.0.0-beta8.7.2**（versionCode 27）APK 还原，随后持续修复并升级；当前为 Material Design 3 主线（Material 1.13.0，模板 T2 全量 MD3）。官方包经过 R8 混淆与裁剪，本项目以原版 APK 为基准，还原了资源、清单、Lua 脚本和可编译源码。**自 r40 起所有 37 个 ASM 补丁已全部退役：原补丁目标与其余高价值类已还原为 Java 源码，`rebuild_jar.py` 的补丁 steps 为空。** 目标不是“能看的反编译文本”，而是 **能直接用 Android Studio 打开、Sync、编译、安装运行** 的工程。

- 🧱 两个模块：`app`（IDE 本体）+ `template`（打包模板）
- ✅ `gradlew :app:assembleDebug` 构建通过，资源 ID / Lua / 清单 / 组件与原包逐项对齐
- 🧪 已在真机（Android 15）验证：预览、调试台、打包、崩溃日志
- 📦 预编译 APK 见 [Releases](https://github.com/BBQshine/FusionApp/releases/latest)

> 📌 本仓库仅用于学习、研究 Android 逆向与工程重建，请勿用于商业分发。详见文末[声明](#-声明与致谢)。

---

## ✨ 功能特性

### IDE 本体（`app` 模块）

| 能力 | 说明 |
| --- | --- |
| 工程管理 | 新建 / 打开 / 导入工程；页面（`pages/*/main.lua`，页面名支持中文 / Unicode 字母数字与 `_` / `-`）、`view.json`、`control.json`、主题（`theme/*.json`）、应用图标；首页项目卡片长按菜单新增“置顶 / 取消置顶”，置顶项目排最前，取消后恢复原修改时间顺序；置顶卡片右上角蓝色“置顶”文字 + 更浅卡片底色（日 / 夜）；卡片左滑露出蓝色“置顶 / 取消置顶”+ 红色“删除”按钮；置顶 / 取消置顶 / 删除均弹居中胶囊确认框；首页列表新增“置顶 N / 全部 M”分组标题（#267）；主页溢出菜单新增“导入模块”（#270）；卡片左滑时左侧保持 16dp 圆角、右侧接缝直角，红色“删除”外侧圆角 16dp 与卡片一致（#271） |
| 项目回收站 | 删除工程先进回收站（默认 `files/.recycle`），Snackbar 可撤销；设置 → 回收站可查看 / 恢复 / 永久删除；回收站位置用 SAF 文件夹选择（默认 / 重新选择 / 恢复默认，迁移已有回收项，失败回滚）；永久删除二次确认；溢出菜单新增“清空回收站”（空回收站直接 Toast；1 项复用原单项目永久删除确认；多项汇总确认后逐个永久删除并统计失败）（#268） |
| 图片查看 | 代码编辑器文件树点图片（png / jpg / jpeg / gif / webp / bmp / heic / heif 等）打开独立 `ImageViewerActivity`：顶部灰栏显示文件名、修改时间、大小、像素尺寸；图片小图原尺寸居中 / 大图等比缩放；右上按钮切换白 / 黑 / 灰背景（导航栏同步），无溢出菜单 |
| Lua 代码编辑器 | 基于 sora-editor 0.24.4（已补丁）：高亮、补全（内置库 / Android 类方法 / 用户函数 / 表构造内 102 个 loadlayout 属性词）、缩进参考线、格式化、自动缩进、自动保存、文件树（底部弹窗 / 左侧导栏 / 右侧导栏可配，文件夹长按可导入文件）；HTML / JSON 格式化、JSON 只读树形可视化；底部快捷符号栏可分组自定义（默认组常驻、27 项；增删 / 拖动排序 / 当前组 JSON 导入导出 / 短按与长按动作）；字号 / 自定义行距 / 自动换行不断词；退出后按文件恢复上次编辑位置；支持自定义配色（浅色 / 深色分开编辑）；选中区首次点击保留选区并弹输入法、第二次点击同一选区取消选区并定位光标（#277）；项目代码编辑器底部保留半屏留白（#278）；清单页返回页面 / 代码页时恢复顶部页签指示器（#281）；单文件预览携带工程目录并加载工程 libs（#282）；块注释 `--[=*[...]=*]` 支持任意数量等号（#284）；浏览页弹窗改为与打包配置一致的底部弹窗（#286） |
| 界面配置 | 页面 / 布局可视化选择与编辑（`UISelectorActivity`、`TextEditorActivity`）；全局旧底部弹窗（输入 / 列表 / 数字 / 图标来源 / 新建工程 / 新建页面 / 浏览页等）统一为打包配置样式（#286 #290） |
| 打包 APK | 将工程资源、页面与图标注入模板引擎，生成可安装的独立 APK（“打包”）；支持中文文件名，使用 apksig 做 v1 + v2 签名；`resources.arsc` 为 STORED 且 4 字节对齐（修复 targetSdk 34 打包 APK 安装报 -124）；项目 AndroidManifest.xml 由 ARSCLib 编译为最终二进制根清单（#141）；点击“打包”先打开当前工程的打包配置 BottomSheet（9 项开关独立保存于 `<project>/.build/build_config.json`，首次从旧全局偏好播种），点“开始打包”后显示实时打包日志 BottomSheet（阶段 / 进度 / 后台运行；成功后可“关闭 / 分享 / 安装”，日志可上下滚动查看并自动跟随到底；打包中显示 0→100% 进度条与“打包中 N%”，完成后变绿；成功态可“保存并分享日志”生成文本文件并调系统分享；全局“构建”分类仅保留“APK 输出文件夹”（原构建开关都在各工程打包配置中）；模板资源仅保留 en / zh / zh-rCN / zh-rHK / zh-rTW，28 个 native 库改以 DEFLATED 压缩（#279；T2 后模板 6,826,702B） |
| 打包配置（每工程独立） | 9 个开关只对当前工程生效：加密Lua（默认开）/ 页面安全校验（默认开，依赖加密Lua）/ 配置Base64加密 / 应用与主题 Base64 加密 / 资源清理优化 / APK性能优化 / DEX迁移 / Lua转SO / 打包后自动安装；每次打开/切换即时写 `<project>/.build/build_config.json`，打包激活不可变快照供各 pass 读取，`.build` 不进入最终 APK；首次缺文件用旧全局开关一次性播种；底部签名卡显示当前方案并可进入签名配置页 |
| APK 输出文件夹 | 设置 → 构建：默认输出到 `getExternalFilesDir("release")`（为空退回内部 `files/release`）；点击用 SAF 选择自定义目录（持久读写授权，可重新选择 / 恢复默认）；打包成功后由 `ApkOutputFolder.export` 复制一份 APK 到自定义文件夹（同名覆盖）并写入打包日志，默认输出仍保留；Android 11+ 不允许授权存储根 / Download 根，需选子目录（如 Documents） |
| 原生库（ABI） | IDE 与打包模板均含 arm64-v8a + armeabi-v7a 各 14 个 .so（新 `lib.zip` 的 28 个库；移除 libluv / libtcc / libthreads / libyaml）；`abiFilters` 同时包含两个 ABI |
| APK优化 | 设置项（默认关闭）：性能优先打包——图片 / 音频 / 视频 / 字体等媒体资源以 ZIP STORED 存储并 4096 字节对齐；关闭时保持原压缩方式（开启后 APK 体积会变大） |
| DEX迁移 | 项目打包配置项（默认关闭）：开启后打包时用 DexMerger 把项目 `libs` 中多个 dex 合并为 APK 根目录 `classes2.dex`（模板 `classes.dex` 不变）；无法读取 / 重复类 / 64K 等导致整体合并失败时，**跳过不兼容的 DEX，其余仍继续合并**，被跳过的 DEX 仍按原顺序单独迁移为后续 `classesN.dex` 不丢失；`libs` 里还有其他文件时只移走 dex 并保留目录 |
| DEX 重新划分 | 项目打包配置项（默认关闭，**必须先开启 DEX 迁移**；迁移关闭时该行置灰、开关清除）：用 smali-dexlib2 3.0.9 `DexPool` 把 APK 根 `classes*.dex`（含模板 `classes.dex`）与 `assets/libs/*.dex` 全部按每 DEX 65536 上限重新划分（固定上限，16 位索引池）；重复类保留先出现定义并计数，单个类超限 / 读写失败则放弃本次并保留原 DEX；成功后替换根 DEX 并清理已并入的 libs DEX，**整个工程只有 1 个 DEX 时跳过**；打包日志输出读取 / 写出进度与最终统计；执行顺序：DEX 迁移之后再做重新划分；两者都开时 DEX 迁移只把 libs DEX 逐个移动到根目录 classesN.dex（不做 DexMerger 合并），随后由重新划分统一处理 |
| 页面安全校验 | 项目打包配置项：默认开启且依赖“加密Lua”；打包时仅对 `assets/pages/<page>/main.lua` 注入 fail-closed 校验（`local __fa2_guard_ok=false`，pcall 读包名且与打包包名完全相等才置 true；否则 `finish()` / `os.exit()` / `error(...)`），页面脱离本应用运行被拦截（关闭“加密Lua”时整行禁用） |
| 配置Base64加密 | 项目打包配置项（默认关闭）：开启后打包副本中每个 `control.json` / `view.json` 的原始字节以 Base64（NO_WRAP）写入 APK，模板启动前自动解码回运行目录；源工程保持原 JSON；仅编码不是强加密，关闭时原样打包 |
| 应用与主题 Base64 加密 | 独立项目打包配置项（默认关闭，可单开 / 与旧开关同时开）：打包时把 `app.json` 与 `theme/` 递归下所有 `*.json` 原文 Base64 写入 APK；模板启动早期在内存中解码（引擎资产读取器改走 `ConfigJsonBase64.readAssetText`），不落失真数据；源工程保持明文；仅编码不是强加密 |
| Lua转SO | 设置项：默认关闭；打包时把 `assets` 下递归所有 `.lua` 及已添加模块（`AppConfig.modules`）的 `lua/<module>/…` 编译为 0x1a 二进制 Lua 字节码，并为 arm64-v8a / armeabi-v7a 各生成一份独立 `libLuaPackElf*.so`，替换为 66 字节 `require` stub（按进程 ABI 加载） |
| 资源库 | 工程模板（`templates.zip`）、模块（`modules.zip`）、Material 图标 |
| 图标设计器 | 新设计器：快速 / 高级面板、蒙版与渐变、颜色 / 大小 / 变换 / 阴影、972 个本地 material 图标 + Iconfont 搜索、取色器、SVG 导入、192px PNG 导出 |
| 图标仓库 | “我的 → 图标仓库”：本地图标（972 个 / 16 个中文分类，`material-icons.zip` 全部为 `.svg` 文件名）与网络图标（iconfont.cn 搜索 / 分页 / 滚动加载）；支持保存到相册、导出 SVG、分享、制作图标；保留旧 `IconsLibraryActivity` 入口别名。选入项目并栅格化后 `images` 内文件名统一 `.png`（MCP `icon_import` 同）；旧 `.svg` / 无扩展名工程仍可读取；`images/private_app` 仅在真正选固定图标时创建 |
| 设置增强 | 设置顶部“通用”：搜索设置（输入标题 / 摘要过滤，点结果滚动定位）、主题模式（跟随系统 / 浅色 / 深色，与“我的 → 夜间模式”同步）、恢复默认设置；回收站 / APK 输出文件夹 / 回收站位置均用 SAF 文件夹选择器；通用分类新增“IDE 预览安全拦截”开关（key `ide_preview_guard`，默认开启；关闭后静态扫描与运行时包装全部跳过）（#283）；设置项 13 项功能图标；关于入口从设置“其它”迁至“我的”第 7 项（#287） |
| 关于 | “我的 → 关于”：标题显示 `FusionApp <versionName>`（读 PackageManager，回退 BuildConfig）；“分享当前安装包”复制 APK 到 cache/share 并经 FileProvider 分享；“加入QQ群：568348308”（检测 QQ，未安装时提示）；“联系作者：3052673198”（复制到剪贴板）；用户协议 / 隐私政策 / 开源相关为离线本地 HTML（AboutHtmlActivity，禁网络加载）；关于页与文档不含底部版权文案（#287–#289） |
| 开发辅助 | API 浏览器（类 / 成员索引，复制 `import` 代码）、Lua 官方手册、导入分析（后台执行 + 预建索引）、语法查错、类详情；文件浏览器删除文件改为明确确认（文件名 + 绝对路径 + 不可恢复提示，不再弹算术验证）；IDE 教学手册（我的 → 教学手册：单文件离线 HTML，10 章 / 搜索 / 目录 / 深浅色） |
| 预览调试台 | 仅 IDE 预览时出现的悬浮控制台，捕获 `print`/`error`/`assert` 与运行时 / 语法错误 |
| 稳定性 | Splash 跟随主题（浅色 #FAFAFA / 深色 #1B1B1B）、ErrorActivity、崩溃日志、覆盖安装自动刷新资源；手势提示线 / 导航栏随主题明暗适配；编辑器 onStop 空 FileBean / 恢复期空 ViewConfig 修复（多 tab 与进程重建后完整恢复）；模板新增同款 ErrorActivity 崩溃报告页（未捕获异常先存盘，独立 :crash 进程，仅手机 / 崩溃信息，可复制 / 重启） |
| 工具页 | 代码手册（工具页入口，`CodeManualActivity`：`assets/manual/code.zip` 1254 条，分类 / 全文搜索 / 代码 Dialog + 一键复制 + 语法高亮；原 LuaManualRepository 与 MCP `lua_manual_*` 保留；“我的 → 教学手册”仍是独立离线 IDE 教学手册 HTML → `assets/manual/ide_manual.html`，44,546 字节，10 章 / 30 可搜索块 / 深浅色）、项目内替换（`.lua` / `.aly` 字面量批量替换）、DEX仓库（内置 27 个 DEX，多选添加到工程 `libs`）、备份源码（多选 / 全选工程，每工程单独压成 .fap 再合并为 ZIP，经 SAF 保存到 Download；.fap 根目录直接为工程内部文件）、还原已备份源码（选择备份 ZIP / 单个 .fap，同名工程确认覆盖，失败回滚）；源码备份不包含项目 .signing 签名目录，旧备份还原时忽略 .signing 条目，覆盖还原保留目标工程已有签名（#274） |
| 代码编辑器 | 工具页独立编辑器：Lua 高亮 / 补全 / 缩进参考线、代码片段 BottomSheet（9 类 111 条）、42 键横向符号条（粘贴固定）、选区蓝色高亮与上下文操作（最前“复制选中代码”原样复制选区）、SAF 读取 / 保存、草稿；运行无需建工程，自动装载 DEX 仓库 27 个 DEX 并自动加载 import / loadlayout 等基础库；“导入分析”可识别缺失的 Java 类并多选导入 |
| MCP 服务 | 工具页 MCP 卡片 → MCP 服务（原“我的”第七项已移出）：内置 MCP Streamable HTTP 服务（默认 `127.0.0.1:8765`），41 个工具覆盖项目 / 文件 / 页面 / 菜单 / 标签 / 图标（本地 + 网络）/ 配置 / 权限 / 运行预览 / 日志、只读 API 浏览器、独立代码编辑器（4 个）与 Lua 教学手册（4 个）；支持局域网、令牌鉴权、前台服务通知（Android 14 specialUse）；“打开软件时自动启动”开关默认关闭 |
| Mainfest预设（清单） | 项目级完整 `AndroidManifest.xml` 预设：编辑 / 语法检查 / 格式化 / 底部 18 键 XML 符号栏 / 权限词典（`uses-permission` 插入 `<application>` 前）；旧 `permission.xml` 自动迁移；打包时用 ARSCLib 编译为最终二进制根清单，修改 package / version / label 等会进入最终 APK（清单为打包权威）；清单页保存或 MCP `app_config_update` 修改应用名 / 包名 / 版本名 / 版本代码时同步清单对应属性（`ProjectManifestSync`，保留注释 / 权限 / CRLF）；左下“加 ACTIVITY”按钮弹出“添加 Activity”对话框：输入 Activity 名字 + pages 下页面目录（两输入框初始为空、不预填），校验后插入普通 `activity-alias` 模板（`name` / `targetActivity=net.fusionapp.core.PageEntryActivity` / `label` / `meta-data net.fusionapp.page_name`），不自动补 `exported` / intent-filter，保存后生效；权限侧栏行更紧凑，点权限即添加（图标变绿）/ 再点已添加权限经确认后移除；“全部权限 / 已添加”双标签；溢出菜单新增撤销 / 重做 / 搜索替换 / 校验清单 / 自动换行 / 收起展开符号栏 / 重置默认模板；字体大小 / 行距 / 自动换行 / 缩进线与项目 Lua 编辑器共享同一偏好与配色 |
| 桌面页面入口 | 项目清单可声明 `activity-alias` → `net.fusionapp.core.PageEntryActivity`，alias 内 `<meta-data android:name="net.fusionapp.page_name" android:value="<页面目录>">`；点桌面图标无需 extras 直接加载 `pages/<页面>/main.lua`；模板与新项目预设自带 PageEntryActivity，旧项目打包时自动在 `<application>` 起始处为编译副本补声明 |
| 签名密钥 | 项目“清单 → 签名密钥”（签名配置页已按参考图重做）：默认签名（IDE 内置证书）或项目专属 JKS（导入 .jks、库密码 / alias / 密钥密码），两者都用同一套 7 种 V1/V2/V3 方案选择器；默认签名也**真正按所选方案签名**（可选仅 V3 或 V1+V3 等）；配置与密钥保存在项目 `.signing/`（不写 `app.json`、不进 APK）；重新导入工程仍可签名；密码改用本机 Android Keystore AES-256-GCM 加密保存（配置 version 2，enc:v1: 密文），旧明文读取时自动迁移，换设备或清除应用数据后需重新填写；签名配置页底部保存栏适配系统手势线与输入法（#272–#273） |
| 检查更新 | 主页自动检查 GitHub `releases/latest`（按 versionCode 比较，静默失败）；发现新版弹更新 BottomSheet：更新日志 / 发布日期 / 大小 / 下载链接 / “跳过此版本”；APK 下载支持进度、暂停 / 继续、HTTP Range 断点续传（跨进程）、失败重试与 sha256 校验，完成后调系统安装器；设置“更新 → 检查更新”默认开启 |
| Baseline Profile | app 与模板集成 `androidx.baselineprofile` 1.4.1 + `profileinstaller` 1.4.1；`:baselineprofile` / `:templatebaselineprofile` 用 BaselineProfileRule 在 Android 15 真机采集冷启动规则（2027-01-01 T2 后重采：app 14,663 条 / 1,147,484B，template page 2,681 条 / 205,496B + startup 2,745 条 / 212,351B）；APK 内 `assets/dexopt/baseline.prof` + `.profm`，模板内同样内嵌 profile（#280 新增 pageInteractionProfile 与采集夹具）；模板注入 profileinstaller 运行时类供旧系统安装 profile |
| WebView | 图片上传、相机 / 麦克风权限；视频全屏沉浸式（隐藏系统栏、退出恢复方向） |
| 账号 | 登录 / 注册 / 找回密码 |

### Lua 代码编辑器

编辑器由 TextWarrior 迁移到 [sora-editor](https://github.com/Rosemoe/sora-editor)（Rosemoe），在保留原 `LuaEditor` 公开 API 的前提下重写：

- **高亮**：深色 `SchemeDarcula` / 浅色 `SchemeEclipse`（关键字橙、字符串与数字绿、注释灰、其余白）
- **自动缩进**：2 空格；`getIndentAdvance()` 按块平衡计算 `if/for/while/function/repeat/switch/{` 与 `end/until/}`，`else/elseif` 不改变平衡
- **格式化**：逐行整理缩进（2 空格，`else` 半档），格式化后保持光标与滚动位置
- **自动保存**：1.5 秒防抖，`onPause` / `onStop` / 切文件时兜底写盘
- **补全**：Lua 标准库、`http` / `cjson` / `import` 等内置模块，Android / Java 类、方法与字段，用户自定义函数；在 Lua 表构造 `{...}` 内额外提供 102 个 `loadlayout` 属性词（如 `layout_width` / `layout_margin` / `layout_weight` 等，附中文说明），顶层代码不注入，保持原有符号优先级与去重上限；Lua 内置函数补全权重置顶（`pairs` / `pcall` / `print` 等聚在最上方），选择内置调用函数自动补上 `()` 并把光标放在括号中间（如 `print(|)`）
- **缩进参考线**：按代码块范围绘制（`function` / `if` / `for` / `while` / `{}`），与旧版一致；跟随缩放 / 行高变化，滚动后位置正确；默认低透明度灰色，可在“编辑器配色 → 启用彩色缩进线”按层级开启 8 色（默认关闭）
- **位置记忆**：退出 / 切换编辑器后按文件路径恢复上次光标与滚动位置（每个页面 / 文件独立）
- **编辑器配色**：溢出菜单进入；浅色 / 深色两套方案独立保存（24 个基础色槽 + 8 个缩进线色槽 110–117），实时预览、重置、JSON 导入 / 导出；色槽使用 IDE 自带颜色选择器，修改后返回编辑器立即生效；新增“启用彩色缩进线”开关（默认关闭，使用原版灰色；开启后按层级使用 8 色递进，浅 / 深两套独立）
- **自动换行**：溢出菜单“编辑器配色”下方新增开关（默认关闭，SharedPreferences `code_editor_word_wrap` 持久化），切换即时生效并跨重开工程保持
- **搜索 / 跳转输入**：溢出菜单“转到 → 搜索 / 跳转”的输入框文字与 hint 跟随日夜主题切换颜色（深色浅字 / 浅色深字）
- **光标**：项目编辑器光标 2dp（深色纯白 / 浅色深蓝）、约 500ms CursorBlink 闪烁；进入代码页或从后台 / 配色页返回通过 `requestEditorFocusWhenReady()` 延后到就绪时自动聚焦，光标立即显示；关闭 sora `MoveCursorAnimator`（保留闪烁，去掉移动动画重绘）；Tools 独立编辑器保持 1.5dp 蓝色闪烁
- **标题栏 / 编辑区高度**：项目 EditorActivity 的 Toolbar 改为 `noScroll`（滚动编辑器不再折叠标题栏，Android 17 常显）；项目编辑器关闭 sora 额外半屏滚动区，并移除编辑器根布局多余的 `paddingBottom`，底部快捷栏直接贴系统导航区域上方
- **文件树**：代码页工具栏文件夹按钮打开（IDE 设置 → 编辑器 → 文件树显示方式：原版底部弹窗 / 左侧侧滑栏 / 右侧侧滑栏，默认底部）；展开折叠、文件图标、当前文件高亮；新建文件 / 新建文件夹 / 重命名 / 复制路径 / 删除（确认框显示完整路径，删除当前文件时安全切到下一个标签）；点项目根 `AndroidManifest.xml` 跳转 Mainfest 预设编辑页；每个文件夹（含根标题）长按或菜单“导入文件”调用系统文件选择器（单选 / 多选）导入到该文件夹，后台流式复制，同名自动改为 `name (1).ext` 不覆盖；隐藏 `.build`；点 `app.json` 等核心文件禁止编辑
- **关键词高亮**：Lua 关键词表补上 `continue`，与 `if` / `then` / `end` 同色加粗；未加入补全或其他逻辑
- **格式化 / JSON 可视化**：HTML / JSON 格式化（2 空格缩进、幂等；HTML 的 `script` / `style` / `pre` / `textarea` 原文保留，JSON 数据与键序等价）；`.json` 文件更多菜单 → 代码 → “JSON 可视化”只读树形对话框（展开 / 收起对象与数组，错误只 Toast 不改文本）；`app.json` 禁止编辑（文件树点选与打开 / 保存 / `LuaEditor.d1` 多层拦截）
- **编辑快捷功能栏**：设置 → 编辑器 → 编辑快捷功能栏：v2 分组模型（默认组常驻不可删；自定义组可重命名 / 删除；新组插到最左并设为当前，初始快捷项深拷贝默认组配置；最多 20 组、组名 24 字）；当前分组可 JSON 导入 / 导出（单组格式，兼容旧全量导出），恢复默认只重置当前分组；每项可配置标题、短按功能、长按功能（插入文本 / 插件 / 查找替换 / 复制 / 剪切 / 粘贴 / 各种行操作 / 大小写 / 缩进 / 切换注释 / 格式化 / 压缩 / 撤销重做 / 位置与光标移动 / 括号匹配 / 设置 / 编辑快捷功能栏等，insert_text 支持 `$$` / `$T` / `$S` / `$E`）；新增项插到最上方，改动即时保存并应用到底部栏；底部实际栏保持 15sp，管理页条目字号更小
- **编辑器排版**：设置 → 编辑器：字体大小（默认 15sp，范围 10–32，SeekBar 滑块）、自定义行距（默认 1 倍，0.8–2.0 步进 0.1）、自动换行不断词（默认开）；`LuaEditor` 构造与 `onResume` 从 SharedPreferences 读取并应用，缓存代码页返回立即生效
- **print 控制台 / 代码手册**：`DebugConsole.dispatch` 将异步 print / error / assert / system 日志转主线程安全写入，子线程 print 也显示在调试控制台；新增设置“print 弹出 Toast”开关（默认开，关闭只写控制台）；工具页入口恢复为独立“代码手册”（`CodeManualActivity`，1254 条离线 Lua 手册），我的教学手册仍是 IDE HTML
- **手势区 / 底部避让**：新增 `IdeEdgeToEdge`（IDE 页面透明导航栏、图标明暗跟随深浅色；非主页只加顶部 inset，页面背景绘到手势区；主页 BottomBar 自己铺到底、只给 nav 内容加底部 inset）；Manifest预设的 MaterialToolbar 不再被状态栏盖住，底部符号栏 / 权限状态行避让手势线；项目代码页快捷栏、工具代码编辑器底部符号栏避让手势线（键盘弹出时上移）；打包配置 / 日志 BottomSheet 导航手势区补同色底衬
- **Manifest / XML 编辑器**：权限侧栏行更紧凑（44dp 圆卡 / 24dp 图标 / 15sp 标题 / 12sp 摘要）；点未添加权限立即添加并绿色勾选，再次点击弹确认后移除；“全部权限 / 已添加”双标签 + 搜索；溢出菜单新增撤销 / 重做 / 搜索替换 / 校验清单 / 自动换行 / 收起展开符号栏 / 重置为默认模板；字体 / 行距 / 自动换行 / 缩进线与项目 Lua 编辑器共享同一偏好；XML 缩进线在空行与自动折行处保持连续；本页溢出菜单带轻微缩放 + 淡入淡出
- **主页 / 交互**：项目卡片按压改为触点附近的柔和光晕 + 轻微缩放（不再整卡变灰）；长按项目卡片更快弹出原“删除 / 导出”菜单（约系统长按时长 55%、至少 200ms，仅项目卡片）；主页 BottomBar 撤销实验性青灰胶囊样式，恢复原版图标 / 配色并把栏体加高到 64dp；进入项目编辑页用 `DeferredLoadViewPager` 把首屏 PageAdapter 装载延迟到首帧之后，先显示居中 ProgressBar 占位
- **DEX 合并**：`DexMigration` 整体合并失败后逐个尝试并入，只跳过不兼容 / 损坏的 DEX，其余仍继续合并；被跳过的 DEX 仍按原顺序单独迁移，不丢失
- **其他**：设置条目补齐功能图标；“缓存时效”当前值显示在右侧行尾（`CacheTimePreference`）；`GestureSafeDrawerLayout` 禁止项目代码页文件树侧栏被边缘手势拉出（工具栏按钮程序化打开仍可）
- **页签指示器**：新增 `EditorTabIndicator`，`EditorTabs.show` 缓存页签重新显示时按当前页签重建顶部 MagicIndicator 并恢复子页 / 文件高亮；隐藏页签的过期标题发射被忽略；`PatchEditorTabs` 把 `EditorActivity.w(String[])` 整体替换为 `EditorTabIndicator.onTabs(this, tabs)`（修复页签缓存后从代码页返回项目页指示器仍停在 main.lua）
- **DEX 重新划分依赖**：app/libs 新增 `smali-dexlib2-3.0.9.jar` + `guava-31.1-android.jar` 本地依赖（排除与 guava 重复的旧 listenablefuture）；打包配置“DEX 迁移 / DEX 重新划分”两行：关闭迁移会同时清除重新划分、迁移关闭时重新划分置灰，需先开迁移；只有 1 个 DEX 时直接跳过不改写
- **更新弹窗滑动修复**：`dialog_app_update.xml` 的 `update_changelog_scroll` 改为 `androidx.core.widget.NestedScrollView`，移除 `update_changelog` 的 `android:textIsSelectable="true"`；更新日志滑到底后反向下滑先滚回内容、不再直接关闭更新 BottomSheet；Java 无需改（#227）
- **取消按钮统一中文**：英文系统下 9 个 Java 文件 22 处 `android.R.string.cancel` → `R.string.cancel`；`dialog_base` 的 negative 按钮、`Preference.DialogPreference` negativeButtonText、app/template strings 的 `mtrl_picker_cancel` 固定为「取消」（#228）
- **APK 输出文件夹**：新增 `ApkOutputFolder` / `ApkOutputFolderPreference` / `ApkOutputFolderPickerActivity`（透明、exported=false、已注册）与 `ic_setting_folder_24`；SAF `ACTION_OPEN_DOCUMENT_TREE` 选择目录并持久授权（API26+ EXTRA_INITIAL_URI 当前目录）；默认摘要显示外部 `files/release`，已设置显示内部存储 / xxx；`ProjectBuildUi.onBuilderSucceeded` 构建线程调用 export 复制 APK 到自定义目录（同名覆盖）并追加日志，未设置返回 null 保持原行为；已设置时点按弹当前文件夹 / 重新选择 / 恢复默认 / 取消（#229–#230）
- **项目置顶**：新增 `ProjectPin`（默认 SharedPreferences `home_pinned_project_paths` JSON 数组，最新置顶在前，不存在目录读取时剔除）+ `PatchProjectPin`；项目卡片长按原“删除 / 导出”下追加“置顶 / 取消置顶”，切换后从磁盘重载列表并把置顶项移到最前，更新同一 adapter list + LiveData 刷新；取消置顶恢复原修改时间顺序（#231）
- **选择柄自动滚动**：修复 sora-editor 边缘滚动加速不生效的问题（`isSameSign` 阈值 / 初始步长 8dp → 12dp）
- **搜索**：内置搜索；空查询时点“下一个 / 上一个”不再崩溃
- **语法查错**：“代码 → 语法查错”用本地 `loadstring` 只编译不执行，不再下载远程脚本
- **导航**：转到 → 函数 弹出函数列表（支持中文 / 混合函数名与表方法）
- **其他修复**：文件标签条常驻、文件入口移到工具栏、多行注释 / 长字符串着色、多行粘贴不卡顿、选区手柄拖拽优化
- **选择区点击**：单击已选中的文字内部不再把选区收成光标——保持原有选区、聚焦并弹输入法（`LuaCodeEditor.dispatchTouchEvent` 记录 / 恢复；移动触摸、多指、长按或选择变化时不干预原行为）；格式化成功后弹出“已格式化”Toast（内容已格式化也提示）
- **内联搜索 / 跳转**：不再用 `ActionMode`（避免深色下工具栏上方闪白条），改 LuaEditor 内联 48dp 搜索条（搜索 / 行号、上一个、下一个、× 或跳转按钮），显示 / 隐藏保存并恢复滚动位置；颜色随深浅主题
- **置顶标识 / 左滑 / 回收站**：置顶卡片右上角蓝色「置顶」文字（日间 #4477e0 / 夜间 #8ab4f8）+ 更浅的置顶底色（日间 239→247→255、夜间 32→40→48 三级）；卡片左滑（`ProjectSwipeLayout`）露出蓝“置顶/取消置顶”与鲜红“删除”；置顶 / 取消置顶 / 删除 / 永久删除统一用居中胶囊 `ConfirmDialog`；删除进回收站（默认 `files/.recycle`，SAF 可选位置并迁移，可撤销 / 恢复 / 永久删除）
- **页面安全校验 / DEX 去重 / 打包日志**：PageGuard 改为 fail-closed 脚本（默认 false，仅包名相等才 true，否则 finish / os.exit / error）；DEX 迁移与重新划分同时开启时迁移只移动不合并且日志说明；打包弹窗新增进度条 + `打包中 N%` + 成功绿色 100%，成功态可“保存并分享日志”；#254 修复打包日志自动滚动（显式 `logFollowTail`、程序滚动屏蔽、OnPreDraw 同步 `scrollTo` 贴底，用户上滑停止跟随、回到底部恢复）
- **设置增强**：顶部“通用”含搜索设置（过滤叶子项，点结果等窗口焦点回调后滚动定位）、主题模式（跟随系统 / 浅色 / 深色，`night_mode_key` 1/0/-1，与“我的 → 夜间模式”同步）、恢复默认设置（按当前 PreferenceScreen 收集 key，保留置顶 / 快捷栏 / 回收站 / 配色等）；设置页 Activity 重建工具栏 null 崩溃通过 `SettingsToolbarCompat` 修复；Mine 夜间模式开关与设置同步
- **全量 ASM 补丁退役 / jar 源码化（#242–#253）**：把设置页 Fragment、Mine 页 / ViewModel、新建工程对话框、ProjectFragment / adapter、LuaDexLoader / RSASecurity / 权限 Receiver、project.b / g、ProjectBuilder / LuaInvocationHandler、EditorActivity、默认包 d、FusionActivity、d.b.n、DexMaker、AgentWeb、FusionUiCoreManger、about、SSL、core.h、EditorRestoreGuard、MainActivity 等全部还原为 Java 源码（**428 个 `.java`**；另 #264–#270 新增 IdePreviewGuard / ModuleImporter / ProjectSectionDecoration，现共 **440 个 `.java`**；#272 新增 SigningSecretCipher；#285–#290 新增 ui/e/l,m,o,r,s、AboutActions、AboutHtmlActivity、MaxHeightNestedScrollView）；`tools/compiled-classes.txt` **532 个类**从 jar 剥离，`tools/rebuild_jar.py` 的 `steps=[]`（**活动 ASM 补丁 0**，历史 `Patch*.java` 清理到只剩 AAR 复用的 `PatchSoraEdgeScroll.java`；tools 精简为 36 个文件，r44 新增 IdePreviewGuardTest 后为 37 个）；jar 10,164 条目 / 10,742,839 字节；Android 15 真机恢复崩溃修复：`j0.onCreate` 在 super 前预填页面 ViewConfig 模型（5 个属性页 Home→杀进程→恢复均正常）
- **图标 / 模板命名**：`material-icons.zip` 350,988 字节 / 972 个文件全部 `.svg`（矢量源）；选入项目并栅格化后 `images` 统一 `.png`（固定图标 canonical 后缀 `.png`，兼容旧 `.svg` / 无扩展名）；`templates.zip` 25,717 字节 / 43 条目 / 14 图片全 `.png`（模板库 v6），`fusionproject` 内置工程 v7（`list.png`）；`private_app` 只在真正选固定图标时创建；MCP `icon_import` 也写 `.png`
- **图片查看 / 文件树隐藏配置**：`ImageViewerActivity` 顶部灰栏显示文件名 / 修改时间 / 大小 / 像素尺寸；`centerInside` 小图原尺寸、大图等比适配；白 / 黑 / 灰背景循环切换（导航栏同步），无溢出菜单；文件树显示层隐藏项目根 `app.json` 与 `pages/<页面>/control.json`、`view.json`（只在显示层过滤，磁盘文件保留，同名文件在其它目录不误隐藏）
- **卡片左滑接缝圆角（#264）**：`ProjectSwipeLayout` 保存 `MaterialCardView` 原始 `ShapeAppearanceModel`，拖动 / 打开时把右侧两角改为 0dp（左侧保持 16dp），完全合上恢复；`bg_project_action_pin` 去掉蓝色“置顶 / 取消置顶”左侧 12dp 圆角（纯矩形），红色“删除”保留右侧 12dp 圆角。Android 15 真机验证接缝上下连续
- **左滑操作区高度与隐藏（#265–#266）**：`onMeasure` 不再重复扣除上下 margin（卡片 / 蓝色 / 红色可见高度均 242px、y=298..539 对齐）；新增 `syncActionsVisibility`，只在 `open` 或 `translationX < -0.5px` 时显示操作区，ACTION_DOWN / updateDrag / onLayout / finishMove 统一校正，合上后不再露出红色弧形
- **置顶 / 全部分组标题（#267）**：新增 `ProjectSectionDecoration`（RecyclerView.ItemDecoration）在装饰层绘制“置顶 N”（置顶数）与“全部 M”（未置顶数），13sp sans-serif-medium、日间 #7a7a7a / 夜间 #9e9e9e、高 34dp；不向 adapter 插入假项目，不影响点击 / 长按 / 左滑 / 置顶；分组为空不显示
- **清空回收站（#268）**：回收站溢出菜单改为“清空回收站”（位置设置仍在设置 → 回收站位置）；空回收站直接 Toast，1 项复用原单项目永久删除确认，多项用 ConfirmDialog 汇总确认后逐个永久删除并 Toast 成功 / 失败数
- **IDE 预览防清空数据（#269）**：新增 `core.IdePreviewGuard`，仅在包名 net.fusionapp 的 IDE 预览启用；启动前扫描项目 .lua / .aly 拦截 `pm clear`、`cmd package clear`、`clearApplicationUserData` / `deleteSharedPreferences` / `deleteDatabase` 及带应用数据标记的递归 rm / 删除 API；运行时包装 `os.execute` / `io.popen` / `os.remove` / `os.rename` 拦截拼接命令与受保护路径；命中弹“IDE 预览已阻止”并列出文件名 / 行号 / 规则 / 片段，未初始化 Lua 状态；打包应用不启用
- **导入模块（#270）**：主页溢出菜单新增“导入模块”，复用文件选择器支持目录及 .fam / .zip / .module；新增 `ModuleImporter`（inspect 支持目录 / 多层 zip，zip-slip 校验、UTF-8 BOM config.json、模块名仅字母数字下划线；install 复制到 IDE external files/modules，.import 临时目录 + .backup 旧模块、失败回滚，支持多模块与同名覆盖）；确认框列出显示名 / 作者 / 版本 / 说明
- **左滑圆角（#271）**：`ProjectSwipeLayout` 保留原版 `translationX` 左滑，`drawChild` 在 `translationX < -0.5px` 时用 `canvas.clipPath` + `Path.addRoundRect` 把卡片绘制限制在原始左右边界（左侧保持 16dp 圆角、右侧接缝直角）；`bg_project_action_delete` 右侧圆角 12dp → 16dp 与卡片一致
- **签名密码 Keystore 加密（#272）**：新增 `SigningSecretCipher`（Android Keystore AES-256-GCM，别名 `fusionapp_signing_secret_v1`、AAD `fusionapp-signing-secrets-v1`、128-bit tag）；`ProjectSigningConfig` version 1→2，`storePassword` / `keyPassword` 只写 `enc:v1:` 密文（`secretCipher: android-keystore-aes-gcm-v1`），旧明文读取时自动迁移；密钥绑定设备与安装，换设备或清除应用数据后需重新填写
- **签名配置页避让（#273）**：`SigningKeyActivity.installInsetHandling()` 给底部保存栏注册 insets 监听（API 30+ systemBars + ime），ScrollView 高度变化时 `scrollFocusedFieldIntoView()` 把聚焦输入框滚入可见区
- **源码备份 / 还原排除签名（#274）**：`SourceBackup.zipDirectory` 跳过项目根 `.signing`；`SourceRestore.extractFap` 解压时跳过 `.signing` 条目，覆盖还原时先复制旧工程 `.signing` 到还原后工程（copyTree，失败回滚）；`source_backup_hint` 增加提示
- **性能优化（#275–#276）**：`DeferredLoadViewPager` 首屏只填充当前页（`adapter.e` stagedCount / setStagedCount），首次交互 / 翻页 / 恢复时释放；`onRestoreInstanceState` skipStaging 避免恢复状态被钳回第 0 页；`loadlayout.lua` 模板与应用双份补齐 checkedValueCache / identifierCache / attributeCache / setterNameCache 并为 text / textColor / title / subtitle 加热路径；`EditorTabs` accessOrder LRU 上限 6 + `trimMemory`；`EditorTabIndicator` SESSIONS 清理（clear / forget）、`evictOverflow` 改走 `dropEntries` 先提交事务再删映射
- **编辑器交互（#277–#278）**：`LuaCodeEditor` 首次点击选区内部保留选区并弹输入法，第二次点击同一选区取消选区并定位光标（仅 LuaLanguage；XML 等编辑器保持每次保留）；`LuaEditor` 非工具编辑器 `setVerticalExtraSpaceFactor` 0f → 0.5f 恢复底部留白
- **模板资源裁剪 / native 压缩（#279）**：`template/build.gradle.kts` 新增 `localeFilters`（仅 en / zh / zh-rCN / zh-rHK / zh-rTW），`noCompress` 移除 `so`，28 个 `.so` 改为 DEFLATED；模板 4,993,273 → 3,809,529B，`resources.arsc` 469,736 → 330,812B（仍 STORED + 4 字节对齐），`.so` 1,422,980 → 587,014B
- **模板 Baseline Profile（#280）**：新增采集夹具 `template/src/templateProfile/assets`（仅 nonMinifiedRelease，不进正式模板）；`TemplateBaselineProfileGenerator` 增加 `pageInteractionProfile`（includeInStartupProfile=false）并把 startup 迭代 10 → 15；重新生成规则（baseline-prof.txt 975 条 / 78,197B → 1,843 条 / 134,187B），模板 `baseline.prof` 1,135 → 1,678B、`.profm` 279 → 427B
- **清单页返回指示器恢复（#281）**：`EditorActivity` 新增 `indicatorAnimator`，`d(boolean)` 先取消进行中的动画再从当前高度动画到目标（展开 `R.dimen.indicator_height` / 收起 0），`D(boolean)` 按目标高度与是否有动画在运行判断是否启动；`EditorTabIndicator.show()` 标题非空时先调用 `activity.j(true)` 展开指示器（放在 session 复用判断之前），`sync()` 对清单页 `d` 调用 `activity.j(false)`；修复缓存页签返回页面 / 代码页时指示器高度仍为 0 不显示，以及缓存后的清单页再次进入不收起的问题
- **单文件预览加载工程 libs（#282）**：`FusionActivity.getLuaIntent(Context, File, String projectDir, Object... args)` 写入 `project_dir_key`；`onCreate` 单文件预览分支在 `e.i()` 前调用 `e.v(projectDir)`，`h.i()` 初始化 `LuaDexLoader` 时可扫描 `<工程目录>/libs` 下的 dex / jar / so；`newActivity` 的 `.lua` 分支同样携带当前工程目录；`EditorActivity.i(String)` 两处单文件预览入口传入 `projectInfo.j().getAbsolutePath()`；真机 `ind2_tmp` 验证非 `main.lua` 预览可 `import` 工程 libs 类（`com.example.libs.Probe.text()` 返回 `PROBE_OK`）
- **IDE 预览防护减少误报 / 设置开关（#283）**：`IdePreviewGuard` 静态扫描先剥离 Lua 行注释与块注释；`packageName` 降为弱标记（仅删除同一行才生效），`getExternalFilesDir` 拼写补齐；删除动作按语句与简单变量追踪判定强标记及其赋值变量；`pm clear` / `cmd package clear` / `clearApplicationUserData` / `deleteSharedPreferences` / `deleteDatabase` 继续全文件硬拦截；修复 `CLEAR_API` 正则大小写导致小写 API 未命中的问题；设置 → 通用新增 `SwitchPreferenceCompat`（`ide_preview_guard`，“IDE 预览安全拦截”，默认 true），`IdePreviewGuard.isEnabled` 控制静态扫描与运行时包装，关闭时全部跳过；新增主机测试 `IdePreviewGuardTest`（15 项断言）并加入 `run-host-tests.ps1`
- **块注释任意等号（#284）**：`LuaAnalyzeManager.analyze` 不再只识别固定 `--[[`，按 Lua 长括号规则识别 `--[=*[...]=*]`（等号 0 个或多个，开闭数量必须一致）；块注释内容整体标 `STYLE_COMMENT`，结束后同一行恢复默认着色；长字符串 `[=*[...]=*]` 同样按等号匹配，避免 `--` 误判注释；新增 `longBracketLevel` / `matchesLongBracketClose`
- **预览退出崩溃修复（#285）**：`core.h.k()` 在 IDE 预览改为 `Handler.post` 延后清理，先 `Glide.get(appContext).clearMemory()` 再执行 `LuaGcable` 回收 / `System.gc()` / `LuaState.gc(2,1)`，`destroyCleanupScheduled/Done` 防重复调度；非预览仍同步清理，修复 `Cannot obtain size for recycled Bitmap`
- **浏览页底部弹窗（#286）**：新增 `dialog_project_browser_page.xml`，`h0.N(page)` 改用 `BottomSheetDialog`（拖动条 / 24sp 标题 + 副标题 / 44dp 圆形关闭 / NestedScrollView / 18dp 卡片 / 56dp 双按钮）；新增态取消、编辑态浅红删除图标；`z` / `B` 参数改 `BottomSheetDialog`；新增 `browser_page_*` 字符串
- **关于页迁移与本地文档（#287–#289）**：入口从设置“其它”迁至“我的”第 7 项（`mine_item_titles/icons` 追加“关于”，移除设置 about 及监听）；`AboutActions` 提供 `versionName()`（`about_version` 显示 `FusionApp %s`）、`shareCurrentApk()`（复制到 `cache/share/FusionApp-<version>.apk` + FileProvider 分享）、`joinQqGroup()`（检测 QQ，`mqqapi://card/show_pslcard?...`，未安装提示）与 `copyAuthorQq()`（联系作者：3052673198）；新增 `AboutHtmlActivity` + `assets/about/terms.html` / `privacy.html` / `open_source.html`（离线 WebView，禁网络加载 / 允许本地文件，外链交系统浏览器）；移除关于页与协议 / 隐私页底部版权文案（稳定 ID 保留空字符串）
- **全局旧底部弹窗统一（#290）**：源码接管并重建 jar：`ui/e/l` 共享 BottomSheetDialog 基类（窗口背景、拖动条、标题栏、圆角卡片、手势线 / 导航栏避让、默认展开）、`ui/e/m` 沿用原 BottomActionDialog API 重写、`r` 数字滑杆 / `s` 单选多选 / `o` 图标来源 / `p` 单行输入（新增 `dialog_sheet_input.xml`，显示后延迟 200ms 聚焦并弹输入法）重写；新增 `MaxHeightNestedScrollView`（最高约 68% 屏高，超出内部滚动）；重写 `dialog_base` / `new_page` / `new_project` / `replace_text` / `new_drawer_item` / `project_add_menu` / `image_pick` / `number_select` 等布局；删除 `dialog_project_add_page.xml` 与 `ic_bottom_sheet_dialog_bg.xml`；`j0` 删除按钮改 `setBackgroundTintList`

### 预览调试控制台（仅 IDE 预览出现）

- **悬浮药丸**：正常绿色“调试”，有错误时橙红“调试 N”
- **面板**：日志 / 系统 Tab、搜索、仅错误、滚动开关、复制全部、导出到 `getExternalFilesDir("debug-logs")`，支持拖拽改高度与全屏
- **钩子**：`print` 记录到调试控制台 / 运行日志，同时弹出与引擎一致的 Toast；`error` / `assert` 用 Lua 闭包包装后再调用原生函数，保留 `pcall` 语义与栈信息；`pcall` / `load*` 捕获运行时与语法错误
- **去重**：捕获到引擎错误后 1500 ms 内抑制引擎自己的 Toast，避免重复
- **隔离**：这些类只编进 IDE；正式打包的 App 使用模板引擎，不包含调试台

### MCP 服务（工具页 MCP 卡片 → MCP 服务）

- **入口 / 配置**：设置页可启停前台服务、配置端口（默认 8765）、局域网访问、访问令牌鉴权（默认关闭）；地址区分本机 / 局域网
- **协议**：MCP Streamable HTTP（`POST /mcp`：`initialize` / `ping` / `tools/list` / `tools/call`，`GET /health`），默认仅监听 `127.0.0.1`
- **工具（41 个）**：项目列表 / 读取 / 创建 / 克隆（创建 / 克隆成功后自动刷新主页工程列表）、文件读写 / 补丁 / 搜索 / 删除、页面创建删除、顶栏菜单与页面标签 / 图标、应用配置与权限、运行预览（可传参，默认 3 秒后自动关闭）、编辑器状态、运行日志 / logcat 等；`file_delete` 只删除项目内单个文件（canonical 路径沙箱；拒绝目录、越界与不存在）
  - **只读 API 浏览器**：`api_class` / `api_lua_source` / `api_theme_schema`
  - **图标**：`icon_search`（`source=local|network`，本地支持分类，网络支持分页）、`icon_import`（本地 / 网络图标渲染为项目 `images/` PNG）；`project_icon_set` / `topbar_menu_add` / `tab_update` 等也支持网络 icon ref
  - **独立代码编辑器**：`code_editor_state` / `code_editor_open` / `code_editor_set_text` / `code_editor_run`（草稿保存已内置于 `code_editor_set_text` / `code_editor_run`，不再有 `code_editor_save`）；`code_editor_run` 支持 `close_after_ms`（默认 3000，0–30000）自动关闭预览，编辑器保持打开，`runtime_log` 仍可按 runId 查看日志
  - **AI 写入 / 删除导航**：MCP `file_write` / `file_patch` 修改前、`file_delete` 删除前会先退出项目编辑页（`EditorActivity`）到可操作的 IDE 页面（MainActivity 或 McpSettingsActivity），待旧编辑缓存落盘后再操作，返回 `returnedToHome`；避免自动保存覆盖 AI 修改或把已删文件写回；删除成功后刷新工程列表
  - **Lua 教学手册**：`lua_manual_list` / `lua_manual_search` / `lua_manual_read` / `lua_manual_open_in_code_editor`
  - **已精简**：移除 `html_write`、`project_image_list`、`project_validate`、`runtime_log_clear`、`code_editor_save`、`api_framework`、`topbar_menu_list`、`tab_list` 8 个低价值工具（48 → 40）；写 HTML 用 `file_write`，看菜单 / 页面标签用 `file_read` 读取 `view.json`
- **自动启动**：设置页“打开软件时自动启动”开关（默认关闭，`mcp_settings` 的 `auto_start`）；开启后应用从全部停止进入前台时，若服务未运行则自动置 enabled 并启动（失败回滚 enabled）；手动停止后本次前台期间不会重复拉起，下次进入前台再自动启动
- **边界**：工具只接受项目内相对路径；不提供 shell、任意路径或任意网络请求；`screen_capture`、`project_build`、`lua_run` 未注册

### 打包模板（`template` 模块）

- 打包产物底座 `net.fusionapp.core`：资源 / 清单 / Lua / so 可修改，引擎类使用原始 dex（不重新编译）；**targetSdk 34**（compileSdk 35、minSdk 23）
- 构建时由 D8 合并过滤后的旧引擎 dex（2,426 类）、模块类（`CrashLogger`、`ErrorActivity`、`RuntimeCrashHandler`、`CrashReportFiles`、`PageEntryActivity`、`ConfigJsonBase64`、`LuaErrorRecovery`、`LuaCallbackFallback`、`HttpGuard`、`WebMediaPermission*`、`WebVideoFullscreenHelper`、`HiddenApiCompat`、`DexReadOnlyCompat`）、`hiddenapibypass-6.2.jar` 与新 Material 3 依赖闭包 → **`classes.dex`（8,799,324 字节）+ `classes2.dex`（3,751,188 字节）** 共 2 个 DEX；模板 APK 6,826,702 字节（`injectEngineDex` 保留原 STORED 条目与 CRC，`resources.arsc` / `.so` 等不被压缩，由 zipalign 对齐）；模板内置 arm64-v8a + armeabi-v7a 各 14 个 .so
- 模板内置 `net.fusionapp.core.ConfigJsonBase64`：`CrashLogger.init` 安装 Application 生命周期回调，在 FusionActivity 创建前把运行目录中 Base64 编码的 `control.json` / `view.json`（及新的 `app.json` / `theme/**/*.json`）解码回明文 JSON（普通 JSON 原样跳过、幂等）；API 29 以下仅在本次有解码时 recreate 一次；另提供 `readAssetText(Context,String)` 供引擎在 Application 绑定阶段直接从 APK assets 内存解码 app / theme JSON
- 模板引擎 `template/engine/classes.dex` 用 `tools/patch_template_project_json.py` 改 `a.a.a.b.a.H(Context,String)` 调用 `ConfigJsonBase64.readAssetText`（可复跑，已打补丁则 no-op）；修改后 engine dex 5,712,588 字节；模板新增 `lua/modules/class.lua`（2,613 字节）
- **Baseline Profile**：`build.gradle.kts` / `settings.gradle.kts` 接入 `androidx.baselineprofile` 1.4.1，新增 `:baselineprofile` 与 `:templatebaselineprofile`（androidTest，使用已连接设备生成）；`app/build.gradle.kts` 注册 `src/main/generated/baselineProfiles` 并加 `profileinstaller:1.4.1`，`template/build.gradle.kts` 把 `filteredEngineDex` 加入 ART profile 规则解析、在 `nonMinifiedRelease` 注入合并后的引擎 dex 并把 profileinstaller 运行时（profileinstaller / startup-runtime / concurrent-futures / listenablefuture / tracing）合并进模板 DEX；提交的 app profile 1,147,484 字节（14,663 行）与 template page profile 205,496 字节（2,681 行）+ startup profile 212,351 字节（2,745 行）
- 成品 APK 内 `assets/dexopt/baseline.prof`（5,005B）+ `baseline.profm`（313B）及 `META-INF/androidx.profileinstaller_profileinstaller.version`；模板内同样嵌入；debug 另附 `src/debug/assets/dexopt/baseline.prof`（9,711B）/ `.profm`（1,844B）用于调试验证
- `lua/loadlayout.lua` 属性解析加单 Lua state 有界缓存：仅缓存成功解析成数字 / 枚举 / 布尔 / 颜色 / dp / sp 的字面量（`checkedValueCache`），另缓存资源 ID、属性 ID、setter 名（`identifierCache` / `attributeCache` / `setterNameCache`）；16 View 树 × 40 次 `loadlayout` 微基准 183.0 → 154.5ms（预热后，约 +15.6%），仅代表此微基准
- 模板内置透明 `net.fusionapp.core.PageEntryActivity`：按 alias 的 `net.fusionapp.page_name` metadata 映射页面并填 `project_key` / `page_name_key`，无动画转发 FusionActivity；首次桌面直启自动解包模板资源；无映射入口直接结束
- 引擎补丁：`LuaApplication` 目录私有化、崩溃日志、SSL 弹窗错误码转字符串、`BasePagerAdapter` 返回键保护、WindowInsets 回调兜底；targetSdk 34 适配：`FusionApplication.onCreate` 调用 `HiddenApiCompat.install()`（LSPosed HiddenApiBypass 6.2，恢复 `luajava.bindClass` / `new` / `override` 对隐藏 API 的反射）、`DexMaker.generateClassLoader` 与 `LuaDexLoader.loadDex` 在加载前把生成 jar / 项目 libs DEX 置为只读副本（`DexReadOnlyCompat.prepare`）；移除 `WelcomeActivity` 的 `isTaskRoot()` 提前结束分支
- WebView 图片上传 / 相机麦克风权限、视频全屏沉浸式（与 IDE 侧一致）
- 模板内置 `HttpGuard` 防抓包：检测到抓包 / TLS MITM 后进入进程内全局阻断（sticky，不自动恢复）；Lua `Http` 请求直接失败、回调 `content=nil`，模板 WebView / AgentWeb 请求返回本地 503，已注册 WebView 停止加载并禁止联网；不再把业务请求改写为百度，也不再发送原请求的 Cookie / Header / Body（仅模板启用）
- 打包时用项目 `AndroidManifest.xml`（完整预设）经 ARSCLib 编译为最终二进制根清单，替换模板根清单；生成的 App assets 不包含 `AndroidManifest.xml` / 旧 `permission.xml`
- 模板 Splash 跟随系统深浅色；运行期错误写入外部私有目录 `files/crash/`
- 遇到 `Invalid base64 text` 时自动 `recreate()` 自愈（每进程最多一次）
- 模板资源 ID 与原模板完全一致（`template/stable-ids.txt`，3063 项）

---

## 📥 下载与安装

> 需要 **Android 6.0（API 23）及以上**，支持 **arm64-v8a / armeabi-v7a**（真机为 arm64-v8a；armeabi-v7a 已通过 `adb install --abi armeabi-v7a` 强制 32 位进程实际运行验证，并非纯 32 位设备）。

从 [Releases](https://github.com/BBQshine/FusionApp/releases/latest) 下载：

| 版本 | 文件 | 大小 | SHA-256 |
| --- | --- | --- | --- |
| `v2.1.15-r45`（最新） | `FusionApp-2.1.15-r45-arm64.apk` | 24,779,871 字节 | `6277917bfd07c37dbe725273a0908f4eb8c18ad7d24ec6ba6cecd8ddb2181ba4` |
| `v2.1.14-r44` | `FusionApp-2.1.14-r44-arm64.apk` | 24,755,429 字节 | `81587d50b36befbce25d3a267f7aa2672ed46d9437517f5e85ed8801ef4351b5` |
| `v2.1.13.fix-r43` | `FusionApp-2.1.13.fix-r43-arm64.apk` | 24,753,751 字节 | `ecaafc0bdb285f71f5a18ac38aece1656fbc97182fcc9d2c68b2fecec13a4494` |
| `v2.1.13-r42` | `FusionApp-2.1.13-r42-arm64.apk` | 24,753,329 字节 | `b9007e345fe984fdbe2d954423d5eaaa41c0a140ad4713dab436434b4ed00c18` |
| `v2.1.12-r41` | `FusionApp-2.1.12-r41-arm64.apk` | 25,931,104 字节 | `6a18863fa375cd81556d573be389558f30ca2abd0a3dcecbc6d655e245b1b3e3` |
| `v2.1.11-r40` | `FusionApp-2.1.11-r40-arm64.apk` | 25,915,052 字节 | `0b9b57aaf755da89ccc3c4f934850d131abc3da8305a9298a68fed160bee7bb5` |
| `v2.1.10-r39` | `FusionApp-2.1.10-r39-arm64.apk` | 25,859,137 字节 | `4d9881cb113a61ed50916d0fc4ea36b53afff7f79d242c07d1ebd6c75f756b94` |
| `v2.1.9-r38` | `FusionApp-2.1.9-r38-arm64.apk` | 25,851,799 字节 | `8267a246414eb1c38f280d877bae863a1d9709acc5c042eef44723fcdf23e5e0` |
| `v2.1.8-r37` | `FusionApp-2.1.8-r37-arm64.apk` | 24,795,124 字节 | `6c2f7ba5264f07828cec3faf7d175bd0bd3382933d225b2965864a06ea7d6e3c` |
| `v2.1.7-r36` | `FusionApp-2.1.7-r36-arm64.apk` | 24,770,645 字节 | `5e4e49d0f47e950b677cfc2d045c7298f7d4d5ac19f9835791bbcee61ea0fcc9` |
| `v2.1.6-r35` | `FusionApp-2.1.6-r35-arm64.apk` | 24,403,995 字节 | `47f748728c0f05498fec15ee30598bfd848c087cadcdb7fb792f13f37e79734c` |
| `v2.1.5-r34` | `FusionApp-2.1.5-r34-arm64.apk` | 24,367,259 字节 | `3fc7e3d855b34b829ba3ff670cf40de1d46826da1f42ce9514b3f4b2fd3edcc8` |
| `v2.1.4-r33` | `FusionApp-2.1.4-r33-arm64.apk` | 24,322,648 字节 | `27b752bb7b96aad0016060eda5d5e37756392f94aa0d7f82ca6334edad30c37e` |
| `v2.1.3-r32` | `FusionApp-2.1.3-r32-arm64.apk` | 24,305,043 字节 | `bb9a080bfed45686e8274bffd123fa9ad494b99c2ac2fd9ba053cb3f616c90e7` |
| `v2.1.2-r31` | `FusionApp-2.1.2-r31-arm64.apk` | 24,296,049 字节 | `2d756b2f6ce2127690e8b9c6e19d97ffe8cf036db48f104ed5a4b71bc7382b2c` |
| `v2.1.1-r30` | `FusionApp-2.1.1-r30-arm64.apk` | 24,296,474 字节 | `51d4caa1ed1979a646bb556ff8943b09b53a7fc043c7771109333bc514c7f8f8` |
| `v2.1.0-r29` | `FusionApp-2.1.0-r29-arm64.apk` | 24,287,469 字节 | `9ee61ae4d0d03279021f7eb3e6e0ddda8b772f8fd9422d4354c96fd2595216b4` |
| `v2.0.9-r28` | `FusionApp-2.0.9-r28-arm64.apk` | 24,282,851 字节 | `16ba9fb641bc17d4d1613a14ef3338a92b02452b4434db7ba30bb88428cd938c` |
| `v2.0.8-r27` | `FusionApp-2.0.8-r27-arm64.apk` | 24,280,615 字节 | `6bcf0fe63760a270a9605d45623b5a5ff8c9a13857d81b5ff95e7c9cd46b87e1` |
| `v2.0.7-r26` | `FusionApp-2.0.7-r26-arm64.apk` | 24,279,202 字节 | `01778655311d2492896bca3e4981b3cb723a26ca4748fef1edc76d0c9b1c7bd7` |
| `v2.0.6-r25` | `FusionApp-2.0.6-r25-arm64.apk` | 24,277,307 字节 | `55c6f66691a461b40f5ecc83a2a022867b73e53974a27dc27fd74bceebd703e1` |
| `v2.0.5.fix-r24` | `FusionApp-2.0.5.fix-r24-arm64.apk` | 24,274,842 字节 | `211c78bd971a26854ea4cb64915c99f87467cfd0370e5041b95317f06107f13d` |
| `v2.0.5-r23` | `FusionApp-2.0.5-r23-arm64.apk` | 24,268,808 字节 | `db3e353585096576370e4eaeb5436270fa3e42cce85a5c8aa3e4e1060d4296a9` |
| `v2.0.4-r22` | `FusionApp-2.0.4-r22-arm64.apk` | 24,373,669 字节 | `a2d4298cce5e77f7f50086221b78905cfc65c22c5d649cb4bc92a94c43de4341` |
| `v2.0.3-r21` | `FusionApp-2.0.3-r21-arm64.apk` | 24,359,219 字节 | `4828166e8b7825bcbe5359a008d24e326f85b0fd0b5cc82ed72ef7d8fb6edb9a` |
| `v2.0.2.fix-r20` | `FusionApp-2.0.2.fix-r20-arm64.apk` | 20,922,977 字节 | `51e72d4dd92095b538fb6d38641c40103c2fbf0d318decb83362381148f87bc1` |
| `v2.0.2-r19` | `FusionApp-2.0.2-r19-arm64.apk` | 19,389,938 字节 | `92a4c9c6aab7a3f756f07debeb1c425f87f4d6037f5c6511a1b8fb3e9a2cace9` |
| `v2.0.1-r18` | `FusionApp-2.0.1-r18-arm64.apk` | 19,065,770 字节 | `657981dc6791713bdd9a41ec34d2c56316d55b2ebbb825494f7c41a776a34f16` |
| `v2.0.0-beta8.7.2-r17` | `FusionApp-2.0.0-beta8.7.2-r17-arm64.apk` | 19,024,789 字节 | `9d385d0e12c41aabb4f90549fdf4d3457ce18497ca9ae722dbd7e05c844368bb` |
| `v2.0.0-beta8.7.2-r16` | `FusionApp-2.0.0-beta8.7.2-r16-arm64.apk` | 19,017,711 字节 | `56d8f1069b5c8ffec4cc4fce5de7bfd25a5ba58c3bb7979602c2091ba371bbf0` |
| `v2.0.0-beta8.7.2-r15` | `FusionApp-2.0.0-beta8.7.2-r15-arm64.apk` | 18,962,445 字节 | `128c629b5afdebafdb3c6a8c57b76acc926c0518ecdeafdb310498c9eef609ab` |
| `v2.0.0-beta8.7.2-r14` | `FusionApp-2.0.0-beta8.7.2-r14-arm64.apk` | 18,961,446 字节 | `795b4020bcbaeab604ca557e3d531a5e169d75e47265613283c20eee8b911fa2` |
| `v2.0.0-beta8.7.2-r13` | `FusionApp-2.0.0-beta8.7.2-r13-arm64.apk` | 12,946,215 字节 | `350c494929c0ba2785fcd45027f589ca3612220d41d93e177cd4fbd83fb0c061` |
| `v2.0.0-beta8.7.2-r12` | `FusionApp-2.0.0-beta8.7.2-r12-arm64.apk` | 12,946,149 字节 | `7a48260c53bacc3bd64d6b52271e5cb9f7285f38131e169f758f996080d9c4eb` |
| `v2.0.0-beta8.7.2-r11` | `FusionApp-2.0.0-beta8.7.2-r11-arm64.apk` | 12,931,199 字节 | `1f7e4a901a8a507f7b00985ae4ef22242aeb4e57676b8dff5a87263161abb0e1` |
| `v2.0.0-beta8.7.2-r10` | `FusionApp-2.0.0-beta8.7.2-r10-arm64.apk` | 12,802,801 字节 | `161b8da123c4a2ff930b2fd51973875ef2b5526b9d637f3ec93eafe68fa97eb1` |
| `v2.0.0-beta8.7.2-r9` | `FusionApp-2.0.0-beta8.7.2-r9-arm64.apk` | 12,731,446 字节 | `5eaea4dab060fdfa9f606a0466b710d91a4f038677ee376399a8715d5f9f7592` |
| `v2.0.0-beta8.7.2-r8` | `FusionApp-2.0.0-beta8.7.2-r8-arm64.apk` | 12,730,501 字节 | `395c1e543561efc7470aa8c3a842e20d0802096cf44cadaab3a35b974889e744` |
| `v2.0.0-beta8.7.2-r7` | `FusionApp-2.0.0-beta8.7.2-r7-arm64.apk` | 12,728,081 字节 | `7c65fd781b79d3c63e775a7d43069cb35128b33d2b0b06513ee7a619681c991f` |
| `v2.0.0-beta8.7.2-r6` | `FusionApp-2.0.0-beta8.7.2-r6-arm64.apk` | 12,689,474 字节 | `1c81f7561dc0998a8cd8914ef826d3d01db51b900291f9e84f436a29d97defae` |
| `v2.0.0-beta8.7.2-r5` | `FusionApp-2.0.0-beta8.7.2-r5-arm64.apk` | 12,650,036 字节 | `6008ee6ff9535366cee67ed3ec83d3605a094ac9c28f8c197a35f0a5f161aa00` |
| `v2.0.0-beta8.7.2-r4` | `FusionApp-2.0.0-beta8.7.2-r4-arm64.apk` | 12,358,661 字节 | `0601cbd16250753c1424f9964aa8ba77f2b193800686c19af7534df721dd7668` |
| `v2.0.0-beta8.7.2-r3` | `FusionApp-2.0.0-beta8.7.2-r3-arm64.apk` | 12,357,816 字节 | `8c819eb0b73f26da2794fefdb97d5be3a092f549e68fd9834bc4886ee310629d` |
| `v2.0.0-beta8.7.2-r2` | `FusionApp-2.0.0-beta8.7.2-r2-arm64.apk` | 12,357,815 字节 | `8b32b0dba939184c4f691b9ded6979116f2c375151d7c004d37741a408fb02f8` |
| `v2.0.0-beta8.7.2`（旧） | `FusionApp-2.0.0-beta8.7.2-arm64.apk` | 12,354,270 字节 | `45696f9db0ccb3d212010282cb3604f5c2b89fac5036aa4485f8db9ae9e3ea7d` |

**安装注意**

- r45 为 **2.1.15 / versionCode 55 / targetSdk 34**；r44 为 2.1.14 / versionCode 54，r43 为 2.1.13.fix / versionCode 53，r42 为 2.1.13 / versionCode 52，r41 为 2.1.12 / versionCode 51，r40 为 2.1.11 / versionCode 50，r39 为 2.1.10 / versionCode 49，r38 为 2.1.9 / versionCode 48，r37 为 2.1.8 / versionCode 47，r36 为 2.1.7 / versionCode 46，r35 为 2.1.6 / versionCode 45，r34 为 2.1.5 / versionCode 44，r33 为 2.1.4 / versionCode 43，r32 为 2.1.3 / versionCode 42，r31 为 2.1.2 / versionCode 41，r30 为 2.1.1 / versionCode 40，r29 为 2.1.0 / versionCode 39，r28 为 2.0.9 / versionCode 38，r27 为 2.0.8 / versionCode 37，r26 为 2.0.7 / versionCode 36，r25 为 2.0.6 / versionCode 35，r24 为 2.0.5.fix / versionCode 34，r23 为 2.0.5 / versionCode 33，r22 为 2.0.4 / versionCode 32，r21 为 2.0.3 / versionCode 31，r20 为 2.0.2.fix / versionCode 30，r19 为 2.0.2 / versionCode 29，r18 为 2.0.1 / versionCode 28，r2–r17 为 2.0.0-beta8.7.2 / versionCode 27。本仓库签名与官方不同 → **无法覆盖安装官方 FusionApp**（如已装官方版请先卸载）；r45 可覆盖安装本仓库此前所有同签名版本（versionCode 更高，保留用户数据）。
- `r45` 为最新构建（升级 2.1.15：**修复预览退出时已回收 Bitmap 导致 onDestroy 崩溃**；浏览页弹窗与全局旧底部弹窗统一为“打包配置”样式；关于入口迁至我的页并重构关于页 / 本地文档；jar 源码化（ui/e/l,m,o,r,s 等 20 个弹窗类，jar 10,164 条目 / 10,742,839B）），可覆盖安装本仓库此前版本（同签名）；`r44`、`r43`、`r42`、`r41`、`r40`、`r39`、`r38`、`r37`、`r36`、`r35`、`r34`、`r33`、`r32`、`r31`、`r30`、`r29`、`r28`、`r27`、`r26`、`r25`、`r24`、`r23`、`r22`、`r21`、`r20`、`r19`、`r18`、`r17`、`r16`、`r15`、`r14`、`r13`、`r12`、`r11`、`r10`、`r9`、`r8`、`r7`、`r6`、`r5`、`r4`、`r3`、`r2` 与最初的 `v2.0.0-beta8.7.2` 保留作历史版本。
- tag 对应：`v2.1.15-r45` → `5b3b0c1`，`v2.1.14-r44` → `c5570c0`，`v2.1.13.fix-r43` → `1ef6db1`，`v2.1.13-r42` → `6a6fc47`，`v2.1.12-r41` → `1b74624`，`v2.1.11-r40` → `10bc2d1`，`v2.1.10-r39` → `4ab7b2e`，`v2.1.9-r38` → `5104713`，`v2.1.8-r37` → `531774e`，`v2.1.7-r36` → `3ab364d`，`v2.1.6-r35` → `62c29d4`，`v2.1.5-r34` → `7116b36`，`v2.1.4-r33` → `1a65176`，`v2.1.3-r32` → `a1cbaf6`，`v2.1.2-r31` → `64aaa74`，`v2.1.1-r30` → `1b1863b`，`v2.1.0-r29` → `dff50f6`，`v2.0.9-r28` → `7617f17`，`v2.0.8-r27` → `3ad9362`，`v2.0.7-r26` → `5bf3dca`，`v2.0.6-r25` → `b3a97b3`，`v2.0.5.fix-r24` → `bf5d6c2`，`v2.0.5-r23` → `0f64ff7`，`v2.0.4-r22` → `d787bdd`，`v2.0.3-r21` → `222f27e`，`v2.0.2.fix-r20` → `85aff9c`，`v2.0.2-r19` → `c4126b9`，`v2.0.1-r18` → `9aafa79`，`v2.0.0-beta8.7.2-r17` → `76dbde3`，`v2.0.0-beta8.7.2-r16` → `5a8843d`，`v2.0.0-beta8.7.2-r15` → `edfc7b6`，`v2.0.0-beta8.7.2-r14` → `274c678`，`v2.0.0-beta8.7.2-r13` → `41d683d`，`v2.0.0-beta8.7.2-r12` → `62f0a18`，`v2.0.0-beta8.7.2-r11` → `f25ed1e`，`v2.0.0-beta8.7.2-r10` → `53c7e81`，`v2.0.0-beta8.7.2-r9` → `b683a1a`，`v2.0.0-beta8.7.2-r8` → `cd4934c`，`v2.0.0-beta8.7.2-r7` → `7c32d1a`，`v2.0.0-beta8.7.2-r6` → `92615de`，`v2.0.0-beta8.7.2-r5` → `7ffa080`，`v2.0.0-beta8.7.2-r4` → `9fb1c93`，`v2.0.0-beta8.7.2-r3` → `e2eba9e`，`v2.0.0-beta8.7.2-r2` → `396f9bf`，`v2.0.0-beta8.7.2` → `79155df`。

---

## 🧱 工程结构

```text
FA2/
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
├── FusionApp_2.0.0-beta8.7.2.apk # 反编译基准原包
└── README.md
```

> `app/src/main/assets/app.apk` **不再入库**：每次构建都由 `:template` 重新生成到
> `build/generated/templateAssets/` 后合并进 IDE。`app/src/main/resources/lua/` 必须保留在
> `resources`（复数）目录下，AGP 才会把内容打进 APK 根目录 `lua/`；`LuaActivity` 通过
> `getPackageCodePath()` 读取 zip 中的 `lua/...` 条目，位置不能改。

---

## 🔧 构建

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

产物：`app/build/outputs/apk/debug/app-debug.apk`（约 12 MB，多 dex，未做 R8 裁剪）。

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

---

## 🏗 逆向还原方案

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

---

## ✅ 验证结果

| 项目 | 结果 |
| --- | --- |
| `:app:assembleDebug` | BUILD SUCCESSFUL |
| 应用资源 ID | 4510 / 4510 与原包完全一致 |
| 模板资源 ID | 3063 项与原模板一致 |
| 根目录 `lua/` | 22 个文件，SHA-256 与原包一致 |
| 清单组件 | 37 个 application / activity / service / provider / receiver 均能在 dex 中找到 |
| dex 内部引用（`tools/VerifyLinks.java`） | 10014 个类，仅 4 处指向 API 33+ 已移除的框架方法（原包同样如此） |
| 模板 DEX（T2） | `classes.dex` 8,799,324B + `classes2.dex` 3,751,188B；过滤后旧引擎 2,426 类；新模板缺失类型扫描仅 `UTDevice`（旧模板同样缺失，不在启动路径） |
| Release 构建 | `:app:assembleRelease` BUILD SUCCESSFUL；jar 只保留 `RStyleable`，无 `R$styleable` 重复定义 |
| 模板主题（T2） | `AppTheme` = `Theme.Material3.Light.NoActionBar`；`NightAppTheme` = `Theme.Material3.Dark.NoActionBar`；`ApplicationTheme` = `Theme.Material3.DayNight.NoActionBar`；对话框 / BottomSheet / 按钮为 Material3 parent |
| 发布包 `v2.1.15-r45` | 24,779,871 字节（versionCode 55 / versionName 2.1.15 / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（3,809,529 字节，单 `classes.dex` 5,713,568 字节）；含预览退出 Bitmap 崩溃修复、浏览页与全局旧底部弹窗统一为打包配置样式、关于页迁至我的页并接入本地 HTML 文档、jar 源码化（ui/e/l,m,o,r,s 等 20 类，jar 10,164 条目 / 10,742,839B）；APK baseline.prof 9,104B / .profm 199B，模板 baseline.prof 1,678B / .profm 427B |
| 发布包 `v2.1.14-r44` | 24,755,429 字节（versionCode 54 / versionName 2.1.14 / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（3,809,529 字节，单 `classes.dex` 5,713,568 字节）；含单文件预览携带工程目录并加载工程 libs、IDE 预览防护减少误报并新增“IDE 预览安全拦截”设置开关（ide_preview_guard，默认开）、块注释支持任意数量等号；APK baseline.prof 9,113B / .profm 199B，模板 baseline.prof 1,678B / .profm 427B |
| 发布包 `v2.1.13.fix-r43` | 24,753,751 字节（versionCode 53 / versionName 2.1.13.fix / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（3,809,529 字节，单 `classes.dex` 5,713,568 字节）；修复进入清单页后返回页面 / 代码页时顶部页签指示器不显示（EditorActivity 指示器动画 + EditorTabIndicator 展开 / 收起同步）；APK baseline.prof 9,093B / .profm 199B，模板 baseline.prof 1,678B / .profm 427B |
| 发布包 `v2.1.13-r42` | 24,753,329 字节（versionCode 52 / versionName 2.1.13 / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（3,809,529 字节，单 `classes.dex` 5,713,568 字节）；含签名密码 Keystore 加密 / 签名页手势线与输入法避让、源码备份与还原排除 .signing、首屏按需装载 / loadlayout 热路径 / 页签缓存上限、编辑器选中区二次点击 / 底部留白、模板资源裁剪与 native 压缩（仅 en / zh 资源、28 个 .so DEFLATED）、模板 Baseline Profile 重采集；APK baseline.prof 8,952B / .profm 199B，模板 baseline.prof 1,678B / .profm 427B |
| 发布包 `v2.1.12-r41` | 25,931,104 字节（versionCode 51 / versionName 2.1.12 / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（4,993,273 字节，单 `classes.dex` 5,713,568 字节）；含左滑接缝圆角 / 操作区同高与隐藏、置顶 / 全部分组标题、回收站清空、IDE 预览防清空数据（IdePreviewGuard）、导入模块（ModuleImporter）；APK baseline.prof 9,097B / .profm 199B |
| 发布包 `v2.1.11-r40` | 25,915,052 字节（versionCode 50 / versionName 2.1.11 / targetSdk 34）；内嵌模板与 `template-release-injected.apk` 内容一致（4,993,273 字节，单 `classes.dex` 5,713,568 字节）；全部 ASM 补丁退役、jar 源码化（Java 源码 428 / 剥离 512 类 / 0 补丁）；含回收站 / 左滑 / 取消置顶确认、设置搜索 / 主题模式 / 恢复默认、PageGuard fail-closed、打包进度 / 分享 / 自动滚动、图标 .svg→项目 .png、图片查看器等；APK baseline.prof 6,316B |
| 模板注入 | `template-release-injected.apk` 仅含一个 `classes.dex`；`assets/app.apk` 与之内容一致（除 `META-INF` 签名时间戳）；`injectEngineDex` 保留 STORED 条目，`resources.arsc` method=0、data offset 1985156（%4=0），`zipalign -c -P 16 4` 通过；模板含 arm64-v8a + armeabi-v7a 各 14 个 .so、`assets/dexopt/baseline.prof`（1,135B）/ `baseline.profm`（279B）、profileinstaller 运行时，manifest 含 `net.fusionapp.core.PageEntryActivity`（exported=false / noHistory / excludeFromRecents）与 `net.fusionapp.crash.ErrorActivity`（`process=":crash"`） |
| 真机（Redmi K60 Pro / Android 15） | 预览、调试台、打包、崩溃日志、模板同步、工具页、代码补全 / 参考线、权限编辑器、WebView 权限、新图标设计器、防抓包全局断网（Http + WebView）、超长选区拖拽、缩进参考线按代码块绘制、退出编辑页恢复光标位置、MCP 服务（41 工具 / 鉴权 / 局域网 / 图标 / 代码编辑器 / 教学手册 / API 浏览器 / 工程列表刷新）、页面安全校验、Lua转SO、关于页项目地址、IDE 预览重载修复、编辑页深浅色切换不卡死、编辑器配色、DEX仓库、中文文件名打包与 APK V2 签名、调试器 print Toast、中文页面名、独立代码编辑器、LuaToSo 二进制字节码、教学手册重定向与中文函数名、代码编辑器基础库自动加载与导入分析、targetSdk 34（只读 DEX / 隐藏 API）、本地 / 网络图标仓库、Splash 与手势提示线深浅色适配、MCP 新工具与精简均验证通过；另在 Android 17（Xiaomi 2410DPN6CC / SDK 37）验证权限桥接与“所有文件访问权限”修复；Android 15 另验证 Mainfest预设（完整清单 / 格式化 / 符号栏 / 编译打包）、APK优化（媒体 STORED + 4K 对齐）与签名密钥（默认签名 / JKS / 多方案）、源码备份 / 还原、模块 LuaToSO、双 ABI 原生库、LuaToSo 双 ABI loader（含强制 32 位进程运行）、app 配置 ↔ 清单同步、主题切换 FAB、主页列表刷新、代码编辑器自动换行 / Search 主题适配、编辑器恢复（多 tab / 进程重建）、IDE 删除确认、MCP file_delete（41 工具）、FusionActivity 销毁 LuaState 保护、编辑器配色彩色缩进线（opt-in）、模板 ErrorActivity 崩溃报告页（独立 :crash 进程）、项目编辑器白色 2dp 闪烁光标与自动聚焦、编辑器延后聚焦 / Android 17 标题栏常显 / 底部空白修复、loadlayout 有界缓存微基准、模板 PageEntryActivity 桌面入口、清单一键加 Activity 弹窗、IDE 教学手册 HTML、loadlayout 属性补全、项目独立打包配置 / 实时日志、配置Base64加密、文件树（底部 / 左 / 右）、Material3 胶囊开关、签名配置页重做 / 默认签名 V3、EditorTabs 页签缓存、应用与主题 Base64 加密、文件树导入 / app.json 只读、HTML/JSON 格式化 / JSON 树、内置函数补全 / 快捷功能栏、Baseline Profile（app / 模板）、print 控制台 / print Toast 开关 / 代码手册、编辑器排版、GitHub 更新 / 断点续传、快捷栏分组 / JSON 导入导出 / 短长按动作、打包日志分享 / 滚动、手势区透明 / 底部避让、Manifest 权限编辑器升级、DEX 部分合并、设置图标 / 缓存时效、主页卡片光晕 / 快长按、首屏延迟加载、DEX 重新划分（65536）、EditorTabIndicator 指示器修复、更新弹窗滑动修复、取消按钮中文、APK 输出文件夹（SAF）、项目置顶、全量 jar 源码化 / ASM 补丁 0、回收站 / 左滑 / 确认弹窗、设置搜索 / 主题模式 / 恢复默认、PageGuard fail-closed、打包进度 / 日志自动滚动 / 分享、图标 .svg → 项目 .png、图片查看器、模板 v6 / fusionproject v7、左滑接缝圆角 / 操作区高度与隐藏、置顶 / 全部分组标题、回收站清空、IDE 预览防清空数据、导入模块、左滑圆角保持（左侧 16dp / 右侧直角）、签名密码 Keystore 加密 / 签名页避让、备份排除签名、首屏按需装载 / 页签缓存上限、编辑器二次点击取消选区 / 底部留白、模板资源裁剪 / native 压缩、模板 Baseline Profile 重采集、清单页返回页面 / 代码页指示器恢复、单文件预览加载工程 libs、IDE 预览防护误报修复 / 设置开关、块注释任意等号、预览退出 Bitmap 崩溃修复、浏览页 / 全局底部弹窗统一、关于页迁移 / 本地文档、jar 源码化（弹窗类） |
| 编辑器位置记忆 | 真机验证：退出后重新进入恢复到上次光标与滚动位置（约 173 行）；切换页面 / 文件各自独立记忆 |
| MCP 服务 | 真机验证：启停 / 前台通知（specialUse）/ 局域网 / 令牌鉴权；41 个工具（项目 / 文件 / 页面 / 菜单 / 标签 / 配置 / 权限 / 编辑器状态 / 运行预览 / 日志 / 图标 / 独立代码编辑器 / Lua 教学手册 / API 浏览器）；`project_run` 默认 3 秒后自动关闭；移除 8 个低价值工具后曾为 40，新增 `file_delete` 后 tools/list 为 41；`code_editor_run` 默认 3 秒后自动关闭预览；`file_write` / `file_patch` / `file_delete` 修改前退出项目编辑页到可操作 IDE 页面并返回 `returnedToHome` |
| MCP API 浏览器 / 工程列表刷新 | tools/list 为 41 个；`api_class` / `api_lua_source` / `api_theme_schema` 真机验证（框架 / AndroidX / SDK / 项目 libs 来源、R.id、Lua 源码检索、30 个主题字段）；`project_create` / `project_clone` 后主页工程列表立即刷新；`api_framework` 已在 #130 移除 |
| SoraEditor ANTLR | IDE 内置 `antlr4-runtime-4.9.1`；`api_class` 可查 `org.antlr.v4.runtime.CharStreams`；预览项目 libs 引用 ANTLR 不再缺类崩溃（Android 15 验证；原 Android 17 崩溃设备未连接，未直接复测） |
| DEX迁移（设置项） | 真机验证：开启后把 `libs` 的 3 个 dex 合并为 1 个 `classes2.dex`（2,481,976 字节），模板 `classes.dex` 逐字节不变，安装运行正常；重复类导致合并失败时回退为 `classes2/3/4/5.dex`，打包不中断；`libs` 非 dex 文件保留；关闭后 `assets/libs` 原样打包 |
| 页面安全校验（设置项） | 真机验证：关闭“加密Lua”时开关禁用；加密 + 校验均开启时仅页面 `main.lua` 注入 guard，关闭任一开关则不注入；包名不匹配时 `finish` / `os.exit` |
| Lua转SO（设置项） | 真机验证：`assets` 下所有 `.lua` 与已添加模块的 `lua/<module>/` Lua 均转为各自 `libLuaPackElf*.so` + 66 字节 `require` stub，源工程不变；main / helper 缓存、多返回值、参数透传正常；两模块 `_autoload` / 调用运行正常；引擎根 `lua/` 22 个文件保持原样；payload 为 0x1a 二进制 Lua 字节码（加密开 / 关均验证）；双 ABI（arm64-v8a / armeabi-v7a）各生成同名 `libLuaPackElf*.so` |
| IDE 预览重载 / 关于页 | 真机验证：切深浅色不重建，字体缩放触发重启后不再出现 `No instantiated fragment`；关于页项目地址打开系统浏览器并显示地球图标 |
| 编辑页深浅色 / manifest lint | 真机验证：`EditorActivity` 切换 `uiMode` 不重建，页面配置列表 / 标签保留且可继续交互；相机声明为可选（`required=false`），`appComponentFactory` 标注 `targetApi p`；manifest lint Error 0 条 |
| 编辑器配色 | 真机验证：浅色 / 深色两套方案独立保存（24 个基础色槽 + 8 个缩进线色槽 110–117）；色槽使用 IDE 自带颜色选择器；修改后返回编辑器立即生效；重置与 JSON 导入 / 导出正常 |
| 编辑器配色 / 彩色缩进线 | 真机验证：默认各缩进线为原版灰色（浅 0x33000000 / 深 0x55FFFFFF），配色页默认开关关闭且只显示开关；开启后深色出现第1..8条色槽（槽 110–117）、7 层嵌套样例缩进线按层着色，修改第1条为 #CC1BEFCF 立即生效；关闭后恢复灰色且 8 行隐藏；浅 / 深两套独立，prefs 写入 dark_indent_guide_colored / dark_110 |
| 模板 ErrorActivity 崩溃报告 | 真机打包验证：模板 / 生成 APK 含 `net.fusionapp.crash.ErrorActivity`（exported=false / `process=":crash"` / excludeFromRecents），模板 classes.dex 含 ErrorActivity / RuntimeCrashHandler / CrashReportFiles；触发未捕获异常先存盘 `crash-*.log`（仅 Time/App/Device/Android + 异常栈，无 Thread/PID），独立 `:crash` 进程展示深色报告页（复制日志 / 重启应用）；旧项目清单打包时 `ensureCrashActivity` 自动为编译副本补声明，不改源清单 |
| 项目编辑器光标 / 自动聚焦 | 真机验证：进入项目→代码页未点击时连续截图可见白色 2dp 光标约 500ms 闪烁（深色纯白 / 浅色深蓝），自动获得 View 焦点但不强制弹输入法；Tools 独立编辑器保持 1.5dp 蓝色闪烁 |
| 代码页延迟聚焦 / 长中文项目 | 真机 Android 17（Xiaomi 2410DPN6CC / SDK 37）：打开雷霆插件（笔记）项目→代码页，光标恢复 offset1106 / line49，未点键盘即可见白色 2dp 约 500ms 闪烁；连续交互、滚动、退出再进、冷启动均无 ANR / FATAL（r30 的硬卡死未在该机复现；r31 以延后聚焦 / 关闭 MoveCursorAnimator 去掉竞争，需用新签名包覆盖安装后复测） |
| Android 17 标题栏 / 编辑器下方空白 | 真机验证：修复前进入代码页 Toolbar 被 AppBarLayout 上折 222px 出屏；改 `noScroll` 后滚动编辑器到文件末尾，Toolbar 标题栏 bounds 不变、标题 / 运行 / 更多等节点均在；项目编辑器高度 +210px，底部快捷栏紧贴系统导航区域，滚到底不再有半屏空白；白色 2dp 闪烁光标不受影响 |
| loadlayout 有界缓存微基准 | Android 15 真机临时工程 16 View 树 × 40 次 loadlayout，每进程 5 轮、基线 3 个新进程 / 优化版 4 个新进程：预热后中位 183.0 → 154.5ms（+15.6%，单次 4.575 → 3.8625ms），首轮 214 → 181.5ms；仅缓存成功解析的字面量 / 资源 ID / 属性 ID / setter 名；仅此微基准，不代表整机启动加速 |
| 模板 PageEntryActivity 桌面入口 | Android 15 真机：旧项目清单未声明 PageEntryActivity 时打包自动注入到 application 起始处（目标 Activity 在 alias 之前）；清数据后 `am start -W -n myapp.aliasprobe/.SecondActivity` 不带 extras，最终 FusionActivity 显示 `SECOND PAGE OK`（TotalTime 313ms）；正常欢迎页冷启动回归通过；无映射入口不会误加载 main |
| 清单“加 Activity”弹窗 | Android 15 真机：点“加 ACTIVITY”弹窗两输入框初始均为空（仅 hint 占位）；空值报错对话框不关闭；输入 NoticeActivity / notice 后插入 `.NoticeActivity`（label NoticeActivity、target PageEntryActivity、metadata value notice），属性仅 name / targetActivity / label + 单 meta-data，无 exported / intent-filter；保存后磁盘读回一致 |
| IDE 教学手册 HTML | Android 15 真机：我的 → 教学手册 → `LuaManualActivity`（标题“IDE 教学手册”），WebView 加载 `file:///android_asset/manual/ide_manual.html?theme=dark`（浅色 `theme=light`）；10 章 / 30 可搜索块 / 目录，搜索 Activity→找到 5 项、无匹配→无结果，目录跳转滚动 / 7 个 FAQ details / 回顶按钮正常；APK 内 asset 与源文件逐字节一致（44,546 字节，SHA-256 `15775ff3…3b5f`），无外链资源 |
| Lua 补全 loadlayout 属性 | Android 15 真机：项目代码页在表构造 `{...}` 内输入 `layout_w` → 前两条为 `layout_width` / `layout_weight`；`layout_m` → `layout_margin` 系列；Tab 接受插入 `layout_margin`；顶层普通代码不出现这些字段词，保持原用户符号 / 内置模块优先级 |
| 项目独立打包配置 / 实时日志 | Android 15 真机：点“打包”先出现本工程“打包配置”BottomSheet（8 开关，即时写 `<project>/.build/build_config.json`，首次继承旧全局设置）；点“开始打包”后弹实时“打包日志”BottomSheet，阶段日志滚动、完成后显示打包完成 / 安装；两个临时工程配置互相独立，probe1 按自身值只启用 Base64 编码、无 guard / 性能 / LuaToSO，probe2 用旧全局配置生成含 LuaToSO 等多阶段 APK；最终 APK 内无 `.build` 条目 |
| 配置 Base64 加密 | Android 15 端到端：开启后打包 4 个 control/view.json → APK 内全部 Base64 文本，严格解码与源文件逐字节一致、源工程仍明文；安装冷启动首页正常、日志 `decoded 4 runtime config file(s)`，无异常；关闭时 APK 内 JSON 原样、无解码日志 |
| 文件树 / Manifest 跳转 | Android 15 真机：底部弹窗、左侧 / 右侧 Drawer 文件树显示一致；新建文件 / 文件夹、重命名、复制路径、删除（含当前文件安全切换、不进旧写回）通过；IDE 设置“文件树显示方式”三项切换实时生效，菜单不再有左右项；点根 AndroidManifest.xml 进入 Mainfest预设编辑页，返回后标签未新增 manifest |
| Material3 开关 / 预览 / 配置滑动 | Android 15 真机：打包配置、设置、MCP、颜色页、图标设计器、项目属性等 IDE 开关为胶囊；夜间模式行恢复 110px 高不再被压扁；预览运行侧滑栏仍原 SwitchCompat（132x74px）；打包配置滚到底后反向向上先滚回内容不关闭弹窗，回到顶再下滑才关闭 |
| 签名配置 / 默认签名 V3 | Android 15 真机：签名配置页按参考重做，默认 / JKS 均为同一 7 项方案选择器；默认签名选 V1+V2+V3 打包实测 v1/v2/v3 全 true；选 V1+V3 实测 v1 true / v2 false / v3 true，均 IDE 默认证书；签名摘要与日志跟随方案 |
| 其他 IDE 修复 | Android 15 真机：一键加 Activity 的 label 使用当前工程软件名（LabelProbe Studio，不是 Activity 名）；`continue` 与 `if/then/end` 同为橙色加粗关键词；切页 gfxinfo 采样显示主因仍是 Fragment 整页重建，低风险优化后卡顿未彻底消失 |
| EditorTabs 页签缓存 | Android 15 真机：冷进入 ces 后两轮切代码 / 清单 / 主题 / 模块 / 页面内容与标题均正确无串台；finish 后重开正常；暖切对比旧架构（清单 14/69 → 3/49，主题 2/40 → 1/49，模块 3/45 → 1/50，页面 p99 117 → 53ms），Code 暖切仍有 1–4 帧绘制开销，首次进入每 tab 仍需初始化，不称完全零卡顿 |
| 应用与主题 Base64 加密 | Android 15 端到端：仅新开关 ON（旧 control/view 开关 OFF）→ APK 内 app.json / 2 个 theme 文件为 Base64，严格解码与源字节一致，view/control 仍明文；冷启动 `decoded 3 runtime config file(s)`，首页正常、无 FATAL；双开关 ON 5 个 config 解码；全关原样；首次不 patch engine 的崩溃已由 readAssetText 修复 |
| 文件树导入 / 隐藏 .build | Android 15 真机：长按文件夹（及根标题）或文件夹菜单“导入文件”→ 系统 DocumentsUI；单选 alpha.lua、多选 beta.json + note.txt 正确复制到对应文件夹且逐字节一致、树自动展开；重复导入生成 `alpha (1).lua` 不覆盖；树不显示 `.build`；失败会删 `.fa_import_*.tmp`，无残留 |
| app.json 只读 / 格式化 / JSON 树 | Android 15（ces）：点 app.json 弹核心文件禁编辑提示，文件字节未变；JSON 格式化 2 空格缩进、数据等价不变、空容器紧凑、幂等；HTML 格式化块缩进且 script/style 原文保留、幂等；JSON 可视化仅 .json 菜单显示，可展开 nested / items，收起正常；只读不改文本 |
| 内置补全 / 快捷功能栏 | Android 15 真机：输入 p 前几项为 pairs / pcall / print，prin 第一为 print；选 print 插入 `print()` 且键入 x 得 `print(x)`（光标在括号内）；设置 → 编辑快捷功能栏默认 27 项，可新增 / 编辑 / 删除 / 拖动排序 / 恢复默认并即时反映到底部栏；新增项置顶；管理页字号最终缩小，实际底部栏恢复 15sp |
| Baseline Profile（app / 模板） | 产物校验：成品 APK 含 `assets/dexopt/baseline.prof`（6,316B）/ `.profm`（200B）；模板内 `assets/dexopt/baseline.prof`（1,135B）/ `.profm`（279B）与 `META-INF/androidx.profileinstaller_profileinstaller.version`；提交 app profile 916,482B/12,362 行、template profile 78,197B/975 行；`:baselineprofile` / `:templatebaselineprofile` 为真机生成模块，普通构建不重新生成（未见单独耗时对比数据） |
| print 控制台 / 代码手册 | Android 15 真机：子线程 print 也进入调试控制台历史与界面（不再只有 Toast）；`print_toast` 默认 true，关闭后只写控制台无 Toast，恢复后正常；工具页卡片改名“代码手册”并打开 `CodeManualActivity`（1254 条、搜索 / 分类），我的 → 教学手册仍为 IDE 教学手册 HTML |
| 编辑器排版 | Android 15 真机：设置显示字体大小 15 / 自定义行距 1 倍 / 自动换行不断词 默认开；滑块调到 20sp 与 1.5 倍后设置摘要、prefs 和 ces 代码页实时生效；不断词开关可切换；测后恢复默认 15 / 1 / true |
| GitHub 更新 / 断点续传 | Android 15 真机（debug 覆盖版本号与本地 Range 服务）：发现更新弹窗显示真实更新日志 / 链接；跳过 v2.1.6 后不再弹出；失败保留 1.1MB 重试从 Range 1100000- 续传至 100%；暂停在 4,521,984B 后继续从该字节续传、校验完成并可拉起系统安装器；`check_updates` 默认开，关闭后不再请求；正式 release 忽略 debug 覆盖键 |
| 快捷栏分组 / 导入导出 / 动作 | Android 15 真机：新组 ops / ops2 均插到最左并成为当前，初始 27 项深拷贝默认组；添加 go（28 项）后备忘；导出为单组格式（format/version/name/items，无其它组）；导入仅覆盖当前组且不增删别组；恢复默认只重置当前组；短按 go 插入 `go`、长按 go 进入查找替换（文件未重复插入）；测试结束保留用户原 config_v2 |
| 打包日志分享 / 等宽 / 滚动 | Android 15 真机：成功态底部三按钮“关闭 / 分享 / 安装”各宽 308px，点分享弹出系统 chooser 且带 APK content URI；日志区用 NestedScrollView 且移除 textIsSelectable 后，向下拖日志真实滚动、超过顶端才关闭；向上查看较早日志时新日志不强行拉到底，回到底部才跟随 |
| 手势区 / 底部避让（#202–#209 #214） | Android 15 真机深 / 浅：Settings / MCP / 快捷栏等页面透明导航区，页面深色背景铺到底无白条；MainActivity BottomBar 背景至 [0,2202][1080,2400]，标签止于 y2338；Manifest 预设 toolbar [0,111][1080,265] 标题可见、符号栏止于手势线上沿；项目代码快捷栏 [0,2257][1080,2400] 符号底 2356 不被遮；工具代码编辑器符号栏 [0,2218][1080,2400] 内容不遮、IME 弹出上移；打包配置 / 日志 BottomSheet 底部手势区同色无两段异色 |
| Manifest 权限编辑器（#210–#212 #217–#218） | Android 15 真机：侧栏行更紧凑（44dp 圆卡 / 24dp 图标）；点拍照 → CAMERA 写入正文且图标变绿（0→2087 绿像素），再点弹移除确认，取消保留 / 确认后消失；全部权限 / 已添加标签随增删切换；菜单撤销 / 重做 / 搜索替换 / 校验 / 自动换行 / 收起符号栏 / 重置模板均通过；字体 20sp / 行距 1.4 与项目编辑器同步；空行 / 折行缩进线连续；菜单窗口 wanim 生效（缩放 + 淡入淡出） |
| DEX 部分合并（#213） | JVM 用真实 DexMigration + 真实 classes4/6/8.dex：正常合并 classes2=2,481,976B；追加 duplicate.dex 时跳过它，原三份仍合为 classes2 2,481,976B、duplicate 单独 classes3 1,003,252B；再加 broken.dex 也能跳过并单独迁移，均 new Dex 可解析、未丢文件；Debug 编译通过 |
| 主页交互 / 首屏延迟加载（#215–#216 #219–#221） | Android 15 真机：项目卡片按压为触点附近柔和光晕 + 轻微缩放（不整卡灰），松手恢复；长按 350ms / 900ms 弹原删除 / 导出菜单，松手不误入项目；普通点击进 EditorActivity，拖动超阈值不弹菜单；BottomBar 恢复原图标 / 配色并 64dp（nav_view [0,2180][1080,2400]）；DeferredLoadViewPager 首屏显示耗时 +193/+174/+182 → +153/+125/+107ms，p99 125/105/109 → 85/65/61ms（janky 6/4/7 略多于旧 3–4），转场先显示 ProgressBar 占位再正常显示页面与页签 |
| 其他界面修复（#202 #206 #212） | Android 15 真机：工具页出现 MCP 卡片、我的页只剩原六项；设置 13 项图标深 / 浅清晰；缓存时效当前值显示在右侧并随选择更新；“缓存时效”选项改一月再改回一周 prefs 对应变化；项目代码页右边缘纵向下拖滚动正文不拉出侧栏，按钮仍可开左 / 右侧栏，打开后可遮罩或滑动关闭 |
| DEX 重新划分（#222 #225 #226） | 主机用真实 18 个 DEX（15,499 类 / 136,131 method_ids）运行 DexRepartitioner：65536 上限 → 3 个 DEX（65,536 / 65,516 / 1,054 个方法引用），类集合完全一致、无重复 / 超限；30,000 上限压测 → 5 个 DEX 均不超限；重复 DEX → 保留先出现定义并跳过 3,134 个重复类；dexdump 均合法；19 DEX + assets/libs 测试 → 3 个 DEX、18,532 类全部保留、libs DEX 被清理；单 DEX → 跳过不改文件。Android 15 真机：DEX 迁移关闭时“重新划分”行置灰并清除开关，重开迁移后可再开；只有 1 个 classes.dex 时日志显示跳过并正常打包成功；多 DEX 时输出读取 / 写出进度（约 37s / 5,273 类） |
| EditorTabs 指示器修复（#223–#224） | Android 15 真机：ces 项目 项目页 → 代码页 → 页面反复切换、先切到子页再进出代码页、经主题返回，顶部 MagicIndicator 均恢复对应页签并高亮（页与指示器 / 浏览器与脚本），不再残留 main.lua；无 FATAL。javap 确认 EditorActivity.w 改指 EditorTabIndicator.onTabs，u/x 仍委托 EditorTabs |
| 更新弹窗滑动（#227） | Android 15 真机：更新日志区 bounds [39,776][1041,1718]；向上滑 14 次到最底，再向下滑（540,900→540,1650，500ms）：弹窗保持打开、内容从末尾滚回到“主机 18 个真实 DEX…”段，不再直接关闭；截图 build/r85_at_bottom.png / r85_after_reverse.png；恢复 prefs 后正常 |
| 取消按钮中文（#228） | 按要求未做手机调试 / 未安装；9 个 Java 文件 22 处 `android.R.string.cancel` → `R.string.cancel`，`dialog_base` negative 按钮 / `Preference.DialogPreference` negativeButtonText / app + template `mtrl_picker_cancel` 均固定「取消」；相关 Java javac 通过，Debug 构建成功（32,739,669B） |
| APK 输出文件夹（#229–#230） | Android 15 真机：设置 → 构建显示“APK 输出文件夹”，默认摘要为外部 files/release；点按进系统 DocumentsUI（Android 11+ 根目录 / Download 根不可授权，选 Documents → 允许），摘要改“当前：内部存储/Documents”，pref 保存 tree URI；ces 打包成功日志出现“已输出到自定义文件夹：内部存储/Documents/ces_1.0.0_release.apk”，Documents 与外部 release 各有一份 5,612,271B 同名 APK；再点弹出当前文件夹 / 重新选择 / 恢复默认 / 取消，恢复默认后摘要回默认并删除 pref；图标已换 24dp `ic_setting_folder_24`；无 FATAL，测试副本已删 |
| 项目置顶（#231） | Android 15 真机：临时 pintest + ces，长按 ces 弹“删除 / 导出 / 置顶”，点置顶后 ces 排最前、pref home_pinned_project_paths 写入 ces 路径；再长按显示“取消置顶”，取消后瞬间恢复 pintest 在上、ces 在下、pref=[]；重启后顺序保持；原删除 / 导出菜单保留，无 FATAL，测试工程已删 |
| 编辑器交互（#232–#233 #238） | Android 15 真机：选中 `require` 后单击选区内部 → 输入法弹出、选区保持高亮；单击选区外按原行为清除；格式化后弹“已格式化”Toast（内容已格式化也提示，JSON 失败仍报错）；内联搜索条（搜索 / 上一个 / 下一个 / ×）出现，不再有白色空条 / 工具栏下移，输入 function 正常，× 关闭后滚动位置恢复 |
| 置顶标识 / PageGuard / DEX 去重（#234–#237 #239–#240） | 置顶卡片右上角蓝色「置顶」文字（日间 #4477e0 / 夜间 #8ab4f8）+ 更浅底色；取消置顶 / 置顶均弹确认；PageGuard fail-closed：正常包名打包页面能运行，把打包页面放到 net.fusionapp 工程运行时被拦截（进程结束 / 未运行）；DEX 迁移 + 重新划分同开时迁移日志显示“仅移动 DEX，不做合并”，之后重新划分正常；关闭重新划分后旧 DexMerger 分支正常 |
| 设置 / 打包进度 / 日志（#240–#241 #254） | 设置顶部“通用”：搜索设置过滤与点击定位（print / APK 结果跳动正常）、主题模式（浅色 / 深色 / 跟随系统，night_mode_key 0/1/-1；设置与 Mine 开关同步；重建后 toolbar / 滚动位置正常）、恢复默认（保留置顶 / 快捷栏 / 跳过版本 / 回收站设置，测试后已还原原 prefs）；打包弹窗进度条 15% / 70% / 90% → 100% 绿色，保存并分享日志生成文本并打开系统分享；#254 自动滚动：挂后台重开日志弹窗仍在 75% 时贴底显示最新行，完成后显示成功路径；用户上滑可看旧日志、滑回底恢复跟随 |
| 全量 jar 源码化 / 进程恢复（#242–#253） | 512 个类从 jar 剥离、`rebuild_jar.py` steps=0、jar 10,184 条目 / 10,757,866B；Java 源码 428；主机测试（ProjectPinOrder 5 / PageGuardScript 11 / ProjectBuildConfig 14 checks、SingleDexSkip、LibsRepartition 19→3 DEX 全 PASS）；Android 15 真机：进程被杀恢复不再崩，5 个属性页 Home → kill → 恢复均回同一 EditorActivity 无 FATAL；有效 / 无效 .fap 导入、重复导入 Snackbar + 打开、关于页项目地址、运行预览均通过；tools 清理 50 文件后 36 个 |
| 图标 / 模板命名（#255–#257） | 真机 / 产物：material-icons.zip 350,988B / 988 条目，972 文件全 `.svg`；templates.zip 25,717B / 43 条目 / 14 图片全 `.png`（模板库 v6）；内置 fusionproject v7（list.png）；drawer 新建、自定义 FAB、固定图标替换、MCP icon_import 均为 `.png` 且预览正常；旧 `.svg` / 无后缀仍可读；打开工程 / 设置不再创建空 private_app，选择固定图标时才生成 |
| 回收站 / 左滑 / 确认弹窗（#258–#261） | Android 15 真机：卡片左滑露出蓝“置顶 / 取消置顶”+ 鲜红“删除”，不再被外层 ViewPager 误切；置顶 / 取消置顶 / 删除 / 永久删除均用居中胶囊 ConfirmDialog，取消不改状态、确认生效；删除进 `.recycle`，Snackbar 可撤销；设置 → 回收站可恢复 / 永久删除；SAF 改回收站位置可迁移回收项、恢复默认迁回；主页右上菜单只剩“导入源码”，无 FATAL |
| 图片查看 / 文件树隐藏配置（#262–#263） | Android 15 真机：文件树点 PNG / JPG → ImageViewerActivity 显示文件名 / 时间 / 大小 / 像素尺寸，标题栏 #999999，白 / 黑 / 灰背景循环，导航栏同步、无溢出菜单，返回编辑器正常；文件树根不再显示 app.json，pages/main 不再显示 control.json / view.json，磁盘文件均保留，tests 后清理 |
| 左滑接缝 / 高度 / 隐藏（#264–#266） | Android 15 真机（Debug）：卡片左滑后右侧两角压平、蓝色置顶 / 取消置顶按钮左侧直角、红色删除保留右侧圆角（build/r140_swipe2_zoom.png / r140_swipe3_zoom.png）；合上恢复卡片 16dp 圆角（r140_closed_zoom.png）；#265 置顶工程 2 左滑，卡片 / 蓝色 / 红色可见高度均 242px、纵向 y=298..539 对齐；#266 右滑关闭后操作区隐藏、长按工程 3 仍弹“删除 / 导出 / 置顶”，无 FATAL（按住时红色是否出现需用户真机复测） |
| 置顶 / 全部 分组标题（#267） | Android 15 真机：工程 2 置顶时显示“置顶 1”（工程 2）+“全部 2”（工程 3、ces）；临时置顶工程 3 后变为“置顶 2 / 全部 1”、顺序 3、2 与 ces，pref 写入 [3, 2]；取消后恢复“置顶 1 / 全部 2”与顺序 2、3、ces，pref 仅 2；无 FATAL |
| 清空回收站（#268） | Android 15 真机：临时工程 fa2_clear_probe1/2 进回收站，溢出菜单只显示“清空回收站”；2 项时弹“永久删除？”汇总确认（“全部 2 个项目”），确认后 .recycle 为空并显示“回收站是空的”；单项目 fa2_clear_probe3 时复用带项目名的单项目永久删除弹窗；测试工程 / 临时 MCP 首选项清理，原有 2、3、ces 与置顶偏好保留，无 FATAL |
| IDE 预览防清空数据（#269） | Android 15 真机（Debug）：安全工程 3 预览正常；临时工程 fa2_guard_static 的 `os.execute("pm clear " .. activity.getPackageName())` 在预览启动时被“IDE 预览已阻止”弹窗拦截（pages/main/main.lua 第 1 行 / 检测到 pm clear 命令 / 代码片段），项目文件保留；fa2_guard_runtime 分段构造 pm clear 被运行时拦截并记日志；分段路径 os.remove 删除 projects 下 marker.txt 被拦截、文件仍在；两个测试工程与 MCP 临时首选项清理，无 FATAL |
| 导入模块（#270） | Android 15 真机：测试包 fa2_import_test.fam（Download，含 fa2_import_test/config.json 等）从主页溢出“导入模块”选择 → 确认框显示“测试导入模块” / 模块名 / 作者 FA2Test / 版本 1.2 / 说明 → 导入后 IDE external files/modules/fa2_import_test 生成（config.json、module.lua、_autoload.lua、README.md）；工程 3 模块页显示 3 个模块可用并新增“测试导入模块 v1.2”；测试后删除测试模块与文件，原有 2 个内置模块 / 工程 2、3、ces 与置顶状态保留，无 FATAL |
| 左滑圆角对齐（#271） | Android 15 真机：左滑展开、拖拽中间态、收起、置顶 / 未置顶卡片均正常；卡片左侧保持 16dp 圆角、右侧接缝直角，红色“删除”外侧 16dp 圆角与卡片一致；logcat 无 FATAL，原有工程 2 / 3 / ces 与模块不变 |
| 签名密码加密 / 签名页避让（#272–#273） | Android 15 真机：临时工程 sigtest_tmp + keytool JKS，旧明文配置打开签名密钥页后迁移为 version 2 的 enc:v1: 密文，页面解密回填并“保存并校验签名配置”通过（JKS / testkey / V1+V2+V3）；篡改密文后校验失败；无键盘保存按钮 [50,2158][1030,2312] 位于手势线之上，键盘弹出时保存栏抬至键盘上方、keyPassword / storePassword / alias 输入框可见；测试工程已清理，无 FATAL |
| 备份排除签名 / 还原保留签名（#274） | Android 15 真机：sigtest_tmp 的 .fap 共 16 个条目、signing 相关 0 个；还原覆盖同名工程后原 .signing/key.jks 与 signing.json 内容保留；含 .signing 的旧式 oldsigtest.fap 还原为新工程后无 .signing 目录；测试工程 / 备份已清理，logcat 无 FATAL |
| 首屏 / loadlayout / 页签缓存（#275–#276） | Android 15 真机：进入 ces 项目 gfxinfo 总帧 102/107/106 → 98/98/95、janky 5/4/4 → 3/3/6；loadlayout 16 View × 40 次 × 7 采样 × 3 轮中位 565.29 → 430.25ms（-23.9%）；进入页面编辑默认只建当前页、点“应用栏”按需装载，抽屉切代码页再切回页面页签与内容保留；Session 清理 / 淘汰先提交 / 恢复状态 skipStaging 为代码级修复（未单独模拟旋转 / 进程重建），无 FATAL |
| 编辑器二次点击 / 底部留白（#277–#278） | Android 15 真机：临时工程 sel_tmp 长按选中 helloWorld，首次点击选区保留选区与手柄并弹出输入法，第二次点击取消选区、光标定位到点击位置、输入法保持；4 行短文件底部大块留白，80 行长文件滚动到底末行下保留约半屏留白，行号与文本对齐；测试工程删除，无 FATAL |
| 模板资源裁剪 / native 压缩（#279） | 产物校验：模板 4,993,273 → 3,809,529B（-23.7%）；resources.arsc 469,736 → 330,812B（仍 STORED、dataoff 940,904 %4=0）；lib 28 个 .so 全部 method=8（DEFLATED），未压缩 1,422,980 → 587,014B（-58.7%）；aapt2 语言配置仅 en / zh / zh-rCN / zh-rHK / zh-rTW；zipalign -c -P 16 4 通过，apksigner v1/v2 通过；模板直接 adb install 成功，WelcomeActivity → FusionActivity 正常；IDE 内嵌模板 3,809,529B，app-debug 32,751,564 → 31,567,820B |
| 模板 Baseline Profile 重新生成（#280） | Android 15 真机 :template:generateBaselineProfile 两个用例 2/2 通过；baseline-prof.txt 975 条 / 78,197B → 1,843 条 / 134,187B；模板 baseline.prof 1,135 → 1,678B、.profm 279 → 427B；覆盖度抽查 FusionActivity 16/16、ConfigJsonBase64 11/11、StorageLoader 11/11、LuaState 61/58、LuaJavaAPI 24/24；正式模板 APK 仍 3,809,529B（夹具未进 release）；设备原有工程 2 / 3 / ces 与模块保留，无 FATAL |
| 清单页返回指示器（#281） | Android 15 真机（临时工程 ind_tmp）：页面 → 清单指示器收起（无指示器节点）；清单 → 页面 5 个标签（页与指示器 / 浏览器与脚本 / 应用栏 / 侧滑栏 / 其它）恢复显示，节点高度 123px = 45dp；页面 → 代码 → 清单 → 代码 main.lua 标签恢复；缓存后的清单页再次进入仍正确收起；页面再次返回仍正常；logcat 无 FATAL，ind_tmp 已删，原有工程 2 / 3 / ces / 玩机资源库 与模块保留 |
| 单文件预览 libs（#282） | Android 15 真机（临时工程 ind2_tmp，libs/probe.dex 含 com.example.libs.Probe.text() 返回 PROBE_OK）：代码页文件树打开 pages/main/ces.lua（非 main.lua）点运行，FusionActivity 页面显示 result=PROBE_OK，证明 import 可加载工程 libs 类；logcat 无 FATAL，ind2_tmp 与临时文件已删，原有工程 2 / 3 / ces / 玩机资源库 与模块保留 |
| IDE 预览防护误报 / 开关（#283） | Android 15 真机（临时工程 guard_tmp）：旧误报场景（main.lua 同时含 getPackageName() / "net.fusionapp" 与普通 file.delete()）开启开关时预览正常、不再拦截；含 "pm clear net.fusionapp" 的代码开关开启时弹出“IDE 预览已阻止 / 检测到 pm clear 命令”；设置中关闭“IDE 预览安全拦截”后不再拦截，重新开启恢复；主机测试 IdePreviewGuardTest 15 项断言 + 全量主机测试 ALL PASSED |
| 块注释任意等号（#284） | JVM 侧用真实 LuaAnalyzeManager 运行 21 项高亮断言：--[==[...]==] 跨行、中间行整行注释、内部 ]] 不提前结束、--[===[]===] 空块注释后同行代码恢复高亮、--[[]]、--[=[ ... ]] ... ]=]、错误等号数量不闭合、单行 -- 注释、[==[ --[=[ ... ]==] 长字符串及普通括号表构造均通过；全量主机测试 ALL PASSED；Debug APK 已安装启动无 FATAL |
| 预览退出崩溃（#285） | Android 15 真机：2.1.14 Debug + 临时工程 crash_tmp（Lua 用 BitmapFactory 创建 Bitmap 交给 Glide.with(activity).load(bmp).into(imageView) 并在 2 秒后回收）进入预览再返回，焦点回到 EditorActivity，logcat 无 FATAL / Cannot obtain size for recycled Bitmap；主机测试 ALL PASSED |
| 浏览页底部弹窗（#286） | Android 15 真机（sheet_tmp）：页面标签 → 浏览页 + 打开新底部弹窗（拖动条、标题“浏览页 / 添加新的浏览页”、X、圆角卡片、取消 + 完成）；输入 Test / https://example.com 完成，列表新增 Test 且网址正确；键盘弹出表单上移、聚焦输入框可见、IME 下一项切换；编辑态副标题“修改浏览页设置”、原值回填、左按钮浅红删除，删除后列表恢复；新增态取消 / X 关闭；无 FATAL，sheet_tmp 已删，原工程与模块保留 |
| 关于页 / 本地文档（#287–#289） | Android 15 真机：我的页新增“关于”且设置页无“其它 / 关于”；关于页显示 FusionApp 2.1.14、三项文案“分享当前安装包” / “加入QQ群：568348308” / “联系作者：3052673198”；分享生成 cache/share/FusionApp-2.1.14.apk（30,395,723B）并拉起分享面板；未装 QQ 时点加入群提示“未检测到QQ…”；点联系作者复制并 Toast“已复制作者QQ号：3052673198”；用户协议 / 隐私政策 / 开源相关分别打开独立本地 HTML 深色页面；移除版权文案后不再显示；无 FATAL，原工程与模块保留 |
| 全局底部弹窗（#290） | Android 15 真机（dlg_tmp）：应用栏标题输入 / 新增菜单 / 修改菜单（浅红删除）/ 溢出图标选择，侧滑栏新建组，页与指示器单选 / 离屏预加载数字，浏览页弹窗均正常；输入弹窗自动聚焦并弹输入法（mInputShown=true）、键盘弹出面板上移、完成按钮可见，编辑标题保存关闭；单选回调后设置值更新为“下方” / 1 页；无 FATAL，dlg_tmp 已删，既有工程 MD3Layout、ces 与模块保留 |
| DEX仓库 | 真机验证：工具页第三张卡片进入，27 个 DEX 多选添加到工程 `libs`，支持覆盖确认与统计；`dexmod.zip` SHA-256 与源文件一致 |
| 中文文件名 / APK V2 签名 | 真机打包验证：中文文件与目录名无乱码、ZIP 中央目录完整；`apksigner` 显示 v1 + v2 验证通过（v3 / v4 关闭）；logcat 输出 `APK signed: v1 + v2` |
| 调试器 print Toast | 真机验证：`print` 同时写入调试控制台 / 运行日志并弹出 Toast；中文内容正常；`error` / `assert` 逻辑不变 |
| 中文页面名 | 真机验证：新建页面输入“中文页面”成功，生成 `pages/中文页面/main.lua` 等并可预览运行；非法字符提示错误且不创建路径 |
| 工具页独立代码编辑器 | 真机验证：9 类 111 条代码片段插入、42 键横向符号条（粘贴固定）、选区蓝色高亮与上下文操作、27 个 DEX 可直接 import 运行、草稿 / SAF 保存读取 |
| 代码编辑器基础库 / 导入分析 | 真机验证：不写 `require` 直接 `import "android.widget.*"` 并使用 `loadlayout` / Toast 正常；导入分析列出 5 个候选（同名 3 个 AlertDialog 默认不勾选），导入后再次分析无候选 |
| 教学手册入口 / 中文函数名 | 真机验证：“我的 → 教学手册”进入 `LuaManualActivity`；项目编辑器“转到 → 函数”完整显示中文 / 混合函数名并可跳转 |
| targetSdk 34 / 只读 DEX / 隐藏 API | 真机验证：`DexReadOnlyCompat` 把 libs DEX 复制到内部只读副本并正常加载（4 个 DEX / Jsoup 可用）；`HiddenApiCompat` 豁免隐藏 API 后 `luajava.bindClass` / `new` / `override` 与 `R$dimen.status_bar_height` 恢复；升级安装保留用户数据 |
| 本地 / 网络图标仓库 | 真机验证：本地 972 个图标 / 16 个中文分类 / 搜索；网络 `home` 搜索分页（60 / 5000）并可“制作图标”打开设计器；旧 `IconsLibraryActivity` 别名入口有效 |
| MCP 新工具 / 精简 | 真机验证：`icon_search`（本地 / 网络 / 分类 / 分页）、`icon_import`、`code_editor_*`、`lua_manual_*` 全部通过；tools/list 曾为 48，精简 8 个后为 40，后新增 `file_delete` 现为 41 个，被删工具返回 `Unknown tool` |
| Splash / 手势提示线 | 真机验证：启动图浅色 `#FAFAFA` / 深色 `#1B1B1B`；底部手势栏区域跟随页面背景（深色 `#202020` / 设计器 `#121212` / 浅色 `#FAFAFA`） |
| 模板 WelcomeActivity | 移除 `isTaskRoot()` early-finish 分支并验证普通冷启动 `WelcomeActivity → FusionActivity` 正常；带“打开”按钮的 ROM 未在本机实测（MIUI 无此入口） |
| 备份源码 | 真机验证：多选 / 全选 6 个工程，每工程独立 .fap + 外层 ZIP；全文 732 项 / 599 文件，中文路径正常，SAF 保存到 Download；子集备份仅含所选工程；临时目录自动清理 |
| 权限桥接 / 所有文件访问权限 | Android 17 验证：动态广播不再抛 SecurityException，进入系统“所有文件访问权限”页授权后重启不弹旧提示；Android 15 验证“导入源码”不再报无存储权限并打开文件选择器 |
| MCP 预览关闭 / AI 写入回落 | 真机验证：`code_editor_run` 默认 3 秒自动关预览并保持编辑器打开、`runtime_log` 仍可查；`file_write` / `file_patch` 返回 `returnedToHome`，旧编辑缓存未覆盖写入；`project_run` 回归正常 |
| 打包 APK 对齐（-124） | Android 15 真机打包 probe 验证：`resources.arsc` method=0 / `466,096` 字节 STORED，data offset `922260`（%4=0），`zipalign -c -P 16 4` 通过，`apksigner` v1 + v2，`adb install -r` 成功；Android 16 未实机复测 |
| Mainfest预设 | 真机验证：完整 `AndroidManifest.xml` 模板（默认 4 权限，minSdk 23 / targetSdk 34），权限词典插入 `<application>` 前，格式化 101 行且幂等；旧 `permission.xml` 自动迁移并保留原有权限；MCP `permission_*` 正常 |
| 自定义清单打包 | 真机打包验证：修改 package / versionCode / versionName / label / allowBackup 并添加 uses-feature / service / meta-data 后全部进入最终二进制根清单；无 `assets/AndroidManifest.xml` 残留；安装成功（仅验证安装与包信息） |
| APK优化 | 真机验证：开关默认关闭；开启后 248 个媒体条目全部 STORED 且 offset%4096=0、`resources.arsc` 仍 STORED+4 对齐、非媒体仍 DEFLATE；关闭时媒体保持 DEFLATE；签名 v1+v2 保持对齐 |
| 源码备份 / 还原 | 真机验证：.fap 内直接以 app.json / pages/ 等为根（无工程名层）；删除工程后“还原已备份源码”完整恢复 8 文件且 SHA-256 一致；同名冲突弹确认并覆盖；旧版带前缀 .fap 可还原；含 `../` 的坏包被拒绝 |
| 模块 Lua 转 SO / 元数据清理 | 真机打包验证：1 个页面 + 4 个模块 Lua 转 66 字节 require stub 与独立 .so，运行 marker 正常；模块根 config.json / README.md 不在 APK；注入旧 optimize_apk=true 也不触发旧优化分支 |
| 双 ABI 原生库 | 真机（Android 15 / arm64）验证：IDE 与打包产物各 28 个 .so（arm64-v8a / armeabi-v7a 各 14）与 lib.zip SHA-256 一致，无 libluv / libtcc / libthreads / libyaml；IDE 与模板 arm64 运行正常；armeabi-v7a 静态校验通过 |
| LuaToSO 双 ABI loader 运行 | 真机验证：临时工程 3 个 Lua 每个 ABI 生成同名 3 个 `libLuaPackElf*.so`（每 ABI 原有 14 库 + 3 = 17 个 .so），两份 payload 逐字节相同；arm64 运行正常；`adb install --abi armeabi-v7a` 强制 32 位进程（primaryCpuAbi=armeabi-v7a / instructionSet=arm）也正常执行并写出 `R4_DUAL_ABI_OK` |
| 清单 ↔ app 配置同步 | 真机验证：清单页改应用名 / 包名 / versionCode / versionName 后刚保存即写入 AndroidManifest.xml（含 3 个 authorities 与 label），仅相关属性变化、注释 / 权限 / CRLF 保留；MCP app_config_update 特殊字符转义正确 |
| 主题切换 FAB / 列表刷新 | 真机验证：切夜间 → 日间后主页 FAB 弹出“创建应用”对话框；清单改版本名返回主页列表显示新版本（9.8.7）；MCP 改配置同样刷新 |
| 编辑器搜索/跳转主题 / 自动换行 | 真机验证：Search / Goto 输入与 hint 在深色 / 浅色 ActionMode 下可读；溢出菜单“自动换行”切换即时生效、重开工程仍保持（pref `code_editor_word_wrap` 默认 false） |
| 编辑器 onStop / 恢复期 / 进程重建 | 真机验证：多 tab 打开 main.lua / helper.lua 后切后台再回、切到清单再回代码页，选中 helper.lua 保持、onStop 无 NPE；`kill -9` 强制杀进程后用 LAUNCHER 回原 task，EditorActivity 完整恢复页面配置（页与指示器 / 浏览器与脚本 / 应用栏 / 侧滑栏 / 其它、指示器风格 等配置项逐项一致），无 FATAL；修复链中原先的 h0 / webco.k / j0 空指针均已消除 |
| IDE 删除确认 | 真机验证：长按文件 → 删除弹出“确认删除？”+ 确定要删除文件“keep_me.lua”吗？+ 绝对路径 + 删除后无法恢复；无 EditText / 算术提示；取消保留文件，确认后文件实际删除、编辑器仍正常 |
| MCP `file_delete` | 真机验证：tools/list 41 个、health tools=41；`file_delete` 删除项目内单个文件返回 `deleted:true`（Editor 前台时先退出并等自动保存，返回 `returnedToHome:true`，可停在 McpSettingsActivity）；不存在 / 目录 / `../` 越界 / 空路径均报错；Editor 前台 file_write → file_delete 往返正常 |
| FusionActivity 销毁 LuaState 空保护 | JVM 验证 `gcIfPresent(null,2,1)` 返回 0 / `gcGcableIfPresent(null)` 正常返回；Android 15 真机临时精简工程 `project_run` → 自动关闭 FusionActivity，FATAL / NPE / guard warning 均 0、进程存活；空状态分支由 JVM + javap 确认（原报告 NPE 未在该设备直接复现） |
| 代码编辑器“复制选中代码” | 构建通过；资源 / 字节码确认入口 `code_editor_sel_copy_selection` 与 `copySelectedCode` 直接 `String.substring → ClipData.newPlainText`（整行扩展版已删除）；构建机当时无 Android 设备（`adb devices` 为空），未做真机剪贴板点击验证 |
| MCP“打开软件时自动启动” | 构建通过；字节码 / 资源确认 `auto_start` 默认 false、`McpAutoStart` 在 Activity started 且服务未运行时 `startNow`、失败回滚 enabled、关闭 auto 只停止未来自动启动；构建机无设备，未做真机冷启动 / 关闭验证 |
| 项目 JKS 签名密钥 | 真机验证：清单 → 签名密钥，导入 JKS（库密码 / alias / 密钥密码）保存到项目 `.signing`；V1+V2+V3 打包签名通过且证书与 keytool 一致，切到 V1+V3 重新打包并覆盖安装成功；APK 内无 `.signing` / `key.jks` / `signing.json` |
| 默认签名 / 工程迁移 | 真机验证：无 `.signing` 工程仍使用内置签名 V1+V2（证书 a40da80a…），项目间不串用；整目录删除并还原（含 `.signing`）后重新打包仍用原 JKS 证书；7 种签名方案主机预检通过 |

> 那 4 处框架 API：`WebSettings.setAppCache*`、`SSLCertificateSocketFactory.getHttpSocketFactory`、
> `WebChromeClient.onReachedMaxAppCacheSize`。在 Android 9 / 10 等旧系统上仍存在，Android 13+ 已删除；若运行到对应代码路径会抛异常，与原包行为一致。

---

## 📝 修复与改进记录

> 下文括号中的 `#NN` 对应旧版逐轮修复日志的章节；完整现象、根因与真机验证记录见 [396f9bf 的 README.md](https://github.com/BBQshine/FusionApp/blob/396f9bf/README.md)。

**最新修复（#44–#52 及后续）**

- 修复 SSL 证书错误弹窗崩溃：错误码被当作字符串资源 ID，先转字符串再显示（IDE + 模板引擎）（#44）
- 修复编辑器搜索框为空时点“下一个 / 上一个”崩溃（#45）
- 修复选择项目图标后 `Glide.clearMemory()` 在子线程调用崩溃（#46）
- 修复预览 `BasePagerAdapter` 项目按返回键强转崩溃（#47）
- 修复“转到 → 函数”点击无反应（#48）
- 导入分析改为后台执行 + 预建类名索引 + 过滤已导入（消除 ANR）；“在线代码”改为本地“语法查错”（#49）
- 修复 Api 浏览器点类无反应（`onCreateViewHolder` / `e` 虚分派）（#50）
- 修复图标设计器图标在模板 Splash 中被裁切（#51）
- 修复 Lua 的 WindowInsets 回调异常时返回 null 导致 IDE 崩溃（#52）
- 模板 `recycler.xml` 根布局高度由固定 `50dip` 改为 `wrap_content`
- 构建完成后自动清理生成的临时模板 `app.apk`（`cleanupCoreTemplate`）
- 修复删除 `template/build` 后构建报“模板注入产物不存在”（`syncCoreTemplate` 只依赖 `:template:injectEngineDex`）
- 修复代码编辑器切换页面后仍显示上一页面文件 / 标签（新增 `EditorPageState` 与 `PatchEditorPageState`）
- 修复导入项目后工程列表不刷新（`ProjectListRefresh` + `PatchProjectListRefresh`）（#57）
- 修复预览进入第二页再返回第一页后调试器消失（每个 `FusionActivity` 独立 `ConsoleOverlay`）（#58）
- 底部导航“市场”改为“工具”，新增 Lua 教学手册 / 项目内替换卡片（#59–#63）
- Lua 教学手册：读取 `assets/manual/code.zip`，分类筛选 + 全文搜索，标题列表 + 代码 Dialog（行号 / 高亮 / 一键复制）（#60–#62）
- 项目内替换：警告确认、工程选择、递归替换 `.lua` / `.aly` 字面量并统计结果（#63）
- 模板防抓包：仅模板保留 `HttpGuard`，检测到抓包时改写 Lua Http URL，回调 `content` 返回 `nil`（#64–#67；#86 起改为 Http + WebView 全局断网）
- 编辑器：选择柄边缘自动滚动加速（补丁 sora-editor AAR）（#68）
- 编辑器：缩进参考线、缩放 / 滚动偏移修复（`LuaCodeEditor`）（#69–#73）
- 代码补全：内置库 / Android 类方法 / 用户函数（`LuaCompletionEngine`）（#74）
- WebView：图片上传 / 相机麦克风权限；视频全屏沉浸与方向恢复（#75–#76）
- 清单权限改为项目级 `permission.xml`：XML 编辑器 + 打包替换（#77）
- 修复 Release 构建 `R$styleable` 重复定义（jar 只保留 `RStyleable`）（#78）
- 修复打包 App 主页面残留开屏图标：模板 `AppTheme` 的 `windowBackground` 改为 `@color/white`（#79）
- 新建项目默认包名 `myapp.` → `com.example.`，空名回退 `com.example.app`（#80 #81）
- 用 icon.zip 的新图标设计器替换旧版（`com.icon.designer.*` + 兼容入口 `IconDesignerActivity`）（#82）
- 修复图片信息等 `MaterialAlertDialog` 在 Android 16/17 上的 `WindowDecorActionBar` 空指针：应用主题显式关闭框架层 ActionBar，并覆盖 `materialAlertDialogTheme` / `alertDialogTheme`（#83）
- 新增 IDE 设置“DEX迁移”：打包时把项目 `libs` 中的 dex 迁移为 APK 根目录 `classes2.dex`…（#84）
- 模板防抓包改为全局断网（Http + WebView）：检测命中后进程内 sticky 阻断，Http 回调 `content=nil`，WebView 返回 503 并停止加载 / 禁止联网；新增 `patch_template_webview_guard.py`（#86）
- 修复编辑器超长选区拖拽卡顿：>160 字符或跨行选区跳过符号索引查询（#87）
- 缩进参考线改为按代码块范围绘制，关闭 sora 自带块辅助线，修正偏移 / 断开 / 亮度不均（#88）
- 修复退出代码编辑页后无法恢复上次编辑位置：按文件路径保存光标 / 滚动位置，内容加载完成后恢复并延迟二次定位（#89）
- 新增“我的 → MCP 服务”：MCP Streamable HTTP（默认 `127.0.0.1:8765`）、前台服务通知、局域网开关、可选令牌鉴权、设置页；首批 9 个工具（#90）
- MCP 工具扩充到 34 个：顶栏菜单 / 页面标签与图标（#91）、页面创建删除 / 应用配置与权限 / 编辑器状态 / 运行预览 / 运行日志与 logcat（#92）、项目创建 / 克隆 / 图标设置 / 运行参数 / runId 日志（#93）、`project_run` 预览后自动关闭（#94）
- MCP 新增只读 API 浏览器（34→38）：`api_class` / `api_framework` / `api_lua_source` / `api_theme_schema`，支持框架别名、项目 libs/*.dex 查询、内置 Lua 源码检索与主题字段说明（#95）
- `project_create` / `project_clone` 成功后自动刷新主页工程列表（`McpActivityTracker` + `ProjectListRefresh.refreshHome()`）（#96）
- IDE 内置 `antlr4-runtime-4.9.1`，修复预览中 SoraEditor HTML 分析器因缺少 `org.antlr.v4.runtime` 导致的 `NoClassDefFoundError` 崩溃（#97）
- 打包新增“页面安全校验”（默认开启，依赖“加密Lua”）：仅对 `assets/pages/<page>/main.lua` 注入 pcall 包名校验，脱离本应用时 `finish` / `os.exit`（#98–#100、#104）
- “关于”页项目地址改为打开系统浏览器并更换为地球图标（#101）
- 修复 IDE 预览 `FusionActivity` 重载时 `No instantiated fragment` 崩溃：manifest 增加 `uiMode`，`onCreate` 忽略 `savedInstanceState`（#102）
- 打包新增“Lua转SO”设置（默认关闭）：`assets` 下递归所有 `.lua` 转为独立 `libLuaPackElf*.so` 并替换为 66 字节 `require` stub；内置 arm64 loader 模板（#103–#105）
- 修复打开工程编辑页切换深浅色后页面卡死：`EditorActivity` 的 configChanges 增加 `uiMode`，不再重建（#106）
- 清理 AndroidManifest lint 红报：相机 `uses-feature required=false`、`tools:targetApi="p"`、补充 `xmlns:tools`（#107）
- 代码编辑器新增“编辑器配色”：浅色 / 深色两套方案分开保存，24 个色槽、实时预览、重置、JSON 导入导出；使用 IDE 自带颜色选择器（#108–#109）
- 工具页“项目修复”卡片改为“DEX仓库”：内置 `assets/dexmod.zip`（27 个 DEX），选择工程后多选添加到 `libs`，支持覆盖确认与结果统计（#110）
- 打包改用 apksig 的 `ProjectApkSigner`（v1 + v2 签名），修复旧签名器按字符数写 UTF-8 ZIP 名称长度导致中文文件名打包损坏的问题（#111）
- IDE 调试器 `print` 保留调试控制台输出并同时弹 Toast；`error` / `assert` 逻辑不变（#112）
- 新建页面支持中文名称：移除 ASCII 输入限制，名称校验允许 Unicode 字母 / 数字 / 下划线 / 短横线（#113）
- LuaToSo 的 .so payload 改为 libluajava 0x1a 二进制 Lua 字节码（编译后校验头字节），加密开 / 关均正常加载（#114）
- “我的 → 教学手册”重定向到 Lua 教学手册（`LuaManualActivity`）；新增 `PatchMineManualRedirect`（#115）
- 工具页新增独立“代码编辑器”：代码片段 BottomSheet（9 类 111 条）、42 键横向符号条（粘贴固定）、选区蓝色高亮与上下文操作、SAF 读取 / 保存、草稿；运行时使用内部 workspace 并自动装载 DEX 仓库 27 个 DEX（#116–#118）
- 修复项目代码编辑器“转到 → 函数”不完整显示中文函数名：`editor.lua` 扫描字符集加入 UTF-8 字节与 `:`（#119）
- 工具代码编辑器运行环境自动加载基础库：内部 `main.lua` 前置 `require "import"`，直接可用 `import` / `loadlayout` / `loadbitmap` / `task` 等（#120）
- 工具代码编辑器“导入分析”改为真正分析待导入 Java 类：Lua 感知扫描 + Android API / DEX 仓库索引，后台分析 + 多选导入 / 复制（#121）
- Lua 教学手册条目改为打开独立代码编辑器测试：载入条目正文到 `manual_test.lua` 隔离草稿，普通 `draft.lua` 不受影响（#122）
- IDE 与模板 targetSdk 28 → 34（compileSdk 35、minSdk 23），versionCode 28 / versionName 2.0.1；适配 ImportActivity `exported`、MCP 前台服务 `specialUse`、`permission-group`（#123）
- 修复 targetSdk 34 后项目 libs 下 DEX 无法加载：`DexReadOnlyCompat` 复制为内部只读副本（IDE + 模板）（#124）
- 图标仓库改为“本地图标 / 网络图标”：本地 972 个 / 16 分类，网络 iconfont.cn 搜索分页；支持保存相册 / 导出 SVG / 分享 / 制作图标（#125）
- 系统手势提示线 / 导航栏背景随页面与主题明暗适配（#126）
- 修复 targetSdk 34 下 `测试` 工程隐藏 API 构造报错：改用公开 `getIdentifier("status_bar_height", ...)`（#127）
- 恢复 targetSdk 34 下 `luajava.bindClass` / `new` / `override`：内置 hiddenapibypass 6.2 + `HiddenApiCompat`；`DexMaker` 生成 jar 置只读（#128）
- MCP 新增 10 个工具（38 → 48）：`icon_search` 本地 / 网络 + `icon_import`；`code_editor_*` 5 个；`lua_manual_*` 4 个（#129）
- MCP 精简 8 个低价值工具（48 → 40）：`html_write` / `project_image_list` / `project_validate` / `runtime_log_clear` / `code_editor_save` / `api_framework` / `topbar_menu_list` / `tab_list`（#130）
- IDE 启动图 Splash 跟随深浅色主题（浅色 #FAFAFA / 深色 #1B1B1B）（#131）
- 模板 `WelcomeActivity` 移除 `isTaskRoot()` early-finish 分支，修复部分 ROM 系统设置入口白屏（#132）
- DEX 迁移升级为 DexMerger 合并后迁移：多个 libs dex 合并为 `classes2.dex`，模板 `classes.dex` 不变；重复类 / 64K 超限回退逐个迁移（#133）
- 工具页新增“备份源码”：多选 / 全选工程 → 每工程独立 .fap + 外层 ZIP，经 SAF 保存到 Download（#134–#135）
- 修复 Android 14+/17 权限桥接动态广播缺导出标志的 SecurityException：`ReceiverCompat` + `PatchPermissionReceiverFlags`（#136）
- 修复 targetSdk 34 存储权限无法授予：Android 11+ 改申请“所有文件访问权限”（MANAGE_EXTERNAL_STORAGE），`StorageAccessCompat` + `PatchStorageAccess`；同时替换启动与“导入源码”两处旧门禁（#137–#138）
- MCP：`code_editor_run` 支持 `close_after_ms`（默认 3000）自动关闭预览；`file_write` / `file_patch` 写入前先退出项目编辑页回主页，避免旧编辑器 autosave 覆盖（#139）
- 修复 targetSdk 34 后 IDE 打包 APK 在 Android 16 安装报 -124：模板注入保留原 STORED 条目，新增 `ApkAligner` 将打包产物 `resources.arsc` 重写为 STORED 并加 0xD935 alignment=4 padding 实现 4 字节对齐，`ProjectApkSigner` 对齐后再签名并 `setAlignmentPreserved(true)`；versionCode 30 / versionName 2.0.2.fix（#140）
- 清单权限编辑改为完整 `AndroidManifest.xml` 预设（Mainfest预设）：新模板带 minSdk 23 / targetSdk 34 与完整组件，旧 `permission.xml` 自动迁移；权限词典插入 `uses-permission`；打包用 ARSCLib 1.4.0 将清单编译为二进制根清单，修改 package / version / label 等进入最终 APK；MCP `permission_*` 同步改为读写清单（#141）
- Mainfest预设格式化优化：属性逐行排列、保留分组空行、短叶子节点单行、80 列控制，重复格式化幂等（#142）
- Mainfest预设底部 XML 符号栏：单行 18 键（可左右滑动，`() [] {}` 成对插入，插入仍触发实时校验）（#143）
- 新增“设置 → 构建 → APK优化”（默认关闭）：开启后图片 / 音频 / 视频 / 字体等媒体条目以 ZIP STORED 并 4096 字节对齐打包，`ApkAligner` 新重载与 `ApkPerformanceOptimizer` 接入签名前流程（#144）
- versionCode 31 / versionName 2.0.3；新增 `PatchPackagingManifestPreset` ASM 补丁（累计 28 个）与 `ARSCLib-1.4.0.jar`
- 项目“清单”新增“签名密钥”：默认签名（IDE 内置 V1 + V2）或项目专属 JKS（纯 Java 解析 JKS / PKCS12 回退，7 种 V1/V2/V3 方案）；配置与密钥保存在项目 `.signing/` 且不进打包 assets，重新导入工程仍可签名；versionCode 32 / versionName 2.0.4；新增 `PatchProjectSigningFeature`（累计 29 个）（#145）
- 源码备份 .fap 根目录直接为工程内部文件（不再套工程名层）；新增“还原已备份源码”（SAF 选择备份 ZIP / .fap，冲突确认覆盖，兼容旧备份，zip-slip 防护与失败回滚）；LuaToSo 采集范围增加已添加模块 `lua/<module>/…` 的文件；打包无条件删除模块根目录 `config.json` / `README.md`；移除旧“优化打包”（optimize_apk，历史 pref 也强制 false），保留“APK优化”；versionCode 33 / versionName 2.0.5（#146）
- 用新 lib.zip 替换 IDE 与模板 jniLibs：新增 armeabi-v7a，每个 ABI 14 个 .so（共 28 个）；移除 libluv / libtcc / libthreads / libyaml；abiFilters 增加 armeabi-v7a（#147）
- Lua转SO 兼容两套 native lib：同一份 Lua 字节码同时生成 arm64-v8a ELF64 与 armeabi-v7a ELF32 loader `.so`（同名模块、各自放在 `lib/<abi>/`），require stub 不变；新增 `loader-armeabi-v7a.so`（5,264 字节），ELF 检查支持 ELF64/AArch64 与 ELF32/ARM；arm64 与强制 `--abi armeabi-v7a` 的 32 位进程均实机跑通；versionCode 34 / versionName 2.0.5.fix（#148）
- 代码编辑器溢出菜单 Search / Goto 输入框文字与 hint 适配日夜主题；清单页保存应用名 / 包名 / 版本名 / 版本代码时 `ProjectManifestSync` 原地同步 `AndroidManifest.xml`（保留注释 / 权限 / CRLF，同步 label 与包名前缀 authorities），MCP `app_config_update` 同样同步；versionCode 35 / versionName 2.0.6；新增 `PatchAppConfigManifestSync`（累计 31 个）（#149）
- 修复切换夜间 / 日间主题后主页 FAB 无反应（适配器写回 restored fragment 并更新 `MainActivity.j`）；清单改版本名回主页后列表不刷新（`d.v()` 写回 app.json 后 `ProjectListRefresh.refreshHome()`，MCP 同步刷新）；代码编辑器新增持久化“自动换行”（默认关闭，`code_editor_word_wrap`）（#150）
- 按两份崩溃报告修复编辑器恢复：`LuaEditorFragmentEditor.restoreSelectedFileBean()` 恢复多 tab 选中 FileBean 并保护 onStop / o0 / action_run 空值；新增 `ViewConfigRestoreGuard` 与 `ProjectPageStateBridge` + `PatchEditorRestoreGuard` 修复恢复期空 ViewConfig / 空 WebViewBean / j0 参数丢失 / 标题空 ActionBar 整条恢复链，进程死亡后 EditorActivity 完整恢复；新增 VIBRATE 权限；versionCode 36 / versionName 2.0.7（#151）
- IDE 文件浏览器删除 `.lua`/`.aly` 改为明确确认框（`DeleteFileConfirmText`：文件名 + 绝对路径 + 删除后无法恢复，按钮“删除”），不再弹算术验证码（`PatchDeleteFileConfirm`）；MCP 新增 `file_delete`（41 工具）只删项目内单个文件，退出 EditorActivity 后执行并刷新主页；`leaveEditorForAiEdit` 放宽为 Editor 销毁后 resumed 任意非 Editor IDE 页面即成功；versionCode 37 / versionName 2.0.8（#152）
- 修复 FusionActivity 销毁时 LuaState 为 null 导致 `core.h.k` NPE：新增 `LuaStateGcGuard`（gcIfPresent / gcGcableIfPresent 空值与异常保护）+ `PatchLuaDestroyGuard` 等长替换 h.k 中 LuaState.gc / LuaGcable.gc 调用（#153）
- 工具 → 代码编辑器：选区上下文操作栏最前新增“复制选中代码”，原样复制选区（不扩展整行、不改文本 / 选区、不收起操作栏）；`code_editor_copy_selection` / `code_editor_sel_copy_selection`（#154，原先误做的整行版已更正替换）
- MCP 服务设置新增“打开软件时自动启动”开关（默认关闭，`mcp_settings` 的 `auto_start`）；新增 `McpAutoStart` 在应用进入前台且服务未运行时自动启动、失败回滚 enabled；`McpPrefs` / `McpSettingsActivity` / `McpActivityTracker` 接入（#155）
- 编辑器配色支持按缩进层级自定义缩进线颜色（新增 8 个色槽 110–117，浅 / 深默认 8 色，按层级循环；`LuaCodeEditor` / `LuaEditor` / `PermissionEditorActivity` / `EditorColorPreview` 接入）；最终按需求改为可选：每套配色独立“启用彩色缩进线”开关（默认关闭、使用原版灰色；开启才显示并渲染 8 色槽），JSON 导入导出兼容旧数据；versionCode 39 / versionName 2.1.0（#156–#157）
- 模板新增同款 ErrorActivity 崩溃报告页：未捕获异常先同步存盘 `crash-*.log`（仅手机 / 崩溃信息与异常栈，不含线程 / PID），在独立 `:crash` 进程展示（复制日志 / 重启应用）；`CrashLogger.init` 安装 `RuntimeCrashHandler`；模板清单与 `pm/AndroidManifest.xml` 预设加入该 Activity，`ProjectManifestPackager.ensureCrashActivity` 为旧项目编译副本自动补声明；项目编辑器光标先改亮青 3dp 常显（#158）
- 按反馈最终调整：项目编辑器光标改 **白色 2dp 500ms 闪烁**（浅色深蓝），`LuaEditorFragmentEditor.onResume` 调用 `requestEditorFocus()` 进入代码页自动聚焦立即显示；Tools 独立编辑器 1.5dp 蓝色闪烁不变；versionCode 40 / versionName 2.1.1（#159）
- 长中文项目（雷霆插件 / 1912 字节 main.lua）“疑卡死”：r30 的同步 `requestEditorFocus` + sora MoveCursorAnimator 回归点改为 `requestEditorFocusWhenReady()`（`post` 延后、attached&&shown 才聚焦、去重）；项目编辑器 `setCursorAnimationEnabled(false)` 去掉移动动画，保留白色 2dp / 500ms CursorBlink（#160）
- Android 17 项目代码页标题栏消失：`activity_editor.xml` 的 Toolbar `layout_scrollFlags` 由 `enterAlways|scroll|snap` 改为 `noScroll`，滚动代码不再折叠标题栏；Android 17 真机实测修复并保留 14 个项目（#161）
- 补完项目编辑器下方大块空白：项目编辑器 `setVerticalExtraSpaceFactor(0f)` 关闭 sora 末尾额外半屏滚动区（Tools 分支 0.5f），`fragment_lua_editor.xml` 移除根布局多余 `paddingBottom`；实测编辑区高度 +210px、快捷栏贴底；versionCode 41 / versionName 2.1.2（#162）
- 模板 `loadlayout.lua` 高频属性解析加单 state 有界缓存（checkedValueCache 仅缓存已解析字面量、identifierCache、attributeCache、setterNameCache）；16 View × 40 次微基准 183.0 → 154.5ms（+15.6%）（#163）
- 模板新增 `net.fusionapp.core.PageEntryActivity` 透明转发 Activity：按 `android:name="net.fusionapp.page_name"` metadata 映射 `pages/<页面>/main.lua`，填 `project_key` / `page_name_key` 无动画启动 FusionActivity；首次直启自动解包资源；模板 / 新项目 preset 加入该 Activity，`ProjectManifestPackager.ensurePageEntryActivity` 于 `application` 起始处为旧项目编译副本注入（#164）
- 清单编辑页新增“加 ACTIVITY”按钮：最终为弹窗（`dialog_add_activity.xml`），两输入框初始为空；输入 Activity 名字 + pages 下页面目录，校验空值 / 名字字符 / 单级页面 / 同名冲突并规范化 `.Name` + label，`PermissionXml.insertActivityAlias` 只插入普通 `activity-alias` 模板（name / targetActivity=PageEntryActivity / label / meta-data page_name；不补 exported、不补 intent-filter、不自动连号），保存后生效；新项目 `pm/AndroidManifest.xml` 增加注释示例；修复 `gradle.properties` 中文注释乱码（#165–#169）
- versionCode 42 / versionName 2.1.3；Java 源码 341、ASM 补丁 34 不变
- 新增 `assets/manual/ide_manual.html`（44,546 字节离线单文件 IDE 教学手册：10 章 / 30 搜索块 / 目录 / 搜索 / 进度 / 回顶 / 深浅色）；重写 `LuaManualActivity`（Toolbar + WebView，仅加载本地手册 URL，按 IDE 夜间模式切 theme，返回 / 状态保存 / onDestroy 清理）；原 LuaManualRepository 与 MCP `lua_manual_*` 保留（#170）
- IDE 项目 Lua 编辑器补全新增 `LOADLAYOUT_ATTRS`（102 个 loadlayout 属性词，含中文说明）；仅在 Lua 表构造 `{...}` 内（排除字符串 / 行注释里的花括号）注入，去重与原有优先级保持（#171）
- versionCode 43 / versionName 2.1.4；Java 源码 341、ASM 补丁 34 不变
- 一键加 Activity 的 `android:label` 改为当前工程软件名（`PermissionXml.projectAppName` 读 `app.json name`，缺省目录名）；新项目 preset 用 `{{APP_NAME}}`，手册同步（#172）
- 尝试给 loadlayout 属性键加专用语法色（#173），按用户纠正整轮撤掉；最终仅给 `LuaAnalyzeManager.isKeyword` 补 `continue`（与 if/then/end 同橙色加粗），102 个补全词保留（#174）
- 打包新增“配置Base64加密”：app `ConfigJsonBase64.encodeBuildAssets` 在 build_temp 副本把 control/view.json 原始字节 Base64（仅 JSON、幂等、原字节往返）；template `ConfigJsonBase64` 在 FusionActivity 创建前解码到私有运行目录（普通 JSON 跳过）；开关默认 false；实测开 / 关 APK 与冷启动正常（#175）
- 代码页文件区改文件树：新增 `ProjectFileTreeController` / `ProjectFileTreeDialog`、底部弹窗 + 左右 Drawer 文件树，支持新建文件 / 文件夹、重命名、复制路径、删除 / 当前文件安全切换；位置改为 IDE 设置“文件树显示方式”（original / left / right，默认 original），菜单去掉临时项；点根 AndroidManifest.xml 跳 PermissionEditorActivity 预设页；旧 `d.b.n` 不再走（#176–#178）
- 构建设置改为每工程独立 `.build/build_config.json`（8 个开关，首次从旧全局播种）；`ProjectBuildConfig` 快照供各 pass，移除全局“构建”分类；新增 `ProjectBuildUi` / `ProjectBuildEvents` + `PatchProjectBuildUi`（累计 35 个 ASM 补丁）实现打包配置 BottomSheet → 实时日志 BottomSheet（后台运行 / 完成安装），`.build` 不进入 APK（#179）
- 性能排查：simpleperf / gfxinfo 显示切页主因 Fragment 整页重建 inflate；侧栏文件树延迟初始化、p0 保存状态去重、slide 动画 200→120ms；卡顿未彻底消除、未重构切页架构（#180）
- `Material3Switch` 自绘胶囊开关统一打包配置 / 设置 / MCP / 颜色页 / 图标设计器 / 项目属性等；动态开关行改 wrap_content 修复夜间开关被压扁；预览运行时 `list_item_drawer_switch` 与 ViewShader 恢复原 SwitchCompat（#181–#183 #185）
- 签名配置页按参考图重做（Material 圆角卡片、默认 / JKS 双选、统一 7 项方案选择、固定保存按钮）；`ProjectApkSigner` 默认签名也按所选 scheme 真签，实测 V1+V2+V3 与 V1+V3；`ProjectBuildUi` 签名摘要跟随（#184）
- 修复打包配置下滑到底后反向上滑直接关闭：`build_config_scroll` 改 `NestedScrollView`（移除会 NPE 的 nestedScrollingEnabled 属性），到底后回滑由内容消费（#186）
- versionCode 44 / versionName 2.1.5；Java 源码 348、ASM 补丁 35；新增 `ConfigJsonBase64` 等模板类、模板单 dex 5,640,412 字节
- 切页架构重构：新增 `EditorTabs`（WeakHashMap 按 Activity 缓存代码 / 各页面 / 清单 / 主题 / 模块 fragment；add + hide/show，STARTED/RESUMED 生命周期，保存 / 恢复 ActionBar 标题，onDestroy clear，代码别名转发到 live）；`EditorColorStore.REVISION` 避免切回时重复应用配色；`PatchEditorTabs` 改 EditorActivity `u` / `x` / `onDestroy`（累计 36 个 ASM 补丁），暖切掉帧显著下降（#187）
- 新增独立“应用与主题 Base64 加密”：`ProjectBuildConfig.appThemeJsonBase64` + `ConfigJsonBase64.encodeProjectBuildAssets` 编码 app.json / theme 递归 *.json；模板 `ConfigJsonBase64` 扩展解码并在 Application 绑定阶段经 `readAssetText` 内存解码；`patch_template_project_json.py` 修改 engine `a.a.a.b.a.H(Context,String)` 并更新 `template/engine/classes.dex`（5,712,588B）；旧 control/view 开关保持独立（#188）
- 文件树：每个文件夹长按 / 菜单及根标题长按新增“导入文件”，ACTION_OPEN_DOCUMENT 单选 / 多选，`ProjectFileImporter` 后台流式复制、临时文件原子改名、同名自动 `name (1).ext`、失败清理；三入口统一隐藏 `.build`；新增 `lua/modules/class.lua`（#189）
- `app.json` 禁编辑（树点选 / q0 / p0 / autoSaveTick / LuaEditor.d1 多层拦截）；新增 `CodeFormatter`（JSON 2 空格保键序 / 重复键 / 原始转义；HTML 容错缩进、script/style/pre/textarea 原样、幂等）与 `JsonTreeDialog`（只读树形可视化，按 .json 显示菜单）；说明手册同步（#190）
- Lua 补全 `WeightedCompletionItem` 权重：Lua 内置函数置顶（pairs / pcall / print 等），选内置调用函数 `commitText=label+"()"` 且 performCompletion 将光标移到括号中间；Lua 内置列表 29 项（#191）
- 快捷功能栏自定义：`QuickFunctionBarStore`（独立 SharedPreferences `quick_function_bar` items_v1；默认 27 项；空数组表示删光）、`EditQuickFunctionBarActivity`（列表 / 新增 / 编辑 / 删除二次确认 / ≡ 拖动排序 / 恢复默认）、`EditQuickFunctionBarPreference` 设置入口、LuaEditorFragmentEditor 即时重载；最终字体：管理页预览 16sp / 标题 14sp / 副标题 11sp / 手柄 20sp，实际底部栏 15sp；新增项 `add(0,value)` 置顶（#192–#194）
- versionCode 45 / versionName 2.1.6；Java 源码 355；模板单 dex 5,641,188 字节（5,207 类 / 44,339 method refs / 36,928 field refs）；模板 APK 4,960,071 字节
- print 控制台捕获修复：`DebugConsole.dispatch` 主线程安全投递异步日志；新增 `print_toast` 设置默认开；恢复独立工具页 `CodeManualActivity`（1254 条 code.zip 手册），我的教学手册仍 IDE HTML；快捷栏管理页对齐 IDE 暗色 header（#195）
- 打包成功日志新增“分享 APK”按钮（最终“分享”，三按钮等宽）；新增 `EditorTypographyStore` / `EditorTypographyPreference`（字号 10–32 默认 15sp、行距 0.8–2.0 默认 1x、自动换行不断词默认开）并应用到 LuaEditor / onResume；新增 GitHub 更新（`GitHubUpdateClient` / `AppUpdateCenter` / `UpdateDialog` / `UpdateDownloader` / `UpdatePreferences` / `UpdateInfo`）：检查 releases、跳过 tag、进度 / 暂停 / 继续 / Range 断点续传 / sha256 / 安装；`check_updates` 默认开（#196 #199）
- 快捷功能栏 v2 分组：默认组常驻、最多 20 组 / 组名 24 字 / 每组 200 项 / 标题 64 字；新组最左并当前、初始深拷贝默认组配置；当前组 JSON 导入导出（`fusionapp-quickbar-group` v2 单组格式，兼容旧全量）、恢复默认只重置当前组；`QuickFunctionActions` 短按 / 长按动作执行器（#197–#198）
- 打包日志滚动修复：`build_log_scroll` 改 `NestedScrollView`，`build_log_text` 移除 textIsSelectable，`renderLog` / `isLogAtBottom` 仅在底部跟随新日志（#200）
- Baseline Profile：接入 `androidx.baselineprofile` 1.4.1 + `profileinstaller` 1.4.1；新增 `:baselineprofile` / `:templatebaselineprofile`（真机生成）；app / template 注册 `src/main/generated/baselineProfiles` 并提交 profile 规则；template build 把 engine dex 加入规则解析、在 nonMinifiedRelease 注回 engine + profileinstaller 运行时；成品 APK / 模板内嵌 baseline.prof / .profm；debug 附 dexopt profile（本地工程记录未编号）
- versionCode 46 / versionName 2.1.7；Java 源码 366、ASM 补丁 36 不变；模板单 dex 5,713,568 字节 / 5,273 类 / 44,712 method refs / 37,119 field refs；模板 APK 4,993,273 字节
- Baseline Profile 正式记录（#201）：`:baselineprofile` / `:templatebaselineprofile` 的 Java 测试用 `BaselineProfileRule` 在 Android 15 真机采集冷启动并含 startup profile；`CompileArtProfileTask.dexFolders` 加入 engineDex（否则约 737 条引擎启动规则丢失），`injectEngineDex` 合并 profileinstaller / startup-runtime / concurrent-futures / listenablefuture / tracing 与 runtime R 类并启用 desugar；debug 手动把 `compileDebugArtProfile` 产出的 baseline.prof/profm 放入 `app/src/debug/assets/dexopt`（9,711/1,844B）；测试工具卸载重装曾清空设备测试数据，已尽量恢复（用户确认是测试数据），生成的规则不得当运行时代码
- MCP 入口移到工具区卡片（我的列表第 7 项移除，剩原 6 项）；设置 13 项加功能图标（`ic_setting_*` 6 个新矢量）；#202
- 新增 `IdeEdgeToEdge`（IDE 页面透明导航栏、状态 / 导航图标按 uiMode 明暗；非主页只加顶部 inset，背景绘到手势区；主页 BottomBar 背景铺到物理底且仅 nav 自身 paddingBottom 避让）；Manifest预设 DrawerLayout 顶部 inset 修复标题被状态栏盖住、底部符号栏 / 状态行避让手势线；项目代码页快捷栏、工具代码编辑器符号栏 / IME inset；BottomSheet（打包配置 / 日志）导航区同色底衬（#202–#205 #207–#209 #214）
- 文件树抽屉根布局改 `GestureSafeDrawerLayout`：侧栏关闭时不让边缘 / 滚动条拖动拉出（打开后仍可遮罩 / 滑动关闭），按钮 `openDrawer` 打开左 / 右侧栏保持（#206）
- Manifest 权限侧栏紧凑（44dp 圆卡 / 24dp 图标 / 15sp 标题 / 12sp 摘要）+ 点击添加绿色勾选、再次点击移除需确认；权限词典加“全部权限 / 已添加”双标签（保留搜索）；溢出菜单新增撤销 / 重做 / 搜索替换 / 校验清单 / 自动换行 / 收起展开符号栏 / 重置为默认模板（不自动保存）；字号 / 行距 / 换行 / 缩进线与项目编辑器共用；CacheTimePreference 行尾当前值；XML 参考线连续（空行取上下最近非空行较小缩进）；Manifest 溢出菜单缩放 + 淡入淡出动画（仅本页）（#210–#212 #217–#218）
- `DexMigration` 重写：整体合并失败后按顺序逐个尝试并入，跳过不兼容 / 损坏 DEX 并记日志，其余仍合并；正式产物用原始 Dex 子集再合并确保一致，未并入 DEX 仍逐个迁移不丢（#213）
- 主页 BottomBar 实验青灰胶囊样式（#215）按反馈整轮撤销，恢复原图标 / 配色 / 选中态并把栏高 56dp→64dp（#216）
- 主页项目卡片改 `SoftPressRippleDrawable` 触点柔和光晕 + `project_card_press` 轻微缩放（不再整卡变灰）；新增 `FastLongPressProjectCardView` 提前长按判定（max(200ms, longPressTimeout×0.55)，仅项目卡片）弹出原删除 / 导出菜单（#219 #221）
- 首屏：`DeferredLoadViewPager` 首次 setAdapter 延迟到首帧 preDraw 后，期间显示 ProgressBar 占位；首屏显示耗时与最慢帧下降（janky 略增），页签与标题逻辑未改（#220）
- versionCode 47 / versionName 2.1.8；Java 源码 372、ASM 补丁 36 不变；模板未改（5,713,568 字节 / 5,273 类 / 44,712 method refs / 37,119 field refs / APK 4,993,273）；APK baseline.prof 6,316B / .profm 200B
- DEX 重新划分（#222 #225 #226）：新增 `DexRepartitioner`（纯 Java，smali-dexlib2 3.0.9 DexPool intern，mark / hasOverflowed(65536) / reset 回滚再开新池；最高 DEX 版本；重复类保留先出现；类超限 / 读写失败放弃保留原 DEX；`.dex_repartition_tmp` 原子替换失败恢复）与 `DexRepartition`；`ProjectBuildConfig.dex_repartition` 默认 false；ProjectBuildUi 在 DEX 迁移下新增开关与摘要；最终语义：必须先开启 DEX 迁移（关闭迁移同时清除重新划分），执行顺序为旧 DEX 迁移 → 重新划分，输入 = 根 classes*.dex（含模板）+ assets/libs/*.dex，成功替换根并删除已并入 libs DEX，仅 1 个 DEX 时跳过并记日志；新增读取 / 写出进度与耗时日志；app/libs 新增 smali-dexlib2-3.0.9.jar（1,194,123B）+ guava-31.1-android.jar（2,785,359B）并排除重复 listenablefuture（#222 #224–#226）
- 页签指示器修复（#223–#224）：新增 `EditorTabIndicator.onTabs(activity,tabs)`（只接受当前可见页签且标题匹配的发射，隐藏页签过期标题忽略；按当前页签重建 IndicatorController 并恢复当前子页 / 文件高亮，WeakHashMap 每 pager 只注册一次翻页监听）；`EditorTabs.show` 先设 current 再 commit，提交后 sync；`LuaEditorFragmentEditor.indicatorTabs()`；`PatchEditorTabs` 增加替换 `EditorActivity.w(String[])` → `EditorTabIndicator.onTabs(this,tabs)`，重建 fusionapp-libs.jar（10,952,455B 原始 → strip 后 10,787,383B）；javap + Android15 真机项目页 / 代码页 / 子页 / 主题多次往返验证指示器正确
- versionCode 48 / versionName 2.1.9；Java 源码 375、ASM 补丁 36 不变；模板未改；APK baseline.prof 6,316B / .profm 200B；APK 体积 25,851,799B（含 guava / smali-dexlib2 依赖，dex 布局重排）
- 修复更新弹窗反向滑动关闭（#227）：仅 `dialog_app_update.xml`：`update_changelog_scroll` ScrollView → `androidx.core.widget.NestedScrollView`；`update_changelog` TextView 移除 `android:textIsSelectable="true"`（同 #200 打包日志）；Debug 构建 3m15s，Android15 真机注入 debug_update_version_code=1 触发 r38 更新弹窗，滑到底反向滑动弹窗保持并滚回内容；测后恢复 prefs / 清理临时文件
- 取消按钮统一中文（#228）：9 个 Java 文件 22 处 `android.R.string.cancel` → `R.string.cancel`（DexRepositoryActivity / CodeEditorActivity / McpSettingsActivity / EditQuickFunctionBarActivity / PermissionEditorActivity / EditorColorActivity / EditorTypographyPreference / ProjectFileTreeController / LuaEditorFragmentEditor）；`dialog_base.xml` negative_btn、styles Preference.DialogPreference negativeButtonText → `@string/cancel`；app/template strings `mtrl_picker_cancel` 固定「取消」；仅 Debug 构建，未真机
- APK 输出文件夹（#229–#231）：新增 `ApkOutputFolder`（SharedPreferences `apk_output_folder_uri` tree URI / 持久授权校验 / export 复制 APK 同名覆盖 / defaultOutputDir 外部 files/release）、`ApkOutputFolderPickerActivity`（透明、exported=false、已注册、ACTION_OPEN_DOCUMENT_TREE，API26+ EXTRA_INITIAL_URI）、`ApkOutputFolderPreference`（默认 / 当前摘要、点按选目录或弹重新选择 / 恢复默认 / 取消）、`ic_setting_folder_24`；root_preferences 新增“构建”分类 / APK 输出文件夹；ProjectBuildUi.onBuilderSucceeded 导出并追加日志（未设置返回 null）；Android15 真机 Documents 目录复制验证成功
- 项目置顶（#231）：新增 `ProjectPin`（home_pinned_project_paths JSON 数组，最新置顶在前，自动剔除不存在目录；decorateMenuLabels / handleMenu / applyOrder）+ `PatchProjectPin`（ProjectFragment.w 追加菜单标签、$d.onMenuItemSelected 调 handleMenu、$b.a(List) 调 applyOrder），重载 `project.f.a()` 后置顶项按置顶列表移到最前、其余保持原相对顺序并更新同一 list + LiveData；原删除 / 导出保留；真机置顶 / 取消 / 重启验证通过
- versionCode 49 / versionName 2.1.10；Java 源码 379、ASM 补丁 37（新增 PatchProjectPin）；模板 strings 调整但 APK 4,993,273 / dex 5,713,568 字节统计未变；APK baseline.prof 6,316B / .profm 200B，体积 25,859,137B
- 编辑器选择交互（#232）：`LuaCodeEditor.dispatchTouchEvent` 记录 ACTION_DOWN 命中非空选区的快照；ACTION_UP 若 super 把选区收为光标则用 `setSelectionRegion` 恢复并 `showSoftInput`（多指 / 滑动 / 长按 / 选区已变则放弃）；真机选中后点内部保持并弹输入法、点外部按原行为
- 格式化提示（#233）：`LuaEditor.P()` 格式化成功后 Toast「已格式化」（无变化也提示；JSON 失败仍报 JSON 错误、formatter null 不提示）；真机验证
- 置顶样式（#234–#236 #239）：卡片更浅置顶底色（日间 239→247→255、夜间 32→40→48），右上角黄色圆点几经调整最终改蓝色“置顶”文字（日间 #4477e0 / 夜间 #8ab4f8）；`ProjectPin.decorateCard` 控制 badge / 背景；取消置顶 / 置顶确认（#240 #258）
- PageGuard fail-closed（#237）：`ProjectPageGuard.injectFile` 改为默认 false，pcall 读取包名相等才 true，否则 finish / os.exit / error；真机正常包名可运行、改包名页面被拦截（进程退出）
- 内联搜索（#238）：不再用 ActionMode，LuaEditor 内 48dp 内联搜索 / 跳转条（主题配色、滚动位置保存恢复）；修复工具栏上方白色空条，#241 清理废弃 SearchAction/GotoAction
- 设置与打包增强（#240–#241）：settings 包 ThemeModePreference（night_mode_key 1/0/-1 跟随系统）/ SettingsSearchPreference（窗口焦点回调后滚动定位）/ ResetSettingsPreference（从 PreferenceScreen 收集 key，保留置顶、快捷栏、回收站位置等）；SettingsToolbarCompat 修复重建 toolbar null；MineNightModeSync 让“我的”开关随设置同步；DEX 迁移在重新划分开启时只移动 DEX 不合并；打包进度条 / 保存并分享日志 / 输出前“正在输出…”日志；`tools/PATCHES.md`、`tools/host-tests/` 6 文件（ProjectPinOrder / PageGuardScript / ProjectBuildConfig / SingleDexSkip / LibsRepartition + runner）
- 全量 jar 源码化（#242–#250）：37→0 个活动 ASM 补丁；新增源码涵盖设置页 / Mine / 新建工程 / ProjectFragment / adapter / LuaDexLoader / RSASecurity / 权限 Receiver / project.b / g / ProjectBuilder / LuaInvocationHandler / EditorActivity / 默认包 d / FusionActivity / d.b.n / DexMaker / AgentWeb o/v0 / FusionUiCoreManger / about / SSL m / core.h / EditorRestoreGuard / MainActivity（含旧 24 个内部类）；compiled-classes 最终 512 个类；jar 10,184 条目 / 10,757,866 字节（MainActivity 不在 jar）；Debug 构建 + 主机测试通过；期间未真机
- 真机回归修复（#251）：`j0.onCreate` 在 super 前读取 view.json 预填页面级 `e.c.c` 配置模型，修复进程恢复时子 Fragment 取空 ViewConfig；Android 15 真机 5 个属性页 Home→kill→恢复正常；.fap 有效 / 无效 / 重复导入与关于页冒烟通过
- 清理（#252–#253）：`tools/compiled-classes.txt` 移到受 Git 管理目录，清根 build（约 4.5GB）和真机测试工程残留；tools 86 文件→36 文件（删 39 退役 Patch、11 一次性脚本）；更新 rebuild_jar / strip 引用与 PATCHES.md（0 活动补丁）
- 打包日志自动滚动（#254）：ProjectBuildUi 加 `logFollowTail`、`logScrollingProgrammatically`、ScrollView + TextView 布局监听 / OnPreDraw 同步 `scrollTo` 贴底；仅用户真实滚动改跟随，上滑停在旧日志不被拉回，回底恢复；真机多轮日志验证
- 图标命名（#255–#256）：`material-icons.zip` 988 条目 / 972 文件全部 `.svg`（350,988B；仅文件名，内容仍栅格源）；项目选图 / `icon_import` / 固定图标输出统一 `.png`（旧 `.svg` / 无后缀兼容读取），`templates.zip` 43 条目 / 14 图片全 `.png`（v6），builtin fusionproject v7 / list.png；新增 FixedImageNames；g0 / StorageLoader 还原为源码；templates v6 清理旧目录避免无后缀残留
- private_app 按需创建（#257）：StorageLoader.getAppImagesDir / g0.b0 不再 mkdir，真正保存固定图标 / 抽屉头像 / 壁纸时才创建目录
- 回收站 / 左滑 / 确认框（#258–#261）：ProjectSwipeLayout + adapter Listener（左滑置顶 / 取消置顶 / 删除，解决外层 ViewPager 抢手势）；`RecycleBin`（默认 files/.recycle，时间戳目录，move / 恢复重名 `_restored`、永久删除）、`RecycleBinActivity`、设置项 `RecycleBinEntryPreference` / `RecycleBinLocationPreference`、SAF `RecycleBinFolderPickerActivity` / `RecycleBinFolder`（tree URI、迁移已有回收项、失败回滚、恢复默认）；Snackbar 撤销；主页菜单只留“导入源码”；`ConfirmDialog` + `dialog_confirm.xml` 居中胶囊确认（置顶 / 取消置顶蓝、删除 / 永久删除红）；左滑按钮蓝左圆角 / 删除鲜红 #f44336
- 图片查看（#262）：`ImageViewerActivity` + activity_image_viewer；文件树图片扩展名识别 png/jpg/jpeg/jpe/jfif/gif/webp/bmp/heic/heif；顶栏 #999999（文件名 / 修改时间 / 大小 / 像素尺寸 inJustDecodeBounds）、Glide centerInside（小图原尺寸、大图等比），白 / 黑 / 灰循环背景（导航栏同步），onSaveInstanceState 保存背景，无溢出菜单；IdeEdgeToEdge 之后 onResume post 恢复自定系统栏颜色；真机 PNG / JPG 验证
- 文件树隐藏配置（#263）：`ProjectFileTreeController.isHiddenProjectMetadata` 只在显示层隐藏根 app.json 及 pages/<page>/control.json / view.json；其它目录同名文件不误隐藏；磁盘文件保留；真机 ces / 3 工程验证
- versionCode 50 / versionName 2.1.11；Java 源码 428；compiled-classes.txt 512 类；ASM 补丁 0；jar 10,184 条目 / 10,757,866B；模板未改（4,993,273 / 5,713,568 / 5,273 / 44,712 / 37,119）；APK baseline.prof 6,316B / profm 200B；APK 25,915,052B
- 左滑接缝圆角（#264）：`ProjectSwipeLayout` 记录 `MaterialCardView` 原始 `ShapeAppearanceModel`，拖动 / 打开时右侧两角 0dp，完全合上恢复 16dp；`bg_project_action_pin` 去掉蓝色“置顶 / 取消置顶”左侧 12dp 圆角，红色“删除”保留右侧 12dp 圆角；Android 15 真机验证（r140_swipe2_zoom / r140_swipe3_zoom / r140_closed_zoom）
- 左滑操作区高度对齐（#265）：`onMeasure` 把整行 `contentHeight` 作为 actionsView 的 EXACTLY 高度传给 `measureChildWithMargins`（不再重复扣上下 margin）；真机测量卡片 / 蓝色 / 红色可见高度均 242px、y=298..539 对齐
- 按住卡片露出红色修复（#266）：新增 `syncActionsVisibility`，仅在 open 或 translationX < -0.5px 时显示操作区；ACTION_DOWN / updateDrag / onLayout / finishMove 统一校正；关闭后操作区隐藏、长按菜单正常（按住时红色是否仍出现需用户真机复测）
- 分组标题（#267）：`ProjectSectionDecoration`（RecyclerView.ItemDecoration）绘制“置顶 N / 全部 M”（N 为置顶数、M 为未置顶数），13sp sans-serif-medium、日间 #7a7a7a / 夜间 #9e9e9e、高 34dp；不插入假项目；`b.v()` 刷新时先 `ProjectPin.applyOrder` 再 `setProjects`；真机置顶 / 取消即时更新
- 清空回收站（#268）：`recycle_bin.xml` 菜单换成 `action_recycle_delete_all`“清空回收站”；空回收站 Toast；1 项复用 `confirmDeletePermanently`；多项用 ConfirmDialog 汇总确认后逐个 `deletePermanently` 并 Toast 成功 / 失败数；真机 2 项 / 1 项均验证
- IDE 预览防清空数据（#269）：新增 `core.IdePreviewGuard`，仅包名 net.fusionapp 启用；启动前扫描 .lua / .aly 拦截 pm clear / cmd package clear / clearApplicationUserData / deleteSharedPreferences / deleteDatabase 及带应用数据标记的递归 rm / 删除 API；运行时包装 os.execute / io.popen / os.remove / os.rename 拦截拼接命令与受保护路径；命中弹“IDE 预览已阻止”并列出规则，未初始化 Lua；真机静态 / 运行时 / 路径拦截通过
- 导入模块（#270）：`main.xml` 增加 `action_import_module`；MainActivity 复用 `d.b.n` 选择器（.fam / .zip / .module / 目录）并走 `ModuleImporter`；inspect 支持目录 / zip（zip-slip 校验、BOM、模块名校验），install 用 .import / .backup 临时目录失败回滚、支持多模块与同名覆盖；确认框含显示名 / 作者 / 版本 / 说明；真机导入 fa2_import_test 并在模块页可见
- versionCode 51 / versionName 2.1.12；Java 源码 431（新增 IdePreviewGuard / ModuleImporter / ProjectSectionDecoration）；模板未改（4,993,273 / 5,713,568 / 5,273 / 44,712 / 37,119）；APK baseline.prof 9,097B / profm 199B；APK 25,931,104B
- 左滑圆角（#271）：`ProjectSwipeLayout` 保留 `translationX` 左滑，`drawChild` 在 `translationX < -0.5px` 时用 `canvas.clipPath` + `Path.addRoundRect` 限制卡片绘制在原始左右边界（左侧 16dp 圆角、右侧直角）；`bg_project_action_delete` 右侧圆角 12dp → 16dp 与卡片一致；真机左滑 / 拖拽 / 收起 / 置顶与未置顶卡片验证，无 FATAL
- 签名密码 Keystore 加密（#272）：新增 `SigningSecretCipher`（Android Keystore AES-256-GCM、别名 fusionapp_signing_secret_v1、AAD fusionapp-signing-secrets-v1、128-bit tag）；`ProjectSigningConfig` version 1→2、secretCipher=android-keystore-aes-gcm-v1、storePassword / keyPassword 只写 enc:v1: 密文，旧明文读取自动迁移；签名页说明改为本机 Keystore 加密；真机 sigtest_tmp 验证迁移 / 解密回填 / JKS 校验 / 密文篡改失败，测试工程清理
- 签名页手势线与输入法（#273）：activity_signing_key 增加 signing_root / signing_scroll / signing_bottom_bar id；`SigningKeyActivity.installInsetHandling()` 底部保存栏监听 systemBars + ime insets，ScrollView OnLayoutChangeListener 触发 `scrollFocusedFieldIntoView()`；真机无键盘 / 键盘弹出 bounds 验证（MIUI 安全输入法黑屏改用 uiautomator），无 FATAL
- 备份 / 还原签名目录（#274）：`SourceBackup.zipDirectory` 跳过根 .signing；`SourceRestore.extractFap` 跳过 .signing 条目，restore 覆盖时先复制旧 .signing 到还原工程（copyTree，失败可回滚）；source_backup_hint 增加提示；真机 .fap 0 个 signing 条目、覆盖还原保留 .signing、旧备份忽略 .signing，无 FATAL
- 性能优化（#275–#276）：adapter.e stagedCount / setStagedCount；DeferredLoadViewPager 首屏只填第 1 页并在 ACTION_DOWN / setCurrentItem / setAdapter / onDetachedFromWindow 释放，onRestoreInstanceState skipStaging 防钳回第 0 页；loadlayout 模板 / 应用双份热路径 + 缓存（应用旧副本补齐）；EditorTabs accessOrder LRU 上限 6、trimMemory、evictOverflow 走 dropEntries 先提交事务再删映射；EditorTabIndicator SESSIONS WeakHashMap + clear / forget；真机 gfxinfo 与 loadlayout 基准、ces 页面 / 代码往返验证，无 FATAL
- 编辑器选中区二次点击（#277）：`LuaCodeEditor.dispatchTouchEvent` 增加 collapseOnNextSelectionTap / collapseSelectionTapActive，首次点击保持选区并弹输入法，第二次点击同一选区（端点未变）交 sora 收起选区并定位光标；仅 LuaLanguage，XML 等编辑器保持原逻辑；移动 / 多指 / 长按 / 取消清状态；真机 sel_tmp 验证
- 编辑器底部留白（#278）：`LuaEditor.applyScheme()` 非工具编辑器 `setVerticalExtraSpaceFactor` 0f → 0.5f；真机 4 行短文件与 80 行长文件验证底部约半屏留白，行号与文本对齐
- 模板裁剪 / native 压缩（#279）：template/build.gradle.kts localeFilters 仅 en / zh / zh-rCN / zh-rHK / zh-rTW，noCompress 移除 so；模板 4,993,273 → 3,809,529B，resources.arsc 469,736 → 330,812B（STORED + 4 字节对齐），lib 28 个 .so DEFLATED（1,422,980 → 587,014B）；zipalign / apksigner / adb install 验证，IDE 内嵌模板同步，app-debug 32,751,564 → 31,567,820B
- 模板 Baseline Profile（#280）：新增 `template/src/templateProfile/assets` 夹具（仅 nonMinifiedRelease）；TemplateBaselineProfileGenerator startup 迭代 10→15、等待 ProfileReady、新增 pageInteractionProfile（点击切换并等待状态：已点击）；重新生成 baseline / startup（baseline-prof.txt 975 条 / 78,197B → 1,843 条 / 134,187B）；模板 baseline.prof 1,135→1,678B、baseline.profm 279→427B；2 用例 2/2 通过，真机回归无 FATAL
- versionCode 52 / versionName 2.1.13；Java 源码 432（新增 SigningSecretCipher）；模板 3,809,529B（单 dex 5,713,568B；baseline.prof 1,678B / .profm 427B）；APK 24,753,329B；APK baseline.prof 8,952B / .profm 199B；.gitignore 忽略本地 .workbuddy/
- 清单页返回指示器修复（#281）：`EditorActivity` 新增 `indicatorAnimator`，`d(boolean)` 取消旧动画并从当前高度动画到目标（展开 `R.dimen.indicator_height` / 收起 0），`D(boolean)` 按目标高度与动画运行状态判断；`EditorTabIndicator.show()` 标题非空时先 `activity.j(true)`（session 复用前），`sync()` 对清单页 `d` 调 `activity.j(false)`；真机页面 / 清单 / 代码往返（5 个页面标签高度 123px、main.lua 标签恢复、缓存清单仍收起），无 FATAL；`ind_tmp` 已删
- versionCode 53 / versionName 2.1.13.fix；Java 源码 432 不变；模板未改（3,809,529 / 5,713,568 / 5,273 / 44,712 / 37,119）；APK baseline.prof 9,093B / .profm 199B；APK 24,753,751B
- 单文件预览工程目录（#282）：FusionActivity.getLuaIntent(..., projectDir, ...) 写入 project_dir_key，onCreate 单文件预览分支 e.v(projectDir) 使 h.i() 的 LuaDexLoader.loadLibs() 扫描工程 libs；newActivity .lua 分支携带 getLoader().getProjectDir()；EditorActivity.i(String) 两处传入 projectInfo.j().getAbsolutePath()；真机 ind2_tmp 验证 ces.lua 预览显示 result=PROBE_OK
- 预览防护误报 / 开关（#283）：IdePreviewGuard 注释剥离（行 / 块注释）、packageName 弱标记仅同行删除生效、getExternalFilesDir 补齐、删除动作按语句与简单变量追踪强标记；pm clear / cmd package clear / 清空数据 API 全文件硬拦截；CLEAR_API 改小写修复大小写不匹配；root_preferences 新增 ide_preview_guard 开关默认 true，isEnabled 控制静态扫描与运行时包装，h.installIdePreviewGuards() 关闭时跳过；ResetSettingsPreference 自动复位；新增 IdePreviewGuardTest 15 项断言并加入 run-host-tests；真机 guard_tmp 验证误报放行、pm clear 拦截、关闭开关放行
- 块注释任意等号（#284）：LuaAnalyzeManager.analyze 按 Lua 长括号规则识别 --[=*[...]=*]（等号数量可为 0 或多个、开闭一致），长字符串 [=*[...]=*] 同步匹配；新增 longBracketLevel / matchesLongBracketClose；块注释内容整体 STYLE_COMMENT，结束后同一行恢复；JVM 21 项高亮断言通过
- versionCode 54 / versionName 2.1.14；Java 源码 432 不变；tools 37 文件（新增 host-tests/IdePreviewGuardTest.java）；模板未改（3,809,529 / 5,713,568 / 5,273 / 44,712 / 37,119）；APK baseline.prof 9,113B / .profm 199B；APK 24,755,429B
- 预览退出 Bitmap 崩溃修复（#285）：core.h.k() 在 IDE 预览改 Handler.post 延后清理（先 Glide.get(appContext).clearMemory() 再 LuaGcable / System.gc() / LuaState.gc(2,1)，destroyCleanupScheduled / Done 防重复），非预览保持同步清理；真机 crash_tmp 预览返回焦点回 EditorActivity，无 FATAL
- 浏览页底部弹窗（#286）：新增 dialog_project_browser_page.xml，h0.N 改 BottomSheetDialog（拖动条 / 标题副标题 / 44dp 圆形关闭 / NestedScrollView / 18dp 卡片 / 56dp 双按钮），编辑态浅红删除按钮、新增态取消；z / B 参数改 BottomSheetDialog；strings 增 browser_page_subtitle_add / edit / section_title / scope_hint / footer_hint / close；真机 sheet_tmp 验证新增 / 编辑 / 删除 / 取消 / 键盘避让，无 FATAL
- 关于页迁移 / 本地文档（#287–#289）：root_preferences 移除其它分类与 about，arrays mine_item_titles / icons 追加“关于”，ui/f/d/a 第 7 项改为 GeneralActivity.t(..., 2)，ui/f/f/a 移除监听；AboutActions 新增 versionName / shareCurrentApk / joinQqGroup / copyAuthorQq（当前安装包复制 cache/share + FileProvider 分享；QQ 检测 com.tencent.mobileqq / qqlite / minihd.qq，未装提示；作者 QQ 复制到剪贴板）；新增 AboutHtmlActivity + activity_about_html.xml + Manifest 注册 + assets/about/terms.html / privacy.html / open_source.html（离线 WebView，禁网络加载、外链系统浏览器）；fragment_about 移除版权 TextView、字符串置空；真机验证标题 FusionApp 2.1.14、三项文案、分享 APK（30,395,723B）、未装 QQ 提示、协议 / 隐私 / 开源页面、版权文案不再显示
- 全局旧底部弹窗统一（#290）：源码接管 ui/e/l（共享 BottomSheetDialog 基类，含 insets / 导航栏 / 默认展开）、m（原 BottomActionDialog API 重写为 24sp 标题 / 44dp 关闭 / 18dp 卡片 / 强调主按钮 + 浅色次按钮）、r / s / o / p 重写，新增 MaxHeightNestedScrollView；重写 dialog_base / new_page / new_project / replace_text / new_drawer_item / project_add_menu / image_pick / number_select 布局并新增 dialog_sheet_input.xml，删除 dialog_project_add_page.xml 与 ic_bottom_sheet_dialog_bg.xml；p 显示后延迟 200ms 自动聚焦弹输入法；j0 删除按钮改 setBackgroundTintList；compiled-classes 追加 ui.e.l/m/m$a/r/r$a/r$b/s/s$a/o 及 ui.e.a–k 共 20 类，jar 重建 10,757,866 → 10,742,839B / 10,164 条目；真机 dlg_tmp 应用栏 / 侧滑栏 / 页与指示器 / 浏览页 / 输入弹窗验证，无 FATAL
- versionCode 55 / versionName 2.1.15；Java 源码 440（新增 ui/e/l,m,o,r,s、AboutActions、AboutHtmlActivity、MaxHeightNestedScrollView）；compiled-classes 532 类；tools 37 文件；模板未改（3,809,529 / 5,713,568 / 5,273 / 44,712 / 37,119）；APK baseline.prof 9,104B / .profm 199B；APK 24,779,871B
- versionCode 38 / versionName 2.0.9；新增 `PatchLuaDestroyGuard` ASM 补丁（累计 34 个）；Java 源码 341

**构建与打包**

- 模板由双 dex 合并为单 dex，引擎类指令零差异（#37 #38 #43）
- 模板不再常驻 `assets/app.apk`，改为构建时生成（#38）
- 修复 release 资源优化导致的资源错位与打包 App 白屏（#11 #12）
- IDE 与模板不再创建 `/sdcard/AndroLua`，改用 App 私有目录（#13）
- 覆盖安装自动刷新 `core.apk` / `app_lua` / 模板 / 模块（#16）
- 去掉外部私有目录自动生成的 `PublicKey` / `PrivateKey` 空目录（#17）
- 打包产物不再残留 `assets/icon.png`，图标仅保留在 `res/drawable`（#18）
- `Invalid base64 text` 自动 `recreate()` 自愈，每进程一次（#19）
- 模板崩溃日志：Lua 错误写 `lua-*.log` 且不弹 Toast，Java 崩溃沿用引擎 `crash-*.log`（#15）
- 模板 Splash、深浅色切换与运行时切换崩溃修复（#33 #34 #35）
- 修复打包应用后台久置回前台白屏 / 卡死（#36）

**IDE 功能与稳定性**

- 修复 Lua 动态代理反编译桩导致的“点按钮闪退”（#10）
- 修复菜单项对话框缺 `R$styleable` 导致的崩溃 / 卡死（#22 #29）
- 修复 IDE 预览 `import` 不存在类时闪退，调试台改为 Lua 闭包包装 `error` / `assert`（#39）
- 新增预览调试控制台：`print`/`error`/`assert` 钩子、`pcall`/`load*` 错误捕获、日志分割线、Toast 抑制（#14）
- 启动 Splash 与 ErrorActivity 崩溃捕捉（#31 #32）

**代码编辑器**

- 编辑器由 TextWarrior 迁移到 sora-editor（#23）
- 修复格式化无效果、粘贴关键字卡死、进入代码页首帧崩溃（#24 #25 #26）
- 修复多行注释 / 长字符串着色、文件标签条常驻、选区手柄拖拽卡顿（#27 #28 #30）
- “文件”入口从溢出菜单移到工具栏图标（#20）
- 1.5 秒防抖自动保存，修复切换 / 杀进程丢改动（#21）
- 格式化缩进改为 2 空格并保持滚动位置（#40）
- 回车自动缩进对齐旧版 2 空格块平衡算法（#41）
- 高亮配色对齐 Android Studio Darcula / Eclipse（#42）
- 移除第三方改版的启动提示对话框（当前版本）

---

## ⚠️ 已知限制

- **双 ABI（arm64-v8a / armeabi-v7a）**：IDE 与模板各含 28 个 .so（每 ABI 14 个，来自新 lib.zip；已移除 libluv / libtcc / libthreads / libyaml）。真机本体为 arm64-v8a；armeabi-v7a 已通过 `adb install --abi armeabi-v7a` 强制 32 位进程实际运行验证（非纯 32 位设备）。
- **targetSdk 34**：versionCode 55；IDE 与模板均从 targetSdk 28 升级。已适配 Android 14 的只读 DEX（`DexReadOnlyCompat` / `DexMaker.setReadOnly`）、隐藏 API（HiddenApiBypass 6.2）与 FGS 类型；隐藏 API 豁免仅 API 28+ 生效，`luajava.override` 仍只支持继承类（接口请用 `luajava.createProxy`）。
- **-124 修复未在 Android 16 实机复测**：当前连接设备为 Android 15，旧故障包在该版本不被拦截；已核对最终模板与打包产物满足 targetSdk 30+ 的 `resources.arsc` STORED + 4 字节对齐要求（`zipalign` 通过）。
- **Android 11+ 存储权限**：应用使用“所有文件访问权限”（`MANAGE_EXTERNAL_STORAGE`），首次会跳转系统授权页，需手动开启后返回；Android 10 及以下仍走旧的 READ / WRITE 运行时权限请求。
- **DEX 迁移 / 重新划分的组合行为**：DEX 迁移开启且重新划分关闭时仍用 DexMerger，整体失败则跳过不兼容 DEX、其余继续合并，被跳过者逐个迁移；若重新划分也开启，DEX 迁移只**移动** libs DEX 到根目录 classesN.dex、不做合并（去重），随后由重新划分统一处理（65536 上限，单 DEX 跳过）；模板 `classes.dex` 不参与旧迁移。
- **网络图标依赖 iconfont.cn**：在线搜索结果与分页取决于网络 / 图标服务可用性，离线时仅本地 972 个图标可用。
- **Mainfest预设 是打包权威**：清单页保存或 MCP `app_config_update` 修改应用名 / 包名 / 版本名 / 版本代码时，`ProjectManifestSync` 会把这些字段同步到项目 `AndroidManifest.xml`（原地改属性，保留注释 / 权限 / CRLF，同步 application / FusionActivity label 与旧包名前缀 authorities）；直接手改 `app.json` 文件不会自动同步清单。手改清单必须保持良构，否则保存 / 打包校验报错；ARSCLib 编码前会去掉临时副本中的注释（项目源文件中的注释保留）。
- **APK优化 默认关闭**：开启后媒体资源以 STORED 打包会使 APK 体积变大（换取读取性能）；只按扩展名处理图片 / 音频 / 视频 / 字体，其他条目保持原压缩（`resources.arsc` 始终 STORED + 4 字节对齐）。
- **项目 JKS 签名密钥的保存方式**：#272 起 `.signing/signing.json` 的库密码 / 密钥密码使用本机 Android Keystore AES-256-GCM 加密保存（version 2、`secretCipher: android-keystore-aes-gcm-v1`、`enc:v1:` 密文），alias 与 `key.jks` 仍在 `.signing/`；密钥绑定设备与应用安装，把工程拷到其他设备或清除应用数据后需重新填写 JKS 密码（保存后按新设备密钥重新加密）；旧 version 1 明文配置读取时自动迁移；请勿分享或提交含 `.signing` 的工程目录，删除 `.signing` 或忘记密码将无法再用于签名升级。
- **签名方案由用户选择**：targetSdk 34 的包在 Android 11+ 要求 V2 或以上，仅 V1 会被拒绝安装；V2/V3-only 在低于 Android 7.0 / 9.0 的系统不可安装；界面有提示，但按用户选择签名不擅自改动。
- **模板 WelcomeActivity 的“系统设置打开”修复未在带“打开”按钮的 ROM 上实测**：本机 MIUI 无该入口；已确认移除 early-finish 分支且普通冷启动正常。
- **release 未开 R8**：`isMinifyEnabled = false`；要减小体积需自行开启并保留 LuaJava 反射用到的类。
- **jar 仍提供未源码化类**：截至 r45 已将 532 个高价值类从 jar 剥离还原为 Java 源码（`tools/compiled-classes.txt`，活动 ASM 补丁 0），但其余混淆 / 第三方类仍来自 `app/libs/fusionapp-libs.jar`（10,164 条目 / 10,742,839B）；`decompiled/java/` 的 254 个文件仅作参考不参与编译；后续若继续源码化需先从 `fusionapp-libs-full.jar` 剥离同名 class 并加入 `compiled-classes.txt` 重建。
- **模板引擎不能直接改 Java 源码**：引擎是原始 dex，只能通过 apktool 改 smali（仓库不带 baksmali/smali CLI，补丁脚本自带处理），改完替换 `template/engine/classes.dex`。
- **4 处框架 API 在 Android 13+ 已移除**（见上），与原包行为一致。
- **自愈不是根因修复**：`Invalid base64 text` 只会重试一次；如果打包产物文件确实损坏，第二次仍会报错。
- **主机回归 + 真机手工回归**：`tools/host-tests/` 有 ProjectPinOrder / PageGuardScript / ProjectBuildConfig / SingleDexSkip / LibsRepartition 主机测试（#240），但 UI、打包、恢复等路径仍依赖 Android 15 真机手工验证；未重新运行全量 UI 自动化。
- **IDE 自身仍是多 dex**（当前 3 个），单 dex 只针对打包模板。
- **防抓包范围有限**：当前覆盖模板的 Lua `Http`、`LuaWebView` 与模板内 AgentWeb / `FusionCoreWebView`；直接创建的裸 `android.webkit.WebView`、LuaSocket、第三方网络库与原生 Socket 不在拦截范围内；IDE 预览不启用。检测命中后为进程内全局阻断且不自动恢复，误判会导致本次进程无法联网（需重启进程或修正检测条件）。
- **MCP 工具边界**：工具只接受项目内相对路径，不提供 shell、任意路径或任意网络请求；`screen_capture`、`project_build`、`lua_run` 未注册。已移除 `html_write` / `project_image_list` / `project_validate` / `runtime_log_clear` / `code_editor_save` / `api_framework` / `topbar_menu_list` / `tab_list`（#130），调用返回 `Unknown tool`。服务默认只监听 `127.0.0.1` 且默认不校验访问令牌；开启局域网访问并关闭令牌鉴权时，同网设备可直接调用工具，请注意网络环境。
- **MCP `file_delete` 边界**：只删除项目内单个文件（不递归、不能删目录；不存在 / 越界 / 空路径均报错返回失败）；EditorActivity 在前台时会先退出到可操作 IDE 页面（MainActivity 或 McpSettingsActivity）并等待自动保存落盘后再删除，结果字段 `returnedToHome` 保留兼容（可能停在 McpSettingsActivity）。
- **MCP API 浏览器边界**：`api_*` 工具为只读、不启动预览；基于当前进程类路径与项目 `libs/*.dex` 反射，缺少依赖的类可能只返回名称 / 原因或 warnings。
- **IDE 内置 ANTLR 仅影响预览**：`antlr4-runtime-4.9.1` 只编进 IDE，供预览项目的 `libs` 通过父类加载器解析；打包出的独立 App 仍需在工程 `libs` 中自带对应版本的 ANTLR runtime。
- **页面安全校验是包名判断（已改 fail-closed）**：#237 起默认 `__fa2_guard_ok=false`，仅 pcall 读取的包名与打包包名完全相等才置 true；异常 / activity 缺失 / 不相等均走 `finish()` → `os.exit()` → `error()`；仍非强安全机制，逆向或删代码可绕过；只在“加密Lua”与“页面安全校验”同时开启时注入，仅注入 `assets/pages/<page>/main.lua`。
- **Lua转SO 双 ABI**：只转换 `assets/` 下递归 `.lua` 与已添加模块（`AppConfig.modules`）的 `lua/<module>/…`（不转引擎根目录 `lua/` 与 `.aly` 生成的 Lua）；每个 Lua 同时生成 arm64-v8a 与 armeabi-v7a 两份 loader `.so`，并增加约 7KB loader + payload 与 66 字节 stub，文件多时包体和加载开销增加；payload 与 loader 都在 APK 中可被逆向，不是强加密；helper 失败只记录日志并回滚两套 ABI 的当前文件产物。
- **源码备份不包含 `.signing` 签名目录**：#274 起 `SourceBackup` 跳过项目根 `.signing`（key.jks 与 signing.json 不进入 .fap）；旧版本生成的含 `.signing` 的备份在 `SourceRestore.extractFap` 解压时也会忽略这些条目。
- **还原已备份源码会替换同名工程**：确认覆盖后先完整暂存、全部成功才替换（失败回滚）；覆盖还原时保留目标工程原有 `.signing`（先复制旧签名目录到新工程，失败可回滚）；兼容旧版带工程名前缀的 .fap；拒绝路径穿越、非法工程名与不含根 `app.json` 的包。
- **旧“优化打包”已移除**：设置中只保留新的“APK优化”（媒体 STORED + 4K 对齐）；历史 `optimize_apk=true` 会被强制忽略，不再触发旧优化分支或条件删除模块元数据。
- **“复制选中代码”与 MCP 自动启动尚未真机验证**：这两项完成时构建机无 Android 设备（`adb devices` 为空），仅通过编译、资源表与字节码 / 源码检查；需在有设备后补真机验证（选中文本剪贴板、`auto_start` 冷启动与关闭后行为）。
- **LuaStateGcGuard 的空状态分支未在真机直接复现**：原报告 NPE 为 Xiaomi Android 17 日志；当前在 Android 15 验证了正常销毁路径，空状态由 JVM guard 测试与 javap 确认。
- **彩色缩进线默认关闭**：保持原版灰色（浅色 0x33000000 / 深色 0x55FFFFFF）；需在“编辑器配色 → 缩进线（由外到内）”主动开启对应主题的“启用彩色缩进线”后才按 8 个色槽逐层递进（第 9 层起循环），关闭时不显示 8 条色槽；旧 JSON 无 `indent_guide_colored` 字段仍可导入并保持原开关。
- **模板 ErrorActivity 只面向未捕获的 JVM 致命异常**：Lua 层 `error()` / 被 LuaJava 包住的 Java 异常仍按原逻辑写 `lua-*.log`，不弹该页；报告存盘到 `files/crash/crash-*.log`（外部私有目录不可用时退回内部 `files/crash`），不含线程 / PID；`:crash` 为独立进程，自身异常不会递归拉起页面。
- **loadlayout 提速只是同一微基准**：#275 真机（临时工程 bench_tmp，16 View 树 × 40 次 × 7 采样 × 3 轮）中位 565.29 → 430.25ms（-23.9%）；只优化了 `loadlayout` 属性解析，不代表所有应用的整体启动或绘制加速。
- **一键加 Activity 只插入模板**：弹窗两输入框不预填，需自己输入 Activity 名字与单级页面目录；只写 `name` / `targetActivity` / `label` / `meta-data net.fusionapp.page_name`，不自动补 `exported` / MAIN-LAUNCHER intent-filter、不自动创建 `pages/<页面>/main.lua`；要作为桌面图标还需按预设注释自行补全 `exported="true"` 与 LAUNCHER filter。重复同名 alias 会被拒绝，其他清单内容不改。
- **“我的 → 教学手册”已改为随包内置的 IDE 离线 HTML**：内容为 `assets/manual/ide_manual.html`（运行期不可编辑，改内容需重新构建 APK）；原 Lua 文章列表页不再从该入口进入，但 LuaManualRepository 与 MCP `lua_manual_*` 工具保留可用。WebView 只允许加载该本地手册 URL，禁内容访问与网络加载。
- **loadlayout 属性补全只在表构造内生效**：`LOADLAYOUT_ATTRS` 的 102 个词仅在未闭合 Lua 表构造 `{...}`（忽略字符串 / 行注释中的花括号）内加入候选；顶层代码和其他上下文中不会出现这些字段词；模糊排序与去重上限由 sora-editor 原逻辑处理。
- **配置Base64加密不是强加密**：只是把打包副本中的 `control.json` / `view.json` 原文 Base64 编码，模板运行前解码到私有目录；可被逆向。只有原始首非空白字符为 `{` / `[` 的 JSON 才会被编码（已编码 / 非 JSON 跳过、幂等），源工程保持明文。
- **打包配置改为每工程独立**：存放于 `<project>/.build/build_config.json`，打包时会从副本中移除 `.build`；全局“构建”分类现只保留“APK 输出文件夹”，旧全局构建开关只在项目首次缺文件时作为播种值，之后各自独立。打包进度条百分比来自日志里程碑（只增不减，粗略进度非按字节精确计算）；构建中“后台运行”按钮可关闭后由后台继续。
- **切页卡顿显著降低但非绝对零卡顿**：#187 把 EditorActivity 切页改为 `EditorTabs` 缓存复用（add + hide/show）；暖切掉帧大幅下降（清单 14/69 → 3/49 等），但首次进入每个 tab 仍需初始化，缓存的代码页重新显示仍有 1–4 帧绘制 / 焦点开销，不承诺完全零卡顿。
- **“应用与主题 Base64 加密”也是编码不是强加密**：只对打包副本的 app.json + theme 递归 *.json 做 Base64，模板在 Application 绑定阶段内存解码（改 engine 的 `readAssetText`）以保证早期读取主题；与旧 control/view 开关互相独立、可同时开；源工程保持明文。
- **app.json 已禁止直接编辑**：文件树点选 / 编辑器打开 / 自动保存均拦截并提示核心文件；请通过应用配置界面修改；JSON 文件可用只读树形可视化查看，HTML / JSON 格式化不会改 Lua 行为。
- **文件树导入**：调用系统 DocumentsUI（单选 / 多选）复制到所选文件夹，同名自动改名不覆盖；`.build` 只是不在文件树显示，不删除目录；快捷功能栏默认 27 项，可删光、最多 200 项 / 单项 64 字符，管理页字体缩小但实际底部栏保持 15sp。
- **文件树右侧手势**：系统手势导航的右边缘返回手势可能抢占右侧 Drawer 的边缘滑动，可用工具栏文件夹按钮或改左侧 / 底部；三入口共用同一套树操作。预览运行的运行时侧滑栏不显示 Material3 胶囊开关，恢复原 SwitchCompat。
- **GitHub 更新检查依赖网络且默认开启**：主页请求 `api.github.com/repos/BBQshine/FusionApp/releases/latest`，失败静默；仅当最新 release 的 versionCode / semver 大于当前才弹窗；跳过只跳过该 tag，新版本仍提醒；下载校验依赖 release 的 sha256 digest；设置“更新 → 检查更新”可关闭；`debug_update_*` 仅 debuggable 生效。
- **Baseline Profile**：#201 用 `BaselineProfileRule` 在 Android 15 真机生成并已在成品 APK 与模板内嵌 profile（供 ART 使用、旧系统由 profileinstaller 安装）；实际收益取决于设备与系统 dexopt，未提供耗时 / 耗电的单独基准对比；重新生成需连接真机执行生成任务，普通构建只使用已提交的 profile。**注意：生成任务（Gradle 卸载重装 App）曾清空设备的测试数据，测试前请备份真机数据**；生成的规则仅作构建输入，不能在运行时当代码执行。#280 新增 pageInteractionProfile 与采集夹具 `template/src/templateProfile/assets`（仅 nonMinifiedRelease，不进正式模板），重新生成 baseline / startup 规则（baseline-prof.txt 1,843 条 / 134,187B），模板 `baseline.prof` 1,678B / `.profm` 427B。
- **底部手势透明度与避让范围**：透明导航背景仅作用于 IDE 页面（非 `net.fusionapp.core.*` / `com.androlua.*` 预览及 Splash / Import / Error 等临时窗口）；非主页 IDE 页面只加顶部 inset、背景自行绘到物理底边，快捷栏 / 符号栏各自加底部 inset；主页由 BottomBar 自己铺到底且 nav 内容加底部 inset；Manifest 菜单动画仅该页溢出菜单，EditorActivity 的 Lua 菜单未改。
- **首屏延迟加载 / DEX 部分合并的取舍**：#220 `DeferredLoadViewPager` 把首屏装载拆到首帧后，首屏显示更快（约 193→153ms 首测）但 janky frames 6/4/7 略多于旧 3–4，属于把工作量后移的优化；#213 部分合并只跳过不兼容的 DEX，这些 DEX 仍会逐个迁移为后续 `classesN.dex`（不丢失，但若个别 DEX 本身损坏，安装时可能仍无法加载）。项目代码页文件树侧栏只能由工具栏按钮打开，边缘手势被 `GestureSafeDrawerLayout` 禁用。
- **主页 / 权限编辑器交互范围**：项目卡片长按提前判定仅用于 `FastLongPressProjectCardView`（其它视图仍系统默认）；项目卡片按压光晕 / 缩放仅影响主页项目卡片。Manifest 权限点击添加无需确认，移除权限需确认；新增 / 移除 / 重置只在编辑器文本中生效，仍需点保存才写入磁盘。
- **DEX 重新划分限制**：上限固定 65,536，不提供数值输入；**必须先开启 DEX 迁移**，关闭迁移会同时清除重新划分；只有 1 个 classes.dex 时跳过不改写；重复类保留先出现定义并计数；单个类超限 / 读写失败会放弃本次并保留原 DEX；成功后替换根 DEX 并删除已并入的 `assets/libs` DEX（不可恢复，源工程 `libs` 不受影响），耗时可观（实测仅 1 个含 5,273 类的 DEX 即约 37 秒）。重划分后原 DEX 的布局 / 编号会变化，依赖固定 classes 编号的外部脚本不适用。
- **页签指示器**：`EditorTabIndicator` 只接受当前可见页签的标题发射，隐藏页签过期发射被忽略；缓存页签重新显示时由 `EditorTabs.show` → `EditorTabIndicator.sync` 重建并恢复子页 / 文件高亮；`EditorActivity.w(String[])` 已替换为 `onTabs`（旧 jar 需按 PatchEditorTabs 重建）。
- **更新弹窗日志改为不可选中复制**：#227 移除 `update_changelog` 的 `textIsSelectable` 才能让 `NestedScrollView` 可靠接管滚动（与 #200 打包日志同一取舍）；更新弹窗的更新日志仍可上下滑动查看。
- **APK 输出文件夹（SAF）**：Android 11+ 不允许授权存储根 / Download 根，需选子目录（如 Documents）；保存的是 SAF tree URI 持久授权，授权失效时自动清除回默认；自定义目录复制失败只记打包日志、不影响打包结果；设置后仍保留原默认外部 `files/release` 输出；全局设置“构建”分类只剩此项（旧构建开关均已迁入各工程打包配置）。
- **项目置顶**：预置顺序存默认偏好 `home_pinned_project_paths`，取消置顶恢复按修改时间原排序；只影响首页列表显示，不改工程文件 / 修改时间；目录不存在时读取自动剔除。设置项 `ic_setting_folder_24` 为 24dp 线条图标（原 `ic_folder_32` 不改）。
- **取消按钮中文**：#228 英文系统下取消按钮也固定显示中文「取消」（不再跟随系统 locale）；该改动只做了 javac / Debug 编译验证，未在英文系统真机测试。
- **编辑器排版与快捷功能栏边界**：字号 10–32 默认 15sp、行距 0.8–2.0 步进 0.1、自动换行不断词默认开（与自动换行开关独立）；快捷功能栏最多 20 组 / 每组 200 项 / 标题 64 字符；默认组常驻不可重命名 / 删除；JSON 导入只覆盖当前组，恢复默认只重置当前分组；重命名 / 删除自定义组有确认。
- **全量 ASM 补丁退役后的维护方式**：当前修改运行时逻辑应直接改 `app/src/main/java` 源码并重新构建；`tools/rebuild_jar.py` 的 `steps=[]`，仅做剥离 / RStyleable 重命名。若继续源码化新类，需要同步 `tools/compiled-classes.txt`。旧 `Patch*.java` 除 `PatchSoraEdgeScroll.java` 外已删除，`tools/PATCHES.md` 保留退役说明。
- **图标命名约定（#255–#257）**：仓库 `material-icons.zip` 全是 `.svg` 文件名（内容仍是栅格化源）；项目 `images` 中新选图标统一 `.png`（PNG 内容），旧 `.svg` / 无后缀仅兼容读取不自动迁移；`templates` v6 / `fusionproject` v7 会在升级时清空重建；`private_app` 仅在真正选固定图标 / 头像 / 壁纸时创建。
- **回收站 / 左滑 / 安全边界**：回收站默认 `files/.recycle`，可在设置中用 SAF 选其他文件夹（Android 11+ 受限根目录）；恢复到同名冲突自动 `_restored` / `_restored_2`；回收站位置不受“恢复默认设置”影响；左滑 / 长按删除都先确认，删除后可 Snackbar 撤销；SAF 映射只支持本地主存储 / 可移动卷 / raw / Downloads，云盘 provider 会被拒绝。
- **图片查看 / 文件树隐藏**：图片查看为只读，无缩放 / 保存 / 溢出菜单，白 / 黑 / 灰背景循环；文件树只在显示层隐藏 app.json 与 pages/<p>/control.json、view.json，不删除磁盘文件；其他目录同名文件照常显示。
- **设置搜索 / 主题模式 / 恢复默认**：主题模式 `night_mode_key` 1 深色 / 0 浅色 / -1 跟随系统；“恢复默认设置”按当前 PreferenceScreen 收集 key，并保留置顶 / 快捷栏 / 回收站 / 配色 / 更新跳过等；仅在设置 Activity 重建路径验证了 toolbar 兼容，未做所有系统配置变更矩阵。
- **打包日志自动滚动**：仅在用户真实滚动后更新跟随标志；程序滚动 / 布局变化用 OnPreDraw 同步 `scrollTo` 贴底；极端高频日志仍可能因布局延迟出现一帧偏差（#254 Android 15 实测通过）。
- **左滑操作区与分组标题（#264–#267）**：卡片滑出时右侧两角 0dp、蓝色“置顶 / 取消置顶”纯矩形、红色“删除”保留右侧 12dp 圆角，操作区与卡片同高；未左滑 / 拖回原位时操作区隐藏（修复按住卡片露红色）；“置顶 N / 全部 M”由 decoration 在列表上绘制，不写入项目数据、不影响项目索引；#266 按住时红色是否仍出现需真机复测。
- **清空回收站（#268）**：只移除回收站中的项目，不影响正常工程；多项目确认后逐个永久删除并统计失败；回收站位置改在设置 → 回收站位置，不再在回收站溢出菜单中。
- **IDE 预览保护（#269 #283）**：仅在 IDE（包名 net.fusionapp）的预览启用，打包后的应用不受影响；设置 → 通用的“IDE 预览安全拦截”（`ide_preview_guard`，默认开）关闭后静态扫描与运行时包装全部跳过；静态扫描先剥离 Lua 行 / 块注释，只覆盖 .lua / .aly（单文件 ≤8MB，跳过 .build / .git），删除动作按语句与简单变量追踪判定强标记，`packageName` 为弱标记仅同一行删除生效；`pm clear` / `cmd package clear` / `clearApplicationUserData` / `deleteSharedPreferences` / `deleteDatabase` 全文件硬拦截；运行时只包装 os.execute / io.popen / os.remove / os.rename；直接 Java 调用、其它字符串拼接或 native 代码不在拦截范围，属于误清空防护而不是安全沙箱。
- **导入模块（#270）**：支持目录与 .fam / .zip / .module，zip-slip 校验、单 / 多模块、同名覆盖（临时目录 + 备份回滚）；只校验模块名字母数字下划线，不校验模块内容 / 签名；导入后复制到 IDE external files/modules，不自动启用或修改工程配置。
- **左滑圆角（#271）**：卡片左侧保持 16dp 圆角、右侧接缝直角，红色“删除”外侧圆角 16dp 与卡片一致；使用 drawChild + clipPath 限制卡片绘制，仍基于原版 translationX 左滑。
- **首屏按需装载 / 页签缓存上限（#275–#276）**：首屏只填充当前页、相邻页首次交互时创建（ces 3 轮 gfxinfo 总帧 102/107/106 → 98/98/95，janky 5/4/4 → 3/3/6，p99 仍约 105ms，瓶颈是当前页自身 inflate）；每 Activity 最多缓存 6 个页签，TRIM_MEMORY_MODERATE 以上释放全部隐藏页签；未做独立 PSS 对比；恢复状态分支（skipStaging）为代码级修复，未单独模拟旋转 / 进程重建。
- **模板资源裁剪 / native 压缩（#279）**：模板仅保留 en / zh / zh-rCN / zh-rHK / zh-rTW 资源（其它系统语言回落默认英文）；28 个 .so 以 DEFLATED 存储（安装时解压，首次启动可能略增解压耗时）；IDE 自身的 28 个 lib .so 与 assets loader 仍保持 STORED。
- **模板 Baseline Profile（#280）**：采集夹具 `template/src/templateProfile/assets` 仅进 nonMinifiedRelease，正式模板 APK 仍 3,809,529B；重新生成需连接真机（Gradle 曾清空测试数据，先备份）；生成规则仅作构建输入。
- **性能数据仅来自单一微基准 / 有限采样**：#275 首屏 gfxinfo 三轮 janky 为 3/3/6（旧 5/4/4），p99 仍约 105ms，收益有限且非零卡顿消除；loadlayout 基准只在临时工程 bench_tmp 上测得（16 View × 40 次），不代表所有工程。
- **指示器动画（#281）**：`EditorActivity` 保留 `indicatorAnimator`，展开 / 收起按当前高度动画到目标（展开 `R.dimen.indicator_height`、收起 0）；`EditorTabIndicator.show()` 在标题非空时先展开指示器（位于 session 复用判断之前），`sync()` 对清单页调用收起；`EditorTabIndicator` 仍只接受当前可见页签的标题发射。
- **单文件预览工程 libs（#282）**：单文件预览通过 `project_dir_key` 携带工程目录，`h.i()` 的 `LuaDexLoader` 扫描 `<工程目录>/libs` 下 dex / jar / so；仅影响单文件 `.lua` 预览的 libs 加载，不改变页面预览 / 打包流程。
- **块注释高亮（#284）**：`--[=*[...]=*]` 等号数量必须开闭一致，未闭合 / 等号不一致时按注释延续到文件末尾；只影响编辑器语法着色，不改变 Lua 运行行为；`STYLE_COMMENT` 仅作用于注释区域。
- **关于页 / 本地文档（#287–#289）**：关于入口只在“我的”页（设置中不再有“其它”分类）；分享当前安装包复制到 `cache/share/FusionApp-<versionName>.apk`，分享的是当前安装的 APK；QQ 群入口只检测常见 QQ 包名，未安装时仅提示；作者 QQ 仅复制到剪贴板；用户协议 / 隐私政策 / 开源相关为本地 HTML，离线 WebView 不加载网络、http/https 外链交系统浏览器；关于页与协议 / 隐私页底部版权文案已移除（稳定 ID 保留空字符串）。
- **底部弹窗统一（#290）**：旧 `BottomActionDialog` 公开 API 保留但内部重写为打包配置样式；布局大量重写但保留 `dialog_base` 的 `dialog_content` / `dialog_message` / `dialog_recycler_view` / `button_bar` / `negative_btn` / `positive_btn` / `check_view` / `icon` / `dialog_close` / `title` / `subtitle` ID；删除 `dialog_project_add_page.xml` 与 `ic_bottom_sheet_dialog_bg.xml`（旧调用已迁走）；`ui/e/l,m,o,r,s` 及旧 lambda 类改由源码提供（jar 已剥离，`compiled-classes.txt` 532 类，jar 10,164 条目 / 10,742,839B）；输入弹窗自动聚焦依赖延迟 200ms，个别慢设备可能需要再点一次输入框。

---

## ❓ 常见问题

**Android Studio 打开后 Sync 失败 / 找不到 SDK？**
在根目录创建 `local.properties` 并写入本机 `sdk.dir`；确保已安装 SDK Platform 35 与 Build-Tools 35.0.0。

**构建时报 `template-release.apk has no classes.dex`？**
模板产物被旧构建污染。执行 `gradlew :template:clean` 后重新构建。

**`app-release.apk` 安装不上？**
`app` 模块未配置签名，release 产物需要自行签名，并注意 `versionName` / `applicationId` 与原版冲突。

**打包出来的 App 闪退 / 白屏？**
查看 `Android/data/<包名>/files/crash/`：Lua / 引擎错误是 `lua-*.log`，Java 崩溃是 `crash-*.log`。

**为什么 IDE 预览有“调试”药丸，打包的 App 没有？**
调试台（`net.fusionapp.debug.*`）只编译进 IDE；打包 App 使用模板引擎，天然不包含这些类。

**为什么仓库里有 20+ MB 的 jar 和原版 APK？**
它们是逆向基准与字节码来源：`fusionapp-libs-full.jar` 用于生成/校验 jar，`fusionapp-libs.jar` 参与编译，原版 APK 用于对照资源与清单。

**需要改 `assets/app.apk` 吗？**
不需要，也不应该手改。修改模板请改 `template/src/main/...`，构建时自动生成并同步。

---

## 🛠 工具脚本（`tools/`）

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

## 📄 声明与致谢

- **版权**：FusionApp 的版权归原作者所有。本仓库是对公开 APK 的逆向学习与工程重建，不提供任何商业授权，请勿用于商业分发；如相关权利人认为不妥，请联系删除。
- **第三方组件**：
  - [sora-editor](https://github.com/Rosemoe/sora-editor) — LGPL-2.1（以 AAR 形式链接使用）
  - Kotlin stdlib、androidx.collection — Apache-2.0
  - [HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) — Apache-2.0（IDE 与模板内置 `hiddenapibypass-6.2.jar`）
  - 其余 AndroidX / Material / Firebase 等类来自原始 APK，版权归各自作者所有
- **许可证**：本仓库未声明开源许可证（没有 `LICENSE` 文件）。
- **工具**：本项目使用了 apktool、jadx、dex2jar、D8、ASM 等开源工具完成还原与校验，在此致谢。
- **说明**：逐轮修复日志（本地 `README.old.md`，已记录到 290 节）暂未入库；早期版本（当时共 52 节）保留在 git 历史中（[396f9bf 的 README.md](https://github.com/BBQshine/FusionApp/blob/396f9bf/README.md)）；本 README 为整理重写版。
