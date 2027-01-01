#!/usr/bin/env python3
"""Restore old resources that new AARs dropped but retained bytecode still references.

The missing names were found by tools/verify_stable_ids.py after the first
resource-cleanup build.  They are held as placeholders so their stable IDs stay
resolvable for androidx.navigation/preference and third-party R classes that are
still present in fusionapp-libs.jar.
"""
from __future__ import annotations

import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
BACKUP = ROOT / "build" / "md3-backup" / "03-before-resource-delete.zip"

DRAWABLE_NAMES = [
    "abc_ic_star_black_16dp",
    "abc_ic_star_black_36dp",
    "abc_ic_star_black_48dp",
    "abc_ic_star_half_black_16dp",
    "abc_ic_star_half_black_36dp",
    "abc_ic_star_half_black_48dp",
    "abc_text_select_handle_left_mtrl_dark",
    "abc_text_select_handle_left_mtrl_light",
    "abc_text_select_handle_middle_mtrl_dark",
    "abc_text_select_handle_middle_mtrl_light",
    "abc_text_select_handle_right_mtrl_dark",
    "abc_text_select_handle_right_mtrl_light",
]


def main() -> int:
    copied = 0
    with zipfile.ZipFile(BACKUP) as z:
        for info in z.infolist():
            n = info.filename
            if not n.startswith("app/src/main/res/drawable"):
                continue
            name = Path(n).stem
            if Path(n).name.endswith(".9.png"):
                name = Path(n).name[:-6]
            if name not in DRAWABLE_NAMES:
                continue
            dest = ROOT / n
            if dest.exists():
                continue
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(z.read(info))
            copied += 1
    compat = RES / "values" / "legacy_md3_compat.xml"
    compat.parent.mkdir(parents=True, exist_ok=True)
    compat.write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<resources>\n'
        '    <!-- Retained old AppCompat resources still referenced by legacy R classes. -->\n'
        '    <bool name="abc_allow_stacked_button_bar">false</bool>\n'
        '</resources>\n',
        encoding="utf-8", newline="\n")
    print("restored drawable files:", copied, "and bool placeholder")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
