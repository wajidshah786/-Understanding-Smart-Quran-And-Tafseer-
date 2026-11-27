package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import java.util.Locale

private val CompactPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val CompactLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Proportional,
    trim = LineHeightStyle.Trim.Both
)

// Authentic Classical Quran Calligraphy, Taj Company Indo-Pak Script & Pakistani Mushaf Fonts
val SurahNamesFontFamily = FontFamily(
    Font(R.font.surah_names, FontWeight.Normal)
)

// Exact Taj Company / PDMS Saleem Cascading Indo-Pak Quran Calligraphy Font
val TajCompanySaleemFontFamily = FontFamily(
    Font(R.font.pdms_saleem_quran, FontWeight.Normal),
    Font(R.font.pdms_saleem_quran, FontWeight.Medium),
    Font(R.font.pdms_saleem_quran, FontWeight.SemiBold),
    Font(R.font.pdms_saleem_quran, FontWeight.Bold),
    Font(R.font.pdms_saleem_quran, FontWeight.ExtraBold)
)

// Bold Al-Quran Indo-Pak (QuranWBW) 15/16-Line Mushaf Font
val AlQuranIndoPakFontFamily = FontFamily(
    Font(R.font.alquran_indopak_wbw, FontWeight.Normal),
    Font(R.font.alquran_indopak_wbw, FontWeight.Medium),
    Font(R.font.alquran_indopak_wbw, FontWeight.SemiBold),
    Font(R.font.alquran_indopak_wbw, FontWeight.Bold),
    Font(R.font.alquran_indopak_wbw, FontWeight.ExtraBold)
)

// Lateef Bold South Asian Quran Font (13-Line Large Preset)
val LateefQuranFontFamily = FontFamily(
    Font(R.font.lateef_quran_bold, FontWeight.Normal),
    Font(R.font.lateef_quran_bold, FontWeight.Medium),
    Font(R.font.lateef_quran_bold, FontWeight.SemiBold),
    Font(R.font.lateef_quran_bold, FontWeight.Bold),
    Font(R.font.lateef_quran_bold, FontWeight.ExtraBold)
)

// Lateef Regular Fine Pakistani / South Asian Quran Font (16-Line Fine I'rab)
val LateefRegularQuranFontFamily = FontFamily(
    Font(R.font.lateef_regular, FontWeight.Normal),
    Font(R.font.lateef_regular, FontWeight.Medium),
    Font(R.font.lateef_regular, FontWeight.SemiBold),
    Font(R.font.lateef_quran_bold, FontWeight.Bold),
    Font(R.font.lateef_quran_bold, FontWeight.ExtraBold)
)

// Harmattan Bold Quranic Font (Ultra-Clear I'rab, Khara Zabar, Ulta Pesh & Waqf Marks)
val HarmattanQuranFontFamily = FontFamily(
    Font(R.font.harmattan, FontWeight.Normal),
    Font(R.font.harmattan, FontWeight.Medium),
    Font(R.font.harmattan, FontWeight.SemiBold),
    Font(R.font.harmattan, FontWeight.Bold),
    Font(R.font.harmattan, FontWeight.ExtraBold)
)

// King Fahd Glorious Quran Printing Complex (KFGQPC) Authentic Uthmanic Hafs Font
val KfgqpcUthmanicHafsFontFamily = FontFamily(
    Font(R.font.uthmanic_hafs, FontWeight.Normal),
    Font(R.font.uthmanic_hafs, FontWeight.Medium),
    Font(R.font.uthmanic_hafs, FontWeight.SemiBold),
    Font(R.font.uthmanic_hafs, FontWeight.Bold),
    Font(R.font.uthmanic_hafs, FontWeight.ExtraBold)
)

// Scheherazade New Bold Clear Naskh Font
val ScheherazadeClassicFontFamily = FontFamily(
    Font(R.font.scheherazade_quran_bold, FontWeight.Normal),
    Font(R.font.scheherazade_quran_bold, FontWeight.Medium),
    Font(R.font.scheherazade_quran_bold, FontWeight.SemiBold),
    Font(R.font.scheherazade_quran_bold, FontWeight.Bold),
    Font(R.font.scheherazade_quran_bold, FontWeight.ExtraBold)
)

// Scheherazade New Regular Open I'rab Naskh Font
val ScheherazadeRegularFontFamily = FontFamily(
    Font(R.font.scheherazade_regular, FontWeight.Normal),
    Font(R.font.scheherazade_regular, FontWeight.Medium),
    Font(R.font.scheherazade_regular, FontWeight.SemiBold),
    Font(R.font.scheherazade_quran_bold, FontWeight.Bold),
    Font(R.font.scheherazade_quran_bold, FontWeight.ExtraBold)
)

// Noto Naskh Arabic HD Modern Easy-Reading Quran Font
val NotoNaskhQuranFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic, FontWeight.Medium),
    Font(R.font.noto_naskh_arabic, FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic, FontWeight.Bold),
    Font(R.font.noto_naskh_arabic, FontWeight.ExtraBold)
)

