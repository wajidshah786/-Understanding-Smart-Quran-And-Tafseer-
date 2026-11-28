package com.example.ui.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Feature #31: interface language (اردو / English) for the app's own labels. The Quran,
 * its translations and tafsir are content and are not affected.
 *
 * In Compose: `tr("اردو", "English")`. Outside Compose (notifications, widget): [UiLang.isEnglish].
 */
val LocalEnglishUi = staticCompositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun tr(ur: String, en: String): String = if (LocalEnglishUi.current) en else ur

@Composable
@ReadOnlyComposable
fun isEnglishUi(): Boolean = LocalEnglishUi.current

/** Font for text that is Urdu in the Urdu interface and English in the English one. */
@Composable
@ReadOnlyComposable
fun urduFont(): androidx.compose.ui.text.font.FontFamily? =
    if (LocalEnglishUi.current) null else com.example.ui.theme.JameelNooriNastaleeqFontFamily

object UiLang {
    const val KEY = "ui_language"
    const val URDU = "ur"
    const val ENGLISH = "en"

    fun isEnglish(context: Context): Boolean =
        context.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).getString(KEY, URDU) == ENGLISH

    /** Plain (non-Compose) pick. */
    fun pick(context: Context, ur: String, en: String): String = if (isEnglish(context)) en else ur
}

/** True if the text contains Arabic-script letters (Urdu / Arabic) → lay it out right-to-left. */
fun String.hasRtlScript(): Boolean = any {
    val c = it.code
    c in 0x0600..0x06FF || c in 0x0750..0x077F || c in 0x08A0..0x08FF ||
        c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF
}
