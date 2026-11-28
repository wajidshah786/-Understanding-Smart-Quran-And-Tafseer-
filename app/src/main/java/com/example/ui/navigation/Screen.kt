package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "Home")
    object Paras : Screen("paras", "30 Paras")
    object MushafPage : Screen("mushaf/{pageNumber}", "Mushaf") {
        fun createRoute(pageNumber: Int = 1) = "mushaf/${pageNumber.coerceIn(1, 604)}"
    }
    object Topics : Screen("topics", "Topics")
    object Library : Screen("library", "Library")
    object Stats : Screen("stats", "Stats")
    object Agent : Screen("agent", "AI Agent")

    object Surahs : Screen("surahs", "Surahs")
    object Reader : Screen("reader/{surahNumber}/{ayahNumber}", "Reader") {
        fun createRoute(surahNumber: Int, ayahNumber: Int = 1) = "reader/$surahNumber/$ayahNumber"
    }
    object LearningHub : Screen("learning", "Learn & Quiz")
    object SavedItems : Screen("saved", "Saved & Notes")
    object Scholars : Screen("scholars", "Tafsir Scholars")
    object Theme : Screen("theme", "Theme")
    object Tasbeeh : Screen("tasbeeh", "Digital Tasbeeh")
    object Duas : Screen("duas", "40 Rabbana Duas")
    object Qibla : Screen("qibla", "Qibla & Prayer Times")
    object HijriCalendar : Screen("hijri_calendar", "Hijri Calendar")
    object Qaza : Screen("qaza", "Qaza Tracker")
    object TafsirPdf : Screen("tafsir_pdf/{bookKey}/{surahNumber}", "Tafsir Pages") {
        fun createRoute(bookKey: String, surahNumber: Int) = "tafsir_pdf/$bookKey/${surahNumber.coerceIn(1, 114)}"
    }
    object SettingsCenter : Screen("settings_center?section={section}", "Settings Center") {
        fun createRoute(section: String? = null) = if (section.isNullOrBlank()) "settings_center" else "settings_center?section=$section"
    }
}
