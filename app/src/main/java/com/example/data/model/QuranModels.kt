package com.example.data.model

enum class ScholarType(
    val scholarName: String,
    val arabicName: String,
    val urduName: String,
    val author: String,
    val era: String,
    val focus: String,
    val focusUrdu: String,
    val description: String,
    val descriptionUrdu: String,
    // ---- Authentic online sources (null = this scholar/language is not hosted there) ----
    // Verified Nov 2026 against api.quran.com/api/v4/resources/tafsirs and spa5k/tafsir_api editions.json
    val quranComUrduId: Int? = null,
    val quranComEnglishId: Int? = null,
    val cdnUrduSlug: String? = null,
    val cdnEnglishSlug: String? = null
) {
    ZIA_UL_QURAN(
        scholarName = "Tafsir Zia-ul-Quran",
        arabicName = "تفسير ضياء القرآن",
        urduName = "تفسیر ضیاء القرآن",
        author = "Justice Pir Muhammad Karam Shah al-Azhari (پیر محمد کرم شاہ الازہری)",
        era = "1918–1998 CE (Bhera / Al-Azhar)",
        focus = "Spiritual Renaissance, Love of the Prophet ﷺ & Rational Clarity",
        focusUrdu = "عشقِ رسول ﷺ، فکری و روحانی بیداری، اور جدید شکوک کا مدلل ازالہ",
        description = "Authored by Justice Pir Muhammad Karam Shah al-Azhari. A monumental 5-volume contemporary Sunni exegesis celebrated for its intellectual rigor, literary beauty, and profound spiritual guidance.",
        descriptionUrdu = "حضور ضیاء الامت جسٹس پیر محمد کرم شاہ الازہری رحمۃ اللہ علیہ کی مایہ ناز 5 جلدوں پر مشتمل عصر حاضر کی جامع اور روح پرور اردو تفسیر، جو فصاحت و بلاغت اور عشق مصطفیٰ ﷺ کی مہک سے معمور ہے۔"
    ),
    TAFSIR_MAZHARI(
        scholarName = "Tafsir Mazhari",
        arabicName = "التفسير المظهري",
        urduName = "تفسیر مظہری",
        author = "Qazi Thanaullah Panipati (قاضی ثناء اللہ پانی پتی)",
        era = "1730–1810 CE (Panipat, India)",
        focus = "Tasawwuf, Inner Spiritual Secrets, Authentic Hadith & Hanafi Fiqh",
        focusUrdu = "تصوف و سلوک، باطنی حقائق، احادیث نبویہ اور حنفی فقہی احکام",
        description = "Masterpiece by the renowned scholar and saint Qazi Thanaullah Panipati, named after his spiritual mentor Mirza Mazhar Jan-e-Janan. Uniquely bridges Shariah legal rulings and deep Sufic gnosis.",
        descriptionUrdu = "حضرت علامہ قاضی ثناء اللہ پانی پتی رحمۃ اللہ علیہ کی شہرہ آفاق روحانی و فقہی تفسیر، جو شریعت و طریقت کے حسین امتزاج اور احادیث کے گراں قدر ذخیرے پر مبنی ہے۔"
    ),
    TIBYAN_UL_QURAN(
        scholarName = "Tibyan-ul-Quran",
        arabicName = "تبيان القرآن",
        urduName = "تبیان القرآن",
        author = "Allama Ghulam Rasool Saeedi (علامہ غلام رسول سعیدی)",
        era = "1937–2016 CE (Karachi, Pakistan)",
        focus = "Exhaustive Academic Research, Hadith Verification & Contemporary Legal Rulings",
        focusUrdu = "وسیع علمی و تحقیقی مباحث، تخریجِ احادیث، فقہی دلائل اور عصری مسائل کا حل",
        description = "A monumental 12-volume scholarly magnum opus by Shaykh-ul-Hadith Allama Ghulam Rasool Saeedi. Renowned for its encyclopedic Hadith verification, deep Arabic linguistic analysis, and modern jurisprudential solutions.",
        descriptionUrdu = "شارح صحیح مسلم، شیخ الحدیث علامہ غلام رسول سعیدی رحمۃ اللہ علیہ کی 12 ضخیم جلدوں پر مشتمل تحقیقی تفسیر، جو دلائل احادیث اور فقہی بصیرت کا شاہکار ہے۔"
    ),
    MAARIFUL_QURAN(
        scholarName = "Ma'ariful Quran",
        arabicName = "معارف القرآن",
        urduName = "معارف القرآن",
        author = "Mufti Muhammad Shafi (مفتی محمد شفیع)",
        era = "1897–1976 CE (Karachi, Pakistan)",
        focus = "Contemporary Guidance, Everyday Practical Ethics & Accessible Fiqh",
        focusUrdu = "عام فہم دینی رہنمائی، احکام القرآن، اور روزمرہ اخلاقی و سماجی مسائل کا حل",
        description = "Monumental 8-volume work by Mufti Muhammad Shafi with renowned English translation by Taqi Usmani, elucidating Quranic wisdom for contemporary believers.",
        descriptionUrdu = "مفتی اعظم پاکستان مفتی محمد شفیع رحمۃ اللہ علیہ کی سلیس اور دلنشین تفسیر، جس میں قرآنی معارف اور روزمرہ زندگی کے عملی احکام کو واضح انداز میں بیان کیا گیا ہے۔",
        quranComEnglishId = 168,
        cdnEnglishSlug = "en-tafsir-maarif-ul-quran"
    ),
    IBN_KATHIR(
        scholarName = "Tafsir Ibn Kathir",
        arabicName = "تفسير ابن كثير",
        urduName = "تفسیر ابن کثیر",
        author = "Hafiz Imad ad-Din Ibn Kathir (حافظ عماد الدین ابن کثیر)",
        era = "1300–1373 CE (Damascus)",
        focus = "Authentic Hadith & Quran by Quran Exegesis",
        focusUrdu = "تفسیر القرآن بالقرآن، احادیث صحیحہ اور آثارِ صحابہ و تابعین",
        description = "One of the most comprehensive and renowned traditional classical exegeses. Explains Quran by Quran, authentic Hadiths, and narrations of the Sahabah.",
        descriptionUrdu = "حافظ عماد الدین ابن کثیر رحمۃ اللہ علیہ کی شہرہ آفاق تفسیر بالماثور، جس میں قرآن کی تفسیر قرآن سے، احادیث نبویہ اور آثار صحابہ سے کی گئی ہے۔",
        quranComUrduId = 160,
        quranComEnglishId = 169,
        cdnUrduSlug = "ur-tafseer-ibn-e-kaseer",
        cdnEnglishSlug = "en-tafisr-ibn-kathir"
    ),
    AL_JALALAYN(
        scholarName = "Tafsir al-Jalalayn",
        arabicName = "تفسير الجلالين",
        urduName = "تفسیر الجلالین",
        author = "Jalal al-Din al-Mahalli & Jalal al-Din al-Suyuti",
        era = "15th Century CE (Cairo)",
        focus = "Linguistic Precision & Direct Clarification",
        focusUrdu = "لغوی و اعرابی معانی، ایجاز اور قرآنی مفاہیم کی فوری وضاحت",
        description = "Famous concise classical tafsir highlighting linguistic meanings, grammatical syntax, and clear sentence-level meanings.",
        descriptionUrdu = "علامہ جلال الدین محلی اور علامہ جلال الدین سیوطی رحمہما اللہ کی جامع اور مختصر تفسیر، جو قرآنی الفاظ کے لغوی و اعرابی معانی کی وضاحت میں منفرد ہے۔",
        cdnEnglishSlug = "en-al-jalalayn"
    ),
    AS_SAADI(
        scholarName = "Tafsir As-Sa'di",
        arabicName = "تيسير الكريم الرحمن",
        urduName = "تفسیر السعدی",
        author = "Shaykh Abdur-Rahman as-Sa'di",
        era = "1889–1956 CE (Saudi Arabia)",
        focus = "Spiritual Wisdom & Moral Clarity",
        focusUrdu = "اخلاقی و روحانی تزکیہ، آسان فہم اور عملی اسباق",
        description = "Authored by Shaykh Abdur-Rahman as-Sa'di. Celebrated for its clear, accessible language, deep spiritual reflections, and actionable lessons for everyday life.",
        descriptionUrdu = "شیخ عبد الرحمن السعدی رحمۃ اللہ علیہ کی آسان اور پر اثر تفسیر، جو اخلاقی و روحانی اصلاح اور عملی زندگی کی راہنمائی پر زور دیتی ہے۔",
        cdnUrduSlug = "ur-tafsir-as-saadi-urdu"
    ),

    // ---------------- Added: scholars whose full text is available from the online APIs ----------------
    BAYAN_UL_QURAN(
        scholarName = "Bayan-ul-Quran",
        arabicName = "بيان القرآن",
        urduName = "بیان القرآن",
        author = "Dr. Israr Ahmad (ڈاکٹر اسرار احمد)",
        era = "1932–2010 CE (Lahore, Pakistan)",
        focus = "Thematic coherence of the Quran, revival and practical call to the Deen",
        focusUrdu = "نظمِ قرآن، دعوت و اقامتِ دین اور عصری اسلوب میں فہمِ قرآن",
        description = "Urdu tafsir compiled from Dr. Israr Ahmad's well-known Bayan-ul-Quran lectures, explaining the Quran with focus on its message and coherence.",
        descriptionUrdu = "ڈاکٹر اسرار احمد رحمۃ اللہ علیہ کے مشہور دروسِ بیان القرآن پر مبنی اردو تفسیر، جس میں قرآن کے پیغام اور نظم پر زور دیا گیا ہے۔",
        quranComUrduId = 159,
        cdnUrduSlug = "ur-tafsir-bayan-ul-quran"
    ),
    TAZKIRUL_QURAN(
        scholarName = "Tazkirul Quran",
        arabicName = "تذكير القرآن",
        urduName = "تذکیر القرآن",
        author = "Maulana Wahiduddin Khan (مولانا وحید الدین خان)",
        era = "1925–2021 CE (New Delhi, India)",
        focus = "Simple reflective commentary for the modern reader",
        focusUrdu = "سادہ اور فکر انگیز انداز میں جدید قاری کے لیے وضاحت",
        description = "Short reflective commentary by Maulana Wahiduddin Khan, available in both Urdu and English.",
        descriptionUrdu = "مولانا وحید الدین خان کی مختصر اور فکر انگیز تفسیر، اردو اور انگریزی دونوں میں دستیاب۔",
        quranComUrduId = 818,
        quranComEnglishId = 817,
        cdnUrduSlug = "ur-tazkirul-quran",
        cdnEnglishSlug = "en-tazkirul-quran"
    ),
    FI_ZILAL_AL_QURAN(
        scholarName = "Fi Zilal al-Quran",
        arabicName = "في ظلال القرآن",
        urduName = "فی ظلال القرآن",
        author = "Sayyid Qutb (سید قطب) — Urdu translation",
        era = "1906–1966 CE (Egypt)",
        focus = "Literary and thematic reflection on the Quran's message",
        focusUrdu = "قرآن کے پیغام پر ادبی اور فکری غور و فکر",
        description = "Sayyid Qutb's famous thematic tafsir in Urdu translation. Often explains several verses together.",
        descriptionUrdu = "سید قطب کی مشہور فکری تفسیر کا اردو ترجمہ؛ اکثر کئی آیات کی تفسیر یکجا بیان کی جاتی ہے۔",
        quranComUrduId = 157,
        cdnUrduSlug = "tafsir-fe-zalul-quran-syed-qatab"
    ),
    AL_MUKHTASAR(
        scholarName = "Al-Mukhtasar fi Tafsir al-Quran",
        arabicName = "المختصر في تفسير القرآن",
        urduName = "المختصر فی تفسیر القرآن",
        author = "Tafsir Center for Quranic Studies (مرکز تفسیر للدراسات القرآنیہ)",
        era = "21st Century CE (Riyadh)",
        focus = "Concise, reviewed modern summary of each verse",
        focusUrdu = "ہر آیت کا مختصر اور نظرثانی شدہ جدید خلاصہ",
        description = "Concise verse-by-verse summary prepared and reviewed by a committee of scholars (English).",
        descriptionUrdu = "علماء کی کمیٹی کا تیار کردہ اور نظرثانی شدہ مختصر تفسیری خلاصہ (انگریزی میں)۔",
        cdnEnglishSlug = "en-tafsir-al-mukhtasar"
    ),
    TANWIR_AL_MIQBAS(
        scholarName = "Tanwir al-Miqbas",
        arabicName = "تنوير المقباس من تفسير ابن عباس",
        urduName = "تنویر المقباس",
        author = "Attributed to Ibn Abbas; compiled by al-Fayruzabadi",
        era = "Compiled c. 8th–9th Century AH",
        focus = "Brief phrase-by-phrase glosses",
        focusUrdu = "الفاظ و جملوں کی مختصر وضاحت",
        description = "Brief commentary traditionally attributed to Ibn Abbas (English). Note: scholars consider its chain of attribution to Ibn Abbas weak.",
        descriptionUrdu = "ابن عباس رضی اللہ عنہما کی طرف منسوب مختصر تفسیر (انگریزی)۔ نوٹ: محدثین کے نزدیک اس نسبت کی سند کمزور ہے۔",
        cdnEnglishSlug = "en-tafsir-ibn-abbas"
    ),
    ASBAB_AL_NUZUL(
        scholarName = "Asbab al-Nuzul (al-Wahidi)",
        arabicName = "أسباب النزول للواحدي",
        urduName = "اسباب النزول (واحدی)",
        author = "Abu al-Hasan Ali al-Wahidi (ابو الحسن الواحدی)",
        era = "d. 468 AH / 1075 CE (Nishapur)",
        focus = "Occasions of revelation with chains of narration",
        focusUrdu = "آیات کے شانِ نزول، اسانید کے ساتھ",
        description = "Classical work on the occasions of revelation (English). Only verses with a reported occasion have an entry.",
        descriptionUrdu = "شانِ نزول پر کلاسیکی کتاب (انگریزی)۔ صرف انہی آیات کا ذکر ہے جن کا شانِ نزول منقول ہے۔"
        // No online slug on purpose: spa5k's "en-asbab-al-nuzul-by-al-wahidi" mixes in al-Qushayri / Kashf al-Asrar
        // text under al-Wahidi's name (696 of 1089 entries, checked Nov 2026). The cleaned bundled JSON in
        // assets/tafsir/asbab_al_nuzul/ (built by tools/fetch_spa5k_tafsir.py) is the only source used.
    );

    fun quranComId(isEnglish: Boolean): Int? = if (isEnglish) quranComEnglishId else quranComUrduId
    fun cdnSlug(isEnglish: Boolean): String? = if (isEnglish) cdnEnglishSlug else cdnUrduSlug

    /** Folder name for bundled/downloaded JSON tafsir: assets/tafsir/<offlineKey>/<ur|en>/<surah>.json */
    val offlineKey: String get() = name.lowercase()

    /** tafsirId in the bundled tafsir_database.db (scripts/build_tafsir_db.py), or null if not in it. */
    val tafsirDbId: String?
        get() = when (this) {
            AL_MUKHTASAR -> "mukhtasar"
            MAARIFUL_QURAN -> "maarif"
            TANWIR_AL_MIQBAS -> "tanwir"
            ASBAB_AL_NUZUL -> "asbab"
            TIBYAN_UL_QURAN -> "tibyan"
            TAFSIR_MAZHARI -> "mazhari"
            ZIA_UL_QURAN -> "zia"
            else -> null
        }

    companion object {
        fun fromTafsirDbId(id: String): ScholarType? = entries.firstOrNull { it.tafsirDbId == id }
    }

    val authorUrdu: String
        get() = when (this) {
            ZIA_UL_QURAN -> "پیر محمد کرم شاہ الازہری"
            TAFSIR_MAZHARI -> "قاضی ثناء اللہ پانی پتی"
            TIBYAN_UL_QURAN -> "علامہ غلام رسول سعیدی"
            MAARIFUL_QURAN -> "مفتی محمد شفیع"
            IBN_KATHIR -> "حافظ عماد الدین ابن کثیر"
            AL_JALALAYN -> "علامہ جلال الدین محلی و سیوطی"
            AS_SAADI -> "شیخ عبد الرحمن السعدی"
            BAYAN_UL_QURAN -> "ڈاکٹر اسرار احمد"
            TAZKIRUL_QURAN -> "مولانا وحید الدین خان"
            FI_ZILAL_AL_QURAN -> "سید قطب"
            AL_MUKHTASAR -> "مرکز تفسیر، ریاض"
            TANWIR_AL_MIQBAS -> "منسوب بہ ابن عباس، جمع: فیروز آبادی"
            ASBAB_AL_NUZUL -> "ابو الحسن الواحدی"
        }

    val eraUrdu: String
        get() = when (this) {
            ZIA_UL_QURAN -> "1418ھ"
            TAFSIR_MAZHARI -> "1225ھ"
            TIBYAN_UL_QURAN -> "1437ھ"
            MAARIFUL_QURAN -> "1396ھ"
            IBN_KATHIR -> "774ھ"
            AL_JALALAYN -> "نویں صدی ہجری"
            AS_SAADI -> "1376ھ"
            BAYAN_UL_QURAN -> "1431ھ"
            TAZKIRUL_QURAN -> "1442ھ"
            FI_ZILAL_AL_QURAN -> "1386ھ"
            AL_MUKHTASAR -> "پندرہویں صدی ہجری"
            TANWIR_AL_MIQBAS -> "آٹھویں/نویں صدی ہجری"
            ASBAB_AL_NUZUL -> "468ھ"
        }
}

