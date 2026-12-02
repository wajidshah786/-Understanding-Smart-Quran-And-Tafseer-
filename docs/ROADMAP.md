# Feature Roadmap — Quran & Tafsir

Har feature ek ek kar ke banta hai: code → build → tests → phone par test → git commit.
Haalat: ⏳ baqi · 🔨 chal raha · ✅ mukammal (phone par test) · ⚠️ mukammal magar phone test baqi

Play Store par features **batch** mein jayenge (har batch = naya versionCode), taake review bar bar na ho.

## Batch 1 — Yaad-dahaniyan (notifications)  →  version 1.1 (versionCode 2)
| # | Feature | Haalat |
|---|---|---|
| 1 | Namaz ke auqaat ki notification (har namaz on/off) — Azan ki awaaz baqi (mp3 file chahiye) | ✅ |
| 2 | Rozana ek ayat: Home card + subah ki notification | ✅ |
| 3 | Subah-o-sham ke azkar ki yaad-dahani | ✅ |

## Is ke ilawa mukammal (roadmap se bahar)
| Kaam | Haalat |
|---|---|
| Word-by-Word: Urdu awaaz (404) theek, Ghamdi ID theek, Farhat Hashmi naya qari | ✅ |
| Word-by-Word: 10 qurra par asal lafz-ba-lafz timing ("⏱ ہم آہنگ") | ✅ |
| Word-by-Word: qari picker bara aur aasan | ⚠️ ungli se test baqi |
| Audio: "+ اردو ترجمہ" — har aayat arabi (chuna hua qari) phir Urdu tarjuma (Shamshad Ali Khan), phir agli aayat | ✅ |
| ⚙️ Settings Center: drawer mein rangeen icons (audio, yaad-dahaniyan, Ramadan, Hijri, zaban/likhawat, widget, auzaar) — har nayi sahulat ki setting ek jagah | ✅ |
| Home: naya hero card (salam, Hijri tareekh, agli namaz countdown) | ✅ |
| Alarm dohre lagne ki ghalti | ✅ |

## Batch 2 — Quran parhna
| # | Feature | Haalat |
|---|---|---|
| 4 | Ayat ko tasveer (image card) bana kar share karna | ⚠️ |
| 5 | Night reading mode (sepia / kala kaghaz, auto night live) | ⚠️ |
| 6 | Mushaf safhe par bookmark + aakhri jagah se resume | ⚠️ |
| 7 | Juz / Hizb / Ruku ke nishan | ✅ |
| 8 | Behtar search: Urdu tarjume aur Roman Urdu se | ⚠️ |

## Batch 3 — Word-by-Word (advance)
| # | Feature | Haalat |
|---|---|---|
| 9 | Hifz / Repeat mode (ayat ka hissa N dafa) | ⚠️ |
| 10 | Lafz chhupao (Hide & Test) | ⚠️ |
| 11 | Tajweed qaide lafz cards par + Urdu wazahat (Quran.com data) | ⚠️ |
| 12 | A–B loop (ayat ka hissa baar baar) | ⚠️ |
| 13 | Lafz ka maddah (root) aur grammar — Quranic Arabic Corpus v0.4 (bilkul asal file, bundled); 6012/6236 ayaat par chips (baqi par lafz ki ginti alag, isliye chhupe) | ✅ |
| 14 | "Yeh lafz Quran mein aur kahan?" (bilkul yahi lafz) | ⚠️ |
| 15 | Mushkil alfaaz ki list (flashcards + dohrai) | ⚠️ |

## Batch 4 — Audio
| # | Feature | Haalat |
|---|---|---|
| 16 | Mazeed "⏱ ہم آہنگ" qurra (Hani ar-Rifai, Minshawi Mujawwad, Tablawi) | ⚠️ |
| 17 | Poori surah ki tilawat offline download (progress ke saath) | ⚠️ |
| 18 | Background play (screen band ho tab bhi, notification controls: ⏮ ⏯ ⏭, swipe = band) | ✅ |

## Batch 5 — Ibadat
| # | Feature | Haalat |
|---|---|---|
| 19 | Qaza namaz ka hisaab: har namaz (+ witr Hanafi) aur roze, "ادا کی", calculator, rozana hadaf | ✅ |
| 20 | Ramadan mode: Home card (roza number, sehri/iftar + countdown, duas), sehri/iftar notifications, roza record | ✅ |
| 21 | Islami (Hijri) calendar + aham din, chaand ke mutabiq ±2 din, Home/namaz screen par ek hi tareekh | ✅ |
| 22 | Tasbeeh ki history aur graph: aaj, 7 din, lagataar din, behtareen din, 7/30 din chart, har zikr ki kul tadaad | ✅ |

## Batch 6 — Seekhna aur AI
| # | Feature | Haalat |
|---|---|---|
| 23 | Quiz levels aur badges | ⏳ |
| 24 | Reader mein "AI se poochein" (ayat par) | ⏳ |
| 25 | AI jawab awaaz mein + chat search | ⏳ |
| 26 | Noorani Qaida (bachon ke liye) | ⏳ |

## Batch 7 — User experience
| # | Feature | Haalat |
|---|---|---|
| 27 | Onboarding (pehli dafa: tarjuma, qari + awaaz sunein, font, likhawat, notification ijazat) — sirf nayi install par | ✅ |
| 28 | Home screen widget: agli namaz + ulti ginti, Hijri tareekh, shehar, aaj ki ayat (Urdu) — har namaz ke baad khud update | ⚠️ |
| 29 | Backup / Restore: ek file (bookmarks, notes, progress, quiz, qaza, Ramadan, tasbeeh, hifz, settings) — merge, API key/GPS kabhi nahi | ✅ |
| 30 | Bari likhawat ka mode (poori app: عام / بڑا / بہت بڑا — Theme screen aur onboarding mein) | ✅ |
| 31 | English interface (main hisse): Theme screen / onboarding mein زبان; bottom bar, Home, naye screens, notifications, widget. Baqi purane screens abhi Urdu/dono | ✅ |

> **Version 1.3 (versionCode 4):** APK 18 MB (Mushaf PDF download), default tarjuma Kanzul Iman, Zia ke asal safhat (server par aane tak "jald dastiyab" paigham).

## Andar ki behtari
| # | Kaam | Haalat |
|---|---|---|
| 32 | Crash reporting (privacy policy update ke saath) | ⏳ |
| 33 | Mushaf PDF download par shift (APK 33.3 → 18.1 MB): Hugging Face (tez) phir archive.org; size + SHA-256 check. App code ka baseline profile (tez startup), sirf ur/en/ar zabanein | ✅ |

> Har nayi permission (notifications, alarms) ke saath `docs/PRIVACY_POLICY.md` aur Play Console ka Data safety form update hoga.
