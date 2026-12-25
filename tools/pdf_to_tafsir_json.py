#!/usr/bin/env python3
"""PDF tafsir -> one JSON file per surah, in the format the app and build_tafsir_db.py read.

Kisi bhi tafseer ki PDF (Urdu, Arabic ya English) parh kar har surah ki alag JSON file banata hai:

    <out>/1.json ... <out>/114.json
    {"scholar": "zia", "language": "ur", "surah": 2, "source": "...", "pages": [15, 120],
     "intro": "surah ka muqaddama (agar ho)",
     "ayahs": [{"ayah": 1, "text": "..."}, {"ayah": 2, "to": 5, "text": "..."}]}

Har surah POORI hoti hai: har ayat (1 se aakhri tak) kisi na kisi item mein aati hai. Jahan kitaab ne kai
aayaat ki tafseer ek saath likhi ho, wahan "to" lagta hai. scripts/raw_urdu_json/_report_<scholar>.json batata hai kahan check karna hai.

Install (ek dafa):
    pip install pdfplumber                  # zaroori
    pip install pytesseract                 # sirf scanned (tasveer wali) PDF ke liye
    + Tesseract OCR program, Urdu/Arabic language data ke saath (urd, ara)

Misaalein:
    # 1) Pehle dekhein PDF ka text kaisa nikalta hai (har page ki .txt file banti hai)
    python tools/pdf_to_tafsir_json.py zia_jild1.pdf --scholar zia --inspect

    # 2) Poori kitaab (kai jildein ek saath, tarteeb se)
    python tools/pdf_to_tafsir_json.py zia_jild1.pdf zia_jild2.pdf --scholar zia \\
        --source "Tafsir Zia-ul-Quran, Zia-ul-Quran Publications, Lahore"

    # 3) Scanned PDF: OCR ke saath
    python tools/pdf_to_tafsir_json.py mazhari.pdf --scholar mazhari --ocr force

    # 4) Surah headings na pakdi jayein to khud batayein ke surah kis page se shuru hai
    python tools/pdf_to_tafsir_json.py tibyan.pdf --scholar tibyan --surah-pages "1:5,2:9,3:140"

Default output: scripts/raw_urdu_json/<scholar>/  (yahi build_tafsir_db.py parhta hai)
--format assets: app/src/main/assets/tafsir/<scholar>/<lang>/  (validate_tafsir_json.py wala format)
Phir:            python scripts/build_tafsir_db.py --all --only <scholar> --force
"""
from __future__ import annotations

import argparse
import difflib
import json
import re
import statistics
import sys
import unicodedata
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import gemini_ocr  # noqa: E402
import ocr_engines  # noqa: E402

ROOT = Path(__file__).resolve().parent.parent
# OCR cache, reports and inspect pages always live here (never inside app/src/main/assets -> not in the APK)
WORK_DIR = ROOT / "scripts" / "raw_urdu_json"

# Ayah count per surah (1..114), same table as build_tafsir_db.py / validate_tafsir_json.py
AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
    112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
    89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
    12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
    30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]

# Surah names: main Arabic name first, then other names used in Urdu books (all optional matches)
SURAH_NAMES = [
    ["الفاتحة", "فاتحة الكتاب"], ["البقرة"], ["آل عمران"], ["النساء"], ["المائدة"], ["الأنعام"],
    ["الأعراف"], ["الأنفال"], ["التوبة", "براءة"], ["يونس"], ["هود"], ["يوسف"], ["الرعد"],
    ["إبراهيم"], ["الحجر"], ["النحل"], ["الإسراء", "بني إسرائيل"], ["الكهف"], ["مريم"], ["طه"],
    ["الأنبياء"], ["الحج"], ["المؤمنون"], ["النور"], ["الفرقان"], ["الشعراء"], ["النمل"],
    ["القصص"], ["العنكبوت"], ["الروم"], ["لقمان"], ["السجدة", "الم السجدة"], ["الأحزاب"], ["سبأ"],
    ["فاطر", "الملائكة"], ["يس"], ["الصافات"], ["ص"], ["الزمر"], ["غافر", "المؤمن"],
    ["فصلت", "حم السجدة"], ["الشورى"], ["الزخرف"], ["الدخان"], ["الجاثية"], ["الأحقاف"],
    ["محمد", "القتال"], ["الفتح"], ["الحجرات"], ["ق"], ["الذاريات"], ["الطور"], ["النجم"],
    ["القمر"], ["الرحمن"], ["الواقعة"], ["الحديد"], ["المجادلة"], ["الحشر"], ["الممتحنة"],
    ["الصف"], ["الجمعة"], ["المنافقون"], ["التغابن"], ["الطلاق"], ["التحريم"], ["الملك", "تبارك"],
    ["القلم", "ن"], ["الحاقة"], ["المعارج"], ["نوح"], ["الجن"], ["المزمل"], ["المدثر"],
    ["القيامة"], ["الإنسان", "الدهر"], ["المرسلات"], ["النبأ", "عم"], ["النازعات"], ["عبس"],
    ["التكوير"], ["الانفطار"], ["المطففين", "التطفيف"], ["الانشقاق"], ["البروج"], ["الطارق"],
    ["الأعلى"], ["الغاشية"], ["الفجر"], ["البلد"], ["الشمس"], ["الليل"], ["الضحى"],
    ["الشرح", "الانشراح", "ألم نشرح"], ["التين"], ["العلق", "اقرأ"], ["القدر"], ["البينة"],
    ["الزلزلة", "الزلزال"], ["العاديات"], ["القارعة"], ["التكاثر"], ["العصر"], ["الهمزة"],
    ["الفيل"], ["قريش"], ["الماعون"], ["الكوثر"], ["الكافرون"], ["النصر"], ["المسد", "اللهب", "تبت"],
    ["الإخلاص", "التوحيد"], ["الفلق"], ["الناس"],
]
assert len(SURAH_NAMES) == 114 and len(AYAH_COUNTS) == 114

# ----------------------------------------------------------------------------------------------
# Text helpers
# ----------------------------------------------------------------------------------------------
DIGITS = str.maketrans("٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹", "01234567890123456789")
HARAKAT = re.compile(r"[ؐ-ًؚ-ٰٟۖ-ۭ]")
RTL_RANGES = ((0x0590, 0x08FF), (0xFB1D, 0xFDFF), (0xFE70, 0xFEFF))
MIRROR = str.maketrans("()[]{}«»﴾﴿", ")(][}{»«﴿﴾")
COMMON_WORDS = [" اور ", " کے ", " کی ", " میں ", " ہے ", " سے ", " کو ", " نے ", " کا ", " یہ ",
                " اللہ ", " الله ", " من ", " في ", " على ", " the ", " and ", " of "]


