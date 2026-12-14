# -*- coding: utf-8 -*-
import io

path = r'C:\Users\Administrator\Desktop\FA2\README.md'
text = io.open(path, encoding='utf-8').read()

idx = text.find('\n## 13.')
if idx < 0:
    raise SystemExit('section 13 not found')
text = text[:idx].rstrip() + '\n'

section = '''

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
'''

io.open(path, 'w', encoding='utf-8', newline='\n').write(text + section)
print('README rewritten', len(text + section))
