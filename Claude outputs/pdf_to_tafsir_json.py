#!/usr/bin/env python3
"""PDF tafsir -> one JSON file per surah, in the format the app and build_tafsir_db.py read.

Kisi bhi tafseer ki PDF (Urdu, Arabic ya English) parh kar har surah ki alag JSON file banata hai:

    <out>/1.json ... <out>/114.json
    {"scholar": "zia", "language": "ur", "surah": 2, "source": "...", "pages": [15, 120],
     "intro": "surah ka muqaddama (agar ho)",
     "ayahs": [{"ayah": 1, "text": "..."}, {"ayah": 2, "to": 5, "text": "..."}]}

Har surah POORI hoti hai: har ayat (1 se aakhri tak) kisi na kisi item mein aati hai. Jahan kitaab ne kai
aayaat ki tafseer ek saath likhi ho, wahan "to" lagta hai. _report_<folder>.json (output folder ke saath) batata hai kahan check karna hai.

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

ROOT = Path(__file__).resolve().parent.parent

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
        return a, len(chars)
    b = build(False)
    sa, sb = word_score(" ".join(t for t, _, _ in a)), word_score(" ".join(t for t, _, _ in b))
    return (b if sb > sa else a), len(chars)


def looks_garbled(lines, lang: str) -> bool:
    text = " ".join(t for t, _, _ in lines)
    letters = [c for c in text if c.isalpha()]
    if len(letters) < 30:
        return True
    if lang in ("ur", "ar"):
        rtl = sum(1 for c in letters if is_rtl(c))
        return rtl / len(letters) < 0.5 or word_score(text) == 0
    return False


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


def segment(all_pages, args):
    """all_pages: list of (page_no, [lines incl. '' breaks]). Returns dict surah_no -> Surah, warnings."""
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
    cur: Surah | None = None
    cur_ayah = 0
    if args.start_surah:
        cur = surahs.setdefault(args.start_surah, Surah(args.start_surah, all_pages[0][0] if all_pages else 1))

    def new_surah(n, page_no):
        nonlocal cur, cur_ayah
        if cur and not cur.segments:
            warnings.append(f"surah {cur.number}: koi ayat marker nahi mila (page {cur.pages[0]})")
        cur = surahs.setdefault(n, Surah(n, page_no))
        cur_ayah = 0

    for page_no, lines in all_pages:
        if page_no in forced:
            new_surah(forced[page_no], page_no)
        for line in lines:
            if not line:
                if cur:
                    cur.add_line("", page_no, True)
                continue
            if not forced or args.detect_with_pages:
                n = detect_surah_heading(line, cur.number if cur else 0, args.max_surah_jump)
                if n:
                    new_surah(n, page_no)
                    cur.add_line(line, page_no, False)
                    continue
            if cur is None:
                continue  # text before the first surah (book muqaddama)
            ayah_max = AYAH_COUNTS[cur.number - 1]
            accepted = []
            for a, b in find_markers(line, patterns, ayah_max):
                if a <= cur_ayah or a > cur_ayah + args.max_ayah_jump:
                    continue  # cross-reference ("dekhiye ayat 2") or misread number, not a new ayah
                accepted.append((a, b))
                cur_ayah = b
            quran = bool(accepted) or is_quran_line(line, thr)
            for a, b in accepted:
                cur.add_marker(a, b, page_no, thr, mc)
            cur.add_line(line, page_no, quran)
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
    ap.add_argument("--ocr", default="auto", choices=["off", "auto", "force"],
                    help="scanned PDF: auto = jis page ka text na mile wahan OCR (default)")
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
    first, last = (None, None)
    if args.pages:
        a, _, b = args.pages.partition("-")
        first, last = int(a), int(b or a)

    raw_pages = []          # (global_page_no, lines with top/size)
    page_counter = 0
    ocr_used = 0
    for pdf_path in args.pdfs:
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
                        raise
                    except Exception as e:  # noqa: BLE001
                        print(f"  page {i}: OCR nahi hua ({e})")
                raw_pages.append((page_counter, lines))
                if i % 50 == 0:
                    print(f"  {i} pages parhe")

    cleaned = strip_repeating([l for _, l in raw_pages])
    all_pages = [(pn, to_paragraph_lines(ls)) for (pn, _), ls in zip(raw_pages, cleaned)]

    if args.inspect:
        d = out.parent / f"_pages_{out.name}"
        d.mkdir(exist_ok=True)
        for pn, ls in all_pages:
            (d / f"page_{pn:04d}.txt").write_text("\n".join(ls), encoding="utf-8")
        print(f"{len(all_pages)} pages ka text: {d}  (OCR {ocr_used} pages)")
        print("Inhein khol kar dekhein: surah ka naam aur ayat ke number (jaise ﴿٥﴾) sahi parhe ja rahe hain?")
        return

    surahs, warnings = segment(all_pages, args)
    report = {"scholar": args.scholar, "pdfs": args.pdfs, "ocr_pages": ocr_used, "surahs": {}, "missing_surahs": [],
              "warnings": warnings}
    for n in sorted(surahs):
        s = surahs[n]
        intro, items = build_items(s, warnings)
        if not items:
            continue
        data = {"scholar": args.scholar, "language": args.lang, "surah": n, "source": args.source,
                "pages": s.pages}
        if intro:
            data["intro"] = intro
        data["ayahs"] = items
        (out / f"{n}.json").write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
        covered = set()
        for it in items:
            covered.update(range(it["ayah"], it.get("to", it["ayah"]) + 1))
        marked = s.markers
        report["surahs"][n] = {"pages": s.pages, "items": len(items), "markers_found": marked,
                               "ayahs": AYAH_COUNTS[n - 1], "covered": len(covered),
                               "chars": sum(len(it["text"]) for it in items)}
    found = set(report["surahs"])
    lo, hi = (min(found), max(found)) if found else (1, 0)
    report["missing_surahs"] = [n for n in range(lo, hi + 1) if n not in found]
    report_path = out.parent / f"_report_{out.name}.json"
    report_path.write_text(json.dumps(report, ensure_ascii=False, indent=1), encoding="utf-8")

    print(f"\n{len(found)} surah files -> {out}")
    print(f"{'surah':>5} {'pages':>11} {'markers':>8} {'items':>6} {'ayaat':>6}  coverage")
    for n, r in report["surahs"].items():
        flag = "" if r["markers_found"] >= 0.6 * r["ayahs"] else "  <- markers kam, check karein"
        print(f"{n:>5} {r['pages'][0]:>5}-{r['pages'][1]:<5} {r['markers_found']:>8} {r['items']:>6} "
              f"{r['ayahs']:>6}  {r['covered']}/{r['ayahs']}{flag}")
    if report["missing_surahs"]:
        print(f"\nYeh surahs nahi mili: {report['missing_surahs']}  (--surah-pages se batayein)")
    if warnings:
        print(f"\n{len(warnings)} warnings (poori list: {report_path}):")
        for w in warnings[:15]:
            print("  -", w)
    print("\nAgla qadam: report dekhein, phir:  "
          f"python scripts/build_tafsir_db.py --all --only {args.scholar} --force")


args_global = None

if __name__ == "__main__":
    main()
