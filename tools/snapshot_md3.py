#!/usr/bin/env python3
"""Create a rollback snapshot for the MD3 upgrade (no Git in this workspace).

Usage:
    python tools/snapshot_md3.py <name>

The archive is written to build/md3-backup/<name>.zip and contains the
critical resource, dependency, theme and build files relative to the repo root.
Paths that do not exist yet are skipped so the same helper can be reused
before and after every stage.
"""
from __future__ import annotations

import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "build" / "md3-backup"

INCLUDE_DIRS = [
    "app/src/main/res",
    "app/src/main/java",
    "app/src/main/assets/fusionproject/theme",
    "app/src/main/assets/project",
    "app/src/main/generated/baselineProfiles",
    "template/src/main/res",
    "template/src/main/java",
    "template/src/main/generated/baselineProfiles",
    "template/src/templateProfile/assets",
    "templatebaselineprofile/src/main/java",
    "tools",
]

INCLUDE_FILES = [
    "app/libs/fusionapp-libs.jar",
    "app/libs/fusionapp-libs-full.jar",
    "app/build.gradle.kts",
    "template/build.gradle.kts",
    "template/stable-ids.txt",
    "template/engine/classes.dex",
    "template/engine/classes-filtered.dex",
    "app/src/main/AndroidManifest.xml",
    "template/src/main/AndroidManifest.xml",
    "app/src/main/java/net/fusionapp/core/R.java",
    "app/src/main/java/net/fusionapp/core/ui/FusionUiCoreManger.java",
    "app/src/main/java/net/fusionapp/core/h.java",
    "app/src/main/java/net/fusionapp/ui/view/Material3Switch.java",
    "app/src/main/assets/fusionproject/theme/Default_Light.json",
    "app/src/main/assets/project/Default_Light.json",
    "app/src/main/assets/templates.zip",
    "app/src/main/assets/pm/AndroidManifest.xml",
    "app/src/main/res/values/styles.xml",
    "app/src/main/res/values-night/styles.xml",
    "build/R_old.java",
    "README.md",
    "MD3_UPGRADE_PLAN.md",
]


def main() -> int:
    if len(sys.argv) != 2 or not sys.argv[1].strip():
        print("usage: python tools/snapshot_md3.py <name>")
        return 2
    name = sys.argv[1].strip()
    if any(ch in name for ch in '<>:"/\\|?*'):
        print("snapshot name contains an invalid filename character")
        return 2
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    out = OUT_DIR / (name + ".zip")
    files: dict[str, Path] = {}
    for rel_dir in INCLUDE_DIRS:
        directory = ROOT / rel_dir
        if directory.is_dir():
            for p in directory.rglob("*"):
                if p.is_file():
                    files[p.relative_to(ROOT).as_posix()] = p
    for rel in INCLUDE_FILES:
        p = ROOT / rel
        if p.is_file():
            files[rel] = p
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as zf:
        for rel in sorted(files):
            zf.write(files[rel], rel)
    print(f"wrote {out}: {len(files)} files, {out.stat().st_size} bytes")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
