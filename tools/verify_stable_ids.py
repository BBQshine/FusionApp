#!/usr/bin/env python3
"""Guard the resource IDs that precompiled bytecode depends on.

Two independent checks:

1. Every entry of a --stable-ids table must still exist in R.txt with the same
   numeric ID. Removals are tolerated only when listed in
   tools/stable-ids-removed.txt (one `type/name` per line, `#` comments) —
   e.g. an old library resource that no current library provides and nothing
   references any more. Changed IDs always fail.

2. Every class file in the given jar (default app/libs/fusionapp-libs.jar) is
   scanned for CONSTANT_Integer values that were resource IDs in the old table.
   If such an ID is missing from R.txt (or changed), fail: the bytecode would
   read a different resource at runtime.

Usage:
    python tools/verify_stable_ids.py
    python tools/verify_stable_ids.py --r-txt app/build/.../R.txt \
        --stable-ids tools/stable-ids.txt --jar app/libs/fusionapp-libs.jar
"""
import argparse
import re
import struct
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

STABLE_LINE = re.compile(r"^(?P<pkg>[^:]+):(?P<type>[^/]+)/(?P<name>.+?)\s*=\s*(?P<id>0x[0-9a-fA-F]+)$")
R_INT_LINE = re.compile(r"^int (\w+) (\S+) (0x[0-9a-fA-F]+)$")

CP_TAG_SIZES = {
    1: 2,   # Utf8 handled separately
    3: 4,   # Integer
    4: 4,   # Float
    5: 8,   # Long
    6: 8,   # Double
    7: 2,   # Class
    8: 2,   # String
    9: 4, 10: 4, 11: 4, 12: 4, 17: 4, 18: 4,
    15: 3,   # MethodHandle
    16: 2,   # MethodType
    19: 2,   # Module
    20: 2,   # Package
}


def parse_stable_ids(path: Path):
    entries = {}
    order = []
    for raw in path.read_text(encoding="utf-8", errors="replace").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        m = STABLE_LINE.match(line)
        if not m:
            continue
        key = (m.group("type"), m.group("name"))
        entries[key] = int(m.group("id"), 16)
        order.append(key)
    return entries, order


def normalize_name(name: str) -> str:
    """Match stable-ids' dotted style names to R.txt's Java field spelling."""
    return name.replace(".", "_")


def parse_r_txt(path: Path):
    entries = {}
    for raw in path.read_text(encoding="utf-8", errors="replace").splitlines():
        line = raw.strip()
        m = R_INT_LINE.match(line)
        if m:
            entries[(m.group(1), m.group(2))] = int(m.group(3), 16)
    return entries


def read_removed_allowlist():
    path = ROOT / "tools" / "stable-ids-removed.txt"
    if not path.exists():
        return set()
    out = set()
    for raw in path.read_text(encoding="utf-8", errors="replace").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        if "/" in line:
            typ, name = line.split("/", 1)
            out.add(typ + "/" + normalize_name(name))
        else:
            out.add(line)
    return out


def class_constant_ints(data: bytes):
    """Yield CONSTANT_Integer values from a .class file."""
    if len(data) < 10 or data[:4] != b"\xca\xfe\xba\xbe":
        return
    cp_count = struct.unpack(">H", data[8:10])[0]
    pos = 10
    i = 1
    while i < cp_count and pos < len(data):
        tag = data[pos]
        pos += 1
        if tag == 1:
            if pos + 2 > len(data):
                return
            length = struct.unpack(">H", data[pos:pos + 2])[0]
            pos += 2 + length
        elif tag == 3:
            if pos + 4 > len(data):
                return
            val = struct.unpack(">i", data[pos:pos + 4])[0]
            yield val
            pos += 4
        elif tag in CP_TAG_SIZES:
            size = CP_TAG_SIZES[tag]
            pos += size
            if tag in (5, 6):
                i += 1
        else:
            return
        i += 1


