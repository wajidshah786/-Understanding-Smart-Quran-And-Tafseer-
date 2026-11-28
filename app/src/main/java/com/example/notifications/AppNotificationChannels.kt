package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** Notification channels (Android 8+). Users can turn each one off separately in system settings. */
object AppNotificationChannels {
    const val PRAYER = "prayer_times"
    const val DAILY_AYAH = "daily_ayah"
    const val AZKAR = "azkar_reminders"
    const val RAMADAN = "ramadan_sehri_iftar"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(PRAYER, "نماز کے اوقات • Prayer times", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "ہر نماز کا وقت ہونے پر اطلاع"
                enableVibration(true)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(DAILY_AYAH, "آج کی آیت • Daily ayah", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "روزانہ صبح ایک آیت اور اس کا ترجمہ"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(AZKAR, "صبح و شام کے اذکار • Azkar", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "صبح اور شام کے اذکار کی یاد دہانی"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(RAMADAN, "رمضان: سحری و افطار • Ramadan", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "رمضان میں سحری ختم ہونے سے پہلے یاد دہانی اور افطار کے وقت اطلاع"
                enableVibration(true)
            }
        )
    }
}
