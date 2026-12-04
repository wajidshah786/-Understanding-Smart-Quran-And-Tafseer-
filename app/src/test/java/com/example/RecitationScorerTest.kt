package com.example

import com.example.util.QuranWordByWordEngine.WordItem
import com.example.util.RecitationScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recitation result for the ayah on screen: in order, fair to joined words, strict on short sounds. */
class RecitationScorerTest {
    private fun words(vararg ar: String) = ar.map { WordItem(it, "", "") }

    private val fatiha1 = words("بِسْمِ", "ٱللَّهِ", "ٱلرَّحْمَٰنِ", "ٱلرَّحِيمِ")
    private val fatiha2 = words("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ")
    private val fatiha5 = words("إِيَّاكَ", "نَعْبُدُ", "وَإِيَّاكَ", "نَسْتَعِينُ")

    @Test
    fun `full correct recitation scores every word`() {
        val r = RecitationScorer.score(fatiha2, listOf("الحمد لله رب العالمين"))
        assertEquals(setOf(0, 1, 2, 3), r.matched)
        assertEquals(100, r.percent)
        assertTrue(r.missed.isEmpty())
    }

    @Test
    fun `half recited ayah marks only the recited words`() {
        val r = RecitationScorer.score(fatiha2, listOf("الحمد لله"))
        assertEquals(setOf(0, 1), r.matched)
        assertEquals(setOf(2, 3), r.missed)
        assertEquals(1, r.lastMatched)
    }

    @Test
    fun `reciting a different ayah does not pass this one`() {
        val r = RecitationScorer.score(fatiha2, listOf("قل هو الله احد الله الصمد"))
        assertTrue("got ${r.matched}", r.matched.size <= 1)
        assertTrue(r.percent <= 25)
    }

    @Test
    fun `words are only counted in their order`() {
        val r = RecitationScorer.score(fatiha2, listOf("العالمين رب لله الحمد"))
        assertEquals(1, r.matched.size)
    }

    @Test
    fun `words joined by the speech engine still count`() {
        val r = RecitationScorer.score(fatiha1, listOf("بسمالله الرحمن الرحيم"))
        assertEquals(setOf(0, 1, 2, 3), r.matched)
    }

    @Test
    fun `a short sound does not count as a long word`() {
        val r = RecitationScorer.score(fatiha5, listOf("و ن"))
        assertTrue("got ${r.matched}", r.matched.isEmpty())
    }

    @Test
    fun `the best fitting speech alternative is used`() {
        val r = RecitationScorer.score(fatiha5, listOf("اياك نعبد", "اياك نعبد واياك نستعين", "يا كنا"))
        assertEquals(4, r.matched.size)
        assertEquals("اياك نعبد واياك نستعين", r.bestTranscript)
    }

    @Test
    fun `nothing heard gives zero, not a crash`() {
        assertEquals(0, RecitationScorer.score(fatiha1, emptyList()).percent)
        assertEquals(0, RecitationScorer.score(emptyList(), listOf("بسم")).percent)
    }
}
