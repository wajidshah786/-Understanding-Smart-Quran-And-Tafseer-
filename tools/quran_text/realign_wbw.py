"""Re-align the app's word-by-word ENGLISH meanings to the right Arabic word (the app's Urdu is already aligned and is never changed).

For every ayah, app Arabic words are aligned to Quran.com words by their letter skeleton (works when the word
counts differ). Each app word's EXPECTED meaning is the Quran.com English for the matched word(s).
  - current meaning already matches (>= KEEP)      -> untouched
  - another app meaning within ±3 words matches     -> that app (English, Urdu) pair is moved here (app's own Urdu kept)
  - nothing matches and the current one is clearly wrong (< WRONG) -> Quran.com English + Urdu are used (logged)
  - otherwise (just different wording)              -> untouched
"""
import difflib, json, re, sys
from pathlib import Path

sys.argv, ARGS = ["x"], sys.argv
sys.path.insert(0, str(Path(__file__).parent))
from compare_quran import canon_words, skel  # noqa: E402

WBW, QC, OUT, LOG = Path(ARGS[1]), Path(ARGS[2]), Path(ARGS[3]), Path(ARGS[4])
KEEP, MOVE, WRONG = 0.6, 0.6, 0.35


def norm_en(t):
    t = re.sub(r"[\[\]()]", " ", t.lower())
    return re.sub(r"\s+", " ", re.sub(r"[^a-z0-9' ]", " ", t)).strip()


def sim(a, b):
    a, b = norm_en(a), norm_en(b)
    if not a or not b:
        return 0.0
    ta, tb = set(a.split()), set(b.split())
    jac = len(ta & tb) / len(ta | tb)
    # average: a shared filler word ("and") alone must not count as a match
    return (jac + difflib.SequenceMatcher(None, a, b).ratio()) / 2


def sk(word):
    return skel(canon_words(word)).replace(" ", "")


def spans(app_words, qc_words):
    """For each app word, the list of Quran.com word indices it covers (by letter positions)."""
    a_sk = [sk(w) for w in app_words]
    q_sk = [sk(w) for w in qc_words]
    A, Qs = "".join(a_sk), "".join(q_sk)
    q_owner = []
    for j, s in enumerate(q_sk):
        q_owner += [j] * len(s)
    sm = difflib.SequenceMatcher(None, A, Qs, autojunk=False)
    a2q = [None] * len(A)
    for op, i1, i2, j1, j2 in sm.get_opcodes():
        if op == "equal" or (op == "replace" and i2 - i1 == j2 - j1):
            for k in range(i2 - i1):
                a2q[i1 + k] = q_owner[j1 + k]
    out, pos = [], 0
    for s in a_sk:
        owners = sorted({a2q[p] for p in range(pos, pos + len(s)) if a2q[p] is not None})
        out.append(owners)
        pos += len(s)
    return out


stats = {"ayahs": 0, "words": 0, "kept": 0, "moved_app_meaning": 0, "filled_from_qurancom": 0,
         "no_arabic_match": 0, "ayahs_changed": 0}
log = []
OUT.mkdir(parents=True, exist_ok=True)
for s in range(1, 115):
    app = json.load(open(WBW / f"{s}.json", encoding="utf-8"))
    qc = json.load(open(QC / f"{s}.json", encoding="utf-8"))
    for a, words in app.items():
        stats["ayahs"] += 1
        q = qc[a]
        original = [dict(w) for w in words]
        mapping = spans([w["arabic"] for w in words], [x["ar"] for x in q])
        changes = []
        for i, w in enumerate(words):
            stats["words"] += 1
            js = mapping[i]
            if not js:
                stats["no_arabic_match"] += 1
                continue
            target_en = " ".join(q[j]["en"] for j in js)
            target_ur = " ".join(q[j]["ur"] for j in js)
            cur = sim(original[i]["english"], target_en)
            if cur >= KEEP:
                stats["kept"] += 1
                continue
            best_k, best = None, 0.0
            for k in range(max(0, i - 3), min(len(original), i + 4)):
                if k == i:
                    continue
                sc = sim(original[k]["english"], target_en)
                if sc > best:
                    best_k, best = k, sc
            if best_k is not None and best >= MOVE and best > cur + 0.15:
                w["english"] = original[best_k]["english"]      # Urdu is already aligned in the app data: never moved
                stats["moved_app_meaning"] += 1
                changes.append({"i": i, "arabic": w["arabic"], "from": original[i]["english"], "to": w["english"],
                                "how": f"app meaning from word {best_k}"})
            elif cur < WRONG and target_en.strip():
                w["english"] = target_en
                stats["filled_from_qurancom"] += 1
                changes.append({"i": i, "arabic": w["arabic"], "from": original[i]["english"], "to": w["english"],
                                "how": "Quran.com English"})
            else:
                stats["kept"] += 1
        if changes:
            stats["ayahs_changed"] += 1
            log.append({"key": f"{s}:{a}", "changes": changes})
    (OUT / f"{s}.json").write_text(json.dumps(app, ensure_ascii=False, indent=2), encoding="utf-8")

LOG.write_text(json.dumps({"stats": stats, "ayahs": log}, ensure_ascii=False, indent=1), encoding="utf-8")
print(json.dumps(stats))
