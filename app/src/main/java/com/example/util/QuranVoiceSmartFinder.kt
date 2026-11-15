package com.example.util

import com.example.data.dataset.SurahDataset
import com.example.data.local.QuranOfflineDataLoader
import com.example.data.model.Ayah
import com.example.data.model.Surah
import com.example.ui.components.isArabicWordMatch
import com.example.ui.components.normalizeArabicForMatching
import com.example.util.QuranWordByWordEngine.WordItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Represents a Quranic Ayah or Surah matched by the Smart Google Voice Recognition Engine.
 */
data class VoiceMatchedAyahResult(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameArabic: String,
    val surahNameEnglish: String,
    val ayahTextArabic: String,
    val translationUrdu: String,
    val matchedWordIndices: Set<Int>,
    val totalWords: Int,
    val matchScorePercent: Int,
    val matchReasonUrdu: String,
    val isDirectCommandMatch: Boolean = false
)

/**
 * Smart Google-Voice-style Quranic Ayah & Surah Finder + Multi-Script Recitation Evaluator.
 *
 * Solves two critical user needs:
 * 1. Recognizes spoken Quranic recitations whether Android's SpeechRecognizer outputs:
 *    - Standard/Uthmanic Arabic script (`الحمد لله رب العالمين`, `قل هو الله أحد`)
 *    - Urdu script (`الحمد للہ رب العالمین`, `قل ھو اللہ احد`, `بسم اللہ الرحمن الرحیم`)
 *    - English/Roman phonetic transliteration (`alhamdulillahi rabbil aalameen`, `qul huwallahu ahad`, `bismillah`)
 * 2. Searches across all 114 Surahs (6,236 Ayahs) so if the user recites ANY Ayah or speaks ANY Surah/Ayah
 *    name (e.g., "آیت الکرسی", "Surah Yaseen", "سورہ اخلاص", "قل هو الله أحد", "فبأي آلاء ربكما تكذبان"),
 *    it automatically identifies the exact Surah & Ayah and evaluates their word-by-word accuracy!
 */
object QuranVoiceSmartFinder {

    private data class FamousAyahAlias(
        val keywords: List<String>,
        val surahNumber: Int,
        val ayahNumber: Int,
        val titleUrdu: String
    )

    private val FAMOUS_AYAH_ALIASES = listOf(
        FamousAyahAlias(
            keywords = listOf("ایت الکرسی", "آیت الکرسی", "آیۃ الکرسی", "الكرسي", "اية الكرسي", "ayatul kursi", "ayat ul kursi", "kursi", "allahu la ilaha illa huwal hayyul qayyum"),
            surahNumber = 2,
            ayahNumber = 255,
            titleUrdu = "آیت الکرسی (سورۃ البقرہ ٢:٢٥٥)"
        ),
        FamousAyahAlias(
            keywords = listOf("امن الرسول", "آمن الرسول", "amanar rasool", "amana rasul", "آخری دو آیات", "بقرہ آخری آیات"),
            surahNumber = 2,
            ayahNumber = 285,
            titleUrdu = "آمن الرسول (سورۃ البقرہ ٢:٢٨٥)"
        ),
        FamousAyahAlias(
            keywords = listOf("لا یکلف اللہ", "لا يكلف الله", "la yukallifullahu"),
            surahNumber = 2,
            ayahNumber = 286,
            titleUrdu = "سورۃ البقرہ آیت ٢٨٦"
        ),
        FamousAyahAlias(
            keywords = listOf("ربنا اتنا", "ربنا آتنا في الدنيا", "rabbana atina fid dunya"),
            surahNumber = 2,
            ayahNumber = 201,
            titleUrdu = "ربنا آتنا في الدنيا حسنة (البقرہ ٢:٢٠١)"
        ),
        FamousAyahAlias(
            keywords = listOf("لو انزلنا", "لو أنزلنا هذا القرآن", "law anzalna", "ھو اللہ الذی", "هو الله الذي لا اله الا هو"),
            surahNumber = 59,
            ayahNumber = 21,
            titleUrdu = "سورۃ الحشر آیات ٢١ تا ٢٤"
        ),
        FamousAyahAlias(
            keywords = listOf("رب اشرح لي صدري", "رب اشرح لی صدری", "rabbi ishrah li sadri", "rabbish rahli sadri"),
            surahNumber = 20,
            ayahNumber = 25,
            titleUrdu = "دعائے موسیٰ علیہ السلام (طٰہٰ ٢٠:٢٥)"
        ),
        FamousAyahAlias(
            keywords = listOf("لا اله الا انت سبحانك", "لا الہ الا انت سبحانک", "آیت کریمہ", "ایت کریمہ", "ayat e karima", "la ilaha illa anta subhanaka"),
            surahNumber = 21,
            ayahNumber = 87,
            titleUrdu = "آیتِ کریمہ (الانبیاء ٢١:٨٧)"
        ),
        FamousAyahAlias(
            keywords = listOf("فبأي آلاء ربكما تكذبان", "فبای الاء ربکما تکذبان", "fabi ayyi alai rabbikuma tukazziban"),
            surahNumber = 55,
            ayahNumber = 13,
            titleUrdu = "سورۃ الرحمٰن (٥٥:١٣)"
        ),
        FamousAyahAlias(
            keywords = listOf("ان الله وملائكته يصلون على النبي", "ان اللہ وملائکتہ یصلون علی النبی", "innallaha wa malaikatahu yusalluna"),
            surahNumber = 33,
            ayahNumber = 56,
            titleUrdu = "آیتِ درود و سلام (الاحزاب ٣٣:٥٦)"
        ),
        FamousAyahAlias(
            keywords = listOf("نور السماوات والارض", "اللہ نور السموت والارض", "آیت نور", "allahu nurus samawati wal ard"),
            surahNumber = 24,
            ayahNumber = 35,
            titleUrdu = "آیتِ نور (النور ٢٤:٣٥)"
        )
    )

