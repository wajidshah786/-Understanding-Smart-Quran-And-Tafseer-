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
