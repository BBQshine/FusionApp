"""Patch the template engine's SSL-error dialog crash.

The engine shows `setMessage(sslError.getPrimaryError())`. That resolves to
`AlertDialog.Builder.setMessage(int)`, which treats the SslError code (0..5) as a string
resource id; resource id 4 does not exist and `Resources.getText()` throws
`Resources$NotFoundException` when the dialog is shown. Convert the code to a String and call
`setMessage(CharSequence)` instead.

Targets `c/a/a/k/v/m$c.smali` in the template engine dex (also handles the
net/fusionapp/core/ui/fragment/m$c path if present).

Usage (from repo root):
    python tools/patch_template_ssl.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_ssl')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_ssl_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_ssl.apk')

OLD = '''    invoke-virtual {p3}, Landroid/net/http/SslError;->getPrimaryError()I

    move-result p3

    invoke-virtual {p1, p3}, Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;->setMessage(I)Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;
'''

NEW = '''    invoke-virtual {p3}, Landroid/net/http/SslError;->getPrimaryError()I

    move-result p3

    invoke-static {p3}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p1, p3}, Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;->setMessage(Ljava/lang/CharSequence;)Lcom/google/android/material/dialog/MaterialAlertDialogBuilder;
'''

TARGETS = [
    os.path.join(WORK, 'smali', 'c', 'a', 'a', 'k', 'v', 'm$c.smali'),
    os.path.join(WORK, 'smali', 'net', 'fusionapp', 'core', 'ui', 'fragment', 'm$c.smali'),
]


def run(args, **kwargs):
    return subprocess.run(args, capture_output=True, text=True, encoding='utf-8',
                          errors='replace', **kwargs)


def make_source_apk():
    """Use the original template APK as a resource/manifest container with the current engine dex."""
    with zipfile.ZipFile(ORIGINAL) as zin, zipfile.ZipFile(
            SRC_APK, 'w', zipfile.ZIP_DEFLATED) as zout:
        with open(ENGINE, 'rb') as fh:
            engine_data = fh.read()
        for item in zin.infolist():
            if item.filename == 'classes.dex':
                zout.writestr(item, engine_data)
            else:
                zout.writestr(item, zin.read(item.filename))


def find_targets():
    found = [p for p in TARGETS if os.path.isfile(p)]
    if found:
        return found
    # Fallback: scan all smali dirs for the buggy call.
    for dirpath, _dirs, files in os.walk(WORK):
        if 'smali' not in os.path.basename(dirpath) and 'smali' not in dirpath:
            continue
        for name in files:
            if not name.endswith('.smali'):
                continue
            path = os.path.join(dirpath, name)
            text = io.open(path, encoding='utf-8').read()
            if 'getPrimaryError' in text and 'setMessage(I)' in text:
                found.append(path)
    return found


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

    patched = 0
    already = 0
    for path in find_targets():
        text = io.open(path, encoding='utf-8').read()
        if OLD in text:
            text = text.replace(OLD, NEW, 1)
            io.open(path, 'w', encoding='utf-8', newline='\n').write(text)
            patched += 1
            print('patched', path)
        elif NEW in text:
            already += 1
            print('already patched', path)
        else:
            print('SSL pattern not found in', path)

    if patched == 0:
        if already > 0:
            print('engine already patched; no rebuild needed')
            return 0
        print('SSL dialog pattern not found in template engine')
        return 1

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
