package com.example.data.repository

import android.util.Log
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.LearningDataset
import com.example.data.dataset.QuranAyahDataset
import com.example.data.dataset.SurahDataset
import com.example.data.local.dao.QuranDao
import com.example.data.local.entity.CachedAyahEntity
import com.example.data.model.Ayah
import com.example.data.model.JuzInfo
import com.example.data.model.QuizQuestion
import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.data.model.ThematicTopic
import com.example.data.remote.QuranApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class QuranRepository(
    private val quranDao: QuranDao? = null,
    private val apiService: QuranApiService = QuranApiService(),
    private val agentService: com.example.data.remote.IslamicAgentService = com.example.data.remote.IslamicAgentService()
) {

    // Ultra-fast in-memory cache for 0ms instant display of verified tafsirs
    private val tafsirMemoryCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val prefetchJobScope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())

    private fun isGenuineLiveApiCachedText(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val trimmed = text.trim()
        if (trimmed.length < 120) return false
        if (com.example.data.dataset.TafsirDataset.isPlaceholder(trimmed)) return false
        val hasLegacyThirdPartyBlock = trimmed.contains("تقابلی مستند تراجم") ||
                trimmed.contains("Comparative Authentic Translations") ||
                trimmed.contains("امہات التفاسیر کے اصل عربی متون") ||
                trimmed.contains("مستند تفسیری حواشی و نکات") ||
                trimmed.contains("تکمیلی تفسیری افادات") ||
                trimmed.contains("جالندھری") ||
                trimmed.contains("جوناگڑھی") ||
                trimmed.contains("احمد رضا خان")
        return !hasLegacyThirdPartyBlock
    }

    /**
     * Fast synchronous check for instantly displaying cached Online API Tafsir with 0ms UI delay.
     */
    fun getTafsirQuick(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String
    ): String? {
        val cacheKey = "$scholar-$language-$surahNumber:$ayahNumber"
        tafsirMemoryCache[cacheKey]?.let { cached ->
            if (isGenuineLiveApiCachedText(cached) && !cached.contains("براہِ راست تفصیلی بیانِ مفسر") && !cached.contains("Direct First-Person Exegesis")) {
                return cached
            }
        }
        return null
    }

    /**
     * Fast synchronous getter for Offline Main Tafseer System (آف لائن سسٹم — بنیادی تفسیری ذخیرہ)
     */
    fun getOfflineMainTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): String {
        val ayah = getAyah(surahNumber, ayahNumber)
        return com.example.data.dataset.TafsirDataset.buildOfflineMainScholarTafsir(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            scholar = scholar,
            language = language,
            arabicText = ayah?.textArabic.orEmpty(),
            translationUrdu = ayah?.translationUrdu.orEmpty(),
            translationEn = ayah?.translation.orEmpty(),
            includeWordByWord = true,
            enforceDirectVoice = true
        )
    }

    /**
     * Prefetches next and previous Ayah tafsirs in background for silky smooth navigation.
     */
    fun prefetchAdjacentTafsirs(
        surahNumber: Int,
        ayahNumber: Int,
        totalAyahs: Int,
        scholar: ScholarType,
        language: String
    ) {
        prefetchJobScope.launch {
            val nextAyah = ayahNumber + 1
            val prevAyah = ayahNumber - 1

            if (nextAyah <= totalAyahs) {
                val nextKey = "$scholar-$language-$surahNumber:$nextAyah"
                if (!tafsirMemoryCache.containsKey(nextKey)) {
                    try {
                        getTafsirWithSource(surahNumber, nextAyah, scholar, language, forceRefresh = false)
                    } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranRepository", e) }
                }
            }

            if (prevAyah >= 1) {
                val prevKey = "$scholar-$language-$surahNumber:$prevAyah"
                if (!tafsirMemoryCache.containsKey(prevKey)) {
                    try {
                        getTafsirWithSource(surahNumber, prevAyah, scholar, language, forceRefresh = false)
                    } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranRepository", e) }
                }
            }
        }
    }

    fun getAllSurahs(): List<Surah> = SurahDataset.allSurahs

    fun getAllJuz(): List<JuzInfo> = JuzDataset.allJuz

    fun getJuzInfo(number: Int): JuzInfo? = JuzDataset.getJuz(number)

    fun getSurahByNumber(number: Int): Surah? {
        return SurahDataset.allSurahs.find { it.number == number }
    }

    fun filterSurahs(
        query: String = "",
        revelationFilter: RevelationType? = null,
        juzFilter: Int? = null,
        bookmarkedSurahIds: Set<Int> = emptySet(),
        favoritesOnly: Boolean = false
    ): List<Surah> {
        val trimmedQuery = query.trim()

        val isMakkiQuery = trimmedQuery.equals("makki", ignoreCase = true) ||
                trimmedQuery.equals("meccan", ignoreCase = true) ||
                trimmedQuery.equals("مکی", ignoreCase = true) ||
                trimmedQuery.equals("مكية", ignoreCase = true)
        val isMadaniQuery = trimmedQuery.equals("madni", ignoreCase = true) ||
                trimmedQuery.equals("madani", ignoreCase = true) ||
                trimmedQuery.equals("medinan", ignoreCase = true) ||
                trimmedQuery.equals("مدني", ignoreCase = true) ||
                trimmedQuery.equals("مدنية", ignoreCase = true)

        // Check if query is targeting a specific Juz (e.g. "juz 30", "juz30", "para 30", "amma", "tabarak")
        val extractedJuzFromQuery = parseJuzFromQuery(trimmedQuery)

        return SurahDataset.allSurahs.filter { surah ->
            val matchesQuery = when {
                trimmedQuery.isBlank() -> true
                isMakkiQuery -> surah.revelationType == RevelationType.MECCAN
                isMadaniQuery -> surah.revelationType == RevelationType.MEDINAN
                extractedJuzFromQuery != null -> {
                    val surahsInQueriedJuz = JuzDataset.getSurahsForJuz(extractedJuzFromQuery)
                    surahsInQueriedJuz.contains(surah.number)
                }
                else -> matchesSurah(surah, trimmedQuery)
            }

            val matchesRevelation = revelationFilter == null || surah.revelationType == revelationFilter
            val matchesJuz = if (juzFilter == null) {
                true
            } else {
                val surahsInJuz = JuzDataset.getSurahsForJuz(juzFilter)
                if (surahsInJuz.isNotEmpty()) {
                    surahsInJuz.contains(surah.number)
                } else {
                    surah.juzStart == juzFilter
                }
            }
            val matchesFavorite = !favoritesOnly || bookmarkedSurahIds.contains(surah.number)

            matchesQuery && matchesRevelation && matchesJuz && matchesFavorite
        }
    }

    private companion object {
        private val SURAH_NUM_REGEX = Regex("""\b(\d{1,3})\b""")
        private val ARABIC_TASHKEEL_REGEX = Regex("""[\u0617-\u061A\u064B-\u0652\u0670\u06D6-\u06ED]""")
        private val ALEF_VARIANTS_REGEX = Regex("""[إأآٱٲٳ]""")
        private val SURAH_PREFIX_AR_REGEX = Regex("""^(سورة|سورۃ|سوره)\s*""")
        private val SURAH_PREFIX_EN_REGEX = Regex("""^(surah|surat|sura|chapter|ch)\s*""")
        private val NON_ALPHANUM_REGEX = Regex("""[^a-z0-9]""")
        private val EN_ARTICLES = listOf("al", "ar", "an", "as", "at", "ad", "az", "ash", "ath", "adh")
    }

    private fun matchesSurah(surah: Surah, rawQuery: String): Boolean {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) return true

        // 1. Direct number check (e.g. "36", "surah 36", "sura 2", "#2")
        val numMatch = SURAH_NUM_REGEX.find(trimmed)
        if (numMatch != null) {
            val num = numMatch.groupValues[1].toIntOrNull()
            if (num == surah.number) return true
        }

        // 2. English normalization match
        val normQEn = normalizeEnglish(trimmed)
        if (normQEn.isNotBlank()) {
            val sEn = normalizeEnglish(surah.nameEnglish)
            val sTr = normalizeEnglish(surah.translationEnglish)
            if (sEn.contains(normQEn) || normQEn.contains(sEn) || sTr.contains(normQEn)) {
                return true
            }
        }

        // 3. Arabic / Urdu normalization match
        val normQAr = normalizeArabic(trimmed)
        if (normQAr.isNotBlank()) {
            val sAr = normalizeArabic(surah.nameArabic)
            if (sAr.contains(normQAr) || normQAr.contains(sAr)) {
                return true
            }
        }

        // 4. Aliases dictionary check
        val aliases = surahAliases[surah.number]
        if (aliases != null) {
            for (alias in aliases) {
                val normAliasEn = normalizeEnglish(alias)
                if (normQEn.isNotBlank() && normAliasEn.isNotBlank()) {
                    if (normAliasEn.contains(normQEn) || normQEn.contains(normAliasEn)) {
                        return true
                    }
                }
                val normAliasAr = normalizeArabic(alias)
                if (normQAr.isNotBlank() && normAliasAr.isNotBlank()) {
                    if (normAliasAr.contains(normQAr) || normQAr.contains(normAliasAr)) {
                        return true
                    }
                }
            }
        }

        return false
    }

    private fun normalizeArabic(text: String): String {
        if (text.isBlank()) return ""
        var t = text
        // Remove diacritics / tashkeel
        t = t.replace(ARABIC_TASHKEEL_REGEX, "")
        // Normalize Urdu/Arabic Yeh
        t = t.replace('\u06CC', '\u064A')
            .replace('\u06D2', '\u064A')
            .replace('\u0649', '\u064A')
            .replace('\u0626', '\u064A')
        // Normalize Urdu/Arabic Heh
        t = t.replace('\u06C1', '\u0647')
            .replace('\u06BE', '\u0647')
            .replace('ة', 'ه')
            .replace('ۃ', 'ه')
        // Normalize Alef variants
        t = t.replace(ALEF_VARIANTS_REGEX, "ا")
        // Normalize Kaf
        t = t.replace('\u06A9', '\u0643').replace('\u06AF', '\u0643')
        // Strip common prefixes
        t = t.replace(SURAH_PREFIX_AR_REGEX, "")
        t = t.trim()
        if (t.startsWith("ال") && t.length > 2) {
            t = t.substring(2)
        }
        return t.trim()
    }

    private fun normalizeEnglish(text: String): String {
        if (text.isBlank()) return ""
        var t = text.lowercase(Locale.US)
        t = t.replace(SURAH_PREFIX_EN_REGEX, "")
        t = t.replace(NON_ALPHANUM_REGEX, "")
        // Phonetics
        t = t.replace("ee", "i").replace("oo", "u").replace("eh", "ah")
        // Strip leading articles
        for (p in EN_ARTICLES) {
            if (t.startsWith(p) && t.length > p.length + 1) {
                t = t.substring(p.length)
                break
            }
        }
        return t.trim()
    }

    private val surahAliases: Map<Int, List<String>> = mapOf(
        1 to listOf("fatiha", "fatihah", "opener", "فاتحه", "فاتحہ", "الحمد"),
        2 to listOf("baqara", "baqarah", "baqra", "cow", "بقره", "بقرہ"),
        3 to listOf("imran", "ali imran", "al imran", "عمران", "آل عمران"),
        4 to listOf("nisa", "nisaa", "women", "نساء"),
        5 to listOf("maida", "maidah", "table", "مائده", "مائدہ"),
        6 to listOf("anam", "anaam", "cattle", "انعام"),
        7 to listOf("araf", "aaraaf", "heights", "اعراف"),
        8 to listOf("anfal", "anfaal", "spoils", "انفال"),
        9 to listOf("tawbah", "tawba", "tauba", "toba", "repentance", "توبه", "توبہ"),
        10 to listOf("yunus", "jonah", "یونس"),
        11 to listOf("hud", "هود"),
        12 to listOf("yusuf", "joseph", "یوسف"),
        13 to listOf("rad", "raad", "thunder", "رعد"),
        14 to listOf("ibrahim", "abraham", "ابراهیم", "ابراہیم"),
        15 to listOf("hijr", "rocky", "حجر"),
        16 to listOf("nahl", "bee", "نحل"),
        17 to listOf("isra", "bani israel", "night journey", "اسراء", "بنی اسرائیل"),
        18 to listOf("kahf", "cave", "کهف", "کہف"),
        19 to listOf("maryam", "mary", "مریم"),
        20 to listOf("taha", "ta-ha", "طه"),
        21 to listOf("anbiya", "ambiya", "prophets", "انبیاء", "انبیا"),
        22 to listOf("hajj", "pilgrimage", "حج"),
        23 to listOf("muminun", "mominoon", "believers", "مومنون"),
        24 to listOf("nur", "noor", "light", "نور"),
        25 to listOf("furqan", "criterion", "فرقان"),
        26 to listOf("shuara", "poets", "شعراء"),
        27 to listOf("naml", "ant", "نمل"),
        28 to listOf("qasas", "stories", "قصص"),
        29 to listOf("ankabut", "spider", "عنکبوت"),
        30 to listOf("rum", "room", "romans", "روم"),
        31 to listOf("luqman", "لقمان"),
        32 to listOf("sajda", "sajdah", "prostration", "سجده", "سجدہ"),
        33 to listOf("ahzab", "combined forces", "احزاب"),
        34 to listOf("saba", "sheba", "سبا", "سبأ"),
        35 to listOf("fatir", "originator", "فاطر"),
        36 to listOf("yasin", "yaseen", "ya-sin", "یاسین", "یسین", "یس"),
        37 to listOf("saffat", "صافات"),
        38 to listOf("sad", "ص"),
        39 to listOf("zumar", "troops", "زمر"),
        40 to listOf("ghafir", "momin", "forgiver", "غافر", "مومن"),
        41 to listOf("fussilat", "ha mim sajda", "فصلت"),
        42 to listOf("shura", "consultation", "شوری"),
        43 to listOf("zukhruf", "gold", "زخرف"),
        44 to listOf("dukhan", "smoke", "دخان"),
        45 to listOf("jathiya", "jathiyah", "crouching", "جاثیه", "جاثیہ"),
        46 to listOf("ahqaf", "sandhills", "احقاف"),
        47 to listOf("muhammad", "محمد"),
        48 to listOf("fath", "fateh", "victory", "فتح"),
        49 to listOf("hujurat", "rooms", "حجرات"),
        50 to listOf("qaf", "ق"),
        51 to listOf("dhariyat", "zariyat", "winds", "ذاریات"),
        52 to listOf("tur", "toor", "mount", "طور"),
        53 to listOf("najm", "star", "نجم"),
        54 to listOf("qamar", "moon", "قمر"),
        55 to listOf("rahman", "rehman", "ar rahman", "beneficent", "رحمان", "الرحمن"),
        56 to listOf("waqia", "waqiah", "event", "واقعه", "واقعہ"),
        57 to listOf("hadid", "hadeed", "iron", "حدید"),
        58 to listOf("mujadila", "mujadilah", "dispute", "مجادلہ", "مجادله"),
        59 to listOf("hashr", "exile", "حشر"),
        60 to listOf("mumtahana", "mumtahanah", "examined", "ممتحنہ", "ممتحنه"),
        61 to listOf("saff", "ranks", "صف"),
        62 to listOf("juma", "jumah", "jumuah", "friday", "جمعه", "جمعہ"),
        63 to listOf("munafiqun", "munafiqoon", "hypocrites", "منافقون"),
        64 to listOf("taghabun", "loss", "تغابن"),
        65 to listOf("talaq", "divorce", "طلاق"),
        66 to listOf("tahrim", "prohibition", "تحریم"),
        67 to listOf("mulk", "sovereignty", "tabarak", "ملک", "تبارک"),
        68 to listOf("qalam", "pen", "noon", "قلم", "ن"),
        69 to listOf("haqqa", "haqqah", "reality", "حاقه", "حاقہ"),
        70 to listOf("maarij", "معارج"),
        71 to listOf("nuh", "nooh", "noah", "نوح"),
        72 to listOf("jinn", "jin", "جن"),
        73 to listOf("muzammil", "muzzammil", "مزمل"),
        74 to listOf("mudassir", "muddathir", "مدثر"),
        75 to listOf("qiyama", "qiyamah", "resurrection", "قیامت", "قیامه", "قیامہ"),
        76 to listOf("insan", "dahr", "man", "انسان", "دہر"),
        77 to listOf("mursalat", "مرسلات"),
        78 to listOf("naba", "amma", "announcement", "نبا", "عم", "عمّ"),
        79 to listOf("naziat", "نازعات"),
        80 to listOf("abasa", "frowned", "عبس"),
        81 to listOf("takwir", "تکویر"),
        82 to listOf("infitar", "انفطار"),
        83 to listOf("mutaffifin", "مطففین"),
        84 to listOf("inshiqaq", "انشقاق"),
        85 to listOf("buruj", "burooj", "بروج"),
        86 to listOf("tariq", "طارق"),
        87 to listOf("ala", "aala", "اعلی"),
        88 to listOf("ghashiya", "ghashiyah", "غاشیه", "غاشیہ"),
        89 to listOf("fajr", "dawn", "فجر"),
        90 to listOf("balad", "city", "بلد"),
        91 to listOf("shams", "sun", "شمس"),
        92 to listOf("layl", "lail", "night", "لیل"),
        93 to listOf("duha", "zuha", "morning", "ضحی"),
        94 to listOf("sharh", "inshirah", "شرح", "انشراح"),
        95 to listOf("tin", "teen", "fig", "تین"),
        96 to listOf("alaq", "iqra", "clot", "علق", "اقرا", "اقراء"),
        97 to listOf("qadr", "kadr", "power", "قدر"),
        98 to listOf("bayyina", "bayyinah", "بینه", "بینہ"),
        99 to listOf("zilzal", "zalzala", "زلزلہ", "زلزله"),
        100 to listOf("adiyat", "عادیات"),
        101 to listOf("qaria", "qariah", "قارعه", "قارعہ"),
        102 to listOf("takathur", "تکاثر"),
        103 to listOf("asr", "time", "عصر"),
        104 to listOf("humaza", "humazah", "ہمزہ", "همزه"),
        105 to listOf("fil", "feel", "elephant", "فیل"),
        106 to listOf("quraysh", "quraish", "قریش"),
        107 to listOf("maun", "maoon", "ماعون"),
        108 to listOf("kawthar", "kausar", "کوثر"),
        109 to listOf("kafirun", "kafiroon", "کافرون"),
        110 to listOf("nasr", "help", "نصر"),
        111 to listOf("masad", "lahab", "مسد", "لہب"),
        112 to listOf("ikhlas", "tawheed", "اخلاص", "توحید", "قل هو الله"),
        113 to listOf("falaq", "falak", "فلق", "قل اعوذ برب الفلق"),
        114 to listOf("nas", "naas", "ناس", "قل اعوذ برب الناس")
    )

    private fun parseJuzFromQuery(query: String): Int? {
        val lower = query.lowercase().trim()
        if (lower.isEmpty()) return null

        // Direct Juz name alias
        if (lower == "amma" || lower == "juz amma" || lower == "para amma") return 30
        if (lower == "tabarak" || lower == "juz tabarak" || lower == "tabarak alladhi") return 29
        if (lower == "qad samia" || lower == "qad sami'a" || lower == "juz 28") return 28

        val regex = Regex("""(?:juz|para|part|j)\s*(\d{1,2})""", RegexOption.IGNORE_CASE)
        val match = regex.find(lower)
        if (match != null) {
            val num = match.groupValues[1].toIntOrNull()
            if (num != null && num in 1..30) {
                return num
            }
        }
        return null
    }

    /**
     * Retrieves all authentic Ayahs for the requested Surah:
     * 1. Checks local SQLite Room cache.
     * 2. If not cached, fetches complete Surah from authentic Quran API and caches it.
     * 3. Falls back to offline curated dataset if offline.
     */
    suspend fun getAyahsForSurah(surahNumber: Int): List<Ayah> = withContext(Dispatchers.IO) {
        val surah = getSurahByNumber(surahNumber)

        // 1. Primary: Load from 100% authentic offline Quran dataset (covers all 114 Surahs, 6236 Ayahs)
        val offlineAyahs = com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surahNumber)
        if (offlineAyahs.isNotEmpty() && (surah == null || offlineAyahs.size >= surah.numberOfAyahs)) {
            return@withContext offlineAyahs
        }

        // 2. Try reading from Room Database cache
        if (quranDao != null && surah != null) {
            try {
                val cached = quranDao.getCachedAyahs(surahNumber)
                if (cached.isNotEmpty() && cached.size >= surah.numberOfAyahs && cached.first().ayahNumber == 1) {
                    return@withContext cached.map { it.toAyah() }
                }
            } catch (e: Exception) {
                Log.w("QuranRepository", "Error reading cached ayahs for $surahNumber", e)
            }
        }

        // 3. Fallback to live authentic Surah with all verses from Al-Quran API if offline load fails
        if (surah != null) {
            try {
                val remoteAyahs = apiService.fetchSurah(surah)
                if (!remoteAyahs.isNullOrEmpty()) {
                    // Cache to Room
                    if (quranDao != null) {
                        try {
                            val entities = remoteAyahs.map { it.toCachedEntity() }
                            quranDao.insertCachedAyahs(entities)
                        } catch (e: Exception) {
                            Log.w("QuranRepository", "Error caching fetched ayahs for $surahNumber", e)
                        }
                    }
                    return@withContext remoteAyahs
                }
            } catch (e: Exception) {
                Log.w("QuranRepository", "Network fetch failed for Surah $surahNumber", e)
            }
        }

        // 4. Curated dataset fallback
        QuranAyahDataset.getAyahsForSurah(surahNumber)
    }

    /**
     * Force-reloads all ayahs for a surah directly from network and updates cache.
     */
    suspend fun reloadSurahFromNetwork(surahNumber: Int): List<Ayah>? = withContext(Dispatchers.IO) {
        val surah = getSurahByNumber(surahNumber) ?: return@withContext null
        try {
            val remoteAyahs = apiService.fetchSurah(surah)
            if (!remoteAyahs.isNullOrEmpty()) {
                if (quranDao != null) {
                    try {
                        val entities = remoteAyahs.map { it.toCachedEntity() }
                        quranDao.insertCachedAyahs(entities)
                    } catch (e: Exception) {
                        Log.w("QuranRepository", "Error caching reloaded ayahs", e)
                    }
                }
                return@withContext remoteAyahs
            }
        } catch (e: Exception) {
            Log.e("QuranRepository", "Error in reloadSurahFromNetwork for $surahNumber", e)
        }
        null
    }

    /**
     * Retrieves authentic Tafsir for a specific Ayah:
     * 1. Checks Room SQLite cache for the specific scholar.
     * 2. If missing or placeholder, fetches authentic live Tafsir from Quran.com API.
     * 3. Saves to Room SQLite cache.
     * 4. Falls back to curated scholarly commentary if offline.
     */
    data class TafsirResult(
        val text: String,
        val isFromLiveApi: Boolean
    )

    fun getLocalTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): String {
        val isEnglish = language.equals("English", ignoreCase = true)
        val ayah = getAyah(surahNumber, ayahNumber)
        val ar = ayah?.textArabic ?: ""
        val ur = ayah?.translationUrdu ?: ""
        val en = ayah?.translation ?: ""
        return if (isEnglish) {
            com.example.data.dataset.TafsirDataset.getEnglishTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                arabicText = ar,
                translationEn = en,
                translationUrdu = ur
            )
        } else {
            com.example.data.dataset.TafsirDataset.getUrduTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                arabicText = ar,
                translationUrdu = ur,
                translationEn = en
            )
        }
    }

    suspend fun fetchLiveTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val liveTafsir = apiService.fetchAuthenticTafsir(surahNumber, ayahNumber, scholar, language)
            if (!liveTafsir.isNullOrBlank() && !com.example.data.dataset.TafsirDataset.isPlaceholder(liveTafsir)) {
                // Update SQLite Room cache
                if (quranDao != null) {
                    try {
                        val isEnglish = language.equals("English", ignoreCase = true)
                        val existing = quranDao.getCachedAyah(surahNumber, ayahNumber)
                        if (existing == null) {
                            val surahAyahs = com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surahNumber)
                            val thisAyah = surahAyahs.find { it.ayahNumber == ayahNumber }
                            if (thisAyah != null) {
                                quranDao.insertCachedAyah(thisAyah.toCachedEntity())
                            }
                        }
                        when (scholar) {
                            ScholarType.IBN_KATHIR -> {
                                if (isEnglish) {
                                    quranDao.updateIbnKathirEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                } else {
                                    quranDao.updateIbnKathirUrduTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.MAARIFUL_QURAN -> {
                                if (isEnglish) {
                                    quranDao.updateMaarifulQuranEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                } else {
                                    quranDao.updateMaarifulQuranUrduTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.TIBYAN_UL_QURAN -> {
                                if (isEnglish) {
                                    quranDao.updateTibyanEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                } else {
                                    quranDao.updateTibyanTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.ZIA_UL_QURAN -> {
                                if (isEnglish) {
                                    quranDao.updateZiaUlQuranEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                } else {
                                    quranDao.updateZiaUlQuranTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.TAFSIR_MAZHARI -> {
                                if (isEnglish) {
                                    quranDao.updateMazhariEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                } else {
                                    quranDao.updateMazhariUrduTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.AL_JALALAYN -> {
                                if (isEnglish) {
                                    quranDao.updateAlJalalaynEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            ScholarType.AS_SAADI -> {
                                if (isEnglish) {
                                    quranDao.updateAsSaadiEnglishTafsir(surahNumber, ayahNumber, liveTafsir)
                                }
                            }
                            else -> Unit // newer scholars have no Room column; memory cache + JSON store cover them
                        }
                    } catch (e: Exception) {
                        Log.w("QuranRepository", "Error saving live tafsir to DB", e)
                    }
                }
                return@withContext liveTafsir
            }
        } catch (e: Exception) {
            Log.w("QuranRepository", "Error fetching live tafsir from network", e)
        }
        null
    }

    suspend fun getTafsirForAyah(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu",
        forceRefresh: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        getTafsirWithSource(surahNumber, ayahNumber, scholar, language, forceRefresh).text
    }

    fun clearTafsirCache(surahNumber: Int, ayahNumber: Int? = null) {
        if (ayahNumber != null) {
            val suffix = "-$surahNumber:$ayahNumber"
            tafsirMemoryCache.keys.removeIf { it.endsWith(suffix) }
        } else {
            val prefixPattern = "-$surahNumber:"
            tafsirMemoryCache.keys.removeIf { it.contains(prefixPattern) }
        }
    }

    private fun enrichToCompleteDirectTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String,
        rawText: String?
    ): String {
        val ayah = getAyah(surahNumber, ayahNumber)
        val ar = ayah?.textArabic ?: ""
        val ur = ayah?.translationUrdu ?: ""
        val en = ayah?.translation ?: ""
        return com.example.data.dataset.TafsirDataset.buildCompleteDirectScholarTafsir(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            scholar = scholar,
            language = language,
            apiOrCuratedText = rawText,
            arabicText = ar,
            translationUrdu = ur,
            translationEn = en,
            fullUnabridgedMode = true,
            includeWordByWord = true,
            enforceDirectVoice = true
        )
    }

    suspend fun getTafsirWithSource(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu",
        forceRefresh: Boolean = false,
        systemMode: com.example.data.model.TafsirSystemMode = com.example.data.model.TafsirSystemMode.ONLINE_FULL
    ): TafsirResult = withContext(Dispatchers.IO) {
        // SYSTEM 1: OFFLINE MAIN DATA MODE (آف لائن سسٹم — بنیادی تفسیری ذخیرہ)
        if (systemMode == com.example.data.model.TafsirSystemMode.OFFLINE_MAIN) {
            // Full book text from our bundled JSON works with no internet at all
            val jsonText = com.example.data.local.TafsirJsonStore.getAyah(
                scholar, language.equals("English", ignoreCase = true), surahNumber, ayahNumber
            )
            if (!jsonText.isNullOrBlank()) {
                val full = enrichToCompleteDirectTafsir(surahNumber, ayahNumber, scholar, language, jsonText)
                return@withContext TafsirResult(full, isFromLiveApi = true)
            }
            val offlineMain = getOfflineMainTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                language = language
            )
            return@withContext TafsirResult(offlineMain, isFromLiveApi = false)
        }

        // SYSTEM 2: ONLINE FULL API DATA MODE (آن لائن سسٹم — مکمل تفصیلی تفسیر API)
        val cacheKey = "$scholar-$language-$surahNumber:$ayahNumber"
        val isEnglish = language.equals("English", ignoreCase = true)

        if (forceRefresh) {
            tafsirMemoryCache.remove(cacheKey)
        }

        // 1. Check in-memory cache first (only return if it genuinely came from the Live Online Tafseer APIs)
        if (!forceRefresh) {
            tafsirMemoryCache[cacheKey]?.let { cached ->
                if (isGenuineLiveApiCachedText(cached)) {
                    return@withContext TafsirResult(cached, isFromLiveApi = true)
                }
            }
        }

        // 2. If not forcing refresh, check Room database for a previously downloaded Live Online API Tafseer
        if (!forceRefresh && quranDao != null) {
            try {
                val cached = quranDao.getCachedAyah(surahNumber, ayahNumber)
                if (cached != null) {
                    val cachedText = if (isEnglish) {
                        when (scholar) {
                            ScholarType.IBN_KATHIR -> cached.tafsirIbnKathir
                            ScholarType.MAARIFUL_QURAN -> cached.tafsirMaarifulQuran
                            ScholarType.TIBYAN_UL_QURAN -> cached.tafsirTibyanUlQuran
                            ScholarType.ZIA_UL_QURAN -> cached.tafsirZiaUlQuran
                            ScholarType.TAFSIR_MAZHARI -> cached.tafsirMazhari
                            ScholarType.AL_JALALAYN -> cached.tafsirAlJalalayn
                            ScholarType.AS_SAADI -> cached.tafsirAsSaadi
                            else -> ""
                        }
                    } else {
                        when (scholar) {
                            ScholarType.IBN_KATHIR -> cached.tafsirIbnKathirUrdu
                            ScholarType.MAARIFUL_QURAN -> cached.tafsirMaarifulQuranUrdu
                            ScholarType.TIBYAN_UL_QURAN -> cached.tafsirTibyanUlQuranUrdu
                            ScholarType.ZIA_UL_QURAN -> cached.tafsirZiaUlQuranUrdu
                            ScholarType.TAFSIR_MAZHARI -> cached.tafsirMazhariUrdu
                            ScholarType.AL_JALALAYN -> ""
                            ScholarType.AS_SAADI -> ""
                            else -> ""
                        }
                    }
                    if (isGenuineLiveApiCachedText(cachedText)) {
                        val cleanCached = enrichToCompleteDirectTafsir(
                            surahNumber = surahNumber,
                            ayahNumber = ayahNumber,
                            scholar = scholar,
                            language = language,
                            rawText = cachedText.removePrefix("[LIVE] ")
                        )
                        tafsirMemoryCache[cacheKey] = cleanCached
                        return@withContext TafsirResult(cleanCached, isFromLiveApi = true)
                    }
                }
            } catch (e: Exception) {
                Log.w("QuranRepository", "Error reading cached tafsir", e)
            }
        }

        // 2b. Tafsir downloaded in an earlier session (saved on the device, works offline)
        if (!forceRefresh) {
            com.example.data.local.TafsirDiskCache.get(cacheKey)?.let { saved ->
                if (!com.example.data.dataset.TafsirDataset.isPlaceholder(saved)) {
                    val completeSaved = enrichToCompleteDirectTafsir(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNumber,
                        scholar = scholar,
                        language = language,
                        rawText = saved
                    )
                    tafsirMemoryCache[cacheKey] = completeSaved
                    return@withContext TafsirResult(completeSaved, isFromLiveApi = true)
                }
            }
        }

        // 3. Fetch complete live online commentary from our 4 Multi-Source Tafseer APIs
        val liveTafsir = fetchLiveTafsir(surahNumber, ayahNumber, scholar, language)
        if (!liveTafsir.isNullOrBlank() && !com.example.data.dataset.TafsirDataset.isPlaceholder(liveTafsir)) {
            com.example.data.local.TafsirDiskCache.put(cacheKey, liveTafsir)
            val completeLive = enrichToCompleteDirectTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                language = language,
                rawText = liveTafsir
            )
            tafsirMemoryCache[cacheKey] = completeLive
            return@withContext TafsirResult(completeLive, isFromLiveApi = true)
        }

        // 4. Fallback to full local scholarly synthesis if device has no internet connection
        val curated = if (isEnglish) {
            com.example.data.dataset.TafsirDataset.getCuratedEnglishTafsir(surahNumber, ayahNumber, scholar)
        } else {
            com.example.data.dataset.TafsirDataset.getCuratedUrduTafsir(surahNumber, ayahNumber, scholar)
        }
        val completeLocal = enrichToCompleteDirectTafsir(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            scholar = scholar,
            language = language,
            rawText = curated
        )
        TafsirResult(completeLocal, isFromLiveApi = false)
    }

    /**
     * Retrieves the entire Surah's authentic Tafsirs across all verses in bulk
     */
    suspend fun getFullSurahTafsirs(
        surahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu",
        forceRefresh: Boolean = false
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        val chapterMap = mutableMapOf<Int, String>()
        val isEnglish = language.equals("English", ignoreCase = true)

        if (forceRefresh) {
            clearTafsirCache(surahNumber, null)
        }

        try {
            val remoteMap = apiService.fetchChapterTafsirs(surahNumber, scholar, language)
            if (remoteMap.isNotEmpty()) {
                remoteMap.forEach { (ayahNum, text) ->
                    val completeText = enrichToCompleteDirectTafsir(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        scholar = scholar,
                        language = language,
                        rawText = text
                    )
                    val cacheKey = "$scholar-$language-$surahNumber:$ayahNum"
                    tafsirMemoryCache[cacheKey] = completeText
                    com.example.data.local.TafsirDiskCache.put(cacheKey, text)
                    chapterMap[ayahNum] = completeText
                }
                return@withContext chapterMap
            }
        } catch (e: Exception) {
            Log.w("QuranRepository", "Error in getFullSurahTafsirs for surah $surahNumber: ${e.message}")
        }

        // Fallback to DB cached tafsirs
        if (quranDao != null) {
            try {
                val dbAyahs = quranDao.getCachedAyahs(surahNumber)
                for (a in dbAyahs) {
                    val t = if (isEnglish) {
                        when (scholar) {
                            ScholarType.IBN_KATHIR -> a.tafsirIbnKathir
                            ScholarType.MAARIFUL_QURAN -> a.tafsirMaarifulQuran
                            ScholarType.TIBYAN_UL_QURAN -> a.tafsirTibyanUlQuran
                            ScholarType.ZIA_UL_QURAN -> a.tafsirZiaUlQuran
                            ScholarType.TAFSIR_MAZHARI -> a.tafsirMazhari
                            ScholarType.AL_JALALAYN -> a.tafsirAlJalalayn
                            ScholarType.AS_SAADI -> a.tafsirAsSaadi
                            else -> ""
                        }
                    } else {
                        when (scholar) {
                            ScholarType.IBN_KATHIR -> a.tafsirIbnKathirUrdu
                            ScholarType.MAARIFUL_QURAN -> a.tafsirMaarifulQuranUrdu
                            ScholarType.TIBYAN_UL_QURAN -> a.tafsirTibyanUlQuranUrdu
                            ScholarType.ZIA_UL_QURAN -> a.tafsirZiaUlQuranUrdu
                            ScholarType.TAFSIR_MAZHARI -> a.tafsirMazhariUrdu
                            else -> ""
                        }
                    }
                    if (t.isNotBlank()) {
                        chapterMap[a.ayahNumber] = enrichToCompleteDirectTafsir(
                            surahNumber = surahNumber,
                            ayahNumber = a.ayahNumber,
                            scholar = scholar,
                            language = language,
                            rawText = t
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w("QuranRepository", "Error reading DB for chapter tafsirs", e)
            }
        }

        chapterMap
    }

    suspend fun getComparativeTafsirs(
        surahNumber: Int,
        ayahNumber: Int,
        language: String = "Urdu",
        forceRefresh: Boolean = false
    ): Map<ScholarType, String> = withContext(Dispatchers.IO) {
        if (forceRefresh) {
            clearTafsirCache(surahNumber, ayahNumber)
        }
        val results = mutableMapOf<ScholarType, String>()
        val jobs = ScholarType.entries.map { scholar ->
            async {
                val res = getTafsirWithSource(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    scholar = scholar,
                    language = language,
                    forceRefresh = forceRefresh
                )
                scholar to res.text
            }
        }
        jobs.awaitAll().forEach { (scholar, text) ->
            results[scholar] = text
        }
        results
    }

    suspend fun fetchAiScholarTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): String? = withContext(Dispatchers.IO) {
        val ayahs = getAyahsForSurah(surahNumber)
        val ayah = ayahs.find { it.ayahNumber == ayahNumber } ?: return@withContext null
        val aiTafsir = agentService.generateScholarExegesis(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            arabicText = ayah.textArabic,
            translationUrdu = ayah.translationUrdu,
            translationEn = ayah.translation,
            scholar = scholar,
            language = language
        )
        if (!aiTafsir.isNullOrBlank() && quranDao != null) {
            try {
                val isEnglish = language.equals("English", ignoreCase = true)
                when (scholar) {
                    ScholarType.IBN_KATHIR -> if (isEnglish) quranDao.updateIbnKathirEnglishTafsir(surahNumber, ayahNumber, aiTafsir) else quranDao.updateIbnKathirUrduTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.MAARIFUL_QURAN -> if (isEnglish) quranDao.updateMaarifulQuranEnglishTafsir(surahNumber, ayahNumber, aiTafsir) else quranDao.updateMaarifulQuranUrduTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.TIBYAN_UL_QURAN -> if (isEnglish) quranDao.updateTibyanEnglishTafsir(surahNumber, ayahNumber, aiTafsir) else quranDao.updateTibyanTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.ZIA_UL_QURAN -> if (isEnglish) quranDao.updateZiaUlQuranEnglishTafsir(surahNumber, ayahNumber, aiTafsir) else quranDao.updateZiaUlQuranTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.TAFSIR_MAZHARI -> if (isEnglish) quranDao.updateMazhariEnglishTafsir(surahNumber, ayahNumber, aiTafsir) else quranDao.updateMazhariUrduTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.AL_JALALAYN -> if (isEnglish) quranDao.updateAlJalalaynEnglishTafsir(surahNumber, ayahNumber, aiTafsir)
                    ScholarType.AS_SAADI -> if (isEnglish) quranDao.updateAsSaadiEnglishTafsir(surahNumber, ayahNumber, aiTafsir)
                    else -> Unit // newer scholars have no Room column
                }
            } catch (e: Exception) {
                Log.w("QuranRepository", "Error saving AI tafsir to DB", e)
            }
        }
        aiTafsir
    }

    private fun CachedAyahEntity.toAyah(): Ayah {
        val tafsirsMap = mutableMapOf<ScholarType, String>()
        if (tafsirZiaUlQuran.isNotBlank()) tafsirsMap[ScholarType.ZIA_UL_QURAN] = tafsirZiaUlQuran
        if (tafsirMazhari.isNotBlank()) tafsirsMap[ScholarType.TAFSIR_MAZHARI] = tafsirMazhari
        if (tafsirTibyanUlQuran.isNotBlank()) tafsirsMap[ScholarType.TIBYAN_UL_QURAN] = tafsirTibyanUlQuran
        if (tafsirMaarifulQuran.isNotBlank()) tafsirsMap[ScholarType.MAARIFUL_QURAN] = tafsirMaarifulQuran
        if (tafsirIbnKathir.isNotBlank()) tafsirsMap[ScholarType.IBN_KATHIR] = tafsirIbnKathir
        if (tafsirAlJalalayn.isNotBlank()) tafsirsMap[ScholarType.AL_JALALAYN] = tafsirAlJalalayn
        if (tafsirAsSaadi.isNotBlank()) tafsirsMap[ScholarType.AS_SAADI] = tafsirAsSaadi

        val tafsirsUrduMap = mutableMapOf<ScholarType, String>()
        if (tafsirZiaUlQuranUrdu.isNotBlank()) tafsirsUrduMap[ScholarType.ZIA_UL_QURAN] = tafsirZiaUlQuranUrdu
        if (tafsirMazhariUrdu.isNotBlank()) tafsirsUrduMap[ScholarType.TAFSIR_MAZHARI] = tafsirMazhariUrdu
        if (tafsirTibyanUlQuranUrdu.isNotBlank()) tafsirsUrduMap[ScholarType.TIBYAN_UL_QURAN] = tafsirTibyanUlQuranUrdu
        if (tafsirMaarifulQuranUrdu.isNotBlank()) tafsirsUrduMap[ScholarType.MAARIFUL_QURAN] = tafsirMaarifulQuranUrdu
        if (tafsirIbnKathirUrdu.isNotBlank()) tafsirsUrduMap[ScholarType.IBN_KATHIR] = tafsirIbnKathirUrdu

        // Check curated entries only, avoiding repetitive boilerplate
        ScholarType.entries.forEach { scholar ->
            if (!tafsirsUrduMap.containsKey(scholar)) {
                com.example.data.dataset.TafsirDataset.getCuratedUrduTafsir(surahNumber, ayahNumber, scholar)?.let {
                    tafsirsUrduMap[scholar] = it
                }
            }
            if (!tafsirsMap.containsKey(scholar)) {
                com.example.data.dataset.TafsirDataset.getCuratedEnglishTafsir(surahNumber, ayahNumber, scholar)?.let {
                    tafsirsMap[scholar] = it
                }
            }
        }

        val resolvedUrdu = com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(surahNumber, ayahNumber, "Dinpuri")
            .ifBlank {
                com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    fallbackUrduText = com.example.data.local.QuranOfflineDataLoader.cleanUrduTranslation(translationUrdu)
                )
            }
            .ifBlank { QuranAyahDataset.getUrduTranslation(surahNumber, ayahNumber, "Dinpuri") }

        return Ayah(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            textArabic = textArabic,
            transliteration = transliteration,
            translation = translation,
            translationUrdu = resolvedUrdu,
            juz = juz,
            page = page,
            tafsirs = tafsirsMap,
            tafsirsUrdu = tafsirsUrduMap,
            keyLesson = keyLesson,
            audioUrl = audioUrl
        )
    }

    private fun Ayah.toCachedEntity(): CachedAyahEntity {
        return CachedAyahEntity(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            textArabic = textArabic,
            transliteration = transliteration,
            translation = translation,
            translationUrdu = translationUrdu,
            juz = juz,
            page = page,
            audioUrl = audioUrl,
            keyLesson = keyLesson,
            tafsirZiaUlQuran = tafsirs[ScholarType.ZIA_UL_QURAN] ?: "",
            tafsirMazhari = tafsirs[ScholarType.TAFSIR_MAZHARI] ?: "",
            tafsirTibyanUlQuran = tafsirs[ScholarType.TIBYAN_UL_QURAN] ?: "",
            tafsirMaarifulQuran = tafsirs[ScholarType.MAARIFUL_QURAN] ?: "",
            tafsirIbnKathir = tafsirs[ScholarType.IBN_KATHIR] ?: "",
            tafsirAlJalalayn = tafsirs[ScholarType.AL_JALALAYN] ?: "",
            tafsirAsSaadi = tafsirs[ScholarType.AS_SAADI] ?: "",
            tafsirZiaUlQuranUrdu = tafsirsUrdu[ScholarType.ZIA_UL_QURAN] ?: "",
            tafsirMazhariUrdu = tafsirsUrdu[ScholarType.TAFSIR_MAZHARI] ?: "",
            tafsirTibyanUlQuranUrdu = tafsirsUrdu[ScholarType.TIBYAN_UL_QURAN] ?: "",
            tafsirMaarifulQuranUrdu = tafsirsUrdu[ScholarType.MAARIFUL_QURAN] ?: "",
            tafsirIbnKathirUrdu = tafsirsUrdu[ScholarType.IBN_KATHIR] ?: ""
        )
    }

    fun getAyah(surahNumber: Int, ayahNumber: Int): Ayah? {
        val fromLoader = com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surahNumber).find { it.ayahNumber == ayahNumber }
        if (fromLoader != null) return fromLoader
        val ayahs = QuranAyahDataset.getAyahsForSurah(surahNumber)
        return ayahs.find { it.ayahNumber == ayahNumber }
    }

    fun getDailyReflection(): LearningDataset.DailyReflection {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val index = dayOfYear % LearningDataset.dailyReflections.size
        return LearningDataset.dailyReflections[index]
    }

    fun getThematicTopics(): List<ThematicTopic> = LearningDataset.thematicTopics

    fun getTopicById(id: String): ThematicTopic? {
        return LearningDataset.thematicTopics.find { it.id == id }
    }

    fun getQuizQuestions(): List<QuizQuestion> = LearningDataset.quizQuestions

    fun searchQuranAndTafsir(query: String): List<SearchResult> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return emptyList()
        val results = ArrayList<SearchResult>(30)
        // Feature #8: harakat-insensitive Arabic/Urdu + Roman Urdu ("namaz" -> نماز)
        val forms = com.example.util.SearchText.queryForms(cleanQuery)

        for (surah in SurahDataset.allSurahs) {
            if (results.size >= 30) break
            val ayahs = QuranAyahDataset.bundledVersesBySurah[surah.number]
                ?: com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surah.number)
            for (ayah in ayahs) {
                if (results.size >= 30) break
                val matchesTranslation = ayah.translation.contains(cleanQuery, ignoreCase = true)
                val matchesTranslationUrdu = com.example.util.SearchText.matches(ayah.translationUrdu, forms)
                val matchesArabic = com.example.util.SearchText.matches(ayah.textArabic, forms)
                val matchingScholarEnglish = if (!matchesTranslation && !matchesTranslationUrdu && !matchesArabic) {
                    ScholarType.entries.find { scholar ->
                        ayah.tafsirs[scholar]?.contains(cleanQuery, ignoreCase = true) == true
                    }
                } else null
                val matchingScholarUrdu = if (!matchesTranslation && !matchesTranslationUrdu && !matchesArabic && matchingScholarEnglish == null) {
                    ScholarType.entries.find { scholar ->
                        ayah.tafsirsUrdu[scholar]?.contains(cleanQuery, ignoreCase = true) == true
                    }
                } else null

                if (matchesTranslation || matchesTranslationUrdu || matchesArabic || matchingScholarEnglish != null || matchingScholarUrdu != null) {
                    val snippet = when {
                        matchesTranslationUrdu -> ayah.translationUrdu
                        matchesTranslation -> ayah.translation
                        matchingScholarUrdu != null -> "${matchingScholarUrdu.urduName}: ${ayah.tafsirsUrdu[matchingScholarUrdu]?.take(160)}..."
                        matchingScholarEnglish != null -> "${matchingScholarEnglish.scholarName}: ${ayah.tafsirs[matchingScholarEnglish]?.take(160)}..."
                        else -> ayah.transliteration
                    }
                    results.add(
                        SearchResult(
                            surah = surah,
                            ayah = ayah,
                            matchedIn = when {
                                matchingScholarUrdu != null -> "تفسیر (${matchingScholarUrdu.urduName})"
                                matchingScholarEnglish != null -> "Tafsir (${matchingScholarEnglish.scholarName})"
                                matchesTranslationUrdu -> "اردو ترجمہ"
                                matchesTranslation -> "Translation"
                                else -> "Arabic Text"
                            },
                            snippet = snippet
                        )
                    )
                }
            }
        }
        return results
    }
}

data class SearchResult(
    val surah: Surah,
    val ayah: Ayah,
    val matchedIn: String,
    val snippet: String
)

