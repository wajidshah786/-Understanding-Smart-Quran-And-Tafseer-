<<<<<<< HEAD
# Quran & Tafsir Android App (قرآن اور تفسیر)

A modern Android application built with Jetpack Compose, Kotlin, Room Database, and Islamic AI Agent (Gemini API).

---

## 🚀 How to Run in Android Studio (اینڈرائڈ اسٹوڈیو میں چلانے کا طریقہ)

### 1. Requirements (ضروریات)
- **Android Studio**: Android Studio Ladybug (2024.2.1) or Meerkat / latest version.
- **JDK**: Java 17 or Java 21 (bundled with Android Studio by default).
- **Android SDK**: Android 14 / 15 / 16 (API 34-36).

---

### 2. Steps to Open and Run (کھولنے اور چلانے کے مراحل)

1. **Download / Extract the Project (پروجیکٹ ڈاؤنلوڈ کریں)**:
   - AI Studio کے اوپر دائیں کونے (Settings / Menu) سے **Export as ZIP** کریں یا GitHub پر پش کر کے ڈاؤنلوڈ کریں۔
   - ZIP فائل کو اپنے کمپیوٹر پر Extract (ان زپ) کریں۔

2. **Open in Android Studio (اینڈرائڈ اسٹوڈیو میں اوپن کریں)**:
   - Android Studio کھولیں۔
   - **File -> Open** پر کلک کریں۔
   - اس پروجیکٹ کے فولڈر کو منتخب کر کے **OK** کریں۔

3. **Gradle Sync (گریڈل سنک)**:
   - Android Studio خود بخود پروجیکٹ کو Gradle Wrapper کے ذریعے سنک (Sync) کر لے گا۔
   - اگر JDK کا مسئلہ آئے تو:
     - **File -> Settings** (Mac پر **Preferences**)
     - **Build, Execution, Deployment -> Build Tools -> Gradle**
     - **Gradle JDK** میں `Embedded JDK` (Java 17 یا 21) منتخب کریں اور **Apply** کریں۔

4. **AI Setup (Gemini API Key)**:
   - AI ایجنٹ Firebase کے بغیر براہِ راست Gemini API سے چلتا ہے۔ ماڈل صرف ایک ہے: `gemini-3.5-flash` (مفت پلان پر چلتا ہے)۔
   - [aistudio.google.com/apikey](https://aistudio.google.com/apikey) سے key بنائیں اور پروجیکٹ فولڈر میں `.env` فائل بنا کر لکھیں: `GEMINI_API_KEY=آپ_کی_key` (یہ فائل git میں نہیں جاتی)۔ یا ایپ میں: AI عالم → ⚙️ سیٹنگز → Gemini API Key۔
   - Play Store سے پہلے Google Cloud Console میں key کو package `com.qurantafseer.app` اور SHA-1 تک محدود کریں (ایپ ہر درخواست کے ساتھ `X-Android-Package` اور `X-Android-Cert` بھیجتی ہے)۔
   - ہر AI جواب کے نیچے "فتویٰ نہیں" کی وضاحت اور رپورٹ (🚩) بٹن موجود ہے۔

5. **Tafseer JSON (آف لائن تفاسیر)**: جن تفاسیر کا ڈیٹا کسی API پر نہیں، ان کا طریقہ `docs/TAFSIR_JSON_FORMAT.md` میں ہے۔

6. **Run the App (ایپ چلائیں)**:
   - اوپر ٹول بار میں اپنا ایمولیٹر (Emulator) یا اصلی اینڈرائڈ موبائل (USB Debugging کے ساتھ) منتخب کریں۔
   - سبز پلے بٹن (**Run 'app' ▶**) پر کلک کریں۔
   - ایپ کامیابی سے انسٹال ہو کر شروع ہو جائے گی!

---

## 🛠 Features (اہم خصوصیات)
- 📖 **قرآن پاک کی تلاوت و مطالعہ**: سورہ و پارہ لسٹ، عربی متن، اردو ترجمہ اور مکمل تفسیر۔
- 🤖 **اسلامی AI معاون**: قرآن و سنت سے متعلق سوالات کے AI جوابات (فتویٰ نہیں؛ ہر جواب پر وضاحت اور رپورٹ بٹن)۔
- 🕌 **نماز کے اوقات اور قبلہ رخ**: لوکیشن کی بنیاد پر اوقات اور قبلہ کمپاس۔
- 📿 **تسبیح کاؤنٹر**: روزمرہ اذکار اور دعاؤں کے ساتھ ڈیجیٹل تسبیح۔
- 💾 **آف لائن بک مارکنگ**: اپنی آخری پڑھی گئی جگہ محفوظ کریں۔
=======
# -Understanding-Smart-Quran-And-Tafseer-
>>>>>>> 6c02236db10ec7f3026b725622f0651f62dca760
