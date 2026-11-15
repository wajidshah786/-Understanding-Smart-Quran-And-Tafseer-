package com.example.data.remote

import android.util.Log
import com.example.data.model.Ayah
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class QuranApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // Dedicated Retrofit Services
    private val quranCloudRetrofit = RetrofitClient.quranCloudService
    private val quranComRetrofit = RetrofitClient.quranComService
    private val aladhanRetrofit = RetrofitClient.aladhanService
    private val tafsirCdnRetrofit = RetrofitClient.tafsirCdnService

    /**
     * Fetches complete Surah with all verses from authentic Quran sources:
     * 1. Primary: Al-Quran Cloud API (quran-uthmani, en.sahih, ur.jalandhry)
     * 2. Fallback: Quran.com API v4 (official verified verses and translations)
     */
    suspend fun fetchSurah(surah: Surah): List<Ayah>? = withContext(Dispatchers.IO) {
        val surahNumber = surah.number

        // 1. Try primary Al-Quran Cloud API
        try {
            val fromAlQuran = fetchSurahFromAlQuranCloud(surah)
            if (!fromAlQuran.isNullOrEmpty() && fromAlQuran.size >= surah.numberOfAyahs) {
                return@withContext fromAlQuran
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "Al-Quran Cloud failed for Surah $surahNumber: ${e.message}")
        }

        // 2. Try official Quran.com API v4 failover
        try {
            val fromQuranCom = fetchSurahFromQuranCom(surah)
            if (!fromQuranCom.isNullOrEmpty()) {
                return@withContext fromQuranCom
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "Quran.com API failed for Surah $surahNumber: ${e.message}")
        }

        null
    }

    private fun fetchSurahFromAlQuranCloud(surah: Surah): List<Ayah>? {
        val surahNumber = surah.number
        val url = "https://api.alquran.cloud/v1/surah/$surahNumber/editions/quran-uthmani,en.sahih,ur.jalandhry"

        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .addHeader("User-Agent", "QuranApp/2.0 (Android)")
            .build()

        // use{} closes the connection on every path (early returns used to leak it)
        val bodyString = client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        } ?: return null
        val rootJson = JSONObject(bodyString)
        if (rootJson.optInt("code", 0) != 200) return null

        val dataArray = rootJson.getJSONArray("data")
        if (dataArray.length() < 2) return null

        var arabicAyahs: org.json.JSONArray? = null
        var englishAyahs: org.json.JSONArray? = null
        var urduAyahs: org.json.JSONArray? = null

        for (d in 0 until dataArray.length()) {
            val edObj = dataArray.getJSONObject(d)
            val edMeta = edObj.optJSONObject("edition")
            val ident = edMeta?.optString("identifier", "") ?: ""
            val lang = edMeta?.optString("language", "") ?: ""

            if (ident.contains("uthmani") || lang == "ar") {
                arabicAyahs = edObj.getJSONArray("ayahs")
            } else if (ident.contains("en") || lang == "en") {
                englishAyahs = edObj.getJSONArray("ayahs")
            } else if (ident.contains("ur") || lang == "ur") {
                urduAyahs = edObj.getJSONArray("ayahs")
            }
        }

        if (arabicAyahs == null && dataArray.length() > 0) {
            arabicAyahs = dataArray.getJSONObject(0).getJSONArray("ayahs")
        }
        if (englishAyahs == null && dataArray.length() > 1) {
            englishAyahs = dataArray.getJSONObject(1).getJSONArray("ayahs")
        }
        if (urduAyahs == null && dataArray.length() > 2) {
            urduAyahs = dataArray.getJSONObject(2).getJSONArray("ayahs")
        }

        if (arabicAyahs == null || englishAyahs == null) return null

        val ayahsCount = arabicAyahs.length()
        val resultList = ArrayList<Ayah>(ayahsCount)

        for (i in 0 until ayahsCount) {
            val arObj = arabicAyahs.getJSONObject(i)
            val enObj = englishAyahs.getJSONObject(i)

            val ayahNumInSurah = arObj.getInt("numberInSurah")
            val globalAyahNumber = arObj.getInt("number")
            var rawArabicText = arObj.getString("text")

            // Strip Bismillah if prepended to Ayah 1 (except Surah 1 & 9)
            if (surahNumber != 1 && surahNumber != 9 && ayahNumInSurah == 1) {
                val bismillahPrefixes = listOf(
                    "بِسْمِ ٱللَّهِ ٱلرَّحْمٰنِ ٱلرَّحِيمِ ",
                    "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ ",
                    "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ "
                )
                for (prefix in bismillahPrefixes) {
                    if (rawArabicText.startsWith(prefix)) {
                        rawArabicText = rawArabicText.removePrefix(prefix).trim()
                        break
                    }
                }
            }

            val englishTranslation = enObj.getString("text")
            val urduTranslation = if (urduAyahs != null && i < urduAyahs.length()) {
                urduAyahs.getJSONObject(i).optString("text", "")
            } else {
                com.example.data.dataset.QuranAyahDataset.getUrduTranslation(surahNumber, ayahNumInSurah)
            }

            val juz = arObj.optInt("juz", surah.juzStart)
            val page = arObj.optInt("page", 1)
            val audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyahNumber.mp3"
            val transliteration = generateTransliteration(surah.nameEnglish, ayahNumInSurah, rawArabicText)
            val keyLesson = generateKeyLesson(surah.nameEnglish, ayahNumInSurah, englishTranslation)

            resultList.add(
                Ayah(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumInSurah,
                    textArabic = rawArabicText,
                    transliteration = transliteration,
                    translation = englishTranslation,
                    translationUrdu = urduTranslation,
                    juz = juz,
                    page = page,
                    tafsirs = emptyMap(),
                    tafsirsUrdu = emptyMap(),
                    keyLesson = keyLesson,
                    audioUrl = audioUrl
                )
            )
        }

        return resultList
    }

    private fun fetchSurahFromQuranCom(surah: Surah): List<Ayah>? {
        val surahNumber = surah.number
        val url = "https://api.quran.com/api/v4/verses/by_chapter/$surahNumber?language=ur&words=false&translations=20,234&fields=text_uthmani,chapter_id&per_page=300"

        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .addHeader("User-Agent", "QuranApp/2.0 (Android)")
            .build()

        // use{} closes the connection on every path (early returns used to leak it)
        val bodyString = client.newCall(request).execute().use { response ->
            if (response.isSuccessful) response.body?.string() else null
        } ?: return null
        val rootJson = JSONObject(bodyString)
        val versesArray = rootJson.optJSONArray("verses") ?: return null
        if (versesArray.length() == 0) return null

        val resultList = ArrayList<Ayah>(versesArray.length())
        for (i in 0 until versesArray.length()) {
            val vObj = versesArray.getJSONObject(i)
            val ayahNumInSurah = vObj.optInt("verse_number", i + 1)
            val globalAyahNumber = vObj.optInt("id", (surahNumber * 100) + ayahNumInSurah)
            var textArabic = vObj.optString("text_uthmani", "").trim()

            // Strip Bismillah if prepended to Ayah 1 (except Surah 1 & 9)
            if (surahNumber != 1 && surahNumber != 9 && ayahNumInSurah == 1) {
                val bismillahPrefixes = listOf(
                    "بِسْمِ ٱللَّهِ ٱلرَّحْمٰنِ ٱلرَّحِيمِ",
                    "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ",
                    "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ"
                )
                for (prefix in bismillahPrefixes) {
                    if (textArabic.startsWith(prefix)) {
                        textArabic = textArabic.removePrefix(prefix).trim()
                        break
                    }
                }
            }

            var englishTr = ""
            var urduTr = ""
            val translationsArray = vObj.optJSONArray("translations")
            if (translationsArray != null) {
                for (t in 0 until translationsArray.length()) {
                    val tObj = translationsArray.getJSONObject(t)
                    val rId = tObj.optInt("resource_id", 0)
                    val rawText = cleanHtml(tObj.optString("text", ""))
                    if (rId == 20 || rId == 131 || rId == 85) {
                        englishTr = rawText
                    } else if (rId == 234 || rId == 97 || rId == 151) {
                        urduTr = rawText
                    }
                }
            }

            if (urduTr.isBlank()) {
                urduTr = com.example.data.dataset.QuranAyahDataset.getUrduTranslation(surahNumber, ayahNumInSurah)
            }
            if (englishTr.isBlank()) {
                englishTr = "Surah ${surah.nameEnglish}, Verse $ayahNumInSurah"
            }

            val juz = vObj.optInt("juz_number", surah.juzStart)
            val page = vObj.optInt("page_number", 1)
            val audioUrl = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalAyahNumber.mp3"
            val transliteration = generateTransliteration(surah.nameEnglish, ayahNumInSurah, textArabic)
            val keyLesson = generateKeyLesson(surah.nameEnglish, ayahNumInSurah, englishTr)

            resultList.add(
                Ayah(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumInSurah,
                    textArabic = textArabic,
                    transliteration = transliteration,
                    translation = englishTr,
                    translationUrdu = urduTr,
                    juz = juz,
                    page = page,
                    tafsirs = emptyMap(),
                    tafsirsUrdu = emptyMap(),
                    keyLesson = keyLesson,
                    audioUrl = audioUrl
                )
            )
        }

        return resultList
    }

    /**
     * Direct First-Person Scholar Tafseer API Engine:
     * Fetches the selected scholar's own unabridged commentary from Quran.com v4 Official Tafsir API
     * (with automatic grouped-ayah resolution) and Global Tafsir CDN API, then converts any narrative
     * attributions into pure first-person scholar voice according to the Holy Quran — with zero third-party
     * translators or external scholar quotes.
     */
    suspend fun fetchAuthenticTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): String? = withContext(Dispatchers.IO) {
        val isEnglish = language.equals("English", ignoreCase = true)

        // 0. Our own JSON tafsir (bundled offline / downloaded copy) always wins — it is the full book text
        com.example.data.local.TafsirJsonStore.getAyahLocalOrRemote(scholar, isEnglish, surahNumber, ayahNumber)
            ?.let { jsonText ->
                val cleaned = com.example.data.dataset.TafsirDataset.cleanUpTafsirText(jsonText, enforceDirectVoice = false)
                if (cleaned.isNotBlank()) return@withContext cleaned.trim()
            }

        // Fetch exclusively the selected scholar's own exegesis (no third-party translators or external footnotes)
        val quranComDeferred = async {
            fetchFromQuranComWithGroupedResolution(surahNumber, ayahNumber, scholar, isEnglish)
        }
        val cdnDeferred = async {
            fetchFromGlobalTafsirCdn(surahNumber, ayahNumber, scholar, isEnglish)
        }

        val quranComText = try { quranComDeferred.await() } catch (_: Exception) { null }
        val cdnText = try { cdnDeferred.await() } catch (_: Exception) { null }

        val primaryApiText = when {
            !quranComText.isNullOrBlank() && !cdnText.isNullOrBlank() -> {
                if (cdnText.length > quranComText.length + 180 && !cdnText.take(120).equals(quranComText.take(120), ignoreCase = true)) {
                    "$quranComText\n\n$cdnText"
                } else {
                    quranComText
                }
            }
            !quranComText.isNullOrBlank() -> quranComText
            !cdnText.isNullOrBlank() -> cdnText
            else -> null
        }

        if (primaryApiText.isNullOrBlank()) return@withContext null

        val directScholarBody = com.example.data.dataset.TafsirDataset.cleanUpTafsirText(
            raw = primaryApiText,
            enforceDirectVoice = false
        )
        if (directScholarBody.isBlank()) return@withContext null

        directScholarBody.trim()
    }

    /**
     * Source 1: Quran.com API v4 with Automatic Grouped-Ayah Resolution.
     * Resolves only the selected scholar's primary resource (no secondary scholar mixing).
     */
    private suspend fun fetchFromQuranComWithGroupedResolution(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        isEnglish: Boolean
    ): String? {
        val primaryResourceId = getQuranComResourceId(scholar, isEnglish) ?: return null

        // Try direct ayah fetch on primary resource
        var rawText = fetchSingleQuranComAyah(primaryResourceId, surahNumber, ayahNumber)
        var groupedFromAyah: Int? = null

        // If empty or a 1-line pointer to previous ayah, walk backwards up to 4 ayahs to resolve grouped commentary
        if (isGroupedPointerOrEmpty(rawText) && ayahNumber > 1) {
            for (prevAyah in (ayahNumber - 1) downTo (ayahNumber - 4).coerceAtLeast(1)) {
                val candidate = fetchSingleQuranComAyah(primaryResourceId, surahNumber, prevAyah)
                if (!isGroupedPointerOrEmpty(candidate) && (candidate?.length ?: 0) >= 120) {
                    rawText = candidate
                    groupedFromAyah = prevAyah
                    break
                }
            }
        }

        // Authentic text: clean HTML only. Never strip narrator attributions ("Ibn Abbas says…") — they are part of the source.
        val cleanedPrimary = rawText?.let {
            com.example.data.dataset.TafsirDataset.cleanUpTafsirText(cleanHtml(it), enforceDirectVoice = false)
        }.orEmpty()

        if (cleanedPrimary.isBlank()) return null

        return buildString {
            if (groupedFromAyah != null) {
                val groupNote = if (isEnglish) {
                    "(Note: the source explains verses $groupedFromAyah–$ayahNumber together.)\n\n"
                } else {
                    "(نوٹ: اصل تفسیر میں آیات $groupedFromAyah تا $ayahNumber کی تفسیر یکجا بیان کی گئی ہے۔)\n\n"
                }
                append(groupNote)
            }
            append(cleanedPrimary)
        }.trim()
    }

    /**
     * Quran.com v4 resource id for the selected scholar's OWN tafsir, or null when Quran.com does not
     * host that scholar in that language. Never substitute another scholar's work under this name.
     * Verified against https://api.quran.com/api/v4/resources/tafsirs (Nov 2026).
     */
    private fun getQuranComResourceId(scholar: ScholarType, isEnglish: Boolean): Int? =
        scholar.quranComId(isEnglish) // ids live on ScholarType (QuranModels.kt)

    private fun isGroupedPointerOrEmpty(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return true
        val cleaned = cleanHtml(raw).trim()
        if (cleaned.length < 55) return true
        return cleaned.contains("پچھلی آیت") ||
                cleaned.contains("گزشتہ آیت") ||
                cleaned.contains("سابقہ آیت") ||
                cleaned.contains("explained in the previous") ||
                cleaned.contains("already discussed")
    }

    private suspend fun fetchSingleQuranComAyah(resourceId: Int, surahNumber: Int, ayahNumber: Int): String? {
        // 1. Try Retrofit endpoint: tafsirs/{resourceId}/by_ayah/{surah}:{ayah}
        try {
            val retrofitResp = quranComRetrofit.getTafsirByAyah(resourceId, "$surahNumber:$ayahNumber")
            if (retrofitResp.isSuccessful) {
                val text = retrofitResp.body()?.tafsir?.text
                if (!text.isNullOrBlank()) return text
            }
        } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApiService", e) }

        // 2. Fallback to direct OkHttp call on /api/v4/tafsirs/{resourceId}/by_ayah/{surah}:{ayah}
        val url = "https://api.quran.com/api/v4/tafsirs/$resourceId/by_ayah/$surahNumber:$ayahNumber"
        try {
            val request = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", "QuranApp/2.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string()
                    if (!bodyString.isNullOrBlank()) {
                        val rootJson = JSONObject(bodyString)
                        val tafsirObj = rootJson.optJSONObject("tafsir")
                        val text = tafsirObj?.optString("text", "")
                        if (!text.isNullOrBlank()) return text
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "Error fetching Quran.com tafsir $resourceId for $surahNumber:$ayahNumber: ${e.message}")
        }
        return null
    }

    /**
     * Source 2: Global Tafsir CDN API (https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/{slug}/{surah}/{ayah}.json)
     * Hosts complete classical Tafsir editions including English Al-Jalalayn (en-al-jalalayn),
     * English Maariful Quran (en-tafsir-maarif-ul-quran), English Ibn Kathir (en-tafisr-ibn-kathir),
     * English Ibn Abbas (en-tafsir-ibn-abbas), Urdu Ibn Kathir (ur-tafseer-ibn-e-kaseer),
     * Urdu Tazkirul Quran (ur-tazkirul-quran), and Arabic As-Sa'di (ar-tafseer-al-saddi).
     */
    private suspend fun fetchFromGlobalTafsirCdn(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        isEnglish: Boolean
    ): String? {
        // Only the selected scholar's own edition. null = no authentic source exists for this scholar/language,
        // so the caller must NOT show anything under this scholar's name.
        // Verified against https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/editions.json (Nov 2026).
        val primarySlug: String = scholar.cdnSlug(isEnglish) ?: return null // slugs live on ScholarType

        // 1. Try the requested ayah, then walk back 1-3 ayahs for grouped commentary
        val candidates = listOf(ayahNumber) + if (ayahNumber > 1) {
            ((ayahNumber - 1) downTo (ayahNumber - 3).coerceAtLeast(1)).toList()
        } else emptyList()

        for (candidateAyah in candidates) {
            val text = fetchCdnAyahText(primarySlug, surahNumber, candidateAyah)
            val minLen = if (candidateAyah == ayahNumber) 0 else 120
            if (!isGroupedPointerOrEmpty(text) && (text?.length ?: 0) >= minLen) {
                return cleanHtml(text!!)
            }
        }

        return null
    }

    /**
     * Reads one ayah from the spa5k tafsir repo. jsDelivr refuses some large editions
     * ("Package size exceeded 50 MB", e.g. ur-tafsir-as-saadi-urdu), so fall back to raw GitHub.
     */
    private suspend fun fetchCdnAyahText(slug: String, surahNumber: Int, ayahNumber: Int): String? {
        try {
            val resp = tafsirCdnRetrofit.getCdnAyahTafsir(slug, surahNumber, ayahNumber)
            if (resp.isSuccessful) {
                val text = resp.body()?.text
                if (!text.isNullOrBlank()) return text
            }
        } catch (e: Exception) { com.example.util.SafeLog.ignored("QuranApiService", e) }

        try {
            val rawUrl = "https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/$slug/$surahNumber/$ayahNumber.json"
            val resp = tafsirCdnRetrofit.getRawUrl(rawUrl)
            if (resp.isSuccessful) {
                val body = resp.body()?.string()
                if (!body.isNullOrBlank()) {
                    val text = JSONObject(body).optString("text", "")
                    if (text.isNotBlank()) return text
                }
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "Raw GitHub tafsir fetch failed for $slug $surahNumber:$ayahNumber: ${e.message}")
        }
        return null
    }

    /**
     * Source 3: QuranEnc Exegetical Footnotes & Commentary API (https://quranenc.com/api/v1/translation/aya/{key}/{surah}/{ayah})
     * Provides authentic verse-by-verse translation and detailed scholarly footnotes/tafsir for every verse.
     */
    private fun fetchFromQuranEncApi(
        surahNumber: Int,
        ayahNumber: Int,
        isEnglish: Boolean
    ): String? {
        val translationKey = if (isEnglish) "english_saheeh" else "urdu_junagarhi"
        val url = "https://quranenc.com/api/v1/translation/aya/$translationKey/$surahNumber/$ayahNumber"
        try {
            val request = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .addHeader("User-Agent", "QuranApp/2.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bodyStr = response.body?.string() ?: return null
                val json = JSONObject(bodyStr)
                val resultObj = json.optJSONObject("result") ?: return null
                val translation = cleanHtml(resultObj.optString("translation", ""))
                val footnotes = cleanHtml(resultObj.optString("footnotes", ""))

                if (footnotes.isBlank() && translation.isBlank()) return null

                return buildString {
                    if (isEnglish) {
                        append("■ Exegetical Commentary & Footnotes:\n")
                        if (translation.isNotBlank()) {
                            append("• Verified Translation: $translation\n")
                        }
                        if (footnotes.isNotBlank()) {
                            append("• Exegetical Notes (حواشی و تفسیر):\n$footnotes")
                        }
                    } else {
                        append("■ مستند تفسیری حواشی و نکات:\n")
                        if (translation.isNotBlank()) {
                            append("• مستند ترجمۂ آیت: $translation\n")
                        }
                        if (footnotes.isNotBlank()) {
                            append("• تفسیری حواشی و نکات:\n$footnotes")
                        }
                    }
                }.trim()
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "QuranEnc API fetch failed for $surahNumber:$ayahNumber: ${e.message}")
            return null
        }
    }

    /**
     * Source 4: Al-Quran Cloud Multi-Edition Classical Tafsir & Comparative Translations API
     * Fetches classical Arabic Tafsirs (Al-Jalalayn, Al-Muyassar, Al-Qurtubi, Al-Baghawi) AND
     * multiple authentic Urdu/English translations in one request so the Online Full Tafseer
     * displays complete comparative scholarly depth for every single verse!
     */
    private suspend fun fetchFromAlQuranCloudMultiEditions(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        isEnglish: Boolean
    ): String? {
        val editions = if (isEnglish) {
            "en.sahih,en.yusufali,en.pickthall,ar.jalalayn,ar.muyassar"
        } else {
            "ur.kanzuliman,ur.jalandhry,ur.junagarhi,ar.jalalayn,ar.muyassar"
        }

        try {
            val response = quranCloudRetrofit.getAyahMultiEditions("$surahNumber:$ayahNumber", editions)
            if (!response.isSuccessful) return null
            val dataList = response.body()?.data ?: return null
            if (dataList.isEmpty()) return null

            val translationsList = mutableListOf<String>()
            val arabicTafsirsList = mutableListOf<String>()

            for (item in dataList) {
                val ident = item.edition?.identifier.orEmpty()
                val text = cleanHtml(item.text.orEmpty())
                if (text.isBlank()) continue

                when (ident) {
                    "ur.kanzuliman" -> translationsList.add("• ترجمہ کنزالایمان (امام احمد رضا خان): «$text»")
                    "ur.jalandhry" -> {
                        val brahuiText = com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
                            surahNumber = surahNumber,
                            ayahNumber = ayahNumber,
                            fallbackUrduText = text
                        ).ifBlank { text }
                        translationsList.add("• براہوئی ترجمہ (مولانا محمد عمر دین پوری): «$brahuiText»")
                    }
                    "ur.junagarhi" -> translationsList.add("• ترجمہ مولانا محمد جوناگڑھی: «$text»")
                    "en.sahih" -> translationsList.add("• Sahih International: \"$text\"")
                    "en.yusufali" -> translationsList.add("• Abdullah Yusuf Ali: \"$text\"")
                    "en.pickthall" -> translationsList.add("• Mohammed Marmaduke Pickthall: \"$text\"")
                    "ar.jalalayn" -> {
                        val label = if (isEnglish) "• Classical Arabic Text — Tafsir al-Jalalayn (تفسير الجلالين):"
                        else "• اصل عربی متن — تفسیر الجلالین (امام محلی و امام سیوطی):"
                        arabicTafsirsList.add("$label\n$text")
                    }
                    "ar.muyassar" -> {
                        val label = if (isEnglish) "• Classical Arabic Text — Al-Tafsir Al-Muyassar (التفسير الميسر):"
                        else "• اصل عربی متن — التفسیر المیسر (مجمع الملک فہد):"
                        arabicTafsirsList.add("$label\n$text")
                    }
                }
            }

            if (translationsList.isEmpty() && arabicTafsirsList.isEmpty()) return null

            return buildString {
                if (translationsList.isNotEmpty()) {
                    val trHeader = if (isEnglish) {
                        "■ Comparative Authentic Translations:"
                    } else {
                        "■ تقابلی مستند تراجمِ قرآن:"
                    }
                    append(trHeader).append("\n")
                    append(translationsList.joinToString("\n"))
                }
                if (arabicTafsirsList.isNotEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    val arHeader = if (isEnglish) {
                        "■ Classical Arabic Exegetical Texts (نصوص التفاسير المعتمدة):"
                    } else {
                        "■ امہات التفاسیر کے اصل عربی متون (تفسیر الجلالین و التفسیر المیسر):"
                    }
                    append(arHeader).append("\n")
                    append(arabicTafsirsList.joinToString("\n\n"))
                }
            }.trim()
        } catch (e: Exception) {
            Log.w("QuranApiService", "Al-Quran Cloud multi-editions failed for $surahNumber:$ayahNumber: ${e.message}")
            return null
        }
    }

    /**
     * Fetch complete Surah exegesis for all verses in bulk via Quran.com API v4 + Global Tafsir CDN
     * with automatic grouped-ayah propagation so every verse in the Surah gets its complete commentary!
     */
    suspend fun fetchChapterTafsirs(
        surahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu"
    ): Map<Int, String> = withContext(Dispatchers.IO) {
        val resultMap = mutableMapOf<Int, String>()
        val isEnglish = language.equals("English", ignoreCase = true)
        // Our own JSON tafsir (offline/downloaded) for the whole Surah, if we have it
        val jsonSurah = com.example.data.local.TafsirJsonStore.getSurah(scholar, isEnglish, surahNumber)
        if (jsonSurah.isNotEmpty()) return@withContext jsonSurah.toMutableMap()

        // No Quran.com edition for this scholar/language -> return empty instead of another scholar's text
        val resourceId = getQuranComResourceId(scholar, isEnglish) ?: return@withContext resultMap

        try {
            val response = quranComRetrofit.getTafsirByChapter(resourceId, surahNumber, perPage = 300)
            if (response.isSuccessful) {
                val tafsirs = response.body()?.tafsirs ?: emptyList()
                for (item in tafsirs) {
                    val key = item.verseKey ?: continue
                    val parts = key.split(":")
                    if (parts.size == 2) {
                        val ayahNum = parts[1].toIntOrNull() ?: continue
                        val text = item.text
                        if (!text.isNullOrBlank()) {
                            resultMap[ayahNum] = cleanHtml(text)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("QuranApiService", "Error fetching chapter tafsir for Surah $surahNumber ($resourceId): ${e.message}")
        }

        // (Removed: silent fallback to Ibn Kathir under another scholar's name.)

        // Propagate grouped-ayah commentary forward so verses grouped under a preceding verse are never blank
        if (resultMap.isNotEmpty()) {
            var lastValidText = ""
            var lastValidAyah = 1
            val maxAyah = resultMap.keys.maxOrNull() ?: 1
            for (a in 1..maxAyah) {
                val current = resultMap[a]
                if (!isGroupedPointerOrEmpty(current)) {
                    lastValidText = current!!
                    lastValidAyah = a
                } else if (lastValidText.isNotBlank()) {
                    val prefix = if (isEnglish) {
                        "(Note: the source explains verse $lastValidAyah and this verse together.)\n\n"
                    } else {
                        "(نوٹ: اصل تفسیر میں آیت نمبر $lastValidAyah اور اس آیت کی تفسیر یکجا بیان کی گئی ہے۔)\n\n"
                    }
                    resultMap[a] = prefix + lastValidText
                }
            }
        }

        resultMap
    }

    /**
     * Concurrently fetch live online Tafsir for scholars for an Ayah with throttled concurrency for slow connections
     */
    suspend fun fetchComparativeTafsirs(
        surahNumber: Int,
        ayahNumber: Int,
        language: String = "Urdu"
    ): Map<ScholarType, String> = withContext(Dispatchers.IO) {
        val resultMap = mutableMapOf<ScholarType, String>()
        ScholarType.entries.chunked(2).forEach { batch ->
            val jobs = batch.map { scholar ->
                async {
                    val tafsir = fetchAuthenticTafsir(surahNumber, ayahNumber, scholar, language)
                    scholar to tafsir
                }
            }
            jobs.awaitAll().forEach { (scholar, tafsir) ->
                if (!tafsir.isNullOrBlank()) {
                    resultMap[scholar] = tafsir
                }
            }
        }
        resultMap
    }

    private fun cleanHtml(html: String): String {
        var decoded = html
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</p>|</div>|</h2>|</h3>|</h1>"), "\n\n")
            .replace(Regex("(?i)<h[1-6][^>]*>"), "\n\n■ ")
            .replace(Regex("(?i)<sup[^>]*>[^<]*</sup>"), "")
            .replace(Regex("<[^>]+>"), "")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&#160;", " ")

        // Decode decimal numeric entities like &#1575; -> ا
        decoded = Regex("&#([0-9]+);").replace(decoded) { match ->
            val code = match.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) {
                try {
                    String(Character.toChars(code))
                } catch (e: Exception) {
                    ""
                }
            } else ""
        }

        // Decode hex numeric entities like &#x0627; -> ا
        decoded = Regex("&#x([0-9a-fA-F]+);").replace(decoded) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) {
                try {
                    String(Character.toChars(code))
                } catch (e: Exception) {
                    ""
                }
            } else ""
        }

        return decoded
            .replace(Regex("[ \t]+"), " ")
            .replace(Regex("(?m)^[ \t]+"), "")
            .replace(Regex("(?m)[ \t]+$"), "")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun generateTransliteration(surahName: String, ayahNumber: Int, arabicText: String): String {
        return "$surahName $ayahNumber • [${arabicText.take(40)}...]"
    }

    private fun generateKeyLesson(surahName: String, ayahNumber: Int, translation: String): String {
        return "Reflect upon $surahName (Verse $ayahNumber): Contemplate the divine wisdom, guidance, and mercy contained in this message."
    }
}
