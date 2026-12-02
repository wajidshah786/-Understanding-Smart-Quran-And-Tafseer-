package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.data.preferences.AppSettingsManager
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuranViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReaderScreen(
    surahNumber: Int,
    targetAyahNumber: Int = 1,
    quranViewModel: QuranViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSurah: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToAgent: ((String) -> Unit)? = null,
    onOpenMushafPage: ((Int) -> Unit)? = null,
    onOpenTafsirPdf: ((bookKey: String, surahNumber: Int) -> Unit)? = null
) {
    val readerState by quranViewModel.readerState.collectAsState()
    val bookmarks by quranViewModel.bookmarks.collectAsState()
    val audioState by quranViewModel.audioPlayer.playbackState.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val appSettingsManager = remember { AppSettingsManager(context) }
    val appSettings by appSettingsManager.settings.collectAsState()

    var isSettingsMenuOpen by remember { mutableStateOf(false) }
    var showSurahAyahJumpSheet by remember { mutableStateOf(false) }
    var showInSurahSearch by remember { mutableStateOf(false) }
    var inSurahSearchQuery by remember { mutableStateOf("") }
    var isSurahBannerCollapsed by remember { mutableStateOf(false) }

    val activeMushafPreset = remember(appSettings.mushafType) {
        resolveMushafStylePreset(appSettings.mushafType)
    }
    var showContinuousPageOverlay by remember(activeMushafPreset.isContinuousPageFlow) {
        mutableStateOf(activeMushafPreset.isContinuousPageFlow)
    }
    val listState = rememberLazyListState()

    BackHandler(onBack = onNavigateBack)

    val bookmarkedAyahSet = remember(bookmarks, surahNumber) {
        bookmarks.asSequence()
            .filter { it.surahNumber == surahNumber }
            .mapTo(HashSet()) { it.ayahNumber }
    }

    LaunchedEffect(surahNumber, appSettings.urduTranslator) {
        inSurahSearchQuery = ""
        quranViewModel.loadSurah(surahNumber, targetAyahNumber)
    }

    LaunchedEffect(readerState.ayahs) {
        if (targetAyahNumber > 1 && readerState.ayahs.isNotEmpty()) {
            val targetIndex = (targetAyahNumber - 1).coerceAtMost(readerState.ayahs.size - 1)
            if (targetIndex > 12) {
                listState.scrollToItem(targetIndex + 1)
            } else {
                listState.animateScrollToItem(targetIndex + 1)
            }
        }
    }

    LaunchedEffect(audioState.currentAyah, audioState.currentSurah, audioState.isPlaying) {
        if ((audioState.isPlaying || audioState.isBuffering) && audioState.currentSurah == surahNumber && audioState.currentAyah > 0) {
            val ayahIdx = readerState.ayahs.indexOfFirst { it.ayahNumber == audioState.currentAyah }
            if (ayahIdx >= 0) {
                val headerOffset = if (showContinuousPageOverlay) 2 else 1
                listState.animateScrollToItem((ayahIdx + headerOffset).coerceAtMost(readerState.ayahs.size + headerOffset))
            }
        }
    }

    val surah = readerState.currentSurah

    val displayedAyahs = remember(readerState.ayahs, inSurahSearchQuery) {
        val q = inSurahSearchQuery.trim()
        if (q.isBlank()) {
            readerState.ayahs
        } else {
            val num = q.toIntOrNull()
            if (num != null) {
                readerState.ayahs.filter { it.ayahNumber == num }
            } else {
                readerState.ayahs.filter { ayah ->
                    ayah.textArabic.contains(q, ignoreCase = true) ||
                            ayah.translationUrdu.contains(q, ignoreCase = true) ||
                            ayah.translation.contains(q, ignoreCase = true) ||
                            ayah.transliteration.contains(q, ignoreCase = true)
                }
            }
        }
    }

    fun scrollToAyahNumber(ayahNum: Int) {
        inSurahSearchQuery = ""
        val idx = readerState.ayahs.indexOfFirst { it.ayahNumber == ayahNum }
        if (idx >= 0) {
            coroutineScope.launch {
                val offset = if (showContinuousPageOverlay) 2 else 1
                listState.animateScrollToItem((idx + offset).coerceAtLeast(0))
            }
        }
    }

    var showMushafStudioDialog by remember { mutableStateOf(false) }

    if (showMushafStudioDialog) {
        com.example.ui.components.AdvancedMushafPickerDialog(
            selectedMushafType = appSettings.mushafType,
            arabicFontSize = appSettings.arabicFontSize,
            showTajweed = appSettings.tajweedColors,
            onSelect = { newType ->
                appSettingsManager.setMushafType(newType)
                val resolved = resolveMushafStylePreset(newType)
                showContinuousPageOverlay = resolved.isContinuousPageFlow
            },
            onToggleTajweed = { appSettingsManager.setTajweedColors(!appSettings.tajweedColors) },
            onAdjustFontSize = { delta ->
                appSettingsManager.setArabicFontSize((appSettings.arabicFontSize + delta).coerceIn(18, 44))
            },
            onSetFontSize = { newSize ->
                appSettingsManager.setArabicFontSize(newSize.coerceIn(18, 44))
            },
            wordByWord = appSettings.wordByWord,
            onToggleWordByWord = { appSettingsManager.setWordByWord(!appSettings.wordByWord) },
            showTranslation = appSettings.showTranslation,
            onToggleTranslation = { appSettingsManager.setShowTranslation(!appSettings.showTranslation) },
            hifzMode = appSettings.hifzMode,
            onToggleHifzMode = { appSettingsManager.setHifzMode(!appSettings.hifzMode) },
            onDismiss = { showMushafStudioDialog = false }
        )
    }

    if (showSurahAyahJumpSheet) {
        ReaderSurahAyahJumpBottomSheet(
            allSurahs = quranViewModel.allSurahs,
            currentSurah = surah ?: quranViewModel.allSurahs.first(),
            onJumpToSurahAndAyah = { sNum, aNum ->
                showSurahAyahJumpSheet = false
                if (sNum == surahNumber) {
                    scrollToAyahNumber(aNum)
                } else {
                    onNavigateToSurah(sNum, aNum)
                }
            },
            onDismiss = { showSurahAyahJumpSheet = false }
        )
    }

    var showReciterPickerDialog by remember { mutableStateOf(false) }
    var showSurahWbwStudio by remember { mutableStateOf(false) }

    if (showSurahWbwStudio) {
        com.example.ui.components.WordByWordAudioStudioDialog(
            initialSurahNumber = surahNumber,
            initialAyahNumber = if (audioState.currentSurah == surahNumber && audioState.currentAyah > 0) {
                audioState.currentAyah
            } else {
                targetAyahNumber.coerceAtLeast(1)
            },
            onDismiss = { showSurahWbwStudio = false }
        )
    }

    if (showReciterPickerDialog) {
        val allReciters = remember { com.example.audio.AVAILABLE_RECITERS }
        val chunkedReciters = remember(allReciters) { allReciters.chunked(2) }
        AlertDialog(
            onDismissRequest = { showReciterPickerDialog = false },
            containerColor = Color(0xFF042817),
            titleContentColor = Color(0xFFFFE082),
            title = {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "قاری منتخب کریں (${allReciters.size} آوازیں)",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFFFFE082)
                            )
                            Text(
                                text = "Select Qari or Mufti for Surah & Ayah Recitation",
                                fontSize = 11.sp,
                                color = Color(0xFFA7F3D0)
                            )
                        }
                        IconButton(onClick = { showReciterPickerDialog = false }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFFFE082)
                            )
                        }
                    }
                }
            },
            text = {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(chunkedReciters) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pair.forEach { reciter ->
                                    val isSel = audioState.reciterId == reciter.id
                                    Surface(
                                        onClick = {
                                            appSettingsManager.setReciterId(reciter.id)
                                            quranViewModel.audioPlayer.setReciter(reciter.id)
                                            showReciterPickerDialog = false
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) Color(0xFFFFE082) else Color(0xFF064E3B),
                                        border = BorderStroke(
                                            width = if (isSel) 1.3.dp else 0.8.dp,
                                            color = if (isSel) Color.White else Color(0xFFD4AF37).copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = reciter.nameUrdu.ifBlank { reciter.nameEnglish },
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSel) Color(0xFF042817) else Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = reciter.styleBadge,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 10.5.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isSel) Color(0xFF065F46) else Color(0xFFFFE082),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = if (isSel) Icons.Filled.CheckCircle else Icons.Filled.VolumeUp,
                                                contentDescription = null,
                                                tint = if (isSel) Color(0xFF042817) else Color(0xFFFFE082),
                                                modifier = Modifier.size(15.dp)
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
            },
            confirmButton = {
                TextButton(onClick = { showReciterPickerDialog = false }) {
                    Text(
                        text = "بند کریں • Close",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFE082)
                    )
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = Color(0xFF042F1D),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF042F1D),
                                    Color(0xFF065F46),
                                    Color(0xFF0A4D2E)
                                )
                            )
                        )
                        .statusBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // ROW 1: Back + Full Surah Title Selector Pill + Mushaf Script Cycler + Search + Collapse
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
                                // Back Circle Pill in Emerald & Gold
                                Surface(
                                    onClick = onNavigateBack,
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFFFE082).copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("surah_reader_back_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back",
                                            tint = Color(0xFFFFF8DC),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                // Interactive Surah & Ayah Selector Pill (Emerald Glass + Golden Rim)
                                Surface(
                                    onClick = { showSurahAyahJumpSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF042817).copy(alpha = 0.82f),
                                    border = BorderStroke(1.1.dp, Color(0xFFFFE082).copy(alpha = 0.85f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("surah_reader_picker_pill")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Left: Surah Number + English Title + Compact Metadata
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "${surah?.number ?: surahNumber}. ${surah?.nameEnglish ?: "Surah $surahNumber"}",
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 13.5.sp,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Filled.ArrowDropDown,
                                                        contentDescription = "Select Surah or Ayah",
                                                        tint = Color(0xFFFFE082),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${surah?.translationEnglish ?: ""} • ${Char(0x2068)}${surah?.numberOfAyahs ?: 0} آیات${Char(0x2069)} • ${Char(0x2068)}پارہ ${surah?.juzStart ?: 1}${Char(0x2069)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.5.sp,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Color(0xFFA7F3D0),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        // Right Side: Ornate Arabic Surah Badge
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = Color(0xFF065F46),
                                            border = BorderStroke(0.9.dp, Color(0xFFFFE082))
                                        ) {
                                            Text(
                                                text = surah?.nameArabic ?: "",
                                                style = TextStyle(
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.5.sp,
                                                    textAlign = TextAlign.Right,
                                                    textDirection = TextDirection.Rtl,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFFFFE082),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(5.dp))

                            // Right Action Row in Upper Line: Instant-Touch Mushaf Style Cycler + Search + Collapse
                            val activePresetIndex = remember(activeMushafPreset.id) {
                                AVAILABLE_MUSHAF_TYPES.indexOfFirst { it.id == activeMushafPreset.id }.coerceAtLeast(0)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // 0. Instant-Touch Mushaf Script Cycler Pill in Upper Line (Cycles through 17 Mushaf scripts on every touch)
                                Surface(
                                    onClick = {
                                        val nextIndex = (activePresetIndex + 1) % AVAILABLE_MUSHAF_TYPES.size
                                        val nextPreset = AVAILABLE_MUSHAF_TYPES[nextIndex]
                                        appSettingsManager.setMushafType(nextPreset.id)
                                        showContinuousPageOverlay = nextPreset.isContinuousPageFlow
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF10B981),
                                    border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                    shadowElevation = 3.dp,
                                    modifier = Modifier.testTag("cycle_mushaf_script_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tune,
                                            contentDescription = "Tap to Change Mushaf Script",
                                            tint = Color(0xFF042817),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = activeMushafPreset.badgeUrdu,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFF042817),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                // 1. In-Surah Search Toggle
                                Surface(
                                    onClick = { showInSurahSearch = !showInSurahSearch },
                                    shape = CircleShape,
                                    color = if (showInSurahSearch) Color(0xFFFFE082) else Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("toggle_surah_search")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (showInSurahSearch) Icons.Filled.SearchOff else Icons.Filled.Search,
                                            contentDescription = "Search in Surah",
                                            tint = if (showInSurahSearch) Color(0xFF042F1D) else Color(0xFFFFF8DC),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // 2. Collapse / Expand Surah Header Card
                                Surface(
                                    onClick = { isSurahBannerCollapsed = !isSurahBannerCollapsed },
                                    shape = CircleShape,
                                    color = if (isSurahBannerCollapsed) Color(0xFFFFE082) else Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("toggle_surah_banner_collapse")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isSurahBannerCollapsed) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                                            contentDescription = "Collapse Surah Banner",
                                            tint = if (isSurahBannerCollapsed) Color(0xFF042F1D) else Color(0xFFFFF8DC),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // ROW 2: Clean Royal Feature Strip (15-Line Mushaf, 17-Mushaf Studio, WBW Studio, Translators, WBW, Tajweed, Font Size)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1a. Open in Physical 15-Line Mushaf Page Viewer Button
                            if (onOpenMushafPage != null) {
                                val surahStartPage = remember(surahNumber, readerState.ayahs) {
                                    readerState.ayahs.firstOrNull()?.page
                                        ?: com.example.data.dataset.JuzDataset.getStartPageForSurah(surahNumber)
                                }
                                Surface(
                                    onClick = { onOpenMushafPage(surahStartPage) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF042817).copy(alpha = 0.88f),
                                    border = BorderStroke(0.9.dp, Color(0xFFFFE082).copy(alpha = 0.85f)),
                                    modifier = Modifier.testTag("open_surah_in_mushaf_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MenuBook,
                                            contentDescription = "Physical Mushaf View",
                                            tint = Color(0xFFFFE082),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "15 لائن مصحف ورق",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // 1a-2. Open 17-Mushaf & Script Studio Dialog Chip
                            Surface(
                                onClick = { showMushafStudioDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF065F46),
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoStories,
                                        contentDescription = "17 Mushaf Studio",
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "١٧ قرآنی خطوط اسٹوڈیو (${activeMushafPreset.badgeUrdu})",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFFFFF8DC),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // 1b. Continuous Printed Mushaf Page Card Toggle
                            Surface(
                                onClick = { showContinuousPageOverlay = !showContinuousPageOverlay },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showContinuousPageOverlay) Color(0xFFFFE082) else Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (showContinuousPageOverlay) Color(0xFFFFF8DC) else Color(0xFFA7F3D0).copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (showContinuousPageOverlay) "مطبوعہ صفحہ: آن" else "مطبوعہ صفحہ",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (showContinuousPageOverlay) Color(0xFF042817) else Color(0xFFECFDF5),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // 2. Direct Translation Selector Pills (Brahui Dinpuri / Urdu Kanzul Iman / EN)
                            val currentTranslationMode = appSettings.translationLanguage
                            val currentTranslator = appSettings.urduTranslator
                            val quickTransOptions = remember {
                                listOf(
                                    Triple("Dinpuri", "براہوئی (مولانا عمر دین پوریؒ)", "Urdu"),
                                    Triple("Kanzul Iman", "اردو (کنزالایمان)", "Urdu"),
                                    Triple("English", "English", "English")
                                )
                            }
                            quickTransOptions.forEach { (translatorKey, labelText, langMode) ->
                                val isSelected = when (translatorKey) {
                                    "English" -> currentTranslationMode.equals("English", ignoreCase = true)
                                    "Kanzul Iman" -> !currentTranslationMode.equals("English", ignoreCase = true) &&
                                        (currentTranslator.contains("Kanzul", ignoreCase = true) || currentTranslator.contains("کنز", ignoreCase = true))
                                    else -> !currentTranslationMode.equals("English", ignoreCase = true) &&
                                        !currentTranslator.contains("Kanzul", ignoreCase = true) &&
                                        !currentTranslator.contains("کنز", ignoreCase = true)
                                }
                                Surface(
                                    onClick = {
                                        appSettingsManager.setShowTranslation(true)
                                        if (translatorKey == "English") {
                                            appSettingsManager.setTranslationLanguage("English")
                                        } else {
                                            appSettingsManager.setTranslationLanguage(langMode)
                                            appSettingsManager.setUrduTranslator(translatorKey)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) Color(0xFF10B981) else Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        0.9.dp,
                                        if (isSelected) Color(0xFFFFE082) else Color(0xFFA7F3D0).copy(alpha = 0.45f)
                                    ),
                                    modifier = if (translatorKey == "Dinpuri") Modifier.testTag("toggle_translation_mode") else Modifier
                                ) {
                                    Text(
                                        text = labelText,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        ),
                                        color = if (isSelected) Color(0xFF042817) else Color(0xFFECFDF5),
                                        maxLines = 1
                                    )
                                }
                            }

                            // 3. Word-by-Word Quick Toggle
                            Surface(
                                onClick = { appSettingsManager.setWordByWord(!appSettings.wordByWord) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (appSettings.wordByWord)
                                    Color(0xFF10B981)
                                else
                                    Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (appSettings.wordByWord) Color(0xFFFFE082) else Color(0xFFA7F3D0).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("toggle_wbw_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Layers,
                                        contentDescription = null,
                                        tint = if (appSettings.wordByWord) Color(0xFF042817) else Color(0xFFECFDF5),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (appSettings.wordByWord) "لفظی ترجمہ: آن" else "لفظی ترجمہ",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (appSettings.wordByWord) Color(0xFF042817) else Color(0xFFECFDF5)
                                    )
                                }
                            }

                            // 3B. Word-by-Word Audio & Voice Recognition Studio Chip
                            Surface(
                                onClick = { showSurahWbwStudio = true },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0284C7),
                                border = BorderStroke(0.9.dp, Color(0xFFFFE082)),
                                modifier = Modifier.testTag("open_wbw_audio_studio_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = Color(0xFFFFE082),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "لفظ بہ لفظ آڈیو و پہچان",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // 4. Tajweed Color Rules Quick Toggle
                            Surface(
                                onClick = { appSettingsManager.setTajweedColors(!appSettings.tajweedColors) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (appSettings.tajweedColors)
                                    Color(0xFFFFE082)
                                else
                                    Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (appSettings.tajweedColors) Color.White else Color(0xFFA7F3D0).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("toggle_tajweed_chip")
                            ) {
                                Text(
                                    text = if (appSettings.tajweedColors) "تجوید رنگ: آن" else "تجوید رنگ",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (appSettings.tajweedColors) Color(0xFF042817) else Color(0xFFECFDF5),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            // 5. Hifz Mode Quick Toggle
                            Surface(
                                onClick = { appSettingsManager.setHifzMode(!appSettings.hifzMode) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (appSettings.hifzMode)
                                    Color(0xFFFFE082)
                                else
                                    Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (appSettings.hifzMode) Color.White else Color(0xFFA7F3D0).copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("toggle_hifz_chip")
                            ) {
                                Text(
                                    text = if (appSettings.hifzMode) "حفظ موڈ: آن" else "حفظ موڈ",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (appSettings.hifzMode) Color(0xFF042817) else Color(0xFFECFDF5),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            // 6. Quick Font Size A- / A+ Controls
                            Surface(
                                onClick = {
                                    appSettingsManager.setArabicFontSize((appSettings.arabicFontSize - 2).coerceAtLeast(18))
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "A-",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFE082),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    appSettingsManager.setArabicFontSize((appSettings.arabicFontSize + 2).coerceAtMost(44))
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "A+",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFE082),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Expandable In-Surah Search & Ayah Number Quick Jump Bar
                        AnimatedVisibility(
                            visible = showInSurahSearch,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFFDF8),
                                border = BorderStroke(1.dp, Color(0xFFFFE082))
                            ) {
                                OutlinedTextField(
                                    value = inSurahSearchQuery,
                                    onValueChange = { inSurahSearchQuery = it },
                                    placeholder = {
                                        Text(
                                            text = "اس سورت میں لفظ تلاش کریں یا آیت نمبر لکھیں (مثلاً 5)...",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.sp
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = Color(0xFF065F46)
                                        )
                                    },
                                    trailingIcon = {
                                        if (inSurahSearchQuery.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "${displayedAyahs.size} آیات",
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    color = Color(0xFF065F46),
                                                    modifier = Modifier.padding(end = 6.dp)
                                                )
                                                IconButton(onClick = { inSurahSearchQuery = "" }) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Clear")
                                                }
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            inSurahSearchQuery.trim().toIntOrNull()?.let { aNum ->
                                                scrollToAyahNumber(aNum)
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("in_surah_search_input")
                                )
                            }
                        }
                    }

                    // Golden Bottom Hairline Divider for Emerald Top Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFD4AF37).copy(alpha = 0.4f),
                                        Color(0xFFFFE082),
                                        Color(0xFFD4AF37).copy(alpha = 0.4f)
                                    )
                                )
                            )
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                if (audioState.isPlaying || audioState.isBuffering || audioState.isPaused) {
                    AudioPlayerFloatingBar(
                        playbackState = audioState,
                        surahName = audioState.currentSurahNameEn.ifBlank { surah?.nameEnglish ?: "Surah ${audioState.currentSurah}" },
                        onTogglePlayPause = { quranViewModel.audioPlayer.togglePlayPause() },
                        onStop = { quranViewModel.audioPlayer.stop() },
                        onPreviousAyah = { quranViewModel.audioPlayer.playPreviousAyah() },
                        onNextAyah = { quranViewModel.audioPlayer.playNextAyah() },
                        onSeekFraction = { frac -> quranViewModel.audioPlayer.seekToFraction(frac) },
                        onSelectReciter = { recId ->
                            appSettingsManager.setReciterId(recId)
                            quranViewModel.audioPlayer.setReciter(recId)
                        },
                        onCycleSpeed = { quranViewModel.audioPlayer.cyclePlaybackSpeed() },
                        onCycleRepeat = {
                            quranViewModel.audioPlayer.cycleRepeatMode()
                            appSettingsManager.setRepeatMode(quranViewModel.audioPlayer.playbackState.value.repeatMode)
                        },
                        onToggleUrdu = { quranViewModel.audioPlayer.toggleUrduAfterArabic() },
                        onToggleAutoAdvance = {
                            quranViewModel.audioPlayer.toggleAutoAdvance()
                            appSettingsManager.setAutoAdvance(quranViewModel.audioPlayer.playbackState.value.autoAdvance)
                        },
                        onPlayFullSurah = {
                            appSettingsManager.setAutoAdvance(true)
                            appSettingsManager.setRepeatMode(1)
                            val startAyah = if (audioState.currentSurah == surahNumber && audioState.currentAyah > 0) {
                                audioState.currentAyah
                            } else {
                                1
                            }
                            quranViewModel.audioPlayer.playSurahFromStart(surahNumber, startAyah)
                        }
                    )
                }

                // Royal Emerald Green Reader Bottom Navigation Bar
                Surface(
                    color = Color(0xFF042F1D),
                    border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.8f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF042F1D),
                                        Color(0xFF065F46),
                                        Color(0xFF042F1D)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous Surah
                        Surface(
                            onClick = {
                                if (surahNumber > 1) onNavigateToSurah(surahNumber - 1, 1)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Color(0xFFA7F3D0).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SkipPrevious,
                                    contentDescription = "Previous Surah",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "پچھلی سورت",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFECFDF5)
                                )
                            }
                        }

                        // Jump to Ayah
                        Surface(
                            onClick = { showSurahAyahJumpSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FormatListNumbered,
                                    contentDescription = "Jump to Ayah",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "آیت پر جائیں",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFFFF8DC)
                                )
                            }
                        }

                        // Quick Word-by-Word Studio Button in Bottom Bar
                        Surface(
                            onClick = { showSurahWbwStudio = true },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0284C7).copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, Color(0xFFFFE082).copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RecordVoiceOver,
                                    contentDescription = "Word by Word Studio",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "لفظی اسٹوڈیو",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color.White
                                )
                            }
                        }

                        // Next Surah
                        Surface(
                            onClick = {
                                if (surahNumber < 114) onNavigateToSurah(surahNumber + 1, 1)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Color(0xFFA7F3D0).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "اگلی سورت",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFECFDF5)
                                )
                                Icon(
                                    imageVector = Icons.Filled.SkipNext,
                                    contentDescription = "Next Surah",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
        ) {
            // Surah Royal Illuminated Header Card (Advanced Right-Side Surah Calligraphy & Left Controls)
            item {
                val isPlayingCurrentSurah = (audioState.isPlaying || audioState.isBuffering) &&
                        audioState.currentSurah == surahNumber
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.Transparent
                    ),
                    border = BorderStroke(
                        1.3.dp,
                        Brush.horizontalGradient(
                            listOf(Gold400, Color(0xFFFFE082), Gold500)
                        )
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF042415),
                                        Color(0xFF0B462B),
                                        Color(0xFF06321E)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Main Split Row: Left (English Title + Metadata + Play & Qari Controls) | Right (Ornate Arabic Surah Calligraphy Emblem)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // LEFT SIDE: Surah Info + Play Audio + Qari Switcher
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // English Title & Meaning
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Gold500.copy(alpha = 0.25f),
                                        border = BorderStroke(0.8.dp, Color(0xFFFFE082))
                                    ) {
                                        Text(
                                            text = "#${surah?.number ?: surahNumber}",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFE082)
                                        )
                                    }
                                    Text(
                                        text = "${surah?.nameEnglish ?: ""} • ${surah?.translationEnglish ?: ""}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Revelation, Ayahs & Juz Pill Row
                                val revLabel = if (surah?.revelationType == RevelationType.MEDINAN) "Madani (مدنی)" else "Makki (مکی)"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "$revLabel • ${Char(0x2068)}${surah?.numberOfAyahs ?: 0} آیات${Char(0x2069)} • ${Char(0x2068)}پارہ ${surah?.juzStart ?: 1}${Char(0x2069)}",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Gold300,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Action Row: 1-Tap Play Full Surah + All-24 Qari/Mufti Picker + WBW Studio
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Sleek 1-Tap Play Full Surah Pill
                                    Surface(
                                        onClick = {
                                            if (isPlayingCurrentSurah) {
                                                quranViewModel.audioPlayer.togglePlayPause()
                                            } else {
                                                appSettingsManager.setAutoAdvance(true)
                                                appSettingsManager.setRepeatMode(1)
                                                quranViewModel.audioPlayer.playSurahFromStart(surahNumber, 1)
                                            }
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isPlayingCurrentSurah) Gold500 else Color(0xFF065F46),
                                        border = BorderStroke(0.9.dp, Color(0xFFFFE082)),
                                        modifier = Modifier.testTag("play_full_surah_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingCurrentSurah) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                                                contentDescription = "Play Surah",
                                                tint = if (isPlayingCurrentSurah) Color(0xFF072B19) else Color(0xFFFFE082),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isPlayingCurrentSurah) "مکمل تلاوت جاری (${audioState.currentAyah}/${surah?.numberOfAyahs ?: audioState.totalAyahsInSurah})" else "مکمل سورۃ سنیں",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isPlayingCurrentSurah) Color(0xFF072B19) else Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // Arabic + Urdu: after each Arabic ayah, its Urdu translation (Shamshad Ali Khan)
                                    com.example.ui.components.UrduTranslationPill(player = quranViewModel.audioPlayer)

                                    // Feature #17: save this surah for offline listening (selected reciter)
                                    com.example.ui.components.SurahDownloadPill(
                                        player = quranViewModel.audioPlayer,
                                        surah = surahNumber,
                                        reciterId = audioState.reciterId
                                    )

                                    // 2. All-24 Qari & Mufti Selector Pill (Opens 2-Column Picker Dialog)
                                    Surface(
                                        onClick = { showReciterPickerDialog = true },
                                        shape = RoundedCornerShape(9.dp),
                                        color = Color(0xFF042817).copy(alpha = 0.85f),
                                        border = BorderStroke(0.9.dp, Gold400.copy(alpha = 0.75f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.RecordVoiceOver,
                                                contentDescription = "Select Qari or Mufti",
                                                tint = Gold300,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = audioState.reciterNameUrdu.ifBlank { audioState.reciterName.substringBefore(" ") },
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFFFFE082),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Icon(
                                                imageVector = Icons.Filled.ArrowDropDown,
                                                contentDescription = null,
                                                tint = Color(0xFFFFE082),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }

                                    // 3. Word-by-Word Mufti Studio Launch Pill
                                    Surface(
                                        onClick = { showSurahWbwStudio = true },
                                        shape = RoundedCornerShape(9.dp),
                                        color = Color(0xFF0284C7).copy(alpha = 0.9f),
                                        border = BorderStroke(0.8.dp, Color(0xFFBAE6FD))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Mic,
                                                contentDescription = "WBW Studio",
                                                tint = Color(0xFFFFE082),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "لفظی اسٹوڈیو",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // RIGHT SIDE: Royal Illuminated Surah Calligraphy Emblem (Set on Right Side!)
                            AnimatedVisibility(
                                visible = !isSurahBannerCollapsed,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF031A0F).copy(alpha = 0.82f),
                                    border = BorderStroke(
                                        1.2.dp,
                                        Brush.linearGradient(
                                            listOf(Gold400, Color(0xFFFFE082), Gold500)
                                        )
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        val calligraphyTitle = remember(surah?.number) {
                                            surah?.number?.let { getSurahCalligraphyGlyph(it) } ?: ""
                                        }
                                        if (calligraphyTitle.isNotBlank()) {
                                            Text(
                                                text = calligraphyTitle,
                                                style = TextStyle(
                                                    fontFamily = SurahNamesFontFamily,
                                                    fontSize = 28.sp,
                                                    textAlign = TextAlign.Right,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFFFFE082),
                                                textAlign = TextAlign.Right,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = surah?.nameArabic ?: "",
                                            style = TextStyle(
                                                fontSize = if (calligraphyTitle.isNotBlank()) 15.sp else 24.sp,
                                                fontFamily = AmiriQuranFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Right,
                                                textDirection = TextDirection.Rtl,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = if (calligraphyTitle.isNotBlank()) Gold300 else Color(0xFFFFE082),
                                            textAlign = TextAlign.Right,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (readerState.isLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = Gold400
                            )
                        }

                        // Bismillah (Except for Surah 1 Al-Fatihah and Surah 9 At-Tawbah) — Aligned Right Side!
                        if (surahNumber != 1 && surahNumber != 9) {
                            CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.28f),
                                    border = BorderStroke(0.9.dp, Gold400.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                        style = TextStyle(
                                            fontFamily = activeMushafPreset.fontFamily,
                                            fontWeight = if (appSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = ((appSettings.arabicFontSize * 0.85f).coerceIn(19f, 30f) * activeMushafPreset.fontSizeScale).sp,
                                            textAlign = TextAlign.Right,
                                            textDirection = TextDirection.Rtl,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        textAlign = TextAlign.Right,
                                        color = Color(0xFFFFF8DC)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Continuous Printed Mushaf Book Page Flow Card
            if (showContinuousPageOverlay && readerState.ayahs.isNotEmpty()) {
                item {
                    ContinuousMushafPageFlowCard(
                        surahNameArabic = surah?.nameArabic ?: "سورة",
                        surahNameEnglish = surah?.nameEnglish ?: "Surah $surahNumber",
                        ayahs = readerState.ayahs,
                        mushafType = appSettings.mushafType,
                        arabicFontSize = appSettings.arabicFontSize.toFloat(),
                        showTajweed = appSettings.tajweedColors,
                        playingAyahNumber = if (audioState.isPlaying && audioState.currentSurah == surahNumber) audioState.currentAyah else null,
                        onPlayAyah = { quranViewModel.playAyahAudio(it) },
                        onOpenTafsir = { quranViewModel.selectAyahForTafsir(it) }
                    )
                }
            }

            if (readerState.ayahs.isEmpty() && !readerState.isLoading) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Unable to load Surah verses",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Please check your internet connection or tap retry.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { quranViewModel.reloadCurrentSurah() },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Loading")
                            }
                        }
                    }
                }
            }

            // Ayahs List (Filtered by inSurahSearchQuery if active)
            items(
                items = displayedAyahs,
                key = { "${it.surahNumber}_${it.ayahNumber}" },
                contentType = { "ayah_card" }
            ) { ayah ->
                val isBookmarked = ayah.ayahNumber in bookmarkedAyahSet
                val isPlayingThisAyah = audioState.isPlaying &&
                        audioState.currentSurah == ayah.surahNumber &&
                        audioState.currentAyah == ayah.ayahNumber

                AyahItemCard(
                    ayah = ayah,
                    surahName = surah?.nameEnglish ?: "Surah",
                    isBookmarked = isBookmarked,
                    isPlayingAudio = isPlayingThisAyah,
                    showTransliteration = readerState.showTransliteration,
                    showKeyLessons = readerState.showKeyLessons,
                    arabicFontSize = appSettings.arabicFontSize.toFloat(),
                    translationFontSize = readerState.translationFontSize,
                    onPlayAudio = { quranViewModel.playAyahAudio(ayah) },
                    onOpenTafsir = { quranViewModel.selectAyahForTafsir(ayah) },
                    onToggleBookmark = { quranViewModel.toggleBookmark(ayah, isBookmarked) },
                    onAddNote = { quranViewModel.openNoteDialog(ayah) },
                    showArabic = appSettings.showArabic,
                    showTranslation = appSettings.showTranslation,
                    showWordByWord = appSettings.wordByWord,
                    wordByWordLanguage = appSettings.wordByWordLanguage,
                    mushafType = appSettings.mushafType,
                    translationLanguageMode = appSettings.translationLanguage,
                    urduTranslator = appSettings.urduTranslator,
                    showTajweed = appSettings.tajweedColors,
                    hifzMode = appSettings.hifzMode,
                    onAskAiAboutAyah = onNavigateToAgent?.let { nav ->
                        {
                            nav("سورۃ ${surah?.nameEnglish ?: "Surah"} (${surah?.number ?: 1}:${ayah.ayahNumber}) کی مکمل تفسیر، شانِ نزول، لغوی تحقیق اور عملی اسباق بیان کریں:\n\"${ayah.textArabic}\"")
                        }
                    }
                )
            }

            // Surah Bottom Navigation: Previous / Next Surah
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (surahNumber > 1) {
                        val prevSurah = quranViewModel.allSurahs.find { it.number == surahNumber - 1 }
                        OutlinedButton(
                            onClick = { onNavigateToSurah(surahNumber - 1, 1) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Filled.ChevronLeft, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = prevSurah?.let { "${it.number}. ${it.nameArabic}" } ?: "Surah ${surahNumber - 1}",
                                fontFamily = AmiriQuranFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (surahNumber < 114) {
                        val nextSurah = quranViewModel.allSurahs.find { it.number == surahNumber + 1 }
                        Button(
                            onClick = { onNavigateToSurah(surahNumber + 1, 1) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = nextSurah?.let { "${it.number}. ${it.nameArabic}" } ?: "Surah ${surahNumber + 1}",
                                fontFamily = AmiriQuranFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }
        }

        // Tafsir Bottom Sheet
        if (readerState.isTafsirSheetOpen && readerState.selectedAyahForTafsir != null) {
            val selectedAyah = readerState.selectedAyahForTafsir!!
            com.example.ui.components.TafsirBottomSheet(
                ayah = selectedAyah,
                surah = surah,
                selectedScholar = readerState.selectedScholar,
                liveTafsirText = readerState.currentTafsirText,
                isTafsirLoading = readerState.isTafsirLoading,
                currentLanguage = readerState.tafsirLanguageMode,
                systemMode = readerState.tafsirSystemMode,
                onSystemModeChanged = { quranViewModel.setTafsirSystemMode(it) },
                onLanguageChanged = { quranViewModel.setTafsirLanguageMode(it) },
                onRefreshTafsir = { quranViewModel.refreshTafsirForCurrentAyah() },
                onSelectScholar = { quranViewModel.selectScholar(it) },
                onNavigateSurah = { nextSurahNum ->
                    quranViewModel.navigateSurahInTafsir(nextSurahNum)
                },
                onNavigateAyah = { delta ->
                    quranViewModel.navigateAyahInTafsir(delta)
                },
                onDismiss = { quranViewModel.setTafsirSheetOpen(false) },
                onAskAi = onNavigateToAgent?.let { nav ->
                    { query ->
                        quranViewModel.setTafsirSheetOpen(false)
                        nav(query)
                    }
                },
                onAddNote = {
                    quranViewModel.openNoteDialog(selectedAyah)
                },
                onOpenPrintedPages = onOpenTafsirPdf?.let { open ->
                    { bookKey, surahNum ->
                        quranViewModel.setTafsirSheetOpen(false)
                        open(bookKey, surahNum)
                    }
                }
            )
        }

        // Add Personal Reflection Note Dialog
        if (readerState.isNoteDialogOpen && readerState.noteTargetAyah != null) {
            AddNoteDialog(
                ayah = readerState.noteTargetAyah!!,
                surahName = surah?.nameEnglish ?: "Surah",
                onDismiss = { quranViewModel.closeNoteDialog() },
                onSave = { title, content, scholar ->
                    quranViewModel.saveAyahNote(title, content, scholar)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderSurahAyahJumpBottomSheet(
    allSurahs: List<Surah>,
    currentSurah: Surah,
    onJumpToSurahAndAyah: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") } // ALL, MAKKI, MADANI, POPULAR
    var tempSelectedSurah by remember { mutableStateOf(currentSurah) }
    val ayahRowState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val popularSurahNumbers = remember { setOf(1, 2, 3, 18, 36, 55, 56, 67, 78, 112, 113, 114) }

    val filteredSurahs = remember(allSurahs, searchQuery, selectedCategory) {
        val baseList = when (selectedCategory) {
            "MAKKI" -> allSurahs.filter { it.revelationType == RevelationType.MECCAN }
            "MADANI" -> allSurahs.filter { it.revelationType == RevelationType.MEDINAN }
            "POPULAR" -> allSurahs.filter { it.number in popularSurahNumbers }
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = Color(0xFFFFFDF8),
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Gold500.copy(alpha = 0.45f),
                                    Color(0xFF0A3D26),
                                    Gold500.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Royal Emerald & Gold Illuminated Sheet Header Banner (Compact & Zero Truncation)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                border = BorderStroke(1.1.dp, Gold500.copy(alpha = 0.78f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF042014),
                                    Color(0xFF0A3D26),
                                    Color(0xFF125435)
                                )
                            )
                        )
                        .padding(horizontal = 11.dp, vertical = 8.dp),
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
                            color = Gold500.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = Gold300,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سورۃ اور آیت پر فوری جائیں",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            Text(
                                text = "Quick Surah & Ayah Navigator",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Gold300,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Gold500.copy(alpha = 0.2f),
                            border = BorderStroke(0.9.dp, Gold400.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "${filteredSurahs.size}/114",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Gold300,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Gold400.copy(alpha = 0.45f)),
                            modifier = Modifier.size(29.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = Gold300,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Luxury Warm Ivory Search Field (Compact Single-Line, Zero Collision)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .testTag("quick_jump_search_input"),
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    color = Color(0xFF06291A)
                ),
                placeholder = {
                    Text(
                        text = "Search Surah name or number • سورۃ تلاش کریں",
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 13.5.sp,
                        color = Color(0xFF5C6F63),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                },
                leadingIcon = {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0A3D26).copy(alpha = 0.1f),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFF0A3D26),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = Color(0xFF0A3D26),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFFDFBF4),
                    unfocusedContainerColor = Color(0xFFF7F3E8),
                    focusedBorderColor = Color(0xFF0A3D26),
                    unfocusedBorderColor = Gold500.copy(alpha = 0.55f),
                    focusedTextColor = Color(0xFF06291A),
                    unfocusedTextColor = Color(0xFF06291A),
                    cursorColor = Color(0xFF0A3D26)
                ),
                singleLine = true,
                shape = RoundedCornerShape(13.dp)
            )

            // 3. Category Filter Pills (All 114, Makki, Madani, Popular Surahs)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val filterTabs = listOf(
                    Triple("ALL", "تمام (114)", Icons.Filled.GridView),
                    Triple("POPULAR", "مشہور سورتیں", Icons.Filled.AutoAwesome),
                    Triple("MAKKI", "مکی (86)", Icons.Filled.Mosque),
                    Triple("MADANI", "مدنی (28)", Icons.Filled.LocationCity)
                )
                filterTabs.forEach { (key, labelUrdu, icon) ->
                    val isSelected = selectedCategory == key
                    Surface(
                        onClick = { selectedCategory = key },
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) Color(0xFF083622) else Color(0xFFF5F0E3),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Gold500 else Gold500.copy(alpha = 0.38f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) Gold300 else Color(0xFF0A3D26),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = labelUrdu,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Gold300 else Color(0xFF083622),
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                        }
                    }
                }
            }

            // 4. Dedicated Selected Surah & Ayah Selector Card (Compact & Zero BiDi Scrambling)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF6F1E3),
                border = BorderStroke(1.1.dp, Gold500.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Header inside Selected Surah Ayah Card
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
                                shape = RoundedCornerShape(9.dp),
                                color = Color(0xFF083622),
                                border = BorderStroke(1.dp, Gold400),
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tempSelectedSurah.number.toString(),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        color = Gold300,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = tempSelectedSurah.nameEnglish,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        color = Color(0xFF06291A),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF0A3D26).copy(alpha = 0.1f),
                                        border = BorderStroke(0.7.dp, Gold500.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "${tempSelectedSurah.numberOfAyahs} آیات",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A3D26),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            style = TextStyle(
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                                Text(
                                    text = "آیت نمبر منتخب کریں",
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF475D51),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tempSelectedSurah.nameArabic,
                                fontFamily = AmiriQuranFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Color(0xFF083622),
                                maxLines = 1,
                                softWrap = false
                            )

                            Surface(
                                onClick = { onJumpToSurahAndAyah(tempSelectedSurah.number, 1) },
                                shape = RoundedCornerShape(9.dp),
                                color = Color(0xFF083622),
                                border = BorderStroke(1.dp, Gold400)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "کھولیں",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Milestone Jumpers for Longer Surahs (e.g., > 25 Ayahs)
                    if (tempSelectedSurah.numberOfAyahs > 25) {
                        val milestones = remember(tempSelectedSurah.numberOfAyahs) {
                            buildList {
                                add(1)
                                listOf(25, 50, 100, 150, 200, 250).forEach { m ->
                                    if (m < tempSelectedSurah.numberOfAyahs) add(m)
                                }
                                add(tempSelectedSurah.numberOfAyahs)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "فوری جمپ:",
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A3D26),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(end = 2.dp),
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                )
                            )
                            milestones.forEach { mAyah ->
                                Surface(
                                    onClick = {
                                        coroutineScope.launch {
                                            ayahRowState.animateScrollToItem((mAyah - 1).coerceAtLeast(0))
                                        }
                                    },
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color(0xFFFFFDF8),
                                    border = BorderStroke(0.8.dp, Gold500.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = if (mAyah == tempSelectedSurah.numberOfAyahs) "آخری ($mAyah)" else "آیت $mAyah",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A3D26),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Horizontal Scrollable Ayah Pills
                    LazyRow(
                        state = ayahRowState,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items((1..tempSelectedSurah.numberOfAyahs).toList(), key = { it }) { ayahNum ->
                            val isFirstAyah = ayahNum == 1
                            Surface(
                                onClick = { onJumpToSurahAndAyah(tempSelectedSurah.number, ayahNum) },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isFirstAyah) Color(0xFF083622) else Color(0xFFFFFDF8),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFirstAyah) Gold400 else Gold500.copy(alpha = 0.55f)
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
                                        color = if (isFirstAyah) Gold300 else Color(0xFF083622),
                                        maxLines = 1,
                                        softWrap = false,
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. All 114 Surahs Luxury Mushaf List (Zero Vertical Stretching / Zero Extra Space)
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                items(filteredSurahs, key = { it.number }) { surahItem ->
                    val isCurrent = surahItem.number == tempSelectedSurah.number
                    val isMakki = surahItem.revelationType == RevelationType.MECCAN
                    Surface(
                        onClick = {
                            tempSelectedSurah = surahItem
                            onJumpToSurahAndAyah(surahItem.number, 1)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) Color(0xFFE9F4EC) else Color(0xFFFFFDF8),
                        border = BorderStroke(
                            if (isCurrent) 1.3.dp else 0.9.dp,
                            if (isCurrent) Gold500 else Gold500.copy(alpha = 0.35f)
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
                                // Royal Emerald & Gold Surah Number Medallion
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) Color(0xFF083622) else Color(0xFFF3EFE2),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrent) Gold400 else Gold500.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = surahItem.number.toString(),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            color = if (isCurrent) Gold300 else Color(0xFF083622),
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
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF06291A),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "• ${surahItem.translationEnglish}",
                                            fontSize = 11.sp,
                                            color = Color(0xFF5A6D61),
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
                                        // Concise Makki / Madani Badge (Never overflows horizontally)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isMakki)
                                                Gold500.copy(alpha = 0.16f)
                                            else
                                                Color(0xFF0A3D26).copy(alpha = 0.11f),
                                            border = BorderStroke(
                                                0.6.dp,
                                                if (isMakki) Gold500.copy(alpha = 0.5f) else Color(0xFF0A3D26).copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Text(
                                                text = if (isMakki) "مکی" else "مدنی",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMakki) Color(0xFF7A5901) else Color(0xFF0A3D26),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                style = TextStyle(
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                )
                                            )
                                        }

                                        Text(
                                            text = "${surahItem.numberOfAyahs} آیات",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3E5448),
                                            maxLines = 1,
                                            softWrap = false,
                                            style = TextStyle(
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )

                                        // Select Surah for Ayah Picker without closing sheet (Strict single line!)
                                        Surface(
                                            onClick = {
                                                tempSelectedSurah = surahItem
                                                coroutineScope.launch {
                                                    ayahRowState.scrollToItem(0)
                                                }
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isCurrent) Color(0xFF083622) else Color(0xFFF5F0E3),
                                            border = BorderStroke(
                                                0.7.dp,
                                                if (isCurrent) Gold400 else Gold500.copy(alpha = 0.45f)
                                            )
                                        ) {
                                            Text(
                                                text = if (isCurrent) "منتخب ✓" else "آیت چنیں",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) Gold300 else Color(0xFF0A3D26),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                style = TextStyle(
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                )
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
                                    color = Color(0xFF083622),
                                    maxLines = 1,
                                    softWrap = false
                                )

                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrent) Color(0xFF083622) else Color(0xFFF3EFE2),
                                    border = BorderStroke(0.8.dp, Gold500.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = null,
                                            tint = if (isCurrent) Gold300 else Color(0xFF083622),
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

