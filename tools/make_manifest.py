"""由 apktool 解出的 AndroidManifest.xml 生成 Gradle 工程的清单。

- 去掉 `package=`：AGP 8 用 namespace 决定 R 包名，清单里不允许再写 package。
- 去掉 `compileSdkVersion*` / `platformBuildVersion*`：这些是打包器写的属性，
  编译期由 Gradle 的 compileSdk 决定。
- 原包 targetSdk=28，无需给组件补 android:exported（那是 targetSdk>=31 的强制项）。
"""
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "build" / "apktool" / "AndroidManifest.xml"
DST = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"

text = SRC.read_text(encoding="utf-8")
old_open = text[text.index("<manifest "):text.index(">", text.index("<manifest ")) + 1]
new_open = '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
text = text.replace(old_open, new_open, 1)
DST.parent.mkdir(parents=True, exist_ok=True)
DST.write_text(text, encoding="utf-8")
print("wrote", DST, len(text), "chars")
print(text[:200])
