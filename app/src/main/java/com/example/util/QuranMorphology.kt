package com.example.util

import android.content.Context
import java.util.concurrent.ConcurrentHashMap

/**
 * Feature #13: root (مادہ), lemma and grammar of every Quranic word.
 *
 * Source: Quranic Arabic Corpus, morphology v0.4 — http://corpus.quran.com (GNU GPL; the file's terms
 * allow verbatim copies only). The OFFICIAL file is bundled UNCHANGED at
 * assets/quran/quranic-corpus-morphology-0.4.txt and parsed here at run time. If the file is not
 * in the app, this feature stays hidden.
 *
 * Line format:  (1:1:1:2)	somi	N	STEM|POS:N|LEM:{som|ROOT:smw|M|GEN
 */
object QuranMorphology {
    const val ASSET = "quran/quranic-corpus-morphology-0.4.txt"
    const val ATTRIBUTION = "صرف و نحو کا ڈیٹا: Quranic Arabic Corpus (corpus.quran.com) — GNU GPL"

    data class WordMorph(
        val rootArabic: String?,      // e.g. "ر ح م"
        val lemmaArabic: String?,
        val posUrdu: String,          // main part of speech of the stem, in Urdu
        val detailsUrdu: List<String> // tense, person, gender, number, case, verb form, prefixes…
    )

    @Volatile private var loaded = false
    @Volatile private var available = false
    private val words = ConcurrentHashMap<String, WordMorph>()       // "s:a:w" -> morph
    private val wordsPerAyah = ConcurrentHashMap<String, Int>()      // "s:a" -> word count
    private val rootCounts = ConcurrentHashMap<String, Int>()        // root -> occurrences

    fun isAvailable(context: Context): Boolean {
        ensureLoaded(context)
        return available
    }

