package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranDivisions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class QuranDivisionsTest {
    @Before fun setUp() = QuranDivisions.init(ApplicationProvider.getApplicationContext())

    @Test
    fun `al-baqarah rukus are counted inside the surah`() {
        assertEquals(1, QuranDivisions.markerFor(2, 1)!!.rukuInSurah)
        assertEquals(2, QuranDivisions.markerFor(2, 8)!!.rukuInSurah)   // 2:8 starts Baqarah's 2nd ruku
        assertNull(QuranDivisions.markerFor(2, 7))                     // nothing starts at 2:7
    }

    @Test
    fun `hizb quarters`() {
        val m = QuranDivisions.markerFor(2, 26)!!                      // first quarter after 1:1
        assertEquals(1, m.hizb); assertEquals(2, m.quarter)
        assertEquals("حزب ۱ (ربع)", QuranDivisions.labelUrdu(m))
    }
}
