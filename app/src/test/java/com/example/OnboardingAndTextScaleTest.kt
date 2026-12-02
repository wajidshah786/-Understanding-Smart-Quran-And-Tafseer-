package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.OnboardingState
import com.example.data.preferences.AppSettingsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class OnboardingAndTextScaleTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        listOf("onboarding_prefs", "quran_app_settings").forEach {
            ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun `fresh install sees onboarding once`() {
        OnboardingState.init(ctx)
        assertFalse(OnboardingState.isDone(ctx))
        OnboardingState.markDone(ctx)
        OnboardingState.init(ctx) // later launches change nothing
        assertTrue(OnboardingState.isDone(ctx))
    }

    @Test
    fun `people updating from an older version never see it`() {
        ctx.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).edit()
            .putBoolean("default_uthmani_v3_applied", true).commit()
        OnboardingState.init(ctx)
        assertTrue(OnboardingState.isDone(ctx))
    }

    @Test
    fun `text scale is saved and kept within limits`() {
        val m = AppSettingsManager(ctx)
        assertEquals(1.0f, m.settings.value.textScale, 0.001f)
        m.setTextScale(1.25f)
        assertEquals(1.25f, m.settings.value.textScale, 0.001f)
        assertEquals(1.25f, ctx.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).getFloat("text_scale", 0f), 0.001f)
        m.setTextScale(3f)
        assertEquals(1.3f, m.settings.value.textScale, 0.001f)
        m.setTextScale(1.0f)
    }

    @Test
    fun `skipping onboarding gives the Urdu Kanzul Iman translation, a saved Brahui choice stays`() {
        val m = AppSettingsManager(ctx)
        assertEquals("Kanzul Iman", m.settings.value.urduTranslator)
        assertEquals("Kanzul Iman", AppSettingsManager.getCurrentUrduTranslator())
        m.setUrduTranslator("Dinpuri")
        assertEquals("Dinpuri", AppSettingsManager(ctx).settings.value.urduTranslator)
        m.setUrduTranslator("Kanzul Iman")
    }
}
