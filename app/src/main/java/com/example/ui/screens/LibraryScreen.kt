package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.ui.components.AdvancedAsmaUlHusnaContent
import com.example.ui.components.AdvancedSajdahVersesContent
import com.example.ui.components.JuzSelectionBottomSheet
import com.example.ui.components.SurahCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.StudyViewModel

private val LibEmeraldDark = Color(0xFF052417)
private val LibEmeraldMid = Color(0xFF0A3D28)
private val LibGold = Color(0xFFD4AF37)
private val LibGoldBright = Color(0xFFFFE082)
private val LibWarmIvory = Color(0xFFFFFDF8)
private val LibCreamBg = Color(0xFFF6F1E3)
private val LibVerseJumpRegex = Regex("""^\s*(\d{1,3})\s*[:/-]\s*(\d{1,3})\s*$""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    quranViewModel: QuranViewModel,
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val uiState by quranViewModel.surahListState.collectAsState()
    val bookmarks by quranViewModel.bookmarks.collectAsState()
    val notes by studyViewModel.notes.collectAsState()
    val readingProgress by quranViewModel.readingProgress.collectAsState()
    val playbackState by quranViewModel.audioPlayer.playbackState.collectAsState()

    var isJuzSheetOpen by remember { mutableStateOf(false) }

    val bookmarkedSurahSet = remember(bookmarks) {
        bookmarks.mapTo(HashSet()) { it.surahNumber }
    }
    val surahByNumber = remember {
        quranViewModel.allSurahs.associateBy { it.number }
    }

    val parsedVerseJump: Pair<Int, Int>? = remember(uiState.searchQuery) {
        val match = LibVerseJumpRegex.find(uiState.searchQuery)
        if (match != null) {
            val sNum = match.groupValues[1].toIntOrNull()
            val aNum = match.groupValues[2].toIntOrNull()
            val surah = if (sNum != null) surahByNumber[sNum] else null
            if (surah != null && aNum != null && aNum >= 1) {
                Pair(surah.number, aNum.coerceAtMost(surah.numberOfAyahs))
            } else null
        } else null
    }

    BackHandler(enabled = selectedTab != 0 || onNavigateBack != null) {
        if (selectedTab != 0) {
            selectedTab = 0
        } else {
            onNavigateBack?.invoke()
        }
    }

    if (isJuzSheetOpen) {
        JuzSelectionBottomSheet(
            allJuz = quranViewModel.allJuz,
            selectedJuz = uiState.selectedJuz,
            onSelectJuz = { quranViewModel.setJuzFilter(it) },
            onDismiss = { isJuzSheetOpen = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = LibCreamBg,
        topBar = {
            // Royal Emerald & Gold Header Bar
            Surface(
                color = LibEmeraldDark,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(LibEmeraldDark, LibEmeraldMid, LibEmeraldDark)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (selectedTab != 0 || onNavigateBack != null) {
                            Surface(
                                onClick = {
                                    if (selectedTab != 0) {
                                        selectedTab = 0
                                    } else {
                                        onNavigateBack?.invoke()
                                    }
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.9.dp, LibGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("library_back_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = LibGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else if (onOpenDrawer != null) {
                            Surface(
                                onClick = onOpenDrawer,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.9.dp, LibGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Open Sidebar Menu",
                                        tint = LibGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LibGold.copy(alpha = 0.18f))
                                .border(1.dp, LibGold, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalLibrary,
                                contentDescription = null,
                                tint = LibGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quran Library • اسلامی لائبریری",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = LibGoldBright,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "114 Surahs • 30 Juz • 15 Sajdahs • 99 Names • 7 Tafsirs",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onOpenDrawer != null && (selectedTab != 0 || onNavigateBack != null)) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = onOpenDrawer,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.10f),
                            border = BorderStroke(0.9.dp, LibGold.copy(alpha = 0.65f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = "Open Sidebar Menu",
                                    tint = LibGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sleek Compact Royal Tab Strip
            val tabs = listOf(
                Triple(0, "Surahs (114)", Icons.Filled.MenuBook),
                Triple(1, "30 Juz", Icons.Filled.AutoStories),
                Triple(2, "15 Sajdahs", Icons.Filled.VolunteerActivism),
                Triple(3, "99 Names", Icons.Filled.Stars),
                Triple(4, "Saved (${bookmarks.size})", Icons.Filled.Bookmark),
                Triple(5, "7 Tafsirs", Icons.Filled.School)
            )
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LibCreamBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(tabs, key = { it.first }) { (index, title, icon) ->
                    val isSelected = selectedTab == index
                    Surface(
                        onClick = { selectedTab = index },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LibEmeraldDark else LibWarmIvory,
                        border = BorderStroke(
                            if (isSelected) 1.2.dp else 0.8.dp,
                            if (isSelected) LibGold else LibGold.copy(alpha = 0.5f)
                        ),
                        shadowElevation = if (isSelected) 2.dp else 0.5.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) LibGoldBright else LibEmeraldMid,
                                modifier = Modifier.size(13.5.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) LibGoldBright else LibEmeraldDark,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // All 114 Surahs Tab
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Royal Continue Reading & Instant Audio Quick Banner
                        if (uiState.searchQuery.isBlank() && readingProgress != null) {
                            val lastSurah = readingProgress?.lastSurahNumber ?: 1
                            val lastAyah = readingProgress?.lastAyahNumber ?: 1
                            val lastSurahObj = remember(lastSurah) { quranViewModel.allSurahs.find { it.number == lastSurah } }
                            val isPlayingLast = playbackState.isPlaying && playbackState.currentSurah == lastSurah

                            Card(
                                onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = LibEmeraldDark),
                                border = BorderStroke(1.2.dp, LibGold),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_continue_reading")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(LibEmeraldDark, LibEmeraldMid, LibEmeraldDark)
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            onClick = {
                                                if (isPlayingLast) {
                                                    quranViewModel.audioPlayer.togglePlayPause()
                                                } else {
                                                    quranViewModel.audioPlayer.playSurahContinuous(
                                                        surahNumber = lastSurah,
                                                        startAyah = lastAyah,
                                                        totalAyahsInSurah = lastSurahObj?.numberOfAyahs ?: 7
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            color = LibGold.copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, LibGold),
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlayingLast) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = "Play Surah",
                                                    tint = LibGoldBright,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(9.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Continue Reading • تلاوت جاری رکھیں",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = LibGoldBright,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "${lastSurahObj?.nameEnglish ?: "Surah $lastSurah"} • Ayah $lastAyah",
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (lastSurahObj != null) {
                                            Text(
                                                text = lastSurahObj.nameArabic,
                                                style = TextStyle(
                                                    fontFamily = UthmanicHafsFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = LibGoldBright,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LibGold,
                                            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "Resume",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 10.5.sp
                                                ),
                                                color = LibEmeraldDark,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Upgraded Warm Ivory & Gold Search Bar (with Direct Ayah Jump support)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LibWarmIvory,
                            border = BorderStroke(1.1.dp, LibGold.copy(alpha = 0.65f)),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("library_search_field")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Search",
                                    tint = LibEmeraldMid,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (uiState.searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search Surah, number or Ayah (e.g. 2:255, Yasin, 36)...",
                                            fontSize = 12.sp,
                                            color = Color(0xFF6B7280),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = { quranViewModel.updateSearchQuery(it) },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LibEmeraldDark
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (parsedVerseJump != null) {
                                    Surface(
                                        onClick = { onNavigateToSurah(parsedVerseJump.first, parsedVerseJump.second) },
                                        shape = RoundedCornerShape(7.dp),
                                        color = LibEmeraldDark,
                                        border = BorderStroke(0.7.dp, LibGold)
                                    ) {
                                        Text(
                                            text = "Go ${parsedVerseJump.first}:${parsedVerseJump.second} →",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LibGoldBright,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { quranViewModel.updateSearchQuery("") },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(15.dp),
                                            tint = Color(0xFF4B5563)
                                        )
                                    }
                                }
                            }
                        }

                        // Unified Filters & Popular Surahs Horizontal Bar
                        val quickSurahs = remember {
                            listOf(
                                Triple(36, "Yasin", "يس"),
                                Triple(67, "Al-Mulk", "الملك"),
                                Triple(18, "Al-Kahf", "الكهف"),
                                Triple(55, "Ar-Rahman", "الرحمن"),
                                Triple(56, "Al-Waqi'ah", "الواقعة"),
                                Triple(114, "An-Nas", "الناس")
                            )
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Filter: All
                            item {
                                val isSelected = uiState.selectedRevelation == null && uiState.selectedJuz == null
                                Surface(
                                    onClick = {
                                        quranViewModel.setRevelationFilter(null)
                                        quranViewModel.setJuzFilter(null)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LibEmeraldDark else LibWarmIvory,
                                    border = BorderStroke(0.9.dp, if (isSelected) LibGold else LibGold.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "All (114)",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isSelected) LibGoldBright else LibEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Filter: Makki
                            item {
                                val isSelected = uiState.selectedRevelation == RevelationType.MECCAN
                                Surface(
                                    onClick = {
                                        val newFilter = if (isSelected) null else RevelationType.MECCAN
                                        quranViewModel.setRevelationFilter(newFilter)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LibEmeraldDark else LibWarmIvory,
                                    border = BorderStroke(0.9.dp, if (isSelected) LibGold else LibGold.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Mosque,
                                            contentDescription = null,
                                            modifier = Modifier.size(11.dp),
                                            tint = if (isSelected) LibGoldBright else LibEmeraldMid
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Makki (87)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = if (isSelected) LibGoldBright else LibEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Filter: Madani
                            item {
                                val isSelected = uiState.selectedRevelation == RevelationType.MEDINAN
                                Surface(
                                    onClick = {
                                        val newFilter = if (isSelected) null else RevelationType.MEDINAN
                                        quranViewModel.setRevelationFilter(newFilter)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LibEmeraldDark else LibWarmIvory,
                                    border = BorderStroke(0.9.dp, if (isSelected) LibGold else LibGold.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(11.dp),
                                            tint = if (isSelected) LibGoldBright else Color(0xFF0369A1)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Madani (27)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            ),
                                            color = if (isSelected) LibGoldBright else LibEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Filter: Juz / Para Filter
                            item {
                                val isSelected = uiState.selectedJuz != null
                                Surface(
                                    onClick = { isJuzSheetOpen = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) LibEmeraldDark else LibWarmIvory,
                                    border = BorderStroke(0.9.dp, if (isSelected) LibGold else LibGold.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (uiState.selectedJuz != null) "Para ${uiState.selectedJuz}" else "Para Filter",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isSelected) LibGoldBright else LibEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Quick Popular Surahs (when search is empty)
                            if (uiState.searchQuery.isBlank()) {
                                items(quickSurahs) { (num, name, arabic) ->
                                    Surface(
                                        onClick = { onNavigateToSurah(num, 1) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = LibWarmIvory,
                                        border = BorderStroke(0.9.dp, LibGold.copy(alpha = 0.5f)),
                                        modifier = Modifier.testTag("quick_surah_$num")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "$num. $name",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = LibEmeraldDark,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = arabic,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                ),
                                                color = Color(0xFF78530D),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.filteredSurahs.isEmpty()) {
                            // Empty Search State
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SearchOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = LibEmeraldMid.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Surahs Found",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LibEmeraldDark
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "No match for \"${uiState.searchQuery}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF5A655E)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                FilledTonalButton(
                                    onClick = {
                                        quranViewModel.updateSearchQuery("")
                                        quranViewModel.setRevelationFilter(null)
                                        quranViewModel.setJuzFilter(null)
                                    }
                                ) {
                                    Text("Reset Filters")
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(top = 2.dp, bottom = 92.dp)
                            ) {
                                items(
                                    items = uiState.filteredSurahs,
                                    key = { it.number },
                                    contentType = { "surah_card" }
                                ) { surah ->
                                    val isBookmarked = surah.number in bookmarkedSurahSet
                                    val isPlayingThisSurah = playbackState.isPlaying && playbackState.currentSurah == surah.number
                                    SurahCard(
                                        surah = surah,
                                        isBookmarked = isBookmarked,
                                        onClick = { onNavigateToSurah(surah.number, 1) },
                                        modifier = Modifier.testTag("library_surah_${surah.number}"),
                                        isPlayingSurah = isPlayingThisSurah,
                                        onPlaySurahAudio = {
                                            if (isPlayingThisSurah) {
                                                quranViewModel.audioPlayer.togglePlayPause()
                                            } else {
                                                quranViewModel.audioPlayer.playSurahContinuous(
                                                    surahNumber = surah.number,
                                                    startAyah = 1,
                                                    totalAyahsInSurah = surah.numberOfAyahs
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // 30 Juz / Paras Tab (Royal Warm Ivory & Gold Cards)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 92.dp)
                    ) {
                        items(quranViewModel.allJuz, key = { it.number }) { juz ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onNavigateToSurah(juz.startSurahNumber, juz.startAyah)
                                    }
                                    .testTag("juz_card_${juz.number}"),
                                shape = RoundedCornerShape(15.dp),
                                colors = CardDefaults.cardColors(containerColor = LibWarmIvory),
                                border = BorderStroke(1.1.dp, LibGold.copy(alpha = 0.6f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(LibEmeraldDark, LibEmeraldMid)
                                                    )
                                                )
                                                .border(1.dp, LibGold, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${juz.number}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LibGoldBright
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(11.dp))

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Para ${juz.number} • ${juz.nameTransliteration}",
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LibEmeraldDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Starts at ${juz.startSurahName} (Ayah ${juz.startAyah})",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                                color = Color(0xFF5A655E),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = juz.nameArabic,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = AmiriQuranFontFamily,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = LibEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = LibGold.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "${juz.surahsIncluded.size} Surahs • P.${juz.startPage}",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = Color(0xFF78530D),
                                                fontWeight = FontWeight.Bold,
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

                2 -> {
                    // TAB 2: 15 Sajdah Verses
                    AdvancedSajdahVersesContent(
                        onSelectSajdah = onNavigateToSurah,
                        onClose = null,
                        showModalHeader = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                3 -> {
                    // TAB 3: 99 NAMES OF ALLAH
                    AdvancedAsmaUlHusnaContent(
                        onClose = null,
                        showModalHeader = false,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                4 -> {
                    // Saved Items (Bookmarks & Reflections)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                    ) {
                        if (bookmarks.isEmpty() && notes.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = LibWarmIvory),
                                    border = BorderStroke(1.1.dp, LibGold.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 24.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(CircleShape)
                                                .background(LibEmeraldDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                modifier = Modifier.size(28.dp),
                                                tint = LibGoldBright
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "No saved bookmarks yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = LibEmeraldDark
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap the bookmark icon on any Ayah while reading to save it here for quick reference.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF5A655E),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { b ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToSurah(b.surahNumber, b.ayahNumber) },
                                    shape = RoundedCornerShape(15.dp),
                                    colors = CardDefaults.cardColors(containerColor = LibWarmIvory),
                                    border = BorderStroke(1.1.dp, LibGold.copy(alpha = 0.6f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(LibEmeraldDark)
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Bookmark,
                                                    contentDescription = null,
                                                    tint = LibGoldBright,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${b.surahName} • Ayah ${b.ayahNumber}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LibGoldBright
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = LibGold.copy(alpha = 0.22f),
                                                border = BorderStroke(0.6.dp, LibGold)
                                            ) {
                                                Text(
                                                    text = "Open Ayah →",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = b.arabicText,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 18.sp,
                                                    lineHeight = 30.sp
                                                ),
                                                textAlign = TextAlign.Right,
                                                color = LibEmeraldDark,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            HorizontalDivider(
                                                modifier = Modifier.fillMaxWidth(),
                                                thickness = 0.6.dp,
                                                color = LibGold.copy(alpha = 0.35f)
                                            )
                                            Text(
                                                text = b.translationText,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp
                                                ),
                                                color = Color(0xFF374151)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    // Classical Scholars Tafsirs (Royal Emerald, Gold & Warm Ivory)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = LibEmeraldDark),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                border = BorderStroke(1.2.dp, LibGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(LibEmeraldDark, LibEmeraldMid, LibEmeraldDark)
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "تَفْسِيرُ القُرْآنِ العَظِيمِ",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = LibGoldBright
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "7 Classical & Contemporary Sunni Exegeses",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                color = Color.White.copy(alpha = 0.9f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(LibGold.copy(alpha = 0.22f))
                                                .border(1.dp, LibGold, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.School,
                                                contentDescription = null,
                                                tint = LibGoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(com.example.data.local.TafsirJsonStore.availableScholars(), key = { it.name }) { scholar ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = LibWarmIvory),
                                border = BorderStroke(1.1.dp, LibGold.copy(alpha = 0.6f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = scholar.scholarName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LibEmeraldDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = scholar.era,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = Color(0xFF78530D),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = LibEmeraldDark,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.8.dp, LibGold)
                                        ) {
                                            Text(
                                                text = scholar.arabicName,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = AmiriQuranFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = LibGoldBright,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        color = Color(0xFFE2EFE5),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.6.dp, Color(0xFF56B870).copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 9.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "مؤلف: ${scholar.authorUrdu} (${scholar.eraUrdu}) • منہج: ${scholar.focusUrdu}",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 20.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                    textAlign = TextAlign.Right,
                                                    textDirection = TextDirection.Rtl
                                                ),
                                                color = LibEmeraldDark,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Text(
                                                text = "Focus: ${scholar.focus}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = LibEmeraldMid,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    if (scholar.descriptionUrdu.isNotBlank()) {
                                        Text(
                                            text = scholar.descriptionUrdu,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 21.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                textAlign = TextAlign.Right,
                                                textDirection = TextDirection.Rtl
                                            ),
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth(),
                                            color = LibEmeraldDark
                                        )
                                    }

                                    Text(
                                        text = scholar.description,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = Color(0xFF4B5563)
                                    )

                                    Surface(
                                        onClick = {
                                            quranViewModel.selectScholar(scholar)
                                            onNavigateToSurah(1, 1)
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        color = LibEmeraldDark,
                                        border = BorderStroke(0.9.dp, LibGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(36.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = LibGoldBright,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Read with ${scholar.scholarName}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                ),
                                                color = LibGoldBright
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