// Amiri Classical Royal Naskh Font
val AmiriClassicFontFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal),
    Font(R.font.amiri_quran, FontWeight.Medium),
    Font(R.font.amiri_quran, FontWeight.SemiBold),
    Font(R.font.amiri_quran, FontWeight.Bold),
    Font(R.font.amiri_quran, FontWeight.ExtraBold)
)

// Al Qalam Quran Majeed Authentic Pakistani / Taj Company Calligraphic Quran Font
val AlQalamQuranMajeedFontFamily = FontFamily(
    Font(R.font.al_qalam_quran_majeed, FontWeight.Normal),
    Font(R.font.al_qalam_quran_majeed, FontWeight.Medium),
    Font(R.font.al_qalam_quran_majeed, FontWeight.SemiBold),
    Font(R.font.al_qalam_quran_majeed, FontWeight.Bold),
    Font(R.font.al_qalam_quran_majeed, FontWeight.ExtraBold)
)

// Al Qalam Quran Classic Indo-Pak Script
val AlQalamQuranClassicFontFamily = FontFamily(
    Font(R.font.al_qalam_quran, FontWeight.Normal),
    Font(R.font.al_qalam_quran, FontWeight.Medium),
    Font(R.font.al_qalam_quran, FontWeight.SemiBold),
    Font(R.font.al_qalam_quran, FontWeight.Bold),
    Font(R.font.al_qalam_quran, FontWeight.ExtraBold)
)

// Noorehuda Authentic Pakistani Indo-Pak Quranic Font
val NoorehudaQuranFontFamily = FontFamily(
    Font(R.font.noorehuda, FontWeight.Normal),
    Font(R.font.noorehuda, FontWeight.Medium),
    Font(R.font.noorehuda, FontWeight.SemiBold),
    Font(R.font.noorehuda, FontWeight.Bold),
    Font(R.font.noorehuda, FontWeight.ExtraBold)
)

// Me_Quran (Me-Quran Volt NewMet) Famous International Quranic Arabic Font
val MeQuranArabicFontFamily = FontFamily(
    Font(R.font.me_quran_full, FontWeight.Normal),
    Font(R.font.me_quran_full, FontWeight.Medium),
    Font(R.font.me_quran_full, FontWeight.SemiBold),
    Font(R.font.me_quran_full, FontWeight.Bold),
    Font(R.font.me_quran_full, FontWeight.ExtraBold)
)

// Kitab Quranic Arabic Font (Regular & Bold)
val KitabQuranFontFamily = FontFamily(
    Font(R.font.kitab_regular, FontWeight.Normal),
    Font(R.font.kitab_regular, FontWeight.Medium),
    Font(R.font.kitab_bold, FontWeight.SemiBold),
    Font(R.font.kitab_bold, FontWeight.Bold),
    Font(R.font.kitab_bold, FontWeight.ExtraBold)
)

// Dynamically resolve all primary Arabic FontFamily references across the entire app to the user's selected Mushaf script
val UthmanicHafsFontFamily: FontFamily
    get() = resolveMushafStylePreset(
        com.example.data.preferences.AppSettingsManager.getCurrentSettings().mushafType
    ).fontFamily
val IndoPakQuranFontFamily: FontFamily
    get() = UthmanicHafsFontFamily
val ScheherazadeQuranFontFamily: FontFamily
    get() = UthmanicHafsFontFamily
val AmiriQuranFontFamily: FontFamily
    get() = UthmanicHafsFontFamily

// Authentic Nastaleeq Font for Urdu Translations, Hadith, and Tafsir
val JameelNooriNastaleeqFontFamily = FontFamily(
    Font(R.font.jameel_noori_nastaleeq, FontWeight.Normal),
    Font(R.font.jameel_noori_nastaleeq, FontWeight.Medium),
    Font(R.font.jameel_noori_nastaleeq, FontWeight.SemiBold),
    Font(R.font.jameel_noori_nastaleeq, FontWeight.Bold),
    Font(R.font.jameel_noori_nastaleeq, FontWeight.ExtraBold)
)

// Fallback / Alias
val UrduNastaliqFontFamily = JameelNooriNastaleeqFontFamily
val UrduFontFamily = JameelNooriNastaleeqFontFamily

/**
 * Generates the authentic calligraphic Surah title glyph for surah_names font.
 * Each Surah from 1 to 114 maps to a unique calligraphic ligature (e.g. \uE001 to \uE114).
 */
fun getSurahCalligraphyGlyph(surahNumber: Int): String {
    return try {
        if (surahNumber in 1..114) {
            val hexStr = "e" + String.format(Locale.US, "%03d", surahNumber)
            val codePoint = hexStr.toInt(16)
            String(Character.toChars(codePoint))
        } else {
            ""
        }
    } catch (e: Exception) {
        ""
    }
}

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 1.45.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    displayMedium = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 1.45.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    displaySmall = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 1.45.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 1.5.em,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 1.5.em,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 1.5.em,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    titleLarge = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 1.55.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    titleMedium = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 1.55.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    titleSmall = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 1.5.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 1.6.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 1.6.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    bodySmall = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 1.55.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    labelLarge = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 1.45.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    labelMedium = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 1.45.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    ),
    labelSmall = TextStyle(
        fontFamily = JameelNooriNastaleeqFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 1.4.em,
        letterSpacing = 0.sp,
        platformStyle = CompactPlatformTextStyle,
        lineHeightStyle = CompactLineHeightStyle
    )
)