def is_rtl(ch: str) -> bool:
    """True if the (possibly multi-letter ligature) glyph text is right-to-left script."""
    return any(any(a <= ord(c) <= b for a, b in RTL_RANGES) for c in ch)


def is_ltr_strong(ch: str) -> bool:
    return any((c.isascii() and c.isalnum()) or c in "٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹" for c in ch)


def fix_presentation_forms(s: str) -> str:
    """PDF glyph shapes (FB50-FDCF, FE70-FEFF) -> normal letters. Keeps ﷺ ﷲ (FDF0-FDFF) and ﴾﴿."""
    out = []
    for ch in s:
        o = ord(ch)
        if 0xFB50 <= o <= 0xFDCF or 0xFE70 <= o <= 0xFEFF:
            out.append(unicodedata.normalize("NFKC", ch))
        else:
            out.append(ch)
    return "".join(out)


def canon(s: str) -> str:
    """Name-matching form: no harakat/tatweel/spaces, one shape per letter."""
    s = fix_presentation_forms(s)
    s = HARAKAT.sub("", s).replace("ـ", "")
    for a, b in (("يىیې", "ي"), ("كک", "ك"), ("ةۃهہھۂ", "ه"), ("أإآٱ", "ا"), ("ؤ", "و"), ("ئ", "ي")):
        s = re.sub(f"[{a}]", b, s)
    return re.sub(r"[^\w]", "", s)


def word_score(text: str) -> int:
    t = f" {text} "
    return sum(t.count(w) for w in COMMON_WORDS)


URDU_ONLY = set("ٹڈڑںےۓہھگپچژکیۂۃ۔")
ARABIC_LETTERS = re.compile(r"[\u0621-\u064A\u0671-\u06D3]")


def is_quran_line(text: str, thr: float) -> bool:
    """Quran (Arabic) text line vs Urdu/English commentary line."""
    if harakat_ratio(text) >= thr:
        return True
    ar = len(ARABIC_LETTERS.findall(text))
    ur = sum(1 for c in text if c in URDU_ONLY)
    return ar >= 8 and ur <= 0.02 * ar


def harakat_ratio(text: str) -> float:
    letters = sum(1 for c in text if c.isalpha())
    return len(HARAKAT.findall(text)) / letters if letters else 0.0


# ----------------------------------------------------------------------------------------------
# PDF -> lines (with RTL fix)
# ----------------------------------------------------------------------------------------------
def chars_to_line(chars, rtl: bool) -> str:
    """Build one line of text from pdfplumber chars. For RTL lines the visual order is turned into
    reading order, then runs of digits / Latin (which read left-to-right) are turned back."""
    if not chars:
        return ""
    size = statistics.median(c.get("size", 10) or 10 for c in chars)
    # Some PDF fonts map one glyph to "letter+haraka" (e.g. "دُ") and reuse it in plain Urdu words.
    # In an Urdu commentary line (Urdu-only letters, few real harakat) drop such glued harakat.
    urdu = sum(1 for c in chars for ch in c["text"] if ch in URDU_ONLY)
    loose = sum(1 for c in chars if len(c["text"]) == 1 and HARAKAT.match(c["text"]))
    if urdu >= 3 and loose < 0.05 * len(chars):
        chars = [dict(c, text=HARAKAT.sub("", c["text"]) or c["text"]) if len(c["text"]) > 1 else c for c in chars]
    seq = sorted(chars, key=lambda c: -c["x0"]) if rtl else sorted(chars, key=lambda c: c["x0"])
    out, prev = [], None
    for c in seq:
        if prev is not None:
            gap = (prev["x0"] - c["x1"]) if rtl else (c["x0"] - prev["x1"])
            if gap > 0.22 * size and out and out[-1] != " " and c["text"] != " ":
                out.append(" ")
        out.append(c["text"])
        prev = c
    s = "".join(out)
    if rtl:
        # reverse back every left-to-right run (numbers like 255, English words, 2:255)
        def flip(m):
            return m.group(0)[::-1]
        s = re.sub(r"[0-9A-Za-z٠-٩۰-۹](?:[0-9A-Za-z٠-٩۰-۹.,:/\-]*[0-9A-Za-z٠-٩۰-۹])?", flip, s)
        if re.search(r"\)[^()]*\(", s) and not re.search(r"\([^()]*\)", s):
            s = s.translate(MIRROR)
    return re.sub(r"[ \t]+", " ", fix_presentation_forms(s)).strip()


def page_lines_text(page, columns: int, crop_top: float, crop_bottom: float):
    """Return list of (line_text, top, size) for a text PDF page, best of two reading orders."""
    h, w = page.height, page.width
    chars = [c for c in page.chars
             if c.get("text") and c["top"] >= crop_top * h and c["bottom"] <= (1 - crop_bottom) * h
             # zero-width ASCII = harakat glyphs the PDF font never mapped to Unicode (junk like ? : = $)
             and not (c["x1"] - c["x0"] < 0.05 and c["text"].isascii())]
    if not chars:
        return [], 0
    rtl_count = sum(1 for c in chars if is_rtl(c["text"]))
    page_rtl = rtl_count >= 0.3 * len(chars)

    # columns: right column first for RTL books
    if columns == 2:
        mid = w / 2
        right = [c for c in chars if c["x0"] >= mid]
        left = [c for c in chars if c["x0"] < mid]
        groups = [right, left] if page_rtl else [left, right]
    else:
        groups = [chars]

    def build(order_visual: bool):
        result = []
        for grp in groups:
            if not grp:
                continue
            sizes = [c.get("size", 10) or 10 for c in grp]
            tol = 0.45 * statistics.median(sizes)
            rows: list[list[dict]] = []
            for c in sorted(grp, key=lambda c: (round(c["top"], 1), c["x0"])):
                if rows and abs(rows[-1][0]["top"] - c["top"]) <= tol:
                    rows[-1].append(c)
                else:
                    rows.append([c])
            for r in rows:
                line_rtl = sum(1 for c in r if is_rtl(c["text"])) >= sum(1 for c in r if is_ltr_strong(c["text"]))
                if order_visual:
                    text = chars_to_line(r, line_rtl)
                else:  # stream order as stored in the PDF
                    text = fix_presentation_forms("".join(c["text"] for c in sorted(r, key=lambda c: c.get("_i", 0))))
                    text = re.sub(r"[ \t]+", " ", text).strip()
                if text:
                    result.append((text, r[0]["top"], statistics.median(c.get("size", 10) or 10 for c in r)))
        return result

    for i, c in enumerate(page.chars):
        c["_i"] = i
    a = build(True)
    if not page_rtl:
        return drop_footnotes(a, h), len(chars)
    b = build(False)
    sa, sb = word_score(" ".join(t for t, _, _ in a)), word_score(" ".join(t for t, _, _ in b))
    return drop_footnotes(b if sb > sa else a, h), len(chars)


