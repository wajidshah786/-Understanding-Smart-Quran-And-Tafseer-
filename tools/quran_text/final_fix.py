"""Final, conservative Quran text fixer (run on the ORIGINAL backup).

Fixes only what BOTH Quran.com IndoPak editions disagree with:
  1. Word spacing: a space inside a word that both editions write joined is removed; a missing space that both
     editions have is inserted. (Positions are compared on the letter skeleton, so i'rab/marks don't matter.)
  2. Detached harakat: a harakah that drifted after a waqf/small sign ("الدِّمَآءۚ َ") is put back on its letter.
  3. A short list of manually verified words.
Everything else in the app's text (its own waqf marks, iqlab meem, orthography) is left exactly as it was.
"""
import json, re, sys, unicodedata
from pathlib import Path

sys.argv, ARGS = ["x"], sys.argv
sys.path.insert(0, str(Path(__file__).parent))
from compare_quran import load_ref  # noqa: E402

SRC, DST, LOG = Path(ARGS[1]), Path(ARGS[2]), Path(ARGS[3])

HARAKAT = {chr(c) for c in range(0x064B, 0x0653)} | {"ٰ"}
SIGNS = {chr(c) for c in list(range(0x0610, 0x061B)) + list(range(0x06D6, 0x06EE))}
ZW = {"​", "‌", "‍", "‎", "‏", "﻿", "ـ"}
SHAPES = {"ٮ": "ي", "ی": "ي", "ى": "ي", "ک": "ك", "ہ": "ه", "ۃ": "ة"}


def is_letter(c):
    return not (unicodedata.category(c) == "Mn" or c in SIGNS or c in ZW or c.isspace()
                or 0xE000 <= ord(c) <= 0xF8FF or "٠" <= c <= "٩" or "۰" <= c <= "۹" or c == "۝")


def letter_skeleton_and_spaces(text):
    """(letters string, set of letter indices that are preceded by a word break)."""
    t = unicodedata.normalize("NFD", text.replace("​", " ").replace(" ", " "))
    letters, spaces, pending = [], set(), False
    for c in t:
        if c.isspace():
            pending = True
        elif is_letter(c):
            if pending and letters:
                spaces.add(len(letters))
            pending = False
            letters.append(SHAPES.get(c, c))
    return "".join(letters), spaces


def fix_spacing(app_text, refs):
    sk, app_sp = letter_skeleton_and_spaces(app_text)
    ref_sps = []
    for r in refs:
        rsk, rsp = letter_skeleton_and_spaces(r)
        if rsk == sk:                       # only trust a reference whose letters line up exactly
            ref_sps.append(rsp)
    if not ref_sps:
        return app_text, []
    remove = {p for p in app_sp if all(p not in rs for rs in ref_sps)}
    add = {p for p in set.intersection(*ref_sps) if p not in app_sp} if len(ref_sps) == len(refs) else set()
    if not remove and not add:
        return app_text, []
    out, idx, changes = [], 0, []
    chars = list(app_text)                 # keep the app's exact character order (no NFC re-ordering)
    i = 0
    while i < len(chars):
        c = chars[i]
        if c == " ":
            # find the next letter index after this run of spaces
            j = i
            while j < len(chars) and chars[j] == " ":
                j += 1
            k2 = j
            while k2 < len(chars) and chars[k2] != " ":
                k2 += 1
            nxt_has_letter = any(is_letter(x) for x in unicodedata.normalize("NFD", "".join(chars[j:k2])))
            if idx in remove and nxt_has_letter:
                changes.append(("join", idx))
                i = j
                continue
            out.append(" ")
            i = j
            continue
        for d in unicodedata.normalize("NFD", c):
            if is_letter(d):
                if idx in add and out and out[-1] != " ":
                    out.append(" ")
                    changes.append(("split", idx))
                idx += 1
        out.append(c)
        i += 1
    return "".join(out), changes


