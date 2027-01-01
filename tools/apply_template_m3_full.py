#!/usr/bin/env python3
"""Switch template themes from MD3-lite to full Material 3 (T2)."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from apply_app_m3_themes import ROLE_PAIRS  # noqa: E402

STYLES = ROOT / "template" / "src" / "main" / "res" / "values" / "styles.xml"


def role_items(prefix: str, indent: str = "        ") -> list[str]:
    return [
        '%s<item name="%s">@color/%s%s</item>' % (indent, attr, prefix, role)
        for attr, role in ROLE_PAIRS
    ]


def theme_block(name: str, parent: str, prefix: str, extras: list[str]) -> str:
    lines = ['    <style name="%s" parent="@style/%s">' % (name, parent)]
    lines.extend(role_items(prefix))
    lines.extend("        " + item for item in extras)
    lines.append("    </style>")
    return "\n".join(lines) + "\n"


def plain_block(name: str, parent: str, extras: list[str]) -> str:
    lines = ['    <style name="%s" parent="@style/%s">' % (name, parent)]
    lines.extend("        " + item for item in extras)
    lines.append("    </style>")
    return "\n".join(lines) + "\n"


def replace_style(text: str, name: str, new_block: str) -> str:
    pattern = re.compile(
        r'(?ms)^[ \t]*<style name="' + re.escape(name) + r'"[^>]*>.*?^[ \t]*</style>\r?\n?')
    out, count = pattern.subn(new_block, text, count=1)
    if count != 1:
        raise SystemExit("template style block not found: " + name)
    return out


def common_extras(light_status, nav_color: str) -> list[str]:
    extras = [
        '<item name="textInputStyle">@style/Widget.Material3.TextInputLayout.OutlinedBox</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '<item name="popupMenuStyle">@style/Widget.Material3.PopupMenu</item>',
        '<item name="materialAlertDialogTheme">@style/AppMaterialAlertDialogTheme</item>',
        '<item name="alertDialogTheme">@style/AppAlertDialogTheme</item>',
        '<item name="bottomSheetDialogTheme">@style/ThemeOverlay.MD3Lite.BottomSheetDialog</item>',
        '<item name="windowActionBar">false</item>',
        '<item name="windowNoTitle">true</item>',
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="android:navigationBarColor">%s</item>' % nav_color,
        '<item name="android:navigationBarDividerColor">@android:color/transparent</item>',
        '<item name="android:enforceNavigationBarContrast">false</item>',
    ]
    if light_status is not None:
        extras.insert(9, '<item name="android:windowLightStatusBar">%s</item>' % light_status)
    return extras


def main() -> int:
    text = STYLES.read_text(encoding="utf-8")
    text = replace_style(
        text, "AppMaterialAlertDialogTheme",
        plain_block("AppMaterialAlertDialogTheme", "ThemeOverlay.Material3.MaterialAlertDialog", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
            '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        ]))
    text = replace_style(
        text, "AppAlertDialogTheme",
        plain_block("AppAlertDialogTheme", "ThemeOverlay.Material3.Dialog.Alert", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
        ]))
    text = replace_style(
        text, "DefaultButtonStyle",
        plain_block("DefaultButtonStyle", "Widget.Material3.Button", [
            '<item name="android:stateListAnimator">@null</item>',
            '<item name="backgroundTint">?attr/colorPrimary</item>',
            '<item name="android:textColor">?attr/colorOnPrimary</item>',
            '<item name="cornerRadius">20dp</item>',
            '<item name="android:minHeight">40dp</item>',
            '<item name="android:insetTop">0dp</item>',
            '<item name="android:insetBottom">0dp</item>',
            '<item name="android:textAllCaps">false</item>',
            '<item name="android:letterSpacing">0.08928572</item>',
        ]))
    text = replace_style(
        text, "Widget.MD3Lite.BottomSheet.Modal",
        plain_block("Widget.MD3Lite.BottomSheet.Modal", "Widget.Material3.BottomSheet.Modal", [
            '<item name="shapeAppearanceOverlay">@style/ShapeAppearanceOverlay.MD3Lite.BottomSheet</item>',
            '<item name="backgroundTint">?attr/colorSurfaceContainerLow</item>',
        ]))
    text = replace_style(
        text, "ThemeOverlay.MD3Lite.BottomSheetDialog",
        plain_block("ThemeOverlay.MD3Lite.BottomSheetDialog", "ThemeOverlay.Material3.BottomSheetDialog", [
            '<item name="bottomSheetStyle">@style/Widget.MD3Lite.BottomSheet.Modal</item>',
            '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        ]))
    text = replace_style(
        text, "AppTheme",
        theme_block("AppTheme", "Theme.Material3.Light.NoActionBar", "md3_light_",
                    common_extras("true", "@color/md3_light_surface") + [
                        '<item name="android:windowBackground">@color/md3_light_surface</item>',
                    ]))
    text = replace_style(
        text, "ApplicationTheme",
        theme_block("ApplicationTheme", "Theme.Material3.DayNight.NoActionBar", "md3_",
                    common_extras(None, "@color/md3_surface") + [
                        '<item name="android:windowBackground">@drawable/splash_window_background</item>',
                    ]))
    text = replace_style(
        text, "NightAppTheme",
        theme_block("NightAppTheme", "Theme.Material3.Dark.NoActionBar", "md3_dark_",
                    common_extras("false", "@color/md3_dark_surface") + [
                        '<item name="android:windowBackground">@color/md3_dark_surface</item>',
                    ]))
    STYLES.write_text(text, encoding="utf-8", newline="\n")
    print("template themes switched to Material 3")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
