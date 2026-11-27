package com.example.data.local

import android.content.Context
import com.example.util.SafeLog
import org.json.JSONArray
import org.json.JSONObject

/**
 * Feature #15: words the learner forgot in "Hide & Test", kept on the device for review.
 * A word leaves the list after it is remembered [CLEAR_AFTER] times in a row.
 */
object DifficultWordsStore {
    private const val PREFS = "hifz_prefs"
    private const val KEY = "difficult_words_v1"
    const val CLEAR_AFTER = 3

    data class Entry(
        val surah: Int,
        val ayah: Int,
        val position: Int,     // 1-based word position (also the word-audio file number)
        val arabic: String,
        val meaning: String,
        val misses: Int,
        val streak: Int,       // remembered in a row since the last miss
        val updatedAt: Long
    ) {
        val key get() = "$surah:$ayah:$position"
    }

    fun all(context: Context): List<Entry> = try {
        val arr = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Entry(
                o.getInt("s"), o.getInt("a"), o.getInt("p"), o.optString("ar"), o.optString("m"),
                o.optInt("miss", 1), o.optInt("streak", 0), o.optLong("t")
            )
        }.sortedWith(compareByDescending<Entry> { it.misses }.thenByDescending { it.updatedAt })
    } catch (e: Exception) {
        SafeLog.ignored("DifficultWordsStore.all", e)
        emptyList()
    }

    private fun save(context: Context, list: List<Entry>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("s", it.surah).put("a", it.ayah).put("p", it.position)
                    .put("ar", it.arabic).put("m", it.meaning).put("miss", it.misses)
                    .put("streak", it.streak).put("t", it.updatedAt)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    /** Forgot the word: add it, or count one more miss and reset its streak. */
    fun markMissed(context: Context, surah: Int, ayah: Int, position: Int, arabic: String, meaning: String) {
        val list = all(context).toMutableList()
        val key = "$surah:$ayah:$position"
        val i = list.indexOfFirst { it.key == key }
        val now = System.currentTimeMillis()
        if (i >= 0) list[i] = list[i].copy(misses = list[i].misses + 1, streak = 0, updatedAt = now)
        else list += Entry(surah, ayah, position, arabic, meaning, 1, 0, now)
        save(context, list)
    }

    /** Remembered the word: counts toward removing it from the review list. */
    fun markRemembered(context: Context, surah: Int, ayah: Int, position: Int) {
        val list = all(context).toMutableList()
        val i = list.indexOfFirst { it.key == "$surah:$ayah:$position" }
        if (i < 0) return
        val e = list[i].copy(streak = list[i].streak + 1, updatedAt = System.currentTimeMillis())
        if (e.streak >= CLEAR_AFTER) list.removeAt(i) else list[i] = e
        save(context, list)
    }

    fun remove(context: Context, entry: Entry) = save(context, all(context).filterNot { it.key == entry.key })
}
