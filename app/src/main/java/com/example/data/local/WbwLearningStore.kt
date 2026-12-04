package com.example.data.local

import android.content.Context
import com.example.util.QuranWordByWordEngine

/**
 * Word-by-word learning progress: which words of which ayah the reader has marked as learned
 * ("یاد ہے"). Kept on the phone in the word-by-word studio's own preferences.
 */
object WbwLearningStore {
    private const val PREFS = "wbw_audio_studio_prefs"
    private const val KEY = "learned_words_v1"

    fun key(surah: Int, ayah: Int, position: Int) = "$surah:$ayah:$position"

    fun learned(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun setLearned(context: Context, surah: Int, ayah: Int, position: Int, learned: Boolean): Set<String> {
        val now = learned(context).toMutableSet()
        val k = key(surah, ayah, position)
        if (learned) now += k else now -= k
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY, now).apply()
        return now
    }

    /** How many of this ayah's [wordCount] words are marked as learned. */
    fun learnedInAyah(learned: Set<String>, surah: Int, ayah: Int, wordCount: Int): Int =
        (1..wordCount).count { key(surah, ayah, it) in learned }
}

/** Builds a quick meaning quiz (Arabic word -> pick the Urdu meaning out of 4) for one ayah. */
object WbwQuiz {
    data class Question(
        val position: Int,          // 1-based word position in the ayah
        val arabic: String,
        val options: List<String>,  // 4 Urdu meanings (or fewer only if nothing else exists)
        val correctIndex: Int
    ) {
        val correct get() = options[correctIndex]
    }

    // Used only when the surah itself does not give enough different meanings
    private val FALLBACK = listOf(
        "اللہ", "رب", "زمین", "آسمان", "دن", "لوگ", "کتاب", "دل", "رحمت", "راستہ",
        "نماز", "ایمان", "آگ", "جنت", "پانی", "نور"
    )

    private fun norm(s: String) = s.trim().replace(Regex("\\s+"), " ")

    fun build(
        words: List<QuranWordByWordEngine.WordItem>,
        pool: List<String>,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): List<Question> {
        val usable = words.withIndex().filter { (_, w) ->
            w.urdu.isNotBlank() && !QuranWordByWordEngine.isQuranicPunctuationOrWaqf(w.arabic)
        }
        val quranMeanings = (words.map { norm(it.urdu) } + pool.map { norm(it) })
            .filter { it.isNotBlank() }
            .distinct()
        return usable.map { (i, w) ->
            val correct = norm(w.urdu)
            val fromQuran = quranMeanings.filter { it != correct }.shuffled(random).take(3)
            val distractors = fromQuran +
                FALLBACK.filter { it != correct && it !in fromQuran }.shuffled(random).take(3 - fromQuran.size)
            val options = (distractors + correct).shuffled(random)
            Question(i + 1, w.arabic, options, options.indexOf(correct))
        }
    }
}
