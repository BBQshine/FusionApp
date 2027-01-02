"""Rebuild app/libs/fusionapp-libs.jar from the pristine full jar.

Most former ASM patch targets are now Java source. Rebuild order: strip the
recompiled classes listed in tools/compiled-classes.txt + R classes, apply the
remaining ASM patch steps (currently PatchGlideRecycledCache), relocate the
legacy coroutines package, re-inject the full R$styleable (AGP only generates
styleables used by app/libs, dropping the rest), and finally rename it to
RStyleable so AGP's generated net.fusionapp.R$styleable cannot shadow it.

`steps` is intentionally kept minimal. Every step is still verified to change
at least one entry, so a patch whose target bytecode disappeared fails instead
of silently leaving the old class. The remaining PatchSoraEdgeScroll.java
(shared with patch_editor_aar.py) and RenameStyleable.java are compiled into
build/tools on every run.
"""
import glob
import os
import subprocess
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FULL = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs-full.jar')
OUT = os.path.join(ROOT, 'app', 'libs', 'fusionapp-libs.jar')
STRIPPED = os.path.join(ROOT, 'build', 'jar-stripped.jar')
TOOLS = os.path.join(ROOT, 'build', 'tools')
ASM_LIB = os.path.join(ROOT, 'tools', 'lib')
ASM = ';'.join([
    os.path.join(ASM_LIB, 'asm-9.5.jar'),
    os.path.join(ASM_LIB, 'asm-tree-9.5.jar'),
    os.path.join(ASM_LIB, 'asm-commons-9.5.jar'),
])
COMPILED = os.path.join(ROOT, 'tools', 'compiled-classes.txt')

# Compile every patch from source on each run. The script used to rely on
# precompiled build/tools classes, so a new Patch*.java was absent until compiled
# by hand.
os.makedirs(TOOLS, exist_ok=True)
patch_sources = sorted(glob.glob(os.path.join(ROOT, 'tools', 'Patch*.java')))
patch_sources.append(os.path.join(ROOT, 'tools', 'RenameStyleable.java'))
patch_sources.append(os.path.join(ROOT, 'tools', 'RelocateLegacyCoroutines.java'))
subprocess.check_call(['javac', '-encoding', 'UTF-8', '-cp', ASM, '-d', TOOLS]
                      + patch_sources)

compiled = set()
with open(COMPILED, encoding='utf-8') as fh:
    compiled = {line.strip() for line in fh if line.strip()}

# sora-editor 以独立 jar 提供这些类，jar 里不能重复打包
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

# MD3 dependency closure resolved by Gradle for :app.  Every package below is
# delivered by an AAR/jar on debugRuntimeClasspath (including each library's
# R / R$ classes), so the same packages must not remain in the vendored jar.
# Keep only packages that are still provided by the vendored jar (navigation,
# preference, GMS/Firebase, Glide, AndroLua, sora-editor, etc.).
M3_DEPENDENCY_PREFIXES = (
    'com/google/android/material/',
    'androidx/appcompat/',
    'androidx/core/',
    'androidx/activity/',
    'androidx/fragment/',
    'androidx/lifecycle/',
    'androidx/recyclerview/',
    'androidx/cardview/',
    'androidx/coordinatorlayout/',
    'androidx/constraintlayout/',
    'androidx/transition/',
    'androidx/vectordrawable/',
    'androidx/viewpager2/',
    'androidx/viewpager/',
    'androidx/drawerlayout/',
    'androidx/customview/',
    'androidx/interpolator/',
    'androidx/loader/',
    'androidx/savedstate/',
    'androidx/versionedparcelable/',
    'androidx/emoji2/',
    'androidx/cursoradapter/',
    'androidx/dynamicanimation/',
    'androidx/resourceinspection/',
    'androidx/graphics/',
    'androidx/annotation/',
    'androidx/concurrent/',
    'androidx/collection/',
    'androidx/arch/core/',
    'androidx/startup/',
    'androidx/tracing/',
    'androidx/profileinstaller/',
    'android/support/',
)

# kotlinx.coroutines is NOT in M3_DEPENDENCY_PREFIXES. Gradle resolves
# kotlinx-coroutines 1.6.4 for Material 1.13, but the vendored jar carries an
# R8-obfuscated legacy copy (kotlinx/coroutines/a0, c, d0, z0, ...) that the
# old jar bytecode references. They are binary-incompatible, so the legacy
# package is kept and relocated to legacy/kotlinx/coroutines/ below, together
# with every reference to it from remaining legacy classes.

