package com.example

import com.example.audio.AVAILABLE_RECITERS
import com.example.audio.QuranComWordTimings
import com.example.ui.components.WBW_MUFTI_AND_QARI_VOICES
import com.example.ui.components.mapWbwProfileToAppReciterId
import com.example.ui.components.resolveWbwProfileFromAppReciterId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReciterMappingTest {
    @Test
    fun `every app reciter maps to a Word-by-Word profile with the same recording`() {
        for (r in AVAILABLE_RECITERS) {
            val profile = resolveWbwProfileFromAppReciterId(r.id)
            assertEquals("${r.id} -> ${profile.id}", r.everyAyahFolder, profile.everyAyahFolder)
        }
    }

    @Test
    fun `every Word-by-Word profile maps back to an existing app reciter`() {
        val appIds = AVAILABLE_RECITERS.map { it.id }.toSet()
        for (p in WBW_MUFTI_AND_QARI_VOICES) {
            val id = mapWbwProfileToAppReciterId(p.id)
            assertTrue("${p.id} -> $id", id != null && id in appIds)
        }
    }

    @Test
    fun `new qurra have exact word timings`() {
        listOf("Hani_Rifai_192kbps", "Minshawy_Mujawwad_192kbps", "Mohammad_al_Tablaway_128kbps")
            .forEach { assertTrue(it, QuranComWordTimings.hasExactTimings(it)) }
    }
}
