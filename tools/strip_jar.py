"""Rebuild app/libs/fusionapp-libs.jar: drop classes we recompiled from source and all R classes.

Leaves app/libs/fusionapp-libs-full.jar untouched as the pristine dex2jar export.

The jar keeps a private renamed copy of R$styleable as net.fusionapp.RStyleable;
the original net.fusionapp.R$styleable must not be shipped in the jar because AGP
generates the app's R$styleable in the project dex and the two would collide.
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

KEEP_R = 'net.fusionapp.RStyleable'

def is_r_class(fq):
    # RStyleable is a renamed private copy and must survive; R$styleable must not.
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

with zipfile.ZipFile(JAR) as z:
    left = [n for n in z.namelist() if n.startswith('net/fusionapp/R')]
    print('remaining R entries:', len(left))
    print('total entries:', len(z.namelist()))