def drop_footnotes(lines, page_h: float):
    """Hashiya (footnotes): small-font lines in the lower part of the page. Not tafsir text, so dropped
    unless --keep-footnotes is given."""
    if not lines or (args_global and args_global.keep_footnotes):
        return lines
    body = statistics.median(sz for _, _, sz in lines)
    out = []
    for t, top, sz in lines:
        if top > 0.5 * page_h and sz < 0.85 * body:
            continue
        if re.fullmatch(r"[\s_\-–—─━]{5,}", t):  # footnote separator line
            continue
        out.append((t, top, sz))
    return out


def looks_garbled(lines, lang: str) -> bool:
    text = " ".join(t for t, _, _ in lines)
    letters = [c for c in text if c.isalpha()]
    if len(letters) < 30:
        return True
    if lang in ("ur", "ar"):
        rtl = sum(1 for c in letters if is_rtl(c))
        return rtl / len(letters) < 0.5 or word_score(text) == 0
    return False


def ocr_ready(lang: str) -> bool:
    try:
        import pytesseract
        have = set(pytesseract.get_languages(config=""))
    except Exception:  # noqa: BLE001  (module or tesseract program missing)
        return False
    return all(l in have for l in lang.split("+"))


def ocr_page(page, lang: str, dpi: int):
    try:
        import pytesseract
    except ImportError:
        sys.exit("OCR ke liye: pip install pytesseract  (aur Tesseract program, 'urd'/'ara' data ke saath)")
    img = page.to_image(resolution=dpi).original
    text = pytesseract.image_to_string(img, lang=lang, config="--psm 6")
    lines = [re.sub(r"[ \t]+", " ", fix_presentation_forms(l)).strip() for l in text.splitlines()]
    out, y = [], 0.0
    for l in lines:
        y += 1
        if l:
            out.append((l, y, 1.0))
        else:
            out.append(("", y, 1.0))  # empty = paragraph break
    return out


# ----------------------------------------------------------------------------------------------
# Header / footer removal and paragraphs
# ----------------------------------------------------------------------------------------------
def strip_repeating(pages_lines):
    """Drop lines that repeat at the top/bottom of many pages (book name, jild, page numbers)."""
    key = lambda t: re.sub(r"\d+", "#", t.translate(DIGITS)).strip()
    edge = Counter()
    for lines in pages_lines:
        texts = [t for t, _, _ in lines if t]
        for t in set(texts[:2] + texts[-2:]):
            edge[key(t)] += 1
    n = max(1, len(pages_lines))
    bad = {k for k, v in edge.items() if v >= max(3, 0.25 * n)}
    cleaned = []
    for lines in pages_lines:
        texts = [t for t, _, _ in lines if t]
        keep = []
        for i, (t, top, size) in enumerate(lines):
            at_edge = t and (t in texts[:2] or t in texts[-2:])
            if at_edge and (key(t) in bad or re.fullmatch(r"[\s\-–—#\d()]+", t.translate(DIGITS) or "")):
                continue
            keep.append((t, top, size))
        cleaned.append(keep)
    return cleaned


def to_paragraph_lines(lines):
    """Insert '' (paragraph break) where the vertical gap is clearly larger than normal."""
    if not lines:
        return []
    gaps = [b[1] - a[1] for a, b in zip(lines, lines[1:]) if a[0] and b[0] and b[1] > a[1]]
    normal = statistics.median(gaps) if gaps else 0
    out = [lines[0][0]]
    for a, b in zip(lines, lines[1:]):
        if normal and b[1] - a[1] > 1.6 * normal:
            out.append("")
        out.append(b[0])
    return out


# ----------------------------------------------------------------------------------------------
# Surah and ayah detection
# ----------------------------------------------------------------------------------------------
SURAH_WORD = re.compile(r"(سور[ةۃهہۂ]|سورت|surah|sūrah|sura\b)", re.I)
NAME_INDEX = []  # (canon_name, surah_no) longest first
for i, names in enumerate(SURAH_NAMES, start=1):
    for nm in names:
        c = canon(nm)
        NAME_INDEX.append((c, i))
        if c.startswith("ال") and len(c) > 3:
            NAME_INDEX.append((c[2:], i))
NAME_INDEX.sort(key=lambda x: -len(x[0]))

# English transliterations ("Surah Al-Baqarah", "Surah Yaseen"): compared without vowels so spellings vary
EN_NAMES = """Fatihah Baqarah Imran Nisa Maidah Anam Araf Anfal Tawbah Yunus Hud Yusuf Rad Ibrahim Hijr Nahl Isra Kahf Maryam Taha Anbiya Hajj Muminun Nur Furqan Shuara Naml Qasas Ankabut Rum Luqman Sajdah Ahzab Saba Fatir Yasin Saffat Sad Zumar Ghafir Fussilat Shura Zukhruf Dukhan Jathiyah Ahqaf Muhammad Fath Hujurat Qaf Dhariyat Tur Najm Qamar Rahman Waqiah Hadid Mujadilah Hashr Mumtahanah Saff Jumuah Munafiqun Taghabun Talaq Tahrim Mulk Qalam Haqqah Maarij Nuh Jinn Muzzammil Muddaththir Qiyamah Insan Mursalat Naba Naziat Abasa Takwir Infitar Mutaffifin Inshiqaq Buruj Tariq Ala Ghashiyah Fajr Balad Shams Layl Duha Sharh Tin Alaq Qadr Bayyinah Zalzalah Adiyat Qariah Takathur Asr Humazah Fil Quraysh Maun Kawthar Kafirun Nasr Masad Ikhlas Falaq Nas""".split()


def en_key(s: str) -> str:
    s = re.sub(r"[^a-z]", "", s.lower())
    s = re.sub(r"^(al|an|ar|as|at|az|ad|ash|adh)(?=[a-z]{3})", "", s)
    for x, y in (("ee", "i"), ("oo", "u"), ("ou", "u"), ("aa", "a"), ("ii", "i"), ("uu", "u"), ("ie", "i")):
        s = s.replace(x, y)
    s = re.sub(r"(.)\1+", r"\1", s)
    return re.sub(r"(ah|h|a)$", "", s) or s


EN_INDEX = {en_key(n): i for i, n in enumerate(EN_NAMES, start=1)}


DEFAULT_AYAH_PATTERNS = [
    r"[﴾﴿]\s*(\d{1,3})\s*[﴾﴿]",                     # ﴿٥﴾
    r"۝\s*(\d{1,3})",                                # ۝٥
    r"(\d{1,3})\s*۝",                                # ٥۝
    r"^\s*(?:آیت|آیات|آيت|آية|آیہ)\s*(?:نمبر|نمبرز)?\s*[:：]?\s*(\d{1,3})(?:\s*(?:تا|سے|الی|-|–)\s*(\d{1,3}))?",
]
PAREN_PATTERN = r"\(\s*(\d{1,3})\s*\)"