    @Synchronized
    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        try {
            context.assets.open(ASSET).bufferedReader(Charsets.UTF_8).useLines { parseLines(it) }
            available = words.isNotEmpty()
        } catch (e: java.io.FileNotFoundException) {
            available = false // file not bundled: feature hidden
        } catch (e: Exception) {
            SafeLog.ignored("QuranMorphology", e)
            available = false
        }
    }

    internal fun parseLines(lines: Sequence<String>) {
        data class Seg(val pos: String, val features: List<String>)
        words.clear(); wordsPerAyah.clear(); rootCounts.clear() // re-parsing never double-counts
        val segs = LinkedHashMap<String, MutableList<Seg>>()
        for (raw in lines) {
            if (!raw.startsWith("(")) continue // header / comments
            val cols = raw.split('\t')
            if (cols.size < 4) continue
            val loc = cols[0].trim('(', ')').split(':')
            if (loc.size < 4) continue
            val key = "${loc[0]}:${loc[1]}:${loc[2]}"
            segs.getOrPut(key) { mutableListOf() } += Seg(cols[2], cols[3].split('|'))
        }
        for ((key, list) in segs) {
            val all = list.flatMap { it.features }
            val stem = list.firstOrNull { "STEM" in it.features } ?: list.last()
            val root = all.firstOrNull { it.startsWith("ROOT:") }?.removePrefix("ROOT:")
            val lemma = all.firstOrNull { it.startsWith("LEM:") }?.removePrefix("LEM:")
            val posTag = stem.features.firstOrNull { it.startsWith("POS:") }?.removePrefix("POS:") ?: stem.pos
            val details = mutableListOf<String>()
            stem.features.forEach { f -> FEATURE_URDU[f]?.let { details += it } }
            stem.features.firstOrNull { it.startsWith("(") && it.endsWith(")") }?.let { details += "باب ${it.trim('(', ')')}" }
            genderNumberPerson(stem.features)?.let { details += it }
            list.filter { it !== stem }.forEach { s ->
                s.features.forEach { f -> PREFIX_URDU[f]?.let { if (it !in details) details += it } }
            }
            val rootAr = root?.let { buckwalterToArabic(it).toList().joinToString(" ") }
            words[key] = WordMorph(rootAr, lemma?.let { buckwalterToArabic(it) }, POS_URDU[posTag] ?: posTag, details)
            rootAr?.let { rootCounts.merge(it, 1, Int::plus) }
            val (s, a) = key.split(':')
            wordsPerAyah.merge("$s:$a", 1, Int::plus)
        }
    }

    fun forWord(surah: Int, ayah: Int, position: Int): WordMorph? = words["$surah:$ayah:$position"]
    fun wordCount(surah: Int, ayah: Int): Int = wordsPerAyah["$surah:$ayah"] ?: 0
    fun rootOccurrences(rootArabic: String): Int = rootCounts[rootArabic] ?: 0

    private fun genderNumberPerson(f: List<String>): String? {
        // e.g. "3MS", "2MP", "MS", "FD"
        val tag = f.firstOrNull { Regex("^[123]?[MF]?[SDP]$").matches(it) && it.isNotEmpty() } ?: return null
        val parts = mutableListOf<String>()
        when (tag.firstOrNull()) { '1' -> parts += "متکلم"; '2' -> parts += "حاضر"; '3' -> parts += "غائب" }
        if ('M' in tag) parts += "مذکر"
        if ('F' in tag) parts += "مؤنث"
        when (tag.last()) { 'S' -> parts += "واحد"; 'D' -> parts += "تثنیہ"; 'P' -> parts += "جمع" }
        return parts.joinToString(" ").ifBlank { null }
    }

    private val POS_URDU = mapOf(
        "N" to "اسم", "PN" to "اسمِ علم", "ADJ" to "صفت", "IMPN" to "اسمِ فعل", "PRON" to "ضمیر",
        "DEM" to "اسمِ اشارہ", "REL" to "اسمِ موصول", "T" to "ظرفِ زمان", "LOC" to "ظرفِ مکان", "V" to "فعل",
        "P" to "حرفِ جر", "EMPH" to "لامِ تاکید", "IMPV" to "لامِ امر", "PRP" to "لامِ تعلیل", "CONJ" to "حرفِ عطف",
        "SUB" to "حرفِ مصدری", "ACC" to "حرفِ نصب", "AMD" to "حرفِ استدراک", "ANS" to "حرفِ جواب", "AVR" to "حرفِ ردع",
        "CAUS" to "حرفِ سبب", "CERT" to "حرفِ تحقیق", "CIRC" to "واوِ حالیہ", "COM" to "واوِ معیت", "COND" to "حرفِ شرط",
        "EQ" to "حرفِ تسویہ", "EXH" to "حرفِ تحضیض", "EXL" to "حرفِ تفصیل", "EXP" to "حرفِ استثناء", "FUT" to "حرفِ استقبال",
        "INC" to "حرفِ ابتداء", "INT" to "حرفِ تفسیر", "INTG" to "حرفِ استفہام", "NEG" to "حرفِ نفی", "PREV" to "حرفِ کافّہ",
        "PRO" to "حرفِ نہی", "REM" to "حرفِ استئناف", "RES" to "حرفِ حصر", "RET" to "حرفِ اضراب", "RSLT" to "حرفِ جزاء",
        "SUP" to "حرفِ زائد", "SUR" to "حرفِ فجائیہ", "VOC" to "حرفِ ندا", "INL" to "حروفِ مقطعات", "DET" to "حرفِ تعریف"
    )

    private val FEATURE_URDU = mapOf(
        "PERF" to "فعلِ ماضی", "IMPF" to "فعلِ مضارع", "IMPV" to "فعلِ امر", "PASS" to "مجہول",
        "NOM" to "مرفوع", "ACC" to "منصوب", "GEN" to "مجرور", "JUS" to "مجزوم", "SUBJ" to "منصوب (مضارع)",
        "INDEF" to "نکرہ", "ACT" to "اسمِ فاعل", "VN" to "مصدر"
    )

    private val PREFIX_URDU = mapOf(
        "Al+" to "ال (معرفہ)", "w:CONJ+" to "و (عطف)", "f:CONJ+" to "ف (عطف)", "bi+" to "بِ (جر)",
        "l:P+" to "لِ (جر)", "ka+" to "کَ (تشبیہ)", "sa+" to "سَ (مستقبل)", "f:REM+" to "ف (استئناف)",
        "w:CIRC+" to "و (حالیہ)", "A:INTG+" to "أ (استفہام)"
    )

    private val BW = mapOf(
        '\'' to 'ء', '>' to 'أ', '&' to 'ؤ', '<' to 'إ', '}' to 'ئ', 'A' to 'ا', 'b' to 'ب', 'p' to 'ة', 't' to 'ت',
        'v' to 'ث', 'j' to 'ج', 'H' to 'ح', 'x' to 'خ', 'd' to 'د', '*' to 'ذ', 'r' to 'ر', 'z' to 'ز', 's' to 'س',
        '$' to 'ش', 'S' to 'ص', 'D' to 'ض', 'T' to 'ط', 'Z' to 'ظ', 'E' to 'ع', 'g' to 'غ', '_' to 'ـ', 'f' to 'ف',
        'q' to 'ق', 'k' to 'ك', 'l' to 'ل', 'm' to 'م', 'n' to 'ن', 'h' to 'ه', 'w' to 'و', 'Y' to 'ى', 'y' to 'ي',
        'F' to 'ً', 'N' to 'ٌ', 'K' to 'ٍ', 'a' to 'َ', 'u' to 'ُ', 'i' to 'ِ', '~' to 'ّ', 'o' to 'ْ', '`' to 'ٰ',
        '{' to 'ٱ', '^' to 'ٓ', '#' to 'ٔ', ':' to '۟', '@' to '۠', '"' to 'ۡ', '[' to 'ۢ', ';' to '۪', ',' to 'ۭ',
        '.' to 'ۜ', '!' to 'ۨ', '-' to '۫', '+' to '۬', '%' to 'ۮ'
    )

    /** Buckwalter (Quranic extension) → Arabic letters. */
    fun buckwalterToArabic(s: String): String = s.map { BW[it] ?: it }.joinToString("")
}
