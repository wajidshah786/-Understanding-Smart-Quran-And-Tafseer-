#!/usr/bin/env python3
"""PDF se Tafseer JSON - aasan window (double-click: PDF_SE_JSON.bat).

1. "PDF chunein" se tafseer ki PDF (ya kai jildein) chunein
2. Tafseer ka naam chunein (zia, tibyan, mazhari ...)
3. "JSON Banao" dabayein
4. Baen taraf surah par click karein -> us ki JSON dikhegi -> "Copy" dabayein aur jahan chahein paste karein

Andar se yeh tools/pdf_to_tafsir_json.py hi chalata hai.
"""
from __future__ import annotations

import json
import os
import queue
import time
import re
import subprocess
import sys
import threading
import tkinter as tk
from pathlib import Path
from tkinter import filedialog, messagebox, ttk

ROOT = Path(__file__).resolve().parent.parent
SCRIPT = ROOT / "tools" / "pdf_to_tafsir_json.py"
BUILD = ROOT / "scripts" / "build_tafsir_db.py"
SCHOLARS = ["zia", "tibyan", "mazhari", "maarif", "ibn_kathir", "jalalayn"]
SURAH_NAMES_UR = [
    "الفاتحہ", "البقرہ", "آل عمران", "النساء", "المائدہ", "الانعام", "الاعراف", "الانفال", "التوبہ", "یونس",
    "ہود", "یوسف", "الرعد", "ابراہیم", "الحجر", "النحل", "بنی اسرائیل", "الکہف", "مریم", "طہ", "الانبیاء",
    "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنکبوت", "الروم", "لقمان",
    "السجدہ", "الاحزاب", "سبا", "فاطر", "یس", "الصافات", "ص", "الزمر", "المؤمن", "حم السجدہ", "الشوری",
    "الزخرف", "الدخان", "الجاثیہ", "الاحقاف", "محمد", "الفتح", "الحجرات", "ق", "الذاریات", "الطور",
    "النجم", "القمر", "الرحمن", "الواقعہ", "الحدید", "المجادلہ", "الحشر", "الممتحنہ", "الصف", "الجمعہ",
    "المنافقون", "التغابن", "الطلاق", "التحریم", "الملک", "القلم", "الحاقہ", "المعارج", "نوح", "الجن",
    "المزمل", "المدثر", "القیامہ", "الدہر", "المرسلات", "النبا", "النازعات", "عبس", "التکویر", "الانفطار",
    "المطففین", "الانشقاق", "البروج", "الطارق", "الاعلی", "الغاشیہ", "الفجر", "البلد", "الشمس", "اللیل",
    "الضحی", "الم نشرح", "التین", "العلق", "القدر", "البینہ", "الزلزال", "العادیات", "القارعہ", "التکاثر",
    "العصر", "الہمزہ", "الفیل", "قریش", "الماعون", "الکوثر", "الکافرون", "النصر", "اللہب", "الاخلاص",
    "الفلق", "الناس",
]


def engine_names():
    sys.path.insert(0, str(ROOT / "tools"))
    try:
        import ocr_engines
        return [e.name for e in ocr_engines.build_engines(ROOT)]
    except Exception:  # noqa: BLE001
        return []


ENV_TEMPLATE = """# AI keys for reading scanned PDFs (tools/pdf_tafsir_gui.py). One per line, no spaces.
# Ek ki limit khatam ho to tool khud agli use karta hai. Jitni zyada keys, utna kam rukega.
GEMINI_API_KEY=
# GEMINI_API_KEY_2=        (doosre Google account ki key: aistudio.google.com/apikey)
# Groq / OpenRouter ka Urdu kamzor hai: sirf tab istemal hon jab ALLOW_WEAKER_MODELS=1 likha ho.
# GROQ_API_KEY=            (free: console.groq.com/keys)
# OPENROUTER_API_KEY=      (free models: openrouter.ai/keys)
# ANTHROPIC_API_KEY=       (paid)
# OPENAI_API_KEY=          (paid)
"""


