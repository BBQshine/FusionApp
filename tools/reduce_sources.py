#!/usr/bin/env python3
"""Iteratively move javac-failing sources out to decompiled/ and compile the rest."""
import os, re, shutil, subprocess, sys, glob

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'app', 'src', 'main', 'java')
OUT = os.path.join(ROOT, 'decompiled', 'java')
BUILD = os.path.join(ROOT, 'build')
JAVAC = r'C:\Program Files\Java\jdk-17\bin\javac.exe'
AJ = r'D:\Android\Sdk\platforms\android-35\android.jar'
LIB = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.jar')
rjar = glob.glob(os.path.join(ROOT, 'app', 'build', 'intermediates', '**', 'R.jar'), recursive=True)
RJAR = rjar[0] if rjar else ''
CLASSES = os.path.join(BUILD, 'allclasses')

def sources():
    out = []
    for dp, dn, fn in os.walk(SRC):
        for f in fn:
            if f.endswith('.java'):
                out.append(os.path.join(dp, f))
    return sorted(out)

def compile_once(files):
    os.makedirs(CLASSES, exist_ok=True)
    lst = os.path.join(BUILD, 'sources.txt')
    with open(lst, 'w', encoding='ascii') as fh:
        fh.write('\n'.join(files))
    log = os.path.join(BUILD, 'compile.log')
    cmd = [JAVAC, '-encoding', 'UTF-8', '-proc:none', '-nowarn', '-Xmaxerrs', '99999',
           '-d', CLASSES, '-cp', ';'.join([AJ, RJAR, LIB]), '-sourcepath', SRC, '@' + lst]
    env = dict(os.environ, JAVA_TOOL_OPTIONS='-Duser.language=en -Duser.country=US')
    with open(log, 'w', encoding='utf-8', errors='replace') as fh:
        p = subprocess.run(cmd, stdout=fh, stderr=subprocess.STDOUT, env=env)
    text = open(log, 'rb').read().decode('gbk', 'replace')
    bad = set()
    for line in text.splitlines():
        m = re.match(r'(.+?\.java):\d+: (?:error|错误):', line)
        if m:
            bad.add(os.path.normpath(m.group(1)))
    return p.returncode, bad, text

def main():
    moved = []
    for it in range(1, 120):
        files = sources()
        rc, bad, text = compile_once(files)
        errs = sum(1 for l in text.splitlines() if re.search(r':\d+: (error|错误):', l))
        print(f'iter {it}: files={len(files)} rc={rc} errors={errs} bad_files={len(bad)}', flush=True)
        if rc == 0:
            print('COMPILE OK', flush=True)
            break
        if not bad:
            print('no parseable errors, abort', flush=True)
            open(os.path.join(BUILD, 'compile_tail.txt'), 'w', encoding='utf-8').write(text[-4000:])
            return 1
        for b in sorted(bad):
            rel = os.path.relpath(b, SRC)
            dst = os.path.join(OUT, rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.move(b, dst)
            moved.append(rel)
        with open(os.path.join(BUILD, 'moved-sources.txt'), 'a', encoding='utf-8') as fh:
            for b in sorted(bad):
                fh.write(os.path.relpath(b, SRC) + '\n')
    else:
        print('did not converge', flush=True)
        return 1
    # record compiled FQCNs
    classes = []
    for dp, dn, fn in os.walk(CLASSES):
        for f in fn:
            if f.endswith('.class'):
                classes.append(os.path.relpath(os.path.join(dp, f), CLASSES).replace('\\', '/')[:-6].replace('/', '.'))
    with open(os.path.join(BUILD, 'compiled-classes.txt'), 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(sorted(classes)))
    print(f'moved total {len(moved)}, compiled classes {len(classes)}', flush=True)
    return 0

if __name__ == '__main__':
    sys.exit(main())
