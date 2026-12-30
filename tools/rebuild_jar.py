"""Rebuild app/libs/fusionapp-libs.jar from the pristine full jar.

Order: strip recompiled classes + R classes, then apply the ASM patches
(engine toast hook, RSASecurity key-dir removal, packager assets/icon.png removal,
SSL dialog setMessage(int) fix, non-engine pager adapter cast fix,
Lua callback exception fallback, per-page editor state, project list refresh,
AgentWeb media permissions, AgentWeb video fullscreen immersive mode,
project permission.xml bootstrap and packaging permission replacement,
default new-project package prefix and its empty-name fallback, DEX migration hook),
re-inject the full R$styleable (AGP only generates styleables used by app/libs,
dropping the rest), and finally rename it to RStyleable so AGP's generated
net.fusionapp.R$styleable cannot shadow it.
"""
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
COMPILED = os.path.join(ROOT, 'build', 'compiled-classes.txt')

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

dropped_source = 0
dropped_r = 0
dropped_sora = 0
dropped_old_icon_designer = 0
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
            if fq in compiled:
                dropped_source += 1
                continue
        zout.writestr(item, zin.read(name))

print('stripped: source', dropped_source, 'R', dropped_r, 'sora-dupes', dropped_sora,
      'old-icon-designer', dropped_old_icon_designer)

steps = [
    ('PatchEngineToast', 'jar-p1.jar'),
    ('PatchRsaSecurity', 'jar-p2.jar'),
    ('PatchBuilderAssetsIcon', 'jar-p3.jar'),
    ('PatchSslErrorMessage', 'jar-p3-ssl.jar'),
    ('PatchFusionUiCoreManager', 'jar-p3-pager.jar'),
    ('PatchLuaCallbackFallback', 'jar-p3-callback.jar'),
    ('PatchEditorPageState', 'jar-p3-editor-page-state.jar'),
    ('PatchProjectListRefresh', 'jar-p3-project-list-refresh.jar'),
    ('PatchAgentWebPermission', 'jar-p3-agentweb-permission.jar'),
    ('PatchAgentWebVideoFullscreen', 'jar-p3-agentweb-video-fullscreen.jar'),
    ('PatchProjectPermissionBootstrap', 'jar-p3-project-permission-bootstrap.jar'),
    ('PatchManifestPermissionEntry', 'jar-p3-manifest-permission-entry.jar'),
    ('PatchPackagingPermissionXml', 'jar-p3-packaging-permission-xml.jar'),
    ('PatchPackagingGuard', 'jar-p3-packaging-guard.jar'),
    ('PatchDefaultProjectPackage', 'jar-p3-default-project-package.jar'),
    ('PatchDefaultProjectPackageFallback', 'jar-p3-default-project-package-fallback.jar'),
    ('PatchDexMigration', 'jar-p3-dex-migration.jar'),
    ('PatchMcpEntry', 'jar-p3-mcp-entry.jar'),
    ('PatchAboutProjectUrl', 'jar-p3-about-project-url.jar'),
    ('PatchIdeFusionActivityState', 'jar-p3-ide-fusion-state.jar'),
    ('PatchLuaToSoHook', 'jar-p3-lua-to-so-hook.jar'),
    ('PatchApkV2Signing', 'jar-p3-apk-v2-signing.jar'),
    ('PatchMineManualRedirect', 'jar-p3-mine-manual-redirect.jar'),
    ('PatchDexReadOnlyJar', 'jar-p3-dex-readonly.jar'),
    ('PatchCglibDexReadOnlyJar', 'jar-p3-cglib-dex-readonly.jar'),
    ('PatchPermissionReceiverFlags', 'jar-p3-permission-receiver-flags.jar'),
    ('PatchStorageAccess', 'jar-p3-storage-access.jar'),
    # Keep last: replaces project/c.f(File), after earlier permission.xml hook edits.
    ('PatchPackagingManifestPreset', 'jar-p3-packaging-manifest-preset.jar'),
    ('PatchProjectSigningFeature', 'jar-p3-project-signing-feature.jar'),
    ('PatchPackagingModuleCleanup', 'jar-p3-packaging-module-cleanup.jar'),
    ('PatchAppConfigManifestSync', 'jar-p3-app-config-manifest-sync.jar'),
    ('PatchEditorRestoreGuard', 'jar-p3-editor-restore-guard.jar'),
    ('PatchDeleteFileConfirm', 'jar-p3-delete-file-confirm.jar'),
    ('PatchLuaDestroyGuard', 'jar-p3-lua-destroy-guard.jar'),
    ('PatchProjectBuildUi', 'jar-p3-project-build-ui.jar'),
    ('PatchEditorTabs', 'jar-p3-editor-tabs.jar'),
    ('PatchProjectPin', 'jar-p3-project-pin.jar'),
]
current = STRIPPED
for cls, out_name in steps:
    out = os.path.join(ROOT, 'build', out_name)
    subprocess.check_call([
        'java', '-cp', TOOLS + ';' + ASM, cls, current, out,
    ])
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
