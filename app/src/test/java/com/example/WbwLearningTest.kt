package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertTextContains
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DifficultWordsStore
import com.example.data.local.WbwLearningStore
import com.example.data.local.WbwQuiz
import com.example.ui.components.WbwWordQuizDialog
import com.example.util.QuranWordByWordEngine.WordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Word-by-word studio: learned words, meaning quiz. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class WbwLearningTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var ctx: Context

    private val fatiha1 = listOf(
        WordItem("بِسْمِ", "نام سے", "In the name"),
        WordItem("ٱللَّهِ", "اللہ کے", "of Allah"),
        WordItem("ٱلرَّحْمَٰنِ", "بہت مہربان", "the Most Gracious"),
        WordItem("ٱلرَّحِيمِ", "نہایت رحم والا", "the Most Merciful")
    )

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        listOf("wbw_audio_studio_prefs", "hifz_prefs").forEach {
            ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun `learned words are saved per ayah and counted`() {
        WbwLearningStore.setLearned(ctx, 1, 1, 2, true)
        WbwLearningStore.setLearned(ctx, 1, 1, 4, true)
        WbwLearningStore.setLearned(ctx, 1, 2, 1, true)
        var set = WbwLearningStore.learned(ctx)
        assertEquals(2, WbwLearningStore.learnedInAyah(set, 1, 1, 4))
        assertEquals(1, WbwLearningStore.learnedInAyah(set, 1, 2, 4))
        set = WbwLearningStore.setLearned(ctx, 1, 1, 2, false)
        assertEquals(1, WbwLearningStore.learnedInAyah(set, 1, 1, 4))
        assertEquals(set, WbwLearningStore.learned(ctx))
    }

    @Test
    fun `quiz has one question per word with four different options and the right answer among them`() {
        val pool = listOf("زمین", "آسمان", "دن", "رات", "نام سے", "لوگ")
        repeat(20) { seed ->
            val qs = WbwQuiz.build(fatiha1, pool, Random(seed))
            assertEquals(4, qs.size)
            qs.forEachIndexed { i, q ->
                assertEquals(i + 1, q.position)
                assertEquals(fatiha1[i].arabic, q.arabic)
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.distinct().size)
                assertEquals(fatiha1[i].urdu, q.correct)
                assertEquals(1, q.options.count { it == fatiha1[i].urdu })
            }
        }
    }

    @Test
    fun `quiz still offers four options for a short ayah with no surah meanings, and skips words without a meaning`() {
        val words = listOf(WordItem("الٓمٓ", "", ""), WordItem("ذَٰلِكَ", "وہ", "That"))
        val qs = WbwQuiz.build(words, emptyList(), Random(1))
        assertEquals(1, qs.size)
        assertEquals(2, qs[0].position)
        assertEquals(4, qs[0].options.distinct().size)
        assertEquals("وہ", qs[0].correct)
    }

    @Test
    fun `answering the quiz marks learned or difficult words and shows the score`() {
        val answers = mutableListOf<Pair<Int, Boolean>>()
        compose.setContent {
            WbwWordQuizDialog(
                surahNumber = 1, ayahNumber = 1, surahNameArabic = "الفاتحة",
                words = fatiha1.take(2),
                onPlayWord = { _, _ -> },
                onAnswer = { pos, arabic, meaning, right ->
                    answers += pos to right
                    if (!right) DifficultWordsStore.markMissed(ctx, 1, 1, pos, arabic, meaning)
                },
                onNextAyah = {},
                onDismiss = {}
            )
        }
        compose.waitUntil(5_000) { runCatching { compose.onNodeWithTag("wbw_quiz_option_0").assertIsDisplayed() }.isSuccess }
        // Word 1: pick the right meaning
        compose.onNodeWithText("نام سے").performClick()
        compose.onNodeWithTag("wbw_quiz_next").performScrollTo().performClick()
        // Word 2: pick a wrong one (any option that is not the right meaning)
        val wrong = (0..3).first { i ->
            compose.onAllNodes(hasTestTag("wbw_quiz_option_$i") and hasText("اللہ کے", substring = true))
                .fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithTag("wbw_quiz_option_$wrong").performScrollTo().performClick()
        compose.onNodeWithTag("wbw_quiz_next").performScrollTo().performClick()

        assertEquals(listOf(1 to true, 2 to false), answers)
        compose.onNodeWithTag("wbw_quiz_score").assertIsDisplayed()
        val difficult = DifficultWordsStore.all(ctx)
        assertEquals(1, difficult.size)
        assertEquals(2, difficult[0].position)
        assertTrue(difficult[0].meaning == "اللہ کے")
    }

    @Test
    fun `studio marks a word learned, hides meanings and opens the quiz`() {
        com.example.util.QuranWordByWordEngine.init(ctx)
        compose.setContent {
            com.example.ui.components.WordByWordAudioStudioDialog(initialSurahNumber = 1, initialAyahNumber = 1, onDismiss = {})
        }
        compose.waitUntil(20_000) {
            compose.onAllNodes(hasTestTag("wbw_studio_list")).fetchSemanticsNodes().isNotEmpty() &&
                runCatching {
                    compose.onNodeWithTag("wbw_studio_list").performScrollToNode(hasTestTag("wbw_learned_toggle_1"))
                }.isSuccess
        }
        compose.onNodeWithTag("wbw_studio_list").performScrollToNode(hasTestTag("wbw_learned_toggle_1"))
        compose.onNodeWithTag("wbw_learned_toggle_1").performClick()
        compose.waitForIdle()
        assertTrue(WbwLearningStore.key(1, 1, 1) in WbwLearningStore.learned(ctx))
        compose.onNodeWithTag("wbw_studio_list").performScrollToNode(hasTestTag("wbw_learned_count"))
        compose.onNodeWithTag("wbw_learned_count").assertTextContains(
            "یاد: ${com.example.data.dataset.JuzDataset.toArabicNumerals(1)}/", substring = true
        )

        compose.onNodeWithTag("wbw_hide_meanings").performClick()
        compose.onAllNodes(hasText("ٹیپ کر کے معنی دیکھیں", substring = true)).fetchSemanticsNodes().let {
            assertTrue("meanings hidden on the cards", it.isNotEmpty())
        }

        compose.onNodeWithTag("wbw_open_quiz").performClick()
        compose.onNodeWithTag("wbw_quiz_dialog").assertIsDisplayed()
    }
}
