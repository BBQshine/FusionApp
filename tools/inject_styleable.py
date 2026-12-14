import os
import zipfile

FULL = r'app/libs/fusionapp-libs-full.jar'
JAR = r'app/libs/fusionapp-libs.jar'
TMP = JAR + '.tmp'

ENTRY = 'net/fusionapp/R$styleable.class'

with zipfile.ZipFile(FULL) as zf:
    data = zf.read(ENTRY)

with zipfile.ZipFile(JAR) as zin, zipfile.ZipFile(TMP, 'w', zipfile.ZIP_DEFLATED) as zout:
    seen = False
    for item in zin.infolist():
        if item.filename == ENTRY:
            seen = True
            continue
        zout.writestr(item, zin.read(item.filename))
    if not seen:
        info = zipfile.ZipInfo(ENTRY)
        info.compress_type = zipfile.ZIP_DEFLATED
        zout.writestr(info, data)

os.replace(TMP, JAR)
print('injected', ENTRY, len(data), 'bytes')
