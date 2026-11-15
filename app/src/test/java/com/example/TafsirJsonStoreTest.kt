package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TafsirJsonStore
import com.example.data.model.ScholarType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlinx.coroutines.flow.first

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TafsirJsonStoreTest {

    @Test
    fun `parses ayahs array with grouped range`() {
        val json = """{"surah":2,"ayahs":[{"ayah":1,"text":"A"},{"ayah":2,"to":4,"text":"B"}]}"""
        val map = TafsirJsonStore.parseSurahJson(json, isEnglish = true)
        assertEquals("A", map[1])
        assertEquals("B", map[2])
        assertTrue(map[3]!!.endsWith("B"))
        assertTrue(map[4]!!.contains("verses 2–4"))
        assertNull(map[5])
    }

    @Test
    fun `parses plain object form and ignores blanks`() {
        val map = TafsirJsonStore.parseSurahJson("""{"1":"one","2":"  ","x":"bad"}""", isEnglish = false)
        assertEquals(mapOf(1 to "one"), map)
    }

    @Test
    fun `reads a downloaded surah file offline`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        TafsirJsonStore.init(ctx)
        TafsirJsonStore.clearCache()
        val file = File(ctx.filesDir, "tafsir/${ScholarType.ZIA_UL_QURAN.offlineKey}/ur/1.json")
        file.parentFile!!.mkdirs()
        file.writeText("""{"ayahs":[{"ayah":1,"text":"ٹیسٹ متن"}]}""")

        assertEquals("ٹیسٹ متن", TafsirJsonStore.getAyah(ScholarType.ZIA_UL_QURAN, false, 1, 1))
        assertNull(TafsirJsonStore.getAyah(ScholarType.ZIA_UL_QURAN, true, 1, 1)) // no English file
        file.delete()
        TafsirJsonStore.clearCache()
    }

    @Test
    fun `prepackaged tafsir DB passes Room schema validation and lists 7 books in order`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val dao = com.example.data.local.tafsirdb.TafsirDatabase.getInstance(ctx).tafsirDao()
        val books = kotlinx.coroutines.runBlocking { dao.getAllBooks().first() }
        assertEquals(
            listOf("mukhtasar", "maarif", "tanwir", "asbab", "tibyan", "mazhari", "zia"),
            books.map { it.tafsirId }
        )
        val e = kotlinx.coroutines.runBlocking { dao.getTafsirEntry("asbab", 2, 115).first() }
        assertTrue(e!!.tafsirText.contains("[2:115]"))
        // Books the app reads online are listed but not bundled (keeps the APK small)
        val online = kotlinx.coroutines.runBlocking { dao.getTafsirEntry("maarif", 2, 255).first() }
        assertNull(online)
    }

    @Test
    fun `bundled tafsir is served offline through TafsirJsonStore`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        TafsirJsonStore.init(ctx)
        TafsirJsonStore.clearCache()
        // The app always calls this from Dispatchers.IO (Room forbids blocking queries on the main thread)
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            // Online-only books are not in the offline store
            assertNull(TafsirJsonStore.getAyah(ScholarType.AL_MUKHTASAR, true, 1, 1))
            // al-Wahidi: real entry for 2:115 kept; Surah 1 entries were al-Qushayri's text and were removed
            assertTrue(TafsirJsonStore.getAyah(ScholarType.ASBAB_AL_NUZUL, true, 2, 115)!!.contains("[2:115]"))
            assertNull(TafsirJsonStore.getAyah(ScholarType.ASBAB_AL_NUZUL, true, 1, 1))
        }
    }

    @Test
    fun `scholar sources point only to the scholar's own edition`() {
        assertNull(ScholarType.ZIA_UL_QURAN.quranComId(false))
        assertNull(ScholarType.ZIA_UL_QURAN.cdnSlug(false))
        assertNull(ScholarType.TIBYAN_UL_QURAN.cdnSlug(true))
        assertEquals(160, ScholarType.IBN_KATHIR.quranComId(false))
        assertEquals(159, ScholarType.BAYAN_UL_QURAN.quranComId(false))
        assertEquals("ur-tafsir-as-saadi-urdu", ScholarType.AS_SAADI.cdnSlug(false))
    }
}