# Short heading lines that start book matter which is NOT tafsir (index, contents, bibliography, ads...).
# After one of these, nothing is read until the next surah heading or the next ayah of the same surah.
EXTRA_HEADINGS = re.compile(
    r"^\W*(فہرست|فهرست|فہرستِ|مضامین|اشاریہ|اشاريه|کتابیات|مآخذ|مراجع|ماخذ|حوالہ جات|تقریظ|تقاریظ|"
    r"مقدمہ|مقدمة|مقدمه|پیش لفظ|پیش\s*لفظ|عرض ناشر|عرضِ ناشر|عرض مؤلف|دیباچہ|انتساب|تعارف مصنف|"
    r"حالات مصنف|اغلاط نامہ|صحت نامہ|ضمیمہ|اشتہار|ہماری دیگر|دیگر مطبوعات|جملہ حقوق|"
    r"contents|table of contents|index|bibliography|references|preface|foreword|introduction to the book|"
    r"about the author|publisher|copyright|appendix|glossary)\b",
    re.I)


def is_extra_heading(line: str) -> bool:
    return len(line.split()) <= 6 and bool(EXTRA_HEADINGS.search(line))


def detect_surah_heading(line: str, current: int, max_jump: int) -> int | None:
    if len(line.split()) > 12 or not SURAH_WORD.search(line):
        return None
    m = re.search(r"\b(\d{1,3})\b", line.translate(DIGITS))
    c = canon(SURAH_WORD.sub(" ", line))
    found = None
    for name, num in NAME_INDEX:
        if len(name) >= 2 and name in c:
            found = num
            break
    if found is None:
        rest = SURAH_WORD.split(line, maxsplit=1)[-1]
        words = re.findall(r"[A-Za-z][A-Za-z'\-]*", rest)
        for k in range(min(3, len(words)), 0, -1):  # "Al-Ikhlas", "Ya Sin", "Al Baqarah"
            key = en_key("".join(words[:k]))
            close = difflib.get_close_matches(key, EN_INDEX, n=1, cutoff=0.8)
            if close:
                found = EN_INDEX[close[0]]
                break
    if found is None and m and 1 <= int(m.group(1)) <= 114 and (
            re.search(r"(نمبر|no\.?|#)", line, re.I) or len(line.split()) <= 3):
        found = int(m.group(1))
    if found is None:
        return None
    if current == 0 or current < found <= current + max_jump:
        return found
    return None


def find_markers(line: str, patterns, ayah_max: int):
    """Return list of (start, end) ayah numbers found in a line, in reading order."""
    t = line.translate(DIGITS)
    hits = []
    for p in patterns:
        for m in re.finditer(p, t):
            a = int(m.group(1))
            b = int(m.group(2)) if m.lastindex and m.lastindex >= 2 and m.group(2) else a
            if 1 <= a <= ayah_max and a <= b <= ayah_max:
                hits.append((m.start(), a, b))
    hits.sort()
    return [(a, b) for _, a, b in hits]


# ----------------------------------------------------------------------------------------------
# Main segmentation
# ----------------------------------------------------------------------------------------------
class Surah:
    """Collects one surah's text. Each segment = a block of Quran ayaat (with their markers) followed by
    the scholar's commentary on them, exactly how tafsir books are laid out."""

    def __init__(self, number: int, page: int):
        self.number = number
        self.pages = [page, page]
        self.intro: list[str] = []
        self.segments: list[dict] = []   # {"ayah": a, "to": b, "lines": [...], "page": p}
        self.markers = 0
        self.missing: list[int] = []     # pages inside this surah that could not be read
        self.tail = 0                    # index in current lines where the trailing Quran-only block starts

    def lines(self):
        return self.segments[-1]["lines"] if self.segments else self.intro

    def add_line(self, line: str, page: int, quran: bool):
        self.pages[1] = page
        ls = self.lines()
        ls.append(line)
        if line and not quran:
            self.tail = len(ls)          # commentary line -> Quran block (if any) starts after it

    def add_marker(self, a: int, b: int, page: int, thr: float, min_chars: int):
        """Ayah marker found on the line that is being added next."""
        self.markers += 1
        ls = self.lines()
        has_commentary = commentary_len(ls[: self.tail], thr) >= min_chars
        if self.segments and not has_commentary:
            self.segments[-1]["to"] = max(self.segments[-1]["to"], b)   # same Quran block: 1-5 together
            return
        moved = ls[self.tail:]           # the Quran lines right before this marker belong to the new block
        del ls[self.tail:]
        self.segments.append({"ayah": a, "to": b, "lines": moved, "page": page})
        self.tail = 0


