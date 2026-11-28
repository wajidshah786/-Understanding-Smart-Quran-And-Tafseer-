package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.dataset.SurahDataset
import com.example.data.dataset.TafsirDataset
import com.example.data.model.Ayah
import com.example.data.model.ScholarType
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

/**
 * 100% Offline Quran Data Loader providing all 6,236 authentic verses
 * across all 114 Surahs directly from bundled assets without requiring an internet connection.
 */
object QuranOfflineDataLoader {
    private const val TAG = "QuranOfflineDataLoader"
    private var appContext: Context? = null
    
    // In-memory cache for fast, zero-latency access
    private val surahCache = ConcurrentHashMap<Int, List<Ayah>>()
    private val translatedSurahCache = ConcurrentHashMap<String, List<Ayah>>()
    private val pageCache = ConcurrentHashMap<String, List<Ayah>>()
    private val juzCache = ConcurrentHashMap<String, List<Ayah>>()
    private val urduKiMap = ConcurrentHashMap<String, String>()
    private val urduDinpuriMap = ConcurrentHashMap<String, String>()
    private val urduBaseForBrahuiMap = ConcurrentHashMap<String, String>()
    private val missingSurahs = java.util.Collections.synchronizedSet(mutableSetOf<Int>())

    private fun logD(msg: String) {
        try { Log.d(TAG, msg) } catch (e: Throwable) { com.example.util.SafeLog.ignored("QuranOfflineDataLoader", e) }
    }

    private fun logW(msg: String) {
        try { Log.w(TAG, msg) } catch (e: Throwable) { com.example.util.SafeLog.ignored("QuranOfflineDataLoader", e) }
    }

    private fun logE(msg: String, tr: Throwable? = null) {
        try { Log.e(TAG, msg, tr) } catch (e: Throwable) { com.example.util.SafeLog.ignored("QuranOfflineDataLoader", e) }
    }

