package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QazaStore
import com.example.notifications.PrayerAlarmScheduler
import com.example.notifications.RamadanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class QazaStoreTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        listOf(QazaStore.PREFS, RamadanMode.PREFS, PrayerAlarmScheduler.PREFS).forEach {
            ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun `prayed lowers the count, logs the day, never goes below zero`() {
        QazaStore.add(ctx, "fajr", 2)
        assertTrue(QazaStore.markPrayed(ctx, "fajr", today = 100))
        assertTrue(QazaStore.markPrayed(ctx, "fajr", today = 100))
        assertFalse(QazaStore.markPrayed(ctx, "fajr", today = 100))
        assertEquals(0, QazaStore.remaining(ctx, "fajr"))
        assertEquals(2, QazaStore.doneOn(ctx, 100))
        assertEquals(0, QazaStore.doneOn(ctx, 101))
        assertEquals(2, QazaStore.totalDone(ctx))
        QazaStore.add(ctx, "fajr", -5)
        assertEquals(0, QazaStore.remaining(ctx, "fajr"))
    }

    @Test
    fun `calculator adds a period to every prayer, and witr only for Hanafi`() {
        QazaStore.addPeriod(ctx, years = 1, months = 2, includeFasts = true)
        QazaStore.PRAYERS.forEach { assertEquals(it.id, 365 + 60, QazaStore.remaining(ctx, it.id)) }
        assertEquals(30, QazaStore.rozaRemaining(ctx))
        assertEquals(6 * 425, QazaStore.totalRemaining(ctx))

        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("is_hanafi_fiqh", false).commit()
        assertEquals(5, QazaStore.prayersFor(ctx).size)
        assertEquals(5 * 425, QazaStore.totalRemaining(ctx))
    }

    @Test
    fun `fasts combine the Ramadan record, hand-added ones and made-up ones`() {
        RamadanMode.setRoza(ctx, 1447, 5, RamadanMode.Roza.MISSED)
        RamadanMode.setRoza(ctx, 1447, 6, RamadanMode.Roza.MISSED)
        QazaStore.addRoza(ctx, 3)
        assertEquals(5, QazaStore.rozaRemaining(ctx))
        assertTrue(QazaStore.markRozaKept(ctx))
        assertEquals(4, QazaStore.rozaRemaining(ctx))
        // "−" removes only hand-added ones
        QazaStore.addRoza(ctx, -10)
        assertEquals(1, QazaStore.rozaRemaining(ctx)) // 2 from Ramadan − 1 made up
        QazaStore.resetAll(ctx)
        assertEquals(2, QazaStore.rozaRemaining(ctx)) // the Ramadan record is untouched
    }

    @Test
    fun `days to finish follows the largest count and the daily target`() {
        QazaStore.add(ctx, "fajr", 100)
        QazaStore.add(ctx, "isha", 30)
        assertEquals(100, QazaStore.daysToFinish(ctx, perDay = 1))
        assertEquals(34, QazaStore.daysToFinish(ctx, perDay = 3))
        QazaStore.setDailyTarget(ctx, 2)
        assertEquals(50, QazaStore.daysToFinish(ctx))
        assertEquals("1 سال 2 ماہ", QazaStore.durationUr(365 + 65))
        assertEquals("1 ماہ 15 دن", QazaStore.durationUr(45))
        assertEquals("0 دن", QazaStore.durationUr(0))
    }
}
