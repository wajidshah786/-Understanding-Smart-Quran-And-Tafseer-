package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.util.QuranWordByWordEngine
import com.example.util.WordOccurrences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class WordOccurrencesTest {
    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.data.local.QuranOfflineDataLoader.init(ctx)
        QuranWordByWordEngine.init(ctx)
    }

    @Test
    fun `a word is found in its own ayah and in others, in Quran order`() {
        val word = QuranWordByWordEngine.surahWords(1)[2]!!.first().arabic // first word of 1:2 (الحمد)
        val places = WordOccurrences.find(word)
        assertTrue("found ${places.size}", places.size > 1)
        assertTrue(places.any { it.surah == 1 && it.ayah == 2 && it.position == 1 })
        assertEquals(places, places.sortedWith(compareBy({ it.surah }, { it.ayah }, { it.position })))
    }

    @Test
    fun `harakat do not matter`() {
        assertEquals(WordOccurrences.key("الْحَمْدُ"), WordOccurrences.key("الحمد"))
    }
}