enum class RevelationType(val displayName: String, val arabicDisplayName: String) {
    MECCAN("Meccan", "مكية"),
    MEDINAN("Medinan", "مدنية");

    val englishTitle: String
        get() = when (this) {
            MECCAN -> "Makki"
            MEDINAN -> "Madani"
        }

    val fullEnglishTitle: String
        get() = when (this) {
            MECCAN -> "Makki (Meccan)"
            MEDINAN -> "Madani (Medinan)"
        }
}

/**
 * Dual Tafseer System Mode:
 * - OFFLINE_MAIN: Shows the instant offline Main Tafseer data (Core summary, Word-by-word meanings, and Main rulings/lessons).
 * - ONLINE_FULL: Fetches and shows the Complete Unabridged Tafseer from live Online Tafseer APIs
 *   (Quran.com v4 API + Global Tafsir CDN API + QuranEnc Exegetical Footnotes API + Al-Quran Cloud Multi-Edition API + Full 8-Chapter Exegesis).
 */
enum class TafsirSystemMode(
    val titleUrdu: String,
    val shortUrdu: String,
    val subtitleUrdu: String,
    val titleEn: String,
    val shortEn: String,
    val subtitleEn: String
) {
    ONLINE_FULL(
        titleUrdu = "آن لائن سسٹم (مکمل تفصیلی تفسیر API)",
        shortUrdu = "آن لائن (مکمل تفسیر API)",
        subtitleUrdu = "لائیو تفسیری APIs (Quran.com v4 + Tafsir CDN + QuranEnc + Al-Quran Cloud) سے پوری غیر مختصر تفسیر اور تمام علمی ابواب",
        titleEn = "Online System (Full API Tafseer)",
        shortEn = "Online (Full API Data)",
        subtitleEn = "Complete unabridged Tafseer fetched from live Tafseer APIs with all verbatim texts & chapters"
    ),
    OFFLINE_MAIN(
        titleUrdu = "آف لائن سسٹم (بنیادی تفسیری ذخیرہ)",
        shortUrdu = "آف لائن (بنیادی ڈیٹا)",
        subtitleUrdu = "بغیر انٹرنیٹ فوری مطالعہ — آیت کا مرکزی خلاصہ، لفظ بہ لفظ معنی اور بنیادی شرعی و عملی نکات",
        titleEn = "Offline System (Main Tafseer Data)",
        shortEn = "Offline (Main Data)",
        subtitleEn = "Instant offline access — Core summary, word-by-word meanings & essential practical points"
    )
}

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val translationEnglish: String,
    val revelationType: RevelationType,
    val numberOfAyahs: Int,
    val juzStart: Int,
    val revelationOrder: Int,
    val summary: String
)

