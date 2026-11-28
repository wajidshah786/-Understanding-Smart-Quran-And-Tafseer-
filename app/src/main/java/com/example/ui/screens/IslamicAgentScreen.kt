package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioPlaybackState
import com.example.audio.QuranAudioPlayer
import com.example.data.remote.AgentQuickAction
import com.example.data.remote.LiveAyahMatch
import com.example.data.remote.LiveQuranSearchResult
import com.example.data.remote.LiveSurahMatch
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.IndoPakQuranFontFamily
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.viewmodel.AgentLanguageMode
import com.example.ui.viewmodel.AgentMode
import com.example.ui.viewmodel.AgentModelTier
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.viewmodel.IslamicAgentViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AgentEmeraldDark = Color(0xFF041A12)
private val AgentEmeraldMid = Color(0xFF0A3828)
private val AgentEmeraldLight = Color(0xFF115E43)
private val AgentGoldPrimary = Color(0xFFD4AF37)
private val AgentGoldBright = Color(0xFFF5D76E)
private val AgentCreamBg = Color(0xFFF7F4EC)
private val AgentDarkBg = Color(0xFF05130E)

private data class QuickQuranChip(
    val labelUrdu: String,
    val ref: String,
    val surahNumber: Int,
    val ayahNumber: Int
)

private val QUICK_SEARCH_CHIPS = listOf(
    QuickQuranChip("آیت الکرسی", "2:255", 2, 255),
    QuickQuranChip("سورۃ یٰسٓ", "36:1", 36, 1),
    QuickQuranChip("سورۃ الرحمٰن", "55:1", 55, 1),
    QuickQuranChip("سورۃ الملک", "67:1", 67, 1),
    QuickQuranChip("سورۃ الکہف", "18:1", 18, 1),
    QuickQuranChip("سورۃ الواقعہ", "56:1", 56, 1)
)

private val ESSENTIAL_AGENT_MODES = listOf(
    AgentMode.MUFTI_ALIM,
    AgentMode.FIQH,
    AgentMode.TAFSIR,
    AgentMode.HADITH,
    AgentMode.ZAKAT_MIRATH,
    AgentMode.QURAN_SEARCH,
    AgentMode.DUAS,
    AgentMode.SEERAH,
    AgentMode.PERSONAL_ASSISTANT
)

private data class DarulIftaQuickTopic(
    val emoji: String,
    val titleUrdu: String,
    val subtitleEn: String,
    val promptQuery: String,
    val targetMode: AgentMode
)

