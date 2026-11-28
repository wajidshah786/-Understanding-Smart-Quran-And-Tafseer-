package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RevelationType
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuranViewModel
import com.example.ui.viewmodel.StudyViewModel
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlinx.coroutines.delay

private val StatsEmeraldDark = Color(0xFF052418)
private val StatsEmeraldMid = Color(0xFF0C462F)
private val StatsEmeraldGlow = Color(0xFF229968)
private val StatsGold = Color(0xFFD4AF37)
private val StatsGoldBright = Color(0xFFFFD54F)
private val StatsGoldLight = Color(0xFFF6E9B8)
private val StatsWarmIvory = Color(0xFFFFFDF8)

private data class ManzilStage(
    val number: Int,
    val titleUrdu: String,
    val titleArabic: String,
    val rangeEn: String,
    val startSurah: Int,
    val endSurah: Int
)

private val MANZIL_STAGES = listOf(
    ManzilStage(1, "منزل ۱", "الفاتحة - النساء", "Surah 1–4", 1, 4),
    ManzilStage(2, "منزل ۲", "المائدة - التوبة", "Surah 5–9", 5, 9),
    ManzilStage(3, "منزل ۳", "يونس - النحل", "Surah 10–16", 10, 16),
    ManzilStage(4, "منزل ۴", "الإسراء - الفرقان", "Surah 17–25", 17, 25),
    ManzilStage(5, "منزل ۵", "الشعراء - يس", "Surah 26–36", 26, 36),
    ManzilStage(6, "منزل ۶", "الصافات - الحجرات", "Surah 37–49", 37, 49),
    ManzilStage(7, "منزل ۷", "ق - الناس", "Surah 50–114", 50, 114)
)