def segment(all_pages, args, pdf_starts=frozenset()):
    """all_pages: list of (page_no, [lines incl. '' breaks]). Returns dict surah_no -> Surah, warnings.

    Only tafsir is kept: text before the first surah, contents/index/bibliography/muqaddama pages and
    the front matter of every new jild are skipped ("paused") until a surah heading or the next ayah
    of the running surah shows up."""
    patterns = list(args.ayah_regex or DEFAULT_AYAH_PATTERNS)
    if args.paren_markers:
        patterns.append(PAREN_PATTERN)
    forced = {}
    if args.surah_pages:
        for part in args.surah_pages.split(","):
            sn, pg = part.split(":")
            forced[int(pg)] = int(sn)
    thr, mc = args.quran_harakat, args.min_chars
    surahs: dict[int, Surah] = {}
    warnings = []
    skipped = Counter()
    cur: Surah | None = None
    cur_ayah = 0
    paused = False
    if args.start_surah:
        cur = surahs.setdefault(args.start_surah, Surah(args.start_surah, all_pages[0][0] if all_pages else 1))

    def new_surah(n, page_no):
        nonlocal cur, cur_ayah, paused
        if cur and not cur.segments and not cur.markers:
            # heading without any ayah after it = a line from the contents (fehrist) page: forget it
            surahs.pop(cur.number, None)
        cur = surahs.setdefault(n, Surah(n, page_no))
        cur_ayah = 0
        paused = False

    for page_no, lines in all_pages:
        if page_no in pdf_starts and page_no != (all_pages[0][0] if all_pages else 0):
            paused = True            # new jild: its title / fehrist / muqaddama pages are skipped
        if page_no in forced:
            new_surah(forced[page_no], page_no)
        for line in lines:
            if not line:
                if cur and not paused:
                    cur.add_line("", page_no, True)
                continue
            if not forced or args.detect_with_pages:
                # forward only; but while the current "surah" has no ayah yet it may be a fehrist line
                empty = cur is not None and not cur.markers
                n = detect_surah_heading(line, 0 if (cur is None or empty) else cur.number,
                                         114 if (cur is None or empty) else args.max_surah_jump)
                if n and (cur is None or n != cur.number or empty):
                    new_surah(n, page_no)
                    cur.add_line(line, page_no, False)
                    continue
            if is_extra_heading(line) and not (cur and not cur.markers and not paused
                                               and not re.search(r"فہرست|فهرست|index|contents", line, re.I)):
                # (a "muqaddama" right after a surah heading is that surah's own introduction: kept)
                paused = True
                skipped[line[:40]] += 1
                continue
            if cur is None:
                continue  # text before the first surah (title, fehrist, muqaddama)
            ayah_max = AYAH_COUNTS[cur.number - 1]
            accepted = []
            for a, b in find_markers(line, patterns, ayah_max):
                if a <= cur_ayah or a > cur_ayah + args.max_ayah_jump:
                    continue  # cross-reference ("dekhiye ayat 2") or misread number, not a new ayah
                if paused and a != cur_ayah + 1 and cur_ayah:
                    continue
                accepted.append((a, b))
                cur_ayah = b
            if paused:
                if not accepted:
                    continue
                paused = False   # the same surah continues (e.g. jild 2 starts in the middle of Baqarah)
            quran = bool(accepted) or is_quran_line(line, thr)
            for a, b in accepted:
                cur.add_marker(a, b, page_no, thr, mc)
            cur.add_line(line, page_no, quran)
    for n in [n for n, s in surahs.items() if not s.markers]:
        if not args.keep_unmarked:
            warnings.append(f"surah {n}: heading mili (page {surahs[n].pages[0]}) lekin koi ayat number nahi; "
                            f"chhod di (rakhni ho to --keep-unmarked)")
            surahs.pop(n)
    if skipped:
        warnings.append("yeh hisse tafseer nahi samajh kar chhore: " + ", ".join(list(skipped)[:12]))
    return surahs, warnings


SENTENCE_END = tuple("۔.!?؟:)]»\"'﴾﴿ـ")


def open_sentence(lines) -> bool:
    """True when the last paragraph in `lines` stops in the middle of a sentence."""
    last = next((l for l in reversed(lines) if l), "")
    return bool(last) and not last.rstrip().endswith(SENTENCE_END)


def segment_structured(pages, args):
    """Gemini OCR pages -> dict surah_no -> Surah (same objects segment() makes)."""
    surahs: dict[int, Surah] = {}
    warnings = []
    cur: Surah | None = None
    cur_ayah = 0
    skipped = Counter()

    def start(n, page_no):
        nonlocal cur, cur_ayah
        cur = surahs.setdefault(n, Surah(n, page_no))
        cur_ayah = 0
        if pending_missing:
            cur.missing.extend(pending_missing)
            pending_missing.clear()

    pending_missing: list[int] = []
    for page_no, data, _first in pages:
        kind = data.get("page_type")
        if kind == "_missing":
            # unknown content: it may belong to the running surah or start the next one -> mark both
            label = data.get("_label", f"safha {page_no}")
            if cur:
                cur.missing.append(label)
            pending_missing.append(label)
            continue
        if kind != "tafsir":
            skipped[kind] += 1
            continue
        if pending_missing and cur and data.get("blocks") and not any(
                b.get("type") == "surah_start" for b in data.get("blocks", [])):
            pending_missing.clear()          # the running surah simply continued over the missing page
        rs = data.get("running_surah")
        if isinstance(rs, int) and 1 <= rs <= 114 and (cur is None or (rs > cur.number and cur.markers)):
            if not any(b.get("type") == "surah_start" for b in data.get("blocks", [])):
                start(rs, page_no)          # heading missed (or book starts mid-surah): trust the header
        for b in data.get("blocks", []):
            t = b.get("type")
            if t == "surah_start":
                n = b.get("surah")
                if isinstance(n, int) and 1 <= n <= 114 and (cur is None or n > cur.number):
                    start(n, page_no)
                continue
            if cur is None:
                continue
            cur.pages[1] = page_no
            if t == "ayat":
                a, z = b.get("from"), b.get("to") or b.get("from")
                n_max = AYAH_COUNTS[cur.number - 1]
                if not isinstance(a, int) or not isinstance(z, int):
                    continue
                z = max(a, min(z, n_max))
                if a <= cur_ayah or a > n_max or a > cur_ayah + args.max_ayah_jump:
                    if z > cur_ayah and a <= cur_ayah:  # overlapping block: only extend
                        if cur.segments:
                            cur.segments[-1]["to"] = z
                            cur_ayah = z
                    continue
                cur.markers += z - a + 1
                if cur.segments and not any(l for l in cur.segments[-1]["lines"]):
                    cur.segments[-1]["to"] = z     # two ayat boxes with no tafsir between: one group
                else:
                    cur.segments.append({"ayah": a, "to": z, "lines": [], "page": page_no})
                cur_ayah = z
            elif t == "tafsir":
                text = (b.get("text") or "").strip()
                if not text:
                    continue
                paras = [p.strip() for p in text.split("\n\n") if p.strip()]
                target = cur.intro
                if cur.segments:
                    target = cur.segments[-1]["lines"]
                    if not any(cur.segments[-1]["lines"]):
                        prev = cur.segments[-2]["lines"] if len(cur.segments) > 1 else cur.intro
                        # Commentary right after a new ayat box that still belongs to the earlier ayat:
                        # Gemini says so, or the earlier text stopped in the middle of a sentence
                        # (books like Zia-ul-Quran put the Quran box on top of every page and let the
                        # previous note run on below it).
                        if b.get("earlier_ayat") or open_sentence(prev):
                            target = prev
                for k, p in enumerate(paras):
                    if k == 0 and open_sentence(target):
                        target[-1] = target[-1].rstrip() + " " + p      # same sentence across a page break
                        continue
                    if target and target[-1] != "":
                        target.append("")
                    target.append(p)
    for n in [n for n, s in surahs.items() if not s.markers]:
        warnings.append(f"surah {n}: koi ayat block nahi mila; chhod di")
        surahs.pop(n)
    if skipped:
        warnings.append("tafseer ke ilawa safhe chhore: " + ", ".join(f"{k} {v}" for k, v in skipped.items()))
    return surahs, warnings


def join_lines(lines) -> str:
    paras, buf = [], []
    for l in lines:
        if l == "":
            if buf:
                paras.append(" ".join(buf))
                buf = []
        else:
            buf.append(l)
    if buf:
        paras.append(" ".join(buf))
    return "\n\n".join(p.strip() for p in paras if p.strip())


