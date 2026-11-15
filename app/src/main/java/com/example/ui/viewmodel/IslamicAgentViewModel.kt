package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AgentQuickAction
import com.example.data.remote.AgentResponse
import com.example.data.remote.IslamicAgentService
import com.example.data.remote.LiveQuranSearchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "IslamicAgentViewModel"
private const val KEY_PREFS = "islamic_agent_settings"
// v2: ignores values saved by earlier builds (e.g. a placeholder typed while testing)
private const val KEY_GEMINI_API_KEY = "gemini_api_key_v2"

sealed interface AgentAiState {
    data object Idle : AgentAiState
    data object Loading : AgentAiState
    data class Streaming(val text: String) : AgentAiState
    data class Success(val text: String) : AgentAiState
    data class Error(val message: String) : AgentAiState
}

enum class AgentLanguageMode(
    val title: String,
    val subtitle: String,
    val code: String
) {
    BILINGUAL("اردو + English", "Bilingual Urdu & English Guidance", "BILINGUAL"),
    URDU("اردو فقط", "مکمل مستند اور باوقار علمی و فقہی اردو میں جواب", "URDU"),
    ENGLISH("English Only", "Comprehensive English Scholarly Guidance", "ENGLISH")
}

enum class AgentMode(
    val title: String,
    val titleUrdu: String,
    val description: String,
    val promptPrefix: String
) {
    MUFTI_ALIM(
        "Mufti & Alim",
        "مفتی و عالمِ دین",
        "Dar-ul-Ifta, Shariah rulings, Quran & Sunnah guidance",
        "[Focus: Authentic Mufti & Islamic Scholar (Alim-e-Deen) — Comprehensive Shariah, Quran, Hadith & Fiqh Guidance] "
    ),
    FIQH(
        "Dar-ul-Ifta & Fatwa",
        "دارالافتاء و فتاویٰ",
        "Fatwa, Salah, Fasting, Nikah, Talaq & Halal/Haram rulings",
        "[Focus: Dar-ul-Ifta Fatwa, Classical Fiqh, Ibadat & Practical Shariah Rulings] "
    ),
    TAFSIR(
        "Tafsir-ul-Quran",
        "تفسیر القرآن",
        "Classical Tafsir (Ibn Kathir, Ma'ariful Quran) & Shan-e-Nuzul",
        "[Focus: Deep Quranic Tafsir, Asbab al-Nuzul & Classical Exegesis] "
    ),
    HADITH(
        "Hadith & Sunnah",
        "حدیث و سنت",
        "Sahih Bukhari, Muslim & Sihah Sittah with authentic references",
        "[Focus: Sahih Hadith, Sihah Sittah Citations & Sunnah Practice] "
    ),
    ZAKAT_MIRATH(
        "Zakat, Mirath & Tijarat",
        "زکوٰۃ، وراثت و تجارت",
        "Zakat calculation, Islamic inheritance (Mirath) & Halal finance",
        "[Focus: Zakat Calculation, Islamic Inheritance (Mirath/Faraid) & Halal Business/Finance Fiqh] "
    ),
    QURAN_SEARCH(
        "Quran & Ayah Finder",
        "قرآن و آیات سرچ",
        "Live verse lookup, translations & topic search",
        "[Focus: Exact Quranic Verses, Authentic Translations & Topic Lookup] "
    ),
    DUAS(
        "Duas & Rohani Ilaj",
        "دعائیں و روحانی علاج",
        "Authentic Prophetic Duas, Ruqyah, Istikhara & spiritual remedies",
        "[Focus: Authentic Prophetic Duas, Masnoon Ruqyah & Spiritual Remedies] "
    ),
    SEERAH(
        "Seerah & Tarikh",
        "سیرت النبی ﷺ و تاریخ",
        "Prophetic life, Sahabah character & Islamic history",
        "[Focus: Seerah of Prophet Muhammad ﷺ, Sahabah & Islamic History] "
    ),
    PERSONAL_ASSISTANT(
        "Tazkiyah & Islah",
        "تزکیہ نفس و اصلاح",
        "Spiritual purification, moral character & daily worship routine",
        "[Focus: Tazkiyah-e-Nafs, Moral Rectification & Daily Worship Plan] "
    ),
    GENERAL(
        "General Guidance",
        "عام علمی رہنمائی",
        "Comprehensive Quran & Sunnah Guidance",
        ""
    )
}

enum class AgentModelTier(
    val title: String,
    val titleUrdu: String,
    val modelName: String,
    val badge: String,
    val description: String
) {
    FLASH(
        title = "Gemini 3.5 Flash",
        titleUrdu = "جیمنائی 3.5 فلیش (تیز ترین مفتی و عالم)",
        modelName = "gemini-3.5-flash",
        badge = "⚡ Gemini 3.5 Flash",
        description = "Google Gemini 3.5 Flash — the only model the agent uses (works on the free plan)"
    )
}

