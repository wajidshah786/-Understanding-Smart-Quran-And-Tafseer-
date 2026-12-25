# Tafseer JSON Format (offline + online)

Jin tafseeron ka data kisi online API par nahi hai (Zia-ul-Quran, Tibyan-ul-Quran, Tafsir Mazhari,
ya Urdu Ma'ariful Quran / Urdu Jalalayn), un ka poora matn JSON files mein rakhein. App inhein
**offline** (APK ke andar) bhi parhti hai aur **online** (aapke GitHub se download karke) bhi.

## 0. Sab se aasaan tareeqa: 7-tafseer database (scripts/build_tafsir_db.py)

| tafsirId | Kitaab | Kahan se |
|---|---|---|
| `mukhtasar`, `maarif`, `tanwir` | Al-Mukhtasar, Ma'ariful Quran, Tanwir al-Miqbas | **Online** (API, English) — APK mein nahi |
| `asbab` | Asbab al-Nuzul (Wahidi) | **Offline** DB — saaf kiya hua (online wale mein Qushayri ka text mila hua hai) |
| `tibyan`, `mazhari`, `zia` | Tibyan, Mazhari, Zia-ul-Quran | **Offline** DB — aapki JSON files se |

Aapka kaam: har surah ki Urdu file yahan rakhein
```
scripts/raw_urdu_json/tibyan/1.json ... 114.json
scripts/raw_urdu_json/mazhari/...
scripts/raw_urdu_json/zia/...
```
format: `[{"ayah": 1, "text": "..."}, {"ayah": 2, "to": 5, "text": "..."}]`

Phir chalayein:
```bash
python scripts/build_tafsir_db.py --all --only tibyan mazhari zia --force
```
Yeh `app/src/main/assets/databases/tafsir_database.db` mein daal dega. Kisi online kitaab (jaise `maarif`)
ki Urdu file `raw_urdu_json/maarif/` mein rakhenge to woh bhi offline Urdu ban jayegi.

**Pehle se install shuda app ko naya data dikhane ke liye:** `scripts/build_tafsir_db.py` mein `DB_VERSION`
aur `TafsirDatabase.kt` mein `VERSION` dono ek barha dein (1 → 2).

Neeche wala per-surah `assets/tafsir/` JSON tareeqa bhi chalta hai (bina script ke seedha file daalna).

## 1. Folder structure

Har surah ki alag file:

```
app/src/main/assets/tafsir/<scholar_key>/<ur|en>/<surah_number>.json
```

Misaal:

```
app/src/main/assets/tafsir/zia_ul_quran/ur/1.json
app/src/main/assets/tafsir/zia_ul_quran/ur/2.json
...
app/src/main/assets/tafsir/zia_ul_quran/ur/114.json
```

| Tafseer | `scholar_key` |
|---|---|
| Zia-ul-Quran | `zia_ul_quran` |
| Tibyan-ul-Quran | `tibyan_ul_quran` |
| Tafsir Mazhari | `tafsir_mazhari` |
| Ma'ariful Quran | `maariful_quran` |
| Al-Jalalayn | `al_jalalayn` |
| (koi bhi doosri) | enum ka naam lowercase, e.g. `ibn_kathir` |

`ur` = Urdu, `en` = English.

## 2. File ka format

```json
{
  "scholar": "zia_ul_quran",
  "language": "ur",
  "surah": 2,
  "source": "Tafsir Zia-ul-Quran, Zia-ul-Quran Publications, Lahore, Jild 1, safha 20–45",
  "ayahs": [
    { "ayah": 1, "text": "آیت 1 کی پوری تفسیر یہاں..." },
    { "ayah": 2, "text": "آیت 2 کی پوری تفسیر..." },
    { "ayah": 3, "to": 5, "text": "اگر کتاب میں آیات 3 تا 5 کی تفسیر ایک ساتھ ہے تو 'to' لکھیں" }
  ]
}
```

- `ayah` (zaroori): ayat number.
- `text` (zaroori): tafseer ka matn, bilkul kitaab ke mutabiq. Naya paragraph ke liye `\n\n`.
- `to` (optional): agar kitaab mein kai aayaat ki tafseer ek saath hai. App har ayat par wahi text dikhayegi, saath note lagayegi.
- `scholar`, `language`, `surah`, `source`: app inhein parhti nahi, lekin **`source` zaroor likhein** (kitaab, publisher, jild, safha). Thesis aur copyright dono ke liye yahi aapka hawala hai.

Chhota format bhi chalta hai: `{"1": "text", "2": "text"}`.

File **UTF-8** mein save karein, warna Urdu kharab ho jayegi.

## 3. Online (bina naya APK banaye update)

Same folder (`tafsir/...`) GitHub repo mein daal dein. Phir
`app/src/main/java/com/example/data/local/TafsirJsonStore.kt` mein:

```kotlin
var REMOTE_BASE_URL: String = "https://raw.githubusercontent.com/<username>/<repo>/main/tafsir/"
```

App pehle APK ke andar dekhti hai. Wahan file na ho to GitHub se download karti hai aur phone mein
save kar leti hai, taake agli dafa offline chale.

## 4. Check karna

```bash
python tools/validate_tafsir_json.py app/src/main/assets/tafsir
```

Script batati hai ke kaunsi file kharab hai, kaunsi aayaat missing hain, aur `source` likha hai ya nahi.

## 5. Size ka khayal

Poori Urdu tafseer 10–40 MB tak ho sakti hai. Teen tafseeren APK mein daalne se APK bara ho jayega.
Agar size masla bane to sirf GitHub (online) wala tareeqa rakhein.

## 6. Copyright

Zia-ul-Quran, Tibyan-ul-Quran aur Mazhari ke Urdu nuskhay publishers ki milkiyat hain. FYP/demo ke
liye hawale (`source`) ke saath theek hai, lekin Play Store par dalne se pehle publisher se ijazat lein.

## 7. PDF se JSON (`tools/pdf_to_tafsir_json.py`)

Agar tafseer PDF mein hai, to yeh script use parh kar har surah ki alag JSON file bana deti hai
(isi format mein jo upar likha hai). Har surah poori hoti hai: ayat 1 se aakhri ayat tak sab cover.

```bash
pip install pdfplumber

# 1) Pehle check karein text sahi nikal raha hai (har page ki .txt file banti hai)
python tools/pdf_to_tafsir_json.py zia_jild1.pdf --scholar zia --inspect

# 2) Poori kitaab (kai jildein tarteeb se)
python tools/pdf_to_tafsir_json.py zia_jild1.pdf zia_jild2.pdf zia_jild3.pdf --scholar zia \
    --source "Tafsir Zia-ul-Quran, Zia-ul-Quran Publications, Lahore"

# 3) Database dobara banayein
python scripts/build_tafsir_db.py --all --only zia --force
```

- Output: `scripts/raw_urdu_json/<scholar>/<surah>.json`. `--format assets` dein to
  `app/src/main/assets/tafsir/<scholar>/<lang>/` mein banti hai.
- Surah heading (`سورۃ البقرۃ`, `Surah Al-Baqarah`) aur ayat number (`﴿٥﴾`, `۝٥`, `آیت 5`, `آیات 6 تا 7`) khud pakadti hai.
  English kitaab mein `(5)` wale number ho to `--paren-markers` lagayein.
- Jahan kitaab ne kai aayaat ki tafseer ek saath likhi ho, wahan item mein `"to"` lagta hai.
- Har run ke baad `_report_<folder>.json` dekhein: kis surah mein marker kam mile, kahan bari range bani.
- Scanned (tasveer wali) PDF: `--ocr force` (pytesseract + Tesseract `urd`/`ara` chahiye).
- Heading na pakdi jaye: `--surah-pages "1:5,2:9,3:140"` (surah:page). Do column: `--columns 2`.
  Header/footer kaatne ke liye: `--crop-top 0.08 --crop-bottom 0.06`.

### Aasan tareeqa (bina command ke)

Project folder mein `PDF_SE_JSON.bat` par double-click karein (ya PDF ko us par drag karein):
PDF chunein → tafseer ka naam → "JSON Banao" → baen taraf surah chunein → "Copy" → paste.
"Database update karo" button `build_tafsir_db.py` chala deta hai.

Script sirf tafseer aur surah ka hissa leti hai. Pehli surah se pehle ka sab (title, fehrist,
muqaddama), hashiya (neeche chhote font wali lines), header/footer/page number, fehrist/kitabiyat/
ishtehar wale safhe, aur har nayi jild ke shuru ke safhe chhor deti hai.

### Scanned PDF (tasveer wali) — Gemini se

Agar PDF mein text select nahi hota (scan), to script khud pehchan leti hai aur har safha Gemini ko
bhejti hai (key `.env` ke `GEMINI_API_KEY` se). Gemini sirf tafseer ka text deta hai; header, page
number, hashiya, Quran ka Arabic/tarjuma dabba, fehrist/muqaddama wale safhe chhor deta hai.
Har safhe ka nateeja `scripts/raw_urdu_json/_ocr_<scholar>/` mein mehfooz hota hai: run rok kar dobara
chalayein to wahin se shuru hota hai, koi safha dobara nahi bhejta. Pehle 20–30 safhon par test karein
(window mein "Sirf yeh safhe": `30-50`).
