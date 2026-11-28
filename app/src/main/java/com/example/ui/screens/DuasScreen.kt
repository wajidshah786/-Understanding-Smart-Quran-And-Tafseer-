package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AVAILABLE_RECITERS
import com.example.audio.QuranAudioPlayer
import com.example.data.dataset.JuzDataset
import com.example.data.dataset.RabbanaDua
import com.example.data.dataset.RabbanaDuasDataset
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.ui.theme.UrduFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import kotlinx.coroutines.launch
import java.util.Calendar

// Royal Emerald & Gold Islamic Palette for 40 Rabbana Duas Studio
private val DuaEmeraldDeep = Color(0xFF063726)
private val DuaEmeraldMid = Color(0xFF0A543B)
private val DuaEmeraldSoft = Color(0xFFECFDF5)
private val DuaGoldRich = Color(0xFFD4AF37)
private val DuaGoldLight = Color(0xFFFFE082)
private val DuaCreamCanvas = Color(0xFFFFFDF6)
private val DuaParchmentCard = Color(0xFFFAF7EC)

/**
 * Crisp Quranic Arabic calligraphy style with Trim.Both so there is no extra top/bottom blank gap.
 */
private fun duaArabicTextStyle(
    fontSizeSp: Float,
    fontIndex: Int
): TextStyle {
    val family = when (fontIndex) {
        0 -> UthmanicHafsFontFamily
        1 -> ScheherazadeQuranFontFamily
        else -> AmiriQuranFontFamily
    }
    return TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.55f).sp,
        textAlign = TextAlign.Right,
        textDirection = TextDirection.Rtl,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Proportional,
            trim = LineHeightStyle.Trim.Both
        )
    )
}

/**
 * Authentic Urdu Nastaliq style for multi-line Urdu translation & Fazilat paragraphs.
 * Uses Trim.Both to strip the oversized Nastaliq top/bottom font ascent/descent padding
 * while preserving generous internal line height so ligatures never collide.
 */
private fun duaUrduParagraphStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Normal
): TextStyle = TextStyle(
    fontFamily = UrduFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.6f).sp,
    textAlign = TextAlign.Right,
    textDirection = TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Proportional,
        trim = LineHeightStyle.Trim.Both
    )
)

/**
 * Compact single-line Urdu badge & chip style using Nastaliq calligraphy so
 * all Urdu UI pills, headers, and buttons match the app's unified Urdu font.
 */
