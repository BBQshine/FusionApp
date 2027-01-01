#!/usr/bin/env python3
"""Generate the static MD3 role palette for the IDE (seed #4477e0)."""
from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIGHT_OUT = ROOT / "app" / "src" / "main" / "res" / "values" / "colors_m3.xml"
DARK_OUT = ROOT / "app" / "src" / "main" / "res" / "values-night" / "colors_m3.xml"

LIGHT = {
    "seed": "#4477E0",
    "primary": "#3F5FCC",
    "on_primary": "#FFFFFF",
    "primary_container": "#DCE1FF",
    "on_primary_container": "#00164E",
    "secondary": "#5B5D72",
    "on_secondary": "#FFFFFF",
    "secondary_container": "#E0E1F9",
    "on_secondary_container": "#181A2C",
    "tertiary": "#77536D",
    "on_tertiary": "#FFFFFF",
    "tertiary_container": "#FFD7F1",
    "on_tertiary_container": "#2D1226",
    "error": "#BA1A1A",
    "on_error": "#FFFFFF",
    "error_container": "#FFDAD6",
    "on_error_container": "#410002",
    "background": "#FBF8FF",
    "on_background": "#1B1B21",
    "surface": "#FBF8FF",
    "on_surface": "#1B1B21",
    "surface_variant": "#E2E1EC",
    "on_surface_variant": "#45464F",
    "outline": "#767680",
    "outline_variant": "#C6C5D0",
    "surface_container_lowest": "#FFFFFF",
    "surface_container_low": "#F5F3FA",
    "surface_container": "#EFEDF4",
    "surface_container_high": "#E9E7EF",
    "surface_container_highest": "#E4E1E9",
    "surface_bright": "#FBF8FF",
    "surface_dim": "#DBD9E0",
    "inverse_surface": "#303036",
    "inverse_on_surface": "#F2EFF7",
    "inverse_primary": "#B4C5FF",
    "scrim": "#000000",
    "ripple": "#1F000000",
}

DARK = {
    "seed": "#4477E0",
    "primary": "#B4C5FF",
    "on_primary": "#08218A",
    "primary_container": "#2446B0",
    "on_primary_container": "#DCE1FF",
    "secondary": "#C3C5DD",
    "on_secondary": "#2C2F42",
    "secondary_container": "#434559",
    "on_secondary_container": "#E0E1F9",
    "tertiary": "#E6BAD7",
    "on_tertiary": "#45263D",
    "tertiary_container": "#5E3D55",
    "on_tertiary_container": "#FFD7F1",
    "error": "#FFB4AB",
    "on_error": "#690005",
    "error_container": "#93000A",
    "on_error_container": "#FFDAD6",
    "background": "#131318",
    "on_background": "#E5E1E9",
    "surface": "#131318",
    "on_surface": "#E5E1E9",
    "surface_variant": "#45464F",
    "on_surface_variant": "#C6C5D0",
    "outline": "#90909A",
    "outline_variant": "#45464F",
    "surface_container_lowest": "#0D0D12",
    "surface_container_low": "#1B1B21",
    "surface_container": "#1F1F25",
    "surface_container_high": "#2A2930",
    "surface_container_highest": "#35343B",
    "surface_bright": "#39383F",
    "surface_dim": "#131318",
    "inverse_surface": "#E5E1E9",
    "inverse_on_surface": "#303036",
    "inverse_primary": "#3F5FCC",
    "scrim": "#000000",
    "ripple": "#33FFFFFF",
}

CONTRAST_PAIRS = [
    ("primary", "on_primary"),
    ("primary_container", "on_primary_container"),
    ("secondary", "on_secondary"),
    ("secondary_container", "on_secondary_container"),
    ("tertiary", "on_tertiary"),
    ("tertiary_container", "on_tertiary_container"),
    ("error", "on_error"),
    ("error_container", "on_error_container"),
    ("surface", "on_surface"),
    ("background", "on_background"),
    ("surface_variant", "on_surface_variant"),
    ("surface", "on_surface_variant"),
    ("inverse_surface", "inverse_on_surface"),
]


def luminance(value: str) -> float:
    rgb = [int(value[i:i + 2], 16) / 255.0 for i in (1, 3, 5)]
    linear = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in rgb]
    return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2]


def contrast(a: str, b: str) -> float:
    high, low = sorted((luminance(a), luminance(b)), reverse=True)
    return (high + 0.05) / (low + 0.05)


def write_light(path: Path) -> None:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Static MD3 tonal-role palette generated from seed " + LIGHT["seed"] + ". -->",
        "<resources>",
    ]
    for role, value in LIGHT.items():
        lines.append("    <color name=\"md3_light_%s\">%s</color>" % (role, value))
    for role, value in DARK.items():
        lines.append("    <color name=\"md3_dark_%s\">%s</color>" % (role, value))
    for role in LIGHT:
        lines.append("    <color name=\"md3_%s\">@color/md3_light_%s</color>" % (role, role))
    lines.extend(["</resources>", ""])
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines), encoding="utf-8", newline="\n")


def write_night(path: Path) -> None:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Night aliases: AppTheme/NightAppTheme use fixed md3_light_*/md3_dark_* roles. -->",
        "<resources>",
    ]
    for role in DARK:
        lines.append("    <color name=\"md3_%s\">@color/md3_dark_%s</color>" % (role, role))
    lines.extend(["</resources>", ""])
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines), encoding="utf-8", newline="\n")


def main() -> int:
    for name, palette in (("light", LIGHT), ("dark", DARK)):
        for foreground, background in CONTRAST_PAIRS:
            ratio = contrast(palette[foreground], palette[background])
            if ratio < 4.5:
                raise SystemExit(
                    "%s contrast %s/%s = %.2f < 4.5" % (
                        name, foreground, background, ratio))
        print(name, "primary/onPrimary contrast = %.2f" % contrast(
            palette["primary"], palette["on_primary"]))
        print(name, "surface/onSurface contrast = %.2f" % contrast(
            palette["surface"], palette["on_surface"]))
    write_light(LIGHT_OUT)
    write_night(DARK_OUT)
    print("wrote", LIGHT_OUT, DARK_OUT)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
