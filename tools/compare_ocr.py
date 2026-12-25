#!/usr/bin/env python3
"""Do models ke parhe hue safhon ko milao (kitna text ek jaisa hai).

    python tools/compare_ocr.py zia zia_test

scripts/raw_urdu_json/_ocr_<a>/ aur _ocr_<b>/ mein jo safhe dono mein hain un ka tafseer text milata hai.
"""
import difflib, json, sys
from pathlib import Path

W = Path(__file__).resolve().parent.parent / "scripts" / "raw_urdu_json"


def text(f):
    d = json.loads(f.read_text(encoding="utf-8"))
    return " ".join((b.get("text") or "") for b in d.get("blocks", []) if b.get("type") == "tafsir").split()


a, b = sys.argv[1], sys.argv[2]
A = {f.name: f for f in (W / f"_ocr_{a}").glob("*.json")}
B = {f.name: f for f in (W / f"_ocr_{b}").glob("*.json")}
common = sorted(set(A) & set(B))
if not common:
    sys.exit("Dono mein koi saanjha safha nahi mila.")
tot = 0
for n in common:
    x, y = text(A[n]), text(B[n])
    r = difflib.SequenceMatcher(None, x, y, autojunk=False).ratio()
    tot += r
    diff = [(" ".join(x[i1:i2]), " ".join(y[j1:j2])) for op, i1, i2, j1, j2 in
            difflib.SequenceMatcher(None, x, y, autojunk=False).get_opcodes() if op != "equal"][:4]
    print(f"{n}: {r * 100:.1f}% ek jaisa  ({len(x)} / {len(y)} lafz)")
    for u, v in diff:
        print(f"     {a}: {u[:60]!r}\n     {b}: {v[:60]!r}")
print(f"\nAusat: {tot / len(common) * 100:.1f}% ek jaisa ({len(common)} safhe)")
