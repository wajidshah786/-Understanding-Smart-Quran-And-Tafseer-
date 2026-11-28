package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.util.SafeLog

/** Fires at a prayer time: shows the notification, then schedules the next alarms. */
class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerId = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_ID) ?: return
        try {
            if (PrayerAlarmScheduler.isEnabled(context, prayerId)) {
                showPrayerNotification(context, prayerId)
            }
        } finally {
            // Always line up the next day's alarm, even if this one was not shown
            PrayerAlarmScheduler.scheduleAll(context)
        }
    }

    companion object {
        private val URDU_NAMES = mapOf(
            "Fajr" to "فجر", "Sunrise" to "طلوعِ آفتاب", "Dhuhr" to "ظہر",
            "Asr" to "عصر", "Maghrib" to "مغرب", "Isha" to "عشاء"
        )

        fun canPostNotifications(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        fun showPrayerNotification(context: Context, prayerId: String) {
            if (!canPostNotifications(context)) return
            val en = com.example.ui.i18n.UiLang.isEnglish(context)
            val name = URDU_NAMES[prayerId] ?: prayerId
            val activeCity = PrayerAlarmScheduler.activeCity(context)
            val city = if (en) activeCity.name else activeCity.nameUrdu
            val (title, body) = if (en) {
                if (prayerId == "Sunrise") {
                    "🌅 Sunrise" to "The sun is rising — praying now is disliked (makruh). ($city)"
                } else {
                    "🕌 It is time for $prayerId prayer" to "$city — حَیَّ عَلَی الصَّلَاة"
                }
            } else if (prayerId == "Sunrise") {
                "🌅 طلوعِ آفتاب" to "سورج طلوع ہو رہا ہے — اس وقت نماز مکروہ ہے۔ ($city)"
            } else {
                "🕌 نمازِ $name کا وقت ہو گیا" to "$city — حَیَّ عَلَی الصَّلَاة"
            }
            val open = PendingIntent.getActivity(
                context, 2000,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, AppNotificationChannels.PRAYER)
                .setSmallIcon(R.drawable.ic_stat_mosque)
                .setContentTitle(title)
                .setContentText(body)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(3000 + PrayerAlarmScheduler.PRAYER_IDS.indexOf(prayerId), n)
            } catch (e: SecurityException) {
                SafeLog.ignored("PrayerAlarmReceiver", e)
            }
        }
    }
}

/** Re-creates alarms after a reboot, an app update, or a change of clock / time zone. */
class PrayerRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESCHEDULE_ACTIONS) return
        PrayerAlarmScheduler.scheduleAll(context)
        DailyReminderScheduler.scheduleAll(context)
    }

    private companion object {
        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
