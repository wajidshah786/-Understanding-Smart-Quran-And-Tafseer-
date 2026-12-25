"""Several AI services in one queue, so scanned-PDF reading never stops on one service's limit.

Keys go in the project's .env file (same file the app uses). Every key found is used, in this order:

    GEMINI_API_KEY=...        GEMINI_API_KEY_2=... GEMINI_API_KEY_3=...   (Google AI Studio, free tier)
    GROQ_API_KEY=...          (console.groq.com, free plan)          model: GROQ_MODEL
    OPENROUTER_API_KEY=...    (openrouter.ai, free models router)    model: OPENROUTER_MODEL
    ANTHROPIC_API_KEY=...     (Claude, paid)                         model: ANTHROPIC_MODEL
    OPENAI_API_KEY=...        (OpenAI, paid)                         model: OPENAI_MODEL

Accuracy first (default): only the chosen Gemini model on every Gemini key, then Claude / OpenAI if their
keys exist. Groq, OpenRouter and the second Gemini model (weaker Urdu) are used only with ALLOW_WEAKER_MODELS=1.
When one engine says "daily limit over", "no credit", "bad key" or "model not found", the next one takes
over automatically and the run continues. Keys are never printed.
"""
from __future__ import annotations

import json
import re
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path

import gemini_ocr
from gemini_ocr import PROMPT, GeminiError

GEMINI_MODELS = ["gemini-3.5-flash-lite", "gemini-3.5-flash"]
# Strong models used one after another (each has its own daily limit). The best one first.
STRONG_GEMINI = ["gemini-3.5-flash"]   # gemini-2.5-flash: "no longer available to new users" (Google, Nov 2026)
OPENAI_MODELS = ["gpt-6.2-sol", "gpt-6.1-sol", "gpt-5.6-sol"]

JSON_HINT = """

Answer with ONLY one JSON object, no other text, exactly in this shape:
{"page_type": "tafsir", "running_surah": 2,
 "blocks": [{"type": "surah_start", "surah": 2},
            {"type": "ayat", "from": 26, "to": 27},
            {"type": "tafsir", "text": "...", "earlier_ayat": false}]}"""


class Exhausted(Exception):
    """This engine cannot be used any more in this run (daily limit, no credit, bad key/model)."""


def read_env(root: Path) -> dict:
    env = {}
    f = root / ".env"
    if f.is_file():
        for line in f.read_text(encoding="utf-8", errors="ignore").splitlines():
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            v = v.strip().strip('"').strip("'")
            if v:
                env[k.strip()] = v
                # the same name written more than once: remember every value (old + new key)
                env.setdefault("_all_" + k.strip(), [])
                if v not in env["_all_" + k.strip()]:
                    env["_all_" + k.strip()].append(v)
    import os
    for k, v in os.environ.items():
        if k.endswith("_API_KEY") or k.endswith("_MODEL") or k == "ALLOW_WEAKER_MODELS" or re.match(r"GEMINI_API_KEY_\d", k):
            env.setdefault(k, v)
    return env


def parse_json(text: str) -> dict:
    t = text.strip()
    t = re.sub(r"^```(?:json)?\s*|\s*```$", "", t)
    if not t.startswith("{"):
        a, b = t.find("{"), t.rfind("}")
        if a >= 0 and b > a:
            t = t[a:b + 1]
    data = json.loads(t)
    if not isinstance(data, dict) or "blocks" not in data:
        raise GeminiError("jawab mein 'blocks' nahi")
    data.setdefault("page_type", "tafsir")
    return data


def _post(url: str, body: dict, headers: dict, timeout: int = 180):
    req = urllib.request.Request(url, data=json.dumps(body).encode(), method="POST",
                                 headers={"Content-Type": "application/json", **headers})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return json.loads(r.read().decode("utf-8"))