/**
 * Advanced Mushaf Type & Quranic Script Studio preset configuration.
 */
data class MushafStylePreset(
    val id: String,
    val titleEnglish: String,
    val titleUrdu: String,
    val subtitleUrdu: String,
    val badgeText: String,
    val badgeUrdu: String,
    val scriptOrigin: String,
    val fontFamily: FontFamily,
    val fontSizeScale: Float = 1.0f,
    val lineHeightMultiplier: Float = 1.85f,
    val isContinuousPageFlow: Boolean = false,
    val accentColorHex: Long = 0xFF0A3D24,
    val borderGoldHex: Long = 0xFFD4AF37,
    val paperTintAlpha: Float = 0.25f,
    val paperBgHex: Long = 0xFFFFFDF5,
    val category: String = "MADINAH_NASKH",
    val sampleArabic: String = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ ﴿١﴾ الْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ ﴿٢﴾"
)

val AVAILABLE_MUSHAF_TYPES: List<MushafStylePreset> = listOf(
    // 1. DEFAULT ON APP OPEN: Mushaf Al-Madinah Al-Munawwarah (Rasm Uthmani)
    MushafStylePreset(
        id = "Madinah Uthmani (King Fahd Complex)",
        titleEnglish = "Mushaf Al-Madinah Al-Munawwarah (Rasm Uthmani)",
        titleUrdu = "مصحف المدینہ المنورہ (رسم عثمانی)",
        subtitleUrdu = "مدینہ منورہ کے مطبوعہ مصحف الشریف کا مستند خطِ رسم عثمانی (مجمع الملک فہد)",
        badgeText = "Rasm Uthmani",
        badgeUrdu = "رسم عثمانی",
        scriptOrigin = "King Fahd Glorious Quran Printing Complex • Rasm Uthmani Hafs",
        fontFamily = KfgqpcUthmanicHafsFontFamily,
        fontSizeScale = 1.08f,
        lineHeightMultiplier = 1.88f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF064E3B,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.26f,
        paperBgHex = 0xFFFFFEF5,
        category = "MADINAH_NASKH",
        sampleArabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ ١\nالْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ ٢"
    ),
    // 2. Indo-Pak 16-Line Mushaf (Pakistani Rasm-ul-Khat)
    MushafStylePreset(
        id = "Indo-Pak 16-Line (Al-Qalam Tajweedi)",
        titleEnglish = "Indo-Pak 16-Line Mushaf (Pakistani Script)",
        titleUrdu = "ہند پاک 16 لائن مصحف (پاکستانی رسم الخط)",
        subtitleUrdu = "پاک و ہند کا معروف 16 لائن قرآنی رسم الخط مع کھڑا زبر، الٹا پیش اور رموزِ اوقاف",
        badgeText = "Indo-Pak 16-Line",
        badgeUrdu = "ہند پاک 16 لائن",
        scriptOrigin = "Pakistani 16-Line Mushaf Standard • Indo-Pak Script",
        fontFamily = AlQuranIndoPakFontFamily,
        fontSizeScale = 1.15f,
        lineHeightMultiplier = 1.84f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF14532D,
        borderGoldHex = 0xFFD97706,
        paperTintAlpha = 0.30f,
        paperBgHex = 0xFFFAF3E0,
        category = "TAJ_COMPANY",
        sampleArabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ ﴿١﴾\nاَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ ﴿٢﴾"
    ),
    // 3. Huffaz 15-Line Mushaf (Hifz-e-Quran Standard)
    MushafStylePreset(
        id = "Indo-Pak 15-Line (Hafizi Hifz Edition)",
        titleEnglish = "Huffaz 15-Line Mushaf (Hifz Quran Standard)",
        titleUrdu = "حفاظ 15 لائن مصحف (حفظِ قرآن اسٹینڈرڈ)",
        subtitleUrdu = "حفاظِ کرام اور مدارس کے طلبہ کے لیے مستند 15 لائن حافظی مصحف اسٹینڈرڈ",
        badgeText = "Huffaz 15-Line",
        badgeUrdu = "حفاظ 15 لائن",
        scriptOrigin = "Huffaz 15-Line Memorization Mushaf Standard",
        fontFamily = AlQuranIndoPakFontFamily,
        fontSizeScale = 1.16f,
        lineHeightMultiplier = 1.85f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF0F3D5E,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFEFBF3,
        category = "TAJ_COMPANY",
        sampleArabic = "ذٰلِكَ الْكِتٰبُ لَا رَيْبَ فِيْهِ هُدًى لِّلْمُتَّقِيْنَ ﴿٢﴾"
    ),
    // 4. Mushaf Al-Tajweed wal-Qira'ah (Clear I'rab)
    MushafStylePreset(
        id = "Clear Tajweed & Waqf Script (Scheherazade)",
        titleEnglish = "Mushaf Al-Tajweed wal-Qira'ah (Clear I'rab)",
        titleUrdu = "مصحف التجوید والقراءة (واضح اعراب)",
        subtitleUrdu = "واضح ترین حرکات، شد، مد، جزم اور تجویدی کلرز کے ساتھ جلی قرآنی خط",
        badgeText = "Tajweedi Script",
        badgeUrdu = "تجویدی خط",
        scriptOrigin = "Clear Tajweed & I'rab Quranic Script • Scheherazade Bold",
        fontFamily = ScheherazadeClassicFontFamily,
        fontSizeScale = 1.12f,
        lineHeightMultiplier = 1.90f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF047857,
        borderGoldHex = 0xFF34D399,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFF2FBF7,
        category = "TAJWEED_SPECIAL",
        sampleArabic = "وَرَتِّلِ الْقُرْاٰنَ تَرْتِيْلًا ﴿٤﴾\nاِنَّا سَنُلْقِيْ عَلَيْكَ قَوْلًا ثَقِيْلًا ﴿٥﴾"
    ),
    // 5. Mushaf Al-Azhar Al-Sharif (Classical Naskh)
    MushafStylePreset(
        id = "Mushaf Al-Azhar (Classical Amiri Naskh)",
        titleEnglish = "Mushaf Al-Azhar Al-Sharif (Classical Naskh)",
        titleUrdu = "مصحف الازہر الشریف (خطِ نسخ قدیم)",
        subtitleUrdu = "جامعہ الازہر مصر کا روایتی شاہی خطِ نسخ قدیم اور کلاسیکی قرآنی طباعت",
        badgeText = "Classical Naskh",
        badgeUrdu = "خطِ نسخ قدیم",
        scriptOrigin = "Cairo / Al-Azhar Classical Royal Amiri Naskh Edition",
        fontFamily = AmiriClassicFontFamily,
        fontSizeScale = 1.06f,
        lineHeightMultiplier = 1.94f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF6B1D1D,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.32f,
        paperBgHex = 0xFFFFF8E7,
        category = "MADINAH_NASKH",
        sampleArabic = "اِنَّ هٰذَا الْقُرْاٰنَ يَهْدِيْ لِلَّتِيْ هِيَ اَقْوَمُ وَيُبَشِّرُ الْمُؤْمِنِيْنَ ﴿٩﴾"
    ),
    // 6. Mushaf Page-by-Page (Continuous Book Flow - Rasm Uthmani)
    MushafStylePreset(
        id = "Mushaf Continuous Page Flow (Printed Book)",
        titleEnglish = "Mushaf Page-by-Page (Continuous Book Flow)",
        titleUrdu = "مصحف صفحہ بہ صفحہ (مسلسل کتابی تلاوت)",
        subtitleUrdu = "مطبوعہ مصحف الشریف کے صفحے کی طرح آیات کی مسلسل کتابی تلاوت مع رسم عثمانی",
        badgeText = "Printed Page",
        badgeUrdu = "مطبوعہ صفحہ",
        scriptOrigin = "Continuous Printed Mushaf Page Flow • Rasm Uthmani",
        fontFamily = KfgqpcUthmanicHafsFontFamily,
        fontSizeScale = 1.10f,
        lineHeightMultiplier = 1.88f,
        isContinuousPageFlow = true,
        accentColorHex = 0xFF1E3A2F,
        borderGoldHex = 0xFFEAB308,
        paperTintAlpha = 0.35f,
        paperBgHex = 0xFFFEF9E7,
        category = "TAJWEED_SPECIAL",
        sampleArabic = "الرَّحْمٰنُ ١ عَلَّمَ الْقُرْاٰنَ ٢ خَلَقَ الْاِنْسَانَ ٣ عَلَّمَهُ الْبَيَانَ ٤"
    ),
    // 7. Taj Company 16-Line Authentic Saleem Script
    MushafStylePreset(
        id = "Taj Company 16-Line Saleem (Authentic)",
        titleEnglish = "Taj Company 16-Line Mushaf (Authentic Saleem)",
        titleUrdu = "تاج کمپنی 16 لائن مصحف (اصل پاکستانی خطِ سلیم)",
        subtitleUrdu = "تاج کمپنی کا مستند قرآنی خط مع کھڑا زبر، کھڑی زیر، الٹا پیش، جزم اور رموزِ اوقاف",
        badgeText = "Taj 16-Line Saleem",
        badgeUrdu = "تاج کمپنی 16 لائن",
        scriptOrigin = "Taj Company Authentic 16-Line Standard • PDMS Saleem Script",
        fontFamily = TajCompanySaleemFontFamily,
        fontSizeScale = 1.18f,
        lineHeightMultiplier = 1.82f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF064E3B,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.26f,
        paperBgHex = 0xFFFFFDF5,
        category = "TAJ_COMPANY",
        sampleArabic = "اُولٰٓئِكَ عَلٰى هُدًى مِّنْ رَّبِّهِمْ ۚ وَاُولٰٓئِكَ هُمُ الْمُفْلِحُوْنَ ﴿٥﴾"
    ),
    // 8. Al-Qalam Quran Majeed (Famous Pakistani Qurani Arabic Calligraphy Style)
    MushafStylePreset(
        id = "Al-Qalam Quran Majeed (Qurani Arabic)",
        titleEnglish = "Al-Qalam Quran Majeed (Qurani Arabic Font)",
        titleUrdu = "القلم قرآن مجید خط (خوبصورت قرآنی عربی فونٹ)",
        subtitleUrdu = "پاکستان و ہند کا سب سے مقبول قرآنی عربی خط جس میں اعراب اور الفاظ موتیوں کی طرح واضح ہیں",
        badgeText = "Al-Qalam Majeed",
        badgeUrdu = "القلم قرآن مجید",
        scriptOrigin = "Al-Qalam Quran Majeed • Authentic Qurani Arabic Calligraphy",
        fontFamily = AlQalamQuranMajeedFontFamily,
        fontSizeScale = 1.16f,
        lineHeightMultiplier = 1.86f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF065F46,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFFFEF7,
        category = "QURANI_SPECIAL",
        sampleArabic = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ ﴿١﴾ اَلْحَمْدُ لِلّٰهِ رَبِّ الْعٰلَمِيْنَ ﴿٢﴾"
    ),
    // 9. Noorehuda Qurani Arabic Font (نورِ ہدیٰ قرآنی عربی خط)
    MushafStylePreset(
        id = "Noorehuda Qurani Arabic Script",
        titleEnglish = "Noorehuda Qurani Font (Pakistani Indo-Pak)",
        titleUrdu = "خطِ نورِ ہدیٰ قرآنی (واضح اعراب والا قرآنی خط)",
        subtitleUrdu = "تلاوتِ قرآن کے لیے خصوصی طور پر تیار کردہ نورِ ہدیٰ عربی خط مع مکمل کھڑا زبر اور رموزِ اوقاف",
        badgeText = "Noorehuda Quran",
        badgeUrdu = "خطِ نورِ ہدیٰ قرآنی",
        scriptOrigin = "Noorehuda Authentic Indo-Pak Qurani Arabic Script",
        fontFamily = NoorehudaQuranFontFamily,
        fontSizeScale = 1.20f,
        lineHeightMultiplier = 1.86f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF047857,
        borderGoldHex = 0xFFF59E0B,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFFFDF6,
        category = "QURANI_SPECIAL",
        sampleArabic = "ذٰلِكَ الْكِتٰبُ لَا رَيْبَ ۛ فِيْهِ ۛ هُدًى لِّلْمُتَّقِيْنَ ﴿٢﴾"
    ),
    // 10. Me_Quran Arabic Font Style (خطِ می قرآن العربی)
    MushafStylePreset(
        id = "Me_Quran Classic Arabic Font",
        titleEnglish = "Me_Quran Arabic Script (Crystal-Clear I'rab)",
        titleUrdu = "خطِ می قرآن العربی (عالمی قرآنی عربی اسٹائل)",
        subtitleUrdu = "قرآنی ایپس کا مشہور ترین عربی فونٹ اسٹائل جس میں ہر حرکت اور آیت کا نشان انتہائی دلکش ہے",
        badgeText = "Me_Quran Arabic",
        badgeUrdu = "می قرآن عربی خط",
        scriptOrigin = "Me_Quran Volt NewMet • International Quranic Arabic Font",
        fontFamily = MeQuranArabicFontFamily,
        fontSizeScale = 1.08f,
        lineHeightMultiplier = 1.92f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF0F766E,
        borderGoldHex = 0xFFD4AF37,
        paperTintAlpha = 0.27f,
        paperBgHex = 0xFFF0FDF4,
        category = "QURANI_SPECIAL",
        sampleArabic = "اَللّٰهُ لَآ اِلٰهَ اِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ ۚ لَا تَأْخُذُهٗ سِنَةٌ وَّلَا نَوْمٌ ﴿٢٥٥﴾"
    ),
    // 11. Al-Qalam Classic Qurani Font (القلم کلاسک قرآنی خط)
    MushafStylePreset(
        id = "Al-Qalam Classic Qurani Font",
        titleEnglish = "Al-Qalam Classic Qurani (Traditional Mushaf)",
        titleUrdu = "القلم کلاسک قرآنی خط (روایتی مصحف اسٹائل)",
        subtitleUrdu = "روایتی قرآنی طباعت کا خوبصورت اور متوازن عربی خط جو آنکھوں کو تھکنے نہیں دیتا",
        badgeText = "Al-Qalam Classic",
        badgeUrdu = "القلم کلاسک قرآنی",
        scriptOrigin = "Al-Qalam Traditional Quranic Script • Pakistan",
        fontFamily = AlQalamQuranClassicFontFamily,
        fontSizeScale = 1.15f,
        lineHeightMultiplier = 1.86f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF14532D,
        borderGoldHex = 0xFFEAB308,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFEFCE8,
        category = "QURANI_SPECIAL",
        sampleArabic = "يٰسٓ ﴿١﴾ وَالْقُرْاٰنِ الْحَكِيْمِ ﴿٢﴾ اِنَّكَ لَمِنَ الْمُرْسَلِيْنَ ﴿٣﴾"
    ),
    // 12. Kitab Quranic Arabic Font (خطِ کتاب القرآنی)
    MushafStylePreset(
        id = "Kitab Quranic Arabic Script",
        titleEnglish = "Kitab Quranic Naskh (Spacious Easy Reading)",
        titleUrdu = "خطِ کتاب القرآنی (کشادہ اور آسان قرآنی عربی خط)",
        subtitleUrdu = "خالد حسنی کا تیار کردہ مستند قرآنی خطِ کتاب جس میں الفاظ اور اعراب انتہائی صاف اور کھلے ہیں",
        badgeText = "Kitab Quranic",
        badgeUrdu = "خطِ کتاب القرآنی",
        scriptOrigin = "Kitab Classical Quranic Typography • AlifType",
        fontFamily = KitabQuranFontFamily,
        fontSizeScale = 1.10f,
        lineHeightMultiplier = 1.90f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF1E3A8A,
        borderGoldHex = 0xFF38BDF8,
        paperTintAlpha = 0.26f,
        paperBgHex = 0xFFF8FAFC,
        category = "QURANI_SPECIAL",
        sampleArabic = "اِنَّآ اَعْطَيْنٰكَ الْكَوْثَرَ ﴿١﴾ فَصَلِّ لِرَبِّكَ وَانْحَرْ ﴿٢﴾"
    ),
    // 13. Taj Company 13-Line Extra Large Bold South Asian Script
    MushafStylePreset(
        id = "Taj Company 13-Line (Bold South Asian)",
        titleEnglish = "Taj Company 13-Line (Extra Large Bold)",
        titleUrdu = "تاج کمپنی 13 لائن مصحف (بڑا اور موٹا خط)",
        subtitleUrdu = "بزرگوں اور انتہائی آسان تلاوت کے لیے تاج کمپنی کا بڑا جلی 13 لائن رسم الخط",
        badgeText = "Taj 13-Line Large",
        badgeUrdu = "تاج 13 لائن بڑا",
        scriptOrigin = "Taj Company 13-Line Large Print Edition • Lateef Bold",
        fontFamily = LateefQuranFontFamily,
        fontSizeScale = 1.32f,
        lineHeightMultiplier = 1.76f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF0F766E,
        borderGoldHex = 0xFFFBBF24,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFF0FDF4,
        category = "TAJ_COMPANY",
        sampleArabic = "اَللّٰهُ لَآ اِلٰهَ اِلَّا هُوَ الْحَيُّ الْقَيُّوْمُ ﴿٢٥٥﴾"
    ),
    // 14. Taj Company 16-Line Fine Lateef Regular (Crystal-Clear Separated I'rab)
    MushafStylePreset(
        id = "Taj Company 16-Line Fine (Lateef Regular)",
        titleEnglish = "Taj Company 16-Line Fine (Open I'rab Script)",
        titleUrdu = "تاج کمپنی 16 لائن نفیس خط (کھلا اور واضح اعراب)",
        subtitleUrdu = "تلاوت میں آسانی کے لیے باریک اور کھلا پاکستانی خط جس میں ہر زیر، زبر اور جزم الگ نظر آئے",
        badgeText = "Taj Fine I'rab",
        badgeUrdu = "تاج نفیس کھلا خط",
        scriptOrigin = "Pakistani Fine Open-Diacritic Quran Script • Lateef Regular",
        fontFamily = LateefRegularQuranFontFamily,
        fontSizeScale = 1.28f,
        lineHeightMultiplier = 1.82f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF065F46,
        borderGoldHex = 0xFF10B981,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFFFDF8,
        category = "TAJ_COMPANY",
        sampleArabic = "اِهْدِنَا الصِّرَاطَ الْمُسْتَقِيْمَ ﴿٦﴾ صِرَاطَ الَّذِيْنَ اَنْعَمْتَ عَلَيْهِمْ ﴿٧﴾"
    ),
    // 15. Taj Company Harmattan Spacious Tajweedi (Easy Reading & Separated Harakat)
    MushafStylePreset(
        id = "Taj Company Spacious I'rab (Harmattan Bold)",
        titleEnglish = "Taj Company Spacious I'rab (Easy Reading Bold)",
        titleUrdu = "تاج کمپنی کشادہ تجویدی خط (واضح ترین اعراب)",
        subtitleUrdu = "نئے پڑھنے والوں اور طلبہ کے لیے کھلے حروف اور نمایاں کھڑا زبر، الٹا پیش و سکون والا خط",
        badgeText = "Easy I'rab Bold",
        badgeUrdu = "کشادہ تجویدی خط",
        scriptOrigin = "Spacious Quranic I'rab & Tajweed Script • Harmattan Bold",
        fontFamily = HarmattanQuranFontFamily,
        fontSizeScale = 1.22f,
        lineHeightMultiplier = 1.86f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF1E3A8A,
        borderGoldHex = 0xFFD97706,
        paperTintAlpha = 0.28f,
        paperBgHex = 0xFFFEFCE8,
        category = "TAJ_COMPANY",
        sampleArabic = "وَمِنَ النَّاسِ مَنْ يَّقُوْلُ اٰمَنَّا بِاللّٰهِ وَبِالْيَوْمِ الْاٰخِرِ ﴿٨﴾"
    ),
    // 16. Scheherazade Regular Open Naskh (Delicate & Non-Crowded Diacritics)
    MushafStylePreset(
        id = "Madinah Open Naskh (Scheherazade Regular)",
        titleEnglish = "Arabian Open Naskh (Crystal Clear I'rab)",
        titleUrdu = "خطِ نسخ لطیف و کشادہ (صاف اور کھلا اعراب)",
        subtitleUrdu = "طویل تلاوت کے لیے آنکھوں کو ٹھنڈک دینے والا نفیس خطِ نسخ جس میں اعراب بالکل جدا ہیں",
        badgeText = "Open Naskh",
        badgeUrdu = "خطِ نسخ کشادہ",
        scriptOrigin = "Classical Open Naskh Calligraphy • Scheherazade Regular",
        fontFamily = ScheherazadeRegularFontFamily,
        fontSizeScale = 1.08f,
        lineHeightMultiplier = 1.90f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF0369A1,
        borderGoldHex = 0xFF0EA5E9,
        paperTintAlpha = 0.26f,
        paperBgHex = 0xFFF8FAFC,
        category = "MADINAH_NASKH",
        sampleArabic = "اَلرَّحْمٰنُ عَلَى الْعَرْشِ اسْتَوٰى ﴿٥﴾ لَهٗ مَا فِي السَّمٰوٰتِ وَمَا فِي الْاَرْضِ ﴿٦﴾"
    ),
    // 17. Modern HD Noto Naskh Quran (Ultra-Legible Mobile Screen Typography)
    MushafStylePreset(
        id = "Modern HD Quran Naskh (Noto Naskh Arabic)",
        titleEnglish = "Modern HD Mobile Quran Script (Noto Naskh)",
        titleUrdu = "خطِ نسخ جدید ایچ ڈی (موبائل ریڈنگ اسپیشل)",
        subtitleUrdu = "موبائل اسکرین پر چھوٹے اور بڑے ہر سائز میں ١٠٠٪ صاف پڑھنے کے لیے جدید قرآنی نسخ خط",
        badgeText = "Modern HD Naskh",
        badgeUrdu = "جدید ایچ ڈی نسخ",
        scriptOrigin = "High-Definition Mobile Screen Naskh • Noto Naskh Quranic",
        fontFamily = NotoNaskhQuranFontFamily,
        fontSizeScale = 1.04f,
        lineHeightMultiplier = 1.92f,
        isContinuousPageFlow = false,
        accentColorHex = 0xFF312E81,
        borderGoldHex = 0xFF818CF8,
        paperTintAlpha = 0.25f,
        paperBgHex = 0xFFEEF2FF,
        category = "MADINAH_NASKH",
        sampleArabic = "قُلْ هُوَ اللّٰهُ اَحَدٌ ﴿١﴾ اَللّٰهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُوْلَدْ ﴿٣﴾"
    )
)

