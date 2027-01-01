#!/usr/bin/env python3
"""Apply the resource-only MD3-lite palette/shape layer to :template."""
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP_RES = ROOT / "app" / "src" / "main" / "res"
RES = ROOT / "template" / "src" / "main" / "res"

# Only M2-compatible theme attributes are written here. The old engine DEX and
# its MaterialComponents 1.x classes are intentionally left untouched.
ROLE_PAIRS = [
    ("colorAccent", "primary"),
    ("colorPrimary", "primary"),
    ("colorPrimaryVariant", "primary_container"),
    ("colorPrimaryDark", "surface_container"),
    ("colorOnPrimary", "on_primary"),
    ("colorSecondary", "primary"),
    ("colorSecondaryVariant", "primary_container"),
    ("colorOnSecondary", "on_primary"),
    ("colorSurface", "surface_container_high"),
    ("colorOnSurface", "on_surface"),
    ("colorError", "error"),
    ("colorOnError", "on_error"),
    ("colorOnBackground", "on_background"),
    ("colorControlNormal", "on_surface_variant"),
    ("colorControlActivated", "primary"),
    ("colorControlHighlight", "ripple"),
    ("android:colorBackground", "background"),
    ("android:textColorPrimary", "on_surface"),
    ("android:textColorSecondary", "on_surface_variant"),
    ("android:textColorHint", "on_surface_variant"),
]


def role_items(prefix: str, indent: str = "        ") -> list[str]:
    return [
        '%s<item name="%s">@color/%s%s</item>' % (indent, attr, prefix, role)
        for attr, role in ROLE_PAIRS
    ]


def block(name: str, parent: str, prefix: str, extras: list[str],
          indent: str = "    ") -> str:
    lines = ['%s<style name="%s" parent="@style/%s">' % (indent, name, parent)]
    lines.extend(role_items(prefix, indent + "    "))
    for item in extras:
        lines.append(indent + "    " + item)
    lines.append(indent + "</style>")
    return "\n".join(lines) + "\n"


def replace_style(text: str, name: str, new_block: str) -> str:
    pattern = re.compile(
        r'(?ms)^[ \t]*<style name="' + re.escape(name) + r'"[^>]*>.*?^[ \t]*</style>\r?\n?')
    replaced, count = pattern.subn(new_block, text, count=1)
    if count != 1:
        raise SystemExit("template style block not found: " + name)
    return replaced


