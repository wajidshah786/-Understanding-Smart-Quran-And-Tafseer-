package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioPlayer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Audio links must use Latin digits whatever the phone language is. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AudioUrlLocaleTest {
    private lateinit var oldLocale: Locale

    @Before
    fun setUp() {
        oldLocale = Locale.getDefault()
        // Arabic (Egypt) formats numbers with Arabic-Indic digits: ٠٠١
        Locale.setDefault(Locale.forLanguageTag("ar-EG"))
    }

    @After
    fun tearDown() = Locale.setDefault(oldLocale)

    @Test
    fun `everyayah links keep 001001 with an Arabic phone language`() {
        val player = QuranAudioPlayer(ApplicationProvider.getApplicationContext())
        assertEquals(
            "https://everyayah.com/data/translations/urdu_shamshad_ali_khan_46kbps/001001.mp3",
            player.ayahUrlFor(1, 1, "ur.khan")
        )
        assertEquals(
            "https://everyayah.com/data/Ghamadi_40kbps/002255.mp3".substringAfterLast('/'),
            player.ayahUrlFor(2, 255, "ar.ghamadi").substringAfterLast('/')
        )
    }
}
