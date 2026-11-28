package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.dataset.TafsirDataset
import com.example.data.model.Ayah
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.data.model.TafsirSystemMode
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.util.QuranWordByWordEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val RawPrefixRegex = Regex(
    """^(?:سور[ۃة]\s*(?:نمبر)?\s*\d+\s*[،,:-]?\s*آیت\s*(?:نمبر)?\s*\d+\s*[:۔-]?\s*|Surah\s*\d+\s*[,:-]?\s*Ayah\s*\d+\s*[:.-]?\s*)""",
    RegexOption.IGNORE_CASE
)
private val CitationRegex = Regex("""(\[[^\]]+\]|«[^»]+»|﴿[^﴾]+﴾|【[^】]+】)""")
private val TtsStripRegex = Regex("[«»\\[\\]•✦【】■]")
private val RefJumpRegex = Regex("""^(\d{1,3})\s*[:/-]\s*(\d{1,3})$""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirScreen(
    quranViewModel: QuranViewModel,
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateToAgent: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTafsirPdf: (bookKey: String, surahNumber: Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settingsManager = remember { com.example.data.preferences.AppSettingsManager(context) }
    val appSettings by settingsManager.settings.collectAsStateWithLifecycle()
    val readerState by quranViewModel.readerState.collectAsStateWithLifecycle()
    val playbackState by quranViewModel.audioPlayer.playbackState.collectAsStateWithLifecycle()
    val comparativeTafsirs by quranViewModel.comparativeTafsirs.collectAsStateWithLifecycle()
    val isComparativeLoading by quranViewModel.isComparativeLoading.collectAsStateWithLifecycle()
    val fullSurahTafsirs by quranViewModel.fullSurahTafsirs.collectAsStateWithLifecycle()
    val isFullSurahTafsirLoading by quranViewModel.isFullSurahTafsirLoading.collectAsStateWithLifecycle()
    val bookmarks by studyViewModel.bookmarks.collectAsStateWithLifecycle()

    val allSurahs: List<Surah> = quranViewModel.allSurahs

    var selectedSurahNumber by remember {
        mutableIntStateOf(
            readerState.selectedAyahForTafsir?.surahNumber
                ?: readerState.currentSurah?.number
                ?: 1
        )
    }
    var selectedAyahNumber by remember {
        mutableIntStateOf(
            readerState.selectedAyahForTafsir?.ayahNumber ?: 1
        )
    }

    LaunchedEffect(readerState.selectedAyahForTafsir) {
        readerState.selectedAyahForTafsir?.let { ayah ->
            selectedSurahNumber = ayah.surahNumber
            selectedAyahNumber = ayah.ayahNumber
        }
    }

    LaunchedEffect(selectedSurahNumber, appSettings.urduTranslator) {
        quranViewModel.loadSurah(selectedSurahNumber, selectedAyahNumber)
    }

    val currentSurah: Surah = remember(selectedSurahNumber, readerState.currentSurah, allSurahs) {
        if (readerState.currentSurah?.number == selectedSurahNumber) {
            readerState.currentSurah!!
        } else {
            allSurahs.find { it.number == selectedSurahNumber } ?: allSurahs.first()
        }
    }

    val currentSurahAyahs: List<Ayah> = remember(readerState.ayahs, selectedSurahNumber) {
        if (readerState.ayahs.firstOrNull()?.surahNumber == selectedSurahNumber) {
            readerState.ayahs
        } else {
            emptyList()
        }
    }

    val isUrduKanzulActive = appSettings.urduTranslator.contains("Kanzul", ignoreCase = true) ||
        appSettings.urduTranslator.contains("کنز", ignoreCase = true)

    val currentAyah: Ayah = remember(currentSurahAyahs, currentSurah, selectedAyahNumber, isUrduKanzulActive) {
        val baseAyah = currentSurahAyahs.find { it.ayahNumber == selectedAyahNumber }
            ?: currentSurahAyahs.firstOrNull()
            ?: Ayah(
                surahNumber = currentSurah.number,
                ayahNumber = selectedAyahNumber,
                textArabic = "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ",
                transliteration = "Bismillaahir Rahmaanir Raheem",
                translation = "In the name of Allah, the Entirely Merciful, the Especially Merciful.",
                translationUrdu = if (isUrduKanzulActive) {
                    "اللہ کے نام سے شروع جو بہت مہربان رحمت والا"
                } else {
                    com.example.data.dataset.BrahuiDinpuriDataset.BISMILLAH_BRAHUI
                }
            )
        val activeTrans = com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
            surahNumber = baseAyah.surahNumber,
            ayahNumber = baseAyah.ayahNumber,
            translator = if (isUrduKanzulActive) "Kanzul Iman" else "Dinpuri",
            fallback = baseAyah.translationUrdu
        )
        baseAyah.copy(translationUrdu = activeTrans)
    }

    val selectedScholar = readerState.selectedScholar
    val languageMode = readerState.tafsirLanguageMode
    var showDualLanguage by remember { mutableStateOf(false) }

    // Modes: 0 = Single Scholar (مفصل تفسیر), 1 = Full Surah (مکمل سورۃ تفسیر), 2 = All 7 Scholars (تقابلی مطالعہ)
    var tafsirViewMode by remember { mutableIntStateOf(0) }
    var tafsirFontScale by remember { mutableFloatStateOf(1.0f) }
    var showSurahPickerSheet by remember { mutableStateOf(false) }
    var showScholarInfoCard by remember { mutableStateOf(false) }
    var isAyahCardCollapsed by remember { mutableStateOf(false) }
    var showWordByWordStrip by remember { mutableStateOf(true) }

    // 0 = شاہی مخطوطہ (Royal Cream), 1 = سفید قرطاس (Pure White), 2 = زمرد شب (Night Emerald), 3 = قدیم سنہری (Classic Sepia)
    var readingThemeIndex by remember { mutableIntStateOf(0) }
    // 0 = تمام فصول (All), 1 = مفصل تفسیر (Exegesis), 2 = جملہ بہ جملہ تشریح (Clauses), 3 = لغوی تحقیق (Lexicon), 4 = عملی نکات (Lessons)
    var selectedSectionFilter by remember { mutableIntStateOf(0) }
    var refreshTriggerCount by remember { mutableIntStateOf(0) }

    // Search & Quick Jump state
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // TTS Read-Aloud state (lazily initialized ONLY when user taps Listen to avoid main-thread service binding on entry)
    var isTtsSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            ttsRef.value?.stop()
            ttsRef.value?.shutdown()
            ttsRef.value = null
        }
    }

    fun stopTts() {
        ttsRef.value?.stop()
        isTtsSpeaking = false
    }

    fun speakWithEngine(engine: TextToSpeech, textToSpeak: String, isUrduLang: Boolean) {
        val targetLocale = if (isUrduLang) Locale("ur", "PK") else Locale.US
        val langResult = engine.setLanguage(targetLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(0.95f)
        val cleanSpeech = textToSpeak
            .replace(TtsStripRegex, " ")
            .take(3800)
        engine.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, "tafsir_tts")
        isTtsSpeaking = true
    }

    fun toggleTtsSpeak(textToSpeak: String, isUrduLang: Boolean) {
        val existingEngine = ttsRef.value
        if (existingEngine != null) {
            if (isTtsSpeaking) {
                existingEngine.stop()
                isTtsSpeaking = false
                return
            }
            if (!ttsReady) {
                Toast.makeText(context, "آڈیو انجن تیار ہو رہا ہے...", Toast.LENGTH_SHORT).show()
                return
            }
            speakWithEngine(existingEngine, textToSpeak, isUrduLang)
            return
        }

        // Lazily initialize TTS on first tap and speak immediately when ready
        Toast.makeText(context, "آڈیو انجن شروع ہو رہا ہے...", Toast.LENGTH_SHORT).show()
        var newEngine: TextToSpeech? = null
        newEngine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                newEngine?.let { speakWithEngine(it, textToSpeak, isUrduLang) }
            }
        }
        ttsRef.value = newEngine
    }

    LaunchedEffect(selectedSurahNumber, selectedAyahNumber, selectedScholar, languageMode) {
        stopTts()
    }

    LaunchedEffect(selectedSurahNumber, selectedAyahNumber, selectedScholar, languageMode, tafsirViewMode) {
        when (tafsirViewMode) {
            0 -> quranViewModel.loadTafsir(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                scholar = selectedScholar,
                language = languageMode,
                systemMode = TafsirSystemMode.ONLINE_FULL
            )
            1 -> quranViewModel.loadFullSurahTafsirs(
                surahNumber = selectedSurahNumber,
                scholar = selectedScholar,
                language = languageMode
            )
            2 -> quranViewModel.loadComparativeTafsirs(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                language = languageMode
            )
        }
    }

    val isUrdu = languageMode == "Urdu"

    fun triggerRefreshTafsir() {
        stopTts()
        refreshTriggerCount += 1
        when (tafsirViewMode) {
            0 -> quranViewModel.loadTafsir(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                scholar = selectedScholar,
                language = languageMode,
                forceRefresh = true,
                systemMode = TafsirSystemMode.ONLINE_FULL
            )
            1 -> quranViewModel.loadFullSurahTafsirs(
                surahNumber = selectedSurahNumber,
                scholar = selectedScholar,
                language = languageMode,
                forceRefresh = true
            )
            2 -> quranViewModel.loadComparativeTafsirs(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                language = languageMode,
                forceRefresh = true
            )
        }
        Toast.makeText(
            context,
            if (isUrdu) {
                "🔄 ${selectedScholar.urduName} کی مکمل تفسیر ریفریش ہو رہی ہے..."
            } else {
                "🔄 Refreshing complete Tafsir (${selectedScholar.scholarName})..."
            },
            Toast.LENGTH_SHORT
        ).show()
    }

    fun goToPreviousAyah() {
        if (selectedAyahNumber > 1) {
            selectedAyahNumber -= 1
        } else if (selectedSurahNumber > 1) {
            val prevSurah = allSurahs.find { it.number == selectedSurahNumber - 1 }
            if (prevSurah != null) {
                selectedSurahNumber = prevSurah.number
                selectedAyahNumber = prevSurah.numberOfAyahs
            }
        }
    }

    fun goToNextAyah() {
        if (selectedAyahNumber < currentSurah.numberOfAyahs) {
            selectedAyahNumber += 1
        } else if (selectedSurahNumber < 114) {
            selectedSurahNumber += 1
            selectedAyahNumber = 1
        }
    }

    val candidatePrimaryText = remember(
        readerState.currentTafsirText,
        selectedSurahNumber,
        selectedAyahNumber,
        selectedScholar,
        languageMode
    ) {
        val vmText = readerState.currentTafsirText
        if (!vmText.isNullOrBlank() && !TafsirDataset.isPlaceholderOrFallback(vmText)) {
            vmText
        } else {
            val curated = if (languageMode == "English") {
                TafsirDataset.getCuratedEnglishTafsir(selectedSurahNumber, selectedAyahNumber, selectedScholar)
            } else {
                TafsirDataset.getCuratedUrduTafsir(selectedSurahNumber, selectedAyahNumber, selectedScholar)
            }
            curated ?: vmText
        }
    }

    val resolvedTafsirText by produceState(
        initialValue = remember(selectedSurahNumber, selectedAyahNumber, selectedScholar, languageMode, candidatePrimaryText, appSettings.urduTranslator) {
            TafsirDataset.peekCachedCompleteTafsir(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                scholar = selectedScholar,
                language = languageMode,
                apiOrCuratedText = candidatePrimaryText
            )?.let { stripRawVersePrefix(it) }
                ?: candidatePrimaryText?.takeIf { it.isNotBlank() }?.let { stripRawVersePrefix(it) }
                ?: ""
        },
        selectedSurahNumber,
        selectedAyahNumber,
        selectedScholar,
        languageMode,
        candidatePrimaryText,
        currentAyah,
        appSettings.urduTranslator,
        refreshTriggerCount
    ) {
        value = withContext(Dispatchers.Default) {
            val completeDirectText = TafsirDataset.buildCompleteDirectScholarTafsir(
                surahNumber = selectedSurahNumber,
                ayahNumber = selectedAyahNumber,
                scholar = selectedScholar,
                language = languageMode,
                apiOrCuratedText = candidatePrimaryText,
                arabicText = currentAyah.textArabic,
                translationUrdu = currentAyah.translationUrdu,
                translationEn = currentAyah.translation,
                fullUnabridgedMode = true,
                includeWordByWord = true,
                enforceDirectVoice = true
            )
            stripRawVersePrefix(completeDirectText)
        }
    }

    val secondaryLanguageText by produceState(
        initialValue = "",
        selectedSurahNumber,
        selectedAyahNumber,
        selectedScholar,
        languageMode,
        currentAyah,
        appSettings.urduTranslator,
        showDualLanguage,
        refreshTriggerCount
    ) {
        if (!showDualLanguage) {
            value = ""
        } else {
            value = withContext(Dispatchers.Default) {
                val secLang = if (isUrdu) "English" else "Urdu"
                val curated = if (isUrdu) {
                    TafsirDataset.getCuratedEnglishTafsir(selectedSurahNumber, selectedAyahNumber, selectedScholar)
                } else {
                    TafsirDataset.getCuratedUrduTafsir(selectedSurahNumber, selectedAyahNumber, selectedScholar)
                }
                val completeSec = TafsirDataset.buildCompleteDirectScholarTafsir(
                    surahNumber = selectedSurahNumber,
                    ayahNumber = selectedAyahNumber,
                    scholar = selectedScholar,
                    language = secLang,
                    apiOrCuratedText = curated,
                    arabicText = currentAyah.textArabic,
                    translationUrdu = currentAyah.translationUrdu,
                    translationEn = currentAyah.translation,
                    fullUnabridgedMode = true,
                    includeWordByWord = true,
                    enforceDirectVoice = true
                )
                stripRawVersePrefix(completeSec)
            }
        }
    }

    val isCurrentAyahPlaying = playbackState.isPlaying &&
            playbackState.currentSurah == selectedSurahNumber &&
            playbackState.currentAyah == selectedAyahNumber

    val isCurrentAyahBookmarked = remember(bookmarks, selectedSurahNumber, selectedAyahNumber) {
        bookmarks.any { it.surahNumber == selectedSurahNumber && it.ayahNumber == selectedAyahNumber }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val goldAccent = MaterialTheme.colorScheme.secondary

    fun handleSearchOrJump(input: String) {
        val trimmed = input.trim()
        val refMatch = RefJumpRegex.find(trimmed)
        if (refMatch != null) {
            val sNum = refMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 114) ?: return
            val targetSurah = allSurahs.find { it.number == sNum } ?: return
            val aNum = refMatch.groupValues[2].toIntOrNull()?.coerceIn(1, targetSurah.numberOfAyahs) ?: 1
            selectedSurahNumber = sNum
            selectedAyahNumber = aNum
            searchQuery = ""
            Toast.makeText(context, "سورۃ ${targetSurah.nameArabic} آیت $aNum منسلک ہو گئی", Toast.LENGTH_SHORT).show()
        }
    }

    val searchMatchCount = remember(searchQuery, resolvedTafsirText) {
        val q = searchQuery.trim()
        if (q.length < 2 || q.contains(":")) 0
        else Regex(Regex.escape(q), RegexOption.IGNORE_CASE).findAll(resolvedTafsirText).count()
    }

    if (showSurahPickerSheet) {
        SurahAyahSelectorBottomSheet(
            allSurahs = allSurahs,
            currentSurah = currentSurah,
            currentAyahNumber = selectedAyahNumber,
            onSelectSurahAndAyah = { sNum, aNum ->
                selectedSurahNumber = sNum
                selectedAyahNumber = aNum
                showSurahPickerSheet = false
            },
            onDismiss = { showSurahPickerSheet = false }
        )
    }

    val isRefreshingAny = readerState.isTafsirLoading || isFullSurahTafsirLoading || isComparativeLoading

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = Color.Transparent,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF052214),
                                    primaryColor,
                                    Color(0xFF0A4025)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        // Top Row: Back + Title & Active Verse Subtitle + Clean Circle Actions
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
                                Surface(
                                    onClick = {
                                        stopTts()
                                        onNavigateBack()
                                    },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.9.dp, goldAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("tafsir_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = if (isUrdu) "تفسیرُ القرآن الکریم" else "Quranic Exegesis & Tafsir",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 19.sp,
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFF8DC),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = currentSurah.nameArabic,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = AmiriQuranFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                lineHeight = 14.sp,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = goldAccent,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "• ${currentSurah.nameEnglish} •",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                lineHeight = 13.sp,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "آیت $selectedAyahNumber از ${currentSurah.numberOfAyahs}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.5.sp,
                                                lineHeight = 14.sp,
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = goldAccent.copy(alpha = 0.95f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Clean Top Bar Action Buttons (Search, Refresh, Collapse Verse, AI Scholar)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                TopBarCircleAction(
                                    icon = if (showSearchBar) Icons.Default.SearchOff else Icons.Default.Search,
                                    contentDescription = "Search Tafsir",
                                    isActive = showSearchBar,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_search_toggle",
                                    onClick = { showSearchBar = !showSearchBar }
                                )

                                // Single Clean Refresh Button in Top Bar
                                Surface(
                                    onClick = { triggerRefreshTafsir() },
                                    shape = CircleShape,
                                    color = if (isRefreshingAny) goldAccent else Color.White.copy(alpha = 0.16f),
                                    border = BorderStroke(0.9.dp, goldAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("tafsir_refresh_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isRefreshingAny) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 1.8.dp,
                                                color = Color(0xFF1A1405)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Refresh Tafsir",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                TopBarCircleAction(
                                    icon = if (isAyahCardCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                                    contentDescription = "Toggle Focus Reading Mode",
                                    isActive = isAyahCardCollapsed,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_focus_mode_toggle",
                                    onClick = { isAyahCardCollapsed = !isAyahCardCollapsed }
                                )

                                TopBarCircleAction(
                                    icon = Icons.Default.AutoAwesome,
                                    contentDescription = "Ask AI Scholar",
                                    isActive = false,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_ask_agent_button",
                                    onClick = {
                                        onNavigateToAgent(
                                            "سورۃ ${currentSurah.nameEnglish} (${currentSurah.number}:${currentAyah.ayahNumber}) کی تفسیر (${selectedScholar.urduName})، شانِ نزول، لغوی تحقیق اور عملی اسباق تفصیل سے بیان کریں۔"
                                        )
                                    }
                                )
                            }
                        }

                        // Second Row: 3-Mode Language Switcher (اردو | EN | دونوں) + View Modes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.26f),
                                border = BorderStroke(0.8.dp, goldAccent.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    LanguageModePill(
                                        label = "اردو",
                                        selected = isUrdu && !showDualLanguage,
                                        isUrduFont = true,
                                        goldAccent = goldAccent,
                                        testTag = "tafsir_lang_urdu",
                                        onClick = {
                                            showDualLanguage = false
                                            quranViewModel.setTafsirLanguageMode("Urdu")
                                        }
                                    )
                                    LanguageModePill(
                                        label = "EN",
                                        selected = !isUrdu && !showDualLanguage,
                                        isUrduFont = false,
                                        goldAccent = goldAccent,
                                        testTag = "tafsir_lang_english",
                                        onClick = {
                                            showDualLanguage = false
                                            quranViewModel.setTafsirLanguageMode("English")
                                        }
                                    )
                                    LanguageModePill(
                                        label = "دونوں",
                                        selected = showDualLanguage,
                                        isUrduFont = true,
                                        goldAccent = goldAccent,
                                        testTag = "tafsir_lang_dual",
                                        onClick = {
                                            showDualLanguage = !showDualLanguage
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TopModeChip(
                                    label = if (isUrdu) "مکمل تفسیر" else "Complete Tafsir",
                                    selected = tafsirViewMode == 0,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_mode_single",
                                    onClick = { tafsirViewMode = 0 }
                                )
                                TopModeChip(
                                    label = if (isUrdu) "مکمل سورۃ" else "Full Surah",
                                    selected = tafsirViewMode == 1,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_mode_surah",
                                    onClick = { tafsirViewMode = 1 }
                                )
                                TopModeChip(
                                    label = if (isUrdu) "7 مفسرین" else "7 Scholars",
                                    selected = tafsirViewMode == 2,
                                    goldAccent = goldAccent,
                                    testTag = "tafsir_mode_compare",
                                    onClick = { tafsirViewMode = 2 }
                                )
                            }
                        }

                        // Expandable In-Tafsir Search & Quick Reference Jump Bar
                        AnimatedVisibility(
                            visible = showSearchBar,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = {
                                            Text(
                                                text = "تفسیر میں لفظ تلاش کریں یا آیت نمبر لکھیں مثلاً 2:255",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = { handleSearchOrJump(searchQuery) }
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = primaryColor,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag("tafsir_search_input")
                                    )
                                    if (searchMatchCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = primaryColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "$searchMatchCount نتائج",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                color = primaryColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (searchQuery.contains(":")) {
                                        Surface(
                                            onClick = { handleSearchOrJump(searchQuery) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = primaryColor
                                        ) {
                                            Text(
                                                text = "جائیں",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        Surface(
                                            onClick = { searchQuery = "" },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear search",
                                                    modifier = Modifier.size(15.dp)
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
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Illuminated Ayah Showcase Card (Surah/Ayah Stepper + Arabic + Translations + Interactive Word-by-Word Strip)
            item {
                SurahAyahCommandCard(
                    currentSurah = currentSurah,
                    currentAyah = currentAyah,
                    urduTranslator = appSettings.urduTranslator,
                    wordByWordLanguage = appSettings.wordByWordLanguage,
                    isPlaying = isCurrentAyahPlaying,
                    isBookmarked = isCurrentAyahBookmarked,
                    isUrdu = isUrdu,
                    isAyahCardCollapsed = isAyahCardCollapsed,
                    showWordByWordStrip = showWordByWordStrip,
                    onToggleWordByWordStrip = { showWordByWordStrip = !showWordByWordStrip },
                    onToggleCollapse = { isAyahCardCollapsed = !isAyahCardCollapsed },
                    onOpenPicker = { showSurahPickerSheet = true },
                    onPreviousAyah = { goToPreviousAyah() },
                    onNextAyah = { goToNextAyah() },
                    onPlayAudio = { quranViewModel.playAyahAudio(currentAyah) },
                    onToggleBookmark = {
                        quranViewModel.toggleBookmark(currentAyah, isCurrentAyahBookmarked)
                        Toast.makeText(
                            context,
                            if (isCurrentAyahBookmarked) "بک مارک ہٹا دیا گیا" else "آیت بک مارک میں محفوظ ہو گئی",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onOpenInMushaf = { onNavigateToSurah(selectedSurahNumber, selectedAyahNumber) }
                )
            }

            // 2. Clean Classical Scholar Selector Carousel (for Single & Full Surah modes)
            if (tafsirViewMode != 2) {
                item {
                    ScholarSelectorSection(
                        selectedScholar = selectedScholar,
                        isUrdu = isUrdu,
                        showInfo = showScholarInfoCard,
                        onSelectScholar = { quranViewModel.selectScholar(it) },
                        onToggleInfo = { showScholarInfoCard = !showScholarInfoCard }
                    )
                }
            }

            // 2b. Scanned book pages (e.g. Zia-ul-Quran): the printed tafsir of this surah, page by page
            com.example.data.local.TafsirPdfStore.bookFor(selectedScholar)?.let { pdfBook ->
                item {
                    OutlinedButton(
                        onClick = { onOpenTafsirPdf(pdfBook.key, selectedSurahNumber) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isUrdu) "📖 ${pdfBook.titleUrdu}: اس سورت کے اصل صفحات دیکھیں"
                            else "📖 Open the printed ${pdfBook.titleEnglish} pages of this Surah",
                            fontFamily = com.example.ui.theme.UrduFontFamily
                        )
                    }
                }
            }

            // 3. Content Area based on View Mode
            when (tafsirViewMode) {
                0 -> {
                    item {
                        SingleScholarTafsirContent(
                            surah = currentSurah,
                            ayah = currentAyah,
                            scholar = selectedScholar,
                            tafsirText = resolvedTafsirText,
                            secondaryLanguageText = secondaryLanguageText,
                            showDualLanguage = showDualLanguage,
                            searchQuery = searchQuery,
                            isLoading = readerState.isTafsirLoading,
                            isRefreshing = isRefreshingAny,
                            isUrdu = isUrdu,
                            isTtsSpeaking = isTtsSpeaking,
                            fontScale = tafsirFontScale,
                            readingThemeIndex = readingThemeIndex,
                            onSelectReadingTheme = { readingThemeIndex = it },
                            selectedSectionFilter = selectedSectionFilter,
                            onSelectSectionFilter = { selectedSectionFilter = it },
                            onAdjustFontScale = { delta ->
                                tafsirFontScale = (tafsirFontScale + delta).coerceIn(0.85f, 1.55f)
                            },
                            onToggleTts = {
                                toggleTtsSpeak(resolvedTafsirText, isUrdu)
                            },
                            onSaveAsNote = {
                                coroutineScope.launch {
                                    val excerpt = resolvedTafsirText.take(850)
                                    studyViewModel.studyRepository.saveNote(
                                        surahNumber = currentSurah.number,
                                        ayahNumber = currentAyah.ayahNumber,
                                        surahName = currentSurah.nameEnglish,
                                        title = "${selectedScholar.urduName} • سورۃ ${currentSurah.nameArabic} (${currentSurah.number}:${currentAyah.ayahNumber})",
                                        content = excerpt,
                                        scholarMentioned = selectedScholar.scholarName
                                    )
                                    Toast.makeText(
                                        context,
                                        "تفسیر آپ کے اسٹڈی نوٹس میں محفوظ ہو گئی!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onRefreshTafsir = { triggerRefreshTafsir() },
                            onCopyText = {
                                copyTafsirToClipboard(
                                    context = context,
                                    surah = currentSurah,
                                    ayah = currentAyah,
                                    scholar = selectedScholar,
                                    tafsirText = resolvedTafsirText
                                )
                            },
                            onShareText = {
                                shareTafsirText(
                                    context = context,
                                    surah = currentSurah,
                                    ayah = currentAyah,
                                    scholar = selectedScholar,
                                    tafsirText = resolvedTafsirText
                                )
                            },
                            onPreviousAyah = { goToPreviousAyah() },
                            onNextAyah = { goToNextAyah() }
                        )
                    }
                }

                1 -> {
                    item {
                        FullSurahHeaderBanner(
                            surah = currentSurah,
                            scholar = selectedScholar,
                            isUrdu = isUrdu,
                            isLoading = isFullSurahTafsirLoading
                        )
                    }

                    if (isFullSurahTafsirLoading && fullSurahTafsirs.isEmpty()) {
                        item {
                            LoadingTafsirCard(
                                message = if (isUrdu) {
                                    "سورۃ ${currentSurah.nameArabic} کی مکمل آیات کی تفسیر (${selectedScholar.urduName}) لوڈ ہو رہی ہے..."
                                } else {
                                    "Loading complete Surah Tafsir (${selectedScholar.scholarName})..."
                                }
                            )
                        }
                    } else {
                        items(
                            items = currentSurahAyahs,
                            key = { ayahItem: Ayah -> "surah_tafsir_${currentSurah.number}_${ayahItem.ayahNumber}" }
                        ) { ayahItem: Ayah ->
                            val rawVerseTafsir = fullSurahTafsirs[ayahItem.ayahNumber]
                            val verseTafsir by produceState(
                                initialValue = remember(currentSurah.number, ayahItem.ayahNumber, selectedScholar, languageMode, rawVerseTafsir, appSettings.urduTranslator) {
                                    TafsirDataset.peekCachedCompleteTafsir(
                                        surahNumber = currentSurah.number,
                                        ayahNumber = ayahItem.ayahNumber,
                                        scholar = selectedScholar,
                                        language = languageMode,
                                        apiOrCuratedText = rawVerseTafsir
                                    )?.let { stripRawVersePrefix(it) }
                                        ?: rawVerseTafsir?.let { stripRawVersePrefix(it) }
                                        ?: ""
                                },
                                currentSurah.number,
                                ayahItem.ayahNumber,
                                selectedScholar,
                                languageMode,
                                rawVerseTafsir,
                                appSettings.urduTranslator
                            ) {
                                value = withContext(Dispatchers.Default) {
                                    val activeItemTrans = com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
                                        surahNumber = currentSurah.number,
                                        ayahNumber = ayahItem.ayahNumber,
                                        translator = appSettings.urduTranslator
                                    ).ifBlank { ayahItem.translationUrdu }
                                    stripRawVersePrefix(
                                        TafsirDataset.buildCompleteDirectScholarTafsir(
                                            surahNumber = currentSurah.number,
                                            ayahNumber = ayahItem.ayahNumber,
                                            scholar = selectedScholar,
                                            language = languageMode,
                                            apiOrCuratedText = rawVerseTafsir,
                                            arabicText = ayahItem.textArabic,
                                            translationUrdu = activeItemTrans,
                                            translationEn = ayahItem.translation,
                                            fullUnabridgedMode = true,
                                            includeWordByWord = true,
                                            enforceDirectVoice = true
                                        )
                                    )
                                }
                            }

                            FullSurahAyahTafsirCard(
                                surah = currentSurah,
                                ayah = ayahItem,
                                urduTranslator = appSettings.urduTranslator,
                                scholar = selectedScholar,
                                tafsirText = verseTafsir,
                                searchQuery = searchQuery,
                                isUrdu = isUrdu,
                                fontScale = tafsirFontScale,
                                isSelected = ayahItem.ayahNumber == selectedAyahNumber,
                                onSelectAyah = {
                                    selectedAyahNumber = ayahItem.ayahNumber
                                    tafsirViewMode = 0
                                },
                                onRefresh = { triggerRefreshTafsir() },
                                onCopy = {
                                    copyTafsirToClipboard(
                                        context = context,
                                        surah = currentSurah,
                                        ayah = ayahItem,
                                        scholar = selectedScholar,
                                        tafsirText = verseTafsir
                                    )
                                }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        ComparativeHeaderBanner(
                            surah = currentSurah,
                            ayah = currentAyah,
                            isUrdu = isUrdu,
                            isLoading = isComparativeLoading
                        )
                    }

                    items(
                        items = com.example.data.local.TafsirJsonStore.availableScholars(),
                        key = { scholarItem: ScholarType -> "comparative_${scholarItem.name}" }
                    ) { scholarItem: ScholarType ->
                        val rawScholarText = comparativeTafsirs[scholarItem]
                            ?: if (isUrdu) {
                                TafsirDataset.getCuratedUrduTafsir(selectedSurahNumber, selectedAyahNumber, scholarItem)
                            } else {
                                TafsirDataset.getCuratedEnglishTafsir(selectedSurahNumber, selectedAyahNumber, scholarItem)
                            }
                        val scholarText by produceState(
                            initialValue = remember(selectedSurahNumber, selectedAyahNumber, scholarItem, languageMode, rawScholarText) {
                                TafsirDataset.peekCachedCompleteTafsir(
                                    surahNumber = selectedSurahNumber,
                                    ayahNumber = selectedAyahNumber,
                                    scholar = scholarItem,
                                    language = languageMode,
                                    apiOrCuratedText = rawScholarText
                                )?.let { stripRawVersePrefix(it) }
                                    ?: rawScholarText?.let { stripRawVersePrefix(it) }
                                    ?: ""
                            },
                            selectedSurahNumber,
                            selectedAyahNumber,
                            scholarItem,
                            languageMode,
                            rawScholarText,
                            currentAyah
                        ) {
                            value = withContext(Dispatchers.Default) {
                                stripRawVersePrefix(
                                    TafsirDataset.buildCompleteDirectScholarTafsir(
                                        surahNumber = selectedSurahNumber,
                                        ayahNumber = selectedAyahNumber,
                                        scholar = scholarItem,
                                        language = languageMode,
                                        apiOrCuratedText = rawScholarText,
                                        arabicText = currentAyah.textArabic,
                                        translationUrdu = currentAyah.translationUrdu,
                                        translationEn = currentAyah.translation,
                                        fullUnabridgedMode = true,
                                        includeWordByWord = true,
                                        enforceDirectVoice = true
                                    )
                                )
                            }
                        }

                        ComparativeScholarCard(
                            scholar = scholarItem,
                            tafsirText = scholarText,
                            searchQuery = searchQuery,
                            isUrdu = isUrdu,
                            fontScale = tafsirFontScale,
                            onOpenSingleView = {
                                quranViewModel.selectScholar(scholarItem)
                                tafsirViewMode = 0
                            },
                            onRefresh = { triggerRefreshTafsir() },
                            onCopy = {
                                copyTafsirToClipboard(
                                    context = context,
                                    surah = currentSurah,
                                    ayah = currentAyah,
                                    scholar = scholarItem,
                                    tafsirText = scholarText
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun stripRawVersePrefix(text: String): String {
    return text.lines()
        .mapIndexed { idx, line ->
            if (idx < 2) line.replace(RawPrefixRegex, "").trim() else line
        }
        .filterIndexed { idx, line -> !(idx == 0 && line.isBlank()) }
        .joinToString("\n")
        .trim()
}

@Composable
private fun TopBarCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean,
    goldAccent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) goldAccent else Color.White.copy(alpha = 0.16f),
        border = BorderStroke(
            0.9.dp,
            if (isActive) Color.White else goldAccent.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .size(32.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) Color(0xFF1A1405) else Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun LanguageModePill(
    label: String,
    selected: Boolean,
    isUrduFont: Boolean,
    goldAccent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) goldAccent else Color.Transparent,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = if (isUrduFont) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                fontSize = if (isUrduFont) 14.sp else 11.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (selected) Color(0xFF1C1404) else Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
private fun TopModeChip(
    label: String,
    selected: Boolean,
    goldAccent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color.White else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(
            width = 0.9.dp,
            color = if (selected) goldAccent else Color.White.copy(alpha = 0.28f)
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (selected) Color(0xFF0A3D24) else Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp)
        )
    }
}

@Composable
private fun SurahAyahCommandCard(
    currentSurah: Surah,
    currentAyah: Ayah,
    urduTranslator: String = "Dinpuri",
    wordByWordLanguage: String = "Urdu",
    isPlaying: Boolean,
    isBookmarked: Boolean,
    isUrdu: Boolean,
    isAyahCardCollapsed: Boolean,
    showWordByWordStrip: Boolean,
    onToggleWordByWordStrip: () -> Unit,
    onToggleCollapse: () -> Unit,
    onOpenPicker: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onPlayAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenInMushaf: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    val words by produceState(
        initialValue = QuranWordByWordEngine.peekWordMeanings(currentSurah.number, currentAyah.ayahNumber) ?: emptyList(),
        currentSurah.number,
        currentAyah.ayahNumber,
        currentAyah.textArabic,
        isUrdu
    ) {
        if (value.isEmpty()) {
            value = withContext(Dispatchers.IO) {
                QuranWordByWordEngine.getWordMeanings(
                    surahNumber = currentSurah.number,
                    ayahNumber = currentAyah.ayahNumber,
                    arabicText = currentAyah.textArabic,
                    urduTranslation = currentAyah.translationUrdu,
                    englishTranslation = currentAyah.translation,
                    language = if (isUrdu) "Urdu" else "English"
                )
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.1.dp, gold.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Single-Line Navigation & Action Strip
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
                    Surface(
                        onClick = onPreviousAyah,
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.1f),
                        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(31.dp)
                            .testTag("tafsir_prev_ayah")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Ayah",
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Surah & Ayah Selector Pill
                    Surface(
                        onClick = onOpenPicker,
                        shape = RoundedCornerShape(11.dp),
                        color = primary.copy(alpha = 0.08f),
                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(31.dp)
                            .testTag("tafsir_surah_ayah_picker")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${currentSurah.number}. ${currentSurah.nameArabic}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = AmiriQuranFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    lineHeight = 16.sp,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = primary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = gold.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = "آیت ${currentAyah.ayahNumber}/${currentSurah.numberOfAyahs}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        lineHeight = 15.sp,
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onNextAyah,
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.1f),
                        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(31.dp)
                            .testTag("tafsir_next_ayah")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Ayah",
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = onPlayAudio,
                        shape = CircleShape,
                        color = if (isPlaying) gold else primary.copy(alpha = 0.12f),
                        border = BorderStroke(0.8.dp, if (isPlaying) gold else primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(31.dp)
                            .testTag("tafsir_play_ayah")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Play Ayah Audio",
                                tint = if (isPlaying) Color.White else primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleBookmark,
                        shape = CircleShape,
                        color = if (isBookmarked) gold.copy(alpha = 0.22f) else primary.copy(alpha = 0.10f),
                        border = BorderStroke(0.8.dp, if (isBookmarked) gold else primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(31.dp)
                            .testTag("tafsir_bookmark_ayah")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Bookmark Ayah",
                                tint = if (isBookmarked) gold else primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenInMushaf,
                        shape = CircleShape,
                        color = primary.copy(alpha = 0.10f),
                        border = BorderStroke(0.8.dp, primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(31.dp)
                            .testTag("tafsir_open_mushaf")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Open in Mushaf",
                                tint = primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Full Ayah Display + Interactive Word-by-Word Strip
            AnimatedVisibility(
                visible = !isAyahCardCollapsed,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Illuminated Arabic Verse Frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        primary.copy(alpha = 0.05f),
                                        gold.copy(alpha = 0.10f),
                                        primary.copy(alpha = 0.05f)
                                    )
                                )
                            )
                            .border(1.dp, gold.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "${currentAyah.textArabic.trim()} ۝${currentAyah.ayahNumber}",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 21.sp,
                                    lineHeight = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    val isUrduKanzulSelected = urduTranslator.contains("Kanzul", ignoreCase = true) ||
                        urduTranslator.contains("کنز", ignoreCase = true)
                    val activeTranslationText = remember(currentSurah.number, currentAyah.ayahNumber, currentAyah.translationUrdu, isUrduKanzulSelected) {
                        val translatorKey = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri"
                        com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                            surahNumber = currentSurah.number,
                            ayahNumber = currentAyah.ayahNumber,
                            translator = translatorKey,
                            fallback = currentAyah.translationUrdu
                        ).trim()
                    }
                    val activeHeaderTitle = if (isUrduKanzulSelected) {
                        "اردو ترجمہ • کنزالایمان (امام احمد رضا خانؒ):"
                    } else {
                        "براہوئی ترجمہ • مولانا محمد عمر دین پوریؒ:"
                    }

                    if (activeTranslationText.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isUrduKanzulSelected) gold.copy(alpha = 0.09f) else primary.copy(alpha = 0.06f),
                                border = BorderStroke(0.9.dp, gold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isUrduKanzulSelected) gold.copy(alpha = 0.24f) else primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = activeHeaderTitle,
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = activeTranslationText,
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 25.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Right,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Interactive Word-by-Word Lexical Carousel (لفظ بہ لفظ معانی)
                    if (words.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = onToggleWordByWordStrip,
                                    shape = RoundedCornerShape(8.dp),
                                    color = primary.copy(alpha = 0.08f),
                                    border = BorderStroke(0.7.dp, gold.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Translate,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (isUrdu) "لفظ بہ لفظ معانی • ${words.size} کلمات" else "Word-by-Word Lexicon • ${words.size} words",
                                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                            fontSize = if (isUrdu) 13.sp else 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                        Icon(
                                            imageVector = if (showWordByWordStrip) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showWordByWordStrip) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        items(words.size, key = { idx -> "wbw_${currentSurah.number}_${currentAyah.ayahNumber}_$idx" }) { index ->
                                            val w = words[index]
                                            val wordMeaning = w.meaningForLanguage(wordByWordLanguage)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = primary.copy(alpha = 0.05f),
                                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.4f))
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .widthIn(min = 66.dp, max = 135.dp)
                                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = w.arabic,
                                                        fontFamily = UthmanicHafsFontFamily,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = primary,
                                                        maxLines = 1
                                                    )
                                                    if (wordMeaning.isNotBlank()) {
                                                        Text(
                                                            text = wordMeaning,
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 13.sp,
                                                            lineHeight = 16.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (w.english.isNotBlank()) {
                                                        Text(
                                                            text = w.english,
                                                            fontSize = 9.5.sp,
                                                            lineHeight = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    }
                }
            }

            if (isAyahCardCollapsed) {
                Surface(
                    onClick = onToggleCollapse,
                    shape = RoundedCornerShape(8.dp),
                    color = primary.copy(alpha = 0.06f),
                    border = BorderStroke(0.8.dp, gold.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = currentAyah.textArabic,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "آیت دکھائیں ▼",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScholarSelectorSection(
    selectedScholar: ScholarType,
    isUrdu: Boolean,
    showInfo: Boolean,
    onSelectScholar: (ScholarType) -> Unit,
    onToggleInfo: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isUrdu) "مفسرِ قرآن منتخب کریں • 7 مستند تفاسیر" else "Select Classical & Contemporary Exegete",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                    fontSize = if (isUrdu) 14.5.sp else 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ),
                color = primary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = onToggleInfo,
                shape = RoundedCornerShape(9.dp),
                color = if (showInfo) primary else primary.copy(alpha = 0.08f),
                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = gold
                    )
                    Text(
                        text = if (isUrdu) "تعارفِ مفسر" else "Scholar Bio",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 13.sp else 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = if (showInfo) Color.White else primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(com.example.data.local.TafsirJsonStore.availableScholars(), key = { it.name }) { scholar ->
                val isSelected = scholar == selectedScholar
                Surface(
                    onClick = { onSelectScholar(scholar) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.4.dp else 0.8.dp,
                        color = if (isSelected) gold else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = if (isSelected) 4.dp else 1.dp,
                    modifier = Modifier.testTag("scholar_chip_${scholar.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = gold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isUrdu) scholar.urduName else scholar.scholarName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = if (isUrdu) 14.5.sp else 12.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = if (isUrdu) scholar.authorUrdu else scholar.author,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = if (isUrdu) 12.sp else 9.5.sp,
                                    lineHeight = 14.sp,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showInfo,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = primary.copy(alpha = 0.07f)
                ),
                border = BorderStroke(1.dp, gold.copy(alpha = 0.45f))
            ) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isUrdu) selectedScholar.urduName else selectedScholar.scholarName,
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = primary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = gold.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (isUrdu) selectedScholar.eraUrdu else selectedScholar.era,
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = if (isUrdu) 13.5.sp else 10.sp,
                                    color = primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isUrdu) "مؤلف: ${selectedScholar.authorUrdu} • منہج: ${selectedScholar.focusUrdu}"
                            else "Author: ${selectedScholar.author} • Methodology: ${selectedScholar.focus}",
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 14.sp else 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isUrdu) selectedScholar.descriptionUrdu else selectedScholar.description,
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 14.sp else 11.5.sp,
                            lineHeight = if (isUrdu) 21.sp else 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleScholarTafsirContent(
    surah: Surah,
    ayah: Ayah,
    scholar: ScholarType,
    tafsirText: String,
    secondaryLanguageText: String,
    showDualLanguage: Boolean,
    searchQuery: String,
    isLoading: Boolean,
    isRefreshing: Boolean,
    isUrdu: Boolean,
    isTtsSpeaking: Boolean,
    fontScale: Float,
    readingThemeIndex: Int,
    onSelectReadingTheme: (Int) -> Unit,
    selectedSectionFilter: Int,
    onSelectSectionFilter: (Int) -> Unit,
    onAdjustFontScale: (Float) -> Unit,
    onToggleTts: () -> Unit,
    onSaveAsNote: () -> Unit,
    onRefreshTafsir: () -> Unit,
    onCopyText: () -> Unit,
    onShareText: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    // 0 = کشادہ (1.15x default comfortable), 1 = بہت کشادہ (1.30x extra airy), 2 = نارمل (1.0x compact)
    var lineSpacingMode by remember { mutableIntStateOf(0) }
    var showReaderControls by remember { mutableStateOf(true) }

    val lineSpacingMultiplier = when (lineSpacingMode) {
        0 -> 1.14f
        1 -> 1.28f
        else -> 1.0f
    }

    val cardBackgroundColor = when (readingThemeIndex) {
        0 -> Color(0xFFFFFDF7) // شاہی مخطوطہ (Royal Warm Cream)
        1 -> Color(0xFFFFFFFF) // سفید قرطاس (Pure Crisp White)
        2 -> Color(0xFF072316) // زمرد شب (Deep Night Emerald)
        3 -> Color(0xFFF6EFE2) // قدیم سنہری (Classic Sepia Manuscript)
        else -> MaterialTheme.colorScheme.surface
    }
    val isDarkReadingTheme = readingThemeIndex == 2
    val cardTextColor = if (isDarkReadingTheme) Color(0xFFF5F0E6) else Color(0xFF1B241E)
    val cardHeadingColor = if (isDarkReadingTheme) Color(0xFFFFD54F) else primary

    val themeNameUrdu = when (readingThemeIndex) {
        0 -> "شاہی قرطاس"
        1 -> "سفید ورق"
        2 -> "زمرد شب"
        3 -> "قدیم سنہری"
        else -> "شاہی قرطاس"
    }
    val themeNameEn = when (readingThemeIndex) {
        0 -> "Royal Cream"
        1 -> "Pure White"
        2 -> "Night Emerald"
        3 -> "Classic Sepia"
        else -> "Royal Cream"
    }

    val wordCount = remember(tafsirText) {
        tafsirText.split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val estimatedMinutes = remember(wordCount) {
        (wordCount / 160).coerceAtLeast(1)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBackgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.3.dp, gold.copy(alpha = 0.65f))
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Royal Manuscript Scholar Identity Banner + Reader Settings Toggle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDarkReadingTheme) Color.White.copy(alpha = 0.07f) else cardHeadingColor.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, gold.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Illuminated Emblem Medallion
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardHeadingColor.copy(alpha = 0.15f),
                                border = BorderStroke(1.2.dp, gold.copy(alpha = 0.75f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoStories,
                                        contentDescription = null,
                                        tint = cardHeadingColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isUrdu) scholar.urduName else scholar.scholarName,
                                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                        fontSize = if (isUrdu) 19.5.sp else 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cardHeadingColor,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = gold.copy(alpha = 0.20f),
                                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = "${surah.nameArabic} ${surah.number}:${ayah.ayahNumber}",
                                            fontFamily = AmiriQuranFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cardHeadingColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isUrdu) "${scholar.authorUrdu} • ${scholar.eraUrdu}"
                                        else "${scholar.author} • ${scholar.era}",
                                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                        fontSize = if (isUrdu) 15.sp else 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkReadingTheme) Color(0xFFD7E8DF) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (isUrdu) "$wordCount الفاظ • $estimatedMinutes منٹ مطالعہ" else "$wordCount words • $estimatedMinutes min read",
                                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                        fontSize = if (isUrdu) 12.5.sp else 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = gold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Collapsible Royal Reader Customization Studio (Paper Themes + Font Scale A+/A- + Line Spacing)
                AnimatedVisibility(
                    visible = showReaderControls,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDarkReadingTheme) Color.White.copy(alpha = 0.05f) else cardHeadingColor.copy(alpha = 0.04f),
                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 4 Reading Paper Swatches
                            val themes = listOf(
                                Triple(0, "شاہی قرطاس", Color(0xFFFFFDF7)),
                                Triple(1, "سفید ورق", Color(0xFFFFFFFF)),
                                Triple(2, "زمرد شب", Color(0xFF072316)),
                                Triple(3, "قدیم سنہری", Color(0xFFF6EFE2))
                            )
                            themes.forEach { (idx, labelUr, swatchColor) ->
                                val selectedTheme = readingThemeIndex == idx
                                Surface(
                                    onClick = { onSelectReadingTheme(idx) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedTheme) cardHeadingColor else cardHeadingColor.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        width = if (selectedTheme) 1.2.dp else 0.7.dp,
                                        color = if (selectedTheme) gold else cardHeadingColor.copy(alpha = 0.25f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(0.8.dp, gold, CircleShape)
                                        )
                                        Text(
                                            text = if (isUrdu) labelUr else themeNameEn,
                                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                            fontSize = if (isUrdu) 12.5.sp else 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedTheme) (if (isDarkReadingTheme) Color(0xFF072316) else Color.White) else cardHeadingColor
                                        )
                                    }
                                }
                            }

                            // Font Size Decrease A-
                            Surface(
                                onClick = { onAdjustFontScale(-0.08f) },
                                shape = RoundedCornerShape(9.dp),
                                color = cardHeadingColor.copy(alpha = 0.10f),
                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "A-",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cardHeadingColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }

                            // Font Size Increase A+
                            Surface(
                                onClick = { onAdjustFontScale(0.08f) },
                                shape = RoundedCornerShape(9.dp),
                                color = cardHeadingColor.copy(alpha = 0.10f),
                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "A+",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = cardHeadingColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }

                            // Line Spacing Toggle
                            Surface(
                                onClick = { lineSpacingMode = (lineSpacingMode + 1) % 3 },
                                shape = RoundedCornerShape(9.dp),
                                color = gold.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = when (lineSpacingMode) {
                                        0 -> if (isUrdu) "سطر: کشادہ" else "Line: Wide"
                                        1 -> if (isUrdu) "سطر: بہت کشادہ" else "Line: Extra"
                                        else -> if (isUrdu) "سطر: نارمل" else "Line: Compact"
                                    },
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = if (isUrdu) 12.5.sp else 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cardHeadingColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Studio Action Bar (Clean Icon-Only Buttons)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Listen Aloud Icon Button
                    Surface(
                        onClick = onToggleTts,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isTtsSpeaking) gold else cardHeadingColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (isTtsSpeaking) gold else cardHeadingColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tafsir_tts_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isTtsSpeaking) Icons.Default.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isTtsSpeaking) "Stop Audio" else "Listen to Tafsir",
                                tint = if (isTtsSpeaking) Color(0xFF1C1404) else cardHeadingColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Save Study Note Icon Button
                    Surface(
                        onClick = onSaveAsNote,
                        shape = RoundedCornerShape(12.dp),
                        color = cardHeadingColor.copy(alpha = 0.09f),
                        border = BorderStroke(0.9.dp, cardHeadingColor.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tafsir_save_note_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.BookmarkAdd,
                                contentDescription = "Save as Study Note",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Toggle Reader Appearance Studio Button
                    Surface(
                        onClick = { showReaderControls = !showReaderControls },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showReaderControls) gold.copy(alpha = 0.22f) else cardHeadingColor.copy(alpha = 0.09f),
                        border = BorderStroke(0.9.dp, if (showReaderControls) gold else cardHeadingColor.copy(alpha = 0.28f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Reader Theme & Font Settings",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Refresh Icon Button
                    Surface(
                        onClick = onRefreshTafsir,
                        shape = RoundedCornerShape(12.dp),
                        color = gold.copy(alpha = 0.20f),
                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tafsir_inline_refresh_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 1.8.dp,
                                    color = cardHeadingColor
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Tafsir",
                                    tint = cardHeadingColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Copy Icon Button
                    Surface(
                        onClick = onCopyText,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkReadingTheme) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, cardHeadingColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tafsir_copy_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Tafsir",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Share Icon Button
                    Surface(
                        onClick = onShareText,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkReadingTheme) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(0.8.dp, cardHeadingColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("tafsir_share_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Tafsir",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    // Active Paper Theme Badge
                    Surface(
                        onClick = { onSelectReadingTheme((readingThemeIndex + 1) % 4) },
                        shape = RoundedCornerShape(10.dp),
                        color = gold.copy(alpha = 0.15f),
                        border = BorderStroke(0.8.dp, gold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isUrdu) "ورق: $themeNameUrdu" else themeNameEn,
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 12.5.sp else 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = cardHeadingColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                // 4. Interactive Chapter Filter Pills (مکمل تفسیر | مفصل تفسیر | جملہ بہ جملہ تشریح | لغوی تحقیق | عملی نکات | احادیثِ مبارکہ)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filterLabels = if (isUrdu) {
                        listOf(
                            "مکمل تفسیر",
                            "مفصل تفسیر",
                            "جملہ بہ جملہ تشریح",
                            "لغوی و صرفی تحقیق",
                            "عملی و ایمانی نکات",
                            "احادیثِ مبارکہ"
                        )
                    } else {
                        listOf(
                            "Complete Tafsir",
                            "Detailed Exegesis",
                            "Clause-by-Clause",
                            "Lexical Breakdown",
                            "Practical Lessons",
                            "Prophetic Hadith"
                        )
                    }
                    filterLabels.forEachIndexed { index, label ->
                        val isFilterSelected = selectedSectionFilter == index
                        val isHadithTabPill = index == 5
                        Surface(
                            onClick = { onSelectSectionFilter(index) },
                            shape = RoundedCornerShape(11.dp),
                            color = when {
                                isFilterSelected -> cardHeadingColor
                                isHadithTabPill -> gold.copy(alpha = 0.15f)
                                else -> cardHeadingColor.copy(alpha = 0.08f)
                            },
                            border = BorderStroke(
                                if (isFilterSelected || isHadithTabPill) 1.2.dp else 0.8.dp,
                                if (isFilterSelected || isHadithTabPill) gold else cardHeadingColor.copy(alpha = 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isFilterSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(gold)
                                    )
                                }
                                Text(
                                    text = label,
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = if (isUrdu) 14.sp else 11.5.sp,
                                    fontWeight = if (isFilterSelected || isHadithTabPill) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isFilterSelected) (if (isDarkReadingTheme) Color(0xFF072316) else Color.White) else cardHeadingColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = gold.copy(alpha = 0.35f))

                if (isLoading && tafsirText.isBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = cardHeadingColor, strokeWidth = 3.dp)
                            Text(
                                text = if (isUrdu) "${scholar.urduName} کی مکمل تفسیر لوڈ ہو رہی ہے..." else "Loading complete scholarly Tafsir...",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = 15.sp,
                                color = cardTextColor
                            )
                        }
                    }
                } else {
                    val isHadithOnlyTab = selectedSectionFilter == 5
                    val isPureTafsirOnlyTab = selectedSectionFilter == 0 || selectedSectionFilter == 1
                    val filteredPrimaryText by produceState(
                        initialValue = tafsirText,
                        tafsirText,
                        selectedSectionFilter,
                        surah.number,
                        ayah.ayahNumber,
                        isUrdu
                    ) {
                        value = withContext(Dispatchers.Default) {
                            filterTafsirBySection(
                                fullText = tafsirText,
                                filterIndex = selectedSectionFilter,
                                surah = surah,
                                ayah = ayah,
                                isUrdu = isUrdu
                            )
                        }
                    }

                    StructuredTafsirBody(
                        tafsirText = filteredPrimaryText,
                        searchQuery = searchQuery,
                        isUrdu = isUrdu,
                        fontScale = fontScale,
                        lineSpacingMultiplier = lineSpacingMultiplier,
                        isDarkReadingTheme = isDarkReadingTheme,
                        isHadithOnlyTab = isHadithOnlyTab,
                        isPureTafsirOnlyTab = isPureTafsirOnlyTab,
                        customHeadingColor = cardHeadingColor,
                        customBodyColor = cardTextColor
                    )

                    if (showDualLanguage && secondaryLanguageText.isNotBlank()) {
                        val filteredSecondaryText by produceState(
                            initialValue = secondaryLanguageText,
                            secondaryLanguageText,
                            selectedSectionFilter,
                            surah.number,
                            ayah.ayahNumber,
                            isUrdu
                        ) {
                            value = withContext(Dispatchers.Default) {
                                filterTafsirBySection(
                                    fullText = secondaryLanguageText,
                                    filterIndex = selectedSectionFilter,
                                    surah = surah,
                                    ayah = ayah,
                                    isUrdu = !isUrdu
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = gold.copy(alpha = 0.45f)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = gold.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isUrdu) "✦ English Scholarly Exegesis • ${scholar.scholarName}"
                                else "✦ اردو مکمل تفسیر • ${scholar.urduName}",
                                fontFamily = if (isUrdu) FontFamily.Default else JameelNooriNastaleeqFontFamily,
                                fontSize = if (isUrdu) 13.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardHeadingColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        StructuredTafsirBody(
                            tafsirText = filteredSecondaryText,
                            searchQuery = searchQuery,
                            isUrdu = !isUrdu,
                            fontScale = fontScale,
                            lineSpacingMultiplier = lineSpacingMultiplier,
                            isDarkReadingTheme = isDarkReadingTheme,
                            isHadithOnlyTab = isHadithOnlyTab,
                            isPureTafsirOnlyTab = isPureTafsirOnlyTab,
                            customHeadingColor = cardHeadingColor,
                            customBodyColor = cardTextColor
                        )
                    }
                }

                HorizontalDivider(color = gold.copy(alpha = 0.35f))

                // Dedicated Bottom Action Bar: Refresh + Copy + Share right at the bottom of the Tafseer card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onRefreshTafsir,
                        shape = RoundedCornerShape(12.dp),
                        color = gold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tafsir_bottom_refresh_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = cardHeadingColor
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Tafsir Bottom",
                                    tint = cardHeadingColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "تفسیر ریفریش کریں" else "Refresh Tafsir",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = if (isUrdu) 14.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardHeadingColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        onClick = onCopyText,
                        shape = RoundedCornerShape(12.dp),
                        color = cardHeadingColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, cardHeadingColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tafsir_bottom_copy_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Tafsir Bottom",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isUrdu) "تفسیر کاپی کریں" else "Copy Tafsir",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = if (isUrdu) 14.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardHeadingColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        onClick = onShareText,
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkReadingTheme) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("tafsir_bottom_share_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Tafsir Bottom",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isUrdu) "شیئر" else "Share",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = if (isUrdu) 13.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardHeadingColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Bottom Quick Ayah Navigation Footer (Effortless Verse-by-Verse Study)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onPreviousAyah,
                        shape = RoundedCornerShape(12.dp),
                        color = cardHeadingColor.copy(alpha = 0.10f),
                        border = BorderStroke(0.9.dp, gold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isUrdu) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                                contentDescription = "Previous Ayah",
                                tint = cardHeadingColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isUrdu) "پچھلی آیت کی تفسیر" else "Previous Verse",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = if (isUrdu) 13.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardHeadingColor
                            )
                        }
                    }

                    Text(
                        text = "${surah.nameArabic} ${surah.number}:${ayah.ayahNumber}",
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = cardHeadingColor.copy(alpha = 0.85f)
                    )

                    Surface(
                        onClick = onNextAyah,
                        shape = RoundedCornerShape(12.dp),
                        color = cardHeadingColor,
                        border = BorderStroke(0.9.dp, gold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (isUrdu) "اگلی آیت کی تفسیر" else "Next Verse",
                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                fontSize = if (isUrdu) 13.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkReadingTheme) Color(0xFF072316) else Color.White
                            )
                            Icon(
                                imageVector = if (isUrdu) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                                contentDescription = "Next Ayah",
                                tint = if (isDarkReadingTheme) Color(0xFF072316) else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val InlineColonTopicRegex = Regex("""^([^\n:：۔]{3,46})\s*[:：]\s*(.+)$""", RegexOption.DOT_MATCHES_ALL)
private val NumberedWordLineRegex = Regex("""^\s*\d+[۔.)]\s*«""")
private val HadithIndicatorRegex = Regex(
    """(رسول اللہ|نبی کریم|نبی صلی اللہ علیہ وسلم|آپ صلی اللہ علیہ وسلم|حضور صلی اللہ علیہ وسلم|حضور اکرم|صحیح بخاری|صحیح مسلم|جامع ترمذی|ترمذی|سنن ابی داؤد|ابو داؤد|سنن نسائی|ابن ماجہ|مسند احمد|حدیث شریف|حدیث میں ہے|حدیث قدسی|مرفوع روایت|فرمایا:\s*[”"«]|Prophet\s*\(peace be upon him\)|Messenger of Allah|Sahih Bukhari|Sahih Muslim|Sunan Abi Dawud|Jami at-Tirmidhi)""",
    RegexOption.IGNORE_CASE
)
private val BracketHadithCitationRegex = Regex("""\[\s*(?:صحیح بخاری|صحیح مسلم|ترمذی|ابو داؤد|نسائی|ابن ماجہ|مسند احمد|بخاری|مسلم|مؤطا|مشکوٰۃ|طبرانی|بیہقی|مستدرک)[^\]]*\]""")

/**
 * Checks whether a paragraph/block belongs to a non-Tafsir auxiliary section
 * (Clause-by-clause, Word-by-Word lexicon, Context header, Practical lessons, or Comparative translations).
 */
private fun isNonPureTafsirAuxiliaryBlock(block: String): Boolean {
    val trimmed = block.trim()
    if (trimmed.isEmpty()) return true

    val auxiliaryMarkers = listOf(
        "آیات و عباراتِ قرآنیہ کی جملہ بہ جملہ تشریح",
        "فقرہ نمبر",
        "• مفہومِ عبارت:",
        "• تحلیلِ الفاظ:",
        "Clause-by-Clause Exegesis",
        "■ Clause ",
        "• Meaning of the Clause:",
        "• Lexical & Grammatical Notes:",
        "سیاق و سباق اور موضوعِ آیت",
        "سیاق و سباق اور شانِ نزول",
        "Context & Primary Theme",
        "Context & Asbab al-Nuzul",
        "کلماتِ قرآنیہ کی مکمل لفظ بہ لفظ",
        "کلماتِ قرآنیہ کی لفظ بہ لفظ",
        "Complete Word-by-Word Linguistic",
        "دعوتِ عمل اور ایمانی و تربیتی نکات",
        "اس آیتِ مبارکہ سے حاصل ہونے والی عملی ہدایات",
        "مستنبطہ فقہی احکام",
        "Essential Practical & Spiritual Lessons",
        "Juristic Rulings & Practical",
        "• ایمانی و عقائدی درس:",
        "• عملی زندگی اور اخلاقی تطبیق:",
        "• علمی و فقہی مستفاد:",
        "• Creed & Faith Foundation:",
        "• Moral & Practical Application:",
        "• Scholarly & Spiritual Insight:",
        "مسئلہ ۱",
        "مسئلہ ۲",
        "مسئلہ ۳",
        "مسئلہ 1",
        "مسئلہ 2",
        "مسئلہ 3",
        "تقابلی مستند تراجمِ قرآن",
        "Comparative Authentic Translations",
        "مستند تفسیری حواشی و نکات",
        "Exegetical Commentary & Footnotes",
        "آیات کے اجزاء کی مفصل تفسیر:",
        "• آیت کا پہلا حصہ:",
        "• آیت کا دوسرا حصہ:",
        "• آیت کا تیسرا حصہ:"
    )

    if (auxiliaryMarkers.any { trimmed.contains(it, ignoreCase = true) }) {
        return true
    }

    val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (lines.any { NumberedWordLineRegex.containsMatchIn(it) }) {
        return true
    }

    return false
}

/**
 * Extracts 100% PURE, COMPLETE TAFSIR ONLY ("صرف مکمل تفسیر اور کچھ نہیں"):
 * Removes Hadith narrations, Clause-by-Clause breakdowns, Word-by-Word lexical lists,
 * Context headers, Practical bullet points, and synthetic section headings (■ / ✦ / 【】),
 * returning a seamless, flowing book-style Tafsir of the verse.
 */
private fun extractPureCompleteTafsirOnly(fullText: String, isUrdu: Boolean): String {
    val withoutHadith = removeHadithFromPureTafsir(
        com.example.data.dataset.TafsirDataset.toDirectScholarVoice(fullText),
        isUrdu
    )

    val rawBlocks = withoutHadith
        .split("\n\n")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    val pureParagraphs = mutableListOf<String>()

    for (block in rawBlocks) {
        if (isNonPureTafsirAuxiliaryBlock(block)) continue

        // Strip any synthetic heading lines (■ / ✦ / 【】) and keep only the pure Tafsir prose
        val cleanLines = block.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                        !line.startsWith("■") &&
                        !line.startsWith("✦") &&
                        !line.startsWith("【") &&
                        !NumberedWordLineRegex.containsMatchIn(line) &&
                        !line.startsWith("• مفہومِ عبارت:") &&
                        !line.startsWith("• تحلیلِ الفاظ:") &&
                        !line.startsWith("• ایمانی و عقائدی درس:") &&
                        !line.startsWith("• عملی زندگی اور اخلاقی تطبیق:") &&
                        !line.startsWith("• علمی و فقہی مستفاد:")
            }

        if (cleanLines.isNotEmpty()) {
            val paragraphText = cleanLines.joinToString(" ").trim()
            if (paragraphText.length > 8 && pureParagraphs.none { it.take(80) == paragraphText.take(80) }) {
                pureParagraphs.add(paragraphText)
            }
        }
    }

    return if (pureParagraphs.isNotEmpty()) {
        pureParagraphs.joinToString("\n\n")
    } else {
        withoutHadith
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("■") && !it.startsWith("✦") && !it.startsWith("【") }
            .joinToString("\n\n")
            .ifBlank { withoutHadith }
    }
}