def fix_detached_harakat(text):
    """'الدِّمَآءۚ َ' -> 'الدِّمَآءَۚ' : a token made only of harakat/signs is merged into the previous word,
    with the harakat placed on the last letter (before that word's trailing signs)."""
    toks, out, changed = text.split(" "), [], False
    for tok in toks:
        if out and tok and not any(is_letter(c) for c in tok) and any(c in HARAKAT for c in tok):
            prev = out[-1]
            if "ٔ" in tok:
                # a lone hamza-above here is the LETTER hamza (ء) that got split off: "دِفْ ٌٔ" -> "دِفْءٌ"
                hk_h = "".join(c for c in tok if c in HARAKAT)
                rest_h = "".join(c for c in tok if c not in HARAKAT and c != "ٔ")
                out[-1] = prev + "ء" + hk_h + rest_h
                changed = True
                continue
            hk = "".join(c for c in tok if c in HARAKAT)
            other = "".join(c for c in tok if c not in HARAKAT)
            k = len(prev)
            while k > 0 and (prev[k - 1] in SIGNS):
                k -= 1
            core, tail = prev[:k], prev[k:]
            existing = ""
            m = re.search("[ً-ْٰ]+$", core)
            if m:
                existing = m.group(0)
            add = "".join(c for c in hk if c not in existing)
            if "ۥ" in tail or "ۦ" in tail:
                # small waw/yeh (silah) carries the harakah itself: "يِۦ َ" -> "يِۦَ"
                out[-1] = core + tail + add + other
            else:
                out[-1] = core + add + tail + other
            changed = True
        else:
            out.append(tok)
    return " ".join(out), changed


# Words checked by hand against both IndoPak editions and the Uthmani text (reading in Hafs)
MANUAL = {
    (13, 13): [("اللّٰهُۚ ِ", "اللّٰهِۚ")],          # فِي اللّٰهِ — genitive kasra; damma was wrong
    (40, 78): [("اللّٰهۚ ِ", "اللّٰهِۚ")],
    (21, 34): [("اَفَاِئنْ", "اَفَا۟ئِنْ")],            # garbled order; IndoPak: اَفَا۟ئِنْ
    (43, 46): [("وَمَلَاِئِهٖ", "وَمَلَا۟ئِهٖ")],        # alif must not carry kasra
    (11, 97): [("وَمَلَا۟ ئِهٖ", "وَمَلَا۟ئِهٖ")],      # one word
    (7, 196): [("وَليِّۦ َ",
                 "وَلِيِّۦَ")],   # وَلِيِّۦَ
}

NOON_QUTNI_SPLIT = re.compile(r"(^|\s)اۨ\s+(?=\S)")
indo = load_ref("qc_indopak_all.json")
nast = load_ref("qc_indopak_nastaleeq_all.json")
log = []
DST.mkdir(parents=True, exist_ok=True)
for s in range(1, 115):
    data = json.load(open(SRC / f"surah_{s}.json", encoding="utf-8"))
    for a in data:
        k = (s, a["ayah"])
        before = a["ar"]
        t = before
        notes = []
        for old, new in MANUAL.get(k, []):
            if old in t:
                t = t.replace(old, new)
                notes.append(f"manual: {old} → {new}")
        t1 = NOON_QUTNI_SPLIT.sub(lambda m: m.group(1) + "اۨ", t)   # "اۨ سْتِكْبَارًا" -> "اۨسْتِكْبَارًا"
        if t1 != t:
            notes.append("noon-qutni joined")
            t = t1
        t2, ch = fix_detached_harakat(t)
        if ch:
            notes.append("detached harakat re-attached")
            t = t2
        t3, sp = fix_spacing(t, [indo[k], nast[k]])
        if sp:
            notes.append("spacing: " + ", ".join(f"{kind}@{i}" for kind, i in sp))
            t = t3
        if t != before:
            a["ar"] = t
            log.append({"key": f"{s}:{a['ayah']}", "notes": notes, "before": before, "after": t})
    (DST / f"surah_{s}.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

LOG.write_text(json.dumps(log, ensure_ascii=False, indent=1), encoding="utf-8")
from collections import Counter
c = Counter()
for e in log:
    for n in e["notes"]:
        c[n.split(":")[0]] += 1
print(json.dumps({"ayahs_changed": len(log), "by_kind": c}, ensure_ascii=False))