private fun duaCompactBadgeUrduStyle(
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Bold
): TextStyle = TextStyle(
    fontFamily = UrduFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.55f).sp,
    textDirection = TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuasScreen(
    audioPlayer: QuranAudioPlayer,
    onNavigateBack: () -> Unit,
    onNavigateToAyah: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val duaPrefs = remember {
        context.getSharedPreferences("quranic_rabbana_duas_prefs", Context.MODE_PRIVATE)
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    // 0 = All Duas, 1 = Favorites (پسندیدہ), 2 = Memorized (حفظ شدہ)
    var activeFilterTab by remember { mutableIntStateOf(0) }

    // Display Customization States
    var showTransliteration by remember {
        mutableStateOf(duaPrefs.getBoolean("show_transliteration", true))
    }
    var showUrdu by remember {
        mutableStateOf(duaPrefs.getBoolean("show_urdu", true))
    }
    var showEnglish by remember {
        mutableStateOf(duaPrefs.getBoolean("show_english", true))
    }
    var showFadilah by remember {
        mutableStateOf(duaPrefs.getBoolean("show_fadilah", true))
    }
    var arabicFontSizeSp by remember {
        mutableFloatStateOf(duaPrefs.getFloat("arabic_font_size", 24f))
    }
    var urduFontSizeSp by remember {
        mutableFloatStateOf(duaPrefs.getFloat("urdu_font_size_15", 15f))
    }
    var arabicFontIndex by remember {
        mutableIntStateOf(duaPrefs.getInt("arabic_font_index", 0))
    }
    var showFeaturedBanner by remember {
        mutableStateOf(duaPrefs.getBoolean("show_featured_banner", true))
    }

    // Favorites & Memorized IDs
    var favoriteIds by remember {
        mutableStateOf(
            duaPrefs.getStringSet("favorite_dua_ids", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()
        )
    }
    var memorizedIds by remember {
        mutableStateOf(
            duaPrefs.getStringSet("memorized_dua_ids", emptySet())
                ?.mapNotNull { it.toIntOrNull() }
                ?.toSet() ?: emptySet()
        )
    }

    // Per-Dua Tasbeeh counter map
    val tasbeehCounts = remember {
        mutableStateMapOf<Int, Int>().apply {
            RabbanaDuasDataset.allDuas.forEach { dua ->
                val saved = duaPrefs.getInt("dua_tasbeeh_${dua.id}", 0)
                if (saved > 0) put(dua.id, saved)
            }
        }
    }

    // Active Tasbeeh Counter expanded card ID
    var expandedTasbeehDuaId by remember { mutableStateOf<Int?>(null) }

    // Bottom sheets / dialogs
    var showDisplaySettingsSheet by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showQuickJumpSheet by remember { mutableStateOf(false) }
    var showSixKalmasDialog by remember { mutableStateOf(false) }
    var selectedKalmaNumberForDialog by remember { mutableIntStateOf(0) }

    // Continuous Play All mode
    var isPlayAllContinuous by remember { mutableStateOf(false) }
    var currentContinuousIndex by remember { mutableIntStateOf(0) }

    val playbackState by audioPlayer.playbackState.collectAsState()

    val categories: List<String> = remember {
        listOf("All") + RabbanaDuasDataset.allDuas.map { it.category }.distinct()
    }

    val filteredDuas = remember(
        searchQuery,
        selectedCategory,
        activeFilterTab,
        favoriteIds,
        memorizedIds
    ) {
        RabbanaDuasDataset.allDuas.filter { dua ->
            val matchesTab = when (activeFilterTab) {
                1 -> favoriteIds.contains(dua.id)
                2 -> memorizedIds.contains(dua.id)
                else -> true
            }
            val matchesCat = selectedCategory == "All" || dua.category == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                dua.arabicText.contains(q, ignoreCase = true) ||
                dua.urduTranslation.contains(q, ignoreCase = true) ||
                dua.englishTranslation.contains(q, ignoreCase = true) ||
                dua.transliteration.contains(q, ignoreCase = true) ||
                dua.surahName.contains(q, ignoreCase = true) ||
                dua.surahNameUrdu.contains(q, ignoreCase = true) ||
                dua.category.contains(q, ignoreCase = true) ||
                dua.urduCategory.contains(q, ignoreCase = true) ||
                dua.fadilahUrdu.contains(q, ignoreCase = true) ||
                dua.id.toString() == q
            matchesTab && matchesCat && matchesQuery
        }
    }

    // Advance to next Dua when continuous Play All is active
    LaunchedEffect(
        playbackState.isPlaying,
        playbackState.isBuffering,
        playbackState.currentSurah,
        playbackState.currentAyah
    ) {
        if (isPlayAllContinuous && !playbackState.isPlaying && !playbackState.isBuffering) {
            val activeList = filteredDuas
            if (currentContinuousIndex in activeList.indices) {
                val currentDua = activeList[currentContinuousIndex]
                if (
                    playbackState.currentSurah == currentDua.surahNumber &&
                    playbackState.currentAyah == currentDua.ayahNumber
                ) {
                    val nextIdx = currentContinuousIndex + 1
                    if (nextIdx < activeList.size) {
                        currentContinuousIndex = nextIdx
                        val nextDua = activeList[nextIdx]
                        audioPlayer.playAyah(
                            surahNumber = nextDua.surahNumber,
                            ayahNumber = nextDua.ayahNumber,
                            audioUrl = nextDua.audioUrl
                        )
                    } else {
                        isPlayAllContinuous = false
                    }
                }
            }
        }
    }

    // Featured Dua of the Day based on Day of Year (1..40)
    val duaOfTheDay = remember {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val all = RabbanaDuasDataset.allDuas
        all[dayOfYear % all.size]
    }

    fun toggleFavorite(duaId: Int) {
        val updated = if (favoriteIds.contains(duaId)) {
            favoriteIds - duaId
        } else {
            favoriteIds + duaId
        }
        favoriteIds = updated
        duaPrefs.edit().putStringSet("favorite_dua_ids", updated.map { it.toString() }.toSet()).apply()
    }

    fun toggleMemorized(duaId: Int) {
        val updated = if (memorizedIds.contains(duaId)) {
            memorizedIds - duaId
        } else {
            memorizedIds + duaId
        }
        memorizedIds = updated
        duaPrefs.edit().putStringSet("memorized_dua_ids", updated.map { it.toString() }.toSet()).apply()
    }

    fun incrementTasbeeh(duaId: Int, target: Int) {
        val next = (tasbeehCounts[duaId] ?: 0) + 1
        tasbeehCounts[duaId] = next
        duaPrefs.edit().putInt("dua_tasbeeh_$duaId", next).apply()
        if (next == target) {
            Toast.makeText(
                context,
                "ماشاء اللہ! دعا #$duaId کا مسنون وظیفہ ($target مرتبہ) مکمل ہو گیا",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun resetTasbeeh(duaId: Int) {
        tasbeehCounts[duaId] = 0
        duaPrefs.edit().putInt("dua_tasbeeh_$duaId", 0).apply()
    }

    val activePlayingDua = remember(playbackState.currentSurah, playbackState.currentAyah) {
        RabbanaDuasDataset.allDuas.firstOrNull {
            it.surahNumber == playbackState.currentSurah && it.ayahNumber == playbackState.currentAyah
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            DuasTopHeader(
                totalDuasCount = RabbanaDuasDataset.allDuas.size,
                favoritesCount = favoriteIds.size,
                memorizedCount = memorizedIds.size,
                activeFilterTab = activeFilterTab,
                isPlayAllActive = isPlayAllContinuous && (playbackState.isPlaying || playbackState.isBuffering),
                selectedReciterName = playbackState.reciterName,
                onSelectFilterTab = { activeFilterTab = it },
                onTogglePlayAll = {
                    if (isPlayAllContinuous && (playbackState.isPlaying || playbackState.isBuffering)) {
                        isPlayAllContinuous = false
                        audioPlayer.stop()
                    } else if (filteredDuas.isNotEmpty()) {
                        isPlayAllContinuous = true
                        currentContinuousIndex = 0
                        val first = filteredDuas.first()
                        audioPlayer.playAyah(
                            surahNumber = first.surahNumber,
                            ayahNumber = first.ayahNumber,
                            audioUrl = first.audioUrl
                        )
                    }
                },
                onOpenQuickJump = { showQuickJumpSheet = true },
                onOpenReciterSelector = { showReciterDialog = true },
                onOpenDisplaySettings = { showDisplaySettingsSheet = true },
                onNavigateBack = onNavigateBack
            )
        },
        bottomBar = {
            if (playbackState.isPlaying || playbackState.isBuffering) {
                DuaMiniAudioPlayerBar(
                    surahName = activePlayingDua?.let { "${it.surahName} (Dua #${it.id})" }
                        ?: "Surah ${playbackState.currentSurah}",
                    ayahNumber = playbackState.currentAyah,
                    reciterName = playbackState.reciterName,
                    isPlaying = playbackState.isPlaying,
                    isLoading = playbackState.isBuffering,
                    isPlayAllContinuous = isPlayAllContinuous,
                    onTogglePlayPause = { audioPlayer.togglePlayPause() },
                    onStop = {
                        isPlayAllContinuous = false
                        audioPlayer.stop()
                    },
                    onOpenReciter = { showReciterDialog = true }
                )
            }
        },
        containerColor = DuaCreamCanvas
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Compact Search + Category Chip Bar (Zero extra space)
            DuasSearchAndCategoryBar(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                categories = categories,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                filteredCount = filteredDuas.size
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("duas_lazy_column"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Compact Featured "Dua of the Day" card on the main tab when not searching
                if (activeFilterTab == 0 && searchQuery.isBlank() && selectedCategory == "All") {
                    item(key = "featured_dua_of_day") {
                        FeaturedDuaHeroBanner(
                            dua = duaOfTheDay,
                            isExpanded = showFeaturedBanner,
                            onToggleExpand = {
                                showFeaturedBanner = !showFeaturedBanner
                                duaPrefs.edit().putBoolean("show_featured_banner", showFeaturedBanner).apply()
                            },
                            isPlaying = playbackState.currentSurah == duaOfTheDay.surahNumber &&
                                playbackState.currentAyah == duaOfTheDay.ayahNumber &&
                                playbackState.isPlaying,
                            arabicFontIndex = arabicFontIndex,
                            onPlayClick = {
                                isPlayAllContinuous = false
                                val isThisPlaying = playbackState.currentSurah == duaOfTheDay.surahNumber &&
                                    playbackState.currentAyah == duaOfTheDay.ayahNumber &&
                                    (playbackState.isPlaying || playbackState.isBuffering)
                                if (isThisPlaying) {
                                    audioPlayer.togglePlayPause()
                                } else {
                                    audioPlayer.playAyah(
                                        surahNumber = duaOfTheDay.surahNumber,
                                        ayahNumber = duaOfTheDay.ayahNumber,
                                        audioUrl = duaOfTheDay.audioUrl
                                    )
                                }
                            },
                            onJumpToDua = {
                                val targetIndex = filteredDuas.indexOfFirst { it.id == duaOfTheDay.id }
                                if (targetIndex >= 0) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(targetIndex + 1)
                                    }
                                }
                            }
                        )
                    }
                }

                if (activeFilterTab == 3) {
                    val q = searchQuery.trim()
                    val kalmasList = if (q.isEmpty()) {
                        com.example.data.dataset.SixKalmasDataset.allKalmas
                    } else {
                        com.example.data.dataset.SixKalmasDataset.allKalmas.filter { k ->
                            k.titleUrdu.contains(q, ignoreCase = true) ||
                                k.titleEnglish.contains(q, ignoreCase = true) ||
                                k.arabicText.contains(q) ||
                                k.urduTranslation.contains(q, ignoreCase = true) ||
                                k.englishTranslation.contains(q, ignoreCase = true) ||
                                k.number.toString() == q
                        }
                    }
                    items(kalmasList, key = { "duas_screen_kalma_${it.number}" }) { kalma ->
                        val kalmaPrimaryAyah = com.example.ui.components.QuranSingleWordAudioPlayer.KALMA_QURANIC_AYAHS_BY_NUMBER[kalma.number]?.firstOrNull() ?: (47 to 19)
                        val isThisKalmaPlayingInApp = playbackState.currentSurah == kalmaPrimaryAyah.first &&
                            playbackState.currentAyah == kalmaPrimaryAyah.second &&
                            (playbackState.isPlaying || playbackState.isBuffering)
                        com.example.ui.components.SixKalmaInteractiveCard(
                            kalma = kalma,
                            arabicFontSizeSp = arabicFontSizeSp,
                            showTajweed = true,
                            showPhrases = true,
                            showTransliteration = showTransliteration,
                            isMemorized = memorizedIds.contains(1000 + kalma.number),
                            tasbeehCount = tasbeehCounts[1000 + kalma.number] ?: 0,
                            isSpeakingArabic = isThisKalmaPlayingInApp,
                            isSpeakingQariAyah = isThisKalmaPlayingInApp,
                            isSpeakingUrdu = false,
                            selectedMuftiBadge = playbackState.reciterName,
                            onSpeakArabic = {
                                selectedKalmaNumberForDialog = kalma.number
                                showSixKalmasDialog = true
                            },
                            onSpeakQariQuranicAudio = {
                                if (isThisKalmaPlayingInApp) {
                                    audioPlayer.togglePlayPause()
                                } else {
                                    audioPlayer.playAyah(
                                        surahNumber = kalmaPrimaryAyah.first,
                                        ayahNumber = kalmaPrimaryAyah.second
                                    )
                                }
                            },
                            onSpeakUrdu = {
                                selectedKalmaNumberForDialog = kalma.number
                                showSixKalmasDialog = true
                            },
                            onToggleWbwSequence = {
                                selectedKalmaNumberForDialog = kalma.number
                                showSixKalmasDialog = true
                            },
                            onSpeakPhrase = { _, _ ->
                                selectedKalmaNumberForDialog = kalma.number
                                showSixKalmasDialog = true
                            },
                            onStartMicRecognition = {
                                selectedKalmaNumberForDialog = kalma.number
                                showSixKalmasDialog = true
                            },
                            onToggleMemorized = { toggleMemorized(1000 + kalma.number) },
                            onIncrementTasbeeh = { incrementTasbeeh(1000 + kalma.number, kalma.recommendedCount) },
                            onResetTasbeeh = { resetTasbeeh(1000 + kalma.number) },
                            onCopy = { com.example.ui.components.copyKalmaToClipboard(context, kalma) },
                            onShare = { com.example.ui.components.shareKalmaText(context, kalma) }
                        )
                    }
                } else if (filteredDuas.isEmpty()) {
                    item(key = "empty_duas_state") {
                        EmptyDuasStateCard(
                            activeFilterTab = activeFilterTab,
                            onResetFilters = {
                                searchQuery = ""
                                selectedCategory = "All"
                                activeFilterTab = 0
                            }
                        )
                    }
                } else {
                    items(filteredDuas, key = { it.id }) { dua ->
                        val isThisDuaPlaying = playbackState.currentSurah == dua.surahNumber &&
                            playbackState.currentAyah == dua.ayahNumber &&
                            playbackState.isPlaying
                        val isThisDuaLoading = playbackState.currentSurah == dua.surahNumber &&
                            playbackState.currentAyah == dua.ayahNumber &&
                            playbackState.isBuffering

                        val paraNumber = remember(dua.surahNumber, dua.ayahNumber) {
                            findJuzForSurahAyah(dua.surahNumber, dua.ayahNumber)
                        }

                        AdvancedRabbanaDuaCard(
                            dua = dua,
                            paraNumber = paraNumber,
                            isPlaying = isThisDuaPlaying,
                            isLoading = isThisDuaLoading,
                            isFavorite = favoriteIds.contains(dua.id),
                            isMemorized = memorizedIds.contains(dua.id),
                            tasbeehCount = tasbeehCounts[dua.id] ?: 0,
                            isTasbeehExpanded = expandedTasbeehDuaId == dua.id,
                            showTransliteration = showTransliteration,
                            showUrdu = showUrdu,
                            showEnglish = showEnglish,
                            showFadilah = showFadilah,
                            arabicFontSizeSp = arabicFontSizeSp,
                            urduFontSizeSp = urduFontSizeSp,
                            arabicFontIndex = arabicFontIndex,
                            onPlayClick = {
                                isPlayAllContinuous = false
                                val isCurrent = playbackState.currentSurah == dua.surahNumber &&
                                    playbackState.currentAyah == dua.ayahNumber &&
                                    (playbackState.isPlaying || playbackState.isBuffering)
                                if (isCurrent) {
                                    audioPlayer.togglePlayPause()
                                } else {
                                    audioPlayer.playAyah(
                                        surahNumber = dua.surahNumber,
                                        ayahNumber = dua.ayahNumber,
                                        audioUrl = dua.audioUrl
                                    )
                                }
                            },
                            onToggleFavorite = { toggleFavorite(dua.id) },
                            onToggleMemorized = { toggleMemorized(dua.id) },
                            onToggleTasbeehPanel = {
                                expandedTasbeehDuaId = if (expandedTasbeehDuaId == dua.id) null else dua.id
                            },
                            onIncrementTasbeeh = { incrementTasbeeh(dua.id, dua.recommendedCount) },
                            onResetTasbeeh = { resetTasbeeh(dua.id) },
                            onOpenInQuran = { onNavigateToAyah(dua.surahNumber, dua.ayahNumber) },
                            onCopyClick = { copyDuaToClipboard(context, dua) },
                            onShareClick = { shareDuaText(context, dua) }
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Quick Jump Bottom Sheet (Duas #1 to #40)
    if (showQuickJumpSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickJumpSheet = false },
            containerColor = DuaCreamCanvas
        ) {
            DuaQuickJumpSheetContent(
                allDuas = RabbanaDuasDataset.allDuas,
                favoriteIds = favoriteIds,
                memorizedIds = memorizedIds,
                onSelectDua = { selectedDua ->
                    showQuickJumpSheet = false
                    activeFilterTab = 0
                    selectedCategory = "All"
                    searchQuery = ""
                    coroutineScope.launch {
                        val idx = RabbanaDuasDataset.allDuas.indexOfFirst { it.id == selectedDua.id }
                        if (idx >= 0) {
                            listState.animateScrollToItem(idx + 1)
                        }
                    }
                }
            )
        }
    }

    // Display & Font Customization Bottom Sheet
    if (showDisplaySettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDisplaySettingsSheet = false },
            containerColor = DuaCreamCanvas
        ) {
            DuaDisplaySettingsSheetContent(
                showTransliteration = showTransliteration,
                showUrdu = showUrdu,
                showEnglish = showEnglish,
                showFadilah = showFadilah,
                arabicFontSizeSp = arabicFontSizeSp,
                urduFontSizeSp = urduFontSizeSp,
                arabicFontIndex = arabicFontIndex,
                onToggleTransliteration = {
                    showTransliteration = it
                    duaPrefs.edit().putBoolean("show_transliteration", it).apply()
                },
                onToggleUrdu = {
                    showUrdu = it
                    duaPrefs.edit().putBoolean("show_urdu", it).apply()
                },
                onToggleEnglish = {
                    showEnglish = it
                    duaPrefs.edit().putBoolean("show_english", it).apply()
                },
                onToggleFadilah = {
                    showFadilah = it
                    duaPrefs.edit().putBoolean("show_fadilah", it).apply()
                },
                onArabicFontSizeChange = {
                    arabicFontSizeSp = it
                    duaPrefs.edit().putFloat("arabic_font_size", it).apply()
                },
                onUrduFontSizeChange = {
                    urduFontSizeSp = it
                    duaPrefs.edit().putFloat("urdu_font_size_15", it).apply()
                },
                onArabicFontIndexChange = {
                    arabicFontIndex = it
                    duaPrefs.edit().putInt("arabic_font_index", it).apply()
                }
            )
        }
    }

    // Qari / Reciter Selection Dialog
    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            containerColor = DuaCreamCanvas,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Qari",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = DuaEmeraldDeep
                    )
                    Text(
                        text = "قاری منتخب کریں",
                        style = duaCompactBadgeUrduStyle(16f),
                        color = DuaEmeraldMid
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AVAILABLE_RECITERS.forEach { reciter ->
                        val isSelected = reciter.id == playbackState.reciterId
                        Surface(
                            onClick = {
                                audioPlayer.setReciter(reciter.id)
                                showReciterDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) DuaEmeraldSoft else Color.White,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) DuaEmeraldMid else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = DuaEmeraldMid)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.nameEnglish,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = DuaEmeraldDeep
                                    )
                                    Text(
                                        text = "${reciter.nameUrdu} • ${reciter.nameArabic}",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReciterDialog = false }) {
                    Text("Close", color = DuaEmeraldDeep, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showSixKalmasDialog) {
        com.example.ui.components.SixKalmasStudioDialog(
            initialKalmaNumber = selectedKalmaNumberForDialog,
            onDismiss = {
                showSixKalmasDialog = false
                selectedKalmaNumberForDialog = 0
            }
        )
    }
}

@Composable
private fun DuasTopHeader(
    totalDuasCount: Int,
    favoritesCount: Int,
    memorizedCount: Int,
    activeFilterTab: Int,
    isPlayAllActive: Boolean,
    selectedReciterName: String,
    onSelectFilterTab: (Int) -> Unit,
    onTogglePlayAll: () -> Unit,
    onOpenQuickJump: () -> Unit,
    onOpenReciterSelector: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Surface(
        color = DuaEmeraldDeep,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF04281C),
                            DuaEmeraldDeep,
                            DuaEmeraldMid
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Single sleek top row: Back + Title + Play All + Qari + Font Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("duas_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Quranic Duas",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = DuaGoldRich.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, DuaGoldRich.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "٤٠ ربّنا دعائیں",
                                style = duaCompactBadgeUrduStyle(13f),
                                color = DuaGoldLight,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "40 Rabbana Supplications • Qari: ${selectedReciterName.substringBefore(" (")}",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Continuous Play All Pill
                Surface(
                    onClick = onTogglePlayAll,
                    shape = RoundedCornerShape(18.dp),
                    color = if (isPlayAllActive) DuaGoldRich else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        1.dp,
                        if (isPlayAllActive) Color.White else DuaGoldRich.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.testTag("duas_play_all_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlayAllActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = "Play All Duas",
                            tint = if (isPlayAllActive) DuaEmeraldDeep else DuaGoldLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isPlayAllActive) "Stop" else "Play All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (isPlayAllActive) DuaEmeraldDeep else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Select Qari Button
                IconButton(
                    onClick = onOpenReciterSelector,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("duas_reciter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Select Qari",
                        tint = DuaGoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Font & Display Settings Button
                IconButton(
                    onClick = onOpenDisplaySettings,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("duas_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Display Settings",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Mode Filter Row: All (40) | 6 Kalmas | Favorites | Memorized | Quick Jump 1-40
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DuaModeTabChip(
                    label = "٤٠ دعائیں ($totalDuasCount)",
                    isSelected = activeFilterTab == 0,
                    onClick = { onSelectFilterTab(0) },
                    modifier = Modifier.weight(1f)
                )
                DuaModeTabChip(
                    label = "٦ کلمے (٨)",
                    isSelected = activeFilterTab == 3,
                    onClick = { onSelectFilterTab(3) },
                    modifier = Modifier.weight(1f)
                )
                DuaModeTabChip(
                    label = "پسندیدہ ($favoritesCount)",
                    isSelected = activeFilterTab == 1,
                    onClick = { onSelectFilterTab(1) },
                    modifier = Modifier.weight(1f)
                )
                DuaModeTabChip(
                    label = "حفظ ($memorizedCount)",
                    isSelected = activeFilterTab == 2,
                    onClick = { onSelectFilterTab(2) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onOpenQuickJump,
                    shape = RoundedCornerShape(9.dp),
                    color = DuaGoldRich.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, DuaGoldRich.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("duas_quick_jump_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Jump to Dua",
                            tint = DuaGoldLight,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "1-40",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = DuaGoldLight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuaModeTabChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = if (isSelected) DuaGoldRich else Color.White.copy(alpha = 0.1f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.18f)
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = duaCompactBadgeUrduStyle(13f),
                color = if (isSelected) DuaEmeraldDeep else Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DuasSearchAndCategoryBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    filteredCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F1E3))
            .padding(top = 6.dp, bottom = 6.dp)
    ) {
        // Sleek 40.dp Custom Search Bar so there is zero bloated OutlinedTextField height
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(40.dp)
                .testTag("duas_search_input"),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFD5CEB8))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = DuaEmeraldMid,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search Dua, Surah, Urdu or Arabic (تلاش کریں)...",
                            fontSize = 12.5.sp,
                            color = Color(0xFF78716C),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 13.sp,
                            color = DuaEmeraldDeep,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(DuaEmeraldMid),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear search",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Surface(
                        color = DuaEmeraldSoft,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$filteredCount/40",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DuaEmeraldMid,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Compact Single-Line Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(categories) { category ->
                val isSelected = category == selectedCategory
                val urduCatLabel = remember(category) {
                    if (category == "All") "تمام موضوعات"
                    else RabbanaDuasDataset.allDuas.firstOrNull { it.category == category }?.urduCategory ?: category
                }
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) DuaEmeraldMid else Color.White,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) DuaGoldRich else Color(0xFFD6D1C4)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = urduCatLabel,
                            style = duaCompactBadgeUrduStyle(13f),
                            color = if (isSelected) DuaGoldLight else DuaEmeraldDeep,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "• $category",
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF57534E),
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
private fun FeaturedDuaHeroBanner(
    dua: RabbanaDua,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    isPlaying: Boolean,
    arabicFontIndex: Int,
    onPlayClick: () -> Unit,
    onJumpToDua: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dua_of_the_day_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DuaEmeraldDeep),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF052E20),
                            DuaEmeraldDeep,
                            DuaEmeraldMid
                        )
                    )
                )
                .border(1.dp, DuaGoldRich.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Compact Top Row: Never wraps or stretches vertically
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = DuaGoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "آج کی منتخب ربّنا دعا",
                        style = duaCompactBadgeUrduStyle(14f),
                        color = DuaGoldLight,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "• Dua #${dua.id} (${dua.surahName} ${dua.surahNumber}:${dua.ayahNumber})",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact Horizontal Audio Pill
                    Surface(
                        onClick = onPlayClick,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPlaying) DuaGoldRich else Color.White.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, DuaGoldRich.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.VolumeUp,
                                contentDescription = "Play Dua of the Day",
                                tint = if (isPlaying) DuaEmeraldDeep else DuaGoldLight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isPlaying) "Playing" else "Listen",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                color = if (isPlaying) DuaEmeraldDeep else Color.White
                            )
                        }
                    }

                    // Expand/Collapse toggle button so user can hide banner if desired
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Featured Dua",
                            tint = DuaGoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Arabic Text
                    Text(
                        text = dua.arabicText,
                        style = duaArabicTextStyle(fontSizeSp = 20f, fontIndex = arabicFontIndex),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Proper RTL Urdu Nastaliq Translation
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = dua.urduTranslation,
                            style = duaUrduParagraphStyle(fontSizeSp = 15f),
                            color = DuaGoldLight.copy(alpha = 0.96f),
                            modifier = Modifier.fillMaxWidth(),
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "وظیفہ: ${dua.recommendedCount} مرتبہ • ${dua.urduCategory}",
                            style = duaCompactBadgeUrduStyle(12.5f),
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1
                        )

                        Text(
                            text = "مکمل تفصیل دیکھیں ←",
                            style = duaCompactBadgeUrduStyle(12.5f),
                            color = DuaGoldLight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onJumpToDua() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvancedRabbanaDuaCard(
    dua: RabbanaDua,
    paraNumber: Int,
    isPlaying: Boolean,
    isLoading: Boolean,
    isFavorite: Boolean,
    isMemorized: Boolean,
    tasbeehCount: Int,
    isTasbeehExpanded: Boolean,
    showTransliteration: Boolean,
    showUrdu: Boolean,
    showEnglish: Boolean,
    showFadilah: Boolean,
    arabicFontSizeSp: Float,
    urduFontSizeSp: Float,
    arabicFontIndex: Int,
    onPlayClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleMemorized: () -> Unit,
    onToggleTasbeehPanel: () -> Unit,
    onIncrementTasbeeh: () -> Unit,
    onResetTasbeeh: () -> Unit,
    onOpenInQuran: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dua_card_${dua.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaying) Color(0xFFF0FDF4) else Color.White
        ),
        border = BorderStroke(
            width = if (isPlaying) 1.8.dp else 1.dp,
            color = if (isPlaying) DuaEmeraldMid else DuaGoldRich.copy(alpha = 0.42f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Clean Two-Tier Illuminated Header Banner (Never squishes or truncates category text)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DuaEmeraldDeep,
                                DuaEmeraldMid,
                                Color(0xFF0E6447)
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Row 1: Dua Number Emblem + Surah & Para Reference + Favorite & Memorized Icons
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
                        // Golden Number Badge
                        Surface(
                            color = DuaGoldRich,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "دعا #${dua.id}",
                                style = duaCompactBadgeUrduStyle(13.5f),
                                color = DuaEmeraldDeep,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        // Surah & Ayah Reference Pill
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, DuaGoldRich.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${dua.surahName} (${dua.surahNumber}:${dua.ayahNumber})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "• پارہ $paraNumber",
                                    style = duaCompactBadgeUrduStyle(12.5f),
                                    color = DuaGoldLight,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Right Action Icons: Favorite Star & Memorized Check
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFavorite) DuaGoldRich else Color.White.copy(alpha = 0.14f)
                                )
                                .testTag("dua_favorite_${dua.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Save Favorite Dua",
                                tint = if (isFavorite) DuaEmeraldDeep else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleMemorized,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isMemorized) Color(0xFF22C55E) else Color.White.copy(alpha = 0.14f)
                                )
                                .testTag("dua_memorized_${dua.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Mark Dua Memorized",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Row 2: Full-width Category Title (Urdu + English) & Surah Urdu Name so nothing ever truncates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${dua.category} • وظیفہ ${dua.recommendedCount}x",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                    )

                    Text(
                        text = "${dua.urduCategory} • ${dua.surahNameUrdu}",
                        style = duaCompactBadgeUrduStyle(14f),
                        color = DuaGoldLight,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 2. Card Body Content (Tight, balanced spacing with zero wasted vertical gaps)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Sacred Quranic Arabic Calligraphy Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = DuaParchmentCard,
                    border = BorderStroke(1.dp, DuaGoldRich.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "${dua.arabicText} ﴿${toArabicNumerals(dua.ayahNumber)}﴾",
                            style = duaArabicTextStyle(
                                fontSizeSp = arabicFontSizeSp,
                                fontIndex = arabicFontIndex
                            ),
                            color = DuaEmeraldDeep,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Word-by-Word Breakdown (Arabic + Urdu + English)
                com.example.ui.components.WordByWordDisplay(
                    arabicText = dua.arabicText,
                    translationText = dua.englishTranslation,
                    urduTranslationText = dua.urduTranslation,
                    surahNumber = dua.surahNumber,
                    ayahNumber = dua.ayahNumber
                )

                // Transliteration Section (Optional)
                if (showTransliteration && dua.transliteration.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "TRANSLITERATION",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF64748B),
                                letterSpacing = 0.7.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = dua.transliteration,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF334155),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                // Authentic RTL Urdu Nastaliq Translation Section (ترجمہ کنزالایمان)
                if (showUrdu) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF3FBF7),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "URDU TRANSLATION",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DuaEmeraldMid,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "اردو ترجمہ (کنزالایمان)",
                                    style = duaCompactBadgeUrduStyle(13.5f),
                                    color = DuaEmeraldMid
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = dua.urduTranslation,
                                    style = duaUrduParagraphStyle(
                                        fontSizeSp = urduFontSizeSp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = Color(0xFF064E3B),
                                    modifier = Modifier.fillMaxWidth(),
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }
                        }
                    }
                }

                // English Translation Section
                if (showEnglish) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = "ENGLISH MEANING",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "\"${dua.englishTranslation}\"",
                            fontSize = 13.5.sp,
                            color = Color(0xFF334155),
                            lineHeight = 19.sp
                        )
                    }
                }

                // Authentic Fazilat & Benefits Box (فضیلت و شانِ نزول) with Proper RTL Urdu Font
                if (showFadilah && (dua.fadilahUrdu.isNotBlank() || dua.fadilahEnglish.isNotBlank())) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, DuaGoldRich.copy(alpha = 0.48f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "FAZILAT • وظیفہ: ${dua.recommendedCount} مرتبہ",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF92400E),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                                Text(
                                    text = "فضیلت و برکات",
                                    style = duaCompactBadgeUrduStyle(13.5f),
                                    color = Color(0xFF92400E)
                                )
                            }

                            if (showUrdu && dua.fadilahUrdu.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = dua.fadilahUrdu,
                                        style = duaUrduParagraphStyle(fontSizeSp = urduFontSizeSp),
                                        color = Color(0xFF78350F),
                                        modifier = Modifier.fillMaxWidth(),
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }

                            if (showEnglish && dua.fadilahEnglish.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = dua.fadilahEnglish,
                                    fontSize = 12.sp,
                                    color = Color(0xFF92400E),
                                    lineHeight = 16.5.sp
                                )
                            }
                        }
                    }
                }

                // Expandable Interactive Digital Tasbeeh Counter Panel
                AnimatedVisibility(
                    visible = isTasbeehExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    DuaInlineTasbeehCounter(
                        duaId = dua.id,
                        currentCount = tasbeehCount,
                        targetCount = dua.recommendedCount,
                        onIncrement = onIncrementTasbeeh,
                        onReset = onResetTasbeeh
                    )
                }

                HorizontalDivider(color = Color(0xFFE7E2D3))

                // 3. Compact Single-Line Action Bar (Listen, Tasbeeh, Open Ayah, Copy, Share)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Audio Recitation Button
                        Surface(
                            onClick = onPlayClick,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPlaying) DuaGoldRich else DuaEmeraldMid,
                            modifier = Modifier.testTag("dua_play_${dua.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.VolumeUp,
                                        contentDescription = "Play Recitation",
                                        tint = if (isPlaying) DuaEmeraldDeep else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = if (isPlaying) "Pause" else "Listen • تلاوت",
                                    style = duaCompactBadgeUrduStyle(12.5f),
                                    color = if (isPlaying) DuaEmeraldDeep else Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Interactive Tasbeeh Counter Button
                        Surface(
                            onClick = onToggleTasbeehPanel,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isTasbeehExpanded || tasbeehCount > 0) DuaEmeraldSoft else Color(0xFFF3F4F6),
                            border = BorderStroke(
                                1.dp,
                                if (isTasbeehExpanded || tasbeehCount > 0) DuaEmeraldMid else Color(0xFFD1D5DB)
                            ),
                            modifier = Modifier.testTag("dua_tasbeeh_toggle_${dua.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TouchApp,
                                    contentDescription = "Tasbeeh Counter",
                                    tint = DuaEmeraldMid,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "تسبیح $tasbeehCount/${dua.recommendedCount}",
                                    style = duaCompactBadgeUrduStyle(12.5f),
                                    color = DuaEmeraldDeep,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Right Utility Buttons: Open in Surah, Copy, Share
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onOpenInQuran,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3F4F6))
                                .testTag("dua_open_ayah_${dua.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Open in Quran",
                                tint = DuaEmeraldDeep,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        IconButton(
                            onClick = onCopyClick,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3F4F6))
                                .testTag("dua_copy_${dua.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Dua",
                                tint = DuaEmeraldDeep,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFF3F4F6))
                                .testTag("dua_share_${dua.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share Dua",
                                tint = DuaEmeraldDeep,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DuaInlineTasbeehCounter(
    duaId: Int,
    currentCount: Int,
    targetCount: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val progress = (currentCount.toFloat() / targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DuaEmeraldDeep,
        border = BorderStroke(1.dp, DuaGoldRich)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مسنون وظیفہ کاؤنٹر • Tasbeeh Counter",
                        style = duaCompactBadgeUrduStyle(14f),
                        color = DuaGoldLight
                    )
                    Text(
                        text = "Tap the golden button after each recitation",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Tasbeeh",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Surface(
                        onClick = onIncrement,
                        shape = RoundedCornerShape(12.dp),
                        color = DuaGoldRich,
                        modifier = Modifier.testTag("dua_tasbeeh_tap_$duaId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircle,
                                contentDescription = "Count Tasbeeh",
                                tint = DuaEmeraldDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$currentCount / $targetCount",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = DuaEmeraldDeep
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = DuaGoldRich,
                trackColor = Color.White.copy(alpha = 0.2f)
            )
        }
    }
}

