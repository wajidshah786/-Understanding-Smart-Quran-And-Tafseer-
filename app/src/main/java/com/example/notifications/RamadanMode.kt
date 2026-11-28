package com.example.notifications

import android.content.Context
import com.example.BuildConfig
import com.example.ui.screens.getLocationCalendar
import com.example.util.HijriDates
import java.util.Calendar
import java.util.Locale

/**
 * Feature #20: Ramadan mode.
 * - Sehri ends 2 minutes before Fajr and iftar is at Maghrib: exactly the times the prayer screen
 *   shows ("ختمِ سحری" / "وقتِ افطار"), from the same city and calculation settings.
 * - Reminders: a sehri reminder N minutes before it ends, and an iftar notification — only on
 *   days that are in Ramadan by the app's Hijri date (with the user's moon-sighting adjustment).
 * - A record of each roza (kept / missed); missed ones are counted as qaza (feature #19).
 */
object RamadanMode {
    const val PREFS = "ramadan_prefs"
    const val KEY_SEHRI_REMINDER = "sehri_reminder"
    const val KEY_SEHRI_MINUTES = "sehri_minutes_before"
    const val KEY_IFTAR_REMINDER = "iftar_reminder"
    /** Debug builds only: show Ramadan mode outside Ramadan, for testing. */
    const val KEY_FORCE_DEBUG = "force_ramadan_debug"

    const val SEHRI_MARGIN_MINUTES = 2
    val SEHRI_MINUTE_OPTIONS = listOf(15, 30, 45, 60)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isSehriReminderOn(c: Context) = prefs(c).getBoolean(KEY_SEHRI_REMINDER, true)
    fun isIftarReminderOn(c: Context) = prefs(c).getBoolean(KEY_IFTAR_REMINDER, true)
    fun sehriMinutesBefore(c: Context) = prefs(c).getInt(KEY_SEHRI_MINUTES, 30).coerceIn(5, 120)

    fun setSehriReminder(c: Context, on: Boolean) { prefs(c).edit().putBoolean(KEY_SEHRI_REMINDER, on).apply(); DailyReminderScheduler.scheduleAll(c) }
    fun setIftarReminder(c: Context, on: Boolean) { prefs(c).edit().putBoolean(KEY_IFTAR_REMINDER, on).apply(); DailyReminderScheduler.scheduleAll(c) }
    fun setSehriMinutes(c: Context, m: Int) { prefs(c).edit().putInt(KEY_SEHRI_MINUTES, m).apply(); DailyReminderScheduler.scheduleAll(c) }

    fun isForced(c: Context) = BuildConfig.DEBUG && prefs(c).getBoolean(KEY_FORCE_DEBUG, false)

    /** Is the phone-local day containing [millis] a day of Ramadan? */
    fun isRamadanAt(c: Context, millis: Long): Boolean =
        isForced(c) || HijriDates.fromEpochDay(HijriDates.todayEpochDay(millis), HijriDates.adjustment(c)).month == HijriDates.RAMADAN

    // ── times ───────────────────────────────────────────────────────────────────

    data class DayTimes(val sehriEnd: Long, val sehriText: String, val iftar: Long, val iftarText: String)

    /** Sehri end and iftar for the city's local day containing [dayMillis] (either may be past). */
    fun timesForDay(c: Context, dayMillis: Long): DayTimes? {
        val day = PrayerAlarmScheduler.timesForDay(c, dayMillis)
        val fajr = day.firstOrNull { it.prayerId == "Fajr" } ?: return null
        val maghrib = day.firstOrNull { it.prayerId == "Maghrib" } ?: return null
        val sehri = fajr.atMillis - SEHRI_MARGIN_MINUTES * 60_000L
        return DayTimes(sehri, formatTime(c, sehri), maghrib.atMillis, maghrib.timeFormatted)
    }

    /** "05:12 AM" in the prayer city's time zone (same style as the prayer screen). */
    fun formatTime(c: Context, millis: Long): String {
        val cal = getLocationCalendar(PrayerAlarmScheduler.activeCity(c).timeZoneOffsetHours, millis)
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val h12 = if (h % 12 == 0) 12 else h % 12
        return String.format(Locale.US, "%02d:%02d %s", h12, m, if (h >= 12) "PM" else "AM")
    }

    /** Next sehri reminder time on a Ramadan day, or null if none in the next three days. */
    fun nextSehriReminder(c: Context, now: Long): Long? {
        val before = sehriMinutesBefore(c) * 60_000L
        for (offset in 0..2) {
            val t = timesForDay(c, now + offset * 86_400_000L) ?: continue
            val at = t.sehriEnd - before
            if (at > now + 30_000L && isRamadanAt(c, t.sehriEnd)) return at
        }
        return null
    }