data class JuzInfo(
    val number: Int,
    val nameArabic: String,
    val nameTransliteration: String,
    val startSurahNumber: Int,
    val startSurahName: String,
    val startAyah: Int,
    val endSurahNumber: Int,
    val endSurahName: String,
    val endAyah: Int,
    val surahsIncluded: List<Int>,
    val startPage: Int = 1,
    val endPage: Int = 21,
    val totalAyahs: Int = 148,
    val arabicOrdinal: String = "الجزء الأول",
    val urduTitle: String = "پہلا پارہ"
)

data class Ayah(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val transliteration: String,
    val translation: String,
    val translationUrdu: String = "",
    val juz: Int = 1,
    val page: Int = 1,
    val tafsirs: Map<ScholarType, String> = emptyMap(),
    val tafsirsUrdu: Map<ScholarType, String> = emptyMap(),
    val keyLesson: String = "",
    val audioUrl: String = ""
)

data class TopicSubCategory(
    val id: String,
    val title: String,
    val count: Int,
    val ayahs: List<Ayah> = emptyList()
)

data class ThematicTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val iconName: String,
    val ayahs: List<Ayah>,
    val description: String,
    val subtopics: List<String> = emptyList(),
    val subCategories: List<TopicSubCategory> = emptyList()
)

data class QuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val category: String,
    val questionUrdu: String = "",
    val optionsUrdu: List<String> = emptyList(),
    val explanationUrdu: String = "",
    val categoryUrdu: String = "",
    val arabicSnippet: String = "",
    val surahRef: String = "",
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val difficulty: String = "Medium",
    val difficultyUrdu: String = "درمیانہ",
    val hint: String = "",
    val hintUrdu: String = ""
)

