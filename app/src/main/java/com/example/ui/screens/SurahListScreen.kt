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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RevelationType
import com.example.ui.components.ActiveJuzBanner
import com.example.ui.components.JuzSelectionBottomSheet
import com.example.ui.components.SurahCard
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold500
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UrduFontFamily
import com.example.ui.viewmodel.QuranViewModel

private val SurahDirectJumpRegex = Regex("""^\s*(\d{1,3})\s*[:/-]\s*(\d{1,3})\s*$""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListScreen(
    quranViewModel: QuranViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToMushafPage: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val uiState by quranViewModel.surahListState.collectAsState()
    val bookmarks by quranViewModel.bookmarks.collectAsState()
    val searchResults by quranViewModel.searchResults.collectAsState()
    val playbackState by quranViewModel.audioPlayer.playbackState.collectAsState()

    val bookmarkedSurahSet = remember(bookmarks) {
        bookmarks.mapTo(HashSet()) { it.surahNumber }
    }

    var isJuzSheetOpen by remember { mutableStateOf(false) }
    val activeJuzInfo = remember(uiState.selectedJuz) {
        uiState.selectedJuz?.let { num -> quranViewModel.allJuz.find { it.number == num } }
    }

    val directVerseJump = remember(uiState.searchQuery) {
        val m = SurahDirectJumpRegex.find(uiState.searchQuery)
        if (m != null) {
            val s = m.groupValues[1].toIntOrNull()
            val a = m.groupValues[2].toIntOrNull()
            val surah = if (s != null) quranViewModel.allSurahs.find { it.number == s } else null
            if (surah != null && a != null && a >= 1) {
                Triple(surah.number, a.coerceAtMost(surah.numberOfAyahs), surah.nameEnglish)
            } else null
        } else null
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
        topBar = {
            Surface(
                color = Color(0xFF042F1D),
                border = BorderStroke(0.8.dp, Gold500.copy(alpha = 0.55f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF032215), Color(0xFF064E3B), Color(0xFF042F1D))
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
                        Surface(
                            onClick = onNavigateBack,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(0.8.dp, Gold500.copy(alpha = 0.55f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Gold300,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFD4AF37), Color(0xFFB38728))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = Color(0xFF042214),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Holy Quran • ١١٤ سورتیں",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "114 Surahs • 30 Juz • 6,236 Ayahs",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Color(0xFFE6DEC8).copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = { onNavigateToMushafPage(1) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFD4AF37).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("surah_list_open_mushaf_pdf_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "مصحف PDF (٦٢٠)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = UrduFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                softWrap = false,
                                color = Gold300
                            )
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
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // Compact 40dp Single-Line Search Bar (Zero Extra Vertical Space)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, Color(0xFF0A3D26).copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .testTag("surah_search_input")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF0A3D26),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = "Search Surah (e.g. Yasin, يس, 36 or 2:255)...",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = { quranViewModel.updateSearchQuery(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(Color(0xFF0A3D26)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(17.dp)
                                .clickable { quranViewModel.updateSearchQuery("") }
                                .testTag("clear_surah_search_button")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Royal Emerald & Gold Filter Pills Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isSelected = uiState.selectedRevelation == null && !uiState.favoritesOnly && uiState.selectedJuz == null
                    CompactSurahFilterPill(
                        label = "All (114)",
                        selected = isSelected,
                        onClick = {
                            quranViewModel.setRevelationFilter(null)
                            quranViewModel.setJuzFilter(null)
                            if (uiState.favoritesOnly) quranViewModel.toggleFavoritesFilter()
                        }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = if (activeJuzInfo != null) "Juz ${activeJuzInfo.number} ▼" else "Select Juz (1–30) ▼",
                        selected = uiState.selectedJuz != null,
                        onClick = { isJuzSheetOpen = true }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = "Juz 30 (عمّ)",
                        selected = uiState.selectedJuz == 30,
                        onClick = {
                            quranViewModel.setJuzFilter(if (uiState.selectedJuz == 30) null else 30)
                        }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = "Juz 29 (تبارك)",
                        selected = uiState.selectedJuz == 29,
                        onClick = {
                            quranViewModel.setJuzFilter(if (uiState.selectedJuz == 29) null else 29)
                        }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = "Makki (87)",
                        selected = uiState.selectedRevelation == RevelationType.MECCAN,
                        onClick = {
                            quranViewModel.setRevelationFilter(
                                if (uiState.selectedRevelation == RevelationType.MECCAN) null else RevelationType.MECCAN
                            )
                        }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = "Madani (27)",
                        selected = uiState.selectedRevelation == RevelationType.MEDINAN,
                        onClick = {
                            quranViewModel.setRevelationFilter(
                                if (uiState.selectedRevelation == RevelationType.MEDINAN) null else RevelationType.MEDINAN
                            )
                        }
                    )
                }

                item {
                    CompactSurahFilterPill(
                        label = "Bookmarked (${bookmarkedSurahSet.size})",
                        selected = uiState.favoritesOnly,
                        onClick = { quranViewModel.toggleFavoritesFilter() }
                    )
                }
            }

            if (activeJuzInfo != null) {
                Spacer(modifier = Modifier.height(5.dp))
                ActiveJuzBanner(
                    juzInfo = activeJuzInfo,
                    onClear = { quranViewModel.setJuzFilter(null) }
                )
            }

            if (directVerseJump != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Card(
                    onClick = { onNavigateToSurah(directVerseJump.first, directVerseJump.second) },
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A3D26)),
                    border = BorderStroke(1.dp, Gold500),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Jump to ${directVerseJump.third} (${directVerseJump.first}:${directVerseJump.second})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Open Ayah ❯",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Gold300
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(5.dp))

            // Surahs and Search Results
            if (uiState.filteredSurahs.isEmpty() && searchResults.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) "No Surahs found for \"${uiState.searchQuery}\"" else "No Surahs match your filter",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try searching by Arabic (e.g. يس), English (e.g. Yasin), or number (36).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                quranViewModel.updateSearchQuery("")
                                quranViewModel.setRevelationFilter(null)
                                quranViewModel.setJuzFilter(null)
                            }
                        ) {
                            Text("Clear Search")
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 92.dp),
                    modifier = Modifier.fillMaxSize()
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

                    // Deep Search Verses if any
                    if (uiState.searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                        item(key = "deep_search_header") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Matching Verses & Tafsirs (${searchResults.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0A3D26)
                            )
                        }
                        items(
                            items = searchResults,
                            key = { "res_${it.surah.number}_${it.ayah.ayahNumber}_${it.matchedIn}" }
                        ) { res ->
                            Card(
                                onClick = { onNavigateToSurah(res.surah.number, res.ayah.ayahNumber) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(11.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${res.surah.nameEnglish} (${res.surah.number}:${res.ayah.ayahNumber})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A3D26)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = res.matchedIn,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = res.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
private fun CompactSurahFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) Color(0xFF0A3D26) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.8.dp,
            color = if (selected) Gold500 else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp
            ),
            maxLines = 1,
            softWrap = false,
            color = if (selected) Gold300 else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
