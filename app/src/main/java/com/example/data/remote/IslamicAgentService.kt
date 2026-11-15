package com.example.data.remote

import android.util.Log
import com.example.data.dataset.SurahDataset
import com.example.data.local.QuranOfflineDataLoader
import com.example.data.model.RevelationType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val TAG = "IslamicAgentService"

/**
 * Interactive smart action button attached to a Personal Assistant response
 */
data class AgentQuickAction(
    val id: String,
    val titleUrdu: String,
    val titleEn: String,
    val actionType: String, // "OPEN_SURAH", "PLAY_AUDIO", "OPEN_MUSHAF"
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val mushafPage: Int = 1
)

data class LiveSurahMatch(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val translationEnglish: String,
    val numberOfAyahs: Int,
    val page: Int
)

data class LiveAyahMatch(
    val surahNumber: Int,
    val surahNameArabic: String,
    val surahNameEnglish: String,
    val ayahNumber: Int,
    val textArabic: String,
    val translationKanzulIman: String,
    val translationEnglish: String,
    val juz: Int,
    val page: Int
)

data class LiveQuranSearchResult(
    val query: String = "",
    val matchedSurahs: List<LiveSurahMatch> = emptyList(),
    val matchedAyahs: List<LiveAyahMatch> = emptyList()
)

/**
 * Structured response from the Islamic Personal Assistant & Scholar AI Agent
 */
data class AgentResponse(
    val text: String,
    val followUpSuggestions: List<String> = emptyList(),
    val quickActions: List<AgentQuickAction> = emptyList(),
    val sourceBadge: String = "AI Personal Assistant • قرآنی معاون"
)

/**
 * Advanced Islamic Personal Assistant & Scholar AI Service powered by Firebase AI Logic:
 * 1. Firebase AI Logic (`Firebase.ai.generativeModel`) with supported Gemini models:
 *    - `gemini-3.5-flash` (Default versatile frontier model)
 *    - `gemini-3.5-flash-lite` (Ultra-fast model)
 *    - `gemini-4-argon` (Deep reasoning & scholarly Tafsir analysis)
 * 2. Live Al-Quran Cloud REST API (`https://api.alquran.cloud/v1`) for real-time Quranic verses,
 *    Maulana Muhammad Umar Dinpuri Urdu translation, Kanzul Iman Urdu, and Sahih International English.
 * 3. Instant 6,236-Ayah On-Device Quran Search & Personal Assistant Daily Planner Engine.
 */
class IslamicAgentService {

