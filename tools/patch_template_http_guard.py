"""Patch the template engine's com/androlua/Http$HttpTask.doInBackground.

Before the request URL is opened, mUrl is passed through
net/fusionapp/core/HttpGuard.rewrite(String). The helper (from the template module's Java
sources, merged into the same dex by injectEngineDex) returns https://www.baidu.com/
when a capture tool / TLS MITM is detected, otherwise it returns the original URL.

Usage (from repo root):
    python tools/patch_template_http_guard.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_http_guard')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_http_guard_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_http_guard.apk')
TARGET = os.path.join(WORK, 'smali', 'com', 'androlua', 'Http$HttpTask.smali')

OLD = '''.method public doInBackground([Ljava/lang/Object;)Ljava/lang/Object;
    .locals 16

    move-object/from16 v1, p0

'''

NEW = '''.method public doInBackground([Ljava/lang/Object;)Ljava/lang/Object;
    .locals 16

    move-object/from16 v1, p0

    iget-object v0, v1, Lcom/androlua/Http$HttpTask;->mUrl:Ljava/lang/String;

    invoke-static {v0}, Lnet/fusionapp/core/HttpGuard;->rewrite(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    iput-object v0, v1, Lcom/androlua/Http$HttpTask;->mUrl:Ljava/lang/String;

'''

CATCH_OLD = '''    invoke-virtual {v0}, Ljava/lang/Exception;->getMessage()Ljava/lang/String;
'''

CATCH_NEW = '''    invoke-static {v0}, Lnet/fusionapp/core/HttpGuard;->errorMessage(Ljava/lang/Throwable;)Ljava/lang/String;
'''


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
    text = io.open(TARGET, encoding='utf-8').read()
    changed = False
    if 'HttpGuard;->rewrite' not in text:
        if OLD not in text:
            print('HttpTask.doInBackground pattern not found in', TARGET)
            return 1
        text = text.replace(OLD, NEW, 1)
        changed = True
    if 'HttpGuard;->errorMessage' not in text:
        if CATCH_OLD not in text:
            print('HttpTask catch getMessage pattern not found in', TARGET)
            return 1
        text = text.replace(CATCH_OLD, CATCH_NEW, 1)
        changed = True
    if not changed:
        print('engine already patched; no rebuild needed')
        return 0
    io.open(TARGET, 'w', encoding='utf-8', newline='\n').write(text)
    print('patched', TARGET)

    if os.path.exists(OUT_APK):
        os.remove(OUT_APK)
    r = run([JAVA, '-jar', APKTOOL, 'b', WORK, '-r', '-o', OUT_APK])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1
    with zipfile.ZipFile(OUT_APK) as z:
        data = z.read('classes.dex')
    with open(ENGINE, 'wb') as fh:
        fh.write(data)
    print('engine/classes.dex <-', ENGINE, len(data), 'bytes')
    return 0


if __name__ == '__main__':
    sys.exit(main())
