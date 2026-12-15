"""Patch the sora-editor AAR's selection edge-scroll speed.

Input:  app/libs/editor-0.24.4-original.aar (pristine upstream AAR)
Output: app/libs/editor-0.24.4.aar (patched AAR used by the app build)

The patch modifies io/github/rosemoe/sora/widget/EditorTouchEventHandler:
  * isSameSign threshold 100000.0 -> 0.0001, so EdgeScrollRunnable accelerates;
  * initial edge scroll step 8dp -> 12dp for faster handle dragging.

Usage (from repo root):
    python tools/patch_editor_aar.py
"""
import os
import shutil
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = r'C:\Program Files\Java\jdk-17\bin\java.exe'
JAVAC = r'C:\Program Files\Java\jdk-17\bin\javac.exe'
ASM_LIB = os.path.join(ROOT, 'tools', 'lib')
ASM = ';'.join([
    os.path.join(ASM_LIB, 'asm-9.5.jar'),
    os.path.join(ASM_LIB, 'asm-tree-9.5.jar'),
])
ORIGINAL = os.path.join(ROOT, 'app', 'libs', 'editor-0.24.4-original.aar')
TARGET = os.path.join(ROOT, 'app', 'libs', 'editor-0.24.4.aar')
WORK = os.path.join(ROOT, 'build', 'editor_aar_patch')
WORK_JAR = os.path.join(WORK, 'classes.jar')
PATCHED_JAR = os.path.join(WORK, 'classes-patched.jar')
TOOL_CLASSES = os.path.join(ROOT, 'build', 'tools')


def run(args):
    return subprocess.run(args, capture_output=True, text=True, encoding='utf-8',
                          errors='replace')


def main():
    if not os.path.isfile(ORIGINAL):
        print('missing original AAR:', ORIGINAL)
        return 1
    if os.path.isdir(WORK):
        shutil.rmtree(WORK)
    os.makedirs(WORK, exist_ok=True)
    os.makedirs(TOOL_CLASSES, exist_ok=True)

    with zipfile.ZipFile(ORIGINAL) as z:
        entries = z.infolist()
        classes = z.read('classes.jar')
    with open(WORK_JAR, 'wb') as fh:
        fh.write(classes)

    r = run([JAVAC, '-encoding', 'UTF-8', '-cp', ASM, '-d', TOOL_CLASSES,
             os.path.join(ROOT, 'tools', 'PatchSoraEdgeScroll.java')])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1

    r = run([JAVA, '-cp', TOOL_CLASSES + ';' + ASM,
             'PatchSoraEdgeScroll', WORK_JAR, PATCHED_JAR])
    if r.returncode != 0:
        sys.stderr.write((r.stdout or '') + (r.stderr or ''))
        return 1

    with open(PATCHED_JAR, 'rb') as fh:
        patched_classes = fh.read()

    tmp = TARGET + '.tmp'
    with zipfile.ZipFile(ORIGINAL) as zin, zipfile.ZipFile(tmp, 'w') as zout:
        for item in entries:
            if item.filename == 'classes.jar':
                data = patched_classes
            else:
                data = zin.read(item.filename)
            zout.writestr(item, data)
    os.replace(tmp, TARGET)
    print('patched AAR ->', TARGET)
    return 0


if __name__ == '__main__':
    sys.exit(main())
