package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScholarType
import com.example.data.model.ThematicTopic
import com.example.ui.theme.*
import com.example.ui.viewmodel.QuizUiState
import com.example.ui.viewmodel.StudyViewModel

private val RoyalEmeraldDark = Color(0xFF06291C)
private val RoyalEmeraldMid = Color(0xFF0D4A33)
private val RoyalGold = Color(0xFFD4AF37)
private val RoyalGoldLight = Color(0xFFF3E5AB)
private val RoyalParchment = Color(0xFFFFFDF7)

private data class QuizSubjectInfo(
    val key: String,
    val titleUrdu: String,
    val titleEn: String,
    val badgeCount: String
)

private val ExamPrepSubjects = listOf(
    QuizSubjectInfo("All", "تمام مضامین", "All Subjects", "40"),
    QuizSubjectInfo("Ulum al-Quran", "علومِ قرآن", "Quranic Sciences", "4"),
    QuizSubjectInfo("Tafsir Understanding", "فہمِ تفسیر", "Tafsir & Exegesis", "5"),
    QuizSubjectInfo("Surah Insights", "سورہ معارف", "Surah Insights", "5"),
    QuizSubjectInfo("Verse Meanings", "معانیِ آیات", "Verse Meanings", "4"),
    QuizSubjectInfo("Seerah", "سیرت النبی ﷺ", "Prophetic Seerah", "3"),
    QuizSubjectInfo("Hadith & Sunnah", "حدیث و سنت", "Hadith Sciences", "3"),
    QuizSubjectInfo("Fiqh & Ibadat", "فقہ و عبادات", "Fiqh & Worship", "3"),
    QuizSubjectInfo("Aqidah & Tawheed", "عقائد و توحید", "Aqidah & Iman", "3"),
    QuizSubjectInfo("Qisas al-Anbiya", "قصص الانبیاء", "Prophets' Stories", "3"),
    QuizSubjectInfo("Sahabah & History", "صحابہ و تاریخ", "Sahabah & History", "3"),
    QuizSubjectInfo("Tajweed & Grammar", "تجوید و لغت", "Tajweed & Grammar", "2"),
    QuizSubjectInfo("Quranic History", "تاریخِ نزول", "Revelation History", "2")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningHubScreen(
    studyViewModel: StudyViewModel,
    onNavigateToSurah: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit,
    initialTab: Int = 0,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(initialTab) }
    val quizState by studyViewModel.quizState.collectAsState()
    val selectedTopic by studyViewModel.selectedTopic.collectAsState()

    val handleBack: () -> Unit = {
        if (selectedTab == 1 && selectedTopic != null) {
            studyViewModel.clearSelectedTopic()
        } else if (selectedTab != 0) {
            selectedTab = 0
        } else {
            onNavigateBack()
        }
    }

    BackHandler(onBack = handleBack)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── COMPACT ROYAL HEADER & 3-PILL TAB BAR (Zero Wasted Space) ──
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = RoyalEmeraldDark,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    RoyalEmeraldDark,
                                    RoyalEmeraldMid,
                                    RoyalEmeraldDark
                                )
                            )
                        )
                        .statusBarsPadding() // header text below the clock, green behind it
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                onClick = handleBack,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("learning_hub_back_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = RoyalGoldLight,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column {
                                Text(
                                    text = "Quran & Islamic Exam Prep Hub",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "قرآنی و اسلامی مضامین کی جامع تیاری اور کوئز",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = RoyalGoldLight.copy(alpha = 0.92f),
                                    maxLines = 1
                                )
                            }
                        }

                        // Language Switcher + XP Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val nextLangMode = when (quizState.languageMode) {
                                "BILINGUAL" -> "URDU"
                                "URDU" -> "ENGLISH"
                                else -> "BILINGUAL"
                            }
                            val langLabel = when (quizState.languageMode) {
                                "URDU" -> "اردو"
                                "ENGLISH" -> "EN"
                                else -> "اردو+EN"
                            }
                            Surface(
                                onClick = { studyViewModel.setLanguageMode(nextLangMode) },
                                shape = RoundedCornerShape(8.dp),
                                color = RoyalGold.copy(alpha = 0.18f),
                                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.75f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = "Switch Language",
                                        tint = RoyalGoldLight,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = langLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalGoldLight
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${quizState.xpPoints} XP",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalGoldLight
                                    )
                                }
                            }
                        }
                    }

                    // Compact 3-Pill Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.26f))
                            .border(0.8.dp, RoyalGold.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val tabs = listOf(
                            Triple(0, "اسلامی کوئز • Quiz", Icons.Filled.Quiz),
                            Triple(1, "مضامین • Topics", Icons.Filled.Topic),
                            Triple(2, "۷ مفسرین • Scholars", Icons.Filled.School)
                        )
                        tabs.forEach { (index, label, icon) ->
                            val isSelected = selectedTab == index
                            Surface(
                                onClick = { selectedTab = index },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) RoyalGold else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) RoyalEmeraldDark else RoyalGoldLight.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) RoyalEmeraldDark else Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> QuizSection(
                    quizState = quizState,
                    onSelectOption = { studyViewModel.selectQuizOption(it) },
                    onSubmitAnswer = { studyViewModel.submitAnswer() },
                    onNextQuestion = { studyViewModel.nextQuestion() },
                    onRestartQuiz = { studyViewModel.startNewQuiz() },
                    onSelectCategory = { studyViewModel.setQuizCategory(it) },
                    onSelectQuizLength = { studyViewModel.setQuizLength(it) },
                    onRevealHint = { studyViewModel.revealHint() },
                    onUseFiftyFifty = { studyViewModel.useFiftyFiftyLifeline() },
                    onOpenVerseInReader = onNavigateToSurah
                )
                1 -> ThematicTopicsSection(
                    topics = studyViewModel.thematicTopics,
                    selectedTopic = selectedTopic,
                    onSelectTopic = { studyViewModel.selectTopic(it) },
                    onClearTopic = { studyViewModel.clearSelectedTopic() },
                    onNavigateToSurah = onNavigateToSurah
                )
                2 -> ScholarsBioSection()
            }
        }
    }
}

