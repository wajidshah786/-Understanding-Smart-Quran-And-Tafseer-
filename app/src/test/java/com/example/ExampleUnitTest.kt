package com.example

import com.example.data.dataset.JuzDataset
import com.example.data.repository.QuranRepository
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    private val repository = QuranRepository()

    @Test
    fun testAll30JuzPresent() {
        val allJuz = repository.getAllJuz()
        assertEquals(30, allJuz.size)
        assertEquals("Alif Lam Meem", allJuz[0].nameTransliteration)
        assertEquals("Amma", allJuz[29].nameTransliteration)
    }

    @Test
    fun testJuz30Filter() {
        val juz30Surahs = repository.filterSurahs(juzFilter = 30)
        // Juz 30 contains Surahs 78 through 114 (37 Surahs)
        assertEquals(37, juz30Surahs.size)
        assertEquals(78, juz30Surahs.first().number)
        assertEquals(114, juz30Surahs.last().number)
    }

    @Test
    fun testJuzQueryRecognition() {
        val resultsFromQuery = repository.filterSurahs(query = "Juz 30")
        assertEquals(37, resultsFromQuery.size)

        val resultsFromAmma = repository.filterSurahs(query = "Amma")
        assertTrue(resultsFromAmma.isNotEmpty())
    }

    @Test
    fun testJuz1Filter() {
        val juz1Surahs = repository.filterSurahs(juzFilter = 1)
        assertEquals(2, juz1Surahs.size)
        assertEquals(1, juz1Surahs[0].number)
        assertEquals(2, juz1Surahs[1].number)
    }

    @Test
    fun testSurahAlBaqarahOpeningAyahs() {
        val surah2 = repository.getSurahByNumber(2)
        assertNotNull(surah2)
        assertEquals(286, surah2!!.numberOfAyahs)
    }

    @Test
    fun testNewNavRoutes() {
        assertEquals("home", com.example.ui.navigation.Screen.Home.route)
        assertEquals("topics", com.example.ui.navigation.Screen.Topics.route)
        assertEquals("library", com.example.ui.navigation.Screen.Library.route)
        assertEquals("stats", com.example.ui.navigation.Screen.Stats.route)
    }

    @Test
    fun testMakkiMadaniEnglishTitlesAndQuery() {
        val fatihah = repository.getSurahByNumber(1)
        assertNotNull(fatihah)
        assertEquals("Makki", fatihah!!.revelationType.englishTitle)
        assertEquals("Makki (Meccan)", fatihah.revelationType.fullEnglishTitle)

        val baqarah = repository.getSurahByNumber(2)
        assertNotNull(baqarah)
        assertEquals("Madani", baqarah!!.revelationType.englishTitle)
        assertEquals("Madani (Medinan)", baqarah.revelationType.fullEnglishTitle)

        val makkiList = repository.filterSurahs(query = "makki")
        assertEquals(87, makkiList.size)

        val madniList = repository.filterSurahs(query = "madni")
        assertEquals(27, madniList.size)
    }

    @Test
    fun testKanzulImanTranslation() {
        val fatihah1KanzulIman = com.example.data.dataset.QuranAyahDataset.getUrduTranslation(1, 1, edition = "kanzul_iman")
        assertEquals("اللہ کے نام سے شروع جو بہت مہربان رحمت والا", fatihah1KanzulIman)

        val fatihah2KanzulIman = com.example.data.dataset.QuranAyahDataset.getUrduTranslation(1, 2, edition = "kanzul_iman")
        assertEquals("سب خوبیاں اللہ کو جو مالک سارے جہان والوں کا", fatihah2KanzulIman)

        val fatihah1Jalandhari = com.example.data.dataset.QuranAyahDataset.getUrduTranslation(1, 1, edition = "jalandhari")
        assertEquals("شروع اللہ کا نام لے کر جو بڑا مہربان نہایت رحم والا ہے", fatihah1Jalandhari)
    }
}

