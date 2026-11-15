# Quran & Tafsir App — Project Report

Tareekh: 15 November 2026 · Android · Kotlin + Jetpack Compose · FYP (BS Computer Science)

---

## 1. Project ek nazar mein

| Cheez | Tafseel |
|---|---|
| Kya hai | Offline-first Quran app: Arabic matn (IndoPak), Urdu/English tarjuma, lafz-ba-lafz, Tajweed rang, 13 tafaseer, tilawat, Islamic AI agent, Qibla/namaz, Tasbeeh, Duain, Learning Hub |
| Code | 72 Kotlin files, **~82,300 lines** |
| Platform | minSdk 24 (Android 7) · targetSdk 36 · Compose BOM 2026.06.01 · Room 2.7 · Retrofit/Moshi · Firebase AI Logic |
| Data | 114 surahs / **6236 aayaat** · 77,597 WBW lafz · 13 tafaseer (9 online, 1 offline DB, 3 JSON ke intezar mein) · 20+ qurra |
| APK | Release (R8) **32 MB** — assets 31 MB (Mushaf PDF + JSON), 18 fonts 15 MB |
| Tests | 18 unit/Robolectric tests pass · 1 screenshot test fail (JDK masla) |

---

## 2. Architecture (MVVM)

```
Compose Screens ──> ViewModels ──> Repositories ──┬─> Assets (Quran JSON, WBW, tafsir_database.db, Mushaf PDF)
                                                  ├─> Room: AppDatabase (bookmarks, notes, progress, cache)
                                                  ├─> Room: TafsirDatabase (bundled tafaseer, read-only)
                                                  ├─> Retrofit: Quran.com, spa5k, AlQuran Cloud, Aladhan
                                                  ├─> Firebase AI Logic (Gemini) + App Check
                                                  └─> AudioCache (filesDir) / MediaPlayer / TTS
```

| Layer | Ahem files |
|---|---|
| UI | `ui/screens/*` (16 screens), `ui/components/*` (TafsirSheetContent, WBW Studio, AppDrawer…) |
| ViewModel | `QuranViewModel`, `StudyViewModel`, `IslamicAgentViewModel`, `TafsirViewModel` |
| Repository | `QuranRepository`, `UserStudyRepository`, `TafsirBookRepository` |
| Local | `AppDatabase`, `TafsirDatabase`, `QuranOfflineDataLoader`, `TafsirJsonStore`, `AudioCache`, `AppSettingsManager` |
| Remote | `QuranApiService`, `RetrofitClient`, `IslamicAgentService` |
| Utils | `TajweedHighlighter`, `QuranWordByWordEngine`, `QuranVoiceSmartFinder` |
| Tools | `scripts/build_tafsir_db.py`, `tools/quran_text/*`, `tools/validate_tafsir_json.py` |

---

## 3. Features

| Module | Kya karta hai | Internet |
|---|---|---|
| Quran Reader | Surah/Para/Mushaf PDF (620 safhay), tarjuma (Kanzul Iman, Dinpuri…), 18 Quranic fonts | Nahi |
| Lafz-ba-lafz | Har lafz ka Urdu/English matlab, lafzi audio, studio dialog | Audio: pehli dafa |
| Tajweed | Madd, ghunnah, qalqalah, ikhfa ke rang | Nahi |
| Tilawat | 20+ qurra; ek dafa sun-ne ke baad phone mein save, phir offline | Pehli dafa |
| Tafseer | 7-tafseer sheet + poora tafseer screen (13 tafaseer), AI wazahat (label ke saath) | Online kitaabon ke liye |
| Islamic AI Agent | Gemini (Firebase AI Logic), ayat ka asal matn prompt mein (grounding) | Haan |
| Qibla / Namaz | Location se auqaat (Aladhan), compass | Auqaat ke liye |
| Tasbeeh, 40 Rabbana duain, 6 Kalmay, Asma-ul-Husna | — | Nahi |
| Learning Hub / Quiz / Stats / Bookmarks / Notes | Room mein mehfooz | Nahi |

---

## 4. Tafaseer ka nizaam

