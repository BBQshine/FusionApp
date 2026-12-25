"""Patch the template engine dex for crash logging (runs after patch_template_luaapp.py).

1. `c.a.a.d.run()` (the sendError toast runnable) -> for LuaException only: write a crash log
   via net.fusionapp.crash.CrashLogger.logError and do NOT toast; other engine errors keep the
   original toast.
2. `c.a.a.h.b(...)` LuaException catch -> log via CrashLogger instead of sendMessage() toast.
3. `net.fusionapp.core.FusionApplication.onCreate()` -> CrashLogger.init(this) so the crash
   directory can be resolved from any thread.
4. `c.a.a.d.run()` LuaException branch -> `LuaErrorRecovery.maybeRecover(activity, from, error)`:
   when the message contains "Invalid base64 text" (truncated encrypted chunk -> white screen)
   the Activity is recreated once per process, guarded against a restart loop.

The engine still installs its original com.androlua.CrashHandler first. CrashLogger.init then
installs RuntimeCrashHandler (template Java source) over it: fatal errors are saved as
crash-*.log in the same files/crash directory before the isolated-process ErrorActivity opens.

CrashLogger itself is Java source in the template module; :template:assembleRelease keeps the
module's classes.dex as classes2.dex (see injectEngineDex).
"""
import io
import os
import shutil
import subprocess
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJ = os.path.join(ROOT, 'build', 'tpl_apk')
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
APKTOOL = r'C:\Users\Administrator\Desktop\XMAPP\_tools\apktool.jar'
OUT_APK = os.path.join(ROOT, 'build', 'tpl_crash.apk')
DEX_OUT = os.path.join(ROOT, 'build', 'tpl_crash_classes.dex')
ENGINE = os.path.join(ROOT, 'template', 'engine', 'classes.dex')

RUNNABLE = os.path.join(PROJ, 'smali', 'c', 'a', 'a', 'd.smali')
ENGINE_H = os.path.join(PROJ, 'smali', 'c', 'a', 'a', 'h.smali')
APP = os.path.join(PROJ, 'smali', 'net', 'fusionapp', 'core', 'FusionApplication.smali')

# ---- 1. c/a/a/d.run -------------------------------------------------------
text = io.open(RUNNABLE, encoding='utf-8').read()
anchor = '    iget-object v0, p0, Lc/a/a/d;->a:Lc/a/a/h;\n'
if 'CrashLogger' in text:
    print('d.run already patched')
else:
    assert anchor in text, 'd.run anchor not found'
    guard = (
        '    iget-object v0, p0, Lc/a/a/d;->c:Ljava/lang/Exception;\n\n'
        '    instance-of v1, v0, Lcom/luajava/LuaException;\n\n'
        '    if-eqz v1, :cond_toast\n\n'
        '    iget-object v0, p0, Lc/a/a/d;->b:Ljava/lang/String;\n\n'
        '    iget-object v1, p0, Lc/a/a/d;->c:Ljava/lang/Exception;\n\n'
        '    invoke-static {v0, v1}, Lnet/fusionapp/crash/CrashLogger;->logError('
        'Ljava/lang/String;Ljava/lang/Throwable;)V\n\n'
        '    return-void\n\n'
        '    :cond_toast\n'
    )
    text = text.replace(anchor, guard + anchor, 1)
    io.open(RUNNABLE, 'w', encoding='utf-8').write(text)
    print('d.run patched (lua errors logged, no toast)')

# ---- 1b. c/a/a/d.run LuaException branch -> recreate on "Invalid base64 text"
text = io.open(RUNNABLE, encoding='utf-8').read()
if 'LuaErrorRecovery' in text:
    print('d.run recovery already patched')
else:
    log_anchor = ('    invoke-static {v0, v1}, Lnet/fusionapp/crash/CrashLogger;->logError('
                  'Ljava/lang/String;Ljava/lang/Throwable;)V\n')
    assert log_anchor in text, 'd.run CrashLogger.logError call not found'
    recover = (
        '\n    iget-object v0, p0, Lc/a/a/d;->a:Lc/a/a/h;\n\n'
        '    iget-object v0, v0, Lc/a/a/h;->a:Landroid/app/Activity;\n\n'
        '    iget-object v1, p0, Lc/a/a/d;->b:Ljava/lang/String;\n\n'
        '    iget-object v2, p0, Lc/a/a/d;->c:Ljava/lang/Exception;\n\n'
        '    invoke-static {v0, v1, v2}, Lnet/fusionapp/crash/LuaErrorRecovery;->maybeRecover('
        'Landroid/app/Activity;Ljava/lang/String;Ljava/lang/Throwable;)V\n'
    )
    text = text.replace(log_anchor, log_anchor + recover, 1)
    io.open(RUNNABLE, 'w', encoding='utf-8').write(text)
    print('d.run patched (recreate once on "Invalid base64 text")')

# ---- 2. h.b() LuaException catch -----------------------------------------
text = io.open(ENGINE_H, encoding='utf-8').read()
start = text.find(
    '.method public varargs b(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;')
assert start >= 0, 'h.b method not found'
end = text.find('.end method', start)
body = text[start:end]
old = '    invoke-virtual {p0, p1}, Lc/a/a/h;->sendMessage(Ljava/lang/String;)V\n'
if 'CrashLogger' in body:
    print('h.b already patched')
else:
    assert old in body, 'sendMessage call not found in h.b'
    new = (
        '    const/4 v0, 0x0\n\n'
        '    invoke-static {p1, v0}, Lnet/fusionapp/crash/CrashLogger;->logError('
        'Ljava/lang/String;Ljava/lang/Throwable;)V\n'
    )
    body = body.replace(old, new, 1)
    text = text[:start] + body + text[end:]
    io.open(ENGINE_H, 'w', encoding='utf-8').write(text)
    print('h.b patched (lua error logged instead of toast)')

# ---- 3. FusionApplication.onCreate -> CrashLogger.init -------------------
text = io.open(APP, encoding='utf-8').read()
marker = '    invoke-super {p0}, Lcom/androlua/LuaApplication;->onCreate()V\n'
if 'CrashLogger' in text:
    print('FusionApplication already patched')
else:
    assert marker in text, 'onCreate super call not found'
    call = (marker +
            '\n    invoke-static {p0}, Lnet/fusionapp/crash/CrashLogger;->init('
            'Landroid/content/Context;)V\n')
    text = text.replace(marker, call, 1)
    io.open(APP, 'w', encoding='utf-8').write(text)
    print('FusionApplication.onCreate patched (CrashLogger.init)')

# ---- 4. rebuild classes.dex ---------------------------------------------
for p in (OUT_APK, DEX_OUT):
    if os.path.exists(p):
        os.remove(p)
r = subprocess.run([JAVA, '-jar', APKTOOL, 'b', PROJ, '-r', '-o', OUT_APK],
                   capture_output=True, text=True, encoding='utf-8', errors='replace')
print((r.stdout or '')[-400:])
if r.returncode != 0:
    print((r.stderr or '')[-2000:])
    raise SystemExit('apktool build failed')

with zipfile.ZipFile(OUT_APK) as z:
    data = z.read('classes.dex')
open(DEX_OUT, 'wb').write(data)
print('classes.dex:', len(data), 'bytes,', DEX_OUT)

shutil.copyfile(DEX_OUT, ENGINE)
print('engine/classes.dex <-', ENGINE)
