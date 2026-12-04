package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.dataset.JuzDataset
import com.example.data.local.WbwQuiz
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.UthmanicHafsFontFamily
import com.example.util.QuranWordByWordEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val QuizGreen = Color(0xFF064E3B)
private val QuizGold = Color(0xFFD4AF37)

private fun quizUrdu(size: Float, weight: FontWeight = FontWeight.Bold) = TextStyle(
    fontFamily = JameelNooriNastaleeqFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.5f).sp,
    textDirection = TextDirection.Rtl
)

/**
 * Quick meaning quiz for one ayah: each word's Arabic is shown (and heard), the reader picks its
 * Urdu meaning out of four. Right answers count toward "learned"; wrong ones go to the Hifz
 * Studio's difficult-words list for review.
 */
@Composable
fun WbwWordQuizDialog(
    surahNumber: Int,
    ayahNumber: Int,
    surahNameArabic: String,
    words: List<QuranWordByWordEngine.WordItem>,
    onPlayWord: (position: Int, arabic: String) -> Unit,
    onAnswer: (position: Int, arabic: String, meaning: String, correctFirstTry: Boolean) -> Unit,
    onNextAyah: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    // Wrong options come from the meanings of this whole surah, so they look like real choices
    val pool by produceState<List<String>?>(null, surahNumber) {
        value = withContext(Dispatchers.IO) {
            QuranWordByWordEngine.surahWords(surahNumber).values.flatten().map { it.urdu }
        }
    }
    var round by remember { mutableIntStateOf(0) }
    // Built once the surah's meanings are loaded, so the quiz never reshuffles under the reader
    val questions = remember(words, pool, round) { pool?.let { WbwQuiz.build(words, it) } ?: emptyList() }
    var current by remember(questions) { mutableIntStateOf(0) }
    var chosen by remember(questions, current) { mutableStateOf<Int?>(null) }
    var score by remember(questions) { mutableIntStateOf(0) }
    val finished = questions.isNotEmpty() && current >= questions.size
    val q = questions.getOrNull(current)

    // Hear each new word once, the way a teacher would say it
    LaunchedEffect(q) { q?.let { onPlayWord(it.position, it.arabic) } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFFFFFDF7),
            border = BorderStroke(1.5.dp, QuizGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wbw_quiz_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🎯 معنی کوئز • سورۃ $surahNameArabic • آیت ${JuzDataset.toArabicNumerals(ayahNumber)}",
                    style = quizUrdu(14f),
                    color = QuizGreen,
                    textAlign = TextAlign.Center
                )

                when {
                    pool == null -> Text(
                        text = "کوئز تیار ہو رہا ہے…",
                        style = quizUrdu(13f, FontWeight.Normal),
                        color = Color(0xFF475569)
                    )

                    questions.isEmpty() -> {
                        Text(
                            text = "اس آیت کے الفاظ کے معنی ابھی دستیاب نہیں۔",
                            style = quizUrdu(13f, FontWeight.Normal),
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center
                        )
                        QuizButton("بند کریں", QuizGreen, Color.White, Modifier.fillMaxWidth(), onDismiss)
                    }

                    finished -> {
                        val total = questions.size
                        val stars = when {
                            score == total -> "⭐⭐⭐"
                            score * 3 >= total * 2 -> "⭐⭐"
                            score * 3 >= total -> "⭐"
                            else -> ""
                        }
                        Text(
                            text = "نتیجہ: ${JuzDataset.toArabicNumerals(score)} / ${JuzDataset.toArabicNumerals(total)} $stars",
                            style = quizUrdu(18f),
                            color = QuizGreen,
                            modifier = Modifier.testTag("wbw_quiz_score")
                        )
                        Text(
                            text = when {
                                score == total -> "ماشاءاللہ! اس آیت کے سب الفاظ یاد ہیں۔"
                                score * 2 >= total -> "بہت اچھے! غلط الفاظ حفظ اسٹوڈیو کے «مشکل الفاظ» میں دہرائیں۔"
                                else -> "کوئی بات نہیں، الفاظ ایک بار پھر سنیں اور دوبارہ کوشش کریں۔"
                            },
                            style = quizUrdu(13f, FontWeight.Normal),
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            QuizButton("🔁 دوبارہ", Color.White, QuizGreen, Modifier.weight(1f)) { round++ }
                            if (onNextAyah != null) {
                                QuizButton("اگلی آیت ▶", QuizGreen, Color.White, Modifier.weight(1f), onNextAyah)
                            } else {
                                QuizButton("بند کریں", QuizGreen, Color.White, Modifier.weight(1f), onDismiss)
                            }
                        }
                    }

                    q != null -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سوال ${JuzDataset.toArabicNumerals(current + 1)}/${JuzDataset.toArabicNumerals(questions.size)}",
                                style = quizUrdu(12f),
                                color = Color(0xFF64748B)
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "درست: ${JuzDataset.toArabicNumerals(score)}",
                                style = quizUrdu(12f),
                                color = Color(0xFF059669)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { current.toFloat() / questions.size },
                            color = QuizGold,
                            trackColor = Color(0xFFF1F5F9),
                            modifier = Modifier.fillMaxWidth().height(4.dp)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = q.arabic,
                                style = TextStyle(
                                    fontFamily = UthmanicHafsFontFamily,
                                    fontSize = 36.sp,
                                    lineHeight = 52.sp,
                                    color = QuizGreen,
                                    textDirection = TextDirection.Rtl
                                ),
                                modifier = Modifier.testTag("wbw_quiz_word")
                            )
                            Spacer(Modifier.size(10.dp))
                            Surface(
                                onClick = { onPlayWord(q.position, q.arabic) },
                                shape = CircleShape,
                                color = QuizGreen,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen",
                                        tint = QuizGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "اس لفظ کا معنی کیا ہے؟",
                            style = quizUrdu(13f, FontWeight.Normal),
                            color = Color(0xFF334155)
                        )

                        q.options.forEachIndexed { i, option ->
                            val answered = chosen != null
                            val bg = when {
                                answered && i == q.correctIndex -> Color(0xFFD1FAE5)
                                answered && i == chosen -> Color(0xFFFEE2E2)
                                else -> Color.White
                            }
                            val border = when {
                                answered && i == q.correctIndex -> Color(0xFF059669)
                                answered && i == chosen -> Color(0xFFDC2626)
                                else -> Color(0xFFCBD5E1)
                            }
                            Surface(
                                onClick = {
                                    if (chosen == null) {
                                        chosen = i
                                        val right = i == q.correctIndex
                                        if (right) score++
                                        onAnswer(q.position, q.arabic, q.correct, right)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(1.2.dp, border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wbw_quiz_option_$i")
                            ) {
                                Text(
                                    text = (if (answered && i == q.correctIndex) "✓ " else if (answered && i == chosen) "✗ " else "") + option,
                                    style = quizUrdu(14f),
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (chosen != null) {
                            Text(
                                text = if (chosen == q.correctIndex) "✓ درست! ماشاءاللہ" else "درست معنی: ${q.correct}",
                                style = quizUrdu(13f),
                                color = if (chosen == q.correctIndex) Color(0xFF059669) else Color(0xFFB91C1C),
                                textAlign = TextAlign.Center
                            )
                            QuizButton(
                                text = if (current + 1 < questions.size) "اگلا لفظ ▶" else "نتیجہ دیکھیں",
                                bg = QuizGreen,
                                fg = Color.White,
                                modifier = Modifier.fillMaxWidth().testTag("wbw_quiz_next"),
                                onClick = { current++ }
                            )
                        } else {
                            QuizButton("بند کریں", Color.White, Color(0xFF64748B), Modifier.fillMaxWidth(), onDismiss)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizButton(text: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, QuizGreen),
        modifier = modifier.height(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, style = quizUrdu(14f), color = fg)
        }
    }
}
