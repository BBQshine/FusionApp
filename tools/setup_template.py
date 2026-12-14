#!/usr/bin/env python3
"""Rebuild the `template/` module from app/src/main/assets/app.apk (the IDE packaging template).

The template is packaged as `net.fusionapp.core` and contains 5173 classes in a single
classes.dex.  Rather than re-compiling jadx sources (or round-tripping the dex through
dex2jar, which breaks the verifier semantics of a few classes), the template module
builds only resources/manifest and then injects `template/engine/classes.dex` into the
release APK at packaging time.  Resource IDs are pinned to the original table via
`--stable-ids`, so runtime resource lookups keep working.

Usage (from repo root, JDK 17 + apktool + dex-tools available):
    python tools/setup_template.py
"""
import os
import re
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# prefer the preserved original template; assets/app.apk is overwritten by every build
ORIGINAL = os.path.join(ROOT, 'template', 'engine', 'original-app.apk')
APK = ORIGINAL if os.path.exists(ORIGINAL) else os.path.join(ROOT, 'app', 'src', 'main', 'assets', 'app.apk')
WORK = os.path.join(ROOT, 'build', 'template-apktool')
DEX = os.path.join(ROOT, 'build', 'template-dex')
MODULE = os.path.join(ROOT, 'template')
SRC = os.path.join(MODULE, 'src', 'main')

JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
APKTOOL = r'C:\Users\Administrator\Desktop\XMAPP\_tools\apktool.jar'
DEX_TOOLS = r'C:\Users\Administrator\Desktop\XMAPP\_tools\dex-tools-v2.4'
PKG = 'net.fusionapp.core'


def run(args):
    print('+', ' '.join(args[:3]), '...')
    env = dict(os.environ, JAVA_TOOL_OPTIONS='-Duser.language=en -Duser.country=US')
    p = subprocess.run(args, env=env, capture_output=True, text=True, errors='replace')
    if p.returncode != 0:
        sys.stderr.write(p.stdout + p.stderr)
        raise SystemExit('command failed: ' + ' '.join(args))


def decode():
    if not os.path.isdir(WORK):
        run([JAVA, '-jar', APKTOOL, 'd', '-f', '-o', WORK, APK])


def extract_engine():
    """Keep the original classes.dex: it is the engine itself and must not be rebuilt.

    dex2jar -> d8 round trips mangle a handful of classes (e.g.
    androidx.core.view.WindowInsetsCompat$BuilderImpl29 fails ART verification on
    Android 15), so the module ships the untouched dex and injects it after packaging.
    """
    os.makedirs(DEX, exist_ok=True)
    dex = os.path.join(DEX, 'classes.dex')
    if not os.path.exists(dex):
        with zipfile.ZipFile(APK) as z:
            open(dex, 'wb').write(z.read('classes.dex'))
    dst = os.path.join(MODULE, 'engine', 'classes.dex')
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(dex, dst)
    print('engine/classes.dex <- %s (%d bytes)' % (dst, os.path.getsize(dst)))


def copy_tree(src, dst):
    if os.path.isdir(dst):
        shutil.rmtree(dst)
    shutil.copytree(src, dst)


def layout():
    os.makedirs(SRC, exist_ok=True)
    copy_tree(os.path.join(WORK, 'res'), os.path.join(SRC, 'res'))
    public = os.path.join(SRC, 'res', 'values', 'public.xml')
    if os.path.exists(public):
        os.remove(public)  # aapt2 must not compile the id table itself
    copy_tree(os.path.join(WORK, 'lib'), os.path.join(SRC, 'jniLibs'))
    lua_src = os.path.join(WORK, 'unknown', 'lua')
    copy_tree(lua_src, os.path.join(SRC, 'resources', 'lua'))
    manifest = open(os.path.join(WORK, 'AndroidManifest.xml'), encoding='utf-8').read()
    # AGP 8 takes package/namespace from build.gradle.kts
    manifest = re.sub(r'\s+package="[^"]*"', '', manifest, count=1)
    manifest = re.sub(r'\s+android:compileSdkVersion="[^"]*"', '', manifest)
    manifest = re.sub(r'\s+android:compileSdkVersionCodename="[^"]*"', '', manifest)
    manifest = re.sub(r'\s+platformBuildVersionCode="[^"]*"', '', manifest)
    manifest = re.sub(r'\s+platformBuildVersionName="[^"]*"', '', manifest)
    open(os.path.join(SRC, 'AndroidManifest.xml'), 'w', encoding='utf-8').write(manifest)


def fix_dollar_names():
    """aapt2 rejects '$' in file-based resource names (e.g. $avd_hide_password__0.xml).

    Strip the leading '$' from file names and from @drawable/$... references; the
    resource table itself (public.xml) carries the mapping and keeps the original IDs.
    """
    renamed = 0
    for dirpath, _dirs, files in os.walk(os.path.join(SRC, 'res')):
        for name in files:
            if name.startswith('$'):
                src = os.path.join(dirpath, name)
                dst = os.path.join(dirpath, name[1:])
                os.replace(src, dst)
                renamed += 1
    refs = 0
    for dirpath, _dirs, files in os.walk(os.path.join(SRC, 'res')):
        for name in files:
            if not name.endswith('.xml'):
                continue
            path = os.path.join(dirpath, name)
            text = open(path, encoding='utf-8').read()
            fixed = text.replace('@drawable/$', '@drawable/')
            if fixed != text:
                open(path, 'w', encoding='utf-8').write(fixed)
                refs += 1
    print('renamed $ resources: %d, rewrote $ references in %d xml files' % (renamed, refs))


def stable_ids():
    public = os.path.join(WORK, 'res', 'values', 'public.xml')
    out = os.path.join(MODULE, 'stable-ids.txt')
    pat = re.compile(r'<public\s+type="([^"]+)"\s+name="([^"]+)"\s+id="(0x[0-9a-fA-F]+)"')
    rows = pat.findall(open(public, encoding='utf-8').read())
    lines = []
    for typ, name, rid in rows:
        if name.startswith('$'):
            name = name[1:]
        lines.append('%s:%s/%s = %s' % (PKG, typ, name, rid))
    open(out, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    print('stable-ids:', len(rows), 'entries ->', out)


def main():
    decode()
    extract_engine()
    layout()
    fix_dollar_names()
    stable_ids()
    print('template module ready at', MODULE)


if __name__ == '__main__':
    main()
