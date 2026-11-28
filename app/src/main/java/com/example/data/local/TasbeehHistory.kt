package com.example.data.local

import android.content.Context
import com.example.util.HijriDates

/**
 * Feature #22: how much dhikr was done each day and for each dhikr (kept only on the phone).
 * The Tasbeeh screen records every count (+1) and undo (−1). Days older than ~13 months are
 * removed so the file never grows without limit.
 */
object TasbeehHistory {
    const val PREFS = "tasbeeh_history"
    private const val KEEP_DAYS = 400L

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun record(c: Context, dhikrKey: String, delta: Int, day: Long = HijriDates.todayEpochDay()) {
        val prefs = p(c)
        val e = prefs.edit()
        e.putInt("d_$day", (prefs.getInt("d_$day", 0) + delta).coerceAtLeast(0))
        e.putInt("z_$dhikrKey", (prefs.getInt("z_$dhikrKey", 0) + delta).coerceAtLeast(0))
        // Once a day, drop days older than KEEP_DAYS
        if (prefs.getLong("pruned_on", Long.MIN_VALUE) != day) {
            prefs.all.keys
                .filter { it.startsWith("d_") && (it.removePrefix("d_").toLongOrNull() ?: day) < day - KEEP_DAYS }
                .forEach { e.remove(it) }
            e.putLong("pruned_on", day)
        }
        e.apply()
    }

    fun countOn(c: Context, day: Long): Int = p(c).getInt("d_$day", 0)

    /** The last [n] days, oldest first, ending with [today]. */
    fun lastDays(c: Context, n: Int, today: Long = HijriDates.todayEpochDay()): List<Pair<Long, Int>> =
        ((today - n + 1)..today).map { it to countOn(c, it) }

    /** Days in a row with some dhikr, ending today (or yesterday, if nothing yet today). */
    fun streak(c: Context, today: Long = HijriDates.todayEpochDay()): Int {
        var d = if (countOn(c, today) > 0) today else today - 1
        var n = 0
        while (countOn(c, d) > 0) { n++; d-- }
        return n
    }

    /** The day with the most dhikr, or null if nothing is recorded. */
    fun bestDay(c: Context): Pair<Long, Int>? =
        p(c).all.entries
            .filter { it.key.startsWith("d_") && (it.value as? Int ?: 0) > 0 }
            .mapNotNull { e -> e.key.removePrefix("d_").toLongOrNull()?.let { it to (e.value as Int) } }
            .maxByOrNull { it.second }

    /** Lifetime count per dhikr key, largest first. */
    fun perDhikr(c: Context): List<Pair<String, Int>> =
        p(c).all.entries
            .filter { it.key.startsWith("z_") && (it.value as? Int ?: 0) > 0 }
            .map { it.key.removePrefix("z_") to (it.value as Int) }
            .sortedByDescending { it.second }
}