@Composable
private fun DuaMiniAudioPlayerBar(
    surahName: String,
    ayahNumber: Int,
    reciterName: String,
    isPlaying: Boolean,
    isLoading: Boolean,
    isPlayAllContinuous: Boolean,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onOpenReciter: () -> Unit
) {
    Surface(
        color = DuaEmeraldDeep,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenReciter() }
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DuaGoldRich.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = DuaGoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "$surahName • Ayah $ayahNumber",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isPlayAllContinuous) "Continuous Play All • $reciterName" else reciterName,
                        color = DuaGoldLight,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DuaGoldRich)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = DuaEmeraldDeep
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = DuaEmeraldDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop Audio",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDuasStateCard(
    activeFilterTab: Int,
    onResetFilters: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = when (activeFilterTab) {
                    1 -> Icons.Default.BookmarkBorder
                    2 -> Icons.Default.CheckCircleOutline
                    else -> Icons.Default.SearchOff
                },
                contentDescription = null,
                tint = DuaEmeraldMid,
                modifier = Modifier.size(42.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = when (activeFilterTab) {
                    1 -> "ابھی تک کوئی پسندیدہ دعا محفوظ نہیں کی گئی"
                    2 -> "ابھی تک کوئی دعا حفظ شدہ لسٹ میں شامل نہیں"
                    else -> "آپ کی تلاش کے مطابق کوئی دعا نہیں ملی"
                },
                style = duaCompactBadgeUrduStyle(17f),
                color = DuaEmeraldDeep,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (activeFilterTab) {
                    1 -> "Tap the Bookmark icon on any Rabbana Dua card to save it here."
                    2 -> "Tap the Checkmark icon on any Dua you have memorized."
                    else -> "Try clearing your search query or switching the category filter."
                },
                fontSize = 12.5.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onResetFilters,
                colors = ButtonDefaults.buttonColors(containerColor = DuaEmeraldMid),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Show All 40 Duas • تمام دعائیں دیکھیں", fontSize = 13.sp, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily)
            }
        }
    }
}