    /** Next iftar time on a Ramadan day, or null if none in the next three days. */
    fun nextIftar(c: Context, now: Long): Long? {
        for (offset in 0..2) {
            val t = timesForDay(c, now + offset * 86_400_000L) ?: continue
            if (t.iftar > now + 30_000L && isRamadanAt(c, t.iftar)) return t.iftar
        }
        return null
    }

    /**
     * When Ramadan is further away, one quiet wake-up two days before it starts, so the
     * reminders get lined up even if the app is not opened (no notification is shown for it).
     */
    fun nextCheck(c: Context, now: Long): Long? {
        val today = HijriDates.todayEpochDay(now)
        val days = HijriDates.daysUntilRamadan(today, HijriDates.adjustment(c))
        if (days < 3) return null
        val tz = java.util.TimeZone.getDefault()
        val noonLocal = (today + days - 2) * 86_400_000L + 12 * 3_600_000L
        return noonLocal - tz.getOffset(noonLocal)
    }

    // ── home card state ─────────────────────────────────────────────────────────

    enum class CardMode { ACTIVE, UPCOMING, HIDDEN }
    data class CardState(val mode: CardMode, val hijriYear: Int, val rozaNumber: Int, val daysLeft: Long)

    fun cardState(c: Context, now: Long = System.currentTimeMillis()): CardState {
        val today = HijriDates.todayEpochDay(now)
        val adj = HijriDates.adjustment(c)
        val h = HijriDates.fromEpochDay(today, adj)
        if (h.month == HijriDates.RAMADAN) return CardState(CardMode.ACTIVE, h.year, h.day, 0)
        if (isForced(c)) return CardState(CardMode.ACTIVE, h.year, h.day.coerceAtMost(30), 0)
        val days = HijriDates.daysUntilRamadan(today, adj)
        return if (days in 1..10) {
            CardState(CardMode.UPCOMING, if (h.month < HijriDates.RAMADAN) h.year else h.year + 1, 0, days)
        } else {
            CardState(CardMode.HIDDEN, h.year, 0, days)
        }
    }

    // ── roza record ─────────────────────────────────────────────────────────────

    enum class Roza { NONE, KEPT, MISSED }

    private fun key(year: Int, day: Int) = "roza_${year}_$day"

    fun roza(c: Context, year: Int, day: Int): Roza =
        Roza.entries.getOrElse(prefs(c).getInt(key(year, day), 0)) { Roza.NONE }

    fun setRoza(c: Context, year: Int, day: Int, r: Roza) {
        prefs(c).edit().putInt(key(year, day), r.ordinal).apply()
    }

    fun count(c: Context, year: Int, r: Roza): Int = (1..30).count { roza(c, year, it) == r }

    /** Missed rozay of every Ramadan recorded in the app (shown in the qaza screen). */
    fun allMissed(c: Context): Int = prefs(c).all.count { (k, v) -> k.startsWith("roza_") && v == Roza.MISSED.ordinal }

    // ── duas (authentic, with references) ────────────────────────────────────────

    data class Dua(val arabic: String, val urdu: String, val ref: String, val english: String = "", val refEn: String = "")

    val IFTAR_DUAS = listOf(
        Dua(
            "ذَهَبَ الظَّمَأُ وَابْتَلَّتِ الْعُرُوقُ وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ",
            "پیاس بجھ گئی، رگیں تر ہو گئیں اور اجر ثابت ہو گیا، ان شاء اللہ",
            "سنن ابی داؤد: 2357",
            "The thirst has gone, the veins are moist, and the reward is certain, if Allah wills",
            "Sunan Abi Dawud 2357"
        ),
        Dua(
            "اللَّهُمَّ لَكَ صُمْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
            "اے اللہ! میں نے تیرے لیے روزہ رکھا اور تیرے رزق سے افطار کیا",
            "سنن ابی داؤد: 2358",
            "O Allah, for You I fasted and with Your provision I break my fast",
            "Sunan Abi Dawud 2358"
        )
    )

    val SEHRI_HADITH = Dua(
        "تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً",
        "سحری کھاؤ، کیونکہ سحری میں برکت ہے",
        "صحیح بخاری: 1923، صحیح مسلم: 1095",
        "Take sehri, for there is blessing in sehri",
        "Sahih al-Bukhari 1923, Sahih Muslim 1095"
    )
}
