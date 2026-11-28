package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.QuranMorphology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

/** Feature #13: the bundled official Quranic Arabic Corpus v0.4 file. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class QuranMorphologyAssetTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `bundled file is the unchanged official download`() {
        val bytes = ctx.assets.open(QuranMorphology.ASSET).use { it.readBytes() }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        assertEquals("a1d12923815341face765083805d2148ed2d9f5cc3f7d6665219d887675d8c46", sha)
        val head = String(bytes, 0, 600, Charsets.UTF_8)
        assertTrue(head.contains("Quranic Arabic Corpus (morphology, version 0.4)"))
        assertTrue(head.contains("CHANGING IT IS NOT ALLOWED"))
    }

    @Test
    fun `the app's word-by-word words line up with the corpus words`() {
        QuranMorphology.ensureLoaded(ctx)
        com.example.util.QuranWordByWordEngine.init(ctx)
        var ayahs = 0
        var matching = 0
        val mismatches = mutableListOf<String>()
        for (s in 1..114) {
            for ((a, words) in com.example.util.QuranWordByWordEngine.surahWords(s)) {
                ayahs++
                if (words.size == QuranMorphology.wordCount(s, a)) matching++
                else if (mismatches.size < 15) mismatches += "$s:$a app=${words.size} corpus=${QuranMorphology.wordCount(s, a)}"
            }
        }
        println("word-by-word vs corpus: $matching / $ayahs ayahs match; first mismatches: $mismatches")
        // Chips are only shown where the counts match, so most ayahs must match
        assertTrue("only $matching of $ayahs match: $mismatches", ayahs >= 6236 && matching >= ayahs * 95 / 100)
    }

    @Test
    fun `every ayah of the Quran is parsed`() {
        assertTrue(QuranMorphology.isAvailable(ctx))
        QuranMorphology.ensureLoaded(ctx)
        val verseCounts = intArrayOf(
            7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135,
            112, 78, 118, 64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53,
            89, 59, 37, 35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12,
            12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26,
            30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6
        )
        assertEquals(6236, verseCounts.sum())
        var words = 0
        for (s in 1..114) for (a in 1..verseCounts[s - 1]) {
            val n = QuranMorphology.wordCount(s, a)
            assertTrue("no words for $s:$a", n > 0)
            words += n
        }
        // The corpus segments the Quran into 77,429 words
        assertEquals(77429, words)

        val rahman = QuranMorphology.forWord(1, 1, 3)!!
        assertEquals("ر ح م", rahman.rootArabic)
        assertTrue(QuranMorphology.rootOccurrences("ر ح م") > 300)
        assertEquals("س م و", QuranMorphology.forWord(1, 1, 1)!!.rootArabic)
    }
}
