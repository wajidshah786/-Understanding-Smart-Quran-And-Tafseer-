package com.example.util

import android.content.Context
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

/**
 * Feature #21: one Hijri date source for the whole app (Home, prayer screen, calendar, Ramadan mode).
 *
 * - Android 8+: the Umm al-Qura calendar built into Java (`HijrahDate`).
 * - Android 7: the standard arithmetic (tabular) Islamic calendar.
 * - The user can shift it by −2…+2 days, because the real date follows local moon sighting
 *   (in Pakistan it is often one day behind Saudi Arabia).
 *
 * Gregorian days are passed around as "epoch days" (days since 1970-01-01).
 */
object HijriDates {

    const val PREFS = "hijri_prefs"
    const val KEY_ADJUST = "hijri_adjust_days"

    data class HDate(val year: Int, val month: Int, val day: Int) : Comparable<HDate> {
        override fun compareTo(other: HDate): Int = ordinal().compareTo(other.ordinal())
        internal fun ordinal() = year * 400 + month * 32 + day
    }

    val MONTHS_UR = listOf(
        "محرم الحرام", "صفر المظفر", "ربیع الاول", "ربیع الثانی",
        "جمادی الاولیٰ", "جمادی الآخرہ", "رجب المرجب", "شعبان المعظم",
        "رمضان المبارک", "شوال المکرم", "ذوالقعدہ", "ذوالحجہ"
    )