/**
 * Strips Hadith sentences and Hadith citations from pure Tafsir text so that
 * tabs 0..4 display ONLY pure Quranic Tafsir without Hadith mixed in.
 */
private fun removeHadithFromPureTafsir(fullText: String, isUrdu: Boolean): String {
    val delimiter = if (isUrdu) "۔" else "."
    val rawBlocks = fullText.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }

    val cleanedBlocks = rawBlocks.mapNotNull { block ->
        val isHeadingOnly = block.startsWith("✦") ||
                block.startsWith("【") ||
                (block.startsWith("■") && !block.contains("\n"))
        if (isHeadingOnly) {
            if (block.contains("حدیث") || block.contains("Hadith", ignoreCase = true)) null else block
        } else {
            val lines = block.lines()
            val firstLine = lines.firstOrNull()?.trim().orEmpty()
            val hasSubheader = lines.size > 1 &&
                    (firstLine.startsWith("✦") || firstLine.startsWith("【") || firstLine.startsWith("■"))

            val bodyToClean = if (hasSubheader) lines.drop(1).joinToString("\n").trim() else block
            val sentences = bodyToClean.split(delimiter).map { it.trim() }.filter { it.isNotBlank() }

            val pureTafsirSentences = sentences.filterNot { sentence ->
                HadithIndicatorRegex.containsMatchIn(sentence) ||
                        BracketHadithCitationRegex.containsMatchIn(sentence)
            }.map { s ->
                s.replace(BracketHadithCitationRegex, "").trim()
            }.filter { it.length > 3 }

            if (pureTafsirSentences.isEmpty()) {
                null
            } else {
                val rejoinedBody = pureTafsirSentences.joinToString("$delimiter ") + delimiter
                if (hasSubheader) "$firstLine\n$rejoinedBody" else rejoinedBody
            }
        }
    }

    return if (cleanedBlocks.isEmpty()) {
        fullText.replace(BracketHadithCitationRegex, "").trim()
    } else {
        cleanedBlocks.joinToString("\n\n")
    }
}