@Composable
fun QuizSection(
    quizState: QuizUiState,
    onSelectOption: (Int) -> Unit,
    onSubmitAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    onSelectCategory: (String) -> Unit = {},
    onSelectQuizLength: (Int) -> Unit = {},
    onRevealHint: () -> Unit = {},
    onUseFiftyFifty: () -> Unit = {},
    onOpenVerseInReader: (Int, Int) -> Unit = { _, _ -> }
) {
    val showUrdu = quizState.languageMode == "BILINGUAL" || quizState.languageMode == "URDU"
    val showEnglish = quizState.languageMode == "BILINGUAL" || quizState.languageMode == "ENGLISH"
    var showSubjectsDrawer by remember { mutableStateOf(false) }

    if (quizState.isQuizFinished) {
        val totalQ = quizState.questions.size.coerceAtLeast(1)
        val percentage = ((quizState.score.toFloat() / totalQ) * 100).toInt()
        val (rankTitleUrdu, rankTitleEn) = when {
            percentage >= 90 -> "ممتاز و فاضل (درجۂ کمال)" to "Master of Islamic Sciences"
            percentage >= 70 -> "طالبِ علمِ رشید (شاندار کارکردگی)" to "Advanced Scholar"
            percentage >= 50 -> "متلاشیِ علم (اچھی کوشش)" to "Dedicated Seeker"
            else -> "مبتدی طالبِ علم (جاری رکھیں)" to "Aspiring Learner"
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalEmeraldDark),
                    border = BorderStroke(1.2.dp, RoyalGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_results_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(RoyalEmeraldMid, RoyalEmeraldDark)
                                )
                            )
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold.copy(alpha = 0.22f))
                                    .border(1.5.dp, RoyalGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = RoyalGoldLight,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "ماشاء اللہ! کوئز مکمل ہوا • Quiz Completed",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = RoyalGoldLight
                                )
                                Text(
                                    text = "$rankTitleUrdu • $rankTitleEn",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuizResultStatBox(
                                modifier = Modifier.weight(1f),
                                labelUrdu = "درست جواب",
                                labelEn = "Score",
                                value = "${quizState.score}/$totalQ"
                            )
                            QuizResultStatBox(
                                modifier = Modifier.weight(1f),
                                labelUrdu = "کامیابی",
                                labelEn = "Accuracy",
                                value = "$percentage%"
                            )
                            QuizResultStatBox(
                                modifier = Modifier.weight(1f),
                                labelUrdu = "پوائنٹس",
                                labelEn = "Earned XP",
                                value = "+${quizState.xpPoints}"
                            )
                            QuizResultStatBox(
                                modifier = Modifier.weight(1f),
                                labelUrdu = "تسلسل",
                                labelEn = "Streak",
                                value = "${quizState.bestStreak} 🔥"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onRestartQuiz,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = RoyalEmeraldDark
                            ),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "نیا کوئز شروع کریں • Start New Quiz",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفصیلی جائزہ اور وضاحت • Detailed Review",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                    )
                    Text(
                        text = "${quizState.questions.size} سوالات",
                        style = TextStyle(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Gold700
                    )
                }
            }

            itemsIndexed(quizState.questions) { qIndex, question ->
                val userChoice = quizState.userAnswers[qIndex]
                val isCorrect = userChoice == question.correctIndex
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (isCorrect) Emerald700.copy(alpha = 0.6f) else Color(0xFFD32F2F).copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCorrect) Emerald100 else Color(0xFFFFEBEE)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCorrect) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                        contentDescription = null,
                                        tint = if (isCorrect) Emerald700 else Color(0xFFD32F2F),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isCorrect) "سوال ${qIndex + 1}: درست" else "سوال ${qIndex + 1}: غلط",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCorrect) Emerald700 else Color(0xFFD32F2F)
                                    )
                                }
                            }

                            Text(
                                text = "${question.categoryUrdu.ifBlank { question.category }} • ${question.surahRef}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Gold700
                            )
                        }

                        if (question.questionUrdu.isNotBlank() && showUrdu) {
                            Text(
                                text = question.questionUrdu,
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDirection = TextDirection.Rtl,
                                    textAlign = TextAlign.Right,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (showEnglish) {
                            Text(
                                text = question.question,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val correctUrdu = question.optionsUrdu.getOrNull(question.correctIndex) ?: ""
                        val correctEn = question.options.getOrNull(question.correctIndex) ?: ""
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Emerald100.copy(alpha = 0.65f),
                            border = BorderStroke(0.8.dp, Emerald700.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "✓ صحیح جواب: ${if (correctUrdu.isNotBlank()) "$correctUrdu • " else ""}$correctEn",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald700,
                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                )
                                if (question.explanationUrdu.isNotBlank() && showUrdu) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = question.explanationUrdu,
                                        style = TextStyle(
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            textDirection = TextDirection.Rtl,
                                            textAlign = TextAlign.Right,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Color(0xFF0A2E1F)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        val currentQ = quizState.questions.getOrNull(quizState.currentQuestionIndex) ?: return

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(top = 5.dp, bottom = 12.dp)
        ) {
            // ── TIER 1: COMPACT SUBJECT SELECTOR + EXPANDABLE 12-SUBJECT EXAM PREP GRID ──
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // "All Subjects Grid" Toggle Pill
                        Surface(
                            onClick = { showSubjectsDrawer = !showSubjectsDrawer },
                            shape = RoundedCornerShape(9.dp),
                            color = if (showSubjectsDrawer) RoyalGold else RoyalEmeraldDark,
                            border = BorderStroke(1.dp, RoyalGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (showSubjectsDrawer) Icons.Filled.ExpandLess else Icons.Filled.GridView,
                                    contentDescription = "All Subjects",
                                    tint = if (showSubjectsDrawer) RoyalEmeraldDark else RoyalGoldLight,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "مضامین (${ExamPrepSubjects.size - 1})",
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (showSubjectsDrawer) RoyalEmeraldDark else RoyalGoldLight
                                )
                            }
                        }

                        // Horizontal Scrollable Subject Chips
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExamPrepSubjects.forEach { subj ->
                                val isSelected = quizState.selectedCategory.equals(subj.key, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        onSelectCategory(subj.key)
                                        showSubjectsDrawer = false
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSelected) RoyalEmeraldMid else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.1.dp else 0.7.dp,
                                        color = if (isSelected) RoyalGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${subj.titleUrdu} • ${subj.titleEn}",
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Exam-Prep Subject Grid (when user taps "مضامین (12)")
                    AnimatedVisibility(
                        visible = showSubjectsDrawer,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = RoyalEmeraldDark),
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "امتحانی تیاری کے لیے مضمون منتخب کریں • Select Subject",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalGoldLight,
                                        fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(5, 10, 20, 40).forEach { count ->
                                            val isLenSelected = quizState.quizLength == count
                                            Surface(
                                                onClick = { onSelectQuizLength(count) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isLenSelected) RoyalGold else Color.White.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = if (count == 40) "All" else "${count}Q",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isLenSelected) RoyalEmeraldDark else Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                // 3-Column Compact Subject Grid
                                ExamPrepSubjects.chunked(3).forEach { rowSubjects ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        rowSubjects.forEach { subj ->
                                            val isSel = quizState.selectedCategory.equals(subj.key, ignoreCase = true)
                                            Surface(
                                                onClick = {
                                                    onSelectCategory(subj.key)
                                                    showSubjectsDrawer = false
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSel) RoyalGold else RoyalEmeraldMid.copy(alpha = 0.7f),
                                                border = BorderStroke(
                                                    0.8.dp,
                                                    if (isSel) Color.White else RoyalGold.copy(alpha = 0.4f)
                                                )
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = subj.titleUrdu,
                                                        style = TextStyle(
                                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                                            fontSize = 13.5.sp,
                                                            lineHeight = 17.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                        ),
                                                        color = if (isSel) RoyalEmeraldDark else Color.White,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = subj.titleEn,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSel) RoyalEmeraldDark.copy(alpha = 0.85f) else RoyalGoldLight,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        repeat(3 - rowSubjects.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── TIER 2: SLEEK SINGLE-LINE PROGRESS & SCORE STRIP ──
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.45f)),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RoyalEmeraldMid
                                ) {
                                    Text(
                                        text = "Q ${quizState.currentQuestionIndex + 1}/${quizState.questions.size}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalGoldLight
                                    )
                                }
                                Text(
                                    text = currentQ.categoryUrdu.ifBlank { currentQ.category },
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (quizState.currentStreak > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFFFF3E0),
                                        border = BorderStroke(0.7.dp, Color(0xFFFF9800))
                                    ) {
                                        Text(
                                            text = "🔥 ${quizState.currentStreak}",
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFE65100)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RoyalGold.copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, RoyalGold)
                                ) {
                                    Text(
                                        text = "Score: ${quizState.score}/${quizState.questions.size}",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Gold900
                                    )
                                }

                                val nextLen = when (quizState.quizLength) {
                                    5 -> 10
                                    10 -> 20
                                    20 -> 40
                                    else -> 5
                                }
                                Surface(
                                    onClick = { onSelectQuizLength(nextLen) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "${quizState.questions.size}Q ↻",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Compact Step-Dot Progress Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quizState.questions.indices.forEach { idx ->
                                val answeredChoice = quizState.userAnswers[idx]
                                val isCurrent = idx == quizState.currentQuestionIndex
                                val stepColor = when {
                                    answeredChoice != null && answeredChoice == quizState.questions[idx].correctIndex -> Emerald700
                                    answeredChoice != null -> Color(0xFFD32F2F)
                                    isCurrent -> RoyalGold
                                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (isCurrent) 5.dp else 4.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(stepColor)
                                )
                            }
                        }
                    }
                }
            }

            // ── TIER 3: COMPACT ILLUMINATED QUESTION CARD ──
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.1.dp, RoyalGold.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Metadata + Lifelines in ONE unified compact top row!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = RoyalEmeraldMid.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "${currentQ.difficultyUrdu} • ${currentQ.difficulty}",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalEmeraldMid
                                    )
                                }

                                if (currentQ.surahRef.isNotBlank()) {
                                    Text(
                                        text = currentQ.surahRef,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Gold700,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Compact Inline Lifelines (Hint + 50:50)
                            if (!quizState.isAnswerSubmitted) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (currentQ.hint.isNotBlank() || currentQ.hintUrdu.isNotBlank()) {
                                        Surface(
                                            onClick = onRevealHint,
                                            enabled = !quizState.isHintRevealed,
                                            shape = RoundedCornerShape(6.dp),
                                            color = RoyalGold.copy(alpha = 0.18f),
                                            border = BorderStroke(0.7.dp, RoyalGold.copy(alpha = 0.6f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lightbulb,
                                                    contentDescription = "Hint",
                                                    tint = Gold700,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = "اشارہ",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Gold900,
                                                    fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                                                )
                                            }
                                        }
                                    }

                                    val canUse5050 = quizState.fiftyFiftyRemaining > 0 && quizState.eliminatedOptions.isEmpty()
                                    Surface(
                                        onClick = onUseFiftyFifty,
                                        enabled = canUse5050,
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (canUse5050) RoyalEmeraldMid.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(
                                            0.7.dp,
                                            if (canUse5050) RoyalEmeraldMid.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = "50:50 (${quizState.fiftyFiftyRemaining})",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canUse5050) RoyalEmeraldMid else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Sacred Arabic Verse Banner
                        if (currentQ.arabicSnippet.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = RoyalEmeraldDark,
                                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentQ.arabicSnippet,
                                    fontFamily = AmiriQuranFontFamily,
                                    fontSize = 16.5.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    color = RoyalGoldLight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Urdu Question Text
                        if (showUrdu && currentQ.questionUrdu.isNotBlank()) {
                            Text(
                                text = currentQ.questionUrdu,
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 17.5.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // English Question Text
                        if (showEnglish) {
                            Text(
                                text = currentQ.question,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Revealed Hint Callout
                        AnimatedVisibility(
                            visible = quizState.isHintRevealed,
                            enter = fadeIn() + expandVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFFF8E1),
                                border = BorderStroke(0.8.dp, RoyalGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (showUrdu && currentQ.hintUrdu.isNotBlank()) {
                                        Text(
                                            text = "💡 اشارہ: ${currentQ.hintUrdu}",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                textDirection = TextDirection.Rtl,
                                                textAlign = TextAlign.Right,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            ),
                                            color = Gold900,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (showEnglish && currentQ.hint.isNotBlank()) {
                                        Text(
                                            text = "💡 ${currentQ.hint}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Gold900
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── TIER 4: COMPACT OPTION CARDS (A, B, C, D) ──
            items(currentQ.options.indices.toList()) { index ->
                val optionTextEn = currentQ.options[index]
                val optionTextUrdu = currentQ.optionsUrdu.getOrNull(index) ?: ""
                val isSelected = quizState.selectedOptionIndex == index
                val isAnswerSubmitted = quizState.isAnswerSubmitted
                val isCorrectAnswer = index == currentQ.correctIndex
                val isEliminated = index in quizState.eliminatedOptions

                val cardColor = when {
                    isEliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    !isAnswerSubmitted && isSelected -> RoyalEmeraldMid.copy(alpha = 0.14f)
                    isAnswerSubmitted && isCorrectAnswer -> Emerald100
                    isAnswerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFFFEBEE)
                    else -> MaterialTheme.colorScheme.surface
                }

                val borderColor = when {
                    isEliminated -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    !isAnswerSubmitted && isSelected -> RoyalEmeraldMid
                    isAnswerSubmitted && isCorrectAnswer -> Emerald700
                    isAnswerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFD32F2F)
                    else -> RoyalGold.copy(alpha = 0.40f)
                }

                val badgeBg = when {
                    isAnswerSubmitted && isCorrectAnswer -> Emerald700
                    isAnswerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFD32F2F)
                    isSelected -> RoyalEmeraldMid
                    else -> RoyalEmeraldMid.copy(alpha = 0.12f)
                }

                val badgeTextColor = when {
                    isSelected || (isAnswerSubmitted && isCorrectAnswer) || (isAnswerSubmitted && isSelected) -> Color.White
                    else -> RoyalEmeraldMid
                }

                Card(
                    onClick = { onSelectOption(index) },
                    enabled = !isAnswerSubmitted && !isEliminated,
                    shape = RoundedCornerShape(11.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(
                        if (isSelected || (isAnswerSubmitted && isCorrectAnswer)) 1.5.dp else 0.9.dp,
                        borderColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isEliminated) 0.45f else 1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(badgeBg)
                                .border(
                                    0.8.dp,
                                    if (isSelected) RoyalGold else RoyalGold.copy(alpha = 0.4f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${('A' + index)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeTextColor
                            )
                        }

                        Spacer(modifier = Modifier.width(9.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (showUrdu && optionTextUrdu.isNotBlank()) {
                                Text(
                                    text = optionTextUrdu,
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 15.5.sp,
                                        lineHeight = 21.sp,
                                        fontWeight = if (isSelected || (isAnswerSubmitted && isCorrectAnswer)) FontWeight.Bold else FontWeight.Normal,
                                        textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                                        textDirection = TextDirection.Rtl,
                                        textAlign = TextAlign.Right,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (isAnswerSubmitted && isCorrectAnswer) Color(0xFF063321) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (showEnglish) {
                                Text(
                                    text = optionTextEn,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None,
                                    fontWeight = if (isSelected || (isAnswerSubmitted && isCorrectAnswer)) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isAnswerSubmitted && isCorrectAnswer) Color(0xFF063321) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        if (isAnswerSubmitted) {
                            if (isCorrectAnswer) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Correct",
                                    tint = Emerald700,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Cancel,
                                    contentDescription = "Incorrect",
                                    tint = Color(0xFFD32F2F),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.RadioButtonChecked,
                                contentDescription = "Selected",
                                tint = RoyalEmeraldMid,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ── TIER 5: COMPACT SUBMIT / NEXT & SCHOLARLY EXPLANATION ──
            item {
                if (quizState.isAnswerSubmitted) {
                    val isUserCorrect = quizState.selectedOptionIndex == currentQ.correctIndex
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = RoyalParchment),
                        border = BorderStroke(1.1.dp, RoyalGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                        imageVector = if (isUserCorrect) Icons.Filled.Verified else Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = if (isUserCorrect) Emerald700 else RoyalEmeraldMid,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isUserCorrect) "ماشاء اللہ! درست جواب — علمی وضاحت:" else "علمی و تحقیقی وضاحت:",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalEmeraldDark
                                    )
                                }

                                Surface(
                                    onClick = { onOpenVerseInReader(currentQ.surahNumber, currentQ.ayahNumber) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = RoyalEmeraldMid.copy(alpha = 0.12f),
                                    border = BorderStroke(0.7.dp, RoyalEmeraldMid.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = RoyalEmeraldMid,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "آیت کھولیں",
                                            style = TextStyle(
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = RoyalEmeraldMid
                                        )
                                    }
                                }
                            }

                            if (showUrdu && currentQ.explanationUrdu.isNotBlank()) {
                                Text(
                                    text = currentQ.explanationUrdu,
                                    style = TextStyle(
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        textDirection = TextDirection.Rtl,
                                        textAlign = TextAlign.Right,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = Color(0xFF14261D),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (showEnglish) {
                                Text(
                                    text = currentQ.explanation,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFF2B3E34)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onNextQuestion,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalEmeraldMid,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        val isLast = quizState.currentQuestionIndex == quizState.questions.size - 1
                        Text(
                            text = if (isLast) "نتائج دیکھیں • View Final Results" else "اگلا سوال • Next Question",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = RoyalGoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    Button(
                        onClick = onSubmitAnswer,
                        enabled = quizState.selectedOptionIndex != null,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalEmeraldMid,
                            contentColor = Color.White,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "جواب جمع کریں • Submit Answer",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp,
                            fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizResultStatBox(
    modifier: Modifier = Modifier,
    labelUrdu: String,
    labelEn: String,
    value: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.25f),
        border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = value,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RoyalGoldLight,
                maxLines = 1
            )
            Text(
                text = labelUrdu,
                style = TextStyle(
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontSize = 11.5.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1
            )
            Text(
                text = labelEn,
                fontSize = 8.5.sp,
                color = RoyalGoldLight.copy(alpha = 0.75f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun ThematicTopicsSection(
    topics: List<ThematicTopic>,
    selectedTopic: ThematicTopic?,
    onSelectTopic: (ThematicTopic) -> Unit,
    onClearTopic: () -> Unit,
    onNavigateToSurah: (Int, Int) -> Unit
) {
    if (selectedTopic != null) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClearTopic, modifier = Modifier.size(34.dp)) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Topics")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = selectedTopic.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = selectedTopic.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Text(
                    text = selectedTopic.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(selectedTopic.ayahs) { ayah ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Surah ${ayah.surahNumber}:${ayah.ayahNumber}",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            TextButton(
                                onClick = { onNavigateToSurah(ayah.surahNumber, ayah.ayahNumber) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Open in Reader", fontSize = 11.5.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ayah.textArabic,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = UthmanicHafsFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 30.sp
                            ),
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val settingsManager = remember { com.example.data.preferences.AppSettingsManager(context) }
                        val appSettings by settingsManager.settings.collectAsState()
                        val resolvedUrdu by produceState(
                            initialValue = com.example.data.local.QuranOfflineDataLoader.peekUrduTranslation(
                                surahNumber = ayah.surahNumber,
                                ayahNumber = ayah.ayahNumber,
                                translator = appSettings.urduTranslator,
                                fallback = ayah.translationUrdu
                            ),
                            ayah.surahNumber,
                            ayah.ayahNumber,
                            appSettings.urduTranslator
                        ) {
                            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.example.data.local.QuranOfflineDataLoader.getUrduTranslation(
                                    surahNumber = ayah.surahNumber,
                                    ayahNumber = ayah.ayahNumber,
                                    translator = appSettings.urduTranslator
                                ).ifBlank { ayah.translationUrdu }
                            }
                            if (loaded.isNotBlank()) value = loaded
                        }
                        if (resolvedUrdu.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = resolvedUrdu,
                                style = TextStyle(
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 21.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl
                                ),
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = ayah.translation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
        ) {
            items(topics) { topic ->
                Card(
                    onClick = { onSelectTopic(topic) },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoyalEmeraldMid.copy(alpha = 0.12f))
                                .border(0.9.dp, RoyalGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = RoyalEmeraldMid,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Gold100
                            ) {
                                Text(
                                    text = topic.category,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gold900
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = topic.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScholarsBioSection() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
    ) {
        items(com.example.data.local.TafsirJsonStore.availableScholars(), key = { it.name }) { scholar ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scholar.scholarName,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = scholar.era,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = Gold700,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = scholar.urduName,
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "مؤلف: ${scholar.authorUrdu} (${scholar.eraUrdu}) • منہج: ${scholar.focusUrdu.ifBlank { scholar.focus }}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            style = TextStyle(
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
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
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = scholar.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
