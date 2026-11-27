package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JuzInfo
import com.example.data.model.RevelationType
import com.example.ui.components.JuzSelectionBottomSheet
import com.example.ui.components.SurahCard
import com.example.ui.components.UpgradedAsmaUlHusnaDialog
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.StudyViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Pre-allocated static brushes & borders for zero-allocation 120fps scrolling
private val HomeEmeraldDark = Color(0xFF052417)
private val HomeEmeraldMid = Color(0xFF0A3D28)
private val HomeGold = Color(0xFFD4AF37)
private val HomeGoldBright = Color(0xFFFFE082)
private val HomeWarmIvory = Color(0xFFFFFDF8)
private val HomeCreamBg = Color(0xFFF6F1E3)

private val HeaderLogoBrush = Brush.linearGradient(
    listOf(HomeEmeraldDark, HomeEmeraldMid)
)
private val TopHeaderBgBrush = Brush.horizontalGradient(
    listOf(HomeEmeraldDark, HomeEmeraldMid, HomeEmeraldDark)
)
private val GreetingBgBrush = Brush.horizontalGradient(
    listOf(Color(0xFF072B19), Color(0xFF0E4429), Color(0xFF072B19))
)
private val GreetingBorderStroke = BorderStroke(1.1.dp, HomeGold.copy(alpha = 0.7f))
private val HeroCardBorderBrush = Brush.horizontalGradient(
    listOf(HomeGold, HomeGoldBright, HomeGold)
)
private val HeroCardBorderStroke = BorderStroke(1.3.dp, HeroCardBorderBrush)
private val HeroCardBgBrush = Brush.linearGradient(
    colors = listOf(HomeEmeraldDark, HomeEmeraldMid, Color(0xFF0B3B24))
)
private val AiCardBorderStroke = BorderStroke(
    1.1.dp,
    Brush.horizontalGradient(listOf(HomeGold, Emerald700))
)
private val TafsirCardBorderStroke = BorderStroke(
    1.1.dp,
    Brush.horizontalGradient(listOf(Emerald700.copy(alpha = 0.7f), HomeGold.copy(alpha = 0.75f)))
)
private val JuzBadgeBgBrush = Brush.linearGradient(
    listOf(HomeEmeraldDark, HomeEmeraldMid)
)
private val VerseJumpRegex = Regex("""^\s*(\d{1,3})\s*[:/-]\s*(\d{1,3})\s*$""")
private val DirectSurahNumRegex = Regex("""^\s*(\d{1,3})\s*$""")

data class PopularSurahItem(
    val surahNumber: Int,
    val titleEnglish: String,
    val titleArabic: String,
    val titleUrdu: String,
    val virtueHadith: String,
    val ayahCount: Int,
    val revelation: String,
    val icon: ImageVector,
    val accentColor: Color
)

private data class QuickJumpShortcut(
    val labelArabic: String,
    val labelSub: String,
    val surahNumber: Int,
    val ayahNumber: Int = 1
)

private val QuickJumpShortcuts = listOf(
    QuickJumpShortcut("سورة يس", "Yasin • 36", 36, 1),
    QuickJumpShortcut("آية الكرسي", "2:255", 2, 255),
    QuickJumpShortcut("سورة الملك", "Al-Mulk • 67", 67, 1),
    QuickJumpShortcut("سورة الكهف", "Al-Kahf • 18", 18, 1),
    QuickJumpShortcut("سورة الرحمن", "Ar-Rahman • 55", 55, 1),
    QuickJumpShortcut("سورة الواقعة", "Al-Waqi'ah • 56", 56, 1)
)