data class PersonalDailyTask(
    val id: String,
    val titleUrdu: String,
    val subtitleEn: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val isCompleted: Boolean = false
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val relatedSurahRef: String? = null,
    val mode: AgentMode = AgentMode.MUFTI_ALIM,
    val languageMode: AgentLanguageMode = AgentLanguageMode.BILINGUAL,
    val followUpQuestions: List<String> = emptyList(),
    val quickActions: List<AgentQuickAction> = emptyList(),
    val sourceBadge: String = "Firebase AI Logic • Gemini 3.5 Flash",
    val isSaved: Boolean = false
)

data class AgentUiState(
    val messages: List<ChatMessage> = emptyList(),
    val aiState: AgentAiState = AgentAiState.Idle,
    val isGenerating: Boolean = false,
    val currentInput: String = "",
    val selectedMode: AgentMode = AgentMode.MUFTI_ALIM,
    val selectedLanguage: AgentLanguageMode = AgentLanguageMode.BILINGUAL,
    val selectedModelTier: AgentModelTier = AgentModelTier.FLASH,
    val fontSizeMultiplier: Float = 1.0f,
    val isSavedOnlyFilter: Boolean = false,
    val autoSpeakEnabled: Boolean = false,
    val isSearchPanelOpen: Boolean = false,
    val isDarulIftaPanelOpen: Boolean = false,
    val liveSearchQuery: String = "",
    val liveSearchResult: LiveQuranSearchResult = LiveQuranSearchResult(),
    val timeGreeting: String = "",
    val dailyChecklist: List<PersonalDailyTask> = emptyList(),
    val customApiKey: String = "",
    val isApiConnected: Boolean = true,
    val isTestingApi: Boolean = false,
    val apiTestStatus: String? = null,
    val errorMessage: String? = null
)

class IslamicAgentViewModel : ViewModel() {

    private val agentService = IslamicAgentService()
    private var appContext: Context? = null
    private var searchJob: Job? = null

    // The single model used by the agent (lazy: never created at construction time)
    private val model by lazy {
        Firebase.ai.generativeModel(IslamicAgentService.AGENT_MODEL)
    }

    private fun aiSourceLabel() = if (_uiState.value.customApiKey.isNotBlank()) "Gemini API" else "Firebase AI Logic"

    /**
     * Streams the answer. With a Gemini API key the app calls the Gemini API directly (no Firebase /
     * App Check needed); without a key it uses Firebase AI Logic.
     */
    private fun answerStream(prompt: String): kotlinx.coroutines.flow.Flow<String> {
        val key = _uiState.value.customApiKey
        return if (key.isNotBlank()) {
            agentService.streamGeminiDirect(key, prompt)
        } else {
            model.generateContentStream(prompt).map { it.text.orEmpty() }
        }
    }

    private val defaultDailyChecklist = listOf(
        PersonalDailyTask(
            id = "task_yaseen",
            titleUrdu = "صبح سورۃ یٰس کی تلاوت",
            subtitleEn = "Morning Surah Yaseen (36:1)",
            surahNumber = 36,
            ayahNumber = 1
        ),
        PersonalDailyTask(
            id = "task_kursi",
            titleUrdu = "آیت الکرسی اور صبح و شام کے اذکار",
            subtitleEn = "Ayatul Kursi Protection (2:255)",
            surahNumber = 2,
            ayahNumber = 255
        ),
        PersonalDailyTask(
            id = "task_waqiah",
            titleUrdu = "مغرب کے بعد سورۃ الواقعہ",
            subtitleEn = "Evening Surah Al-Waqiah (56:1)",
            surahNumber = 56,
            ayahNumber = 1
        ),
        PersonalDailyTask(
            id = "task_mulk",
            titleUrdu = "سونے سے قبل سورۃ الملک",
            subtitleEn = "Night Surah Al-Mulk (67:1)",
            surahNumber = 67,
            ayahNumber = 1
        )
    )

