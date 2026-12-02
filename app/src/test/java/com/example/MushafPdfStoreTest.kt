package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MushafPdfStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile

/** Feature #33: the Mushaf PDF is downloaded once and only a complete file counts as ready. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class MushafPdfStoreTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        MushafPdfStore.file(ctx).delete()
    }

    @Test
    fun `not ready without the file or with a partial one`() {
        assertFalse(MushafPdfStore.isReady(ctx))
        MushafPdfStore.file(ctx).writeBytes(ByteArray(1000))
        assertFalse(MushafPdfStore.isReady(ctx))
    }

    @Test
    fun `a full-size file left by an older app version counts as ready`() {
        // Older versions copied the bundled PDF to this same file name
        RandomAccessFile(MushafPdfStore.file(ctx), "rw").use { it.setLength(MushafPdfStore.EXPECTED_BYTES) }
        assertTrue(MushafPdfStore.isReady(ctx))
        assertEquals("quran_mushaf_full_v1.pdf", MushafPdfStore.file(ctx).name)
    }

    @Test
    fun `sha256 helper`() {
        val f = File(ctx.cacheDir, "abc.txt").apply { writeText("abc") }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", MushafPdfStore.sha256(f))
    }

    @Test
    fun `retry starts a new attempt and clears the failure`() {
        val before = MushafPdfStore.attempt.value
        MushafPdfStore.retry()
        assertEquals(before + 1, MushafPdfStore.attempt.value)
        assertFalse(MushafPdfStore.progress.value.failed)
    }

    @Test
    fun `the APK does not carry the PDF and downloads it from the fast mirror first`() {
        assertFalse("APK must not bundle the 15 MB PDF", MushafPdfStore.hasBundledCopy(ctx))
        assertTrue(MushafPdfStore.URLS.first().startsWith("https://huggingface.co/datasets/"))
        assertTrue(MushafPdfStore.URLS.first().endsWith("/mushaf/quran_mushaf_full_v1.pdf"))
        assertTrue(MushafPdfStore.URLS.last().startsWith("https://archive.org/"))
    }

    @Test
    fun `the copy kept for the mirror upload is the exact Mushaf (when present)`() {
        val local = generateSequence(File("").absoluteFile) { it.parentFile }
            .map { File(it, "pdf_out/mushaf/quran_mushaf_full_v1.pdf") }.firstOrNull { it.isFile } ?: return
        assertEquals(MushafPdfStore.EXPECTED_BYTES, local.length())
        assertEquals(MushafPdfStore.SHA256, MushafPdfStore.sha256(local))
    }

    @Test
    fun `a bundled PDF is copied and verified without any download`() = kotlinx.coroutines.runBlocking {
        if (!MushafPdfStore.hasBundledCopy(ctx)) return@runBlocking // build without the PDF: download path
        assertTrue(MushafPdfStore.ensureDownloaded(ctx))
        assertTrue(MushafPdfStore.isReady(ctx))
        assertEquals(MushafPdfStore.SHA256, MushafPdfStore.sha256(MushafPdfStore.file(ctx)))
    }
}
