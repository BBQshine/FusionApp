"""Patch the template engine for targetSdk 34 LuaJava compatibility.

Two separate restrictions break luajava in generated apps after targetSdk 34:
  * non-SDK reflection (luajava.bindClass/new/override on legacy framework
    classes) needs the process-wide HiddenApiBypass exemptions;
  * cglib DexMaker writes Generated_*.jar to external dexfiles and loads it
    immediately; Android 14+ rejects writable dex files, so mark the generated
    jar read-only before DexClassLoader is constructed.

FusionApplication.onCreate is hooked to call the template's
net.fusionapp.core.HiddenApiCompat.install().  DexMaker.generateClassLoader
gets File.setReadOnly() at entry (p1 is the generated jar).

Usage (from repo root): python tools/patch_template_luajava_compat.py
"""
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
WORK = os.path.join(ROOT, 'build', 'tpl_luajava_compat')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_luajava_compat_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_luajava_compat.apk')
FUSION = os.path.join(WORK, 'smali', 'net', 'fusionapp', 'core', 'FusionApplication.smali')
DEXMAKER = os.path.join(WORK, 'smali', 'com', 'android', 'cglib', 'dx', 'DexMaker.smali')
BEFORE = os.path.join(ROOT, 'build', 'template-engine.before-luajava-compat.dex')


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

    fusion = open(FUSION, encoding='utf-8').read()
    dexmaker = open(DEXMAKER, encoding='utf-8').read()
    fusion_marker = 'HiddenApiCompat;->install()V'
    dex_marker = 'Ljava/io/File;->setReadOnly()Z'
    if fusion_marker in fusion and dex_marker in dexmaker:
        print('template engine already has luajava compatibility hooks; no rebuild needed')
        return 0

    if fusion_marker not in fusion:
        old = '    invoke-super {p0}, Lcom/androlua/LuaApplication;->onCreate()V\n'
        if fusion.count(old) != 1:
            print('FusionApplication.onCreate super call count:', fusion.count(old))
            return 1
        new = old + (
            '\n    invoke-static {}, Lnet/fusionapp/core/HiddenApiCompat;->install()V\n'
        )
        fusion = fusion.replace(old, new, 1)
        open(FUSION, 'w', encoding='utf-8', newline='\n').write(fusion)

    if dex_marker not in dexmaker:
        method = '.method private generateClassLoader(Ljava/io/File;Ljava/io/File;Ljava/lang/ClassLoader;)Ljava/lang/ClassLoader;\n'
        start = dexmaker.find(method)
        if start < 0:
            print('DexMaker.generateClassLoader method not found')
            return 1
        anchor = '    const-class v0, Ljava/lang/String;\n'
        pos = dexmaker.find(anchor, start)
        if pos < 0 or pos > dexmaker.find('.end method', start):
            print('DexMaker.generateClassLoader anchor not found')
            return 1
        insert = (
            '    invoke-virtual {p1}, Ljava/io/File;->setReadOnly()Z\n\n'
            '    move-result v0\n\n'
        )
        dexmaker = dexmaker[:pos] + insert + dexmaker[pos:]
        open(DEXMAKER, 'w', encoding='utf-8', newline='\n').write(dexmaker)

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
    print('engine/classes.dex <-', len(data), 'bytes (LuaJava compat hooks inserted)')
    return 0


if __name__ == '__main__':
    sys.exit(main())