    private fun buildWelcomeMessage(): ChatMessage {
        return ChatMessage(
            text = """
            بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ
            
            👳‍♂️ دارالافتاء و اسلامی اے آئی مفتی و عالمِ دین میں خوش آمدید
            
            السلام علیکم ورحمۃ اللہ وبرکاتہ! آپ مجھ سے قرآن و سنت کی روشنی میں کوئی بھی شرعی مسئلہ، فتویٰ، تفسیر یا علمی سوال پوچھ سکتے ہیں:
            • ⚖️ دارالافتاء و فقہی مسائل: طہارت، نماز، روزہ، زکوٰۃ، نکاح و طلاق، حلال و حرام اور جدید مالیاتی احکام دلائل کے ساتھ معلوم کریں۔
            • ✨ تفسیر القرآن و الحدیث: مستند تفاسیر (ابنِ کثیر، معارف القرآن)، شانِ نزول اور صحاح ستہ کی صحیح احادیث بمعہ حوالہ۔
            • 🪙 زکوٰۃ، وراثت (میراث) اور روحانی علاج: سونے چاندی کی زکوٰۃ کا نصاب، شرعی حصصِ میراث، مسنون استخارہ اور نبوی وظائف۔
            • اوپر دیے گئے ⚖️ دارالافتاء ٹولز یا موڈز منتخب کریں یا نیچے اپنا سوال لکھیں۔
            """.trimIndent(),
            isFromUser = false,
            mode = AgentMode.MUFTI_ALIM,
            followUpQuestions = listOf(
                "نماز میں سجدۂ سہو واجب ہونے کی صورتیں اور طریقہ کیا ہے؟",
                "سونے، چاندی اور نقد رقم پر زکوٰۃ کے نصاب کی شرعی تفصیل بتائیں",
                "سورۃ الفاتحہ اور آیت الکرسی (2:255) کی علمی تفسیر و فضیلت"
            ),
            quickActions = listOf(
                AgentQuickAction(
                    id = "welcome_baqarah_kursi",
                    titleUrdu = "آیت الکرسی (2:255)",
                    titleEn = "Surah 2:255",
                    actionType = "OPEN_SURAH",
                    surahNumber = 2,
                    ayahNumber = 255,
                    mushafPage = 42
                ),
                AgentQuickAction(
                    id = "welcome_yaseen",
                    titleUrdu = "سورۃ یٰس کھولیں",
                    titleEn = "Surah 36:1",
                    actionType = "OPEN_SURAH",
                    surahNumber = 36,
                    ayahNumber = 1,
                    mushafPage = 440
                ),
                AgentQuickAction(
                    id = "welcome_play_yaseen",
                    titleUrdu = "تلاوت سنیں",
                    titleEn = "Audio 36:1",
                    actionType = "PLAY_AUDIO",
                    surahNumber = 36,
                    ayahNumber = 1,
                    mushafPage = 440
                )
            ),
            sourceBadge = "Firebase AI Logic • Mufti & Alim Engine"
        )
    }

    private val _uiState = MutableStateFlow(
        AgentUiState(
            timeGreeting = agentService.getTimeBasedIslamicContext(),
            customApiKey = IslamicAgentService.directApiKey, // build-time key works from the first question
            dailyChecklist = defaultDailyChecklist,
            messages = listOf(buildWelcomeMessage())
        )
    )
    val uiState: StateFlow<AgentUiState> = _uiState.asStateFlow()

    data class SuggestedInquiry(
        val titleUrdu: String,
        val titleEnglish: String,
        val query: String,
        val mode: AgentMode
    )

    val suggestedQuestions = listOf(
        SuggestedInquiry(
            titleUrdu = "سجدۂ سہو کے شرعی احکام",
            titleEnglish = "Sajdah Sahw Fatwa",
            query = "نماز میں سجدۂ سہو کب واجب ہوتا ہے اور اس کا مسنون طریقہ کیا ہے؟",
            mode = AgentMode.FIQH
        ),
        SuggestedInquiry(
            titleUrdu = "زکوٰۃ کا نصاب اور حساب",
            titleEnglish = "Zakat Nisab & Rules",
            query = "سونے، چاندی، نقد رقم اور مالِ تجارت پر زکوٰۃ کے نصاب اور حساب کا شرعی طریقہ بتائیں",
            mode = AgentMode.ZAKAT_MIRATH
        ),
        SuggestedInquiry(
            titleUrdu = "تقسیمِ وراثت (میراث) کے اصول",
            titleEnglish = "Islamic Inheritance (Mirath)",
            query = "قرآن و سنت کی روشنی میں وراثت (میراث) کی تقسیم اور اولاد و والدین کے شرعی حصے کیا ہیں؟",
            mode = AgentMode.ZAKAT_MIRATH
        ),
        SuggestedInquiry(
            titleUrdu = "آن لائن کاروبار و حلال کمائی",
            titleEnglish = "Halal Online Earning",
            query = "اسلام میں حلال تجارت، آن لائن کمائی، فری لانسنگ اور مضاربت کے شرعی اصول کیا ہیں؟",
            mode = AgentMode.MUFTI_ALIM
        ),
        SuggestedInquiry(
            titleUrdu = "آیت الکرسی کی علمی تفسیر (2:255)",
            titleEnglish = "Tafsir of Ayatul Kursi",
            query = "آیت الکرسی (2:255) کا ترجمہ، شانِ نزول اور مفسرینِ کرام کی روشنی میں مفصل تفسیر بیان کریں",
            mode = AgentMode.TAFSIR
        ),
        SuggestedInquiry(
            titleUrdu = "نمازِ استخارہ کا مسنون طریقہ",
            titleEnglish = "Salat al-Istikhara",
            query = "نمازِ استخارہ کا مسنون طریقہ، دعا اور استخارہ کے بعد فیصلہ کرنے کے شرعی آداب کیا ہیں؟",
            mode = AgentMode.DUAS
        ),
        SuggestedInquiry(
            titleUrdu = "قضا نمازوں کا شرعی حکم",
            titleEnglish = "Making Up Missed Prayers",
            query = "فوت شدہ (قضا) نمازوں کو ادا کرنے کا شرعی طریقہ اور قضا عمری کی تفصیل کیا ہے؟",
            mode = AgentMode.FIQH
        ),
        SuggestedInquiry(
            titleUrdu = "نکاح، مہر اور زوجین کے حقوق",
            titleEnglish = "Marriage & Mehr Rulings",
            query = "اسلام میں نکاح، حق مہر کی مقدار اور میاں بیوی کے شرعی حقوق و فرائض کیا ہیں؟",
            mode = AgentMode.FIQH
        ),
        SuggestedInquiry(
            titleUrdu = "سورۃ الکہف اور سورۃ الملک کی فضیلت",
            titleEnglish = "Virtues of Kahf & Mulk",
            query = "احادیثِ صحیحہ کی روشنی میں سورۃ الکہف (18:1) اور سورۃ الملک (67:1) کے فضائل و برکات",
            mode = AgentMode.HADITH
        ),
        SuggestedInquiry(
            titleUrdu = "بے خوابی و ذہنی پریشانی کا نبوی علاج",
            titleEnglish = "Prophetic Remedy for Anxiety & Sleep",
            query = "رات کو پُرسکون نیند اور ذہنی پریشانی و بے چینی سے نجات کی مسنون نبوی دعائیں اور اعمال",
            mode = AgentMode.DUAS
        ),
        SuggestedInquiry(
            titleUrdu = "والدین کے حقوق اور حسنِ سلوک",
            titleEnglish = "Rights of Parents",
            query = "قرآن و حدیث کی روشنی میں والدین کی خدمت اور ان کے حقوق کی اہمیت بیان کریں",
            mode = AgentMode.HADITH
        ),
        SuggestedInquiry(
            titleUrdu = "حضور نبی کریم ﷺ کے اخلاقِ عالیہ",
            titleEnglish = "Sublime Prophetic Character",
            query = "سیرت النبی ﷺ کی روشنی میں حضور اکرم ﷺ کا عفو و درگزر، حلم اور اخلاقِ حسنہ",
            mode = AgentMode.SEERAH
        )
    )