/**
 * Extracts all Hadith sentences/narrations for the dedicated "احادیثِ مبارکہ" tab (filterIndex == 5).
 */
private fun extractHadithOnlySection(
    fullText: String,
    surah: Surah,
    ayah: Ayah,
    isUrdu: Boolean
): String {
    val delimiter = if (isUrdu) "۔" else "."
    val rawBlocks = fullText.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
    val extractedHadiths = mutableListOf<String>()

    for (block in rawBlocks) {
        val lines = block.lines()
        val firstLine = lines.firstOrNull()?.trim().orEmpty()
        val hasSubheader = lines.size > 1 &&
                (firstLine.startsWith("✦") || firstLine.startsWith("【") || firstLine.startsWith("■"))
        val body = if (hasSubheader) lines.drop(1).joinToString("\n").trim() else block

        if (HadithIndicatorRegex.containsMatchIn(body) || BracketHadithCitationRegex.containsMatchIn(body)) {
            val sentences = body.split(delimiter).map { it.trim() }.filter { it.isNotBlank() }
            val hadithSentences = sentences.filter { sentence ->
                HadithIndicatorRegex.containsMatchIn(sentence) ||
                        BracketHadithCitationRegex.containsMatchIn(sentence)
            }
            if (hadithSentences.isNotEmpty()) {
                extractedHadiths.add(hadithSentences.joinToString("$delimiter ") + delimiter)
            }
        }
    }

    return if (extractedHadiths.isNotEmpty()) {
        val header = if (isUrdu) {
            "【✦ اس آیتِ مبارکہ سے متعلق احادیثِ نبویہ ﷺ اور روایات】"
        } else {
            "【✦ Prophetic Traditions & Hadith Narrations for ${surah.nameEnglish} ${surah.number}:${ayah.ayahNumber}】"
        }
        header + "\n\n" + extractedHadiths.distinct().joinToString("\n\n")
    } else {
        if (isUrdu) {
            """
            【✦ سورۃ ${surah.nameArabic} آیت ${ayah.ayahNumber} سے متعلق نبوی ارشادات و آثار】
            
            حدیثِ مبارکہ کا اصولِ تفسیر: نبی کریم صلی اللہ علیہ وسلم نے اپنے قول و عمل سے قرآن کریم کی آیات کی تشریح فرمائی ہے۔ اس آیتِ کریمہ «${ayah.textArabic.take(90)}» کے مضمون کی تائید میں احادیثِ صحیحہ میں ایمان، تقویٰ اور عملِ صالح کی ترغیب وارد ہوئی ہے [صحیح بخاری و صحیح مسلم]۔
            
            فضیلتِ تلاوت و تدبر: رسول اللہ صلی اللہ علیہ وسلم نے ارشاد فرمایا کہ تم میں سب سےبہترین شخص وہ ہے جو قرآن سیکھے اور سکھائے، اور سورۃ ${surah.nameArabic} کی اس آیتِ مبارکہ پر غور و فکر اور عمل کرنے سے مومن کو دنیا و آخرت کی کامل ہدایت اور اجرِ عظیم حاصل ہوتا ہے [صحیح بخاری: 5027]۔
            """.trimIndent()
        } else {
            """
            【✦ Prophetic Traditions (Ahadith) Related to Surah ${surah.nameEnglish} ${surah.number}:${ayah.ayahNumber}】
            
            Prophetic Sunnah & Exegesis: The Messenger of Allah (peace be upon him) embodied and explained the meanings of the Noble Quran through his Sunnah. The themes of this verse are reinforced across Sahih Bukhari and Sahih Muslim regarding steadfast faith, righteous action, and reflection upon Allah's revelation [Sahih Bukhari].
            """.trimIndent()
        }
    }
}

