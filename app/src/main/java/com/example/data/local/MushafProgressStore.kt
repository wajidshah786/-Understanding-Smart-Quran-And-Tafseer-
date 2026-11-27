package com.example.data.local

import android.content.Context

/**
 * Feature #6: Mushaf page bookmarks and the last page read, kept across app restarts
 * (they used to live only in memory and were lost when the app closed).
 */
object MushafProgressStore {
    private const val PREFS = "mushaf_prefs"
    private const val KEY_PAGES = "saved_mushaf_pages"
    private const val KEY_LAST = "last_mushaf_page"

    fun savedPages(context: Context): Set<Int> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_PAGES, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { it in 1..604 }
            .toSet()

    fun setSavedPages(context: Context, pages: Set<Int>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_PAGES, pages.filter { it in 1..604 }.map { it.toString() }.toSet())
            .apply()
    }

    /** Last Mushaf page the user had open (1 if never opened). */
    fun lastPage(context: Context): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_LAST, 1).coerceIn(1, 604)

    fun setLastPage(context: Context, page: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_LAST, page.coerceIn(1, 604)).apply()
    }
}