    fun onInputChange(newInput: String) {
        _uiState.update { it.copy(currentInput = newInput) }
    }

    fun selectMode(mode: AgentMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                isSearchPanelOpen = if (mode == AgentMode.QURAN_SEARCH) true else false,
                isDarulIftaPanelOpen = if (mode == AgentMode.FIQH || mode == AgentMode.ZAKAT_MIRATH) it.isDarulIftaPanelOpen else false
            )
        }
    }

    fun toggleSearchPanel() {
        _uiState.update { state ->
            val nextOpen = !state.isSearchPanelOpen
            state.copy(
                isSearchPanelOpen = nextOpen,
                isDarulIftaPanelOpen = if (nextOpen) false else state.isDarulIftaPanelOpen
            )
        }
    }

    fun toggleDarulIftaPanel() {
        _uiState.update { state ->
            val nextOpen = !state.isDarulIftaPanelOpen
            state.copy(
                isDarulIftaPanelOpen = nextOpen,
                isSearchPanelOpen = if (nextOpen) false else state.isSearchPanelOpen
            )
        }
    }

    fun closeDarulIftaPanel() {
        _uiState.update { it.copy(isDarulIftaPanelOpen = false) }
    }

    fun closeSearchPanel() {
        _uiState.update { it.copy(isSearchPanelOpen = false) }
    }

    fun updateLiveSearchQuery(query: String) {
        _uiState.update { it.copy(liveSearchQuery = query, isSearchPanelOpen = true) }
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(liveSearchResult = LiveQuranSearchResult()) }
            return
        }
        searchJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                agentService.liveSearchQuranAndSurahs(query, maxAyahResults = 6)
            }
            _uiState.update { it.copy(liveSearchResult = result) }
        }
    }

    fun selectModelTier(tier: AgentModelTier) {
        _uiState.update { it.copy(selectedModelTier = tier) }
    }

    fun selectLanguage(languageMode: AgentLanguageMode) {
        _uiState.update { it.copy(selectedLanguage = languageMode) }
    }

    fun toggleAutoSpeak() {
        _uiState.update { it.copy(autoSpeakEnabled = !it.autoSpeakEnabled) }
    }

    fun toggleDailyTask(taskId: String) {
        _uiState.update { state ->
            val updated = state.dailyChecklist.map { task ->
                if (task.id == taskId) task.copy(isCompleted = !task.isCompleted) else task
            }
            saveAssistantStateToPrefs(state.messages, updated)
            state.copy(dailyChecklist = updated)
        }
    }

    fun adjustFontSize(delta: Float) {
        _uiState.update { state ->
            val nextScale = (state.fontSizeMultiplier + delta).coerceIn(0.85f, 1.45f)
            state.copy(fontSizeMultiplier = nextScale)
        }
    }

    fun toggleSavedFilter() {
        _uiState.update { it.copy(isSavedOnlyFilter = !it.isSavedOnlyFilter) }
    }

    fun toggleSaveMessage(messageId: String) {
        _uiState.update { state ->
            val updated = state.messages.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(isSaved = !msg.isSaved)
                } else {
                    msg
                }
            }
            saveAssistantStateToPrefs(updated, state.dailyChecklist)
            state.copy(messages = updated)
        }
    }

    fun askQuestion(customQuery: String? = null, onResponseReadyForSpeech: ((String) -> Unit)? = null) {
        val rawQuery = (customQuery ?: _uiState.value.currentInput).trim()
        if (rawQuery.isBlank() || _uiState.value.isGenerating) return

        val currentMode = _uiState.value.selectedMode
        val currentLanguage = _uiState.value.selectedLanguage
        val currentModelTier = _uiState.value.selectedModelTier

        val fullQuery = if (currentMode != AgentMode.GENERAL &&
            currentMode != AgentMode.PERSONAL_ASSISTANT &&
            currentMode != AgentMode.QURAN_SEARCH &&
            !rawQuery.startsWith("[")
        ) {
            "${currentMode.promptPrefix}$rawQuery"
        } else {
            rawQuery
        }

        val userMessage = ChatMessage(
            text = rawQuery,
            isFromUser = true,
            mode = currentMode,
            languageMode = currentLanguage
        )

        val streamingMessageId = UUID.randomUUID().toString()
        val conversationHistory = _uiState.value.messages.map { it.text to it.isFromUser }

        _uiState.update { state ->
            state.copy(
                messages = state.messages + userMessage,
                currentInput = "",
                aiState = AgentAiState.Loading,
                isGenerating = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val accumulatedText = StringBuilder()
            // IO: grounding may fetch the verse over the network (blocking OkHttp call)
            val fullPrompt = withContext(Dispatchers.IO) {
                agentService.buildFullPromptForGemini(
                    userQuestion = fullQuery,
                    conversationHistory = conversationHistory,
                    languageMode = currentLanguage.code,
                    agentMode = currentMode.name
                )
            }

            try {
                // Streaming generation with a 60-second timeout window
                withTimeout(60_000L) {
                    answerStream(fullPrompt).collect { chunkText ->
                        if (chunkText.isNotEmpty()) {
                            accumulatedText.append(chunkText)
                            val liveText = accumulatedText.toString()
                            _uiState.update { state ->
                                val hasStreamingMsg = state.messages.any { it.id == streamingMessageId }
                                val partialMessage = ChatMessage(
                                    id = streamingMessageId,
                                    text = liveText,
                                    isFromUser = false,
                                    mode = currentMode,
                                    languageMode = currentLanguage,
                                    sourceBadge = "${aiSourceLabel()} • ${currentModelTier.title} (Streaming...)"
                                )
                                val nextMessages = if (hasStreamingMsg) {
                                    state.messages.map { if (it.id == streamingMessageId) partialMessage else it }
                                } else {
                                    state.messages + partialMessage
                                }
                                state.copy(
                                    messages = nextMessages,
                                    aiState = AgentAiState.Streaming(liveText)
                                )
                            }
                        }
                    }
                }

                val finalRawText = accumulatedText.toString().trim()
                if (finalRawText.isNotBlank()) {
                    val parsed: AgentResponse = agentService.parseResponseWithFollowUps(finalRawText, fullQuery)
                    val actions = agentService.extractSmartActions(fullQuery, parsed.text)
                    val completedMessage = ChatMessage(
                        id = streamingMessageId,
                        text = parsed.text,
                        isFromUser = false,
                        mode = currentMode,
                        languageMode = currentLanguage,
                        followUpQuestions = parsed.followUpSuggestions,
                        quickActions = actions,
                        sourceBadge = "${aiSourceLabel()} • ${currentModelTier.title}"
                    )

                    _uiState.update { state ->
                        val hasStreamingMsg = state.messages.any { it.id == streamingMessageId }
                        val updatedList = if (hasStreamingMsg) {
                            state.messages.map { if (it.id == streamingMessageId) completedMessage else it }
                        } else {
                            state.messages + completedMessage
                        }
                        saveAssistantStateToPrefs(updatedList, state.dailyChecklist)
                        state.copy(
                            messages = updatedList,
                            aiState = AgentAiState.Success(parsed.text),
                            isGenerating = false,
                            errorMessage = null
                        )
                    }

                    if (_uiState.value.autoSpeakEnabled) {
                        onResponseReadyForSpeech?.invoke(parsed.text)
                    }
                } else {
                    deliverFallbackScholarlyAnswer(
                        streamingMessageId = streamingMessageId,
                        fullPrompt = fullPrompt,
                        fullQuery = fullQuery,
                        currentMode = currentMode,
                        currentLanguage = currentLanguage,
                        currentModelTier = currentModelTier,
                        onResponseReadyForSpeech = onResponseReadyForSpeech,
                        primaryError = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Firebase AI generation timed out after 60 seconds", e)
                val partial = accumulatedText.toString().trim()
                if (partial.length >= 200) {
                    // Gemini already wrote a real answer; keep it instead of throwing it away for a canned one
                    deliverPartialAnswer(streamingMessageId, partial, fullQuery, currentMode, currentLanguage, currentModelTier)
                } else {
                    deliverFallbackScholarlyAnswer(
                        streamingMessageId = streamingMessageId,
                        fullPrompt = fullPrompt,
                        fullQuery = fullQuery,
                        currentMode = currentMode,
                        currentLanguage = currentLanguage,
                        currentModelTier = currentModelTier,
                        onResponseReadyForSpeech = onResponseReadyForSpeech,
                        primaryError = e
                    )
                }
            } catch (e: CancellationException) {
                // ALWAYS re-throw CancellationException to preserve cooperative coroutine cancellation
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Primary Firebase AI stream failed (${e.message}), attempting multi-model & scholarly fallback", e)
                deliverFallbackScholarlyAnswer(
                    streamingMessageId = streamingMessageId,
                    fullPrompt = fullPrompt,
                    fullQuery = fullQuery,
                    currentMode = currentMode,
                    currentLanguage = currentLanguage,
                    currentModelTier = currentModelTier,
                    onResponseReadyForSpeech = onResponseReadyForSpeech,
                    primaryError = e
                )
            }
        }
    }

    private fun deliverPartialAnswer(
        streamingMessageId: String,
        partialText: String,
        fullQuery: String,
        currentMode: AgentMode,
        currentLanguage: AgentLanguageMode,
        currentModelTier: AgentModelTier
    ) {
        val parsed = agentService.parseResponseWithFollowUps(partialText, fullQuery)
        val text = parsed.text + "\n\n⏳ (جواب نامکمل — AI کا وقت ختم ہو گیا۔ دوبارہ پوچھیں تو مکمل جواب مل سکتا ہے)"
        val completedMessage = ChatMessage(
            id = streamingMessageId,
            text = text,
            isFromUser = false,
            mode = currentMode,
            languageMode = currentLanguage,
            followUpQuestions = parsed.followUpSuggestions,
            quickActions = agentService.extractSmartActions(fullQuery, parsed.text),
            sourceBadge = "${aiSourceLabel()} • ${currentModelTier.title} (نامکمل)"
        )
        _uiState.update { state ->
            val hasStreamingMsg = state.messages.any { it.id == streamingMessageId }
            val updatedList = if (hasStreamingMsg) {
                state.messages.map { if (it.id == streamingMessageId) completedMessage else it }
            } else {
                state.messages + completedMessage
            }
            saveAssistantStateToPrefs(updatedList, state.dailyChecklist)
            state.copy(messages = updatedList, aiState = AgentAiState.Success(text), isGenerating = false, errorMessage = null)
        }
    }

    private suspend fun deliverFallbackScholarlyAnswer(
        streamingMessageId: String,
        fullPrompt: String,
        fullQuery: String,
        currentMode: AgentMode,
        currentLanguage: AgentLanguageMode,
        currentModelTier: AgentModelTier,
        onResponseReadyForSpeech: ((String) -> Unit)?,
        primaryError: Throwable?
    ) {
        try {
            var lastError: Throwable? = primaryError
            // 1. Try ONE alternate Gemini model (30 s) — but not when the failure is one another model
            //    cannot fix (no internet, App Check, API key), which would only make the user wait.
            val alternateModelResponse = if (agentService.isNonRetryableAiError(primaryError)) {
                null
            } else {
                try {
                    // Same single model, one more try (for temporary errors such as 503 / overload)
                    val key = _uiState.value.customApiKey
                    if (key.isNotBlank()) {
                        withTimeout(30_000L) { agentService.generateGeminiDirect(key, fullPrompt) }
                    } else {
                        agentService.callFirebaseAiWithFallback(
                            prompt = fullPrompt,
                            preferredModel = IslamicAgentService.AGENT_MODEL,
                            maxModels = 1,
                            timeoutMs = 30_000L
                        )
                    }
                } catch (ce: TimeoutCancellationException) {
                    lastError = ce
                    null
                } catch (ce: CancellationException) {
                    throw ce
                } catch (ex: Exception) {
                    Log.e(TAG, "Alternate Firebase AI model tier also failed: ${ex.message}", ex)
                    lastError = ex
                    null
                }
            }

            val resolvedResponse: AgentResponse = if (!alternateModelResponse.isNullOrBlank()) {
                val parsed = agentService.parseResponseWithFollowUps(alternateModelResponse, fullQuery)
                val actions = agentService.extractSmartActions(fullQuery, parsed.text)
                parsed.copy(
                    quickActions = actions,
                    sourceBadge = "Gemini 3.5 Flash • دوبارہ کوشش"
                )
            } else {
                // 2. No AI answer: show the app's stored offline content, clearly labelled so the user
                //    never mistakes a canned answer for a Gemini reply to their exact question.
                val offline = withContext(Dispatchers.IO) {
                    agentService.resolveSmartIslamicAnswer(
                        query = fullQuery,
                        languageMode = currentLanguage.code,
                        agentMode = currentMode.name
                    )
                }
                val reason = agentService.describeAiFailure(lastError)
                offline.copy(
                    text = "📴 AI جواب دستیاب نہیں — $reason۔\n" +
                        "نیچے ایپ میں محفوظ عمومی معلومات ہیں، یہ آپ کے سوال کا AI جواب نہیں۔\n\n" +
                        offline.text,
                    sourceBadge = "📴 Offline • ایپ کا محفوظ مواد (AI نہیں)"
                )
            }

            val completedMessage = ChatMessage(
                id = streamingMessageId,
                text = resolvedResponse.text,
                isFromUser = false,
                mode = currentMode,
                languageMode = currentLanguage,
                followUpQuestions = resolvedResponse.followUpSuggestions,
                quickActions = resolvedResponse.quickActions,
                sourceBadge = resolvedResponse.sourceBadge
            )

            _uiState.update { state ->
                val hasStreamingMsg = state.messages.any { it.id == streamingMessageId }
                val updatedList = if (hasStreamingMsg) {
                    state.messages.map { if (it.id == streamingMessageId) completedMessage else it }
                } else {
                    state.messages + completedMessage
                }
                saveAssistantStateToPrefs(updatedList, state.dailyChecklist)
                state.copy(
                    messages = updatedList,
                    aiState = AgentAiState.Success(resolvedResponse.text),
                    isGenerating = false,
                    errorMessage = null
                )
            }

            if (_uiState.value.autoSpeakEnabled) {
                onResponseReadyForSpeech?.invoke(resolvedResponse.text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback scholarly resolution failed", e)
            val errMsg = e.localizedMessage ?: "Unable to generate response."
            _uiState.update { state ->
                state.copy(
                    aiState = AgentAiState.Error(errMsg),
                    isGenerating = false,
                    errorMessage = errMsg
                )
            }
        }
    }

    fun setCustomApiKey(key: String, context: Context? = null) {
        val trimmed = key.trim()
        _uiState.update { it.copy(customApiKey = trimmed, apiTestStatus = null) }
        // Empty input falls back to the build-time key from .env (if any)
        IslamicAgentService.directApiKey = trimmed.ifBlank { com.example.BuildConfig.GEMINI_API_KEY.trim() }
        if (trimmed.isBlank()) _uiState.update { it.copy(customApiKey = IslamicAgentService.directApiKey) }
        val ctx = context?.applicationContext ?: appContext ?: return
        try {
            ctx.getSharedPreferences(KEY_PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_GEMINI_API_KEY, trimmed).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Could not save Gemini API key", e)
        }
    }

    fun loadCustomApiKey(context: Context) {
        appContext = context.applicationContext
        // Key typed in the app wins; otherwise the build-time key from .env (GEMINI_API_KEY), if any
        val savedKey = try {
            context.getSharedPreferences(KEY_PREFS, Context.MODE_PRIVATE).getString(KEY_GEMINI_API_KEY, null)
        } catch (_: Exception) { null }
        val key = savedKey?.takeIf { it.isNotBlank() } ?: com.example.BuildConfig.GEMINI_API_KEY.trim()
        IslamicAgentService.directApiKey = key
        _uiState.update {
            it.copy(
                timeGreeting = agentService.getTimeBasedIslamicContext(),
                customApiKey = key
            )
        }
        loadAssistantStateFromPrefs(context)
    }

    fun testApiKeyConnection(keyToTest: String = "", onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingApi = true, apiTestStatus = null) }
            try {
                val result = agentService.testApiKeyConnection(keyToTest, IslamicAgentService.AGENT_MODEL)
                _uiState.update { it.copy(isTestingApi = false) }
                if (result.isSuccess) {
                    val msg = result.getOrNull() ?: "Firebase AI Logic Connected"
                    _uiState.update { it.copy(apiTestStatus = msg, isApiConnected = true, errorMessage = null) }
                    onResult(true, msg)
                } else {
                    val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "Connection failed"
                    _uiState.update { it.copy(apiTestStatus = errorMsg, errorMessage = errorMsg) }
                    onResult(false, errorMsg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Connection test failed", e)
                val errorMsg = e.localizedMessage ?: "Connection failed"
                _uiState.update { it.copy(isTestingApi = false, apiTestStatus = errorMsg, errorMessage = errorMsg) }
                onResult(false, errorMsg)
            }
        }
    }

    fun clearChat() {
        val freshList = listOf(buildWelcomeMessage())
        _uiState.update { state ->
            saveAssistantStateToPrefs(freshList, state.dailyChecklist)
            state.copy(
                aiState = AgentAiState.Idle,
                errorMessage = null,
                isSavedOnlyFilter = false,
                messages = freshList
            )
        }
    }

    private fun saveAssistantStateToPrefs(messages: List<ChatMessage>, checklist: List<PersonalDailyTask>) {
        val ctx = appContext ?: return
        try {
            val prefs = ctx.getSharedPreferences("islamic_personal_assistant_prefs", Context.MODE_PRIVATE)
            val msgArray = JSONArray()
            messages.takeLast(25).forEach { msg ->
                val obj = JSONObject().apply {
                    put("id", msg.id)
                    put("text", msg.text)
                    put("isFromUser", msg.isFromUser)
                    put("timestamp", msg.timestamp)
                    put("mode", msg.mode.name)
                    put("sourceBadge", msg.sourceBadge)
                    put("isSaved", msg.isSaved)
                    val fArr = JSONArray()
                    msg.followUpQuestions.forEach { fArr.put(it) }
                    put("followUps", fArr)
                }
                msgArray.put(obj)
            }
            val taskArray = JSONArray()
            checklist.forEach { t ->
                taskArray.put(JSONObject().put("id", t.id).put("done", t.isCompleted))
            }
            prefs.edit()
                .putString("saved_messages_v2", msgArray.toString())
                .putString("saved_checklist_v2", taskArray.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadAssistantStateFromPrefs(context: Context) {
        try {
            val prefs = context.getSharedPreferences("islamic_personal_assistant_prefs", Context.MODE_PRIVATE)
            val taskJsonStr = prefs.getString("saved_checklist_v2", null)
            val restoredTasks = if (!taskJsonStr.isNullOrBlank()) {
                val arr = JSONArray(taskJsonStr)
                val doneMap = mutableMapOf<String, Boolean>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    doneMap[o.optString("id")] = o.optBoolean("done", false)
                }
                defaultDailyChecklist.map { it.copy(isCompleted = doneMap[it.id] == true) }
            } else {
                defaultDailyChecklist
            }

            val msgJsonStr = prefs.getString("saved_messages_v2", null)
            if (!msgJsonStr.isNullOrBlank()) {
                val arr = JSONArray(msgJsonStr)
                if (arr.length() > 1) {
                    val loadedMessages = mutableListOf<ChatMessage>()
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val rawText = o.optString("text", "")
                        if (rawText.isBlank()) continue
                        val isUser = o.optBoolean("isFromUser", false)
                        val modeName = o.optString("mode", AgentMode.PERSONAL_ASSISTANT.name)
                        val mode = try { AgentMode.valueOf(modeName) } catch (_: Exception) { AgentMode.PERSONAL_ASSISTANT }

                        // Upgrade legacy welcome card that had mixed RTL/LTR parentheses
                        if (i == 0 && !isUser && rawText.contains("میں خوش آمدید")) {
                            loadedMessages.add(buildWelcomeMessage())
                            continue
                        }

                        // If an earlier session stored a transient '⚠️' demand error, replace it with the resolved scholarly answer
                        if (!isUser && rawText.trimStart().startsWith("⚠️")) {
                            val previousUserQuery = loadedMessages.lastOrNull { it.isFromUser }?.text ?: rawText
                            val repaired = agentService.resolveSmartIslamicAnswer(
                                query = previousUserQuery,
                                languageMode = _uiState.value.selectedLanguage.code,
                                agentMode = mode.name
                            )
                            loadedMessages.add(
                                ChatMessage(
                                    id = o.optString("id", UUID.randomUUID().toString()),
                                    text = repaired.text,
                                    isFromUser = false,
                                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                                    mode = mode,
                                    followUpQuestions = repaired.followUpSuggestions,
                                    quickActions = repaired.quickActions,
                                    sourceBadge = repaired.sourceBadge,
                                    isSaved = o.optBoolean("isSaved", false)
                                )
                            )
                            continue
                        }

                        val fArr = o.optJSONArray("followUps")
                        val followUps = mutableListOf<String>()
                        if (fArr != null) {
                            for (j in 0 until fArr.length()) {
                                followUps.add(fArr.optString(j))
                            }
                        }
                        val actions = if (!isUser) agentService.extractSmartActions(rawText, rawText) else emptyList()
                        val rawBadge = o.optString("sourceBadge", "Firebase AI Logic • Gemini 3.5 Flash")
                            .replace(" • قرآنی سرچ و عالم", "")
                            .replace(" • قرآنی معاون", "")
                        loadedMessages.add(
                            ChatMessage(
                                id = o.optString("id", UUID.randomUUID().toString()),
                                text = rawText,
                                isFromUser = isUser,
                                timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                                mode = mode,
                                followUpQuestions = followUps,
                                quickActions = actions,
                                sourceBadge = rawBadge,
                                isSaved = o.optBoolean("isSaved", false)
                            )
                        )
                    }
                    if (loadedMessages.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                messages = loadedMessages,
                                dailyChecklist = restoredTasks
                            )
                        }
                        return
                    }
                }
            }
            _uiState.update { it.copy(dailyChecklist = restoredTasks) }
        } catch (_: Exception) {
        }
    }
}
