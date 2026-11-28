package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.dataset.IslamicKalma
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.KalmaPhrase
import com.example.data.dataset.SixKalmasDataset
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.util.TajweedHighlighter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

private val KalmaEmeraldDeep = Color(0xFF042F1D)
private val KalmaEmeraldMid = Color(0xFF065F46)
private val KalmaEmeraldLight = Color(0xFF047857)
private val KalmaGoldRich = Color(0xFFD4AF37)
private val KalmaGoldBright = Color(0xFFFFE082)
private val KalmaCreamBg = Color(0xFFFDFBF6)
private val KalmaParchment = Color(0xFFFFFEF7)

@Composable
fun SixKalmasStudioDialog(
    initialKalmaNumber: Int = 0,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val globalSettingsManager = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
    val globalAppSettings by globalSettingsManager.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val prefs = remember(context) {
        context.getSharedPreferences("six_kalmas_studio_prefs", Context.MODE_PRIVATE)
    }
    val appSettingsPrefs = remember(context) {
        context.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)
    }
    val wbwStudioPrefs = remember(context) {
        context.getSharedPreferences("wbw_audio_studio_prefs", Context.MODE_PRIVATE)
    }

    var selectedKalmaFilter by remember { mutableIntStateOf(initialKalmaNumber.coerceIn(0, 8)) }
    var showMuftiQariPicker by remember { mutableStateOf(false) }
    var showTajweed by remember(globalAppSettings.tajweedColors) {
        mutableStateOf(prefs.getBoolean("kalma_tajweed", globalAppSettings.tajweedColors))
    }
    var showPhrases by remember { mutableStateOf(prefs.getBoolean("kalma_phrases", true)) }
    var showTransliteration by remember { mutableStateOf(prefs.getBoolean("kalma_translit", false)) }
    var showEnglishAndFazilat by remember { mutableStateOf(prefs.getBoolean("kalma_fazilat", true)) }
    var arabicFontSizeSp by remember(globalAppSettings.arabicFontSize) {
        mutableFloatStateOf(globalAppSettings.arabicFontSize.toFloat().coerceIn(18f, 38f))
    }
    var selectedTeachMode by remember {
        val savedMode = prefs.getString("kalma_teach_mode", WbwAudioTeachMode.PURE_ARABIC_WBW.name)
        mutableStateOf(
            WbwAudioTeachMode.entries.firstOrNull { it.name == savedMode }
                ?: WbwAudioTeachMode.PURE_ARABIC_WBW
        )
    }
    var wbwWithUrduMeaning by remember {
        mutableStateOf(
            selectedTeachMode == WbwAudioTeachMode.ARABIC_AND_URDU ||
                selectedTeachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM
        )
    }
    var includeAppQariAyahAudio by remember { mutableStateOf(false) }
    var kidsRepeatPauseMode by remember {
        mutableStateOf(selectedTeachMode == WbwAudioTeachMode.KIDS_REPEAT_PAUSE)
    }
    var repeatCurrentKalmaLoop by remember { mutableStateOf(false) }

    val initialProfile = remember {
        val appReciterId = appSettingsPrefs.getString("reciter_id", null)
        val savedKalmaProfileId = prefs.getString("kalma_mufti_qari_id", null)
            ?: wbwStudioPrefs.getString("selected_mufti_qari_id", null)
        resolveWbwProfileFromAppReciterId(appReciterId, savedKalmaProfileId)
    }
    var selectedVoiceProfile by remember { mutableStateOf(initialProfile) }
    var playbackSpeedMultiplier by remember { mutableFloatStateOf(1.0f) }

    fun updateKalmaTeachMode(mode: WbwAudioTeachMode) {
        selectedTeachMode = mode
        prefs.edit().putString("kalma_teach_mode", mode.name).apply()
        wbwWithUrduMeaning = (mode == WbwAudioTeachMode.ARABIC_AND_URDU || mode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM)
        kidsRepeatPauseMode = (mode == WbwAudioTeachMode.KIDS_REPEAT_PAUSE)
    }

    fun selectAndSyncVoiceProfile(profile: WbwMuftiQariProfile) {
        selectedVoiceProfile = profile
        prefs.edit().putString("kalma_mufti_qari_id", profile.id).apply()
        wbwStudioPrefs.edit().putString("selected_mufti_qari_id", profile.id).apply()
        mapWbwProfileToAppReciterId(profile.id)?.let { appRecId ->
            appSettingsPrefs.edit().putString("reciter_id", appRecId).apply()
        }
        // Automatically sync teaching mode to match the selected Mufti/Qari profile just like Word-by-Word Studio!
        when {
            profile.id == "mufti_kids_ustad" || profile.id == "minshawi_kids" ->
                updateKalmaTeachMode(WbwAudioTeachMode.KIDS_REPEAT_PAUSE)
            profile.explainInDetailUrdu ->
                updateKalmaTeachMode(WbwAudioTeachMode.MUFTI_WORD_TAFHEEM)
            profile.id == "shamshad_ali_khan_urdu" || profile.id == "mufti_kanzul_iman" || profile.id == "mufti_irfan_ul_quran" ->
                updateKalmaTeachMode(WbwAudioTeachMode.ARABIC_AND_URDU)
        }
    }

    var memorizedKalmas by remember {
        mutableStateOf(
            prefs.getStringSet("memorized_kalmas", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()
        )
    }

    val tasbeehCounts = remember {
        mutableStateMapOf<Int, Int>().apply {
            SixKalmasDataset.allKalmas.forEach { k ->
                put(k.number, prefs.getInt("kalma_count_${k.number}", 0))
            }
        }
    }

    // Active Audio & Word-by-Word / Full Recitation / App Qari Ayah Sequence State
    var speakingKey by remember { mutableStateOf<String?>(null) }
    var isPlayAllActive by remember { mutableStateOf(false) }
    var activeWbwKalmaNumber by remember { mutableStateOf<Int?>(null) }
    var activeFullReciteKalmaNumber by remember { mutableStateOf<Int?>(null) }
    var activeQariAyahKalmaNumber by remember { mutableStateOf<Int?>(null) }
    var activeWbwWordIndex by remember { mutableIntStateOf(-1) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var singleAudioJob by remember { mutableStateOf<Job?>(null) }

    // Voice Recognition State for Kalmas
    var listeningKalmaNumber by remember { mutableStateOf<Int?>(null) }
    val matchedWordsByKalma = remember { mutableStateMapOf<Int, Set<Int>>() }
    val recognizedTextByKalma = remember { mutableStateMapOf<Int, String>() }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    fun stopAllKalmaAudio() {
        singleAudioJob?.cancel()
        singleAudioJob = null
        isPlayAllActive = false
        activeWbwKalmaNumber = null
        activeFullReciteKalmaNumber = null
        activeQariAyahKalmaNumber = null
        activeWbwWordIndex = -1
        speakingKey = null
        QuranSingleWordAudioPlayer.stop()
        runCatching { ttsEngine?.stop() }
    }

    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("ar")
            }
        }
        ttsEngine = engine
        onDispose {
            stopAllKalmaAudio()
            runCatching { engine?.shutdown() }
        }
    }

    fun evaluateKalmaSpeechCandidates(kalmaNum: Int, candidates: List<String>) {
        val cleanCandidates = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanCandidates.isEmpty()) return
        recognizedTextByKalma[kalmaNum] = cleanCandidates.first()

        val kalma = SixKalmasDataset.allKalmas.firstOrNull { it.number == kalmaNum } ?: return
        val wordList = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases
        if (wordList.isEmpty()) return

        val spokenTokens = cleanCandidates
            .flatMap { candidate ->
                normalizeArabicForMatching(candidate).split(Regex("\\s+"))
            }
            .filter { it.isNotBlank() }
            .distinct()

        val matched = mutableSetOf<Int>()
        wordList.forEachIndexed { idx, w ->
            val targetTokens = normalizeArabicForMatching(w.arabic)
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
            val isHit = targetTokens.isNotEmpty() && targetTokens.any { t ->
                spokenTokens.any { s -> isArabicWordMatch(t, s) }
            }
            if (isHit) matched.add(idx)
        }
        matchedWordsByKalma[kalmaNum] = matched
    }

    DisposableEffect(context) {
        val recognizer = if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        listeningKalmaNumber = null
                    }
                    override fun onError(error: Int) {
                        listeningKalmaNumber = null
                    }
                    override fun onResults(results: Bundle?) {
                        val kNum = listeningKalmaNumber
                        listeningKalmaNumber = null
                        val candidates = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.toList()
                            .orEmpty()
                        if (kNum != null && candidates.isNotEmpty()) {
                            evaluateKalmaSpeechCandidates(kNum, candidates)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val kNum = listeningKalmaNumber ?: return
                        val partials = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.toList()
                            .orEmpty()
                        if (partials.isNotEmpty()) {
                            evaluateKalmaSpeechCandidates(kNum, partials)
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        } else null
        speechRecognizer = recognizer
        onDispose {
            try { recognizer?.destroy() } catch (e: Throwable) { com.example.util.SafeLog.ignored("SixKalmasStudioDialog", e) }
        }
    }

    var pendingMicKalmaNumber by remember { mutableStateOf<Int?>(null) }

    fun startKalmaMicRecognition(kalmaNumber: Int) {
        stopAllKalmaAudio()
        val recognizer = speechRecognizer
        if (recognizer == null) {
            Toast.makeText(context, "اس ڈیوائس پر وائس ریکگنیشن دستیاب نہیں ہے", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
        }
        try {
            listeningKalmaNumber = kalmaNumber
            recognizer.startListening(intent)
        } catch (_: Throwable) {
            listeningKalmaNumber = null
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingMicKalmaNumber
        if (granted && target != null) {
            startKalmaMicRecognition(target)
        } else {
            Toast.makeText(context, "کلمہ سنانے کے لیے مائیکروفون کی اجازت ضروری ہے", Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerKalmaMic(kalmaNumber: Int) {
        if (listeningKalmaNumber == kalmaNumber) {
            try { speechRecognizer?.stopListening() } catch (e: Throwable) { com.example.util.SafeLog.ignored("SixKalmasStudioDialog", e) }
            listeningKalmaNumber = null
            return
        }
        pendingMicKalmaNumber = kalmaNumber
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startKalmaMicRecognition(kalmaNumber)
        } else {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val effectiveWordSpeed = (selectedVoiceProfile.defaultWordSpeed * playbackSpeedMultiplier).coerceIn(0.65f, 1.40f)
    val effectiveUrduRate = (selectedVoiceProfile.urduTtsRate * playbackSpeedMultiplier).coerceIn(0.65f, 1.35f)

    // =========================================================================
    // 1. REAL APP QARI QURANIC AYAH STREAMING ("🕌 قاری قرآنی آیات")
    // Streams the exact selected Qari's recording (`everyAyahFolder`) for the Kalma's Quranic verses!
    // =========================================================================
    LaunchedEffect(activeQariAyahKalmaNumber, selectedVoiceProfile, playbackSpeedMultiplier, repeatCurrentKalmaLoop) {
        val kNum = activeQariAyahKalmaNumber ?: return@LaunchedEffect
        val kalma = SixKalmasDataset.allKalmas.firstOrNull { it.number == kNum } ?: return@LaunchedEffect
        val wordsToRead = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases

        do {
            speakingKey = "qari_ayah_$kNum"
            val qariOk = QuranSingleWordAudioPlayer.playKalmaQariAyahsSynced(
                kalmaNumber = kNum,
                everyAyahFolder = selectedVoiceProfile.everyAyahFolder,
                totalWordsCount = wordsToRead.size.coerceAtLeast(1),
                playbackSpeed = playbackSpeedMultiplier.coerceIn(0.70f, 1.35f),
                onWordIndexChanged = { idx ->
                    activeWbwWordIndex = idx
                }
            )
            if (!qariOk) {
                for (idx in wordsToRead.indices) {
                    if (!isActive || activeQariAyahKalmaNumber != kNum) break
                    activeWbwWordIndex = idx
                    QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                        arabicWord = wordsToRead[idx].arabic,
                        playbackSpeed = effectiveWordSpeed,
                        arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                        ttsEngine = ttsEngine,
                        forceMaleMufti = true
                    )
                    delay(20)
                }
            }

            if (repeatCurrentKalmaLoop && isActive && activeQariAyahKalmaNumber == kNum) {
                delay(400)
            }
        } while (repeatCurrentKalmaLoop && isActive && activeQariAyahKalmaNumber == kNum)

        if (activeQariAyahKalmaNumber == kNum) {
            activeQariAyahKalmaNumber = null
            activeWbwWordIndex = -1
            speakingKey = null
        }
    }

    // =========================================================================
    // 2. FULL KALMA CONTINUOUS RECITATION SYSTEM ("پورا کلمہ سنیں")
    // Plays ONLY the Kalma itself word-by-word with 100% verified Quranic WBW audio
    // and live word-by-word highlighting (without appending unrelated long Quranic verses)!
    // =========================================================================
    LaunchedEffect(activeFullReciteKalmaNumber, selectedVoiceProfile, playbackSpeedMultiplier, repeatCurrentKalmaLoop, selectedTeachMode) {
        val kNum = activeFullReciteKalmaNumber ?: return@LaunchedEffect
        val kalma = SixKalmasDataset.allKalmas.firstOrNull { it.number == kNum } ?: return@LaunchedEffect
        val wordsToRead = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases

        do {
            speakingKey = "ar_$kNum"
            // Step A: Play every word of the Kalma seamlessly with 100% verified Quranic vocalized WBW audio
            for (idx in wordsToRead.indices) {
                if (!isActive || activeFullReciteKalmaNumber != kNum) break
                activeWbwWordIndex = idx
                val item = wordsToRead[idx]

                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                    arabicWord = item.arabic,
                    playbackSpeed = (effectiveWordSpeed * 1.04f).coerceIn(0.70f, 1.40f),
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                    ttsEngine = ttsEngine,
                    forceMaleMufti = true
                )

                if (!isActive || activeFullReciteKalmaNumber != kNum) break

                // If Kids Repeat mode is active, pause slightly for the student to repeat each word
                if (selectedTeachMode == WbwAudioTeachMode.KIDS_REPEAT_PAUSE ||
                    selectedVoiceProfile.id == "mufti_kids_ustad" ||
                    selectedVoiceProfile.id == "minshawi_kids"
                ) {
                    delay(650)
                } else {
                    delay(18)
                }
            }

            // Step B: If Urdu Meaning / Mufti mode or Urdu Qari is selected, speak the Kalma's Urdu translation cleanly
            if (isActive && activeFullReciteKalmaNumber == kNum &&
                (wbwWithUrduMeaning ||
                    selectedTeachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                    selectedVoiceProfile.explainInDetailUrdu ||
                    selectedVoiceProfile.id == "shamshad_ali_khan_urdu")
            ) {
                delay(110)
                speakingKey = "ur_$kNum"
                val spokenSummary = when (selectedVoiceProfile.id) {
                    "mufti_taqi_usmani" -> "آسان ترجمہ: ${kalma.urduTranslation}"
                    "mufti_muneeb_rehman" -> "تفہیمِ ایمان: ${kalma.urduTranslation}"
                    "mufti_kanzul_iman" -> "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                    "mufti_irfan_ul_quran" -> "سلیس ترجمہ: ${kalma.urduTranslation}"
                    else -> "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                }
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = spokenSummary,
                    localeTag = "ur-PK",
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
            }

            if (repeatCurrentKalmaLoop && isActive && activeFullReciteKalmaNumber == kNum) {
                delay(450)
            }
        } while (repeatCurrentKalmaLoop && isActive && activeFullReciteKalmaNumber == kNum)

        if (activeFullReciteKalmaNumber == kNum) {
            activeFullReciteKalmaNumber = null
            activeWbwWordIndex = -1
            speakingKey = null
        }
    }

    // =========================================================================
    // 3. SEQUENTIAL WORD-BY-WORD KALMA COROUTINE (Matches WordByWordAudioStudioDialog!)
    // Reads every single word 1..N according to `selectedTeachMode` & `selectedVoiceProfile`!
    // =========================================================================
    LaunchedEffect(activeWbwKalmaNumber, selectedVoiceProfile, selectedTeachMode, wbwWithUrduMeaning, kidsRepeatPauseMode, playbackSpeedMultiplier, repeatCurrentKalmaLoop) {
        val kNum = activeWbwKalmaNumber ?: return@LaunchedEffect
        val kalma = SixKalmasDataset.allKalmas.firstOrNull { it.number == kNum } ?: return@LaunchedEffect
        val wordsToRead = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases

        do {
            for (idx in wordsToRead.indices) {
                if (!isActive || activeWbwKalmaNumber != kNum) break
                activeWbwWordIndex = idx
                val item = wordsToRead[idx]
                speakingKey = "phrase_${kalma.number}_$idx"

                // 1. Play studio Quranic word audio in the selected Mufti / Qari's distinct speed
                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                    arabicWord = item.arabic,
                    playbackSpeed = effectiveWordSpeed,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                    ttsEngine = ttsEngine,
                    forceMaleMufti = true
                )

                if (!isActive || activeWbwKalmaNumber != kNum) break

                // 2. Speak Mufti Urdu Word Meaning if Urdu mode / Mufti mode is active
                val shouldSpeakWordUrdu = wbwWithUrduMeaning ||
                    selectedTeachMode == WbwAudioTeachMode.ARABIC_AND_URDU ||
                    selectedTeachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                    selectedVoiceProfile.explainInDetailUrdu
                if (shouldSpeakWordUrdu && item.urdu.isNotBlank()) {
                    delay(60)
                    val isDeepMufti = selectedTeachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                        selectedVoiceProfile.explainInDetailUrdu
                    val spokenUrdu = when {
                        selectedVoiceProfile.id == "mufti_kids_ustad" ->
                            "بچو پڑھو: ${item.arabic}، معنی: ${item.urdu}"
                        isDeepMufti && item.muftiNoteUrdu.isNotBlank() ->
                            "${item.urdu}۔ ${item.muftiNoteUrdu}"
                        else -> item.urdu
                    }
                    QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                        ttsEngine = ttsEngine,
                        text = spokenUrdu,
                        localeTag = "ur-PK",
                        rate = effectiveUrduRate,
                        pitch = selectedVoiceProfile.urduTtsPitch,
                        forceMaleMufti = true
                    )
                }

                if (!isActive || activeWbwKalmaNumber != kNum) break

                if (kidsRepeatPauseMode ||
                    selectedTeachMode == WbwAudioTeachMode.KIDS_REPEAT_PAUSE ||
                    selectedVoiceProfile.id == "mufti_kids_ustad" ||
                    selectedVoiceProfile.id == "minshawi_kids"
                ) {
                    delay(1100)
                } else {
                    delay(70)
                }
            }

            // 3. At the end of all words of the Kalma, speak the Mufti Tafheem Summary if enabled
            if (isActive && activeWbwKalmaNumber == kNum &&
                (wbwWithUrduMeaning ||
                    selectedTeachMode == WbwAudioTeachMode.MUFTI_WORD_TAFHEEM ||
                    selectedVoiceProfile.speakFullAyahSummaryAtEnd)
            ) {
                delay(140)
                speakingKey = "ur_${kalma.number}"
                val summaryText = when (selectedVoiceProfile.id) {
                    "mufti_wbw_tafheem" -> "${kalma.titleUrdu} کا خلاصہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                    "mufti_taqi_usmani" -> "آسان خلاصہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                    "mufti_muneeb_rehman" -> "تشریح: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                    "mufti_asan_quran" -> "آسان فہم خلاصہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                    "mufti_kanzul_iman" -> "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                    "mufti_irfan_ul_quran" -> "سلیس خلاصہ: ${kalma.urduTranslation}"
                    "mufti_kids_ustad" -> "ماشاء اللہ! آپ نے ${kalma.titleUrdu} مکمل پڑھ لیا۔"
                    else -> "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                }
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = summaryText,
                    localeTag = "ur-PK",
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
            }

            if (repeatCurrentKalmaLoop && isActive && activeWbwKalmaNumber == kNum) {
                delay(500)
            }
        } while (repeatCurrentKalmaLoop && isActive && activeWbwKalmaNumber == kNum)

        if (activeWbwKalmaNumber == kNum) {
            activeWbwKalmaNumber = null
            activeWbwWordIndex = -1
            speakingKey = null
        }
    }

    // =========================================================================
    // 4. PLAY ALL KALMAS CONTINUOUS COROUTINE IN SELECTED MUFTI / QARI VOICE
    // =========================================================================
    LaunchedEffect(isPlayAllActive, selectedVoiceProfile, playbackSpeedMultiplier) {
        if (!isPlayAllActive) return@LaunchedEffect
        val listToPlay = if (selectedKalmaFilter == 0) {
            SixKalmasDataset.allKalmas
        } else {
            SixKalmasDataset.allKalmas.filter { it.number == selectedKalmaFilter }
        }
        for (kalma in listToPlay) {
            if (!isActive || !isPlayAllActive) break
            activeFullReciteKalmaNumber = kalma.number
            val targetIdx = listToPlay.indexOfFirst { it.number == kalma.number }
            if (targetIdx >= 0) {
                runCatching { listState.animateScrollToItem(targetIdx) }
            }

            // Announce Kalma title in Mufti voice if Mufti is selected
            if (selectedVoiceProfile.explainInDetailUrdu) {
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = kalma.titleUrdu,
                    localeTag = "ur-PK",
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
                delay(65)
            }

            // Recite each word of the Kalma with the selected Mufti / Qari's distinct voice
            val wordsToRead = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases
            for (idx in wordsToRead.indices) {
                if (!isActive || !isPlayAllActive) break
                activeWbwWordIndex = idx
                speakingKey = "phrase_${kalma.number}_$idx"
                val item = wordsToRead[idx]
                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                    arabicWord = item.arabic,
                    playbackSpeed = effectiveWordSpeed,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                    ttsEngine = ttsEngine,
                    forceMaleMufti = true
                )

                // If Mufti profile is selected or Urdu Meaning is enabled, speak Mufti explanation
                if ((wbwWithUrduMeaning || selectedVoiceProfile.explainInDetailUrdu) && item.urdu.isNotBlank()) {
                    delay(55)
                    val spokenWord = when (selectedVoiceProfile.id) {
                        "mufti_wbw_tafheem", "mufti_taqi_usmani", "mufti_muneeb_rehman" ->
                            if (item.muftiNoteUrdu.isNotBlank()) "${item.urdu}۔ ${item.muftiNoteUrdu}" else item.urdu
                        else -> item.urdu
                    }
                    QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                        ttsEngine = ttsEngine,
                        text = spokenWord,
                        localeTag = "ur-PK",
                        rate = effectiveUrduRate,
                        pitch = selectedVoiceProfile.urduTtsPitch,
                        forceMaleMufti = true
                    )
                }
                delay(if (selectedVoiceProfile.id == "minshawi_kids" || selectedVoiceProfile.id == "mufti_kids_ustad") 900 else 35)
            }
            if (!isActive || !isPlayAllActive) break

            if (wbwWithUrduMeaning || selectedVoiceProfile.speakFullAyahSummaryAtEnd) {
                delay(110)
                speakingKey = "ur_${kalma.number}"
                val fullUrdu = if (kalma.muftiTafheemUrdu.isNotBlank()) {
                    "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                } else {
                    "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                }
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = fullUrdu,
                    localeTag = "ur-PK",
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
            }
            delay(300)
        }
        isPlayAllActive = false
        activeFullReciteKalmaNumber = null
        activeQariAyahKalmaNumber = null
        activeWbwKalmaNumber = null
        activeWbwWordIndex = -1
        speakingKey = null
    }

    fun speakSingleItem(text: String, localeTag: String, key: String, @Suppress("UNUSED_PARAMETER") kalmaNumberForUrduAudio: Int? = null) {
        val wasAlreadySpeakingThis = (speakingKey == key)
        stopAllKalmaAudio()
        if (wasAlreadySpeakingThis) return

        speakingKey = key
        singleAudioJob = scope.launch {
            val isAr = localeTag.startsWith("ar")
            if (isAr) {
                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                    arabicWord = text,
                    playbackSpeed = effectiveWordSpeed,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                    ttsEngine = ttsEngine,
                    forceMaleMufti = true
                )
            } else {
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = text,
                    localeTag = localeTag,
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
            }
            if (speakingKey == key) {
                speakingKey = null
            }
        }
    }

    fun toggleFullKalmaRecitation(kalma: IslamicKalma) {
        val wasPlayingThis = (activeFullReciteKalmaNumber == kalma.number || speakingKey == "ar_${kalma.number}")
        stopAllKalmaAudio()
        if (!wasPlayingThis) {
            activeWbwWordIndex = 0
            activeFullReciteKalmaNumber = kalma.number
        }
    }

    fun toggleQariQuranicAudio(kalma: IslamicKalma) {
        val wasPlayingQari = (activeQariAyahKalmaNumber == kalma.number || speakingKey == "qari_ayah_${kalma.number}")
        stopAllKalmaAudio()
        if (!wasPlayingQari) {
            activeWbwWordIndex = 0
            activeQariAyahKalmaNumber = kalma.number
        }
    }

    fun speakFullKalmaWithMuftiRecitation(kalma: IslamicKalma) {
        val key = "mufti_full_${kalma.number}"
        val wasAlreadySpeaking = (speakingKey == key)
        stopAllKalmaAudio()
        if (wasAlreadySpeaking) return

        speakingKey = key
        singleAudioJob = scope.launch {
            // 1. Recite full Kalma Arabic words in the selected Mufti / Qari's voice with live word highlighting
            val wordsToRead = if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases
            for (idx in wordsToRead.indices) {
                if (!isActive || speakingKey != key) break
                activeWbwWordIndex = idx
                val item = wordsToRead[idx]
                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                    arabicWord = item.arabic,
                    playbackSpeed = effectiveWordSpeed,
                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                    ttsEngine = ttsEngine,
                    forceMaleMufti = true
                )
                if (selectedVoiceProfile.explainInDetailUrdu && item.urdu.isNotBlank()) {
                    delay(50)
                    QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                        ttsEngine = ttsEngine,
                        text = item.urdu,
                        localeTag = "ur-PK",
                        rate = effectiveUrduRate,
                        pitch = selectedVoiceProfile.urduTtsPitch,
                        forceMaleMufti = true
                    )
                }
                delay(if (selectedVoiceProfile.id == "minshawi_kids" || selectedVoiceProfile.id == "mufti_kids_ustad") 800 else 35)
            }
            // 2. Speak Full Urdu Translation + Mufti Tafheem
            if (isActive && speakingKey == key) {
                delay(110)
                val fullTafheem = if (kalma.muftiTafheemUrdu.isNotBlank()) {
                    "${kalma.titleUrdu} کا بامحاورہ ترجمہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                } else {
                    "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                }
                QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                    ttsEngine = ttsEngine,
                    text = fullTafheem,
                    localeTag = "ur-PK",
                    rate = effectiveUrduRate,
                    pitch = selectedVoiceProfile.urduTtsPitch,
                    forceMaleMufti = true
                )
            }
            if (speakingKey == key) {
                speakingKey = null
                activeWbwWordIndex = -1
            }
        }
    }

    val displayedKalmas = remember(selectedKalmaFilter) {
        if (selectedKalmaFilter == 0) {
            SixKalmasDataset.allKalmas
        } else {
            SixKalmasDataset.allKalmas.filter { it.number == selectedKalmaFilter }
        }
    }

    val activePlayingKalmaObj = remember(activeFullReciteKalmaNumber, activeQariAyahKalmaNumber, activeWbwKalmaNumber, displayedKalmas) {
        val activeNum = activeFullReciteKalmaNumber ?: activeQariAyahKalmaNumber ?: activeWbwKalmaNumber
        SixKalmasDataset.allKalmas.firstOrNull { it.number == activeNum }
            ?: displayedKalmas.firstOrNull()
            ?: SixKalmasDataset.allKalmas.first()
    }

    Dialog(
        onDismissRequest = {
            stopAllKalmaAudio()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("six_kalmas_studio_dialog"),
            shape = RoundedCornerShape(0.dp),
            color = KalmaCreamBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // =========================================================================
                // 1. ROYAL EMERALD & GOLD HEADER BANNER + FULL KALMA PLAYER & VOICE PICKER
                // =========================================================================
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    KalmaEmeraldDeep,
                                    KalmaEmeraldMid,
                                    Color(0xFF073B26)
                                )
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Close Button
                            Surface(
                                onClick = {
                                    stopAllKalmaAudio()
                                    onDismiss()
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, KalmaGoldBright.copy(alpha = 0.65f)),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close",
                                        tint = Color(0xFFFFF8DC),
                                        modifier = Modifier.size(13.5.dp)
                                    )
                                }
                            }

                            // Play All 8 Kalmas Continuous Button
                            Surface(
                                onClick = {
                                    if (isPlayAllActive) {
                                        stopAllKalmaAudio()
                                    } else {
                                        stopAllKalmaAudio()
                                        isPlayAllActive = true
                                    }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isPlayAllActive) Color(0xFFD97706) else KalmaGoldBright.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, KalmaGoldBright),
                                modifier = Modifier.height(25.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayAllActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = "Play All Kalmas",
                                        tint = if (isPlayAllActive) Color.White else KalmaGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (isPlayAllActive) "روکیں" else "تمام کلمے سنیں",
                                        style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                        color = if (isPlayAllActive) Color.White else KalmaGoldBright,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Mufti & Qari Voice Selector Pill (All 24 App Reciters & Mufti Voices)
                            Surface(
                                onClick = { showMuftiQariPicker = !showMuftiQariPicker },
                                shape = RoundedCornerShape(7.dp),
                                color = if (showMuftiQariPicker) KalmaGoldBright else Color(0xFF059669),
                                border = BorderStroke(0.8.dp, KalmaGoldBright),
                                modifier = Modifier.height(25.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = "Select Mufti or Qari Voice",
                                        tint = if (showMuftiQariPicker) KalmaEmeraldDeep else KalmaGoldBright,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                    Text(
                                        text = selectedVoiceProfile.shortBadgeUrdu,
                                        style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                        color = if (showMuftiQariPicker) KalmaEmeraldDeep else Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Icon(
                                        imageVector = if (showMuftiQariPicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null,
                                        tint = if (showMuftiQariPicker) KalmaEmeraldDeep else KalmaGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }

                            // Unclipped Right Title
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "چھے کلمے و ایمان • ایپ قاری آڈیو",
                                    style = kalmaUrduCompactStyle(12.5f, FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }

                        // Dedicated Top Master Recitation Deck: Read Full Current Kalma + App Qari Ayah Audio + WBW + Speed + Loop
                        val isRecitingCurrentFull = activeFullReciteKalmaNumber == activePlayingKalmaObj.number
                        val isRecitingCurrentQariAyah = activeQariAyahKalmaNumber == activePlayingKalmaObj.number
                        val isRecitingCurrentWbw = activeWbwKalmaNumber == activePlayingKalmaObj.number
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Master "Read Full Kalma" Button (پورا کلمہ تلاوت کریں)
                            Surface(
                                onClick = { toggleFullKalmaRecitation(activePlayingKalmaObj) },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isRecitingCurrentFull) Color(0xFFD97706) else KalmaGoldBright,
                                border = BorderStroke(0.9.dp, Color.White),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecitingCurrentFull) Icons.Filled.Stop else Icons.Filled.PlayCircleFilled,
                                        contentDescription = "Read Full Kalma",
                                        tint = if (isRecitingCurrentFull) Color.White else KalmaEmeraldDeep,
                                        modifier = Modifier.size(12.5.dp)
                                    )
                                    Text(
                                        text = if (isRecitingCurrentFull) {
                                            "⏹ روکیں (${activePlayingKalmaObj.badgeUrdu})"
                                        } else {
                                            "▶️ پورا ${activePlayingKalmaObj.badgeUrdu} سنیں (${selectedVoiceProfile.shortBadgeUrdu})"
                                        },
                                        style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                        color = if (isRecitingCurrentFull) Color.White else KalmaEmeraldDeep,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 2. App Qari Quranic Ayah Stream Button (🕌 قاری قرآنی آڈیو)
                            Surface(
                                onClick = { toggleQariQuranicAudio(activePlayingKalmaObj) },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isRecitingCurrentQariAyah) Color(0xFFD97706) else Color(0xFF1E3A8A),
                                border = BorderStroke(0.8.dp, KalmaGoldBright),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecitingCurrentQariAyah) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                                        contentDescription = "App Qari Quranic Audio",
                                        tint = KalmaGoldBright,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                    Text(
                                        text = if (isRecitingCurrentQariAyah) "⏹ قاری آڈیو روکیں" else "🕌 قاری قرآنی آڈیو (${selectedVoiceProfile.shortBadgeUrdu})",
                                        style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 3. Word-by-Word Button for Current Kalma
                            Surface(
                                onClick = {
                                    val wasWbw = (activeWbwKalmaNumber == activePlayingKalmaObj.number)
                                    stopAllKalmaAudio()
                                    if (!wasWbw) {
                                        activeWbwWordIndex = 0
                                        activeWbwKalmaNumber = activePlayingKalmaObj.number
                                    }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isRecitingCurrentWbw) Color(0xFFD97706) else Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, KalmaGoldBright.copy(alpha = 0.7f)),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecitingCurrentWbw) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = KalmaGoldBright,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                    Text(
                                        text = if (isRecitingCurrentWbw) "⏹ لفظی روکیں" else "لفظ بہ لفظ سنیں",
                                        style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 4. Repeat / Loop Toggle (مسلسل دہرائی)
                            Surface(
                                onClick = { repeatCurrentKalmaLoop = !repeatCurrentKalmaLoop },
                                shape = RoundedCornerShape(7.dp),
                                color = if (repeatCurrentKalmaLoop) Color(0xFF059669) else Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (repeatCurrentKalmaLoop) KalmaGoldBright else Color.White.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Repeat,
                                        contentDescription = "Loop Kalma",
                                        tint = if (repeatCurrentKalmaLoop) KalmaGoldBright else Color.White,
                                        modifier = Modifier.size(11.5.dp)
                                    )
                                    Text(
                                        text = if (repeatCurrentKalmaLoop) "✓ دہرائی آن" else "دہرائی",
                                        style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 5. Playback Speed Cycle Pill (رفتار)
                            Surface(
                                onClick = {
                                    playbackSpeedMultiplier = when {
                                        playbackSpeedMultiplier < 0.88f -> 1.0f
                                        playbackSpeedMultiplier < 1.08f -> 1.15f
                                        else -> 0.82f
                                    }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 7.dp)
                                ) {
                                    val speedLabel = when {
                                        playbackSpeedMultiplier < 0.88f -> "رفتار: آہستہ (0.8x)"
                                        playbackSpeedMultiplier > 1.08f -> "رفتار: تیز (1.15x)"
                                        else -> "رفتار: نارمل (1x)"
                                    }
                                    Text(
                                        text = speedLabel,
                                        style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                        color = KalmaGoldBright,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // =========================================================================
                // 1B. SEPARATED WORD-BY-WORD vs FULL RECITATION QARI SELECTOR PANEL
                // =========================================================================
                AnimatedVisibility(visible = showMuftiQariPicker) {
                    var kalmaReciterFilter by remember { mutableIntStateOf(0) }

                    Surface(
                        color = Color(0xFF063B27),
                        border = BorderStroke(1.dp, KalmaGoldRich),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedVoiceProfile.roleDescriptionUrdu,
                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Normal),
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "🎙️ لفظ بہ لفظ اور مکمل تلاوت قراء الگ الگ:",
                                    style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                    color = KalmaGoldBright,
                                    maxLines = 1,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { kalmaReciterFilter = 2 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (kalmaReciterFilter == 2) Color(0xFF0E7490) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (kalmaReciterFilter == 2) KalmaGoldBright else Color(0xFF38BDF8).copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "📖 مکمل تلاوت قراء (${JuzDataset.toArabicNumerals(WBW_FULL_AYAH_SURAH_VOICES.size)})",
                                            style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (kalmaReciterFilter == 2) KalmaGoldBright else Color(0xFFBAE6FD),
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { kalmaReciterFilter = 1 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (kalmaReciterFilter == 1) Color(0xFF047857) else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (kalmaReciterFilter == 1) KalmaGoldBright else KalmaGoldRich.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "🔤 لفظ بہ لفظ قراء (${JuzDataset.toArabicNumerals(WBW_WORD_BY_WORD_VOICES.size)})",
                                            style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (kalmaReciterFilter == 1) KalmaGoldBright else Color(0xFFA7F3D0),
                                            maxLines = 1,
                                            softWrap = false,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { kalmaReciterFilter = 0 },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (kalmaReciterFilter == 0) KalmaGoldBright else Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (kalmaReciterFilter == 0) Color.White else KalmaGoldRich.copy(alpha = 0.55f)
                                    ),
                                    modifier = Modifier
                                        .weight(0.7f)
                                        .height(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = "سب (${JuzDataset.toArabicNumerals(WBW_MUFTI_AND_QARI_VOICES.size)})",
                                            style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = if (kalmaReciterFilter == 0) KalmaEmeraldDeep else Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (kalmaReciterFilter == 0 || kalmaReciterFilter == 1) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF042B1C),
                                        border = BorderStroke(0.9.dp, Color(0xFF10B981).copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Text(
                                                text = "🔤 حصہ اول: لفظ بہ لفظ تلاوت و تفہیم کرنے والے قراء (${JuzDataset.toArabicNumerals(WBW_WORD_BY_WORD_VOICES.size)})",
                                                style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                                color = Color(0xFF6EE7B7),
                                                maxLines = 1,
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                            WBW_WORD_BY_WORD_VOICES.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    pair.forEach { profile ->
                                                        val isSelected = profile.id == selectedVoiceProfile.id
                                                        Surface(
                                                            onClick = {
                                                                stopAllKalmaAudio()
                                                                selectAndSyncVoiceProfile(profile)
                                                                if (selectedTeachMode == WbwAudioTeachMode.QARI_SYNCED_VOICE) {
                                                                    selectedTeachMode = WbwAudioTeachMode.ARABIC_AND_URDU
                                                                }
                                                                showMuftiQariPicker = false
                                                                val firstKalma = displayedKalmas.firstOrNull() ?: SixKalmasDataset.allKalmas.first()
                                                                activeWbwWordIndex = 0
                                                                activeWbwKalmaNumber = firstKalma.number
                                                            },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isSelected) KalmaGoldBright else Color(0xFF064E3B).copy(alpha = 0.85f),
                                                            border = BorderStroke(
                                                                0.8.dp,
                                                                if (isSelected) Color.White else Color(0xFF34D399).copy(alpha = 0.65f)
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(27.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(horizontal = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                                                        contentDescription = null,
                                                                        tint = if (isSelected) KalmaEmeraldDeep else KalmaGoldBright,
                                                                        modifier = Modifier.size(11.dp)
                                                                    )
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (isSelected) KalmaEmeraldDeep else Color(0xFF059669)
                                                                    ) {
                                                                        Text(
                                                                            text = "لفظ بہ لفظ",
                                                                            style = kalmaUrduCompactStyle(7.5f, FontWeight.Bold),
                                                                            color = KalmaGoldBright,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                                                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                                        )
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = profile.nameUrdu,
                                                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                                    color = if (isSelected) KalmaEmeraldDeep else Color.White,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (kalmaReciterFilter == 0 || kalmaReciterFilter == 2) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF082F49),
                                        border = BorderStroke(0.9.dp, KalmaGoldRich.copy(alpha = 0.8f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 6.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Text(
                                                text = "📖 حصہ دوم: مکمل تلاوت کرنے والے قراء (${JuzDataset.toArabicNumerals(WBW_FULL_AYAH_SURAH_VOICES.size)})",
                                                style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                                color = KalmaGoldBright,
                                                maxLines = 1,
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                            WBW_FULL_AYAH_SURAH_VOICES.chunked(2).forEach { pair ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    pair.forEach { profile ->
                                                        val isSelected = profile.id == selectedVoiceProfile.id
                                                        Surface(
                                                            onClick = {
                                                                stopAllKalmaAudio()
                                                                selectAndSyncVoiceProfile(profile)
                                                                selectedTeachMode = WbwAudioTeachMode.QARI_SYNCED_VOICE
                                                                showMuftiQariPicker = false
                                                                val firstKalma = displayedKalmas.firstOrNull() ?: SixKalmasDataset.allKalmas.first()
                                                                activeWbwWordIndex = 0
                                                                activeFullReciteKalmaNumber = firstKalma.number
                                                            },
                                                            shape = RoundedCornerShape(7.dp),
                                                            color = if (isSelected) KalmaGoldBright else Color(0xFF0C4A6E).copy(alpha = 0.85f),
                                                            border = BorderStroke(
                                                                0.8.dp,
                                                                if (isSelected) Color.White else KalmaGoldRich.copy(alpha = 0.65f)
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(27.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .padding(horizontal = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.VolumeUp,
                                                                        contentDescription = null,
                                                                        tint = if (isSelected) KalmaEmeraldDeep else KalmaGoldBright,
                                                                        modifier = Modifier.size(11.dp)
                                                                    )
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (isSelected) KalmaEmeraldDeep else Color(0xFF0369A1)
                                                                    ) {
                                                                        Text(
                                                                            text = profile.recitationTypeBadgeUrdu,
                                                                            style = kalmaUrduCompactStyle(7.5f, FontWeight.Bold),
                                                                            color = KalmaGoldBright,
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 0.5.dp),
                                                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                                        )
                                                                    }
                                                                }
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = profile.nameUrdu,
                                                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                                    color = if (isSelected) KalmaEmeraldDeep else Color.White,
                                                                    maxLines = 1,
                                                                    softWrap = false,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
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
                }

                // =========================================================================
                // 2. ULTRA-COMPACT KALMA SELECTOR + WORD-BY-WORD TEACHING MODES BAR
                // =========================================================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF3EFE6))
                        .padding(horizontal = 7.dp, vertical = 3.5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Quick Kalma Filter Pills (All + 1..8)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val filterItems = remember {
                            listOf(0 to "تمام (٨)") + SixKalmasDataset.allKalmas.map { k ->
                                k.number to "${JuzDataset.toArabicNumerals(k.number)}. ${k.badgeUrdu}"
                            }
                        }
                        filterItems.forEach { (num, label) ->
                            val isSelected = selectedKalmaFilter == num
                            val isMem = num > 0 && memorizedKalmas.contains(num)
                            Surface(
                                onClick = {
                                    selectedKalmaFilter = num
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) KalmaEmeraldMid else Color.White,
                                border = BorderStroke(
                                    0.8.dp,
                                    when {
                                        isSelected -> KalmaGoldRich
                                        isMem -> Color(0xFF10B981)
                                        else -> Color(0xFFD6D3C9)
                                    }
                                ),
                                modifier = Modifier.height(22.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isMem) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = if (isSelected) KalmaGoldBright else Color(0xFF059669),
                                            modifier = Modifier.size(10.5.dp)
                                        )
                                    }
                                    Text(
                                        text = label,
                                        style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                        color = if (isSelected) Color(0xFFFFF8DC) else Color(0xFF1E293B),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Exact Same Teaching Modes as Word-by-Word Studio (WbwAudioTeachMode) + Display Controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WbwAudioTeachMode.entries.forEach { mode ->
                            val isSelectedMode = (selectedTeachMode == mode)
                            val modeLabel = when (mode) {
                                WbwAudioTeachMode.PURE_ARABIC_WBW -> "صرف عربی تلاوت (لفظ بہ لفظ)"
                                WbwAudioTeachMode.ARABIC_AND_URDU -> "عربی لفظ + اردو معنی"
                                WbwAudioTeachMode.MUFTI_WORD_TAFHEEM -> "لفظی تفہیم (عربی + تشریح)"
                                WbwAudioTeachMode.QARI_SYNCED_VOICE -> "مکمل کلمہ تلاوت"
                                WbwAudioTeachMode.KIDS_REPEAT_PAUSE -> "بچوں کی دہرائی (استاد موڈ)"
                            }
                            KalmaToggleMiniChip(
                                labelUrdu = if (isSelectedMode) "✓ $modeLabel" else modeLabel,
                                active = isSelectedMode,
                                onClick = {
                                    stopAllKalmaAudio()
                                    updateKalmaTeachMode(mode)
                                    val firstKalma = displayedKalmas.firstOrNull() ?: SixKalmasDataset.allKalmas.first()
                                    activeWbwWordIndex = 0
                                    if (mode == WbwAudioTeachMode.QARI_SYNCED_VOICE) {
                                        activeFullReciteKalmaNumber = firstKalma.number
                                    } else {
                                        activeWbwKalmaNumber = firstKalma.number
                                    }
                                }
                            )
                        }

                        Surface(
                            onClick = {
                                arabicFontSizeSp = (arabicFontSizeSp - 2f).coerceIn(18f, 36f)
                                prefs.edit().putFloat("kalma_font_size", arabicFontSizeSp).apply()
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White,
                            border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = "A-",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                arabicFontSizeSp = (arabicFontSizeSp + 2f).coerceIn(18f, 36f)
                                prefs.edit().putFloat("kalma_font_size", arabicFontSizeSp).apply()
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(0.8.dp, Color(0xFF10B981)),
                            modifier = Modifier.height(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = "A+",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = KalmaEmeraldMid
                                )
                            }
                        }

                        KalmaToggleMiniChip(
                            labelUrdu = if (showPhrases) "✓ لفظ بہ لفظ کارڈز" else "لفظ بہ لفظ کارڈز",
                            active = showPhrases,
                            onClick = {
                                showPhrases = !showPhrases
                                prefs.edit().putBoolean("kalma_phrases", showPhrases).apply()
                            }
                        )
                        KalmaToggleMiniChip(
                            labelUrdu = if (showTajweed) "✓ تجوید کلرز" else "تجوید کلرز",
                            active = showTajweed,
                            onClick = {
                                showTajweed = !showTajweed
                                prefs.edit().putBoolean("kalma_tajweed", showTajweed).apply()
                            }
                        )
                        KalmaToggleMiniChip(
                            labelUrdu = if (showEnglishAndFazilat) "✓ تشریح و فضیلت" else "تشریح و فضیلت",
                            active = showEnglishAndFazilat,
                            onClick = {
                                showEnglishAndFazilat = !showEnglishAndFazilat
                                prefs.edit().putBoolean("kalma_fazilat", showEnglishAndFazilat).apply()
                            }
                        )
                        KalmaToggleMiniChip(
                            labelUrdu = if (showTransliteration) "✓ تلفظ" else "تلفظ",
                            active = showTransliteration,
                            onClick = {
                                showTransliteration = !showTransliteration
                                prefs.edit().putBoolean("kalma_translit", showTransliteration).apply()
                            }
                        )
                    }
                }

                // Luminous Golden Divider
                HorizontalDivider(color = KalmaGoldRich.copy(alpha = 0.5f), thickness = 0.8.dp)

                // =========================================================================
                // 3. KALMAS LIST (BEAUTIFUL ROYAL CARDS WITH FULL KALMA READER & SPOTLIGHT)
                // =========================================================================
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    sixKalmasLazyItems(
                        kalmas = displayedKalmas,
                        arabicFontSizeSp = arabicFontSizeSp,
                        showTajweed = showTajweed,
                        showPhrases = showPhrases,
                        showTransliteration = showTransliteration,
                        showEnglishAndFazilat = showEnglishAndFazilat,
                        memorizedKalmas = memorizedKalmas,
                        tasbeehCounts = tasbeehCounts,
                        speakingKey = speakingKey,
                        activeWbwKalmaNumber = activeWbwKalmaNumber,
                        activeFullReciteKalmaNumber = activeFullReciteKalmaNumber,
                        activeQariAyahKalmaNumber = activeQariAyahKalmaNumber,
                        activeWbwWordIndex = activeWbwWordIndex,
                        listeningKalmaNumber = listeningKalmaNumber,
                        matchedWordsByKalma = matchedWordsByKalma,
                        recognizedTextByKalma = recognizedTextByKalma,
                        selectedMuftiBadge = selectedVoiceProfile.shortBadgeUrdu,
                        onSpeakArabic = { kalma ->
                            toggleFullKalmaRecitation(kalma)
                        },
                        onSpeakQariQuranicAudio = { kalma ->
                            toggleQariQuranicAudio(kalma)
                        },
                        onSpeakUrdu = { kalma ->
                            val fullUr = if (kalma.muftiTafheemUrdu.isNotBlank()) {
                                "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}۔ ${kalma.muftiTafheemUrdu}"
                            } else {
                                "${kalma.titleUrdu} کا ترجمہ: ${kalma.urduTranslation}"
                            }
                            speakSingleItem(fullUr, "ur-PK", "ur_${kalma.number}", kalma.number)
                        },
                        onSpeakFullMuftiRecitation = { kalma ->
                            speakFullKalmaWithMuftiRecitation(kalma)
                        },
                        onToggleWbwSequence = { kalma ->
                            val wasPlayingThisKalma = (activeWbwKalmaNumber == kalma.number)
                            stopAllKalmaAudio()
                            if (!wasPlayingThisKalma) {
                                activeWbwWordIndex = 0
                                activeWbwKalmaNumber = kalma.number
                            }
                        },
                        onSpeakPhrase = { kalma, idx, phrase ->
                            val key = "phrase_${kalma.number}_$idx"
                            val wasSpeakingThisPhrase = (speakingKey == key && activeWbwKalmaNumber == null && activeFullReciteKalmaNumber == null && activeQariAyahKalmaNumber == null)
                            stopAllKalmaAudio()
                            if (wasSpeakingThisPhrase) return@sixKalmasLazyItems

                            speakingKey = key
                            singleAudioJob = scope.launch {
                                QuranSingleWordAudioPlayer.playKalmaWordAudioOrFallback(
                                    arabicWord = phrase.arabic,
                                    playbackSpeed = effectiveWordSpeed,
                                    arabicPitch = selectedVoiceProfile.arabicTtsPitch,
                                    ttsEngine = ttsEngine,
                                    forceMaleMufti = true
                                )
                                if (!isActive || speakingKey != key) return@launch
                                if ((wbwWithUrduMeaning || selectedVoiceProfile.explainInDetailUrdu) && phrase.urdu.isNotBlank()) {
                                    delay(65)
                                    val spokenUr = when (selectedVoiceProfile.id) {
                                        "mufti_wbw_tafheem", "mufti_taqi_usmani", "mufti_muneeb_rehman" ->
                                            if (phrase.muftiNoteUrdu.isNotBlank()) "${phrase.urdu}۔ ${phrase.muftiNoteUrdu}" else phrase.urdu
                                        else -> phrase.urdu
                                    }
                                    QuranSingleWordAudioPlayer.speakWithTtsSuspend(
                                        ttsEngine = ttsEngine,
                                        text = spokenUr,
                                        localeTag = "ur-PK",
                                        rate = effectiveUrduRate,
                                        pitch = selectedVoiceProfile.urduTtsPitch,
                                        forceMaleMufti = true
                                    )
                                }
                                if (speakingKey == key) speakingKey = null
                            }
                        },
                        onStartMicRecognition = { kalma ->
                            triggerKalmaMic(kalma.number)
                        },
                        onToggleMemorized = { num ->
                            val next = if (memorizedKalmas.contains(num)) memorizedKalmas - num else memorizedKalmas + num
                            memorizedKalmas = next
                            prefs.edit().putStringSet("memorized_kalmas", next.map { it.toString() }.toSet()).apply()
                        },
                        onIncrementTasbeeh = { kalma ->
                            val next = (tasbeehCounts[kalma.number] ?: 0) + 1
                            tasbeehCounts[kalma.number] = next
                            prefs.edit().putInt("kalma_count_${kalma.number}", next).apply()
                        },
                        onResetTasbeeh = { kalma ->
                            tasbeehCounts[kalma.number] = 0
                            prefs.edit().putInt("kalma_count_${kalma.number}", 0).apply()
                        },
                        onCopy = { kalma -> copyKalmaToClipboard(context, kalma) },
                        onShare = { kalma -> shareKalmaText(context, kalma) }
                    )
                }

                // =========================================================================
                // 4. COMPACT ROYAL FOOTER BAR (PREV / NEXT QUICK NAV + DONE)
                // =========================================================================
                Surface(
                    color = Color(0xFFF3EFE6),
                    border = BorderStroke(0.9.dp, KalmaGoldRich.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                onClick = {
                                    stopAllKalmaAudio()
                                    selectedKalmaFilter = when {
                                        selectedKalmaFilter <= 1 -> 0
                                        else -> selectedKalmaFilter - 1
                                    }
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White,
                                border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = if (selectedKalmaFilter == 0) "تمام ٨ کلمے" else "◀ پچھلا",
                                        style = kalmaUrduCompactStyle(11f, FontWeight.Bold),
                                        color = KalmaEmeraldMid
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    stopAllKalmaAudio()
                                    selectedKalmaFilter = if (selectedKalmaFilter >= 8) 0 else selectedKalmaFilter + 1
                                    scope.launch { listState.animateScrollToItem(0) }
                                },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.White,
                                border = BorderStroke(0.8.dp, KalmaGoldRich.copy(alpha = 0.7f)),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = if (selectedKalmaFilter == 8) "تمام دکھائیں" else "اگلا کلمہ ▶",
                                        style = kalmaUrduCompactStyle(11f, FontWeight.Bold),
                                        color = KalmaEmeraldMid
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                stopAllKalmaAudio()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = KalmaEmeraldMid,
                            border = BorderStroke(0.9.dp, KalmaGoldRich),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = "بند کریں • Done",
                                    style = kalmaUrduCompactStyle(11.5f, FontWeight.Bold),
                                    color = Color(0xFFFFF8DC),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.sixKalmasLazyItems(
    kalmas: List<IslamicKalma>,
    arabicFontSizeSp: Float,
    showTajweed: Boolean,
    showPhrases: Boolean,
    showTransliteration: Boolean,
    showEnglishAndFazilat: Boolean = true,
    memorizedKalmas: Set<Int>,
    tasbeehCounts: Map<Int, Int>,
    speakingKey: String?,
    activeWbwKalmaNumber: Int? = null,
    activeFullReciteKalmaNumber: Int? = null,
    activeQariAyahKalmaNumber: Int? = null,
    activeWbwWordIndex: Int = -1,
    listeningKalmaNumber: Int? = null,
    matchedWordsByKalma: Map<Int, Set<Int>> = emptyMap(),
    recognizedTextByKalma: Map<Int, String> = emptyMap(),
    selectedMuftiBadge: String = "لفظی تفہیم",
    onSpeakArabic: (IslamicKalma) -> Unit,
    onSpeakQariQuranicAudio: (IslamicKalma) -> Unit = { onSpeakArabic(it) },
    onSpeakUrdu: (IslamicKalma) -> Unit,
    onSpeakFullMuftiRecitation: (IslamicKalma) -> Unit = { onSpeakUrdu(it) },
    onToggleWbwSequence: (IslamicKalma) -> Unit = { onSpeakArabic(it) },
    onSpeakPhrase: (IslamicKalma, Int, KalmaPhrase) -> Unit = { _, _, _ -> },
    onStartMicRecognition: (IslamicKalma) -> Unit = {},
    onToggleMemorized: (Int) -> Unit,
    onIncrementTasbeeh: (IslamicKalma) -> Unit,
    onResetTasbeeh: (IslamicKalma) -> Unit,
    onCopy: (IslamicKalma) -> Unit,
    onShare: (IslamicKalma) -> Unit
) {
    items(kalmas, key = { "kalma_card_${it.number}" }) { kalma ->
        val isMemorized = memorizedKalmas.contains(kalma.number)
        val count = tasbeehCounts[kalma.number] ?: 0
        val isSpeakingAr = speakingKey == "ar_${kalma.number}" || activeFullReciteKalmaNumber == kalma.number
        val isSpeakingQariAyah = speakingKey == "qari_ayah_${kalma.number}" || activeQariAyahKalmaNumber == kalma.number
        val isSpeakingUr = speakingKey == "ur_${kalma.number}"
        val isSpeakingFullMufti = speakingKey == "mufti_full_${kalma.number}"
        val isPlayingWbw = activeWbwKalmaNumber == kalma.number
        val isAnySequenceOnThisCard = isPlayingWbw || activeFullReciteKalmaNumber == kalma.number || isSpeakingQariAyah || isSpeakingFullMufti
        val isListeningMic = listeningKalmaNumber == kalma.number
        val matchedSet = matchedWordsByKalma[kalma.number] ?: emptySet()
        val spokenText = recognizedTextByKalma[kalma.number].orEmpty()

        SixKalmaInteractiveCard(
            kalma = kalma,
            arabicFontSizeSp = arabicFontSizeSp,
            showTajweed = showTajweed,
            showPhrases = showPhrases,
            showTransliteration = showTransliteration,
            showEnglishAndFazilat = showEnglishAndFazilat,
            isMemorized = isMemorized,
            tasbeehCount = count,
            isSpeakingArabic = isSpeakingAr,
            isSpeakingQariAyah = isSpeakingQariAyah,
            isSpeakingUrdu = isSpeakingUr,
            isSpeakingFullMufti = isSpeakingFullMufti,
            isPlayingWbwSequence = isPlayingWbw,
            activeWbwWordIndex = if (isAnySequenceOnThisCard) activeWbwWordIndex else -1,
            isListeningMic = isListeningMic,
            matchedWordIndices = matchedSet,
            recognizedTranscript = spokenText,
            selectedMuftiBadge = selectedMuftiBadge,
            activeSpeakingKey = speakingKey,
            onSpeakArabic = { onSpeakArabic(kalma) },
            onSpeakQariQuranicAudio = { onSpeakQariQuranicAudio(kalma) },
            onSpeakUrdu = { onSpeakUrdu(kalma) },
            onSpeakFullMuftiRecitation = { onSpeakFullMuftiRecitation(kalma) },
            onToggleWbwSequence = { onToggleWbwSequence(kalma) },
            onSpeakPhrase = { idx, phrase -> onSpeakPhrase(kalma, idx, phrase) },
            onStartMicRecognition = { onStartMicRecognition(kalma) },
            onToggleMemorized = { onToggleMemorized(kalma.number) },
            onIncrementTasbeeh = { onIncrementTasbeeh(kalma) },
            onResetTasbeeh = { onResetTasbeeh(kalma) },
            onCopy = { onCopy(kalma) },
            onShare = { onShare(kalma) }
        )
    }
}

@Composable
fun SixKalmaInteractiveCard(
    kalma: IslamicKalma,
    arabicFontSizeSp: Float = 24f,
    showTajweed: Boolean = true,
    showPhrases: Boolean = true,
    showTransliteration: Boolean = false,
    showEnglishAndFazilat: Boolean = true,
    isMemorized: Boolean = false,
    tasbeehCount: Int = 0,
    isSpeakingArabic: Boolean = false,
    isSpeakingQariAyah: Boolean = false,
    isSpeakingUrdu: Boolean = false,
    isSpeakingFullMufti: Boolean = false,
    isPlayingWbwSequence: Boolean = false,
    activeWbwWordIndex: Int = -1,
    isListeningMic: Boolean = false,
    matchedWordIndices: Set<Int> = emptySet(),
    recognizedTranscript: String = "",
    selectedMuftiBadge: String = "لفظی تفہیم",
    activeSpeakingKey: String? = null,
    onSpeakArabic: () -> Unit,
    onSpeakQariQuranicAudio: () -> Unit = onSpeakArabic,
    onSpeakUrdu: () -> Unit,
    onSpeakFullMuftiRecitation: () -> Unit = onSpeakUrdu,
    onToggleWbwSequence: () -> Unit = onSpeakArabic,
    onSpeakPhrase: (Int, KalmaPhrase) -> Unit = { _, _ -> },
    onStartMicRecognition: (() -> Unit)? = null,
    onToggleMemorized: () -> Unit,
    onIncrementTasbeeh: () -> Unit,
    onResetTasbeeh: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val wordBreakdownList = remember(kalma) {
        if (kalma.words.isNotEmpty()) kalma.words else kalma.phrases
    }

    var focusedWordIdx by remember(kalma.number) { mutableIntStateOf(0) }
    val wbwRowState = rememberLazyListState()

    // Sync focused word index & auto-scroll horizontal word strip during sequential WBW or Full Kalma playback
    LaunchedEffect(activeWbwWordIndex, activeSpeakingKey) {
        if (activeWbwWordIndex in wordBreakdownList.indices) {
            focusedWordIdx = activeWbwWordIndex
            runCatching { wbwRowState.animateScrollToItem(activeWbwWordIndex) }
        } else if (activeSpeakingKey != null && activeSpeakingKey.startsWith("phrase_${kalma.number}_")) {
            val parsedIdx = activeSpeakingKey.substringAfterLast("_").toIntOrNull()
            if (parsedIdx != null && parsedIdx in wordBreakdownList.indices) {
                focusedWordIdx = parsedIdx
                runCatching { wbwRowState.animateScrollToItem(parsedIdx) }
            }
        }
    }

    // Build Annotated Arabic Text with live Gold Word Highlighting at the EXACT Nth word occurrence!
    val annotatedArabic = remember(kalma.arabicText, showTajweed, activeWbwWordIndex, wordBreakdownList) {
        val base = TajweedHighlighter.highlight(
            text = kalma.arabicText,
            enabled = showTajweed,
            defaultTextColor = Color(0xFF071F14)
        )
        val activePhrase = wordBreakdownList.getOrNull(activeWbwWordIndex)
        if (activePhrase == null || activeWbwWordIndex < 0) {
            base
        } else {
            val tokenMatches = Regex("\\S+").findAll(kalma.arabicText).toList()
            val nthRange = tokenMatches.getOrNull(activeWbwWordIndex)?.range
            val targetWord = activePhrase.arabic.trim()
            val fallbackStart = kalma.arabicText.indexOf(targetWord)
            val highlightStart = nthRange?.first ?: fallbackStart
            val highlightEndExclusive = if (nthRange != null) {
                (nthRange.last + 1).coerceAtMost(base.length)
            } else if (fallbackStart >= 0) {
                (fallbackStart + targetWord.length).coerceAtMost(base.length)
            } else {
                -1
            }
            if (highlightStart >= 0 && highlightEndExclusive > highlightStart) {
                buildAnnotatedString {
                    append(base)
                    addStyle(
                        SpanStyle(
                            background = Color(0xFFFDE68A),
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.Bold
                        ),
                        start = highlightStart,
                        end = highlightEndExclusive
                    )
                }
            } else {
                base
            }
        }
    }

    val isAnyAudioActive = isPlayingWbwSequence || isSpeakingArabic || isSpeakingQariAyah || isSpeakingUrdu || isSpeakingFullMufti
    val cardBorderColor by animateColorAsState(
        targetValue = when {
            isAnyAudioActive -> Color(0xFFD97706)
            isListeningMic -> Color(0xFFDC2626)
            isMemorized -> Color(0xFF059669)
            else -> KalmaGoldRich.copy(alpha = 0.85f)
        },
        label = "kalmaCardBorder"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (isAnyAudioActive || isMemorized) 1.6.dp else 1.2.dp,
            color = cardBorderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("kalma_card_${kalma.number}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // =========================================================================
            // 1. ROYAL ISLAMIC HEADER RIBBON (CLEAN TWO-ROW ARCHITECTURE, ZERO VERTICAL SQUEEZING)
            // =========================================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                KalmaEmeraldDeep,
                                KalmaEmeraldMid,
                                Color(0xFF084C33)
                            )
                        )
                    )
                    .border(1.1.dp, KalmaGoldRich.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Top Row: Number Medallion + English Title + Memorized Pill (Left) | Urdu Title (Right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = KalmaGoldBright.copy(alpha = 0.20f),
                                border = BorderStroke(1.2.dp, KalmaGoldBright),
                                modifier = Modifier.size(27.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = JuzDataset.toArabicNumerals(kalma.number),
                                        style = kalmaUrduCompactStyle(13.5f, FontWeight.Bold),
                                        color = KalmaGoldBright
                                    )
                                }
                            }

                            Text(
                                text = kalma.titleEnglish.substringBefore(" ("),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )

                            Surface(
                                onClick = onToggleMemorized,
                                shape = RoundedCornerShape(6.dp),
                                color = if (isMemorized) Color(0xFFFEF3C7) else Color.White.copy(alpha = 0.15f),
                                border = BorderStroke(
                                    0.7.dp,
                                    if (isMemorized) KalmaGoldBright else Color.White.copy(alpha = 0.4f)
                                )
                            ) {
                                Text(
                                    text = if (isMemorized) "✓ حفظ شدہ" else "حفظ کریں",
                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                    color = if (isMemorized) Color(0xFF92400E) else KalmaGoldBright,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = kalma.titleUrdu,
                            style = kalmaUrduCompactStyle(16f, FontWeight.Bold),
                            color = KalmaGoldBright,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Right,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }

                    // Bottom Row: Arabic Title Badge (Left) | Full Urdu Subtitle (Right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = kalma.titleArabic,
                            style = TextStyle(
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                color = KalmaGoldBright,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            maxLines = 1,
                            softWrap = false
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = kalma.subtitleUrdu,
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Normal),
                            color = Color(0xFFA7F3D0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.weight(1f),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }
            }

            // =========================================================================
            // 2. ILLUMINATED RASM UTHMANI FULL KALMA CALLIGRAPHY BOX + LIVE WORD PROGRESS
            // =========================================================================
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Surface(
                    onClick = onSpeakArabic,
                    shape = RoundedCornerShape(13.dp),
                    color = if (isSpeakingArabic || isSpeakingQariAyah || isSpeakingFullMufti || isPlayingWbwSequence) {
                        Color(0xFFFFFBEB)
                    } else {
                        KalmaParchment
                    },
                    border = BorderStroke(
                        if (isSpeakingArabic || isSpeakingQariAyah || isSpeakingFullMufti || isPlayingWbwSequence) 1.5.dp else 1.2.dp,
                        if (isSpeakingArabic || isSpeakingQariAyah || isSpeakingFullMufti || isPlayingWbwSequence) {
                            Color(0xFFD97706)
                        } else {
                            KalmaGoldRich.copy(alpha = 0.78f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = annotatedArabic,
                            style = TextStyle(
                                fontFamily = UthmanicHafsFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = arabicFontSizeSp.sp,
                                lineHeight = (arabicFontSizeSp * 1.48f).sp,
                                textAlign = TextAlign.Center,
                                textDirection = TextDirection.Rtl,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Live Progress Indicator when Reciting Full Kalma, App Qari Ayah, or WBW Sequence
                        if ((isSpeakingArabic || isSpeakingQariAyah || isPlayingWbwSequence || isSpeakingFullMufti) &&
                            wordBreakdownList.isNotEmpty() &&
                            activeWbwWordIndex in wordBreakdownList.indices
                        ) {
                            val progressFrac = ((activeWbwWordIndex + 1).toFloat() / wordBreakdownList.size.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progressFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = Color(0xFFD97706),
                                trackColor = Color(0xFFFDE68A)
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // 2B. UNIFIED 4-BUTTON RECITATION DECK (Exact Same System as Word-by-Word Studio!)
            // =========================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Word-by-Word Sequential Audio (لفظ بہ لفظ سنیں - Primary WBW Studio Mode)
                Surface(
                    onClick = onToggleWbwSequence,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPlayingWbwSequence) Color(0xFFD97706) else KalmaEmeraldMid,
                    border = BorderStroke(0.9.dp, KalmaGoldBright),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlayingWbwSequence) Icons.Filled.Stop else Icons.Filled.PlayCircleFilled,
                            contentDescription = "Word by Word Audio",
                            tint = KalmaGoldBright,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = if (isPlayingWbwSequence) "⏹ لفظی آڈیو روکیں" else "🔊 لفظ بہ لفظ سنیں ($selectedMuftiBadge)",
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 2. Full Kalma Recitation Button (پورا کلمہ سنیں)
                Surface(
                    onClick = onSpeakArabic,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSpeakingArabic) Color(0xFFD97706) else KalmaEmeraldDeep,
                    border = BorderStroke(1.dp, KalmaGoldBright),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeakingArabic) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Read Full Kalma",
                            tint = KalmaGoldBright,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = if (isSpeakingArabic) {
                                "⏹ مکمل تلاوت روکیں"
                            } else {
                                "▶️ پورا کلمہ سنیں"
                            },
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 3. Mufti Complete Recitation (Arabic + Urdu + Tafheem)
                Surface(
                    onClick = onSpeakFullMuftiRecitation,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSpeakingFullMufti) Color(0xFFD97706) else Color(0xFF0369A1),
                    border = BorderStroke(0.9.dp, Color(0xFF7DD3FC)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeakingFullMufti) Icons.Filled.Stop else Icons.Filled.RecordVoiceOver,
                            contentDescription = "Mufti Full Recitation",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isSpeakingFullMufti) "⏹ روکیں" else "🎙️ مکمل تلاوت مع ترجمہ و تشریح",
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 4. App Qari Quranic Ayah Audio Button (🕌 قاری قرآنی آیات)
                Surface(
                    onClick = onSpeakQariQuranicAudio,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSpeakingQariAyah) Color(0xFFD97706) else Color(0xFF1E3A8A),
                    border = BorderStroke(0.9.dp, KalmaGoldBright),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSpeakingQariAyah) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                            contentDescription = "App Qari Quranic Audio",
                            tint = KalmaGoldBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isSpeakingQariAyah) {
                                "⏹ قاری آڈیو روکیں"
                            } else {
                                "🕌 قرآنی آیات ($selectedMuftiBadge)"
                            },
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 5. Mic Recognition Button (خود سنائیں)
                if (onStartMicRecognition != null) {
                    Surface(
                        onClick = onStartMicRecognition,
                        shape = RoundedCornerShape(8.dp),
                        color = if (isListeningMic) Color(0xFFDC2626) else Color(0xFF047857),
                        border = BorderStroke(0.8.dp, KalmaGoldBright),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isListeningMic) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = "Recite Kalma Mic",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isListeningMic) "سن رہا ہے..." else "🎤 خود سنائیں",
                                style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // 3. WORD-BY-WORD STUDIO SYSTEM: SPOTLIGHT CARD + 2-COLUMN RTL INTERACTIVE GRID
            // (Identical to WordByWordAudioStudioDialog!)
            // =========================================================================
            AnimatedVisibility(visible = showPhrases && wordBreakdownList.isNotEmpty()) {
                val safeFocusedIdx = focusedWordIdx.coerceIn(0, (wordBreakdownList.size - 1).coerceAtLeast(0))
                val spotlightPhrase = wordBreakdownList.getOrNull(safeFocusedIdx)
                val isSpotlightSpeaking = activeSpeakingKey == "phrase_${kalma.number}_$safeFocusedIdx" ||
                    ((isPlayingWbwSequence || isSpeakingArabic || isSpeakingFullMufti) && activeWbwWordIndex == safeFocusedIdx)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // A. Active Word Spotlight Card (Exact Match with Word-by-Word Studio Spotlight Card!)
                    if (spotlightPhrase != null) {
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (isSpotlightSpeaking) Color(0xFFFEF9C3) else Color(0xFFF0FDF4),
                            border = BorderStroke(
                                width = if (isSpotlightSpeaking) 1.4.dp else 1.dp,
                                color = if (isSpotlightSpeaking) Color(0xFFD97706) else Color(0xFF34D399)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Top Row of Spotlight: Word Position Badge (Left) + Quick Action Pills (Right)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = KalmaEmeraldDeep
                                    ) {
                                        Text(
                                            text = "لفظ ${JuzDataset.toArabicNumerals(safeFocusedIdx + 1)}/${JuzDataset.toArabicNumerals(wordBreakdownList.size)}",
                                            style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = KalmaGoldBright,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                val prev = (safeFocusedIdx - 1).coerceAtLeast(0)
                                                focusedWordIdx = prev
                                                wordBreakdownList.getOrNull(prev)?.let { onSpeakPhrase(prev, it) }
                                            },
                                            enabled = safeFocusedIdx > 0,
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.White,
                                            border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(
                                                    text = "◀ پچھلا لفظ",
                                                    style = kalmaUrduCompactStyle(9f, FontWeight.Bold),
                                                    color = if (safeFocusedIdx > 0) KalmaEmeraldMid else Color.Gray,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { onSpeakPhrase(safeFocusedIdx, spotlightPhrase) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSpotlightSpeaking) Color(0xFFD97706) else KalmaEmeraldMid,
                                            border = BorderStroke(0.7.dp, KalmaGoldRich),
                                            modifier = Modifier.height(22.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSpotlightSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = "Speak Word",
                                                    tint = KalmaGoldBright,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = if (isSpotlightSpeaking) "روکیں" else "یہ لفظ سنیں",
                                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                val next = (safeFocusedIdx + 1).coerceAtMost(wordBreakdownList.size - 1)
                                                focusedWordIdx = next
                                                wordBreakdownList.getOrNull(next)?.let { onSpeakPhrase(next, it) }
                                            },
                                            enabled = safeFocusedIdx < wordBreakdownList.size - 1,
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.White,
                                            border = BorderStroke(0.7.dp, Color(0xFFCBD5E1)),
                                            modifier = Modifier.height(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                                Text(
                                                    text = "اگلا لفظ ▶",
                                                    style = kalmaUrduCompactStyle(9f, FontWeight.Bold),
                                                    color = if (safeFocusedIdx < wordBreakdownList.size - 1) KalmaEmeraldMid else Color.Gray,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }
                                        }
                                    }
                                }

                                // Center Spotlight Box: Large Uthmanic Word + Urdu Meaning + English + Mufti Note
                                Surface(
                                    onClick = { onSpeakPhrase(safeFocusedIdx, spotlightPhrase) },
                                    shape = RoundedCornerShape(9.dp),
                                    color = Color(0xFFFFFEF8),
                                    border = BorderStroke(0.9.dp, KalmaGoldRich.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                text = "معنی: ${spotlightPhrase.urdu} (${spotlightPhrase.english})",
                                                style = kalmaUrduCompactStyle(12.5f, FontWeight.Bold),
                                                color = Color(0xFF064E3B),
                                                textAlign = TextAlign.Right,
                                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                            )
                                            if (spotlightPhrase.muftiNoteUrdu.isNotBlank()) {
                                                Text(
                                                    text = "🎙️ نکتہ: ${spotlightPhrase.muftiNoteUrdu}",
                                                    style = kalmaUrduCompactStyle(10.5f, FontWeight.Normal),
                                                    color = Color(0xFF92400E),
                                                    textAlign = TextAlign.Right,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Surface(
                                            onClick = { onSpeakPhrase(safeFocusedIdx, spotlightPhrase) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, KalmaGoldRich)
                                        ) {
                                            Text(
                                                text = spotlightPhrase.arabic,
                                                style = TextStyle(
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 23.sp,
                                                    lineHeight = 29.sp,
                                                    color = KalmaEmeraldDeep,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    lineHeightStyle = LineHeightStyle(
                                                        alignment = LineHeightStyle.Alignment.Center,
                                                        trim = LineHeightStyle.Trim.Both
                                                    )
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // B. Section Header for 2-Column RTL Word-by-Word Interactive Grid (Matches WordByWordAudioStudioDialog!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ہر لفظ پر ٹیپ کر کے $selectedMuftiBadge کی آواز اور معنی سنیں",
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = KalmaEmeraldMid,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                        Text(
                            text = "کل الفاظ: ${JuzDataset.toArabicNumerals(wordBreakdownList.size)}",
                            style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                            color = Color(0xFF064E3B),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }

                    // C. 2-Column RTL Interactive Word-by-Word Grid (Exact Same Layout as WordByWordAudioStudioDialog!)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            wordBreakdownList.chunked(2).forEachIndexed { pairIdx, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    pair.forEachIndexed { inPairIdx, phrase ->
                                        val wordIdx = pairIdx * 2 + inPairIdx
                                        val isPhraseSpeaking = activeSpeakingKey == "phrase_${kalma.number}_$wordIdx" ||
                                            ((isPlayingWbwSequence || isSpeakingArabic || isSpeakingFullMufti) && activeWbwWordIndex == wordIdx)
                                        val isFocused = safeFocusedIdx == wordIdx
                                        val isMatched = matchedWordIndices.contains(wordIdx)

                                        Surface(
                                            onClick = {
                                                focusedWordIdx = wordIdx
                                                onSpeakPhrase(wordIdx, phrase)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isPhraseSpeaking -> Color(0xFFFFFBEB)
                                                isMatched -> Color(0xFFECFDF5)
                                                isFocused -> Color(0xFFF0FDF4)
                                                else -> Color.White
                                            },
                                            border = BorderStroke(
                                                width = if (isPhraseSpeaking || isMatched || isFocused) 1.3.dp else 0.9.dp,
                                                color = when {
                                                    isPhraseSpeaking -> Color(0xFFD97706)
                                                    isMatched -> Color(0xFF059669)
                                                    isFocused -> KalmaGoldRich
                                                    else -> Color(0xFFD1FAE5)
                                                }
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                // Top Row inside Word Card: Arabic Word Number Circle (Right in RTL) + Speaker Icon (Left in RTL)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (isPhraseSpeaking) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                                                        modifier = Modifier.size(18.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = JuzDataset.toArabicNumerals(wordIdx + 1),
                                                                style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                                color = if (isPhraseSpeaking) Color(0xFF92400E) else KalmaEmeraldMid
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = phrase.arabic,
                                                        style = TextStyle(
                                                            fontFamily = UthmanicHafsFontFamily,
                                                            fontSize = 19.sp,
                                                            lineHeight = 24.sp,
                                                            color = if (isPhraseSpeaking) Color(0xFF92400E) else Color(0xFF064E3B),
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                            lineHeightStyle = LineHeightStyle(
                                                                alignment = LineHeightStyle.Alignment.Center,
                                                                trim = LineHeightStyle.Trim.Both
                                                            )
                                                        ),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )

                                                    Icon(
                                                        imageVector = if (isPhraseSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = null,
                                                        tint = if (isPhraseSpeaking) Color(0xFFD97706) else KalmaEmeraldMid,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }

                                                // Bottom Meaning Line: Urdu + English
                                                Text(
                                                    text = if (phrase.english.isNotBlank()) "${phrase.urdu} • ${phrase.english}" else phrase.urdu,
                                                    style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                                    color = if (isPhraseSpeaking) Color(0xFF92400E) else KalmaEmeraldLight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Upgraded Live Voice Recognition & Detailed Recitation Result Card for this Kalma
                    AnimatedVisibility(visible = isListeningMic || recognizedTranscript.isNotBlank() || matchedWordIndices.isNotEmpty()) {
                        val totalCount = wordBreakdownList.size
                        val matchedCount = matchedWordIndices.size
                        val acc = if (totalCount > 0) ((matchedCount * 100) / totalCount).coerceIn(0, 100) else 0
                        val missedIndices = remember(wordBreakdownList, matchedWordIndices, recognizedTranscript) {
                            if (recognizedTranscript.isNotBlank() || matchedWordIndices.isNotEmpty()) {
                                wordBreakdownList.indices.filter { !matchedWordIndices.contains(it) }
                            } else {
                                emptyList()
                            }
                        }
                        val gradeLabel = when {
                            isListeningMic -> "🎙️ مائیک آن ہے • اب ${kalma.titleUrdu} تلاوت کریں..."
                            acc >= 90 -> "🌟 ممتاز! ماشاء اللہ بہترین ادائیگی ($acc%)"
                            acc >= 70 -> "✅ بہت خوب! عمدہ کوشش ($acc%)"
                            acc >= 40 -> "👍 اچھی کوشش • باقی الفاظ کی مشق کریں ($acc%)"
                            else -> "📖 دوبارہ مشق کریں • الفاظ پر ٹیپ کر کے سنیں ($acc%)"
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isListeningMic -> Color(0xFFFEF2F2)
                                acc >= 75 -> Color(0xFFECFDF5)
                                acc >= 40 -> Color(0xFFFFFBEB)
                                else -> Color(0xFFFFF1F2)
                            },
                            border = BorderStroke(
                                1.1.dp,
                                when {
                                    isListeningMic -> Color(0xFFEF4444)
                                    acc >= 75 -> Color(0xFF10B981)
                                    acc >= 40 -> Color(0xFFD97706)
                                    else -> Color(0xFFF43F5E)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onStartMicRecognition != null) {
                                        Surface(
                                            onClick = onStartMicRecognition,
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isListeningMic) Color(0xFFDC2626) else KalmaEmeraldMid,
                                            border = BorderStroke(0.7.dp, KalmaGoldRich),
                                            modifier = Modifier.height(22.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isListeningMic) Icons.Filled.Stop else Icons.Filled.Mic,
                                                    contentDescription = null,
                                                    tint = KalmaGoldBright,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = if (isListeningMic) "روکیں" else "دوبارہ سنائیں",
                                                    style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = gradeLabel,
                                        style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                        color = KalmaEmeraldDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!isListeningMic && (recognizedTranscript.isNotBlank() || matchedCount > 0)) {
                                    LinearProgressIndicator(
                                        progress = { (acc / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.5.dp),
                                        color = if (acc >= 75) Color(0xFF059669) else Color(0xFFD97706),
                                        trackColor = Color.White
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "درست الفاظ: ${JuzDataset.toArabicNumerals(matchedCount)}/${JuzDataset.toArabicNumerals(totalCount)} • باقی: ${JuzDataset.toArabicNumerals(missedIndices.size)}",
                                            style = kalmaUrduCompactStyle(10f, FontWeight.Bold),
                                            color = Color(0xFF065F46),
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                        if (recognizedTranscript.isNotBlank()) {
                                            Text(
                                                text = "تلاوت: $recognizedTranscript",
                                                style = TextStyle(
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 14.sp,
                                                    textDirection = TextDirection.Rtl,
                                                    color = KalmaEmeraldDeep,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }

                                    if (missedIndices.isNotEmpty()) {
                                        Text(
                                            text = "توجہ طلب الفاظ (ٹیپ کر کے تلفظ اور معنی سنیں):",
                                            style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                            color = Color(0xFF9F1239),
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.Right,
                                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            LazyRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                items(missedIndices, key = { "kalma_missed_${kalma.number}_$it" }) { idx ->
                                                    val w = wordBreakdownList.getOrNull(idx) ?: return@items
                                                    Surface(
                                                        onClick = {
                                                            focusedWordIdx = idx
                                                            onSpeakPhrase(idx, w)
                                                        },
                                                        shape = RoundedCornerShape(7.dp),
                                                        color = Color.White,
                                                        border = BorderStroke(0.8.dp, Color(0xFFF43F5E))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = "${JuzDataset.toArabicNumerals(idx + 1)}. ${w.arabic}",
                                                                style = TextStyle(
                                                                    fontFamily = UthmanicHafsFontFamily,
                                                                    fontSize = 15.sp,
                                                                    color = Color(0xFF9F1239),
                                                                    textDirection = TextDirection.Rtl,
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                                )
                                                            )
                                                            Text(
                                                                text = "(${w.urdu})",
                                                                style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                                                color = Color(0xFF475569)
                                                            )
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                                contentDescription = null,
                                                                tint = Color(0xFFE11D48),
                                                                modifier = Modifier.size(11.dp)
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
            }

            // =========================================================================
            // 4. COMPACT URDU TRANSLATION + INTERACTIVE MUFTI EASY TAFHEEM BOX
            // =========================================================================
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(0.9.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onSpeakUrdu,
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSpeakingUrdu) Color(0xFFD97706) else Color(0xFF0369A1),
                            border = BorderStroke(0.7.dp, Color(0xFF7DD3FC)),
                            modifier = Modifier.height(21.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeakingUrdu) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Speak Urdu Translation and Tafheem",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isSpeakingUrdu) "روکیں" else "ترجمہ تشریح سنیں",
                                    style = kalmaUrduCompactStyle(9f, FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Text(
                            text = "بامحاورہ اردو ترجمہ تشریح:",
                            style = kalmaUrduCompactStyle(11f, FontWeight.Bold),
                            color = KalmaEmeraldMid,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }

                    Text(
                        text = kalma.urduTranslation,
                        style = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 21.5.sp,
                            textAlign = TextAlign.Right,
                            textDirection = TextDirection.Rtl,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        ),
                        color = Color(0xFF0F172A),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (showEnglishAndFazilat && kalma.muftiTafheemUrdu.isNotBlank()) {
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.7.dp)
                        Surface(
                            onClick = onSpeakUrdu,
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFFECFDF5),
                            border = BorderStroke(0.7.dp, Color(0xFFA7F3D0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🎙️ ${kalma.muftiTafheemUrdu}",
                                style = kalmaUrduCompactStyle(12f, FontWeight.Bold),
                                color = Color(0xFF065F46),
                                textAlign = TextAlign.Right,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (showTransliteration) {
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.7.dp)
                        Text(
                            text = kalma.transliteration,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFF0369A1)
                        )
                    }

                    if (showEnglishAndFazilat) {
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.7.dp)
                        Text(
                            text = kalma.englishTranslation,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.5.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = Color(0xFF475569)
                        )
                    }
                }
            }

            // =========================================================================
            // 5. COMPACT FAZILAT & HADITH REFERENCE STRIP
            // =========================================================================
            AnimatedVisibility(visible = showEnglishAndFazilat) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(0.8.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "فضیلت: ${kalma.fadilahUrdu}",
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            ),
                            color = Color(0xFF92400E),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // =========================================================================
            // 6. BOTTOM UTILITY BAR: TASBEEH COUNTER, COPY & SHARE
            // =========================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Tasbeeh Counter Pill (+1)
                    Surface(
                        onClick = onIncrementTasbeeh,
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(0.9.dp, Color(0xFF10B981)),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = "Tasbeeh Counter",
                                tint = KalmaEmeraldMid,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "تسبیح کاؤنٹر: $tasbeehCount/${kalma.recommendedCount}",
                                style = kalmaUrduCompactStyle(10.5f, FontWeight.Bold),
                                color = KalmaEmeraldMid,
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    if (tasbeehCount > 0) {
                        Surface(
                            onClick = onResetTasbeeh,
                            shape = CircleShape,
                            color = Color(0xFFFEE2E2),
                            modifier = Modifier.size(25.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Reset Counter",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Copy Button
                    Surface(
                        onClick = onCopy,
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.height(25.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Kalma",
                                tint = Color(0xFF334155),
                                modifier = Modifier.size(11.5.dp)
                            )
                            Text(
                                text = "کاپی",
                                style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                color = Color(0xFF334155),
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }

                    // Share Button
                    Surface(
                        onClick = onShare,
                        shape = RoundedCornerShape(7.dp),
                        color = Color(0xFFF1F5F9),
                        border = BorderStroke(0.8.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.height(25.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Kalma",
                                tint = KalmaEmeraldMid,
                                modifier = Modifier.size(11.5.dp)
                            )
                            Text(
                                text = "شیئر",
                                style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                                color = KalmaEmeraldMid,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KalmaToggleMiniChip(
    labelUrdu: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (active) Color(0xFFECFDF5) else Color.White,
        border = BorderStroke(
            0.8.dp,
            if (active) Color(0xFF059669) else Color(0xFFCBD5E1)
        ),
        modifier = Modifier.height(22.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = labelUrdu,
                style = kalmaUrduCompactStyle(9.5f, FontWeight.Bold),
                color = if (active) KalmaEmeraldMid else Color(0xFF475569),
                maxLines = 1,
                softWrap = false,
                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
            )
        }
    }
}

private fun kalmaUrduCompactStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = JameelNooriNastaleeqFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.22f).sp,
    textDirection = TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

fun copyKalmaToClipboard(context: Context, kalma: IslamicKalma) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val formatted = buildString {
        appendLine("﴿ ${kalma.titleUrdu} • ${kalma.titleEnglish} ﴾")
        appendLine()
        appendLine(kalma.arabicText)
        appendLine()
        appendLine("اردو ترجمہ: ${kalma.urduTranslation}")
        if (kalma.muftiTafheemUrdu.isNotBlank()) {
            appendLine(kalma.muftiTafheemUrdu)
        }
        appendLine("English: ${kalma.englishTranslation}")
    }
    clipboard.setPrimaryClip(ClipData.newPlainText(kalma.titleUrdu, formatted))
    Toast.makeText(context, "${kalma.titleUrdu} کاپی ہو گیا", Toast.LENGTH_SHORT).show()
}

fun shareKalmaText(context: Context, kalma: IslamicKalma) {
    val formatted = buildString {
        appendLine("✨ ${kalma.titleUrdu} (${kalma.titleEnglish}) ✨")
        appendLine()
        appendLine(kalma.arabicText)
        appendLine()
        appendLine("اردو ترجمہ: ${kalma.urduTranslation}")
        if (kalma.muftiTafheemUrdu.isNotBlank()) {
            appendLine()
            appendLine(kalma.muftiTafheemUrdu)
        }
        appendLine()
        appendLine("English: ${kalma.englishTranslation}")
        appendLine()
        appendLine("فضیلت: ${kalma.fadilahUrdu}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, formatted)
    }
    context.startActivity(Intent.createChooser(intent, kalma.titleUrdu))
}
