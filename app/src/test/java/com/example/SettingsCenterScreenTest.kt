package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.core.app.ApplicationProvider
import com.example.audio.QuranAudioPlayer
import com.example.data.preferences.AppSettingsManager
import com.example.notifications.RamadanMode
import com.example.ui.components.SettingsCenterStrip
import com.example.ui.screens.SettingsCenterScreen
import com.example.ui.theme.QuranAppTheme
import com.example.util.HijriDates
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36], application = android.app.Application::class)
class SettingsCenterScreenTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        listOf("quran_app_settings", RamadanMode.PREFS, HijriDates.PREFS).forEach {
            ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun `settings center renders every section and its switches work`() {
        val settings = AppSettingsManager(ctx)
        val player = QuranAudioPlayer(ctx)
        val opened = mutableListOf<String>()
        compose.setContent {
            QuranAppTheme {
                SettingsCenterScreen(settings, player, startSection = null, onNavigateBack = {}, onOpenRoute = { opened += it })
            }
        }
        compose.onRoot().captureRoboImage(filePath = "src/test/screenshots/settings_center_top.png")

        // Audio: Arabic + Urdu switch
        assertFalse(player.playbackState.value.urduAfterArabic)
        compose.onNodeWithTag("sc_urdu_after").performClick()
        compose.waitForIdle()
        assertTrue(player.playbackState.value.urduAfterArabic)

        // Repeat 3x
        compose.onNodeWithTag("sc_repeat_3").performClick()
        compose.waitForIdle()
        assertEquals(3, player.playbackState.value.repeatMode)

        // Every section is there
        listOf("audio", "reminders", "ramadan", "calendar", "display", "widget", "tools").forEach { key ->
            compose.onNodeWithTag("settings_center").performScrollToNode(hasTestTag("section_$key"))
            compose.onNodeWithTag("section_$key").assertExists()
        }
        compose.onRoot().captureRoboImage(filePath = "src/test/screenshots/settings_center_bottom.png")

        // Hijri −1
        compose.onNodeWithTag("settings_center").performScrollToNode(hasTestTag("sc_hijri_-1"))
        compose.onNodeWithTag("sc_hijri_-1").performClick()
        compose.waitForIdle()
        assertEquals(-1, HijriDates.adjustment(ctx))

        // Ramadan sehri off
        compose.onNodeWithTag("settings_center").performScrollToNode(hasTestTag("sc_sehri"))
        compose.onNodeWithTag("sc_sehri").performClick()
        compose.waitForIdle()
        assertFalse(RamadanMode.isSehriReminderOn(ctx))

        // Text size and language
        compose.onNodeWithTag("settings_center").performScrollToNode(hasTestTag("sc_scale_1.25"))
        compose.onNodeWithTag("sc_scale_1.25").performClick()
        compose.waitForIdle()
        assertEquals(1.25f, settings.settings.value.textScale, 0.001f)

        // Tools open their screens
        compose.onNodeWithTag("settings_center").performScrollToNode(hasTestTag("sc_tool_qaza"))
        compose.onNodeWithTag("sc_tool_qaza").performClick()
        assertEquals(listOf("qaza"), opened)

        settings.setTextScale(1.0f)
    }

    @Test
    fun `opening from a drawer icon jumps to that section`() {
        compose.setContent {
            QuranAppTheme {
                SettingsCenterScreen(AppSettingsManager(ctx), QuranAudioPlayer(ctx), startSection = "widget", onNavigateBack = {}, onOpenRoute = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("sc_add_widget").assertExists()
        compose.onRoot().captureRoboImage(filePath = "src/test/screenshots/settings_center_widget.png")
    }

    @Test
    fun `drawer strip shows one icon per section`() {
        val opened = mutableListOf<String?>()
        compose.setContent { QuranAppTheme { SettingsCenterStrip(onOpen = { opened += it }) } }
        compose.onRoot().captureRoboImage(filePath = "src/test/screenshots/drawer_settings_strip.png")
        compose.onNodeWithTag("drawer_sc_ramadan").performClick()
        compose.onNodeWithTag("drawer_settings_center_open").performClick()
        assertEquals(listOf("ramadan", null), opened)
    }
}
