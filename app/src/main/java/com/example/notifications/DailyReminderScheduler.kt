package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.QuranOfflineDataLoader
import com.example.util.SafeLog
import java.util.Calendar

/**
 * Feature #2 "آج کی آیت" (daily at 08:00) and feature #3 morning / evening azkar
 * (Fajr + 30 min, Asr + 30 min — from the same prayer calculation as the prayer screen).
 * The ayah text always comes from the app's own verified Quran data, never written by hand.
 */
object DailyReminderScheduler {
    const val PREFS = "daily_reminder_prefs"
    const val KEY_DAILY_AYAH = "daily_ayah_enabled"
    const val KEY_AZKAR = "azkar_enabled"
    private const val EXTRA_KIND = "kind"
    private const val KIND_AYAH = "ayah"
    private const val KIND_AZKAR_MORNING = "azkar_morning"
    private const val KIND_AZKAR_EVENING = "azkar_evening"
    private const val KIND_SEHRI = "ramadan_sehri"
    private const val KIND_IFTAR = "ramadan_iftar"
    private const val KIND_RAMADAN_CHECK = "ramadan_check"
    private const val DAILY_AYAH_HOUR = 8

    /** Well-known, self-contained ayat (surah to ayah). Text is read from the app's Quran data. */
    val DAILY_AYAT: List<Pair<Int, Int>> = listOf(
        2 to 152, 2 to 153, 2 to 186, 2 to 286, 3 to 139, 3 to 173, 3 to 190, 7 to 56,
        8 to 46, 9 to 51, 13 to 28, 14 to 7, 16 to 97, 17 to 23, 17 to 80, 20 to 114,
        21 to 87, 23 to 1, 25 to 63, 29 to 45, 29 to 69, 33 to 41, 39 to 53, 40 to 60,
        42 to 43, 49 to 10, 49 to 13, 50 to 16, 51 to 56, 55 to 13, 57 to 4, 59 to 18,
        64 to 11, 65 to 2, 65 to 3, 67 to 2, 93 to 5, 94 to 5, 94 to 6, 103 to 3
    )

    fun isDailyAyahEnabled(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DAILY_AYAH, true)

    fun isAzkarEnabled(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_AZKAR, false)