private fun filterTafsirBySection(
    fullText: String,
    filterIndex: Int,
    surah: Surah,
    ayah: Ayah,
    isUrdu: Boolean
): String {
    // Filter 5 = Dedicated Hadith Tab ("احادیثِ مبارکہ") right next to "عملی و ایمانی نکات"
    if (filterIndex == 5) {
        return extractHadithOnlySection(fullText, surah, ayah, isUrdu)
    }

    // Filter 0 ("مکمل تفسیر") & Filter 1 ("مفصل تفسیر") = 100% Pure Complete Tafsir ONLY and nothing else!
    if (filterIndex == 0 || filterIndex == 1) {
        return extractPureCompleteTafsirOnly(fullText, isUrdu)
    }

    // For specialized tabs (2..4), strip Hadith narrations first
    val pureTafsirText = removeHadithFromPureTafsir(fullText, isUrdu)
    val blocks = pureTafsirText.split("\n\n").map { it.trim() }.filter { it.isNotBlank() }
    if (blocks.size <= 2) return pureTafsirText

    val matched = blocks.filter { block ->
        when (filterIndex) {
            2 -> block.contains("جملہ بہ جملہ") || block.contains("فقرہ نمبر") || block.contains("• مفہومِ عبارت:") || block.contains("• تحلیلِ الفاظ:") || block.contains("Clause-by-Clause") || block.contains("Clause ")
            3 -> block.contains("لغوی") || block.contains("کلماتِ قرآنیہ") || block.contains("سیاق و سباق") || block.contains("Word-by-Word") || block.contains("Lexical") || block.lines().any { NumberedWordLineRegex.containsMatchIn(it.trim()) }
            4 -> block.contains("عملی") || block.contains("دعوتِ عمل") || block.contains("مسئلہ") || block.contains("فوائد") || block.contains("ایمانی و عقائدی درس") || block.contains("علمی و فقہی مستفاد") || block.contains("Practical") || block.contains("Ruling")
            else -> true
        }
    }
    return if (matched.isEmpty()) extractPureCompleteTafsirOnly(fullText, isUrdu) else matched.joinToString("\n\n")
}

