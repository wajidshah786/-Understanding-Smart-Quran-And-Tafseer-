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

4. **AI Setup (Firebase AI Logic)**:
   - AI ایجنٹ کسی الگ Gemini API Key سے نہیں چلتا۔ یہ Firebase AI Logic استعمال کرتا ہے، جو `app/google-services.json` اور Firebase App Check سے منسلک ہے۔
   - اپنا Firebase پروجیکٹ استعمال کرنا ہو تو Firebase Console میں Android ایپ (package `com.aistudio.quranlearn.zkytp`) رجسٹر کریں، Firebase AI Logic فعال کریں، اور نئی `google-services.json` یہاں رکھیں۔
   - ماڈلز: `gemini-3.8-flash` (ڈیفالٹ)، `gemini-3.5-flash-lite`، `gemini-4-argon` (اس کے لیے Blaze پلان ضروری ہے)۔
   - ڈیبگ بلڈ میں App Check کا debug token Firebase Console میں شامل کرنا ہوگا، ورنہ AI درخواستیں رد ہو جائیں گی۔

5. **Tafseer JSON (آف لائن تفاسیر)**: جن تفاسیر کا ڈیٹا کسی API پر نہیں، ان کا طریقہ `docs/TAFSIR_JSON_FORMAT.md` میں ہے۔

6. **Run the App (ایپ چلائیں)**:
   - اوپر ٹول بار میں اپنا ایمولیٹر (Emulator) یا اصلی اینڈرائڈ موبائل (USB Debugging کے ساتھ) منتخب کریں۔
   - سبز پلے بٹن (**Run 'app' ▶**) پر کلک کریں۔
   - ایپ کامیابی سے انسٹال ہو کر شروع ہو جائے گی!

---

## 🛠 Features (اہم خصوصیات)
- 📖 **قرآن پاک کی تلاوت و مطالعہ**: سورہ و پارہ لسٹ، عربی متن، اردو ترجمہ اور مکمل تفسیر۔
- 🤖 **اسلامک AI ایجنٹ**: قرآن و سنت کی روشنی میں سوالات کے مستند جوابات۔
- 🕌 **نماز کے اوقات اور قبلہ رخ**: لوکیشن کی بنیاد پر اوقات اور قبلہ کمپاس۔
- 📿 **تسبیح کاؤنٹر**: روزمرہ اذکار اور دعاؤں کے ساتھ ڈیجیٹل تسبیح۔
- 💾 **آف لائن بک مارکنگ**: اپنی آخری پڑھی گئی جگہ محفوظ کریں۔