def commentary_len(lines, thr: float) -> int:
    """Length of text that is NOT Quran text."""
    return sum(len(l) for l in lines if l and not is_quran_line(l, thr))


def build_items(s: Surah, warnings):
    """Make the ayahs list so that every ayah 1..N is covered."""
    n_max = AYAH_COUNTS[s.number - 1]
    merged = [dict(g) for g in s.segments]
    if not merged:
        text = join_lines(s.intro)
        if text:
            warnings.append(f"surah {s.number}: ayat marker nahi mile; poora matn ayat 1-{n_max} par rakha")
            return "", [{"ayah": 1, "to": n_max, "text": text}] if n_max > 1 else [{"ayah": 1, "text": text}]
        return "", []
    # every item covers up to the next item's start - 1 (so nothing is missing)
    if merged[0]["ayah"] > 1:
        warnings.append(f"surah {s.number}: pehla marker ayat {merged[0]['ayah']} par; ayat 1-{merged[0]['ayah'] - 1} usi mein")
        merged[0]["ayah"] = 1
    for g, nxt in zip(merged, merged[1:]):
        if g["to"] < nxt["ayah"] - 1:
            g["to"] = nxt["ayah"] - 1
    if merged[-1]["to"] < n_max:
        merged[-1]["to"] = n_max
        if n_max - merged[-1]["ayah"] > 3:
            warnings.append(f"surah {s.number}: aakhri item ayat {merged[-1]['ayah']}-{n_max} (aakhri markers nahi mile?)")
    items = []
    for g in merged:
        text = join_lines(g["lines"])
        it = {"ayah": g["ayah"]}
        if g["to"] > g["ayah"]:
            it["to"] = g["to"]
        it["text"] = text
        items.append(it)
        if g["to"] - g["ayah"] >= args_global.warn_range:
            warnings.append(f"surah {s.number}: ayat {g['ayah']}-{g['to']} ek item mein (page {g['page']}), check karein")
    return join_lines(s.intro), items


