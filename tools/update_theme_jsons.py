#!/usr/bin/env python3
"""Update default ThemeConfig JSON files to the static M3 palette.

Only color fields change; every existing drawer/indicator/toolbar field stays
present so old projects continue to deserialize with the same schema.
"""
from __future__ import annotations

import json
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIGHT_ASSETS = [
    ROOT / "app" / "src" / "main" / "assets" / "fusionproject" / "theme" / "Default_Light.json",
    ROOT / "app" / "src" / "main" / "assets" / "project" / "Default_Light.json",
]
ZIP_PATH = ROOT / "app" / "src" / "main" / "assets" / "templates.zip"
PROFILE_THEME = ROOT / "template" / "src" / "templateProfile" / "assets" / "theme" / "Default_Light.json"

LIGHT_COLORS = {
    "colorPrimary": "#FBF8FF",
    "colorAccent": "#3F5FCC",
    "textColorPrimary": "#1B1B21",
    "textColorSecondary": "#45464F",
    "windowBackground": "#FBF8FF",
}
DARK_COLORS = {
    "colorPrimary": "#131318",
    "colorAccent": "#B4C5FF",
    "textColorPrimary": "#E5E1E9",
    "textColorSecondary": "#C6C5D0",
    "windowBackground": "#131318",
}


def apply_palette(data: dict, night: bool) -> dict:
    colors = DARK_COLORS if night else LIGHT_COLORS
    data["nightMode"] = night
    data["statusBarDark"] = not night
    data.setdefault("colors", {}).update(colors)
    drawer = data.setdefault("drawerStyle", {})
    drawer.update({
        "itemTextColor": colors["textColorPrimary"],
        "itemIconTint": colors["textColorSecondary"],
        "dividerColor": "#45464F" if night else "#C6C5D0",
    })
    indicator = data.setdefault("indicatorStyle", {})
    indicator.update({
        "lineColors": ["#B4C5FF", "#E6BAD7", "#C3C5DD"] if night
        else ["#3F5FCC", "#77536D", "#5B5D72", "#3F5FCC"],
        "titleNormalColor": colors["textColorSecondary"],
        "titleSelectedColor": colors["colorAccent"],
        "background": colors["windowBackground"],
    })
    toolbar = data.setdefault("toolbarStyle", {})
    toolbar.update({
        "searchBarTextColor": colors["textColorSecondary"],
        "searchBarBackgroundColor": "#2A2930" if night else "#EFEDF4",
        "toolbarTitleBold": False,
    })
    if night:
        toolbar["toolbarTextColor"] = colors["textColorPrimary"]
    return data


def dump(data: dict) -> str:
    return json.dumps(data, ensure_ascii=False, indent=2) + "\n"


def main() -> int:
    for path in LIGHT_ASSETS + [PROFILE_THEME]:
        data = json.loads(path.read_text(encoding="utf-8"))
        path.write_text(dump(apply_palette(data, False)), encoding="utf-8", newline="\n")
        print("updated", path)

    replacements = {}
    with zipfile.ZipFile(ZIP_PATH) as zin:
        infos = [(info, zin.read(info.filename)) for info in zin.infolist()]
        for info, raw in infos:
            if info.filename == "drawer/theme/Default_Light.json":
                replacements[info.filename] = dump(
                    apply_palette(json.loads(raw.decode("utf-8")), False))
            elif info.filename == "drawer/theme/Night.json":
                replacements[info.filename] = dump(
                    apply_palette(json.loads(raw.decode("utf-8")), True))
    if len(replacements) != 2:
        raise SystemExit("templates.zip theme entries missing: " + repr(list(replacements)))
    temp = ZIP_PATH.with_suffix(".zip.tmp")
    with zipfile.ZipFile(temp, "w") as zout:
        for info, raw in infos:
            out_info = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            out_info.compress_type = info.compress_type
            out_info.external_attr = info.external_attr
            out_info.internal_attr = info.internal_attr
            out_info.create_system = info.create_system
            if info.is_dir():
                zout.writestr(out_info, b"")
            else:
                zout.writestr(out_info, replacements.get(info.filename, raw))
    temp.replace(ZIP_PATH)
    with zipfile.ZipFile(ZIP_PATH) as z:
        names = z.namelist()
        print("templates.zip entries:", len(names),
              "themes:", [n for n in names if n.startswith("drawer/theme/") and n.endswith(".json")])
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
