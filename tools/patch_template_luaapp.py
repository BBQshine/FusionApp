"""Patch the template engine's LuaApplication.onCreate: no /sdcard/AndroLua creation."""
import io, os, re, shutil, subprocess, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SMALI = os.path.join(ROOT, 'build', 'tpl_apk', 'smali', 'com', 'androlua', 'LuaApplication.smali')
APKTOOL = r'C:\Users\Administrator\Desktop\XMAPP\_tools\apktool.jar'
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
PROJ = os.path.join(ROOT, 'build', 'tpl_apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_patched.apk')
DEX_OUT = os.path.join(ROOT, 'build', 'tpl_patched_classes.dex')
ENGINE = os.path.join(ROOT, 'template', 'engine', 'classes.dex')
ENGINE_BAK = os.path.join(ROOT, 'template', 'engine', 'classes-original.dex')

text = io.open(SMALI, encoding='utf-8').read()

start_marker = '    invoke-static {}, Landroid/os/Environment;->getExternalStorageState()Ljava/lang/String;\n'
end_marker = '    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z\n\n    :cond_5'

start = text.find(start_marker)
if start < 0:
    raise SystemExit('start marker not found')
end = text.find(end_marker, start)
if end < 0:
    raise SystemExit('end marker not found')
end += len('    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z\n')

replacement = '''    const/4 v2, 0x0

    invoke-virtual {p0, v2}, Landroid/app/Application;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v0

    if-nez v0, :cond_ext

    invoke-virtual {p0}, Landroid/app/Application;->getFilesDir()Ljava/io/File;

    move-result-object v0

    :cond_ext
    invoke-virtual {v0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v0

    iput-object v0, p0, Lcom/androlua/LuaApplication;->luaExtDir:Ljava/lang/String;
'''

patched = text[:start] + replacement + text[end:]
io.open(SMALI, 'w', encoding='utf-8').write(patched)
print('smali patched')

if os.path.exists(OUT_APK):
    os.remove(OUT_APK)
r = subprocess.run([JAVA, '-jar', APKTOOL, 'b', PROJ, '-r', '-o', OUT_APK],
                   capture_output=True, text=True, encoding='utf-8', errors='replace')
print(r.stdout[-800:])
if r.returncode != 0:
    print(r.stderr[-2000:])
    raise SystemExit('apktool build failed')

import zipfile
with zipfile.ZipFile(OUT_APK) as z:
    dex = z.read('classes.dex')
io.open(DEX_OUT, 'wb').write(dex)
print('dex size', len(dex))

if not os.path.exists(ENGINE_BAK):
    shutil.copy2(ENGINE, ENGINE_BAK)
shutil.copy2(DEX_OUT, ENGINE)
print('engine replaced')
