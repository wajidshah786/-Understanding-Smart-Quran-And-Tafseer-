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
}
