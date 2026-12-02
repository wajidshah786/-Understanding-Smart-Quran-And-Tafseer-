package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val language: String = "English",
    val showArabic: Boolean = true,
    val showTranslation: Boolean = true,
    val wordByWord: Boolean = true,
    val translation: String = "Urdu - Kanzul Iman (Ala Hazrat Imam Ahmad Raza)",
    val translationLanguage: String = "Both",
    // Default Urdu (same as the first choice in onboarding); Brahui (Dinpuri) is one tap away
    val urduTranslator: String = "Kanzul Iman",
    val tafsir: String = "Tafsir Zia-ul-Quran (Pir Karam Shah)",
    val tafsirLanguage: String = "Both",
    val wordByWordLanguage: String = "Urdu",
    val mushafType: String = "Madinah Uthmani (King Fahd Complex)",
    val autoNightMode: Boolean = false,
    val selectedTheme: String = "Green",
    val reciterId: String = "ar.alafasy",
    val repeatMode: Int = 1,
    val autoAdvance: Boolean = true,
    val tajweedColors: Boolean = false,
    val hifzMode: Boolean = false,
    val arabicFontSize: Int = 26,
    val mushafPaperId: String = "royal_cream",
    val irabSpacingMode: String = "spacious",
    val arabicBoldMode: Boolean = false,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash",
    val navBarStyle: String = "LiquidGlass",
    val navBarPalette: String = "EmeraldCrystal",
    /** Feature #30: whole-app text size (1.0 normal, 1.12 large, 1.25 extra large). */
    val textScale: Float = 1.0f,
    /** Feature #31: "ur" or "en" — language of the app's own labels (not of the Quran text). */
    val uiLanguage: String = "ur"
)

class AppSettingsManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)

    init {
        ensureInitialized(prefs)
    }

    val settings: StateFlow<AppSettings> = getOrCreateFlow(prefs).asStateFlow()

    companion object {
        @Volatile
        private var sharedFlow: MutableStateFlow<AppSettings>? = null

        @Volatile
        private var prefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

        fun getCurrentSettings(): AppSettings {
            return sharedFlow?.value ?: AppSettings()
        }

        /**
         * Always returns the SAME StateFlow instance. This matters for Compose: `collectAsState()` restarts
         * its collector whenever it receives a different flow object, and `asStateFlow()` creates a new
         * wrapper on every call — so every ayah card was restarting collection on every recomposition.
         */
        fun getSharedFlow(context: Context): StateFlow<AppSettings> {
            sharedFlow?.let { return it }
            val prefs = context.applicationContext.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE)
            return getOrCreateFlow(prefs)
        }

        fun getCurrentUrduTranslator(): String {
            return sharedFlow?.value?.urduTranslator ?: "Kanzul Iman"
        }

        fun getCurrentWordByWordLanguage(): String {
            return sharedFlow?.value?.wordByWordLanguage ?: "Urdu"
        }

        private fun ensureInitialized(prefs: SharedPreferences) {
            getOrCreateFlow(prefs)
        }

        private fun getOrCreateFlow(prefs: SharedPreferences): MutableStateFlow<AppSettings> {
            val existing = sharedFlow
            if (existing != null) return existing
            synchronized(this) {
                val again = sharedFlow
                if (again != null) return again
                val flow = MutableStateFlow(loadSettingsFromPrefs(prefs))
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, _ ->
                    flow.value = loadSettingsFromPrefs(sp)
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                prefsListener = listener
                sharedFlow = flow
                return flow
            }
        }

        private fun updateShared(transform: (AppSettings) -> AppSettings) {
            sharedFlow?.let { flow ->
                flow.value = transform(flow.value)
            }
        }

        private fun loadSettingsFromPrefs(prefs: SharedPreferences): AppSettings {
            val rawTranslator = prefs.getString("urdu_translator_v2", null)
                ?: prefs.getString("urdu_translator", "Kanzul Iman")
                ?: "Kanzul Iman"
            val normalizedTranslator = when {
                rawTranslator.contains("Kanzul", ignoreCase = true) || rawTranslator.contains("کنز", ignoreCase = true) -> "Kanzul Iman"
                else -> "Dinpuri"
            }
            val defaultTransLabel = when (normalizedTranslator) {
                "Kanzul Iman" -> "Urdu - Kanzul Iman (Ala Hazrat Imam Ahmad Raza)"
                else -> "Brahui - Maulana Muhammad Umar Dinpuri"
            }
            val rawWbwLang = prefs.getString("word_by_word_lang", "Urdu") ?: "Urdu"
            val normalizedWbwLang = if (rawWbwLang.contains("Brahui", ignoreCase = true) || rawWbwLang.contains("Dinpuri", ignoreCase = true)) {
                "Brahui"
            } else {
                "Urdu"
            }
            if (!prefs.getBoolean("default_uthmani_v3_applied", false)) {
                prefs.edit()
                    .putString("mushaf_type", "Madinah Uthmani (King Fahd Complex)")
                    .putBoolean("default_uthmani_v3_applied", true)
                    .apply()
            }
            return AppSettings(
                language = prefs.getString("language", "English") ?: "English",
                showArabic = prefs.getBoolean("show_arabic", true),
                showTranslation = prefs.getBoolean("show_translation", true),
                wordByWord = prefs.getBoolean("word_by_word", true),
                translation = prefs.getString("translation_v2", defaultTransLabel) ?: defaultTransLabel,
                translationLanguage = prefs.getString("translation_language", "Urdu") ?: "Urdu",
                urduTranslator = normalizedTranslator,
                tafsir = prefs.getString("tafsir", "Tafsir Zia-ul-Quran (Pir Karam Shah)") ?: "Tafsir Zia-ul-Quran (Pir Karam Shah)",
                tafsirLanguage = prefs.getString("tafsir_language", "Both") ?: "Both",
                wordByWordLanguage = normalizedWbwLang,
                mushafType = prefs.getString("mushaf_type", "Madinah Uthmani (King Fahd Complex)") ?: "Madinah Uthmani (King Fahd Complex)",
                autoNightMode = prefs.getBoolean("auto_night_mode", false),
                selectedTheme = prefs.getString("selected_theme", "Green") ?: "Green",
                reciterId = prefs.getString("reciter_id", "ar.alafasy") ?: "ar.alafasy",
                repeatMode = prefs.getInt("repeat_mode", 1),
                autoAdvance = prefs.getBoolean("auto_advance", true),
                tajweedColors = prefs.getBoolean("tajweed_colors", false),
                hifzMode = prefs.getBoolean("hifz_mode", false),
                arabicFontSize = prefs.getInt("arabic_font_size", 26),
                mushafPaperId = prefs.getString("mushaf_studio_paper_id", "royal_cream") ?: "royal_cream",
                irabSpacingMode = prefs.getString("mushaf_irab_spacing_mode", "spacious") ?: "spacious",
                arabicBoldMode = prefs.getBoolean("mushaf_arabic_bold_mode", false),
                geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
                geminiModel = prefs.getString("gemini_model", "gemini-3.5-flash") ?: "gemini-3.5-flash",
                navBarStyle = prefs.getString("nav_bar_style_v3", "LiquidGlass") ?: "LiquidGlass",
                navBarPalette = prefs.getString("nav_bar_palette_v3", "EmeraldCrystal") ?: "EmeraldCrystal",
                textScale = prefs.getFloat("text_scale", 1.0f).coerceIn(1.0f, 1.3f),
                uiLanguage = if (prefs.getString("ui_language", "ur") == "en") "en" else "ur"
            )
        }
    }

    private val _settings: MutableStateFlow<AppSettings>
        get() = getOrCreateFlow(prefs)

    fun updateLanguage(language: String) {
        prefs.edit().putString("language", language).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setShowArabic(show: Boolean) {
        prefs.edit().putBoolean("show_arabic", show).apply()
        _settings.value = _settings.value.copy(showArabic = show)
    }

    fun setShowTranslation(show: Boolean) {
        prefs.edit().putBoolean("show_translation", show).apply()
        _settings.value = _settings.value.copy(showTranslation = show)
    }

    fun setWordByWord(enabled: Boolean) {
        prefs.edit().putBoolean("word_by_word", enabled).apply()
        _settings.value = _settings.value.copy(wordByWord = enabled)
    }

    fun setTranslation(translation: String) {
        val urduTrans = when {
            translation.contains("Kanzul", ignoreCase = true) || translation.contains("کنز") -> "Kanzul Iman"
            else -> "Dinpuri"
        }
        prefs.edit()
            .putString("translation", translation)
            .putString("translation_v2", translation)
            .putString("urdu_translator", urduTrans)
            .putString("urdu_translator_v2", urduTrans)
            .apply()
        _settings.value = _settings.value.copy(
            translation = translation,
            urduTranslator = urduTrans
        )
    }

    fun setUrduTranslator(translator: String) {
        val normalized = when {
            translator.contains("Kanzul", ignoreCase = true) || translator.contains("کنز") -> "Kanzul Iman"
            else -> "Dinpuri"
        }
        val matchingLabel = when (normalized) {
            "Kanzul Iman" -> "Urdu - Kanzul Iman (Ala Hazrat Imam Ahmad Raza)"
            else -> "Brahui - Maulana Muhammad Umar Dinpuri"
        }
        prefs.edit()
            .putString("urdu_translator", normalized)
            .putString("urdu_translator_v2", normalized)
            .putString("translation", matchingLabel)
            .putString("translation_v2", matchingLabel)
            .apply()
        _settings.value = _settings.value.copy(
            urduTranslator = normalized,
            translation = matchingLabel
        )
    }

    fun setTranslationLanguage(mode: String) {
        prefs.edit().putString("translation_language", mode).apply()
        _settings.value = _settings.value.copy(translationLanguage = mode)
    }

    fun setTafsir(tafsir: String) {
        prefs.edit().putString("tafsir", tafsir).apply()
        _settings.value = _settings.value.copy(tafsir = tafsir)
    }

    fun setTafsirLanguage(mode: String) {
        prefs.edit().putString("tafsir_language", mode).apply()
        _settings.value = _settings.value.copy(tafsirLanguage = mode)
    }

    fun setWordByWordLanguage(lang: String) {
        prefs.edit().putString("word_by_word_lang", lang).apply()
        _settings.value = _settings.value.copy(wordByWordLanguage = lang)
    }

    fun setMushafType(type: String) {
        prefs.edit().putString("mushaf_type", type).apply()
        _settings.value = _settings.value.copy(mushafType = type)
    }

    fun setAutoNightMode(enabled: Boolean) {
        prefs.edit().putBoolean("auto_night_mode", enabled).apply()
        _settings.value = _settings.value.copy(autoNightMode = enabled)
    }

    fun setSelectedTheme(theme: String) {
        prefs.edit().putString("selected_theme", theme).apply()
        _settings.value = _settings.value.copy(selectedTheme = theme)
    }

    fun setReciterId(reciterId: String) {
        prefs.edit().putString("reciter_id", reciterId).apply()
        _settings.value = _settings.value.copy(reciterId = reciterId)
    }

    fun setRepeatMode(repeatMode: Int) {
        prefs.edit().putInt("repeat_mode", repeatMode).apply()
        _settings.value = _settings.value.copy(repeatMode = repeatMode)
    }

    fun setAutoAdvance(enabled: Boolean) {
        prefs.edit().putBoolean("auto_advance", enabled).apply()
        _settings.value = _settings.value.copy(autoAdvance = enabled)
    }

    fun setTajweedColors(enabled: Boolean) {
        prefs.edit().putBoolean("tajweed_colors", enabled).apply()
        _settings.value = _settings.value.copy(tajweedColors = enabled)
    }

    fun setHifzMode(enabled: Boolean) {
        prefs.edit().putBoolean("hifz_mode", enabled).apply()
        _settings.value = _settings.value.copy(hifzMode = enabled)
    }

    fun setArabicFontSize(size: Int) {
        val clamped = size.coerceIn(18, 44)
        prefs.edit().putInt("arabic_font_size", clamped).apply()
        _settings.value = _settings.value.copy(arabicFontSize = clamped)
    }

    fun setMushafPaperId(paperId: String) {
        prefs.edit().putString("mushaf_studio_paper_id", paperId).apply()
        _settings.value = _settings.value.copy(mushafPaperId = paperId)
    }

    fun setIrabSpacingMode(mode: String) {
        prefs.edit().putString("mushaf_irab_spacing_mode", mode).apply()
        _settings.value = _settings.value.copy(irabSpacingMode = mode)
    }

    fun setArabicBoldMode(bold: Boolean) {
        prefs.edit().putBoolean("mushaf_arabic_bold_mode", bold).apply()
        _settings.value = _settings.value.copy(arabicBoldMode = bold)
    }

    fun setGeminiApiKey(apiKey: String) {
        prefs.edit().putString("gemini_api_key", apiKey.trim()).apply()
        _settings.value = _settings.value.copy(geminiApiKey = apiKey.trim())
    }

    fun setGeminiModel(model: String) {
        prefs.edit().putString("gemini_model", model.trim()).apply()
        _settings.value = _settings.value.copy(geminiModel = model.trim())
    }

    fun setTextScale(scale: Float) {
        val s = scale.coerceIn(1.0f, 1.3f)
        prefs.edit().putFloat("text_scale", s).apply()
        _settings.value = _settings.value.copy(textScale = s)
    }

    fun setUiLanguage(lang: String) {
        val l = if (lang == "en") "en" else "ur"
        prefs.edit().putString("ui_language", l).apply()
        _settings.value = _settings.value.copy(uiLanguage = l)
        // Notifications and the home-screen widget read the language themselves: redraw the widget
        com.example.widget.PrayerAyahWidget.updateAll(appContext)
    }

    fun setNavBarStyle(style: String) {
        _settings.value = _settings.value.copy(navBarStyle = style)
        prefs.edit().putString("nav_bar_style_v3", style).apply()
    }

    fun setNavBarPalette(paletteId: String) {
        _settings.value = _settings.value.copy(navBarPalette = paletteId)
        prefs.edit()
            .putString("nav_bar_palette_v3", paletteId)
            .putString("nav_bar_palette_v2", paletteId)
            .apply()
    }
}
