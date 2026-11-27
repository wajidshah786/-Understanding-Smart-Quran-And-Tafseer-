package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioCache
import com.example.audio.QuranAudioPlayer
import com.example.audio.SurahAudioDownloader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SurahAudioDownloaderTest {
    @Test
    fun `saved ayat are counted per reciter using the player's own URLs`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        AudioCache.init(ctx); AudioCache.clearAll()
        val player = QuranAudioPlayer(ctx)
        // Pretend 3 of Al-Fatihah's 7 ayat were played before (saved by AudioCache)
        for (a in 1..3) {
            val f = AudioCache.fileFor(player.ayahUrlFor(1, a, "ar.alafasy"))!!
            f.parentFile!!.mkdirs(); f.writeBytes(ByteArray(2048))
        }
        assertEquals(3, SurahAudioDownloader.savedCount(ctx, player, 1, "ar.alafasy"))
        assertEquals(0, SurahAudioDownloader.savedCount(ctx, player, 1, "ar.husary")) // other reciter
        assertTrue(player.ayahUrlFor(1, 1, "ar.husarymuallim").startsWith("https://everyayah.com/data/Husary_Muallim_128kbps/"))
        player.release()
    }
}
