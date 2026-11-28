# Quranic Arabic Corpus (feature #13: مادہ اور صرف و نحو)

The root / grammar chips on the Word-by-Word cards use the **Quranic Arabic Corpus, morphology v0.4**
(http://corpus.quran.com, © Kais Dukes, GNU GPL).

## Terms we follow
- The file is bundled **exactly as downloaded (unchanged)** — the file's own terms allow verbatim copies only.
  The app parses it at run time; it never writes a modified copy.
- The source is shown in the app (under every grammar popup) with the link corpus.quran.com.
- Non-commercial: the corpus FAQ asks that the data is not used commercially. This app is free with no ads.
  If the app ever becomes paid or shows ads, remove this file (the feature then hides itself).

## Status
The official file is bundled (added 2026-11-28), byte-for-byte as downloaded:
SHA-256 `a1d12923815341face765083805d2148ed2d9f5cc3f7d6665219d887675d8c46`
(checked by `QuranMorphologyAssetTest`). `.gitattributes` marks it `-text` so Git never
changes its line endings. Chips appear on the 6,012 ayahs whose word split matches the
app's word-by-word data; on the other 224 they stay hidden rather than risk a wrong word.

## How to add the file (one time)
1. Open https://corpus.quran.com/download/ , enter your e-mail and download version 0.4
   (`quranic-corpus-morphology-0.4.txt`).
2. Copy it, **without editing it**, to:
   `app/src/main/assets/quran/quranic-corpus-morphology-0.4.txt`
3. Build the app. The "مادہ: …" chips appear on the Word-by-Word cards.

Without the file the app works normally; only these chips are hidden.
