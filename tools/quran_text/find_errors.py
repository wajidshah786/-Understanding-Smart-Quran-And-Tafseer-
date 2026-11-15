"""Find word spans in the app text that disagree with BOTH IndoPak editions (Quran.com indopak + indopak_nastaleeq).

A span is an error only if:
  - it differs from IndoPak (text_indopak)  AND
  - the same app words also differ from IndoPak-Nastaleeq (or Nastaleeq has a font glyph there and can't vouch).
Output: JSON list of {key, app_span:[i1,i2], app, indo, nast}.
"""
import difflib, json, re, sys
from pathlib import Path

sys.argv, ARGS = ["x"], sys.argv
sys.path.insert(0, str(Path(__file__).parent))
from compare_quran import canon_words, show, load_ref  # noqa: E402

APP, OUT = Path(ARGS[1]), Path(ARGS[2])
PUA = re.compile("[-]")


def toks(text):
    out = []
    for r in text.split():
        if not canon_words(r) and out:
            out[-1] += " " + r
        else:
            out.append(r)
    return out


def ctok(t):
    w = canon_words(t)
    return show(w) if w else ""


def equal_app_indices(app_c, ref_c):
    """App token indices that sit in an 'equal' block against this reference; plus the opcodes."""
    sm = difflib.SequenceMatcher(None, app_c, ref_c, autojunk=False)
    eq = set()
    ops = sm.get_opcodes()
    for op, i1, i2, j1, j2 in ops:
        if op == "equal":
            eq.update(range(i1, i2))
    return eq, ops


def joined_equal(app_c, i1, i2, ref_c, ops_ref):
    """True if app tokens i1:i2 (joined, spaces ignored) equal the aligned ref tokens (handles split/join)."""
    for op, a1, a2, b1, b2 in ops_ref:
        if op != "equal" and a1 <= i1 and i2 <= a2 and a1 < a2:
            return "".join(app_c[a1:a2]).replace(" ", "") == "".join(ref_c[b1:b2]).replace(" ", "")
    return False


indo = load_ref("qc_indopak_all.json")
nast = load_ref("qc_indopak_nastaleeq_all.json")
errors = []
for s in range(1, 115):
    for a in json.load(open(APP / f"surah_{s}.json", encoding="utf-8")):
        k = (s, a["ayah"])
        at = toks(a["ar"])
        ac = [ctok(x) for x in at]
        it, nt = toks(indo[k]), toks(nast[k])
        ic, nc = [ctok(x) for x in it], [ctok(x) for x in nt]
        _, ops_i = equal_app_indices(ac, ic)
        eq_n, ops_n = equal_app_indices(ac, nc)
        for op, i1, i2, j1, j2 in ops_i:
            if op == "equal":
                continue
            # split/join only (same letters+marks once spaces are ignored) vs indopak → app agrees on content
            if "".join(ac[i1:i2]) == "".join(ic[j1:j2]):
                continue
            if i2 > i1 and all(i in eq_n for i in range(i1, i2)):
                continue                                   # app agrees with Nastaleeq here
            if i2 > i1 and joined_equal(ac, i1, i2, nc, ops_n):
                continue
            nast_glyph = False
            for op2, a1, a2, b1, b2 in ops_n:
                if op2 != "equal" and a1 <= max(i1, i2 - 1) < max(a2, a1 + 1):
                    nast_glyph = any(PUA.search(w.split(" ")[0]) for w in nt[b1:b2])
            errors.append({"key": f"{s}:{a['ayah']}", "span": [i1, i2], "app": " ".join(at[i1:i2]),
                           "indo": " ".join(it[j1:j2]), "nast_glyph": nast_glyph})

OUT.write_text(json.dumps(errors, ensure_ascii=False, indent=1), encoding="utf-8")
print(json.dumps({"error_spans": len(errors), "ayahs": len({e["key"] for e in errors})}))
