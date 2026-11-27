package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranOfflineDataLoader
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.screens.MAJOR_CITIES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class RemindersTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        QuranOfflineDataLoader.init(ctx)
        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_mobile_gps_location", false)
            .putInt("selected_city_index", MAJOR_CITIES.indexOfFirst { it.name == "Karachi" })
            .commit()
    }

    @Test
    fun `every daily ayah exists in the bundled Quran with Arabic and Urdu`() {
        for ((s, a) in DailyReminderScheduler.DAILY_AYAT) {
            val ayah = QuranOfflineDataLoader.getAyahsForSurah(s).firstOrNull { it.ayahNumber == a }
            assertTrue("missing $s:$a", ayah != null)
            assertTrue("no Arabic for $s:$a", ayah!!.textArabic.isNotBlank())
            assertTrue("no Urdu for $s:$a", ayah.translationUrdu.isNotBlank())
        }
    }

    @Test
    fun `daily ayah stays the same all day and changes the next day`() {
        val morning = Calendar.getInstance().apply { set(2026, 10, 27, 6, 0) }.timeInMillis
        val night = morning + 16 * 3_600_000L
        val tomorrow = morning + 24 * 3_600_000L
        assertEquals(DailyReminderScheduler.todaysAyahRef(morning), DailyReminderScheduler.todaysAyahRef(night))
        assertNotEquals(DailyReminderScheduler.todaysAyahRef(morning), DailyReminderScheduler.todaysAyahRef(tomorrow))
    }

    @Test
    fun `next prayer times are within a day, in order, and match the screen's clock time`() {
        // 27 Nov 2026, 00:30 Karachi time (UTC+5)
        val now = Calendar.getInstance(TimeZone.getTimeZone("GMT+05:00")).apply {
            clear(); set(2026, 10, 27, 0, 30)
        }.timeInMillis
        val up = PrayerAlarmScheduler.upcoming(ctx, now)
        assertEquals(PrayerAlarmScheduler.PRAYER_IDS, up.map { it.prayerId })
        up.forEach { assertTrue("${it.prayerId} not within 24h", it.atMillis > now && it.atMillis - now < 86_400_000L) }
        assertTrue("prayers must be in order", up.zipWithNext().all { (a, b) -> a.atMillis < b.atMillis })

        // The alarm's wall-clock time in Karachi must equal the time shown on the prayer screen
        val fmt = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT+05:00")
        }
        up.forEach { assertEquals(it.prayerId, it.timeFormatted, fmt.format(it.atMillis)) }
    }

    @Test
    fun `changing the city changes the prayer times`() {
        val now = System.currentTimeMillis()
        val karachi = PrayerAlarmScheduler.upcoming(ctx, now).first { it.prayerId == "Dhuhr" }.atMillis
        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit()
            .putInt("selected_city_index", MAJOR_CITIES.indexOfFirst { it.name == "London" }).commit()
        val london = PrayerAlarmScheduler.upcoming(ctx, now).first { it.prayerId == "Dhuhr" }.atMillis
        assertNotEquals(karachi, london)
    }

    @Test
    fun `scheduling many times at once never duplicates alarms`() {
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val threads = (1..5).map { Thread { PrayerAlarmScheduler.scheduleAll(ctx) } }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        PrayerAlarmScheduler.scheduleAll(ctx)
        val prayerAlarms = org.robolectric.Shadows.shadowOf(am).scheduledAlarms.filter {
            org.robolectric.Shadows.shadowOf(it.operation).savedIntent.component?.className ==
                com.example.notifications.PrayerAlarmReceiver::class.java.name
        }
        // Defaults: Fajr, Dhuhr, Asr, Maghrib, Isha on; Sunrise off
        assertEquals(5, prayerAlarms.size)
    }
}
