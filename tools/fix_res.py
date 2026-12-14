# -*- coding: utf-8 -*-
"""修复 apktool 解码产生的非法资源名，使 aapt2 可以编译。

apktool 会把 aapt2 构建期自动生成的 `$avd_xxx__N` 资源原样导出成文件名带 `$`
的 XML；aapt2 不允许资源名里出现 `$`，这里统一去掉 `$` 前缀，并同步修正 XML 里
的引用（@drawable/$xxx、name="$xxx"）。stable-ids 生成时也已按去掉 `$` 的名字对齐。
"""
import os
import re

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
VALID = re.compile(r"^[a-z0-9_.]+$")


def main():
    renames = {}
    for dirpath, _dirnames, filenames in os.walk(RES):
        for fn in filenames:
            stem, ext = os.path.splitext(fn)
            if VALID.match(stem):
                continue
            new_stem = stem.replace("$", "").replace("-", "_")
            new_stem = re.sub(r"[^a-z0-9_]", "_", new_stem)
            src = os.path.join(dirpath, fn)
            dst = os.path.join(dirpath, new_stem + ext)
            if os.path.exists(dst):
                os.remove(src)
            else:
                os.rename(src, dst)
            renames[stem] = new_stem
            print("rename:", fn, "->", os.path.basename(dst))

    changed = 0
    for dirpath, _dirnames, filenames in os.walk(RES):
        for fn in filenames:
            if not fn.endswith(".xml"):
                continue
            path = os.path.join(dirpath, fn)
            try:
                with open(path, "r", encoding="utf-8") as fh:
                    text = fh.read()
            except UnicodeDecodeError:
                continue
            new = text
            for old, new_name in renames.items():
                new = new.replace("drawable/" + old, "drawable/" + new_name)
                new = new.replace('name="' + old + '"', 'name="' + new_name + '"')
            if new != text:
                with open(path, "w", encoding="utf-8", newline="\n") as fh:
                    fh.write(new)
                print("patched:", os.path.relpath(path, RES))
                changed += 1

    print("done, renamed =", len(renames), ", patched =", changed)


if __name__ == "__main__":
    main()
