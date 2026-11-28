package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QazaStore
import com.example.data.local.QuranOfflineDataLoader
import com.example.data.preferences.AppSettingsManager
import com.example.notifications.AppNotificationChannels
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.PrayerAlarmReceiver
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.i18n.UiLang
import com.example.ui.i18n.hasRtlScript
import com.example.ui.screens.MAJOR_CITIES
import com.example.util.HijriDates
import com.example.widget.PrayerAyahWidget
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class EnglishInterfaceTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        QuranOfflineDataLoader.init(ctx)
        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_mobile_gps_location", false)
            .putInt("selected_city_index", MAJOR_CITIES.indexOfFirst { it.name == "Karachi" })
            .commit()
        AppSettingsManager(ctx).setUiLanguage("en")
    }

    @After
    fun tearDown() = AppSettingsManager(ctx).setUiLanguage("ur")

    @Test
    fun `language setting is saved and read outside Compose`() {
        assertTrue(UiLang.isEnglish(ctx))
        assertEquals("en", AppSettingsManager(ctx).settings.value.uiLanguage)
        AppSettingsManager(ctx).setUiLanguage("ur")
        assertFalse(UiLang.isEnglish(ctx))
        AppSettingsManager(ctx).setUiLanguage("something else")
        assertFalse(UiLang.isEnglish(ctx))
    }

    @Test
    fun `hijri date and qaza duration in English`() {
        val feb18 = HijriDates.epochDayOf(2026, 2, 18)
        assertEquals("1 Ramadan 1447 AH", HijriDates.format(HijriDates.fromEpochDay(feb18), english = true))
        assertTrue(HijriDates.format(HijriDates.fromEpochDay(feb18)).contains("رمضان"))
        assertFalse(HijriDates.formatToday(ctx).hasRtlScript())
        assertEquals("1 year 2 months", QazaStore.durationEn(365 + 65))
        assertEquals("1 month 15 days", QazaStore.durationEn(45))
        assertEquals("1 day", QazaStore.durationEn(1))
        HijriDates.IMPORTANT_DAYS.forEach { assertTrue(it.titleEn.isNotBlank() && it.noteEn.isNotBlank()) }
    }

    @Test
    fun `script detection decides the text direction`() {
        assertTrue("قضا نمازیں".hasRtlScript())
        assertTrue("📖 آج کی آیت".hasRtlScript())
        assertFalse("Qaza Tracker".hasRtlScript())
        assertFalse("✓ Kept".hasRtlScript())
    }

    @Test
    fun `prayer and daily ayah notifications are in English`() {
        shadowOf(ctx as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        AppNotificationChannels.createAll(ctx)
        val shadow = shadowOf(ctx.getSystemService(android.app.NotificationManager::class.java))

        PrayerAlarmReceiver.showPrayerNotification(ctx, "Maghrib")
        val prayer = shadow.activeNotifications.first { it.id == 3000 + PrayerAlarmScheduler.PRAYER_IDS.indexOf("Maghrib") }.notification
        assertEquals("🕌 It is time for Maghrib prayer", prayer.extras.getString(android.app.Notification.EXTRA_TITLE))
        assertTrue(prayer.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString().startsWith("Karachi"))

        DailyReminderScheduler.show(ctx, "ayah")
        val ayah = shadow.activeNotifications.first { it.id == 3101 }.notification
        val a = DailyReminderScheduler.todaysAyah()!!
        assertTrue(ayah.extras.getString(android.app.Notification.EXTRA_TITLE)!!.startsWith("📖 Ayah of the day"))
        assertEquals(a.english, ayah.extras.getCharSequence(android.app.Notification.EXTRA_TEXT).toString())
        assertFalse(a.english.hasRtlScript())
    }

    @Test
    fun `widget is in English`() {
        val shadow = shadowOf(AppWidgetManager.getInstance(ctx))
        val id = shadow.createWidget(PrayerAyahWidget::class.java, R.layout.widget_prayer_ayah)
        PrayerAyahWidget.updateAll(ctx)
        val view = shadow.getViewFor(id)
        assertTrue(view.findViewById<TextView>(R.id.widget_prayer).text.startsWith("🕌 Next: "))
        assertTrue(view.findViewById<TextView>(R.id.widget_date).text.contains("AH • Karachi"))
        assertTrue(view.findViewById<TextView>(R.id.widget_ayah_ref).text.startsWith("📖 Ayah of the day"))
        assertFalse(view.findViewById<TextView>(R.id.widget_ayah_text).text.toString().hasRtlScript())
    }
}