# ----------------------------------------------------------------------------------------------
def main():
    global args_global
    ap = argparse.ArgumentParser(description="Tafsir PDF -> har surah ki JSON (app / build_tafsir_db.py format)")
    ap.add_argument("pdfs", nargs="+", help="PDF files, kitaab ki tarteeb se (jild 1, jild 2, ...)")
    ap.add_argument("--scholar", required=True, help="tafsir id, e.g. zia, tibyan, mazhari (folder ka naam)")
    ap.add_argument("--lang", default="ur", choices=["ur", "en", "ar"], help="matn ki zubaan (default ur)")
    ap.add_argument("--source", default="", help="kitaab, publisher, jild (JSON mein 'source')")
    ap.add_argument("--out", help="output folder (default --format ke hisaab se)")
    ap.add_argument("--format", default="raw", choices=["raw", "assets"],
                    help="raw = scripts/raw_urdu_json/<scholar>/ (build_tafsir_db.py ke liye, default); "
                         "assets = app/src/main/assets/tafsir/<scholar>/<lang>/")
    ap.add_argument("--pages", help="sirf yeh pages, e.g. 10-250 (har PDF ke liye)")
    ap.add_argument("--inspect", action="store_true", help="sirf har page ka text .txt mein likho (check ke liye)")
    ap.add_argument("--gemini-key", help="Gemini API key (warna .env ka GEMINI_API_KEY)")
    ap.add_argument("--gemini-model", default="gemini-3.5-flash",
                    help="default gemini-3.5-flash (sab se sahi); gemini-3.5-flash-lite (tez, ghaltiyan zyada)")
    ap.add_argument("--redo-weak", action="store_true",
                    help="flash-lite jaise kamzor model se parhe gaye safhe behtar model se dobara parho")
    ap.add_argument("--wait-for-reset", action="store_true",
                    help="sab limits khatam hon to rukne ki jagah agle din limit milne tak intezar karke khud chalta rahe")
    ap.add_argument("--workers", type=int, default=12, help="Gemini: itne safhe ek saath (default 12)")
    ap.add_argument("--gemini-dpi", type=int, default=200)
    ap.add_argument("--rpm", type=float, default=300,
                    help="Gemini: shuru ki raftaar (safhe/minute); Google ruke to khud kam ho jati hai")
    ap.add_argument("--ocr", default="auto", choices=["off", "auto", "force", "gemini"],
                    help="scanned PDF: auto = khud pehchano (Gemini key ho to Gemini), "
                         "gemini = Gemini se parho, force = Tesseract")
    ap.add_argument("--ocr-lang", default="urd+ara", help="Tesseract languages (default urd+ara)")
    ap.add_argument("--dpi", type=int, default=300)
    ap.add_argument("--columns", type=int, default=1, choices=[1, 2], help="page par 2 column hon to 2")
    ap.add_argument("--crop-top", type=float, default=0.0, help="page ka upar wala hissa (0-0.2) chhod do")
    ap.add_argument("--crop-bottom", type=float, default=0.0, help="page ka neeche wala hissa chhod do")
    ap.add_argument("--start-surah", type=int, help="PDF kisi surah ke beech se shuru ho to us ka number")
    ap.add_argument("--surah-pages", help='surah:page jodey, e.g. "1:5,2:9" (headings na pakdi jayein to)')
    ap.add_argument("--detect-with-pages", action="store_true", help="--surah-pages ke saath headings bhi dhoondo")
    ap.add_argument("--ayah-regex", action="append", help="apna ayat marker regex (group 1 = ayat, group 2 = 'to')")
    ap.add_argument("--paren-markers", action="store_true", help="(5) ko bhi ayat marker mano")
    ap.add_argument("--keep-footnotes", action="store_true", help="hashiya (neeche chhote font wali lines) bhi rakho")
    ap.add_argument("--keep-unmarked", action="store_true", help="jis surah mein ayat number na milein use bhi rakho")
    ap.add_argument("--min-chars", type=int, default=40, help="itne se kam tafseer wala marker agle se jud jaye")
    ap.add_argument("--quran-harakat", type=float, default=0.35, help="is se zyada harakat wali line = Quran ka matn")
    ap.add_argument("--max-ayah-jump", type=int, default=40)
    ap.add_argument("--max-surah-jump", type=int, default=3)
    ap.add_argument("--warn-range", type=int, default=8, help="itni ya zyada aayaat ek item mein hon to warning")
    args = ap.parse_args()
    args_global = args

    try:
        import pdfplumber
    except ImportError:
        sys.exit("Pehle install karein:  pip install pdfplumber")

    if args.out:
        out = Path(args.out)
    elif args.format == "assets":
        out = ROOT / "app" / "src" / "main" / "assets" / "tafsir" / args.scholar / args.lang
    else:
        out = ROOT / "scripts" / "raw_urdu_json" / args.scholar
    out.mkdir(parents=True, exist_ok=True)
    WORK_DIR.mkdir(parents=True, exist_ok=True)
    first, last = (None, None)
    if args.pages:
        a, _, b = args.pages.partition("-")
        first, last = int(a), int(b or a)

    # Scanned (tasveer wali) PDF check: no text layer -> explain clearly instead of failing on every page
    if args.ocr not in ("force", "gemini"):
        sample_chars = 0
        image_pages = 0
        for pdf_path in args.pdfs:
            with pdfplumber.open(pdf_path) as pdf:
                n = len(pdf.pages)
                step = max(1, n // 40)
                for i in range(0, n, step):                  # ~40 pages spread over the whole book
                    c = len(pdf.pages[i].chars)
                    sample_chars += c
                    if c < 50:
                        image_pages += 1
        has_ai = bool(ocr_engines.build_engines(ROOT, None, args.gemini_key))
        if args.ocr == "auto" and image_pages and has_ai:
            # some or all pages are pictures: read the whole book with AI so nothing is skipped
            print(f"\n*** Is PDF ke kuch/sab safhe TASVEER hain ({image_pages} namoono mein). "
                  "Poori kitaab AI se parhi jayegi taake koi safha na chhoote. ***")
            args.ocr = "gemini"
        if sample_chars < 50:
            print("\n*** Yeh PDF SCANNED hai (safhon ki tasveerein hain, andar text nahi). ***")
            if args.ocr == "auto" and ocr_engines.build_engines(ROOT, None, args.gemini_key):
                print("AI (Gemini / doosri services) se parha jayega.")
                args.ocr = "gemini"
        if sample_chars < 50 and args.ocr != "gemini":
            print("Gemini API key nahi mili (.env mein GEMINI_API_KEY=...). Tesseract se koshish...")
            if not ocr_ready(args.ocr_lang):
                print(f"OCR ke liye pytesseract + Tesseract ('{args.ocr_lang}' language data) chahiye, jo nahi mila.")
                print("Behtar: isi tafseer ka Unicode (text wala) nuskha istemal karein.")
                sys.exit(2)
            print("OCR se chal raha hai (bohot waqt lagega, nateeja zaroor check karein)...")
            args.ocr = "force"

    if args.ocr == "gemini":
        return main_ai(args, out, first, last)

    raw_pages = []          # (global_page_no, lines with top/size)
    page_counter = 0
    ocr_used = 0
    pdf_starts = set()
    for pdf_path in args.pdfs:
        first_of_pdf = True
        with pdfplumber.open(pdf_path) as pdf:
            print(f"{pdf_path}: {len(pdf.pages)} pages")
            for i, page in enumerate(pdf.pages, start=1):
                page_counter += 1
                if first and not (first <= i <= last):
                    continue
                lines = []
                if args.ocr != "force":
                    lines, _ = page_lines_text(page, args.columns, args.crop_top, args.crop_bottom)
                if args.ocr == "force" or (args.ocr == "auto" and looks_garbled(lines, args.lang)):
                    try:
                        lines = ocr_page(page, args.ocr_lang, args.dpi)
                        ocr_used += 1
                    except SystemExit:
                        if ocr_engines.build_engines(ROOT, None, args.gemini_key):
                            print(f"  safha {i} tasveer hai -> poori kitaab AI se parhi jayegi.", flush=True)
                            args.ocr = "gemini"
                            return main_ai(args, out, first, last)
                        raise
                    except Exception as e:  # noqa: BLE001
                        print(f"  page {i}: OCR nahi hua ({e})")
                raw_pages.append((page_counter, lines))
                if first_of_pdf:
                    pdf_starts.add(page_counter)
                    first_of_pdf = False
                if i % 50 == 0:
                    print(f"  {i} pages parhe")

    cleaned = strip_repeating([l for _, l in raw_pages])
    all_pages = [(pn, to_paragraph_lines(ls)) for (pn, _), ls in zip(raw_pages, cleaned)]

    if args.inspect:
        d = WORK_DIR / f"_pages_{args.scholar}"
        d.mkdir(exist_ok=True)
        for pn, ls in all_pages:
            (d / f"page_{pn:04d}.txt").write_text("\n".join(ls), encoding="utf-8")
        print(f"{len(all_pages)} pages ka text: {d}  (OCR {ocr_used} pages)")
        print("Inhein khol kar dekhein: surah ka naam aur ayat ke number (jaise ﴿٥﴾) sahi parhe ja rahe hain?")
        return

    surahs, warnings = segment(all_pages, args, frozenset(pdf_starts))
    return finish(args, out, surahs, warnings, ocr_used)


# Urdu words that are correctly written twice (ذرہ ذرہ, آہستہ آہستہ ...): not counted as mistakes
OK_DOUBLES = set("""ذرہ آہستہ تار بار کبھی جگہ گھر دن رات قطرہ ٹکڑے ٹکڑے ریزہ پارہ چپہ لمحہ قدم وقتاً
رفتہ گاہے کہیں کوئی کچھ کون کیا الگ ساتھ آگے پیچھے اوپر نیچے دور جیسے جیسے بڑے بڑے چھوٹے طرح ہر
صاف شاید خاص اللہ دھیرے جلدی سچ سب""".split())


def main_ai(args, out, first, last):
    """Read the PDFs page by page with the AI engines (scanned or mixed books)."""
    engines = ocr_engines.build_engines(ROOT, args.gemini_model, args.gemini_key)
    if not engines:
        sys.exit("Koi AI key nahi mili. Project ki .env file mein GEMINI_API_KEY=... (ya GROQ_API_KEY, "
                 "OPENROUTER_API_KEY, ANTHROPIC_API_KEY, OPENAI_API_KEY) likhein.")
    print("AI services (is tarteeb se, ek ki limit khatam to agli):")
    for e in engines:
        print("   -", e.name)
    chain = ocr_engines.EngineChain(engines, wait_for_reset=args.wait_for_reset)
    cache = WORK_DIR / f"_ocr_{args.scholar}"
    try:
        pages = []
        ready = {}
        for item in gemini_ocr.ocr_pdfs(args.pdfs, (first, last) if first else None, cache, chain,
                                        args.gemini_dpi, args.rpm, args.workers, args.redo_weak):
            pages.append(item)
            if len(pages) % 20 == 0 and not args.inspect:
                write_ready_surahs(args, out, pages, ready)
    except gemini_ocr.GeminiError as e:
        if "DAILY" in str(e):
            if pages:
                write_ready_surahs(args, out, pages, {})
            sys.exit(f"\n{e}")
        sys.exit(f"\nGemini ne mana kar diya: {e}\n"
                 "Agar key sirf Android app ke liye restricted hai to AI Studio se nayi key banayein.")
    ocr_used = len(pages)
    if args.inspect:
        print(f"{len(pages)} safhon ka Gemini nateeja: {cache}")
        return
    surahs, warnings = segment_structured(pages, args)
    return finish(args, out, surahs, warnings, ocr_used)



def surah_data(args, s, warnings):
    if getattr(s, "missing", None):
        warnings.append(f"surah {s.number}: ADHOORI - safhe {sorted(set(s.missing))} parhe nahi ja sake; "
                        f"file nahi banai. Dobara 'JSON Banao' dabayein (sirf yeh safhe jayenge).")
        return None
    intro, items = build_items(s, warnings)
    if not items:
        return None
    data = {"scholar": args.scholar, "language": args.lang, "surah": s.number, "source": args.source,
            "pages": s.pages}
    if intro:
        data["intro"] = intro
    data["ayahs"] = items
    return data


def write_ready_surahs(args, out, pages, ready):
    """While Gemini is still reading: write every surah that is already complete (a later surah has
    started), so it can be used/copied without waiting for the whole book. Prints SURAH_READY for the window."""
    try:
        surahs, _ = segment_structured(pages, args)
    except Exception:  # noqa: BLE001  (partial data; the final pass will do it properly)
        return
    if len(surahs) < 2:
        return
    for n in sorted(surahs)[:-1]:            # the last one may still be going on
        data = surah_data(args, surahs[n], [])
        if not data:
            continue
        key = (len(data["ayahs"]), sum(len(i["text"]) for i in data["ayahs"]))
        if ready.get(n) == key:
            continue
        ready[n] = key
        (out / f"{n}.json").write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
        print(f"SURAH_READY {n}  (surah {n} tayyar: {out / f'{n}.json'})", flush=True)


def finish(args, out, surahs, warnings, ocr_used):
    if not surahs:
        print("\n*** Abhi tak koi SURAH nahi mili, is liye koi JSON nahi bani. ***")
        print(f"Parhe gaye {ocr_used} safhe surah se pehle ke hain (title, fehrist, muqaddama).")
        print("Aage ke safhe chalayein: 'Sirf yeh safhe' khaali chhor dein (poori kitaab) ya aage ki range dein,")
        print("jaise 40-80. Jo safhe parhe ja chuke hain woh dobara Gemini ko nahi jayenge.")
    report = {"scholar": args.scholar, "pdfs": args.pdfs, "ocr_pages": ocr_used, "surahs": {}, "missing_surahs": [],
              "warnings": warnings}
    for n in sorted(surahs):
        s = surahs[n]
        data = surah_data(args, s, warnings)
        if not data:
            continue
        items = data["ayahs"]
        (out / f"{n}.json").write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
        covered = set()
        for it in items:
            covered.update(range(it["ayah"], it.get("to", it["ayah"]) + 1))
        marked = s.markers
        alltext = (data.get("intro") or "") + " " + " ".join(it["text"] for it in items)
        report["surahs"][n] = {"pages": s.pages, "items": len(items), "markers_found": marked,
                               "ayahs": AYAH_COUNTS[n - 1], "covered": len(covered),
                               "chars": sum(len(it["text"]) for it in items),
                               # places a human should look at: unreadable words and doubled words
                               "unreadable": alltext.count("[?]"),
                               "doubled": sum(1 for w in re.findall(r"(?<!\S)(\S{2,})\s+\1(?!\S)", alltext)
                                              if w not in OK_DOUBLES),
                               "big_ranges": [f"{it['ayah']}-{it['to']}" for it in items
                                              if it.get("to", it["ayah"]) - it["ayah"] >= args.warn_range]}
    found = set(report["surahs"])
    lo, hi = (min(found), max(found)) if found else (1, 0)
    report["incomplete"] = {n: sorted(set(s.missing)) for n, s in surahs.items() if getattr(s, "missing", None)}
    report["missing_surahs"] = [n for n in range(lo, hi + 1) if n not in found and n not in report["incomplete"]]
    report["incomplete"] = {n: sorted(set(s.missing)) for n, s in surahs.items() if getattr(s, "missing", None)}
    report["complete"] = sorted(found)
    report["not_found_1_114"] = [n for n in range(1, 115) if n not in found and n not in report["incomplete"]]
    report_path = WORK_DIR / f"_report_{args.scholar}.json"
    report_path.write_text(json.dumps(report, ensure_ascii=False, indent=1), encoding="utf-8")

    print(f"\n{len(found)} surah files -> {out}")
    print(f"{'surah':>5} {'pages':>11} {'markers':>8} {'items':>6} {'ayaat':>6}  coverage   [?]  dohre")
    for n, r in report["surahs"].items():
        flag = "" if r["markers_found"] >= 0.6 * r["ayahs"] else "  <- markers kam, check karein"
        print(f"{n:>5} {r['pages'][0]:>5}-{r['pages'][1]:<5} {r['markers_found']:>8} {r['items']:>6} "
              f"{r['ayahs']:>6}  {r['covered']}/{r['ayahs']:<6} {r['unreadable']:>4} {r['doubled']:>6}{flag}")
    print("  ([?] = AI se na parha gaya lafz, dohre = 'کو کو' jaise do baar aaye lafz: in jagahon ko kitaab se milayein)")
    if report["missing_surahs"]:
        print(f"\nYeh surahs nahi mili: {report['missing_surahs']}  (--surah-pages se batayein)")
    if warnings:
        print(f"\n{len(warnings)} warnings (poori list: {report_path}):")
        for w in warnings[:15]:
            print("  -", w)
    print("\n" + "=" * 70)
    print(f"MUKAMMAL surahs: {len(found)}")
    if report["incomplete"]:
        print(f"ADHOORI (kuch safhe parhe nahi gaye, file nahi bani): "
              f"{', '.join(f'{n} (safhe {p})' for n, p in report['incomplete'].items())}")
        print("  -> dobara 'JSON Banao' dabayein; sirf reh jane wale safhe jayenge.")
    if found and not report["incomplete"] and not report["not_found_1_114"]:
        print("POORI TAFSEER: 114/114 surah mukammal.")
    elif report["not_found_1_114"] and len(report["not_found_1_114"]) < 114:
        nf = report["not_found_1_114"]
        print(f"Abhi nahi mili ({len(nf)}): {nf[:20]}{' ...' if len(nf) > 20 else ''}"
              "  (baqi jildein shamil karein ya run poora hone dein)")
    print("=" * 70)
    print("\nAgla qadam: report dekhein, phir:  "
          f"python scripts/build_tafsir_db.py --all --only {args.scholar} --force")


args_global = None

if __name__ == "__main__":
    main()
