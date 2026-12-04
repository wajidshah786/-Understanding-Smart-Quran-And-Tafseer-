package com.example.util

import com.example.ui.components.normalizeArabicForMatching
import com.example.util.QuranWordByWordEngine.WordItem

/**
 * Scores a recitation against ONE ayah: the spoken words are lined up with the ayah's words in
 * order (like a teacher following along), so a word only counts if it was recited in its place.
 * Handles the speech engine joining words ("بسم الله" as one token, "bismillahirrahmanirrahim")
 * or splitting one word in two.
 */
object RecitationScorer {

    data class Result(
        val matched: Set<Int>,      // word indices recited correctly
        val scorable: Set<Int>,     // word indices that count (waqf signs etc. are left out)
        val bestTranscript: String  // the speech alternative that fitted the ayah best
    ) {
        val missed: Set<Int> get() = scorable - matched
        val percent: Int get() = if (scorable.isEmpty()) 0 else matched.size * 100 / scorable.size
        /** Index of the last word recited in this attempt, -1 if none. */
        val lastMatched: Int get() = matched.maxOrNull() ?: -1
    }

    private val SPLIT = Regex("[\\s،,.؟?!:;۔]+")

    fun tokens(text: String): List<String> = text.split(SPLIT).map { it.trim() }.filter { it.isNotBlank() }

    /** Scores every speech alternative and keeps the one that fits the ayah best. */
    fun score(words: List<WordItem>, candidates: List<String>): Result {
        val scorable = words.indices.filter { !QuranWordByWordEngine.isQuranicPunctuationOrWaqf(words[it].arabic) }.toSet()
        var best = Result(emptySet(), scorable, candidates.firstOrNull().orEmpty())
        if (words.isEmpty()) return best
        val prepared = words.map { Prepared(it) }
        for (candidate in candidates.map { it.trim() }.filter { it.isNotBlank() }.distinct()) {
            val matched = align(prepared, tokens(candidate)).filter { it in scorable }.toSet()
            if (matched.size > best.matched.size) best = Result(matched, scorable, candidate)
        }
        return best
    }

    private class Prepared(val item: WordItem) {
        val ar: String = normalizeArabicForMatching(item.arabic).replace(" ", "")
        val latin: String = QuranVoiceSmartFinder.arabicToPhoneticLatin(item.arabic)
    }

    private fun isLatin(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

    private fun tokenMatchesWord(token: String, w: Prepared): Boolean =
        QuranVoiceSmartFinder.doesSpokenTokenMatchWordItem(w.item, token)

    /** One spoken token covering several consecutive words (fused by the speech engine). */
    private fun tokenCoversWords(token: String, ws: List<Prepared>): Boolean {
        if (isLatin(token)) {
            val spoken = QuranVoiceSmartFinder.normalizeLatinPhonetic(token)
            val target = ws.joinToString("") { it.latin }
            return target.length >= 4 && (spoken == target || (spoken.contains(target) && target.length * 4 >= spoken.length * 3))
        }
        val spoken = normalizeArabicForMatching(token).replace(" ", "")
        val target = ws.joinToString("") { it.ar }
        if (target.length < 4 || spoken.length < 4) return false
        if (spoken == target) return true
        // Allow the joined form to drop a repeated alif/lam (e.g. "بسمالله" vs "بسم" + "الله")
        val a = spoken.replace("ا", "").replace("ل", "")
        val b = target.replace("ا", "").replace("ل", "")
        return a.length >= 3 && a == b
    }

    /**
     * Longest in-order alignment of spoken tokens to ayah words (dynamic programming).
     * Steps: skip a token (extra/wrong word), skip a word (missed word), token = word,
     * token = 2..4 joined words, 2..3 tokens = one word.
     */
    private fun align(words: List<Prepared>, toks: List<String>): Set<Int> {
        val n = toks.size
        val m = words.size
        if (n == 0 || m == 0) return emptySet()
        val match = Array(n) { i -> BooleanArray(m) { j -> tokenMatchesWord(toks[i], words[j]) } }
        // dp[i][j] = most words matched using the first i tokens and the first j words
        val dp = Array(n + 1) { IntArray(m + 1) }
        // back[i][j] encodes the step that produced dp[i][j]: (di, dj, matchedWords)
        val backDi = Array(n + 1) { IntArray(m + 1) }
        val backDj = Array(n + 1) { IntArray(m + 1) }
        val backHit = Array(n + 1) { BooleanArray(m + 1) }
        for (i in 0..n) for (j in 0..m) {
            if (i == 0 && j == 0) continue
            var bestV = -1
            var bdi = 0; var bdj = 0; var hit = false
            fun offer(v: Int, di: Int, dj: Int, h: Boolean) {
                if (v > bestV) { bestV = v; bdi = di; bdj = dj; hit = h }
            }
            if (i > 0) offer(dp[i - 1][j], 1, 0, false)
            if (j > 0) offer(dp[i][j - 1], 0, 1, false)
            if (i > 0 && j > 0 && match[i - 1][j - 1]) offer(dp[i - 1][j - 1] + 1, 1, 1, true)
            if (i > 0) for (k in 2..4) {
                if (j - k < 0) break
                if (tokenCoversWords(toks[i - 1], words.subList(j - k, j))) offer(dp[i - 1][j - k] + k, 1, k, true)
            }
            if (j > 0) for (k in 2..3) {
                if (i - k < 0) break
                val joined = toks.subList(i - k, i).joinToString("")
                if (tokenMatchesWord(joined, words[j - 1])) offer(dp[i - k][j - 1] + 1, k, 1, true)
            }
            dp[i][j] = bestV
            backDi[i][j] = bdi; backDj[i][j] = bdj; backHit[i][j] = hit
        }
        val out = mutableSetOf<Int>()
        var i = n; var j = m
        while (i > 0 || j > 0) {
            val di = backDi[i][j]; val dj = backDj[i][j]
            if (backHit[i][j]) for (w in (j - dj) until j) out += w
            i -= di; j -= dj
            if (di == 0 && dj == 0) break
        }
        return out
    }
}
