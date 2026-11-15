"""Build the pre-populated offline tafsir database for the Android app.

    pip install -r scripts/requirements.txt
    python scripts/build_tafsir_db.py --surah 1          # test with one surah
    python scripts/build_tafsir_db.py --all              # Surahs 1-114 (resumes: skips surahs already in the DB)
    python scripts/build_tafsir_db.py --all --only tibyan --force

Outputs
    app/src/main/assets/databases/tafsir_database.db     (Room createFromAsset)
    scripts/output_json/{tafsirId}/{surah}.json          (normalized backup)

Sources (verified Nov 2026 — see notes in TAFSIRS below)
    1. scripts/raw_urdu_json/{tafsirId}/{surah}.json  — your own Urdu text, ALWAYS used first for any tafsir.
       Format: [{"ayah": 1, "text": "..."}]  or  {"ayahs": [...]}  (optional "to" for grouped verses)
    2. The online fetcher configured per tafsir (spa5k/tafsir_api, English editions).
    3. scrape_web_tafsir(): plug in any HTML source with CSS selectors (WEB_SOURCES below).

The `language` column of tafsir_books records the REAL language of the stored text ("ur" or "en").
"""
from __future__ import annotations

import argparse
import json
import re
import sqlite3
import sys
import time
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parent.parent
DB_PATH = ROOT / "app" / "src" / "main" / "assets" / "databases" / "tafsir_database.db"
RAW_URDU_DIR = ROOT / "scripts" / "raw_urdu_json"
OUTPUT_JSON_DIR = ROOT / "scripts" / "output_json"

# Must equal TafsirDatabase.VERSION in Kotlin. Bump BOTH when the bundled content changes, so installed apps
# re-copy the new database from the APK (Room re-copies a prepackaged DB on a destructive migration).
DB_VERSION = 1

SPA5K_RAW = "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/{slug}/{surah}.json"
REQUEST_DELAY_S = 0.5
HEADERS = {"User-Agent": "quran-app-tafsir-pipeline/1.0"}

# sortOrder, Urdu name, online fallback. "online_lang" is the language of the online text.
#   - No Urdu edition of Al-Mukhtasar / Ma'ariful Quran / Tanwir / Asbab exists on quranenc.com, Quran.com
#     or spa5k (quranenc "urdu_mokhtasar" returns empty; spa5k "ur-tafsir-maarif-ul-quran" is 404), so the
#     English editions are used until you add Urdu files to scripts/raw_urdu_json/.
#   - Tibyan / Mazhari / Zia have no online source at all: raw_urdu_json or WEB_SOURCES only.
#   - "app_fetches_online": True means the Android app reads this book live from the API (ScholarType cdn slug /
#     Quran.com id), so its text is NOT bundled — keeps the APK small. Only its row in tafsir_books is kept
#     (for the selector). A local scripts/raw_urdu_json file still gets bundled, since the API has no Urdu text.
TAFSIRS = {
    "mukhtasar": {"nameUrdu": "المختصر فی تفسیر القرآن", "sortOrder": 1,
                  "online": "en-tafsir-al-mukhtasar", "online_lang": "en", "app_fetches_online": True},
    "maarif":    {"nameUrdu": "معارف القرآن", "sortOrder": 2,
                  "online": "en-tafsir-maarif-ul-quran", "online_lang": "en", "app_fetches_online": True},
    "tanwir":    {"nameUrdu": "تنویر المقباس", "sortOrder": 3,
                  "online": "en-tafsir-ibn-abbas", "online_lang": "en", "app_fetches_online": True},
    "asbab":     {"nameUrdu": "اسباب النزول (واحدی)", "sortOrder": 4,
                  "online": "en-asbab-al-nuzul-by-al-wahidi", "online_lang": "en",
                  # spa5k mixes al-Qushayri's Sufi commentary into this edition — filtered out below
                  "contaminated_by": "en-al-qushairi-tafsir"},
    "tibyan":    {"nameUrdu": "تبیان القرآن", "sortOrder": 5, "online": None, "online_lang": "ur"},
    "mazhari":   {"nameUrdu": "تفسیر مظہری", "sortOrder": 6, "online": None, "online_lang": "ur"},
    "zia":       {"nameUrdu": "تفسیر ضیاء القرآن", "sortOrder": 7, "online": None, "online_lang": "ur"},
}

