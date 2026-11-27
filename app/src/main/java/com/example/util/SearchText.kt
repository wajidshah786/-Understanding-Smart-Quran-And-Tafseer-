package com.example.util

/**
 * Feature #8: search that forgives how people type.
 *  - Arabic/Urdu: harakat (zer, zabar, pesh, tashdeed…) and tatweel are ignored, and letter variants
 *    are unified (ي/ى→ی, ك→ک, ة/ھ→ہ, أ/إ/آ/ٱ→ا, ؤ→و), so "رحمن" finds "الرَّحْمٰنِ".
 *  - Roman Urdu: common Islamic words typed in Latin letters are also searched in Urdu
 *    ("namaz" → نماز, "sabr" → صبر). The list is deliberately small and exact; unknown words
 *    are still searched as typed (in the English translation).
 */
object SearchText {

    // U+064B–U+065F harakat, U+0670 superscript alef, U+06D6–U+06ED Quranic annotation marks, U+0640 tatweel
    private val marks = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun normalize(input: String): String {
        val noMarks = marks.replace(input, "")
        val sb = StringBuilder(noMarks.length)
        for (ch in noMarks) {
            sb.append(
                when (ch) {
                    'ي', 'ى', 'ئ' -> 'ی'
                    'ك' -> 'ک'
                    'ة', 'ھ' -> 'ہ'
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ؤ' -> 'و'
                    else -> ch.lowercaseChar()
                }
            )
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    /** Roman Urdu word → Urdu spelling(s). Matched as whole words only. */
    private val ROMAN_URDU: Map<String, List<String>> = mapOf(
        "allah" to listOf("اللہ"),
        "namaz" to listOf("نماز"), "salah" to listOf("نماز"), "salat" to listOf("نماز"),
        "roza" to listOf("روزہ", "روزے"), "rozay" to listOf("روزے"), "saum" to listOf("روزہ"),
        "zakat" to listOf("زکوٰۃ", "زکوۃ"), "hajj" to listOf("حج"), "haj" to listOf("حج"),
        "sabr" to listOf("صبر"), "shukr" to listOf("شکر"), "tauba" to listOf("توبہ"), "toba" to listOf("توبہ"),
        "jannat" to listOf("جنت"), "jahannam" to listOf("جہنم", "دوزخ"), "dozakh" to listOf("دوزخ"),
        "rehmat" to listOf("رحمت"), "rahmat" to listOf("رحمت"), "maghfirat" to listOf("مغفرت", "بخشش"),
        "dua" to listOf("دعا"), "zikr" to listOf("ذکر"), "iman" to listOf("ایمان"), "imaan" to listOf("ایمان"),
        "taqwa" to listOf("تقویٰ", "تقوی"), "jihad" to listOf("جہاد"), "nabi" to listOf("نبی"),
        "rasool" to listOf("رسول"), "rasul" to listOf("رسول"), "quran" to listOf("قرآن"),
        "maa" to listOf("ماں"), "walidain" to listOf("والدین", "ماں باپ"), "yateem" to listOf("یتیم"),
        "sadqa" to listOf("صدقہ", "خیرات"), "rizq" to listOf("رزق", "روزی"), "nikah" to listOf("نکاح"),
        "talaq" to listOf("طلاق"), "sood" to listOf("سود"), "qiyamat" to listOf("قیامت"),
        "akhirat" to listOf("آخرت"), "duniya" to listOf("دنیا"), "dunya" to listOf("دنیا"),
        "shaitan" to listOf("شیطان"), "farishte" to listOf("فرشتے"), "insaf" to listOf("انصاف", "عدل"),
        "adl" to listOf("عدل"), "ilm" to listOf("علم"), "noor" to listOf("نور"), "hidayat" to listOf("ہدایت")
    )

    /** Every form of the query to look for: as typed, plus Urdu spellings of Roman Urdu words. */
    fun queryForms(query: String): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val forms = linkedSetOf(normalize(q))
        val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        val urdu = words.map { w -> ROMAN_URDU[w] }
        if (urdu.all { it != null }) {
            // whole query is Roman Urdu: try every Urdu spelling combination (lists are tiny)
            var combos = listOf("")
            for (opts in urdu) combos = combos.flatMap { c -> opts!!.map { o -> if (c.isEmpty()) o else "$c $o" } }
            combos.forEach { forms += normalize(it) }
        } else {
            urdu.filterNotNull().flatten().forEach { forms += normalize(it) }
        }
        return forms.filter { it.length >= 2 }
    }

    /** True if [text] contains any of [forms] (forms from [queryForms]). */
    fun matches(text: String, forms: List<String>): Boolean {
        if (text.isBlank() || forms.isEmpty()) return false
        val t = normalize(text)
        return forms.any { t.contains(it) }
    }
}
