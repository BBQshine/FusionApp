"""Strip classes from app/libs/fusionapp-libs.jar that sora-editor brings as separate jars.

Removes:
  * the 9 kotlin classes that also exist in kotlin-stdlib-2.2.21.jar
  * every androidx/collection/** class (we ship collection-1.5.0.jar)
The later strip_jar.py pass keeps the private RStyleable copy and removes the
original R$styleable (see strip_jar.py).
"""
import os
import re
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAR = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.jar')
TMP = JAR + '.new'
LOG = os.path.join(ROOT, 'build', 'removed-jar-classes.txt')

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

with open(LOG, 'a', encoding='utf-8') as fh:
    fh.write('\n'.join('SORA ' + x for x in removed) + '\n')

print('removed', len(removed))
with zipfile.ZipFile(JAR) as z:
    print('entries', len(z.namelist()))