    private val URDU_SURAH_ALIASES: Map<Int, List<String>> = mapOf(
        1 to listOf("فاتحہ", "الفاتحہ", "الحمد", "سورہ فاتحہ", "سورہ الحمد", "fatiha", "al fatiha", "alhamdu"),
        2 to listOf("بقرہ", "البقرہ", "سورہ بقرہ", "baqarah", "baqara", "al baqarah"),
        3 to listOf("آل عمران", "ال عمران", "عمران", "imran", "aal e imran", "ali imran"),
        4 to listOf("نساء", "النساء", "سورہ نساء", "nisa", "an nisa"),
        5 to listOf("مائدہ", "المائدہ", "maidah", "maida"),
        6 to listOf("انعام", "الانعام", "anaam", "anam"),
        7 to listOf("اعراف", "الاعراف", "aaraf", "araf"),
        18 to listOf("کہف", "الکہف", "سورہ کہف", "kahf", "al kahf"),
        19 to listOf("مریم", "سورہ مریم", "maryam"),
        20 to listOf("طہ", "طٰہٰ", "taha"),
        32 to listOf("سجدہ", "السجدہ", "sajdah", "sajda"),
        36 to listOf("یس", "یٰس", "یاسین", "یسین", "سورہ یاسین", "سورہ یس", "yaseen", "yasin", "ya sin"),
        48 to listOf("فتح", "الفتح", "سورہ فتح", "fatah", "fath"),
        55 to listOf("رحمن", "الرحمن", "الرحمٰن", "سورہ رحمن", "سورہ رحمٰن", "rahman", "ar rahman", "rehman"),
        56 to listOf("واقعہ", "الواقعہ", "سورہ واقعہ", "waqiah", "waqia", "al waqiah"),
        67 to listOf("ملک", "الملک", "تبارک", "تبارک الذی", "سورہ ملک", "سورہ تبارک", "mulk", "al mulk", "tabarak"),
        71 to listOf("نوح", "سورہ نوح", "nuh", "nooh"),
        72 to listOf("جن", "الجن", "سورہ جن", "jinn", "al jinn"),
        73 to listOf("مزمل", "المزمل", "سورہ مزمل", "muzzammil", "muzammil"),
        74 to listOf("مدثر", "المدثر", "سورہ مدثر", "muddathir", "mudassir"),
        78 to listOf("نبأ", "النبا", "عم", "عم یتساءلون", "naba", "amma"),
        87 to listOf("اعلی", "الاعلی", "سبح اسم ربک", "aala", "ala"),
        93 to listOf("ضحی", "الضحی", "والضحی", "duha", "zuha"),
        94 to listOf("الم نشرح", "انشراح", "الشرح", "alam nashrah", "inshirah"),
        95 to listOf("تین", "التین", "والتین", "teen", "tin"),
        96 to listOf("علق", "العلق", "اقرا", "alaq", "iqra"),
        97 to listOf("قدر", "القدر", "انا انزلناہ", "qadr", "qadar"),
        99 to listOf("زلزال", "الزلزلہ", "إذا زلزلت", "zilzal", "zalzalah"),
        100 to listOf("عادیات", "العادیات", "adiyat"),
        101 to listOf("قارعہ", "القارعہ", "qariah", "qaria"),
        102 to listOf("تکاثر", "التکاثر", "الہاکم التکاثر", "takasur", "takathur"),
        103 to listOf("عصر", "العصر", "والعصر", "سورہ عصر", "asr", "al asr"),
        104 to listOf("ہمزہ", "الہمزہ", "ویل لکل ہمزہ", "humazah", "humaza"),
        105 to listOf("فیل", "الفیل", "الم تر کیف", "feel", "fil"),
        106 to listOf("قریش", "لایلاف قریش", "quraish", "quraysh"),
        107 to listOf("ماعون", "الماعون", "ارایت الذی", "maun", "maoon"),
        108 to listOf("کوثر", "الکوثر", "انا اعطیناک الکوثر", "سورہ کوثر", "kausar", "kawthar", "al kawthar"),
        109 to listOf("کافرون", "الکافرون", "قل یا ایہا الکافرون", "سورہ کافرون", "kafiroon", "kafirun"),
        110 to listOf("نصر", "النصر", "اذا جاء نصر اللہ", "سورہ نصر", "nasr", "an nasr"),
        111 to listOf("لہب", "تبت یدا", "مسد", "المسد", "lahab", "masad"),
        112 to listOf("اخلاص", "الاخلاص", "قل ھو اللہ احد", "قل هو الله احد", "سورہ اخلاص", "ikhlas", "al ikhlas", "qul huwallahu ahad"),
        113 to listOf("فلق", "الفلق", "قل اعوذ برب الفلق", "سورہ فلق", "falaq", "al falaq"),
        114 to listOf("ناس", "الناس", "قل اعوذ برب الناس", "سورہ ناس", "nas", "an nas", "naas")
    )

