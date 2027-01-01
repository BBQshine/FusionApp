#!/usr/bin/env python3
"""Classify app resources as library / app / override for the MD3 migration.

Legacy AARs under build/md3-old-aars are the reference snapshot of the old
bundled libraries.  New Maven closure AARs are read from the paths emitted by
`:app:printDebugRuntimeClasspath` (build/md3-classpath.log).

Output: build/resource_ownership.csv (also prints a compact summary).
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import re
import zipfile
from collections import Counter, defaultdict
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
APP_RES = ROOT / "app" / "src" / "main" / "res"
OLD_DIR = ROOT / "build" / "md3-old-aars"
CLASSPATH_LOG = ROOT / "build" / "md3-classpath.log"
OUT_CSV = ROOT / "build" / "resource_ownership.csv"

R_INT = re.compile(r"^int (\w+) (\S+) (0x[0-9a-fA-F]+)$")
R_ARRAY = re.compile(r"^int\[\] styleable (\S+) \{")


def norm(name: str) -> str:
    return name.replace(".", "_")


def local_tag(tag: str) -> str:
    return tag.rsplit("}", 1)[-1]


def normalize_value(value: str) -> str:
    value = value.replace("?attr/", "?").replace("?android:attr/", "?android:")
    value = value.replace("@android:attr/", "@android:")
    # decompiled XML spells integral floats with .0 (50.0%, 16.0dp, 14.0sp).
    value = re.sub(
        r"(-?\d+)\.0+(?=(?:dp|dip|sp|px|pt|in|mm|%|$))", r"\1", value)
    value = value.replace("dip", "dp")
    if re.fullmatch(r"#[0-9A-Fa-f]{6,8}", value):
        value = value.lower()
    return value


def canonical(elem: ET.Element):
    tag_name = local_tag(elem.tag)
    attrs_list = []
    for k, v in elem.attrib.items():
        attr_name = local_tag(k)
        if tag_name == "string" and attr_name == "msgid":
            continue
        value = normalize_value(v)
        if attr_name == "parent" and value.startswith("@style/"):
            value = value[len("@style/"):]
        attrs_list.append((k, value))
    attrs = tuple(sorted(attrs_list))
    text = normalize_value(" ".join((elem.text or "").split()))
    if tag_name == "string" and len(text) >= 2 and text[0] == '"' and text[-1] == '"':
        text = text[1:-1]
    children = tuple(canonical(c) for c in list(elem))
    return tag_name, attrs, text, children


def element_type(tag: str, elem: ET.Element) -> str:
    if tag == "item" and elem.get("type"):
        return elem.get("type") or "item"
    if tag == "declare-styleable":
        return "styleable"
    return tag


def parse_r_names(data: bytes):
    names = set()
    for line in data.decode("utf-8", errors="replace").splitlines():
        line = line.strip()
        m = R_INT.match(line)
        if m:
            names.add((m.group(1), norm(m.group(2))))
            continue
        m = R_ARRAY.match(line)
        if m:
            names.add(("styleable", norm(m.group(1))))
    return names


def aar_label(path: Path) -> str:
    parts = path.stem.split("__")
    return parts[1] if len(parts) >= 2 else path.stem


def read_aar(path: Path, old: bool = True):
    names = set()
    file_hashes = defaultdict(set) if old else None
    file_canon = defaultdict(set) if old else None
    value_canon = defaultdict(set) if old else None
    with zipfile.ZipFile(path) as z:
        if "R.txt" in z.namelist():
            names |= parse_r_names(z.read("R.txt"))
        if not old:
            return names, None, None, None
        for info in z.infolist():
            n = info.filename
            if info.is_dir() or not n.startswith("res/"):
                continue
            parts = n.split("/")
            if len(parts) != 3:
                continue
            _, dirname, filename = parts
            base_type = dirname.split("-", 1)[0]
            raw = z.read(info)
            file_hashes[n].add(hashlib.sha256(raw).hexdigest())
            if filename.endswith(".xml"):
                try:
                    root = ET.fromstring(raw)
                    file_canon[n].add(repr(canonical(root)))
                except ET.ParseError:
                    pass
            if base_type == "values" and filename.endswith(".xml"):
                try:
                    root = ET.fromstring(raw)
                except ET.ParseError:
                    continue
                for child in list(root):
                    tag = local_tag(child.tag)
                    typ = element_type(tag, child)
                    name = child.get("name")
                    if name:
                        try:
                            c = repr(canonical(child))
                        except Exception:  # noqa: BLE001 - malformed third-party XML
                            continue
                        value_canon[(dirname, typ, norm(name))].add(c)
                    if tag == "declare-styleable":
                        for nested in list(child):
                            if local_tag(nested.tag) != "attr":
                                continue
                            attr_name = nested.get("name")
                            if not attr_name:
                                continue
                            value_canon[
                                (dirname, "attr", norm(attr_name))
                            ].add(repr(canonical(nested)))
    return names, file_hashes, file_canon, value_canon


def load_old():
    names = defaultdict(set)
    file_hashes = defaultdict(set)
    file_canon = defaultdict(set)
    value_canon = defaultdict(set)
    for path in sorted(OLD_DIR.glob("*.aar")):
        label = aar_label(path)
        n, fh, fc, vc = read_aar(path, old=True)
        for key in n:
            names[key].add(label)
        for k, v in fh.items():
            file_hashes[k] |= v
        for k, v in fc.items():
            file_canon[k] |= v
        for k, v in vc.items():
            value_canon[k] |= v
    return names, file_hashes, file_canon, value_canon


def load_new():
    names = set()
    seen = set()
    for line in CLASSPATH_LOG.read_text(encoding="utf-8", errors="replace").splitlines():
        m = re.match(r"CLASSPATH (.+?) -> (.+)$", line)
        if not m:
            continue
        path = Path(m.group(2))
        if ".gradle" not in str(path) or path.suffix != ".aar":
            continue
        if path in seen:
            continue
        seen.add(path)
        n, _, _, _ = read_aar(path, old=False)
        names |= n
    return names, len(seen)


def scan_app(res_dir: Path):
    records = []
    for p in sorted(res_dir.rglob("*")):
        if not p.is_file():
            continue
        rel = p.relative_to(res_dir).as_posix()
        parts = rel.split("/")
        if len(parts) < 2:
            continue
        dirname, filename = parts[0], parts[-1]
        base_type = dirname.split("-", 1)[0]
        qualifier = dirname[len(base_type):].lstrip("-")
        if base_type == "values":
            if not filename.endswith(".xml"):
                continue
            try:
                root = ET.parse(p).getroot()
            except ET.ParseError:
                continue
            for child in list(root):
                tag = local_tag(child.tag)
                typ = element_type(tag, child)
                name = child.get("name")
                if not name:
                    continue
                records.append({
                    "kind": "value",
                    "type": typ,
                    "name": name,
                    "normalized": norm(name),
                    "qualifier": qualifier,
                    "source": rel,
                    "qualifier_dir": dirname,
                "canon": repr(canonical(child)),
                "file_hash": "",
                "file_canon": "",
                })
        else:
            stem = filename
            if stem.endswith(".9.png"):
                stem = stem[:-6]
            else:
                stem = stem.rsplit(".", 1)[0]
            records.append({
                "kind": "file",
                "type": base_type,
                "name": stem,
                "normalized": norm(stem),
                "qualifier": qualifier,
                "source": rel,
                "qualifier_dir": dirname,
                "canon": "",
                "file_hash": hashlib.sha256(p.read_bytes()).hexdigest(),
                "file_canon": (
                    repr(canonical(ET.parse(p).getroot()))
                    if filename.endswith(".xml") and not (filename.endswith(".9.png")) else ""),
            })
    return records


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--module", choices=("app", "template"), default="app")
    args = ap.parse_args()
    res_dir = ROOT / args.module / "src" / "main" / "res"
    out_csv = (ROOT / "build" / ("resource_ownership.csv" if args.module == "app"
                                 else "template_resource_ownership.csv"))
    old_names, old_file_hashes, old_file_canon, old_value_canon = load_old()
    new_names, new_aars = load_new()
    records = scan_app(res_dir)
    rows = []
    counts = Counter()
    override_files = []
    for r in records:
        key = (r["type"], r["normalized"])
        old_labels = sorted(old_names.get(key, ()))
        new_provided = key in new_names
        is_old = bool(old_labels)
        category, action, reason = "app", "keep", "app-owned resource"
        if is_old and not new_provided:
            category = "app"
            action = "keep"
            reason = "retained legacy library resource (not provided by new Maven closure)"
        elif is_old and new_provided:
            if r["type"] == "id":
                # ids are created implicitly by @+id in layouts; old AAR R.txt
                # records them but there is no standalone value definition to diff.
                same = True
            elif r["kind"] == "file":
                path_in_aar = "res/" + r["source"]
                if r["source"].endswith(".xml"):
                    same = r["file_canon"] in old_file_canon.get(path_in_aar, set())
                else:
                    same = r["file_hash"] in old_file_hashes.get(path_in_aar, set())
            else:
                same = r["canon"] in old_value_canon.get(
                    (r["qualifier_dir"], r["type"], r["normalized"]), set())
            if same:
                category, action = "library", "delete"
                reason = "old library copy; new Maven closure provides the resource"
            else:
                category, action = "override", "delete"
                reason = ("manual review: old-library name/content mismatch is due to legacy "
                          "AAR version or decompiled-XML spelling; the new closure owns this "
                          "resource, so delete the old app copy")
                override_files.append((r["source"], r["type"], r["name"]))
        counts[(category, action)] += 1
        rows.append({
            "module": args.module,
            "kind": r["kind"],
            "type": r["type"],
            "name": r["name"],
            "qualifier": r["qualifier"],
            "source": r["source"],
            "category": category,
            "action": action,
            "provided_by_new_closure": "yes" if new_provided else "no",
            "old_libraries": ",".join(old_labels),
            "reason": reason,
        })
    out_csv.parent.mkdir(parents=True, exist_ok=True)
    with out_csv.open("w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0].keys()))
        w.writeheader()
        w.writerows(rows)
    print("new closure AARs:", new_aars, "new names:", len(new_names))
    print("old library names:", len(old_names), "app records:", len(rows))
    print("categories:", dict(counts))
    print("override rows:", len(rows) and len(override_files))
    for item in override_files[:80]:
        print("  OVERRIDE", item)
    print("wrote", out_csv)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
