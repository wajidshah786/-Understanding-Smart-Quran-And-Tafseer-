package com.example

import com.example.util.SearchText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun `arabic search ignores harakat`() {
        val forms = SearchText.queryForms("رحمن")
        assertTrue(SearchText.matches("بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ", forms))
    }

    @Test
    fun `urdu letter variants match`() {
        assertTrue(SearchText.matches("نیکی کرنے والے", SearchText.queryForms("نيكي")))   // Arabic ي/ك typed
    }

    @Test
    fun `roman urdu finds urdu words`() {
        assertTrue(SearchText.matches("اور نماز قائم کرو", SearchText.queryForms("namaz")))
        assertTrue(SearchText.matches("صبر کرنے والوں کے ساتھ", SearchText.queryForms("Sabr")))
        assertFalse(SearchText.matches("اور نماز قائم کرو", SearchText.queryForms("zakat")))
    }

    @Test
    fun `unknown latin words are kept as typed`() {
        assertTrue(SearchText.queryForms("mercy").contains("mercy"))
    }
}