@Composable
private fun DuaQuickJumpSheetContent(
    allDuas: List<RabbanaDua>,
    favoriteIds: Set<Int>,
    memorizedIds: Set<Int>,
    onSelectDua: (RabbanaDua) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Quick Jump to Dua (1 - 40)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DuaEmeraldDeep
                )
                Text(
                    text = "کسی بھی ربّنا دعا پر براہِ راست جائیں",
                    style = duaCompactBadgeUrduStyle(14f),
                    color = DuaEmeraldMid
                )
            }
            Surface(
                color = DuaEmeraldSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "Memorized: ${memorizedIds.size}/40",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuaEmeraldMid,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allDuas.chunked(4)) { rowDuas ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowDuas.forEach { dua ->
                        val isFav = favoriteIds.contains(dua.id)
                        val isMem = memorizedIds.contains(dua.id)
                        Surface(
                            onClick = { onSelectDua(dua) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isMem -> Color(0xFFDCFCE7)
                                isFav -> Color(0xFFFEF3C7)
                                else -> Color.White
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isMem -> Color(0xFF22C55E)
                                    isFav -> DuaGoldRich
                                    else -> Color(0xFFE2E8F0)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "#${dua.id}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = DuaEmeraldDeep
                                )
                                Text(
                                    text = dua.urduCategory,
                                    style = duaCompactBadgeUrduStyle(11.5f),
                                    color = DuaEmeraldMid,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(4 - rowDuas.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun DuaDisplaySettingsSheetContent(
    showTransliteration: Boolean,
    showUrdu: Boolean,
    showEnglish: Boolean,
    showFadilah: Boolean,
    arabicFontSizeSp: Float,
    urduFontSizeSp: Float,
    arabicFontIndex: Int,
    onToggleTransliteration: (Boolean) -> Unit,
    onToggleUrdu: (Boolean) -> Unit,
    onToggleEnglish: (Boolean) -> Unit,
    onToggleFadilah: (Boolean) -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onUrduFontSizeChange: (Float) -> Unit,
    onArabicFontIndexChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Display & Font Settings",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = DuaEmeraldDeep
            )
            Text(
                text = "خط اور ڈسپلے کی ترتیبات",
                style = duaCompactBadgeUrduStyle(15f),
                color = DuaEmeraldMid
            )
        }

        // Arabic Script Selector
        Text(
            text = "Quranic Arabic Calligraphy Font",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = DuaEmeraldDeep
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val fonts = listOf("Uthmanic Hafs", "Indo-Pak Naskh", "Amiri Classic")
            fonts.forEachIndexed { index, title ->
                val selected = arabicFontIndex == index
                Surface(
                    onClick = { onArabicFontIndexChange(index) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) DuaEmeraldMid else Color.White,
                    border = BorderStroke(1.dp, if (selected) DuaGoldRich else Color(0xFFCBD5E1))
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else DuaEmeraldDeep,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Arabic Font Size Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Arabic Font Size (عربی خط کا سائز)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuaEmeraldDeep,
                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                )
                Text(
                    text = "${arabicFontSizeSp.toInt()} sp",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuaEmeraldMid
                )
            }
            Slider(
                value = arabicFontSizeSp,
                onValueChange = onArabicFontSizeChange,
                valueRange = 18f..34f,
                colors = SliderDefaults.colors(
                    thumbColor = DuaEmeraldMid,
                    activeTrackColor = DuaEmeraldMid
                )
            )
        }

        // Urdu Font Size Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Urdu Nastaliq Font Size (اردو نستعلیق سائز)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuaEmeraldDeep,
                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                )
                Text(
                    text = "${urduFontSizeSp.toInt()} sp",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DuaEmeraldMid
                )
            }
            Slider(
                value = urduFontSizeSp,
                onValueChange = onUrduFontSizeChange,
                valueRange = 13f..22f,
                colors = SliderDefaults.colors(
                    thumbColor = DuaEmeraldMid,
                    activeTrackColor = DuaEmeraldMid
                )
            )
        }

        // Section Toggles
        DuaToggleSettingRow(
            title = "Show Urdu Translation (اردو ترجمہ کنزالایمان)",
            checked = showUrdu,
            onCheckedChange = onToggleUrdu
        )
        DuaToggleSettingRow(
            title = "Show Fazilat & Benefits (فضیلت و وظیفہ)",
            checked = showFadilah,
            onCheckedChange = onToggleFadilah
        )
        DuaToggleSettingRow(
            title = "Show Transliteration (تلفظ)",
            checked = showTransliteration,
            onCheckedChange = onToggleTransliteration
        )
        DuaToggleSettingRow(
            title = "Show English Meaning",
            checked = showEnglish,
            onCheckedChange = onToggleEnglish
        )

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun DuaToggleSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = DuaEmeraldDeep
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DuaEmeraldMid
            )
        )
    }
}