def main() -> int:
    # The template gets its own independent copy; never reference app resources.
    for rel in ("values/colors_m3.xml", "values-night/colors_m3.xml"):
        dest = RES / rel
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text((APP_RES / rel).read_text(encoding="utf-8"),
                        encoding="utf-8", newline="\n")

    styles_path = RES / "values" / "styles.xml"
    text = styles_path.read_text(encoding="utf-8")

    # New MD3-lite-only resources. Existing stable IDs are untouched.
    new_styles = "\n".join([
        '    <style name="ShapeAppearanceOverlay.MD3Lite.Dialog" parent="">',
        '        <item name="cornerFamily">rounded</item>',
        '        <item name="cornerSize">28dp</item>',
        '    </style>',
        '    <style name="ShapeAppearanceOverlay.MD3Lite.BottomSheet" parent="">',
        '        <item name="cornerFamily">rounded</item>',
        '        <item name="cornerSizeTopLeft">28dp</item>',
        '        <item name="cornerSizeTopRight">28dp</item>',
        '        <item name="cornerSizeBottomLeft">0dp</item>',
        '        <item name="cornerSizeBottomRight">0dp</item>',
        '    </style>',
        '    <style name="Widget.MD3Lite.BottomSheet.Modal" parent="@style/Widget.MaterialComponents.BottomSheet.Modal">',
        '        <item name="shapeAppearanceOverlay">@style/ShapeAppearanceOverlay.MD3Lite.BottomSheet</item>',
        '        <item name="backgroundTint">?attr/colorSurface</item>',
        '    </style>',
        '    <style name="ThemeOverlay.MD3Lite.BottomSheetDialog" parent="@style/ThemeOverlay.MaterialComponents.BottomSheetDialog">',
        '        <item name="bottomSheetStyle">@style/Widget.MD3Lite.BottomSheet.Modal</item>',
        '        <item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '    </style>',
        '    <style name="DefaultButtonStyle" parent="@style/Widget.MaterialComponents.Button">',
        '        <item name="android:stateListAnimator">@null</item>',
        '        <item name="backgroundTint">?attr/colorPrimary</item>',
        '        <item name="android:textColor">?attr/colorOnPrimary</item>',
        '        <item name="cornerRadius">20dp</item>',
        '        <item name="android:minHeight">40dp</item>',
        '        <item name="android:insetTop">0dp</item>',
        '        <item name="android:insetBottom">0dp</item>',
        '        <item name="android:textAllCaps">false</item>',
        '        <item name="android:letterSpacing">0.08928572</item>',
        '    </style>',
    ]) + "\n"
    if 'name="DefaultButtonStyle"' not in text:
        text = text.replace("<resources>\n", "<resources>\n" + new_styles, 1)

    alert_extras = [
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="shapeAppearanceMediumComponent">@style/ShapeAppearanceOverlay.MD3Lite.Dialog</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
    ]
    text = replace_style(
        text, "AppMaterialAlertDialogTheme",
        block("AppMaterialAlertDialogTheme",
              "ThemeOverlay.MaterialComponents.MaterialAlertDialog", "md3_", alert_extras))
    # The plain alert overlay is kept as the M2 parent; add the 28dp shape hook.
    text = replace_style(
        text, "AppAlertDialogTheme",
        "    <style name=\"AppAlertDialogTheme\" parent=\"@style/ThemeOverlay.MaterialComponents.Dialog.Alert\">\n"
        "        <item name=\"android:windowActionBar\">false</item>\n"
        "        <item name=\"android:windowNoTitle\">true</item>\n"
        "    </style>\n")

    app_extras = [
        '<item name="textInputStyle">@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '<item name="popupMenuStyle">@style/Widget.MaterialComponents.PopupMenu</item>',
        '<item name="materialAlertDialogTheme">@style/AppMaterialAlertDialogTheme</item>',
        '<item name="alertDialogTheme">@style/AppAlertDialogTheme</item>',
        '<item name="bottomSheetDialogTheme">@style/ThemeOverlay.MD3Lite.BottomSheetDialog</item>',
        '<item name="windowActionBar">false</item>',
        '<item name="windowNoTitle">true</item>',
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="android:windowBackground">@color/md3_light_surface</item>',
        '<item name="android:windowLightStatusBar">true</item>',
    ]
    text = replace_style(
        text, "AppTheme",
        block("AppTheme", "Theme.MaterialComponents.Light.NoActionBar", "md3_light_", app_extras))

    app_application_extras = [
        '<item name="textInputStyle">@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '<item name="popupMenuStyle">@style/Widget.MaterialComponents.PopupMenu</item>',
        '<item name="materialAlertDialogTheme">@style/AppMaterialAlertDialogTheme</item>',
        '<item name="alertDialogTheme">@style/AppAlertDialogTheme</item>',
        '<item name="bottomSheetDialogTheme">@style/ThemeOverlay.MD3Lite.BottomSheetDialog</item>',
        '<item name="windowActionBar">false</item>',
        '<item name="windowNoTitle">true</item>',
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="android:windowBackground">@drawable/splash_window_background</item>',
    ]
    text = replace_style(
        text, "ApplicationTheme",
        block("ApplicationTheme", "Theme.MaterialComponents.Light.NoActionBar", "md3_",
              app_application_extras))

    night_extras = [
        '<item name="textInputStyle">@style/Widget.MaterialComponents.TextInputLayout.OutlinedBox</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '<item name="popupMenuStyle">@style/Widget.MaterialComponents.PopupMenu</item>',
        '<item name="materialAlertDialogTheme">@style/AppMaterialAlertDialogTheme</item>',
        '<item name="alertDialogTheme">@style/AppAlertDialogTheme</item>',
        '<item name="bottomSheetDialogTheme">@style/ThemeOverlay.MD3Lite.BottomSheetDialog</item>',
        '<item name="windowActionBar">false</item>',
        '<item name="windowNoTitle">true</item>',
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="android:windowBackground">@color/md3_dark_surface</item>',
        '<item name="android:windowLightStatusBar">false</item>',
    ]
    text = replace_style(
        text, "NightAppTheme",
        block("NightAppTheme", "Theme.MaterialComponents.NoActionBar", "md3_dark_", night_extras))

    styles_path.write_text(text, encoding="utf-8", newline="\n")
    print("template MD3-lite resources updated; stable-ids.txt not modified")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