# Plug a web source in here when you have one, e.g.
#   "zia": {"url": "https://example.com/zia/{surah}", "ayah_selector": "div.ayah",
#           "number_attr": "data-ayah", "text_selector": "div.tafsir"},
WEB_SOURCES: dict[str, dict] = {}

AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
    89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
    12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
    30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]

SCHEMA = """
CREATE TABLE IF NOT EXISTS tafsir_books (
    tafsirId TEXT NOT NULL PRIMARY KEY,
    nameUrdu TEXT NOT NULL,
    language TEXT NOT NULL,
    sortOrder INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS tafsir_entries (
    tafsirId TEXT NOT NULL,
    surahNumber INTEGER NOT NULL,
    ayahNumber INTEGER NOT NULL,
    tafsirText TEXT NOT NULL,
    PRIMARY KEY (tafsirId, surahNumber, ayahNumber)
);
"""


def log(msg: str) -> None:
    print(msg, flush=True)


# ----------------------------------------------------------------------------------------------- helpers

def http_get_json(url: str, retries: int = 3):
    """GET JSON with retries. Returns None on 404 (edition has no file for that surah)."""
    for attempt in range(1, retries + 1):
        try:
            r = requests.get(url, headers=HEADERS, timeout=60)
            if r.status_code == 404:
                return None
            r.raise_for_status()
            return r.json()
        except (requests.RequestException, ValueError) as e:
            if attempt == retries:
                log(f"    ! giving up on {url}: {e}")
                return None
            time.sleep(2 * attempt)
        finally:
            time.sleep(REQUEST_DELAY_S)


def normalize_items(data) -> dict[int, str]:
    """Accepts [{"ayah","text"}], {"ayahs":[...]}, or {"1": "..."}; expands {"to": n} ranges."""
    if data is None:
        return {}
    items = data.get("ayahs") if isinstance(data, dict) and "ayahs" in data else data
    out: dict[int, str] = {}
    if isinstance(items, list):
        for it in items:
            try:
                a = int(it.get("ayah", it.get("aya")))
            except (TypeError, ValueError, AttributeError):
                continue
            text = str(it.get("text", it.get("translation", ""))).strip()
            if not text:
                continue
            to = int(it.get("to", a) or a)
            for n in range(a, max(a, to) + 1):
                out[n] = text if n == a else f"(آیات {a} تا {to} کی تفسیر یکجا)\n\n{text}"
    elif isinstance(items, dict):
        for k, v in items.items():
            if str(k).isdigit() and str(v).strip():
                out[int(k)] = str(v).strip()
    return out


def clean_text(text: str) -> str:
    text = re.sub(r"(?i)<br\s*/?>", "\n", text)
    text = re.sub(r"(?i)</p>", "\n\n", text)
    text = re.sub(r"<[^>]+>", "", text)
    text = text.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", '"').replace("&#39;", "'")
    text = re.sub(r"[ \t]+", " ", text)
    return re.sub(r"\n{3,}", "\n\n", text).strip()


def is_genuine_wahidi(surah: int, ayah: int, text: str, contaminant: dict[int, str]) -> bool:
    """al-Wahidi's entries open with the verse in parentheses then a [surah:ayah] reference."""
    if contaminant.get(ayah, "")[:150] == text[:150]:
        return False
    head = text[:900]
    return head.startswith("(") and re.search(rf"\[{surah}\s*:\s*\d+", head) is not None


# ----------------------------------------------------------------------------------------------- sources

def load_raw_urdu(tafsir_id: str, surah: int) -> dict[int, str]:
    f = RAW_URDU_DIR / tafsir_id / f"{surah}.json"
    if not f.is_file():
        return {}
    try:
        return normalize_items(json.loads(f.read_text(encoding="utf-8-sig")))
    except json.JSONDecodeError as e:
        log(f"    ! invalid JSON {f}: {e}")
        return {}