class App(tk.Tk):
    def __init__(self, pdfs):
        super().__init__()
        self.title("PDF se Tafseer JSON")
        self.geometry("1100x720")
        self.minsize(900, 600)
        self.pdfs: list[str] = list(pdfs)
        self.q: queue.Queue = queue.Queue()
        self.running = False

        top = ttk.Frame(self, padding=8)
        top.pack(fill="x")

        # row 0: PDFs
        ttk.Button(top, text="1) PDF chunein", command=self.pick).grid(row=0, column=0, sticky="w")
        self.pdf_label = ttk.Label(top, text="", width=95)
        self.pdf_label.grid(row=0, column=1, columnspan=6, sticky="w", padx=6)

        # row 1: options
        ttk.Label(top, text="2) Tafseer:").grid(row=1, column=0, sticky="w", pady=6)
        self.scholar = ttk.Combobox(top, values=SCHOLARS, width=14)
        self.scholar.set("zia")
        self.scholar.grid(row=1, column=1, sticky="w")
        ttk.Label(top, text="Zubaan:").grid(row=1, column=2, sticky="e")
        self.lang = ttk.Combobox(top, values=["ur", "en", "ar"], width=5, state="readonly")
        self.lang.set("ur")
        self.lang.grid(row=1, column=3, sticky="w")
        ttk.Label(top, text="Kitaab / publisher:").grid(row=1, column=4, sticky="e")
        self.source = ttk.Entry(top, width=40)
        self.source.grid(row=1, column=5, sticky="w")

        # row 2: checkboxes
        self.ocr = tk.BooleanVar(value=True)
        self.cols = tk.BooleanVar(value=False)
        self.foot = tk.BooleanVar(value=False)
        self.assets = tk.BooleanVar(value=False)
        self.redo = tk.BooleanVar(value=True)
        ttk.Checkbutton(top, text="Scanned PDF (AI se parho)", variable=self.ocr).grid(row=2, column=1, sticky="w")
        ttk.Checkbutton(top, text="Page par 2 column", variable=self.cols).grid(row=2, column=2, columnspan=2, sticky="w")
        ttk.Checkbutton(top, text="Hashiya bhi rakho", variable=self.foot).grid(row=2, column=4, sticky="w")
        ttk.Checkbutton(top, text="App assets folder mein", variable=self.assets).grid(row=2, column=5, sticky="w")

        ttk.Label(top, text="Pehla model:").grid(row=1, column=6, sticky="e")
        self.model = ttk.Combobox(top, width=30, values=[
            "gemini-3.5-flash  (sab se sahi - recommended)"])
        self.model.current(0)
        self.model.grid(row=1, column=7, sticky="w")
        ttk.Label(top, text="Raftaar:").grid(row=3, column=6, sticky="e")
        self.speed = ttk.Combobox(top, width=30, state="readonly", values=[
            "Aahista (4 ek saath, free key)", "Tez (12 safhe ek saath)", "Bohot tez (24 ek saath, paid key)"])
        self.speed.current(0)
        self.speed.grid(row=3, column=7, sticky="w")
        ttk.Checkbutton(top, text="Lite wale safhe behtar model se dobara", variable=self.redo).grid(
            row=4, column=6, columnspan=2, sticky="w")
        ttk.Label(top, text="Sirf yeh safhe (test):").grid(row=2, column=6, sticky="e")
        self.pages = ttk.Entry(top, width=10)
        self.pages.grid(row=2, column=7, sticky="w")
        names = engine_names()
        txt = ("AI services: " + "  →  ".join(n.replace("Gemini key", "Gemini") for n in names)) if names else \
            "Koi AI key nahi mili - '.env (keys)' button se GEMINI_API_KEY / GROQ_API_KEY wagera likhein"
        ttk.Label(top, text=txt[:230], foreground="#0a6" if names else "#c00").grid(
            row=4, column=0, columnspan=8, sticky="w", pady=(4, 0))

        # row 3: action buttons
        bar = ttk.Frame(top)
        bar.grid(row=3, column=0, columnspan=7, sticky="w", pady=(6, 0))
        self.go = ttk.Button(bar, text="3) JSON Banao", command=self.run)
        self.go.pack(side="left")
        ttk.Button(bar, text="Text check karo (inspect)", command=lambda: self.run(inspect=True)).pack(side="left", padx=6)
        ttk.Button(bar, text="Folder kholo", command=self.open_folder).pack(side="left", padx=6)
        ttk.Button(bar, text="Database update karo", command=self.build_db).pack(side="left", padx=6)
        ttk.Button(bar, text=".env (keys)", command=self.open_env).pack(side="left", padx=6)
        self.status = ttk.Label(bar, text="", foreground="#0a6")
        self.status.pack(side="left", padx=12)

        # progress
        prog = ttk.Frame(self, padding=(8, 0))
        prog.pack(fill="x")
        self.bar = ttk.Progressbar(prog, mode="determinate", maximum=100)
        self.bar.pack(side="left", fill="x", expand=True)
        self.prog_label = ttk.Label(prog, text="", width=60)
        self.prog_label.pack(side="left", padx=8)

        # log at the bottom (packed before the body so it always stays visible)
        self.log_box = tk.Text(self, height=6, font=("Consolas", 9), bg="#111", fg="#ddd")
        self.log_box.pack(side="bottom", fill="x", padx=8, pady=(0, 8))

        # body: surah list | json view
        body = ttk.PanedWindow(self, orient="horizontal")
        body.pack(fill="both", expand=True, padx=8, pady=(0, 8))
        left = ttk.Frame(body)
        ttk.Label(left, text="4) Surah chunein").pack(anchor="w")
        self.lst = tk.Listbox(left, width=34, font=("Segoe UI", 11), exportselection=False)
        self.lst.pack(fill="both", expand=True)
        self.lst.bind("<<ListboxSelect>>", self.show)
        body.add(left, weight=1)

        right = ttk.Frame(body)
        rbar = ttk.Frame(right)
        rbar.pack(fill="x")
        ttk.Button(rbar, text="Copy (poori JSON)", command=self.copy).pack(side="left")
        ttk.Button(rbar, text="Copy (sirf tafseer text)", command=self.copy_text).pack(side="left", padx=6)
        self.info = ttk.Label(rbar, text="")
        self.info.pack(side="left", padx=10)
        self.txt = tk.Text(right, wrap="word", font=("Segoe UI", 12), undo=False)
        sb = ttk.Scrollbar(right, command=self.txt.yview)
        self.txt.configure(yscrollcommand=sb.set)
        sb.pack(side="right", fill="y")
        self.txt.pack(fill="both", expand=True)
        body.add(right, weight=4)


        self.refresh_pdf_label()
        self.after(150, self.poll)
        self.scholar.bind("<<ComboboxSelected>>", lambda e: self.load_list())
        self.lang.bind("<<ComboboxSelected>>", lambda e: self.load_list())
        self.load_list()

    # ------------------------------------------------------------------
    def out_dir(self) -> Path:
        sch = self.scholar.get().strip() or "zia"
        if self.assets.get():
            return ROOT / "app" / "src" / "main" / "assets" / "tafsir" / sch / self.lang.get()
        return ROOT / "scripts" / "raw_urdu_json" / sch

    def refresh_pdf_label(self):
        self.pdf_label.config(text="  →  ".join(f"{i}) {Path(p).name}" for i, p in enumerate(self.pdfs, 1))
                              or "(abhi koi PDF nahi chuni - kai jildein ek saath chun sakte hain, Ctrl daba kar)")

    def pick(self):
        files = filedialog.askopenfilenames(title="Tafseer ki PDF chunein (jild 1, 2, ... tarteeb se)",
                                            filetypes=[("PDF", "*.pdf")])
        if files:
            self.pdfs = sorted(files, key=lambda f: [int(t) if t.isdigit() else t.lower()
                                                     for t in re.split(r"(\d+)", Path(f).name)])
            self.refresh_pdf_label()

    def log(self, s: str):
        self.log_box.insert("end", s)
        self.log_box.see("end")

    # ------------------------------------------------------------------
    def run(self, inspect=False):
        if self.running:
            return
        if not self.pdfs:
            messagebox.showinfo("PDF", "Pehle PDF chunein.")
            return
        cmd = [sys.executable, "-u", str(SCRIPT), *self.pdfs, "--scholar", self.scholar.get().strip() or "zia",
               "--lang", self.lang.get(), "--out", str(self.out_dir()),
               "--ocr", "gemini" if self.ocr.get() else "auto", "--wait-for-reset"]
        if self.redo.get():
            cmd += ["--redo-weak"]
        cmd += ["--gemini-model", self.model.get().split()[0],
                "--workers", {"T": "12", "B": "24", "A": "4"}[self.speed.get()[:1]]]
        if self.pages.get().strip():
            cmd += ["--pages", self.pages.get().strip()]
        if self.source.get().strip():
            cmd += ["--source", self.source.get().strip()]
        if self.cols.get() and not self.ocr.get():
            cmd += ["--columns", "2"]
        if self.foot.get():
            cmd += ["--keep-footnotes"]
        if self.lang.get() == "en":
            cmd += ["--paren-markers"]
        if inspect:
            cmd += ["--inspect"]
        self.start(cmd, after=self.inspect_done if inspect else self.done)

    def build_db(self):
        if self.running:
            return
        sch = self.scholar.get().strip() or "zia"
        self.start([sys.executable, "-u", str(BUILD), "--all", "--only", sch, "--force"], after=lambda rc: None)

    def start(self, cmd, after):
        self.running = True
        self.go.config(state="disabled")
        self.status.config(text="Kaam ho raha hai... jo surah tayyar hogi woh foran list mein aa jayegi. "
                                "Band karke dobara chalayein to wahin se shuru hoga.", foreground="#a60")
        self.bar["value"] = 0
        self.prog_label.config(text="shuru ho raha hai...")
        self.log_box.delete("1.0", "end")
        self.after_cb = after

        def work():
            env = dict(os.environ, PYTHONIOENCODING="utf-8")
            try:
                p = subprocess.Popen(cmd, cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                                     text=True, encoding="utf-8", errors="replace", env=env,
                                     creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
                logf = ROOT / "scripts" / "raw_urdu_json" / f"_log_{self.scholar.get().strip() or 'zia'}.txt"
                logf.parent.mkdir(parents=True, exist_ok=True)
                with open(logf, "a", encoding="utf-8") as lf:
                    lf.write(f"\n===== {time.strftime('%Y-%m-%d %H:%M:%S')} =====\n")
                    lf.write("ARGS: " + " ".join(cmd[3:]) + "\n")
                    for line in p.stdout:
                        self.q.put(("log", line))
                        lf.write(f"{time.strftime('%H:%M:%S')} {line}")
                        lf.flush()
                rc = p.wait()
            except Exception as e:  # noqa: BLE001
                self.q.put(("log", f"\nError: {e}\n"))
                rc = 1
            self.q.put(("done", rc))

        threading.Thread(target=work, daemon=True).start()

    def poll(self):
        try:
            while True:
                kind, val = self.q.get_nowait()
                if kind == "log":
                    self.log(val)
                    self.track(val)
                else:
                    self.running = False
                    self.go.config(state="normal")
                    ok = val == 0
                    self.status.config(text="Mukammal ho gaya" if ok else "Masla aaya, neeche log dekhein",
                                       foreground="#0a6" if ok else "#c00")
                    self.after_cb(val)
        except queue.Empty:
            pass
        self.after(150, self.poll)

    def track(self, line: str):
        """Progress bar / time left from lines like '[120/810] safha 145: ... | 85 safhe/minute, baqi ~8 min'."""
        m = re.search(r"\[(\d+)/(\d+)\].*?(\d+) safhe/minute, baqi ~(\d+) min", line)
        if m:
            done, todo, speed, left = map(int, m.groups())
            self.bar["value"] = 100 * done / max(todo, 1)
            self.prog_label.config(text=f"{done}/{todo} safhe  |  {speed} safhe/minute  |  baqi ~{left} minute")
        m = re.search(r"(\d+) pehle se parhe hue, (\d+) Gemini ko", line)
        if m:
            self.prog_label.config(text=f"{m.group(1)} safhe pehle se tayyar, {m.group(2)} parhne hain...")
        if "429" in line:
            self.status.config(text="Google requests rok raha hai (key ki limit). "
                                    + ("AAJ ki limit khatam - kal chalayein ya doosri key." if "DAILY" in line
                                       else "Tool khud aahista ho kar chal raha hai."), foreground="#c00")
        if line.startswith("SURAH_READY"):
            sel = self.lst.curselection()
            self.load_list()
            if sel and sel[0] < self.lst.size():
                self.lst.selection_set(sel[0])
            n = line.split()[1]
            self.status.config(text=f"Surah {n} tayyar ho gayi - list mein click karke copy kar sakte hain "
                                    f"(baqi kaam jaari hai)", foreground="#0a6")

    def done(self, rc):
        self.bar["value"] = 100 if rc == 0 else self.bar["value"]
        self.load_list()
        rp = ROOT / "scripts" / "raw_urdu_json" / f"_report_{self.scholar.get().strip() or 'zia'}.json"
        if rc == 0 and rp.is_file():
            try:
                r = json.loads(rp.read_text(encoding="utf-8"))
                inc = r.get("incomplete") or {}
                nf = r.get("not_found_1_114") or []
                msg = f"Mukammal surahs: {len(r.get('complete', []))}\n"
                if inc:
                    msg += ("\nADHOORI (kuch safhe parhe nahi gaye, in ki file nahi bani):\n"
                            + "\n".join(f"  surah {n}: safhe {p}" for n, p in inc.items())
                            + "\n\n'JSON Banao' dobara dabayein - sirf yeh safhe jayenge.\n")
                if not inc and not nf:
                    msg += "\nPOORI TAFSEER 114/114 mukammal."
                elif nf and len(nf) < 114:
                    msg += f"\nAbhi nahi mili: {len(nf)} surahs (baqi jildein shamil karein)."
                if r.get("complete"):
                    messagebox.showinfo("Nateeja", msg)
            except Exception:  # noqa: BLE001
                pass
        if rc == 0 and not self.lst.size():
            self.status.config(text="Koi surah nahi mili: yeh safhe muqaddama/fehrist the. Aage ke safhe chalayein.",
                               foreground="#c00")
            messagebox.showinfo("Abhi koi surah nahi mili",
                                "Jo safhe parhe gaye woh surah se pehle ke hain (muqaddama, fehrist).\n\n"
                                "'Sirf yeh safhe' khaali chhor kar dobara 'JSON Banao' dabayein (poori kitaab),\n"
                                "ya aage ki range dein jaise 40-80.\n\n"
                                "Jo safhe pehle parhe ja chuke hain woh dobara nahi bheje jayenge.")
        if rc == 0 and self.lst.size():
            self.lst.selection_set(0)
            self.show()

    def inspect_done(self, rc):
        d = ROOT / "scripts" / "raw_urdu_json" / f"_pages_{self.scholar.get().strip() or 'zia'}"
        if rc == 0 and d.is_dir():
            self.open_path(d)

    # ------------------------------------------------------------------
    def load_list(self):
        self.lst.delete(0, "end")
        self.files = []
        d = self.out_dir()
        if not d.is_dir():
            return
        rep = {}
        rp = ROOT / "scripts" / "raw_urdu_json" / f"_report_{self.scholar.get().strip() or 'zia'}.json"
        if rp.is_file():
            try:
                rep = json.loads(rp.read_text(encoding="utf-8")).get("surahs", {})
            except Exception:  # noqa: BLE001
                rep = {}
        for f in sorted(d.glob("*.json"), key=lambda f: int(f.stem) if f.stem.isdigit() else 999):
            if not f.stem.isdigit():
                continue
            n = int(f.stem)
            r = rep.get(str(n), {})
            mark = ""
            if r and (r.get("markers_found", 0) < 0.6 * r.get("ayahs", 1) or r.get("big_ranges")):
                mark = "  (ayat check)"
            if r and (r.get("unreadable") or r.get("doubled")):
                mark += f"  [?]{r.get('unreadable', 0)} dohre {r.get('doubled', 0)}"
            self.lst.insert("end", f"{n:>3}. {SURAH_NAMES_UR[n - 1]}{mark}")
            self.files.append(f)

    def current(self):
        sel = self.lst.curselection()
        return self.files[sel[0]] if sel else None

    def show(self, _e=None):
        f = self.current()
        if not f:
            return
        data = json.loads(f.read_text(encoding="utf-8"))
        self.txt.delete("1.0", "end")
        self.txt.insert("1.0", json.dumps(data, ensure_ascii=False, indent=1))
        items = data.get("ayahs", [])
        self.info.config(text=f"Surah {data.get('surah')}: {len(items)} hisse, "
                              f"{sum(len(i.get('text', '')) for i in items):,} huroof, pages {data.get('pages')}")

    def clip(self, s: str, what: str):
        self.clipboard_clear()
        self.clipboard_append(s)
        self.update()
        self.status.config(text=f"{what} copy ho gaya, ab paste karein (Ctrl+V)", foreground="#0a6")

    def copy(self):
        f = self.current()
        if f:
            self.clip(f.read_text(encoding="utf-8"), f"Surah {f.stem} ki JSON")

    def copy_text(self):
        f = self.current()
        if not f:
            return
        data = json.loads(f.read_text(encoding="utf-8"))
        parts = []
        if data.get("intro"):
            parts.append(data["intro"])
        for it in data.get("ayahs", []):
            head = f"آیت {it['ayah']}" + (f" تا {it['to']}" if it.get("to") else "")
            parts.append(f"{head}\n{it['text']}")
        self.clip("\n\n".join(parts), f"Surah {f.stem} ki tafseer")

    def open_env(self):
        env = ROOT / ".env"
        if not env.exists():
            env.write_text(ENV_TEMPLATE, encoding="utf-8")
        else:
            txt = env.read_text(encoding="utf-8", errors="ignore")
            if "GROQ_API_KEY" not in txt:
                extra = "\n" + "\n".join(l for l in ENV_TEMPLATE.splitlines() if l.startswith("# ")) + "\n"
                env.write_text(txt.rstrip("\n") + "\n" + extra, encoding="utf-8")
        if sys.platform.startswith("win"):
            subprocess.Popen(["notepad.exe", str(env)])
        else:
            self.open_path(env)
        messagebox.showinfo(".env", "Key likh kar save karein (aage se # hata dein), phir yeh window band karke "
                                    "PDF_SE_JSON.bat dobara kholein.")

    def open_folder(self):
        d = self.out_dir()
        d.mkdir(parents=True, exist_ok=True)
        self.open_path(d)

    @staticmethod
    def open_path(p: Path):
        if sys.platform.startswith("win"):
            os.startfile(p)  # noqa: S606
        elif sys.platform == "darwin":
            subprocess.Popen(["open", str(p)])
        else:
            subprocess.Popen(["xdg-open", str(p)])


if __name__ == "__main__":
    App([a for a in sys.argv[1:] if a.lower().endswith(".pdf")]).mainloop()
