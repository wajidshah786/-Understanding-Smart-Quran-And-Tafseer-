package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuranOfflineDataLoader
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.screens.MAJOR_CITIES
import com.example.widget.PrayerAyahWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class PrayerAyahWidgetTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        QuranOfflineDataLoader.init(ctx)
        ctx.getSharedPreferences(PrayerAlarmScheduler.PREFS, Context.MODE_PRIVATE).edit().clear()
            .putBoolean("use_mobile_gps_location", false)
            .putInt("selected_city_index", MAJOR_CITIES.indexOfFirst { it.name == "Karachi" })
            .commit()
    }

    @Test
    fun `widget shows the next prayer, the city and today's ayah`() {
        val shadow = shadowOf(AppWidgetManager.getInstance(ctx))
        val id = shadow.createWidget(PrayerAyahWidget::class.java, R.layout.widget_prayer_ayah)
        assertTrue(PrayerAyahWidget.hasWidgets(ctx))

        PrayerAyahWidget.updateAll(ctx)
        val view = shadow.getViewFor(id)
        val now = System.currentTimeMillis()
        val next = PrayerAlarmScheduler.upcoming(ctx, now).filter { it.prayerId != "Sunrise" }.minByOrNull { it.atMillis }!!

        val prayer = view.findViewById<TextView>(R.id.widget_prayer).text.toString()
        assertTrue(prayer, prayer.contains(next.nameUrdu) && prayer.contains(next.timeFormatted))
        assertTrue(view.findViewById<TextView>(R.id.widget_date).text.toString().contains("کراچی"))

        val ayah = DailyReminderScheduler.todaysAyah(now)!!
        assertEquals(ayah.urdu, view.findViewById<TextView>(R.id.widget_ayah_text).text.toString())
        assertTrue(view.findViewById<TextView>(R.id.widget_ayah_ref).text.toString().contains("${ayah.surah}:${ayah.ayah}"))

        // A refresh is lined up just after that prayer
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val refresh = shadowOf(am).scheduledAlarms.filter {
            shadowOf(it.operation).savedIntent.action == PrayerAyahWidget.ACTION_REFRESH
        }
        assertEquals(1, refresh.size)
        assertEquals(next.atMillis + 20_000L, refresh.single().triggerAtTime)
    }

    @Test
    fun `no widget placed means nothing is drawn or scheduled`() {
        PrayerAyahWidget.updateAll(ctx)
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        assertTrue(shadowOf(am).scheduledAlarms.none {
            shadowOf(it.operation).savedIntent.action == PrayerAyahWidget.ACTION_REFRESH
        })
    }
}
