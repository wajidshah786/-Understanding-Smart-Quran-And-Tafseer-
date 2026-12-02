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
    fun `files missing on the server read as coming soon, not as an internet problem`() = kotlinx.coroutines.runBlocking {
        // A real local server answering like Hugging Face does for a dataset that is not public yet
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex -> ex.sendResponseHeaders(401, -1); ex.close() }
        server.start()
        try {
            val book = TafsirPdfStore.ZIA.copy(baseUrl = "http://127.0.0.1:${server.address.port}/")
            TafsirPdfStore.file(ctx, book, TafsirPdfStore.entry(ctx, book, 1)!!).delete()
            assertEquals(null, TafsirPdfStore.ensureDownloaded(ctx, book, 1))
            val p = TafsirPdfStore.progress.value
            assertTrue(p.failed)
            assertTrue(p.notOnServer)
        } finally {
            server.stop(0)
        }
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
