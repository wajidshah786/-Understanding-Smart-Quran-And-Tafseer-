package com.example

import com.example.util.QuranMorphology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranMorphologyTest {
    // Lines in the official v0.4 format (location, form, tag, features)
    private val sample = sequenceOf(
        "# header lines are ignored",
        "LOCATION\tFORM\tTAG\tFEATURES",
        "(1:1:1:1)\tbi\tP\tPREFIX|bi+",
        "(1:1:1:2)\tsomi\tN\tSTEM|POS:N|LEM:{som|ROOT:smw|M|GEN",
        "(1:1:2:1)\t{ll~ahi\tPN\tSTEM|POS:PN|LEM:{ll~ah|ROOT:Alh|GEN",
        "(1:1:3:1)\t{l\tDET\tPREFIX|Al+",
        "(1:1:3:2)\tr~aHoma`ni\tADJ\tSTEM|POS:ADJ|LEM:r~aHoma`n|ROOT:rHm|MS|GEN",
        "(1:1:4:1)\t{l\tDET\tPREFIX|Al+",
        "(1:1:4:2)\tr~aHiymi\tADJ\tSTEM|POS:ADJ|LEM:r~aHiym|ROOT:rHm|MS|GEN",
        "(2:6:7:1)\tya&ominuwna\tV\tSTEM|POS:V|IMPF|(IV)|LEM:'aAmana|ROOT:'mn|3MP|MOOD:IND"
    )

    @Test
    fun `parses words, roots in Arabic, grammar in Urdu`() {
        QuranMorphology.parseLines(sample)
        assertEquals(4, QuranMorphology.wordCount(1, 1))
        val rahman = QuranMorphology.forWord(1, 1, 3)!!
        assertEquals("ر ح م", rahman.rootArabic)
        assertEquals("صفت", rahman.posUrdu)
        assertTrue(rahman.detailsUrdu.contains("مجرور"))
        assertTrue(rahman.detailsUrdu.contains("ال (معرفہ)"))
        assertEquals(2, QuranMorphology.rootOccurrences("ر ح م"))
        val bism = QuranMorphology.forWord(1, 1, 1)!!
        assertEquals("س م و", bism.rootArabic)
        assertTrue(bism.detailsUrdu.contains("بِ (جر)"))
    }

    @Test
    fun `verb details`() {
        QuranMorphology.parseLines(sample)
        val v = QuranMorphology.forWord(2, 6, 7)!!
        assertEquals("فعل", v.posUrdu)
        assertTrue(v.detailsUrdu.containsAll(listOf("فعلِ مضارع", "باب IV", "غائب مذکر جمع")))
    }
}
