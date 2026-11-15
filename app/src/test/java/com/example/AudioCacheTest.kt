package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioCacheTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        AudioCache.init(ctx)
        AudioCache.clearAll()
    }

    @Test
    fun `each reciter gets its own folder`() {
        val f = AudioCache.fileFor("https://everyayah.com/data/Alafasy_128kbps/001001.mp3")!!
        assertTrue(f.path.replace('\\', '/').endsWith("audio_cache/everyayah.com/data/Alafasy_128kbps/001001.mp3"))
        assertNull(AudioCache.fileFor("https://example.com/../etc/passwd"))
    }

    @Test
    fun `saved file is used instead of the URL`() {
        val url = "https://audio.qurancdn.com/wbw/001_001_001.mp3"
        assertFalse(AudioCache.isCached(url))
        assertEquals(url, AudioCache.dataSourceFor(url, saveForOffline = false))

        val f = AudioCache.fileFor(url)!!
        f.parentFile!!.mkdirs()
        f.writeBytes(ByteArray(4096))
        assertEquals(f.absolutePath, AudioCache.dataSourceFor(url))
        assertTrue(AudioCache.sizeBytes() >= 4096)

        AudioCache.evict(url)
        assertFalse(AudioCache.isCached(url))
    }

    @Test
    fun `trim deletes least recently played audio first`() {
        val urls = (1..3).map { "https://everyayah.com/data/Test/00100$it.mp3" }
        urls.forEachIndexed { i, url ->
            val f = AudioCache.fileFor(url)!!
            f.parentFile!!.mkdirs()
            f.writeBytes(ByteArray(2000))
            f.setLastModified(1_000_000L + i * 10_000L) // url[0] is the oldest
        }
        AudioCache.trimToSize(4500) // room for two 2000-byte files
        assertFalse(AudioCache.isCached(urls[0]))
        assertTrue(AudioCache.isCached(urls[1]))
        assertTrue(AudioCache.isCached(urls[2]))
    }
}
