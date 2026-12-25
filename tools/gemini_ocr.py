"""Scanned tafsir PDF -> structured page JSON with Gemini (used by pdf_to_tafsir_json.py --ocr gemini).

Every page image goes to Gemini once. It returns which surah starts, which ayat blocks are on the page,
and the exact commentary (tafsir) text. Running headers, page numbers, footnotes (hashiya), the Quran
Arabic and translation boxes, title / contents / preface pages are left out by Gemini itself.

Results are cached per page in <cache>/page_0001.json, so a stopped run continues where it left off
and a page is never paid for twice.

API key: --gemini-key, or GEMINI_API_KEY in the environment, or GEMINI_API_KEY=... in the project .env
(the same file the Android app reads). The key is never printed or written anywhere.
"""
from __future__ import annotations

import base64
import io
import json
import os
import time
import urllib.error
import urllib.request
from pathlib import Path

ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"

PROMPT = """You are given ONE scanned page of a Quran tafsir (Quran commentary) book, mostly in Urdu (Nastaliq script).
Return JSON for this page only. Rules:

page_type:
  "tafsir"       - the page has Quran ayat and/or commentary on them
  "front_matter" - cover, title, publisher/copyright, contents (فہرست), preface (مقدمہ, پیش لفظ, عرض ناشر, تقریظ), dedication
  "back_matter"  - index, bibliography (کتابیات, مآخذ), advertisements, list of other books
  "blank"        - empty or only decoration

running_surah: the surah number shown in the page HEADER (for example a header box "البقرة ۲" means 2). null if none.

blocks, in reading order (right to left, top to bottom; with two columns the right column first):
  {"type":"surah_start","surah":N}
      where a new surah begins on this page (large surah title / surah name box). N = 1..114.
  {"type":"ayat","from":A,"to":B}
      one block of Quran Arabic text and/or its translation box. Read A and B from the ayah numbers
      (ayah-end circles, or numbers in brackets in the translation like [٢٦] [٢٧]). Do NOT copy the
      Arabic ayat or their translation; only give the numbers.
  {"type":"tafsir","text":"...","earlier_ayat":false}
      a commentary paragraph or group of paragraphs. Copy the text EXACTLY, word for word, in Unicode
      Urdu. Do not translate, summarise, correct, shorten or add anything. Arabic quotations (hadith,
      other ayat) that are part of the commentary stay as they are. Separate paragraphs with \\n\\n.
      Sub-headings inside the commentary are kept as their own paragraph.
      earlier_ayat = true only when this commentary comes right after an "ayat" block on this page but
      clearly still continues the discussion of EARLIER ayat (for example it starts in the middle of a
      sentence carried over from the previous page). Otherwise false.

Leave out completely: the running header, page numbers, para/juz names, decorative borders, the
footnotes at the bottom of the page (usually under a line, starting with ① ② ❶ or 1. 2.), and the
footnote reference marks inside the text (①, ❶, (1), [1]).
If a word cannot be read write [?]. For non-tafsir pages return an empty blocks list."""

SCHEMA = {
    "type": "OBJECT",
    "properties": {
        "page_type": {"type": "STRING", "enum": ["tafsir", "front_matter", "back_matter", "blank"]},
        "running_surah": {"type": "INTEGER", "nullable": True},
        "blocks": {
            "type": "ARRAY",
            "items": {
                "type": "OBJECT",
                "properties": {
                    "type": {"type": "STRING", "enum": ["surah_start", "ayat", "tafsir"]},
                    "surah": {"type": "INTEGER", "nullable": True},
                    "from": {"type": "INTEGER", "nullable": True},
                    "to": {"type": "INTEGER", "nullable": True},
                    "text": {"type": "STRING", "nullable": True},
                    "earlier_ayat": {"type": "BOOLEAN", "nullable": True},
                },
                "required": ["type"],
            },
        },
    },
    "required": ["page_type", "blocks"],
}


class GeminiError(Exception):
    pass


def find_key(root: Path, explicit: str | None) -> str | None:
    if explicit:
        return explicit.strip()
    if os.environ.get("GEMINI_API_KEY"):
        return os.environ["GEMINI_API_KEY"].strip()
    env = root / ".env"
    if env.is_file():
        for line in env.read_text(encoding="utf-8", errors="ignore").splitlines():
            if line.strip().startswith("GEMINI_API_KEY="):
                k = line.split("=", 1)[1].strip().strip('"').strip("'")
                if k:
                    return k
    return None