def _http_error(e: urllib.error.HTTPError) -> tuple[int, str]:
    raw = e.read().decode("utf-8", "replace")
    try:
        j = json.loads(raw)
        err = j.get("error", j)
        msg = err.get("message", raw) if isinstance(err, dict) else str(err)
    except Exception:  # noqa: BLE001
        msg = raw
    return e.code, str(msg)[:300]


FINAL_WORDS = ("per day", "perday", "daily", "insufficient_quota", "credit", "billing", "exceeded your current quota",
               "quota exceeded", "payment", "balance")


def _classify(code: int, msg: str):
    """Raise Exhausted for errors that will not go away by waiting; return for retryable ones."""
    low = msg.lower()
    if code in (401, 402, 403, 404) or (code == 400 and any(w in low for w in ("api key", "credit", "model"))):
        raise Exhausted(f"HTTP {code}: {msg[:160]}")
    flat = low.replace(" ", "")
    if any(w in low for w in ("insufficient_quota", "credit", "billing", "balance", "payment")) and code in (400, 402, 429):
        raise Exhausted(f"paise/credit khatam: {msg[:160]}")      # account problem: not fixed by waiting
    if code == 429 and any(w.replace(" ", "") in flat for w in FINAL_WORDS):
        raise Exhausted(f"limit khatam: {msg[:160]}")


class Engine:
    def __init__(self, name: str, kind: str, key: str, model: str, base: str = ""):
        self.name, self.kind, self.key, self.model, self.base = name, kind, key, model, base

    def ask(self, img: bytes, limiter) -> dict:
        if self.kind == "gemini":
            try:
                return gemini_ocr.ask_gemini(img, self.key, self.model, limiter)
            except GeminiError as e:
                s = str(e)
                if "DAILY" in s or re.search(r"HTTP 40[0134]", s):
                    raise Exhausted(s[:200]) from None
                raise
        return self._ask_other(img, limiter)

    def _ask_other(self, img: bytes, limiter, tries: int = 6) -> dict:
        import base64
        b64 = base64.b64encode(img).decode()
        err = ""
        for attempt in range(tries):
            limiter.wait()
            try:
                if self.kind == "anthropic":
                    data = _post("https://api.anthropic.com/v1/messages", {
                        "model": self.model, "max_tokens": 16000, "temperature": 0,
                        "messages": [{"role": "user", "content": [
                            {"type": "image", "source": {"type": "base64", "media_type": "image/jpeg", "data": b64}},
                            {"type": "text", "text": PROMPT + JSON_HINT}]}],
                    }, {"x-api-key": self.key, "anthropic-version": "2023-06-01"})
                    text = "".join(c.get("text", "") for c in data.get("content", []) if c.get("type") == "text")
                else:  # OpenAI-compatible: openai, openrouter, groq
                    body = {"model": self.model, "messages": [{"role": "user", "content": [
                        {"type": "text", "text": PROMPT + JSON_HINT},
                        {"type": "image_url", "image_url": {"url": f"data:image/jpeg;base64,{b64}",
                                                            "detail": "high"}}]}],
                        }
                    if self.kind == "openai" and not getattr(self, "no_effort", False):
                        body["reasoning_effort"] = "low"     # plain copying needs little thinking: faster
                    if not getattr(self, "no_json_mode", False):
                        body["response_format"] = {"type": "json_object"}
                    if self.kind == "openai":
                        body["max_completion_tokens"] = 16000
                    else:
                        body["max_tokens"] = 8000
                        body["temperature"] = 0
                    data = _post(self.base + "/chat/completions", body, {"Authorization": f"Bearer {self.key}"})
                    if data.get("error"):
                        raise urllib.error.HTTPError(self.base, int(data["error"].get("code") or 500),
                                                     str(data["error"].get("message")), {}, None)
                    text = ((data.get("choices") or [{}])[0].get("message") or {}).get("content") or ""
                result = parse_json(text)
                limiter.ok()
                return result
            except urllib.error.HTTPError as e:
                if e.fp is not None:
                    code, msg = _http_error(e)
                else:
                    code, msg = e.code, str(e.msg)
                if code == 400 and "reasoning" in msg.lower() and not getattr(self, "no_effort", False):
                    self.no_effort = True                 # model without reasoning_effort: retry without it
                    continue
                if code == 400 and ("response_format" in msg or "json_object" in msg) \
                        and not getattr(self, "no_json_mode", False):
                    self.no_json_mode = True              # some models reject json mode: retry without it
                    continue
                _classify(code, msg)
                err = f"HTTP {code}: {msg[:150]}"
                if code == 429:
                    limiter.too_many(None)
                    if limiter.note_429():
                        print(f"    {self.name}: raftaar roki gayi (429), aahista kar raha hoon...", flush=True)
                    continue
            except (urllib.error.URLError, TimeoutError, json.JSONDecodeError, GeminiError, OSError, ValueError) as e:
                err = str(e)[:200]
            if attempt < tries - 1:
                time.sleep(min(4 * (attempt + 1), 20))
        raise GeminiError(err)


