"""Validate tafsir JSON files for the app.

Usage:
    python tools/validate_tafsir_json.py app/src/main/assets/tafsir

Checks every <scholar>/<ur|en>/<surah>.json: valid UTF-8 JSON, ayah numbers in range,
non-empty text, a "source" field, and reports missing ayahs per surah.
"""
import json
import sys
from pathlib import Path

# Ayah count per surah (1..114)
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
    89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
    12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
    30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]


def covered_ayahs(data):
    """Return (set of covered ayahs, list of problems, has_source)."""
    problems, covered = [], set()
    if isinstance(data, dict) and "ayahs" in data:
        for i, item in enumerate(data["ayahs"]):
            a, text = item.get("ayah"), str(item.get("text", "")).strip()
            to = item.get("to", a)
            if not isinstance(a, int) or a <= 0:
                problems.append(f"item {i}: bad 'ayah' {a!r}")
                continue
            if not text:
                problems.append(f"ayah {a}: empty text")
                continue
            if not isinstance(to, int) or to < a:
                problems.append(f"ayah {a}: bad 'to' {to!r}")
                to = a
            covered.update(range(a, to + 1))
        return covered, problems, bool(str(data.get("source", "")).strip())
    if isinstance(data, dict):
        for k, v in data.items():
            if k.isdigit() and str(v).strip():
                covered.add(int(k))
        return covered, problems, False
    return covered, ["root must be an object"], False


def main(root):
    root = Path(root)
    files = sorted(root.glob("*/*/*.json"))
    if not files:
        print(f"No files found under {root}/<scholar>/<ur|en>/<surah>.json")
        return 1
    errors = 0
    for f in files:
        rel = f.relative_to(root)
        try:
            surah = int(f.stem)
            expected = AYAH_COUNTS[surah - 1]
        except (ValueError, IndexError):
            print(f"[ERROR] {rel}: file name must be a surah number 1-114")
            errors += 1
            continue
        try:
            data = json.loads(f.read_text(encoding="utf-8-sig"))
        except (UnicodeDecodeError, json.JSONDecodeError) as e:
            print(f"[ERROR] {rel}: {e}")
            errors += 1
            continue
        covered, problems, has_source = covered_ayahs(data)
        out_of_range = sorted(a for a in covered if a > expected)
        missing = sorted(set(range(1, expected + 1)) - covered)
        for p in problems:
            print(f"[ERROR] {rel}: {p}")
        errors += len(problems)
        if out_of_range:
            print(f"[ERROR] {rel}: ayahs beyond {expected}: {out_of_range[:10]}")
            errors += 1
        if missing:
            print(f"[WARN]  {rel}: {len(missing)}/{expected} ayahs missing, e.g. {missing[:10]}")
        if not has_source:
            print(f"[WARN]  {rel}: no 'source' (book/publisher/volume) given")
    print(f"\nChecked {len(files)} files, {errors} error(s).")
    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets/tafsir"))
