package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TafsirPdfStore
import com.example.data.model.ScholarType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Zia-ul-Quran printed pages: one PDF per surah, listed in the bundled index. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TafsirPdfStoreTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `index lists all 114 surahs with a file, size and pages`() {
        val book = TafsirPdfStore.bookFor(ScholarType.ZIA_UL_QURAN)!!
        for (s in 1..114) {
            val e = TafsirPdfStore.entry(ctx, book, s)
            assertNotNull("surah $s missing", e)
            assertEquals("zia_%03d.pdf".format(java.util.Locale.US, s), e!!.file)
            assertTrue("surah $s bytes", e.bytes > 10_000)
            assertTrue("surah $s pages", e.pages >= 1)
            assertTrue("surah $s jild", e.fromJild in 1..5)
        }
        assertEquals(2, TafsirPdfStore.entry(ctx, book, 2)!!.let { if (it.fromJild == 1 && it.fromPage == 7) 2 else -1 })
    }

    @Test
    fun `index sizes match the split PDFs on this computer (when present)`() {
        val book = TafsirPdfStore.ZIA
        val dir = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "pdf_out/zia") }.firstOrNull { it.isDirectory } ?: return
        var checked = 0
        for (s in 1..114) {
            val e = TafsirPdfStore.entry(ctx, book, s)!!
            val f = File(dir, e.file)
            if (f.isFile) {
                assertEquals("size of ${e.file}", f.length(), e.bytes)
                checked++
            }
        }
        assertTrue(checked > 0)
    }

    @Test
    fun `only Zia has printed pages, and nothing is ready before download`() {
        assertEquals(null, TafsirPdfStore.bookFor(ScholarType.IBN_KATHIR))
        val book = TafsirPdfStore.ZIA
        val e = TafsirPdfStore.entry(ctx, book, 1)!!
        TafsirPdfStore.file(ctx, book, e).delete()
        assertFalse(TafsirPdfStore.isReady(ctx, book, e))
        assertTrue(TafsirPdfStore.downloadedSurahs(ctx, book).isEmpty())
    }
}
