package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerAlarmScheduler

/**
 * Reminder settings shown on the prayer screen: notification permission, exact-time permission,
 * daily ayah and morning/evening azkar switches, and a test notification.
 */
@Composable
fun ReminderSettingsCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val en = com.example.ui.i18n.isEnglishUi()
    var canNotify by remember { mutableStateOf(PrayerAlarmReceiver.canPostNotifications(context)) }
    var exactOk by remember { mutableStateOf(PrayerAlarmScheduler.canUseExactAlarms(context)) }
    var dailyAyah by remember { mutableStateOf(DailyReminderScheduler.isDailyAyahEnabled(context)) }
    var azkar by remember { mutableStateOf(DailyReminderScheduler.isAzkarEnabled(context)) }

    // Re-check permissions when the user comes back from system settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canNotify = PrayerAlarmReceiver.canPostNotifications(context)
                val nowExact = PrayerAlarmScheduler.canUseExactAlarms(context)
                if (nowExact != exactOk) {
                    exactOk = nowExact
                    PrayerAlarmScheduler.scheduleAll(context) // switch inexact -> exact
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        canNotify = granted
        if (!granted) Toast.makeText(context, if (en) "Notification permission was not given" else "اطلاعات کی اجازت نہیں ملی", Toast.LENGTH_SHORT).show()
    }

    val green = Color(0xFF064E3B)
    val gold = Color(0xFFD4AF37)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF0FDF4),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth().testTag("reminder_settings_card")
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                com.example.ui.i18n.tr("🔔 یاد دہانیاں (نماز، آج کی آیت، اذکار)", "🔔 Reminders (prayers, ayah of the day, adhkar)"),
                fontWeight = FontWeight.Bold, fontSize = 15.sp, color = green,
                textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth(),
                fontFamily = com.example.ui.i18n.urduFont()
            )

            if (!canNotify) {
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("allow_notifications_button")
                ) { Text(com.example.ui.i18n.tr("⚠️ اطلاعات بند ہیں — اجازت دیں", "⚠️ Notifications are off — allow them"), color = Color(0xFFB45309), fontWeight = FontWeight.Bold, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
            }

            if (!exactOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) {
                            com.example.util.SafeLog.ignored("ReminderSettingsCard", e)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("allow_exact_alarm_button")
                ) {
                    Text(
                        com.example.ui.i18n.tr("⏰ نماز کی اطلاع بالکل وقت پر چاہیے؟ اجازت دیں", "⏰ Want prayer alerts on the exact minute? Allow it"),
                        color = green, fontSize = 13.sp, textAlign = TextAlign.Center,
                        fontFamily = com.example.ui.i18n.urduFont()
                    )
                }
            }

            ReminderSwitchRow(com.example.ui.i18n.tr("📖 آج کی آیت (روزانہ صبح 8 بجے)", "📖 Ayah of the day (every day at 8 am)"), dailyAyah, "daily_ayah_switch") {
                dailyAyah = it
                DailyReminderScheduler.setDailyAyahEnabled(context, it)
                if (it && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            ReminderSwitchRow(com.example.ui.i18n.tr("🌄🌇 صبح و شام کے اذکار (فجر و عصر کے 30 منٹ بعد)", "🌄🌇 Morning & evening adhkar (30 min after Fajr and Asr)"), azkar, "azkar_switch") {
                azkar = it
                DailyReminderScheduler.setAzkarEnabled(context, it)
                if (it && !canNotify && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            OutlinedButton(
                onClick = {
                    if (!PrayerAlarmReceiver.canPostNotifications(context)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        val next = PrayerAlarmScheduler.upcoming(context)
                            .filter { it.prayerId != "Sunrise" }
                            .minByOrNull { it.atMillis }
                        PrayerAlarmReceiver.showPrayerNotification(context, next?.prayerId ?: "Fajr")
                        Toast.makeText(
                            context,
                            if (en) next?.let { "Test notification sent • next prayer ${it.prayerId}: ${it.timeFormatted}" } ?: "Test notification sent"
                            else next?.let { "آزمائشی اطلاع بھیج دی • اگلی نماز ${it.nameUrdu}: ${it.timeFormatted}" }
                                ?: "آزمائشی اطلاع بھیج دی",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("test_notification_button")
            ) { Text(com.example.ui.i18n.tr("🔔 آزمائشی اطلاع بھیجیں", "🔔 Send a test notification"), color = green, fontFamily = com.example.ui.theme.JameelNooriNastaleeqFontFamily) }
        }
    }
}

@Composable
private fun ReminderSwitchRow(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
        Text(
            label, fontSize = 13.sp, color = Color(0xFF064E3B), textAlign = TextAlign.Right,
            modifier = Modifier.weight(1f).padding(start = 8.dp)
        )
    }
}
