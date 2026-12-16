"""Patch the template engine so WebView loading follows HttpGuard's blocked state.

Changes applied to template/engine/classes.dex:

* com/androlua/LuaWebView: register every instance in HttpGuard.
* com/androlua/LuaWebView$1: guard the WebView request entry.
* com/androlua/LuaWebView$SimpleLuaWebViewClient: guard the WebView request entry.
* net/fusionapp/core/webcore/FusionCoreWebView: register every instance.
* c/a/a/m/z1: guard both WebViewClient request entry points used by AgentWeb.
* c/a/a/k/v/m$c: guard the page-level WebInterface request entry.

After a capture is detected HttpGuard switches to a sticky blocked state. The inserted
WebView guard returns an empty 503 response; registered WebViews are also stopped and
have blockNetworkLoads(true).

Usage (from repo root):
    python tools/patch_template_webview_guard.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_webview_guard')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_webview_guard_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_webview_guard.apk')

REQUEST_GUARD = '''    invoke-static {}, Lnet/fusionapp/core/HttpGuard;->blockedResponse()Landroid/webkit/WebResourceResponse;

    move-result-object v0

    if-eqz v0, :cond_http_guard_ok

    return-object v0

    :cond_http_guard_ok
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


def read_lines(path):
    return io.open(path, encoding='utf-8').read().splitlines()


def write_lines(path, lines):
    io.open(path, 'w', encoding='utf-8', newline='\n').write('\n'.join(lines) + '\n')


def find_method(lines, header):
    header = header.strip()
    for i, line in enumerate(lines):
        if line.strip() == header:
            j = i
            while j < len(lines) and lines[j].strip() != '.end method':
                j += 1
            if j >= len(lines):
                raise RuntimeError('unterminated method: ' + header)
            return i, j
    raise RuntimeError('method not found: ' + header)


def patch_constructor(path, header):
    lines = read_lines(path)
    start, end = find_method(lines, header)
    body = lines[start:end]
    if any('HttpGuard;->registerWebView' in line for line in body):
        return False
    ret = None
    for i in range(start, end):
        if lines[i].strip() == 'return-void':
            ret = i
    if ret is None:
        raise RuntimeError('constructor return-void not found: ' + header)
    lines[ret:ret + 1] = [
        '    invoke-static {p0}, Lnet/fusionapp/core/HttpGuard;->registerWebView(Landroid/webkit/WebView;)V',
        '',
        '    return-void',
    ]
    write_lines(path, lines)
    return True


def patch_request_method(path, header):
    lines = read_lines(path)
    start, end = find_method(lines, header)
    body = lines[start:end]
    if any('HttpGuard;->blockedResponse' in line for line in body):
        return False
    locals_line = None
    for i in range(start, end):
        s = lines[i].strip()
        if s.startswith('.locals ') or s.startswith('.registers '):
            locals_line = i
            break
    if locals_line is None:
        raise RuntimeError('locals/registers missing in ' + header)
    insert = locals_line + 1
    in_annotation = False
    while insert < end:
        s = lines[insert].strip()
        if s.startswith('.annotation'):
            in_annotation = True
            insert += 1
            continue
        if in_annotation:
            if s == '.end annotation':
                in_annotation = False
            insert += 1
            continue
        if not s or s.startswith('#') or s.startswith('.') or s.startswith(':'):
            insert += 1
            continue
        break
    if insert >= end:
        raise RuntimeError('instruction insertion point not found: ' + header)
    lines[insert:insert] = REQUEST_GUARD.rstrip('\n').splitlines() + ['']
    write_lines(path, lines)
    return True


def patch_all():
    base = os.path.join(WORK, 'smali')
    changed = 0
    changed += patch_constructor(
        os.path.join(base, 'com', 'androlua', 'LuaWebView.smali'),
        '.method public constructor <init>(Lnet/fusionapp/core/FusionActivity;)V')
    changed += patch_request_method(
        os.path.join(base, 'com', 'androlua', 'LuaWebView$1.smali'),
        '.method public shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;')
    changed += patch_request_method(
        os.path.join(base, 'com', 'androlua', 'LuaWebView$SimpleLuaWebViewClient.smali'),
        '.method public shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;')
    changed += patch_constructor(
        os.path.join(base, 'net', 'fusionapp', 'core', 'webcore', 'FusionCoreWebView.smali'),
        '.method public constructor <init>(Landroid/content/Context;)V')
    changed += patch_request_method(
        os.path.join(base, 'c', 'a', 'a', 'm', 'z1.smali'),
        '.method public shouldInterceptRequest(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;')
    changed += patch_request_method(
        os.path.join(base, 'c', 'a', 'a', 'm', 'z1.smali'),
        '.method public shouldInterceptRequest(Landroid/webkit/WebView;Ljava/lang/String;)Landroid/webkit/WebResourceResponse;')
    changed += patch_request_method(
        os.path.join(base, 'c', 'a', 'a', 'k', 'v', 'm$c.smali'),
        '.method public shouldInterceptRequest(Landroid/webkit/WebView;Landroid/webkit/WebResourceRequest;)Landroid/webkit/WebResourceResponse;')
    return changed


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
    try:
        changed = patch_all()
    except Exception as e:
        print('webview guard patch failed:', e)
        return 1
    if changed == 0:
        print('engine already patched; no rebuild needed')
        return 0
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
    print('patched methods:', changed)
    print('engine/classes.dex <-', ENGINE, len(data), 'bytes')
    return 0


if __name__ == '__main__':
    sys.exit(main())
