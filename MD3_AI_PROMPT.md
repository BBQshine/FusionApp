# AI 提示词：把本工作区的 FusionApp 升级到 Material Design 3

> 使用方式：把下面“提示词正文”整段复制给编码 AI。它应当直接动手改代码、构建、装机验证，而不是只给计划。

---

## 提示词正文

你是资深 Android 工程师。请在当前工作区 `C:\Users\Administrator\Desktop\FA2_MD3` 直接动手，把这个 FusionApp 2.1.14 副本升级到 Material Design 3（MD3），持续执行到产出可在真机安装验证的 APK。先读 `MD3_UPGRADE_PLAN.md`（本任务是它的执行版），然后开始动手，不要停在计划或建议上。

### 项目背景（已核实）

- 逆向重建的 Android 工程：`:app` 是 IDE 本体（`net.fusionapp`），`:template` 是打包模板（`net.fusionapp.core`），另有 `:baselineprofile`、`:templatebaselineprofile`。JDK 17、Gradle 8.13、AGP 8.13.2、compileSdk 35、targetSdk 34、minSdk 23。
- Material/AndroidX 是随源码内置的：`app/libs/fusionapp-libs.jar` 9450 个类，其中 `com.google.android.material.*` 668 个、`androidx.appcompat.*` 389 个、`androidx.core.*` 577 个等，是 Material Components 1.2–1.3 世代（没有 DynamicColors / MaterialSwitch / SearchBar）。每个库的 `R$*` 类也在 jar 里。
- 库资源被展开进 `app/src/main/res`：`abc_*` 332 个文件、`mtrl_*` 102 个、`design_*` 32 个、107 个 `values-*` 目录；`values/styles.xml` 约 3619 行，是库样式与自定义样式的混合体。
- 资源 ID 被锁死：`tools/stable-ids.txt` 4510 项（app），`template/stable-ids.txt` 3063 项（模板）。**两张表的同名资源 ID 大量不同（3063 个同名项有 2787 个不同），不可互换**。jar 里剩余的 `net.fusionapp.*` 类（644 个）与模板预编译引擎 `template/engine/classes.dex`（5173 个类、不参与重编译）都依赖烧进字节码的 R 值。
- `app/src/main/java/net/fusionapp/core/R.java` 是 app 资源 ID 的检入快照（`net.fusionapp.core.*` 预览引擎源码导入它，而不是 AGP 生成的 `net.fusionapp.R`）。资源变化必须从 `app/build/intermediates/runtime_symbol_list/debug/processDebugResources/R.txt` 重生成它。注意：`R.txt` 里的字段名把资源名中的点换成了下划线（如 `style/AlertDialog.AppCompat` 对应 `AlertDialog_AppCompat`），比对时要做归一化。
- 主题现状：IDE 用 `FusionDefaultTheme`（`net/fusionapp/c/d.java` 返回）；预览/项目页用 `AppTheme`/`NightAppTheme`（`FusionUiCoreManger.F()` 按工程 `theme/*.json` 的 `nightMode` 硬编码切换）；生成应用清单用 `ApplicationTheme`（模板）。相关样式在 `app/src/main/res/values/styles.xml` 与 `values-night/styles.xml`。
- 生成应用的主题是数据驱动的：`ThemeConfig` 只有 `colorPrimary / colorAccent / textColorPrimary / textColorSecondary / windowBackground` 五个色 + `nightMode / statusBarDark` 等；`FusionUiCoreManger` 用它们程序化上色。默认主题 JSON 位于 `app/src/main/assets/fusionproject/theme/Default_Light.json`、`app/src/main/assets/project/Default_Light.json`、`app/src/main/assets/templates.zip` 内 `drawer/theme/Default_Light.json` 与 `Night.json`。
- 已有 MD3 预研：`app/src/main/java/net/fusionapp/ui/view/Material3Switch.java` 是自绘的 MD3 风格开关（4 个使用点：`McpSettingsActivity`、`IconDesignerActivity`、`ProjectBuildUi`、`EditorColorActivity` 的 Java/XML），不是正式的库组件。
- **工作区没有 Git**（按要求已删除 `.git` 与 `.gitignore`）：**不要 git init / commit / push / 使用任何 git 命令**。回滚用自己创建的文件快照：`build/md3-backup/` 下的 zip 或目录副本。
- 当前已有工具与遗留状态：
  - `tools/gen_core_r.py`：从 R.txt 生成 core/R.java。**已知问题**：当前只识别 R.txt 自带的 styleable（只有 1 个 `CodeEditor`），会丢掉旧 core/R.java 里 122 个 styleable 数组；需要保留/合并旧 styleable（旧文件备份在 `build/R_old.java`），attr 引用可数值化，`android.R.attr.*` 保留。
  - `tools/verify_stable_ids.py`：ID 守卫。**已知问题**：没有把 stable-ids 里的点号名称与 R.txt 的下划线字段名归一化，基线会把 759 个旧库名称误报为 missing；先修复（归一化后比对），保留其 jar 字节码常量扫描逻辑。
  - 当前 `app/src/main/java/net/fusionapp/core/R.java` 已被 `gen_core_r.py` 重生成过（字段齐全但 styleable 只剩 1 个）。若编译报 styleable 缺失，从 `build/R_old.java` 恢复并改进生成器后再生成。
  - `build/md3-baseline-build.log` 是基线构建日志；基线 `:app:assembleDebug --offline` 已成功过（1m12s）。基线 APK 26,700,981 字节，模板注入包 3,809,529 字节。
