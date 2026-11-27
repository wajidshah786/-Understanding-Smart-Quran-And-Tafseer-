package com.example.util

import java.util.concurrent.ConcurrentHashMap

/**
 * Feature #14: every place the SAME word (same letters, harakat ignored) appears in the Quran,
 * from the app's bundled word-by-word data (77k words). Built once, then cached in memory.
 */
object WordOccurrences {

    data class Place(val surah: Int, val ayah: Int, val position: Int, val arabic: String, val meaning: String)

    private val index = ConcurrentHashMap<String, MutableList<Place>>()
    @Volatile private var built = false

    /** Letters only: SearchText rules plus dropping non-letters, so ayah-end marks never block a match. */
    internal fun key(word: String): String =
        SearchText.normalize(word).filter { it.isLetter() }

    @Synchronized
    private fun build() {
        if (built) return
        for (s in 1..114) {
            for ((a, words) in QuranWordByWordEngine.surahWords(s)) {
                words.forEachIndexed { i, w ->
                    val k = key(w.arabic)
                    if (k.length >= 2) index.getOrPut(k) { mutableListOf() } += Place(s, a, i + 1, w.arabic, w.urdu)
                }
            }
        }
        built = true
    }

    /** Places of [word], in Quran order. Call off the main thread (first call reads all surahs). */
    fun find(word: String): List<Place> {
        build()
        return index[key(word)].orEmpty().sortedWith(compareBy({ it.surah }, { it.ayah }, { it.position }))
    }
}
