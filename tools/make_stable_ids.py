"""从原包 apktool 解出的 public.xml 生成 aapt2 --stable-ids 映射表。

背景：原 APK 被 R8 处理过，jar 里的字节码把 R 常量（0x7f0c0xxx 之类）烧死在
字节码里。重编 APK 时 aapt2 会按自己的顺序重新分配资源 ID，导致 jar 代码里的
R.id.xxx 指向别的资源（findViewById 返回 null 就是典型症状）。
--stable-ids 把这些 ID 强制对齐回原包。
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PUBLIC_XML = ROOT / "tools" / "original-public.xml"
OUT = ROOT / "tools" / "stable-ids.txt"
PKG = "net.fusionapp"

PAT = re.compile(r'<public\s+type="([^"]+)"\s+name="([^"]+)"\s+id="(0x[0-9a-fA-F]+)"')


def main():
    text = PUBLIC_XML.read_text(encoding="utf-8", errors="replace")
    rows = PAT.findall(text)
    types = {}
    lines = []
    for typ, name, rid in rows:
        types.setdefault(typ, set()).add(rid)
        # aapt2 不允许资源条目名里带 `$`，遇到时去掉前缀、沿用原 ID
        if name.startswith("$"):
            name = name[1:]
        lines.append("%s:%s/%s = %s" % (PKG, typ, name, rid))
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("public.xml 条目:", len(rows), "->", OUT)
    for typ in sorted(types):
        seg = sorted({int(r, 16) >> 16 for r in types[typ]})
        print("  %-14s %4d 条  段 %s" % (typ, len(types[typ]),
                                        ",".join("0x%02x" % s for s in seg)))


if __name__ == "__main__":
    main()
