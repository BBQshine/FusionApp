"""Rebuild app/libs/fusionapp-libs.jar: drop classes we recompiled from source and all R classes.

Leaves app/libs/fusionapp-libs-full.jar untouched as the pristine dex2jar export.
"""
import os, re, shutil, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.jar')
TMP = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.new.jar')
COMPILED = os.path.join(ROOT, 'build', 'compiled-classes.txt')
LOG = os.path.join(ROOT, 'build', 'removed-jar-classes.txt')

compiled = set()
if os.path.exists(COMPILED):
    with open(COMPILED, encoding='utf-8') as fh:
        compiled = {l.strip() for l in fh if l.strip()}

KEEP_R = 'net.fusionapp.R$styleable'

def is_r_class(fq):
    # AGP 的 R.jar 不含 R$styleable（自定义 View 运行时要用），保留 jar 里的这份
    if fq == KEEP_R:
        return False
    return fq == 'net.fusionapp.R' or fq.startswith('net.fusionapp.R$')

dropped = {'source': 0, 'R': 0}
removed = []
with zipfile.ZipFile(JAR) as zin, zipfile.ZipFile(TMP, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        name = item.filename
        if name.endswith('.class'):
            fq = name[:-6].replace('/', '.')
            if is_r_class(fq):
                dropped['R'] += 1
                removed.append('R ' + fq)
                continue
            if fq in compiled:
                dropped['source'] += 1
                removed.append('S ' + fq)
                continue
        zout.writestr(item, zin.read(name))

print('dropped from source set:', dropped['source'], 'R classes:', dropped['R'])
with open(LOG, 'w', encoding='utf-8') as fh:
    fh.write('\n'.join(removed))

os.replace(TMP, JAR)

# AGP 的 R.jar 不含 R$styleable：从 full jar 补回这一类
FULL = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs-full.jar')
with zipfile.ZipFile(JAR) as z:
    have = KEEP_R.replace('.', '/') + '.class' in z.namelist()
if not have:
    with zipfile.ZipFile(FULL) as zf:
        data = zf.read(KEEP_R.replace('.', '/') + '.class')
    with zipfile.ZipFile(JAR) as zin, zipfile.ZipFile(TMP, 'w', zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            zout.writestr(item, zin.read(item.filename))
        info = zipfile.ZipInfo(KEEP_R.replace('.', '/') + '.class')
        info.compress_type = zipfile.ZIP_DEFLATED
        zout.writestr(info, data)
    os.replace(TMP, JAR)

with zipfile.ZipFile(JAR) as z:
    left = [n for n in z.namelist() if n.startswith('net/fusionapp/R')]
    print('remaining R entries:', len(left))
    print('total entries:', len(z.namelist()))