def fetch_online(tafsir_id: str, surah: int) -> dict[int, str]:
    cfg = TAFSIRS[tafsir_id]
    if not cfg["online"]:
        return {}
    ayahs = normalize_items(http_get_json(SPA5K_RAW.format(slug=cfg["online"], surah=surah)))
    if ayahs and cfg.get("contaminated_by"):
        bad = normalize_items(http_get_json(SPA5K_RAW.format(slug=cfg["contaminated_by"], surah=surah)))
        before = len(ayahs)
        ayahs = {a: t for a, t in ayahs.items() if is_genuine_wahidi(surah, a, t, bad)}
        if before != len(ayahs):
            log(f"    filtered {before - len(ayahs)} mislabeled entries")
    return ayahs


def scrape_web_tafsir(tafsir_id: str, surah_num: int, url: str, ayah_selector: str = "div.ayah",
                      number_attr: str = "data-ayah", text_selector: str | None = None) -> dict[int, str]:
    """Generic BeautifulSoup scraper. Each `ayah_selector` element is one ayah; its number comes from
    `number_attr` (or the element's position if missing); text from `text_selector` inside it (or itself)."""
    try:
        from bs4 import BeautifulSoup  # imported lazily: only needed when a web source is configured
    except ImportError:
        log("    ! beautifulsoup4 not installed: pip install -r scripts/requirements.txt")
        return {}
    try:
        r = requests.get(url, headers=HEADERS, timeout=60)
        r.raise_for_status()
    except requests.RequestException as e:
        log(f"    ! scrape failed {url}: {e}")
        return {}
    finally:
        time.sleep(REQUEST_DELAY_S)
    soup = BeautifulSoup(r.text, "html.parser")
    out: dict[int, str] = {}
    for idx, el in enumerate(soup.select(ayah_selector), start=1):
        raw_n = el.get(number_attr)
        n = int(raw_n) if raw_n and str(raw_n).isdigit() else idx
        node = el.select_one(text_selector) if text_selector else el
        text = node.get_text("\n", strip=True) if node else ""
        if text:
            out[n] = text
    log(f"    scraped {len(out)} ayahs for {tafsir_id} surah {surah_num}")
    return out


def collect(tafsir_id: str, surah: int) -> tuple[dict[int, str], str, str]:
    """Returns (ayah->text, language, source_label) using the first source that has data."""
    raw = load_raw_urdu(tafsir_id, surah)
    if raw:
        return raw, "ur", "raw_urdu_json"
    if TAFSIRS[tafsir_id].get("app_fetches_online"):
        return {}, TAFSIRS[tafsir_id]["online_lang"], "app-online"  # the app reads it live; don't bundle
    web = WEB_SOURCES.get(tafsir_id)
    if web:
        data = scrape_web_tafsir(tafsir_id, surah, web["url"].format(surah=surah),
                                 web.get("ayah_selector", "div.ayah"), web.get("number_attr", "data-ayah"),
                                 web.get("text_selector"))
        if data:
            return data, "ur", "web"
    online = fetch_online(tafsir_id, surah)
    return online, TAFSIRS[tafsir_id]["online_lang"], "online"


# ----------------------------------------------------------------------------------------------- database

def open_db() -> sqlite3.Connection:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.executescript(SCHEMA)
    conn.execute(f"PRAGMA user_version = {DB_VERSION}")  # Room compares this with @Database(version)
    return conn


def seed_books(conn: sqlite3.Connection, languages: dict[str, str]) -> None:
    for tid, cfg in TAFSIRS.items():
        conn.execute(
            "INSERT INTO tafsir_books (tafsirId, nameUrdu, language, sortOrder) VALUES (?,?,?,?) "
            "ON CONFLICT(tafsirId) DO UPDATE SET nameUrdu=excluded.nameUrdu, "
            "language=excluded.language, sortOrder=excluded.sortOrder",
            (tid, cfg["nameUrdu"], languages.get(tid, cfg["online_lang"]), cfg["sortOrder"]),
        )
    conn.commit()


