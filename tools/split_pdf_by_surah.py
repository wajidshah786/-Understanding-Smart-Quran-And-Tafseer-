#!/usr/bin/env python3
"""Zia-ul-Quran (ya koi bhi tafseer) ki jildon ko 114 surah-wise chhoti PDFs mein kaato + index banao.

Kitaab mein har surah ek aise safhe se shuru hoti hai jis par bade huroof mein "تعارف سورۃ ..." likha hai.
Yeh script us lafz ki tasveer (Jild 1 ke Baqarah wale safhe se) le kar har safhe par dhoondti hai:
AI ki zaroorat nahi, muft, aur chand minute ka kaam.

Install (ek dafa):   pip install pypdf pypdfium2 numpy opencv-python-headless

Chalana (project folder mein):
    python tools/split_pdf_by_surah.py

Nateeja:
    pdf_out/zia/zia_001.pdf ... zia_114.pdf      (har surah ki alag PDF, online rakhne ke liye)
    pdf_out/zia/zia_index.json                   (surah -> jild, safhe, file ka naam)
    pdf_out/zia/_check.txt                       (har surah ka shuru ka safha: ek nazar dekh lein)

Agar koi surah ghalat safhe par pakdi jaye to us ko theek karne ke liye:
    python tools/split_pdf_by_surah.py --fix "9:2:45,10:2:120"      (surah:jild:safha)
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
AYAH_COUNTS = [7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
               112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
               89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
               12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
               30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6]
# Known in Jild 1 (checked by eye): surah -> page. Used to make the template and to calibrate.
KNOWN_V1 = {1: 1, 2: 7, 3: 185, 4: 293, 5: 412, 6: 510}
DPI = 60


def need(mod, pipname):
    try:
        return __import__(mod)
    except ImportError:
        sys.exit(f"Pehle install karein:  pip install {pipname}")


np = need("numpy", "numpy")
cv2 = need("cv2", "opencv-python-headless")
pdfium = need("pypdfium2", "pypdfium2")
pypdf = need("pypdf", "pypdf")


def natural(p: Path):
    return [int(t) if t.isdigit() else t.lower() for t in re.split(r"(\d+)", p.name)]


def render(doc, i):
    return np.asarray(doc[i].render(scale=DPI / 72, grayscale=True).to_pil().convert("L"))


def make_template(doc) -> "np.ndarray":
    """The word "تعارف" from the heading of the Baqarah intro page (Jild 1, page 7)."""
    a = render(doc, KNOWN_V1[2] - 1)
    h, w = a.shape
    band = a[int(h * 0.10):int(h * 0.32), int(w * 0.17):int(w * 0.83)]
    ink = band < 128
    rows = np.where(ink.mean(1) > 0.02)[0]
    runs, s, pr = [], rows[0], rows[0]
    for r in rows[1:]:
        if r != pr + 1:
            runs.append((s, pr))
            s = r
        pr = r
    runs.append((s, pr))
    hs, he = max(runs, key=lambda x: x[1] - x[0])          # tallest line = the big heading
    cols = np.where(ink[hs:he + 1].mean(0) > 0.02)[0]
    c0, c1 = cols[0], cols[-1]
    return band[hs:he + 1, c1 - int((c1 - c0) * 0.45):c1 + 1]  # rightmost part = "تعارف"


def score(img, tmpl) -> float:
    h, w = img.shape
    reg = img[int(h * 0.04):int(h * 0.45), int(w * 0.10):int(w * 0.90)]
    best = 0.0
    for s in (0.9, 0.95, 1.0, 1.05, 1.1):
        t = cv2.resize(tmpl, None, fx=s, fy=s)
        if t.shape[0] < reg.shape[0] and t.shape[1] < reg.shape[1]:
            best = max(best, float(cv2.matchTemplate(reg, t, cv2.TM_CCOEFF_NORMED).max()))
    return best


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--src", default=str(ROOT / "pdf_source" / "Zia"), help="jildon wala folder")
    ap.add_argument("--out", default=str(ROOT / "pdf_out" / "zia"))
    ap.add_argument("--prefix", default="zia")
    ap.add_argument("--fix", default="", help='haath se theek: "surah:jild:safha,..."')
    ap.add_argument("--threshold", type=float, default=0.0, help="0 = khud tay karo (Jild 1 se)")
    ap.add_argument("--starts", default=str(ROOT / "pdf_source" / "zia_starts.json"),
                    help="check kiye hue shuru ke safhe (mojood ho to dhoondne ki zaroorat nahi)")
    args = ap.parse_args()
    if args.starts and Path(args.starts).is_file():
        return split_from_starts(args)

    vols = sorted(Path(args.src).glob("*.pdf"), key=natural)
    if not vols:
        sys.exit(f"Koi PDF nahi mili: {args.src}")
    print("Jildein (is tarteeb se):")
    for k, v in enumerate(vols, 1):
        print(f"  {k}) {v.name}")
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)

    docs = [pdfium.PdfDocument(str(v)) for v in vols]
    tmpl = make_template(docs[0])
    cache_f = out / "_scores.json"
    cache = json.loads(cache_f.read_text()) if cache_f.is_file() else {}

    # 1) score every page (cached, so a second run is instant)
    scores: list[list[float]] = []
    for k, (v, d) in enumerate(zip(vols, docs), 1):
        key = f"{v.name}:{len(d)}"
        if key not in cache:
            vals = []
            for i in range(len(d)):
                vals.append(round(score(render(d, i), tmpl), 3))
                if (i + 1) % 100 == 0:
                    print(f"  jild {k}: {i + 1}/{len(d)} safhe dekhe")
            cache[key] = vals
            cache_f.write_text(json.dumps(cache))
        scores.append(cache[key])

    # 2) threshold from Jild 1, where the right pages are known
    known = [scores[0][p - 1] for s, p in KNOWN_V1.items() if s != 1]
    others = sorted((x for i, x in enumerate(scores[0]) if (i + 1) not in KNOWN_V1.values()), reverse=True)
    thr = args.threshold or round((min(known) + (others[0] if others else 0)) / 2, 3)
    print(f"\nJild 1: sahi safhon ka score {min(known):.2f}–{max(known):.2f}, baqi safhon ka sab se zyada "
          f"{others[0]:.2f}  ->  hadd {thr:.2f}")
    if others and others[0] >= min(known):
        print("  !! Jild 1 mein bhi farq saaf nahi. Nateeja zaroor check karein (_check.txt).")

    # 3) candidate starts, in book order
    cands = []
    for k, vals in enumerate(scores, 1):
        for i, x in enumerate(vals, 1):
            if x >= thr and not (k == 1 and i == 1):
                cands.append((k, i, x))
    starts = [(1, 1, 1.0)] + cands                       # Fatiha: first page of Jild 1
    # two hits on neighbouring pages = the same heading; keep the stronger one
    merged = []
    for c in starts:
        if merged and merged[-1][0] == c[0] and c[1] - merged[-1][1] <= 1:
            if c[2] > merged[-1][2]:
                merged[-1] = c
            continue
        merged.append(c)
    print(f"Mili hui surah shuruat: {len(merged)} (honi chahiyein 114)")

    fixes = {}
    for part in filter(None, args.fix.split(",")):
        s, k, p = (int(x) for x in part.split(":"))
        fixes[s] = (k, p)

    if len(merged) != 114 and not fixes:
        # show the borderline pages so the user/Claude can decide
        near = sorted(((x, k, i) for k, vals in enumerate(scores, 1) for i, x in enumerate(vals, 1)
                       if abs(x - thr) < 0.08), reverse=True)[:30]
        print("Hadd ke qareeb safhe (score, jild, safha):", near)
        print("114 nahi bani: --threshold badal kar ya --fix se theek karein. Abhi PDF nahi kaati.")
        (out / "_check.txt").write_text("\n".join(f"{n}. jild {k} safha {i} (score {x:.2f})"
                                                   for n, (k, i, x) in enumerate(merged, 1)), encoding="utf-8")
        sys.exit(1)

    table = {n + 1: (k, i) for n, (k, i, _x) in enumerate(merged[:114])}
    table.update(fixes)

    # 4) split
    readers = [pypdf.PdfReader(str(v)) for v in vols]
    order = sorted(table.items())
    index, lines = {}, []
    for n, (s, (k, p)) in enumerate(order):
        nk, np_ = order[n + 1][1] if n + 1 < len(order) else (len(vols), len(readers[-1].pages) + 1)
        w = pypdf.PdfWriter()
        pages = []                                       # (jild, safha) of every page in this surah
        kk, pp = k, p
        while (kk, pp) < (nk, np_):
            if pp > len(readers[kk - 1].pages):
                kk, pp = kk + 1, 1
                continue
            w.add_page(readers[kk - 1].pages[pp - 1])
            pages.append((kk, pp))
            pp += 1
        name = f"{args.prefix}_{s:03d}.pdf"
        with open(out / name, "wb") as fh:
            w.write(fh)
        size = (out / name).stat().st_size
        index[str(s)] = {"file": name, "pages": len(pages), "bytes": size, "ayahs": AYAH_COUNTS[s - 1],
                         "from": {"jild": pages[0][0], "safha": pages[0][1]},
                         "to": {"jild": pages[-1][0], "safha": pages[-1][1]}}
        lines.append(f"{s:3d}. jild {pages[0][0]} safha {pages[0][1]:>4} -> jild {pages[-1][0]} safha "
                     f"{pages[-1][1]:>4}  ({len(pages)} safhe, {size / 1e6:.1f} MB)")
    (out / f"{args.prefix}_index.json").write_text(json.dumps(
        {"scholar": args.prefix, "volumes": [v.name for v in vols], "surahs": index},
        ensure_ascii=False, indent=1), encoding="utf-8")
    (out / "_check.txt").write_text("\n".join(lines), encoding="utf-8")
    print("\n".join(lines))
    total = sum(x["bytes"] for x in index.values()) / 1e6
    print(f"\n114 PDFs + index tayyar: {out}  (kul {total:.0f} MB)")
    print("_check.txt mein har surah ka shuru ka safha hai: kuch surahein kitaab se mila lein.")


def split_from_starts(args):
    """Use the checked table pdf_source/zia_starts.json: {"volumes":[...], "starts":{"1":[jild,safha],...}}."""
    cfg = json.loads(Path(args.starts).read_text(encoding="utf-8"))
    src = Path(args.src)
    vols = [src / v for v in cfg["volumes"]]
    for v in vols:
        if not v.is_file():
            sys.exit(f"Nahi mili: {v}")
    out = Path(args.out)
    out.mkdir(parents=True, exist_ok=True)
    readers = [pypdf.PdfReader(str(v)) for v in vols]
    last = {int(k): n for k, n in cfg.get("last_page", {}).items()}
    nvol = lambda k: last.get(k, len(readers[k - 1].pages))
    starts = {int(s): tuple(v) for s, v in cfg["starts"].items()}
    if sorted(starts) != list(range(1, 115)):
        sys.exit("starts mein 1 se 114 tak har surah honi chahiye")
    distinct = sorted(set(starts.values()))
    index, lines = {}, []
    for s in range(1, 115):
        k, p = starts[s]
        later = [x for x in distinct if x > (k, p)]
        nk, np_ = later[0] if later else (len(vols), nvol(len(vols)) + 1)
        w = pypdf.PdfWriter()
        pages = []
        kk, pp = k, p
        while (kk, pp) < (nk, np_):
            if pp > nvol(kk):
                kk, pp = kk + 1, 1
                continue
            w.add_page(readers[kk - 1].pages[pp - 1])
            pages.append((kk, pp))
            pp += 1
        name = f"{args.prefix}_{s:03d}.pdf"
        with open(out / name, "wb") as fh:
            w.write(fh)
        size = (out / name).stat().st_size
        shared = [x for x in range(1, 115) if x != s and starts[x] == starts[s]]
        index[str(s)] = {"file": name, "pages": len(pages), "bytes": size, "ayahs": AYAH_COUNTS[s - 1],
                         "from": {"jild": pages[0][0], "safha": pages[0][1]},
                         "to": {"jild": pages[-1][0], "safha": pages[-1][1]}}
        if shared:
            index[str(s)]["shared_with"] = shared
        lines.append(f"{s:3d}. jild {pages[0][0]} safha {pages[0][1]:>4} -> jild {pages[-1][0]} safha "
                     f"{pages[-1][1]:>4}  ({len(pages)} safhe, {size / 1e6:.1f} MB)")
    (out / f"{args.prefix}_index.json").write_text(json.dumps(
        {"scholar": args.prefix, "volumes": cfg["volumes"], "note": cfg.get("_note", ""), "surahs": index},
        ensure_ascii=False, indent=1), encoding="utf-8")
    (out / "_check.txt").write_text("\n".join(lines), encoding="utf-8")
    print("\n".join(lines))
    total = sum(x["bytes"] for x in index.values()) / 1e6
    print(f"\n114 PDFs + index tayyar: {out}  (kul {total:.0f} MB)")


if __name__ == "__main__":
    main()
