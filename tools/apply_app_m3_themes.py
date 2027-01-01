#!/usr/bin/env python3
"""Rewrite the app's own theme blocks onto Material 3 parents and color roles."""
from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"

ROLE_PAIRS = [
    ("colorAccent", "primary"),
    ("colorPrimary", "primary"),
    ("colorOnPrimary", "on_primary"),
    ("colorPrimaryContainer", "primary_container"),
    ("colorOnPrimaryContainer", "on_primary_container"),
    ("colorSecondary", "secondary"),
    ("colorOnSecondary", "on_secondary"),
    ("colorSecondaryContainer", "secondary_container"),
    ("colorOnSecondaryContainer", "on_secondary_container"),
    ("colorTertiary", "tertiary"),
    ("colorOnTertiary", "on_tertiary"),
    ("colorTertiaryContainer", "tertiary_container"),
    ("colorOnTertiaryContainer", "on_tertiary_container"),
    ("colorError", "error"),
    ("colorOnError", "on_error"),
    ("colorErrorContainer", "error_container"),
    ("colorOnErrorContainer", "on_error_container"),
    ("colorOnBackground", "on_background"),
    ("colorSurface", "surface"),
    ("colorOnSurface", "on_surface"),
    ("colorSurfaceVariant", "surface_variant"),
    ("colorOnSurfaceVariant", "on_surface_variant"),
    ("colorOutline", "outline"),
    ("colorOutlineVariant", "outline_variant"),
    ("colorSurfaceContainerLowest", "surface_container_lowest"),
    ("colorSurfaceContainerLow", "surface_container_low"),
    ("colorSurfaceContainer", "surface_container"),
    ("colorSurfaceContainerHigh", "surface_container_high"),
    ("colorSurfaceContainerHighest", "surface_container_highest"),
    ("colorSurfaceBright", "surface_bright"),
    ("colorSurfaceDim", "surface_dim"),
    ("colorSurfaceInverse", "inverse_surface"),
    ("colorOnSurfaceInverse", "inverse_on_surface"),
    ("colorPrimaryInverse", "inverse_primary"),
    ("colorPrimaryDark", "surface"),
    ("colorControlNormal", "on_surface_variant"),
    ("colorControlActivated", "primary"),
    ("colorControlHighlight", "ripple"),
    ("android:colorBackground", "background"),
    ("android:windowBackground", "surface"),
    ("android:textColorPrimary", "on_surface"),
    ("android:textColorSecondary", "on_surface_variant"),
    ("android:textColorHint", "on_surface_variant"),
]


def role_items(prefix: str) -> list[str]:
    return [
        '        <item name="%s">@color/%s%s</item>' % (attr, prefix, role)
        for attr, role in ROLE_PAIRS
    ]


def style(name: str, parent: str, prefix: str, extras: list[str], indent: str = "    ") -> str:
    lines = ['%s<style name="%s" parent="@style/%s">' % (indent, name, parent)]
    lines.extend(role_items(prefix))
    for item in extras:
        lines.append(indent + "    " + item)
    lines.append(indent + "</style>")
    return "\n".join(lines) + "\n"


def replace_style(text: str, name: str, new_block: str) -> str:
    pattern = re.compile(
        r'(?ms)^[ \t]*<style name="' + re.escape(name) + r'"[^>]*>.*?^[ \t]*</style>\r?\n?')
    replaced, count = pattern.subn(new_block, text, count=1)
    if count != 1:
        raise SystemExit("style block not found: " + name)
    return replaced


def common_extras(prefix: str, light_status: str, nav_bool: str, nav_color: str,
                   include_popup: bool = True) -> list[str]:
    extras = [
        '<item name="textInputStyle">@style/Widget.Material3.TextInputLayout.OutlinedBox</item>',
        '<item name="materialButtonStyle">@style/DefaultButtonStyle</item>',
        '<item name="materialAlertDialogTheme">@style/AppMaterialAlertDialogTheme</item>',
        '<item name="alertDialogTheme">@style/AppAlertDialogTheme</item>',
        '<item name="windowActionBar">false</item>',
        '<item name="windowNoTitle">true</item>',
        '<item name="android:windowActionBar">false</item>',
        '<item name="android:windowNoTitle">true</item>',
        '<item name="android:windowLightStatusBar">%s</item>' % light_status,
        '<item name="android:navigationBarColor">%s</item>' % nav_color,
        '<item name="android:navigationBarDividerColor">@android:color/transparent</item>',
        '<item name="android:windowLightNavigationBar">%s</item>' % nav_bool,
        '<item name="android:enforceNavigationBarContrast">false</item>',
    ]
    if include_popup:
        extras.insert(1, '<item name="popupMenuStyle">@style/Widget.Material3.PopupMenu</item>')
    return extras


