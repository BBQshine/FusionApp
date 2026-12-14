"""Patch the template engine's FusionUiCoreManger.getFragment() ClassCastException.

The engine's getFragment(int) unconditionally casts ViewPager.getAdapter() to its own
net.fusionapp.core.ui.adapter.c. A Lua project can set a plain BasePagerAdapter (as the sample
project `c` does); pressing Back then calls FusionActivity.onKeyDown ->
getCurrentFragment -> getFragment and throws:

    java.lang.ClassCastException: BasePagerAdapter cannot be cast to adapter.c

Fix: only treat the adapter as a fragment adapter when it really is adapter.c, check the index,
and return null for foreign adapters/out-of-range items. Callers already null-check.

Usage (from repo root):
    python tools/patch_template_pager_cast.py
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
WORK = os.path.join(ROOT, 'build', 'tpl_pager_cast')
SRC_APK = os.path.join(ROOT, 'build', 'tpl_pager_cast_src.apk')
OUT_APK = os.path.join(ROOT, 'build', 'tpl_pager_cast.apk')
TARGET = os.path.join(WORK, 'smali', 'net', 'fusionapp', 'core', 'ui',
                      'FusionUiCoreManger.smali')

OLD = '''.method public getFragment(I)Lnet/fusionapp/core/ui/fragment/IFusionPage;
    .locals 1
    .annotation build Landroidx/annotation/Keep;
    .end annotation

    iget-object v0, p0, Lnet/fusionapp/core/ui/FusionUiCoreManger;->i:Lnet/fusionapp/core/ui/view/ExtendViewPager;

    invoke-virtual {v0}, Landroidx/viewpager/widget/ViewPager;->getAdapter()Landroidx/viewpager/widget/PagerAdapter;

    move-result-object v0

    check-cast v0, Lc/a/a/k/s/c;

    iget-object v0, v0, Lc/a/a/k/s/c;->a:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroidx/fragment/app/Fragment;

    check-cast p1, Lc/a/a/k/v/m;

    return-object p1
.end method
'''

NEW = '''.method public getFragment(I)Lnet/fusionapp/core/ui/fragment/IFusionPage;
    .locals 2
    .annotation build Landroidx/annotation/Keep;
    .end annotation

    iget-object v0, p0, Lnet/fusionapp/core/ui/FusionUiCoreManger;->i:Lnet/fusionapp/core/ui/view/ExtendViewPager;

    if-nez v0, :cond_0

    const/4 v0, 0x0

    return-object v0

    :cond_0
    invoke-virtual {v0}, Landroidx/viewpager/widget/ViewPager;->getAdapter()Landroidx/viewpager/widget/PagerAdapter;

    move-result-object v0

    instance-of v1, v0, Lc/a/a/k/s/c;

    if-eqz v1, :cond_1

    if-ltz p1, :cond_1

    check-cast v0, Lc/a/a/k/s/c;

    invoke-virtual {v0}, Lc/a/a/k/s/c;->getCount()I

    move-result v1

    if-ge p1, v1, :cond_1

    invoke-virtual {v0, p1}, Lc/a/a/k/s/c;->getItem(I)Landroidx/fragment/app/Fragment;

    move-result-object v0

    instance-of v1, v0, Lnet/fusionapp/core/ui/fragment/IFusionPage;

    if-nez v1, :cond_2

    :cond_1
    const/4 v0, 0x0

    return-object v0

    :cond_2
    check-cast v0, Lnet/fusionapp/core/ui/fragment/IFusionPage;

    return-object v0
.end method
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
    if NEW in text:
        print('engine already patched; no rebuild needed')
        return 0
    if OLD not in text:
        print('getFragment pattern not found in', TARGET)
        return 1
    text = text.replace(OLD, NEW, 1)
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