    fun setDailyAyahEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DAILY_AYAH, on).apply()
        scheduleAll(context)
    }

    fun setAzkarEnabled(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_AZKAR, on).apply()
        scheduleAll(context)
    }

    /** Today's ayah reference: the same for the whole day, a different one each day. */
    fun todaysAyahRef(now: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val dayIndex = cal.get(Calendar.YEAR) * 366 + cal.get(Calendar.DAY_OF_YEAR)
        return DAILY_AYAT[dayIndex % DAILY_AYAT.size]
    }

    data class DailyAyah(
        val surah: Int,
        val ayah: Int,
        val arabic: String,
        val urdu: String,
        val surahNameUrdu: String,
        val english: String = "",
        val surahNameEn: String = ""
    ) {
        /** Translation in the interface language (feature #31); Urdu when there is no English. */
        fun translation(englishUi: Boolean) = if (englishUi && english.isNotBlank()) english else urdu
        fun surahName(englishUi: Boolean) = if (englishUi && surahNameEn.isNotBlank()) surahNameEn else surahNameUrdu
    }

    /** Today's ayah with Arabic + Urdu from the bundled data, or null if it could not be read. */
    fun todaysAyah(now: Long = System.currentTimeMillis()): DailyAyah? = try {
        val (s, a) = todaysAyahRef(now)
        val ayah = QuranOfflineDataLoader.getAyahsForSurah(s).firstOrNull { it.ayahNumber == a }
        val surahInfo = com.example.data.dataset.SurahDataset.allSurahs.firstOrNull { it.number == s }
        val surahName = surahInfo?.nameArabic ?: ""
        ayah?.takeIf { it.textArabic.isNotBlank() }?.let {
            DailyAyah(s, a, it.textArabic, it.translationUrdu, surahName, it.translation, surahInfo?.nameEnglish ?: "")
        }
    } catch (e: Exception) {
        SafeLog.ignored("DailyReminderScheduler.todaysAyah", e)
        null
    }

    private fun pi(context: Context, kind: String, code: Int, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, DailyReminderReceiver::class.java).putExtra(EXTRA_KIND, kind),
            flags or PendingIntent.FLAG_IMMUTABLE
        )

    private fun nextDailyAyahTime(now: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, DAILY_AYAH_HOUR); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now + 30_000L) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /** Synchronized + stable PendingIntents: overlapping calls replace, never duplicate, alarms. */
    @Synchronized
    fun scheduleAll(context: Context) {
        val ctx = context.applicationContext
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        try {
            // Ramadan (feature #20): sehri / iftar only on Ramadan days; otherwise one quiet check
            // shortly before Ramadan so they get lined up even if the app is not opened.
            val sehri = if (RamadanMode.isSehriReminderOn(ctx)) RamadanMode.nextSehriReminder(ctx, now) else null
            val iftar = if (RamadanMode.isIftarReminderOn(ctx)) RamadanMode.nextIftar(ctx, now) else null
            val wantsRamadan = RamadanMode.isSehriReminderOn(ctx) || RamadanMode.isIftarReminderOn(ctx)
            val check = if (wantsRamadan && sehri == null && iftar == null) RamadanMode.nextCheck(ctx, now) else null

            data class Plan(val kind: String, val code: Int, val at: Long?, val exact: Boolean = false)
            val plan = listOf(
                Plan(KIND_AYAH, 4001, if (isDailyAyahEnabled(ctx)) nextDailyAyahTime(now) else null),
                Plan(KIND_AZKAR_MORNING, 4002, if (isAzkarEnabled(ctx)) azkarTime(ctx, "Fajr") else null),
                Plan(KIND_AZKAR_EVENING, 4003, if (isAzkarEnabled(ctx)) azkarTime(ctx, "Asr") else null),
                // Sehri and iftar must be on the minute, so they use exact alarms when allowed
                Plan(KIND_SEHRI, 4004, sehri, exact = true),
                Plan(KIND_IFTAR, 4005, iftar, exact = true),
                Plan(KIND_RAMADAN_CHECK, 4006, check)
            )
            for ((kind, code, at, exact) in plan) {
                if (at == null) {
                    pi(ctx, kind, code, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
                    continue
                }
                val p = pi(ctx, kind, code, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
                if (exact && PrayerAlarmScheduler.canUseExactAlarms(ctx)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                } else {
                    // Other reminders do not need to be to-the-second
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
                }
            }
        } catch (e: Exception) {
            SafeLog.ignored("DailyReminderScheduler", e)
        }
        // The home-screen widget shows the same prayer times / ayah: redraw it too (feature #28)
        com.example.widget.PrayerAyahWidget.updateAll(ctx)
    }

    /** 30 minutes after the next Fajr / Asr. */
    private fun azkarTime(context: Context, prayerId: String): Long? =
        PrayerAlarmScheduler.upcoming(context).firstOrNull { it.prayerId == prayerId }?.atMillis?.plus(30 * 60_000L)

    internal fun show(context: Context, kind: String) {
        if (!PrayerAlarmReceiver.canPostNotifications(context)) return
        val open = PendingIntent.getActivity(
            context, 2001,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val now = System.currentTimeMillis()
        val en = com.example.ui.i18n.UiLang.isEnglish(context)
        val nl = Char(10).toString() // line break
        val builder = when (kind) {
            KIND_RAMADAN_CHECK -> return // only re-schedules (done by the receiver)
            KIND_SEHRI -> {
                if (!RamadanMode.isRamadanAt(context, now)) return
                val t = RamadanMode.timesForDay(context, now) ?: return
                val left = ((t.sehriEnd - now) / 60_000L).coerceAtLeast(0)
                val h = RamadanMode.SEHRI_HADITH
                NotificationCompat.Builder(context, AppNotificationChannels.RAMADAN)
                    .setContentTitle(if (en) "🌙 Sehri — ends in $left min" else "🌙 سحری — ختم ہونے میں $left منٹ")
                    .setContentText(if (en) "Sehri ends at ${t.sehriText}" else "ختمِ سحری: ${t.sehriText}")
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText(if (en) "Sehri ends at ${t.sehriText} ($left min left)$nl$nl${h.arabic}$nl${h.english} — ${h.refEn}" else "ختمِ سحری: ${t.sehriText} ($left منٹ باقی)\n\n${h.arabic}\n${h.urdu} — ${h.ref}")
                    )
            }
            KIND_IFTAR -> {
                if (!RamadanMode.isRamadanAt(context, now)) return
                val roza = RamadanMode.cardState(context, now).rozaNumber
                val d = RamadanMode.IFTAR_DUAS.first()
                NotificationCompat.Builder(context, AppNotificationChannels.RAMADAN)
                    .setContentTitle(
                        if (en) "🌇 It is time for iftar" + (if (roza > 0) " • fast $roza" else "")
                        else "🌇 افطار کا وقت ہو گیا" + if (roza > 0) " • روزہ $roza" else ""
                    )
                    .setContentText(d.arabic)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(if (en) "${d.arabic}$nl${d.english}$nl— ${d.refEn}" else "${d.arabic}\n${d.urdu}\n— ${d.ref}"))
            }
            KIND_AYAH -> {
                val a = todaysAyah() ?: return
                NotificationCompat.Builder(context, AppNotificationChannels.DAILY_AYAH)
                    .setContentTitle(
                        if (en) "📖 Ayah of the day • ${a.surahName(true)} ${a.surah}:${a.ayah}"
                        else "📖 آج کی آیت • ${a.surahNameUrdu} ${a.surah}:${a.ayah}"
                    )
                    .setContentText(a.translation(en))
                    .setStyle(NotificationCompat.BigTextStyle().bigText(if (en) "${a.arabic}$nl$nl${a.translation(true)}" else "${a.arabic}\n\n${a.urdu}"))
            }
            KIND_AZKAR_MORNING -> NotificationCompat.Builder(context, AppNotificationChannels.AZKAR)
                .setContentTitle(if (en) "🌄 Morning adhkar" else "🌄 صبح کے اذکار")
                .setContentText(if (en) "Time for Ayat al-Kursi, the three Quls and the morning duas" else "آیت الکرسی، تین قل اور صبح کی دعائیں پڑھنے کا وقت")
            else -> NotificationCompat.Builder(context, AppNotificationChannels.AZKAR)
                .setContentTitle(if (en) "🌇 Evening adhkar" else "🌇 شام کے اذکار")
                .setContentText(if (en) "Time for Ayat al-Kursi, the three Quls and the evening duas" else "آیت الکرسی، تین قل اور شام کی دعائیں پڑھنے کا وقت")
        }
        val n = builder.setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val id = when (kind) {
            KIND_AYAH -> 3101; KIND_AZKAR_MORNING -> 3102; KIND_SEHRI -> 3104; KIND_IFTAR -> 3105; else -> 3103
        }
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (e: SecurityException) {
            SafeLog.ignored("DailyReminderScheduler.show", e)
        }
    }

    internal fun kindOf(intent: Intent) = intent.getStringExtra(EXTRA_KIND)
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        try {
            DailyReminderScheduler.kindOf(intent)?.let { DailyReminderScheduler.show(context, it) }
        } finally {
            DailyReminderScheduler.scheduleAll(context) // line up tomorrow's reminder
        }
    }
}