def stored_language(conn: sqlite3.Connection, tafsir_id: str) -> str | None:
    row = conn.execute("SELECT language FROM tafsir_books WHERE tafsirId=?", (tafsir_id,)).fetchone()
    return row[0] if row else None


def surah_done(conn: sqlite3.Connection, tafsir_id: str, surah: int) -> bool:
    return conn.execute("SELECT 1 FROM tafsir_entries WHERE tafsirId=? AND surahNumber=? LIMIT 1",
                        (tafsir_id, surah)).fetchone() is not None


def write_surah(conn, tafsir_id: str, surah: int, ayahs: dict[int, str]) -> int:
    max_ayah = AYAH_COUNTS[surah - 1]
    rows = [(tafsir_id, surah, a, clean_text(t)) for a, t in sorted(ayahs.items()) if 1 <= a <= max_ayah]
    rows = [r for r in rows if r[3]]
    conn.execute("DELETE FROM tafsir_entries WHERE tafsirId=? AND surahNumber=?", (tafsir_id, surah))
    conn.executemany("INSERT INTO tafsir_entries (tafsirId, surahNumber, ayahNumber, tafsirText) "
                     "VALUES (?,?,?,?)", rows)
    conn.commit()
    out = OUTPUT_JSON_DIR / tafsir_id / f"{surah}.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps([{"ayah": r[2], "text": r[3]} for r in rows], ensure_ascii=False, indent=1),
                   encoding="utf-8")
    return len(rows)


# ----------------------------------------------------------------------------------------------- main

def main() -> int:
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    g = p.add_mutually_exclusive_group(required=True)
    g.add_argument("--surah", type=int, choices=range(1, 115), metavar="1-114")
    g.add_argument("--all", action="store_true")
    p.add_argument("--only", nargs="+", choices=list(TAFSIRS), help="limit to these tafsirIds")
    p.add_argument("--force", action="store_true", help="re-fetch surahs already in the DB")
    args = p.parse_args()

    surahs = [args.surah] if args.surah else list(range(1, 115))
    ids = args.only or list(TAFSIRS)
    conn = open_db()
    languages = {tid: stored_language(conn, tid) or TAFSIRS[tid]["online_lang"] for tid in TAFSIRS}
    seed_books(conn, languages)

    for tid in ids:
        total, sources = 0, set()
        log(f"== {tid} ({TAFSIRS[tid]['nameUrdu']})")
        if TAFSIRS[tid].get("app_fetches_online") and not any((RAW_URDU_DIR / tid).glob("*.json")):
            # Remove any previously bundled English copy: the app now reads this book online
            n = conn.execute("DELETE FROM tafsir_entries WHERE tafsirId=?", (tid,)).rowcount
            conn.commit()
            log(f"  online in app — not bundled" + (f" (removed {n} old rows)" if n else ""))
            languages[tid] = TAFSIRS[tid]["online_lang"]
            continue
        for s in surahs:
            if not args.force and surah_done(conn, tid, s):
                continue
            ayahs, lang, src = collect(tid, s)
            if not ayahs:
                continue
            n = write_surah(conn, tid, s, ayahs)
            total += n
            sources.add(src)
            languages[tid] = lang
            log(f"  surah {s:3d}: {n:3d} ayahs  [{src}, {lang}]")
        if total == 0 and not TAFSIRS[tid]["online"]:
            log(f"  (no data: add scripts/raw_urdu_json/{tid}/<surah>.json or a WEB_SOURCES entry)")
    seed_books(conn, languages)  # record the real language actually stored

    counts = conn.execute("SELECT tafsirId, COUNT(*) FROM tafsir_entries GROUP BY tafsirId").fetchall()
    conn.execute("VACUUM")
    conn.close()
    log("\nDB: " + str(DB_PATH))
    for tid in TAFSIRS:
        log(f"  {tid:10s} {dict(counts).get(tid, 0):5d} rows  language={languages[tid]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