- 环境：Windows + PowerShell。Python 用绝对路径 `C:\Users\Administrator\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe`（直接敲 `python` 会进商店占位）。adb 用 `D:\Android\Sdk\platform-tools\adb.exe`。已连接真机 `35c667d1`（Android 15 / API 35，arm64-v8a + armeabi-v7a）。Google Maven 可访问。

### 目标与默认决策

1. **IDE（`:app`）完整升级到真 MD3**：引入 `com.google.android.material:material:1.13.0`（如遇不可解问题回退 1.12.0），由 Gradle 解析 AppCompat 1.7.0 / Core 等闭包；剥离 jar 中所有被替代的旧库类与 R 类；删除 app 中旧库资源，只保留 app 自有资源与确认过的 override。
2. **模板（`:template`）只做 MD3-lite**：保留模板的旧引擎 DEX 与旧 Material 1.x 类（不重编、不换类），只镜像 M3 色板/圆角/字体令牌到模板资源，**保持 `AppTheme` / `NightAppTheme` / `ApplicationTheme` 主题名不变**；默认 theme JSON 更新为 M3 风格并保证旧工程缺字段时向后兼容；用真机打包一个工程验证“预览 ≈ 成品”。
3. **不动的骨架**：compileSdk 35 / targetSdk 34 / minSdk 23 / JDK 17 / AGP 8.13.2 / `android.nonTransitiveRClass=false` / `android.enableResourceOptimizations=false` / 两模块的 `--stable-ids` 机制。
4. **品牌交互保留**：项目卡片 16dp 圆角、左滑接缝与操作区、置顶标签、64dp 底部栏、分组标题等不改变交互；颜色、按钮、输入框、对话框、BottomSheet、FAB、Chip 等按 M3 规范迁移（卡片圆角若改，必须同步 `ProjectSwipeLayout` 与 `bg_project_action_*`）。
5. **动态取色**：只对 IDE 实现 `DynamicColors` 钩子 + 设置开关（键如 `md3_dynamic_color`），**默认关**，API 31 以下/不支持时自动回退静态 M3 色板；生成应用不做动态取色。若时间紧，可先实现钩子与默认关的开关，再补设置界面。
6. **保留现有修复**：`app/src/main/java/net/fusionapp/core/h.java` 中已有 Glide/Lua 退出清理改动，别删。

### 硬约束（违反即回滚重做）

- `tools/stable-ids.txt` 既有行的 ID 不得变化（只能有新增资源）。被 jar 字节码引用的旧资源 ID 必须存在于新 `R.txt` 且值不变；如果新库不再提供某旧名字且确认无人引用，才可把 `type/name` 加入 `tools/stable-ids-removed.txt` 白名单（`#` 注释）；禁止手改旧行。
- `template/stable-ids.txt` 一期完全不动；不要重新编译 `template/engine/classes.dex`；不要按 app 的 stable-ids 生成模板资源。
- 不得使用 git；不要提交/推送。改动前把关键文件（`app/src/main/res`、`app/libs/fusionapp-libs.jar`、`app/build.gradle.kts`、`template/src/main/res`、theme JSON 等）打进 `build/md3-backup/<序号>-<名称>.zip`。至少：改依赖前、删资源前、改主题前、每阶段结束。
- 不要添加 Maven 依赖却不剥 jar；必须让 `:app:checkDebugDuplicateClasses` 清零。
- 不要动 `app/libs/fusionapp-libs-full.jar`（原始基准）。
- 不要删除不在旧库资源清单里的 app 自定义资源；资源归属必须对照旧库 AAR 的 `R.txt` 生成 CSV（library / app / override），人工核对 override 后再删。
- UTF-8 文件中文字符串直接用 Python/写入工具处理，避免 Windows PowerShell 默认编码损坏。