def build_engines(root: Path, first_gemini_model: str | None = None, explicit_key: str | None = None) -> list[Engine]:
    env = read_env(root)
    engines: list[Engine] = []
    gkeys = []
    for k in [explicit_key, env.get("GEMINI_API_KEY")] + [env.get(f"GEMINI_API_KEY_{i}") for i in range(2, 10)]:
        if k and k not in gkeys:
            gkeys.append(k)
    # Accuracy first: only the chosen Gemini model (default gemini-3.5-flash, the more accurate one).
    # The weaker/faster ones join only when ALLOW_WEAKER_MODELS=1 is in .env.
    weaker = env.get("ALLOW_WEAKER_MODELS", "").strip() in ("1", "true", "yes")
    models = [first_gemini_model or "gemini-3.5-flash"]
    models += [m for m in STRONG_GEMINI if m not in models]
    if weaker:
        models += [m for m in GEMINI_MODELS if m not in models]
    for mi, m in enumerate(models):        # best model on every key first, then the next model
        for ki, k in enumerate(gkeys, start=1):
            engines.append(Engine(f"Gemini key{ki} {m}", "gemini", k, m))
        if mi == 0 and env.get("OPENAI_API_KEY"):
            # Paid OpenAI right after the free best-Gemini limits: no daily limit, so the work never stops.
            # Newest first; a model name this account does not have (404) is skipped automatically.
            names = [env["OPENAI_MODEL"]] if env.get("OPENAI_MODEL") else OPENAI_MODELS
            okeys = list(reversed(env.get("_all_OPENAI_API_KEY") or [env["OPENAI_API_KEY"]]))
            for oi, ok in enumerate(okeys, start=1):          # every OpenAI key in .env: a dead one is skipped
                tag = f" key{oi}" if len(okeys) > 1 else ""
                for om in names:
                    engines.append(Engine(f"OpenAI{tag} {om}", "openai", ok, om, "https://api.openai.com/v1"))
    if env.get("GROQ_API_KEY") and weaker:
        for m in [env.get("GROQ_MODEL")] if env.get("GROQ_MODEL") else ["qwen/qwen3.6-27b",
                                                                         "meta-llama/llama-4-scout-17b-16e-instruct"]:
            engines.append(Engine(f"Groq {m}", "groq", env["GROQ_API_KEY"], m, "https://api.groq.com/openai/v1"))
    if env.get("OPENROUTER_API_KEY") and weaker:
        m = env.get("OPENROUTER_MODEL", "openrouter/free")
        engines.append(Engine(f"OpenRouter {m}", "openrouter", env["OPENROUTER_API_KEY"], m,
                              "https://openrouter.ai/api/v1"))
    if env.get("ANTHROPIC_API_KEY"):
        m = env.get("ANTHROPIC_MODEL", "claude-haiku-5-5")
        engines.append(Engine(f"Claude {m}", "anthropic", env["ANTHROPIC_API_KEY"], m))
    return engines


