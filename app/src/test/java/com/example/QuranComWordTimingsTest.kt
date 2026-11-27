package com.example

import com.example.audio.QuranComWordTimings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // org.json is an Android class
@Config(sdk = [36], application = android.app.Application::class)
class QuranComWordTimingsTest {

    // Real response shape of api.quran.com/api/v4/verses/by_key/1:2?audio=7 (Alafasy)
    private val alafasy12 = """{"verse":{"id":2,"verse_key":"1:2","audio":{"url":"Alafasy/mp3/001002.mp3",
        "segments":[[0,1,80,960],[1,2,970,1800],[2,3,1810,2460],[3,4,2470,5140]]}}}"""

    @Test
    fun `parses url and word spans`() {
        val t = QuranComWordTimings.parse(alafasy12)!!
        assertEquals("https://verses.quran.com/Alafasy/mp3/001002.mp3", t.audioUrl)
        assertEquals(4, t.words.size)
        assertEquals(QuranComWordTimings.WordSpan(2, 970, 1800), t.words[1])
    }

    @Test
    fun `word index follows playback position`() {
        val t = QuranComWordTimings.parse(alafasy12)!!
        assertNull(t.wordIndexAt(10))          // before the first word
        assertEquals(0, t.wordIndexAt(500))
        assertEquals(1, t.wordIndexAt(1200))
        assertEquals(1, t.wordIndexAt(1805))    // short gap between words keeps the previous word
        assertEquals(3, t.wordIndexAt(9000))    // after the end stays on the last word
    }

    @Test
    fun `protocol relative url gets https`() {
        val json = """{"verse":{"audio":{"url":"//mirrors.quranicaudio.com/everyayah/Husary_64kbps/002255.mp3",
            "segments":[[0,1,0,500]]}}}"""
        assertEquals(
            "https://mirrors.quranicaudio.com/everyayah/Husary_64kbps/002255.mp3",
            QuranComWordTimings.parse(json)!!.audioUrl
        )
    }

    @Test
    fun `only reciters with timings are mapped`() {
        assertEquals(7, QuranComWordTimings.recitationIdFor("Alafasy_128kbps"))
        assertEquals(12, QuranComWordTimings.recitationIdFor("Husary_Muallim_128kbps"))
        assertNull(QuranComWordTimings.recitationIdFor("Ghamadi_40kbps"))
    }
}