fun resolveMushafStylePreset(mushafType: String): MushafStylePreset {
    val normalized = mushafType.trim()
    AVAILABLE_MUSHAF_TYPES.firstOrNull { it.id.equals(normalized, ignoreCase = true) }?.let { return it }
    return when {
        normalized.contains("Madinah Uthmani", ignoreCase = true) ||
            normalized.contains("Uthmanic Hafs", ignoreCase = true) ||
            normalized.contains("KFGQPC", ignoreCase = true) ||
            normalized.contains("Unicode", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[0]
        normalized.contains("Indo-Pak 16", ignoreCase = true) ||
            normalized.contains("Al-Qalam Tajweedi", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[1]
        normalized.contains("15", ignoreCase = true) ||
            normalized.contains("Hafizi", ignoreCase = true) ||
            normalized.contains("Hifz", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[2]
        normalized.contains("Tajweed", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[3]
        normalized.contains("Azhar", ignoreCase = true) ||
            normalized.contains("Amiri", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[4]
        normalized.contains("Continuous", ignoreCase = true) ||
            normalized.contains("Book", ignoreCase = true) ||
            normalized.contains("Page Flow", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[5]
        normalized.contains("Saleem", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[6]
        normalized.contains("Quran Majeed", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[7]
        normalized.contains("Noorehuda", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[8]
        normalized.contains("Me_Quran", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[9]
        normalized.contains("Classic Qurani", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[10]
        normalized.contains("Kitab", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[11]
        normalized.contains("13", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[12]
        normalized.contains("Lateef Regular", ignoreCase = true) ||
            normalized.contains("16-Line Fine", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[13]
        normalized.contains("Harmattan", ignoreCase = true) ||
            normalized.contains("Spacious I'rab", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[14]
        normalized.contains("Scheherazade Regular", ignoreCase = true) ||
            normalized.contains("Open Naskh", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[15]
        normalized.contains("Noto Naskh", ignoreCase = true) ||
            normalized.contains("Modern HD", ignoreCase = true) -> AVAILABLE_MUSHAF_TYPES[16]
        else -> AVAILABLE_MUSHAF_TYPES[0]
    }
}

/**
 * Formats an Ayah number into Arabic-Indic digits.
 * Note: KfgqpcUthmanicHafsFontFamily (uthmanic_hafs.ttf) has built-in OpenType ligatures
 * that automatically render bare Arabic-Indic digits (١..٢٨٦) inside an ornate Uthmanic
 * End-of-Ayah medallion, so wrapping in ﴿ ﴾ is only used for non-Uthmanic fonts.
 */
fun formatArabicVerseNumber(
    number: Int,
    useOrnamentalBrackets: Boolean = false
): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString {
        if (useOrnamentalBrackets) append("﴿")
        number.toString().forEach { ch ->
            if (ch in '0'..'9') append(arabicDigits[ch - '0']) else append(ch)
        }
        if (useOrnamentalBrackets) append("﴾")
    }
}

fun formatArabicVerseNumberForFont(number: Int, fontFamily: FontFamily): String {
    return formatArabicVerseNumber(
        number = number,
        useOrnamentalBrackets = (fontFamily != KfgqpcUthmanicHafsFontFamily)
    )
}

fun formatArabicTextForFont(text: String, fontFamily: FontFamily): String {
    return if (fontFamily == KfgqpcUthmanicHafsFontFamily) {
        text.replace("﴿", "").replace("﴾", "")
    } else {
        text
    }
}

data class MushafPaperStyle(
    val id: String,
    val labelUrdu: String,
    val bgHex: Long,
    val borderHex: Long,
    val textHex: Long,
    val secondaryTextHex: Long,
    val isDark: Boolean
)

val GLOBAL_MUSHAF_PAPER_STYLES = listOf(
    MushafPaperStyle(
        id = "royal_cream",
        labelUrdu = "شاہی کریم کاغذ",
        bgHex = 0xFFFFFDF6,
        borderHex = 0xFFD4AF37,
        textHex = 0xFF14281D,
        secondaryTextHex = 0xFF065F46,
        isDark = false
    ),
    MushafPaperStyle(
        id = "madinah_gold",
        labelUrdu = "مدینہ سنہرا کاغذ",
        bgHex = 0xFFFEF9E7,
        borderHex = 0xFFC59B27,
        textHex = 0xFF1F2937,
        secondaryTextHex = 0xFF92400E,
        isDark = false
    ),
    MushafPaperStyle(
        id = "taj_white",
        labelUrdu = "تاج کمپنی سفید",
        bgHex = 0xFFFFFFFF,
        borderHex = 0xFF059669,
        textHex = 0xFF064E3B,
        secondaryTextHex = 0xFF047857,
        isDark = false
    ),
    MushafPaperStyle(
        id = "emerald_night",
        labelUrdu = "زمرد نائٹ موڈ",
        bgHex = 0xFF071F16,
        borderHex = 0xFFD4AF37,
        textHex = 0xFFFEF3C7,
        secondaryTextHex = 0xFFA7F3D0,
        isDark = true
    ),
    // Feature #5: warm sepia for long reading, and true black for night / AMOLED screens
    MushafPaperStyle(
        id = "sepia_warm",
        labelUrdu = "سیپیا (آنکھوں کو آرام)",
        bgHex = 0xFFF4ECD8,
        borderHex = 0xFFB08D57,
        textHex = 0xFF3E2C1C,
        secondaryTextHex = 0xFF6B5440,
        isDark = false
    ),
    MushafPaperStyle(
        id = "midnight_black",
        labelUrdu = "رات کا سیاہ (OLED)",
        bgHex = 0xFF000000,
        borderHex = 0xFF8A7330,
        textHex = 0xFFE8DDB5,
        secondaryTextHex = 0xFFA1A1AA,
        isDark = true
    )
)

fun resolveMushafPaperStyle(paperId: String, fallbackPaperBgHex: Long = 0xFFFFFDF6): MushafPaperStyle {
    return GLOBAL_MUSHAF_PAPER_STYLES.firstOrNull { it.id.equals(paperId.trim(), ignoreCase = true) }
        ?: GLOBAL_MUSHAF_PAPER_STYLES.first().copy(bgHex = fallbackPaperBgHex)
}

fun resolveIrabLineHeightBoost(irabSpacingMode: String): Float {
    return when (irabSpacingMode.trim().lowercase()) {
        "standard" -> 0.94f
        "extra_clear" -> 1.22f
        else -> 1.08f
    }
}
