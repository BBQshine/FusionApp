![visitors](https://visitor-badge.laobi.icu/badge?page_id=BBQshine.FusionApp)


# FusionApp 2.0.0-beta8.7.2 — 逆向还原的 Android Studio 工程

本工程由工作区里的 `FusionApp_2.0.0-beta8.7.2.apk`（包名 `net.fusionapp`，versionCode 27）逆向还原而来，
目标是一个**能直接用 Android Studio 打开、编译、安装运行**的完整 Gradle 工程，而不是只能看的反编译源码。

- 反编译基准包：`FusionApp_2.0.0-beta8.7.2.apk`
- 工程产物：`app/build/outputs/apk/debug/app-debug.apk`
- 已构建验证：`:app:assembleDebug` 编译通过，资源 ID / lua / assets 与原包逐项对齐（见“验证结果”）

## 1. 工程结构

```
FA2/
├── app/
│   ├── build.gradle.kts            # AGP 配置：namespace、targetSdk 28、多 dex、stable-ids
│   ├── libs/fusionapp-libs.jar     # dex2jar 导出的“全量字节码”jar（去掉已重编的部分）
│   ├── libs/fusionapp-libs-full.jar# 原始全量 jar，仅作对照/备份，不参与编译
│   └── src/main/
│       ├── AndroidManifest.xml     # apktool 解出的清单（去掉 package 属性，改用 namespace）
│       ├── java/                   # 243 个可编译的 jadx 源码 + 新增 sync/CoreTemplateProvider.java
│       ├── res/                    # 全量资源（4510 个资源项，ID 与原包一致）
│       ├── assets/                 # 14 个资产；app.apk 在 :app 构建时自动从 template/ 同步
│       ├── jniLibs/arm64-v8a/      # 18 个 so
│       └── resources/lua/          # ★ 原包根目录的 lua/，打包后回到 APK 根目录 lua/
├── decompiled/java/                # 另外 250 个 jadx 源码：编译不过/无法反编译，仅作参考，不参与编译
├── template/                       # 打包模板工程 (:template, net.fusionapp.core)
│   ├── build.gradle.kts            # release 打包后把 engine/classes.dex 塞回并重签
│   ├── engine/classes.dex          # 模板引擎原始字节码（5,718,796 字节，不重编）
│   ├── engine/original-app.apk     # 原始模板备份（3,820,631 字节，重建 template 的基准）
│   ├── src/main/                   # res / resources/lua / jniLibs / AndroidManifest.xml
│   └── stable-ids.txt              # 模板资源 ID 表（3063 项，与原模板一致）
├── tools/                          # 逆向/校验脚本（见第 5 节）
├── build/                          # 逆向中间产物（apktool、jadx、dex2jar 输出，可删）
├── gradle/ gradlew gradlew.bat     # Gradle 8.13 wrapper
├── local.properties                # sdk.dir=D:\Android\Sdk
└── README.md
```

### 关于 `lua` 目录的位置

APK 原包根目录下的 `lua/`（22 个文件）放在 **`app/src/main/resources/lua/`**。
AGP 会把 `src/main/resources/` 的内容原样打进 APK 根目录，所以打包结果是 `lua/xxx.lua`，
和原包一致；`LuaActivity` 用 `getPackageCodePath()` 读 zip 里的 `lua/...` 条目，位置不能变。
（注意是 `resources` 复数：`src/main/resource` 不是 AGP 认识的源集，写了也不会被打包。）

`assets/app.apk` 是 IDE 打包模板（`net.fusionapp.core`），不再手工维护：每次构建 `:app` 前
都由 `:template:assembleRelease` 重新生成并覆盖（3,463,818 字节，见第 11 节）。

## 2. 为什么是“源码 + jar”混合编译

原包被 R8 混淆/裁剪过，jadx 反编译出的 492 个类里有一半没法直接编译（checked 异常未声明、
包私有 Kotlin 内部类、`??` 残留、重复简单类名导入等）。逐个硬修成本极高且容易改坏语义。

采用的策略：

1. `apktool` 解包 → 资源/清单/assets/libs 原样进 `app/src/main`；
2. `jadx` 反编译全部 5250 个 class（含 androidx/material/firebase 等第三方）；
3. `dex2jar` 把两个 dex 合成 `fusionapp-libs-full.jar`；
4. 用 `javac` 迭代编译 jadx 源码：能编的留在 `app/src/main/java`（242 个，产出 343 个 class），
   编不过的移到 `decompiled/java/` 作参考；
5. 从全量 jar 里删掉这 348 个已重编 class（及 R 类），得到 `app/libs/fusionapp-libs.jar`，
   作为“其余所有类”的字节码来源参与 dex。

这样产物里每个类只出现一次，既没有 duplicate class，又不需要给 5000 个类补源码。

## 3. 资源 ID 对齐（关键，否则运行时全错位）

原包 jar 里的字节码是 R8 处理过的，代码里的 `R.id.xxx` 已经烧成**数字常量**，
换一套资源编译顺序就会指向别的资源。工程用原包 `resources.arsc` 导出 `tools/stable-ids.txt`
（4510 条），通过：

```kotlin
androidResources {
    additionalParameters += listOf("--stable-ids", rootProject.file("tools/stable-ids.txt").absolutePath)
}
```

强制 aapt2 使用原包的资源 ID。已验证重编后 **4510 个资源 ID 全部与原包一致**
（仅 6 个 `$avd_hide_password__0` 这类名字的 `$` 被 aapt2 规范化，ID 不变）。

## 4. 为恢复字节码链接而改动的源码（8 个文件，12 处）

jadx 会给混淆成员起新名字（如字段 `f2258e`），而保留的 jar 类仍按原名字引用，直接编译会在
运行期 `NoSuchFieldError/NoSuchMethodError`。处理如下（均不改变语义）：

| 文件 | 改动 |
| --- | --- |
| `com/luajava/JavaFunction.java` | 字段 `a` → `L`（原 dex 的 `LuaActivity$4` 等按 `JavaFunction.L` 访问） |
| `net/fusionapp/editor/ui/fragment/u.java` | 补回合成桥 `public static void r(u, View)`（转调 `l(View)`） |
| `net/fusionapp/devutil/apireader/h.java` | 补回 `public e e(ViewGroup, int)`（原 `onCreateViewHolder` 的实现） |
| `net/fusionapp/g/y.java` | 枚举补 `d/e/f` 静态别名（UPDATED/NO_UPDATE/FIRST_INSTALL） |
| `net/fusionapp/devutil/apireader/m.java` | 枚举补 `d/e/f/g` 别名（NORMAL/RED/YELLOW/DARK） |
| `net/fusionapp/f/b/d.java` | 枚举补 `d/e` 别名（EMAIL/USER_NAME） |
| `net/fusionapp/core/webcore/g.java` | 字段 `f2258e→e`、`f2259f→f` |
| `net/fusionapp/editor/ui/fragment/w/l.java` | 字段 `f2549e→e` |
| `net/fusionapp/project/i/d/a.java` | 字段 `f2652e→e` … `f2655h→h` |
| `net/fusionapp/ui/GeneralActivity.java` | 字段 `f2673e→e` |
| `net/fusionapp/ui/view/c/h/b.java` | 字段 `f2755e→e`、`f2756f→f`、`f2757g→g` |

改完后用 `tools/MemberDiff.java refs` 扫描“jar 里的类引用了、重编类里却没有”的成员：**0 条悬空**。

## 5. 构建 / 安装

环境：JDK 17、Android SDK（platform 35 / build-tools 35.0.0），`local.properties` 已指向 `D:\Android\Sdk`。

```powershell
# 命令行构建 debug 包
.\gradlew.bat --no-daemon :app:assembleDebug

# 或 Android Studio：直接 Open 本目录，Sync 后 Run
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（约 12 MB，17 个 dex，未做 R8 裁剪）。
装到手机即可测试；release 包需要自己在 Android Studio 里配签名。

## 6. 验证结果（本次实测）

| 项目 | 结果 |
| --- | --- |
| `:app:assembleDebug` | BUILD SUCCESSFUL |
| 资源 ID 对比原包 | 4510 / 4510 完全一致，无缺失/新增 |
| 根目录 `lua/` | 22 个文件，SHA-256 全部与原包一致 |
| `assets/` | 14 个文件，全部一致（含 `app.apk` 3,820,631 字节） |
| 清单组件 | 37 个 application/activity/service/provider/receiver 全部能在 dex 里找到对应类 |
| dex 内部引用检查（`tools/VerifyLinks.java`） | 10014 个类，仅 4 处引用指向 API 33+ 已删除的框架方法（`WebSettings.setAppCache*`、`SSLCertificateSocketFactory.getHttpSocketFactory`、`WebChromeClient.onReachedMaxAppCacheSize`）——原包同样如此，属框架 API 移除，不是本次还原引入 |
| 原包 vs 新包 badging | 包名/版本/minSdk 23/targetSdk 28/权限/启动 Activity 一致 |

> 那 4 处框架 API：在 Android 9/10 等老系统上方法还在；Android 13+ 上这些方法被删，
> 若运行到对应代码路径（WebView 的 AppCache、旧版 SSL socket 工厂）会抛异常，
> 这与原包行为一致，本次没有额外改动。

## 7. 辅助脚本（`tools/`）

| 脚本 | 作用 |
| --- | --- |
| `make_stable_ids.py` | 从 apktool 解出的 `res/values/public.xml` 生成 `stable-ids.txt` |
| `strip_jar.py` | 从全量 jar 里删除已重编的 class + R 类，生成 `app/libs/fusionapp-libs.jar` |
| `reduce_sources.py` | 迭代 javac，把编不过的源码移到 `decompiled/java/` |
| `check_stubs.py` | 守门：`app/src/main/java` 里不允许残留 jadx “Method not decompiled” 桩 |
| `setup_template.py` | 从 `assets/app.apk` 重建 `template/`：解包 res/manifest/lua/libs + 导出 engine/classes.dex + 生成 stable-ids |
| `MemberDiff.java` | 对比重编类与原始 jar 的成员差异；`refs` 模式查悬空引用 |
| `VerifyLinks.java` | 对最终 APK（dex2jar 后）做全量内部引用解析检查 |
| `lib/asm-9.5.jar`、`lib/asm-tree-9.5.jar` | 上面两个 Java 工具依赖的 ASM |

`build/` 下的 `apktool/`、`jadx/`、`dex2jar/`、`*.log` 都是逆向过程产物，可以删；删了不影响构建
（`app/libs/fusionapp-libs.jar` 已经落盘）。

## 8. 已知限制 / 建议

- `decompiled/java/` 的 250 个文件只是参考，不参与编译；对应实现来自 jar 字节码。
  想继续“源码化”可以按需要逐个修好后从 jar 里删掉同名 class。
- release 构建目前 `isMinifyEnabled = false`；要减小体积可自行开 R8（需保留 LuaJava 反射用到的类）。
- targetSdk 保持 28（原包行为：`requestLegacyExternalStorage`、旧存储权限模型）；
  升到 33+ 需要补 `android:exported`、处理存储权限与已删框架 API。
- 未包含 `.idea/`，Android Studio 打开根目录会自动生成。

## 9. 手机测试建议顺序

1. 安装启动，确认欢迎页 → 主界面（`MainActivity`）正常；
2. 新建/打开工程，编辑器（Lua 语法高亮）输入与保存；
3. 打包运行（`assets/app.apk` 模板解包 → `files/core.apk` → 启动 `FusionActivity`）；
4. 调试桥 / 控制台（`lua/console.lua` 等根目录脚本）；
5. 登录/注册、素材选择、图标设计等二级页面；
6. 若崩溃，抓 `adb logcat`（重点看 `NoSuchMethodError`、`ClassNotFoundException`、资源 ID 错位）。

## 10. 修复记录（第二轮：点按钮闪退）

**现象**：在 IDE 里预览工程页面时，点 Lua 弹窗的“不再显示”按钮，进程直接闪退。

**日志**：

```
java.lang.UnsupportedOperationException: Method not decompiled:
    com.luajava.LuaInvocationHandler.invoke(java.lang.Object, java.lang.reflect.Method, java.lang.Object[]):java.lang.Object
    at com.luajava.LuaInvocationHandler.invoke(LuaInvocationHandler.java:141)
    at java.lang.reflect.Proxy.invoke(Proxy.java:1006)
    at $Proxy7.onClick(Unknown Source)
```

**根因**：jadx 对 `com.luajava.LuaInvocationHandler.invoke` 反编译失败，只留下一句
`throw new UnsupportedOperationException("Method not decompiled: …")` 的桩。这个类进了重编集合，
把 jar 里原本正常的字节码替换成了桩——Lua 函数绑定到 Java 接口（`setPositiveButton` 的
`DialogInterface.OnClickListener`）走的就是动态代理 → `LuaInvocationHandler.invoke`，一点按钮必崩。

同类桩一共 4 处（其余 3 个是 cglib 的 `LuaMethodInterceptor`、`LuaAbstractMethodInterceptor`
以及编辑器 `textwarrior/common/l.java` 的 `b(...)`，平时不一定触发）。

**修复**：把这 4 个文件移到 `decompiled/java/`（不参与编译），重新生成
`app/libs/fusionapp-libs.jar` 时它们会从原始 jar 恢复真实字节码；`MemberDiff refs` 复查悬空引用仍为 0。

**验证**（真机 23049RAD8C / Android 15）：
- 预览同一个页面 → 弹窗正常显示；
- 点“不再显示” → 弹窗关闭，进程存活，`logcat -b crash` 为空；
- `logcat` 里出现 `LuaInvocationHandler: invoke: Lua Function;…OnClickListener.onClick…`，
  说明代理已真正进到 Lua；随后只有脚本自身的 `main.lua:61: bad argument #1 to 'open' (string expected, got nil)`
  （`ConfinFilePath` 这个变量在该脚本里没有定义，属于脚本内容问题，不是工程缺陷）。
- 新增 `tools/check_stubs.py` 作为回归闸门，当前输出 `OK: no jadx "Method not decompiled" stubs`。


## 11. 打包模板工程（`template/`）

`assets/app.apk` 是 IDE 生成用户 App 时用的“引擎模板”（包名 `net.fusionapp.core`，单 `classes.dex`
5,718,796 字节、5173 个类）。它现在是一个独立的 Gradle 模块：

- **资源/清单/lua/so 可以直接改**：`template/src/main/res`、`src/main/resources/lua`（22 个文件）、
  `src/main/jniLibs/arm64-v8a`、`src/main/AndroidManifest.xml`。
- **引擎类不重新编译**：`template/engine/classes.dex` 是原模板的引擎字节码。原因：把 dex 经
  dex2jar 转回 jar 再交给 d8 会破坏个别类的校验器语义——实测
  `androidx.core.view.WindowInsetsCompat$BuilderImpl29` 在 Android 15 上
  `VerifyError: register v0 has type Undefined but expected Precise Reference`，模板一启动就崩。
  模板模块只有 `net.fusionapp.crash` 的 Java 源码（`CrashLogger` / `LuaErrorRecovery`）。
  `packageRelease` 之后由 `injectEngineDex` 用 D8 把 `engine/classes.dex`（dex 输入）和模块编译出的
  class 文件直接合并成**唯一的** `classes.dex`（不走 dex2jar）；最终去掉 AGP 旧签名，
  `zipalign` + `apksigner`（debug key）重新签名。详见第 43 节。
- **资源 ID 对齐**：`template/stable-ids.txt`（3063 条）通过 `androidResources.additionalParameters`
  传给 aapt2，保证重编后的资源 ID 和原模板完全一致（已比对：3063 个 ID 集合完全相同）。

### 构建顺序

`settings.gradle.kts` 里 `include(":template")`；`app/build.gradle.kts` 里：

```
:template:assembleRelease
        ↓ 产物 template/build/outputs/apk/release/template-release.apk
:app:syncCoreTemplate   → 覆盖 app/src/main/assets/app.apk
        ↓
:app:mergeDebugAssets / :app:packageDebug
```

`syncCoreTemplate` 依赖 `:template:assembleRelease`，`app:preBuild` 和所有
`merge*Assets` 任务都依赖它，所以无论从 AS 点 Run、Build APK，还是命令行 `gradlew
:app:assembleDebug`，都会先重建模板再打包 IDE。该任务是 `outputs.upToDateWhen { false }`
（每次构建都拷一次）：模板每次重签后字节会变，强制拷贝才能保证 `assets/app.apk` 与
`:template` 产物逐字节相同；内容未变时下游 `mergeAssets` 仍会命中缓存。实测改一行
`template/src/main/res/values/*` 后重新构建，模板 APK 的 `resources.arsc` 里能看到新字符串，
`assets/app.apk` 同步更新。

### 修改模板时的注意

1. 只改 `template/src/main` 下的资源/清单/lua/so，改完直接构建 `:app` 即可；
2. 如果确实要改引擎 Java 代码，目前不支持（会被 `injectEngineDex` 覆盖）。要换引擎就替换
   `template/engine/classes.dex`，然后重跑 `python tools/setup_template.py` 重建 stable-ids；
   引擎补丁必须用 apktool 改 smali 再重建 dex（仓库没有 baksmali/smali 的 CLI）。示例见
   `tools/patch_template_luaapp.py`：它把模板 `LuaApplication.onCreate` 从
   `/sdcard/AndroLua` 路径改成 `getExternalFilesDir(null)`（不再创建手机根目录文件夹），
   备份原始引擎到 `template/engine/classes-original.dex` 后覆盖 `classes.dex`；
3. `$` 开头的资源文件名（`$avd_hide_password__0.xml` 等 6 个）aapt2 不接受，`setup_template.py`
   会去掉 `$` 并同步改 `@drawable/$...` 引用——重新生成模板时不要手工把 `$` 加回来。
4. **不要打开 release 资源优化**：`gradle.properties` 里的
   `android.enableResourceOptimizations=false` 必须保留（原因见第 12 节），否则模板的 drawable
   会指向错误文件，IDE 打包出的 App 一启动就白屏。
5. 模板更新后，已安装的旧 IDE 不会自动换掉缓存 `core.apk`——由新增的
   `CoreTemplateProvider` 兜底（见第 12 节）。
6. 模板模块的 Java 源码（`src/main/java/net/fusionapp/crash/*`）由 AGP 编译，再由
   `injectEngineDex` 合并进唯一的 `classes.dex`。合并时只取模块源码编译出的 class，**排除**
   AGP 生成的 `net.fusionapp.core.R`（引擎 dex 已带同包 R，避免重复类）。目前 crash 源码不使用
   R；如果以后模块源码要引用 R 访问新增资源，需要重新处理 R 的合并。


## 12. 打包出的 APK 不执行 Lua（第三轮修复）

### 现象

用本 IDE 打包出的 APK（`myapp.ceshi`）启动后纯白屏、没有 AppBar，看起来“Lua 没跑”。logcat：

```
net.fusionapp.core.FusionActivity.onCreate
  → FusionUiCoreManger.d → FusionToolbar.setStyle → StorageLoader.loadAppImage
java.lang.Resources$NotFoundException: Drawable ...:drawable/ic_delete_24dp ...
  Caused by: ... File res/FU.xml from drawable resource ID #0x7f08006d
  Caused by: android.view.InflateException: Class not found LinearLayout
```

### 根因

模板的 release 构建走了 AGP 的 `optimizeReleaseResources`（aapt2 `--shorten-resource-paths`）。
在 Windows 上它把不同资源压成**只有大小写不同**的短名：APK 里同时出现 `res/FU.xml` 和
`res/fu.xml`，`resources.arsc` 里 drawable 指向 `res/FU.xml`，实际解出来却是 layout XML，
`FusionActivity.onCreate` 在设置顶栏图标时抛异常，UI 初始化中断，后面的 Lua 加载自然没执行。
官方原模板的资源路径是正常长名（`res/drawable/ic_delete_24dp.xml`），所以原版没这个问题。

### 修复

1. `gradle.properties` 追加 `android.enableResourceOptimizations=false`，模板重新构建；
   校验：`res/FU.xml` / `res/fu.xml` 都不再存在，648 个资源全部是可读路径。
2. 新增 `app/src/main/java/net/fusionapp/sync/CoreTemplateProvider.java`（`ContentProvider`，
   清单里 authorities=`net.fusionapp.core-template-sync`）。IDE 的 `MainActivity` 只在
   `files/core.apk` 不存在时才从 `assets/app.apk` 解模板，覆盖安装升级 IDE 时会一直用旧模板；
   这个 Provider 在启动时比较 `assets/app.apk` 与 `files/core.apk` 的 SHA-256，不一致就替换。

### 验证（真机 23049RAD8C / Android 15）

- 模板独立安装启动：无 inflate 异常（空白页是模板本身的正常表现）。
- “解包模板 + 项目 `assets/` + 重签”模拟打包 APK：页面正常渲染出 AppBar/FAB；在
  `main.lua` 末尾加探针写 `activity.getExternalFilesDir(nil)/ran.txt`，启动后文件出现
  （7 字节 `lua ran`）→ **Lua 确实执行**。
- IDE UI 里对项目 `测试` 真实点“打包”：产物 3,447,825 字节、703 entries、648 个 res、
  无 `FU.xml`、单 `classes.dex`（引擎字节码未变，sha `addbc0980346…`）；安装启动显示
  AppBar + FAB，无崩溃。
- 模板同步：把 `files/core.apk` 换成 6 字节脏文件后覆盖安装新 IDE，启动后 `core.apk`
  自动恢复为 3,463,818 字节，SHA-256 与 `template-release.apk`、`assets/app.apk` 三者一致。


## 13. 不再在手机根目录创建 `AndroLua`（第四轮）

原版 `com.androlua.LuaApplication.onCreate()` 里：

```java
this.luaExtDir = Environment.getExternalStorageDirectory().getAbsolutePath() + "/AndroLua";
new File(this.luaExtDir).mkdirs();   // 根目录 AndroLua
```

`getLuaExtDir(name)` 也会 mkdirs 子目录，间接重建父目录。按需求把 IDE 和打包模板里的这段逻辑都去掉：

- **IDE 侧**：`com.androlua.LuaApplication` 不再从 jar 提供，而是由
  `tools/make_luaapp_source.py` 生成到 `app/src/main/java/com/androlua/LuaApplication.java`；
  `tools/reduce_sources.py` 编译它，`tools/strip_jar.py` 把 jar 里的同名类删掉。`onCreate()` 改为
  `getExternalFilesDir(null)`（为空再退 `getFilesDir()`），`setLuaExtDir()` 把目录限制在 App 私有
  外部目录下。
- **模板侧**：`tools/patch_template_luaapp.py` 直接改 `build/tpl_apk` 里的
  `com/androlua/LuaApplication.smali`（同样改为 `getExternalFilesDir(null)`/`getFilesDir()`，删掉
  mkdirs），`apktool b build/tpl_apk -r` 重建 `classes.dex`（5,711,620 字节、5173 个类，与原引擎
  一致），原始引擎备份为 `template/engine/classes-original.dex`，再用新 dex 覆盖
  `template/engine/classes.dex`。模板每次 `:template:assembleRelease` 都用这个补丁过的引擎。

效果与验证：

- 引擎 dex 中已无 `"/AndroLua"` / `"AndroLua"` 字符串；`javap` 确认 IDE 编译出的
  `LuaApplication.onCreate` 只调用 `getExternalFilesDir` / `getFilesDir`，没有
  `getExternalStorageDirectory()`。
- `luaExtDir` 的语义变为“App 私有外部目录”（通常是
  `/sdcard/Android/data/<包名>/files`）。设备上旧的 `/sdcard/AndroLua` 不会被删除，但 IDE/打包后的
  App 不再创建、也不再使用它。
- `:app:assembleDebug` 成功：`app-debug.apk` 13,090,272 字节，内嵌 `assets/app.apk` 与
  `template-release.apk`（3,459,722 字节）SHA-256 完全一致；已安装到真机，功能测试由使用者完成。


## 14. 预览调试控制台（纯 Java，仅 IDE 预览可见）

需求：在 IDE 内做「测试运行调试控制台」，只在 IDE 运行预览时出现，正式打包的 App 里不能有。

实现位置（全部纯 Java，无 XML、无新依赖）：

- `app/src/main/java/net/fusionapp/debug/DebugConsole.java`：单例入口。`install()` 注册
  `ActivityLifecycleCallbacks`，只在类名为 `net.fusionapp.core.FusionActivity`（IDE 预览用的
  Activity）时挂载控制台；`onDestroy` 自动卸载。安装点是 `CoreTemplateProvider.onCreate()`
  （ContentProvider 在进程启动时最先执行之一）。
- `app/src/main/java/net/fusionapp/debug/ConsoleOverlay.java`：悬浮药丸 + 底部深色面板。
  药丸右下角不贴边、可拖动；正常绿色「调试」、有错误橙红「调试N」，N 为错误条数；点开/点关面板。
  面板支持拖拽顶部把手改高度、全屏/还原、Tab「日志/系统」、搜索框、仅错误、滚动开关、
  复制全部、导出（写到 `getExternalFilesDir("debug-logs")`）；有错误**不会**自动展开。
  日志只存在内存里，每次预览重新开始。
- `app/src/main/java/net/fusionapp/debug/LogEntry.java`：日志条目模型。
- `app/src/main/java/com/luajava/LuaStateFactory.java`：替换引擎原工厂（构建时 jar 里的同名类被
  删掉），`newLuaState()` 改为创建 `DebugLuaState`。
- `app/src/main/java/com/luajava/DebugLuaState.java`：`setGlobal()` 在引擎注册 `print` 时
  把 `print` / `error` / `assert` 换成 `ConsoleFunction`。LuaJ 参数槽整体偏移一位，所以日志参数
  从索引 2 开始取（`print` 逐个转换：userdata 走 `toJavaObject`，boolean 转 true/false，其余
  `toString`）。`error()` 记录后把**原始参数值**重新 `pushValue(2)` 再 `error()`，保持
  pcall 能拿到字符串/数字/table；`assert` 失败记录 `assertion failed!` 或用户给的消息并抛错，
  成功时把参数原样返回。

为什么打包 App 里没有：这些类只编译进 IDE 的 APK（`net.fusionapp.debug.*` 和新
`LuaStateFactory` 都在 app 源码里）；打包产物用的是 `template/engine/classes.dex`（模板引擎，
未改 LuaStateFactory），并只把工程 `assets` 注入进去，因此正式 App 不会出现药丸/面板。

构建与验证（真机 Redmi K60 Pro / Android 15）：

- `tools/reduce_sources.py` → `tools/strip_jar.py` → `gradlew.bat :app:assembleDebug` 全部成功；
  `app-debug.apk` 内 `assets/app.apk` 仍与 `template-release.apk` 一致（3,459,722 字节）。
- 真机预览：未改脚本时药丸绿色「调试」，系统 Tab 显示
  「调试控制台已启用（仅测试运行时显示）」「Lua 钩子已安装 (print / error / assert)」；
  脚本里的 `print("floating action button click")`、`print("smoke", 123, true, nil)` 都进「日志」。
- 触发 `error("boom from lua")` 后药丸变橙红「调试1」，日志出现红色 `E boom from lua`，
  面板标题「共 4 条 · 错误 1」；全屏/还原、关闭都正常。
- 测试工程 `zz_debug_test` 已从手机删除（不影响原有 `测试` 工程）。

注意：如果以后修改了 `com.luajava.LuaStateFactory` 或新增/删除 Java 源文件，仍需按顺序跑
`tools/reduce_sources.py`（刷新 `build/compiled-classes.txt`）和 `tools/strip_jar.py`，
否则 jar 里的旧类可能和源码重复。

### 14.1 运行时错误 / 语法错误的捕获（2026-12-14 补）

只替换 `print/error/assert` 只能抓到脚本**主动调用**的报错；`nil.x`、`nil()`、
`bad argument` 这类是 Lua 虚拟机抛的，引擎用 `LuaState.pcall()` 执行、再把错误交给
`sendError()`（logcat 的 `fa2`、Toast），完全不经过 Lua 全局函数，所以控制台看不到。
现在在 `DebugLuaState` 里追加：

```java
@Override
public synchronized int pcall(int nArgs, int nResults, int errFunc) {
    int status = super.pcall(nArgs, nResults, errFunc);
    if (status != 0) {
        // 引擎在 pcall 前把 debug.traceback 当 message handler，错误文本已在栈顶；
        // 只读不弹栈，引擎自己的 sendError/Toast 逻辑保持原样。
        DebugConsole.logLua(true, readTopError(status));
    }
    return status;
}

@Override public synchronized int LloadFile(String path)      { ... 非 0 时记录 ... }
@Override public synchronized int LloadString(String code)    { ... 非 0 时记录 ... }
@Override public synchronized int LloadBuffer(byte[] b, String name) { ... 非 0 时记录 ... }
```

- `pcall` 覆盖页面加载、按钮/事件回调（`runFunction` 内部走 `LuaObject.call_aux` → `pcall`）。
- `LloadFile/LloadString/LloadBuffer` 覆盖**语法错误**（引擎先 load 再 pcall）。
- 读错误文本用 `isString(-1) ? toString(-1) : typeName(type(-1)) + ": " + toString(-1)`，
  异常时降级成 `Lua error (status N)`，保证不会因为取错误文本本身崩掉预览。
- 用户脚本里自己写的 Lua 级 `pcall` 不会经过这里（那是虚拟机内部），因此不会把
  「用户已经处理过的错误」误报成红色错误。
- 真机验证（zz_err 工程，真机 Android 15）：
  - `local t = nil; t.x = 1` → 药丸「调试1」，日志红色
    `E .../zz_err/pages/main/main.lua:3: attempt to index a nil value (local 't')` +
    `stack traceback: ...:3: in main chunk`。
  - `function (` → 药丸「调试1」，日志红色
    `E .../main.lua:2: <name> expected near '('`。
  - 两种错误都只产生一条控制台记录（引擎的 fa2/Toast 照旧，不重复进控制台）。
- 已知边界：引擎 `h.java` 里 `luaThread.call(...)`（协程 resume 的 Java 调用）不走 pcall，
  其错误仍只出现在引擎自己的报错里；普通页面/回调/定时器路径已覆盖。

### 14.2 日志分割线

面板列表里每条记录之间加了一条 1dp 的分割线（`0x26FFFFFF`，上下各 6dp 间距），
在 `ConsoleOverlay.renderEntries()` 里生成：第一条之前不加，之后每条前插入一个 `View`。
多行内容（如运行时错误的 `stack traceback:`）仍属于同一条记录，作为一个整体显示在两条分割线之间。

顺带修了一个会被分割线测试暴露的问题：显式 `error()/assert()` 之前会「自己记一条 + 引擎 pcall
再记一条」。现在 `DebugLuaState` 里用一个 `errorRaisedFromHook` 标记，`pcall` 返回非 0 时
如果这条错误已经由 ConsoleFunction 记录，就跳过，避免重复；如果错误被脚本自己的 Lua 级
`pcall` 捕获（Java `pcall` 返回 0），标记会清掉，不会误吞后面的错误。

### 14.3 调试台捕获报错后不再弹引擎的 Toast

引擎（`net.fusionapp.core.h`）的错误提示是 `sendError()` → 私有方法
`public void n(String, Exception)` → `Toast.makeText(this.d, ...).show()`。这个类是构建时
来自 `app/libs/fusionapp-libs.jar`（dex2jar），源码没参与编译，改不了 Java 源码，于是用 ASM 在
jar 里把这个方法**整段替换成一次静态调用**：

```text
aload_0; getfield h.d Landroid/app/Activity;
aload_1; aload_2;
invokestatic net/fusionapp/debug/DebugConsole.showEngineError(
        Landroid/content/Context;Ljava/lang/String;Ljava/lang/Exception;)V
return
```

配套实现：

- `DebugConsole.logLua(error=true, ...)` 时记 `lastErrorCapturedAt`（`SystemClock.uptimeMillis()`）。
- `DebugConsole.showEngineError(ctx, where, exc)`：如果距上次捕获 < 1500ms，只打一行
  `FA2Debug: engine error toast suppressed (already captured): <where>` 然后直接返回；
  否则按原样 `Toast.makeText(ctx, where + ":" + exc.getMessage(), SHORT).show()`。
  这样「控制台没收到的引擎错误」（极少数、比如协程 resume 那一路）仍然有 Toast，不会静默丢失。

补丁工具与流程：

- 源码 `tools/PatchEngineToast.java`（依赖 `tools/lib/asm-9.5.jar`、`asm-tree-9.5.jar`）。
- 对当前 jar（已 strip 过）执行一次：把 `net/fusionapp/core/h.class` 的 `n` 方法替换后写回。
- `tools/strip_jar.py` 是「基于当前 jar 删掉重编译类」，所以补丁会保留；**只有**从
  `app/libs/fusionapp-libs-full.jar` 重新生成 jar 时才需要再跑一次补丁。
- 正式打包的 App 用的是 `template/engine/classes.dex`（模板引擎，没打这个补丁），
  因此用户安装的 App 里报错 Toast 照旧，不受影响。

真机验证（zz_err2：`error("toast should be gone")`）：

- logcat：`fa2: from:doFile,msg:...Runtime error: toast should be gone` 之后紧跟
  `FA2Debug: engine error toast suppressed (already captured): doFile`。
- 截图瞬间没有 Toast 浮层，药丸是橙红「调试1」，面板里 `E toast should be gone` 正常记录。

## 15. 模板（打包出来的 App）崩溃日志

### 15.1 模板（打包出来的 App）崩溃日志

需求：Lua 层报错 + Java 层致命错误都记录到 App 外部私有目录的 `crash/`，按时间戳一个文件；
Lua 报错不再弹 Toast。

**Lua / 引擎错误**（新增）：

- `CrashLogger`（`template/src/main/java/net/fusionapp/crash/CrashLogger.java`）写
  `<外部私有目录>/files/crash/lua-yyyyMMdd-HHmmss-SSS.log`，内容：time / kind / pid+thread /
  错误来源 / 完整堆栈。
- 引擎 `c.a.a.d.run()`（`sendError` 里那个弹 Toast 的 Runnable）被 ASM/apktool 改成：
  `instance-of LuaException` 时调用 `CrashLogger.logError(...)` 后直接返回（**不弹 Toast**）；
  非 Lua 的引擎错误保持原来的 Toast。
- 引擎 `c.a.a.h.b()` 的 `LuaException` catch 原本 `sendMessage()`（也是 Toast），同样改成
  `CrashLogger.logError(...)`。
- `FusionApplication.onCreate()` 里调用 `CrashLogger.init(this)`，让后台线程也能定位目录。
- `CrashLogger` 编译进模板模块的 class；`:template:assembleRelease` 的 `injectEngineDex`
  用 D8 把它与 `template/engine/classes.dex` 合并成唯一的 `classes.dex`（见第 43 节）。

**Java 致命错误**：模板引擎本来就有 `com.androlua.CrashHandler`（`LuaApplication.onCreate`
安装），它已经往**同一个** `files/crash/` 写 `crash-<日期>-<时分秒>-<纳秒>.log`（设备信息 +
完整堆栈）。所以没有再加第二个 uncaught handler（会一次崩溃写两个文件）；实测强制
`FusionApplication.onCreate` 抛异常，目录里只有引擎的 `crash-2026-12-14-...log`，含完整堆栈。

**验证**（崩溃日志测试工程，`error("lua crash test")`）：

- 打包安装后启动：`files/crash/lua-20261214-013451-349.log`（1612 字节）出现，内容含
  `engine error, from=doFile` 与 `com.luajava.LuaException: Runtime error: lua crash test` 堆栈；
- logcat：`FusionCrash: log written: .../lua-...log`，**没有 Toast 窗口**（截图无浮层）；
- 引擎自带 Java 崩溃：强制抛 `RuntimeException`，`files/crash/crash-...log` 正常生成。

**重建顺序**（改动引擎 dex 时）：
`tools/setup_template.py` → `tools/patch_template_luaapp.py` → `tools/patch_template_crash.py`
→ `gradlew :template:assembleRelease` → `gradlew :app:assembleDebug`。

## 16. IDE 覆盖安装时自动重新解压资源

**问题**：原版 IDE 只在 `MainActivity` 启动线程里判断“首次安装/版本升级”才解压资源，判定依据是
`SharedPreferences` 里的 `current_version_key` 与当前 `versionCode` 比较（`net.fusionapp.g.y`）。
同版本覆盖安装（重新安装、开发时反复装 debug 包）得到的是 `NO_UPDATE`，于是 `files/core.apk`、
`app_lua/`、`files/templates`、`files/modules` 等一直是旧的，打包仍然用旧模板；只有清数据
（prefs 被清 → `FIRST_INSTALL`）才会重新解压。

**修复**：`net.fusionapp.sync.CoreTemplateProvider`（manifest 里已有的
`net.fusionapp.core-template-sync` provider）在每次进程启动、UI 之前同步执行：

1. 计算安装签名：`versionCode|versionName|lastUpdateTime|base.apk length|base.apk mtime`；
2. 与外部私有目录的 `files/.ide-assets` 标记比较，并检查 `core.apk`、`app_lua`、
   `app_fusionproject`、`files/templates`、`files/modules` 是否齐全；
3. 任一不符（覆盖安装、升级、降级、清数据、目录被删）就重新解压（material-icons 仍按原逻辑由图标界面首次打开时懒加载，不在启动时展开）：
   - `assets/app.apk` → `files/core.apk`（先写 `.sync` 临时文件再 rename）；
   - APK 根 `lua/…`（22 个运行时脚本）+ `assets/lua/…` → `app_lua/`；
   - APK 内 `assets/fusionproject/…` → `app_fusionproject/`；
   - `assets/templates.zip` → `files/templates`；
   - `assets/modules.zip` → `files/modules`；
4. 最后写标记文件（写成功才算完成，失败下次启动重试）；全程 try-catch，异常不影响启动。

因此**不再需要手动清 IDE 数据**：装上新 IDE 后第一次启动就会把模板/脚本/模板库/模块刷新到
新版本，随后 `MainActivity` 自己的首次安装逻辑即使跳过也不影响结果。

**验证**（Redmi K60 Pro，覆盖安装，不清数据）：

- 同版本重装 + 修改 `assets/lua/editor.lua`：启动后 `app_lua/editor.lua` 出现新内容；
- 同版本重装 + 修改 APK 根 `lua/util.lua`：`app_lua/util.lua` 更新（zip 前缀解压路径生效）；
- 重新构建模板并给模板加一个测试权限：重装 IDE 后 `files/core.apk` 的 sha256 变化，
  `aapt2 dump permissions` 能看到新权限；恢复模板后再次覆盖安装，`core.apk` 又刷回正式版本，
  且与 `assets/app.apk` 的 sha256 完全一致；
- 预览工程正常（调试台、页面渲染无回归）。

## 17. 去掉外部私有目录里自动生成的 `PublicKey` / `PrivateKey` 空文件夹

**现象**：每次启动 IDE，`Android/data/net.fusionapp/files/` 下都会出现两个空目录
`PublicKey`、`PrivateKey`。

**根因**：这是 AndroLua 遗留的死代码 `com.androlua.util.RSASecurity` 的静态初始化干的：

```java
PUBLIC_KEY_FILE  = LuaApplication.getInstance().getLuaExtDir("PublicKey");
PRIVATE_KEY_FILE = LuaApplication.getInstance().getLuaExtDir("PrivateKey");
```

`getLuaExtDir(String)` 在返回路径前会 `mkdirs()`（引擎里这个方法本来就是给“取一个子目录并确保存在”
用的），所以只要这个类被初始化，两个空目录就出现了。IDE 启动时有一处类清单/API 索引的预热逻辑
会把 `com.androlua.util.RSASecurity` 也加载一遍，于是每次启动都会创建。

而且这段功能从来就没生效过：`generateKeyPair()` 用 `FileOutputStream` 往这两个路径写序列化密钥，
可它们已经是**目录**，写入必然抛 `FileNotFoundException`，异常又被吞掉——所以目录里永远是空的，
删掉不影响任何功能。

**修复**（两层）：

1. **不再创建**：用 ASM 改 `app/libs/fusionapp-libs.jar` 里 `com/androlua/util/RSASecurity.class` 的
   `<clinit>`，把 `getLuaExtDir("PublicKey")` 换成 `getLuaExtDir() + "/PublicKey"`（`PrivateKey` 同理）。
   字段值完全不变（仍是 `<filesDir>/PublicKey`），只是不再触发 `mkdirs()`。补丁源码在
   `tools/PatchRsaSecurity.java`，重新生成 jar 后执行：

   ```powershell
   javac -encoding UTF-8 -cp "asm-9.5.jar;asm-tree-9.5.jar" -d build\tools tools\PatchRsaSecurity.java
   java -cp "build\tools;asm-9.5.jar;asm-tree-9.5.jar" PatchRsaSecurity app\libs\fusionapp-libs.jar build\libs-rsa.jar
   move /Y build\libs-rsa.jar app\libs\fusionapp-libs.jar
   ```

2. **清掉旧安装留下的空目录**：`CoreTemplateProvider` 启动时检查这两个目录，若存在且为空则删除
   （只删空目录，绝不碰有内容的目录）。

**验证**（Redmi K60 Pro）：先手动删掉两个目录 → 覆盖安装新 IDE → 启动、打开工程、运行预览 →
`files/` 下不再出现 `PublicKey` / `PrivateKey`；IDE 功能、预览、打包均正常。模板（打包出来的 App）
不包含这段类清单预热逻辑，本来就不会生成这两个目录，因此模板无需改动。

## 18. 打包时不再把 `icon.png` 留在 `assets` 里

**现象**：IDE 打包会先把工程里的 `icon.png` 复制到模板的 `res/drawable/icon.png`（作为启动图标），
再整包把工程目录复制进 `assets/`，于是产物 APK 的 `assets/icon.png` 也会多出一份。

**处理**：只删 `assets/icon.png`，`res/drawable/icon.png` 仍然保留（用户要求的行为不变）。

实现方式：ASM 给 `net/fusionapp/project/c.class` 的私有方法 `h()V` 打补丁。`h()` 的流程是
「复制工程 → 替换 `res/drawable/icon.png` → `LuaUtil.zip(build_temp)`」，补丁在
`FileUtils.copyFile`（`org/apache/commons/io/b.g`）之后、zip 之前插入：

```java
new File(buildTemp, "assets/icon.png").delete();
```

注意字节码里 `build_temp` 在这一点是 **local slot 3**（slot 4 是工程图标源文件），补丁就是取 `v3`。
文件不存在时 `delete()` 返回 false，不影响没有图标的工程。

补丁源码 `tools/PatchBuilderAssetsIcon.java`。`app/libs/fusionapp-libs.jar` 现在是
`strip_jar + 三个 ASM patch` 的产物，可用 `tools/rebuild_jar.py` 从
`app/libs/fusionapp-libs-full.jar` 一键重建（依次打 toast hook、RSASecurity、本补丁）。

**验证**（工程 `测试` 带 11091 字节的 `icon.png`）：

- 打包产物 `assets/` 只剩 7 项（app.json、images、pages、theme），**没有 `assets/icon.png`**；
- `res/drawable/icon.png` 仍在，大小 11091，sha256 与工程里的 `icon.png` **完全一致**；
- 安装产物 APK 启动正常（AppBar + 页面渲染），无崩溃。

## 19. 打包应用白屏自愈：遇到 `Invalid base64 text` 就 recreate()

**现象**：打包出来的 App 偶发白屏，日志为 `doFile:Runtime error: Invalid base64 text`，栈里只有 `require`。

**原因**：打包产物里的 Lua 是 `=` 开头的 base64 chunk；运行期 [libluajava.so](build/apktool/lib/arm64-v8a/libluajava.so) 里被改写的 `luaL_loadbufferx` 对 `=`、`\x1B`、`\x1C`、明文四种格式分流，以 `=` 开头但解不出内容（空文件/只剩 `=`）就报这个错。典型来源是打包期写入/改名失败，或 `.aly` 延迟转换与 zip 的竞态（见第 16 节末尾）。

**处理**：在模板的 sendError 路径（`c.a.a.d.run()` 的 LuaException 分支，已有 CrashLogger 调用之后）加判断：异常 message 包含 `Invalid base64 text` 时，调用

```java
net.fusionapp.crash.LuaErrorRecovery.maybeRecover(activity, from, error);
```

实现见 [`LuaErrorRecovery.java`](template/src/main/java/net/fusionapp/crash/LuaErrorRecovery.java)：延迟 300ms 后 `activity.recreate()`。**每个进程只重试一次**（静态标记），避免真损坏的文件导致 recreate 死循环；第二次只记 `FusionLua` 日志。编译后这个类由 `injectEngineDex` 合并进模板唯一的 `classes.dex`，引擎字节码通过补丁调用它（`tools/patch_template_crash.py` 步骤 1b）。

**构建顺序**：`setup_template.py` → `patch_template_luaapp.py` → `patch_template_crash.py` → `:template:assembleRelease` → `:app:assembleDebug`（asset 自动同步）。

**验证**（本机，未安装到手机）：

- `template-release.apk` 3,500,740 字节；`classes.dex` 5,711,852 字节（含 `maybeRecover` 调用）；`classes2.dex` 153,704 字节（含 `LuaErrorRecovery`）；
- `app-debug.apk` 18,894,279 字节，其 `assets/app.apk` 与 `template-release.apk` **字节完全一致**（sha256 均为 `2fd1ee35babc2ef8…`）。

**注意**：这是“自愈”而非根因修复。若打包产物里的文件确实损坏，第一次 recreate 后仍会报错但不再重启；要彻底解决仍需在打包侧加校验（zip 前检查每个 .lua 的首字节与 base64 可解码性，失败就中止并报文件名）。

## 20. 代码编辑页的“文件”从溢出菜单改为工具栏图标

**需求**：把代码编辑页（`LuaFragmentEditor`）溢出菜单里的“文件”提出来常驻工具栏，图标用提供的文件夹 SVG。

**改动**：

- [`lua_editor_menu.xml`](app/src/main/res/menu/lua_editor_menu.xml)：`menu_editor_file` 增加 `android:icon="@drawable/ic_editor_folder"` 与 `app:showAsAction="always"`（原条目无 icon、无 showAsAction，所以进溢出）。ID 不变，`LuaEditorFragmentEditor` 里现有的 `R.id.menu_editor_file` 点击处理（打开文件浏览弹窗）无需改动。
- 新增图标 [`ic_editor_folder`](app/src/main/res/drawable-xxhdpi/ic_editor_folder.png)：提供的 `ic_local_folder_5efb24.svg` 实际是 90×90 的 PNG（黑色剪影 + 透明底），直接使用会在深色工具栏上看不见，因此按 alpha 重着色为白色，并生成 mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi 五档（24/36/48/72/96 px）。

**验证**（Redmi，装 app-debug 实测）：代码页工具栏依次为 ▶、撤销、重做、**文件夹图标**、⋮；点文件夹弹出“文件浏览”弹窗（`.../projects/测试一下/pages/main`，列出 control.json/main.lua/view.json）；溢出菜单只剩“代码 / 转到 / 辅助 / 创建模块”，不再有“文件”。

## 21. 代码编辑页“偶发不自动保存”修复

**现象**：在代码页改完代码，有时回到工程列表/切后台再进来，发现改动没落到 `main.lua` 里。

**原因**（`LuaEditorFragmentEditor` 反编译源码）：

1. 所谓“自动保存”其实只有一个 `p0()`，调用点全是生命周期/切文件：`onPause`、`onStop`、`onDestroy`、`onDestroyView`、`onDetach`、`q0()`（切文件）、运行/导入分析。**编辑过程中没有任何保存**，也没有 TextWatcher（`LuaEditor` 是自绘 View，不是 EditText）。
2. `p0()` 写盘是 `org.apache.commons.io.b.s(file, text)`，失败只 `printStackTrace()`，用户完全无感；且没判空，生命周期回调早于视图创建时会空指针。
3. 进程被系统/用户从最近任务直接杀掉时，可能等不到 `onPause`，最后一次编辑就丢了。

**改法**：把 `LuaEditorFragmentEditor` 从 jar 拉进源码编译（`app/src/main/java/net/fusionapp/editor/ui/fragment/LuaEditorFragmentEditor.java`，含 6 个内部类），然后：

- 加 1.5 秒防抖自动保存：`Handler` + `mAutoSaveTick`，`onResume` 启动、`onPause`/`onDestroyView`/`onDestroy`/`onDetach` 停掉；每次 tick 对比 `d.getText()` 与 `mLastSavedText`，有变化才写盘。
- `p0()` 改为判空（`d`、`f2433f`、`n`、`m`）、写盘失败 `Log.e` 记录；切文件 `q0()` 加载成功后重置 `mLastSavedText` 基准，避免刚打开就被回写。
- 修复 jadx 反编译残留：`ClassDetailsActivity.f2358j` → `ClassDetailsActivity.j`（`ClassDetailsActivity$a` class 文件 javac 读不了，改为直接构造 `Intent` + `arg_class_path`）、`v.b.f2476h` → `v.b.h`、两处 `catch (IOException)` → `catch (Exception)`。
- `tools/strip_jar.py` 从 `app/libs/fusionapp-libs.jar` 中去掉这 7 个 class（jar 10,368 项），改由源码提供。

**验证**（Redmi 实测）：输入 `AUTOSAVE777` 后**不离开页面**，约 2 秒后磁盘文件已更新；输入 `PAUSETEST1` 后立刻按 Home，`onPause` 也落盘；退出编辑器无崩溃；`reduce_sources` 编译 378 个 class、`:app:assembleDebug` 成功。

⚠️ 以后改动这些类时，构建顺序是 `tools/reduce_sources.py` → `tools/strip_jar.py` → `gradlew :app:assembleDebug`（jar 已不再包含编辑页的 7 个 class，直接重跑 `rebuild_jar.py` 需重新剥一次）。

## 22. 应用栏「菜单项」点 + 卡死：缺 `R$styleable`，对话框 inflate 崩溃

**现象**：编辑页 → 应用栏 → 菜单项右侧「+」，界面卡死/闪退（用户报“选择菜单项卡死”）。

**日志**（Redmi）：

```
android.view.InflateException: Binary XML file line #12 in net.fusionapp:layout/dialog_project_add_menu:
    Error inflating class net.fusionapp.ui.view.AlertMessageView
Caused by: java.lang.NoClassDefFoundError: Failed resolution of: Lnet/fusionapp/R$styleable;
    at net.fusionapp.ui.view.AlertMessageView.b(...)
```

**根因**：`AlertMessageView` 是 jar 里的自定义 View，inflate 时读 `R.styleable.AlertMessageView`。但：

- AGP 生成的 `app/build/intermediates/compile_and_runtime_not_namespaced_r_class_jar/debug/processDebugResources/R.jar`
  只有 `R$anim…R$xml` + `R` 共 20 个 class，**不含 `R$styleable`**；
- 而 `tools/strip_jar.py` 之前把所有 `net.fusionapp.R*` 从 `app/libs/fusionapp-libs.jar` 都剥掉了；
- 两边一叠加，class dex 里就没有 `Lnet/fusionapp/R$styleable;`，任何用到 styleable 的自定义 View 都会崩。

**修法**：

- `tools/strip_jar.py`：新增 `KEEP_R = 'net.fusionapp.R$styleable'`，`is_r_class()` 对它返回 False；strip 完若 jar 里仍缺，就从 `app/libs/fusionapp-libs-full.jar` 补一条（原始资源 ID 与重编译资源完全一致，直接沿用安全）。
- 新增 `tools/inject_styleable.py`：单独把 full jar 的 `net/fusionapp/R$styleable.class` 注入当前 jar（本次修复时用了一次）。

**验证**（Redmi 实测）：

- `app/libs/fusionapp-libs.jar` 10,369 项，含 `net/fusionapp/R$styleable.class`；
- `app-debug.apk` 的 `classes17.dex` 中能搜到 `Lnet/fusionapp/R$styleable;`；
- 点「+」弹出「菜单项」面板（标题/溢出图标/注意/完成），无崩溃；
- 输入 `Menu4` → 完成，`view.json` 的 `toolbar.menus` 多出 `{"title":"Menu4","type":1}`（列表区域只显示前几项，往下还有 OverflowButton/TestMenu/Menu4）。

⚠️ 以后不要重新跑 `tools/rebuild_jar.py` 后忘记 `strip_jar.py` 的新逻辑；两者都保留 styleable 才安全。

## 23. 代码编辑器替换为 sora-editor（Rosemoe）

**需求**：把 IDE 的代码编辑器换成 [sora-editor](https://github.com/Rosemoe/sora-editor)，要代码高亮、代码补全，尽量不改变现有行为；只做工程改动，不构建 APK、不操作手机。

**接入方式**
- `app/libs/editor-0.24.4.aar`：sora-editor 0.24.4 原版 AAR（保留 AAR 形式，AGP 才会合并它的 `res/` 并生成 `io.github.rosemoe.sora.R`；实测 `linked-resources-binary-format-debug.ap_` 里含 `res/anim/anim_diagnostic_tooltip_window_enter.xml` 等）。
- `app/libs/kotlin-stdlib-2.2.21.jar`、`app/libs/collection-1.5.0.jar`：sora 的编译期依赖（collection 用 `collection-jvm` 变体，KMP 的 `collection-1.5.0.jar` 只有元数据没有 class）。
- `app/build.gradle.kts` 直接 `implementation(files("libs/..."))` 引入，不新增 Maven 仓库。
- `tools/strip_jar_sora.py`：从 `fusionapp-libs.jar` 移除与 kotlin-stdlib 重复的 9 个 kotlin 类，以及全部 `androidx/collection/**`（改用 collection-jvm 1.5.0，sora 需要 `IntSet`/`MutableIntObjectList` 等新类）。

**替换点**
- 新增 [`LuaEditor.java`](app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaEditor.java)：保留原 FQCN，改为 `FrameLayout` 包一个 `CodeEditor`；旧 TextWarrior 公开方法全部保留并转接：
  `setText/getText`（返回 `SoraDocument extends f`，保持 `getText():f` 的字节码签名，`toString()` 给正文）、`setSelection/getSelectionStart/getSelectionEnd`、`J0/B0/W0/h1/b1/e1/g1/a1/X0/Y0/v0/f1`、`P()`（用原工程 `common.a.c(text,0)` 格式化）、`v(g)`（选区回调，转 sora `SelectionChangeEvent`）、`c1()/d1()`（保存到 filePath）、颜色/字体 setter（映射到 `EditorColorScheme`）。
- 新增 [`LuaAnalyzeManager.java`](app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaAnalyzeManager.java) + [`LuaSpans.java`](app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaSpans.java)：整篇词法分析（注释/长字符串/引号串/数字/关键字/运算符），按行产出 `Span`，深色 `SchemeDarcula` / 浅色 `SchemeEclipse`。
- 新增 [`LuaLanguage.java`](app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaLanguage.java)：`Language` 实现，补全只给 Lua 关键字 + 常用内置函数（`string./table./math./os./io./coroutine./luajava.` 等），前缀匹配后 `SimpleCompletionItem`。
- `tools/strip_jar.py` 的 `compiled-classes.txt` 追加了 `net.fusionapp.ui.view.luaeditor.LuaEditor`，把 jar 里的旧 LuaEditor 去掉，避免同名类双份。

**兼容性**
- `LuaEditorFragmentEditor`（源码）里用到的 `F().P()`、`d.v(new a())`、`J0/W0/B0/e1/getText/setText/setSelection/getSelectionStart/getSelectionEnd` 都已提供。
- jar 内对 LuaEditor 的引用只有 `EditorActivity.c1()` 与 `LuaDebugActivity.getText()`，签名不变。
- TextWarrior 旧类 `a.a.a.e` 等仍由 jar 提供，但不再作为父类（`e` 继承 `View`，装不下子编辑器）；因此改为 FrameLayout + 兼容方法。

**验证（未构建 APK，仅编译）**
- `gradlew :app:compileDebugJavaWithJavac -x syncCoreTemplate -x :template:assembleRelease` → BUILD SUCCESSFUL（379 个源码 class）。
- `R.jar` 含 `io/github/rosemoe/sora/R$*.class`；链接资源含 sora 的 anim/drawable。
- `fusionapp-libs.jar` 10,329 项，无 kotlin 重复类、无 `androidx/collection/**`。

⚠️ 后续若重新执行 `tools/rebuild_jar.py`，需要再跑一次 `tools/strip_jar_sora.py` + `tools/strip_jar.py`；sora AAR 升级时注意 `Language`/`Styles` 接口可能变化。LGPL-2.1：以 AAR 形式链接使用，修改 sora 源码时需回馈。

## 24. 修复“格式化”菜单（sora-editor 迁移后）

### 现象
编辑页菜单里的“格式化”点了没反应。

### 原因
旧编辑器 `a.a.a.e.P()` 调用 `common.a.c(text, this.o)`，`o` 是缩进宽度，初始化 `this.o = 4`。
迁移到 sora 后 `LuaEditor.P()` 里误传了 `0`，`a.c(..., 0)` 每级缩进生成 0 个空格，等于只把多余空白压掉、没有任何缩进，看起来就是“没格式化”。

### 修改
`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaEditor.java`：
- `P()` 改为 `a.c(src, 4)`；空/无变化直接返回；`setText` 后把光标按原位置 clamp 回去。
- 仍保留 `J0(false)`（先收键盘），与旧行为一致。

`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaLanguage.java`：
- 实现 `getIndentAdvance(content, line, column)`：sora 回车时用“当前行已有缩进 + 返回值”作为新行缩进。
- 行尾是 `then/do/function/else/repeat/{/(` → `+4`；行首是 `end/else/elseif/until/}` 或 `)` → `-4`；判断前先去掉 `--` 注释，避免误触发。

### 说明/限制
- `common.a.c` 是**逐行**重排：只统一缩进、压缩多余空格，不会把 `if b then print(2) end` 拆成多行，也不会重排二元运算符——这与旧编辑器完全一致。
- 格式化会重建文档（撤销栈的行为与旧版相同），光标会尽量保持在原位置。
- 已用 JVM 直接跑 `common.a.c` 验证：4 空格缩进、嵌套 `if` 正确、注释与长括号字符串原样保留。

### 验证（未构建 APK，仅编译）
- `gradlew :app:compileDebugJavaWithJavac -x syncCoreTemplate -x :template:assembleRelease` → BUILD SUCCESSFUL。

## 25. 修复“粘贴关键字表卡死”

### 现象
在编辑页一次性粘贴一段多行 Lua 关键字（如 `and break do ...`）后界面卡死。

### 根因
`LuaAnalyzeManager` 原来给**每一行**都先塞了一个 `column=0` 的默认 `Span`，随后词法扫描又把关键字/注释的 `Span` 加在同一列（行首正好是关键字或 `--` 时就是两个 `column=0`）。

sora 的 `TextRow.handleMultiStyledText()`（`io/github/rosemoe/sora/graphics/TextRow.java:922-945`）按 Span 列号推进：

```java
int segmentEnd = spans.get(spanIndex + 1).getColumn();
segmentEnd = Math.min(end, segmentEnd);
...
lastEnd = segmentEnd;   // 两个 Span 同列时 segmentEnd == lastEnd → 永远不前进
```

列号相同 → `lastEnd` 不再增加 → `while (lastEnd < end)` 死循环，主线程渲染卡死。

### 修改
- `LuaAnalyzeManager`：
  - 不再预置默认 Span；扫描结束后 `fillDefaultSpan()` 只在“行首没有 Span”时补一个 `column=0` 的默认 Span。
  - 保证行内 Span 列号严格递增（扫描本身是从左到右，天然递增）。
- `LuaSpans` 构造时增加兜底 `sanitize()`：
  - 同列 Span 只保留后加入的（更具体的样式，比如关键字）；
  - 倒序列号的 Span 丢弃；
  - 空行 / 首列不为 0 的行补默认 Span。

### 验证（未构建 APK）
- JVM 直接反射调用 `LuaAnalyzeManager.analyze()` 跑关键字表 + 注释 + 长字符串：
  `OK lines=8 spans=30`（每行首 Span 都在 0 列、列号严格递增，不再有重复列）。
- `LuaSpans` 单测：构造 `[0,0,4]` → 输出 `[0,4]`，空行输出 `[0]`。
- `gradlew :app:compileDebugJavaWithJavac -x syncCoreTemplate -x :template:assembleRelease` → BUILD SUCCESSFUL。

## 26. 修复“进入代码页首帧崩溃”

### 现象
点进代码编辑页立即 `java.lang.IndexOutOfBoundsException: Index -1 out of bounds for length 0`，堆栈在 `io.github.rosemoe.sora.graphics.TextRow.handleMultiStyledText(TextRow.java:933)`。用户侧看起来像“卡死”。

### 根因
sora 的渲染发生在分析（后台线程）产出 `Styles` 之前或行数尚未追平的时候。原 `LuaSpans.ReaderImpl.getSpansOnLine(line)` 对越界行返回 `new ArrayList<>()`：

```java
int spanIndex = CollectionUtils.binarySearch(...);  // 空表 → -1
Spans span = spans.get(spanIndex);                  // → IndexOutOfBounds
```

### 修改
`LuaSpans.java`：
- 增加静态 `DEFAULT_LINE = Collections.singletonList(SpanFactory.obtainNoExt(0, TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL)))`。
- `ReaderImpl` 统一走 `safeLine(index)`：越界 / null / 空列表都返回 `DEFAULT_LINE`，`getSpanCount()` 也永远不会是 0。

### 验证（真机 Redmi 35c667d1）
- 安装后用“工程 → 测试 → 代码”进入编辑页：正常渲染高亮，无崩溃。
- 输入文本 `abc`、行首输入 `end`、撤销，均正常；重复进出代码页两次均正常。
- `adb logcat -b crash` 无新增记录。

## 27. 修复多行注释/长字符串“后面没有颜色”

### 现象
```lua
--[[
多行注释
]]
local a = 1
```
`--[[` 起始行有颜色，中间行和 `]]` 所在行没有注释色；`[[ ... ]]` 长字符串同理。

### 根因
`LuaAnalyzeManager.analyze()` 扫描跨行注释/长字符串时，只在**起始行** `addSpan(startLine, startCol, STYLE_*)` 一次，中间行与结束行没有任何 Span，渲染时按默认文字色绘制。

### 修改
`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaAnalyzeManager.java`：
- 注释与长字符串分支都记录 `endLine/endCol`；
- 新增 `addBlockSpan(lines, startLine, startCol, endLine, endCol, style)`：
  - 起始行：从 `startCol` 到行尾；
  - 中间行：`column=0` 整行；
  - 结束行：`column=0` 起，并在 `endCol`（`]]` 之后）补一个 `TEXT_NORMAL` Span，保证 `]]` 后面的代码不被染成注释色。

### 验证（真机 Redmi 35c667d1）
`pages/cmt/main.lua` 放入：
```lua
--[[
多行注释第一行
多行注释第二行
]]
local a = 1
--[[ 单行块注释 ]]
local b = 2
local c = [[
长字符串第一行
]]
print(a, b, c)
```
打开后：1–4 行（含 `]]`）、6 行、8–10 行（含 `]]`）全部灰色；`local` 橙色、`print` 正常色；无崩溃。测试页已删除。

## 28. 文件标签条始终展开

### 现象
代码页顶部的文件名标签条（MagicIndicator）只在打开多个文件时显示，单个文件时会被收起。

### 根因
`app/src/main/java/net/fusionapp/editor/ui/fragment/LuaEditorFragmentEditor.java` 的 `l0()`（刷新标签）末尾：

```java
if (this.f2437j.size() == 1) {
    f().d(false);   // EditorActivity.d(false)：height 动画到 0 → 收起
}
```

`EditorActivity.d(boolean)`（jar 内，反编译源 `build/jadx/sources/net/fusionapp/editor/ui/activity/EditorActivity.java:399`）对 `MagicIndicator` 的 `AppBarLayout.LayoutParams.height` 做 600ms 动画：`false` 收起到 0，`true` 展开到 `R.dimen.indicator_height`。

### 修改
- 删除 `size() == 1` 时调 `d(false)` 的逻辑；
- 每次 `l0()` 直接把标签条高度设为 `R.dimen.indicator_height`（不播动画，避免“先收起再展开”的闪一下）：

```java
if (this.t.m != null) {
    int indicatorHeight = getResources().getDimensionPixelOffset(R.dimen.indicator_height);
    ViewGroup.LayoutParams lp = this.t.m.getLayoutParams();
    if (lp != null && lp.height != indicatorHeight) {
        lp.height = indicatorHeight;
        this.t.m.requestLayout();
    }
}
```

### 验证（真机 Redmi 35c667d1）
- 只开一个文件：顶部仍显示单个 `main.lua` 标签；
- 关闭多余标签、只剩一个：标签条保持展开；
- 退出工程再进入代码页：标签条仍展开，无收起/闪现；
- 无崩溃。

## 29. 修复“菜单项”对话框崩溃/卡死（R$styleable 被覆盖）

### 现象
应用栏 → 菜单项 → `+`，弹出 `dialog_project_add_menu` 时崩溃：

```
android.view.InflateException: ... Error inflating class net.fusionapp.ui.view.AlertMessageView
Caused by: java.lang.NoSuchFieldError: No static field AlertMessageView of type [I
in class Lnet/fusionapp/R$styleable; or its superclasses
```

伴随 `ANR in net.fusionapp ... Input dispatching timed out`（崩溃发生在主线程，且引擎 crash handler 同步写日志/弹提示）。

### 根因
- 反编译 jar 里带着**完整**的 `net.fusionapp.R$styleable`（原包所有 `declare-styleable`）。
- 接入 sora-editor 后，AGP 会为 `app/src/main/res` + AAR 里声明的 styleable 生成一个**同名** `net.fusionapp.R$styleable`，里面只有 `CodeEditor` 等少量字段。
- D8 合并时 app 自己编译出的类优先于 jar（library）里的同名类，于是运行时只剩 `CodeEditor` 那份；`AlertMessageView` 读 `R$styleable.AlertMessageView` 就 `NoSuchFieldError`。

### 修改
把 jar 里的 styleable 改成一个私有类名，彻底避开同名覆盖：

1. `tools/RenameStyleable.java`（ASM ClassRemapper）：把 jar 内所有对 `net/fusionapp/R$styleable` 的引用以及类本身改名为 `net/fusionapp/RStyleable`；
2. `tools/rebuild_jar.py` 流程补充：
   - 从 full jar 取出 `R$styleable` 暂存（原本 R 类全部丢弃）；
   - 应用三个字节码 patch 后重新注入；
   - 运行 `RenameStyleable`，产出最终 `app/libs/fusionapp-libs.jar`；
   - 同时剔除 sora 重复的 `kotlin.*` 9 个类与全部 `androidx.collection.**`（否则 duplicate class）。
3. `tools/lib/asm-commons-9.5.jar` 入库（ClassRemapper 依赖）。

重建后 jar：10329 个 entry，`net/fusionapp/R$styleable.class` 不存在，`net/fusionapp/RStyleable.class` 存在。

### 验证（真机 Redmi 35c667d1）
- 应用栏 → 菜单项 → `+`：对话框正常弹出，不再崩溃；
- `溢出图标` → `图标仓库`：图标列表正常加载；选 `alarm` 返回；
- 输入标题 `TestMenu` → `完成`：列表出现该菜单项，`view.json` 里写入 `TestMenu`；
- 全程 `logcat` 无 `FATAL` / `ANR in`；
- 测试完已把 `view.json` 的 `menus` 还原为 `[]`。

## 30. 选择手柄拖拽卡顿的优化

### 现象
拖动选择手柄快速扫过多行时，主线程掉帧、有“卡顿感”。

### 原因
`LuaEditorFragmentEditor` 注册的 `OnSelectionChangedListener` 每次选区变化都执行：

```java
net.fusionapp.g.n.h().c(LuaEditorFragmentEditor.this.d.getText().toString().substring(i2, i3))
```

1. 先 `toString()` 整个文档（大文件时是 O(n) 分配）；
2. 再对选中片段做类名/符号扫描；
3. 然后 `q.addAll(...)` 并 `notifyDataSetChanged()` 全量重绑列表。

拖手柄时 `SelectionChangeEvent` 每帧都会来，等于每帧做一遍上面三步。

### 修改
- `LuaEditorFragmentEditor.java` 的 `a.a(...)` 改为 150 ms 防抖：记录 `pendingStart/pendingEnd`，`removeCallbacks` 后 `postDelayed(lookup, 150)`；只在空闲时扫描一次符号；取消选择时仅当列表非空才移除并刷新。
- `LuaEditor.java` 新增 `getTextRange(int start, int end)`，用 `Content.substring` 直接取片段，不再为了取一小段复制整篇。

### 验证（真机 Redmi 35c667d1）
- `assembleDebug` 成功并安装。
- 快速拖动手柄：`dumpsys gfxinfo net.fusionapp` → Janky frames 3.53% / 4.46%，99th 21ms，无 ANR、无 FATAL。

## 31. 启动 Splash（避免白屏）

### 做法
不引入额外依赖，用「系统级 windowBackground + 一个占位 Activity」实现：

- `res/drawable/splash_window_background.xml`：深色底 `@color/splash_bg` + 居中 `@mipmap/ic_launch`（96dp）。
- `res/values/splash_styles.xml`：`SplashTheme`（`Theme.AppCompat.NoActionBar`），`windowBackground` 指向上面的 drawable，状态栏/导航栏同色。
- `res/layout/activity_splash.xml`：`ImageView` 居中，初始 alpha 0、scale 0.86。
- `app/src/main/java/net/fusionapp/SplashActivity.java`：图标 380ms 淡入+放大到 1.0，620ms 后跳 `MainActivity`，`overridePendingTransition(fade_in, fade_out)` 并 `finish()`。
- `AndroidManifest.xml`：`MAIN/LAUNCHER` 从 `MainActivity` 移到 `SplashActivity`（`android:theme="@style/SplashTheme"`），`MainActivity` 保留 `exported=true` 供内部显式启动。

### 为什么不会白屏
冷启动时系统先画 Activity 的 `windowBackground`（`SplashTheme` 已经指定深色 + 图标），进程起来后才轮到 `SplashActivity` 的布局，两个阶段都是深色底+居中图标，中间没有白帧。

### 验证（Redmi 35c667d1）
- `am force-stop` 后冷启动 `am start -W`：`LaunchState: COLD`，`TotalTime 591ms`；
- 启动后 120ms 截图为深色底居中图标，2s 后进入工程列表；
- `logcat -b crash` 无新增。

## 32. 崩溃捕捉与 ErrorActivity

### 结构
- `app/src/main/java/net/fusionapp/crash/CrashHandler.java`：`Thread.setDefaultUncaughtExceptionHandler`，在 `FusionAppApplication.onCreate()` 里安装。
- 崩溃时生成报告（时间、包名、机型、Android 版本、线程、完整堆栈、全部线程栈），写入 `files/crash/crash-*.log`（保留最近 20 份），然后拉起 `ErrorActivity`。
- `ErrorActivity` 在独立进程 `:crash`（manifest `android:process=":crash"`），主进程随后被 `Process.killProcess` 结束，所以崩溃页不会被一起带走；`:crash` 自身再崩时只落盘不再拉起，避免循环。
- UI：`activity_error.xml` + `ErrorTheme`，深色背景、红色标题、圆角卡片里等宽字体展示报告，底部「复制日志」「重启应用」；重启走 `SplashActivity` + `CLEAR_TASK`。

### 验证（Redmi 35c667d1）
- 临时在 `SplashActivity` 注入 `crash_test` 抛异常：`ErrorActivity` 正常显示（标题/副标题/报告/按钮），焦点 `net.fusionapp/.crash.ErrorActivity`。
- 报告落盘：`files/crash/crash-20261214-114915.log`（18268 字节）。
- 点「重启应用」→ Splash → `MainActivity` 正常。
- 验证后已移除测试注入并重新构建安装；正常冷启动 `am start -W` 仍为 COLD 816ms，进入主界面。

## 33. 模板 Splash（打包应用启动不再白屏）

### 做法
- `:template` 的 res 里新增：
  - `values/splash_colors.xml`：`splash_bg = #FF1B1B1B`
  - `drawable/splash_window_background.xml`：深色底 + 96dp 居中 `@drawable/icon`（打包器替换项目图标后自动跟着变）
  - `values/styles.xml`：`AppTheme` 与 `ApplicationTheme` 增加 `android:windowBackground=@drawable/splash_window_background`
- 关键：`WelcomeActivity` 的 `layout/activity_welcome.xml` 原来是 `ConstraintLayout` + `android:background="@color/white"`，会把 windowBackground 整个盖住（打包应用首帧因此是白的）。已改为深色 `FrameLayout` + 居中 `ImageView`，保留 `@id/root_layout`。
- `app/src/main/res/layout/activity_welcome.xml` 同步改为深色 + `@mipmap/ic_launch`，保持 IDE 内核心模板一致。

### 验证
- `:template:assembleRelease` 产物 3,504,923 字节；`:app:assembleDebug` 后 `assets/app.apk` 与模板 sha256 一致（1fc886a7788b19d8…）。
- 单独安装模板：冷启动 120ms 即深色 + 图标。
- IDE 重新打包 `测试`：3,488,515 字节；`pm clear` 后冷启动 120ms 截图为深色 + 图标，无白屏；约 0.4s 后进入应用页面。

## 34. 模板 Splash 跟随系统深浅色

- `template/src/main/res/values/splash_colors.xml`：`splash_bg = #FFFFFFFF`（浅色默认）
- 新增 `template/src/main/res/values-night/splash_colors.xml`：`splash_bg = #FF1B1B1B`（深色）
- `drawable/splash_window_background.xml` 与 `layout/activity_welcome.xml` 都引用 `@color/splash_bg`，所以窗口背景和 WelcomeActivity 首帧一起跟随系统 uiMode 切换，无需额外代码。
- 资源表里已确认 `color/splash_bg` 有 `(night) #ff1b1b1b` 变体。

验证（真机 35c667d1，`cmd uimode night no/yes`）：
- 模板单独启动：浅色=白底+图标，深色=深灰底+图标
- IDE 重新打包后：3,488,544 字节，浅色/深色冷启动 130ms 截图分别正确，均无白屏

## 35. 修复“模板运行时切换深浅色崩溃”

### 现象
打包应用运行中切换系统深浅色，`FusionActivity` 重启时报：

```
java.lang.IllegalStateException: No instantiated fragment for (<uuid>)
  at androidx.fragment.app.FragmentStore.restoreAddedFragments
  at androidx.fragment.app.FragmentManager.restoreSaveState
  at androidx.fragment.app.FragmentActivity.onCreate
```

### 根因
模板 `FusionActivity` 的 `android:configChanges` 只有 `orientation|screenSize`，没有 `uiMode`。系统切换深浅色会把它当成配置变更而 **relaunch Activity**；重启时 `FragmentManager` 从 savedInstanceState 恢复已添加的页面 Fragment，但 `FragmentStore` 里找不到对应实例（引擎的页面 Fragment 是动态添加的），于是在 `super.onCreate()` 里直接抛异常，表现就是“卡死/闪退”。

### 修改
`template/src/main/AndroidManifest.xml`：

```xml
<activity
    android:name="net.fusionapp.core.FusionActivity"
    android:configChanges="orientation|screenSize|uiMode" ... />
```

（`ActionActivity` 继承 `android.app.Activity`、无 Fragment；`WelcomeActivity` 无 Fragment，不受影响。）

### 验证
- `:template:assembleRelease` + `:app:assembleDebug` → 打包产物 3,488,541 字节，`aapt2 dump xmltree` 确认 FusionActivity `configChanges=0x4a0`（含 uiMode）。
- 真机安装后连续 `cmd uimode night yes/no` 切换：进程 PID 不变，无 `No instantiated fragment`、无 FATAL、无 ANR，页面保持可交互。

### 说明
运行中切换深浅色不再重建 Activity，因此已打开的页面不会即时换主题色（页面颜色本身由 Lua/Web 控制）；冷启动时的 Splash 仍按当前系统模式取色。

## 36. 修复“打包应用后台久了回前台白屏/卡死”

### 分析
两条独立的原生问题，都会被“后台久了”触发：

1. **WebView 渲染进程被系统回收**
   Android 在内存紧张时会杀掉 WebView 的渲染进程（`onRenderProcessGone(didCrash=false)`）。模板里 `c/a/a/k/v/m$c.onRenderProcessGone` 只做了 `resumeTimers()` 就 `return true`（日志还写着 “Recreating...”，但并没有重建），WebView 此时已经不可用，页面就停在白屏；后续 `onResume()` 又对死掉的 WebView 调 `onResume/resumeTimers`，进一步表现为卡死。
2. **Activity 被回收后重建，Fragment 状态恢复失败**
   `FusionActivity` 的 `onCreate` 把 `savedInstanceState` 传给 `super`，`FragmentActivity` 会尝试恢复引擎动态添加的页面 Fragment；恢复失败会抛 `No instantiated fragment`（和切深浅色那次同源）。引擎本身在 `onCreate` 里完全忽略 `savedInstanceState`、按 Intent 重新搭建 UI，所以这份恢复状态既没用又有风险。

### 修复（模板引擎 dex 补丁）
`tools/patch_template_webview.py` 对模板 APK 反编译后的 smali 做两处修改，然后重新生成 `template/engine/classes.dex`：

- `c/a/a/k/v/m$c.onRenderProcessGone`：在 `resumeTimers()` 后调用当前 Fragment 的 `Activity.recreate()`，让页面用新的 WebView 重建（保留 `return true`，避免系统再杀进程）。
- `net/fusionapp/core/FusionActivity.onCreate`：`invoke-super` 改为传 `null`，不再恢复旧的 Fragment 状态，始终按 Intent 重建页面（与引擎原有行为一致，只是去掉了崩溃路径）。

补丁脚本可重复执行：解码当前 `template-release.apk` → 若已打补丁则跳过 → 重新打包并只取 `classes.dex` 覆盖 `template/engine/classes.dex`。

### 验证
- 重新 `:template:assembleRelease` + `:app:assembleDebug` → 打包「测试」3,488,623 字节
- 安装后冷启动页面正常渲染；连续切深浅色 PID 不变、无崩溃（回归验证）
- 按要求未做“后台久置”复现测试；该修复针对的是代码里明确存在的两条失败路径

## 37. 修复“发布版 assets 模板丢 classes2.dex（CrashLogger 等类消失）”

> 注意：本节是当时“引擎 + 模块双 dex”方案下的修复记录；2026-12-14 起已改为单 dex 合并，见第 43 节。

### 现象
IDE 打包发布版后，`assets/app.apk` 里的模板只剩 `classes.dex`（引擎），`classes2.dex`（`net.fusionapp.crash.CrashLogger`、`LuaErrorRecovery`）没了。

### 根因（两个叠加）
1. `template/build.gradle.kts` 的 `injectEngineDex` 直接**覆盖** AGP 产物 `template-release.apk`。下一次构建若 `packageRelease` 是 UP-TO-DATE，注入任务读到的 `classes.dex` 已经是引擎 dex，`moduleDex` 被判定为 null，于是只写 `classes.dex`，把模块的 `classes2.dex` 丢掉。
2. `app/build.gradle.kts` 的 `syncCoreTemplate` 用 `Copy` 任务，`from(File)` 在配置阶段解析。`:template:clean` 后注入产物还不存在，Copy 的输入被当成空集合（`NO-SOURCE`），`assets/app.apk` 停在旧内容，进一步放大问题。

### 修改
- `template/build.gradle.kts`：`injectEngineDex` 不再覆盖 AGP 产物。
  - 输入：`template-release.apk`（模块原始输出，`classes.dex` 就是 CrashLogger 那个 dex）
  - 输出：`template-release-injected.apk`（`classes.dex`=engine，`classes2.dex`=模块 dex）
  - 若输入里 `classes.dex` 已经等于引擎 dex，直接报错提示 `:template:clean`，避免静默丢类。
- `app/build.gradle.kts`：`syncCoreTemplate` 改成普通任务 + `doLast` 复制（执行期解析路径），依赖 `:template:injectEngineDex`；`assets/app.apk` 从 `template-release-injected.apk` 复制。

### 验证
- 原始模板：`classes.dex` 153,780 字节
- 注入模板：`classes.dex` 5,711,884 + `classes2.dex` 153,780（含 CrashLogger / LuaErrorRecovery）
- `assets/app.apk` 与注入模板 sha256 一致，大小 3,504,923
- `:app:assembleDebug` 二次增量构建仍一致；`app-debug.apk` 内 `assets/app.apk` = 3,504,923
- `:app:assembleRelease` 产物 12,348,060 字节，内含完整模板 3,504,923
- 注入模板单独安装启动正常（splash + 页面，无崩溃）

### 注意
- 现在 `template-release.apk` 是“原始模块 APK”（只有 CrashLogger dex，不能单独当模板用）；可安装/可打包的模板是 `template-release-injected.apk`，`assets/app.apk` 就是它。
- 如果你本地 `template/build` 里还留着旧版被覆盖过的 `template-release.apk`，先跑一次 `gradlew :template:clean`。

## 38. 模板不再常驻 assets：构建时生成

### 目的
`app/src/main/assets/app.apk` 不再作为源码文件长期存在；每次构建测试/发布时，先构建模板 release，把它放进一个**生成目录**，再由 AGP 合并进 IDE。

### 改法
- 删除 `app/src/main/assets/app.apk`（源码目录里只保留 `fusionproject/`、`lua/`、`preloadjs/`、`project/`、`material-icons.zip`、`modules.zip`、`templates.zip`）。
- `app/build.gradle.kts` 新增生成目录并注册为 assets 源：
  ```kotlin
  val generatedTemplateAssets = layout.buildDirectory.dir("generated/templateAssets")
  android.sourceSets.getByName("main").assets.srcDir(generatedTemplateAssets)
  ```
- `syncCoreTemplate` 每次构建清空该目录，把 `template/build/outputs/apk/release/template-release-injected.apk` 复制成 `app.apk`；依赖 `:template:assembleRelease` 和 `:template:injectEngineDex`。
- `preBuild` 与所有 `merge*Assets` 任务仍然 `dependsOn(syncCoreTemplate)`，保证顺序：模板 → 注入 → 生成 assets → 合并 → 打 IDE。

### 验证
- `:template:clean :app:clean :app:assembleDebug`：BUILD SUCCESSFUL，IDE APK 内 `assets/app.apk` 3,504,923 字节（含 `classes2.dex`），源码目录不再生成 `app.apk`。
- 改模板 `splash_bg` 颜色后 `:app:assembleDebug`：`:template:mergeReleaseResources` 重跑 → 注入 → 同步 → IDE 内模板哈希变化，说明“每次构建都会先打模板”。
- 还原颜色后 `:app:assembleDebug` 与 `:app:assembleRelease`：两者内 `assets/app.apk` 均为 3,504,923 / 含 `classes2.dex`，一致。
- 生成位置：`app/build/generated/templateAssets/app.apk`（`clean` 会删除，构建时重建）。

### 注意
- 如果版本库里曾提交过 `app/src/main/assets/app.apk`，需要 `git rm --cached app/src/main/assets/app.apk` 把它从索引里移除（工作区文件已经删除）。
- 模板依然是“每次构建重新生成”的产物，不需要手动复制；也不需要把 `app.apk` 提交进仓库。

![visitors](https://visitor-badge.laobi.icu/badge?page_id=BBQshine.FusionApp)

## 39. 修复“IDE 预览 import 不存在的类闪退”

### 现象
IDE 预览里 `import "android.app.dialog"` 这类不存在的类时，预览直接闪退回主页。

### 根因
预览的调试控制台把 Lua 全局 `error`/`assert` 换成了 Java 实现（`DebugLuaState.ConsoleFunction`），它调用 `state.error()` 从 Java 发起 `lua_error` 长跳。长跳跨过 JNI/Java 栈帧后线程状态不完整，后续在引擎的 `doFile` 错误路径里再触发异常/GC 时就会崩溃闪退。

### 修改
- `app/src/main/java/com/luajava/DebugLuaState.java`：
  - 只把 `print` 换成 Java 函数（纯记录，不抛异常）。
  - `error`/`assert` 改用一小段 Lua 闭包包装：先调用 `__fa2_log_error` 记录，再调用**原始原生** `error`/`assert`，不再从 Java 发起长跳；参数和 level 语义保持不变。
- `app/src/main/java/net/fusionapp/debug/DebugConsole.java`：日志写入全部 try/catch 包裹，并做 800ms 同消息去重（显式 error 与其传播时的 pcall 各报一次只留一条）。

### 验证
- `gradlew :app:assembleDebug` 构建成功。
- 真机未连接，待测试：在预览中运行 `import "android.app.dialog"` 应只在调试控制台出现红色错误条目，预览不退出。

### 真机验证（Redmi 35c667d1）
- 复现：旧包（14:28 构建，未含本修复）在预览执行 `require "import"` / `import "android.app.dialog"` 时，进程产生原生崩溃（logcat 出现 `F` 行 `crashpad: -----BEGIN CRASHPAD MINIDUMP-----`），当前 Activity 回到 IDE 主页——与用户描述的“闪退回主页”一致。
- 修复后（`app/build/outputs/apk/debug/app-debug.apk`）：同一脚本预览，Activity 保持 `net.fusionapp.core.FusionActivity`，控制台显示：
  - `I  before-import`
  - `E  cannot find android.app.dialog`
  - 药丸显示 `调试1`，预览不退出、无 crashpad 记录。
- 测试后已恢复用户工程 `测试/pages/main/main.lua`（md5 校验一致）并恢复屏幕旋转设置。

## 40. 代码编辑器：格式化缩进改为 2 空格并保持滚动位置

### 需求
- IDE 代码编辑器的格式化缩进从 4 格改为 2 格；`else` 使用半档缩进（顶层 `else` 前 1 格）。
- 修复：输入无格式代码后点击"格式化"，编辑器会跳回第一行。

### 修改
`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaEditor.java` 的 `P()`：
- `a.c(src, 4)` → `a.c(src, 2)`。该格式化器对 `else/elseif/case/default` 本就用 `width/2` 缩进，宽度为 2 时顶层 `else` 为 1 格。
- 格式化前记录 `editor.getOffsetX()/getOffsetY()` 与光标的 `getLeftLine()/getLeftColumn()`；`setText(out)` 之后按行列恢复选区（`setSelection(line, col, false)`），再用 `editor.getScroller().startScroll(scrollX, scrollY, 0, 0, 0)` 恢复滚动位置。旧代码把字符偏移直接传给 `setSelection(line, column)`，且 `setText` 后滚动归零，所以会回到第一行。

### 真机验证（Redmi 35c667d1）
- 构造 480 行无格式的嵌套 if/else 脚本，滚动到第 92 行附近后执行 菜单 → 代码 → 格式化。
- 格式化后截图仍停留在第 93 行附近，未回到第一行。
- 生成文件抽样：顶层 `local a=1`、`if a==1 then` 0 缩进；`local b=2` 2 格；内层 `if` 2 格、`print("x")` 4 格、内层 `else` 3 格（比其 `if` 多 1 格）；外层 `else` 1 格。
- 测试后已恢复用户工程 `测试/pages/main/main.lua`（md5 一致）。

## 41. 代码编辑器：回车自动缩进对齐旧版（2 空格）

### 需求
- `if a==1 then` 回车后缩进 2 格（原来 4 格）。
- `else` 回车后缩进 1 格（对齐格式化后 `else` 的半格缩进）。
- 大多数回车保持 2 格缩进而不是 4 格。

### 根因
`LuaLanguage.getIndentAdvance()` 之前按“行尾关键字”硬编码返回 `+4/-4`，没有按旧版 TextWarrior 的块平衡计算，也没有 2 格宽度的概念。

### 修改
`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaLanguage.java`：
- 重写 `getIndentAdvance()`，对齐旧版 AutoIndent：
  - 新行缩进 = 当前行行首空白字符数 + `2 * 块平衡`；
  - 块平衡按当前行到光标处的 token 计算：`if/for/while/function/repeat/switch/{` 记 `+1`，
    `end/until/}` 记 `-1`，`else/elseif/then/do` 等不改变平衡；
  - 跳过 `--` 注释、长注释 `--[=[...]=]`、字符串 `"..."` / `'...'` / 长字符串 `[[...]]` 中的关键字；
  - 结果小于 0 时取 0；sora 会再加 `tabCount * tabWidth(4)`，代码里做了补偿，因此空格占主导的行结果精确。
- 新增私有方法 `computeBalance()` / `longBracketLevel()` / `findLongBracketClose()` / `skipQuoted()`。

### 验证（真机 35c667d1，测试脚本）
```
if a==1 then      <- 回车
local b=2
 else
end
local x=1
```
- 在 `if a==1 then` 末尾回车：新行得到 2 个空格（旧版是 4）。
- 在 ` else`（1 格）末尾回车：新行得到 1 个空格。
- 测试后已还原用户 `测试/pages/main/main.lua`（md5 6955335175bdd9687c5d3300fa9cb09d）。

### 构建
`gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL (29s)。

## 42. 代码编辑器高亮配色（参考色 = Android Studio Darcula 默认）

- 需求变更记录：先按“注释灰色不变、其他换色”做了 VS Code Dark+/Light+ 配色（曾细分控制流关键字/数字/函数名/类名并新增自定义色号 256/257）；用户随后明确**参考图中的颜色才是参考色**（橙色关键字、绿色字符串/数字、灰色注释、其余白色，即 Android Studio Darcula 默认）。
- 最终实现：`LuaAnalyzeManager` 回到 4 样式（`STYLE_KEYWORD`、`STYLE_COMMENT`、`STYLE_LITERAL`（字符串与数字共用）、`STYLE_OPERATOR`），去掉自定义色号与函数名/类名/控制流细分；标识符只有关键字着色。
- `LuaEditor.applyScheme()`：深色 = `new SchemeDarcula()`，浅色 = `new SchemeEclipse()`，不再覆盖任何颜色。sora 的 Darcula 默认值即参考色：KEYWORD `#CC7832`、LITERAL `#6A8759`、COMMENT `#808080`、OPERATOR/TEXT_NORMAL/FUNCTION_NAME/IDENTIFIER_NAME `#FFFFFF`、背景 `#2B2B2B`（见 `build/sora/src2/io/github/rosemoe/sora/widget/schemes/SchemeDarcula.java`）。
- 构建：`gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL 37s（build/log-color2.txt）。
- 验证：真机打开“测试”项目代码页截图 `build/color-ref1.png`：关键字橙、字符串/数字绿、注释灰、其余白，与参考图一致；测试项目 main.lua 已还原（md5 6955335175bdd9687c5d3300fa9cb09d），项目 `c` 未改动。

## 43. 模板单 dex：把引擎与模块类合并（取代 classes2.dex）

### 需求 / 问题

此前 `template-release-injected.apk` 有两个 dex：

- `classes.dex`：引擎（`template/engine/classes.dex`，5,711,884 字节）；
- `classes2.dex`：AGP 编出来的模块 dex（153,780 字节，21 个类：18 个 `net.fusionapp.core.R*`
  + `CrashLogger` / `LuaErrorRecovery` 及其内部类）。

### 原因与做法

原先 `injectEngineDex` 只是把两个 dex 分别塞进 APK。两者可以合并且远未到 64K 限制：

- 引擎 dex：44,092 method refs / 36,780 field refs / 5,173 classes；
- 模块真正的类只有 3 个（`CrashLogger`、`LuaErrorRecovery`、`LuaErrorRecovery$1`）；
- 模块 dex 里另外 18 个 `R` 与引擎同名（AGP 为模块资源生成），不能一起交给 D8，否则 duplicate class。

改 `template/build.gradle.kts` 的 `injectEngineDex`：

1. 不再使用 AGP 的模块 `classes.dex`（`template-release.apk` 只提供资源/清单等）；
2. 取 `compileReleaseJavaWithJavac` 的输出
   `build/intermediates/javac/release/compileReleaseJavaWithJavac/classes`
   （只有 `CrashLogger` / `LuaErrorRecovery` 的 3 个 class，不含 R）；
3. 用 build-tools 35.0.0 的 `d8.bat` 直接合并 `engine/classes.dex`（dex 输入）+ 这 3 个 class：
   `--min-api 23 --no-desugaring --output build/intermediates/templateMergedDex`；
4. 产物只写一个 `classes.dex`；如果将来方法/字段引用超过 64K，D8 会生成 `classes2.dex`，
   任务检测到后会直接报错（`merged template exceeds one dex ...`），不会静默回到多 dex；
5. `zipalign` + `apksigner` 逻辑不变。

### 为什么安全

没有走 DEX→jar→D8 的往返（第 11 节记录的 `WindowInsetsCompat$BuilderImpl29` VerifyError 就来自那条路）。
这次是 **DEX→D8(merge)**，引擎类不重新编译。实测对比原始 `engine/classes.dex` 与合并后的 `classes.dex`
的全部 5,173 个引擎类（apktool 反编译成 smali，去掉编译期注解、`.param` 调试信息、注释后逐类比较）：
**0 条指令差异**，只新增 `CrashLogger` / `LuaErrorRecovery` / `LuaErrorRecovery$1` 3 个类。
D8 会丢掉引擎中仅编译期使用的注解和参数调试信息（不影响运行时；引擎本身原本没有 `.line` 行号信息）。

合并后：`classes.dex` = 5,598,420 字节、5,176 类、44,100 method refs、36,787 field refs，dex 版本仍是 035。
（离 65,536 上限还有余量；字段/方法引用都远未到上限。）

### 验证

- `gradlew --no-daemon :template:clean :template:assembleRelease` → BUILD SUCCESSFUL；模板日志：
  `merged engine/classes.dex (5711884 bytes) + 3 module class files -> single classes.dex (5598420 bytes)`；
- `template-release-injected.apk` = 3,402,465 字节，内部只有 `classes.dex`（无 `classes2.dex`），
  sha256 = `68ff4ced…`；
- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL；`app-debug.apk` 的 `assets/app.apk`
  与 `template-release-injected.apk` 字节相同（同样的 sha256），其内只有 1 个 `classes.dex`；
- 注意：IDE 自身的 `app-debug.apk` 仍是多 dex（17 个 dex，来自 app 模块依赖），本节合并的是**模板**
  （用户打包出来的 App 的底座）。

> 第 15.1、19、37、38 节中出现的 `classes2.dex` 数字与描述是当时双 dex 方案下的历史记录；
> 当前实现以本节为准。

## 44. 修复“SSL 错误弹窗崩溃”（Resources$NotFoundException: String resource ID #0x4）

### 现象

2026-12-15 真机（Xiaomi 2410DPN6CC / Android 17 SDK 37）崩溃：

```
android.content.res.Resources$NotFoundException: String resource ID #0x4
    at android.content.res.Resources.getText(Resources.java:552)
    ...
    at androidx.appcompat.app.AlertDialog$Builder.setMessage(...)
    at com.google.android.material.dialog.MaterialAlertDialogBuilder.setMessage(...)
    at net.fusionapp.core.ui.fragment.m$c.onReceivedSslError(...)
    at net.fusionapp.core.webcore.h1.onReceivedSslError(h1.java:144)
```

触发条件是 WebView 收到 SSL 证书错误并走到引擎默认的“SSL Error”弹窗。

### 根因

两处引擎代码（IDE 自带的一份、模板引擎里混淆后的同名逻辑）都写了：

```java
new MaterialAlertDialogBuilder(requireActivity())
    .setTitle("SSL Error")
    .setMessage(sslError.getPrimaryError())   // ← 错
```

`SslError.getPrimaryError()` 返回的是错误码 int（0..5）。直接传给
`setMessage(int)` 会被 Android 当成**字符串资源 ID**，资源表里不存在 `0x4`（这次是
`SSL_DATE_INVALID`），`AlertDialog` 显示时 `Resources.getText()` 就抛
`Resources$NotFoundException`。

### 修复

把错误码先转成字符串，再调用 `setMessage(CharSequence)`：

```java
.setMessage(String.valueOf(sslError.getPrimaryError()))
```

两处副本分别处理：

1. **IDE 侧**（`app/libs/fusionapp-libs.jar` 里的 `net/fusionapp/core/ui/fragment/m$c`）：
   - 新增 `tools/PatchSslErrorMessage.java`（ASM）：把
     `setMessage(I)Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;`
     调用前插入 `String.valueOf(I)`，并把描述符改为 `setMessage(CharSequence)`；
   - 已把它加入 `tools/rebuild_jar.py` 的 patch 列表，以后从 full jar 重建会保留；
   - 本次已对现有 jar 执行补丁（原 jar 备份在 `build/fusionapp-libs-before-ssl.jar`）。

2. **模板引擎侧**（`template/engine/classes.dex` 里的 `c/a/a/k/v/m$c`）：
   - 新增 `tools/patch_template_ssl.py`：以 `template/engine/original-app.apk` 为资源容器、
     用当前 `engine/classes.dex` 反编译出 smali，修改后重新构建并写回
     `template/engine/classes.dex`；
   - 重建引擎 dex 后执行一次该脚本即可；已补丁时会提示 already patched。

### 验证

- 引擎补丁前后对比 smali：5,173 个类中只有 `c/a/a/k/v/m$c.smali` 变化；新增
  `String.valueOf(I)` + `setMessage(Ljava/lang/CharSequence;)`，其余类零改动；
- 模板 `template/engine/classes.dex`：5,711,884 → 5,711,892 字节；
- `gradlew --no-daemon :template:assembleRelease :app:assembleDebug` → BUILD SUCCESSFUL；
- 最终 `template-release-injected.apk` 内 `classes.dex` 5,598,428 字节（仍为单 dex），
  `c/a/a/k/v/m$c` 已是 CharSequence 调用；
- 最终 IDE `app-debug.apk` 的 `classes17.dex` 里 `net/fusionapp/core/ui/fragment/m$c`
  也已是 `String.valueOf(I)` + `setMessage(CharSequence)`；
- 未在真机上模拟 SSL 证书错误（需要坏证书/中间人环境），但调用目标和重载方法已按字节码核对。

## 45. 修复“代码编辑页搜索框为空时点下一个闪退”（pattern not set）

### 现象

2026-12-15 崩溃：

```
java.lang.IllegalStateException: pattern not set
    at io.github.rosemoe.sora.widget.EditorSearcher.checkState(EditorSearcher.java:164)
    at io.github.rosemoe.sora.widget.EditorSearcher.gotoNext(EditorSearcher.java:216)
    at net.fusionapp.ui.view.luaeditor.LuaEditor$SearchAction.onActionItemClicked(LuaEditor.java:304)
```

代码编辑页打开搜索（菜单 转到 → 搜索），搜索框为空时点“下一个”/“上一个”。

### 根因

`SearchAction` 的 `TextWatcher.afterTextChanged` 在输入为空时调用
`editor.getSearcher().stopSearch()`；sora 的 `EditorSearcher.stopSearch()` 会把
`currentPattern` 置空（`hasQuery()` 变 false）。而 `onActionItemClicked` 原来无条件调用
`gotoNext()` / `gotoPrevious()`，它们先执行 `checkState()`，发现没有 pattern 就抛
`IllegalStateException: pattern not set`。

### 修复

`app/src/main/java/net/fusionapp/ui/view/luaeditor/LuaEditor.java` 的
`SearchAction.onActionItemClicked`：

- 只处理 id 1/2；
- 先取 `EditorSearcher` 并判断 `hasQuery()`；为 false（搜索框为空或已停止搜索）时直接
  `return true`，不再调用 `gotoNext()` / `gotoPrevious()`；
- 有查询时保持原来的跳转逻辑不变。

### 验证

- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL（40s）；
- `javap` 确认编译后的 `LuaEditor$SearchAction.onActionItemClicked` 在调用
  `gotoNext()/gotoPrevious()` 之前先调用 `EditorSearcher.hasQuery()` 并返回；
- 真机 Redmi K60 Pro（23049RAD8C / Android 15，串口 35c667d1）实测：
  - 安装新 `app-debug.apk`，进工程 `c` → 代码页 → 三点菜单 → 转到 → 搜索；
  - 搜索框为空直接点“下一个”：进程 PID 不变，`logcat -b crash` 无记录；
  - 空搜索框点“上一个”：同样不崩溃；
  - 输入 `require` 后点“下一个”：高亮正常跳到下一个匹配，搜索功能未受影响。
- 测试完已退出搜索并回到桌面，未修改工程文件。

## 46. 修复“选择项目图标后闪退”（Glide.clearMemory 不在主线程调用）

### 现象

2026-12-15 崩溃：

```
java.lang.IllegalArgumentException: You must call this method on the main thread
    at com.bumptech.glide.util.Util.assertMainThread(...)
    at com.bumptech.glide.Glide.clearMemory(...)
    at net.fusionapp.g.f$a.run(f.java:22)
```

复现路径：项目 → 侧边栏 清单 → 点应用图标 → 相册 → 选图 → 使用；选完图后崩溃。

### 根因

`app/src/main/java/net/fusionapp/g/f.java` 是 Glide 缓存清理工具：

```java
static class a extends Thread {
    public void run() {
        Glide.get(this.d).clearDiskCache();
        Glide.get(this.d).clearMemory();   // ← 在子线程调用，Glide 断言失败
    }
}
```

Glide 要求 `clearDiskCache()` 在后台线程调用、`clearMemory()` 在主线程调用；原代码把两者都放在
`new Thread(...).start()` 里，所以设置图标后清理缓存时必崩。

### 修复

`net.fusionapp.g.f` 的 `a.run()`：

- 仍在后台线程调用 `Glide.clearDiskCache()`；
- 用 `new Handler(Looper.getMainLooper()).post(...)` 回到主线程再调用
  `Glide.clearMemory()`。

### 验证

- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL（18s）；
- `javap` 确认 `f$a.run()` 中 `clearMemory` 已移入 `Handler(Looper.getMainLooper()).post`
  的 Runnable（`f$a$1.run()`），`run()` 本身只调用 `clearDiskCache()`；
- 真机 Redmi K60 Pro（23049RAD8C / Android 15，串口 35c667d1）实测：
  - 安装新 `app-debug.apk`，进入工程 `c` → 清单 → 点图标 → 相册 → 选图 → 使用；
  - 返回清单页，进程 PID 不变，`logcat -b crash` 无记录；进入工程列表也正常显示新图标、无崩溃；
  - 测试后已删除临时生成的 `projects/c/icon.png` 并清掉 Glide 磁盘缓存，工程图标恢复为原来的默认图标，
    `app.json` 等其他文件内容未改。
- 崩溃报告中的 Android 17 设备未连接；本次在 Android 15 设备上验证，但该异常是 Glide 的主线程断言，
  与系统版本无关。

## 47. 修复“预览 BasePagerAdapter 项目按返回键崩溃”（adapter.c 强转失败）

### 现象

2026-12-15 真机（Xiaomi 23049RAD8C / Android 15）崩溃：

```
java.lang.ClassCastException: net.fusionapp.core.ui.adapter.BasePagerAdapter
    cannot be cast to net.fusionapp.core.ui.adapter.c
    at net.fusionapp.core.ui.FusionUiCoreManger.getFragment(Unknown Source:6)
    at net.fusionapp.core.ui.FusionUiCoreManger.getCurrentFragment(Unknown Source:24)
    at net.fusionapp.core.FusionActivity.onKeyDown(Unknown Source:32)
```

示例工程 `c` 直接使用 `viewPager.setAdapter(BasePagerAdapter(list))`（自定义 View 页面，
不是引擎的 Fragment 页面）。预览里按返回键即崩溃。

### 根因

`FusionUiCoreManger.getFragment(int)` 无条件把 `ViewPager.getAdapter()` 强转为
`net.fusionapp.core.ui.adapter.c`，并按 `IFusionPage` 取页面：

```java
return (m) ((c) this.i.getAdapter()).getItem(i2);
```

`FusionActivity.onKeyDown` 在处理返回键时会调用 `getCurrentFragment()`，遇到普通
`BasePagerAdapter` 就抛出 ClassCastException。`FusionActivity` 其他地方已经先做
`instanceof adapter.c` 判断，唯独这里没有。

### 修复

两处引擎副本都加入保护：适配器不是 `adapter.c`、索引越界、或 item 不是
`IFusionPage` 时返回 `null`（调用方本来就会判空）。

1. **IDE 侧**（`app/libs/fusionapp-libs.jar` 的
   `net/fusionapp/core/ui/FusionUiCoreManger`）：
   - 新增 `tools/PatchFusionUiCoreManager.java`（ASM），重写
     `getFragment(I)Lnet/fusionapp/core/ui/fragment/IFusionPage;` 的方法体：
     检查 `i` 非空 → `getAdapter()` 是 `adapter.c` → 索引在 `0..getCount()-1` →
     `getItem` 是 `IFusionPage`，否则返回 null；
   - 已加入 `tools/rebuild_jar.py` 的 patch 列表。
2. **模板引擎侧**（`template/engine/classes.dex` 的
   `net/fusionapp/core/ui/FusionUiCoreManger`）：
   - 新增 `tools/patch_template_pager_cast.py`，反编译引擎后改写
     `getFragment` smali，再重建 `engine/classes.dex`；
   - 使用 `adapter.c.getCount()/getItem()` 并检查类型，逻辑与 IDE 侧一致。

### 验证

- `gradlew --no-daemon :template:assembleRelease :app:assembleDebug` → BUILD SUCCESSFUL；
- 模板引擎 dex：5,711,892 → 5,711,928 字节；最终 `template-release-injected.apk`
  仍是单 `classes.dex`（5,598,464 字节），`getFragment` 中已能看到
  `instance-of Lc/a/a/k/s/c;` 与越界/类型判断；
- 真机 Redmi K60 Pro（23049RAD8C / Android 15，与崩溃设备同型号）实测：
  - 安装新 `app-debug.apk`，工程 `c` → 点预览（FusionActivity 正常显示页面）；
  - 在预览里按返回键：退回 `EditorActivity`，进程 PID 不变，`logcat -b crash` 无记录；
- 通过 `adapter.c` 的普通 Fragment 页面仍走原来的 `getItem`；只是非引擎适配器不再强转崩溃。

## 48. 修复“转到 → 函数 点击没反应”（editor.lua 缺少 require "import"）

### 现象

代码编辑页菜单 转到 → 函数：点击后没有任何界面反应，也不崩溃。

### 根因

`LuaEditorFragmentEditor` 里点击“函数”会调用 Lua 函数
`getStructureList(F().getText().toString())`，只有返回值是 `ArrayList` 时才弹出函数列表。
logcat 中实际有 Lua 报错：

```
fa2 : from:runFunction,msg:com.luajava.LuaException:
    Runtime error: [string "lua/editor.lua"]:80:
    attempt to call a nil value (global 'import')
fa2 : stack traceback:
fa2 :   [string "lua/editor.lua"]:80: in function 'getStructureList'
```

`app/src/main/assets/lua/editor.lua` 的 `getStructureList` 第一行是
`import "java.util.ArrayList"`，但编辑器 Lua 环境里全局 `import` 还未加载（同文件的
`fiximport` 里是先在函数内 `require "import"`）。于是 `runFunction` 返回 null，Java 侧的
`if (runFunction instanceof ArrayList)` 不成立，界面就表现为“点不动”。

### 修复

`app/src/main/assets/lua/editor.lua` 的 `getStructureList` 开头补：

```lua
require "import"
```

与 `fiximport` 的做法一致。重新安装后 `app_lua/editor.lua` 同步为带 require 的版本。

### 验证

- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL；
- 真机 Redmi K60 Pro（23049RAD8C / Android 15）安装新包后，工程 `c` → 代码页 →
  转到 → 函数：正常弹出“函数”列表（`button.onClick=function(v)`、
  `onClick=function()`、`function getShowText()`）；
- 点第一项后对话框关闭，编辑器跳到第 42 行 `button.onClick=function(v)`，功能正常；
- 设备内部 `app_lua/editor.lua` 已确认包含新增的 `require "import"`。

## 49. 优化“代码-导入分析”，并把“代码-在线代码”改成“语法查错”

### 一、导入分析（消除 ANR + 提高准确度）

#### 原问题

1. `edit_import_analysis` 的 Runnable 调 `V()`，`V()` 又
   `runOnUiThread(T)`，`T()` 在主线程执行
   `runFunction("fiximport", path, D())`：
   - `D()` 要把全部 API 类列表加载出来；
   - Lua `fiximport` 对每个标识符都遍历 7903 个类，逐个
     `tostring(classes[i])` + `string.find`。

   真机（Redmi K60 Pro / Android 15）第一次点导入分析时主线程卡超过 5 秒，系统报
   `ANR in net.fusionapp` 并杀进程（logcat 里能看到
   `MIUIScout ... runFunction -> LuaEditorFragmentEditor.T -> $3.run`）。
2. 结果里包含已经 import 的类（例如项目 `c` 已经
   `import "android.graphics.Color"`、`import "android.widget.*"`，仍会列出
   `android.graphics.Color`、`android.widget.LinearLayout` 等）。
3. 点“导入”原来用 `F().a1(-1, "\n" + B(sVar))`，会被夹到第 0 行，
   出现 `import "xxx"-- @author ...` 粘在注释上的情况；而且插在 `require "import"` 之前。
4. `runFunction` 的 Lua 异常没有捕获，失败时界面无提示。

#### 修复

1. **后台执行**：`LuaEditorFragmentEditor.V()` 不再把 `T()` post 到主线程，而是直接执行；
   `T()` 在菜单创建的后台线程里做 `D()` + `runFunction`，结果/异常用
   `Handler(Looper.getMainLooper()).post(...)` 回主线程更新对话框。
   `T()` 用 try/catch 包住，失败时关闭加载框并 Toast 错误。
2. **Java 预建索引**：新增 `getImportIndex()`，从 `D()` 的类列表一次性构建
   `Map<简单类名, List<完整类名>>`（`LinkedHashMap`）并缓存在 Fragment；
   `fiximport(path, classes, index)` 的第三个参数就是该 Map。
   Lua 侧用 `index.get(k)`、`hits.size()`、`hits.get(j)`（LuaJava 需要点调用，
   用冒号会报 `Invalid method call. Invalid Parameters.`）查表；
   仍保留无 Map 时用 `getImportIndex` 的 Lua 兜底。
3. **过滤已有 import**：`fiximport` 读取当前文件的所有
   `import "..."` 和 `import "pkg.*"`，精确类名或直接包内类不再返回。
4. **结果排序**：Java 侧 `Arrays.sort(strArr)`，结果稳定为字母序。
5. **改进导入位置**：`LuaEditor` 新增 `insertImportBlock()`，把选中项插入到文件顶部
   `require/import` 区之后、第一段代码之前；`LuaEditorFragmentEditor.b0()` 改用它。
6. 加载框标题设为 `R.string.edit_analysis`（“导入分析”）。

#### 验证

- 最终版首次点导入分析（安装后重启，缓存为空），logcat：
  `import analysis: load=50ms index=31ms scan=54ms classes=7903`，总计约 135ms，
  无 ANR、进程未被杀；
- 项目 `c` 的导入分析结果从原来包含已导入的 `android.graphics.Color` /
  `android.widget.*` 变成只剩 3 项：
  `java.lang.StringBuilder`、`java.util.ArrayList`、`net.fusionapp.core.ui.UiManager`；
- 勾选第一项点“导入”后，文件里新行落在 `import "layout"` 之后，而不是粘在注释上；
- 测试后已用备份还原 `main.lua`（MD5 `F775C9E4C4BC7E1DD589A0D9E1ADEB84`）。

### 二、在线代码 → 语法查错

- `app/src/main/res/values/strings.xml` 的 `edit_grammar_check` 由“在线代码”改成“语法查错”；
- 原来的 `edit_grammar_check` 分支会从
  `http://qay3141ysys.top:81/YunChu.lua` 下载并 `loadstring(content)()` 执行远程代码，
  现在已删除；
- `editor.lua` 新增 `checkSyntax(code)`，只用 `loadstring(code)` 编译不执行，
  成功返回空串，失败返回错误文本；
- Java 分支调用 `runFunction("checkSyntax", code)`：
  - 空串 → Toast `没有语法错误`（`R.string.prompt_no_grammatical_errors`）；
  - 非空 → `MaterialAlertDialogBuilder` 标题“语法查错”、正文为错误消息。

#### 验证

- 项目 `c` 原有代码（语法正确）点“语法查错” → 弹 Toast“没有语法错误”；
- 临时在 `main.lua` 末尾追加 `function (` 后重新打开编辑器点“语法查错” →
  弹出标题“语法查错”的对话框，正文
  `[string "--- @author 寒歌..."]:62: <name> expected near '('`；
- 测试后 `main.lua` 已还原，文件大小 2097 字节、MD5 与备份一致；
- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL。

## 50. 修复“代码编辑页 → 辅助 → Api浏览器，点类没反应”

### 现象

代码编辑页溢出菜单 → 辅助 → Api浏览器，列表显示了 7903 个类；
点击任意类条目（如 `ActionBarPolicy`）没有任何反应，长按也没有“复制类名”提示。

### 根因

ApiFragment 在 jar 中的列表适配器 `net.fusionapp.devutil.apireader.a$c$a` 覆盖的方法是
`e(ViewGroup, int)`，在调用 `super.e(...)` 之后给 `itemView` 设置了
`setOnClickListener` / `setOnLongClickListener`（点击后打开 `ClassDetailsActivity`）。

但由源码还原的父类 `net.fusionapp.devutil.apireader.h` 当前写成了：

```java
public e onCreateViewHolder(ViewGroup parent, int viewType) { ...new e(...); } // RecyclerView 调这个
public e e(ViewGroup parent, int viewType) { return onCreateViewHolder(parent, viewType); }
```

RecyclerView 只会调用 `onCreateViewHolder`，而子类覆盖的是 `e`，导致
`a$c$a.e` 根本不会被调用，点击/长按监听器从未挂上。

### 修复

`app/src/main/java/net/fusionapp/devutil/apireader/h.java`：

```java
public e onCreateViewHolder(ViewGroup parent, int viewType) {
    return e(parent, viewType);
}

public e e(ViewGroup parent, int viewType) {
    return new e(...inflate(R.layout.list_item_class_details, parent, false));
}
```

把真正的 ViewHolder 创建放到 `e`，由 `onCreateViewHolder` 转调它；
这样 RecyclerView 调 `onCreateViewHolder` 时会虚分派到子类的 `e`，监听器可以正常挂上。

### 验证

- `gradlew --no-daemon :app:assembleDebug` → BUILD SUCCESSFUL；
- 真机 Redmi K60 Pro（23049RAD8C / Android 15）安装新包：
  - 代码编辑页 → 辅助 → Api浏览器 → 点 `ActionBarPolicy`：打开
    `ClassDetailsActivity`，显示“方法 / 字段 / 父类”和构造方法列表；
  - 在类详情里点类型 `Context`：弹出“复制 / 详情”菜单；点“详情”正常弹出“构建方法”面板；
  - 进程 PID 不变，`logcat -b crash` 无记录。

修改记录只写入 README.old.md，README.md 未改动。

## 51. 修复“图标设计器生成的图标在模板 Splash 里被裁切得很大/很丑”

### 现象

用 IDE 图标设计器给工程设置图标后，打包模板的 Splash 首帧里图标被画得非常大，
只露出中间一块，圆角和内容被裁掉。

真机 Redmi K60 Pro（23049RAD8C / Android 15）复现：
- 图标设计器 FAB 确认后保存的 `projects/c/icon.png` 为 **484×484**（16dp 透明边距 + 144dp 卡片踩
  设备密度）；模板打包后把这个文件放进 `res/drawable/icon.png`。
- 模板 `splash_window_background.xml` 的写法是：

```xml
<item android:width="96dp" android:height="96dp" android:gravity="center">
    <bitmap android:gravity="center" android:src="@drawable/icon" />
</item>
```

  `<bitmap>` 的 `gravity="center"` 只负责居中，**不会把位图缩放到 item 的 96dp 边界**，
  于是 484px 的高清位图按自身尺寸绘制，超过 96dp 容器后被裁掉，看起来就是“图标巨大、裁剪很丑”。

### 修复

把位图改为填充到 96dp 容器：

```xml
<bitmap android:gravity="fill" android:src="@drawable/icon" />
```

图标本身是正方形，`fill` 不会变形；透明边距也会等比例缩放。

- `template/src/main/res/drawable/splash_window_background.xml`：`gravity` 改为 `fill`
- `app/src/main/res/drawable/splash_window_background.xml`：同样改为 `fill`（IDE 自己的启动背景
  与 `activity_splash.xml` 里的 96dp `ImageView fitCenter` 保持一致）

图标设计器本身输出的高分辨率 PNG 未改动（484×484 对高清屏是合适的，问题在 Splash 的绘制方式）。

### 验证

- 用图标设计器生成的 484×484 蓝色测试图标构建模板并安装：
  - 修复前：截图为巨大的蓝色卡片，超出屏幕、只看到中间部分；
  - 修复后：深色底、96dp 居中图标完整显示（`build/tpl-splash-before-2.png` 对比
    `build/tpl-splash-after-2.png`）。
- `aapt2 dump xmltree` 确认最终 `res/drawable/splash_window_background.xml` 的 bitmap gravity 为
  `0x77`（`Gravity.FILL`）；
- 恢复默认模板图标（176×176）后重新构建、安装模板，Splash 同样正常
  （`build/tpl-splash-final-1.png`）；
- `gradlew --no-daemon :template:assembleRelease :app:assembleDebug` → BUILD SUCCESSFUL；
- 测试后已恢复 `template/src/main/res/drawable/icon.png` 原文件，并删除手机工程 `c` 上测试生成的
  `icon.png`。

## 52. 修复“Lua 的 WindowInsets 回调报错后 IDE 崩溃（WindowInsets on null）”

### 现象

用户执行：

```lua
activity.getWindow().setDecorFitsSystemWindows(false)
activity.getWindow().getDecorView().setOnApplyWindowInsetsListener(function(v,ins)
  local bottom = ins.getSystemWindowInsetBottom()
  dock.setPadding(20,20,20,bottom + 20)
  return ins
end)
```

崩溃栈是 `ViewGroup.dispatchApplyWindowInsets` 里
`WindowInsets.isConsumed()` 对 null 调用：说明 Lua 监听器最终返回了 null。

### 根因

logcat 里真正的 Lua 报错是：

```
Runtime error: .../main.lua:31:
attempt to index a nil value (global 'dock')
```

`dock` 没有定义，回调抛出异常。`com.luajava.LuaInvocationHandler.invoke()` 捕获异常后
调 `LuaContext.sendError()`，然后按返回类型返回默认值：boolean 返回 false、数字返回 0、
**普通对象返回 null**。`View.OnApplyWindowInsetsListener` 的返回类型是 `WindowInsets`，
Android 的 `ViewGroup.dispatchApplyWindowInsets` 不判空，紧接着在 `isConsumed()` 上 NPE。

也就是说：**Lua 代码里 `dock` 为 nil 是脚本错误，但 IDE 进程被系统 NPE 打死是
LuaInvocationHandler 的错误回退不满足 WindowInsets 非空约定导致的。**

### 修复

1. 新增 `com.luajava.LuaCallbackFallback`（同一份源码分别放在
   `app/src/main/java/com/luajava/` 和 `template/src/main/java/com/luajava/`）：
   - 只对 `android.view.WindowInsets`、`androidx.core.view.WindowInsetsCompat` 做回退；
   - 从方法参数里找 `returnType.isInstance(value)` 的对象返回（即把传入的 insets 原样返回）；
   - 其他返回类型仍返回 null，不改变既有行为。
2. `LuaInvocationHandler.invoke()` 的异常分支修改为：
   - 保存原 args；
   - 捕获异常并 `sendError()` 后，调 `LuaCallbackFallback.fallback(returnType, args)` 写入结果；
   - 再由已有的返回类型处理逻辑返回。
   - IDE 侧：新增 `tools/PatchLuaCallbackFallback.java`（ASM），并加入
     `tools/rebuild_jar.py` 的 patch 列表；
   - 模板侧：新增 `tools/patch_template_lua_callback.py`，改写当前
     `template/engine/classes.dex` 的 `com/luajava/LuaInvocationHandler.smali`。

### 验证

- `gradlew --no-daemon :template:assembleRelease :app:assembleDebug` → BUILD SUCCESSFUL；
- 为不改用户工程，临时复制工程 `c` 为 `zztest`，把 `main.lua` 换成上面的示例
  （`dock` 仍然为 nil）：
  - 修复前会触发 `WindowInsets.isConsumed` 的 NPE；
  - 修复后预览进程存活、`topResumedActivity` 仍是 `FusionActivity`，logcat 中只有
    `attempt to index a nil value (global 'dock')` 的 Lua 错误，`logcat -b crash` 无记录；
  - 测试目录 `zztest` 已删除，用户工程 `c` 未被修改。
- 最终 `app-debug.apk` 和 `template-release-injected.apk` 的 dex 中都能找到
  `LuaCallbackFallback`；模板保持单 `classes.dex`。

### 用户脚本侧建议

`dock` 仍需要在脚本里先定义，或加判空，否则 padding 不会生效：

```lua
if dock then
  dock.setPadding(20, 20, 20, bottom + 20)
end
```
