"""Compare the app's bundled Quran text with Quran.com IndoPak (the edition it was built from).

Only REAL differences are reported. These are treated as the same thing (representation only):
  ئ = ي + hamza ;  آ = ا + madd ;  small-high-madda (U+06E4) = madd (U+0653) ;  IndoPak sukun (U+06E1) = sukun ;
  hamza below on yeh (U+0655) = hamza above (U+0654) ;  Farsi/Urdu letter shapes (ی ک ہ) = Arabic (ي ك ه) ;
  waqf/pause signs, ayah-number glyphs, tatweel, zero-width chars are ignored (the app does not show them).
"""
import json, re, sys, unicodedata
from pathlib import Path
from collections import Counter

APP, REF, OUT = (Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])) if len(sys.argv) > 3 else (None, Path("qref"), None)
REF_FILE = sys.argv[4] if len(sys.argv) > 4 else "qc_indopak_nastaleeq_all.json"

def load_ref(name):
    out = {}
    for v in json.load(open(REF / name, encoding="utf-8"))["verses"]:
        s, a = map(int, v["verse_key"].split(":"))
        out[(s, a)] = next(v[k] for k in v if k.startswith("text_"))
    return out

IGNORED = (set(range(0x06D6, 0x06DE)) | {0x06DE, 0x06E9, 0x06DF, 0x06E0, 0x06E2, 0x06E3, 0x06E5, 0x06E6, 0x06E7,
           0x06E8, 0x06EA, 0x06EB, 0x06EC, 0x06ED, 0x0610, 0x0611, 0x0612, 0x0613, 0x0614, 0x0615, 0x0616, 0x0617,
           0x061C, 0x0640, 0x200B, 0x200C, 0x200D, 0x200E, 0x200F, 0xFEFF})
SHAPES = str.maketrans({"ٮ": "ي", "ی": "ي", "ى": "ي", "ې": "ي", "ے": "ي", "ک": "ك", "ہ": "ه", "ھ": "ه", "ۃ": "ة", "ۂ": "ه", " ": " "})
MARK_EQUIV = {"ۡ": "ْ", "ۤ": "ٓ", "ٕ": "ٔ", "ٴ": "ٔ"}

def is_mark(c):
    return unicodedata.category(c) == "Mn"

def canon_words(text):
    """-> list of words; each word = tuple of (base_letter, frozenset(marks))."""
    t = re.sub(r"[-]", " ", text)
    t = re.sub(r"[٠-٩۰-۹0-9۝()\[\]﴾﴿]", " ", t)
    t = unicodedata.normalize("NFD", t).translate(SHAPES)
    t = "".join(MARK_EQUIV.get(c, c) for c in t if ord(c) not in IGNORED)
    words = []
    for w in t.split():
        units, base, marks = [], None, set()
        for c in w:
            if is_mark(c):
                if base is not None:
                    marks.add(c)
            else:
                if base is not None:
                    units.append((base, frozenset(marks)))
                base, marks = c, set()
        if base is not None:
            units.append((base, frozenset(marks)))
        if units:
            words.append(tuple(units))
    return words

def skel(words):
    return " ".join("".join(b for b, _ in w) for w in words)

def show(words):
    return " ".join("".join(b + "".join(sorted(m)) for b, m in w) for w in words)

if __name__ == "__main__":
    app = {}
    for s in range(1, 115):
        for a in json.load(open(APP / f"surah_{s}.json", encoding="utf-8")):
            app[(s, a["ayah"])] = a["ar"]

    ref = load_ref(REF_FILE)
    letters, harakat, spacing = [], [], []
    kinds = Counter()
    for key in sorted(ref):
        wa, wr = canon_words(app[key]), canon_words(ref[key])
        if wa == wr:
            continue
        sa, sr = skel(wa), skel(wr)
        if sa.replace(" ", "") == sr.replace(" ", "") and sa != sr:
            spacing.append(key)
            continue
        if sa != sr:
            letters.append(key)
            continue
        harakat.append(key)
        for x, y in zip(wa, wr):
            for (b1, m1), (b2, m2) in zip(x, y):
                if m1 != m2:
                    kinds[("".join(sorted(m1)) or "∅") + " → " + ("".join(sorted(m2)) or "∅")] += 1

    def rec(k):
        return {"key": f"{k[0]}:{k[1]}", "app": show(canon_words(app[k])), "ref": show(canon_words(ref[k]))}

    result = {
        "summary": {
            "ayahs": len(ref),
            "identical_after_normalisation": len(ref) - len(letters) - len(harakat) - len(spacing),
            "letter_or_word_diffs": len(letters),
            "harakat_only_diffs": len(harakat),
            "word_spacing_only_diffs": len(spacing),
            "top_harakat_kinds": kinds.most_common(30),
        },
        "letters": [rec(k) for k in letters],
        "harakat": [rec(k) for k in harakat],
        "spacing": [rec(k) for k in spacing],
    }
    OUT.write_text(json.dumps(result, ensure_ascii=False, indent=1), encoding="utf-8")
    print(json.dumps(result["summary"], ensure_ascii=False))
