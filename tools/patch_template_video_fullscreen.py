"""Patch AgentWeb's video fullscreen handling in the template engine.

The template engine's c/a/a/m/s.onShowCustomView() rotates to landscape and shows the
video custom view but leaves the status/navigation bars visible. Its matching
c/a/a/m/l1.b() exits fullscreen but forces the activity back to portrait.

Fix:
  * insert WebVideoFullscreenHelper.enter(activity) before the orientation change in
    s.onShowCustomView();
  * insert WebVideoFullscreenHelper.exit(activity) before the final return of l1.b().

The helper hides/restores the system bars and preserves/restores the activity's
requested orientation. It is compiled in the template module and merged by
:template:injectEngineDex.

Usage (from repo root):
    python tools/patch_template_video_fullscreen.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_video_fullscreen')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_video_fullscreen_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_video_fullscreen.apk')
S_PATH = os.path.join(WORK, 'smali', 'c', 'a', 'a', 'm', 's.smali')
L1_PATH = os.path.join(WORK, 'smali', 'c', 'a', 'a', 'm', 'l1.smali')
HELPER = 'Lnet/fusionapp/core/webcore/WebVideoFullscreenHelper;'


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


def method_block(text, header):
    start = text.find(header)
    if start < 0:
        raise RuntimeError('method not found: ' + header)
    end = text.find('\n.end method', start)
    if end < 0:
        raise RuntimeError('method end not found: ' + header)
    end += len('\n.end method')
    return start, end


def patch_show(text):
    start, end = method_block(
        text,
        '.method public onShowCustomView(Landroid/view/View;'
        'Landroid/webkit/WebChromeClient$CustomViewCallback;)V')
    block = text[start:end]
    if 'WebVideoFullscreenHelper;->enter' in block:
        return text, False
    anchor = '    invoke-virtual {v1, v2}, Landroid/app/Activity;->setRequestedOrientation(I)V'
    if anchor not in block:
        raise RuntimeError('s.onShowCustomView orientation anchor not found')
    block = block.replace(
        anchor,
        '    invoke-static {v1}, ' + HELPER + '->enter(Landroid/app/Activity;)V\n\n'
        + anchor,
        1)
    return text[:start] + block + text[end:], True


def patch_exit(text):
    start, end = method_block(text, '.method public b()V')
    block = text[start:end]
    if 'WebVideoFullscreenHelper;->exit' in block:
        return text, False
    anchor = '    return-void'
    pos = block.rfind(anchor)
    if pos < 0:
        raise RuntimeError('l1.b final return not found')
    insert = (
        '    iget-object v0, p0, Lc/a/a/m/l1;->a:Landroid/app/Activity;\n\n'
        '    invoke-static {v0}, ' + HELPER
        + '->exit(Landroid/app/Activity;)V\n\n'
    )
    block = block[:pos] + insert + block[pos:]
    return text[:start] + block + text[end:], True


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
    if not os.path.isfile(S_PATH) or not os.path.isfile(L1_PATH):
        print('video fullscreen target smali not found')
        return 1

    s_text = io.open(S_PATH, encoding='utf-8').read()
    l1_text = io.open(L1_PATH, encoding='utf-8').read()
    s_text, changed_s = patch_show(s_text)
    l1_text, changed_l1 = patch_exit(l1_text)
    if not changed_s and not changed_l1:
        print('engine already patched; no rebuild needed')
        return 0
    if changed_s:
        io.open(S_PATH, 'w', encoding='utf-8', newline='\n').write(s_text)
        print('patched', S_PATH)
    if changed_l1:
        io.open(L1_PATH, 'w', encoding='utf-8', newline='\n').write(l1_text)
        print('patched', L1_PATH)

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
