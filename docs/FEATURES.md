# ✨ 功能特性

> 本文档由原 README 拆分而来，详细内容保持原样。返回 [README](../README.md)。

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
