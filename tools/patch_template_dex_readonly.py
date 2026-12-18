"""Patch the template engine's LuaDexLoader for Android 14 (targetSdk 34).

Android 14 refuses DexClassLoader for writable DEX files.  Before constructing
LuaDexClassLoader, pass the libs path through the module class
net.fusionapp.core.DexReadOnlyCompat, which copies it to an internal read-only
cache file.  The module class is merged into the final classes.dex by
:template:injectEngineDex.

Usage (from repo root):
    python tools/patch_template_dex_readonly.py
"""
import io
import os
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
APKTOOL = r'C:\Users\Administrator\Desktop\XMAPP\_tools\apktool.jar'
ENGINE = os.path.join(ROOT, 'template', 'engine', 'classes.dex')
ORIGINAL = os.path.join(ROOT, 'template', 'engine', 'original-app.apk')
WORK = os.path.join(ROOT, 'build', 'tpl_dex_readonly')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_dex_readonly_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_dex_readonly.apk')
SMALI = os.path.join(WORK, 'smali', 'com', 'androlua', 'LuaDexLoader.smali')
BEFORE = os.path.join(ROOT, 'build', 'template-engine.before-dex-readonly.dex')


def run(args):
    return subprocess.run(args, capture_output=True, text=True, encoding='utf-8',
                          errors='replace')


def make_source_apk():
    with zipfile.ZipFile(ORIGINAL) as zin, zipfile.ZipFile(
            SRC_APK, 'w', zipfile.ZIP_DEFLATED) as zout:
        with open(ENGINE, 'rb') as fh:
            engine_data = fh.read()
        for item in zin.infolist():
            if item.filename == 'classes.dex':
                zout.writestr(item, engine_data)
            else:
                zout.writestr(item, zin.read(item.filename))


def main():
    if not os.path.isfile(ENGINE):
        print('missing', ENGINE)
        return 1
    make_source_apk()
    if os.path.isdir(WORK):
        shutil.rmtree(WORK)
    r = run([JAVA, '-jar', APKTOOL, 'd', '-f', '-r', SRC_APK, '-o', WORK])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1

    text = io.open(SMALI, encoding='utf-8').read()
    if 'DexReadOnlyCompat;->prepare' in text:
        print('engine already has DexReadOnlyCompat hook; no rebuild needed')
        return 0

    method_start = text.find('.method public loadDex(Ljava/lang/String;)Ldalvik/system/DexClassLoader;')
    if method_start < 0:
        print('LuaDexLoader.loadDex method not found')
        return 1
    method_end = text.find('.end method', method_start)
    if method_end < 0:
        print('LuaDexLoader.loadDex end not found')
        return 1
    body = text[method_start:method_end]
    marker = '    new-instance v2, Lcom/androlua/LuaDexClassLoader;'
    if body.count(marker) != 1:
        print('unexpected LuaDexClassLoader allocation count:', body.count(marker))
        return 1

    insert = (
        '    iget-object v2, p0, Lcom/androlua/LuaDexLoader;->mContext:Lcom/androlua/LuaContext;\n\n'
        '    invoke-interface {v2}, Lcom/androlua/LuaContext;->getContext()Landroid/content/Context;\n\n'
        '    move-result-object v2\n\n'
        '    invoke-static {v2, v0}, Lnet/fusionapp/core/DexReadOnlyCompat;->prepare(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;\n\n'
        '    move-result-object v0\n\n'
    )
    patched = text[:method_start] + body.replace(marker, insert + marker, 1) + text[method_end:]
    io.open(SMALI, 'w', encoding='utf-8', newline='\n').write(patched)

    if os.path.exists(OUT_APK):
        os.remove(OUT_APK)
    r = run([JAVA, '-jar', APKTOOL, 'b', WORK, '-r', '-o', OUT_APK])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1
    with zipfile.ZipFile(OUT_APK) as z:
        data = z.read('classes.dex')
    if not os.path.exists(BEFORE):
        shutil.copy2(ENGINE, BEFORE)
    with open(ENGINE, 'wb') as fh:
        fh.write(data)
    print('engine/classes.dex <-', len(data), 'bytes (DexReadOnlyCompat hook inserted)')
    return 0


if __name__ == '__main__':
    sys.exit(main())