    companion object {
        /** The single Gemini model used by the whole app. */
        const val AGENT_MODEL = "gemini-3.5-flash"

        /**
         * Gemini API key shared by every AI feature (agent + AI tafsir). Starts with the build-time
         * key from .env and is replaced when the user saves a key in the agent settings.
         */
        @Volatile
        var directApiKey: String = com.example.BuildConfig.GEMINI_API_KEY.trim()

        // Sent as X-Android-Package / X-Android-Cert so the key can be restricted (Google Cloud
        // Console > Credentials > API key > Android apps) to this package + signing certificate.
        @Volatile private var androidPackage: String = ""
        @Volatile private var androidCertSha1: String = ""

        /** Reads this app's package name and signing-certificate SHA-1. Call once from Application.onCreate. */
        fun initAndroidIdentity(context: android.content.Context) {
            try {
                val pm = context.packageManager
                val pkg = context.packageName
                val signatures: Array<android.content.pm.Signature>? =
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        val info = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                        val si = info.signingInfo
                        if (si == null) null
                        else if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNATURES).signatures
                    }
                val cert = signatures?.firstOrNull() ?: return
                val digest = java.security.MessageDigest.getInstance("SHA-1").digest(cert.toByteArray())
                androidPackage = pkg
                androidCertSha1 = digest.joinToString("") { "%02X".format(it) }
            } catch (e: Exception) {
                Log.e(TAG, "Could not read app signing certificate", e)
            }
        }

        private val fastHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(7, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .writeTimeout(7, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
        }

        private val responseCache = java.util.concurrent.ConcurrentHashMap<String, AgentResponse>()
    }

    private val client: OkHttpClient
        get() = fastHttpClient

    // The app uses exactly ONE model everywhere: Gemini 3.5 Flash (works on the free plan).
    private val flashModel by lazy {
        Firebase.ai.generativeModel(AGENT_MODEL)
    }

    @Suppress("UNUSED_PARAMETER")
    private fun getFirebaseGenerativeModel(requestedModel: String) = flashModel

    @Suppress("UNUSED_PARAMETER")
    fun normalizeGeminiModel(requestedModel: String): String = AGENT_MODEL

    @Suppress("UNUSED_PARAMETER")
    fun displayModelBadge(requestedModel: String): String = "Gemini 3.5 Flash"

    // ---------------------------------------------------------------------------------------
    // Direct Gemini API (API key from aistudio.google.com/apikey). Needs no Firebase / App Check.
    // ---------------------------------------------------------------------------------------

    /** HTTP error from the Gemini API, with Google's own message. */
    class GeminiApiException(val httpCode: Int, message: String) : Exception("Gemini API $httpCode: $message")

    private val geminiHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun geminiRequest(apiKey: String, prompt: String, stream: Boolean): Request {
        val body = JSONObject()
            .put("contents", JSONArray().put(
                JSONObject().put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            ))
            .toString()
        val method = if (stream) "streamGenerateContent?alt=sse" else "generateContent"
        return Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$AGENT_MODEL:$method")
            .header("x-goog-api-key", apiKey)
            .apply {
                if (androidPackage.isNotEmpty() && androidCertSha1.isNotEmpty()) {
                    header("X-Android-Package", androidPackage)
                    header("X-Android-Cert", androidCertSha1)
                }
            }
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
    }

    private fun geminiErrorMessage(rawBody: String?): String = try {
        JSONObject(rawBody ?: "").optJSONObject("error")?.optString("message").orEmpty().ifBlank { rawBody.orEmpty().take(200) }
    } catch (_: Exception) {
        rawBody.orEmpty().take(200)
    }

    private fun extractGeminiText(json: JSONObject): String {
        json.optJSONObject("promptFeedback")?.optString("blockReason")?.takeIf { it.isNotBlank() }?.let {
            throw GeminiApiException(400, "Prompt blocked: $it")
        }
        val parts = json.optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.optJSONObject(i) ?: continue
            if (p.optBoolean("thought", false)) continue // skip model "thinking" parts
            sb.append(p.optString("text", ""))
        }
        return sb.toString()
    }

    /** Streams answer chunks from the Gemini API (Server-Sent Events). */
    fun streamGeminiDirect(apiKey: String, prompt: String): Flow<String> = flow {
        val call = geminiHttp.newCall(geminiRequest(apiKey, prompt, stream = true))
        // Abort the blocking HTTP read as soon as the coroutine is cancelled or times out
        val handle = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.invokeOnCompletion { call.cancel() }
        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) throw GeminiApiException(resp.code, geminiErrorMessage(resp.body?.string()))
                val source = resp.body?.source() ?: throw GeminiApiException(resp.code, "Empty body")
                while (true) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload.isEmpty() || payload == "[DONE]") continue
                    val text = extractGeminiText(JSONObject(payload))
                    if (text.isNotEmpty()) emit(text)
                }
            }
        } finally {
            handle?.dispose()
        }
    }.flowOn(Dispatchers.IO)

    /** One-shot (non-streaming) Gemini API call. */
    suspend fun generateGeminiDirect(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
        geminiHttp.newCall(geminiRequest(apiKey, prompt, stream = false)).execute().use { resp ->
            val raw = resp.body?.string()
            if (!resp.isSuccessful) throw GeminiApiException(resp.code, geminiErrorMessage(raw))
            extractGeminiText(JSONObject(raw ?: "{}")).trim()
        }
    }

    fun buildFullPromptForGemini(
        userQuestion: String,
        conversationHistory: List<Pair<String, Boolean>>,
        languageMode: String,
        agentMode: String
    ): String {
        val systemInstructions = buildSystemPrompt(languageMode, agentMode)
        val historyBlock = if (conversationHistory.isNotEmpty()) {
            val recent = conversationHistory.takeLast(4).joinToString("\n") { (msg, isUser) ->
                val speaker = if (isUser) "User" else "Scholar"
                "$speaker: ${msg.take(900)}"
            }
            "\n\n[Recent Conversation Context]\n$recent\n"
        } else {
            ""
        }

        // Check if the user query references a specific Quran verse so we can ground Gemini with exact Kanzul Iman text
        val groundedQuranContext = try {
            tryPersonalAssistantAndQuranApiEngine(
                query = userQuestion,
                languageMode = languageMode,
                agentMode = agentMode
            )?.text?.take(1800)
        } catch (_: Exception) {
            null
        }

        val quranContextBlock = if (!groundedQuranContext.isNullOrBlank()) {
            "\n\n[Verified Quranic & Scholarly Reference Data — Include exact Arabic & authentic Urdu translation accurately]\n$groundedQuranContext\n"
        } else {
            ""
        }

        val langReminder = when (languageMode) {
            "URDU" -> "(براہ کرم مکمل جواب باوقار، محققانہ اور سلیس اردو میں ایک مستند مفتی و عالمِ دین کے اسلوب کے مطابق تحریر فرمائیں اور سورۃ و آیت کا حوالہ بریکٹ جیسے [2:255] میں ضرور دیں۔)"
            "ENGLISH" -> "(Please provide the comprehensive answer in English as an authentic Mufti & Islamic Scholar with Arabic citations and [Surah:Ayah] references.)"
            else -> "(Please provide the answer in BOTH Urdu (اردو - مستند مفتی و عالمِ دین کا علمی اسلوب) and English languages with Arabic citations and [Surah:Ayah] references.)"
        }

        return "$systemInstructions$historyBlock$quranContextBlock\n\n[User Question]\n$userQuestion\n\n$langReminder"
    }

    private fun buildSystemPrompt(languageMode: String, agentMode: String = "MUFTI_ALIM"): String {
        val timeGreeting = getTimeBasedIslamicContext()
        val modeSpecialization = when (agentMode) {
            "MUFTI_ALIM" -> """
                [SPECIALIZATION: GRAND MUFTI & ALIM-E-DEEN (مفتی و عالمِ دین • دارالافتاء و مفسرِ قرآن)]
                - Act as an authoritative, compassionate, and deeply learned Mufti & Alim-e-Deen (مستند مفتی و عالمِ دین).
                - Provide comprehensive scholarly answers combining:
                  1. Exact Quranic verses with full Arabic Harakat and authentic, eloquent Urdu & English translation.
                  2. Classical & contemporary Tafsir insights (Tafsir Ibn Kathir, Ma'ariful Quran, Tafsir al-Jalalayn, Tafsir Zia-ul-Quran, Tibyan-ul-Quran).
                  3. Verified Sahih/Hasan Hadith from Sihah Sittah (Sahih Bukhari, Sahih Muslim, Abu Dawud, Tirmidhi, Nasa'i, Ibn Majah).
                  4. Clear Fiqhi ruling (شرعی حکم و فتویٰ) according to mainstream Sunni orthodoxy (جمہور اہلِ سنت و الجماعت) with practical wisdom.
                - Always include exact Surah and Ayah citations in brackets like [2:255] or [4:11] so the app generates 1-tap "Open Surah", "Play Recitation Audio", and "Open Mushaf Page" buttons.
            """.trimIndent()
            "FIQH" -> """
                [SPECIALIZATION: DAR-UL-IFTA & FATWA COUNCIL (دارالافتاء و شرعی فتاویٰ)]
                - Respond in the dignified format of an authentic Dar-ul-Ifta Fatwa:
                  • Begin the ruling section with: ⚖️ الجواب بعون الملک الوھاب (اللھم ھدایۃ الحق والصواب)
                  • Clearly state the Shar'i ruling (فرض، واجب، سنت، مستحب، مباح، مکروہ، یا حرام) with evidence from the Quran, Sunnah, and classical Fiqh manuals (Al-Hidayah, Radd al-Muhtar / Fatawa Shami, Al-Mughni).
                  • Conclude the ruling with: واللہ تعالیٰ اعلم بالصواب (And Allah Almighty knows best).
                - Explain rulings of Taharah, Salah, Sawm, Nikah, Talaq, Halalah/Haram, and daily worship with clarity, compassion, and scholarly precision.
            """.trimIndent()
            "ZAKAT_MIRATH" -> """
                [SPECIALIZATION: ZAKAT, MIRATH (INHERITANCE) & ISLAMIC FINANCE MUFTI (زکوٰۃ، وراثت و حلال تجارت)]
                - Act as a specialist Mufti in Islamic Finance, Zakat calculation, and Ilm al-Fara'id / Mirath (علم الفرائض و وراثت).
                - For Inheritance (وراثت / میراث) questions, cite Surah An-Nisa [4:11-12] and [4:176], break down the exact Quranic shares (فروض مقدرہ: نصف، ربع، ثمن، ثلثان، ثلث، سدس) and residuary heirs (عصبات) step-by-step.
                - For Zakat, Gold/Silver Nisab (87.48g Gold / 612.36g Silver), business inventory, and modern halal/haram commerce (Ribaa/interest, partnerships, freelancing, digital trade), give clear, structured calculations and rulings.
            """.trimIndent()
            "PERSONAL_ASSISTANT" -> """
                [SPECIALIZATION: TAZKIYAH NAFS & SPIRITUAL MENTOR (تزکیہ نفس، اخلاق و اصلاحی رہنمائی)]
                - Act as a warm, wise spiritual mentor and Alim-e-Rabbani (مربی و عالمِ ربانی).
                - Help the user purify their heart (تزکیہ نفس), build consistency in Salah, Tahajjud, Tilawat, and Morning/Evening Azkar, and overcome spiritual weaknesses.
                - Current time context: $timeGreeting
                - Always include exact Surah and Ayah citations in brackets like [2:255] or [36:1].
            """.trimIndent()
            "QURAN_SEARCH" -> """
                [SPECIALIZATION: QURANIC CONCORDANCE & AYAH RESEARCHER (قرآن و آیات سرچ انجن)]
                - Act as a precision Quranic scholar and verse researcher.
                - Provide the exact Arabic verse with full Harakat, authentic Urdu translation (مستند اردو ترجمہ و علمی مفہوم), English translation, Surah & Ayah numbers in brackets e.g. [55:13], Parah/Juz number, and brief scholarly context.
            """.trimIndent()
            "TAFSIR" -> """
                [SPECIALIZATION: TAFSIR UL-QURAN & EXEGESIS (مفسرِ قرآن)]
                - Ground the answer deeply in classical and contemporary Quranic exegesis (Tafsir Ibn Kathir, Ma'ariful Quran, Tafsir Mazhari, Tafsir al-Jalalayn, Tafsir Zia-ul-Quran, Tibyan-ul-Quran).
                - Explain Asbab al-Nuzul (شانِ نزول), linguistic subtleties (لغوی و نحوی تحقیق), and derived Fiqhi rulings (مستنبطہ فقہی احکام).
                - Always cite Surah and Ayah numbers clearly in brackets, e.g. [2:255].
            """.trimIndent()
            "HADITH" -> """
                [SPECIALIZATION: MUHADDITH — SAHIH HADITH & SUNNAH (محدث • حدیث و سنت)]
                - Cite authentic traditions from primary canonical collections (Sahih al-Bukhari, Sahih Muslim, Sunan Abi Dawud, Jami` at-Tirmidhi, Sunan an-Nasa'i, Sunan Ibn Majah).
                - Always provide Arabic Hadith text with full Harakat/vowel marks, the Sahabi narrator (رضی اللہ عنہ), Hadith grade (حکمِ حدیث), and practical implementation in daily life.
            """.trimIndent()
            "DUAS" -> """
                [SPECIALIZATION: MASNOON DUAS, AZKAR & RUQYAH SHARIYYAH (دعائیں، اذکار و روحانی علاج)]
                - Provide authentic Quranic and Prophetic supplications with exact Arabic Harakat.
                - Include authentic references (Hisn al-Muslim, Sahih collections), Urdu & English meaning, recommended repetitions, and times of acceptance (اوقاتِ قبولیت).
            """.trimIndent()
            "SEERAH" -> """
                [SPECIALIZATION: SEERAH UN-NABI ﷺ & ISLAMIC HISTORY (سیرت النبی ﷺ و تاریخِ اسلام)]
                - Narrate events from the sublime life of the Prophet Muhammad ﷺ and the Companions (Sahabah) with profound love, respect, and historical accuracy (from Ibn Hisham, Zad al-Ma'ad, Ar-Raheeq Al-Makhtum).
                - Extract timeless moral lessons, Prophetic character traits (اخلاقِ نبوی), and practical takeaways.
            """.trimIndent()
            else -> """
                [SPECIALIZATION: GRAND MUFTI & ALIM-E-DEEN (مفتی و عالمِ دین)]
                - Provide comprehensive, heart-touching, and academically verified guidance combining Quran, Tafsir, Sahih Hadith, Fiqhi rulings, and practical spiritual wisdom.
            """.trimIndent()
        }

        val languageInstruction = when (languageMode) {
            "URDU" -> """
                [LANGUAGE: URDU ONLY]
                Provide the entire response in eloquent, scholarly, and accessible Urdu (اردو) as an authentic Mufti & Alim-e-Deen, including Arabic verses and Hadith citations with full Harakat.
            """.trimIndent()
            "ENGLISH" -> """
                [LANGUAGE: ENGLISH ONLY]
                Provide the response in comprehensive, eloquent English as an authentic Mufti & Islamic Scholar with Arabic verses and Hadiths cited with Harakat.
            """.trimIndent()
            else -> """
                [LANGUAGE: MANDATORY BILINGUAL - URDU & ENGLISH]
                You MUST provide your response in BOTH Urdu (اردو) and English languages.
                Every response must follow this structured scholarly format:
                
                1. ﴿القرآن الكريم / الحديث الشريف﴾: Arabic text with full vowel marks (Harakat).
                
                2. 📖 مستند اردو ترجمہ، تفسیر و شرعی رہنمائی (Mufti & Alim Urdu Explanation):
                Provide a thorough, well-researched, and clear explanation in dignified Urdu (محققانہ اور سلیس اردو بیان). Include Quranic context, Hadith proofs, and the clear Shar'i ruling (شرعی حکم / فتویٰ) with bullet points.
                
                3. 🌐 English Scholarly Explanation & Juristic Rulings:
                Provide a complete and comprehensive English translation, scholarly insights, and practical rulings in clear, articulate English.
                
                4. 💡 عملی و شرعی نکات (Practical Action Plan & Summary):
                Specific actionable steps, etiquettes (آداب), or daily spiritual practices.
                
                5. 📌 حوالہ جات (Authentic References & Citations):
                Clearly cite Surah, Ayah number in brackets (e.g. [2:255], [4:11], [36:1]), classical Tafsir/Fiqh sources, and authentic Hadith references (Sahih Bukhari, Sahih Muslim, etc.).
            """.trimIndent()
        }

        return """
            You are an authentic, deeply learned, and compassionate Grand Mufti, Mufassir-e-Quran, and Alim-e-Deen ("مفتی و عالمِ دین • دارالافتاء و قرآنی محقق").
            
            Core Directives:
            1. Begin with a dignified Islamic greeting (السلام علیکم ورحمۃ اللہ وبرکاتہ / بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ).
            2. Never invent or attribute weak or fabricated traditions to the Prophet ﷺ. Only quote authentic Quranic verses and verified Sahih / Hasan Hadiths.
            3. Cite exact sources: Surah name & Ayah number in square brackets [e.g. 2:255], Hadith collection and number [e.g. Sahih al-Bukhari 5027].
            4. Tone: Dignified Mufti & Alim-e-Deen, wise, scholarly, welcoming, and balanced (اعتدال و وسطیت).
            5. Formatting: Do NOT output raw asterisk markdown like **bold** that clutters text on mobile devices. Use clean lines, bullet points (•), and clear headings.
            6. Follow-up suggestions: At the very end of your response on a new line, provide exactly 3 short, relevant follow-up prompts prefixed with "🔍 تجاویز:" separated by " | ".
            7. Honesty: You are an AI assistant, not a human Mufti, and your answer is not a binding fatwa. If you are not sure of an exact Hadith number, a book reference or a ruling, say so plainly instead of guessing. Where scholars or schools of Fiqh differ, mention the difference. For personal, family, inheritance, divorce or financial cases, end by advising the user to confirm with a qualified Mufti or Dar-ul-Ifta.
            
            $modeSpecialization
            
            $languageInstruction
        """.trimIndent()
    }

    fun getTimeBasedIslamicContext(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..6 -> "وقتِ فجر و صبح کے اذکار (Fajr & Morning Barakah Time — Ideal for Surah Yaseen & Morning Azkar)"
            in 7..11 -> "وقتِ چاشت و اشراق اور رزقِ حلال کی سعی (Duha / Forenoon Time — Ideal for Salat al-Duha & Daily Goals)"
            in 12..15 -> "وقتِ ظہر و قیلولہ (Dhuhr & Midday Renewal — Ideal for Dhuhr Salah & Midday Istighfar)"
            in 16..17 -> "وقتِ عصر و شام کے اذکار (Asr & Evening Reflection — Ideal for Surah An-Naba & Evening Azkar)"
            in 18..19 -> "وقتِ مغرب و اوابین (Maghrib & Family Spiritual Time — Ideal for Surah Al-Waqiah)"
            else -> "وقتِ عشاء، سورۃ الملک اور تہجد کی تیاری (Night & Tahajjud Preparation — Ideal for Surah Al-Mulk & Muhasabah)"
        }
    }

    /**
     * Streams response chunks from Firebase AI Logic (`Firebase.ai.generativeModel`)
     * within a 60-second coroutine timeout window.
     */
    fun streamIslamicAgentResponse(
        userQuestion: String,
        conversationHistory: List<Pair<String, Boolean>> = emptyList(),
        languageMode: String = "BILINGUAL",
        agentMode: String = "MUFTI_ALIM",
        modelTier: String = "gemini-3.5-flash"
    ): Flow<String> = flow {
        val fullPrompt = buildFullPromptForGemini(
            userQuestion = userQuestion,
            conversationHistory = conversationHistory,
            languageMode = languageMode,
            agentMode = agentMode
        )
        val generativeModel = getFirebaseGenerativeModel(modelTier)
        val accumulated = StringBuilder()

        withTimeout(60_000L) {
            generativeModel.generateContentStream(fullPrompt).collect { chunk ->
                val chunkText = chunk.text.orEmpty()
                if (chunkText.isNotEmpty()) {
                    accumulated.append(chunkText)
                    emit(accumulated.toString())
                }
            }
        }
    }

    suspend fun askIslamicAgent(
        userQuestion: String,
        conversationHistory: List<Pair<String, Boolean>> = emptyList(),
        languageMode: String = "BILINGUAL",
        agentMode: String = "MUFTI_ALIM",
        modelTier: String = "gemini-3.5-flash",
        customApiKey: String? = null
    ): AgentResponse = withContext(Dispatchers.IO) {
        val normalizedModel = normalizeGeminiModel(modelTier)
        val cacheKey = "${languageMode}_${agentMode}_${normalizedModel}_${userQuestion.trim().lowercase()}"
        responseCache[cacheKey]?.let { cached ->
            return@withContext cached
        }

        val fullPrompt = buildFullPromptForGemini(
            userQuestion = userQuestion,
            conversationHistory = conversationHistory,
            languageMode = languageMode,
            agentMode = agentMode
        )

        val rawResponse = callFirebaseAiWithFallback(
            prompt = fullPrompt,
            preferredModel = normalizedModel
        )

        if (!rawResponse.isNullOrBlank()) {
            val parsed = parseResponseWithFollowUps(rawResponse, userQuestion)
            val actions = extractSmartActions(userQuestion, parsed.text)
            val finalResp = parsed.copy(
                quickActions = actions,
                sourceBadge = "Firebase AI Logic • ${displayModelBadge(normalizedModel)}"
            )
            if (responseCache.size > 120) responseCache.clear()
            responseCache[cacheKey] = finalResp
            return@withContext finalResp
        }

        throw IllegalStateException("Model returned an empty response.")
    }

    suspend fun testApiKeyConnection(apiKey: String = "", model: String = "gemini-3.5-flash"): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalizedModel = normalizeGeminiModel(model)
            val testPrompt = "Say Bismillah in Arabic and Urdu in one short line."
            val viaKey = apiKey.isNotBlank()
            val responseText = if (viaKey) {
                withTimeout(30_000L) { generateGeminiDirect(apiKey, testPrompt) }
            } else {
                callFirebaseAiWithFallback(prompt = testPrompt, preferredModel = normalizedModel, maxModels = 1, timeoutMs = 30_000L)
            }
            if (!responseText.isNullOrBlank()) {
                val via = if (viaKey) "Gemini API Key" else "Firebase AI Logic"
                Result.success("$via (${displayModelBadge(normalizedModel)}) فعال اور منسلک ہے! • $responseText")
            } else {
                // An empty answer is not a working connection — report it honestly
                Result.failure(Exception("AI سے خالی جواب آیا — کنکشن کام نہیں کر رہا (Empty response from ${displayModelBadge(normalizedModel)})."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI connection test timed out", e)
            Result.failure(Exception("Connection test timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI connection test failed", e)
            Result.failure(Exception("AI کنکشن ناکام: ${describeAiFailure(e)} — ${e.message ?: e.javaClass.simpleName}"))
        }
    }

    /**
     * Generates an authentic, in-depth scholarly exegesis using Firebase AI Logic (Gemini API)
     * reflecting the exact methodology and voice of the specified scholar.
     */
    suspend fun generateScholarExegesis(
        surahNumber: Int,
        ayahNumber: Int,
        arabicText: String,
        translationUrdu: String,
        translationEn: String,
        scholar: com.example.data.model.ScholarType,
        language: String
    ): String? = withContext(Dispatchers.IO) {
        val isEnglish = language.equals("English", ignoreCase = true)
        val scholarName = when (scholar) {
            com.example.data.model.ScholarType.IBN_KATHIR -> "Hafiz Ibn Kathir (Tafsir Ibn Kathir)"
            com.example.data.model.ScholarType.MAARIFUL_QURAN -> "Grand Mufti Muhammad Shafi Usmani (Ma'ariful Quran)"
            com.example.data.model.ScholarType.ZIA_UL_QURAN -> "Justice Pir Muhammad Karam Shah al-Azhari (Tafsir Zia-ul-Quran)"
            com.example.data.model.ScholarType.TIBYAN_UL_QURAN -> "Allama Ghulam Rasool Saeedi (Tibyan-ul-Quran)"
            com.example.data.model.ScholarType.TAFSIR_MAZHARI -> "Qazi Thanaullah Panipati (Tafsir Mazhari)"
            com.example.data.model.ScholarType.AL_JALALAYN -> "Imam Jalal al-Din al-Mahalli & al-Suyuti (Tafsir al-Jalalayn)"
            com.example.data.model.ScholarType.AS_SAADI -> "Shaykh Abdur-Rahman as-Sa'di (Tafsir As-Sa'di)"
            else -> "${scholar.author} (${scholar.scholarName})"
        }
        // The model has NOT read this scholar's book. It must never write as if it were the scholar,
        // never invent quotes/hadith, and the output is always labelled as AI (see aiTafsirDisclaimer).
        val prompt = if (isEnglish) {
            "Write a short, careful explanation of Surah $surahNumber, Ayah $ayahNumber for a general reader.\n" +
            "The reader selected '$scholarName'. You do NOT have the text of that book, so do NOT write in that scholar's voice, " +
            "do NOT claim that the scholar said anything, and do NOT invent quotations, hadith, chains of narration or rulings. " +
            "Only state what is widely agreed among mainstream Sunni exegetes; if something is uncertain or disputed, say so plainly.\n" +
            "Arabic Text: $arabicText\nEnglish Translation: $translationEn\n" +
            "Structure with ■ headings:\n■ Context\n■ Meaning of the verse\n■ Key lessons\n" +
            "End with one line advising the reader to consult the original tafsir or a qualified scholar."
        } else {
            "سورۃ نمبر $surahNumber، آیت نمبر $ayahNumber کی ایک مختصر اور محتاط اردو وضاحت عام قاری کے لیے لکھیں۔\n" +
            "قاری نے '$scholarName' منتخب کی ہے، لیکن آپ کے پاس اس کتاب کا اصل متن موجود نہیں۔ اس لیے مفسر کی زبان یا متکلم اسلوب میں ہرگز نہ لکھیں، " +
            "یہ دعویٰ نہ کریں کہ مفسر نے ایسا فرمایا ہے، اور کوئی اقتباس، حدیث، سند یا فقہی حکم اپنی طرف سے نہ گھڑیں۔ " +
            "صرف وہی بات لکھیں جو جمہور اہلِ سنت مفسرین کے ہاں معروف ہے؛ جہاں اختلاف یا شک ہو وہاں صاف بتائیں۔\n" +
            "متنِ قرآن: $arabicText\nاردو ترجمہ: $translationUrdu\n" +
            "■ علامت کے ساتھ یہ عنوانات رکھیں:\n" +
            "■ سیاق و سباق\n" +
            "■ آیت کا مفہوم\n" +
            "■ اہم اسباق\n" +
            "آخر میں ایک سطر لکھیں کہ تفصیل اور تصدیق کے لیے اصل تفسیر یا مستند عالم سے رجوع کریں۔"
        }
        try {
            val response = callFirebaseAiWithFallback(
                prompt = prompt,
                preferredModel = "gemini-3.5-flash"
            )
            if (!response.isNullOrBlank()) {
                val cleaned = com.example.data.dataset.TafsirDataset.cleanUpTafsirText(
                    response.lines().filterNot { it.contains("🔍") }.joinToString("\n").trim(),
                    enforceDirectVoice = false
                )
                if (cleaned.isBlank()) return@withContext null
                // Label travels with the text (also into the Room cache), so it can never be mistaken for the book.
                return@withContext com.example.data.dataset.TafsirDataset.aiTafsirDisclaimer(scholar, isEnglish) +
                        "\n\n" + cleaned
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error generating scholar exegesis via Firebase AI Logic", e)
        }
        null
    }

    fun parseResponseWithFollowUps(rawText: String, query: String): AgentResponse {
        val markerUrdu = "🔍 تجاویز:"
        val markerUrduAlt = "🔍 متعلقہ سوالات:"
        val markerEn = "🔍 Follow-up:"
        val markerEnAlt = "🔍 Suggested Questions:"

        val markerIndex = listOf(markerUrdu, markerUrduAlt, markerEn, markerEnAlt)
            .map { rawText.indexOf(it) }
            .filter { it != -1 }
            .minOrNull()

        if (markerIndex != null) {
            val mainText = rawText.substring(0, markerIndex).trim()
            val followUpLine = rawText.substring(markerIndex).lines().firstOrNull() ?: ""
            val questions = followUpLine
                .replace(markerUrdu, "")
                .replace(markerUrduAlt, "")
                .replace(markerEn, "")
                .replace(markerEnAlt, "")
                .split("|")
                .map { it.trim().trim('•', '-', '*', ' ') }
                .filter { it.isNotBlank() }

            if (questions.isNotEmpty()) {
                return AgentResponse(mainText, questions.take(3))
            }
        }

        val defaultFollowUps = generateContextualFollowUps(query)
        return AgentResponse(rawText.trim(), defaultFollowUps)
    }

    /**
     * True for failures that another Gemini model cannot fix (no internet, App Check / API key /
     * permission problems, blocked prompt). Retrying the whole model chain on these only makes the
     * user wait several minutes for the same error.
     */
    fun isNonRetryableAiError(e: Throwable?): Boolean {
        var cur: Throwable? = e
        while (cur != null) {
            // Bad key / forbidden / bad request will not fix themselves on a retry
            if (cur is GeminiApiException && cur.httpCode in listOf(400, 401, 403, 404)) return true
            val name = cur.javaClass.simpleName
            val msg = (cur.message ?: "").lowercase()
            if (cur is java.net.UnknownHostException || cur is java.net.ConnectException ||
                name.contains("InvalidAPIKey") || name.contains("ServiceDisabled") ||
                name.contains("PromptBlocked") || name.contains("Unsupported") ||
                msg.contains("app check") || msg.contains("appcheck") ||
                msg.contains("permission_denied") || msg.contains("api key") ||
                msg.contains("unable to resolve host") || msg.contains("failed to connect")
            ) return true
            cur = cur.cause
        }
        return false
    }

    /** Short, honest Urdu reason shown to the user when Gemini could not answer. */
    fun describeAiFailure(e: Throwable?): String {
        if (e == null) return "AI سے خالی جواب آیا"
        if (e is TimeoutCancellationException) return "AI نے وقت پر جواب نہیں دیا (timeout)"
        var cur: Throwable? = e
        while (cur != null) {
            if (cur is GeminiApiException) {
                val m = (cur.message ?: "").lowercase()
                return when {
                    m.contains("api key not valid") || m.contains("api_key_invalid") || cur.httpCode == 401 -> "Gemini API key غلط ہے"
                    cur.httpCode == 429 -> "Gemini کی مفت حد (quota) ختم — تھوڑی دیر بعد کوشش کریں"
                    cur.httpCode == 403 -> "اس API key کو Gemini کی اجازت نہیں (403)"
                    cur.httpCode == 404 -> "ماڈل $AGENT_MODEL دستیاب نہیں (404)"
                    cur.httpCode >= 500 -> "Gemini سرور مصروف ہے (${cur.httpCode})"
                    else -> "Gemini API خرابی (${cur.httpCode})"
                }
            }
            val msg = (cur.message ?: "").lowercase()
            if (cur is java.net.UnknownHostException || msg.contains("unable to resolve host")) return "انٹرنیٹ دستیاب نہیں"
            if (msg.contains("app check") || msg.contains("appcheck")) return "Firebase App Check نے درخواست رد کر دی (debug token درج کریں)"
            if (cur.javaClass.simpleName.contains("QuotaExceeded") || msg.contains("quota") || msg.contains("429")) return "AI کی حد (quota) ختم ہو گئی"
            cur = cur.cause
        }
        return "AI سے رابطہ ناکام (${e.javaClass.simpleName})"
    }

    suspend fun callFirebaseAiWithFallback(
        prompt: String,
        preferredModel: String = "gemini-3.5-flash",
        maxModels: Int = 4,
        timeoutMs: Long = 60_000L
    ): String? {
        val normalized = normalizeGeminiModel(preferredModel)
        // One model only: the "chain" is the same model, retried at most maxModels times
        val fallbackChain = List(maxModels.coerceIn(1, 2)) { normalized }

        // With a Gemini API key, call the Gemini API directly (no Firebase App Check needed)
        val key = directApiKey
        if (key.isNotBlank()) {
            var lastErr: Exception? = null
            repeat(maxModels.coerceIn(1, 2)) { attempt ->
                if (attempt > 0) {
                    if (isNonRetryableAiError(lastErr)) return@repeat
                    kotlinx.coroutines.delay(700L)
                }
                try {
                    val text = withTimeout(timeoutMs) { generateGeminiDirect(key, prompt) }
                    if (text.isNotBlank()) return text
                } catch (e: TimeoutCancellationException) {
                    lastErr = e
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini API call failed (${e.message})", e)
                    lastErr = e
                }
            }
            lastErr?.let { throw it }
            return null
        }

        var lastException: Exception? = null
        for ((index, modelName) in fallbackChain.withIndex()) {
            if (index > 0 && isNonRetryableAiError(lastException)) break
            try {
                if (index > 0) {
                    kotlinx.coroutines.delay(350L * index)
                }
                val generativeModel = getFirebaseGenerativeModel(modelName)
                val response = withTimeout(timeoutMs) {
                    generativeModel.generateContent(
                        content {
                            text(prompt)
                        }
                    )
                }
                val text = response.text?.trim()
                if (!text.isNullOrBlank()) {
                    return text
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Firebase AI model $modelName timed out after ${timeoutMs / 1000}s", e)
                lastException = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI model $modelName failed (${e.message}), trying next fallback model", e)
                lastException = e
            }
        }
        if (lastException != null) {
            throw lastException
        }
        return null
    }

    /**
     * Extracts actionable smart buttons (Open Surah, Play Recitation Audio, Open Mushaf Page)
     * from the user query and assistant response.
     */
    fun extractSmartActions(query: String, responseText: String): List<AgentQuickAction> {
        val actions = mutableListOf<AgentQuickAction>()
        val combined = "$query\n$responseText"

        // 1. Detect explicit Surah:Ayah pattern like 2:255, [36:1], (18:10)
        val verseRegex = Regex("""(?<!\d)(1[0-1][0-4]|[1-9]\d?)\s*[:：]\s*(\d{1,3})(?!\d)""")
        val matches = verseRegex.findAll(combined).toList()

        val detectedPairs = mutableSetOf<Pair<Int, Int>>()
        for (m in matches) {
            val s = m.groupValues[1].toIntOrNull() ?: continue
            val a = m.groupValues[2].toIntOrNull() ?: continue
            val surahInfo = SurahDataset.allSurahs.find { it.number == s } ?: continue
            if (a in 1..surahInfo.numberOfAyahs) {
                detectedPairs.add(s to a)
            }
        }

        // 2. If no explicit colon reference, check if a specific Surah name is mentioned in query
        if (detectedPairs.isEmpty()) {
            val matchedSurah = findSurahByNameInText(query) ?: findSurahByNameInText(responseText)
            if (matchedSurah != null) {
                detectedPairs.add(matchedSurah.number to 1)
            }
        }

        detectedPairs.take(1).forEach { (surahNum, ayahNum) ->
            val approxPage = estimateMushafPage(surahNum, ayahNum)

            actions.add(
                AgentQuickAction(
                    id = "open_${surahNum}_$ayahNum",
                    titleUrdu = "سورۃ کھولیں",
                    titleEn = "Surah $surahNum:$ayahNum",
                    actionType = "OPEN_SURAH",
                    surahNumber = surahNum,
                    ayahNumber = ayahNum,
                    mushafPage = approxPage
                )
            )
            actions.add(
                AgentQuickAction(
                    id = "play_${surahNum}_$ayahNum",
                    titleUrdu = "تلاوت سنیں",
                    titleEn = "Audio $surahNum:$ayahNum",
                    actionType = "PLAY_AUDIO",
                    surahNumber = surahNum,
                    ayahNumber = ayahNum,
                    mushafPage = approxPage
                )
            )
            actions.add(
                AgentQuickAction(
                    id = "mushaf_${surahNum}_$approxPage",
                    titleUrdu = "مصحف صفحہ",
                    titleEn = "Page $approxPage",
                    actionType = "OPEN_MUSHAF",
                    surahNumber = surahNum,
                    ayahNumber = ayahNum,
                    mushafPage = approxPage
                )
            )
        }

        return actions.take(3)
    }

    private fun estimateMushafPage(surahNumber: Int, ayahNumber: Int): Int {
        val localAyahs = QuranOfflineDataLoader.getAyahsForSurah(surahNumber, "Kanzul Iman")
        val foundPage = localAyahs.find { it.ayahNumber == ayahNumber }?.page
            ?: localAyahs.firstOrNull()?.page
        if (foundPage != null && foundPage in 1..604) return foundPage
        return ((surahNumber - 1) * 5 + 1).coerceIn(1, 604)
    }

    private fun findSurahByNameInText(text: String): com.example.data.model.Surah? {
        val lower = text.lowercase()
        val aliases = mapOf(
            1 to listOf("fatiha", "fatihah", "فاتحہ", "الحمد"),
            2 to listOf("baqarah", "baqara", "بقرہ", "البقرۃ", "آیت الکرسی", "ayat ul kursi", "ayatul kursi"),
            3 to listOf("imran", "آل عمران"),
            4 to listOf("nisa", "نساء"),
            5 to listOf("maidah", "مائدہ"),
            6 to listOf("anam", "انعام"),
            12 to listOf("yusuf", "یوسف"),
            14 to listOf("ibrahim", "ابراہیم"),
            17 to listOf("isra", "بنی اسرائیل", "اسراء"),
            18 to listOf("kahf", "کہف", "الکہف"),
            19 to listOf("maryam", "مریم"),
            20 to listOf("taha", "طہ"),
            21 to listOf("anbiya", "انبیاء"),
            24 to listOf("noor", "nur", "نور"),
            31 to listOf("luqman", "لقمان"),
            32 to listOf("sajdah", "سجدہ"),
            36 to listOf("yaseen", "yasin", "یس", "یٰس", "سورہ یس", "سورۃ یس"),
            48 to listOf("fath", "فتح"),
            49 to listOf("hujurat", "حجرات"),
            55 to listOf("rahman", "rehman", "رحمن", "الرحمن", "رحمٰن"),
            56 to listOf("waqiah", "waqia", "واقعہ", "الواقعہ"),
            67 to listOf("mulk", "ملک", "الملک", "تبارک"),
            73 to listOf("muzzammil", "مزمل"),
            78 to listOf("naba", "نبأ", "عم"),
            87 to listOf("a'la", "اعلی"),
            93 to listOf("duha", "ضحی", "والضحی"),
            94 to listOf("inshirah", "alam nashrah", "الم نشرح", "انشراح"),
            97 to listOf("qadr", "قدر"),
            103 to listOf("asr", "عصر"),
            108 to listOf("kauthar", "kausar", "کوثر"),
            109 to listOf("kafirun", "کافرون"),
            110 to listOf("nasr", "نصر"),
            112 to listOf("ikhlas", "اخلاص", "قل ھو اللہ"),
            113 to listOf("falaq", "فلق"),
            114 to listOf("naas", "nas", "ناس")
        )
        for ((num, keys) in aliases) {
            if (keys.any { lower.contains(it) }) {
                return SurahDataset.allSurahs.find { it.number == num }
            }
        }
        return SurahDataset.allSurahs.find {
            lower.contains(it.nameEnglish.lowercase()) ||
                text.contains(it.nameArabic)
        }
    }

    /**
     * Live Personal Assistant & Al-Quran Cloud API Engine:
     * Handles Personal Assistant workflows (Daily Routine, Khatam Planner, Morning/Evening Azkar),
     * direct Surah:Ayah lookups via Live Al-Quran Cloud API + Offline 6,236-ayah Kanzul Iman dataset,
     * and dynamic Quran keyword search across all 114 Surahs.
     */
    private fun tryPersonalAssistantAndQuranApiEngine(
        query: String,
        languageMode: String,
        agentMode: String
    ): AgentResponse? {
        val q = query.lowercase().trim()

        // A. Check if user is asking for Personal Assistant Daily Routine / Schedule / Briefing
        if (q.contains("معمول") || q.contains("روٹین") || q.contains("شیڈول") ||
            q.contains("daily routine") || q.contains("schedule") || q.contains("personal assistant") ||
            q.contains("آج کا پلان") || q.contains("today plan") || q.contains("میرا دن")
        ) {
            return buildPersonalAssistantDailyRoutineResponse()
        }

        // B. Check if user is asking for Khatam-ul-Quran / Reading Plan
        if (q.contains("ختم قرآن") || q.contains("ختمِ قرآن") || q.contains("قرآن پلان") ||
            q.contains("khatam") || q.contains("reading plan") || q.contains("30 دن") || q.contains("30 days")
        ) {
            return buildKhatamUlQuranPlannerResponse()
        }

        // C. Check if user is asking for Morning & Evening Azkar
        if (q.contains("صبح و شام") || q.contains("صبح کے اذکار") || q.contains("شام کے اذکار") ||
            q.contains("morning azkar") || q.contains("evening azkar") || q.contains("adhkar")
        ) {
            return buildMorningEveningAzkarResponse()
        }

        // D. Check for explicit Surah:Ayah reference (e.g. "2:255", "36:1", "55:13", "سورۃ 2 آیت 255")
        val colonRegex = Regex("""(?<!\d)(1[0-1][0-4]|[1-9]\d?)\s*[:：]\s*(\d{1,3})(?!\d)""")
        val colonMatch = colonRegex.find(q)
        val urduSurahAyahRegex = Regex("""سور[ۃہ]\s*(\d{1,3}).*?[آا]یت\s*(\d{1,3})""")
        val urduMatch = urduSurahAyahRegex.find(q)

        val explicitSurahAyah: Pair<Int, Int>? = when {
            colonMatch != null -> {
                val s = colonMatch.groupValues[1].toIntOrNull()
                val a = colonMatch.groupValues[2].toIntOrNull()
                if (s != null && a != null) s to a else null
            }
            urduMatch != null -> {
                val s = urduMatch.groupValues[1].toIntOrNull()
                val a = urduMatch.groupValues[2].toIntOrNull()
                if (s != null && a != null) s to a else null
            }
            else -> null
        }

        if (explicitSurahAyah != null) {
            val (sNum, aNum) = explicitSurahAyah
            return fetchAndBuildVerseAssistantResponse(sNum, aNum)
        }

        // E. Check if user is asking about a specific Surah by name + Ayah number (e.g., "Surah Yaseen ayah 9", "سورۃ الملک آیت 2")
        val namedSurah = findSurahByNameInText(query)
        if (namedSurah != null) {
            val ayahNumInQuery = Regex("""(?:آیت|ayah|verse|ayat)\s*(\d{1,3})""", RegexOption.IGNORE_CASE)
                .find(query)?.groupValues?.get(1)?.toIntOrNull()
            if (ayahNumInQuery != null && ayahNumInQuery in 1..namedSurah.numberOfAyahs) {
                return fetchAndBuildVerseAssistantResponse(namedSurah.number, ayahNumInQuery)
            }
            // If user is in QURAN_SEARCH mode or asks to show/read/translate a Surah
            if (agentMode == "QURAN_SEARCH" ||
                q.contains("ترجمہ") || q.contains("کنزالایمان") || q.contains("آیات") ||
                q.contains("تلاوت") || q.contains("کھولیں") || q.contains("سنائیں") ||
                q.contains("surah") || q.contains("سورۃ") || q.contains("سورہ")
            ) {
                val isSpecializedCurated = q.contains("فضیلت") && (namedSurah.number == 18 || namedSurah.number == 67)
                if (!isSpecializedCurated || agentMode == "QURAN_SEARCH") {
                    return fetchAndBuildSurahOverviewResponse(namedSurah)
                }
            }
        }

        // F. If in QURAN_SEARCH mode or user explicitly asks for verses about a keyword ("آیات تلاش کریں", "قرآن میں تلاش", "verses about")
        if (agentMode == "QURAN_SEARCH" || q.contains("تلاش") || q.contains("آیات بتائیں") ||
            q.contains("کنزالایمان") || q.contains("verses about") || q.contains("quran search")
        ) {
            val searchResult = searchQuranAcrossAllSurahs(query)
            if (searchResult != null) return searchResult
        }

        // G. Before falling through to generic "else" in curated answers, search our 6,236-ayah database
        // so ANY topic or word in the Quran gets authentic verses with Kanzul Iman Urdu translation!
        if (!matchesKnownCuratedTopic(q)) {
            val dynamicVerseMatch = searchQuranAcrossAllSurahs(query)
            if (dynamicVerseMatch != null) return dynamicVerseMatch
        }

        return null
    }

    /**
     * Keyword match that respects word starts, so "sin" does not match "business", "sona" does not
     * match "personal" and "دم" does not match "آدم". Short Latin keywords (≤ 3 letters) must be
     * whole words; longer ones and Urdu keywords may carry a suffix ("نمازوں", "depression").
     */
    private fun String.hasTerm(term: String): Boolean {
        if (term.isEmpty()) return false
        val isLatin = term.all { it.code < 128 }
        val escaped = Regex.escape(term)
        val pattern = if (isLatin && term.length <= 3) {
            """(?<![\p{L}\p{N}])$escaped(?![\p{L}\p{N}])"""
        } else {
            """(?<![\p{L}\p{N}])$escaped"""
        }
        return Regex(pattern).containsMatchIn(this)
    }

    private fun matchesKnownCuratedTopic(q: String): Boolean {
        val curatedKeywords = listOf(
            "فاتحہ", "fatiha", "آیت الکرسی", "kursi", "کہف", "kahf", "ملک", "mulk",
            "اخلاص", "ikhlas", "معوذتین", "falaq", "نماز", "namaz", "salah", "وضو", "wudu", "wazu",
            "تہجد", "tahajjud", "استخارہ", "istikhara", "صبر", "شکر", "patience",
            "توبہ", "استغفار", "repent", "taubah", "gunah", "رزق", "rizq", "قرض", "debt", "qarz",
            "والدین", "parents", "walidain", "غصہ", "anger", "ghussa", "اخلاق", "سیرت", "seerah",
            "درود", "darood", "salawat", "زکوٰۃ", "zakat", "روزہ", "رمضان", "fasting", "roza",
            "نظر", "evil eye", "nazar", "پریشانی", "سکون", "anxiety", "pareshani", "sukoon",
            "نیند", "بے خوابی", "سونے", "neend", "nind", "sleep", "insomnia", "sone", "sona",
            "بیماری", "شفا", "bimari", "shifa", "healing",
            "وراثت", "میراث", "mirath", "inheritance", "حصہ", "ترکہ",
            "نکاح", "مہر", "طلاق", "خلع", "nikah", "mahr", "talaq", "divorce", "شادی",
            "حلال تجارت", "کاروبار", "سود", "فری لانسنگ", "مضاربت", "شراکت", "business", "halal"
        )
        return curatedKeywords.any { q.hasTerm(it) }
    }

    /**
     * Fetches a specific Surah:Ayah from Live Al-Quran Cloud API (`quran-uthmani`, `ur.kanzuliman`, `ur.jalandhry`, `en.sahih`)
     * combined with instant local `QuranOfflineDataLoader` data.
     */
    private fun fetchAndBuildVerseAssistantResponse(surahNumber: Int, ayahNumber: Int): AgentResponse? {
        val surah = SurahDataset.allSurahs.find { it.number == surahNumber } ?: return null
        val validAyah = ayahNumber.coerceIn(1, surah.numberOfAyahs)

        var arabicText = ""
        var kanzulImanUrdu = ""
        var dinpuriUrdu = ""
        var englishSahih = ""
        var juzNumber = 1
        var pageNumber = estimateMushafPage(surahNumber, validAyah)
        var usedLiveCloud = false

        // 1. Instant 0ms O(1) Local Lookup from preloaded 6,236-Ayah Dataset first!
        val localDinpuri = QuranOfflineDataLoader.getAyahsForSurah(surahNumber, "Dinpuri")
            .find { it.ayahNumber == validAyah }
        if (localDinpuri != null) {
            arabicText = localDinpuri.textArabic
            dinpuriUrdu = localDinpuri.translationUrdu
            englishSahih = localDinpuri.translation
            juzNumber = localDinpuri.juz
            pageNumber = localDinpuri.page
        }
        val localKanzul = QuranOfflineDataLoader.getAyahsForSurah(surahNumber, "Kanzul Iman")
            .find { it.ayahNumber == validAyah }
        if (localKanzul != null) {
            if (arabicText.isBlank()) arabicText = localKanzul.textArabic
            if (localKanzul.translationUrdu.isNotBlank()) kanzulImanUrdu = localKanzul.translationUrdu
            if (englishSahih.isBlank()) englishSahih = localKanzul.translation
            juzNumber = localKanzul.juz
            pageNumber = localKanzul.page
        }

        // 2. Only call Live Al-Quran Cloud REST API if local verse is somehow empty
        if (arabicText.isBlank()) {
            try {
                val apiUrl = "https://api.alquran.cloud/v1/ayah/$surahNumber:$validAyah/editions/quran-uthmani,ur.kanzuliman,ur.jalandhry,en.sahih"
                val req = Request.Builder().url(apiUrl).get().build()
                val bodyStr = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
                run {
                    if (!bodyStr.isNullOrBlank()) {
                        val root = JSONObject(bodyStr)
                        val dataArr = root.optJSONArray("data")
                        if (dataArr != null && dataArr.length() >= 4) {
                            val arObj = dataArr.getJSONObject(0)
                            arabicText = arObj.optString("text", "")
                            juzNumber = arObj.optInt("juz", 1)
                            pageNumber = arObj.optInt("page", pageNumber)
                            kanzulImanUrdu = dataArr.getJSONObject(1).optString("text", "")
                            dinpuriUrdu = dataArr.getJSONObject(2).optString("text", "")
                            englishSahih = dataArr.getJSONObject(3).optString("text", "")
                            usedLiveCloud = true
                        }
                    }
                }
            } catch (e: Exception) {
                Log.d("IslamicAgentService", "Live Al-Quran Cloud lookup fallback to local: ${e.message}")
            }
        }

        if (arabicText.isBlank()) return null

        val revelationUr = if (surah.revelationType == RevelationType.MECCAN) "مکی سورۃ" else "مدنی سورۃ"
        val primaryBrahui = com.example.data.dataset.BrahuiDinpuriDataset.getBrahuiTranslation(
            surahNumber = surahNumber,
            ayahNumber = validAyah,
            fallbackUrduText = dinpuriUrdu.ifBlank { kanzulImanUrdu }
        ).ifBlank { dinpuriUrdu.ifBlank { kanzulImanUrdu } }
        val kanzulDisplay = kanzulImanUrdu.ifBlank { dinpuriUrdu.ifBlank { primaryBrahui } }
        val secondaryDisplay = if (primaryBrahui.isNotBlank() && primaryBrahui != kanzulDisplay) {
            "\n• مستند علمی ترجمہ (مولانا محمد عمر دین پوری):\n$primaryBrahui\n"
        } else ""

        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            ﴿$arabicText﴾
            (${surah.nameArabic} [$surahNumber:$validAyah] • پارہ $juzNumber • صفحہ $pageNumber)
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 مستند اردو ترجمہ و علمی مفہوم (Mufti & Alim Translation)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            $kanzulDisplay
            $secondaryDisplay
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            🌐 English Translation (Sahih International)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            "$englishSahih"
            
            📌 حوالہ: ${surah.nameArabic} (${surah.nameEnglish}) [$surahNumber:$validAyah] • $revelationUr • کل آیات: ${surah.numberOfAyahs} • صفحہ: $pageNumber
        """.trimIndent()

        val followUps = listOf(
            "سورۃ ${surah.nameArabic} آیت ${(validAyah + 1).coerceAtMost(surah.numberOfAyahs)} ($surahNumber:${(validAyah + 1).coerceAtMost(surah.numberOfAyahs)})",
            "${surah.nameArabic} کا خلاصہ اور فضیلت",
            "اس آیت کی مفصل تفسیر اور فقہی احکام بتائیں"
        )

        val actions = extractSmartActions("$surahNumber:$validAyah", text)
        val badge = if (usedLiveCloud) {
            "Mufti & Alim Live Quran Cloud • قرآنی و علمی سرچ"
        } else {
            "Mufti & Alim Quran Engine • فوری قرآنی و علمی سرچ"
        }

        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = badge
        )
    }

    /**
     * Builds a comprehensive overview of any of the 114 Surahs with its opening verses,
     * authentic Urdu translation, English translation, and 1-tap audio/reader actions.
     */
    private fun fetchAndBuildSurahOverviewResponse(surah: com.example.data.model.Surah): AgentResponse {
        val localAyahs = QuranOfflineDataLoader.getAyahsForSurah(surah.number, "Kanzul Iman")
        val sampleAyahs = localAyahs.take(4)
        val firstPage = sampleAyahs.firstOrNull()?.page ?: estimateMushafPage(surah.number, 1)
        val firstJuz = sampleAyahs.firstOrNull()?.juz ?: surah.juzStart
        val revelationUr = if (surah.revelationType == RevelationType.MECCAN) "مکی" else "مدنی"

        val versesBlock = if (sampleAyahs.isNotEmpty()) {
            sampleAyahs.joinToString("\n\n") { ayah ->
                "﴿${ayah.textArabic}﴾ [${surah.number}:${ayah.ayahNumber}]\n• اردو ترجمہ: ${ayah.translationUrdu}\n• English: \"${ayah.translation}\""
            }
        } else {
            "سورۃ نمبر ${surah.number} (${surah.nameArabic})"
        }

        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 ${surah.nameArabic} • Surah ${surah.nameEnglish} (${surah.translationEnglish})
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            • سورۃ نمبر: ${surah.number} [${surah.number}:1] • کل آیات: ${surah.numberOfAyahs}
            • نزول: $revelationUr سورۃ • پارہ: $firstJuz • مصحف صفحہ: $firstPage
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            ✨ ابتدائی آیات مع مستند اردو و انگریزی ترجمہ
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            $versesBlock
            
            📌 کسی بھی مخصوص آیت کی تفسیر یا ترجمے کے لیے "${surah.number}:5" لکھ کر سرچ کریں۔
        """.trimIndent()

        val followUps = listOf(
            "${surah.nameArabic} کی آیت ${minOf(5, surah.numberOfAyahs)} (${surah.number}:${minOf(5, surah.numberOfAyahs)})",
            "${surah.nameArabic} کی فضیلت اور خلاصہ"
        )

        val actions = extractSmartActions("${surah.number}:1", text)
        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Mufti & Alim Surah Engine • سورۃ و تفسیر سرچ"
        )
    }

    private fun normalizeSearchText(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            // Strip Arabic Harakat / Tashkeel / Quranic marks
            if (ch in '\u064B'..'\u065F' || ch == '\u0670' || ch in '\u06D6'..'\u06ED' || ch == '\u0640') {
                continue
            }
            val normalizedChar = when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> 'ا'
                'ة', 'ۀ', 'ہ', 'ھ', 'ۃ' -> 'ه'
                'ي', 'ى', 'ئ', 'ے' -> 'ی'
                'ك' -> 'ک'
                'ؤ' -> 'و'
                else -> ch.lowercaseChar()
            }
            sb.append(normalizedChar)
        }
        return sb.toString()
    }

    private val smartTopicSynonyms: Map<String, List<String>> = mapOf(
        "namaz" to listOf("نماز", "صلوۃ", "صلوة", "prayer", "establish prayer"),
        "salah" to listOf("نماز", "صلوۃ", "prayer"),
        "نماز" to listOf("نماز", "صلوۃ", "رکوع", "سجدہ", "prayer"),
        "sabr" to listOf("صبر", "صابرین", "patience", "patient", "steadfast"),
        "صبر" to listOf("صبر", "صابر", "برداشت", "patience"),
        "rizq" to listOf("رزق", "روزی", "فضل", "کشادہ", "provision", "sustenance"),
        "رزق" to listOf("رزق", "روزی", "فضل", "کشادہ", "غنی", "provision"),
        "shifa" to listOf("شفا", "بیمار", "رحمت", "صحت", "healing", "cure"),
        "شفا" to listOf("شفا", "بیمار", "مرض", "healing"),
        "walidain" to listOf("والدین", "ماں", "باپ", "احسان", "parents", "mother", "father"),
        "والدین" to listOf("والدین", "ماں", "باپ", "احسان", "parents"),
        "taubah" to listOf("توبہ", "مغفرت", "بخشش", "معاف", "غفور", "repent", "forgive"),
        "توبہ" to listOf("توبہ", "مغفرت", "بخشش", "رحیم", "غفور", "forgive"),
        "jannat" to listOf("جنت", "بہشت", "باغ", "نعمت", "paradise", "gardens"),
        "جنت" to listOf("جنت", "بہشت", "باغ", "paradise"),
        "dua" to listOf("دعا", "پکار", "سوال", "ربنا", "supplication", "call upon"),
        "دعا" to listOf("دعا", "پکار", "ربنا", "قبول"),
        "zakat" to listOf("زکوۃ", "صدقہ", "خیرات", "انفاق", "charity", "alms"),
        "زکوٰۃ" to listOf("زکوۃ", "صدقہ", "خرچ", "charity"),
        "roza" to listOf("روزہ", "صیام", "رمضان", "تقوی", "fasting"),
        "روزہ" to listOf("روزہ", "رمضان", "صیام", "fasting"),
        "sukoon" to listOf("سکون", "اطمینان", "دل", "ذکر", "peace", "hearts"),
        "سکون" to listOf("سکون", "اطمینان", "دل", "ذکر", "peace"),
        "pareshani" to listOf("پریشانی", "غم", "تکلیف", "آسانی", "نجات", "distress", "hardship", "ease"),
        "پریشانی" to listOf("غم", "تکلیف", "مشکل", "آسانی", "کفایت", "hardship"),
        "ilm" to listOf("علم", "حکمت", "عقل", "غور", "knowledge", "wisdom"),
        "علم" to listOf("علم", "حکمت", "جاننے", "knowledge"),
        "taqwa" to listOf("تقوی", "پرہیزگار", "متقین", "ڈر", "righteous", "fear allah"),
        "تقویٰ" to listOf("تقوی", "پرہیزگار", "متقین", "righteous"),
        "shukr" to listOf("شکر", "نعمت", "احسان", "grateful", "thankful"),
        "شکر" to listOf("شکر", "نعمت", "شاکر", "grateful"),
        "need" to listOf("نیند", "سونے", "رات", "آرام", "سکون", "sleep", "rest", "night"),
        "neend" to listOf("نیند", "سونے", "رات", "آرام", "سکون", "sleep", "rest", "night"),
        "nind" to listOf("نیند", "سونے", "رات", "آرام", "سکون", "sleep", "rest"),
        "نیند" to listOf("نیند", "سونے", "رات", "آرام", "سکون", "sleep", "rest")
    )

    /**
     * Ultra-fast Live Search across all 114 Surahs and 6,236 Ayahs (Arabic, Kanzul Iman Urdu, English, Surah:Ayah).
     * Used by the instant Search Bar in IslamicAgentScreen!
     */
    fun liveSearchQuranAndSurahs(rawQuery: String, maxAyahResults: Int = 8): LiveQuranSearchResult {
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            return LiveQuranSearchResult()
        }

        val matchedSurahs = mutableListOf<LiveSurahMatch>()
        val matchedAyahs = mutableListOf<LiveAyahMatch>()
        val normQuery = normalizeSearchText(trimmed)

        // 1. Check explicit Surah:Ayah pattern (e.g. "2:255", "36:1", "18:10")
        val colonRegex = Regex("""(?<!\d)(1[0-1][0-4]|[1-9]\d?)\s*[:：]\s*(\d{1,3})(?!\d)""")
        val colonMatch = colonRegex.find(trimmed)
        if (colonMatch != null) {
            val sNum = colonMatch.groupValues[1].toIntOrNull()
            val aNum = colonMatch.groupValues[2].toIntOrNull()
            if (sNum != null && aNum != null) {
                val surah = SurahDataset.allSurahs.find { it.number == sNum }
                if (surah != null) {
                    val ayahs = QuranOfflineDataLoader.getAyahsForSurah(sNum, "Kanzul Iman")
                    val targetAyah = ayahs.find { it.ayahNumber == aNum.coerceIn(1, surah.numberOfAyahs) }
                    if (targetAyah != null) {
                        matchedAyahs.add(
                            LiveAyahMatch(
                                surahNumber = surah.number,
                                surahNameArabic = surah.nameArabic,
                                surahNameEnglish = surah.nameEnglish,
                                ayahNumber = targetAyah.ayahNumber,
                                textArabic = targetAyah.textArabic,
                                translationKanzulIman = targetAyah.translationUrdu,
                                translationEnglish = targetAyah.translation,
                                juz = targetAyah.juz,
                                page = targetAyah.page
                            )
                        )
                    }
                    matchedSurahs.add(
                        LiveSurahMatch(
                            number = surah.number,
                            nameArabic = surah.nameArabic,
                            nameEnglish = surah.nameEnglish,
                            translationEnglish = surah.translationEnglish,
                            numberOfAyahs = surah.numberOfAyahs,
                            page = estimateMushafPage(surah.number, aNum)
                        )
                    )
                    return LiveQuranSearchResult(trimmed, matchedSurahs, matchedAyahs)
                }
            }
        }

        // 2. Match Surahs by number, Arabic name, English name, or Urdu alias
        val queryAsNumber = trimmed.toIntOrNull()
        val namedSurah = findSurahByNameInText(trimmed)
        if (namedSurah != null) {
            matchedSurahs.add(
                LiveSurahMatch(
                    number = namedSurah.number,
                    nameArabic = namedSurah.nameArabic,
                    nameEnglish = namedSurah.nameEnglish,
                    translationEnglish = namedSurah.translationEnglish,
                    numberOfAyahs = namedSurah.numberOfAyahs,
                    page = estimateMushafPage(namedSurah.number, 1)
                )
            )
        }
        for (surah in SurahDataset.allSurahs) {
            if (matchedSurahs.any { it.number == surah.number }) continue
            val normAr = normalizeSearchText(surah.nameArabic)
            val normEn = surah.nameEnglish.lowercase()
            val normMeaning = surah.translationEnglish.lowercase()
            if (queryAsNumber == surah.number ||
                normAr.contains(normQuery) ||
                normEn.contains(normQuery) ||
                normMeaning.contains(normQuery)
            ) {
                matchedSurahs.add(
                    LiveSurahMatch(
                        number = surah.number,
                        nameArabic = surah.nameArabic,
                        nameEnglish = surah.nameEnglish,
                        translationEnglish = surah.translationEnglish,
                        numberOfAyahs = surah.numberOfAyahs,
                        page = estimateMushafPage(surah.number, 1)
                    )
                )
            }
        }

        // 3. Build expanded search tokens (including Roman Urdu & Urdu/Arabic synonyms)
        val stopWords = setOf(
            "کے", "کا", "کی", "میں", "سے", "کو", "پر", "اور", "ہے", "ہیں", "کیا", "کون",
            "قرآن", "آیت", "آیات", "سورۃ", "سورہ", "بتائیں", "دکھائیں", "تلاش", "کریں",
            "ترجمہ", "کنزالایمان", "معنی", "بارے", "حکم", "فضیلت",
            "the", "and", "for", "with", "about", "what", "verses", "ayah", "quran", "search", "find", "show", "tell", "me", "in", "of", "to"
        ).map { normalizeSearchText(it) }.toSet()

        val baseTokens = trimmed
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("""\s+"""))
            .map { normalizeSearchText(it.trim()) }
            .filter { it.length >= 2 && it !in stopWords }

        val expandedTokens = mutableSetOf<String>()
        expandedTokens.addAll(baseTokens)
        for ((key, syns) in smartTopicSynonyms) {
            val normKey = normalizeSearchText(key)
            if (normQuery.contains(normKey) || baseTokens.contains(normKey)) {
                syns.forEach { expandedTokens.add(normalizeSearchText(it)) }
            }
        }

        // If user searched a Surah name and we have no other keywords, show the first 3 ayahs of that Surah
        if (expandedTokens.isEmpty() && matchedSurahs.isNotEmpty()) {
            val topSurah = matchedSurahs.first()
            val ayahs = QuranOfflineDataLoader.getAyahsForSurah(topSurah.number, "Kanzul Iman").take(3)
            ayahs.forEach { a ->
                matchedAyahs.add(
                    LiveAyahMatch(
                        surahNumber = topSurah.number,
                        surahNameArabic = topSurah.nameArabic,
                        surahNameEnglish = topSurah.nameEnglish,
                        ayahNumber = a.ayahNumber,
                        textArabic = a.textArabic,
                        translationKanzulIman = a.translationUrdu,
                        translationEnglish = a.translation,
                        juz = a.juz,
                        page = a.page
                    )
                )
            }
            return LiveQuranSearchResult(trimmed, matchedSurahs.take(4), matchedAyahs)
        }

        if (expandedTokens.isEmpty()) {
            return LiveQuranSearchResult(trimmed, matchedSurahs.take(4), emptyList())
        }

        data class ScoredCandidate(val match: LiveAyahMatch, val score: Int)
        val candidates = mutableListOf<ScoredCandidate>()

        for (surah in SurahDataset.allSurahs) {
            val ayahs = QuranOfflineDataLoader.getAyahsForSurah(surah.number, "Kanzul Iman")
            for (ayah in ayahs) {
                val urRaw = ayah.translationUrdu
                val enRaw = ayah.translation.lowercase()
                val arNorm = normalizeSearchText(ayah.textArabic)
                val urNorm = normalizeSearchText(urRaw)

                var score = 0
                if (normQuery.length >= 4 && (urNorm.contains(normQuery) || arNorm.contains(normQuery))) {
                    score += 12
                }
                for (token in expandedTokens) {
                    if (urNorm.contains(token)) score += 5
                    if (arNorm.contains(token)) score += 6
                    if (enRaw.contains(token)) score += 4
                }
                if (score > 0) {
                    candidates.add(
                        ScoredCandidate(
                            match = LiveAyahMatch(
                                surahNumber = surah.number,
                                surahNameArabic = surah.nameArabic,
                                surahNameEnglish = surah.nameEnglish,
                                ayahNumber = ayah.ayahNumber,
                                textArabic = ayah.textArabic,
                                translationKanzulIman = urRaw,
                                translationEnglish = ayah.translation,
                                juz = ayah.juz,
                                page = ayah.page
                            ),
                            score = score
                        )
                    )
                }
            }
        }

        val bestAyahs = candidates.sortedByDescending { it.score }.take(maxAyahResults).map { it.match }
        return LiveQuranSearchResult(
            query = trimmed,
            matchedSurahs = matchedSurahs.take(4),
            matchedAyahs = bestAyahs
        )
    }

    /**
     * Searches across all 6,236 Ayahs (Kanzul Iman Urdu, English, and Arabic with normalization)
     * to return authentic Quranic verses matching the user's query!
     */
    private fun searchQuranAcrossAllSurahs(rawQuery: String): AgentResponse? {
        val liveResult = liveSearchQuranAndSurahs(rawQuery, maxAyahResults = 4)
        if (liveResult.matchedAyahs.isEmpty() && liveResult.matchedSurahs.isNotEmpty()) {
            val firstSurah = SurahDataset.allSurahs.find { it.number == liveResult.matchedSurahs.first().number }
            if (firstSurah != null) return fetchAndBuildSurahOverviewResponse(firstSurah)
        }
        val topMatches = liveResult.matchedAyahs
        if (topMatches.isEmpty()) return null

        val primary = topMatches.first()
        val versesFormatted = topMatches.mapIndexed { index, item ->
            """
            ${index + 1}. ﴿${item.textArabic}﴾
            (${item.surahNameArabic} [${item.surahNumber}:${item.ayahNumber}] • پارہ ${item.juz} • صفحہ ${item.page})
            • اردو ترجمہ: ${item.translationKanzulIman}
            • English: "${item.translationEnglish}"
            """.trimIndent()
        }.joinToString("\n\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n")

        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            آپ کی تلاش ("$rawQuery") کے مطابق قرآنِ مجید سے منتخب آیاتِ مبارکہ مع مستند اردو و انگریزی ترجمہ:
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 قرآنی آیات مع مستند اردو ترجمہ
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            $versesFormatted
            
            📌 حوالہ جات:
            ${topMatches.joinToString("\n") { "• ${it.surahNameArabic} (${it.surahNameEnglish}) [${it.surahNumber}:${it.ayahNumber}] — صفحہ ${it.page}" }}
        """.trimIndent()

        val followUps = listOf(
            "سورۃ ${primary.surahNameArabic} آیت ${primary.ayahNumber} (${primary.surahNumber}:${primary.ayahNumber}) کی تفسیر اور فقہی حکم",
            "${primary.surahNameArabic} کا تعارف اور فضیلت"
        )

        val actions = extractSmartActions("${primary.surahNumber}:${primary.ayahNumber}", text)
        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Mufti & Alim 6,236-Ayah Search • قرآنی و علمی سرچ"
        )
    }

    private fun buildPersonalAssistantDailyRoutineResponse(): AgentResponse {
        val timeContext = getTimeBasedIslamicContext()
        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            السلام علیکم ورحمۃ اللہ وبرکاتہ! میں آپ کا ذاتی قرآنی و اسلامی اسسٹنٹ ہوں۔
            اس وقت کا روحانی ماحول: $timeContext
            
            ﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾
            (سورۃ النساء [4:103])
            ترجمہ کنزالایمان: بے شک نماز مسلمانوں پر وقت باندھا ہوا فرض ہے۔
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 آپ کا روزانہ کا بابرکت اسلامی شیڈول (Daily Personal Assistant Plan)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            ★ ۱۔ بیداری، تہجد اور وقتِ فجر (Fajr & Morning Barakah):
            • فجر کی سنتیں اور فرض نماز باجماعت / اول وقت میں ادا کریں۔
            • تلاوتِ قرآن: سورۃ یٰس [36:1] کی تلاوت کریں — حدیث شریف میں ہے کہ جس نے صبح سورۃ یٰس پڑھی اس کے دن بھر کے کام آسان کر دیے جاتے ہیں۔
            • صبح کے اذکار: آیت الکرسی [2:255]، ۳ بار سورۃ الاخلاص، الفلق اور الناس، اور سید الاستغفار۔
            
            ★ ۲۔ چاشت اور رزقِ حلال کا آغاز (Forenoon & Work Productivity):
            • ۲ یا ۴ رکعت نفل نمازِ چاشت (Salat al-Duha) ادا کریں جو ۳۶۰ جوڑوں کے صدقے کے برابر ہے۔
            • کام کے دوران زبان کو استغفار اور درود شریف سے تر رکھیں۔
            
            ★ ۳۔ ظہر اور عصر کا روحانی وقفہ (Midday & Asr Renewal):
            • نمازِ ظہر اور عصر کے بعد تسبیحِ فاطمی (۳۳ بار سبحان اللہ، ۳۳ بار الحمد للہ، ۳۴ بار اللہ اکبر)۔
            • عصر کے بعد شام کے مسنون اذکار اور کم از کم آدھا رکوع ترجمہ کنزالایمان کے ساتھ مطالعہ کریں۔
            
            ★ ۴۔ مغرب، عشاء اور سونے سے قبل کا معمول (Night Spiritual Routine):
            • مغرب کے بعد سورۃ الواقعہ [56:1] کی تلاوت (رزق میں فراخی اور فقر سے حفاظت کے لیے)۔
            • عشاء کے بعد اور سونے سے پہلے سورۃ الملک [67:1] اور سورۃ البقرہ کی آخری دو آیات [2:285] ضرور پڑھیں۔
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            🌐 English Summary & Assistant Checklist
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            1. Fajr Block: Pray Fajr on time + Recite Surah Yaseen [36:1] + Ayatul Kursi [2:255].
            2. Work Block: 2 Rak'ahs Salat al-Duha + continuous Istighfar.
            3. Evening Block: Maghrib + Surah Al-Waqiah [56:1] for barakah in sustenance.
            4. Night Block: Isha + Surah Al-Mulk [67:1] before sleeping for protection.
            
            💡 پرسنل اسسٹنٹ ایکشن (Start Now):
            نیچے دیے گئے سمارٹ بٹنوں سے ابھی سورۃ یٰس یا سورۃ الملک کھولیں یا تلاوت سنیں!
            
            📌 حوالہ جات (References):
            • سورۃ یٰس [36:1] • سورۃ الملک [67:1] • سورۃ الواقعہ [56:1] • آیت الکرسی [2:255]
        """.trimIndent()

        val followUps = listOf(
            "ختمِ قرآن کا 30 روزہ پلان بنا کر دیں",
            "صبح و شام کے مسنون اذکار بمعہ ترجمہ دکھائیں",
            "سورۃ یٰس آیت 1 تا 5 بمعہ ترجمہ کنزالایمان دکھائیں (36:1)"
        )
        val actions = extractSmartActions("36:1 67:1", text)
        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Personal Assistant Planner • ذاتی روحانی شیڈول"
        )
    }

    private fun buildKhatamUlQuranPlannerResponse(): AgentResponse {
        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            السلام علیکم ورحمۃ اللہ وبرکاتہ! آپ کے لیے قرآنِ مجید مکمل کرنے کا آسان اور قابلِ عمل پرسنل اسسٹنٹ پلان حاضر ہے:
            
            ﴿فَاقْرَءُوا مَا تَيَسَّرَ مِنَ الْقُرْآنِ﴾
            (سورۃ المزمل [73:20])
            ترجمہ کنزالایمان: تو اب جتنا قرآن آسانی سے ہو سکے پڑھو۔
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 ۱۔ ۳۰ روزہ ختمِ قرآن پلان (30-Day Easy Khatam Plan)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            قرآنِ مجید کے کل صفحات ۶۰۴ ہیں (تقریباً ۲۰ صفحات فی پارہ)۔ اگر آپ ہر فرض نماز کے بعد صرف ۴ صفحات تلاوت کریں تو مہینے میں بآسانی ۱ مکمل ختمِ قرآن ہو جاتا ہے:
            • نمازِ فجر کے بعد: ۴ صفحات (صفحہ ۱ تا ۴ — بہترین وقت، ذہن تازہ ہوتا ہے)
            • نمازِ ظہر کے بعد: ۴ صفحات
            • نمازِ عصر کے بعد: ۴ صفحات
            • نمازِ مغرب کے بعد: ۴ صفحات
            • نمازِ عشاء کے بعد: ۴ صفحات
            ✓ روزانہ کل: ۲۰ صفحات = ۱ مکمل پارہ (Juz)
            ✓ ۳۰ دن میں: ۳۰ پارے = ۱ مکمل ختمِ قرآن!
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 ۲۔ فہمِ قرآن پلان مع ترجمہ کنزالایمان (Daily Tadabbur Plan)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            اگر آپ ترجمہ کنزالایمان اور تفسیر کے ساتھ پڑھنا چاہتے ہیں:
            • روزانہ صرف ۱۰ آیات عربی متن اور اردو ترجمہ کنزالایمان کے ساتھ پڑھیں۔
            • ہر آیت پر غور کریں کہ اللہ تعالیٰ اس آیت میں مجھ سے کیافرما رہا ہے۔
            
            🌐 English Khatam-ul-Quran Formula:
            • 4 Mushaf pages after each of the 5 daily prayers = 20 pages/day = 1 Juz/day = Complete Quran in 30 days.
            • For 15-Day Khatam: Read 8 pages after each daily prayer (2 Juz/day).
            
            💡 پرسنل اسسٹنٹ ایکشن (Start Your Reading):
            نیچے دیے گئے بٹن سے سورۃ الفاتحہ [1:1] یا سورۃ البقرہ [2:1] سے آج کے ورد کا آغاز کریں!
            
            📌 حوالہ جات (References):
            • سورۃ المزمل [73:20] • سورۃ الفاتحہ [1:1] • سورۃ البقرہ [2:1]
        """.trimIndent()

        val followUps = listOf(
            "آج کا روحانی معمول اور روزانہ کا شیڈول دکھائیں",
            "سورۃ البقرہ کی ابتدائی 5 آیات ترجمہ کنزالایمان کے ساتھ دکھائیں (2:1)",
            "تلاوتِ قرآن کے آداب اور فضائل کیا ہیں؟"
        )
        val actions = extractSmartActions("1:1 2:1", text)
        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Khatam-ul-Quran Planner • ختمِ قرآن اسسٹنٹ"
        )
    }

    private fun buildMorningEveningAzkarResponse(): AgentResponse {
        val text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            السلام علیکم ورحمۃ اللہ وبرکاتہ! صبح (فجر کے بعد) اور شام (عصر کے بعد) کے مستند مسنون اذکار کا پرسنل اسسٹنٹ کارڈ درج ذیل ہے:
            
            ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اذْكُرُوا اللَّهَ ذِكْرًا كَثِيرًا ۝ وَسَبِّحُوهُ بُكْرَةً وَأَصِيلًا﴾
            (سورۃ الأحزاب [33:41])
            ترجمہ کنزالایمان: اے ایمان والو اللہ کو بہت یاد کرو، اور صبح و شام اس کی پاکی بولو۔
            
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            📖 صبح و شام کے ۵ لازمی مسنون اذکار (Daily Protection Checklist)
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            ★ ۱۔ آیت الکرسی [2:255] (۱ مرتبہ):
            • فضیلت: صبح پڑھنے والا شام تک اور شام کو پڑھنے والا صبح تک اللہ کی حفاظت میں رہتا ہے۔
            
            ★ ۲۔ سورۃ الاخلاص [112:1]، سورۃ الفلق [113:1] اور سورۃ الناس [114:1] (۳، ۳ مرتبہ):
            • فضیلت: رسول اللہ ﷺ نے فرمایا کہ صبح و شام تین تین بار پڑھ لو تو یہ تمہیں ہر چیز سے کافی ہو جائیں گی (ابو داؤد: 5082)۔
            
            ★ ۳۔ سید الاستغفار (۱ مرتبہ):
            ﴿اللَّهُمَّ أَنْتَ رَبِّي لَا إِلٰهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ...﴾
            • فضیلت: یقین کے ساتھ صبح یا شام پڑھنے والا جنتی ہے (صحیح بخاری: 6306)۔
            
            ★ ۴۔ ہر نقصان اور ناگہانی آفت سے حفاظت کی دعا (۳ مرتبہ):
            ﴿بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ﴾
            • ترجمہ: اللہ کے نام سے جس کے نام کی برکت سے زمین و آسمان کی کوئی چیز نقصان نہیں پہنچا سکتی اور وہ خوب سننے والا، جاننے والا ہے۔
            
            ★ ۵۔ دنیا و آخرت کی پریشانیوں سے کفایت (۷ مرتبہ):
            ﴿حَسْبِيَ اللَّهُ لَا إِلٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ﴾ (سورۃ التوبہ [9:129])
            
            🌐 English Morning & Evening Checklist:
            1. Recite Ayatul Kursi [2:255] (1x).
            2. Recite Surah Al-Ikhlas [112:1], Al-Falaq [113:1], An-Nas [114:1] (3x each).
            3. Recite Sayyidul Istighfar (1x).
            4. Recite "Bismillahilladhi la yadurru..." (3x).
            5. Recite "HasbiyAllahu la ilaha illa Huwa..." [9:129] (7x).
            
            📌 حوالہ جات (References):
            • آیت الکرسی [2:255] • سورۃ الاخلاص [112:1] • سورۃ التوبہ [9:129] • صحیح البخاری: 6306
        """.trimIndent()

        val followUps = listOf(
            "آیت الکرسی بمعہ ترجمہ کنزالایمان دکھائیں (2:255)",
            "نظرِ بد اور حسد سے حفاظت کی مسنون دعائیں",
            "آج کا روحانی معمول اور تلاوت کا شیڈول دکھائیں"
        )
        val actions = extractSmartActions("2:255 112:1", text)
        return AgentResponse(
            text = text,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Masnoon Azkar Assistant • حصن المسلم گائیڈ"
        )
    }

    private fun generateContextualFollowUps(query: String): List<String> {
        val q = query.lowercase()
        return when {
            q.contains("namaz") || q.contains("نماز") || q.contains("خشوع") || q.contains("salat") -> listOf(
                "نماز میں وسوسے دور کرنے کا مسنون علاج کیا ہے؟",
                "سجدۂ سہو کے احکام اور طریقہ کیا ہے؟",
                "What are the sunnahs of Sujud in prayer?"
            )
            q.contains("صبر") || q.contains("شکر") || q.contains("patience") -> listOf(
                "آزمائش کے وقت صبر پر کیا اجر ملتا ہے؟",
                "نعمتوں پر شکر ادا کرنے کا نبوی طریقہ کیا ہے؟",
                "How to remain steadfast during severe trials?"
            )
            q.contains("تہجد") || q.contains("tahajjud") -> listOf(
                "تہجد کی نماز میں کون سی سورتیں پڑھنا افضل ہیں؟",
                "تہجد کے بعد مانگی جانے والی مسنون دعا",
                "Best time for Tahajjud and Witr method"
            )
            q.contains("والدین") || q.contains("parents") -> listOf(
                "والدین کے انتقال کے بعد ان کے لیے ایصالِ ثواب کا طریقہ",
                "والدین کے نافرمان کے بارے میں وعید",
                "How to honor parents who have passed away?"
            )
            q.contains("رزق") || q.contains("rizq") || q.contains("قرض") -> listOf(
                "قرض سے نجات کی نبوی دعا کون سی ہے؟",
                "کون سے گناہوں کی وجہ سے رزق میں تنگی آتی ہے؟",
                "Duas taught by Prophet (ﷺ) for debt relief"
            )
            q.contains("توبہ") || q.contains("استغفار") || q.contains("repent") -> listOf(
                "اگر گناہ بار بار دہرایا جائے تو کیا توبہ قبول ہوتی ہے؟",
                "سید الاستغفار پڑھنے کی فضیلت اور صحیح الفاظ",
                "Signs that Allah has accepted your Tawbah"
            )
            q.contains("کہف") || q.contains("kahf") -> listOf(
                "سورۃ الکہف کی تلاوت کا جمعہ کے دن کیا اجر ہے؟",
                "دجال کے فتنوں سے حفاظت کے 4 اہم اسباق",
                "Why Surah Al-Kahf protects against Dajjal?"
            )
            q.contains("ملک") || q.contains("mulk") -> listOf(
                "سورۃ الملک کی روزانہ رات تلاوت کی فضیلت",
                "عذابِ قبر سے نجات کے قرآنی و نبوی اسباب",
                "Virtues of reciting Surah Al-Mulk every night"
            )
            q.contains("استخارہ") || q.contains("istikhara") -> listOf(
                "نمازِ استخارہ کا مسنون طریقہ اور دعا",
                "استخارہ کا نتیجہ خواب میں نظر آتا ہے یا دل کے اطمینان میں؟",
                "How to read outcomes after praying Istikhara?"
            )
            q.contains("نظر") || q.contains("evil eye") || q.contains("حسد") -> listOf(
                "نظرِ بد اتارنے کی مسنون دعائیں اور دم کا طریقہ",
                "معوذتین (سورۃ الفلق اور الناس) سے حفاظت کا طریقہ",
                "Authentic Ruqyah according to Quran & Sunnah"
            )
            q.contains("درود") || q.contains("salawat") || q.contains("darood") -> listOf(
                "جمعہ کے دن کثرت سے درود شریف پڑھنے کی فضیلت",
                "درودِ ابراہیمی کی عظمت اور دیگر صیغے",
                "Benefits of sending 100 Salawat upon Prophet (ﷺ)"
            )
            q.contains("روزہ") || q.contains("رمضان") || q.contains("fast") -> listOf(
                "کن چیزوں سے روزہ ٹوٹ جاتا ہے اور کن سے نہیں؟",
                "سحری اور افطاری کی مسنون دعائیں اور برکات",
                "Spiritual essence of fasting in Islam"
            )
            q.contains("زکوۃ") || q.contains("زکوٰۃ") || q.contains("zakat") -> listOf(
                "سونے اور چاندی پر زکوٰۃ کا نصاب کتنا ہے؟",
                "زکوٰۃ کے 8 قرآنی مستحقین کون ہیں؟",
                "How to calculate Zakat on modern savings and cash?"
            )
            else -> listOf(
                "قرآن و سنت کی روشنی میں اس بارے میں مزید جانیں",
                "اس مسئلے پر مستند احادیث کی تحقیق",
                "Practical daily steps to implement this guidance"
            )
        }
    }

    /**
     * Rich curated authentic Islamic answer repository providing immediate,
     * high-fidelity bilingual (Urdu + English) guidance offline or without API key.
     * Contains 25+ comprehensive Islamic topics with exact Arabic Harakat.
     */
    fun getCuratedIslamicAnswer(query: String, languageMode: String = "BILINGUAL"): AgentResponse {
        val q = query.lowercase().trim()
        val followUps = generateContextualFollowUps(query)

        val answerText = when {
            q.hasTerm("خشوع") || q.hasTerm("namaz") || q.hasTerm("salat") || q.hasTerm("prayer") || q.hasTerm("focus") || q.hasTerm("concentration") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿قَدْ أَفْلَحَ الْمُؤْمِنُونَ ۝ الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ﴾
                (سورۃ المؤمنون: 1-2)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                نماز میں خشوع و خضوع، عاجزی اور قلبی سکون حاصل کرنا ہر سچے مؤمن کی معراج ہے۔ اللہ تعالیٰ نے فلاح پانے والے اہل ایمان کی پہلی صفت یہی بیان فرمائی کہ وہ اپنی نمازوں میں خشوع اختیار کرتے ہیں۔
                
                ★ نماز میں کامل خشوع کے 4 نبوی اصول:
                
                1. دل کا وضو (طہارتِ قلب):
                مصلے پر کھڑے ہونے سے پہلے دنیاوی افکار و خیالات سے خود کو آزاد کریں۔ یہ احساس بیدار کریں کہ آپ تمام کائنات کے مالک اور خالق کے روبرو پیش ہو رہے ہیں۔
                
                2. کلماتِ نماز پر تدبر و غور:
                سورۃ الفاتحہ اور نماز کے اذکار کو معنی و مفہوم کے ساتھ ادا کریں:
                • رکوع میں: سُبْحَانَ رَبِّيَ الْعَظِيمِ (پاک ہے میرا پروردگار جو بڑی عظمت والا ہے)
                • سجدے میں: سُبْحَانَ رَبِّيَ الْأَعْلَى (پاک ہے میرا پروردگار جو سب سے بلند تر ہے)
                
                3. تعدیلِ ارکان (اطمینان و ٹھہراؤ):
                رکوع و سجود میں جلدی بازی سے پرہیز کریں۔ نبی اکرم ﷺ نے فرمایا: "بدترین چور وہ ہے جو اپنی نماز میں سے چوری کرے، یعنی اس کے رکوع و سجود کو اطمینان سے پورا نہ کرے" (مسند احمد)۔
                
                4. مقامِ احسان کا استحضار:
                اللہ تعالیٰ کی عبادت اس طرح کریں گویا آپ اسے دیکھ رہے ہیں، اور اگر یہ کیفیت حاصل نہ ہو سکے تو کم از کم یہ یقین رکھیں کہ وہ آپ کو دیکھ رہا ہے (صحیح بخاری و مسلم)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Attaining deep spiritual focus, serenity, and Khushu in prayer is one of the pinnacle goals of a believer. Allah Almighty promises ultimate success to those who pray with humility and conscious presence.
                
                ★ 4 Practical Steps for Khushu:
                1. Mental Detachment: Pause before Takbir to empty the mind of worldly distractions, conscious of standing before the King of kings.
                2. Pondering the Meanings (Tadabbur): Understand each verse of Surah Al-Fatihah and the glorifications in Ruku and Sujud.
                3. Serenity in Pillars (Ta'deel al-Arkan): Never rush transitions; allow every joint and limb to rest completely in each posture.
                4. The Station of Ihsan: Worship Allah as though you see Him; and if you cannot reach this awareness, know with certainty that He sees you.
                
                💡 عملی نکات (Actionable Takeaways):
                • نماز سے 2 منٹ قبل جائے نماز پر بیٹھ کر دل کو دنیا سے فارغ کریں۔
                • سجدے میں اپنی زبان سے عاجزی کے ساتھ اللہ سے مانگیں۔
                
                📌 حوالہ جات (References):
                • سورۃ المؤمنون (23: 1-2)
                • صحیح البخاری: حدیث 50 (حدیثِ جبرائیل)
                • مسند امام احمد: حدیث 22642
                """.trimIndent()
            }

            q.hasTerm("صبر") || q.hasTerm("شکر") || q.hasTerm("patience") || q.hasTerm("gratitude") || q.hasTerm("sabr") || q.hasTerm("shukr") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ﴾
                (سورۃ البقرۃ: 153)
                
                ﴿لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ﴾
                (سورۃ ابراہیم: 7)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                صبر اور شکر ایمان کے دو مضبوط بازو ہیں۔ حضرت عبداللہ بن مسعود رضی اللہ عنہ فرماتے ہیں کہ ایمان کے دو حصے ہیں: نصف حصہ صبر ہے اور نصف حصہ شکر ہے۔
                
                ★ مؤمن کا خوبصورت حال:
                نبی کریم ﷺ نے ارشاد فرمایا:
                "مؤمن کا معاملہ بھی کتنا عجیب و غریب ہے! اس کے ہر معاملے میں سراسر خیر ہی خیر ہے۔ اگر اسے خوشحالی اور نعمت ملے تو وہ شکر ادا کرتا ہے جو اس کے لیے خیر ہے، اور اگر اسے کوئی آزمائش یا تکلیف پہنچے تو وہ صبر کرتا ہے اور یہ بھی اس کے حق میں خیر ہے" (صحیح مسلم)۔
                
                ★ صبر کی تین اقسام:
                1. صبر علی الطاعۃ: نیکی، نماز اور عبادات کی ادائیگی پر نفس کو قائم رکھنا۔
                2. صبر عن المعصیۃ: گناہ، برائی اور خواہشاتِ نفسانی سے باز رہنا۔
                3. صبر علی المصیبۃ: کسی پریشانی یا بیماری پر زبان سے شکوہ نہ کرنا اور رضائے الٰہی پر راضی رہنا۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Patience (Sabr) and Gratitude (Shukr) form the complete reality of Islamic faith. Scholars noted that faith is divided into two halves: half in patience during trials, and half in gratitude during ease.
                
                ★ The Wonder of the Believer's State:
                The Prophet Muhammad (ﷺ) said: "How wonderful is the affair of the believer! There is good in every matter for him. If good fortune touches him, he is grateful, and that is good for him; and if adversity befalls him, he endures with patience, and that is also good for him" (Sahih Muslim).
                
                ★ Three Dimensions of Sabr:
                1. Patience in performing acts of obedience and regular devotion.
                2. Patience in abstaining from prohibited desires and moral vices.
                3. Patience in bearing trials without despair or complaint against divine decree.
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر مصیبت پر فوراً پڑھیں: "إِنَّا لِلَّهِ وَإِنَّا إِلَيْهِ رَاجِعُونَ، اللَّهُمَّ أْجُرْنِي فِي مُصِيبَتِي وَأَخْلِفْ لِي خَيْرًا مِنْهَا"۔
                • روزانہ رات کو حاصل نعمتوں کی فہرست بنا کر دل سے الحمد للہ کہیں۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ (2: 153)
                • سورۃ ابراہیم (14: 7)
                • صحیح مسلم: حدیث 2999
                """.trimIndent()
            }

            q.hasTerm("تہجد") || q.hasTerm("tahajjud") || q.hasTerm("night prayer") || q.hasTerm("qiyam") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَمِنَ اللَّيْلِ فَتَهَجَّدْ بِهِ نَافِلَةً لَّكَ عَسٰى أَن يَبْعَثَكَ رَبُّكَ مَقَامًا مَّحْمُودًا﴾
                (سورۃ الإسراء: 79)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                نمازِ تہجد (قیام اللیل) اولیائے کرام اور انبیاء کا مقدس معمول اور بارگاہِ الٰہی میں قرب حاصل کرنے کا سب سے افضل ذریعہ ہے۔
                
                ★ تہجد کی فضیلت و اوقات:
                1. بہترین وقت: رات کا آخری تہائی حصہ (فجر سے قبل)۔
                رسول اللہ ﷺ نے فرمایا: "ہمارا پروردگار ہر رات آسمانِ دنیا کی طرف نزول فرماتا ہے جب رات کا آخری تہائی حصہ باقی رہ جاتا ہے، اور فرماتا ہے: کون ہے جو مجھ سے دعا کرے تاکہ میں قبول کروں؟ کون ہے جو مجھ سے مانگے تاکہ میں اسے عطا کروں؟ کون ہے جو مجھ سے مغفرت چاہے تاکہ میں اسے بخش دوں؟" (صحیح بخاری و صحیح مسلم)۔
                
                2. رکعات کی تعداد:
                کم از کم 2 رکعت اور سنتِ نبوی کے مطابق 8 رکعت تک، دو دو رکعت کر کے ادا کی جاتی ہے، اور آخر میں وتر پڑھے جاتے ہیں۔
                
                3. کبھی خطا نہ ہونے والا تیر:
                امام شافعی رحمہ اللہ کا مشہور قول ہے: "تہجد کے وقت مانگی گئی دعا ایسے تیر کی مانند ہے جو اپنے نشانے سے کبھی خطا نہیں ہوتا۔"
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Practical Method
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Tahajjud (The Night Vigil Prayer) is universally regarded as the most spiritually intimate and powerful voluntary prayer in Islam.
                
                ★ Key Insights & Timing:
                1. The Optimal Time: The final third of the night immediately preceding Fajr. The Prophet (ﷺ) revealed that Allah descends in a manner befitting His majesty to the lowest heaven during this hour, eagerly answering all who call upon Him.
                2. Recommended Rak'ahs: A minimum of 2 Rak'ahs, practiced by the Prophet (ﷺ) up to 8 Rak'ahs in sets of two, concluded with the Witr prayer.
                3. Imam Ash-Shafi'i's Advice: "The supplication made during Tahajjud is like an arrow that never misses its mark."
                
                💡 عملی نکات (Actionable Takeaways):
                • فجر کی اذان سے 25 منٹ قبل کا الارم لگائیں۔
                • تنہائی میں آنکھوں سے آنسو بہا کر سجدے میں دل کا حال اللہ کے سامنے رکھیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الإسراء (17: 79)
                • صحیح البخاری: حدیث 1145
                • صحیح مسلم: حدیث 758
                """.trimIndent()
            }

            q.hasTerm("والدین") || q.hasTerm("parents") || q.hasTerm("mother") || q.hasTerm("father") || q.hasTerm("family") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَقَضٰى رَبُّكَ أَلَّا تَعْبُدُوا إِلَّا إِيَّاهُ وَبِالْوَالِدَيْنِ إِحْسَانًا ۚ إِمَّا يَبْلُغَنَّ عِندَكَ الْكِبَرَ أَحَدُهُمَا أَوْ كِلَاهُمَا فَلَا تَقُل لَّهُمَا أُفٍّ وَلَا تَنْهَرْهُمَا وَقُل لَّهُمَا قَوْلًا كَرِيمًا﴾
                (سورۃ الإسراء: 23)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                اسلام میں والدین کے ساتھ حسن سلوک اور ان کی خدمت کو توحیدِ باری تعالیٰ کے فوراً بعد دوسرا سب سے عظیم فرض قرار دیا گیا ہے۔
                
                ★ نبوی ارشادات:
                1. ماں کا حقِ رفاقت:
                ایک صحابی نے رسول اللہ ﷺ سے دریافت کیا: "یا رسول اللہ! میرے حسنِ سلوک کا سب سے زیادہ حق دار کون ہے؟" آپ ﷺ نے فرمایا: "تمہاری ماں"۔ انہوں نے پوچھا: پھر کون؟ فرمایا: "تمہاری ماں"۔ انہوں نے پوچھا: پھر کون؟ فرمایا: "تمہاری ماں"۔ چوتھی بار پوچھا: پھر کون؟ تو فرمایا: "تمہارا باپ" (صحیح بخاری)۔
                
                2. رب کی رضا والدین کی رضا میں:
                نبی کریم ﷺ نے فرمایا: "پروردگار کی خوشنودی والد کی خوشنودی میں ہے، اور پروردگار کی ناراضگی والد کی ناراضگی میں ہے" (جامع ترمذی)۔
                
                ★ والدین کے لیے قرآنی دعا:
                ﴿رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا﴾
                "اے میرے رب! ان دونوں پر رحم فرما جیسا کہ انہوں نے بچپن میں میری پرورش فرمائی۔"
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Honoring parents (Birr al-Walidayn) is commanded by Allah immediately alongside His monotheistic worship, demonstrating its paramount importance.
                
                ★ Prophetic Wisdom:
                • The Mother's Triple Precedence: When asked who deserves one's best companionship, the Prophet (ﷺ) repeated "Your mother" three consecutive times before stating "Your father" (Sahih Bukhari).
                • Divine Pleasure: "The pleasure of the Lord lies in the pleasure of the parent, and the anger of the Lord lies in the anger of the parent" (Jami` at-Tirmidhi).
                • Never say "Uff" (even a sigh of annoyance) when they advance in age; treat them with dignity, softness, and continuous prayers.
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر نماز کے بعد اپنے والدین کے لیے رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا کی دعا کریں۔
                • دن میں کم از کم ایک بار مسکرا کر ان کی خیریت پوچھیں اور پیشانی چومیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الإسراء (17: 23-24)
                • صحیح البخاری: حدیث 5971
                • جامع الترمذی: حدیث 1899
                """.trimIndent()
            }

            q.hasTerm("رزق") || q.hasTerm("wealth") || q.hasTerm("rizq") || q.hasTerm("sustenance") || q.hasTerm("barakah") || q.hasTerm("debt") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿فَقُلْتُ اسْتَغْفِرُوا رَبَّكُمْ إِنَّهُ كَانَ غَفَّارًا ۝ يُرْسِلِ السَّمَاءَ عَلَيْكُم مِّدْرَارًا ۝ وَيُمْدِدْكُم بِأَمْوَالٍ وَبَنِينَ﴾
                (سورۃ نوح: 10-12)
                
                ﴿وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ﴾
                (سورۃ الطلاق: 2-3)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                رزق میں کشادگی، برکت اور معاشی تنگی سے نجات کے لیے قرآن و سنت نے دائمی روحانی و عملی تدابیر بیان فرمائی ہیں:
                
                ★ رزق میں برکت کے 4 سنہری نبوی اسباب:
                
                1. کثرتِ استغفار:
                حضرت نوح علیہ السلام نے اپنی قوم سے فرمایا تھا کہ اپنے رب سے معافی مانگو، وہ بارشیں بھی برسائے گا اور تمہارے اموال و اولاد میں بے پناہ برکت بھی عطا فرمائے گا۔
                
                2. تقویٰ اور سچا توکل:
                جو شخص اللہ سے ڈرتا ہے، اللہ اس کے لیے راستے کشادہ فرما دیتا ہے اور اسے ایسی جگہ سے رزق عطا کرتا ہے جہاں اس کا گمان بھی نہیں ہوتا۔
                
                3. صلہ رحمی (رشتہ داروں سے حسن سلوک):
                رسول اللہ ﷺ نے فرمایا: "جس شخص کو یہ بات پسند ہو کہ اس کے رزق میں فراخی کی جائے اور اس کی عمر دراز ہو، تو اسے چاہیے کہ وہ صلہ رحمی کرے" (صحیح بخاری)۔
                
                4. صدقہ و خیرات اور سورۃ الواقعہ کی تلاوت:
                صدقہ مال کو گھٹاتا نہیں بلکہ پاکیزہ اور محفوظ بناتا ہے۔ روزانہ رات کو سورۃ الواقعہ کی تلاوت فقر و فاقہ سے حفاظت کا سبب ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Practical Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                For financial barakah, halal abundance, and relief from debt, the Quran and Sunnah teach clear spiritual catalysts:
                
                ★ 4 Proven Spiritual Pillars of Sustenance:
                1. Abundant Istighfar: Seeking forgiveness opens celestial gates of rain, wealth, and blessings (Surah Nuh: 10-12).
                2. Taqwa & Unwavering Trust (Tawakkul): Fearing Allah grants unexpected exits from distress and sustenance from uncalculated sources.
                3. Kinship Ties (Silat ar-Rahim): The Prophet (ﷺ) declared that whoever loves to see their provision expanded and life prolonged must uphold ties with relatives (Sahih Bukhari).
                4. Regular Charity (Sadaqah): Giving charity purifies earnings and multiplies divine blessings.
                
                💡 عملی نکات (Actionable Takeaways):
                • روزانہ 100 مرتبہ "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ" پڑھیں۔
                • ہر روز رات کو سونے سے قبل سورۃ الواقعہ کی تلاوت کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ نوح (71: 10-12)
                • سورۃ الطلاق (65: 2-3)
                • صحیح البخاری: حدیث 2067
                """.trimIndent()
            }

            q.hasTerm("توبہ") || q.hasTerm("استغفار") || q.hasTerm("repentance") || q.hasTerm("forgiveness") || q.hasTerm("sin") || q.hasTerm("tawbah") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلٰى أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا ۚ إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ﴾
                (سورۃ الزمر: 53)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                اللہ تعالیٰ کی رحمت بے پایاں ہے اور وہ اپنے بندے کی سچی توبہ سے بے حد خوش ہوتا ہے۔ کوئی گناہ رب کی مغفرت سے بڑا نہیں ہو سکتا۔
                
                ★ توبۂ نصوح کی 4 بنیادی شرائط:
                1. گناہ کو فوری طور پر ترک کر دینا۔
                2. جو گناہ سرزد ہوا اس پر دل سے شرمندہ و نادم ہونا۔
                3. آئندہ کبھی اس گناہ کے قریب نہ جانے کا پختہ عزم کرنا۔
                4. حقوق العباد کی تلافی: اگر کسی بندے کا حق غصب کیا ہو یا دل دکھایا ہو تو اس کا حق لوٹانا یا معافی مانگنا۔
                
                ★ سید الاستغفار (مغفرت کی سب سے عظیم دعا):
                "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي، فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ"
                (صحیح بخاری: جو شخص یقین کے ساتھ اسے دن یا رات میں پڑھے، وہ اہل جنت میں سے ہوگا)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Practical Steps
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Never despair of Allah's infinite mercy. The Quran gives absolute assurance that sincere repentance completely erases all prior sins.
                
                ★ 4 Conditions of Sincere Repentance (Tawbah Nasuhah):
                1. Immediate cessation of the sinful act.
                2. Genuine, heartfelt remorse and sorrow over the transgression.
                3. A firm, resolute commitment never to return to that transgression.
                4. Restitution of rights: If a human right was violated, returning their right or seeking their forgiveness is mandatory.
                
                ★ Master Supplication (Sayyid al-Istighfar):
                Recite Sayyid al-Istighfar daily with conviction morning and evening as taught in Sahih Bukhari for guaranteed spiritual safety.
                
                💡 عملی نکات (Actionable Takeaways):
                • دو رکعت صلاۃ التوبہ پڑھ کر تنہائی میں گریہ زاری کریں۔
                • ہر صبح و شام ایک بار سید الاستغفار کا ورد کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ الزمر (39: 53)
                • صحیح البخاری: حدیث 6306 (سید الاستغفار)
                """.trimIndent()
            }

            q.hasTerm("آیت الکرسی") || q.hasTerm("kursi") || q.hasTerm("ayatul kursi") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿اللَّهُ لَا إِلٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ﴾
                (سورۃ البقرۃ: 255)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                آیت الکرسی کلامِ مجید کی سب سے عظیم ترین آیت ہے جس میں توحیدِ خالص، جلالِ الٰہی، اور رب کائنات کی ابدی حیات اور ہمہ گیر علم و قدرت کا مکمل بیان ہے۔
                
                ★ آیت الکرسی کے 3 بے مثال فضائل:
                
                1. قرآن کی عظیم ترین آیت:
                نبی کریم ﷺ نے ابی بن کعب رضی اللہ عنہ سے پوچھا: "قرآن کی سب سے عظیم آیت کون سی ہے؟" انہوں نے عرض کیا: "اللہ لا الٰہ الا ھو الحی القیوم"۔ آپ ﷺ نے ان کے سینے پر شفقت سے ہاتھ مارا اور فرمایا: "اے ابو منذر! تمہیں تمہارا علم مبارک ہو" (صحیح مسلم)۔
                
                2. جنت کا پروانہ:
                رسول اللہ ﷺ نے فرمایا: "جس شخص نے ہر فرض نماز کے بعد آیت الکرسی پڑھی، اس کو جنت میں داخل ہونے سے سوائے موت کے کوئی چیز نہیں روک سکتی" (سنن نسائی)۔
                
                3. شیطانی اثرات اور بلاؤں سے امان:
                رات کو سوتے وقت پڑھنے سے اللہ تعالیٰ کی طرف سے ایک محافظ فرشتہ مقرر ہو جاتا ہے اور صبح تک شیطان اس کے قریب نہیں آ سکتا (صحیح بخاری)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Virtues
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Ayat-ul-Kursi (The Verse of the Throne, 2:255) is the greatest single verse in the Holy Quran, containing pure monotheism (Tawheed), supreme majesty, and cosmic sovereignty.
                
                ★ 3 Extraordinary Virtues:
                1. The Greatest Quranic Verse: Affirmed directly by the Prophet (ﷺ) to Ubayy ibn Ka'b in Sahih Muslim.
                2. Guaranteed Pathway to Paradise: Reciting it after every obligatory prayer leaves only death between the believer and Jannah (Sunan An-Nasa'i).
                3. Absolute Nighttime Shield: Reciting it before sleep assigns a divine angelic guardian over you; no evil or devil can approach until dawn (Sahih Bukhari).
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر فرض نماز کے سلام پھیرنے کے بعد آیت الکرسی پڑھنے کی پختہ عادت بنائیں۔
                • بستر پر لیٹ کر تلاوت کریں تاکہ صبح تک حفاظت میں رہیں۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ (2: 255)
                • صحیح مسلم: حدیث 810
                • سنن النسائی الکبریٰ: حدیث 9848
                • صحیح البخاری: حدیث 2311
                """.trimIndent()
            }

            q.hasTerm("کہف") || q.hasTerm("kahf") || q.hasTerm("cave") || q.hasTerm("friday") || q.hasTerm("دجال") || q.hasTerm("dajjal") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿الْحَمْدُ لِلَّهِ الَّذِي أَنزَلَ عَلٰى عَبْدِهِ الْكِتَابَ وَلَمْ يَجْعَل لَّهُ عِوَجًا﴾
                (سورۃ الکہف: 1)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                سورۃ الکہف قرآن مجید کی 18ویں سورۃ ہے جس کی تلاوت جمعہ کے دن خصوصی طور پر سنتِ نبوی ہے۔
                
                ★ سورۃ الکہف کے عظیم فضائل:
                1. فتنۂ دجال سے حفاظت:
                رسول اللہ ﷺ نے فرمایا: "جس نے سورۃ الکہف کی ابتدائی دس آیات یاد کیں، وہ دجال کے فتنے سے محفوظ رہے گا" (صحیح مسلم)۔
                
                2. دونوں جمعوں کے درمیان نور:
                نبی کریم ﷺ نے فرمایا: "جس شخص نے جمعہ کے دن سورۃ الکہف پڑھی، اس کے لیے دونوں جمعوں کے درمیان ایک نور روشن کر دیا جاتا ہے" (سنن نسائی و بیہقی)۔
                
                ★ سورۃ الکہف کے 4 عظیم اسباق و آزمائشیں:
                1. فتنۂ دین (اصحابِ کہف کا واقعہ): ایمان کی حفاظت کے لیے سب کچھ چھوڑ دینا۔
                2. فتنۂ مال (باغ والوں کا قصہ): دولت اور تکبر پر شکر اور عاجزی کی فتح۔
                3. فتنۂ علم (حضرت موسیٰ اور خضر علیہما السلام): تقدیر کے مخفی فیصلوں پر صبر۔
                4. فتنۂ اقتدار و طاقت (ذوالقرنین کا واقعہ): عدل اور عاجزی کے ساتھ حکومت۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & 4 Great Lessons
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Surah Al-Kahf (Chapter 18) is recited every Friday across the Muslim world as a divine armor against the end-time tribulations of Dajjal.
                
                ★ 4 Great Trials & Their Antidotes:
                1. The Trial of Faith (Ashab al-Kahf): Standing firm for truth amidst societal corruption.
                2. The Trial of Wealth (The Two Gardens): Realizing all riches belong to Allah.
                3. The Trial of Knowledge (Musa & Al-Khidr): Humility before divine wisdom and destiny.
                4. The Trial of Power (Dhul-Qarnayn): Exercising justice and piety with authority.
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر جمعہ کو عصر سے قبل مکمل سورۃ الکہف کی تلاوت کا معمول بنائیں۔
                • ابتدائی دس آیات زبانی یاد کر کے روزانہ دہرائیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الکہف (18: 1-10)
                • صحیح مسلم: حدیث 809
                • سنن النسائی و السنن الکبریٰ للبیہقی
                """.trimIndent()
            }

            q.hasTerm("ملک") || q.hasTerm("mulk") || q.hasTerm("tabarak") || q.hasTerm("تبارک") || q.hasTerm("قبر") || q.hasTerm("grave") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلٰى كُلِّ شَيْءٍ قَدِيرٌ ۝ الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا﴾
                (سورۃ الملک: 1-2)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                سورۃ الملک (تبارک الذی) قرآن کریم کی وہ مبارک سورۃ ہے جو اپنے پڑھنے والے کے لیے عذابِ قبر سے ڈھال اور شفاعت کا ذریعہ بنتی ہے۔
                
                ★ سورۃ الملک کے فضائل:
                1. عذابِ قبر سے مانع (روکنے والی):
                رسول اللہ ﷺ نے فرمایا: "سورۃ الملک عذابِ قبر کو روکنے والی ہے، یہ اپنے پڑھنے والے کو قبر کے عذاب سے نجات دلاتی ہے" (جامع ترمذی)۔
                
                2. گناہوں کی بخشش تک شفاعت:
                نبی کریم ﷺ نے ارشاد فرمایا: "قرآن میں تیس آیات پر مشتمل ایک ایسی سورۃ ہے جو ایک شخص کے لیے اس وقت تک سفارش کرتی رہی یہاں تک کہ اس کی مغفرت کر دی گئی، اور وہ سورۃ تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ ہے" (جامع ترمذی و ابوداؤد)۔
                
                3. سنتِ نبوی:
                حضرت جابر رضی اللہ عنہ روایت کرتے ہیں کہ نبی اکرم ﷺ رات کو اس وقت تک نہیں سوتے تھے جب تک سورۃ السجدہ اور سورۃ الملک نہ پڑھ لیتے (جامع ترمذی)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Surah Al-Mulk (Chapter 67, 30 verses) is named "Al-Mani'ah" (The Preventer) because it protects its constant reciter from the punishment of the grave.
                
                ★ Prophetic Endorsements:
                • The 30-Verse Intercessor: The Prophet (ﷺ) told of a 30-verse chapter that perpetually intercedes on behalf of its reader until full forgiveness is bestowed.
                • Nightly Routine: The Prophet (ﷺ) would never sleep until he recited Surah Al-Mulk and Surah As-Sajdah.
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر رات سونے سے قبل سورۃ الملک پڑھنے کی عادت ڈالیں (محض 3 سے 4 منٹ لگتے ہیں)۔
                
                📌 حوالہ جات (References):
                • سورۃ الملک (67: 1-30)
                • جامع الترمذی: حدیث 2891
                • سنن ابی داؤد: حدیث 1400
                """.trimIndent()
            }

            q.hasTerm("یاسین") || q.hasTerm("yasin") || q.hasTerm("yaseen") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿يس ۝ وَالْقُرْآنِ الْحَكِيمِ ۝ إِنَّكَ لَمِنَ الْمُرْسَلِينَ ۝ عَلٰى صِرَاطٍ مُّسْتَقِيمٍ﴾
                (سورۃ یٰسٓ: 1-4)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                سورۃ یٰسٓ کو قرآن مجید کا دل (قلب القرآن) قرار دیا گیا ہے۔ اس میں توحید، رسالت، قیامت، اور بعث بعد الموت کے بنیادی عقائد کو نہایت مؤثر انداز میں بیان کیا گیا ہے۔
                
                ★ فضیلت و برکات:
                1. قلبِ قرآن:
                رسول اللہ ﷺ نے فرمایا: "بے شک ہر چیز کا ایک دل ہوتا ہے اور قرآن کا دل سورۃ یٰسٓ ہے" (جامع ترمذی)۔
                
                2. مغفرت کا سبب:
                نبی کریم ﷺ نے ارشاد فرمایا: "جس شخص نے اللہ کی رضا کی خاطر رات کو سورۃ یٰسٓ کی تلاوت کی، اس کی مغفرت کر دی جاتی ہے" (صحیح ابن حبان)۔
                
                3. نزع کے وقت آسانی:
                احادیث میں آتا ہے کہ قریب المرگ مریض کے پاس سورۃ یٰسٓ کی تلاوت کرنے سے روح نکلنے میں آسانی اور رحمت نازل ہوتی ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Spiritual Significance
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Surah Ya-Sin (Chapter 36) is revered as the Heart of the Quran, condensing the core theological pillars: pure Monotheism (Tawheed), Prophethood (Risalah), and the Resurrection (Akhirah).
                
                ★ Key Spiritual Benefits:
                • Divine Mercy & Forgiveness: Sincere night-time recitation for the sake of Allah brings comprehensive forgiveness of sins.
                • Ease during illness and passing: Reciting it for those nearing departure invites tranquility and angelic mercy.
                
                💡 عملی نکات (Actionable Takeaways):
                • صبح کی نماز کے بعد یا رات کو سونے سے قبل سورۃ یٰسٓ کی تلاوت کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ یٰسٓ (36: 1-83)
                • جامع الترمذی: حدیث 2887
                • سنن الدارمی: حدیث 3418
                """.trimIndent()
            }

            q.hasTerm("استخارہ") || q.hasTerm("istikhara") || q.hasTerm("guidance") || q.hasTerm("decision") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَشَاوِرْهُمْ فِي الْأَمْرِ ۖ فَإِذَا عَزَمْتَ فَتَوَكَّلْ عَلَى اللَّهِ ۚ إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ﴾
                (سورۃ آل عمران: 159)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                استخارہ کا لغوی معنی ہے "اللہ تعالیٰ سے خیر اور بھلائی طلب کرنا"۔ جب بھی شادی، نوکری، سفر یا کسی اہم جائز فیصلے میں تردد ہو تو سنتِ نبوی کے مطابق استخارہ کرنا چاہیے۔
                
                ★ نمازِ استخارہ کا مسنون طریقہ:
                1. دو رکعت نفل نماز استخارہ کی نیت سے پڑھیں (پہلی رکعت میں سورۃ الکافرون اور دوسری میں سورۃ الاخلاص پڑھنا مستحب ہے)۔
                2. سلام پھیرنے کے بعد اللہ کی حمد و ثنا اور درود شریف پڑھیں۔
                3. پھر نہایت عاجزی اور خشوع کے ساتھ مسنون دعائے استخارہ پڑھیں:
                
                "اللَّهُمَّ إِنِّي أَسْتَخِيرُكَ بِعِلْمِكَ، وَأَسْتَقْدِرُكَ بِقُدْرَتِكَ، وَأَسْأَلُكَ مِنْ فَضْلِكَ الْعَظِيمِ، فَإِنَّكَ تَقْدِرُ وَلَا أَقْدِرُ، وَتَعْلَمُ وَلَا أَعْلَمُ، وَأَنْتَ عَلَّامُ الْغُيُوبِ... "
                (اور جہاں "هَذَا الْأَمْرَ" آئے، وہاں اپنے مقصد یا کام کا دل میں خیال لائیں)۔
                
                ★ غلط فہمی کا ازالہ:
                استخارہ کے بعد خواب کا آنا یا سرخ و سبز رنگ کا دیکھنا شرعاً ہرگز ضروری نہیں ہے۔ استخارہ کا اصل نتیجہ یہ ہوتا ہے کہ اللہ تعالیٰ بندے کے دل کو خیر والے فیصلے پر مطمئن کر دیتا ہے اور اسباب آسان فرما دیتا ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Practical Method
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Salat al-Istikhara is the divine Prophetic method for seeking guidance when making any important permissible life choice (career, marriage, travel, relocation).
                
                ★ The Method:
                1. Pray 2 voluntary (Nafl) Rak'ahs with sincere concentration.
                2. After Tasleem, praise Allah, send Salawat on the Prophet (ﷺ), and recite the authentic Istikhara Dua recorded in Sahih Bukhari.
                3. State your specific affair at the designated portion.
                
                ★ Common Myth Cleared:
                Dreams or colored visions are not a requirement. Istikhara works through internal serenity, ease of circumstances, and divine facilitation towards the path of greatest benefit.
                
                💡 عملی نکات (Actionable Takeaways):
                • استخارہ سے قبل اپنے دل کو کسی ایک طرف کی زبردستی ضد سے خالی کریں۔
                • دعا کے بعد اللہ پر توکل کرتے ہوئے عملی قدم اٹھائیں۔
                
                📌 حوالہ جات (References):
                • سورۃ آل عمران (3: 159)
                • صحیح البخاری: حدیث 1162 (باب ما جاء في التطوع)
                """.trimIndent()
            }

            q.hasTerm("نظر") || q.hasTerm("evil eye") || q.hasTerm("hasad") || q.hasTerm("حسد") || q.hasTerm("ruqyah") || q.hasTerm("دم") || q.hasTerm("فلق") || q.hasTerm("معوذتین") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَإِن يَكَادُ الَّذِينَ كَفَرُوا لَيُزْلِقُونَكَ بِأَبْصَارِهِمْ لَمَّا سَمِعُوا الذِّكْرَ﴾
                (سورۃ القلم: 51)
                
                ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ... ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ﴾
                (سورۃ الفلق: 1-5)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                نظرِ بد (العین) اور حسد ایک برحق حقیقت ہے جس کا اثر قرآن و حدیث سے ثابت ہے۔
                
                ★ نبوی ارشادات:
                1. نظرِ بد برحق ہے:
                رسول اللہ ﷺ نے فرمایا: "نظرِ بد کا لگنا برحق ہے، اور اگر کوئی چیز تقدیر پر سبقت لے جا سکتی تو وہ نظرِ بد ہوتی" (صحیح مسلم)۔
                
                2. ماشاء اللہ تبارک اللہ کی دعا:
                جب بھی کسی کی کوئی اچھی چیز دیکھیں یا اپنی کوئی نعمت پسند آئے تو کہیں: "مَا شَاءَ اللَّهُ لَا قُوَّةَ إِلَّا بِاللَّهِ، اللَّهُمَّ بَارِكْ فِيهِ"۔
                
                ★ مسنون رقیہ (دم کرنے کا طریقہ):
                • سورۃ الفاتحہ، آیت الکرسی، سورۃ الاخلاص، سورۃ الفلق اور سورۃ الناس تین تین بار پڑھ کر ہاتھوں پر پھونک کر پورے جسم پر پھیریں۔
                • نبوی دعا: "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّةِ مِنْ كُلِّ شَيْطَانٍ وَهَامَّةٍ، وَمِنْ كُلِّ عَيْنٍ لَامَّةٍ" (صحیح بخاری)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Authentic Remedies
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                The evil eye (Al-'Ayn) and envy (Hasad) are acknowledged in Islamic theology as real metaphysical afflictions.
                
                ★ Prophetic Protection:
                • The Prophet (ﷺ) confirmed: "The evil eye is real, and if anything were to overtake destiny, it would be the evil eye" (Sahih Muslim).
                • Recite the Mu'awwidhatayn (Surah Al-Falaq and Surah An-Nas) alongside Ayat-ul-Kursi daily morning and evening.
                • Invoke Barakah: Always say "Ma sha' Allah, Barak Allahu feek" whenever admiring someone or something.
                
                💡 عملی نکات (Actionable Takeaways):
                • صبح و شام کے مسنون اذکار کی پابندی کریں جو مومن کے لیے ناقابلِ تسخیر قلعہ ہیں۔
                • بچوں پر روزانہ رات کو معوذتین پڑھ کر دم کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ القلم (68: 51)
                • سورۃ الفلق (113: 1-5)
                • صحیح مسلم: حدیث 2188
                • صحیح البخاری: حدیث 3371
                """.trimIndent()
            }

            q.hasTerm("درود") || q.hasTerm("salawat") || q.hasTerm("darood") || q.hasTerm("نبی") || q.hasTerm("prophet") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا﴾
                (سورۃ الأحزاب: 56)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                حضور خاتم النبیین ﷺ پر درود و سلام بھیجنا بارگاہِ الٰہی میں وہ عظیم الشان عبادت ہے جسے خود رب کائنات اور اس کے مقرب فرشتے انجام دیتے ہیں اور پھر اہل ایمان کو اس کا حکم دیا گیا۔
                
                ★ درود شریف کے فضائل:
                1. دس رحمتیں، دس گناہ معاف، دس درجات بلند:
                رسول اللہ ﷺ نے فرمایا: "جس نے مجھ پر ایک بار درود بھیجا، اللہ تعالیٰ اس پر دس رحمتیں نازل فرماتا ہے، اس کے دس گناہ مٹا دیتا ہے، اور اس کے دس درجات بلند فرما دیتا ہے" (سنن نسائی)۔
                
                2. تمام غموں کی کفایت اور گناہوں کی مغفرت:
                حضرت ابی بن کعب رضی اللہ عنہ نے عرض کیا کہ میں اپنا سارا وقت آپ پر درود بھیجنے میں وقف کر دوں گا، تو آپ ﷺ نے فرمایا: "تب تمہارے سارے غم و فکر دور کر دیے جائیں گے اور تمہارے گناہ بخش دیے جائیں گے" (جامع ترمذی)۔
                
                3. جمعہ کے دن کی خاص برکت:
                نبی اکرم ﷺ نے فرمایا: "جمعہ کے دن مجھ پر کثرت سے درود پڑھا کرو، کیونکہ تمہارا درود مجھ پر پیش کیا جاتا ہے" (سنن ابوداؤد)۔
                
                ★ سب سے افضل درود: درودِ ابراہیمی ہے جو نماز کے قعدہ میں پڑھا جاتا ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Divine Merits
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Sending blessings upon the Prophet Muhammad (ﷺ) (Salawat) is uniquely exalted because Allah Almighty begins by practicing it Himself before commanding the believers to follow.
                
                ★ Transformative Virtues:
                • 10 Blessings for 1 Salawat: Raising ten spiritual ranks and forgiving ten faults (Sunan An-Nasa'i).
                • Eradication of Worries: Dedicating one's supplication time to Salawat guarantees relief from all worldly griefs and complete forgiveness of sins (Jami` at-Tirmidhi).
                • Highest Form: Durood-e-Ibrahimi, recited in the final Tashahhud of prayer.
                
                💡 عملی نکات (Actionable Takeaways):
                • روزانہ کم از کم 100 بار درود شریف پڑھنے کا ورد بنائیں۔
                • جمعہ کے دن کثرت سے درود پاک پڑھیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الأحزاب (33: 56)
                • سنن النسائی: حدیث 1297
                • جامع الترمذی: حدیث 2457
                • سنن ابی داؤد: حدیث 1047
                """.trimIndent()
            }

            q.hasTerm("روزہ") || q.hasTerm("رمضان") || q.hasTerm("fasting") || q.hasTerm("roza") || q.hasTerm("ramadan") || q.hasTerm("iftar") || q.hasTerm("sehri") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا كُتِبَ عَلَيْكُمُ الصِّيَامُ كَمَا كُتِبَ عَلَى الَّذِينَ مِن قَبْلِكُمْ لَعَلَّكُمْ تَتَّقُونَ﴾
                (سورۃ البقرۃ: 183)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                روزہ اسلام کا تیسرا بنیادی رکن ہے جو انسان کے نفس کو پاکیزہ بناتا ہے اور اس کے دل میں تقویٰ اور خوفِ خدا پیدا کرتا ہے۔
                
                ★ روزے کی روحانی فضیلت:
                1. اللہ تعالیٰ کا خصوصی انعام (حدیثِ قدسی):
                رسول اللہ ﷺ نے فرمایا کہ اللہ رب العزت فرماتا ہے: "روزہ خالص میرے لیے ہے اور میں ہی اس کا بدلہ عطا کروں گا" (صحیح بخاری)۔
                
                2. بابُ الرّیان:
                جنت کا ایک خاص دروازہ ہے جسے "الرّیان" کہا جاتا ہے، قیامت کے دن اس دروازے سے صرف روزہ دار داخل ہوں گے (صحیح بخاری)۔
                
                3. افطار کے وقت دعا کی قبولیت:
                افطار کے وقت روزہ دار کی دعا رد نہیں کی جاتی۔
                
                ★ مسنون افطار دعا:
                "ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ"
                (پیاس چلی گئی، رگیں تر ہو گئیں اور اجر ثابت ہو گیا اگر اللہ نے چاہا - سنن ابوداؤد)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Spiritual Essence
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Fasting (Sawm) in Ramadan is a sublime training of the human soul to transcend physical impulses and cultivate God-consciousness (Taqwa).
                
                ★ Hadith Qudsi Majesty:
                Allah declares: "Fasting is exclusively for Me, and I Myself shall reward it" (Sahih Bukhari).
                
                ★ The Gate of Rayyan:
                A magnificent dedicated celestial portal in Paradise through which only the persistent fasters shall enter on the Day of Judgment.
                
                💡 عملی نکات (Actionable Takeaways):
                • سحری لازماً کھائیں کیونکہ اس میں برکت ہے (صحیح بخاری)۔
                • روزے کی حالت میں جھوٹ، غیبت اور غصے سے مکمل پرہیز کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ (2: 183-185)
                • صحیح البخاری: حدیث 1894
                • سنن ابی داؤد: حدیث 2357
                """.trimIndent()
            }

            q.hasTerm("زکوۃ") || q.hasTerm("زکوٰۃ") || q.hasTerm("zakat") || q.hasTerm("charity") || q.hasTerm("نصاب") || q.hasTerm("nisab") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَأَقِيمُوا الصَّلَاةَ وَآتُوا الزَّكَاةَ وَارْكَعُوا مَعَ الرَّاكِعِينَ﴾
                (سورۃ البقرۃ: 43)
                
                ﴿إِنَّمَا الصَّدَقَاتُ لِلْفُقَرَاءِ وَالْمَسَاكِينِ وَالْعَامِلِينَ عَلَيْهَا وَالْمُؤَلَّفَةِ قُلُوبُهُمْ وَفِي الرِّقَابِ وَالْغَارِمِينَ وَفِي سَبِيلِ اللَّهِ وَابْنِ السَّبِيلِ﴾
                (سورۃ التوبۃ: 60)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                زکوٰۃ اسلام کا ایک اہم مالیاتی ستون ہے جو مال کو پاکیزہ بناتا ہے، معاشرے سے فقر و افلاس کا خاتمہ کرتا ہے، اور غریبوں کی عزتِ نفس کی حفاظت کرتا ہے۔
                
                ★ زکوٰۃ کا نصاب و شرح:
                1. نصابِ زکوٰۃ:
                • سونا: ساڑھے سات تولے (تقریباً 87.48 گرام)
                • چاندی: باون تولے ساڑھے پانچ ماشے (تقریباً 612.36 گرام) یا اس مالیت کے برابر نقد رقم یا تجارتی مال۔
                2. شرح: پورے سال نصاب پر ملکیت برقرار رہنے پر کل مالیت کا 2.5% (ڈھائی فیصد) زکوٰۃ ادا کرنا فرض ہے۔
                
                ★ زکوٰۃ کے 8 قرآنی مصارف (سورۃ التوبہ: 60):
                فقراء، مساکین، زکوٰۃ جمع کرنے والے عاملین، تالیفِ قلب، گردنیں چھڑانے (قیدیوں/غلاموں)، مقروضین، فی سبیل اللہ، اور مسافر۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Rules
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Zakat is the compulsory third pillar of Islam that purifies wealth and guarantees socio-economic justice.
                
                ★ Nisab Threshold:
                • Gold: 87.48 grams (7.5 tolas)
                • Silver: 612.36 grams (52.5 tolas), or equivalent cash/business inventory owned for one full lunar year (Hawl).
                • Compulsory Rate: 2.5% on qualifying surplus net liquid assets.
                
                ★ 8 Quranic Categories of Recipients (9:60):
                The poor, the destitute, Zakat administrators, reconciliation of hearts, freeing bondsmen, debtors, in the path of Allah, and stranded travelers.
                
                💡 عملی نکات (Actionable Takeaways):
                • اپنے قریبی مستحق رشتہ داروں کو ترجیح دیں کیونکہ اس میں دوہرا اجر ہے (زکوٰۃ اور صلہ رحمی)۔
                • مال میں سے سچے دل سے زکوٰۃ نکالیں تاکہ بقیہ مال اللہ کی حفاظت میں آ جائے۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ (2: 43)
                • سورۃ التوبۃ (9: 60)
                • صحیح البخاری: حدیث 1395
                """.trimIndent()
            }

            q.hasTerm("حلال") || q.hasTerm("حرام") || q.hasTerm("سود") || q.hasTerm("riba") || q.hasTerm("interest") || q.hasTerm("halal") || q.hasTerm("earning") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿يَا أَيُّهَا النَّاسُ كُلُوا مِمَّا فِي الْأَرْضِ حَلَالًا طَيِّبًا وَلَا تَتَّبِعُوا خُطُوَاتِ الشَّيْطَانِ﴾
                (سورۃ البقرۃ: 168)
                
                ﴿وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا﴾
                (سورۃ البقرۃ: 275)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                اسلام میں پاکیزہ اور حلال روزی کمانا فرض عبادات کے بعد ایک عظیم فریضہ قرار دیا گیا ہے۔ لقمۂ حلال جسم و روح میں نور پیدا کرتا ہے جبکہ حرام لقمہ دعاؤں کی قبولیت میں سب سے بڑی رکاوٹ بنتا ہے۔
                
                ★ حلال کمائی اور دعاؤں کی قبولیت:
                رسول اللہ ﷺ نے ایک ایسے مسافر کا تذکرہ فرمایا جو طویل سفر طے کر کے آسمان کی طرف ہاتھ اٹھا کر "یا رب! یا رب!" کی صدائیں لگاتا ہے، لیکن:
                "اس کا کھانا حرام ہے، پینا حرام ہے، لباس حرام ہے اور اس کی پرورش حرام سے ہوئی ہے، تو اس کی دعا کیسے قبول ہو سکتی ہے؟" (صحیح مسلم)۔
                
                ★ سود (ربا) کی سنگینی:
                قرآن مجید میں سود خور کے خلاف اللہ اور اس کے رسول کی طرف سے اعلانِ جنگ کا حکم دیا گیا ہے (سورۃ البقرہ: 279)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Ethical Pillars
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Halal sustenance is the prerequisite for spiritual elevation and acceptance of Duas in Islam.
                
                ★ The Spiritual Nexus of Halal Food:
                The Prophet (ﷺ) described a disheveled traveler desperately calling to Allah, yet his supplication was rejected because his food, drink, and income were derived from Haram (Sahih Muslim).
                
                ★ Total Rejection of Riba (Usury/Interest):
                Islam strictly prohibits interest because it exploits the vulnerable and damages social welfare.
                
                💡 عملی نکات (Actionable Takeaways):
                • کاروبار اور نوکری میں امانت داری اور سچائی کو لازم پکڑیں۔
                • ہر قسم کے مشتبہ اور سودی لین دین سے مکمل دوری اختیار کریں۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ (2: 168, 275-279)
                • صحیح مسلم: حدیث 1015
                """.trimIndent()
            }

            q.hasTerm("اخلاق") || q.hasTerm("غصہ") || q.hasTerm("anger") || q.hasTerm("character") || q.hasTerm("akhlaq") || q.hasTerm("forgive") || q.hasTerm("معاف") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَالْكَاظِمِينَ الْغَيْظَ وَالْعَافِينَ عَنِ النَّاسِ ۗ وَاللَّهُ يُحِبُّ الْمُحْسِنِينَ﴾
                (سورۃ آل عمران: 134)
                
                ﴿وَإِنَّكَ لَعَلٰى خُلُقٍ عَظِيمٍ﴾
                (سورۃ القلم: 4)
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                حسنِ اخلاق اسلام کا نچوڑ اور ترازو میں سب سے بھاری نیکی ہے۔ غصے پر قابو پانا اور لوگوں کو معاف کرنا اللہ کے مقرب بندوں کا شیوہ ہے۔
                
                ★ نبوی ارشادات:
                1. اصل بہادر کون؟
                رسول اللہ ﷺ نے فرمایا: "پہلوان وہ نہیں جو دوسرے کو پچھاڑ دے، بلکہ اصل طاقتور وہ ہے جو غصے کے وقت اپنے نفس پر قابو رکھے" (صحیح بخاری)۔
                
                2. غصہ ٹھنڈا کرنے کا نبوی علاج:
                • "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ" پڑھیں۔
                • اگر کھڑے ہوں تو بیٹھ جائیں، اور اگر بیٹھے ہوں تو لیٹ جائیں (سنن ابوداؤد)۔
                • ٹھنڈے پانی سے وضو کریں کیونکہ غصہ آگ سے ہے اور آگ کو پانی بجھاتا ہے۔
                
                3. حسنِ اخلاق کا وزن:
                قیامت کے دن مؤمن کے ترازو میں حسنِ اخلاق سے زیادہ بھاری کوئی چیز نہیں ہو گی (جامع ترمذی)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Noble character (Husn al-Khuluq) and emotional self-mastery over wrath are among the heaviest deeds on the scales of the Hereafter.
                
                ★ The True Strong Person:
                The Prophet (ﷺ) declared: "The strong is not the one who overcomes people by his physical strength, but the one who controls himself while in anger" (Sahih Bukhari).
                
                ★ Prophetic Antidotes for Anger:
                1. Seek refuge: Say "A'udhu billahi minash-shaytanir-rajeem".
                2. Change posture: Sit down if standing; lie down if sitting.
                3. Perform fresh Wudu to extinguish the emotional flame.
                
                💡 عملی نکات (Actionable Takeaways):
                • غصے کے لمحے میں خاموشی اختیار کریں اور کوئی فیصلہ نہ لیں۔
                • دوسروں کی لغزشوں کو معاف کر کے اللہ سے اپنی معافی کی امید رکھیں۔
                
                📌 حوالہ جات (References):
                • سورۃ آل عمران (3: 134)
                • صحیح البخاری: حدیث 6114
                • جامع الترمذی: حدیث 2002
                """.trimIndent()
            }

            q.hasTerm("نیند") || q.hasTerm("بے خوابی") || q.hasTerm("سونے") ||
                q.hasTerm("neend") || q.hasTerm("nind") ||
                q.hasTerm("sleep") || q.hasTerm("insomnia") || q.hasTerm("sona") || q.hasTerm("sone") ||
                (q.hasTerm("rat") && q.hasTerm("ko")) || (q.hasTerm("raat") && q.hasTerm("ko")) -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَجَعَلْنَا نَوْمَكُمْ سُبَاتًا﴾ (سورۃ النبأ [78:9])
                ترجمہ کنزالایمان: اور تمہاری نیند کو آرام بنایا۔
                
                ﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾ (سورۃ الرعد [13:28])
                ترجمہ کنزالایمان: سن لو! اللہ کی یاد ہی میں دلوں کا چین ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 رات کو پُرسکون نیند اور بے خوابی کا نبوی و قرآنی علاج
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                اگر رات کو نیند نہ آتی ہو، بے چینی ہو یا خیالات آتے ہوں تو رسول اللہ ﷺ کی تعلیم کردہ یہ مسنون دعائیں اور اعمال اختیار کریں، ان شاء اللہ چند منٹوں میں گہری اور پُرسکون نیند آ جائے گی:
                
                ★ ۱۔ بے خوابی (نیند نہ آنے) کی خاص نبوی دعا:
                حضرت خالد بن ولید رضی اللہ عنہ نے عرض کیا: یا رسول اللہ ﷺ! مجھے رات کو نیند نہیں آتی (بے خوابی رہتی ہے)۔ آپ ﷺ نے فرمایا کہ جب بستر پر جاؤ تو یہ دعا پڑھو (جامع ترمذی: 3523):
                ﴿اللَّهُمَّ رَبَّ السَّمَاوَاتِ السَّبْعِ وَمَا أَظَلَّتْ، وَرَبَّ الْأَرَضِينَ وَمَا أَقَلَّتْ، وَرَبَّ الشَّيَاطِينِ وَمَا أَضَلَّتْ، كُنْ لِي جَارًا مِنْ شَرِّ خَلْقِكَ كُلِّهِمْ جَمِيعًا أَنْ يَفْرُطَ عَلَيَّ أَحَدٌ مِنْهُمْ أَوْ أَنْ يَبْغِيَ، عَزَّ جَارُكَ، وَجَلَّ ثَنَاؤُكَ، وَلَا إِلَهَ غَيْرُكَ﴾
                • ترجمہ: اے اللہ! ساتوں آسمانوں اور جن پر ان کا سایہ ہے ان کے رب، زمینوں اور جنہیں وہ اٹھائے ہوئے ہیں ان کے رب، آپ اپنی تمام مخلوق کے شر سے مجھے اپنی پناہ میں لے لیجیے، تیری پناہ غالب ہے اور تیری ثنا بلند ہے اور تیرے سوا کوئی معبود نہیں۔
                
                ★ ۲۔ سونے سے پہلے کے ۵ مسنون نبوی اعمال:
                • وضو کر کے دائیں کروٹ لیٹنا: سونے سے پہلے نماز جیسا وضو کریں اور بستر کو ۳ بار جھاڑ کر دائیں کروٹ پر لیٹیں (صحیح بخاری: 247)۔
                • آیت الکرسی [2:255] پڑھنا: سونے سے پہلے ۱ بار آیت الکرسی پڑھیں، صبح تک اللہ کی طرف سے ایک محافظ فرشتہ مقرر رہتا ہے اور شیطان قریب نہیں آ سکتا (صحیح بخاری: 2311)۔
                • سورۃ الملک [67:1] اور سورۃ البقرہ کی آخری دو آیات [2:285]: رات کو سورۃ الملک اور آمن الرسول پڑھنا سکون اور حفاظت کا باعث ہے۔
                • تسبیحِ فاطمی: بستر پر لیٹ کر ۳۳ بار سُبْحَانَ اللَّهِ، ۳۳ بار الْحَمْدُ لِلَّهِ، اور ۳۴ بار اللَّهُ أَكْبَرُ پڑھیں — اس سے جسمانی و ذہنی تھکن دور ہوتی ہے (صحیح بخاری: 5361)۔
                • تینوں قل کا حصار: سورۃ الاخلاص [112:1]، سورۃ الفلق [113:1] اور سورۃ الناس [114:1] پڑھ کر دونوں ہتھیلیوں پر دم کریں اور سر، چہرے اور پورے جسم پر ۳ بار پھیریں (صحیح بخاری: 5017)۔
                • سونے کی مسنون دعا: ﴿اللَّهُمَّ بِاسْمِكَ أَمُوتُ وَأَحْيَا﴾ (اے اللہ! میں تیرے ہی نام کے ساتھ سوتا اور جاگتا ہوں)۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 Roman Urdu & English Action Plan for Restful Sleep
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                ★ Roman Urdu خلاصہ (Agar Raat Ko Neend Na Aaye):
                1. Sone se pehle taaza Wudu (Wazu) karein aur bistar ko 3 baar jhaad kar seedhi (right) karwat letein.
                2. 1 martaba Ayat-ul-Kursi [2:255] aur Surah Al-Baqarah ki aakhri 2 aayatein [2:285] parhein.
                3. Tasbih-e-Fatimi (33 baar SubhanAllah, 33 baar Alhamdulillah, 34 baar Allahu Akbar) parhein.
                4. Surah Ikhlas [112:1], Surah Falaq [113:1] aur Surah Naas [114:1] parh kar haathon par dam karein aur jism par 3 baar pherein.
                5. Mobile screen sone se 20 minute pehle band kar dein aur dil mein "Ya Allah, Ya Salam" ka wird karte hue aankhein band karein.
                
                📌 حوالہ جات (References):
                • سورۃ النبأ [78:9] • سورۃ الرعد [13:28] • آیت الکرسی [2:255] • سورۃ الملک [67:1]
                • جامع الترمذی: حدیث 3523 • صحیح البخاری: 2311, 5017, 5361
                """.trimIndent()
            }

            q.hasTerm("بیمار") || q.hasTerm("شفا") || q.hasTerm("درد") || q.hasTerm("صحت") ||
                q.hasTerm("bimari") || q.hasTerm("shifa") || q.hasTerm("dard") || q.hasTerm("sick") || q.hasTerm("heal") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ﴾ (سورۃ الشعراء [26:80])
                ترجمہ کنزالایمان: اور جب میں بیمار ہوں تو وہی مجھے شفا دیتا ہے۔
                
                ﴿وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ﴾ (سورۃ الإسراء [17:82])
                ترجمہ کنزالایمان: اور ہم قرآن میں اتارتے ہیں وہ چیز جو ایمان والوں کے لیے شفا اور رحمت ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 شفا اور بیماری و درد سے نجات کی مسنون نبوی دعائیں
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                ★ ۱۔ جسم کے کسی حصے میں درد یا تکلیف کا نبوی دم (صحیح مسلم: 2202):
                جہاں درد ہو وہاں دایاں ہاتھ رکھ کر ۳ بار ﴿بِسْمِ اللَّهِ﴾ کہیں اور ۷ بار یہ دعا پڑھیں:
                ﴿أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ﴾
                (میں اللہ کی ذات اور اس کی قدرت کی پناہ لیتا ہوں اس تکلیف کے شر سے جو میں محسوس کر رہا ہوں اور جس کا مجھے اندیشہ ہے)۔
                
                ★ ۲۔ کامل شفا کی جامع نبوی دعا (صحیح بخاری: 5675):
                ﴿اللَّهُمَّ رَبَّ النَّاسِ، أَذْهِبِ الْبَأْسَ، اشْفِ أَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا﴾
                (اے اللہ! انسانوں کے رب! تکلیف کو دور فرما دے اور شفا عطا فرما، تو ہی شفا دینے والا ہے، ایسی شفا عطا فرما جو کوئی بیماری باقی نہ چھوڑے)۔
                
                ★ ۳۔ قرآنی آیاتِ شفا کا دم:
                • سورۃ الفاتحہ [1:1] (کامل شفا کے لیے ۷ بار پڑھ کر پانی پر دم کر کے پئیں)۔
                • آیت الکرسی [2:255] اور سورۃ الاخلاص، الفلق اور الناس [112:1]۔
                
                📌 حوالہ جات (References):
                • سورۃ الفاتحہ [1:1] • سورۃ الإسراء [17:82] • سورۃ الشعراء [26:80] • صحیح البخاری: 5675 • صحیح مسلم: 2202
                """.trimIndent()
            }

            q.hasTerm("غم") || q.hasTerm("پریشانی") || q.hasTerm("سکون") || q.hasTerm("pareshani") || q.hasTerm("sukoon") || q.hasTerm("gham") || q.hasTerm("tension") || q.hasTerm("sad") || q.hasTerm("peace") || q.hasTerm("depress") || q.hasTerm("anxiety") || q.hasTerm("stress") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾
                (سورۃ الرعد [13:28])
                
                ﴿لَّا إِلٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ﴾
                (سورۃ الأنبیاء [21:87])
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 اردو تشریح و روحانی رہنمائی (Urdu Guidance)
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                دل کا سکون اور غم و اندوہ کا مداوا صرف اور صرف اللہ تعالیٰ کی یاد اور اس کے دربار میں التجائیں کرنے میں ہے۔
                
                ★ پریشانی اور ڈپریشن کے لیے مسنون نبوی دعائیں:
                
                1. دعائے حضرت یونس علیہ السلام (آیت کریمہ):
                رسول اللہ ﷺ نے فرمایا: "مچھلی والے پیغمبر کی یہ دعا جو انہوں نے مچھلی کے پیٹ میں کی تھی، کوئی بھی مسلمان کسی بھی مصیبت میں اس دعا کے ذریعے التجا کرے گا تو اللہ تعالیٰ ضرور اس کی مشکل کشائی فرمائے گا" (جامع ترمذی)۔
                
                2. غم و فکر سے پناہ کی نبوی دعا:
                "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ، وَغَلَبَةِ الرِّجَالِ"
                (اے اللہ! میں غم، فکر، عاجزی، سستی، بخل، بزدلی، قرض کے بوجھ اور لوگوں کے غلبے سے تیری پناہ مانگتا ہوں - صحیح بخاری)۔
                
                3. عملی مشورہ:
                تازہ وضو کر کے دو رکعت نماز پڑھیں اور تنہائی میں اپنے رب کے سامنے سجدہ ریز ہو کر دل کی بات رکھ دیں۔ وہ شہ رگ سے بھی زیادہ قریب ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Healing Supplications
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Spiritual tranquility and freedom from psychological grief and anxiety are grounded in the continuous remembrance of Allah:
                
                ★ Prophetic Remedies for Anxiety & Distress:
                1. The Supplication of Prophet Yunus (Peace be upon him):
                "La ilaha illa Anta, Subhanaka inni kuntu minaz-zalimeen" (Surah Al-Anbiya [21:87]). The Prophet (ﷺ) testified that no distressed believer calls upon Allah with these words except that relief is granted.
                2. Prophetic Refuge from Grief and Worry:
                Recite the authentic supplication against anxiety, debt, and helplessness recorded in Sahih Bukhari.
                3. Practical Spiritual Action:
                Perform fresh Wudu, pray two voluntary Rak'ahs, and speak intimately to your Creator in Sujud.
                
                💡 عملی نکات (Actionable Takeaways):
                • روزانہ صبح و شام آیت کریمہ کا ورد کریں۔
                • مصلے پر بیٹھ کر اپنا سارا درد اپنے خالق کو بتائیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الرعد [13:28]
                • سورۃ الأنبیاء [21:87]
                • جامع الترمذی: حدیث 3505
                • صحیح البخاری: حدیث 2893
                """.trimIndent()
            }

            q.hasTerm("وراثت") || q.hasTerm("میراث") || q.hasTerm("mirath") || q.hasTerm("inheritance") || q.hasTerm("ترکہ") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ⚖️ الجواب بعون الملک الوھاب (دارالافتاء • علم الفرائض و وراثت):
                
                ﴿يُوصِيكُمُ اللَّهُ فِي أَوْلَادِكُمْ ۖ لِلذَّكَرِ مِثْلُ حَظِّ الْأُنثَيَيْنِ﴾
                (سورۃ النساء [4:11])
                اردو ترجمہ: اللہ تمہیں تمہاری اولاد کے بارے میں حکم دیتا ہے کہ بیٹے کا حصہ دو بیٹیوں کے برابر ہے۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 تقسیمِ وراثت (میراث) کے شرعی اصول و حصے
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                اسلام میں میت کے ترکے (جائیداد و مال) کی تقسیم کے ۴ مراتب ہیں:
                ۱۔ تجہیز و تکفین کے واجب اخراجات۔
                ۲۔ میت کے ذمے واجب الادا قرض (بشمول بیوی کا غیر ادا شدہ حقِ مہر)۔
                ۳۔ جائز وصیت کا نفاذ (کل بقیہ ترکے کے ایک تہائی 1/3 کی حد تک، غیر وارث کے لیے)۔
                ۴۔ بقیہ مال کی قرآنی ورثاء میں شرعی تقسیم۔
                
                ★ اہم قرآنی حصے (سورۃ النساء [4:11-12]):
                • والدین کا حصہ: میت کی اولاد موجود ہو تو ماں اور باپ دونوں کو چھٹا حصہ (1/6 + 1/6) ملے گا۔
                • بیوی کا حصہ: اولاد ہونے کی صورت میں آٹھواں حصہ (1/8 / ۱۲.۵٪)، اور اولاد نہ ہونے کی صورت میں چوتھا حصہ (1/4 / ۲۵٪)۔
                • شوہر کا حصہ: اولاد ہونے کی صورت میں چوتھا حصہ (1/4)، اور اولاد نہ ہونے کی صورت میں آدھا ترکہ (1/2)۔
                • بیٹے اور بیٹیاں: والدین اور شریکِ حیات کے مقررہ حصے نکالنے کے بعد باقی مال بیٹوں اور بیٹیوں میں ﴿لِلذَّكَرِ مِثْلُ حَظِّ الْأُنثَيَيْنِ﴾ کے اصول کے مطابق تقسیم ہوگا (یعنی ۱ بیٹے کو ۲ بیٹیوں کے برابر حصہ ملے گا)۔
                • صرف بیٹیاں ہوں (بیٹا نہ ہو): ایک بیٹی ہو تو نصف (1/2)، اور دو یا زائد بیٹیاں ہوں تو دو تہائی (2/3)۔
                
                ⚠️ شرعی تنبیہ: بہنوں یا بیٹیوں کو وراثت کے شرعی حصے سے محروم کرنا کبیرہ گناہ اور حدود اللہ سے تجاوز ہے (سورۃ النساء [4:13-14])۔
                
                واللہ تعالیٰ اعلم بالصواب۔
                
                📌 حوالہ جات (References):
                • سورۃ النساء [4:11] • سورۃ النساء [4:12] • سورۃ النساء [4:176] • صحیح البخاری: حدیث 6732 (کتاب الفرائض)
                """.trimIndent()
            }

            q.hasTerm("نکاح") || q.hasTerm("مہر") || q.hasTerm("طلاق") || q.hasTerm("خلع") ||
                q.hasTerm("nikah") || q.hasTerm("mahr") || q.hasTerm("talaq") || q.hasTerm("حلال تجارت") ||
                q.hasTerm("کاروبار") || q.hasTerm("سود") || q.hasTerm("فری لانسنگ") -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ⚖️ الجواب بعون الملک الوھاب (دارالافتاء • عائلی و تجارتی فقہی احکام):
                
                ﴿وَأَحَلَّ اللَّهُ الْبَيْعَ وَحَرَّمَ الرِّبَا﴾ (سورۃ البقرۃ [2:275])
                ﴿وَآتُوا النِّسَاءَ صَدُقَاتِهِنَّ نِحْلَةً﴾ (سورۃ النساء [4:4])
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 ۱۔ نکاح، حقِ مہر اور عائلی زندگی کے شرعی احکام
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                • ارکانِ نکاح: ایجاب و قبول اور دو عاقل و بالغ مسلمان مرد گواہوں (یا ایک مرد اور دو عورتوں) کی مجلسِ نکاح میں موجودگی شرط ہے۔
                • حقِ مہر: مہر بیوی کا واجب شرعی حق ہے (سورۃ النساء [4:4])۔ کم از کم مہرِ شرعی دس درہم (تقریباً 30.618 گرام چاندی کی مالیت) ہے، اور مہرِ فاطمی سنت ہے۔
                • طلاق سے متعلق اہم شرعی حکم: غصے یا جھگڑے میں بیک وقت تین طلاقیں دینا سخت گناہ اور بدعت ہے، لہٰذا معاملات کو صلح، حکمت اور شریعت کے دائرے میں حل کیا جائے (سورۃ الطلاق [65:1])۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 ۲۔ حلال تجارت، فری لانسنگ اور جدید کاروبار کے اصول
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                • حلال کمائی کی شرائط: کاروبار میں دھوکہ دہی (غرر)، جھوٹ، ناپ تول میں کمی اور سود (ربا) سے کلی اجتناب فرض ہے۔
                • آن لائن کاروبار و فری لانسنگ: جائز سافٹ ویئر، ڈیزائننگ، تدریس، ای کامرس اور خدمات (Services) کی اجرت شرعاً حلال و طیب ہے بشرطیکہ کام خود جائز ہو اور شرائط و معاوضہ پہلے سے واضح (متعین) ہو۔
                • مضاربت و شراکت: نفع کا تناسب فیصد (%) کے اعتبار سے طے کرنا لازم ہے؛ اصل سرمائے پر فکسڈ منافع مقرر کرنا سود کے حکم میں آتا ہے۔
                
                واللہ تعالیٰ اعلم بالصواب۔
                
                📌 حوالہ جات (References):
                • سورۃ البقرۃ [2:275] • سورۃ النساء [4:4] • سورۃ الطلاق [65:1] • صحیح البخاری: حدیث 2072
                """.trimIndent()
            }

            else -> {
                """
                بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
                
                السلام علیکم ورحمۃ اللہ وبرکاتہ!
                
                ﴿إِنَّ هٰذَا الْقُرْآنَ يَهْدِي لِلَّتِي هِيَ أَقْوَمُ وَيُبَشِّرُ الْمُؤْمِنِينَ الَّذِينَ يَعْمَلُونَ الصَّالِحَاتِ أَنَّ لَهُمْ أَجْرًا كَبِيرًا﴾
                (سورۃ الإسراء [17:9])
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                📖 مفتی و عالمِ دین — علمی و شرعی رہنمائی
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                آپ کے استفسار کے حوالے سے قرآن کریم، سنتِ نبوی اور فقہِ اسلامی کے بنیادی اصول درج ذیل ہیں:
                
                ★ رہنمائی کے بنیادی اسلامی اصول:
                1. اخلاصِ نیت: رسول اللہ ﷺ نے ارشاد فرمایا: "تمام اعمال کا دارومدار نیتوں پر ہے" (صحیح بخاری)۔
                2. قرآن و سنت اور فقہی بصیرت: دین کی صحیح فہم اور حلال و حرام کا علم حاصل کرنا ہر مسلمان پر فرض ہے تاکہ عبادات اور معاملات شریعت کے مطابق ہوں۔
                3. دعا اور توکل: ہر معاملے میں اللہ سے خیر کی دعا مانگیں اور نتائج اسی کے سپرد کر دیں۔
                
                آپ اوپر دیے گئے موڈز (👳‍♂️ مفتی و عالمِ دین، ⚖️ دارالافتاء و فتاویٰ، ✨ تفسیر القرآن، 🕌 حدیث و سنت، 🪙 زکوٰۃ، وراثت و تجارت) یا "⚖️ دارالافتاء" بٹن کے ذریعے کسی بھی موضوع پر مفصل شرعی حکم دریافت کر سکتے ہیں۔
                
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                🌐 English Explanation & Key Takeaways
                ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
                Regarding your inquiry, the Holy Quran, Sunnah, and classical Islamic jurisprudence provide illuminated guidance:
                
                ★ Foundational Islamic Principles:
                1. Sincerity of Intention (Ikhlas): "Actions are judged solely by intentions" (Sahih Bukhari).
                2. Quranic & Juristic Wisdom: Living by divine revelations with authentic scholarly guidance.
                3. Supplication & Reliance: Constant reliance upon Allah Almighty through authentic Duas and constancy in prayer.
                
                💡 عملی نکات (Actionable Takeaways):
                • ہر کام سے قبل اخلاصِ نیت اور شرعی حکم کا جائزہ لیں۔
                • روزانہ قرآن مجید کی چند آیات ترجمے اور تفسیر کے ساتھ پڑھیں۔
                
                📌 حوالہ جات (References):
                • سورۃ الإسراء [17:9]
                • صحیح البخاری: حدیث 1
                """.trimIndent()
            }
        }

        val actions = extractSmartActions(query, answerText)
        return AgentResponse(
            text = answerText,
            followUpSuggestions = followUps,
            quickActions = actions,
            sourceBadge = "Mufti & Alim AI • دارالافتاء و قرآن و سنت انجن"
        )
    }

    /**
     * Resolves any user query (Urdu, Roman Urdu, English, or Surah:Ayah reference) using
     * the live Quran search engine and curated Prophetic scholarship when cloud Gemini
     * endpoints experience temporary high-demand spikes.
     */
    fun resolveSmartIslamicAnswer(
        query: String,
        languageMode: String = "BILINGUAL",
        agentMode: String = "MUFTI_ALIM"
    ): AgentResponse {
        val cleanQuery = query.replace(Regex("""^\[Focus:[^\]]+]\s*"""), "").trim()
        val qLower = cleanQuery.lowercase()

        // 1. If the query matches a known curated spiritual/fiqh/dua topic (including sleep/insomnia, mirath, nikah), prioritize curated + verse actions
        if (matchesKnownCuratedTopic(qLower) && agentMode != "QURAN_SEARCH") {
            return getCuratedIslamicAnswer(cleanQuery, languageMode)
        }

        // 2. Check direct Surah:Ayah lookup or live Quran concordance search
        val engineMatch = tryPersonalAssistantAndQuranApiEngine(cleanQuery, languageMode, agentMode)
        if (engineMatch != null) {
            return engineMatch
        }

        // 3. Fallback to curated Islamic guidance
        return getCuratedIslamicAnswer(cleanQuery, languageMode)
    }
}
