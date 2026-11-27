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

    data class DailyAyah(val surah: Int, val ayah: Int, val arabic: String, val urdu: String, val surahNameUrdu: String)

    /** Today's ayah with Arabic + Urdu from the bundled data, or null if it could not be read. */
    fun todaysAyah(now: Long = System.currentTimeMillis()): DailyAyah? = try {
        val (s, a) = todaysAyahRef(now)
        val ayah = QuranOfflineDataLoader.getAyahsForSurah(s).firstOrNull { it.ayahNumber == a }
        val surahName = com.example.data.dataset.SurahDataset.allSurahs.firstOrNull { it.number == s }?.nameArabic ?: ""
        ayah?.takeIf { it.textArabic.isNotBlank() }?.let {
            DailyAyah(s, a, it.textArabic, it.translationUrdu, surahName)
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
            val plan = listOf(
                Triple(KIND_AYAH, 4001, if (isDailyAyahEnabled(ctx)) nextDailyAyahTime(now) else null),
                Triple(KIND_AZKAR_MORNING, 4002, if (isAzkarEnabled(ctx)) azkarTime(ctx, "Fajr") else null),
                Triple(KIND_AZKAR_EVENING, 4003, if (isAzkarEnabled(ctx)) azkarTime(ctx, "Asr") else null)
            )
            for ((kind, code, at) in plan) {
                if (at == null) {
                    pi(ctx, kind, code, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it) }
                    continue
                }
                val p = pi(ctx, kind, code, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
                // Reminders do not need to be to-the-second, so no exact-alarm permission is used
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
            }
        } catch (e: Exception) {
            SafeLog.ignored("DailyReminderScheduler", e)
        }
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
        val builder = when (kind) {
            KIND_AYAH -> {
                val a = todaysAyah() ?: return
                NotificationCompat.Builder(context, AppNotificationChannels.DAILY_AYAH)
                    .setContentTitle("📖 آج کی آیت • ${a.surahNameUrdu} ${a.surah}:${a.ayah}")
                    .setContentText(a.urdu)
                    .setStyle(NotificationCompat.BigTextStyle().bigText("${a.arabic}\n\n${a.urdu}"))
            }
            KIND_AZKAR_MORNING -> NotificationCompat.Builder(context, AppNotificationChannels.AZKAR)
                .setContentTitle("🌄 صبح کے اذکار")
                .setContentText("آیت الکرسی، تین قل اور صبح کی دعائیں پڑھنے کا وقت")
            else -> NotificationCompat.Builder(context, AppNotificationChannels.AZKAR)
                .setContentTitle("🌇 شام کے اذکار")
                .setContentText("آیت الکرسی، تین قل اور شام کی دعائیں پڑھنے کا وقت")
        }
        val n = builder.setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val id = when (kind) { KIND_AYAH -> 3101; KIND_AZKAR_MORNING -> 3102; else -> 3103 }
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
