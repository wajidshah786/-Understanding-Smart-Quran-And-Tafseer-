package com.example

import com.example.util.HijriDates
import com.example.util.HijriDates.HDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class HijriDatesTest {

    private val feb18 = HijriDates.epochDayOf(2026, 2, 18)

    @Test
    fun `umm al-qura - 1 Ramadan 1447 is 18 Feb 2026`() {
        assertEquals(HDate(1447, 9, 1), HijriDates.fromEpochDay(feb18))
        assertEquals(feb18, HijriDates.toEpochDay(HDate(1447, 9, 1)))
    }

    @Test
    fun `adjustment shifts the date by whole days`() {
        // One day earlier is the last day of Sha'ban (29th or 30th)
        val before = HijriDates.fromEpochDay(feb18, adjust = -1)
        assertEquals(HijriDates.fromEpochDay(feb18 - 1), before)
        assertEquals(8, before.month)
        assertEquals(HDate(1447, 9, 2), HijriDates.fromEpochDay(feb18, adjust = 1))
        // With adjust −1, 1 Ramadan moves one Gregorian day later
        assertEquals(feb18 + 1, HijriDates.toEpochDay(HDate(1447, 9, 1), adjust = -1))
    }

    @Test
    fun `round trip for every day of two years, both calendars`() {
        for (useUq in listOf(true, false)) {
            for (d in HijriDates.epochDayOf(2025, 1, 1)..HijriDates.epochDayOf(2026, 12, 31)) {
                val h = HijriDates.fromEpochDay(d, useUmmAlQura = useUq)
                assertEquals("day $d uq=$useUq", d, HijriDates.toEpochDay(h, useUmmAlQura = useUq))
            }
        }
    }

    @Test
    fun `tabular calendar stays within a day or two of umm al-qura`() {
        val a = HijriDates.toEpochDay(HDate(1447, 9, 1), useUmmAlQura = false)!!
        assertTrue(kotlin.math.abs(a - feb18) <= 2)
    }

    @Test
    fun `month lengths are 29 or 30 and a missing 30th gives null`() {
        for (m in 1..12) {
            val len = HijriDates.monthLength(1447, m)
            assertTrue(len == 29 || len == 30)
            if (len == 29) assertNull(HijriDates.toEpochDay(HDate(1447, m, 30)))
        }
    }

    @Test
    fun `upcoming important days are sorted and from today on`() {
        val today = HijriDates.epochDayOf(2026, 11, 28)
        val list = HijriDates.upcoming(today, count = 8)
        assertEquals(8, list.size)
        assertTrue(list.zipWithNext().all { (a, b) -> a.epochDay <= b.epochDay })
        assertTrue(list.all { it.daysLeft >= 0 })
        // Next Ramadan (1448) starts in early February 2027
        val ramadan = list.first { it.event.month == 9 && it.event.day == 1 }
        assertEquals(1448, ramadan.hijri.year)
        assertEquals(ramadan.daysLeft, HijriDates.daysUntilRamadan(today))
        val (y, m, _) = HijriDates.gregorianOf(ramadan.epochDay)
        assertEquals(2027, y); assertEquals(2, m)
    }

    @Test
    fun `day of week`() {
        assertEquals(4, HijriDates.dayOfWeek(feb18)) // 18 Feb 2026 is a Wednesday
        assertEquals(5, HijriDates.dayOfWeek(0))     // 1 Jan 1970 was a Thursday
    }
}
