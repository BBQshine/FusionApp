"""Patch the template engine so a killed WebView renderer recreates the page
instead of leaving a white/frozen screen.

Original: c/a/a/k/v/m$c.onRenderProcessGone() just calls resumeTimers() when the
renderer was killed to reclaim memory, then returns true. The WebView is dead at
that point, so the page stays blank and the app looks frozen.

Fix: insert Activity.recreate() so the page is rebuilt with a fresh WebView.
"""
import io
import os
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APKTOOL = os.path.join(r'C:\Users\Administrator\Desktop\XMAPP\_tools', 'apktool.jar')
SRC_APK = os.path.join(ROOT, 'template', 'build', 'outputs', 'apk', 'release', 'template-release.apk')
WORK = os.path.join(ROOT, 'build', 'tpl_wv')
TARGET = os.path.join(WORK, 'smali', 'c', 'a', 'a', 'k', 'v', 'm$c.smali')
FUSION = os.path.join(WORK, 'smali', 'net', 'fusionapp', 'core', 'FusionActivity.smali')

SUPER_OLD = """    invoke-super {p0, p1}, Landroidx/appcompat/app/AppCompatActivity;->onCreate(Landroid/os/Bundle;)V"""
SUPER_NEW = """    const/4 v0, 0x0

    invoke-super {p0, v0}, Landroidx/appcompat/app/AppCompatActivity;->onCreate(Landroid/os/Bundle;)V"""

OLD = """    invoke-virtual {p1}, Lc/a/a/m/o0;->a()V

    :cond_0
    const/4 p1, 0x1
"""

NEW = """    invoke-virtual {p1}, Lc/a/a/m/o0;->a()V

    iget-object p1, p0, Lc/a/a/k/v/m$c;->d:Lc/a/a/k/v/m;

    invoke-virtual {p1}, Lc/a/a/k/v/m;->getActivity()Landroidx/fragment/app/FragmentActivity;

    move-result-object p1

    if-eqz p1, :cond_0

    invoke-virtual {p1}, Landroid/app/Activity;->recreate()V

    :cond_0
    const/4 p1, 0x1
"""


def main():
    if not os.path.isfile(SRC_APK):
        print('missing', SRC_APK)
        return 1
    if os.path.isdir(WORK):
        shutil.rmtree(WORK)
    subprocess.check_call(['java', '-jar', APKTOOL, 'd', '-f', '-r', SRC_APK, '-o', WORK])
    src = io.open(TARGET, encoding='utf-8').read()
    if 'invoke-virtual {p1}, Landroid/app/Activity;->recreate()V' not in src:
        if OLD not in src:
            print('pattern not found')
            return 1
        io.open(TARGET, 'w', encoding='utf-8', newline='\n').write(src.replace(OLD, NEW))
        print('smali patched')

    fus = io.open(FUSION, encoding='utf-8').read()
    if SUPER_NEW not in fus:
        if SUPER_OLD not in fus:
            print('FusionActivity super pattern not found')
            return 1
        io.open(FUSION, 'w', encoding='utf-8', newline='\n').write(fus.replace(SUPER_OLD, SUPER_NEW))
        print('FusionActivity onCreate(null) patched')
    out = os.path.join(ROOT, 'build', 'tpl_webview.apk')
    subprocess.check_call(['java', '-jar', APKTOOL, 'b', '-r', WORK, '-o', out])
    with zipfile.ZipFile(out) as z:
        data = z.read('classes.dex')
    eng = os.path.join(ROOT, 'template', 'engine', 'classes.dex')
    io.open(eng, 'wb').write(data)
    print('engine/classes.dex <-', eng, len(data), 'bytes')
    return 0


if __name__ == '__main__':
    sys.exit(main())
