#!/usr/bin/env python3
"""Regenerate app/src/main/java/net/fusionapp/core/R.java from AGP's R.txt.

Why this exists: net.fusionapp.core.* (the preview engine sources compiled into
the IDE) import net.fusionapp.core.R, a checked-in snapshot of the app
resource IDs. AGP only generates net.fusionapp.R. Whenever resources are
added, removed or re-IDed by the MD3 upgrade this snapshot must be refreshed
from the real build output, otherwise new resource references do not compile
and old ones silently point at the wrong resource.

The generated array fields for `styleable` use numeric literals so the file
does not depend on field names inside net.fusionapp.R (AGP's R may drop
styleables nobody references via R.styleable.X in Java).

R.txt only emits styleables that some Java/XML reference still pulls into the
AGP resource table.  The preview engine also reads legacy styleables that are
only present in the checked-in R.jar snapshot; those arrays are merged from
build/R_old.java.  Their `net.fusionapp.R.attr.*` tokens are converted to the
stable numeric attr IDs and `android.R.attr.*` references are preserved.

Usage:
    python tools/gen_core_r.py [--r-txt PATH] [--out PATH]
        [--old-r-java PATH] [--stable-ids PATH]
"""
import argparse
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_R_TXT = (ROOT / "app" / "build" / "intermediates" / "runtime_symbol_list"
                 / "debug" / "processDebugResources" / "R.txt")
DEFAULT_OUT = ROOT / "app" / "src" / "main" / "java" / "net" / "fusionapp" / "core" / "R.java"
DEFAULT_OLD_R_JAVA = ROOT / "build" / "R_old.java"
DEFAULT_STABLE_IDS = ROOT / "tools" / "stable-ids.txt"

INT_LINE = re.compile(r"^int (\w+) (\S+) (0x[0-9a-fA-F]+)$")
INT_ARRAY_LINE = re.compile(r"^int\[\] styleable (\w+) \{ ?([^}]*)\}$")
STYLEABLE_INDEX_LINE = re.compile(r"^int styleable (\w+) (-?\d+)$")
STABLE_LINE = re.compile(r"^[^:]+:(?P<type>[^/]+)/(?P<name>.+?)\s*=\s*(?P<id>0x[0-9a-fA-F]+)$")
JAVA_ARRAY_LINE = re.compile(
    r"public static final int\[\] (\w+) = (?:\{([^}]*)\}|new int\[0\]);")
JAVA_INT_LINE = re.compile(r"public static final int (\w+) = (0x[0-9a-fA-F]+|\d+);")
JAVA_ATTR_REF = re.compile(r"(net\.fusionapp\.R|android\.R)\.attr\.(\w+)")


def parse(r_txt: Path):
    values = {}   # type -> {name: int}
    styleables = {}  # name -> [(value, original_token)]
    index_fields = {}  # name -> int
    for raw in r_txt.read_text(encoding="utf-8", errors="replace").splitlines():
        line = raw.strip()
        if not line:
            continue
        m = INT_LINE.match(line)
        if m:
            typ, name, val = m.groups()
            values.setdefault(typ, {})[name] = int(val, 16)
            continue
        m = INT_ARRAY_LINE.match(line)
        if m:
            name, body = m.groups()
            tokens = [t.strip() for t in body.split(",") if t.strip()]
            styleables[name] = [int(t, 16) for t in tokens]
            continue
        m = STYLEABLE_INDEX_LINE.match(line)
        if m:
            name, idx = m.groups()
            index_fields[name] = int(idx)
            continue
        # unknown lines (e.g. android framework attrs) are ignored
    return values, styleables, index_fields


def parse_stable_attrs(path: Path) -> dict:
    attrs = {}
    for raw in path.read_text(encoding="utf-8", errors="replace").splitlines():
        m = STABLE_LINE.match(raw.strip())
        if not m or m.group("type") != "attr":
            continue
        attrs[m.group("name").replace(".", "_")] = int(m.group("id"), 16)
    return attrs