| Tafseer | Zabaan | Source |
|---|---|---|
| Ibn Kathir | Urdu + English | Online (Quran.com 160/169, spa5k) |
| Ma'ariful Quran | English | Online (Quran.com 168) |
| As-Sa'di | Urdu | Online (spa5k) |
| Al-Jalalayn | English | Online (spa5k) |
| Bayan-ul-Quran (Dr. Israr) | Urdu | Online |
| Tazkir-ul-Quran (Wahiduddin Khan) | Urdu + English | Online |
| Fi Zilal al-Quran | Urdu | Online |
| Al-Mukhtasar, Tanwir al-Miqbas | English | Online |
| Asbab al-Nuzul (Wahidi) | English | **Offline DB** (online data mein 696 Qushayri entries mili hui thi — saaf kiya) |
| Tibyan-ul-Quran, Mazhari, Zia-ul-Quran | Urdu | ⏳ **Data nahi** — `scripts/raw_urdu_json/` mein JSON chahiye |

Har AI ya app-generated text par wazeh label: "⚠️ AI کی تیار کردہ وضاحت — اصل متن نہیں".

---

## 5. Is review mein kya kya theek hua

### Quran ka Arabic matn (114 surahs)
- Do mustanad editions (Quran.com IndoPak + IndoPak Nastaleeq) se lafz ba lafz jaanch.
- **188 aayaat theek:** 125 toote/jude lafz, 41 noon-e-qutni, 19 alag pada i'rab, 6 haath se (13:13 `اللّٰهِ`, 21:34, 43:46, 7:196 …).
- Fix ke baad: dono editions se mukhtalif ghalti **0**; waqf/tajweed alamatein mehfooz; tarjume/juz/page ko nahi chheda.
- 21 jagah sirf imla ka farq (ghalti nahi) rakha gaya.

### Lafz-ba-lafz (WBW)
- 22 aayaat ke toote WBW lafz jode → 6236/6236 aayaat ka WBW matn ayat se milta hai.
- **English matlab: 14,577 ghalat (18.8%) → 0.** App ka Urdu sahi tha, English khiska hua tha. Urdu/Arabic nahi badle.

### Tafseer
- Ghalat attribution khatam (Zia ke naam par Wahiduddin Khan, Mazhari ke naam par Ibn Kathir aati thi).
- Asal tafseer se "Ibn Abbas farmate hain" jaise hawale mitana band.
- AI ab mufassir ban kar nahi likhta; ~140 "main bayan karta hoon" template jumlay neutral.
- 6 nayi online tafaseer · 7-tafseer sheet · Room `TafsirDatabase` + Python pipeline · JSON system.

### Audio
- Har tilawat ek dafa online → phir offline (`AudioCache`); agli ayat pehle se download.
- WBW: asli awaaz ka wazeh bayan; TTS ko ulama (Mufti Taqi Usmani, Mufti Muneeb, Dr. Tahir-ul-Qadri) ke naam se chalana band.

### Speed / stability / security
- Har ayat card par settings flow restart ka bug; Compose BOM 2024.09 → 2026.06.01; profileinstaller; R8.
- Room migrations ka nizaam (update par user data nahi mitega); AI test ab failure sach batata hai.
- `usesCleartextTraffic` hataya; startup par 114 surahs load band; Gemini model naam verify.

Saboot: `docs/quran_text_verification/*.json` (har tabdeeli pehle/baad), `tools/quran_text/` (dobara jaanch ke scripts).

---

## 6. ⚠️ Abhi ke masle

### 🔴 Zaroori (viva / release se pehle)

| # | Masla | Kahan | Asar | Hal |
|---|---|---|---|---|
| 1 | **App kabhi phone/emulator par test nahi hui** (is review mein) | — | Asli crash/UI masle ka pata nahi | Phone par release APK chala kar har screen kholein |
| 2 | **R8 release build runtime par test nahi** | `proguard-rules.pro` | Moshi/Retrofit reflection se crash mumkin (tafseer, namaz, AI) | Release APK test; crash ho to logcat se keep rule |
| 3 | **Tibyan, Mazhari, Zia ka matn nahi** | `scripts/raw_urdu_json/` | Yeh 3 tafaseer "تفسیر درج نہیں" dikhati hain | Urdu JSON files daal kar `build_tafsir_db.py --only tibyan mazhari zia` |
| 4 | **Urdu WBW ki jaanch nahi hui** | `assets/quran/wbw/` | 77k Urdu matlab ki sehat ka saboot nahi | Kisi aalim / chhape hue lafzi tarjume se namoona jaanch |
| 5 | **Upload keystore nahi** | `my-upload-key.jks` | Play Store par nahi ja sakti (abhi debug key se signed) | Keystore banayein, `STORE_PASSWORD`/`KEY_PASSWORD` set |
| 6 | **Tafaseer ka copyright** | Zia, Tibyan, Mazhari (Urdu), Tanwir/Asbab (Guezzou tarjuma) | FYP theek; Play Store par masla | Publishers se ijazat ya sirf ijazat wali kitaabein |

