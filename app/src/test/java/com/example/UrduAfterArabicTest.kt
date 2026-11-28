package com.example

import android.content.Context
import android.media.MediaPlayer
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioPlayer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowMediaPlayer
import java.time.Duration

/** "Arabic + Urdu" mode: qari's Arabic ayah, then Shamshad Ali Khan's Urdu for it, then the next ayah. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class UrduAfterArabicTest {
    private lateinit var ctx: Context
    private lateinit var player: QuranAudioPlayer

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).edit().clear().commit()
        // Every audio file "plays" for 1 second
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1000, 0) }
        player = QuranAudioPlayer(ctx)
        player.setReciter("ar.alafasy")
        player.setAutoAdvance(true)
        player.setRepeatMode(1)
    }

    @After
    fun tearDown() {
        player.stop()
        ShadowMediaPlayer.resetStaticState()
    }

    private fun currentUrl(): String {
        val f = QuranAudioPlayer::class.java.getDeclaredField("mediaPlayer").apply { isAccessible = true }
        val mp = f.get(player) as MediaPlayer
        val ds = shadowOf(mp).dataSource
        // Robolectric's DataSource keeps the path / URL in a private string field
        return ds.javaClass.declaredFields
            .filter { it.type == String::class.java }
            .map { it.isAccessible = true; it.get(ds) as String? }
            .firstOrNull { !it.isNullOrBlank() }
            .orEmpty()
    }

    private fun play(ms: Long) = ShadowLooper.idleMainLooper(ms, java.util.concurrent.TimeUnit.MILLISECONDS)

    @Test
    fun `arabic, then the urdu translation of the same ayah, then the next ayah`() {
        player.setUrduAfterArabic(true)
        player.playAyah(1, 1, reciterIdOverride = "ar.alafasy")
        play(100)
        var st = player.playbackState.value
        assertTrue(st.isPlaying)
        assertEquals(1, st.currentAyah)
        assertFalse(st.isPlayingTranslation)
        assertFalse(currentUrl().contains("urdu"))

        play(1100) // Arabic 1:1 finishes → Urdu 1:1
        st = player.playbackState.value
        assertTrue(st.isPlayingTranslation)
        assertEquals(1, st.currentAyah)
        assertEquals("ar.alafasy", st.reciterId) // the chosen qari is kept
        assertTrue(currentUrl(), currentUrl().contains("urdu_shamshad_ali_khan") && currentUrl().endsWith("001001.mp3"))

        play(1100) // Urdu finishes → Arabic 1:2 by the same qari
        st = player.playbackState.value
        assertFalse(st.isPlayingTranslation)
        assertEquals(2, st.currentAyah)
        assertEquals("ar.alafasy", st.reciterId)
        assertFalse(currentUrl().contains("urdu"))
    }

    @Test
    fun `off by default and without it the next ayah follows directly`() {
        assertFalse(player.playbackState.value.urduAfterArabic)
        player.playAyah(1, 1, reciterIdOverride = "ar.alafasy")
        play(1200)
        val st = player.playbackState.value
        assertEquals(2, st.currentAyah)
        assertFalse(st.isPlayingTranslation)
    }

    @Test
    fun `repeats play the arabic first, the urdu once`() {
        player.setUrduAfterArabic(true)
        player.setRepeatMode(2)
        player.playAyah(1, 1, reciterIdOverride = "ar.alafasy")
        play(1150) // first Arabic
        assertFalse(player.playbackState.value.isPlayingTranslation)
        play(1150) // second Arabic → Urdu
        assertTrue(player.playbackState.value.isPlayingTranslation)
        play(1150)
        assertEquals(2, player.playbackState.value.currentAyah)
    }

    @Test
    fun `single ayah mode stops after its urdu translation`() {
        player.setUrduAfterArabic(true)
        player.setAutoAdvance(false)
        player.playAyah(1, 3, reciterIdOverride = "ar.alafasy")
        play(1150)
        assertTrue(player.playbackState.value.isPlayingTranslation)
        play(1150)
        val st = player.playbackState.value
        assertFalse(st.isPlaying)
        assertFalse(st.isPlayingTranslation)
        assertEquals(3, st.currentAyah)
    }

    @Test
    fun `setting is remembered`() {
        player.setUrduAfterArabic(true)
        assertTrue(QuranAudioPlayer(ctx).playbackState.value.urduAfterArabic)
    }
}
