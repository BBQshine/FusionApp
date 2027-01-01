#!/usr/bin/env python3
"""Download old AndroidX/Material AARs used only as resource-attribution references."""
from __future__ import annotations

import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "build" / "md3-old-aars"

ARTIFACTS = {
    "com.google.android.material:material": ["1.1.0", "1.2.0", "1.2.1", "1.3.0"],
    "androidx.appcompat:appcompat": ["1.0.0", "1.1.0", "1.2.0", "1.3.0"],
    "androidx.appcompat:appcompat-resources": ["1.1.0", "1.2.0", "1.3.0"],
    "androidx.core:core": ["1.0.0", "1.1.0", "1.2.0", "1.3.0", "1.5.0", "1.6.0", "1.7.0"],
    "androidx.activity:activity": ["1.0.0", "1.1.0", "1.2.4", "1.6.0"],
    "androidx.fragment:fragment": ["1.0.0", "1.1.0", "1.2.5", "1.3.6", "1.4.1", "1.5.4"],
    "androidx.lifecycle:lifecycle-livedata": ["2.1.0", "2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.lifecycle:lifecycle-livedata-core": ["2.1.0", "2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.lifecycle:lifecycle-process": ["2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.lifecycle:lifecycle-runtime": ["2.1.0", "2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.lifecycle:lifecycle-viewmodel": ["2.1.0", "2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.lifecycle:lifecycle-viewmodel-savedstate": ["2.2.0", "2.3.1", "2.5.1", "2.6.2"],
    "androidx.recyclerview:recyclerview": ["1.1.0", "1.2.0", "1.2.1"],
    "androidx.cardview:cardview": ["1.0.0"],
    "androidx.coordinatorlayout:coordinatorlayout": ["1.1.0"],
    "androidx.constraintlayout:constraintlayout": ["1.1.3", "2.0.4", "2.1.0"],
    "androidx.transition:transition": ["1.3.0", "1.4.1", "1.5.0"],
    "androidx.vectordrawable:vectordrawable": ["1.1.0"],
    "androidx.vectordrawable:vectordrawable-animated": ["1.1.0"],
    "androidx.viewpager2:viewpager2": ["1.0.0"],
    "androidx.viewpager:viewpager": ["1.0.0"],
    "androidx.drawerlayout:drawerlayout": ["1.1.0", "1.1.1"],
    "androidx.customview:customview": ["1.0.0", "1.1.0"],
    "androidx.interpolator:interpolator": ["1.0.0"],
    "androidx.loader:loader": ["1.0.0"],
    "androidx.savedstate:savedstate": ["1.1.0", "1.2.1"],
    "androidx.versionedparcelable:versionedparcelable": ["1.1.1"],
    "androidx.emoji2:emoji2": ["1.1.0", "1.2.0", "1.3.0"],
    "androidx.emoji2:emoji2-views-helper": ["1.1.0", "1.2.0", "1.3.0"],
    "androidx.cursoradapter:cursoradapter": ["1.0.0"],
    "androidx.dynamicanimation:dynamicanimation": ["1.0.0"],
    "androidx.resourceinspection:resourceinspection-annotation": ["1.0.0"],
    "androidx.graphics:graphics-shapes": ["1.0.0", "1.0.1"],
    "androidx.preference:preference": ["1.0.0", "1.1.0", "1.1.1"],
    "androidx.appcompat:appcompat-resources": ["1.1.0", "1.2.0", "1.3.0"],
}


def main() -> int:
    OUT.mkdir(parents=True, exist_ok=True)
    failed = []
    for coord, versions in ARTIFACTS.items():
        group, artifact = coord.split(":")
        for version in dict.fromkeys(versions):
            filename = f"{group}__{artifact}__{version}.aar"
            dest = OUT / filename
            if dest.is_file() and dest.stat().st_size > 0:
                continue
            url = (
                "https://dl.google.com/dl/android/maven2/"
                + group.replace(".", "/") + "/" + artifact + "/" + version
                + "/" + artifact + "-" + version + ".aar"
            )
            try:
                tmp = dest.with_suffix(".part")
                urllib.request.urlretrieve(url, tmp)
                tmp.replace(dest)
                print("downloaded", filename, dest.stat().st_size)
            except Exception as exc:  # noqa: BLE001 - report unavailable historical versions
                failed.append((filename, str(exc)))
                print("SKIP", filename, exc)
    if failed:
        print("unavailable:", len(failed))
    print("reference AARs:", len(list(OUT.glob("*.aar"))))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
