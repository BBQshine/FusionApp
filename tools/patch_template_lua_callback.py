"""Patch the template engine's LuaInvocationHandler callback-error fallback.

When a Lua-implemented Java interface method throws, LuaInvocationHandler catches the exception
and returns the Java default for the method's return type. For object return types that default is
null. View.OnApplyWindowInsetsListener must return a non-null WindowInsets; if the Lua callback
errors (for example `dock` is nil), returning null makes ViewGroup throw
NullPointerException on WindowInsets.isConsumed().

This patch keeps the original args array in a new local and, on the exception path, calls
com/luajava/LuaCallbackFallback.fallback(returnType, args). The helper class comes from the
template module's Java sources (merged into the same dex by injectEngineDex).

Usage (from repo root):
    python tools/patch_template_lua_callback.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_lua_callback')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_lua_callback_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_lua_callback.apk')
TARGET = os.path.join(WORK, 'smali', 'com', 'luajava', 'LuaInvocationHandler.smali')

OLD_HEADER = '''.method public invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
    .locals 6
'''

NEW_HEADER = '''.method public invoke(Ljava/lang/Object;Ljava/lang/reflect/Method;[Ljava/lang/Object;)Ljava/lang/Object;
    .locals 7

    move-object v6, p3
'''

OLD_CATCH = '''    invoke-interface {v2, v1, p3}, Lcom/androlua/LuaContext;->sendError(Ljava/lang/String;Ljava/lang/Exception;)V

    :cond_8
'''

NEW_CATCH = '''    invoke-interface {v2, v1, p3}, Lcom/androlua/LuaContext;->sendError(Ljava/lang/String;Ljava/lang/Exception;)V

    if-nez v5, :cond_8

    invoke-static {p2, v6}, Lcom/luajava/LuaCallbackFallback;->fallback(Ljava/lang/Class;Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    :cond_8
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
    if 'LuaCallbackFallback' in text:
        print('engine already patched; no rebuild needed')
        return 0
    if OLD_HEADER not in text or OLD_CATCH not in text:
        print('LuaInvocationHandler invoke pattern not found in', TARGET)
        return 1
    text = text.replace(OLD_HEADER, NEW_HEADER, 1)
    text = text.replace(OLD_CATCH, NEW_CATCH, 1)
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
