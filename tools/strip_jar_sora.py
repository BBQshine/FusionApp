"""Strip classes from app/libs/fusionapp-libs.jar that sora-editor brings as separate jars.

Removes:
  * the 9 kotlin classes that also exist in kotlin-stdlib-2.2.21.jar
  * every androidx/collection/** class (we ship collection-1.5.0.jar)
Keeps R$styleable (see strip_jar.py).
"""
import os
import re
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.jar')
TMP = JAR + '.new'
FULL = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs-full.jar')
LOG = os.path.join(ROOT, 'build', 'removed-jar-classes.txt')

KEEP_R = 'net.fusionapp.R$styleable'
KOTLIN_DUPES = {
    'kotlin.KotlinNothingValueException',
    'kotlin.KotlinNullPointerException',
    'kotlin.NoWhenBranchMatchedException',
    'kotlin.TypeCastException',
    'kotlin.UninitializedPropertyAccessException',
    'kotlin.io.AccessDeniedException',
    'kotlin.io.FileAlreadyExistsException',
    'kotlin.io.FileSystemException',
    'kotlin.io.NoSuchFileException',
}


def is_r_class(fq):
    if fq == KEEP_R:
        return False
    return fq == 'net.fusionapp.R' or fq.startswith('net.fusionapp.R$')


removed = []
with zipfile.ZipFile(JAR) as zin, zipfile.ZipFile(TMP, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        name = item.filename
        if name.endswith('.class'):
            fq = name[:-6].replace('/', '.')
            if fq in KOTLIN_DUPES or fq.startswith('androidx.collection.'):
                removed.append(fq)
                continue
        zout.writestr(item, zin.read(name))

os.replace(TMP, JAR)

# make sure R$styleable stays present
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

with open(LOG, 'a', encoding='utf-8') as fh:
    fh.write('\n'.join('SORA ' + x for x in removed) + '\n')

print('removed', len(removed))
with zipfile.ZipFile(JAR) as z:
    print('entries', len(z.namelist()))