def page_image(doc, index: int, dpi: int) -> bytes:
    """Render page `index` (0-based) of a pypdfium2 document straight to a grey JPEG (fast)."""
    img = doc[index].render(scale=dpi / 72, grayscale=True).to_pil().convert("L")
    buf = io.BytesIO()
    img.save(buf, format="JPEG", quality=80)
    return buf.getvalue()


class RateLimiter:
    """Shared by all threads. Speeds up while Google says OK, slows everyone down together on a 429."""

    def __init__(self, rpm: float):
        import threading
        self.lock = threading.Lock()
        self.min_gap = 60.0 / rpm if rpm > 0 else 0.0
        self.gap = self.min_gap
        self.next_slot = 0.0

    def wait(self):
        with self.lock:
            now = time.time()
            t = max(now, self.next_slot)
            self.next_slot = t + self.gap
        if t > now:
            time.sleep(t - now)

    def note_429(self) -> bool:
        """True at most once per 20 seconds (so the log is not flooded)."""
        with self.lock:
            now = time.time()
            if now - getattr(self, "last_note", 0) > 20:
                self.last_note = now
                return True
            return False

    def ok(self):
        with self.lock:
            self.gap = max(self.min_gap, self.gap * 0.75)

    def too_many(self, retry_after: float | None):
        with self.lock:
            now = time.time()
            if now - getattr(self, "last_bump", 0) > 3:      # several threads hit 429 together: slow down once
                self.gap = min(20.0, max(self.gap * 2, 0.5))
                self.last_bump = now
            self.next_slot = max(self.next_slot, now + (retry_after or 3))


# Thinking makes flash models slow for plain transcription. Try to switch it off; if this model does not
# accept the field (HTTP 400 about "thinking"), fall back to the next option once and remember it.
THINKING_OPTIONS = [{"thinkingLevel": "minimal"}, {"thinkingLevel": "low"}, {"thinkingBudget": 0}, None]
_think = {"i": 0}


def _body(img: bytes) -> bytes:
    cfg = {"temperature": 0, "responseMimeType": "application/json", "responseSchema": SCHEMA,
           "maxOutputTokens": 32768, "mediaResolution": "MEDIA_RESOLUTION_HIGH"}
    if SCHEMA_FLAGS["no_media"]:
        cfg.pop("mediaResolution")
    t = THINKING_OPTIONS[_think["i"]]
    if t:
        cfg["thinkingConfig"] = t
    return json.dumps({
        "contents": [{"role": "user", "parts": [
            {"text": PROMPT},
            {"inline_data": {"mime_type": "image/jpeg", "data": base64.b64encode(img).decode()}},
        ]}],
        "generationConfig": cfg,
    }).encode()