private val DARUL_IFTA_QUICK_TOPICS = listOf(
    DarulIftaQuickTopic(
        emoji = "🕌",
        titleUrdu = "طہارت و نماز کے مسائل",
        subtitleEn = "Salah, Wudu & Sajdah Sahw",
        promptQuery = "وضو، غسل، قضا نماز اور سجدۂ سہو کے اہم شرعی مسائل و احکام دلائل کے ساتھ بیان کریں",
        targetMode = AgentMode.FIQH
    ),
    DarulIftaQuickTopic(
        emoji = "🪙",
        titleUrdu = "زکوٰۃ نصاب و حساب",
        subtitleEn = "Gold, Silver & Cash Zakat",
        promptQuery = "سونے، چاندی، نقد رقم اور مالِ تجارت پر زکوٰۃ کے نصاب (گرام اور تولہ) اور حساب کا مکمل شرعی طریقہ بتائیں",
        targetMode = AgentMode.ZAKAT_MIRATH
    ),
    DarulIftaQuickTopic(
        emoji = "📜",
        titleUrdu = "تقسیمِ وراثت (میراث)",
        subtitleEn = "Islamic Inheritance Shares",
        promptQuery = "قرآنِ مجید (سورۃ النساء) کی روشنی میں وراثت (میراث) کی تقسیم اور بیوہ، بیٹوں، بیٹیوں اور والدین کے شرعی حصے تفصیل سے بتائیں",
        targetMode = AgentMode.ZAKAT_MIRATH
    ),
    DarulIftaQuickTopic(
        emoji = "💼",
        titleUrdu = "حلال تجارت و آن لائن کمائی",
        subtitleEn = "Halal Business & Finance",
        promptQuery = "اسلام میں حلال تجارت، آن لائن کاروبار، فری لانسنگ، شیئرز اور مضاربت کے شرعی اصول و شرائط کیا ہیں؟",
        targetMode = AgentMode.MUFTI_ALIM
    ),
    DarulIftaQuickTopic(
        emoji = "💍",
        titleUrdu = "نکاح، مہر اور خاندانی احکام",
        subtitleEn = "Nikah, Mehr & Family Fiqh",
        promptQuery = "شریعتِ مطہرہ میں نکاح، حق مہر، نان و نفقہ اور زوجین کے حقوق و فرائض کے احکام دلائل کے ساتھ بتائیں",
        targetMode = AgentMode.FIQH
    ),
    DarulIftaQuickTopic(
        emoji = "🤲",
        titleUrdu = "مسنون استخارہ و روحانی علاج",
        subtitleEn = "Istikhara & Prophetic Ruqyah",
        promptQuery = "نمازِ استخارہ کا مسنون طریقہ اور نظرِ بد، پریشانی و بیماری سے شفا کا مستند نبوی و قرآنی علاج (رقیہ شرعیہ) بتائیں",
        targetMode = AgentMode.DUAS
    ),
    DarulIftaQuickTopic(
        emoji = "🎙️",
        titleUrdu = "جمعہ خطبہ و اصلاحی بیان",
        subtitleEn = "Complete Scholarly Bayan",
        promptQuery = "تقویٰ، اخلاقِ نبوی ﷺ اور حقوق العباد پر قرآن و صحیح احادیث کے حوالوں کے ساتھ ایک جامع اصلاحی بیان تیار کریں",
        targetMode = AgentMode.MUFTI_ALIM
    ),
    DarulIftaQuickTopic(
        emoji = "✨",
        titleUrdu = "تقابلی تفسیر و شانِ نزول",
        subtitleEn = "Tafsir Ibn Kathir & Ma'ariful Quran",
        promptQuery = "آیت الکرسی (2:255) اور سورۃ الفاتحہ کی تفسیر ابنِ کثیر اور معارف القرآن کی روشنی میں شانِ نزول اور علمی نکات بیان کریں",
        targetMode = AgentMode.TAFSIR
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicAgentScreen(
    agentViewModel: IslamicAgentViewModel,
    audioPlayer: QuranAudioPlayer? = null,
    onNavigateBack: () -> Unit,
    onNavigateToSurah: (Int, Int) -> Unit = { _, _ -> },
    onPlayAyahAudio: (Int, Int) -> Unit = { _, _ -> },
    onOpenMushafPage: (Int) -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        agentViewModel.loadCustomApiKey(context)
    }

    val uiState by agentViewModel.uiState.collectAsStateWithLifecycle()
    val audioState by (audioPlayer?.playbackState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(AudioPlaybackState()) })

    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var showApiSettingsSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val screenBg = if (isDark) AgentDarkBg else AgentCreamBg

    // Text-To-Speech Engine for reading out scholar answers
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val urduResult = ttsInstance?.setLanguage(Locale.forLanguageTag("ur-PK"))
                if (urduResult == TextToSpeech.LANG_MISSING_DATA || urduResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    ttsInstance?.setLanguage(Locale.US)
                }
                isTtsReady = true
            }
        }
        ttsEngine = ttsInstance
        onDispose {
            ttsInstance?.stop()
            ttsInstance?.shutdown()
        }
    }

    // Speech-To-Text Launcher for Voice Queries
    val voiceRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                agentViewModel.askQuestion(spokenText)
            }
        }
    }

    val launchSpeechRecognizer = {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                val langCode = when (uiState.selectedLanguage) {
                    AgentLanguageMode.ENGLISH -> "en-US"
                    AgentLanguageMode.URDU, AgentLanguageMode.BILINGUAL -> "ur-PK"
                }
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "اپنا شرعی مسئلہ، شرعی رہنمائی یا قرآنی سوال بولیں • Speak your question...")
            }
            voiceRecognitionLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "آپ کے فون میں وائس ٹائپنگ دستیاب نہیں ہے",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchSpeechRecognizer()
        } else {
            Toast.makeText(
                context,
                "آواز سے سوال پوچھنے کے لیے مائیکروفون کی اجازت دیں",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val displayedMessages = if (uiState.isSavedOnlyFilter) {
        uiState.messages.filter { it.isSaved || it.isFromUser }
    } else {
        uiState.messages
    }

    // Auto-scroll when a new message arrives or loading starts
    LaunchedEffect(displayedMessages.size, uiState.isGenerating) {
        if (displayedMessages.isNotEmpty()) {
            listState.animateScrollToItem(displayedMessages.size - 1)
        }
    }

    if (showApiSettingsSheet) {
        AgentApiSettingsBottomSheet(
            currentApiKey = uiState.customApiKey,
            isTestingApi = uiState.isTestingApi,
            apiTestStatus = uiState.apiTestStatus,
            selectedModelTier = uiState.selectedModelTier,
            selectedLanguage = uiState.selectedLanguage,
            fontSizeMultiplier = uiState.fontSizeMultiplier,
            autoSpeakEnabled = uiState.autoSpeakEnabled,
            onDismiss = { showApiSettingsSheet = false },
            onSelectModelTier = { agentViewModel.selectModelTier(it) },
            onSelectLanguage = { agentViewModel.selectLanguage(it) },
            onAdjustFontSize = { delta -> agentViewModel.adjustFontSize(delta) },
            onToggleAutoSpeak = { agentViewModel.toggleAutoSpeak() },
            onTestApiKey = { keyToTest ->
                agentViewModel.testApiKeyConnection(keyToTest) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            },
            onSaveKey = { newKey ->
                agentViewModel.setCustomApiKey(newKey, context)
                showApiSettingsSheet = false
                Toast.makeText(
                    context,
                    if (newKey.isNotBlank()) "✓ Gemini API Key محفوظ • Key saved" else "سیٹنگز محفوظ ہو گئیں • Saved!",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onResetToDefault = {
                agentViewModel.setCustomApiKey("", context)
                showApiSettingsSheet = false
                Toast.makeText(
                    context,
                    "ڈیفالٹ اے آئی بحال کر دیا گیا • Reset to Default",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
            .imePadding()
    ) {
        // 1. Clean, Focused 2-Row Islamic AI Header
        SmartAgentCompactHeader(
            selectedMode = uiState.selectedMode,
            selectedLanguage = uiState.selectedLanguage,
            selectedModelTier = uiState.selectedModelTier,
            isSearchOpen = uiState.isSearchPanelOpen,
            isDarulIftaOpen = uiState.isDarulIftaPanelOpen,
            onNavigateBack = onNavigateBack,
            onSelectMode = { mode ->
                agentViewModel.selectMode(mode)
            },
            onToggleDarulIfta = {
                agentViewModel.toggleDarulIftaPanel()
            },
            onToggleSearch = {
                agentViewModel.toggleSearchPanel()
            },
            onCycleLanguage = {
                val nextLang = when (uiState.selectedLanguage) {
                    AgentLanguageMode.BILINGUAL -> AgentLanguageMode.URDU
                    AgentLanguageMode.URDU -> AgentLanguageMode.ENGLISH
                    AgentLanguageMode.ENGLISH -> AgentLanguageMode.BILINGUAL
                }
                agentViewModel.selectLanguage(nextLang)
            },
            // Only one model (Gemini 3.5 Flash) is used, so the badge opens settings instead of cycling
            onCycleModelTier = { showApiSettingsSheet = true },
            onOpenModelSettings = { showApiSettingsSheet = true },
            onClearChat = {
                ttsEngine?.stop()
                speakingMessageId = null
                agentViewModel.clearChat()
            }
        )

        // 2A. Interactive Mufti & Fiqh Consultation Hub (Ruling, Zakat, Mirath, Tafsir & Duas)
        AnimatedVisibility(
            visible = uiState.isDarulIftaPanelOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            MuftiDarulIftaConsultationPanel(
                isDark = isDark,
                onClosePanel = { agentViewModel.closeDarulIftaPanel() },
                onSelectTopic = { topic ->
                    focusManager.clearFocus()
                    agentViewModel.selectMode(topic.targetMode)
                    agentViewModel.closeDarulIftaPanel()
                    agentViewModel.askQuestion(topic.promptQuery)
                },
                onSubmitCustomRuling = { customQuestion, mode ->
                    if (customQuestion.isNotBlank()) {
                        focusManager.clearFocus()
                        agentViewModel.selectMode(mode)
                        agentViewModel.closeDarulIftaPanel()
                        agentViewModel.askQuestion(customQuestion)
                    }
                }
            )
        }

        // 2B. Smart Live Quran & Verse Search Panel (0ms Instant Surah, Ayah & Keyword Finder)
        AnimatedVisibility(
            visible = uiState.isSearchPanelOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            SmartQuranLiveSearchPanel(
                searchQuery = uiState.liveSearchQuery,
                searchResult = uiState.liveSearchResult,
                isDark = isDark,
                onQueryChange = { agentViewModel.updateLiveSearchQuery(it) },
                onClearQuery = { agentViewModel.updateLiveSearchQuery("") },
                onClosePanel = { agentViewModel.closeSearchPanel() },
                onSubmitSearchToChat = { queryToAsk ->
                    if (queryToAsk.isNotBlank()) {
                        focusManager.clearFocus()
                        agentViewModel.closeSearchPanel()
                        agentViewModel.askQuestion(queryToAsk)
                    }
                },
                onOpenSurah = { surahNum, ayahNum ->
                    focusManager.clearFocus()
                    onNavigateToSurah(surahNum, ayahNum)
                },
                onPlayAudio = { surahNum, ayahNum ->
                    onPlayAyahAudio(surahNum, ayahNum)
                },
                onAskAyahInChat = { surahNum, ayahNum ->
                    focusManager.clearFocus()
                    agentViewModel.closeSearchPanel()
                    agentViewModel.askQuestion("$surahNum:$ayahNum")
                }
            )
        }

        // 3. Main Scholar Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(displayedMessages, key = { it.id }) { message ->
                RoyalAgentMessageBubble(
                    message = message,
                    fontSizeScale = uiState.fontSizeMultiplier,
                    isSpeaking = speakingMessageId == message.id,
                    audioState = audioState,
                    onToggleSpeak = {
                        if (!isTtsReady) {
                            Toast.makeText(
                                context,
                                "آواز کا انجن لوڈ ہو رہا ہے...",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (speakingMessageId == message.id) {
                            ttsEngine?.stop()
                            speakingMessageId = null
                        } else {
                            val cleanSpeech = message.text
                                .replace("**", "")
                                .replace("###", "")
                                .replace("##", "")
                                .replace("﴾", "")
                                .replace("﴿", "")
                                .take(2500)
                            val langLocale = if (uiState.selectedLanguage == AgentLanguageMode.ENGLISH) {
                                Locale.US
                            } else {
                                Locale.forLanguageTag("ur-PK")
                            }
                            ttsEngine?.language = langLocale
                            ttsEngine?.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, message.id)
                            speakingMessageId = message.id
                        }
                    },
                    onToggleSave = {
                        agentViewModel.toggleSaveMessage(message.id)
                        Toast.makeText(
                            context,
                            if (!message.isSaved) "جواب محفوظ ہو گیا • Saved" else "محفوظ فہرست سے ہٹا دیا گیا",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onCopyText = { textToCopy ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Islamic Scholar Response", textToCopy))
                        Toast.makeText(
                            context,
                            "جواب کاپی ہو گیا • Copied",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onShareText = { textToShare ->
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "$textToShare\n\n— Al-Quran Al-Kareem (Islamic AI AI Scholar)"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "شیئر کریں • Share"))
                    },
                    onReportText = { reportedText ->
                        val body = "AI جواب میں غلطی / نامناسب مواد کی رپورٹ\n" +
                            "Report of a wrong or inappropriate AI answer\n\n" +
                            "مسئلہ کیا ہے؟ (What is wrong?):\n\n\n" +
                            "---- AI answer ----\n" + reportedText.take(1500)
                        val reportIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = android.net.Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_EMAIL, arrayOf(com.example.AppInfo.SUPPORT_EMAIL))
                            putExtra(Intent.EXTRA_SUBJECT, "Report AI answer • Quran & Tafsir")
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        try {
                            context.startActivity(reportIntent)
                        } catch (_: android.content.ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                "ای میل ایپ نہیں ملی • Email: ${com.example.AppInfo.SUPPORT_EMAIL}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onFollowUpClick = { followUpQuestion ->
                        agentViewModel.askQuestion(followUpQuestion)
                    },
                    onExecuteQuickAction = { action ->
                        when (action.actionType) {
                            "OPEN_SURAH" -> {
                                onNavigateToSurah(action.surahNumber, action.ayahNumber)
                            }
                            "PLAY_AUDIO" -> {
                                onPlayAyahAudio(action.surahNumber, action.ayahNumber)
                            }
                            "OPEN_MUSHAF" -> {
                                onOpenMushafPage(action.mushafPage)
                            }
                        }
                    }
                )
            }

            if (uiState.isGenerating) {
                item {
                    RoyalScholarThinkingIndicator(
                        mode = uiState.selectedMode,
                        modelTier = uiState.selectedModelTier
                    )
                }
            }
        }

        // 4. Clean Bottom Input Bar + Context Quick Prompts
        RoyalAgentBottomInputDock(
            selectedMode = uiState.selectedMode,
            inputText = uiState.currentInput,
            isLoading = uiState.isGenerating,
            onInputTextChange = { agentViewModel.onInputChange(it) },
            onQuickPromptClick = { prompt ->
                agentViewModel.askQuestion(prompt)
            },
            onVoiceInputClick = {
                val hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMicPermission) {
                    launchSpeechRecognizer()
                } else {
                    recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onSendClick = {
                if (uiState.currentInput.isNotBlank() && !uiState.isGenerating) {
                    focusManager.clearFocus()
                    agentViewModel.askQuestion()
                }
            }
        )
    }
}

@Composable
private fun SmartAgentCompactHeader(
    selectedMode: AgentMode,
    selectedLanguage: AgentLanguageMode,
    selectedModelTier: AgentModelTier,
    isSearchOpen: Boolean,
    isDarulIftaOpen: Boolean = false,
    onNavigateBack: () -> Unit,
    onSelectMode: (AgentMode) -> Unit,
    onToggleDarulIfta: () -> Unit = {},
    onToggleSearch: () -> Unit,
    onCycleLanguage: () -> Unit,
    onCycleModelTier: () -> Unit,
    onOpenModelSettings: () -> Unit,
    onClearChat: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AgentEmeraldDark,
                            AgentEmeraldMid,
                            Color(0xFF06251A)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 7.dp)
            ) {
                // Row 1: Islamic AI Title + Fast Model Switcher + Fiqh Hub + Search + Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            onClick = onNavigateBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = AgentGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(7.dp))

                        // Royal Medallion Avatar
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(AgentGoldBright, AgentGoldPrimary, Color(0xFFB38728))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "۞",
                                color = AgentEmeraldDark,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(7.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "اسلامی علمی رہنمائی AI",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    color = Color.White,
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                // 1-Tap Model Badge (Tap to switch Gemini 3.5 Flash / 4 Argon / 3.5 Lite)
                                Surface(
                                    onClick = onCycleModelTier,
                                    shape = RoundedCornerShape(6.dp),
                                    color = AgentGoldPrimary.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = selectedModelTier.badge,
                                        color = AgentGoldBright,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                            Text(
                                text = "فقہی رہنمائی • تفسیر القرآن • حدیث و فقہی مسائل",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Action Group: Fiqh Hub, Search, Language, Settings, New Chat
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 1. Fiqh & Scholar Quick Hub Button
                        Surface(
                            onClick = onToggleDarulIfta,
                            shape = RoundedCornerShape(9.dp),
                            color = if (isDarulIftaOpen) AgentGoldPrimary else Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(
                                1.dp,
                                if (isDarulIftaOpen) Color.White else AgentGoldPrimary.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("darul_ifta_hub_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = "⚖️", fontSize = 11.sp)
                                Text(
                                    text = "فقہی رہنمائی",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    color = if (isDarulIftaOpen) AgentEmeraldDark else AgentGoldBright,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 2. Smart Quran Search Button
                        Surface(
                            onClick = onToggleSearch,
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSearchOpen) AgentGoldPrimary else Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(
                                1.dp,
                                if (isSearchOpen) Color.White else AgentGoldPrimary.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("agent_search_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Quran Search",
                                    tint = if (isSearchOpen) AgentEmeraldDark else AgentGoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "سرچ",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    color = if (isSearchOpen) AgentEmeraldDark else Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 3. Language Pill (اردو / EN)
                        val shortLang = when (selectedLanguage) {
                            AgentLanguageMode.BILINGUAL -> "اردو+EN"
                            AgentLanguageMode.URDU -> "اردو"
                            AgentLanguageMode.ENGLISH -> "EN"
                        }
                        Surface(
                            onClick = onCycleLanguage,
                            shape = RoundedCornerShape(9.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Text(
                                    text = shortLang,
                                    color = AgentGoldBright,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // 4. Model / API Settings Icon
                        HeaderIconButton(
                            icon = Icons.Default.Tune,
                            contentDescription = "Model & API Settings",
                            isActive = false,
                            testTag = "api_settings_button",
                            onClick = onOpenModelSettings
                        )

                        // 5. Clear / New Chat Icon
                        HeaderIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "New Chat",
                            isActive = false,
                            testTag = "clear_chat_button",
                            onClick = onClearChat
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Row 2: Rich Islamic AI assistant Specializations (Equal 32.dp Height, Clean Urdu Labels)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ESSENTIAL_AGENT_MODES) { mode ->
                        val isSelected = mode == selectedMode
                        val (emoji, shortUrdu) = when (mode) {
                            AgentMode.MUFTI_ALIM -> "👳‍♂️" to "اسلامی علمی رہنمائی"
                            AgentMode.FIQH -> "⚖️" to "فقہی مسائل"
                            AgentMode.TAFSIR -> "✨" to "تفسیر القرآن"
                            AgentMode.HADITH -> "🕌" to "حدیث و سنت"
                            AgentMode.ZAKAT_MIRATH -> "🪙" to "زکوٰۃ، وراثت و تجارت"
                            AgentMode.QURAN_SEARCH -> "📖" to "قرآن و آیات سرچ"
                            AgentMode.DUAS -> "🤲" to "دعائیں و روحانی علاج"
                            AgentMode.SEERAH -> "🌙" to "سیرت النبی ﷺ و تاریخ"
                            AgentMode.PERSONAL_ASSISTANT -> "🌿" to "تزکیہ نفس و اصلاح"
                            else -> "🧭" to mode.titleUrdu
                        }
                        Surface(
                            onClick = { onSelectMode(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) {
                                AgentGoldPrimary
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.1.dp else 0.8.dp,
                                color = if (isSelected) Color.White else AgentGoldPrimary.copy(alpha = 0.38f)
                            ),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(text = emoji, fontSize = 12.sp)
                                Text(
                                    text = shortUrdu,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    color = if (isSelected) AgentEmeraldDark else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Golden Accent Line
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                AgentGoldPrimary.copy(alpha = 0.8f),
                                AgentGoldBright,
                                AgentGoldPrimary.copy(alpha = 0.8f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun MuftiDarulIftaConsultationPanel(
    isDark: Boolean,
    onClosePanel: () -> Unit,
    onSelectTopic: (DarulIftaQuickTopic) -> Unit,
    onSubmitCustomRuling: (String, AgentMode) -> Unit
) {
    var istiftaQuery by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF082219) else Color(0xFFFFFDF8),
        border = BorderStroke(1.2.dp, AgentGoldPrimary.copy(alpha = 0.8f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row: Fiqh & Scholarly Hub Title + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AgentEmeraldMid,
                        border = BorderStroke(0.8.dp, AgentGoldPrimary),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "⚖️", fontSize = 13.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "فقہی رہنمائی و علمی مشاورت حب • Islamic AI Hub",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isDark) AgentGoldBright else AgentEmeraldDark
                        )
                        Text(
                            text = "شرعی رہنمائی، زکوٰۃ نصاب، تقسیمِ وراثت، تفسیر اور شرعی رہنمائی",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    onClick = onClosePanel,
                    shape = RoundedCornerShape(8.dp),
                    color = AgentEmeraldMid.copy(alpha = 0.14f),
                    border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Fiqh Hub",
                            tint = if (isDark) AgentGoldBright else AgentEmeraldMid,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // 2-Row Grid of 8 Specialized Islamic AI Departments
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(DARUL_IFTA_QUICK_TOPICS) { topic ->
                    Surface(
                        onClick = { onSelectTopic(topic) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) Color(0xFF0D3325) else Color(0xFFF5EFE2),
                        border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.55f)),
                        modifier = Modifier.width(165.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(text = topic.emoji, fontSize = 13.sp)
                                Text(
                                    text = topic.titleUrdu,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isDark) AgentGoldBright else AgentEmeraldDark
                                )
                            }
                            Text(
                                text = topic.subtitleEn,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = TextStyle(textDirection = TextDirection.Ltr)
                            )
                        }
                    }
                }
            }

            // Quick Formal Istifta (شرعی استفتاء) Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = istiftaQuery,
                    onValueChange = { istiftaQuery = it },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    placeholder = {
                        Text(
                            text = "اپنا شرعی مسئلہ، زکوٰۃ کی رقم یا وراثت کا سوال یہاں لکھیں...",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AgentGoldPrimary,
                        unfocusedBorderColor = AgentGoldPrimary.copy(alpha = 0.45f),
                        focusedContainerColor = if (isDark) Color(0xFF051710) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF051710) else Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (istiftaQuery.isNotBlank()) {
                                onSubmitCustomRuling(istiftaQuery, AgentMode.FIQH)
                                istiftaQuery = ""
                            }
                        }
                    )
                )

                Surface(
                    onClick = {
                        if (istiftaQuery.isNotBlank()) {
                            onSubmitCustomRuling(istiftaQuery, AgentMode.FIQH)
                            istiftaQuery = ""
                        }
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = AgentEmeraldMid,
                    border = BorderStroke(1.dp, AgentGoldPrimary),
                    modifier = Modifier.height(42.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(text = "⚖️", fontSize = 12.sp)
                        Text(
                            text = "شرعی رہنمائی پوچھیں",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AgentGoldBright,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartQuranLiveSearchPanel(
    searchQuery: String,
    searchResult: LiveQuranSearchResult,
    isDark: Boolean,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onClosePanel: () -> Unit,
    onSubmitSearchToChat: (String) -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onPlayAudio: (Int, Int) -> Unit,
    onAskAyahInChat: (Int, Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF082219) else Color(0xFFFFFDF8),
        border = BorderStroke(1.2.dp, AgentGoldPrimary.copy(alpha = 0.75f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Top Search Input Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("live_quran_search_input"),
                    placeholder = {
                        Text(
                            text = "سورۃ، آیت (2:255) یا لفظ لکھیں (جیسے: صبر، نماز، رزق)...",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = AgentGoldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = onClearQuery) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AgentGoldPrimary,
                        unfocusedBorderColor = AgentGoldPrimary.copy(alpha = 0.45f),
                        focusedContainerColor = if (isDark) Color(0xFF051710) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF051710) else Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmitSearchToChat(searchQuery) }
                    )
                )

                // Close Search Panel Button
                Surface(
                    onClick = onClosePanel,
                    shape = RoundedCornerShape(10.dp),
                    color = AgentEmeraldMid.copy(alpha = 0.15f),
                    border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Close Search",
                            tint = if (isDark) AgentGoldBright else AgentEmeraldMid
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            if (searchQuery.isBlank()) {
                // Quick Popular Surah & Ayah Chips when input is empty
                Text(
                    text = "فوری قرآنی انتخاب • Quick Surah & Ayah Access:",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) AgentGoldBright else AgentEmeraldMid
                )
                Spacer(modifier = Modifier.height(5.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(QUICK_SEARCH_CHIPS) { chip ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF0D3325) else Color(0xFFF3EFE4),
                            border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onAskAyahInChat(chip.surahNumber, chip.ayahNumber) }
                                        .padding(horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = chip.labelUrdu,
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) AgentGoldBright else AgentEmeraldDark
                                    )
                                    Text(
                                        text = chip.ref,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // 1-Tap Open Surah
                                Surface(
                                    onClick = { onOpenSurah(chip.surahNumber, chip.ayahNumber) },
                                    shape = CircleShape,
                                    color = AgentEmeraldMid,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = "Open ${chip.ref}",
                                            tint = AgentGoldBright,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }

                                // 1-Tap Play Audio
                                Surface(
                                    onClick = { onPlayAudio(chip.surahNumber, chip.ayahNumber) },
                                    shape = CircleShape,
                                    color = AgentGoldPrimary,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = "Play ${chip.ref}",
                                            tint = AgentEmeraldDark,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Live Instant Results (Surahs + Kanzul Iman Verses)
                val hasSurahs = searchResult.matchedSurahs.isNotEmpty()
                val hasAyahs = searchResult.matchedAyahs.isNotEmpty()

                if (!hasSurahs && !hasAyahs) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "اے آئی عالم سے \"$searchQuery\" کے بارے میں تفصیلی جواب پوچھیں",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onSubmitSearchToChat(searchQuery) },
                            colors = ButtonDefaults.buttonColors(containerColor = AgentEmeraldMid),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = "پوچھیں • Ask AI",
                                fontSize = 11.sp,
                                color = AgentGoldBright,
                                fontWeight = FontWeight.Bold,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Matched Surahs
                        if (hasSurahs) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(searchResult.matchedSurahs, key = { it.number }) { surah: LiveSurahMatch ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = AgentEmeraldMid,
                                        border = BorderStroke(1.dp, AgentGoldPrimary),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${surah.number}. ${surah.nameArabic} (${surah.nameEnglish})",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                color = AgentGoldBright,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable {
                                                    onAskAyahInChat(surah.number, 1)
                                                }
                                            )
                                            Surface(
                                                onClick = { onOpenSurah(surah.number, 1) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color.White.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    text = "📖 کھولیں",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = { onPlayAudio(surah.number, 1) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = AgentGoldPrimary
                                            ) {
                                                Text(
                                                    text = "🔊 تلاوت",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    color = AgentEmeraldDark,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Matched Ayahs with Arabic & Kanzul Iman Urdu
                        searchResult.matchedAyahs.forEach { ayah: LiveAyahMatch ->
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (isDark) Color(0xFF0C2E21) else Color(0xFFF6F1E5),
                                border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${ayah.surahNameArabic} [${ayah.surahNumber}:${ayah.ayahNumber}] • پارہ ${ayah.juz}",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) AgentGoldBright else AgentEmeraldMid
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Surface(
                                                onClick = { onOpenSurah(ayah.surahNumber, ayah.ayahNumber) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = AgentEmeraldMid
                                            ) {
                                                Text(
                                                    text = "📖 سورۃ کھولیں",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    color = AgentGoldBright,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = { onPlayAudio(ayah.surahNumber, ayah.ayahNumber) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = AgentGoldPrimary
                                            ) {
                                                Text(
                                                    text = "🔊 سنیں",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    color = AgentEmeraldDark,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = { onAskAyahInChat(ayah.surahNumber, ayah.ayahNumber) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isDark) Color(0xFF154D38) else Color.White,
                                                border = BorderStroke(0.7.dp, AgentGoldPrimary)
                                            ) {
                                                Text(
                                                    text = "✨ تفصیل",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    color = if (isDark) Color.White else AgentEmeraldDark,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = ayah.textArabic,
                                        fontFamily = IndoPakQuranFontFamily,
                                        fontSize = 17.sp,
                                        lineHeight = 27.sp,
                                        color = if (isDark) AgentGoldBright else AgentEmeraldDark,
                                        textAlign = TextAlign.Right,
                                        style = TextStyle(textDirection = TextDirection.Rtl),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Text(
                                        text = "اردو ترجمہ: ${ayah.translationKanzulIman}",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Right,
                                        style = TextStyle(textDirection = TextDirection.Rtl),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (isActive) AgentGoldPrimary else Color.White.copy(alpha = 0.08f),
        border = BorderStroke(
            0.9.dp,
            if (isActive) Color.White else AgentGoldPrimary.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .size(32.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) AgentEmeraldDark else AgentGoldBright,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun RoyalAgentMessageBubble(
    message: ChatMessage,
    fontSizeScale: Float,
    isSpeaking: Boolean,
    audioState: AudioPlaybackState,
    onToggleSpeak: () -> Unit,
    onToggleSave: () -> Unit = {},
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onReportText: (String) -> Unit = {},
    onFollowUpClick: (String) -> Unit,
    onExecuteQuickAction: (AgentQuickAction) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }
    val formattedTime = remember(message.timestamp) { timeFormat.format(Date(message.timestamp)) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isFromUser) Alignment.End else Alignment.Start
    ) {
        if (message.isFromUser) {
            // Royal User Query Card
            Surface(
                modifier = Modifier.widthIn(max = 320.dp),
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 4.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = Color.Transparent,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(AgentEmeraldMid, AgentEmeraldLight)
                            )
                        )
                        .border(
                            1.dp,
                            AgentGoldPrimary.copy(alpha = 0.55f),
                            RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 4.dp,
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        val isRtlUser = containsUrduOrArabicScript(message.text)
                        Text(
                            text = message.text,
                            fontFamily = if (isRtlUser) JameelNooriNastaleeqFontFamily else null,
                            color = Color.White,
                            fontSize = ((if (isRtlUser) 16f else 14f) * fontSizeScale).sp,
                            lineHeight = ((if (isRtlUser) 25f else 20f) * fontSizeScale).sp,
                            textAlign = if (isRtlUser) TextAlign.Right else TextAlign.Start,
                            style = TextStyle(
                                textDirection = if (isRtlUser) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = formattedTime,
                                color = AgentGoldBright.copy(alpha = 0.8f),
                                fontSize = 9.sp
                            )
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                tint = AgentGoldBright,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Royal AI Scholar Manuscript Card
            val cardBg = if (isDark) Color(0xFF0A241B) else Color(0xFFFFFDF8)
            val borderBrush = Brush.linearGradient(
                colors = listOf(
                    AgentGoldPrimary.copy(alpha = 0.85f),
                    AgentGoldPrimary.copy(alpha = 0.4f),
                    AgentGoldPrimary.copy(alpha = 0.85f)
                )
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                border = BorderStroke(1.2.dp, borderBrush),
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Royal Emerald & Gold Top Header inside Scholar Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        AgentEmeraldDark,
                                        AgentEmeraldMid,
                                        Color(0xFF0D4430)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AgentGoldBright, AgentGoldPrimary)
                                        )
                                    )
                                    .border(0.8.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "۞",
                                    color = AgentEmeraldDark,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = message.sourceBadge,
                                color = AgentGoldBright,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(textDirection = TextDirection.Ltr)
                            )
                        }

                        // Compact Action Row (Speak, Bookmark, Copy, Share)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = onToggleSpeak,
                                shape = RoundedCornerShape(7.dp),
                                color = if (isSpeaking) AgentGoldPrimary else Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.65f)),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Speak Answer",
                                        tint = if (isSpeaking) AgentEmeraldDark else AgentGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isSpeaking) "روکیں" else "سنیں",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSpeaking) AgentEmeraldDark else Color.White
                                    )
                                }
                            }

                            Surface(
                                onClick = onToggleSave,
                                shape = RoundedCornerShape(7.dp),
                                color = if (message.isSaved) AgentGoldPrimary else Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (message.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Save Answer",
                                        tint = if (message.isSaved) AgentEmeraldDark else AgentGoldBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { onCopyText(message.text) },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = AgentGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { onShareText(message.text) },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share",
                                        tint = AgentGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            // Report a wrong / offensive AI answer (Google Play AI-generated content policy)
                            Surface(
                                onClick = { onReportText(message.text) },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.1f),
                                border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("report_ai_answer_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Flag,
                                        contentDescription = "Report AI answer",
                                        tint = AgentGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AgentGoldPrimary.copy(alpha = 0.35f), thickness = 0.9.dp)

                    // Formatted Scholar Content Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        FormattedRoyalScholarResponse(
                            rawText = message.text,
                            fontSizeScale = fontSizeScale,
                            isDark = isDark
                        )

                        // Shown under every AI answer (not the welcome card): AI text is not a fatwa
                        if (message.sourceBadge.startsWith("Gemini API")) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "⚠️ یہ AI کا تیار کردہ جواب ہے، فتویٰ نہیں — غلطی ممکن ہے۔ اپنے مسئلے کے لیے مستند عالم سے تصدیق کریں۔ • AI-generated, may contain mistakes; not a fatwa.",
                                fontSize = (11f * fontSizeScale).sp,
                                lineHeight = (16f * fontSizeScale).sp,
                                color = if (isDark) Color(0xFFE8D9A8) else Color(0xFF7A5A12),
                                textAlign = TextAlign.Right,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_disclaimer"),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }

                        // Equal-Sized 3-Column Smart Interactive Actions Grid
                        if (message.quickActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                message.quickActions.take(3).forEach { action ->
                                    val isAudioAction = action.actionType == "PLAY_AUDIO"
                                    val isCurrentlyPlayingThis = isAudioAction &&
                                        audioState.isPlaying &&
                                        audioState.currentSurah == action.surahNumber

                                    val actionIcon = when (action.actionType) {
                                        "OPEN_SURAH" -> Icons.AutoMirrored.Filled.MenuBook
                                        "PLAY_AUDIO" -> if (isCurrentlyPlayingThis) {
                                            Icons.Default.PauseCircleFilled
                                        } else {
                                            Icons.Default.PlayCircleFilled
                                        }
                                        else -> Icons.Default.AutoStories
                                    }

                                    val shortUrduLabel = when (action.actionType) {
                                        "OPEN_SURAH" -> "سورۃ کھولیں"
                                        "PLAY_AUDIO" -> if (isCurrentlyPlayingThis) "تلاوت روکیں" else "تلاوت سنیں"
                                        else -> "مصحف صفحہ ${action.mushafPage}"
                                    }

                                    Surface(
                                        onClick = { onExecuteQuickAction(action) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isCurrentlyPlayingThis) {
                                            AgentGoldPrimary
                                        } else if (isAudioAction) {
                                            AgentEmeraldMid
                                        } else {
                                            if (isDark) Color(0xFF0E3526) else Color(0xFFF3EFE4)
                                        },
                                        border = BorderStroke(
                                            0.9.dp,
                                            if (isCurrentlyPlayingThis || isAudioAction) {
                                                AgentGoldPrimary
                                            } else {
                                                AgentGoldPrimary.copy(alpha = 0.55f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = actionIcon,
                                                contentDescription = action.titleEn,
                                                tint = if (isCurrentlyPlayingThis) {
                                                    AgentEmeraldDark
                                                } else if (isAudioAction) {
                                                    AgentGoldBright
                                                } else {
                                                    if (isDark) AgentGoldBright else AgentEmeraldMid
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = shortUrduLabel,
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (isCurrentlyPlayingThis) {
                                                    AgentEmeraldDark
                                                } else if (isAudioAction) {
                                                    Color.White
                                                } else {
                                                    if (isDark) Color.White else AgentEmeraldDark
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Follow-Up Suggested Questions — 2 Equal Columns
            if (message.followUpQuestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.followUpQuestions.take(2).forEach { followUp ->
                        Surface(
                            onClick = { onFollowUpClick(followUp) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF0E3325) else Color(0xFFF3EFE4),
                            border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = AgentGoldPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = followUp,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    color = if (isDark) AgentGoldBright else AgentEmeraldDark,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormattedRoyalScholarResponse(
    rawText: String,
    fontSizeScale: Float,
    isDark: Boolean
) {
    val lines = remember(rawText) { rawText.lines() }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                return@forEach
            }

            when {
                trimmed == "---" || trimmed == "***" || trimmed.startsWith("━━━") -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 3.dp),
                        color = AgentGoldPrimary.copy(alpha = 0.28f)
                    )
                }

                trimmed.startsWith("###") || trimmed.startsWith("##") || trimmed.startsWith("📖") || trimmed.startsWith("🌐") || trimmed.startsWith("★") || trimmed.startsWith("💡") || trimmed.startsWith("📌") || trimmed.startsWith("✨") -> {
                    val headerText = trimmed.removePrefix("###").removePrefix("##").trim()
                    val isRtl = containsUrduOrArabicScript(headerText)
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isDark) Color(0xFF0E3627) else Color(0xFFF3EDE0),
                        border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = parseBoldAnnotations(headerText),
                            fontFamily = if (isRtl) JameelNooriNastaleeqFontFamily else null,
                            fontWeight = FontWeight.Bold,
                            fontSize = ((if (isRtl) 16f else 13.5f) * fontSizeScale).sp,
                            lineHeight = ((if (isRtl) 25f else 20f) * fontSizeScale).sp,
                            color = if (isDark) AgentGoldBright else AgentEmeraldMid,
                            textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                            style = TextStyle(
                                textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                isGenuineArabicVerseLine(trimmed) -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) Color(0xFF061B13) else Color(0xFFFBF7EC),
                        border = BorderStroke(1.1.dp, AgentGoldPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = parseBoldAnnotations(trimmed),
                                fontFamily = IndoPakQuranFontFamily,
                                fontSize = (20f * fontSizeScale).sp,
                                lineHeight = (33f * fontSizeScale).sp,
                                color = if (isDark) AgentGoldBright else AgentEmeraldDark,
                                textAlign = TextAlign.Center,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                else -> {
                    val isRtl = containsUrduOrArabicScript(trimmed)
                    Text(
                        text = parseBoldAnnotations(trimmed),
                        fontFamily = if (isRtl) JameelNooriNastaleeqFontFamily else AmiriQuranFontFamily,
                        fontSize = ((if (isRtl) 16f else 14f) * fontSizeScale).sp,
                        lineHeight = ((if (isRtl) 26f else 21f) * fontSizeScale).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = if (isRtl) TextAlign.Right else TextAlign.Start,
                        style = TextStyle(
                            textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun parseBoldAnnotations(text: String) = buildAnnotatedString {
    val parts = text.split("**")
    parts.forEachIndexed { index, segment ->
        if (index % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(segment)
            }
        } else {
            append(segment)
        }
    }
}

private fun containsUrduOrArabicScript(text: String): Boolean {
    return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\u0750'..'\u077F' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF' }
}

private fun isGenuineArabicVerseLine(text: String): Boolean {
    if (text.contains("﴾") || text.contains("﴿")) return true
    val urduSpecificChars = setOf('ٹ', 'ڈ', 'ڑ', 'ں', 'ے', 'پ', 'چ', 'گ', 'ھ')
    if (text.any { it in urduSpecificChars }) return false
    val harakatCount = text.count { it in '\u064B'..'\u065F' || it == '\u0670' }
    return harakatCount >= 4 && containsUrduOrArabicScript(text)
}

@Composable
private fun RoyalScholarThinkingIndicator(
    mode: AgentMode,
    modelTier: AgentModelTier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(AgentEmeraldDark, AgentEmeraldMid)
                    )
                )
                .border(1.dp, AgentGoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp,
                color = AgentGoldBright
            )
            Column {
                Text(
                    text = "اسلامی علمی رہنمائی شرعی و علمی جواب تیار کر رہے ہیں...",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
                Text(
                    text = "${modelTier.badge} • ${mode.title} • Fiqh & Scholar Engine",
                    fontSize = 10.sp,
                    color = AgentGoldBright,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }
        }
    }
}

@Composable
private fun RoyalAgentBottomInputDock(
    selectedMode: AgentMode,
    inputText: String,
    isLoading: Boolean,
    onInputTextChange: (String) -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onVoiceInputClick: () -> Unit,
    onSendClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val suggestions = remember(selectedMode) {
        when (selectedMode) {
            AgentMode.MUFTI_ALIM -> listOf(
                "نماز میں سجدۂ سہو واجب ہونے کی صورتیں",
                "زکوٰۃ کے نصاب اور حساب کا شرعی طریقہ",
                "اسلام میں حلال تجارت اور آن لائن کاروبار کے اصول",
                "وراثت (میراث) کی تقسیم کے شرعی حصے"
            )
            AgentMode.FIQH -> listOf(
                "نماز میں سجدۂ سہو کا طریقہ اور احکام",
                "قضا نمازیں ادا کرنے کا شرعی طریقہ",
                "مسافر کی قصر نماز کے شرعی احکام",
                "نکاح، حق مہر اور زوجین کے شرعی حقوق"
            )
            AgentMode.ZAKAT_MIRATH -> listOf(
                "سونے، چاندی اور نقد رقم پر زکوٰۃ کا نصاب",
                "وراثت (میراث) میں بیٹے، بیٹی اور بیوہ کا حصہ",
                "مالِ تجارت اور زیورات پر زکوٰۃ کا حکم",
                "مضاربت اور شرکت کے شرعی اصول"
            )
            AgentMode.TAFSIR -> listOf(
                "سورۃ الفاتحہ کی مکمل علمی تفسیر",
                "آیت الکرسی (2:255) کی تفسیر و شانِ نزول",
                "سورۃ الاخلاص کی فضیلت و تفسیر",
                "سورۃ الملک (67:1) کی فضیلت اور تفسیر"
            )
            AgentMode.HADITH -> listOf(
                "اخلاقِ حسنہ پر صحیح احادیثِ نبویہ ﷺ",
                "درود شریف کی فضیلت پر احادیث",
                "والدین کے حقوق پر صحیح احادیث",
                "تہجد اور رات کی عبادت پر احادیث"
            )
            AgentMode.QURAN_SEARCH -> listOf(
                "آیت الکرسی (2:255) بمعہ اردو ترجمہ",
                "سورۃ یٰسٓ (36:1) کی ابتدائی آیات",
                "صبر اور توکل کی قرآنی آیات",
                "رزق میں برکت کی قرآنی آیات"
            )
            AgentMode.DUAS -> listOf(
                "نمازِ استخارہ کا مسنون طریقہ اور دعا",
                "قرض اور پریشانی سے نجات کی مسنون دعا",
                "بیماری اور درد سے شفا کا نبوی دم",
                "صبح و شام کے مسنون اذکار"
            )
            AgentMode.SEERAH -> listOf(
                "حضور نبی کریم ﷺ کا اخلاقِ حسنہ اور حلم",
                "فتحِ مکہ اور عام معافی کا تاریخی واقعہ",
                "صحابہ کرام رضی اللہ عنہم کا عشقِ رسول ﷺ",
                "ہجرتِ مدینہ اور مواخاتِ مدینہ کے اسباق"
            )
            else -> listOf(
                "دل کی اصلاح اور تقویٰ حاصل کرنے کے طریقے",
                "نماز میں کامل خشوع و خضوع کیسے پیدا کریں؟",
                "آج کا روحانی معمول اور تلاوت کا شیڈول",
                "30 روزہ ختمِ قرآن پلان"
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isDark) Color(0xFF071E16) else Color(0xFFFAF6EC),
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, AgentGoldPrimary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp, bottom = 6.dp)
        ) {
            // Quick Suggestion Pills
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(suggestions) { suggestion ->
                    Surface(
                        onClick = { onQuickPromptClick(suggestion) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF0E3526) else Color.White,
                        border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = "⚖️", fontSize = 10.sp)
                            Text(
                                text = suggestion,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                color = if (isDark) AgentGoldBright else AgentEmeraldDark,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Input Row: Equal-Height Text Field + 42.dp Voice Mic + 42.dp Send Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputTextChange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .testTag("agent_input_field"),
                    placeholder = {
                        Text(
                            text = "اسلامی AI سے شرعی مسئلہ، شرعی رہنمائی، تفسیر، حدیث یا آیت (2:255) پوچھیں...",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 2,
                    shape = RoundedCornerShape(21.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AgentGoldPrimary,
                        unfocusedBorderColor = AgentGoldPrimary.copy(alpha = 0.4f),
                        focusedContainerColor = if (isDark) Color(0xFF0A291E) else Color.White,
                        unfocusedContainerColor = if (isDark) Color(0xFF0A291E) else Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendClick() })
                )

                // Voice Mic Button (Equal 42.dp)
                Surface(
                    onClick = onVoiceInputClick,
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF0E3526) else AgentEmeraldMid.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, AgentGoldPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("agent_voice_input_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Voice Input",
                            tint = if (isDark) AgentGoldBright else AgentEmeraldMid,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Send Button (Equal 42.dp)
                val canSend = inputText.isNotBlank() && !isLoading
                Surface(
                    onClick = onSendClick,
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) AgentGoldPrimary else AgentGoldPrimary.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, if (canSend) Color.White.copy(alpha = 0.6f) else Color.Transparent),
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(if (canSend) 3.dp else 0.dp, CircleShape)
                        .testTag("agent_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Question",
                            tint = AgentEmeraldDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentApiSettingsBottomSheet(
    currentApiKey: String,
    isTestingApi: Boolean,
    apiTestStatus: String?,
    selectedModelTier: AgentModelTier,
    selectedLanguage: AgentLanguageMode = AgentLanguageMode.BILINGUAL,
    fontSizeMultiplier: Float = 1.0f,
    autoSpeakEnabled: Boolean = false,
    onDismiss: () -> Unit,
    onSelectModelTier: (AgentModelTier) -> Unit,
    onSelectLanguage: (AgentLanguageMode) -> Unit = {},
    onAdjustFontSize: (Float) -> Unit = {},
    onToggleAutoSpeak: () -> Unit = {},
    onTestApiKey: (String) -> Unit,
    onSaveKey: (String) -> Unit,
    onResetToDefault: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val sheetContainerBg = if (isDark) Color(0xFF061B13) else Color(0xFFFAF6EC)

    // Gemini API key typed by the user. Closing the sheet in ANY way (Back, X, tap outside) keeps a
    // changed key, so it is never lost because the Done button was hidden behind the keyboard.
    var keyInput by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    val closeSheet: () -> Unit = {
        if (keyInput.trim() != currentApiKey) onSaveKey(keyInput.trim()) else onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = closeSheet,
        containerColor = sheetContainerBg,
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(AgentGoldPrimary.copy(alpha = 0.4f), AgentGoldPrimary, AgentGoldPrimary.copy(alpha = 0.4f))
                            )
                        )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Compact Royal Emerald & Illuminated Gold Hero Header Banner (Zero Extra Space)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, AgentGoldPrimary),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    AgentEmeraldDark,
                                    AgentEmeraldMid,
                                    Color(0xFF0E4933)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(AgentGoldBright, AgentGoldPrimary, Color(0xFFB38728))
                                        )
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "۞",
                                    color = AgentEmeraldDark,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "جیمنائی اے آئی سیٹنگز",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White,
                                    style = TextStyle(textDirection = TextDirection.Rtl),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Gemini 3.5 Flash • AI Settings",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = AgentGoldBright,
                                    style = TextStyle(textDirection = TextDirection.Ltr)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            onClick = closeSheet,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.9.dp, AgentGoldPrimary.copy(alpha = 0.55f)),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Settings",
                                    tint = AgentGoldBright,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Compact Verified Status Bar (Fixed weight & softWrap = false so zero vertical wrapping)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.24f),
                        border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Gemini API",
                                        tint = AgentGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (currentApiKey.isNotBlank()) "Gemini API Key • Direct" else "Gemini API • No key",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = AgentGoldBright,
                                        style = TextStyle(textDirection = TextDirection.Ltr)
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF196B49),
                                    border = BorderStroke(0.7.dp, AgentGoldBright.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = if (currentApiKey.isNotBlank()) "✓ کلید • KEY SET" else "⚠ NO KEY",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (currentApiKey.isNotBlank()) "Gemini API کلید سے براہِ راست کنکشن — ایک ماڈل: Gemini 3.5 Flash۔" else "AI کے لیے نیچے Gemini API Key درج کریں۔",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color.White.copy(alpha = 0.92f),
                                textAlign = TextAlign.Right,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 2. Section Header: Select Gemini Model
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDark) AgentGoldBright else AgentEmeraldMid,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "SELECT GEMINI ENGINE",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        color = if (isDark) AgentGoldBright else AgentEmeraldMid,
                        style = TextStyle(textDirection = TextDirection.Ltr)
                    )
                }

                Text(
                    text = "تیز رفتار جیمنائی ماڈل منتخب کریں",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    color = if (isDark) Color.White else AgentEmeraldDark,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
            }

            // 3. Compact & Sleek Gemini Model Cards (Zero Vertical Wrapping or Extra Empty Space)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                AgentModelTier.entries.forEach { tier ->
                    val isSelected = tier == selectedModelTier
                    val (emojiIcon, rolePillText, urduSubtitle, featureTags) = when (tier) {
                        AgentModelTier.FLASH -> Quadruple(
                            "⚡",
                            "ULTRA-FAST",
                            "جیمنائی 3.5 فلیش — تیز ترین اسلامی علمی رہنمائی",
                            listOf("فقہی مسائل", "تفسیر و حدیث", "لائیو اسٹریمنگ")
                        )
                    }

                    Surface(
                        onClick = { onSelectModelTier(tier) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            if (isDark) Color(0xFF0C3425) else Color(0xFF093223)
                        } else {
                            if (isDark) Color(0xFF0B251B) else Color.White
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) AgentGoldPrimary else AgentGoldPrimary.copy(alpha = 0.38f)
                        ),
                        shadowElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Top Row: Model Icon + Clean English Title + Compact Role Pill + Selection Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) AgentGoldPrimary else AgentEmeraldMid.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isSelected) Color.White.copy(alpha = 0.7f) else AgentGoldPrimary.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = emojiIcon, fontSize = 14.sp)
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = tier.title,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                color = if (isSelected) Color.White else if (isDark) Color.White else AgentEmeraldDark,
                                                style = TextStyle(textDirection = TextDirection.Ltr)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = if (isSelected) {
                                                    AgentGoldPrimary.copy(alpha = 0.24f)
                                                } else {
                                                    AgentEmeraldMid.copy(alpha = 0.1f)
                                                },
                                                border = BorderStroke(
                                                    0.6.dp,
                                                    if (isSelected) AgentGoldBright else AgentGoldPrimary.copy(alpha = 0.45f)
                                                )
                                            ) {
                                                Text(
                                                    text = rolePillText,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    color = if (isSelected) AgentGoldBright else if (isDark) AgentGoldBright else AgentEmeraldMid,
                                                    style = TextStyle(textDirection = TextDirection.Ltr),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = urduSubtitle,
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isSelected) AgentGoldBright else if (isDark) Color.White.copy(alpha = 0.9f) else AgentEmeraldDark,
                                            style = TextStyle(textDirection = TextDirection.Rtl)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Selection Badge / Checkmark Pill (Single-line guaranteed)
                                Surface(
                                    onClick = { onSelectModelTier(tier) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) AgentGoldPrimary else Color.Transparent,
                                    border = BorderStroke(
                                        1.1.dp,
                                        if (isSelected) Color.White else AgentGoldPrimary.copy(alpha = 0.55f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) AgentEmeraldDark else AgentGoldPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isSelected) "فعال" else "منتخب",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = if (isSelected) AgentEmeraldDark else if (isDark) AgentGoldBright else AgentEmeraldMid
                                        )
                                    }
                                }
                            }

                            // Compact Feature Tags Row (Single horizontal line)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                featureTags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) {
                                            Color.White.copy(alpha = 0.12f)
                                        } else {
                                            if (isDark) Color(0xFF0E3325) else Color(0xFFF3EFE4)
                                        },
                                        border = BorderStroke(
                                            0.6.dp,
                                            AgentGoldPrimary.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Text(
                                            text = tag,
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = if (isSelected) AgentGoldBright else if (isDark) AgentGoldBright else AgentEmeraldDark,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Scholar Experience & Reading Preferences Card (Language, Font Scale, Auto-Speak)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF0B251B) else Color.White,
                border = BorderStroke(1.dp, AgentGoldPrimary.copy(alpha = 0.45f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SCHOLAR PREFERENCES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            color = if (isDark) AgentGoldBright else AgentEmeraldMid,
                            style = TextStyle(textDirection = TextDirection.Ltr)
                        )
                        Text(
                            text = "زبان، خط کا سائز اور تلاوت سیٹنگز",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isDark) Color.White else AgentEmeraldDark,
                            style = TextStyle(textDirection = TextDirection.Rtl)
                        )
                    }

                    // Language Mode Selector (3 Equal Pills)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AgentLanguageMode.entries.forEach { langMode ->
                            val isLangSelected = langMode == selectedLanguage
                            Surface(
                                onClick = { onSelectLanguage(langMode) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isLangSelected) {
                                    AgentEmeraldMid
                                } else {
                                    if (isDark) Color(0xFF0E3325) else Color(0xFFF3EFE4)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isLangSelected) AgentGoldPrimary else AgentGoldPrimary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = langMode.title,
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLangSelected) AgentGoldBright else if (isDark) Color.White else AgentEmeraldDark
                                    )
                                }
                            }
                        }
                    }

                    // Font Size Scale Stepper + Auto-Speak Voice Toggle in 1 Compact Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Font Size Stepper Card
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color(0xFF0E3325) else Color(0xFFF5F0E4),
                            border = BorderStroke(0.8.dp, AgentGoldPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    onClick = { onAdjustFontSize(-0.1f) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = AgentEmeraldMid,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "A-",
                                            color = AgentGoldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = "خط ${(fontSizeMultiplier * 100).toInt()}%",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color.White else AgentEmeraldDark
                                )

                                Surface(
                                    onClick = { onAdjustFontSize(0.1f) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = AgentEmeraldMid,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "A+",
                                            color = AgentGoldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Auto-Speak Toggle Pill
                        Surface(
                            onClick = onToggleAutoSpeak,
                            shape = RoundedCornerShape(10.dp),
                            color = if (autoSpeakEnabled) {
                                AgentEmeraldMid
                            } else {
                                if (isDark) Color(0xFF0E3325) else Color(0xFFF5F0E4)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (autoSpeakEnabled) AgentGoldPrimary else AgentGoldPrimary.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = if (autoSpeakEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = "Auto Speak",
                                    tint = if (autoSpeakEnabled) AgentGoldBright else if (isDark) AgentGoldBright else AgentEmeraldMid,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (autoSpeakEnabled) "آٹو بیان: آن" else "آٹو بیان: آف",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (autoSpeakEnabled) Color.White else if (isDark) Color.White else AgentEmeraldDark
                                )
                            }
                        }
                    }
                }
            }

            // 4b. Gemini API key (from aistudio.google.com/apikey). With a key the agent talks to the
            //     Gemini API directly.
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it.trim() },
                singleLine = true,
                label = { Text("Gemini API Key (AIza…)") },
                supportingText = {
                    Text(
                        if (keyInput.isBlank()) "خالی: ایپ کی اپنی key استعمال ہوگی • Empty uses built-in key"
                        else "کلید سے براہِ راست Gemini • Direct Gemini API",
                        fontSize = 11.sp
                    )
                },
                visualTransformation = PasswordVisualTransformation(),
                // Keyboard ✓ saves the key directly
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSaveKey(keyInput.trim()) }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_api_key_field")
            )

            // 5. Connection Test Result Banner (when available)
            if (!apiTestStatus.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) Color(0xFF0E3928) else Color(0xFFEAF5EE),
                    border = BorderStroke(1.dp, AgentGoldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isDark) AgentGoldBright else AgentEmeraldMid,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = apiTestStatus,
                            fontSize = 12.sp,
                            color = if (isDark) Color.White else AgentEmeraldDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 6. Bottom Royal Action Buttons Row (Test AI Connection + Save & Close)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { if (!isTestingApi) onTestApiKey(keyInput) },
                    shape = RoundedCornerShape(13.dp),
                    color = if (isDark) Color(0xFF0D3325) else Color.White,
                    border = BorderStroke(1.2.dp, AgentGoldPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("test_ai_connection_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isTestingApi) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                strokeWidth = 2.dp,
                                color = AgentGoldPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "چیک ہو رہا ہے...",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AgentGoldBright else AgentEmeraldDark
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = AgentGoldPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "کنکشن ٹیسٹ • Test AI",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AgentGoldBright else AgentEmeraldDark
                            )
                        }
                    }
                }

                Surface(
                    onClick = { onSaveKey(keyInput.trim()) },
                    shape = RoundedCornerShape(13.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, AgentGoldBright),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("save_ai_settings_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AgentEmeraldDark, AgentEmeraldMid, AgentEmeraldLight)
                                )
                            )
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AgentGoldBright,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "محفوظ کریں • Done",
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 15.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

