"""Fix template WelcomeActivity being launched from system Settings.

WelcomeActivity used to finish immediately when started with MAIN/LAUNCHER while
it was not the task root. Some Settings providers start the launcher intent in
their own task, so the activity returned before initialization/delegating to
FusionActivity and the app looked like a white flash/blank screen.

Remove that early-finish branch so WelcomeActivity always executes the normal
update/init path and delegates to FusionActivity regardless of task root.

Usage (from repo root): python tools/patch_template_welcome_settings.py
"""
import os
import re
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
APKTOOL = r'C:\Users\Administrator\Desktop\XMAPP\_tools\apktool.jar'
ENGINE = os.path.join(ROOT, 'template', 'engine', 'classes.dex')
ORIGINAL = os.path.join(ROOT, 'template', 'engine', 'original-app.apk')
WORK = os.path.join(ROOT, 'build', 'tpl_welcome_settings')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_welcome_settings_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_welcome_settings.apk')
SMALI = os.path.join(WORK, 'smali', 'net', 'fusionapp', 'core', 'WelcomeActivity.smali')
BEFORE = os.path.join(ROOT, 'build', 'template-engine.before-welcome-settings.dex')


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

    text = open(SMALI, encoding='utf-8').read()
    if 'Landroid/app/Activity;->isTaskRoot()Z' not in text:
        print('WelcomeActivity already has no isTaskRoot early-finish; no rebuild needed')
        return 0
    method = '.method public onCreate(Landroid/os/Bundle;)V'
    start = text.find(method)
    if start < 0:
        print('WelcomeActivity.onCreate not found')
        return 1
    end = text.find('.end method', start)
    if end < 0:
        print('WelcomeActivity.onCreate end not found')
        return 1
    body = text[start:end]
    pattern = re.compile(
        r'    invoke-virtual \{p0\}, Landroid/app/Activity;->isTaskRoot\(\)Z\n'
        r'.*?\n    :cond_0\n', re.DOTALL)
    # The first :cond_0 label is immediately after the guarded finish() return.
    m = pattern.search(body)
    if m is None:
        print('unexpected smali around isTaskRoot branch')
        return 1
    body = body[:m.start()] + '    :cond_0\n' + body[m.end():]
    patched = text[:start] + body + text[end:]
    open(SMALI, 'w', encoding='utf-8', newline='\n').write(patched)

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
    print('engine/classes.dex <-', len(data),
          'bytes (WelcomeActivity isTaskRoot early-finish removed)')
    return 0


if __name__ == '__main__':
    sys.exit(main())