### 执行步骤（按顺序做，持续到验收）

**阶段 0——备份、修守卫、基线**

1. 建 `build/md3-backup/`，创建基线快照；把旧 `build/R_old.java` 一并纳入备份（如存在）。
2. 修 `tools/verify_stable_ids.py`：把 stable-ids 的 `type/name` 与 R.txt 的 `type/name_下划线形式` 归一化后比对（`name.replace('.', '_')` 等）；保留 jar 字节码 `CONSTANT_Integer` 扫描。基线应 PASS（changed 0；只有当旧表条目确实已从当前 R.txt 消失且未列入白名单时才 FAIL，所以若基线有历史遗留 missing，可先把“当前已缺且无人引用”的项列入白名单或让脚本区分“本轮删除/历史缺失”，但不能掩盖字节码引用丢失）。
3. 修 `tools/gen_core_r.py`：从当前 `R.txt` 生成完整 R.java；保留 `R.txt` 未包含但旧缓存需要的 styleable（从 `build/R_old.java` 合并 122 个数组：`net.fusionapp.R.attr.X` 用 stable-ids 映射为数值，`android.R.attr.*` 保留引用；同名 styleable 用新 R.txt 的数值覆盖）。生成后 `:app:assembleDebug` 必须能编译。
4. 构建并记录基线：`gradlew.bat :app:assembleDebug --offline`；`adb install -r`；用 `adb exec-out screencap -p` 截取首页、项目页、设置、新建工程对话框等浅/深色基线图，存 `build/md3-backup/baseline/`。

**阶段 1——依赖替换与资源归属（最大风险段）**

1. `app/build.gradle.kts` 加 `implementation("com.google.android.material:material:1.13.0")`。沿用现有 `listenablefuture` 排除；排除 `org.jetbrains.kotlin` 的 kotlin-stdlib*（保留本地 `kotlin-stdlib-2.2.21.jar`）与 `androidx.collection`（保留本地 `collection-1.5.0.jar`）；按实际 duplicate 报错继续排除或替换本地 jar。
2. 加一个 Gradle 任务（可临时）打印 `debugRuntimeClasspath` 的每个模块坐标与文件路径；从各 AAR 的 `classes.jar` 计算包前缀，扩展 `tools/rebuild_jar.py`（排除清单：Material、AppCompat、Core、Activity、Fragment、Lifecycle、RecyclerView、CardView、CoordinatorLayout、ConstraintLayout、Transition、VectorDrawable、ViewPager2、DrawerLayout、CustomView、Interpolator、Loader、SavedState、VersionedParcelable、Emoji2、CursorAdapter、DynamicAnimation、ResourceInspection、graphics-shapes、Annotation、Concurrent、Collection 等实际解析到的包，**含每个库的 R / R$ 类**）。运行 `python tools/rebuild_jar.py`。保留 `net.fusionapp.*` 及其余第三方类。
3. 下载旧库 AAR 对照集（Material 1.2.1/1.3.0，AppCompat 1.1.0–1.3.0，Core，RecyclerView，Preference 1.1.1 等，按 jar 中类特征选择），解析每个 AAR 的 `R.txt` 得到“类型/名称”集合；扫描 `app/src/main/res` 输出 CSV：
   - 文件级：按 `res/<type[-qualifier]>/<name>.<ext>` 判断（`.9.png` 去掉 `.9`）；
   - values 级：按 XML 顶层资源的 `name`（style/attr/color/dimen/string/integer/bool/id/array/plurals/declare-styleable）判断；
   - 分类为 `library`（删除，由新 AAR 提供）、`app`（保留）、`override`（名字撞库但内容疑似被 app 改过，人工核对后决定）。
