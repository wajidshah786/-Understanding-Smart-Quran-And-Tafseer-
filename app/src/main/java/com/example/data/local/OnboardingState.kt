package com.example.data.local

import android.content.Context

/**
 * Feature #27: the first-launch setup is shown once, only on a fresh install. People updating
 * from an older version already set the app up, so they never see it.
 */
object OnboardingState {
    private const val PREFS = "onboarding_prefs"
    private const val KEY_DONE = "onboarding_done_v1"

    /** Call before anything else touches the app settings (Application.onCreate). */
    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.contains(KEY_DONE)) return
        // Written the first time the settings are loaded, so it exists only for existing users
        val existingUser = context.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)
            .contains("default_uthmani_v3_applied")
        p.edit().putBoolean(KEY_DONE, existingUser).apply()
    }

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, true)

    /** "Run first-time setup again" from the settings center. */
    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, false).apply()
    }

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
    }
}
