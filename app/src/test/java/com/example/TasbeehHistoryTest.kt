package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TasbeehHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class TasbeehHistoryTest {
    private lateinit var ctx: Context
    private val today = 20_000L

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.getSharedPreferences(TasbeehHistory.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun tap(key: String, times: Int, day: Long) = repeat(times) { TasbeehHistory.record(ctx, key, 1, day) }

    @Test
    fun `counts per day and per dhikr, undo never goes below zero`() {
        tap("SubhanAllah", 33, today)
        tap("Alhamdulillah", 10, today)
        TasbeehHistory.record(ctx, "Alhamdulillah", -1, today)
        assertEquals(42, TasbeehHistory.countOn(ctx, today))
        assertEquals(listOf("SubhanAllah" to 33, "Alhamdulillah" to 9), TasbeehHistory.perDhikr(ctx))
        repeat(50) { TasbeehHistory.record(ctx, "Alhamdulillah", -1, today) }
        assertEquals(0, TasbeehHistory.perDhikr(ctx).firstOrNull { it.first == "Alhamdulillah" }?.second ?: 0)
        assertEquals(0, TasbeehHistory.countOn(ctx, today - 1))
    }

    @Test
    fun `last days are oldest first and end today`() {
        tap("SubhanAllah", 5, today - 2)
        tap("SubhanAllah", 7, today)
        val week = TasbeehHistory.lastDays(ctx, 7, today)
        assertEquals(7, week.size)
        assertEquals(today - 6, week.first().first)
        assertEquals(today to 7, week.last())
        assertEquals(5, week[4].second)
        assertEquals(12, week.sumOf { it.second })
    }

    @Test
    fun `streak counts days in a row, and still counts when today is empty yet`() {
        assertEquals(0, TasbeehHistory.streak(ctx, today))
        tap("SubhanAllah", 1, today - 3)
        tap("SubhanAllah", 1, today - 2)
        tap("SubhanAllah", 1, today - 1)
        assertEquals(3, TasbeehHistory.streak(ctx, today))   // nothing today yet
        tap("SubhanAllah", 1, today)
        assertEquals(4, TasbeehHistory.streak(ctx, today))
        tap("SubhanAllah", 1, today - 5)                     // a gap at today-4
        assertEquals(4, TasbeehHistory.streak(ctx, today))
    }

    @Test
    fun `best day and pruning of very old days`() {
        assertNull(TasbeehHistory.bestDay(ctx))
        tap("SubhanAllah", 30, today - 500)                  // very old, and the biggest day
        assertEquals(30, TasbeehHistory.countOn(ctx, today - 500))
        assertEquals(today - 500 to 30, TasbeehHistory.bestDay(ctx))
        tap("SubhanAllah", 9, today - 1)                     // first record on a new day prunes > 400 days old
        tap("SubhanAllah", 2, today)
        assertEquals(0, TasbeehHistory.countOn(ctx, today - 500))
        assertEquals(today - 1 to 9, TasbeehHistory.bestDay(ctx))
    }
}