4. 备份 `app/src/main/res` 后，删除 `library` 资源：文件级 + values 条目级，含 107 个 `values-*` 目录的库条目与 `values-night/styles.xml` 里库自带的 DayNight 重写（`Theme.AppCompat.DayNight.*` / `Theme.MaterialComponents.DayNight.*` 那批）。只删库条目，不要误删 app 自有翻译。
5. 编译并修错：app 自定义样式/布局若引用已删除的旧库资源，改为新库名称或阶段 2 将新建的 M3 样式；对“名字消失但被 jar 字节码引用”的旧 ID，补同名占位资源（或确认新库仍提供）——必须让 `verify_stable_ids.py` 的 bytecode 检查 0 broken。
6. 跑 `gradlew.bat :app:checkDebugDuplicateClasses`、`:app:assembleDebug`、修正后的 `verify_stable_ids.py`；资源变化后运行 `python tools/gen_core_r.py` 重新生成 `core/R.java` 并再次编译。
7. 用 aapt2/APK 检查确认 `abc_*`、`mtrl_*` 等来自新库而非旧副本（可对比 resources.arsc 中的数量/内容）。

**阶段 2——M3 设计令牌与主题**

1. 以品牌蓝 `#4477e0` 为 seed 生成 light/dark M3 色板并写入 `app/src/main/res/values/colors_m3.xml` 与 `values-night/colors_m3.xml`（可用 Material Color Utilities 或自己实现 tonal 生成；至少保证 primary/onPrimary/surface/onSurface 对比度）。角色齐全：primary/onPrimary/primaryContainer/onPrimaryContainer、secondary*、tertiary*、error*、surface/onSurface/surfaceVariant/onSurfaceVariant/outline/outlineVariant、surfaceContainerLowest…Highest、inverse*。
2. 兼容映射：把旧色名保留并指向新角色，例如 `colorAccent→colorPrimary`、`colorPrimary→colorPrimary`、`colorPrimaryDark→surface/容器色并检查 actionModeBackground`、`windowBackground→surface`、`textColorPrimary→onSurface`、`textColorSecondary→onSurfaceVariant`、`toolbarTextColor→onSurface` 等；`ItemBackground/dialogBackground/confirm_* /project_card_bg` 等自定义色也逐项对齐，同时处理 `values-night/colors.xml` 的几十个自定义色。
3. 主题 parent 改写（app 的 values 与 values-night 都处理）：
   - `FusionDefaultTheme → Theme.Material3.DayNight.NoActionBar`
   - `AppTheme → Theme.Material3.Light.NoActionBar`；`NightAppTheme → Theme.Material3.Dark.NoActionBar`
   - `ApplicationTheme → Theme.Material3.DayNight.NoActionBar`（app 与 template 各改各的）
   - `TransparentTheme` 保持透明属性并换 M3 parent
   - `BottomSheetDialog → Theme.Material3.*.BottomSheetDialog`（或 ThemeOverlay.Material3.BottomSheetDialog）
   - `AppMaterialAlertDialogTheme / AppAlertDialogTheme → ThemeOverlay.Material3.MaterialAlertDialog / ThemeOverlay.Material3.Dialog.Alert`（以 1.13 AAR 里实际存在的名字为准）
   - `AlertDialogStyle`、`SplashTheme`、`ErrorTheme`、`ManifestPresetTheme`、`Permission.Theme.*` 逐个核对换父类；先查 AAR 资源名再写，别猜不存在的样式。
4. 清理主题 item：删除 `textInputStyle=@style/Widget.Design.TextInputLayout`（改 `Widget.Material3.TextInputLayout.OutlinedBox` 或 FilledBox，与视觉走查定）；`DefaultButtonStyle` 从 `Widget.MaterialComponents.Button` 改为 M3 按钮父样式并按 M3 设 `cornerRadius`/高度/字距；`popupMenuStyle` 换 `Widget.Material3.PopupMenu`；删旧 action mode M2 项；确认 `materialAlertDialogTheme` 指向新 overlay。
5. 字型/圆角：默认跟 M3 type scale（系统 sans-serif 即可，中文不换字体）；M3 圆角梯度 ExtraSmall 4 / Small 8 / Medium 12 / Large 16 / ExtraLarge 28；按钮 20dp、FAB 16dp、Chip 8dp、对话框 28dp、BottomSheet 顶部 28dp；项目卡片 16dp 保留且保持 `ProjectSwipeLayout` 的 clipPath 与 `bg_project_action_*` 联动。
6. 动态取色：在 `FusionAppApplication.onCreate`（或统一基类）里读取 SharedPreferences 键 `md3_dynamic_color`（默认 false），仅当开启时 `DynamicColors.applyToActivitiesIfAvailable(this)`；设置页（设置 → 通用）加一个开关；注意与 `IdeEdgeToEdge` 系统栏明暗、工程预览的 `ThemeConfig.nightMode` 不冲突。