    @Volatile
    private var prewarmStarted = false

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            logD("QuranOfflineDataLoader initialized with application context")
        }
        if (!prewarmStarted) {
            prewarmStarted = true
            val ctx = appContext
            if (ctx != null) {
                Thread {
                    try {
                        // Let the first screen draw before reading Surah files (startup speed)
                        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
                        Thread.sleep(1_500)
                        com.example.util.QuranWordByWordEngine.init(ctx)
                        val prioritySurahs = intArrayOf(1, 2, 3, 18, 36, 55, 56, 67, 112, 113, 114)
                        for (sNum in prioritySurahs) {
                            getAyahsForSurah(sNum)
                        }
                        for (p in 1..4) {
                            getAyahsForPage(p)
                        }
                    } catch (e: Throwable) { com.example.util.SafeLog.ignored("QuranOfflineDataLoader", e) }
                }.apply {
                    name = "QuranPrewarmThread"
                    priority = Thread.MIN_PRIORITY + 1
                    isDaemon = true
                    start()
                }
            }
        }
    }

    private fun isDinpuriTranslator(translator: String): Boolean {
        return !translator.contains("Kanzul", ignoreCase = true) &&
                !translator.contains("کنز", ignoreCase = true)
    }

    /**
     * Non-blocking O(1) main-thread check for already-cached Surah verses.
     * Never performs disk/asset I/O on the UI thread.
     */
    fun peekSurahAyahs(
        surahNumber: Int,
        urduTranslator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): List<Ayah>? {
        val isDinpuri = isDinpuriTranslator(urduTranslator)
        val transCacheKey = "$surahNumber:$isDinpuri"
        translatedSurahCache[transCacheKey]?.let { if (it.isNotEmpty()) return it }
        val cached = surahCache[surahNumber]
        if (cached != null && cached.isNotEmpty()) {
            val adjusted = adjustUrduTranslations(cached, urduTranslator)
            translatedSurahCache[transCacheKey] = adjusted
            return adjusted
        }
        return null
    }

    /**
     * Loads all authentic verses for the given Surah number from offline assets.
     */
    fun getAyahsForSurah(
        surahNumber: Int,
        urduTranslator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): List<Ayah> {
        val isDinpuri = isDinpuriTranslator(urduTranslator)
        val transCacheKey = "$surahNumber:$isDinpuri"
        translatedSurahCache[transCacheKey]?.let { if (it.isNotEmpty()) return it }

        val cached = surahCache[surahNumber]
        if (cached != null && cached.isNotEmpty()) {
            val adjusted = adjustUrduTranslations(cached, urduTranslator)
            translatedSurahCache[transCacheKey] = adjusted
            return adjusted
        }

        if (missingSurahs.contains(surahNumber)) {
            val bundled = com.example.data.dataset.QuranAyahDataset.bundledVersesBySurah[surahNumber]
            if (!bundled.isNullOrEmpty()) {
                surahCache[surahNumber] = bundled
                return adjustUrduTranslations(bundled, urduTranslator)
            }
            return emptyList()
        }

        val context = appContext
        if (context == null) {
            logW("Application context is null while requesting Surah $surahNumber")
            val bundled = com.example.data.dataset.QuranAyahDataset.bundledVersesBySurah[surahNumber]
            return bundled?.let { adjustUrduTranslations(it, urduTranslator) } ?: emptyList()
        }

        try {
            val fileName = "quran/surah_$surahNumber.json"
            val inputStream = try {
                context.assets.open(fileName)
            } catch (fnf: java.io.FileNotFoundException) {
                missingSurahs.add(surahNumber)
                logD("Surah $surahNumber asset not in bundle ($fileName), using memory fallback")
                val bundled = com.example.data.dataset.QuranAyahDataset.bundledVersesBySurah[surahNumber]
                if (!bundled.isNullOrEmpty()) {
                    surahCache[surahNumber] = bundled
                    return adjustUrduTranslations(bundled, urduTranslator)
                }
                return emptyList()
            }

            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
            val jsonString = reader.use { it.readText() }

            val jsonArray = JSONArray(jsonString)
            val surah = SurahDataset.allSurahs.find { it.number == surahNumber }
            val list = ArrayList<Ayah>(jsonArray.length())

            val isDinpuri = isDinpuriTranslator(urduTranslator)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val ayahNum = obj.getInt("ayah")
                val globalNum = obj.optInt("globalNum", ayahNum)
                val ar = cleanArabicText(obj.getString("ar"))
                val en = obj.getString("en")
                val trans = obj.optString("trans", "")
                val urKiRaw = obj.optString("ur_ki", "")
                val urDinpuriRaw = obj.optString("ur_jal", "")
                val urKi = cleanUrduTranslation(urKiRaw)
                val baseUrduForBrahui = cleanUrduTranslation(urDinpuriRaw.ifBlank { urKiRaw })
                val juz = obj.optInt("juz", surah?.juzStart ?: 1)
                val page = obj.optInt("page", 1)

                val key = "$surahNumber:$ayahNum"
                if (urKi.isNotBlank()) urduKiMap[key] = urKi
                if (baseUrduForBrahui.isNotBlank()) urduBaseForBrahuiMap[key] = baseUrduForBrahui

                val activeUrdu = if (isDinpuri) {
                    val urDinpuri = urduDinpuriMap[key] ?: com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        fallbackUrduText = baseUrduForBrahui
                    ).also { if (it.isNotBlank()) urduDinpuriMap[key] = it }
                    urDinpuri.ifBlank { urKi }
                } else {
                    urKi.ifBlank { baseUrduForBrahui }
                }

                val audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalNum.mp3"
                val keyLesson = "تدبر و تفکر: سورۃ ${surah?.nameArabic ?: ""} کی آیت مبارکہ $ayahNum پر غور فرمائیں اور اس کی روحانی و عملی رہنمائی کو زندگی میں اپنائیں۔"

                list.add(
                    Ayah(
                        surahNumber = surahNumber,
                        ayahNumber = ayahNum,
                        textArabic = ar,
                        transliteration = trans,
                        translation = en,
                        translationUrdu = activeUrdu,
                        juz = juz,
                        page = page,
                        tafsirs = emptyMap(),
                        tafsirsUrdu = emptyMap(),
                        keyLesson = keyLesson,
                        audioUrl = audioUrl
                    )
                )
            }

            if (list.isNotEmpty()) {
                surahCache[surahNumber] = list
                translatedSurahCache[transCacheKey] = list
            }
            return list
        } catch (e: Exception) {
            logE("Failed to load offline Surah $surahNumber from assets", e)
            return emptyList()
        }
    }

    private fun adjustUrduTranslations(ayahs: List<Ayah>, urduTranslator: String): List<Ayah> {
        val isDinpuri = isDinpuriTranslator(urduTranslator)
        return ayahs.map { ayah ->
            val key = "${ayah.surahNumber}:${ayah.ayahNumber}"
            val urduText = if (isDinpuri) {
                urduDinpuriMap[key] ?: com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
                    surahNumber = ayah.surahNumber,
                    ayahNumber = ayah.ayahNumber,
                    fallbackUrduText = urduBaseForBrahuiMap[key] ?: ayah.translationUrdu
                ).also { if (it.isNotBlank()) urduDinpuriMap[key] = it }
            } else {
                urduKiMap[key]
                    ?: com.example.data.dataset.QuranAyahDataset.authenticKanzulImanTranslations[key]?.also {
                        if (it.isNotBlank()) urduKiMap[key] = it
                    }
                    ?: ayah.translationUrdu
            }
            if (urduText != ayah.translationUrdu && urduText.isNotBlank()) {
                ayah.copy(translationUrdu = urduText)
            } else {
                ayah
            }
        }
    }

    /**
     * Zero-blocking O(1) UI-thread lookup that checks in-memory maps without disk I/O.
     */
    fun peekUrduTranslation(
        surahNumber: Int,
        ayahNumber: Int,
        translator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator(),
        fallback: String = ""
    ): String {
        val key = "$surahNumber:$ayahNumber"
        val isDinpuri = isDinpuriTranslator(translator)
        if (isDinpuri) {
            urduDinpuriMap[key]?.takeIf { it.isNotBlank() }?.let { return it }
            com.example.data.dataset.BrahuiDinpuriDataset.curatedBrahuiVerses[key]?.takeIf { it.isNotBlank() }?.let {
                urduDinpuriMap[key] = it
                return it
            }
            val base = urduBaseForBrahuiMap[key] ?: fallback
            if (base.isNotBlank()) {
                val converted = com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    fallbackUrduText = base
                )
                if (converted.isNotBlank()) {
                    urduDinpuriMap[key] = converted
                    return converted
                }
            }
            return fallback
        } else {
            urduKiMap[key]?.takeIf { it.isNotBlank() }?.let { return it }
            com.example.data.dataset.QuranAyahDataset.authenticKanzulImanTranslations[key]?.takeIf { it.isNotBlank() }?.let {
                urduKiMap[key] = it
                return it
            }
            return fallback
        }
    }

    /**
     * Returns authentic Brahui (Maulana Muhammad Umar Dinpuri) or Urdu (Kanzul Iman) translation
     * for a specific verse from offline cache.
     */
    fun getUrduTranslation(
        surahNumber: Int,
        ayahNumber: Int,
        translator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): String {
        val fast = peekUrduTranslation(surahNumber, ayahNumber, translator)
        if (fast.isNotBlank()) return fast

        if (missingSurahs.contains(surahNumber)) {
            val bundledUrdu = com.example.data.dataset.QuranAyahDataset.getUrduTranslation(surahNumber, ayahNumber, translator)
            if (bundledUrdu.isNotBlank()) return bundledUrdu
        }

        // If not in memory yet, ensure Surah is loaded
        val ayahs = getAyahsForSurah(surahNumber, translator)
        val target = ayahs.find { it.ayahNumber == ayahNumber }
        return target?.translationUrdu ?: ""
    }

    /**
     * Gets a single authentic Ayah.
     */
    fun getAyah(
        surahNumber: Int,
        ayahNumber: Int,
        translator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): Ayah? {
        val ayahs = getAyahsForSurah(surahNumber, translator)
        return ayahs.find { it.ayahNumber == ayahNumber }
    }

    /**
     * Safely peeks at cached Ayah without triggering disk reads or recursive getAyahsForSurah calls.
     */
    fun peekCachedAyah(surahNumber: Int, ayahNumber: Int): Ayah? {
        return surahCache[surahNumber]?.find { it.ayahNumber == ayahNumber }
    }

    /**
     * Non-blocking O(1) lookup for a physical Mushaf page if already in memory cache.
     */
    fun peekAyahsForPage(
        pageNumber: Int,
        urduTranslator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): List<Ayah>? {
        val clampedPage = pageNumber.coerceIn(1, 604)
        val cacheKey = "$clampedPage:${isDinpuriTranslator(urduTranslator)}"
        pageCache[cacheKey]?.let { if (it.isNotEmpty()) return it }

        val surahNumbers = com.example.data.dataset.JuzDataset.getSurahsOnPage(clampedPage)
        val result = ArrayList<Ayah>()
        for (surahNum in surahNumbers) {
            val cachedSurah = peekSurahAyahs(surahNum, urduTranslator) ?: return null
            for (ayah in cachedSurah) {
                if (ayah.page == clampedPage) {
                    result.add(ayah)
                }
            }
        }
        if (result.isNotEmpty()) {
            pageCache[cacheKey] = result
            return result
        }
        return null
    }

    /**
     * Loads all authentic verses for a specific physical Mushaf page (1 to 604) in exact order.
     */
    fun getAyahsForPage(
        pageNumber: Int,
        urduTranslator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): List<Ayah> {
        val clampedPage = pageNumber.coerceIn(1, 604)
        val cacheKey = "$clampedPage:${isDinpuriTranslator(urduTranslator)}"
        pageCache[cacheKey]?.let { if (it.isNotEmpty()) return it }

        val surahNumbers = com.example.data.dataset.JuzDataset.getSurahsOnPage(clampedPage)
        val result = ArrayList<Ayah>()
        for (surahNum in surahNumbers) {
            val surahAyahs = getAyahsForSurah(surahNum, urduTranslator)
            for (ayah in surahAyahs) {
                if (ayah.page == clampedPage) {
                    result.add(ayah)
                }
            }
        }
        if (result.isNotEmpty()) {
            pageCache[cacheKey] = result
        }
        return result
    }

    /**
     * Loads all authentic verses for a specific Para / Juz (1 to 30) in exact order.
     */
    fun getAyahsForJuz(
        juzNumber: Int,
        urduTranslator: String = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    ): List<Ayah> {
        val clampedJuz = juzNumber.coerceIn(1, 30)
        val cacheKey = "$clampedJuz:${isDinpuriTranslator(urduTranslator)}"
        juzCache[cacheKey]?.let { if (it.isNotEmpty()) return it }

        val surahNumbers = com.example.data.dataset.JuzDataset.getSurahsForJuz(clampedJuz)
        val result = ArrayList<Ayah>()
        for (surahNum in surahNumbers) {
            val surahAyahs = getAyahsForSurah(surahNum, urduTranslator)
            for (ayah in surahAyahs) {
                if (ayah.juz == clampedJuz) {
                    result.add(ayah)
                }
            }
        }
        if (result.isNotEmpty()) {
            juzCache[cacheKey] = result
        }
        return result
    }

    private val sukunBeforeShaddaRegex = Regex("\u0644\u0652([\\u0621-\\u064A]\u0651)")
    private val allahFathaRegex = Regex("(^|[\\s«\"'(\\[])([وفبتلكأآإاٱ\\u0621\\u064E\\u064F\\u0650\\u0651\\u0653]*(?:[اٱ][\\u064E\\u0653]*ل|ل\\u0651?\\u0650)ل\\u0651)\\u064E(ه[\\u064E\\u064F\\u0650\\u0670]?(?:م\\u0651\\u064E)?)(?=$|[\\s»\"').،؛:!؟\\u06D6-\\u06ED])")
    private val vowelBeforeShaddaRegex = Regex("([\\u064B-\\u0650\\u0656\\u0657\\u0670])\u0651")
    private val tatweelBeforeVowelRegex = Regex("\u0640+([\\u064B-\\u0652\\u0670])")
    private val spaceBeforeCombiningWaqfRegex = Regex(" +([\\u0615\\u06D6-\\u06DC\\u06E2])")
    private val duplicateWaqfRegex = Regex("([\\u0615\\u06D6-\\u06DC])(?:\\s*[\\u0615\\u06D6-\\u06DC])+")

    /**
     * Cleans Arabic Quranic text by stripping unmapped Uthmanic codepoints (such as U+06DF, U+06EC, U+FEFF)
     * that render as black dots/circles in KFGQPC Uthmanic Script v0.18, normalizes Urdu/Indo-Pak codepoints,
     * and fixes colliding or misplaced I'rab (Khara Zabar), Pesh (Ulta Pesh), Shadda order, and Waqf marks.
     */
    fun cleanArabicText(text: String): String {
        if (text.isBlank()) return ""
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (val code = ch.code) {
                0x0001 -> sb.append('\u064E') // Repair control char replacing Fatha in WBW
                0x0002 -> {} // Strip stray control char in WBW
                0xFBA8 -> sb.append('\u0636') // Corrupted Dad in 30:54 WBW -> Arabic Dad
                0x06A9, 0x06AF -> sb.append('\u0643') // Urdu Kaf/Gaf -> Arabic Kaf
                0x06CC -> sb.append('\u064A') // Urdu Yeh -> Arabic Yeh
                0x06D2 -> sb.append('\u0649') // Urdu Bari Yeh -> Arabic Alef Maksura
                0x06C1, 0x06BE, 0x06C0, 0x06D5 -> sb.append('\u0647') // Urdu Heh variants -> Arabic Heh
                0x06C3 -> sb.append('\u0629') // Urdu Teh Marbuta -> Arabic Teh Marbuta
                0x06BA -> sb.append('\u0646') // Urdu Noon Ghunna -> Arabic Noon
                0x0671, 0x0672, 0x0673, 0x0675 -> sb.append('\u0627') // Alef variants -> Arabic Alef
                0x0674 -> sb.append('\u0621') // High Hamza -> Hamza
                0x0676, 0x0677, 0x06C6 -> sb.append('\u0648') // Waw variants -> Arabic Waw
                0x06CD -> sb.append('\u0626') // Yeh with tail -> Yeh with Hamza
                in 0x06F0..0x06F9 -> sb.append((0x0660 + (code - 0x06F0)).toChar()) // Eastern Arabic -> Arabic-Indic digits
                0xFEFF, 0x200E, 0x200F, 0xFC51,
                0x06DF, 0x06E0, 0x06E3, 0x06E5, 0x06EA, 0x06EB, 0x06EC, 0x06EE, 0x06EF,
                in 0x0600..0x0620,
                in 0x063B..0x063F,
                in 0x0658..0x065F,
                in 0x066A..0x066D, 0x066F,
                in 0x0678..0x06BF,
                in 0x06C4..0x06D4,
                in 0x06FA..0x06FF -> {
                    // Skip marks that map to empty or dotted circles in Uthmanic v0.18
                }
                else -> sb.append(ch)
            }
        }
        var result = sb.toString().trim()
        if (result.contains('\u0640')) {
            result = result.replace(tatweelBeforeVowelRegex, "$1")
        }
        if (result.contains('\u0651')) {
            result = result.replace(vowelBeforeShaddaRegex, "\u0651$1")
        }
        if (result.contains('\u0670')) {
            result = result
                .replace("\u064E\u0670", "\u0670")
                .replace("\u0670\u064E", "\u0670")
                .replace("\u0670\u0670", "\u0670")
        }
        if (result.contains("ل\u0651\u064Eه")) {
            result = result.replace(allahFathaRegex, "$1$2\u0670$3")
        }
        if (result.contains('\u0652')) {
            result = result
                .replace("\u0652\u0657", "\u0657")
                .replace("\u0652\u0656", "\u0656")
                .replace("\u0650\u0652", "\u0650")
                .replace("\u0652\u064B", "\u064B")
                .replace(sukunBeforeShaddaRegex, "\u0644$1")
        }
        result = result
            .replace(duplicateWaqfRegex, "$1")
            .replace(spaceBeforeCombiningWaqfRegex, "$1")
        return result
    }

    /**
     * Sanitizes Urdu translations to ensure 100% authentic, reverent Islamic terminology
     * and accurate grammatical structure according to Kanzul Iman.
     */
    private val footnoteRegex = Regex("""[\(\s۰-۹َُِٖ]*ف\s*[۰-۹0-9]+\s*\)?""")
    private val numericParenRegex = Regex("""\(\s*[َُِٖ]*[۰-۹0-9]+\s*\)""")
    private val sajdahTagRegex = Regex("""[\(\s]*السجد\s*[ةۃہ]\s*[\)۔\-\s۰-۹0-9]*(\s*عند\s*الشافعی\s*ؒ?\s*،?)?[\)\s،۔]*$""")
    private val multiSpaceRegex = Regex("""\s{2,}""")

    fun cleanUrduTranslation(text: String): String {
        if (text.isBlank()) return ""
        var s = text.trim()
        if (s.contains('ف') || s.contains('(')) {
            s = s.replace(footnoteRegex, "").replace(numericParenRegex, "")
        }
        if (s.contains("السجد")) {
            s = s.replace(sajdahTagRegex, "")
        }
        s = s
            .replace("ا لله", "اللہ")
            .replace("الله", "اللہ")
            .replace("وه", "وہ")
            .replace("گواه", "گواہ")
            .replace("ہماری دی ہوئی روزی میں سے ہماری میں اٹھائیں", "ہماری دی ہوئی روزی میں سے ہماری راہ میں اٹھائیں")
            .replace("بہرے، گونگے، ندھے تو وہ پھر آ نے والے نہیں", "بہرے، گونگے، اندھے تو وہ پھر آنے والے نہیں")
            .replace("کہ آدم کو سجدہ کو تو سب نے سجدہ کیا", "کہ آدم کو سجدہ کرو تو سب نے سجدہ کیا")
            .replace("اور ونکا قائم رکھنے والا", "اور اوروں کا قائم رکھنے والا")

        if (s.contains("پوج") || s.contains("پوچ") || s.contains("پرستش") || s.contains("بندگی")) {
            s = s
                .replace("اللہ ہے جس کے سوا کسی کی پوجا نہیں آپ زندہ اور ونکا قائم رکھنے والا،", "اللہ ہے جس کے سوا کوئی معبود نہیں وہ آپ زندہ اور اوروں کا قائم رکھنے والا،")
                .replace("کسی کی پوجا نہیں", "کوئی معبود نہیں")
                .replace("اللہ کے سوا کسی کی پوجا نہیں", "اللہ کے سوا کوئی معبود نہیں")
                .replace("ہم تجھی کو پوجیں اور تجھی سے مدد چاہیں", "ہم تجھی کی بندگی کرتے ہیں اور تجھی سے مدد چاہتے ہیں")
                .replace("ہم تجھی کو پوجیں", "ہم تجھی کی بندگی کرتے ہیں")
                .replace("ہم تجھی کو بندگی کریں", "ہم تجھی کی بندگی کرتے ہیں")
                .replace("ایک اللہ کو پوجیں", "ایک اللہ کی بندگی کریں")
                .replace("انہیں پوجوں", "ان کی عبادت کروں")
                .replace("انہیں پوجو", "ان کی بندگی کرو")
                .replace("انہیں بندگی کرو", "ان کی بندگی کرو")
                .replace("اس کو پوجیں", "اس کی بندگی کریں")
                .replace("اس کو بندگی کریں", "اس کی بندگی کریں")
                .replace("تو اسے پوجو", "تو اسی کی بندگی کرو")
                .replace("تو اسے بندگی کرو", "تو اسی کی بندگی کرو")
                .replace("جن کو تم اللہ کے سوا پوجتے ہو", "جن کی تم اللہ کے سوا پرستش کرتے ہو")
                .replace("جنہیں اللہ کے سوا پوجتے ہو", "جن کی اللہ کے سوا پرستش کرتے ہو")
                .replace("جنہیں اللہ کے سوا پرستش کرتے ہو ہیں", "جن کی اللہ کے سوا پرستش کرتے ہیں")
                .replace("جنہیں اللہ کے سوا پرستش کرتے", "جن کی اللہ کے سوا پرستش کرتے")
                .replace("جن کو تم اللہ کے سوا پوجتے تھے", "جن کی تم اللہ کے سوا پرستش کرتے تھے")
                .replace("جن کو وہ اللہ کے سوا پوجتے ہیں", "جن کی وہ اللہ کے سوا پرستش کرتے ہیں")
                .replace("جنہیں اس کے سوا پوجتے ہو", "جن کی اس کے سوا پرستش کرتے ہو")
                .replace("جنہیں اس کے سوا پرستش کرتے", "جن کی اس کے سوا پرستش کرتے")
                .replace("جو ہمارے باپ دادا پوجتے تھے", "جن کی ہمارے باپ دادا پرستش کرتے تھے")
                .replace("اپنے رب کو پوجو", "اپنے رب کی بندگی کرو")
                .replace("اللہ کو کو پوجو", "اللہ کی بندگی کرو")
                .replace("اللہ کو پوجو", "اللہ کی بندگی کرو")
                .replace("اللہ ہی کو پوجتا ہوں", "اللہ ہی کی بندگی کرتا ہوں")
                .replace("اللہ کو پوجتا ہوں", "اللہ کی بندگی کرتا ہوں")
                .replace("اللہ کو پوجوں", "اللہ کی بندگی کروں")
                .replace("تو اسی کو پوجو", "تو اسی کی بندگی کرو")
                .replace("تو مجھی کو پوجو", "تو میری ہی بندگی کرو")
                .replace("کسی کو نہ پوجو", "کسی کی بندگی نہ کرو")
                .replace("شیطان کو نہ پوجنا", "شیطان کی بندگی نہ کرنا")
                .replace("بتوں کے پوجنے سے", "بت پرستی سے")
                .replace("بتوں کی پوجا سے", "بت پرستی سے")
                .replace("بچھڑے کی پوجا", "بچھڑے کی پرستش")
                .replace("پوجا کے لیے", "پرستش کے لیے")
                .replace("پوجا کرتے تھے", "پرستش کرتے تھے")
                .replace("پوجا کرتے", "پرستش کرتے")
                .replace("پوجا ہے", "پرستش کی ہے")
                .replace("پوجا تھا", "پرستش کی تھی")
                .replace("پوجا", "عبادت")
                .replace("پوجتے آئے ہیں", "پرستش کرتے آئے ہیں")
                .replace("پوجتے رہے ہیں", "پرستش کرتے رہے ہیں")
                .replace("پوجتے تھے", "پرستش کرتے تھے")
                .replace("پوجتے ہو", "پرستش کرتے ہو")
                .replace("پوجتے ہیں", "پرستش کرتے ہیں")
                .replace("پوجتے", "پرستش کرتے")
                .replace("پوجتا ہوں", "پرستش کرتا ہوں")
                .replace("پوجتا", "پرستش کرتا")
                .replace("پوجو", "بندگی کرو")
                .replace("پوجوں", "بندگی کروں")
                .replace("پوجیں", "بندگی کریں")
                .replace("پوجے", "بندگی کرے")
                .replace("پوجنے", "عبادت کرنے")
                .replace("پوچتے", "پرستش کرتے")
                .replace("پوجھ گچھ", "پوچھ گچھ")
                .replace("کو پرستش کرتے", "کی پرستش کرتے")
                .replace("کو پرستش کرتا", "کی پرستش کرتا")
                .replace("کو بندگی کرو", "کی بندگی کرو")
                .replace("کو بندگی کریں", "کی بندگی کریں")
                .replace("کو بندگی کروں", "کی بندگی کروں")
                .replace("کو بندگی کرتا", "کی بندگی کرتا")
                .replace("کو بندگی کرتے", "کی بندگی کرتے")
                .replace("کو بندگی کرے", "کی بندگی کرے")
        }
        s = s.removeSuffix("-").trim()
        if (s.contains("  ")) {
            s = s.replace(multiSpaceRegex, " ")
        }
        return s
    }
}