    // Priority Surahs scanned first for instant sub-10ms matching
    private val PRIORITY_SURAHS = intArrayOf(
        1, 112, 108, 103, 113, 114, 109, 110, 111, 97, 94, 93, 95, 96, 99, 102, 105, 106, 107,
        36, 55, 67, 56, 18, 2, 78, 87, 73, 74
    )

    /**
     * Converts an Arabic word into a normalized Latin phonetic skeleton so that if Google Voice
     * outputs English/Roman transliteration (e.g., "alhamdulillahi rabbil aalameen", "qul huwallahu ahad"),
     * it matches the Arabic Quranic words accurately!
     */
    fun arabicToPhoneticLatin(arabic: String): String {
        val norm = normalizeArabicForMatching(arabic)
        val sb = StringBuilder(norm.length * 2)
        for (ch in norm) {
            val mapped = when (ch) {
                'ا' -> "a"
                'ب' -> "b"
                'ت', 'ط' -> "t"
                'ث', 'س', 'ص' -> "s"
                'ج' -> "j"
                'ح', 'ه' -> "h"
                'خ' -> "kh"
                'د', 'ض' -> "d"
                'ذ', 'ز', 'ظ' -> "z"
                'ر' -> "r"
                'ش' -> "sh"
                'ع' -> "a"
                'غ' -> "gh"
                'ف' -> "f"
                'ق', 'ك' -> "k"
                'ل' -> "l"
                'م' -> "m"
                'ن' -> "n"
                'و' -> "w"
                'ي' -> "y"
                else -> ""
            }
            sb.append(mapped)
        }
        return collapseRepeatedChars(sb.toString())
    }

    fun normalizeLatinPhonetic(input: String): String {
        val cleaned = input.lowercase()
            .replace("aa", "a")
            .replace("ee", "y")
            .replace("oo", "w")
            .replace("uu", "w")
            .replace("ou", "w")
            .replace("u", "w")
            .replace("i", "y")
            .replace("e", "y")
            .replace("o", "w")
            .replace("q", "k")
            .replace("c", "k")
            .replace("v", "w")
            .replace("p", "b")
            .replace("th", "s")
            .replace("dh", "z")
            .replace(Regex("[^a-z]"), "")
        return collapseRepeatedChars(cleaned)
    }