    val MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi al-Awwal", "Rabi al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qadah", "Dhu al-Hijjah"
    )

    const val RAMADAN = 9

    /** Right-to-left mark (written as a code so it is visible in the source). */
    private val RLM = Char(0x200F)

    // ── user adjustment ─────────────────────────────────────────────────────────

    fun adjustment(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_ADJUST, 0).coerceIn(-2, 2)

    fun setAdjustment(context: Context, days: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_ADJUST, days.coerceIn(-2, 2)).apply()
    }

    // ── Gregorian epoch-day helpers (work on Android 7 too) ──────────────────────

    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    fun epochDayOf(year: Int, month: Int, day: Int): Long {
        val c = Calendar.getInstance(UTC).apply { clear(); set(year, month - 1, day) }
        return Math.floorDiv(c.timeInMillis, 86_400_000L)
    }

    /** (year, month 1-12, day) of an epoch day. */
    fun gregorianOf(epochDay: Long): Triple<Int, Int, Int> {
        val c = Calendar.getInstance(UTC).apply { timeInMillis = epochDay * 86_400_000L }
        return Triple(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** 1 = Sunday … 7 = Saturday. */
    fun dayOfWeek(epochDay: Long): Int = (Math.floorMod(epochDay + 4, 7L) + 1).toInt()

    /** Today's date on this phone's clock, as an epoch day. */
    fun todayEpochDay(now: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
        Math.floorDiv(now + zone.getOffset(now), 86_400_000L)

    // ── conversion ──────────────────────────────────────────────────────────────

    /** Hijri date of a Gregorian day, after shifting by [adjust] days. */
    fun fromEpochDay(epochDay: Long, adjust: Int = 0, useUmmAlQura: Boolean = Build.VERSION.SDK_INT >= 26): HDate {
        val d = epochDay + adjust
        if (useUmmAlQura && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                return ummAlQura(d)
            } catch (e: Exception) {
                // outside the Umm al-Qura table (1300–1600 AH) → arithmetic calendar
                SafeLog.ignored("HijriDates.ummAlQura", e)
            }
        }
        return tabular(d)
    }

    fun today(context: Context, now: Long = System.currentTimeMillis()): HDate =
        fromEpochDay(todayEpochDay(now), adjustment(context))

    /**
     * "18 جمادی الآخرہ 1448ھ" (digits kept Latin like the rest of the app). Starts with a
     * right-to-left mark: a line that begins with a number would otherwise be laid out left-to-right
     * and show the parts in the wrong order.
     */
    fun format(h: HDate, english: Boolean = false): String =
        if (english) "${h.day} ${MONTHS_EN[h.month - 1]} ${h.year} AH"
        else "${RLM}${h.day} ${MONTHS_UR[h.month - 1]} ${h.year}ھ"

    /** Today's date in the interface language (feature #31). */
    fun formatToday(context: Context): String =
        format(today(context), com.example.ui.i18n.UiLang.isEnglish(context))

    /**
     * Gregorian epoch day on which Hijri date [h] falls (with the same [adjust]), or null if that
     * Hijri day does not exist (e.g. the 30th of a 29-day month).
     */
    fun toEpochDay(h: HDate, adjust: Int = 0, useUmmAlQura: Boolean = Build.VERSION.SDK_INT >= 26): Long? {
        // Islamic epoch 16 July 622 = epoch day −492148; mean year 354.367 d, mean month 29.5306 d
        var guess = -492148L + ((h.year - 1) * 354.367 + (h.month - 1) * 29.5306 + (h.day - 1)).toLong()
        repeat(80) {
            val cur = fromEpochDay(guess, adjust, useUmmAlQura)
            val diff = h.ordinal() - cur.ordinal()
            when {
                diff == 0 -> return guess
                cur.year == h.year && cur.month == h.month -> {
                    val next = guess + (h.day - cur.day)
                    val n = fromEpochDay(next, adjust, useUmmAlQura)
                    return if (n == h) next else null
                }
                diff > 0 -> guess += 15
                else -> guess -= 15
            }
        }
        return null
    }

    /** Number of days (29 or 30) in a Hijri month. */
    fun monthLength(year: Int, month: Int, adjust: Int = 0, useUmmAlQura: Boolean = Build.VERSION.SDK_INT >= 26): Int {
        val first = toEpochDay(HDate(year, month, 1), adjust, useUmmAlQura) ?: return 30
        return if (fromEpochDay(first + 29, adjust, useUmmAlQura).day == 30) 30 else 29
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.O)
    private fun ummAlQura(epochDay: Long): HDate {
        val h = java.time.chrono.HijrahDate.from(java.time.LocalDate.ofEpochDay(epochDay))
        return HDate(
            h.get(java.time.temporal.ChronoField.YEAR),
            h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
            h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
        )
    }

    /** Arithmetic Islamic calendar (Kuwaiti algorithm), from the Julian day number. */
    internal fun tabular(epochDay: Long): HDate {
        val jd = epochDay + 2440588L
        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) + (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l3) / 709L).toInt()
        val day = (l3 - (709L * month) / 24L).toInt()
        val year = (30L * n + j - 30L).toInt()
        return HDate(year, month.coerceIn(1, 12), day.coerceIn(1, 30))
    }

    // ── important days ──────────────────────────────────────────────────────────

    data class IslamicDay(
        val month: Int,
        val day: Int,
        val titleUr: String,
        val noteUr: String,
        val titleEn: String = "",
        val noteEn: String = ""
    ) {
        fun title(english: Boolean) = if (english && titleEn.isNotEmpty()) titleEn else titleUr
        fun note(english: Boolean) = if (english && noteEn.isNotEmpty()) noteEn else noteUr
    }

    /** Widely observed dates. Exact days depend on moon sighting (see the adjustment setting). */
    val IMPORTANT_DAYS = listOf(
        IslamicDay(1, 1, "اسلامی نیا سال", "یکم محرم الحرام", "Islamic New Year", "1st of Muharram"),
        IslamicDay(1, 10, "یومِ عاشور", "۱۰ محرم — عاشوراء کا روزہ (ساتھ ۹ یا ۱۱ محرم کا بھی)", "Day of Ashura", "10 Muharram — fast of Ashura (with the 9th or 11th)"),
        IslamicDay(3, 12, "۱۲ ربیع الاول", "پاکستان میں عید میلاد النبی ﷺ کی سرکاری تعطیل", "12 Rabi al-Awwal", "Public holiday in Pakistan (Eid Milad-un-Nabi ﷺ)"),
        IslamicDay(7, 27, "۲۷ رجب", "عام طور پر شبِ معراج اس رات منائی جاتی ہے", "27 Rajab", "Commonly observed as the night of Mi'raj"),
        IslamicDay(8, 15, "۱۵ شعبان", "شبِ برات — ۱۴ اور ۱۵ شعبان کی درمیانی رات", "15 Sha'ban", "Shab-e-Barat — the night between 14 and 15 Sha'ban"),
        IslamicDay(9, 1, "آغازِ رمضان", "پہلا روزہ", "Ramadan begins", "First fast"),
        IslamicDay(9, 21, "آخری عشرہ", "طاق راتوں (۲۱، ۲۳، ۲۵، ۲۷، ۲۹) میں لیلۃ القدر تلاش کریں", "Last ten nights", "Seek Laylat al-Qadr in the odd nights (21, 23, 25, 27, 29)"),
        IslamicDay(9, 27, "۲۷ ویں شب", "رمضان کی طاق رات", "27th night", "An odd night of Ramadan"),
        IslamicDay(10, 1, "عید الفطر", "یکم شوال", "Eid al-Fitr", "1st of Shawwal"),
        IslamicDay(12, 1, "عشرہ ذوالحجہ", "سال کے افضل ترین دس دن", "First ten days of Dhu al-Hijjah", "The best ten days of the year"),
        IslamicDay(12, 8, "حج کا آغاز", "یوم الترویہ — حجاج منیٰ روانہ", "Hajj begins", "Day of Tarwiyah — pilgrims go to Mina"),
        IslamicDay(12, 9, "یومِ عرفہ", "حج کا رکنِ اعظم؛ غیر حاجیوں کے لیے روزہ", "Day of Arafah", "The main pillar of Hajj; a fast for those not on Hajj"),
        IslamicDay(12, 10, "عید الاضحیٰ", "۱۰ ذوالحجہ — قربانی", "Eid al-Adha", "10 Dhu al-Hijjah — sacrifice"),
    )

    fun eventsOn(h: HDate): List<IslamicDay> = IMPORTANT_DAYS.filter { it.month == h.month && it.day == h.day }

    /** 13, 14 and 15 of every month: the "white days" whose fasts are sunnah. */
    fun isAyyamulBeed(h: HDate): Boolean = h.day in 13..15

    data class Upcoming(val event: IslamicDay, val hijri: HDate, val epochDay: Long, val daysLeft: Long)

    /** The next [count] important days from [fromEpochDay] (today counts, with daysLeft = 0). */
    fun upcoming(
        fromEpochDay: Long,
        adjust: Int = 0,
        count: Int = 6,
        useUmmAlQura: Boolean = Build.VERSION.SDK_INT >= 26
    ): List<Upcoming> {
        val today = fromEpochDay(fromEpochDay, adjust, useUmmAlQura)
        val out = mutableListOf<Upcoming>()
        for (year in today.year..today.year + 1) {
            for (e in IMPORTANT_DAYS) {
                val h = HDate(year, e.month, e.day)
                if (h < today) continue
                val ed = toEpochDay(h, adjust, useUmmAlQura) ?: continue
                out += Upcoming(e, h, ed, ed - fromEpochDay)
            }
        }
        return out.sortedBy { it.epochDay }.take(count)
    }

    /** Days until 1 Ramadan (0 = Ramadan has started / is today), counted from [fromEpochDay]. */
    fun daysUntilRamadan(fromEpochDay: Long, adjust: Int = 0, useUmmAlQura: Boolean = Build.VERSION.SDK_INT >= 26): Long {
        val today = fromEpochDay(fromEpochDay, adjust, useUmmAlQura)
        if (today.month == RAMADAN) return 0
        val year = if (today.month < RAMADAN) today.year else today.year + 1
        val start = toEpochDay(HDate(year, RAMADAN, 1), adjust, useUmmAlQura) ?: return -1
        return start - fromEpochDay
    }
}
