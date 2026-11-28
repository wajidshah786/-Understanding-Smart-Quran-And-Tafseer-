package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.RamadanMode
import com.example.notifications.RamadanMode.Roza
import com.example.ui.screens.MAJOR_CITIES
import com.example.util.HijriDates
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class RamadanModeTest {
    private lateinit var ctx: Context
    private val pk: TimeZone = TimeZone.getTimeZone("GMT+05:00")
    private lateinit var oldTz: TimeZone

    private fun karachi(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
        Calendar.getInstance(pk).apply { clear(); set(y, m - 1, d, h, min) }.timeInMillis

    @Before
    fun setUp() {
        oldTz = TimeZone.getDefault()
        TimeZone.setDefault(pk)
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_mobile_gps_location", false)
            .putInt("selected_city_index", MAJOR_CITIES.indexOfFirst { it.name == "Karachi" })
            .commit()
        ctx.getSharedPreferences(RamadanMode.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences(HijriDates.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() = TimeZone.setDefault(oldTz)

    @Test
    fun `sehri ends 2 minutes before fajr and iftar is maghrib`() {
        val day = karachi(2026, 2, 20, 12)
        val t = RamadanMode.timesForDay(ctx, day)!!
        val prayers = PrayerAlarmScheduler.timesForDay(ctx, day).associateBy { it.prayerId }
        assertEquals(prayers.getValue("Fajr").atMillis - 2 * 60_000L, t.sehriEnd)
        assertEquals(prayers.getValue("Maghrib").atMillis, t.iftar)
        assertEquals(prayers.getValue("Maghrib").timeFormatted, t.iftarText)
        assertTrue(t.sehriText.endsWith("AM") && t.iftarText.endsWith("PM"))
    }

    @Test
    fun `in Ramadan the reminders are lined up for the next sehri and iftar`() {
        val noon = karachi(2026, 2, 20, 12) // 3 Ramadan 1447
        assertTrue(RamadanMode.isRamadanAt(ctx, noon))
        val iftar = RamadanMode.nextIftar(ctx, noon)!!
        assertEquals(RamadanMode.timesForDay(ctx, noon)!!.iftar, iftar)
        // Sehri of today has passed at noon → tomorrow's sehri, 30 minutes before it ends
        val sehri = RamadanMode.nextSehriReminder(ctx, noon)!!
        assertEquals(RamadanMode.timesForDay(ctx, noon + 86_400_000L)!!.sehriEnd - 30 * 60_000L, sehri)
        assertNull(RamadanMode.nextCheck(ctx, noon))
        val card = RamadanMode.cardState(ctx, noon)
        assertEquals(RamadanMode.CardMode.ACTIVE, card.mode)
        assertEquals(3, card.rozaNumber)
    }

    @Test
    fun `sehri minutes setting moves the reminder`() {
        val noon = karachi(2026, 2, 20, 12)
        RamadanMode.setSehriMinutes(ctx, 60)
        val sehri = RamadanMode.nextSehriReminder(ctx, noon)!!
        assertEquals(RamadanMode.timesForDay(ctx, noon + 86_400_000L)!!.sehriEnd - 60 * 60_000L, sehri)
    }

    @Test
    fun `outside Ramadan there is no sehri or iftar, only a check two days before it`() {
        val now = karachi(2026, 11, 28, 12)
        assertNull(RamadanMode.nextIftar(ctx, now))
        assertNull(RamadanMode.nextSehriReminder(ctx, now))
        val check = RamadanMode.nextCheck(ctx, now)
        assertNotNull(check)
        val start = HijriDates.toEpochDay(HijriDates.HDate(1448, 9, 1))!!
        assertEquals(start - 2, HijriDates.todayEpochDay(check!!))
        assertEquals(RamadanMode.CardMode.HIDDEN, RamadanMode.cardState(ctx, now).mode)
    }

    @Test
    fun `the last day of Ramadan has no iftar reminder for the next day (Eid)`() {
        val lastDay = HijriDates.toEpochDay(HijriDates.HDate(1447, 10, 1))!! - 1 // 29 or 30 Ramadan
        val afterIftar = lastDay * 86_400_000L - pk.rawOffset + 22 * 3_600_000L // 22:00 local
        assertNull(RamadanMode.nextIftar(ctx, afterIftar))
    }

    @Test
    fun `ten days before Ramadan the card shows a countdown`() {
        val start = HijriDates.toEpochDay(HijriDates.HDate(1448, 9, 1))!!
        val fiveBefore = (start - 5) * 86_400_000L - pk.rawOffset + 12 * 3_600_000L
        val card = RamadanMode.cardState(ctx, fiveBefore)
        assertEquals(RamadanMode.CardMode.UPCOMING, card.mode)
        assertEquals(5L, card.daysLeft)
        assertEquals(1448, card.hijriYear)
    }

    @Test
    fun `iftar and sehri notifications are posted only in Ramadan`() {
        org.robolectric.Shadows.shadowOf(ctx as android.app.Application)
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        com.example.notifications.AppNotificationChannels.createAll(ctx)
        val nm = ctx.getSystemService(android.app.NotificationManager::class.java)
        val shadow = org.robolectric.Shadows.shadowOf(nm)

        // Not Ramadan (the test clock is today's real date) → nothing is shown
        val realNowIsRamadan = RamadanMode.isRamadanAt(ctx, System.currentTimeMillis())
        com.example.notifications.DailyReminderScheduler.show(ctx, "ramadan_iftar")
        assertEquals(realNowIsRamadan, shadow.activeNotifications.any { it.id == 3105 })

        // Ramadan (debug switch) → iftar with the dua, sehri with the time
        ctx.getSharedPreferences(RamadanMode.PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(RamadanMode.KEY_FORCE_DEBUG, true).commit()
        com.example.notifications.DailyReminderScheduler.show(ctx, "ramadan_iftar")
        com.example.notifications.DailyReminderScheduler.show(ctx, "ramadan_sehri")
        val iftar = shadow.activeNotifications.first { it.id == 3105 }.notification
        val sehri = shadow.activeNotifications.first { it.id == 3104 }.notification
        assertEquals(com.example.notifications.AppNotificationChannels.RAMADAN, iftar.channelId)
        assertTrue(iftar.extras.getString(android.app.Notification.EXTRA_TITLE)!!.contains("افطار"))
        assertTrue(iftar.extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT).toString()
            .contains(RamadanMode.IFTAR_DUAS.first().arabic))
        assertTrue(sehri.extras.getString(android.app.Notification.EXTRA_TITLE)!!.contains("سحری"))
        // the "check" alarm never shows anything
        com.example.notifications.DailyReminderScheduler.show(ctx, "ramadan_check")
        assertEquals(2, shadow.activeNotifications.count { it.id == 3104 || it.id == 3105 })
    }

    @Test
    fun `roza record counts kept and missed, and missed adds up across years`() {
        RamadanMode.setRoza(ctx, 1447, 1, Roza.KEPT)
        RamadanMode.setRoza(ctx, 1447, 2, Roza.MISSED)
        RamadanMode.setRoza(ctx, 1447, 3, Roza.MISSED)
        RamadanMode.setRoza(ctx, 1448, 10, Roza.MISSED)
        assertEquals(1, RamadanMode.count(ctx, 1447, Roza.KEPT))
        assertEquals(2, RamadanMode.count(ctx, 1447, Roza.MISSED))
        assertEquals(3, RamadanMode.allMissed(ctx))
        RamadanMode.setRoza(ctx, 1447, 3, Roza.NONE)
        assertEquals(2, RamadanMode.allMissed(ctx))
    }
}