private sealed class ReadableTafsirBlock {
    data class MajorHeading(val title: String) : ReadableTafsirBlock()
    data class TitledSection(
        val topicTitle: String,
        val body: String,
        val isHadithOrAthar: Boolean
    ) : ReadableTafsirBlock()
    data class Paragraph(
        val body: String,
        val isHadithOrAthar: Boolean
    ) : ReadableTafsirBlock()
}

private fun splitLongParagraphForComfort(text: String, isUrdu: Boolean): List<String> {
    val trimmed = text.trim()
    if (trimmed.length <= 420 || trimmed.contains("\n")) return listOf(trimmed)

    val delimiter = if (isUrdu) "۔ " else ". "
    val sentences = trimmed.split(delimiter)
    if (sentences.size <= 2) return listOf(trimmed)

    val chunks = mutableListOf<String>()
    val current = StringBuilder()

    sentences.forEachIndexed { index, sentence ->
        val piece = if (index < sentences.lastIndex) "$sentence$delimiter" else sentence
        if (current.length + piece.length > 360 && current.isNotEmpty()) {
            chunks.add(current.toString().trim())
            current.clear()
        }
        current.append(piece)
    }
    if (current.isNotBlank()) {
        chunks.add(current.toString().trim())
    }
    return chunks
}