**阶段 3——组件与页面迁移**

1. 全局替换 `net.fusionapp.ui.view.Material3Switch` → `com.google.android.material.materialswitch.MaterialSwitch`：改 `McpSettingsActivity`、`IconDesignerActivity`、`ProjectBuildUi`、`EditorColorActivity` 的 import/字段/构造与 XML 标签；`ProjectBuildUi` 等处若调用了 `setSwitchColors` 等自定义方法要改为合适的 M3 配置；删掉 `Material3Switch.java`。
2. 检查主题属性绑定：`materialButtonStyle / textInputStyle / materialAlertDialogTheme / tabStyle / bottomNavigationStyle / floatingActionButtonStyle / chipStyle / snackbarStyle / popupMenuStyle` 等；M3 主题已有默认绑定，确认没有旧 M2 覆盖。
3. 按顺序逐页迁移并真机走查（每页改完 build → `adb install -r` → `adb exec-out screencap` 浅/深截图 → `adb logcat -d` 看崩溃）：
   - 首页：项目卡片（MaterialCardView + 置顶标签 + 左滑 + 分组标题）、BottomBar（64dp 自定义高度/手势避让）、FAB、溢出菜单/弹窗。
   - 通用对话框：`dialog_base.xml`、`ConfirmDialog`、64 处 `MaterialAlertDialogBuilder` 调用点；M3 圆角 28dp、按钮区。
   - BottomSheet：打包配置、打包日志、代码片段、新建工程、颜色选择、JSON 可视化等 27 处 `BottomSheetDialog`；顶部 28dp 圆角、拖拽条、背景 drawable（如 `ic_bottom_sheet_dialog_bg`）。
   - 设置页：Preference/SwitchPreferenceCompat/SettingsToolbarCompat，M3 switch 自动生效；搜索设置高亮。
   - 编辑器：`EditorActivity` Toolbar（noScroll）、TabLayout/EditorTabIndicator 指示器色、sora-editor 搜索条/符号栏/文件树弹窗；`LuaEditor`、`EditorColorActivity`。
   - 工具页/我的：MCP 服务页（4 个开关）、图标设计器/图标仓库、代码手册、教学手册、备份/还原。
   - 登录/注册/找回密码/签名页等 TextInputLayout 密集页；`IdeEdgeToEdge`、`GestureSafeDrawerLayout` 的手势区 insets。
4. 自绘控件只换设计令牌，不改交互：项目卡片光晕/缩放、左滑、`ProjectSwipeLayout`、分组标题 `ProjectSectionDecoration`、`EditorTabIndicator` 等。硬编码色改成角色色。
5. 搜索并替换旧 M2 样式引用：`Widget.MaterialComponents.*`、`Widget.Design.*`、`Theme.Design.*`、`Base.Theme.*` 等（库自带资源已由新 AAR 提供，但 app 自己的样式 parent 要改用 M3 对应项）。

**阶段 4——模板 MD3-lite**

1. `template/src/main/res` 新增独立的 M3 色板文件（`values/colors_m3.xml` 与 `values-night/colors_m3.xml`）；只增资源、不改 `template/stable-ids.txt`。因为模板引擎 DEX 里的类仍是 Material 1.x，**模板的主题 parent 仍用 `Theme.MaterialComponents` 系列，不要换成 `Theme.Material3`**；通过覆盖旧颜色名与设置旧控件支持的属性（`cornerRadius`、`backgroundTint`、`height`、`materialButtonStyle` 等）做出 M3 风格（MD3-lite）。
2. 在 `template/src/main/res/values/styles.xml`（和 `values-night/styles.xml`）里改 `AppTheme`（约 L27）、`ApplicationTheme`（约 L40）、`NightAppTheme`（约 L1603）的 item：M3 色板、按钮圆角 20dp/高 40dp、TextInputLayout 用旧库能支持的 M3 风格、对话框/BottomSheet 圆角；保持主题名不变（引擎 dex 里 `FusionUiCoreManger.F()` 用 `R.style.AppTheme/NightAppTheme`）。
3. 更新默认主题 JSON 为 M3 风格配色，保持字段向后兼容：
   - `app/src/main/assets/fusionproject/theme/Default_Light.json`
   - `app/src/main/assets/project/Default_Light.json`
   - `app/src/main/assets/templates.zip` 内 `drawer/theme/Default_Light.json` 与 `drawer/theme/Night.json`（重打包 zip 时保持其余 41 个条目不变，可用 Python zipfile 只替换这两个条目）
   - 可考虑新增 `Default_M3.json` 之类的模板，但旧工程打开不能崩。
