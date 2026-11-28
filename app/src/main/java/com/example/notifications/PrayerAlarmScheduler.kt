package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.ui.screens.CityLocation
import com.example.ui.screens.MAJOR_CITIES
import com.example.ui.screens.PrayerCalcAuthority
import com.example.ui.screens.calculateDistanceBetweenKm
import com.example.ui.screens.calculateFullPrayerSchedule
import com.example.ui.screens.getLocationCalendar
import com.example.ui.screens.resolveLocationTimeZoneOffsetHours
import com.example.util.SafeLog
import java.util.Calendar
import kotlin.math.pow

/**
 * Schedules one alarm per enabled prayer (Fajr…Isha) at its next time, using exactly the same city,
 * time zone, calculation authority and Hanafi/Shafi'i setting as the Qibla & Prayer screen
 * (all read from the screen's own SharedPreferences, so the two never disagree).
 */
object PrayerAlarmScheduler {
    const val PREFS = "quran_qibla_prayer_prefs"
    const val EXTRA_PRAYER_ID = "prayer_id"

    /** Same ids and defaults as the bell toggles on the prayer screen. */
    val PRAYER_IDS = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
    private val DEFAULT_ON = mapOf(
        "Fajr" to true, "Sunrise" to false, "Dhuhr" to true, "Asr" to true, "Maghrib" to true, "Isha" to true
    )

    fun isEnabled(context: Context, prayerId: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("alarm_$prayerId", DEFAULT_ON[prayerId] ?: false)

    /** The city the prayer screen uses: last GPS fix when GPS mode is on, else the chosen city. */
    fun activeCity(context: Context): CityLocation {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val useGps = p.getBoolean("use_mobile_gps_location", true)
        val lat = p.getFloat("last_gps_lat", Float.NaN)
        val lng = p.getFloat("last_gps_lng", Float.NaN)
        if (useGps && !lat.isNaN() && !lng.isNaN()) {
            val latD = lat.toDouble()
            val lngD = lng.toDouble()
            val nearest = MAJOR_CITIES.minByOrNull { c -> (c.latitude - latD).pow(2.0) + (c.longitude - lngD).pow(2.0) }
            val dist = nearest?.let { calculateDistanceBetweenKm(latD, lngD, it.latitude, it.longitude) } ?: 9999.0
            return CityLocation(
                name = p.getString("last_gps_name_en", null) ?: "GPS",
                nameUrdu = p.getString("last_gps_name_ur", null) ?: "موبائل لوکیشن",
                country = p.getString("last_gps_country_en", null) ?: "",
                countryUrdu = p.getString("last_gps_country_ur", null) ?: "",
                latitude = latD,
                longitude = lngD,
                timeZoneOffsetHours = resolveLocationTimeZoneOffsetHours(latD, lngD, nearest, dist),
                regionCategory = "GPS"
            )
        }
        val idx = p.getInt("selected_city_index", 0).coerceIn(0, MAJOR_CITIES.lastIndex)
        return MAJOR_CITIES[idx]
    }

    data class Upcoming(val prayerId: String, val nameUrdu: String, val timeFormatted: String, val atMillis: Long)

    /**
     * Every prayer of the city's local day that contains [dayMillis] (some may already be past),
     * in real epoch time, using the prayer screen's own settings.
     */
    fun timesForDay(context: Context, dayMillis: Long): List<Upcoming> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val city = activeCity(context)
        val hanafi = p.getBoolean("is_hanafi_fiqh", true)
        val authority = PrayerCalcAuthority.entries.find { it.id == p.getString("calc_authority", null) }
            ?: PrayerCalcAuthority.KARACHI
        val items = calculateFullPrayerSchedule(city, hanafi, authority, dayMillis).first
        // Local midnight of that day in the city's time zone
        val midnight = getLocationCalendar(city.timeZoneOffsetHours, dayMillis).apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return items.filter { it.id in PRAYER_IDS }.map { item ->
            val hours = ((item.hourDecimal % 24.0) + 24.0) % 24.0
            // Round to the minute exactly like the prayer screen's formatHour(), so the
            // notification fires at the same minute the screen shows
            Upcoming(item.id, item.nameUrdu, item.timeFormatted, midnight + Math.round(hours * 60.0) * 60_000L)
        }
    }

    /** Next occurrence (today or tomorrow) of every prayer, in real epoch time. */
    fun upcoming(context: Context, now: Long = System.currentTimeMillis()): List<Upcoming> {
        val result = mutableMapOf<String, Upcoming>()
        for (dayOffset in 0..1) {
            for (item in timesForDay(context, now + dayOffset * 86_400_000L)) {
                if (result.containsKey(item.prayerId)) continue
                if (item.atMillis > now + 30_000L) result[item.prayerId] = item
            }
        }
        return PRAYER_IDS.mapNotNull { result[it] }
    }

    private fun pendingIntent(context: Context, prayerId: String, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            1000 + PRAYER_IDS.indexOf(prayerId),
            Intent(context, PrayerAlarmReceiver::class.java).putExtra(EXTRA_PRAYER_ID, prayerId),
            flags or PendingIntent.FLAG_IMMUTABLE
        )

    /** Exact alarms need user permission on Android 12+; without it we fall back to an inexact alarm. */
    fun canUseExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    /**
     * (Re)schedules every enabled prayer and cancels the disabled ones. Safe to call often.
     * Synchronized + one stable PendingIntent per prayer: setting an alarm with the same PendingIntent
     * REPLACES the old one, so calls that overlap can never leave duplicate alarms behind.
     */
    @Synchronized
    fun scheduleAll(context: Context) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        try {
            val next = upcoming(ctx).associateBy { it.prayerId }
            for (id in PRAYER_IDS) {
                val up = next[id]
                if (up == null || !isEnabled(ctx, id)) {
                    // Off: remove its alarm (never PendingIntent.cancel(): that would orphan alarms)
                    pendingIntent(ctx, id, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
                    continue
                }
                val pi = pendingIntent(ctx, id, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
                if (canUseExactAlarms(ctx)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, up.atMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, up.atMillis, pi)
                }
            }
        } catch (e: Exception) {
            SafeLog.ignored("PrayerAlarmScheduler", e)
        }
    }
}