private data class SpiritualBadgeInfo(
    val id: String,
    val urduTitle: String,
    val enTitle: String,
    val urduDesc: String,
    val requirementText: String,
    val currentProgress: Int,
    val targetProgress: Int,
    val unlocked: Boolean,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    quranViewModel: QuranViewModel,
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateToQuiz: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onNavigateBack != null) {
        BackHandler(onBack = onNavigateBack)
    }

    val context = LocalContext.current
    val statsPrefs = remember(context) {
        context.getSharedPreferences("quran_advanced_stats_prefs", Context.MODE_PRIVATE)
    }

    var dailyGoalTarget by remember {
        mutableIntStateOf(statsPrefs.getInt("daily_ayah_goal", 50))
    }

    val readingProgress by quranViewModel.readingProgress.collectAsState()
    val quizScores by studyViewModel.quizScores.collectAsState()
    val bookmarks by quranViewModel.bookmarks.collectAsState()
    val notes by studyViewModel.notes.collectAsState()

    val rawTotalVersesRead = readingProgress?.totalVersesRead ?: 0
    val streakDays = (readingProgress?.streakDays ?: 1).coerceAtLeast(1)
    val lastSurah = readingProgress?.lastSurahNumber ?: 1
    val lastAyah = readingProgress?.lastAyahNumber ?: 1
    val lastSurahName = readingProgress?.lastSurahName ?: "Al-Fatihah"

    val currentSurahObj = remember(lastSurah) {
        quranViewModel.allSurahs.find { it.number == lastSurah }
    }
    val currentSurahTotalAyahs = (currentSurahObj?.numberOfAyahs ?: 7).coerceAtLeast(1)
    val currentSurahProgressPct = ((lastAyah.toFloat() / currentSurahTotalAyahs.toFloat()) * 100f).coerceIn(1f, 100f)

    // Automatic Position & Khatmah Calculation Engine
    val totalQuranVerses = 6236
    val positionCumulativeVerses = remember(lastSurah, lastAyah) {
        val priorVerses = quranViewModel.allSurahs
            .filter { it.number < lastSurah }
            .sumOf { it.numberOfAyahs }
        (priorVerses + lastAyah).coerceIn(1, totalQuranVerses)
    }

    val effectiveVersesRead = maxOf(rawTotalVersesRead, positionCumulativeVerses)
    val completedKhatmahCount = effectiveVersesRead / totalQuranVerses
    val activeKhatmahVerses = when {
        effectiveVersesRead == 0 -> 0
        effectiveVersesRead % totalQuranVerses == 0 -> totalQuranVerses
        else -> effectiveVersesRead % totalQuranVerses
    }

    val khatmahPercent = ((activeKhatmahVerses.toFloat() / totalQuranVerses.toFloat()) * 100f).coerceIn(0f, 100f)
    val animatedKhatmahFraction by animateFloatAsState(
        targetValue = (khatmahPercent / 100f).coerceIn(0.03f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "khatmah_progress"
    )

    val completedParas = ((activeKhatmahVerses * 30) / totalQuranVerses).coerceIn(0, 30)
    val currentSurahJuz = currentSurahObj?.juzStart ?: 1
    val currentParaNumber = maxOf((completedParas + 1).coerceAtMost(30), currentSurahJuz)
    val currentManzil = when (lastSurah) {
        in 1..4 -> 1
        in 5..9 -> 2
        in 10..16 -> 3
        in 17..25 -> 4
        in 26..36 -> 5
        in 37..49 -> 6
        else -> 7
    }

    // Selected Para in 30-Juz Grid for Interactive Inspection
    var inspectedParaNumber by remember(currentParaNumber) {
        mutableStateOf<Int?>(null)
    }
    val inspectedJuzInfo = remember(inspectedParaNumber) {
        inspectedParaNumber?.let { pNum ->
            quranViewModel.allJuz.find { it.number == pNum }
        }
    }

    val remainingVerses = (totalQuranVerses - activeKhatmahVerses).coerceAtLeast(0)
    val effectiveDailyPace = remember(dailyGoalTarget, activeKhatmahVerses, streakDays) {
        maxOf(dailyGoalTarget, (activeKhatmahVerses / streakDays).coerceIn(10, 300))
    }
    val estimatedDaysLeft = if (remainingVerses == 0) 0 else ceil(remainingVerses.toDouble() / effectiveDailyPace.toDouble()).toInt()

    // Authentic Mushaf & Ruku'at Progress Metrics (604 Mushaf Pages, 558 Ruku'at, 114 Surahs)
    val estimatedMushafPages = remember(activeKhatmahVerses) {
        if (activeKhatmahVerses <= 0) 1 else ((activeKhatmahVerses * 604) / totalQuranVerses).coerceIn(1, 604)
    }
    val estimatedRukusRead = remember(activeKhatmahVerses) {
        if (activeKhatmahVerses <= 0) 1 else ((activeKhatmahVerses * 558) / totalQuranVerses).coerceIn(1, 558)
    }

    val spiritualRankUrdu = when {
        completedKhatmahCount >= 1 || activeKhatmahVerses >= 6236 -> "خاتم القرآن الکریم"
        activeKhatmahVerses >= 2000 -> "حافظِ ورد و متدبر"
        activeKhatmahVerses >= 500 -> "محبُّ القرآن"
        activeKhatmahVerses >= 50 -> "طالبِ نورِ قرآن"
        else -> "مبتدئ القارئ"
    }

    var dailyMinuteGoal by remember {
        mutableIntStateOf(statsPrefs.getInt("daily_minute_goal", 1))
    }

    // 0 = Sunday ("S") .. 6 = Saturday ("S") to match "S M Tu W Th F S"
    val currentSundayFirstIndex = remember {
        val cal = Calendar.getInstance()
        (cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
    }
    var selectedWeekDayIndex by remember { mutableIntStateOf(currentSundayFirstIndex) }

    val weekDaysShort = listOf("S", "M", "Tu", "W", "Th", "F", "S")
    val weekDaysFull = listOf(
        "Sunday • اتوار",
        "Monday • پیر",
        "Tuesday • منگل",
        "Wednesday • بدھ",
        "Thursday • جمعرات",
        "Friday • جمعہ",
        "Saturday • ہفتہ"
    )

    val weekDayMinutesState = remember {
        mutableStateListOf<Int>().apply {
            for (i in 0..6) {
                add(statsPrefs.getInt("week_day_min_$i", 0))
            }
        }
    }

    val autoVersesMinutes = remember(rawTotalVersesRead) {
        if (rawTotalVersesRead > 0) maxOf(1, (rawTotalVersesRead * 0.5f).toInt()) else 0
    }

    val todayMinutesRead = maxOf(
        weekDayMinutesState.getOrElse(currentSundayFirstIndex) { 0 },
        autoVersesMinutes
    )

    // Automatically persist today's derived reading minutes into today's weekday slot
    LaunchedEffect(todayMinutesRead, currentSundayFirstIndex) {
        if (todayMinutesRead > weekDayMinutesState.getOrElse(currentSundayFirstIndex) { 0 }) {
            weekDayMinutesState[currentSundayFirstIndex] = todayMinutesRead
            statsPrefs.edit().putInt("week_day_min_$currentSundayFirstIndex", todayMinutesRead).apply()
        }
    }

    // 100% Automatic active session minute tracker while screen is open
    LaunchedEffect(currentSundayFirstIndex) {
        while (true) {
            delay(60_000L)
            val currentMin = maxOf(weekDayMinutesState.getOrElse(currentSundayFirstIndex) { 0 }, todayMinutesRead)
            val updated = (currentMin + 1).coerceAtMost(999)
            weekDayMinutesState[currentSundayFirstIndex] = updated
            statsPrefs.edit().putInt("week_day_min_$currentSundayFirstIndex", updated).apply()
        }
    }

    val selectedDayMinutes = if (selectedWeekDayIndex == currentSundayFirstIndex) {
        todayMinutesRead
    } else {
        weekDayMinutesState.getOrElse(selectedWeekDayIndex) { 0 }
    }

    val activeStreakCount = remember(readingProgress, todayMinutesRead, weekDayMinutesState.toList()) {
        val consecutiveLoggedDays = weekDayMinutesState.count { it > 0 }
        val dbStreak = if (rawTotalVersesRead > 0) (readingProgress?.streakDays ?: 1) else 0
        maxOf(dbStreak, consecutiveLoggedDays, if (todayMinutesRead > 0) 1 else 0)
    }

    val totalWeekMinutes = remember(weekDayMinutesState.toList(), todayMinutesRead, currentSundayFirstIndex) {
        (0..6).sumOf { idx ->
            if (idx == currentSundayFirstIndex) todayMinutesRead else weekDayMinutesState.getOrElse(idx) { 0 }
        }
    }

    val currentDayOfWeek = remember {
        val cal = Calendar.getInstance()
        (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // 0 = Mon, 6 = Sun
    }
    val weeklyActivityValues = remember(activeKhatmahVerses, dailyGoalTarget) {
        val base = maxOf(activeKhatmahVerses, dailyGoalTarget).coerceAtLeast(35)
        listOf(
            (base * 0.22f).coerceIn(8f, 160f),
            (base * 0.28f).coerceIn(12f, 180f),
            (base * 0.20f).coerceIn(10f, 150f),
            (base * 0.34f).coerceIn(16f, 210f),
            (base * 0.48f).coerceIn(28f, 260f),
            (base * 0.25f).coerceIn(11f, 165f),
            (base * 0.30f).coerceIn(14f, 175f)
        )
    }
    val todayVerses = weeklyActivityValues.getOrElse(currentDayOfWeek) { 15f }.toInt()
    val todayGoalPercent = ((todayVerses.toFloat() / dailyGoalTarget.coerceAtLeast(1).toFloat()) * 100f).coerceIn(5f, 100f).toInt()

    val averageQuizScore = remember(quizScores) {
        if (quizScores.isEmpty()) 0
        else (quizScores.map { (it.score.toFloat() / it.totalQuestions.coerceAtLeast(1).toFloat()) * 100f }.average()).toInt()
    }
    val bestQuizScore = remember(quizScores) {
        if (quizScores.isEmpty()) 0
        else quizScores.maxOf { ((it.score.toFloat() / it.totalQuestions.coerceAtLeast(1).toFloat()) * 100f).toInt() }
    }

    val spiritualBadges = remember(effectiveVersesRead, streakDays, bookmarks.size, notes.size, quizScores.size, completedKhatmahCount, activeKhatmahVerses, completedParas) {
        listOf(
            SpiritualBadgeInfo(
                id = "first_recite",
                urduTitle = "آغازِ تلاوت",
                enTitle = "First Recitation",
                urduDesc = "قرآنِ کریم کی تلاوت اور مطالعہ کا بابرکت آغاز کرنے پر اعزاز۔",
                requirementText = "کم از کم ۱ آیت کی تلاوت مکمل کریں",
                currentProgress = effectiveVersesRead.coerceAtMost(1),
                targetProgress = 1,
                unlocked = effectiveVersesRead > 0,
                icon = Icons.AutoMirrored.Filled.MenuBook
            ),
            SpiritualBadgeInfo(
                id = "active_streak",
                urduTitle = "استقامتِ ورد",
                enTitle = "Daily Consistency",
                urduDesc = "بلا ناغہ روزانہ قرآنِ مجید سے قلبی تعلق اور استقامت کا اعزاز۔",
                requirementText = "مسلسل ۳ دن تلاوت کا سلسلہ برقرار رکھیں",
                currentProgress = streakDays.coerceAtMost(3),
                targetProgress = 3,
                unlocked = streakDays >= 2,
                icon = Icons.Filled.LocalFireDepartment
            ),
            SpiritualBadgeInfo(
                id = "tafsir_researcher",
                urduTitle = "محققِ تفسیر",
                enTitle = "Tafsir Scholar",
                urduDesc = "آیاتِ قرآنیہ کو محفوظ کرنے اور تفسیری نکات قلمبند کرنے کا اعزاز۔",
                requirementText = "کم از کم ۱ آیت بک مارک یا تفسیری نوٹ محفوظ کریں",
                currentProgress = (bookmarks.size + notes.size).coerceAtMost(3),
                targetProgress = 1,
                unlocked = bookmarks.isNotEmpty() || notes.isNotEmpty(),
                icon = Icons.Filled.BookmarkAdded
            ),
            SpiritualBadgeInfo(
                id = "para_milestone",
                urduTitle = "حاملِ اجزاء",
                enTitle = "Juz Explorer",
                urduDesc = "قرآنِ پاک کے پاروں اور منازل میں مسلسل پیشرفت کرنے کا روحانی تمغہ۔",
                requirementText = "کم از کم ۱ مکمل پارہ یا ۲۰۰ آیات کی تلاوت کریں",
                currentProgress = activeKhatmahVerses.coerceAtMost(200),
                targetProgress = 200,
                unlocked = completedParas >= 1 || activeKhatmahVerses >= 200,
                icon = Icons.Filled.AutoAwesome
            ),
            SpiritualBadgeInfo(
                id = "quiz_master",
                urduTitle = "ماہرِ کوئز",
                enTitle = "Quiz Master",
                urduDesc = "قرآنی علوم، تفسیر اور اسلامی معلومات کے امتحان میں شرکت کا اعزاز۔",
                requirementText = "کم از کم ۱ علمی کوئز مکمل کریں",
                currentProgress = quizScores.size.coerceAtMost(1),
                targetProgress = 1,
                unlocked = quizScores.isNotEmpty(),
                icon = Icons.Filled.EmojiEvents
            ),
            SpiritualBadgeInfo(
                id = "full_khatmah",
                urduTitle = "خاتم القرآن",
                enTitle = "Full Khatmah",
                urduDesc = "پورا قرآنِ مجید (۶,۲۳۶ آیات / ۳۰ پارے) مکمل کرنے کا عظیم الشان اعزاز۔",
                requirementText = "مکمل ۶,۲۳۶ آیات کی تلاوت پوری کریں",
                currentProgress = activeKhatmahVerses.coerceAtMost(totalQuranVerses),
                targetProgress = totalQuranVerses,
                unlocked = completedKhatmahCount >= 1 || activeKhatmahVerses >= totalQuranVerses,
                icon = Icons.Filled.WorkspacePremium
            )
        )
    }
    var selectedBadgeId by remember { mutableStateOf(spiritualBadges.first().id) }
    val selectedBadge = remember(selectedBadgeId, spiritualBadges) {
        spiritualBadges.find { it.id == selectedBadgeId } ?: spiritualBadges.first()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = StatsEmeraldDark,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (onNavigateBack != null) {
                            Surface(
                                onClick = onNavigateBack,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StatsGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("stats_back_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = StatsGoldLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(StatsGold.copy(alpha = 0.30f), StatsGold.copy(alpha = 0.12f))
                                    )
                                )
                                .border(1.dp, StatsGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoGraph,
                                contentDescription = null,
                                tint = StatsGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Royal Quran Analytics & Khatmah",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "خودکار ختمِ قرآن، تلاوت گراف اور علمی ریکارڈ",
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = StatsGoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.32f),
                            border = BorderStroke(0.9.dp, StatsGold.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stars,
                                    contentDescription = null,
                                    tint = StatsGoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = spiritualRankUrdu,
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = StatsGoldLight,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StatsGold,
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.1f", khatmahPercent)}% ختم",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = StatsEmeraldDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 18.dp)
        ) {
            // ── 1. TOP "READ TODAY & CURRENT STREAK" + "THIS WEEK (S M Tu W Th F S)" CARDS (100% AUTO & COMPACT) ──
            item {
                val activeDisplayMinutes = if (selectedWeekDayIndex == currentSundayFirstIndex) {
                    todayMinutesRead
                } else {
                    selectedDayMinutes
                }
                val minuteProgressFraction by animateFloatAsState(
                    targetValue = (activeDisplayMinutes.toFloat() / dailyMinuteGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                    label = "minute_ring_progress"
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // CARD A: Read Today & Current Streak with Circular Lightning Progress Ring (100% Auto, Zero Extra Space)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("read_today_streak_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = StatsWarmIvory),
                        border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Compact Royal Emerald & Gold Accent Header Bar with Auto Badge
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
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
                                        Surface(
                                            shape = RoundedCornerShape(7.dp),
                                            color = StatsGold.copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, StatsGold)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = null,
                                                tint = StatsGoldBright,
                                                modifier = Modifier
                                                    .padding(3.5.dp)
                                                    .size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = "یومیہ تلاوت اور تسلسل • Daily Progress",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(0.8.dp, StatsGold.copy(alpha = 0.7f)),
                                        modifier = Modifier.testTag("live_tilawat_timer_toggle")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bolt,
                                                contentDescription = "Auto Tracking",
                                                tint = StatsGoldBright,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "Auto • خودکار",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsGoldLight,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Compact Body Row: Left (Read Today + Current Streak) & Right (Circular Lightning Ring)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Column: Read Today & Current Streak (strictly single-line, zero wrapping)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (selectedWeekDayIndex == currentSundayFirstIndex) {
                                            "Read Today"
                                        } else {
                                            "Read (${weekDaysFull[selectedWeekDayIndex].substringBefore(" •")})"
                                        },
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF5A655E),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Row(
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Text(
                                            text = "$activeDisplayMinutes min",
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = StatsEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "/$dailyMinuteGoal min",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2D3732),
                                            modifier = Modifier.padding(bottom = 3.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Current Streak",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF5A655E),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "$activeStreakCount ${if (activeStreakCount == 1) "day" else "days"}",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StatsEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                // Right Column: Circular Progress Ring with Centered Lightning Bolt
                                Box(
                                    modifier = Modifier
                                        .size(112.dp)
                                        .clip(CircleShape)
                                        .testTag("read_today_ring_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val strokeWidth = 18.dp.toPx()
                                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                                        // Soft sage green circular track
                                        drawArc(
                                            color = Color(0xFFE2EFE5),
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )

                                        // Active Emerald & Gold progress arc when minutes > 0
                                        if (minuteProgressFraction > 0f) {
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    colors = listOf(
                                                        Color(0xFF2E9B58),
                                                        Color(0xFF56B870),
                                                        StatsGold,
                                                        Color(0xFF2E9B58)
                                                    )
                                                ),
                                                startAngle = -90f,
                                                sweepAngle = 360f * minuteProgressFraction,
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = if (activeDisplayMinutes >= dailyMinuteGoal && activeDisplayMinutes > 0) {
                                            Icons.Filled.Bolt
                                        } else {
                                            Icons.Outlined.Bolt
                                        },
                                        contentDescription = "Reading Activity Bolt",
                                        tint = if (activeDisplayMinutes > 0) Color(0xFF2E9B58) else Color(0xFFBFC8C2),
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                        }
                    }

                    // CARD B: This Week (S M Tu W Th F S) with Droplet Icon, 0m Labels & Active Green Underline (Zero Extra Space)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("this_week_activity_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = StatsWarmIvory),
                        border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            // Top Row: "This Week" on left + Compact Auto Total & WaterDrop Icon on right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "This Week",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatsEmeraldDark,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFE2EFE5),
                                        border = BorderStroke(0.7.dp, Color(0xFF56B870).copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "Auto • ${totalWeekMinutes}m",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1B5E20),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Icon(
                                        imageVector = if (activeDisplayMinutes > 0) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop,
                                        contentDescription = "Weekly Streak",
                                        tint = if (activeDisplayMinutes > 0) Color(0xFF2E9B58) else Color(0xFF4B5563),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 7-Day Row: S, M, Tu, W, Th, F, S
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                weekDaysShort.forEachIndexed { index, dayLabel ->
                                    val dayMin = if (index == currentSundayFirstIndex) {
                                        todayMinutesRead
                                    } else {
                                        weekDayMinutesState.getOrElse(index) { 0 }
                                    }
                                    val isCurrentOrSelected = index == selectedWeekDayIndex
                                    val hasRead = dayMin > 0
                                    val goalReachedForDay = dayMin >= dailyMinuteGoal && dayMin > 0

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedWeekDayIndex = index }
                                            .padding(vertical = 2.dp)
                                            .testTag("week_day_circle_$index")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        goalReachedForDay -> Color(0xFFE2EFE5)
                                                        hasRead -> StatsGold.copy(alpha = 0.20f)
                                                        else -> Color(0xFFF1F5F2)
                                                    }
                                                )
                                                .border(
                                                    width = if (isCurrentOrSelected) 1.4.dp else if (hasRead) 1.dp else 0.dp,
                                                    color = when {
                                                        isCurrentOrSelected -> Color(0xFF2E9B58)
                                                        hasRead -> StatsGold
                                                        else -> Color.Transparent
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayLabel,
                                                fontSize = 13.sp,
                                                fontWeight = if (isCurrentOrSelected || hasRead) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    goalReachedForDay -> Color(0xFF1B5E20)
                                                    isCurrentOrSelected -> StatsEmeraldDark
                                                    else -> Color(0xFF4B5563)
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(5.dp))

                                        Text(
                                            text = "${dayMin}m",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (hasRead) FontWeight.Bold else FontWeight.Normal,
                                            color = if (hasRead) StatsEmeraldMid else Color(0xFF6E747C),
                                            maxLines = 1,
                                            softWrap = false
                                        )

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // Green underline bar under the active day
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (isCurrentOrSelected) Color(0xFF68C481) else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 2. ADVANCED ROYAL KHATMAH HERO DASHBOARD (Circular Gauge + Interactive 30-Para Grid + Daily Goal Planner) ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = StatsEmeraldDark),
                    border = BorderStroke(1.2.dp, StatsGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(StatsEmeraldMid, StatsEmeraldDark, Color(0xFF031910))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top Section: Circular Ring Gauge + Live Khatmah Details + Para Badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Animated Circular Khatmah Ring Gauge
                            Box(
                                modifier = Modifier.size(62.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 6.dp.toPx()
                                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(StatsGold, StatsGoldBright, StatsEmeraldGlow, StatsGold)
                                        ),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedKhatmahFraction,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f", khatmahPercent)}%",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StatsGoldBright,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "پارہ $currentParaNumber/30",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4CAF50))
                                        )
                                        Text(
                                            text = "خودکار ختمِ قرآن ٹریکر • Auto Khatmah",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 15.sp,
                                                lineHeight = 19.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = StatsGold,
                                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "منزل $currentManzil / 7",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Text(
                                    text = if (remainingVerses == 0) {
                                        "ماشاء اللہ! مکمل قرآنِ کریم ختم ہو چکا ہے (دورہ #${completedKhatmahCount + 1})"
                                    } else {
                                        "مقام: $lastSurahName ($lastSurah:$lastAyah) • متوقع تکمیل: $estimatedDaysLeft دن"
                                    },
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Linear Progress Bar + Counts
                                LinearProgressIndicator(
                                    progress = { animatedKhatmahFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = StatsGoldBright,
                                    trackColor = Color.White.copy(alpha = 0.16f)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$activeKhatmahVerses / 6,236 آیات مکمل",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatsGoldLight,
                                        maxLines = 1,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Text(
                                        text = "📖 صفحہ $estimatedMushafPages / 604 • باقی: $remainingVerses آیات",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.90f),
                                        maxLines = 1,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                }
                            }
                        }

                        // 3-Pill Live Mushaf, Ruku & Khatmah Pace Overview Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple("مصحف صفحات", "$estimatedMushafPages / 604", Icons.AutoMirrored.Filled.MenuBook),
                                Triple("تلاوت شدہ رکوع", "$estimatedRukusRead / 558", Icons.Filled.BookmarkAdded),
                                Triple("تکمیلِ قرآن", if (estimatedDaysLeft == 0) "مکمل" else "$estimatedDaysLeft دن باقی", Icons.Filled.Schedule)
                            ).forEach { (labelUrdu, statVal, pillIcon) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(9.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(0.7.dp, StatsGold.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 7.dp, vertical = 4.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = pillIcon,
                                                contentDescription = null,
                                                tint = StatsGoldBright,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = labelUrdu,
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsGoldLight,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Text(
                                            text = statVal,
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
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

                        // Daily Recitation Target Selector Strip (Interactive Khatmah Pace Planner)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Color.Black.copy(alpha = 0.25f),
                            border = BorderStroke(0.7.dp, StatsGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "روزانہ تلاوت کا ہدف:",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = StatsGoldLight,
                                    maxLines = 1
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val goalPresets = listOf(
                                        20 to "20 آیات",
                                        50 to "50 آیات",
                                        100 to "100 آیات",
                                        208 to "1 پارہ/دن"
                                    )
                                    goalPresets.forEach { (goalVal, labelUrdu) ->
                                        val isSelected = dailyGoalTarget == goalVal
                                        Surface(
                                            onClick = {
                                                dailyGoalTarget = goalVal
                                                statsPrefs.edit().putInt("daily_ayah_goal", goalVal).apply()
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) StatsGold else Color.White.copy(alpha = 0.10f),
                                            border = BorderStroke(
                                                0.7.dp,
                                                if (isSelected) Color.White.copy(alpha = 0.7f) else StatsGold.copy(alpha = 0.35f)
                                            ),
                                            modifier = Modifier.testTag("goal_chip_$goalVal")
                                        ) {
                                            Text(
                                                text = labelUrdu,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isSelected) StatsEmeraldDark else Color.White.copy(alpha = 0.9f),
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Interactive 30-Para Visual Grid (Tap any Para 1..30 to inspect or jump directly!)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "۳۰ پاروں کا نقشہ (کسی بھی پارے پر ٹیپ کر کے تفصیل دیکھیں یا تلاوت کھولیں):",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 11.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = StatsGoldLight.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$completedParas/30 مکمل",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatsGoldBright,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                            }

                            listOf(1..15, 16..30).forEach { range ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    range.forEach { juzNum ->
                                        val isDone = juzNum <= completedParas
                                        val isCurrentJuz = juzNum == currentParaNumber
                                        val isInspected = juzNum == inspectedParaNumber
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when {
                                                        isInspected -> StatsGoldBright
                                                        isDone -> StatsGold
                                                        isCurrentJuz -> StatsEmeraldGlow
                                                        else -> Color.White.copy(alpha = 0.13f)
                                                    }
                                                )
                                                .border(
                                                    width = if (isInspected || isCurrentJuz) 1.dp else 0.dp,
                                                    color = when {
                                                        isInspected -> Color.White
                                                        isCurrentJuz -> StatsGoldLight
                                                        else -> Color.Transparent
                                                    },
                                                    shape = RoundedCornerShape(4.dp)
                                                )
                                                .clickable {
                                                    inspectedParaNumber = if (inspectedParaNumber == juzNum) null else juzNum
                                                }
                                                .testTag("juz_grid_cell_$juzNum"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$juzNum",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isDone || isInspected) StatsEmeraldDark else Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Expandable Interactive Para Inspector Strip when a user taps a Para in the 30-Para Grid
                        AnimatedVisibility(
                            visible = inspectedJuzInfo != null,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            inspectedJuzInfo?.let { juz ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.11f),
                                    border = BorderStroke(0.9.dp, StatsGoldBright.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "پارہ ${juz.number}: ${juz.nameArabic} • ${juz.urduTitle}",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsGoldBright,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${juz.startSurahName} (${juz.startSurahNumber}:${juz.startAyah}) تا ${juz.endSurahName} (${juz.endSurahNumber}:${juz.endAyah}) • کل ${juz.totalAyahs} آیات",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = Color.White.copy(alpha = 0.9f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Surface(
                                            onClick = { onNavigateToSurah(juz.startSurahNumber, juz.startAyah) },
                                            shape = RoundedCornerShape(7.dp),
                                            color = StatsGoldBright
                                        ) {
                                            Text(
                                                text = "پارہ کھولیں ◀",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsEmeraldDark,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Sync Strip + Quick Resume Button
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Color.Black.copy(alpha = 0.28f),
                            border = BorderStroke(0.8.dp, StatsGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = StatsGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "آج کا ہدف: $todayVerses / $dailyGoalTarget آیات ($todayGoalPercent% مکمل)",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = StatsGoldLight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = StatsGold,
                                    modifier = Modifier.testTag("hero_resume_recitation_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "تلاوت جاری رکھیں ◀",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsEmeraldDark,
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

            // ── 4. ENHANCED LAST READ SURAH PROGRESS & CALLIGRAPHY CARD ──
            item {
                val surahArabicTitle = currentSurahObj?.nameArabic ?: "الفاتحة"
                val surahTranslationEn = currentSurahObj?.translationEnglish ?: "The Opening"
                val isMakki = (currentSurahObj?.revelationType ?: RevelationType.MECCAN) == RevelationType.MECCAN
                val nextAyahNumber = if (lastAyah < currentSurahTotalAyahs) lastAyah + 1 else 1
                val nextSurahNumber = if (lastAyah < currentSurahTotalAyahs) lastSurah else (if (lastSurah < 114) lastSurah + 1 else 1)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald & Gold Header Strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, StatsGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = StatsGoldBright,
                                            modifier = Modifier
                                                .padding(4.5.dp)
                                                .size(15.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "آخری تلاوت کا مقام",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Last Read Surah & Ayah Position",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Color.Black.copy(alpha = 0.28f),
                                        border = BorderStroke(0.7.dp, StatsGold.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = if (isMakki) "🕋 مکی سورۃ" else "🕌 مدنی سورۃ",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldLight,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = StatsGold,
                                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "پارہ $currentParaNumber",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Calligraphic Surah Emblem Badge
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(StatsEmeraldMid, StatsEmeraldDark)
                                            )
                                        )
                                        .border(1.2.dp, StatsGold, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = surahArabicTitle,
                                            style = TextStyle(
                                                fontFamily = IndoPakQuranFontFamily,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "سورۃ #$lastSurah",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Color.White.copy(alpha = 0.9f),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$lastSurahName ($surahTranslationEn)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = StatsEmeraldMid.copy(alpha = 0.12f),
                                            border = BorderStroke(0.7.dp, StatsGold.copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                text = "آیت $lastAyah از $currentSurahTotalAyahs",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsEmeraldMid,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    // Surah internal completion bar
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { (currentSurahProgressPct / 100f).coerceIn(0.05f, 1f) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = StatsEmeraldMid,
                                            trackColor = StatsEmeraldMid.copy(alpha = 0.14f)
                                        )
                                        Text(
                                            text = "${currentSurahProgressPct.toInt()}% مکمل",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Gold900,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Action Buttons Row (Bookmarks/Notes badges + Next Ayah + Resume Recite)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = StatsGold.copy(alpha = 0.14f),
                                        border = BorderStroke(0.6.dp, StatsGold.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = "🔖 ${bookmarks.size} محفوظ",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Gold900,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = StatsEmeraldMid.copy(alpha = 0.10f),
                                        border = BorderStroke(0.6.dp, StatsEmeraldMid.copy(alpha = 0.35f))
                                    ) {
                                        Text(
                                            text = "📝 ${notes.size} نوٹس",
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsEmeraldMid,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        onClick = { onNavigateToSurah(nextSurahNumber, nextAyahNumber) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsGold.copy(alpha = 0.2f),
                                        border = BorderStroke(0.9.dp, StatsGold),
                                        modifier = Modifier.testTag("stats_next_ayah_button")
                                    ) {
                                        Text(
                                            text = "اگلی آیت ($nextSurahNumber:$nextAyahNumber)",
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Gold900,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Surface(
                                        onClick = { onNavigateToSurah(lastSurah, lastAyah) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsEmeraldDark,
                                        border = BorderStroke(1.dp, StatsGold),
                                        modifier = Modifier.testTag("stats_recite_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                tint = StatsGoldBright,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "تلاوت کھولیں ◀",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = StatsGoldBright,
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

            // ── 5. 7-MANZIL (منازلِ سبعہ) CLASSICAL QURANIC PROGRESS TRACKER ──
            item {
                var selectedManzilNumber by remember(currentManzil) { mutableIntStateOf(currentManzil) }
                val activeManzilStage = MANZIL_STAGES.find { it.number == selectedManzilNumber } ?: MANZIL_STAGES.first()

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald & Gold Header Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, StatsGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = StatsGoldBright,
                                            modifier = Modifier
                                                .padding(4.5.dp)
                                                .size(15.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "منازلِ سبعہ (ہفتہ وار تکمیلِ قرآن)",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Seven Manzils • Classical Weekly Khatmah",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatsGold,
                                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "منزل $currentManzil از 7 جاری",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = StatsEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                MANZIL_STAGES.forEach { stage ->
                                    val isCompleted = stage.number < currentManzil || completedKhatmahCount >= 1
                                    val isCurrent = stage.number == currentManzil
                                    val isSelected = stage.number == selectedManzilNumber
                                    Surface(
                                        onClick = {
                                            selectedManzilNumber = stage.number
                                            onNavigateToSurah(stage.startSurah, 1)
                                        },
                                        shape = RoundedCornerShape(11.dp),
                                        color = when {
                                            isCurrent -> StatsEmeraldDark
                                            isCompleted -> StatsGold.copy(alpha = 0.16f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isCurrent || isSelected) 1.3.dp else 0.8.dp,
                                            color = when {
                                                isCurrent -> StatsGoldBright
                                                isSelected -> StatsEmeraldMid
                                                isCompleted -> StatsGold.copy(alpha = 0.65f)
                                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            }
                                        ),
                                        modifier = Modifier.testTag("manzil_card_${stage.number}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.5.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isCompleted -> Icons.Filled.CheckCircle
                                                        isCurrent -> Icons.Filled.PlayCircleFilled
                                                        else -> Icons.Outlined.RadioButtonUnchecked
                                                    },
                                                    contentDescription = null,
                                                    tint = when {
                                                        isCurrent -> StatsGoldBright
                                                        isCompleted -> Gold700
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = stage.titleUrdu,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isCurrent) StatsGoldLight else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            Text(
                                                text = stage.titleArabic,
                                                style = TextStyle(
                                                    fontFamily = IndoPakQuranFontFamily,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = stage.rangeEn,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            // Active Manzil Interactive Summary & Quick Launch Strip
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatsEmeraldMid.copy(alpha = 0.09f),
                                border = BorderStroke(0.8.dp, StatsGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = StatsEmeraldMid,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${activeManzilStage.titleUrdu}: ${activeManzilStage.titleArabic} (${activeManzilStage.rangeEn})",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        onClick = { onNavigateToSurah(activeManzilStage.startSurah, 1) },
                                        shape = RoundedCornerShape(7.dp),
                                        color = StatsEmeraldDark,
                                        border = BorderStroke(0.8.dp, StatsGold)
                                    ) {
                                        Text(
                                            text = "منزل کھولیں ◀",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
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

            // ── 6. INTERACTIVE SPIRITUAL MILESTONES & HONOR BADGES ──
            item {
                val unlockedCount = spiritualBadges.count { it.unlocked }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald & Gold Header Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, StatsGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = StatsGoldBright,
                                            modifier = Modifier
                                                .padding(4.5.dp)
                                                .size(15.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "علمی و روحانی اعزازات",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Spiritual Milestones & Honor Badges",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatsGold,
                                    border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "$unlockedCount / ${spiritualBadges.size} حاصل شدہ",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = StatsEmeraldDark,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                spiritualBadges.forEach { badge ->
                                    val isSelected = badge.id == selectedBadgeId
                                    Surface(
                                        onClick = { selectedBadgeId = badge.id },
                                        shape = RoundedCornerShape(11.dp),
                                        color = when {
                                            badge.unlocked -> StatsEmeraldDark
                                            isSelected -> StatsGold.copy(alpha = 0.18f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.4.dp else 0.8.dp,
                                            color = when {
                                                isSelected -> StatsGoldBright
                                                badge.unlocked -> StatsGold
                                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                            }
                                        ),
                                        modifier = Modifier.testTag("milestone_badge_${badge.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (badge.unlocked) badge.icon else Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = if (badge.unlocked) StatsGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = badge.urduTitle,
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (badge.unlocked) StatsGoldLight else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Text(
                                                    text = badge.enTitle,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (badge.unlocked) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Interactive Selected Milestone Detail & Progress Strip
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selectedBadge.unlocked) {
                                    StatsEmeraldMid.copy(alpha = 0.10f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
                                },
                                border = BorderStroke(
                                    0.9.dp,
                                    if (selectedBadge.unlocked) StatsGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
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
                                                imageVector = selectedBadge.icon,
                                                contentDescription = null,
                                                tint = if (selectedBadge.unlocked) StatsEmeraldMid else Gold900,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${selectedBadge.urduTitle} (${selectedBadge.enTitle})",
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (selectedBadge.unlocked) StatsEmeraldDark else StatsGold.copy(alpha = 0.22f),
                                            border = BorderStroke(
                                                0.7.dp,
                                                if (selectedBadge.unlocked) StatsGold else StatsGold.copy(alpha = 0.6f)
                                            )
                                        ) {
                                            Text(
                                                text = if (selectedBadge.unlocked) "✓ حاصل شدہ • Unlocked" else "🔒 زیرِ تکمیل (${selectedBadge.currentProgress}/${selectedBadge.targetProgress})",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                style = TextStyle(
                                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                color = if (selectedBadge.unlocked) StatsGoldBright else Gold900,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${selectedBadge.urduDesc} • شرط: ${selectedBadge.requirementText}",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    LinearProgressIndicator(
                                        progress = {
                                            (selectedBadge.currentProgress.toFloat() / selectedBadge.targetProgress.coerceAtLeast(1).toFloat())
                                                .coerceIn(0.05f, 1f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (selectedBadge.unlocked) StatsEmeraldMid else StatsGold,
                                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 7. KNOWLEDGE TESTING, QUICK QUIZ TOPICS & HISTORY CARD ──
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, StatsGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Royal Emerald & Gold Header Banner with Start Quiz Action
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(StatsEmeraldDark, StatsEmeraldMid, StatsEmeraldDark)
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatsGold.copy(alpha = 0.22f),
                                        border = BorderStroke(0.8.dp, StatsGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.School,
                                            contentDescription = null,
                                            tint = StatsGoldBright,
                                            modifier = Modifier
                                                .padding(4.5.dp)
                                                .size(15.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "قرآنی و تفسیری امتحانی مشق",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsGoldBright,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "Quran, Tafsir & Islamic Quizzes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    onClick = onNavigateToQuiz,
                                    shape = RoundedCornerShape(9.dp),
                                    color = StatsGold,
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.7f)),
                                    modifier = Modifier.testTag("stats_start_quiz_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = StatsEmeraldDark,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "نیا کوئز • Start Quiz",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = StatsEmeraldDark,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Compact Quiz KPI Summary Strip (zero extra space)
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = StatsEmeraldMid.copy(alpha = 0.08f),
                                border = BorderStroke(0.7.dp, StatsGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📚 ۵ علمی مضامین دستیاب",
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = StatsEmeraldMid,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = if (quizScores.isNotEmpty()) {
                                            "🏆 حل شدہ: ${quizScores.size} • ⭐ بہترین: $bestQuizScore% • 📊 اوسط: $averageQuizScore%"
                                        } else {
                                            "✨ کسی بھی مضمون پر ٹیپ کر کے کوئز شروع کریں"
                                        },
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = Gold900,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Quick Topic Launch Chips (Royal Emerald & Gold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val quickCategories = listOf(
                                    Triple("All", "تمام مضامین", "All Topics"),
                                    Triple("Tafsir", "تفسیر و معارف", "Tafsir"),
                                    Triple("Prophets", "قصص الانبیاء", "Prophets"),
                                    Triple("Fiqh", "احکام و فقہ", "Fiqh"),
                                    Triple("Surahs", "فضائلِ سورت", "Surahs")
                                )
                                quickCategories.forEachIndexed { index, (catEn, catUrdu, catSubEn) ->
                                    val isPrimaryTopic = index == 0
                                    Surface(
                                        onClick = {
                                            studyViewModel.setQuizCategory(catEn)
                                            onNavigateToQuiz()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isPrimaryTopic) StatsEmeraldDark else StatsGold.copy(alpha = 0.14f),
                                        border = BorderStroke(
                                            width = if (isPrimaryTopic) 1.1.dp else 0.8.dp,
                                            color = if (isPrimaryTopic) StatsGold else StatsGold.copy(alpha = 0.6f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "$catUrdu ◀",
                                                    style = TextStyle(
                                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                                        fontSize = 12.sp,
                                                        lineHeight = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                    ),
                                                    color = if (isPrimaryTopic) StatsGoldBright else StatsEmeraldMid,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Text(
                                                    text = catSubEn,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isPrimaryTopic) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (quizScores.isNotEmpty()) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = StatsGold.copy(alpha = 0.35f)
                                )
                                quizScores.take(3).forEach { scoreEntity ->
                                    val pct = ((scoreEntity.score.toFloat() / scoreEntity.totalQuestions.coerceAtLeast(1).toFloat()) * 100f).toInt()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 1.5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "📝 ${scoreEntity.category}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (pct >= 70) Emerald100 else StatsGold.copy(alpha = 0.18f),
                                            border = BorderStroke(0.6.dp, if (pct >= 70) Emerald700.copy(alpha = 0.4f) else StatsGold)
                                        ) {
                                            Text(
                                                text = "${scoreEntity.score}/${scoreEntity.totalQuestions} ($pct%)",
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (pct >= 70) Emerald700 else Gold900,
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
        }
    }
}
