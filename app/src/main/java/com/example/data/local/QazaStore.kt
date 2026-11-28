package com.example.data.local

import android.content.Context
import com.example.notifications.RamadanMode
import com.example.util.HijriDates

/**
 * Feature #19: count of qaza (missed) prayers and fasts, kept only on the phone.
 * - Each prayer has its own "remaining" count; "ادا کی" lowers it by one and logs the day.
 * - Missed fasts = the ones added by hand + the ones marked "قضا" in the Ramadan record (#20),
 *   minus the ones made up.
 * - A calculator adds N years / months of missed prayers at once.
 */
object QazaStore {
    const val PREFS = "qaza_prefs"

    data class Prayer(val id: String, val nameUr: String, val noteUr: String = "", val nameEn: String = "", val noteEn: String = "")

    val PRAYERS = listOf(
        Prayer("fajr", "فجر", nameEn = "Fajr"),
        Prayer("dhuhr", "ظہر", nameEn = "Dhuhr"),
        Prayer("asr", "عصر", nameEn = "Asr"),
        Prayer("maghrib", "مغرب", nameEn = "Maghrib"),
        Prayer("isha", "عشاء", nameEn = "Isha"),
        Prayer("witr", "وتر", "حنفی فقہ میں واجب", "Witr", "Wajib in Hanafi fiqh")
    )

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Witr is counted only with the Hanafi setting of the prayer screen. */
    fun prayersFor(c: Context): List<Prayer> {
        val hanafi = c.getSharedPreferences(com.example.notifications.PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE)
            .getBoolean("is_hanafi_fiqh", true)
        return if (hanafi) PRAYERS else PRAYERS.filter { it.id != "witr" }
    }

    fun remaining(c: Context, id: String): Int = p(c).getInt("remaining_$id", 0).coerceAtLeast(0)

    fun setRemaining(c: Context, id: String, n: Int) {
        p(c).edit().putInt("remaining_$id", n.coerceIn(0, 999_999)).apply()
    }

    fun add(c: Context, id: String, n: Int = 1) = setRemaining(c, id, remaining(c, id) + n)

    /** One qaza prayed: remaining −1 and logged for today. Returns false if nothing was left. */
    fun markPrayed(c: Context, id: String, today: Long = HijriDates.todayEpochDay()): Boolean {
        val r = remaining(c, id)
        if (r <= 0) return false
        val e = p(c).edit()
        e.putInt("remaining_$id", r - 1)
        e.putInt("done_day_$today", doneOn(c, today) + 1)
        e.putInt("done_total", totalDone(c) + 1)
        e.apply()
        return true
    }

    fun doneOn(c: Context, epochDay: Long): Int = p(c).getInt("done_day_$epochDay", 0)
    fun totalDone(c: Context): Int = p(c).getInt("done_total", 0)

    // ── fasts ──────────────────────────────────────────────────────────────────

    fun rozaManual(c: Context) = p(c).getInt("roza_manual", 0).coerceAtLeast(0)
    fun rozaMadeUp(c: Context) = p(c).getInt("roza_made_up", 0).coerceAtLeast(0)

    fun rozaRemaining(c: Context): Int =
        (rozaManual(c) + RamadanMode.allMissed(c) - rozaMadeUp(c)).coerceAtLeast(0)

    fun addRoza(c: Context, n: Int) {
        if (n >= 0) {
            p(c).edit().putInt("roza_manual", rozaManual(c) + n).apply()
        } else {
            // "−": first undo hand-added ones, never below zero remaining
            val canRemove = minOf(-n, rozaManual(c), rozaRemaining(c))
            p(c).edit().putInt("roza_manual", rozaManual(c) - canRemove).apply()
        }
    }

    fun markRozaKept(c: Context): Boolean {
        if (rozaRemaining(c) <= 0) return false
        p(c).edit().putInt("roza_made_up", rozaMadeUp(c) + 1).apply()
        return true
    }

    /** Prayers and hand-added / made-up fasts back to zero (the Ramadan record is not touched). */
    fun resetAll(c: Context) {
        val e = p(c).edit()
        PRAYERS.forEach { e.putInt("remaining_${it.id}", 0) }
        e.putInt("roza_manual", 0).putInt("roza_made_up", 0).apply()
    }

    // ── calculator / plan ───────────────────────────────────────────────────────

    /** Adds [years] and [months] of every prayer (365 days a year, 30 a month) and one Ramadan a year. */
    fun addPeriod(c: Context, years: Int, months: Int, includeFasts: Boolean) {
        val days = years.coerceAtLeast(0) * 365 + months.coerceAtLeast(0) * 30
        if (days > 0) prayersFor(c).forEach { add(c, it.id, days) }
        if (includeFasts && years > 0) addRoza(c, years * 30)
    }

    fun totalRemaining(c: Context): Int = prayersFor(c).sumOf { remaining(c, it.id) }

    fun dailyTarget(c: Context): Int = p(c).getInt("daily_target", 1).coerceIn(1, 10)
    fun setDailyTarget(c: Context, n: Int) { p(c).edit().putInt("daily_target", n.coerceIn(1, 10)).apply() }

    /** Days needed if [perDay] qaza of every prayer are prayed daily (the largest count decides). */
    fun daysToFinish(c: Context, perDay: Int = dailyTarget(c)): Int {
        val most = prayersFor(c).maxOfOrNull { remaining(c, it.id) } ?: 0
        return (most + perDay - 1) / perDay
    }

    /** "2 years 3 months" / "1 month 15 days" (English interface). */
    fun durationEn(days: Int): String {
        if (days <= 0) return "0 days"
        val y = days / 365
        val m = (days % 365) / 30
        val d = (days % 365) % 30
        fun unit(n: Int, w: String) = "$n $w" + if (n == 1) "" else "s"
        return buildList {
            if (y > 0) add(unit(y, "year"))
            if (m > 0) add(unit(m, "month"))
            if (y == 0 && d > 0) add(unit(d, "day"))
        }.joinToString(" ")
    }

    /** "2 سال 3 ماہ" / "45 دن" for a number of days. */
    fun durationUr(days: Int): String {
        if (days <= 0) return "0 دن"
        val y = days / 365
        val m = (days % 365) / 30
        val d = (days % 365) % 30
        return buildList {
            if (y > 0) add("$y سال")
            if (m > 0) add("$m ماہ")
            if (y == 0 && d > 0) add("$d دن")
        }.joinToString(" ")
    }
}