4. 在真机上用 IDE 新建/打开测试工程 → 预览 → 打包 → 安装生成的 APK，验证日/夜主题、页面渲染、对话框/底部栏/导航/WebView；记录截图与日志。确认预览（app 编译的引擎源码 + Material 1.13）与打包产物（模板旧引擎 + MD3-lite 资源）在配色/圆角/基础外观上不分裂。
5. 模板侧不引入 Material 1.13 的 AAR 类/资源（避免新资源配旧类）。

**阶段 5——验收与收尾**

1. 必过命令（PowerShell，仓库根目录）：
   - `gradlew.bat :app:assembleDebug`
   - `gradlew.bat :app:checkDebugDuplicateClasses`
   - `python tools/verify_stable_ids.py`（用修正后的；PASS 且 bytecode broken=0；删项只在白名单）
   - `python tools/check_stubs.py`
   - `powershell -File tools/host-tests/run-host-tests.ps1`
   - `gradlew.bat :app:assembleRelease`（可用于非签名/非混淆验证，产物路径以 Gradle 输出为准）
   - `gradlew.bat :template:injectEngineDex`
2. 真机回归清单（`adb install -r` 后实际操作）：首页（置顶/分组/左滑/删除进回收站）、新建/导入工程、项目页三页签、清单/权限/签名、编辑器（高亮/搜索/选区/自动保存）、预览调试台、打包配置→日志→安装/分享、设置全项、MCP 服务、图标设计器/仓库、代码手册、教学手册、备份/还原、检查更新；浅色/深色/跟随系统/动态取色开/关。抓 `adb logcat` 确认无 `FATAL EXCEPTION` / `InflateException`。
3. 更新 `README.md`（MD3 变更 + 已知限制：生成应用仅 MD3-lite、模板引擎未重建）与 `MD3_UPGRADE_PLAN.md` 的状态备注。
4. 版本号：`versionCode` +1、`versionName` 升级（例如 2.1.15），在 `app/build.gradle.kts` 修改，并确认打包/检查更新逻辑不依赖写死的旧版本号。
5. 重新采集 Baseline Profile（app 与 template，需要设备；参考 `baselineprofile`/`templatebaselineprofile` 模块及 README），提交新 profile；记录 APK 体积与启动变化对比。
6. 最终汇报：改了哪些文件/结构、ID 守卫结果、真机验证证据（截图路径）、APK 路径与大小/SHA-256、已知未做项、所有备份路径。

### 验收红线

- `tools/stable-ids.txt` 既有项 ID 0 变化；jar 字节码引用的旧资源 ID 全部可解析；`template/stable-ids.txt` 原样。
- 无 duplicate class；无 jadx “Method not decompiled” 桩；`:app:assembleDebug`、模板注入、主机测试全成功。
- 真机可安装启动，首页/项目页/设置/对话框/打包流程可用；预览与打包产物日夜配色不分裂；无 FATAL EXCEPTION / InflateException。
- 全程未使用 git；每个阶段都有 `build/md3-backup/` 快照。

### 开始

先读 `MD3_UPGRADE_PLAN.md`、`app/build.gradle.kts`、`template/build.gradle.kts`、`tools/rebuild_jar.py`、`tools/verify_stable_ids.py`、`tools/gen_core_r.py`、`app/src/main/res/values/styles.xml`、`app/src/main/java/net/fusionapp/core/ui/FusionUiCoreManger.java`、`app/src/main/java/net/fusionapp/ui/view/Material3Switch.java`，确认当前状态（无 git；core/R.java 已被重生成过；守卫脚本有已知 bug），然后从阶段 0 开始直接执行。每完成一个阶段在对话里用 1–2 句汇报结果并继续，不要等待逐条确认；遇到真正阻断（如某第三方库与新版 AndroidX 不可调和、设备不可用）才停下来给出证据和可选方案。
