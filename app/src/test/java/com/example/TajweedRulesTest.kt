package com.example

import com.example.util.TajweedRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // org.json is an Android class
@Config(sdk = [36], application = android.app.Application::class)
class TajweedRulesTest {
    // Real api.quran.com response for Ayat-ul-Kursi (2:255) with text_uthmani_tajweed
    private val json = javaClass.classLoader!!.getResource("tajweed_2_255.json")!!.readText()

    @Test
    fun `one rule list per word, ayah-end marker skipped`() {
        val rules = TajweedRules.parse(json)
        assertEquals(50, rules.size) // 50 words in 2:255 (51 items incl. the end marker)
    }

    @Test
    fun `known rules land on the right words`() {
        val rules = TajweedRules.parse(json)
        assertEquals(listOf("madda_obligatory_monfasel"), rules[1].map { it.id }) // لَاۤ
        assertEquals(listOf("madda_normal"), rules[2].map { it.id })              // اِلٰهَ
        assertTrue(rules[0].isEmpty())                                             // اللّٰهُ
        assertTrue(rules[5].any { it.id == "ham_wasl" })                           // الْحَیُّ
    }

    @Test
    fun `every rule has an Urdu name and explanation`() {
        TajweedRules.RULES.values.forEach {
            assertTrue(it.id, it.nameUrdu.isNotBlank() && it.explainUrdu.isNotBlank())
        }
    }
}