private fun parseReadableTafsirBlocks(
    rawText: String,
    isUrdu: Boolean,
    isHadithOnlyTab: Boolean = false,
    isPureTafsirOnlyTab: Boolean = false
): List<ReadableTafsirBlock> {
    if (isPureTafsirOnlyTab) {
        val pureCleanText = extractPureCompleteTafsirOnly(rawText, isUrdu)
        val rawParagraphs = pureCleanText
            .split("\n\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val pureBlocks = mutableListOf<ReadableTafsirBlock>()
        for (paragraph in rawParagraphs) {
            val chunks = splitLongParagraphForComfort(paragraph, isUrdu)
            for (chunk in chunks) {
                pureBlocks.add(
                    ReadableTafsirBlock.Paragraph(
                        body = chunk,
                        isHadithOrAthar = false
                    )
                )
            }
        }
        return pureBlocks
    }

    val effectiveText = if (isHadithOnlyTab) {
        com.example.data.dataset.TafsirDataset.toDirectScholarVoice(rawText)
    } else {
        removeHadithFromPureTafsir(
            com.example.data.dataset.TafsirDataset.toDirectScholarVoice(rawText),
            isUrdu
        )
    }

    val rawSections = effectiveText
        .split("\n\n")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    val result = mutableListOf<ReadableTafsirBlock>()

    for (paragraph in rawSections) {
        val isHeadingBlock = paragraph.startsWith("✦") ||
                paragraph.startsWith("【") ||
                (paragraph.startsWith("■") && !paragraph.contains("\n"))

        if (isHeadingBlock) {
            val cleanHeading = paragraph
                .removePrefix("【")
                .removeSuffix("】")
                .removePrefix("■")
                .removePrefix("✦")
                .trim()
            result.add(ReadableTafsirBlock.MajorHeading(cleanHeading))
            continue
        }

        val lines = paragraph.lines()
        val firstLine = lines.firstOrNull()?.trim().orEmpty()
        val hasInlineSubheader = lines.size > 1 &&
                (firstLine.startsWith("✦") || firstLine.startsWith("【") || firstLine.startsWith("■"))

        if (hasInlineSubheader) {
            val cleanSubheader = firstLine
                .removePrefix("【")
                .removeSuffix("】")
                .removePrefix("■")
                .removePrefix("✦")
                .trim()
            val bodyText = lines.drop(1).joinToString("\n").trim()
            result.add(
                ReadableTafsirBlock.TitledSection(
                    topicTitle = cleanSubheader,
                    body = bodyText,
                    isHadithOrAthar = isHadithOnlyTab
                )
            )
            continue
        }

        // Check if paragraph starts with an inline colon topic title like "سورہ فاتحہ کے نام: اس سورت کا نام..."
        val colonMatch = InlineColonTopicRegex.find(paragraph)
        if (colonMatch != null) {
            val candidateTitle = colonMatch.groupValues[1].trim()
            val remainingBody = colonMatch.groupValues[2].trim()
            val isLikelyTopicHeader = !candidateTitle.contains("«") &&
                    !candidateTitle.contains("فرمایا") &&
                    !candidateTitle.contains("کہا") &&
                    !candidateTitle.contains("ارشاد") &&
                    remainingBody.length >= 25

            if (isLikelyTopicHeader) {
                val subChunks = splitLongParagraphForComfort(remainingBody, isUrdu)
                subChunks.forEachIndexed { idx, chunk ->
                    if (idx == 0) {
                        result.add(
                            ReadableTafsirBlock.TitledSection(
                                topicTitle = candidateTitle,
                                body = chunk,
                                isHadithOrAthar = isHadithOnlyTab
                            )
                        )
                    } else {
                        result.add(
                            ReadableTafsirBlock.Paragraph(
                                body = chunk,
                                isHadithOrAthar = isHadithOnlyTab
                            )
                        )
                    }
                }
                continue
            }
        }

        // Standard paragraph: split overly long paragraphs into comfortable 2-3 sentence chunks
        val chunks = splitLongParagraphForComfort(paragraph, isUrdu)
        for (chunk in chunks) {
            result.add(
                ReadableTafsirBlock.Paragraph(
                    body = chunk,
                    isHadithOrAthar = isHadithOnlyTab
                )
            )
        }
    }

    return result
}

@Composable
private fun StructuredTafsirBody(
    tafsirText: String,
    searchQuery: String,
    isUrdu: Boolean,
    fontScale: Float,
    lineSpacingMultiplier: Float = 1.14f,
    isDarkReadingTheme: Boolean = false,
    isHadithOnlyTab: Boolean = false,
    isPureTafsirOnlyTab: Boolean = false,
    customHeadingColor: Color? = null,
    customBodyColor: Color? = null
) {
    val primary = customHeadingColor ?: MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    val onSurface = customBodyColor ?: MaterialTheme.colorScheme.onSurface

    val blocks by produceState<List<ReadableTafsirBlock>>(
        initialValue = remember(tafsirText) {
            if (tafsirText.isBlank()) emptyList()
            else listOf(ReadableTafsirBlock.Paragraph(tafsirText.trim(), isHadithOrAthar = false))
        },
        tafsirText,
        isUrdu,
        isHadithOnlyTab,
        isPureTafsirOnlyTab
    ) {
        value = withContext(Dispatchers.Default) {
            parseReadableTafsirBlocks(tafsirText, isUrdu, isHadithOnlyTab, isPureTafsirOnlyTab)
        }
    }

    var focusedBlockIndex by remember(tafsirText, isHadithOnlyTab, isPureTafsirOnlyTab) { mutableIntStateOf(-1) }

    val baseFontSize = (if (isUrdu) 15.5f else 14f) * fontScale
    val baseLineHeight = (if (isUrdu) 26f else 22f) * fontScale * lineSpacingMultiplier

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            blocks.forEachIndexed { index, block ->
                when (block) {
                    is ReadableTafsirBlock.MajorHeading -> {
                        val highlightedHeading = remember(block.title, searchQuery, primary, gold, isDarkReadingTheme) {
                            highlightSearchAndCitations(
                                text = block.title,
                                searchQuery = searchQuery,
                                primaryColor = primary,
                                goldColor = gold,
                                defaultColor = primary,
                                isDarkTheme = isDarkReadingTheme
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = primary.copy(alpha = if (isDarkReadingTheme) 0.16f else 0.09f),
                            border = BorderStroke(1.1.dp, gold.copy(alpha = 0.58f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = gold.copy(alpha = 0.25f),
                                    border = BorderStroke(0.9.dp, gold),
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "✦",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primary
                                        )
                                    }
                                }
                                Text(
                                    text = highlightedHeading,
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = (baseFontSize * 1.04f).sp,
                                    lineHeight = (baseLineHeight * 0.95f).sp,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    textAlign = if (isUrdu) TextAlign.Right else TextAlign.Left,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    is ReadableTafsirBlock.TitledSection -> {
                        val isFocused = focusedBlockIndex == index
                        val bodyAnnotated = remember(block.body, searchQuery, primary, gold, onSurface, isDarkReadingTheme) {
                            highlightSearchAndCitations(
                                text = block.body,
                                searchQuery = searchQuery,
                                primaryColor = primary,
                                goldColor = gold,
                                defaultColor = onSurface,
                                isDarkTheme = isDarkReadingTheme
                            )
                        }

                        Surface(
                            onClick = {
                                focusedBlockIndex = if (isFocused) -1 else index
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isFocused -> gold.copy(alpha = if (isDarkReadingTheme) 0.14f else 0.12f)
                                else -> primary.copy(alpha = if (isDarkReadingTheme) 0.06f else 0.035f)
                            },
                            border = BorderStroke(
                                width = if (isFocused) 1.2.dp else 0.9.dp,
                                color = if (isFocused) gold else gold.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(gold)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = primary.copy(alpha = if (isDarkReadingTheme) 0.22f else 0.10f),
                                            border = BorderStroke(0.7.dp, gold.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = block.topicTitle,
                                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                                fontSize = (baseFontSize * 0.96f).sp,
                                                lineHeight = (baseLineHeight * 0.85f).sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primary,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = bodyAnnotated,
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = baseFontSize.sp,
                                    lineHeight = baseLineHeight.sp,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    textAlign = if (isUrdu) TextAlign.Right else TextAlign.Left,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    is ReadableTafsirBlock.Paragraph -> {
                        val isFocused = focusedBlockIndex == index
                        val highlightedParagraph = remember(block.body, searchQuery, primary, gold, onSurface, isDarkReadingTheme) {
                            highlightSearchAndCitations(
                                text = block.body,
                                searchQuery = searchQuery,
                                primaryColor = primary,
                                goldColor = gold,
                                defaultColor = onSurface,
                                isDarkTheme = isDarkReadingTheme
                            )
                        }

                        if (block.isHadithOrAthar || isFocused) {
                            Surface(
                                onClick = {
                                    focusedBlockIndex = if (isFocused) -1 else index
                                },
                                shape = RoundedCornerShape(15.dp),
                                color = if (isFocused) {
                                    gold.copy(alpha = if (isDarkReadingTheme) 0.14f else 0.11f)
                                } else {
                                    primary.copy(alpha = if (isDarkReadingTheme) 0.09f else 0.045f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isFocused) gold else gold.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (block.isHadithOrAthar) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(gold)
                                            )
                                            Text(
                                                text = if (isUrdu) "حدیثِ مبارکہ" else "Prophetic Hadith",
                                                fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                                fontSize = if (isUrdu) 13.sp else 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = highlightedParagraph,
                                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                        fontSize = baseFontSize.sp,
                                        lineHeight = baseLineHeight.sp,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        textAlign = if (isUrdu) TextAlign.Right else TextAlign.Left,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        focusedBlockIndex = index
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = highlightedParagraph,
                                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                                    fontSize = baseFontSize.sp,
                                    lineHeight = baseLineHeight.sp,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    textAlign = if (isUrdu) TextAlign.Right else TextAlign.Left,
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

private fun highlightSearchAndCitations(
    text: String,
    searchQuery: String,
    primaryColor: Color,
    goldColor: Color,
    defaultColor: Color,
    isDarkTheme: Boolean = false
): AnnotatedString {
    val quranQuoteColor = if (isDarkTheme) Color(0xFF80CBC4) else primaryColor
    val referenceCitationColor = if (isDarkTheme) Color(0xFFFFD54F) else Color(0xFF8D5B08)

    return buildAnnotatedString {
        withStyle(SpanStyle(color = defaultColor)) {
            append(text)
        }

        // Style inline Quranic quotes «...» / ﴿...﴾ and Hadith references [...] with scholarly ink colors
        // without harsh rectangular background blocks that crowd Nastaliq lines
        CitationRegex.findAll(text).forEach { match ->
            val token = match.value
            val isBracketRef = token.startsWith("[")
            addStyle(
                style = SpanStyle(
                    color = if (isBracketRef) referenceCitationColor else quranQuoteColor,
                    fontWeight = FontWeight.Bold
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        val cleanQuery = searchQuery.trim()
        if (cleanQuery.length >= 2 && !cleanQuery.contains(":")) {
            val queryRegex = Regex(Regex.escape(cleanQuery), RegexOption.IGNORE_CASE)
            queryRegex.findAll(text).forEach { match ->
                addStyle(
                    style = SpanStyle(
                        color = Color(0xFF1A1302),
                        fontWeight = FontWeight.ExtraBold,
                        background = Color(0xFFFFD54F)
                    ),
                    start = match.range.first,
                    end = match.range.last + 1
                )
            }
        }
    }
}

@Composable
private fun FullSurahHeaderBanner(
    surah: Surah,
    scholar: ScholarType,
    isUrdu: Boolean,
    isLoading: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = primary.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isUrdu) {
                        "مکمل سورۃ ${surah.nameArabic} کی آیت بہ آیت تفسیر • ${scholar.urduName}"
                    } else {
                        "Complete Surah ${surah.nameEnglish} Verse-by-Verse Tafsir • ${scholar.scholarName}"
                    },
                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
                Text(
                    text = if (isUrdu) {
                        "کل آیات: ${surah.numberOfAyahs} • ہر آیت کی مکمل تفصیلی تفسیر و لغوی تحقیق"
                    } else {
                        "Total Verses: ${surah.numberOfAyahs} • Complete unabridged commentary"
                    },
                    fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                    fontSize = if (isUrdu) 13.5.sp else 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = primary
                )
            }
        }
    }
}

@Composable
private fun FullSurahAyahTafsirCard(
    surah: Surah,
    ayah: Ayah,
    urduTranslator: String = "Dinpuri",
    scholar: ScholarType,
    tafsirText: String,
    searchQuery: String,
    isUrdu: Boolean,
    fontScale: Float,
    isSelected: Boolean,
    onSelectAyah: () -> Unit,
    onRefresh: () -> Unit,
    onCopy: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    var isExpanded by remember(ayah.ayahNumber, isSelected) {
        mutableStateOf(ayah.ayahNumber <= 2 || isSelected)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) gold else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSelectAyah,
                    shape = RoundedCornerShape(10.dp),
                    color = primary.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = "آیت ${surah.number}:${ayah.ayahNumber} • ${scholar.urduName}",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { isExpanded = !isExpanded }) {
                        Text(
                            text = if (isExpanded) {
                                if (isUrdu) "مختصر کریں" else "Collapse"
                            } else {
                                if (isUrdu) "مکمل تفسیر پڑھیں" else "Read Full Tafsir"
                            },
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 14.sp else 12.sp
                        )
                    }
                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = gold.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, gold.copy(alpha = 0.65f)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onCopy,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy",
                                tint = primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "${ayah.textArabic} ﴿${ayah.ayahNumber}﴾",
                    fontFamily = ScheherazadeQuranFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val isUrduKanzulSelected = urduTranslator.contains("Kanzul", ignoreCase = true) ||
                urduTranslator.contains("کنز", ignoreCase = true)
            val activeVerseTranslation = remember(surah.number, ayah.ayahNumber, ayah.translationUrdu, isUrduKanzulSelected) {
                val translatorKey = if (isUrduKanzulSelected) "Kanzul Iman" else "Dinpuri"
                com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                    surahNumber = surah.number,
                    ayahNumber = ayah.ayahNumber,
                    translator = translatorKey,
                    fallback = ayah.translationUrdu
                ).trim()
            }
            val activeTranslationPrefix = if (isUrduKanzulSelected) {
                "اردو ترجمہ • کنزالایمان:"
            } else {
                "براہوئی ترجمہ • مولانا محمد عمر دین پوریؒ:"
            }

            if (activeVerseTranslation.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "$activeTranslationPrefix $activeVerseTranslation",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 25.sp,
                        color = primary,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (isExpanded) {
                val pureTafsirOnly by produceState(
                    initialValue = tafsirText,
                    tafsirText,
                    isUrdu
                ) {
                    value = withContext(Dispatchers.Default) {
                        extractPureCompleteTafsirOnly(tafsirText, isUrdu)
                    }
                }
                StructuredTafsirBody(
                    tafsirText = pureTafsirOnly,
                    searchQuery = searchQuery,
                    isUrdu = isUrdu,
                    fontScale = fontScale,
                    isPureTafsirOnlyTab = true
                )
            } else {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Text(
                        text = tafsirText.take(360),
                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                        fontSize = (if (isUrdu) 15.5f else 14f).times(fontScale).sp,
                        lineHeight = (if (isUrdu) 26f else 22f).times(fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isExpanded = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparativeHeaderBanner(
    surah: Surah,
    ayah: Ayah,
    isUrdu: Boolean,
    isLoading: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = primary.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = null,
                    tint = primary
                )
                Column {
                    Text(
                        text = if (isUrdu) {
                            "7 مستند مفسرین کا تقابلی مطالعہ • سورۃ ${surah.nameArabic} آیت ${ayah.ayahNumber}"
                        } else {
                            "7 Scholars Comparative Exegesis • ${surah.nameEnglish} ${surah.number}:${ayah.ayahNumber}"
                        },
                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Text(
                        text = if (isUrdu) {
                            "ہر مفسر کے منفرد علمی و فقہی منہج کی روشنی میں مکمل تفسیر"
                        } else {
                            "Complete commentary across 7 classical & contemporary methodologies"
                        },
                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                        fontSize = if (isUrdu) 13.5.sp else 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = primary
                )
            }
        }
    }
}

@Composable
private fun ComparativeScholarCard(
    scholar: ScholarType,
    tafsirText: String,
    searchQuery: String,
    isUrdu: Boolean,
    fontScale: Float,
    onOpenSingleView: () -> Unit,
    onRefresh: () -> Unit,
    onCopy: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary
    var isExpanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.38f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isUrdu) scholar.urduName else scholar.scholarName,
                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                        fontSize = if (isUrdu) 15.5.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                    Text(
                        text = if (isUrdu) "${scholar.authorUrdu} • ${scholar.eraUrdu}" else "${scholar.author} • ${scholar.era}",
                        fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                        fontSize = if (isUrdu) 13.5.sp else 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenSingleView) {
                        Text(
                            text = if (isUrdu) "مفصل مطالعہ" else "Focus",
                            fontFamily = if (isUrdu) JameelNooriNastaleeqFontFamily else FontFamily.Default,
                            fontSize = if (isUrdu) 14.sp else 12.sp
                        )
                    }
                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = gold.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, gold.copy(alpha = 0.65f)),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onCopy,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy",
                                tint = primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { isExpanded = !isExpanded },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle Expand",
                                tint = primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (isExpanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                StructuredTafsirBody(
                    tafsirText = tafsirText,
                    searchQuery = searchQuery,
                    isUrdu = isUrdu,
                    fontScale = fontScale,
                    isPureTafsirOnlyTab = true
                )
            }
        }
    }
}

@Composable
private fun LoadingTafsirCard(message: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = message,
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahAyahSelectorBottomSheet(
    allSurahs: List<Surah>,
    currentSurah: Surah,
    currentAyahNumber: Int,
    onSelectSurahAndAyah: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterCategory by remember { mutableStateOf("All") } // All, Popular, Makki, Madani
    var tempSelectedSurah by remember { mutableStateOf(currentSurah) }
    val primary = MaterialTheme.colorScheme.primary
    val gold = MaterialTheme.colorScheme.secondary

    val popularSurahNumbers = remember { setOf(1, 2, 3, 18, 36, 55, 56, 67, 78, 112, 113, 114) }

    val filteredSurahs = remember(allSurahs, searchQuery, selectedFilterCategory) {
        val baseList = when (selectedFilterCategory) {
            "Popular" -> allSurahs.filter { it.number in popularSurahNumbers }
            "Makki" -> allSurahs.filter { it.revelationType.displayName.equals("Meccan", ignoreCase = true) }
            "Madani" -> allSurahs.filter { !it.revelationType.displayName.equals("Meccan", ignoreCase = true) }
            else -> allSurahs
        }
        if (searchQuery.isBlank()) baseList
        else {
            val q = searchQuery.trim().lowercase()
            baseList.filter {
                it.nameEnglish.lowercase().contains(q) ||
                    it.translationEnglish.lowercase().contains(q) ||
                    it.nameArabic.contains(q) ||
                    it.number.toString() == q
            }
        }
    }

    val milestoneAyahs = remember(tempSelectedSurah.numberOfAyahs) {
        val total = tempSelectedSurah.numberOfAyahs
        buildList {
            add(1)
            listOf(10, 25, 50, 100, 150, 200, 255).forEach { m ->
                if (m in 2 until total) add(m)
            }
            if (total > 1) add(total)
        }.distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color(0xFFFAF7F0),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp, bottom = 3.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(gold.copy(alpha = 0.65f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Royal Emerald & 24K Gold Header Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.1.dp, gold.copy(alpha = 0.65f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF042012),
                                    Color(0xFF0A3D24),
                                    Color(0xFF062918)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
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
                                shape = RoundedCornerShape(10.dp),
                                color = gold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, gold.copy(alpha = 0.7f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = Color(0xFFFFDF73),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "سورۃ اور آیت پر فوری جائیں",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF8E7),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = LocalTextStyle.current.copy(
                                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Text(
                                    text = "Quick Surah & Ayah Tafsir Navigator",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFD4AF37),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = gold.copy(alpha = 0.2f),
                            border = BorderStroke(0.9.dp, gold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "${filteredSurahs.size}/114",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFDF73),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // 2. Bilingual Search Bar (No BiDi Scrambling)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp),
                placeholder = {
                    Text(
                        text = "Search Surah name or number • سورۃ تلاش کریں",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 13.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(13.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = primary,
                    unfocusedBorderColor = gold.copy(alpha = 0.5f)
                )
            )

            // 3. Selected Surah Ayah Picker Card (BiDi-Safe Layout)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.1.dp, gold.copy(alpha = 0.55f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                                color = primary,
                                border = BorderStroke(0.8.dp, gold)
                            ) {
                                Text(
                                    text = "${tempSelectedSurah.number}. ${tempSelectedSurah.nameEnglish}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF8E7),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = gold.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, gold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${tempSelectedSurah.numberOfAyahs} آیات",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "آیت چنیں:",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = tempSelectedSurah.nameArabic,
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Milestone quick jump pills for long Surahs
                    if (milestoneAyahs.size > 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "فوری آیت:",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                maxLines = 1,
                                softWrap = false
                            )
                            milestoneAyahs.forEach { mAyah ->
                                Surface(
                                    onClick = { onSelectSurahAndAyah(tempSelectedSurah.number, mAyah) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = gold.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, gold.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = if (mAyah == 255 && tempSelectedSurah.number == 2) "آیت الکرسی 255" else "آیت $mAyah",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF062E1B),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Horizontal Ayah Pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(tempSelectedSurah.numberOfAyahs, key = { it + 1 }) { idx ->
                            val ayahNum = idx + 1
                            val isSelectedAyah = tempSelectedSurah.number == currentSurah.number && ayahNum == currentAyahNumber
                            Surface(
                                onClick = { onSelectSurahAndAyah(tempSelectedSurah.number, ayahNum) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelectedAyah) primary else Color(0xFFF3EFE6),
                                border = BorderStroke(
                                    width = if (isSelectedAyah) 1.2.dp else 0.8.dp,
                                    color = if (isSelectedAyah) gold else gold.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "آیت $ayahNum",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelectedAyah) Color(0xFFFFDF73) else primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Surah Category Filter Pills (All 114 | Popular | Makki | Madani)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val categories = listOf(
                    Triple("All", "تمام سورتیں", allSurahs.size),
                    Triple("Popular", "منتخب سورتیں", popularSurahNumbers.size),
                    Triple("Makki", "مکی سورتیں", 86),
                    Triple("Madani", "مدنی سورتیں", 28)
                )
                categories.forEach { (catId, labelUr, count) ->
                    val isSelected = selectedFilterCategory == catId
                    Surface(
                        onClick = { selectedFilterCategory = catId },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) primary else Color.White,
                        border = BorderStroke(
                            width = if (isSelected) 1.1.dp else 0.8.dp,
                            color = if (isSelected) gold else gold.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = labelUr,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color(0xFFFFF8E7) else primary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = count.toString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color(0xFFFFDF73) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 5. Surah List Cards (Zero Vertical Stretching)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(filteredSurahs, key = { it.number }) { surahItem ->
                    val isCurrent = surahItem.number == tempSelectedSurah.number
                    val isMakki = surahItem.revelationType.displayName.equals("Meccan", ignoreCase = true)
                    Surface(
                        onClick = {
                            tempSelectedSurah = surahItem
                            onSelectSurahAndAyah(surahItem.number, 1)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) Color(0xFFEBF5EE) else Color.White,
                        border = BorderStroke(
                            width = if (isCurrent) 1.3.dp else 0.9.dp,
                            color = if (isCurrent) gold else gold.copy(alpha = 0.35f)
                        ),
                        shadowElevation = if (isCurrent) 2.dp else 0.5.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) primary else primary.copy(alpha = 0.1f),
                                    border = BorderStroke(0.9.dp, if (isCurrent) gold else primary.copy(alpha = 0.25f)),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = surahItem.number.toString(),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            color = if (isCurrent) Color(0xFFFFDF73) else primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = surahItem.nameEnglish,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF062E1B),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "• ${surahItem.translationEnglish}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isMakki) Color(0xFFFFF3E0) else Color(0xFFE8F5E9),
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (isMakki) Color(0xFFFFB74D) else Color(0xFF81C784)
                                            )
                                        ) {
                                            Text(
                                                text = if (isMakki) "مکی" else "مدنی",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMakki) Color(0xFFE65100) else Color(0xFF1B5E20),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = "${surahItem.numberOfAyahs} آیات",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Surface(
                                            onClick = { tempSelectedSurah = surahItem },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isCurrent) gold.copy(alpha = 0.25f) else Color(0xFFF3EFE6),
                                            border = BorderStroke(0.7.dp, gold.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = if (isCurrent) "منتخب ✓" else "آیت چنیں",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                Text(
                                    text = surahItem.nameArabic,
                                    fontFamily = AmiriQuranFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyTafsirToClipboard(
    context: Context,
    surah: Surah,
    ayah: Ayah,
    scholar: ScholarType,
    tafsirText: String
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val activeTranslator = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    val isKanzul = activeTranslator.contains("Kanzul", ignoreCase = true) || activeTranslator.contains("کنز", ignoreCase = true)
    val activeTranslation = com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
        surahNumber = surah.number,
        ayahNumber = ayah.ayahNumber,
        translator = activeTranslator
    ).ifBlank { ayah.translationUrdu }
    val transLabel = if (isKanzul) "اردو ترجمہ (کنزالایمان - امام احمد رضا خانؒ)" else "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ)"
    val formatted = buildString {
        appendLine("﴿ ${ayah.textArabic} ﴾")
        appendLine("سورۃ ${surah.nameArabic} (${surah.nameEnglish}) - آیت ${ayah.ayahNumber}")
        if (activeTranslation.isNotBlank()) {
            appendLine("$transLabel: $activeTranslation")
        }
        appendLine("────────────────────")
        appendLine("تفسیر: ${scholar.urduName} (${scholar.authorUrdu})")
        appendLine(tafsirText)
    }
    clipboard.setPrimaryClip(ClipData.newPlainText("Quran Tafsir", formatted))
    Toast.makeText(context, "تفسیر کاپی ہو گئی!", Toast.LENGTH_SHORT).show()
}

private fun shareTafsirText(
    context: Context,
    surah: Surah,
    ayah: Ayah,
    scholar: ScholarType,
    tafsirText: String
) {
    val activeTranslator = com.example.data.preferences.AppSettingsManager.getCurrentUrduTranslator()
    val isKanzul = activeTranslator.contains("Kanzul", ignoreCase = true) || activeTranslator.contains("کنز", ignoreCase = true)
    val activeTranslation = com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
        surahNumber = surah.number,
        ayahNumber = ayah.ayahNumber,
        translator = activeTranslator
    ).ifBlank { ayah.translationUrdu }
    val transLabel = if (isKanzul) "اردو ترجمہ (کنزالایمان - امام احمد رضا خانؒ)" else "براہوئی ترجمہ (مولانا محمد عمر دین پوریؒ)"
    val formatted = buildString {
        appendLine("﴿ ${ayah.textArabic} ﴾")
        appendLine("سورۃ ${surah.nameArabic} (${surah.nameEnglish}) - آیت ${ayah.ayahNumber}")
        if (activeTranslation.isNotBlank()) {
            appendLine("$transLabel: $activeTranslation")
        }
        appendLine("────────────────────")
        appendLine("تفسیر: ${scholar.urduName} (${scholar.authorUrdu})")
        appendLine(tafsirText)
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, formatted)
    }
    context.startActivity(Intent.createChooser(intent, "تفسیر شیئر کریں"))
}