def ask_gemini(img: bytes, key: str, model: str, limiter: "RateLimiter | None" = None, tries: int = 8) -> dict:
    err = ""
    waited_429 = 0
    attempt = -1
    while attempt < tries - 1:
        attempt += 1
        if limiter:
            limiter.wait()
        req = urllib.request.Request(ENDPOINT.format(model=model), data=_body(img), method="POST",
                                     headers={"Content-Type": "application/json", "x-goog-api-key": key})
        try:
            with urllib.request.urlopen(req, timeout=180) as r:
                data = json.loads(r.read().decode("utf-8"))
            cand = (data.get("candidates") or [{}])[0]
            parts = (cand.get("content") or {}).get("parts") or []
            text = "".join(p.get("text", "") for p in parts if not p.get("thought"))
            reason = cand.get("finishReason") or ""
            if not text:
                raise GeminiError(f"khaali jawab ({reason or data.get('promptFeedback')})")
            if reason and reason != "STOP":
                # MAX_TOKENS = answer cut off (words would be lost); RECITATION/SAFETY = Gemini stopped itself.
                # Never accept a partial page: retry, and if it keeps happening the page is marked missing.
                raise GeminiError(f"adhoora jawab ({reason}) - safha dobara bheja ja raha hai")
            result = json.loads(text)
            if not isinstance(result, dict) or "blocks" not in result:
                raise GeminiError("jawab ghalat shakal mein")
            if limiter:
                limiter.ok()
            return result
        except urllib.error.HTTPError as e:
            raw = e.read().decode("utf-8", "replace")
            quota_id, quota_val, retry_s = "", "", None
            try:
                errj = json.loads(raw)["error"]
                msg = errj.get("message", "")
                for d in errj.get("details", []) or []:
                    t = d.get("@type", "")
                    if t.endswith("QuotaFailure"):
                        for v in d.get("violations", []) or []:
                            quota_id = quota_id or v.get("quotaId", "") or v.get("quotaMetric", "")
                            quota_val = quota_val or str(v.get("quotaValue", ""))
                    elif t.endswith("RetryInfo"):
                        rd = str(d.get("retryDelay", "")).rstrip("s")
                        try:
                            retry_s = float(rd)
                        except ValueError:
                            pass
            except Exception:  # noqa: BLE001
                msg = raw[:300]
            low = (msg + " " + quota_id).lower()
            if e.code == 400 and ("thinking" in low or "media_resolution" in low or "mediaresolution" in low):
                if "media" in low and "thinking" not in low:
                    SCHEMA_FLAGS["no_media"] = True
                elif _think["i"] < len(THINKING_OPTIONS) - 1:
                    _think["i"] += 1
                continue                                   # same request with a setting this model accepts
            if e.code in (400, 401, 403, 404):
                raise GeminiError(f"HTTP {e.code}: {msg}") from None
            err = f"HTTP {e.code}: {msg[:150]}"
            if e.code == 429 and ("per day" in low or "perday" in low.replace(" ", "") or "daily" in low):
                raise GeminiError("HTTP 429 DAILY: Gemini key ki AAJ ki limit khatam ho gayi"
                                  + (f" ({quota_val} requests roz)" if quota_val else "")
                                  + ". Kal Pakistan waqt dopahar 1 baje ke baad dobara chalayein "
                                  "(jo safhe ho chuke woh mehfooz hain) ya paid/doosri account ki key .env mein lagayein. "
                                  f"[{quota_id or msg[:120]}]") from None
            if e.code == 429 and limiter:
                if limiter.note_429():
                    kind = ("ek MINUTE ki limit" + (f" ({quota_val}/minute)" if quota_val else "")
                            if "minute" in low else "limit")
                    print(f"    Google: {kind} poori, {int(retry_s or 5)}s ruk kar aage... [{quota_id or msg[:80]}]",
                          flush=True)
                ra = e.headers.get("Retry-After")
                wait = retry_s or (float(ra) if ra and ra.replace(".", "").isdigit() else None)
                limiter.too_many(wait)
                waited_429 += 1
                if waited_429 < 60:                        # waiting for the minute limit is not a failed try
                    attempt -= 1
                    continue
        except (urllib.error.URLError, TimeoutError, json.JSONDecodeError, GeminiError, OSError) as e:
            err = str(e)[:200]
        if attempt < tries - 1:
            time.sleep(min(5 * (attempt + 1), 30))
    raise GeminiError(err)


SCHEMA_FLAGS = {"no_media": False}


def is_weak(data: dict) -> bool:
    """Page read by a weaker/faster model (flash-lite, Groq, OpenRouter): worth reading again."""
    e = (data.get("_engine") or "").lower()
    return any(w in e for w in ("lite", "groq", "openrouter"))


