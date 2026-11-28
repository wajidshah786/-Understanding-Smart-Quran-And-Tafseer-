package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.PrayerAlarmScheduler
import com.example.util.HijriDates
import com.example.util.SafeLog

/**
 * Feature #28: home-screen widget — the next prayer with a live countdown, the Hijri date and
 * today's ayah (Urdu). Same prayer calculation as the prayer screen and the notifications.
 * It refreshes itself just after each prayer time (one alarm), every 30 min as a fallback,
 * and whenever the app re-schedules its reminders (settings change, boot, time change).
 */
class PrayerAyahWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) updateAll(context)
    }

    override fun onDisabled(context: Context) {
        // Last widget removed: no more refresh alarms
        refreshIntent(context, PendingIntent.FLAG_NO_CREATE)?.let {
            context.getSystemService(AlarmManager::class.java)?.cancel(it)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.qurantafseer.app.widget.REFRESH"

        private fun refreshIntent(context: Context, flags: Int): PendingIntent? = PendingIntent.getBroadcast(
            context, 7001,
            Intent(context, PrayerAyahWidget::class.java).setAction(ACTION_REFRESH),
            flags or PendingIntent.FLAG_IMMUTABLE
        )

        fun hasWidgets(context: Context): Boolean =
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, PrayerAyahWidget::class.java)).isNotEmpty()

        /** Redraws every placed widget and lines up the next refresh. Safe to call often. */
        fun updateAll(context: Context) {
            val ctx = context.applicationContext
            try {
                val manager = AppWidgetManager.getInstance(ctx)
                val ids = manager.getAppWidgetIds(ComponentName(ctx, PrayerAyahWidget::class.java))
                if (ids.isEmpty()) return
                val now = System.currentTimeMillis()
                val next = PrayerAlarmScheduler.upcoming(ctx, now)
                    .filter { it.prayerId != "Sunrise" }
                    .minByOrNull { it.atMillis }
                val views = buildViews(ctx, next, now)
                ids.forEach { manager.updateAppWidget(it, views) }
                if (next != null) scheduleRefresh(ctx, next.atMillis + 20_000L)
            } catch (e: Exception) {
                SafeLog.ignored("PrayerAyahWidget.updateAll", e)
            }
        }

        internal fun buildViews(ctx: Context, next: PrayerAlarmScheduler.Upcoming?, now: Long): RemoteViews {
            val en = com.example.ui.i18n.UiLang.isEnglish(ctx)
            // Urdu layout uses Jameel Noori Nastaleeq; English uses the normal font
            val v = RemoteViews(ctx.packageName, if (en) R.layout.widget_prayer_ayah_en else R.layout.widget_prayer_ayah)
            if (next != null) {
                v.setTextViewText(
                    R.id.widget_prayer,
                    if (en) "🕌 Next: ${next.prayerId} • ${next.timeFormatted}" else "🕌 اگلی نماز: ${next.nameUrdu} • ${next.timeFormatted}"
                )
                // Chronometer counts down to the prayer by itself (no updates every second needed)
                v.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + (next.atMillis - now), null, true)
                v.setChronometerCountDown(R.id.widget_countdown, true)
            } else {
                v.setTextViewText(R.id.widget_prayer, if (en) "🕌 Prayer times" else "🕌 نماز کے اوقات")
            }
            val activeCity = PrayerAlarmScheduler.activeCity(ctx)
            val city = if (en) activeCity.name else activeCity.nameUrdu
            v.setTextViewText(R.id.widget_date, "${HijriDates.formatToday(ctx)} • $city")

            val ayah = DailyReminderScheduler.todaysAyah(now)
            if (ayah != null) {
                v.setTextViewText(
                    R.id.widget_ayah_ref,
                    if (en) "📖 Ayah of the day • ${ayah.surahName(true)} ${ayah.surah}:${ayah.ayah}"
                    else "📖 آج کی آیت • ${ayah.surahNameUrdu} ${ayah.surah}:${ayah.ayah}"
                )
                v.setTextViewText(R.id.widget_ayah_text, ayah.translation(en))
            } else {
                v.setTextViewText(R.id.widget_ayah_ref, if (en) "📖 Ayah of the day" else "📖 آج کی آیت")
                v.setTextViewText(R.id.widget_ayah_text, "")
            }

            val open = PendingIntent.getActivity(
                ctx, 7002,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)
            return v
        }

        private fun scheduleRefresh(ctx: Context, at: Long) {
            val am = ctx.getSystemService(AlarmManager::class.java) ?: return
            val pi = refreshIntent(ctx, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            // Same PendingIntent every time → each call replaces the previous alarm
            if (PrayerAlarmScheduler.canUseExactAlarms(ctx)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        }
    }
}