    private fun collapseRepeatedChars(s: String): String {
        if (s.length <= 1) return s
        val sb = StringBuilder(s.length)
        for (c in s) {
            if (sb.isEmpty() || sb.last() != c) {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    /**
     * Checks if a single spoken token (in Arabic, Urdu, or Roman/English script) matches a Quranic [WordItem].
     */
    fun doesSpokenTokenMatchWordItem(wordItem: WordItem, rawSpokenToken: String): Boolean {
        val trimmed = rawSpokenToken.trim()
        if (trimmed.isEmpty()) return false

        // 1. Arabic / Urdu script match against Arabic word
        val normTargetAr = normalizeArabicForMatching(wordItem.arabic)
        val normSpokenAr = normalizeArabicForMatching(trimmed)
        if (normTargetAr.isNotEmpty() && normSpokenAr.isNotEmpty()) {
            if (isArabicWordMatch(normTargetAr, normSpokenAr)) return true
        }

        // 2. If spoken in Urdu script, also check if user spoke the Urdu word meaning or Urdu phonetic spelling
        if (wordItem.urdu.isNotBlank() && normSpokenAr.length >= 3) {
            val normUrduMeaning = normalizeArabicForMatching(wordItem.urdu)
            if (normUrduMeaning.isNotEmpty() && normUrduMeaning == normSpokenAr) return true
        }

        // 3. Roman / English phonetic transliteration match (when Google Voice transcribes in Latin script)
        val hasLatinChars = trimmed.any { it in 'a'..'z' || it in 'A'..'Z' }
        if (hasLatinChars) {
            val targetLatin = arabicToPhoneticLatin(wordItem.arabic)
            val spokenLatin = normalizeLatinPhonetic(trimmed)
            if (targetLatin.length >= 2 && spokenLatin.length >= 2) {
                if (targetLatin == spokenLatin) return true
                val tNoAl = targetLatin.removePrefix("al").removePrefix("l")
                val sNoAl = spokenLatin.removePrefix("al").removePrefix("l")
                if (tNoAl.length >= 2 && tNoAl == sNoAl) return true
                if (targetLatin.length >= 3 && (spokenLatin.contains(targetLatin) || targetLatin.contains(spokenLatin))) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * Evaluates a list of N-best speech recognition candidates against a specific list of [WordItem]s.
     * Supports single-word matching AND compound-token splitting (e.g. "بِسْمِ اللّٰهِ" or "bismillahirrahmanirrahim").
     */
    fun evaluateCandidatesAgainstWords(
        wordItems: List<WordItem>,
        candidates: List<String>
    ): Set<Int> {
        if (wordItems.isEmpty() || candidates.isEmpty()) return emptySet()

        val rawTokens = candidates
            .flatMap { it.split(Regex("[\\s،,.؟!]+")) }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        // Also build a joined Arabic string and joined Latin string to catch fused ASR words (like "بسم الله" or "bismillahirrahmanirrahim")
        val fullNormalizedArabic = candidates.joinToString(" ") { normalizeArabicForMatching(it) }
        val fullNormalizedLatin = candidates.joinToString(" ") { normalizeLatinPhonetic(it) }

        val matchedIndices = mutableSetOf<Int>()
        wordItems.forEachIndexed { index, item ->
            val directMatch = rawTokens.any { token ->
                doesSpokenTokenMatchWordItem(item, token)
            }
            if (directMatch) {
                matchedIndices.add(index)
            } else {
                // Check if fused spoken stream contains this word's normalized Arabic or Latin form
                val normTargetAr = normalizeArabicForMatching(item.arabic).removePrefix("ال")
                if (normTargetAr.length >= 3 && fullNormalizedArabic.contains(normTargetAr)) {
                    matchedIndices.add(index)
                } else {
                    val normTargetLatin = arabicToPhoneticLatin(item.arabic).removePrefix("al")
                    if (normTargetLatin.length >= 4 && fullNormalizedLatin.contains(normTargetLatin)) {
                        matchedIndices.add(index)
                    }
                }
            }
        }
        return matchedIndices
    }

    /**
     * Parses spoken text for direct Surah / Ayah navigation commands
     * e.g., "Surah Yaseen", "سورہ اخلاص", "آیت الکرسی", "Surah Baqarah Ayat 255", "36:1", "Surah Rahman Ayat 13".
     */
    fun detectDirectSurahOrAyahCommand(candidates: List<String>): VoiceMatchedAyahResult? {
        val combinedText = candidates.joinToString(" ").trim()
        if (combinedText.isBlank()) return null
        val lowerText = combinedText.lowercase()
        val normArText = normalizeArabicForMatching(combinedText)

        // 1. Check Famous Ayah Aliases first (e.g., Ayat ul Kursi, Amanar Rasool, Ayat e Karima)
        for (alias in FAMOUS_AYAH_ALIASES) {
            val matchedKeyword = alias.keywords.any { kw ->
                val normKw = normalizeArabicForMatching(kw)
                lowerText.contains(kw.lowercase()) || (normKw.isNotEmpty() && normArText.contains(normKw))
            }
            if (matchedKeyword) {
                val surah = SurahDataset.getSurahByNumber(alias.surahNumber) ?: SurahDataset.allSurahs.first()
                val ayahs = QuranOfflineDataLoader.peekSurahAyahs(alias.surahNumber)
                    ?: QuranOfflineDataLoader.getAyahsForSurah(alias.surahNumber)
                val ayah = ayahs.firstOrNull { it.ayahNumber == alias.ayahNumber }
                val words = QuranWordByWordEngine.getWordMeanings(
                    surahNumber = alias.surahNumber,
                    ayahNumber = alias.ayahNumber,
                    arabicText = ayah?.textArabic.orEmpty(),
                    urduTranslation = ayah?.translationUrdu.orEmpty(),
                    englishTranslation = ayah?.translation.orEmpty()
                )
                return VoiceMatchedAyahResult(
                    surahNumber = alias.surahNumber,
                    ayahNumber = alias.ayahNumber,
                    surahNameArabic = surah.nameArabic,
                    surahNameEnglish = surah.nameEnglish,
                    ayahTextArabic = ayah?.textArabic.orEmpty(),
                    translationUrdu = ayah?.translationUrdu.orEmpty(),
                    matchedWordIndices = words.indices.toSet(),
                    totalWords = words.size,
                    matchScorePercent = 100,
                    matchReasonUrdu = "گوگل وائس نے ’’${alias.titleUrdu}‘‘ پہچان لیا",
                    isDirectCommandMatch = true
                )
            }
        }

        // 2. Extract any spoken Ayah number (e.g. "آیت 255", "ayat 13", "2:255")
        val extractedNumbers = Regex("(\\d+|[٠-٩]+|[۰-۹]+)")
            .findAll(combinedText)
            .mapNotNull { normalizeDigitsToInt(it.value) }
            .toList()

        // Check if user said "Surah <Name>" or a Surah name from URDU_SURAH_ALIASES or SurahDataset
        val hasSurahTriggerWord = lowerText.contains("surah") ||
            lowerText.contains("sura") ||
            combinedText.contains("سورہ") ||
            combinedText.contains("سورۃ") ||
            combinedText.contains("سورة")

        var matchedSurah: Surah? = null

        for ((sNum, aliases) in URDU_SURAH_ALIASES) {
            val hit = aliases.any { alias ->
                val normAlias = normalizeArabicForMatching(alias)
                lowerText.contains(alias.lowercase()) ||
                    (normAlias.length >= 3 && normArText.contains(normAlias))
            }
            if (hit) {
                matchedSurah = SurahDataset.getSurahByNumber(sNum)
                break
            }
        }

        if (matchedSurah == null) {
            for (s in SurahDataset.allSurahs) {
                val normSurahAr = normalizeArabicForMatching(s.nameArabic).removePrefix("ال")
                val cleanEn = s.nameEnglish.lowercase().replace("al-", "").replace("-", " ").trim()
                if ((hasSurahTriggerWord || combinedText.split(Regex("\\s+")).size <= 3) &&
                    ((normSurahAr.length >= 3 && normArText.contains(normSurahAr)) ||
                        (cleanEn.length >= 3 && lowerText.contains(cleanEn)))
                ) {
                    matchedSurah = s
                    break
                }
            }
        }

        if (matchedSurah != null && (hasSurahTriggerWord || combinedText.split(Regex("\\s+")).size <= 4)) {
            val targetAyahNum = extractedNumbers
                .firstOrNull { it != matchedSurah.number && it in 1..matchedSurah.numberOfAyahs }
                ?: extractedNumbers.firstOrNull { it in 1..matchedSurah.numberOfAyahs }
                ?: 1
            val ayahs = QuranOfflineDataLoader.peekSurahAyahs(matchedSurah.number)
                ?: QuranOfflineDataLoader.getAyahsForSurah(matchedSurah.number)
            val ayah = ayahs.firstOrNull { it.ayahNumber == targetAyahNum } ?: ayahs.firstOrNull()
            val actualAyahNum = ayah?.ayahNumber ?: 1
            val words = QuranWordByWordEngine.getWordMeanings(
                surahNumber = matchedSurah.number,
                ayahNumber = actualAyahNum,
                arabicText = ayah?.textArabic.orEmpty(),
                urduTranslation = ayah?.translationUrdu.orEmpty(),
                englishTranslation = ayah?.translation.orEmpty()
            )
            return VoiceMatchedAyahResult(
                surahNumber = matchedSurah.number,
                ayahNumber = actualAyahNum,
                surahNameArabic = matchedSurah.nameArabic,
                surahNameEnglish = matchedSurah.nameEnglish,
                ayahTextArabic = ayah?.textArabic.orEmpty(),
                translationUrdu = ayah?.translationUrdu.orEmpty(),
                matchedWordIndices = words.indices.toSet(),
                totalWords = words.size,
                matchScorePercent = 100,
                matchReasonUrdu = "گوگل وائس سرچ: سورۃ ${matchedSurah.nameArabic} • آیت $actualAyahNum",
                isDirectCommandMatch = true
            )
        }

        return null
    }

    private fun normalizeDigitsToInt(str: String): Int? {
        val sb = StringBuilder(str.length)
        for (c in str) {
            when (c) {
                in '0'..'9' -> sb.append(c)
                in '٠'..'٩' -> sb.append(('0'.code + (c.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (c.code - '۰'.code)).toChar())
            }
        }
        return sb.toString().toIntOrNull()
    }

    /**
     * Searches across the current Surah AND all 114 Surahs (6,236 Ayahs) to find the exact Ayah(s)
     * that the user recited into the microphone!
     */
    suspend fun findBestMatchingAyahsForSpeech(
        candidates: List<String>,
        currentSurahNumber: Int,
        currentAyahNumber: Int,
        maxResults: Int = 5
    ): List<VoiceMatchedAyahResult> = withContext(Dispatchers.Default) {
        val cleanCandidates = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanCandidates.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<VoiceMatchedAyahResult>()

        // 1. Check if the user spoke a direct Surah or Famous Ayah name (e.g. "آیت الکرسی", "Surah Yaseen")
        val directCommand = detectDirectSurahOrAyahCommand(cleanCandidates)
        if (directCommand != null) {
            results.add(directCommand)
        }

        // Pre-compute normalized spoken tokens & normalized phrase for fast scanning
        val spokenNormTokens = cleanCandidates
            .flatMap { normalizeArabicForMatching(it).split(Regex("\\s+")) }
            .filter { it.length >= 2 }
            .distinct()

        val spokenLatinTokens = cleanCandidates
            .flatMap { it.split(Regex("[\\s،,.؟!]+")) }
            .map { normalizeLatinPhonetic(it) }
            .filter { it.length >= 3 }
            .distinct()

        val primaryNormPhrase = normalizeArabicForMatching(cleanCandidates.first())

        fun scoreAyah(surah: Surah, ayah: Ayah): VoiceMatchedAyahResult? {
            val normAyahText = normalizeArabicForMatching(ayah.textArabic)
            if (normAyahText.isEmpty()) return null

            // Fast pre-filter before loading WBW items
            var quickTokenHits = 0
            for (t in spokenNormTokens) {
                val tCore = t.removePrefix("ال")
                if (tCore.length >= 2 && normAyahText.contains(tCore)) {
                    quickTokenHits++
                }
            }
            if (quickTokenHits == 0 && spokenLatinTokens.isNotEmpty()) {
                val ayahLatin = arabicToPhoneticLatin(ayah.textArabic)
                for (lt in spokenLatinTokens) {
                    if (ayahLatin.contains(lt.removePrefix("al"))) {
                        quickTokenHits++
                    }
                }
            }

            val isCurrentAyah = (surah.number == currentSurahNumber && ayah.ayahNumber == currentAyahNumber)
            if (quickTokenHits == 0 && !isCurrentAyah) return null

            val words = QuranWordByWordEngine.peekWordMeanings(surah.number, ayah.ayahNumber)
                ?: QuranWordByWordEngine.getWordMeanings(
                    surahNumber = surah.number,
                    ayahNumber = ayah.ayahNumber,
                    arabicText = ayah.textArabic,
                    urduTranslation = ayah.translationUrdu,
                    englishTranslation = ayah.translation
                )
            if (words.isEmpty()) return null

            val matchedSet = evaluateCandidatesAgainstWords(words, cleanCandidates)
            if (matchedSet.isEmpty()) return null

            val matchRatioPercent = ((matchedSet.size * 100) / words.size).coerceIn(0, 100)
            val exactPhraseSubstringBonus = if (primaryNormPhrase.length >= 5 && normAyahText.contains(primaryNormPhrase)) 25 else 0
            val currentSurahBonus = if (surah.number == currentSurahNumber) 10 else 0
            val currentAyahBonus = if (isCurrentAyah && matchedSet.isNotEmpty()) 12 else 0

            val effectiveScore = (matchRatioPercent + exactPhraseSubstringBonus + currentSurahBonus + currentAyahBonus)
                .coerceAtMost(100)

            // Require either >= 2 matched words, or >= 50% of short Ayah words, or current Ayah match
            if (matchedSet.size < 2 && matchRatioPercent < 50 && !isCurrentAyah) return null

            return VoiceMatchedAyahResult(
                surahNumber = surah.number,
                ayahNumber = ayah.ayahNumber,
                surahNameArabic = surah.nameArabic,
                surahNameEnglish = surah.nameEnglish,
                ayahTextArabic = ayah.textArabic,
                translationUrdu = ayah.translationUrdu,
                matchedWordIndices = matchedSet,
                totalWords = words.size,
                matchScorePercent = matchRatioPercent.coerceAtLeast(if (exactPhraseSubstringBonus > 0) 85 else matchRatioPercent),
                matchReasonUrdu = "سورۃ ${surah.nameArabic} (${surah.number}:${ayah.ayahNumber}) • درست الفاظ: ${matchedSet.size}/${words.size}",
                isDirectCommandMatch = false
            )
        }

        // 2. Scan Current Surah first + Priority Surahs + Remaining Surahs
        val orderedSurahNumbers = LinkedHashSet<Int>().apply {
            add(currentSurahNumber.coerceIn(1, 114))
            for (p in PRIORITY_SURAHS) add(p)
            for (s in 1..114) add(s)
        }

        val scoredCandidates = mutableListOf<Pair<Int, VoiceMatchedAyahResult>>()

        for (sNum in orderedSurahNumbers) {
            val surah = SurahDataset.getSurahByNumber(sNum) ?: continue
            val ayahs = QuranOfflineDataLoader.peekSurahAyahs(sNum)
                ?: QuranOfflineDataLoader.getAyahsForSurah(sNum)
            for (ayah in ayahs) {
                val res = scoreAyah(surah, ayah) ?: continue
                val rankScore = (res.matchedWordIndices.size * 22) +
                    res.matchScorePercent +
                    (if (sNum == currentSurahNumber && ayah.ayahNumber == currentAyahNumber) 18 else 0) +
                    (if (sNum == currentSurahNumber) 8 else 0)
                scoredCandidates.add(rankScore to res)
            }
            // If we already found a near-perfect match (>= 85% and >= 3 words) in current or priority surahs, we can stop early
            val hasStrongHit = scoredCandidates.any {
                it.second.matchScorePercent >= 85 && it.second.matchedWordIndices.size >= 3
            }
            if (hasStrongHit && scoredCandidates.size >= maxResults) break
        }

        scoredCandidates
            .sortedByDescending { it.first }
            .forEach { (_, item) ->
                if (results.none { it.surahNumber == item.surahNumber && it.ayahNumber == item.ayahNumber }) {
                    results.add(item)
                }
            }

        return@withContext results.take(maxResults)
    }
}