def ocr_pdfs(pdfs, pages_range, cache: Path, chain, dpi: int, rpm: float, workers: int = 12,
             redo_weak: bool = False):
    """Yield (global_page_no, page_dict, is_first_page_of_pdf) for every page, in page order.

    Cached pages are never sent again. New pages go `workers` at a time; one shared limiter keeps
    the speed as high as Google allows. Shows progress, speed and time left."""
    import threading
    from concurrent.futures import ThreadPoolExecutor
    import pypdfium2

    cache.mkdir(parents=True, exist_ok=True)
    limiter = RateLimiter(rpm)
    lock = threading.Lock()
    stats = {"done": 0, "todo": 0, "t0": time.time()}

    def work(img, f, i, total):
        data, engine = chain.ask(img, limiter)
        data["_engine"] = engine
        f.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
        with lock:
            stats["done"] += 1
            done, todo = stats["done"], stats["todo"]
            mins = (time.time() - stats["t0"]) / 60
        speed = done / max(mins, 0.01)
        left = (todo - done) / speed if speed else 0
        kinds = [b.get("type") for b in data.get("blocks", [])]
        print(f"  [{done}/{todo}] safha {i} ({engine.split()[0]}): {data.get('page_type')}, ayat {kinds.count('ayat')}, "
              f"tafsir {kinds.count('tafsir')}  |  {speed:.0f} safhe/minute, baqi ~{left:.0f} min", flush=True)
        return data

    counter = 0
    first, last = pages_range or (None, None)
    with ThreadPoolExecutor(max_workers=max(1, workers)) as pool:
        for pdf_path in pdfs:
            doc = pypdfium2.PdfDocument(pdf_path)
            if True:
                total = len(doc)
                wanted = [i for i in range(1, total + 1) if not first or first <= i <= last]
                def needs(i):
                    f = cache / f"{Path(pdf_path).stem}_p{i:04d}.json"
                    if not f.is_file():
                        return True
                    return redo_weak and is_weak(json.loads(f.read_text(encoding="utf-8")))
                missing = [i for i in wanted if needs(i)]
                with lock:
                    stats["todo"] += len(missing)
                if redo_weak:
                    print(f"  (kamzor model se parhe gaye safhe behtar model se dobara parhe jayenge; "
                          f"jab tak naya na aaye purana text istemal hota rahega)", flush=True)
                print(f"{Path(pdf_path).name}: {total} safhe, {len(wanted) - len(missing)} pehle se parhe hue, "
                      f"{len(missing)} AI ko ({chain.current.name if chain.current else '-'}, {workers} ek saath)", flush=True)
                from collections import deque
                jobs = deque()
                state = {"first": True, "failed": 0}

                def ready_items(block: bool):
                    """Yield finished jobs from the front, in page order."""
                    while jobs:
                        c, i, d, old = jobs[0]
                        if hasattr(d, "result"):
                            if not block and not d.done():
                                return
                            try:
                                d = d.result()
                            except GeminiError as e:
                                if ("HTTP 4" in str(e) and "429" not in str(e)) or "DAILY" in str(e):
                                    raise
                                if old is not None:          # re-read failed: keep the earlier text
                                    jobs.popleft()
                                    yield c, old, state["first"]
                                    state["first"] = False
                                    continue
                                state["failed"] += 1
                                print(f"  !! safha {i}: NAHI parha gaya ({e}). Is safhe wali surah adhoori "
                                      f"maani jayegi; dobara chalane par sirf yeh safha jayega.", flush=True)
                                jobs.popleft()
                                # tell the segmenter a page is missing here, so no surah is called complete
                                yield c, {"page_type": "_missing", "blocks": [], "_page": i,
                                          "_label": f"{Path(pdf_path).stem} safha {i}"}, state["first"]
                                state["first"] = False
                                continue
                        jobs.popleft()
                        yield c, d, state["first"]
                        state["first"] = False

                for i in wanted:
                    counter_i = counter + i
                    f = cache / f"{Path(pdf_path).stem}_p{i:04d}.json"
                    cached = json.loads(f.read_text(encoding="utf-8")) if f.is_file() else None
                    if cached is not None and not (redo_weak and is_weak(cached)):
                        jobs.append((counter_i, i, cached, None))
                    else:
                        while sum(1 for j in jobs if hasattr(j[2], "done") and not j[2].done()) >= workers * 2:
                            yield from ready_items(False)
                            time.sleep(0.1)
                        jobs.append((counter_i, i, pool.submit(work, page_image(doc, i - 1, dpi), f, i, total), cached))
                    yield from ready_items(False)
                yield from ready_items(True)
                counter += total
                if state["failed"]:
                    print(f"  {state['failed']} safhe reh gaye: dobara 'JSON Banao' dabayein, sirf yehi bheje jayenge.")
    if stats["done"]:
        mins = (time.time() - stats["t0"]) / 60
        print(f"{stats['done']} naye safhe {mins:.1f} minute mein ({stats['done'] / max(mins, 0.01):.0f} safhe/minute)")