def next_reset(now: float | None = None) -> float:
    """Gemini daily limits reset at midnight Pacific time (= 13:00 Pakistan in winter, 12:00 in summer)."""
    import datetime as dt
    try:
        from zoneinfo import ZoneInfo
        pac = ZoneInfo("America/Los_Angeles")
        t = dt.datetime.fromtimestamp(now or time.time(), pac)
        nxt = (t + dt.timedelta(days=1)).replace(hour=0, minute=0, second=0, microsecond=0)
        return nxt.timestamp() + 5 * 60
    except Exception:  # noqa: BLE001  (no tz data: assume UTC-8)
        n = now or time.time()
        day = 86400
        return (int((n - 8 * 3600) // day) + 1) * day + 8 * 3600 + 5 * 60


class EngineChain:
    """All threads use the current engine; when it is exhausted everyone moves to the next one.

    wait_for_reset=True: when every engine has hit its daily limit, wait (window stays open) until the
    limits reset and carry on by itself - the run never needs to be restarted by hand."""

    def __init__(self, engines: list[Engine], wait_for_reset: bool = False):
        self.engines = engines
        self.idx = 0
        self.lock = threading.Lock()
        self.reasons: list[str] = []
        self.dead: set[int] = set()        # bad key / model: never retried
        self.wait_for_reset = wait_for_reset
        self.resume_at = 0.0

    @property
    def current(self) -> Engine | None:
        return self.engines[self.idx] if self.idx < len(self.engines) else None

    def _advance(self):
        self.idx += 1
        while self.idx < len(self.engines) and self.idx in self.dead:
            self.idx += 1

    def ask(self, img: bytes, limiter) -> tuple[dict, str]:
        while True:
            with self.lock:
                eng = self.current
                usable = [i for i in range(len(self.engines)) if i not in self.dead]
                if eng is None and self.wait_for_reset and usable:
                    if not self.resume_at:
                        self.resume_at = next_reset()
                        print(f"\n>>> Aaj ki SAB limits khatam. Kaam ruka nahi: "
                              f"{time.strftime('%d-%m %H:%M', time.localtime(self.resume_at))} baje khud dobara "
                              f"shuru hoga. Window KHULI rakhein aur computer ko sone (sleep) na dein.\n", flush=True)
                    wait = self.resume_at - time.time()
                    if wait <= 0:
                        self.idx = min(usable)
                        self.resume_at = 0.0
                        print(f">>> Nayi limit mil gayi, {self.current.name} se dobara shuru\n", flush=True)
                        continue
            if eng is None:
                if self.wait_for_reset and usable:
                    time.sleep(min(60, max(1, wait)))
                    continue
                raise GeminiError("HTTP 429 DAILY: SAB AI services ki limit khatam ya keys ghalat: "
                                  + " | ".join(self.reasons[-4:])
                                  + "  -> kal chalayein ya .env mein aur keys dalein (jo safhe ho chuke mehfooz hain).")
            try:
                return eng.ask(img, limiter), eng.name
            except Exhausted as e:
                with self.lock:
                    if self.current is eng:          # first thread to notice moves the queue on
                        self.reasons.append(f"{eng.name}: {str(e)[:120]}")
                        if "DAILY" not in str(e) and "limit khatam" not in str(e):
                            self.dead.add(self.idx)  # wrong key / model: skip for good
                            if "HTTP 401" in str(e) or "paise/credit" in str(e):
                                # the key itself is bad: skip it on every model at once
                                self.dead.update(i for i, x in enumerate(self.engines) if x.key == eng.key)
                        self._advance()
                        nxt = self.current
                        print(f"\n>>> {eng.name} band ({str(e)[:110]})", flush=True)
                        print(f">>> ab {nxt.name} se parh raha hoon\n" if nxt else ">>> aaj ke liye koi AI service nahi bachi\n",
                              flush=True)
                        limiter.gap = limiter.min_gap