private fun findJuzForSurahAyah(surah: Int, ayah: Int): Int {
    for (juz in JuzDataset.allJuz) {
        val afterStart = surah > juz.startSurahNumber || (surah == juz.startSurahNumber && ayah >= juz.startAyah)
        val beforeEnd = surah < juz.endSurahNumber || (surah == juz.endSurahNumber && ayah <= juz.endAyah)
        if (afterStart && beforeEnd) {
            return juz.number
        }
    }
    return 1
}

private fun toArabicNumerals(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch.isDigit()) arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

private fun formatShareText(dua: RabbanaDua): String = buildString {
    append("✨ قرآنی ربّنا دعا #${dua.id} (${dua.urduCategory})\n")
    append("📖 ${dua.surahNameUrdu} (${dua.surahName} ${dua.surahNumber}:${dua.ayahNumber})\n\n")
    append("${dua.arabicText}\n\n")
    if (dua.transliteration.isNotBlank()) {
        append("🔹 Transliteration:\n${dua.transliteration}\n\n")
    }
    append("💚 اردو ترجمہ (کنزالایمان):\n${dua.urduTranslation}\n\n")
    append("🌐 English Translation:\n\"${dua.englishTranslation}\"\n\n")
    if (dua.fadilahUrdu.isNotBlank()) {
        append("🌟 فضیلت و برکات (وظیفہ ${dua.recommendedCount} مرتبہ):\n${dua.fadilahUrdu}\n")
    }
}

private fun copyDuaToClipboard(context: Context, dua: RabbanaDua) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Quranic Dua #${dua.id}", formatShareText(dua))
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "دعا #${dua.id} کاپی ہو گئی (Copied)", Toast.LENGTH_SHORT).show()
}

private fun shareDuaText(context: Context, dua: RabbanaDua) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Quranic Rabbana Dua #${dua.id}")
        putExtra(Intent.EXTRA_TEXT, formatShareText(dua))
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Quranic Dua"))
}