### 🟠 Darmiyana

| # | Masla | Tafseel |
|---|---|---|
| 7 | Bohat bari files | 8 files 3000+ lines: `MushafParaScreen` 6121, `WordByWordAudioStudioDialog` 5991, `AppDrawer` 5449, `QuranComponents` 5286, `TafsirScreen` 4685… — viva mein "maintainability" sawal |
| 8 | Khamosh error handling | 72 jagah `catch (_: Exception) {}` — ghalti chhup jati hai, debug mushkil |
| 9 | Hardcoded data Kotlin mein | 7,324 lines datasets (`TafsirDataset`, `LearningDataset`, `QuranAyahDataset`…) — JSON/Room mein hona chahiye |
| 10 | Audio cache ki koi hadd nahi | Har qari ~0.7–1 GB; settings mein size/delete button nahi (`AudioCache.clearAll()` tayyar hai) |
| 11 | Package naam | `namespace = com.example`, `applicationId = com.aistudio.quranlearn.zkytp` — AI Studio ka bana hua lagta hai; apna naam (Firebase dobara register karna hoga) |
| 12 | Screenshot test fail | `GreetingScreenshotTest`: `NoSuchMethodError FileDescriptor.getOwnerId$` — Robolectric/JDK mel nahi |
| 13 | 4 tafaseer sirf English | Mukhtasar, Ma'arif, Tanwir, Asbab ka Urdu kisi API par nahi |
| 14 | Gemini | `gemini-4-argon` ke liye Blaze (paid) plan; debug build mein App Check debug token lazmi |
| 15 | APK size | 32 MB — 18 fonts (15 MB) mein se jo istemal nahi un ko nikal sakte hain |

### 🟢 Kam

| # | Masla |
|---|---|
| 16 | 10 jagah `!!` (null crash ka khatra) |
| 17 | Deprecated API warnings (`Locale(String,String)`, Moshi annotation target) |
| 18 | `allowBackup=true` — notes/bookmarks Google backup mein jate hain (theek hai, privacy policy mein likhein) |
| 19 | Mic + location permissions — Play Store ke liye wajah likhni hogi |
| 20 | Quran matn mein 21 imla ke farq (dono IndoPak chhapaiyon ka farq, ghalti nahi) |
| 21 | Online tafaseer sirf memory cache — app band karne par dobara internet chahiye |

---

## 7. Tests

| Test | Natija |
|---|---|
| `ExampleUnitTest` (8) — Juz, surah filter, navigation | ✅ |
| `ExampleRobolectricTest` (2) | ✅ |
| `TafsirJsonStoreTest` (6) — JSON parser, Room createFromAsset schema, Asbab saaf data | ✅ |
| `AudioCacheTest` (2) — har qari ka folder, saved file istemal | ✅ |
| `GreetingScreenshotTest` (1) | ❌ JDK/Robolectric |
| Phone par manual test | ❌ nahi hua |

---

## 8. Thesis ke liye mazboot points

1. **Data integrity research:** Quran matn ki do editions se automated jaanch → 188 aayaat theek, saboot JSON logs mein (Chapter: Testing & Validation).
2. **LLM grounding & hallucination control:** AI ko mufassir banne se roka, asal matn prompt mein, har AI text labeled (Chapter: AI module).
3. **Data source verification:** spa5k "Asbab al-Nuzul" mein 64% entries ghalat kitaab ki — pakad kar saaf kiya.
4. **WBW alignment algorithm:** Arabic skeleton alignment se 14,577 khiske matlab theek (Chapter: Implementation).
5. **Offline-first design:** Room + bundled DB + audio cache + online fallback.
6. **Performance:** recomposition bug, baseline profile, R8 (78 MB → 8.4 MB dex).

---

## 9. Agle qadam (tarteeb se)

1. Phone par release APK test (har screen) — sab se pehle.
2. Tibyan/Mazhari/Zia ka Urdu JSON daalna.
3. Urdu WBW ki namoona jaanch.
4. Audio cache ka size/delete button.
5. Bari files ko chhote composables mein todna (kam az kam MushafParaScreen, TafsirScreen).
6. Upload keystore + package naam — sirf agar Play Store par dalna ho.
