"""Let the template runtime read Base64 app.json/theme assets in memory.

FusionApplication.onCreate asks FusionUtil.getThemeConfigFormAssets for the
theme before any Activity exists. That utility reads the packaged assets via
the obfuscated text reader La/a/a/b/a;->H(Context,String). Redirect only that
method to ConfigJsonBase64.readAssetText (compiled into the template by the
normal :template build), which decodes app.json and theme/*.json if needed.

The engine dex is already patched in this checkout; running this script again
is a no-op. On an unpatched engine it rebuilds template/engine/classes.dex
using the apktool jar placed at build/tools/apktool.jar.
"""
import os
import re
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
APKTOOL = os.path.join(ROOT, 'build', 'tools', 'apktool.jar')
ENGINE = os.path.join(ROOT, 'template', 'engine', 'classes.dex')
ORIGINAL = os.path.join(ROOT, 'template', 'engine', 'original-app.apk')
WORK = os.path.join(ROOT, 'build', 'tpl_project_json')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_project_json_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_project_json.apk')
BACKUP = os.path.join(ROOT, 'build', 'template-engine.before-project-json.dex')
SMALI = os.path.join(WORK, 'smali', 'a', 'a', 'a', 'b', 'a.smali')
METHOD = '.method public static H(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;'
NEW_METHOD = '''.method public static H(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    # IDE app.json/theme Base64 support: decode project-level JSON text read
    # from APK assets before the engine's Gson parser sees it.
    invoke-static {p0, p1}, Lnet/fusionapp/core/ConfigJsonBase64;->readAssetText(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method'''


def run(args):
    return subprocess.run(args, capture_output=True, text=True,
                          encoding='utf-8', errors='replace')


def main():
    if not os.path.isfile(ENGINE) or not os.path.isfile(ORIGINAL) or not os.path.isfile(APKTOOL):
        print('missing engine, original-app.apk or build/tools/apktool.jar')
        return 1
    with zipfile.ZipFile(ORIGINAL) as zin, zipfile.ZipFile(
            SRC_APK, 'w', zipfile.ZIP_DEFLATED) as zout:
        engine_data = open(ENGINE, 'rb').read()
        for item in zin.infolist():
            zout.writestr(item, engine_data if item.filename == 'classes.dex'
                          else zin.read(item.filename))
    if os.path.isdir(WORK):
        shutil.rmtree(WORK)
    if os.path.exists(OUT_APK):
        os.remove(OUT_APK)
    r = run([JAVA, '-jar', APKTOOL, 'd', '-f', '-r', SRC_APK, '-o', WORK])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1
    text = open(SMALI, encoding='utf-8').read()
    if '->readAssetText(Landroid/content/Context;Ljava/lang/String;)Ljava/lang/String;' in text:
        print('asset reader already delegates to ConfigJsonBase64.readAssetText; no rebuild needed')
        return 0
    start = text.find(METHOD)
    end = text.find('.end method', start)
    if start < 0 or end < 0:
        print('asset reader H(Context,String) not found')
        return 1
    patched = text[:start] + NEW_METHOD + text[end + len('.end method'):]
    open(SMALI, 'w', encoding='utf-8', newline='\n').write(patched)
    r = run([JAVA, '-jar', APKTOOL, 'b', WORK, '-r', '-o', OUT_APK])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1
    with zipfile.ZipFile(OUT_APK) as z:
        data = z.read('classes.dex')
    if not os.path.exists(BACKUP):
        shutil.copy2(ENGINE, BACKUP)
    open(ENGINE, 'wb').write(data)
    print('engine/classes.dex <-', len(data), 'bytes (asset reader decode hook)')
    return 0


if __name__ == '__main__':
    sys.exit(main())
