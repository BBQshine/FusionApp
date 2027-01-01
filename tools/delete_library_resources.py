#!/usr/bin/env python3
"""Apply build/resource_ownership.csv: delete app copies of replaced library resources."""
from __future__ import annotations

import argparse
import csv
from collections import defaultdict
from pathlib import Path
from xml.etree import ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
CSV_PATH = ROOT / "build" / "resource_ownership.csv"


def norm(name: str) -> str:
    return name.replace(".", "_")


def local_tag(tag: str) -> str:
    return tag.rsplit("}", 1)[-1]


def element_type(tag: str, elem: ET.Element) -> str:
    if tag == "item" and elem.get("type"):
        return elem.get("type") or "item"
    if tag == "declare-styleable":
        return "styleable"
    return tag


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--module", choices=("app", "template"), default="app")
    args = ap.parse_args()
    res_dir = ROOT / args.module / "src" / "main" / "res"
    csv_path = (ROOT / "build" / ("resource_ownership.csv" if args.module == "app"
                                  else "template_resource_ownership.csv"))
    rows = list(csv.DictReader(csv_path.open(encoding="utf-8-sig")))
    by_source = defaultdict(list)
    for row in rows:
        by_source[row["source"]].append(row)
    deleted_files = 0
    rewritten_files = 0
    deleted_values = 0
    for source, source_rows in sorted(by_source.items()):
        delete_rows = [r for r in source_rows if r["action"] == "delete"]
        if not delete_rows:
            continue
        path = res_dir / source
        if not path.is_file():
            print("already absent:", source)
            continue
        if all(r["kind"] == "file" for r in source_rows):
            path.unlink()
            deleted_files += 1
            continue
        if all(r["kind"] == "value" for r in source_rows) and len(delete_rows) == len(source_rows):
            path.unlink()
            deleted_files += 1
            continue
        keys = {(r["type"], norm(r["name"])) for r in delete_rows}
        parser = ET.XMLParser(target=ET.TreeBuilder(insert_comments=True))
        tree = ET.parse(path, parser=parser)
        root = tree.getroot()
        kept = []
        removed = 0
        for child in list(root):
            if not isinstance(child.tag, str):
                kept.append(child)
                continue
            tag = local_tag(child.tag)
            typ = element_type(tag, child)
            name = child.get("name")
            if name and (typ, norm(name)) in keys:
                root.remove(child)
                removed += 1
            else:
                kept.append(child)
        if removed:
            deleted_values += removed
            if not kept:
                path.unlink()
                deleted_files += 1
            else:
                xml = ET.tostring(root, encoding="unicode")
                path.write_text(
                    '<?xml version="1.0" encoding="utf-8"?>\n' + xml + "\n",
                    encoding="utf-8", newline="\n")
                rewritten_files += 1
    # Remove only directories that became empty.
    removed_dirs = 0
    for d in sorted((p for p in res_dir.rglob("*") if p.is_dir()),
                    key=lambda p: len(p.parts), reverse=True):
        try:
            next(d.iterdir())
        except StopIteration:
            d.rmdir()
            removed_dirs += 1
    print("deleted files:", deleted_files, "rewritten values files:", rewritten_files,
          "deleted values entries:", deleted_values, "removed empty dirs:", removed_dirs)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