dropped_source = 0
dropped_r = 0
dropped_sora = 0
dropped_old_icon_designer = 0
dropped_old_icon_library = 0
dropped_m3_libs = 0
styleable_data = None
with zipfile.ZipFile(FULL) as zin, zipfile.ZipFile(STRIPPED, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        name = item.filename
        if (name.startswith('net/fusionapp/devutil/design/IconDesignerActivity')
                and name.endswith('.class')):
            # Replaced by app source net.fusionapp.devutil.design.IconDesignerActivity
            # extending com.icon.designer.IconDesignerActivity.
            dropped_old_icon_designer += 1
            continue
        if (name.startswith('net/fusionapp/devutil/library/IconsLibraryActivity')
                and name.endswith('.class')):
            # Replaced by com.icon.designer.IconLibraryActivity (manifest alias keeps
            # the old component name); the legacy bytecode loaded stripped
            # kotlinx.coroutines classes and crashed when callers resolved it.
            dropped_old_icon_library += 1
            continue
        if name.endswith('.class'):
            fq = name[:-6].replace('/', '.')
            if fq == 'net.fusionapp.R$styleable':
                # 先留一份，patches 之后重新注入并改名
                styleable_data = zin.read(name)
                dropped_r += 1
                continue
            if fq == 'net.fusionapp.R' or fq.startswith('net.fusionapp.R$'):
                dropped_r += 1
                continue
            if fq in KOTLIN_DUPES or fq.startswith('androidx.collection.'):
                dropped_sora += 1
                continue
            if name.startswith(M3_DEPENDENCY_PREFIXES):
                dropped_m3_libs += 1
                continue
            if fq in compiled:
                dropped_source += 1
                continue
        zout.writestr(item, zin.read(name))

print('stripped: source', dropped_source, 'R', dropped_r, 'sora-dupes', dropped_sora,
      'm3-library-classes', dropped_m3_libs, 'old-icon-designer', dropped_old_icon_designer,
      'old-icon-library', dropped_old_icon_library)


def changed_entries(before, after):
    """Names of jar entries whose CRC/size differ (catches silent no-op patches)."""
    with zipfile.ZipFile(before) as zin, zipfile.ZipFile(after) as zout:
        old = {i.filename: (i.CRC, i.file_size) for i in zin.infolist()}
        new = {i.filename: (i.CRC, i.file_size) for i in zout.infolist()}
    return sorted(name for name in set(old) | set(new) if old.get(name) != new.get(name))

steps = [
    # Guard Glide's memory cache against bitmaps recycled by the Lua runtime:
    # on Activity destroy RequestManager.clear -> EngineResource.release ->
    # LruResourceCache.put -> Util.getBitmapByteSize throws on a recycled
    # bitmap and crashes onDestroy ("Cannot obtain size for recycled Bitmap").
    ('PatchGlideRecycledCache', 'jar-p-glide-cache.jar'),
]
current = STRIPPED

# Move the legacy obfuscated kotlinx.coroutines package (and legacy callers'
# references to it) out of the namespace claimed by kotlinx-coroutines 1.6.4.
relocated = os.path.join(ROOT, 'build', 'jar-legacy-coroutines.jar')
subprocess.check_call([
    'java', '-cp', TOOLS + ';' + ASM, 'RelocateLegacyCoroutines', current, relocated,
])
current = relocated

for cls, out_name in steps:
    out = os.path.join(ROOT, 'build', out_name)
    subprocess.check_call([
        'java', '-cp', TOOLS + ';' + ASM, cls, current, out,
    ])
    # A patch that no longer matches its target bytecode can silently produce an
    # unchanged jar. Fail the rebuild instead of shipping an unpatched class.
    changed = changed_entries(current, out)
    if not changed:
        raise SystemExit(
            f'{cls}: patch made no changes; target bytecode probably changed')
    print(f'{cls}: {len(changed)} class(es) changed')
    current = out

if styleable_data is None:
    sys.exit('R$styleable not found in full jar')

injected = os.path.join(ROOT, 'build', 'jar-p4-styleable.jar')
with zipfile.ZipFile(current) as zin, zipfile.ZipFile(injected, 'w', zipfile.ZIP_DEFLATED) as zout:
    for item in zin.infolist():
        if item.filename == 'net/fusionapp/R$styleable.class':
            continue
        zout.writestr(item, zin.read(item.filename))
    info = zipfile.ZipInfo('net/fusionapp/R$styleable.class')
    info.compress_type = zipfile.ZIP_DEFLATED
    zout.writestr(info, styleable_data)

renamed = os.path.join(ROOT, 'build', 'jar-p5-renamed.jar')
subprocess.check_call([
    'java', '-cp', TOOLS + ';' + ASM, 'RenameStyleable', injected, renamed,
])
current = renamed

if os.path.exists(OUT):
    os.chmod(OUT, 0o666)
    os.remove(OUT)
os.replace(current, OUT)
with zipfile.ZipFile(OUT) as z:
    names = z.namelist()
print('final entries:', len(names),
      'R$styleable:', 'net/fusionapp/R$styleable.class' in names,
      'RStyleable:', 'net/fusionapp/RStyleable.class' in names,
      'MainActivity in jar:', 'net/fusionapp/MainActivity.class' in names)