def main() -> int:
    main_styles = RES / "values" / "styles.xml"
    night_styles = RES / "values-night" / "styles.xml"
    text = main_styles.read_text(encoding="utf-8")
    night = night_styles.read_text(encoding="utf-8")

    text = replace_style(
        text, "AppMaterialAlertDialogTheme",
        style("AppMaterialAlertDialogTheme", "ThemeOverlay.Material3.MaterialAlertDialog", "md3_", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
        ]))
    text = replace_style(
        text, "AppAlertDialogTheme",
        style("AppAlertDialogTheme", "ThemeOverlay.Material3.Dialog.Alert", "md3_", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
        ]))
    text = replace_style(
        text, "AlertDialogStyle",
        style("AlertDialogStyle", "Theme.Material3.Light.Dialog.Alert", "md3_light_", [
            '<item name="colorPrimary">@color/md3_light_primary</item>',
        ]))
    text = replace_style(
        text, "AppTheme",
        style("AppTheme", "Theme.Material3.Light.NoActionBar", "md3_light_",
              common_extras("md3_light_", "true", "true", "@color/md3_light_surface")))
    text = replace_style(
        text, "ApplicationTheme",
        style("ApplicationTheme", "Theme.Material3.DayNight.NoActionBar", "md3_",
              common_extras("md3_", "@bool/window_light_navigation_bar",
                            "@bool/window_light_navigation_bar", "@color/md3_surface")))
    text = replace_style(
        text, "BottomSheetDialog",
        style("BottomSheetDialog", "Theme.Material3.DayNight.BottomSheetDialog", "md3_", [
            '<item name="android:windowIsFloating">false</item>',
            '<item name="android:windowSoftInputMode">adjustResize</item>',
            '<item name="android:statusBarColor">@android:color/transparent</item>',
        ]))
    text = replace_style(
        text, "DefaultButtonStyle",
        style("DefaultButtonStyle", "Widget.Material3.Button", "", [
            '<item name="android:stateListAnimator">@null</item>',
            '<item name="backgroundTint">?attr/colorPrimary</item>',
            '<item name="cornerRadius">20dp</item>',
            '<item name="android:minHeight">40dp</item>',
            '<item name="android:insetTop">0dp</item>',
            '<item name="android:insetBottom">0dp</item>',
            '<item name="android:textAllCaps">false</item>',
            '<item name="android:letterSpacing">0.08928572</item>',
        ]))
    # style() emits role items even for an empty prefix; strip those for DefaultButtonStyle.
    text = re.sub(
        r'(<style name="DefaultButtonStyle" parent="@style/Widget\.Material3\.Button">\n)'
        r'(?:        <item name="[^"]+">@color/[^<]+</item>\n)+',
        r'\1', text, count=1)
    text = replace_style(
        text, "FusionDefaultTheme",
        style("FusionDefaultTheme", "Theme.Material3.DayNight.NoActionBar", "md3_",
              common_extras("md3_", "true", "@bool/window_light_navigation_bar",
                            "@color/md3_surface") + [
                  '<item name="android:windowActionModeOverlay">true</item>',
              ]))
    text = replace_style(
        text, "NightAppTheme",
        style("NightAppTheme", "Theme.Material3.Dark.NoActionBar", "md3_dark_",
              common_extras("md3_dark_", "false", "false", "@color/md3_dark_surface")))
    text = replace_style(
        text, "TransparentTheme",
        style("TransparentTheme", "Theme.Material3.DayNight.NoActionBar", "md3_", [
            '<item name="android:windowBackground">@android:color/transparent</item>',
            '<item name="android:windowIsTranslucent">true</item>',
            '<item name="android:windowAnimationStyle">@null</item>',
            '<item name="android:windowTranslucentStatus">true</item>',
        ]))
    text = replace_style(
        text, "ActionModeStyle",
        style("ActionModeStyle", "Widget.Material3.ActionMode", "", [
            '<item name="titleTextStyle">@style/ActionModeTitleTextStyle</item>',
        ]))
    text = re.sub(
        r'(<style name="ActionModeStyle" parent="@style/Widget\.Material3\.ActionMode">\n)'
        r'(?:        <item name="[^"]+">@color/[^<]+</item>\n)+',
        r'\1', text, count=1)
    text = replace_style(
        text, "PromptText",
        style("PromptText", "Widget.AppCompat.TextView", "", [
            '<item name="android:textColor">?attr/colorPrimary</item>',
            '<item name="android:padding">@dimen/view_general_spacing</item>',
        ]))
    text = re.sub(
        r'(<style name="PromptText" parent="@style/Widget\.AppCompat\.TextView">\n)'
        r'(?:        <item name="[^"]+">@color/[^<]+</item>\n)+',
        r'\1', text, count=1)
    text = text.replace(
        '<style name="ManifestPresetTheme" parent="@style/AppTheme">\n'
        '        <item name="actionOverflowMenuStyle">@style/Widget.ManifestPreset.PopupMenu.Overflow</item>',
        '<style name="ManifestPresetTheme" parent="@style/AppTheme">\n'
        '        <item name="actionOverflowMenuStyle">@style/Widget.ManifestPreset.PopupMenu.Overflow</item>')
    text = text.replace(
        '<style name="Widget.ManifestPreset.PopupMenu.Overflow" parent="@style/Widget.MaterialComponents.PopupMenu.Overflow">',
        '<style name="Widget.ManifestPreset.PopupMenu.Overflow" parent="@style/Widget.Material3.PopupMenu.Overflow">')
    text = text.replace(
        '<style name="Toolbar" parent="@style/Widget.AppCompat.Light.ActionBar">',
        '<style name="Toolbar" parent="@style/Widget.Material3.Toolbar">')
    main_styles.write_text(text, encoding="utf-8", newline="\n")

    night = replace_style(
        night, "AppMaterialAlertDialogTheme",
        style("AppMaterialAlertDialogTheme", "ThemeOverlay.Material3.MaterialAlertDialog", "md3_", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
        ]))
    night = replace_style(
        night, "AppAlertDialogTheme",
        style("AppAlertDialogTheme", "ThemeOverlay.Material3.Dialog.Alert", "md3_", [
            '<item name="android:windowActionBar">false</item>',
            '<item name="android:windowNoTitle">true</item>',
        ]))
    night = replace_style(
        night, "FusionDefaultTheme",
        style("FusionDefaultTheme", "Theme.Material3.DayNight.NoActionBar", "md3_",
              common_extras("md3_", "false", "@bool/window_light_navigation_bar",
                            "@color/md3_surface") + [
                  '<item name="android:windowActionModeOverlay">true</item>',
              ]))
    night_styles.write_text(night, encoding="utf-8", newline="\n")
    print("updated", main_styles, "and", night_styles)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