private val CuratedPopularSurahs = listOf(
    PopularSurahItem(
        surahNumber = 36,
        titleEnglish = "Surah Yasin",
        titleArabic = "سورة يس",
        titleUrdu = "قرآن کا دل • مغفرت و برکت",
        virtueHadith = "The Heart of the Quran (قلب القرآن). Brings peace, forgiveness and relief to the soul.",
        ayahCount = 83,
        revelation = "Makki",
        icon = Icons.Filled.Stars,
        accentColor = Color(0xFFC99718)
    ),
    PopularSurahItem(
        surahNumber = 67,
        titleEnglish = "Surah Al-Mulk",
        titleArabic = "سورة الملك",
        titleUrdu = "عذابِ قبر سے نجات دلانے والی سورۃ",
        virtueHadith = "The Protector (المنجية). Intercedes for its reciter until sins are forgiven, and protects from the grave.",
        ayahCount = 30,
        revelation = "Makki",
        icon = Icons.Filled.Shield,
        accentColor = Color(0xFF1B5E20)
    ),
    PopularSurahItem(
        surahNumber = 18,
        titleEnglish = "Surah Al-Kahf",
        titleArabic = "سورة الكهف",
        titleUrdu = "جمعہ کا وظیفہ • فتنۂ دجال سے حفاظت",
        virtueHadith = "Sunnah of Friday. Radiates divine light (Noor) from one Friday to the next, protecting from Dajjal.",
        ayahCount = 110,
        revelation = "Makki",
        icon = Icons.Filled.WbSunny,
        accentColor = Color(0xFF00695C)
    ),
    PopularSurahItem(
        surahNumber = 55,
        titleEnglish = "Surah Ar-Rahman",
        titleArabic = "سورة الرحمن",
        titleUrdu = "عروس القرآن • رب کی نعمتوں کا بیان",
        virtueHadith = "The Adornment / Bride of the Quran (عروس القرآن). Enumerates the boundless bounties of the Creator.",
        ayahCount = 78,
        revelation = "Madani",
        icon = Icons.Filled.Spa,
        accentColor = Color(0xFFAD1457)
    ),
    PopularSurahItem(
        surahNumber = 56,
        titleEnglish = "Surah Al-Waqi'ah",
        titleArabic = "سورة الواقعة",
        titleUrdu = "وسعتِ رزق اور فقر و فاقہ سے امان",
        virtueHadith = "Surah of Abundance. Recited in the evening for spiritual and material barakah and protection from poverty.",
        ayahCount = 96,
        revelation = "Makki",
        icon = Icons.Filled.Diamond,
        accentColor = Color(0xFF4527A0)
    ),
    PopularSurahItem(
        surahNumber = 112,
        titleEnglish = "Surah Al-Ikhlas",
        titleArabic = "سورة الإخلاص",
        titleUrdu = "تہائی قرآن کے برابر ثواب • خالص توحید",
        virtueHadith = "Equivalent to one-third of the Quran (تعدل ثلث القرآن) in reward and affirms pure Tawheed.",
        ayahCount = 4,
        revelation = "Makki",
        icon = Icons.Filled.Brightness5,
        accentColor = Color(0xFF0277BD)
    ),
    PopularSurahItem(
        surahNumber = 113,
        titleEnglish = "Surah Al-Falaq",
        titleArabic = "سورة الفلق",
        titleUrdu = "ہر شر اور حسد سے رب کی پناہ",
        virtueHadith = "The twin refuge (المعوّذتان) seeking Allah's protection from evil, darkness, witchcraft and jealousy.",
        ayahCount = 5,
        revelation = "Makki",
        icon = Icons.Filled.Security,
        accentColor = Color(0xFF2E7D32)
    ),
    PopularSurahItem(
        surahNumber = 114,
        titleEnglish = "Surah An-Nas",
        titleArabic = "سورة الناس",
        titleUrdu = "شیطانی وسوسوں سے الٰہی حصار",
        virtueHadith = "Divine shield seeking refuge in the Lord, King and God of mankind from the whispers of Shaytan.",
        ayahCount = 6,
        revelation = "Makki",
        icon = Icons.Filled.Favorite,
        accentColor = Color(0xFFD84315)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    quranViewModel: QuranViewModel,
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateToSurahList: () -> Unit,
    onNavigateToLearning: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onNavigateToScholars: () -> Unit,
    onNavigateToAgent: (String?) -> Unit = {},
    onNavigateToTasbeeh: () -> Unit = {},
    onNavigateToDuas: () -> Unit = {},
    onNavigateToQibla: () -> Unit = {},
    onNavigateToParas: () -> Unit = {},
    onNavigateToMushafPage: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val liveSettings by com.example.data.preferences.AppSettingsManager.getSharedFlow(context).collectAsState()
    val activeMushafPreset = remember(liveSettings.mushafType) {
        com.example.ui.theme.resolveMushafStylePreset(liveSettings.mushafType)
    }

    val uiState by quranViewModel.surahListState.collectAsState()
    val readingProgress by quranViewModel.readingProgress.collectAsState()
    val bookmarks by quranViewModel.bookmarks.collectAsState()
    val playbackState by quranViewModel.audioPlayer.playbackState.collectAsState()

    var isJuzSheetOpen by remember { mutableStateOf(false) }
    var isAsmaUlHusnaOpen by remember { mutableStateOf(false) }
    var isSixKalmasOpen by remember { mutableStateOf(false) }
    var isWbwAudioStudioOpen by remember { mutableStateOf(false) }
    var isMushafStudioOpen by remember { mutableStateOf(false) }
    var selectedHomeTab by remember { mutableIntStateOf(0) } // 0: Surahs, 1: 30 Juz, 2: Beloved Surahs

    // Local search state for 0ms instant typing without frame drops
    var localSearchQuery by remember { mutableStateOf(uiState.searchQuery) }
    LaunchedEffect(uiState.searchQuery) {
        if (uiState.searchQuery != localSearchQuery) {
            localSearchQuery = uiState.searchQuery
        }
    }

    // O(1) lookup structures so LazyColumn items never run O(N) scans during scroll
    val bookmarkedSurahSet = remember(bookmarks) {
        bookmarks.mapTo(HashSet(bookmarks.size.coerceAtLeast(4))) { it.surahNumber }
    }
    val surahByNumber = remember {
        quranViewModel.allSurahs.associateBy { it.number }
    }

    val isSearching = localSearchQuery.isNotBlank() ||
            uiState.selectedRevelation != null ||
            uiState.selectedJuz != null ||
            uiState.favoritesOnly

    // Parse direct verse jump (e.g. "2:255" or "36:1")
    val parsedVerseJump: Pair<Int, Int>? = remember(localSearchQuery) {
        val match = VerseJumpRegex.find(localSearchQuery)
        if (match != null) {
            val sNum = match.groupValues[1].toIntOrNull()
            val aNum = match.groupValues[2].toIntOrNull()
            val surah = if (sNum != null) surahByNumber[sNum] else null
            if (surah != null && aNum != null && aNum >= 1) {
                Pair(surah.number, aNum.coerceAtMost(surah.numberOfAyahs))
            } else null
        } else {
            val sMatch = DirectSurahNumRegex.find(localSearchQuery)
            val sNum = sMatch?.groupValues?.get(1)?.toIntOrNull()
            if (sNum != null && sNum in 1..114) Pair(sNum, 1) else null
        }
    }

    // Dynamic dates computed once
    val gregorianDate = remember {
        try {
            SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(Date())
        } catch (_: Exception) {
            "Sun, 25 Oct"
        }
    }
    val hijriDate = remember {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val hijrah = java.time.chrono.HijrahDate.now()
                val formatter = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy AH", Locale.ENGLISH)
                hijrah.format(formatter)
            } else {
                "1448 AH"
            }
        } catch (_: Exception) {
            "1448 AH"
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

    if (isAsmaUlHusnaOpen) {
        UpgradedAsmaUlHusnaDialog(
            onDismiss = { isAsmaUlHusnaOpen = false }
        )
    }

    if (isSixKalmasOpen) {
        com.example.ui.components.SixKalmasStudioDialog(
            onDismiss = { isSixKalmasOpen = false }
        )
    }

    var autoStartGoogleVoiceInStudio by remember { mutableStateOf(false) }

    if (isWbwAudioStudioOpen) {
        com.example.ui.components.WordByWordAudioStudioDialog(
            initialSurahNumber = readingProgress?.lastSurahNumber ?: 1,
            initialAyahNumber = readingProgress?.lastAyahNumber ?: 1,
            autoStartGoogleVoice = autoStartGoogleVoiceInStudio,
            onDismiss = {
                isWbwAudioStudioOpen = false
                autoStartGoogleVoiceInStudio = false
            }
        )
    }

    if (isMushafStudioOpen) {
        val settingsMgr = remember(context) { com.example.data.preferences.AppSettingsManager(context) }
        com.example.ui.components.AdvancedMushafPickerDialog(
            selectedMushafType = liveSettings.mushafType,
            arabicFontSize = liveSettings.arabicFontSize,
            showTajweed = liveSettings.tajweedColors,
            onSelect = { selectedMushaf ->
                settingsMgr.setMushafType(selectedMushaf)
            },
            onToggleTajweed = {
                settingsMgr.setTajweedColors(!liveSettings.tajweedColors)
            },
            onAdjustFontSize = { delta ->
                settingsMgr.setArabicFontSize((liveSettings.arabicFontSize + delta).coerceIn(18, 44))
            },
            onSetFontSize = { exactSize ->
                settingsMgr.setArabicFontSize(exactSize.coerceIn(18, 44))
            },
            onDismiss = { isMushafStudioOpen = false }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = HomeCreamBg,
        topBar = {
            // Upgraded Royal Emerald & Gold Custom Top Bar with Golden Accent Ribbon
            Surface(
                color = Color(0xFF042F1D),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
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
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Menu Button + Emblem + Single-Line Title & Active Mushaf Subtitle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                onClick = onOpenDrawer,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("home_drawer_menu_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Open Sidebar Menu",
                                        tint = HomeGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(HomeGold.copy(alpha = 0.22f))
                                    .border(1.1.dp, HomeGoldBright, RoundedCornerShape(10.dp))
                                    .clickable { isMushafStudioOpen = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoStories,
                                    contentDescription = "Mushaf Script Studio",
                                    tint = HomeGoldBright,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { isMushafStudioOpen = true },
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "القرآن الكريم • ${activeMushafPreset.titleUrdu}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = IndoPakQuranFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 18.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = HomeGoldBright,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "١٧ عالمی قرآنی خطوط • قراء کی آوازیں • ۷ تفاسیر",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFFA7F3D0),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(5.dp))

                        // Right: Compact Circular Action Pills (Word By Word, Tafsir, Saved, Quiz)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HomeTopActionPill(
                                icon = Icons.Filled.Translate,
                                contentDescription = "Word By Word Quran",
                                tint = HomeGoldBright,
                                containerColor = HomeGold.copy(alpha = 0.22f),
                                testTag = "home_wbw_top_button",
                                onClick = {
                                    val mgr = com.example.data.preferences.AppSettingsManager(context)
                                    mgr.setWordByWord(true)
                                    val targetSurah = readingProgress?.lastSurahNumber ?: 1
                                    val targetAyah = readingProgress?.lastAyahNumber ?: 1
                                    onNavigateToSurah(targetSurah, targetAyah)
                                }
                            )
                            HomeTopActionPill(
                                icon = Icons.Outlined.MenuBook,
                                contentDescription = "Scholarly Tafsir",
                                tint = HomeGoldBright,
                                containerColor = Color.White.copy(alpha = 0.12f),
                                testTag = "home_tafsir_top_button",
                                onClick = onNavigateToScholars
                            )
                            HomeTopActionPill(
                                icon = Icons.Outlined.Bookmark,
                                contentDescription = "Saved Bookmarks",
                                tint = HomeGoldBright,
                                containerColor = Color.White.copy(alpha = 0.12f),
                                testTag = "home_bookmarks_button",
                                onClick = onNavigateToSaved
                            )
                            HomeTopActionPill(
                                icon = Icons.Outlined.Quiz,
                                contentDescription = "Learning & Quiz",
                                tint = HomeGoldBright,
                                containerColor = Color.White.copy(alpha = 0.12f),
                                testTag = "home_quiz_button",
                                onClick = onNavigateToLearning
                            )
                        }
                    }

                    // Luminous Golden Bottom Accent Line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFD4AF37).copy(alpha = 0.35f),
                                        Color(0xFFFFE082),
                                        Color(0xFF34D399),
                                        Color(0xFFFFE082),
                                        Color(0xFFD4AF37).copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(top = 7.dp, bottom = 92.dp)
        ) {
            // 1. Royal Atmospheric Bismillah & Hijri/Gregorian Date Bar + Mushaf Page 1
            item(key = "home_greeting_bar", contentType = "greeting_bar") {
                Surface(
                    onClick = { onNavigateToMushafPage(1) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, HomeGold.copy(alpha = 0.88f)),
                    shadowElevation = 3.dp,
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
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "۞",
                                    fontSize = 12.sp,
                                    color = HomeGoldBright
                                )
                                Text(
                                    text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = activeMushafPreset.fontFamily,
                                        fontSize = 16.5.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = if (liveSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = HomeGoldBright,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$hijriDate • $gregorianDate • ${activeMushafPreset.badgeUrdu}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = Color(0xFFA7F3D0),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // 1-Tap Mushaf Page 1 Pill
                            Surface(
                                onClick = { onNavigateToMushafPage(1) },
                                shape = RoundedCornerShape(9.dp),
                                color = Color(0xFFFFE082),
                                border = BorderStroke(0.9.dp, Color(0xFFD4AF37))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoStories,
                                        contentDescription = "Open Mushaf Page 1",
                                        tint = Color(0xFF042F1D),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "مصحف صفحہ ١",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFF042F1D),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Instant Zero-Lag Search Bar + Direct Verse Jump + 1-Tap Quick Surah Pills
            item(key = "home_search_section", contentType = "search_section") {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    OutlinedTextField(
                        value = localSearchQuery,
                        onValueChange = { newText ->
                            localSearchQuery = newText
                            quranViewModel.updateSearchQuery(newText)
                        },
                        placeholder = {
                            Text(
                                text = "Search Surah, Juz or Ayah (e.g. 2:255, يس, 36, Kahf)...",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = Color(0xFF5A655E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = HomeEmeraldMid,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                if (parsedVerseJump != null) {
                                    Surface(
                                        onClick = {
                                            onNavigateToSurah(parsedVerseJump.first, parsedVerseJump.second)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = HomeEmeraldDark,
                                        border = BorderStroke(0.7.dp, HomeGold)
                                    ) {
                                        Text(
                                            text = "Go ${parsedVerseJump.first}:${parsedVerseJump.second} →",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = HomeGoldBright,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (localSearchQuery.isNotEmpty()) {
                                    Surface(
                                        onClick = {
                                            localSearchQuery = ""
                                            quranViewModel.updateSearchQuery("")
                                        },
                                        shape = CircleShape,
                                        color = Color(0xFFE2EFE5),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = "Clear search",
                                                tint = HomeEmeraldDark,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                // Google Voice 4-Color Smart Search & Recite Icon
                                Surface(
                                    onClick = {
                                        autoStartGoogleVoiceInStudio = true
                                        isWbwAudioStudioOpen = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(
                                        1.1.dp,
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF4285F4),
                                                Color(0xFFEA4335),
                                                Color(0xFFFBBC05),
                                                Color(0xFF34A853)
                                            )
                                        )
                                    ),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .height(27.dp)
                                        .testTag("home_search_google_voice_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                                    ) {
                                        com.example.ui.components.GoogleVoiceFourColorMicIcon(
                                            isListening = false,
                                            sizeDp = 15f
                                        )
                                        Text(
                                            text = "وائس",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E293B),
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (parsedVerseJump != null) {
                                    onNavigateToSurah(parsedVerseJump.first, parsedVerseJump.second)
                                } else {
                                    uiState.filteredSurahs.firstOrNull()?.let { firstSurah ->
                                        onNavigateToSurah(firstSurah.number, 1)
                                    }
                                }
                            }
                        ),
                        shape = RoundedCornerShape(13.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = HomeWarmIvory,
                            unfocusedContainerColor = HomeWarmIvory,
                            focusedBorderColor = HomeEmeraldMid,
                            unfocusedBorderColor = HomeGold.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("main_surah_search_input")
                    )

                    // 1-Tap Quick Surah & Ayatul Kursi Strip (Horizontal Single Line)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickJumpShortcuts.forEach { shortcut ->
                            Surface(
                                onClick = { onNavigateToSurah(shortcut.surahNumber, shortcut.ayahNumber) },
                                shape = RoundedCornerShape(9.dp),
                                color = HomeWarmIvory,
                                border = BorderStroke(0.9.dp, HomeGold.copy(alpha = 0.65f)),
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = shortcut.labelArabic,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = activeMushafPreset.fontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = HomeEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = shortcut.labelSub,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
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
            }

            // Non-searching content: Continue Reading, AI & Tafsir Hub, Quick Shortcuts, Tabs
            if (!isSearching) {
                // 3. Continue Reading & Live Mushaf Ayah Preview Hero Card
                item(key = "home_continue_reading_card", contentType = "continue_reading") {
                    val lastSurah = readingProgress?.lastSurahNumber ?: 1
                    val lastAyah = readingProgress?.lastAyahNumber ?: 1
                    val lastSurahName = readingProgress?.lastSurahName ?: "Al-Fatihah"
                    val streak = readingProgress?.streakDays ?: 1
                    val lastSurahObj = surahByNumber[lastSurah]
                    val arabicName = lastSurahObj?.nameArabic ?: "الفاتحة"
                    val totalAyahs = lastSurahObj?.numberOfAyahs ?: 7
                    val progressFloat = (lastAyah.toFloat() / totalAyahs.toFloat()).coerceIn(0.02f, 1f)
                    val progressPercent = (progressFloat * 100).roundToInt()
                    val isPlayingLastRead = playbackState.isPlaying &&
                            playbackState.currentSurah == lastSurah

                    // Fast O(1) memory-cached lookup for the last-read Ayah preview
                    val lastReadAyahObj = remember(lastSurah, lastAyah) {
                        com.example.data.local.QuranOfflineDataLoader
                            .peekSurahAyahs(lastSurah)
                            ?.firstOrNull { it.ayahNumber == lastAyah }
                    }
                    val previewArabicText = remember(lastReadAyahObj, activeMushafPreset.id) {
                        val raw = lastReadAyahObj?.textArabic ?: "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"
                        com.example.ui.theme.formatArabicTextForFont(raw.trim(), activeMushafPreset.fontFamily)
                    }
                    val previewStyledText = remember(previewArabicText, liveSettings.tajweedColors) {
                        com.example.util.TajweedHighlighter.highlight(
                            text = previewArabicText,
                            enabled = liveSettings.tajweedColors,
                            defaultTextColor = Color(0xFFFFF8E1)
                        )
                    }

                    Surface(
                        onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = HeroCardBorderStroke,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_reading_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HeroCardBgBrush)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Gold500.copy(alpha = 0.22f),
                                            border = BorderStroke(0.6.dp, Gold400.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.MenuBook,
                                                    contentDescription = null,
                                                    tint = Gold300,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.5.dp))
                                                Text(
                                                    text = "CONTINUE READING",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Gold300,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.White.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                text = "🔥 $streak day streak",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFFFFF8DC),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "سُورَةُ $arabicName",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = activeMushafPreset.fontFamily,
                                            fontSize = 18.sp,
                                            lineHeight = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Gold300,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Live Mushaf Ayah Preview Ribbon in User's Selected Mushaf Font
                                Surface(
                                    onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                                    shape = RoundedCornerShape(11.dp),
                                    color = Color(0xFF031B10).copy(alpha = 0.65f),
                                    border = BorderStroke(0.8.dp, Gold400.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            onClick = {
                                                val currentIndex = AVAILABLE_MUSHAF_TYPES.indexOfFirst { it.id == activeMushafPreset.id }.coerceAtLeast(0)
                                                val nextPreset = AVAILABLE_MUSHAF_TYPES[(currentIndex + 1) % AVAILABLE_MUSHAF_TYPES.size]
                                                com.example.data.preferences.AppSettingsManager(context).setMushafType(nextPreset.id)
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = Gold500.copy(alpha = 0.18f),
                                            border = BorderStroke(0.6.dp, Gold400.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "${activeMushafPreset.badgeUrdu} ↻",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Gold300,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = previewStyledText,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = activeMushafPreset.fontFamily,
                                                fontSize = 17.5.sp,
                                                lineHeight = 25.sp,
                                                fontWeight = if (liveSettings.arabicBoldMode) FontWeight.Bold else FontWeight.Normal,
                                                textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFFFFF8E1),
                                            textAlign = TextAlign.End,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Surah $lastSurahName ($lastSurah:$lastAyah)",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Ayah $lastAyah of $totalAyahs • $progressPercent% completed",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = 10.5.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White.copy(alpha = 0.84f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        // 1-Tap Word-by-Word Studio Button for Last Read Ayah
                                        Surface(
                                            onClick = { isWbwAudioStudioOpen = true },
                                            shape = RoundedCornerShape(9.dp),
                                            color = Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(0.8.dp, Color(0xFF93C5FD).copy(alpha = 0.75f))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.RecordVoiceOver,
                                                    contentDescription = "Word by Word Studio",
                                                    tint = Color(0xFFBAE6FD),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "لفظ بہ لفظ",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Color(0xFFE0F2FE),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        // 1-Tap Play Full Surah Continuous Audio Button on Hero Card
                                        Surface(
                                            onClick = {
                                                if (isPlayingLastRead) {
                                                    quranViewModel.audioPlayer.togglePlayPause()
                                                } else {
                                                    quranViewModel.audioPlayer.playSurahContinuous(
                                                        surahNumber = lastSurah,
                                                        startAyah = lastAyah,
                                                        totalAyahsInSurah = totalAyahs
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (isPlayingLastRead) Gold400 else Color.White.copy(alpha = 0.14f),
                                            border = BorderStroke(0.8.dp, Gold400.copy(alpha = 0.65f))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlayingLastRead) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = "Play Last Read Surah",
                                                    tint = if (isPlayingLastRead) Color(0xFF071F14) else Gold300,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (isPlayingLastRead) "Pause" else "مکمل تلاوت",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = if (isPlayingLastRead) null else JameelNooriNastaleeqFontFamily,
                                                        fontSize = if (isPlayingLastRead) 10.5.sp else 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isPlayingLastRead) Color(0xFF071F14) else Gold300,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }

                                        // Resume Button
                                        Surface(
                                            onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                                            shape = RoundedCornerShape(9.dp),
                                            color = Gold500
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp)
                                            ) {
                                                Text(
                                                    text = "Resume",
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = Color(0xFF071F14),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    tint = Color(0xFF071F14),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Visual Progress Bar
                                LinearProgressIndicator(
                                    progress = { progressFloat },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = Gold400,
                                    trackColor = Color.White.copy(alpha = 0.18f)
                                )
                            }
                        }
                    }
                }

                // Feature #2: today's ayah (same as the morning notification)
                item(key = "home_daily_ayah_card", contentType = "daily_ayah") {
                    com.example.ui.components.DailyAyahHomeCard(
                        onOpenAyah = { surah, ayah -> onNavigateToSurah(surah, ayah) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // 4. Word By Word Quran & 7-Tafsir Hub Feature Cards (Compact & Balanced Height)
                item(key = "home_ai_tafsir_hub", contentType = "feature_hub") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Word By Word Quran Translation Card
                        Surface(
                            onClick = {
                                val settingsMgr = com.example.data.preferences.AppSettingsManager(context)
                                settingsMgr.setWordByWord(true)
                                val targetSurah = readingProgress?.lastSurahNumber ?: 1
                                val targetAyah = readingProgress?.lastAyahNumber ?: 1
                                onNavigateToSurah(targetSurah, targetAyah)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = HomeWarmIvory,
                            border = BorderStroke(1.2.dp, HomeGold.copy(alpha = 0.7f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("home_word_by_word_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(HeaderLogoBrush)
                                        .border(0.9.dp, HomeGoldBright, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = null,
                                        tint = HomeGoldBright,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Word By Word",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = HomeEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = HomeEmeraldDark.copy(alpha = 0.1f)
                                        ) {
                                            Text(
                                                text = "WBW لفظی",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = HomeEmeraldDark,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "لفظ بہ لفظ قرآنی ترجمہ",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 14.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFF8B6914),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Scholarly Tafsir Card
                        Surface(
                            onClick = onNavigateToScholars,
                            shape = RoundedCornerShape(12.dp),
                            color = HomeWarmIvory,
                            border = BorderStroke(1.2.dp, HomeGold.copy(alpha = 0.7f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("home_scholarly_tafsir_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(HeaderLogoBrush)
                                        .border(0.9.dp, HomeGoldBright, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = HomeGoldBright,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tafsir Library",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = HomeEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = HomeEmeraldDark.copy(alpha = 0.1f)
                                        ) {
                                            Text(
                                                text = "7 کتب",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 7.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = HomeEmeraldDark,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "مستند تفاسیر و علمائے کرام",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 14.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = HomeEmeraldMid,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4B. Word-by-Word Quran Audio & Voice Recognition Teacher Card (For Kids & Non-Readers)
                item(key = "home_wbw_audio_teacher_card", contentType = "wbw_audio_hub") {
                    Surface(
                        onClick = { isWbwAudioStudioOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        color = HomeWarmIvory,
                        border = BorderStroke(1.2.dp, HomeGold.copy(alpha = 0.78f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_wbw_audio_studio_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(HeaderLogoBrush)
                                        .border(0.9.dp, HomeGoldBright, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = HomeGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                                ) {
                                    Text(
                                        text = "Word by Word Audio & Mic • لفظ بہ لفظ آڈیو و مائیک",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = HomeEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "قراء کی آوازیں • ہر لفظ کی آڈیو، اردو معنی اور گوگل وائس تلاوت چیک",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 15.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color(0xFF8B6914),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HomeEmeraldDark,
                                border = BorderStroke(0.8.dp, HomeGoldBright)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = HomeGoldBright,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "کھولیں",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = HomeGoldBright,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Fast Quick Navigation Row (99 Names, 30 Paras, Tasbeeh, Duas, Qibla)
                item(key = "home_quick_nav_row", contentType = "quick_nav") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        QuickNavButton(
                            icon = Icons.Filled.Stars,
                            label = "99 Names",
                            urduLabel = "اسماء الحسنیٰ",
                            accentColor = Color(0xFFB38728),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_nav_99_names"),
                            onClick = { isAsmaUlHusnaOpen = true }
                        )
                        QuickNavButton(
                            icon = Icons.Outlined.Layers,
                            label = "30 Paras",
                            urduLabel = "۳۰ سپارے",
                            accentColor = HomeEmeraldMid,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_nav_30_paras"),
                            onClick = onNavigateToParas
                        )
                        QuickNavButton(
                            icon = Icons.Outlined.TouchApp,
                            label = "Tasbeeh",
                            urduLabel = "ذکر و تسبیح",
                            accentColor = Color(0xFF00796B),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_nav_tasbeeh"),
                            onClick = onNavigateToTasbeeh
                        )
                        QuickNavButton(
                            icon = Icons.Outlined.VolunteerActivism,
                            label = "Duas",
                            urduLabel = "مسنون دعائیں",
                            accentColor = Color(0xFF8E24AA),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_nav_duas"),
                            onClick = onNavigateToDuas
                        )
                        QuickNavButton(
                            icon = Icons.Outlined.Explore,
                            label = "Qibla",
                            urduLabel = "قبلہ نما",
                            accentColor = Color(0xFF0288D1),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_nav_qibla"),
                            onClick = onNavigateToQibla
                        )
                    }
                }

                // 6. Custom Single-Line Segmented Tab Switcher (Never wraps onto 2 lines!)
                item(key = "home_segmented_tabs", contentType = "tabs_bar") {
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = HomeWarmIvory,
                        border = BorderStroke(1.1.dp, HomeGold.copy(alpha = 0.6f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HomeSegmentedTabPill(
                                label = "Surahs (114) • سورتیں",
                                selected = selectedHomeTab == 0,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedHomeTab = 0 }
                            )
                            HomeSegmentedTabPill(
                                label = "30 Juz • ٣٠ پارے",
                                selected = selectedHomeTab == 1,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedHomeTab = 1 }
                            )
                            HomeSegmentedTabPill(
                                label = "Beloved ⭐ • فضائل",
                                selected = selectedHomeTab == 2,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedHomeTab = 2 }
                            )
                        }
                    }
                }

                // 7. Sub-content based on Selected Tab
                when (selectedHomeTab) {
                    0 -> {
                        // TAB 0: Surahs with Compact Single-Line Filter Chips
                        item(key = "home_surah_filter_chips", contentType = "filter_chips") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                item(key = "chip_all") {
                                    HomeFilterPill(
                                        label = "All (114)",
                                        selected = uiState.selectedRevelation == null && !uiState.favoritesOnly && uiState.selectedJuz == null,
                                        onClick = {
                                            quranViewModel.setRevelationFilter(null)
                                            quranViewModel.setJuzFilter(null)
                                            if (uiState.favoritesOnly) quranViewModel.toggleFavoritesFilter()
                                        }
                                    )
                                }
                                item(key = "chip_makki") {
                                    HomeFilterPill(
                                        label = "Makki (87)",
                                        selected = uiState.selectedRevelation == RevelationType.MECCAN,
                                        onClick = {
                                            if (uiState.selectedRevelation == RevelationType.MECCAN) {
                                                quranViewModel.setRevelationFilter(null)
                                            } else {
                                                quranViewModel.setRevelationFilter(RevelationType.MECCAN)
                                            }
                                        }
                                    )
                                }
                                item(key = "chip_madani") {
                                    HomeFilterPill(
                                        label = "Madani (27)",
                                        selected = uiState.selectedRevelation == RevelationType.MEDINAN,
                                        onClick = {
                                            if (uiState.selectedRevelation == RevelationType.MEDINAN) {
                                                quranViewModel.setRevelationFilter(null)
                                            } else {
                                                quranViewModel.setRevelationFilter(RevelationType.MEDINAN)
                                            }
                                        }
                                    )
                                }
                                item(key = "chip_bookmarked") {
                                    HomeFilterPill(
                                        label = "Bookmarked (${bookmarkedSurahSet.size})",
                                        selected = uiState.favoritesOnly,
                                        leadingIcon = if (uiState.favoritesOnly) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        onClick = { quranViewModel.toggleFavoritesFilter() }
                                    )
                                }
                                item(key = "chip_juz_filter") {
                                    HomeFilterPill(
                                        label = if (uiState.selectedJuz != null) "Juz ${uiState.selectedJuz}" else "Juz Filter",
                                        selected = uiState.selectedJuz != null,
                                        leadingIcon = Icons.Outlined.Layers,
                                        onClick = { isJuzSheetOpen = true }
                                    )
                                }
                                item(key = "chip_full_search") {
                                    HomeFilterPill(
                                        label = "Deep Search 🔍",
                                        selected = false,
                                        onClick = onNavigateToSurahList
                                    )
                                }
                            }
                        }

                        // List of All Surahs (with O(1) bookmark check & contentType for 120fps recycling)
                        items(
                            items = uiState.filteredSurahs,
                            key = { surah -> "surah_${surah.number}" },
                            contentType = { "surah_row" }
                        ) { surah ->
                            val isPlayingThisSurah = playbackState.isPlaying && playbackState.currentSurah == surah.number
                            SurahCard(
                                surah = surah,
                                isBookmarked = bookmarkedSurahSet.contains(surah.number),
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
                    }

                    1 -> {
                        // TAB 1: 30 Juz / Paras Full Directory
                        item(key = "home_juz_banner", contentType = "juz_banner") {
                            Surface(
                                onClick = { onNavigateToMushafPage(1) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF083520),
                                border = BorderStroke(1.dp, Gold500),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoStories,
                                            contentDescription = null,
                                            tint = Color(0xFFFFE082),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "قرآنِ پاک کے ۳۰ پارے اور اصلی مصحف ورق",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color(0xFFFFE082)
                                            )
                                            Text(
                                                text = "Tap any Para for 604-page Mushaf or Translation view.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFD4AF37)
                                    ) {
                                        Text(
                                            text = "مصحف کھولیں",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color(0xFF062316),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        items(
                            items = quranViewModel.allJuz,
                            key = { juz -> "juz_${juz.number}" },
                            contentType = { "juz_row" }
                        ) { juz ->
                            HomeJuzCard(
                                juz = juz,
                                onClick = { onNavigateToMushafPage(juz.startPage) },
                                onReadWithTranslation = { onNavigateToSurah(juz.startSurahNumber, juz.startAyah) }
                            )
                        }
                    }

                    2 -> {
                        // TAB 2: Beloved / Virtuous Surahs
                        item(key = "home_beloved_banner", contentType = "beloved_banner") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Gold500.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stars,
                                        contentDescription = null,
                                        tint = Gold700,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Surahs emphasized in authentic Prophetic traditions for daily recitation, protection and blessings.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        items(
                            items = CuratedPopularSurahs,
                            key = { item -> "popular_${item.surahNumber}" },
                            contentType = { "popular_row" }
                        ) { item ->
                            PopularSurahCard(
                                item = item,
                                onClick = { onNavigateToSurah(item.surahNumber, 1) }
                            )
                        }
                    }
                }
            } else {
                // When SEARCHING: Instant filtered Surahs + Direct Verse Jump card
                if (parsedVerseJump != null) {
                    item(key = "search_direct_verse_jump", contentType = "verse_jump_card") {
                        val jumpSurah = surahByNumber[parsedVerseJump.first]
                        if (jumpSurah != null) {
                            Surface(
                                onClick = { onNavigateToSurah(parsedVerseJump.first, parsedVerseJump.second) },
                                shape = RoundedCornerShape(14.dp),
                                color = Emerald800,
                                border = BorderStroke(1.dp, Gold400),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Direct Ayah Jump • سورۃ ${jumpSurah.nameArabic}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Gold300
                                            )
                                        )
                                        Text(
                                            text = "Open ${jumpSurah.nameEnglish} (${jumpSurah.number}:${parsedVerseJump.second})",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Gold500
                                    ) {
                                        Text(
                                            text = "Open Ayah →",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF071F14),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.filteredSurahs.isEmpty()) {
                    item(key = "search_empty_state", contentType = "empty_state") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No Surahs Found for \"$localSearchQuery\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Try searching by Arabic name (e.g. يس), English name (e.g. Yasin), Surah number (36), or verse (2:255).",
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        localSearchQuery = ""
                                        quranViewModel.updateSearchQuery("")
                                    }
                                ) {
                                    Text("Clear Search")
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredSurahs,
                        key = { surah -> "search_surah_${surah.number}" },
                        contentType = { "surah_row" }
                    ) { surah ->
                        val isPlayingThisSurah = playbackState.isPlaying && playbackState.currentSurah == surah.number
                        SurahCard(
                            surah = surah,
                            isBookmarked = bookmarkedSurahSet.contains(surah.number),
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
                }
            }
        }
    }
}

@Composable
private fun HomeTopActionPill(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(0.9.dp, HomeGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .size(34.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun HomeSegmentedTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) HomeEmeraldDark else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, HomeGoldBright) else null,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (selected) HomeGoldBright else HomeEmeraldDark.copy(alpha = 0.78f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeFilterPill(
    label: String,
    selected: Boolean,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) HomeEmeraldDark else HomeWarmIvory,
        border = BorderStroke(
            width = if (selected) 1.1.dp else 0.9.dp,
            color = if (selected) HomeGoldBright else HomeGold.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) HomeGoldBright else HomeEmeraldMid,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = if (selected) Color.White else HomeEmeraldDark,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun HomeJuzCard(
    juz: JuzInfo,
    onClick: () -> Unit,
    onReadWithTranslation: () -> Unit = onClick,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = HomeWarmIvory,
        border = BorderStroke(1.1.dp, HomeGold.copy(alpha = 0.5f)),
        shadowElevation = 1.5.dp,
        modifier = modifier.fillMaxWidth()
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
                        .clip(RoundedCornerShape(11.dp))
                        .background(HeaderLogoBrush)
                        .border(1.dp, HomeGold.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${juz.number}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = HomeGoldBright
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Para ${juz.number} • ${juz.nameTransliteration}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = HomeEmeraldDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${juz.urduTitle} • Pages ${juz.startPage}–${juz.endPage}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 16.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = HomeEmeraldMid,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${juz.startSurahName} ${juz.startAyah} → ${juz.endSurahName} ${juz.endAyah}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = Color(0xFF4A6355),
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
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = HomeEmeraldDark,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        onClick = onClick,
                        shape = RoundedCornerShape(7.dp),
                        color = HomeEmeraldDark,
                        border = BorderStroke(0.8.dp, HomeGold)
                    ) {
                        Text(
                            text = "مصحف ورق",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = HomeGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        onClick = onReadWithTranslation,
                        shape = RoundedCornerShape(7.dp),
                        color = HomeGold.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, HomeGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "ترجمہ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = HomeEmeraldDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PopularSurahCard(
    item: PopularSurahItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(15.dp),
        color = HomeWarmIvory,
        border = BorderStroke(1.1.dp, HomeGold.copy(alpha = 0.55f)),
        shadowElevation = 1.5.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HeaderLogoBrush)
                    .border(1.dp, HomeGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = HomeGoldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.titleEnglish,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = HomeEmeraldDark
                    )
                    Text(
                        text = item.titleArabic,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = UthmanicHafsFontFamily,
                            fontSize = 18.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = HomeEmeraldDark
                    )
                }
                Text(
                    text = item.titleUrdu,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = Color(0xFF8B6914)
                )
                Text(
                    text = item.virtueHadith,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = Color(0xFF3E5649),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = HomeEmeraldDark.copy(alpha = 0.08f),
                        border = BorderStroke(0.6.dp, HomeEmeraldDark.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "${item.ayahCount} Verses • ${item.revelation}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = HomeEmeraldDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickNavButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    urduLabel: String = ""
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = HomeWarmIvory,
        border = BorderStroke(1.dp, HomeGold.copy(alpha = 0.55f)),
        shadowElevation = 1.5.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 7.dp, horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(HeaderLogoBrush)
                    .border(0.8.dp, HomeGold.copy(alpha = 0.7f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = HomeGoldBright,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(3.5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = HomeEmeraldDark,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (urduLabel.isNotBlank()) {
                Text(
                    text = urduLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = Color(0xFF8B6914),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
