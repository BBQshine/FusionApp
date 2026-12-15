"""Patch the template engine's AgentWeb DefaultChromeClient permission handling.

The template engine's WebChromeClient chain ends in c/a/a/m/s (equivalent to
net.fusionapp.core.webcore.o in the IDE). Its onPermissionRequest is inherited
from c/a/a/m/n1 and only delegates; WebView therefore denies
navigator.mediaDevices.getUserMedia() (camera/microphone) requests.

Add an onPermissionRequest override that forwards to
net.fusionapp.core.webcore.WebMediaPermissionHelper. The helper itself is compiled
into the template module and merged by :template:injectEngineDex.

Usage (from repo root):
    python tools/patch_template_webview_permissions.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_webview_permissions')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_webview_permissions_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_webview_permissions.apk')

METHOD = '''.method public onPermissionRequest(Landroid/webkit/PermissionRequest;)V
    .locals 1

    iget-object v0, p0, Lc/a/a/m/s;->c:Ljava/lang/ref/WeakReference;

    invoke-virtual {v0}, Ljava/lang/ref/WeakReference;->get()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/app/Activity;

    invoke-static {v0, p1}, Lnet/fusionapp/core/webcore/WebMediaPermissionHelper;->request(Landroid/app/Activity;Landroid/webkit/PermissionRequest;)V

    return-void
.end method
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


def find_target():
    fixed = os.path.join(WORK, 'smali', 'c', 'a', 'a', 'm', 's.smali')
    if os.path.isfile(fixed):
        text = io.open(fixed, encoding='utf-8').read()
        if 'Lc/a/a/m/s;' in text and 'onShowFileChooser' in text:
            return fixed
    for dirpath, _dirs, files in os.walk(WORK):
        if 'smali' not in dirpath:
            continue
        for name in files:
            if not name.endswith('.smali'):
                continue
            path = os.path.join(dirpath, name)
            text = io.open(path, encoding='utf-8').read()
            if ('onShowFileChooser' in text
                    and 'Lc/a/a/m/s;' in text
                    and '.field public c:Ljava/lang/ref/WeakReference;' in text):
                return path
    return None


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
    target = find_target()
    if target is None:
        print('WebView DefaultChromeClient smali not found')
        return 1
    text = io.open(target, encoding='utf-8').read()
    if 'WebMediaPermissionHelper;->request' in text:
        print('engine already patched; no rebuild needed')
        return 0
    if '.method public onPermissionRequest(' in text:
        print('existing onPermissionRequest method not from this patch in', target)
        return 1
    text = text.rstrip() + '\n\n' + METHOD
    io.open(target, 'w', encoding='utf-8', newline='\n').write(text)
    print('patched', target)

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