def parse_old_styleables(path: Path, attrs: dict):
    """Read the styleable section of the old checked-in R.java snapshot."""
    arrays = {}
    indices = {}
    if not path.is_file():
        return arrays, indices
    text = path.read_text(encoding="utf-8", errors="replace")
    marker = "class styleable"
    pos = text.find(marker)
    if pos < 0:
        return arrays, indices
    region = text[pos:]
    for m in JAVA_ARRAY_LINE.finditer(region):
        name, body = m.groups()
        tokens = []
        for token in (body or "").split(","):
            token = token.strip()
            if not token:
                continue
            ref = JAVA_ATTR_REF.fullmatch(token)
            if ref:
                namespace, attr = ref.groups()
                if namespace == "net.fusionapp.R":
                    if attr not in attrs:
                        raise SystemExit(
                            "old styleable %s references unknown attr %s" % (name, attr))
                    tokens.append("0x%08x" % attrs[attr])
                else:
                    # Keep framework attribute references symbolic.
                    tokens.append(token)
            else:
                tokens.append(token)
        arrays[name] = tokens
    for m in JAVA_INT_LINE.finditer(region):
        name, value = m.groups()
        indices[name] = int(value, 0)
    return arrays, indices


def render(values, styleables, index_fields) -> str:
    out = []
    out.append("package net.fusionapp.core;")
    out.append("")
    out.append("/* Generated by tools/gen_core_r.py from AGP's R.txt. Do not edit by hand. */")
    out.append("public final class R {")
    for typ in sorted(values):
        entries = values[typ]
        out.append("")
        out.append("    public static final class %s {" % typ)
        for name in sorted(entries, key=lambda n: (entries[n], n)):
            out.append("        public static final int %s = 0x%08x;" % (name, entries[name]))
        out.append("    }")
    if styleables or index_fields:
        out.append("")
        out.append("    public static final class styleable {")
        for name in sorted(styleables):
            vals = styleables[name]
            out.append("        public static final int[] %s = {%s};" % (
                name,
                ", ".join(v if isinstance(v, str) else "0x%08x" % v for v in vals)))
        for name in sorted(index_fields):
            out.append("        public static final int %s = %d;" % (name, index_fields[name]))
        out.append("    }")
    out.append("")
    out.append("    private R() {")
    out.append("    }")
    out.append("}")
    out.append("")
    return "\n".join(out)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--r-txt", default=str(DEFAULT_R_TXT))
    ap.add_argument("--out", default=str(DEFAULT_OUT))
    ap.add_argument("--old-r-java", default=str(DEFAULT_OLD_R_JAVA))
    ap.add_argument("--stable-ids", default=str(DEFAULT_STABLE_IDS))
    args = ap.parse_args()
    r_txt = Path(args.r_txt)
    if not r_txt.exists():
        print("R.txt not found: %s\nBuild :app first (processDebugResources)." % r_txt)
        return 1
    values, styleables, index_fields = parse(r_txt)
    old_path = Path(args.old_r_java)
    stable_path = Path(args.stable_ids)
    old_arrays, old_indices = {}, {}
    if old_path.is_file() and stable_path.is_file():
        old_arrays, old_indices = parse_old_styleables(
            old_path, parse_stable_attrs(stable_path))
    added_arrays = [n for n in old_arrays if n not in styleables]
    added_indices = [n for n in old_indices if n not in index_fields]
    for name in added_arrays:
        styleables[name] = old_arrays[name]
    for name in added_indices:
        index_fields[name] = old_indices[name]
    text = render(values, styleables, index_fields)
    out = Path(args.out)
    out.write_text(text, encoding="utf-8", newline="\n")
    total = sum(len(v) for v in values.values())
    print("wrote %s: %d resource fields in %d types, %d styleables (%d merged from %s), "
          "%d styleable indexes (%d merged)" % (
              out, total, len(values), len(styleables), len(added_arrays), old_path,
              len(index_fields), len(added_indices)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