def jar_resource_refs(jar: Path, old_entries):
    by_value = defaultdict(list)
    for key, val in old_entries.items():
        by_value[val].append(key)
    refs = defaultdict(set)  # old value -> set of class names referencing it
    with zipfile.ZipFile(jar) as z:
        for info in z.infolist():
            if not info.filename.endswith(".class"):
                continue
            try:
                data = z.read(info)
            except Exception:
                continue
            for v in class_constant_ints(data):
                if v in by_value:
                    refs[v].add(info.filename[:-6].replace("/", "."))
    return refs, by_value


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--stable-ids", default=str(ROOT / "tools" / "stable-ids.txt"))
    ap.add_argument("--r-txt", default=str(ROOT / "app" / "build" / "intermediates" /
                                           "runtime_symbol_list" / "debug" /
                                           "processDebugResources" / "R.txt"))
    ap.add_argument("--jar", default=str(ROOT / "app" / "libs" / "fusionapp-libs.jar"))
    ap.add_argument("--no-jar-scan", action="store_true")
    args = ap.parse_args()

    stable_path = Path(args.stable_ids)
    r_txt_path = Path(args.r_txt)
    if not stable_path.exists() or not r_txt_path.exists():
        print("missing input: stable-ids=%s r-txt=%s" % (stable_path, r_txt_path))
        return 2
    old, order = parse_stable_ids(stable_path)
    cur = parse_r_txt(r_txt_path)
    cur_normalized = {(typ, normalize_name(name)): val for (typ, name), val in cur.items()}
    allow = read_removed_allowlist()

    changed, missing, allowed_missing, new = [], [], [], []
    for key in order:
        typ, name = key
        normalized_key = (typ, normalize_name(name))
        if normalized_key not in cur_normalized:
            if "%s/%s" % (typ, normalize_name(name)) in allow:
                allowed_missing.append(key)
            else:
                missing.append(key)
        elif cur_normalized[normalized_key] != old[key]:
            changed.append((key, old[key], cur_normalized[normalized_key]))
    old_normalized = {(typ, normalize_name(name)) for (typ, name) in old}
    for key in cur:
        if (key[0], normalize_name(key[1])) not in old_normalized:
            new.append(key)

    print("stable-ids table: %d entries, current R.txt: %d named resources" % (len(old), len(cur)))
    print("new resources: %d, intentionally removed: %d, removed (NOT allowed): %d, changed IDs: %d" % (
        len(new), len(allowed_missing), len(missing), len(changed)))

    failed = False
    for (typ, name), o, c in changed[:50]:
        print("  CHANGED %s/%s: 0x%08x -> 0x%08x" % (typ, name, o, c))
    failed |= bool(changed)
    for typ, name in missing[:80]:
        print("  MISSING %s/%s (0x%08x)" % (typ, name, old[(typ, name)]))
    failed |= bool(missing)

    if not args.no_jar_scan:
        jar_path = Path(args.jar)
        if not jar_path.exists():
            print("jar not found: %s" % jar_path)
            return 2
        refs, by_value = jar_resource_refs(jar_path, old)
        broken = []
        ok = 0
        for val, classes in refs.items():
            for typ, name in by_value[val]:
                if cur_normalized.get((typ, normalize_name(name))) != val:
                    broken.append((val, typ, name, sorted(classes)[:6]))
                else:
                    ok += 1
        print("jar scan: %d distinct old resource IDs referenced by bytecode; %d ok, %d broken" % (
            len(refs), ok, len(broken)))
        for val, typ, name, classes in broken[:60]:
            print("  BYTECODE-REFERENCED ID LOST 0x%08x %s/%s referenced by %s%s" % (
                val, typ, name, ", ".join(classes),
                " ..." if len(classes) >= 6 else ""))
        failed |= bool(broken)

    if failed:
        print("RESULT: FAIL")
        return 1
    print("RESULT: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
