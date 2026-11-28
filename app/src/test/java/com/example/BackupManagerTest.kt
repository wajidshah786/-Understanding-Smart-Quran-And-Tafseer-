package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.BackupManager
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.ReadingProgressEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class BackupManagerTest {
    private lateinit var ctx: Context
    private val bg = Executors.newSingleThreadExecutor()

    /** Room refuses transactions on the main (test) thread, like the app does. */
    private fun <T> onBg(block: () -> T): T = bg.submit<T> { block() }.get()

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        onBg { AppDatabase.getInstance(ctx).clearAllTables() }
        (BackupManager.PREF_FILES + "islamic_agent_settings").forEach {
            ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    private fun dao() = AppDatabase.getInstance(ctx).quranDao()

    @Test
    fun `round trip keeps bookmarks, notes, progress and settings, without secrets`() = runBlocking {
        withContext(Dispatchers.IO) {
            dao().insertBookmark(BookmarkEntity(surahNumber = 2, ayahNumber = 255, surahName = "Al-Baqarah", arabicText = "ا", translationText = "t"))
            dao().insertNote(NoteEntity(surahNumber = 1, ayahNumber = 1, surahName = "Al-Fatihah", title = "My note", content = "text"))
            dao().updateReadingProgress(ReadingProgressEntity(lastSurahNumber = 18, lastAyahNumber = 10, lastSurahName = "Al-Kahf", lastReadTimestamp = 5000))
        }
        ctx.getSharedPreferences("qaza_prefs", Context.MODE_PRIVATE).edit().putInt("remaining_fajr", 42).commit()
        ctx.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).edit()
            .putFloat("text_scale", 1.25f).putString("gemini_api_key", "SECRET").commit()
        ctx.getSharedPreferences("quran_qibla_prayer_prefs", Context.MODE_PRIVATE).edit()
            .putInt("selected_city_index", 3).putFloat("last_gps_lat", 24.8f).commit()
        ctx.getSharedPreferences("islamic_agent_settings", Context.MODE_PRIVATE).edit().putString("gemini_api_key_v2", "KEY").commit()
        ctx.getSharedPreferences("tasbeeh_history", Context.MODE_PRIVATE).edit().putStringSet("tags", setOf("a", "b")).commit()

        val json = onBg { BackupManager.export(ctx) }
        assertFalse("API key leaked", json.contains("SECRET") || json.contains("KEY\""))
        assertFalse("GPS leaked", json.contains("last_gps_lat"))
        assertFalse(JSONObject(json).getJSONObject("prefs").has("islamic_agent_settings"))

        // New phone: everything gone
        onBg { AppDatabase.getInstance(ctx).clearAllTables() }
        BackupManager.PREF_FILES.forEach { ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }

        val s = onBg { BackupManager.restore(ctx, json) }
        assertEquals(1, s.bookmarksAdded)
        assertEquals(1, s.notesAdded)
        assertTrue(s.progressRestored)
        val bookmarks = withContext(Dispatchers.IO) { dao().getAllBookmarks().first() }
        assertEquals(255, bookmarks.single().ayahNumber)
        assertEquals("My note", withContext(Dispatchers.IO) { dao().getAllNotes().first() }.single().title)
        assertEquals(18, withContext(Dispatchers.IO) { dao().getReadingProgress().first() }!!.lastSurahNumber)
        assertEquals(42, ctx.getSharedPreferences("qaza_prefs", Context.MODE_PRIVATE).getInt("remaining_fajr", 0))
        assertEquals(1.25f, ctx.getSharedPreferences("quran_app_settings", Context.MODE_PRIVATE).getFloat("text_scale", 0f), 0.001f)
        assertEquals(3, ctx.getSharedPreferences("quran_qibla_prayer_prefs", Context.MODE_PRIVATE).getInt("selected_city_index", 0))
        assertEquals(setOf("a", "b"), ctx.getSharedPreferences("tasbeeh_history", Context.MODE_PRIVATE).getStringSet("tags", null))

        // Restoring the same file again adds nothing twice
        val again = onBg { BackupManager.restore(ctx, json) }
        assertEquals(0, again.bookmarksAdded)
        assertEquals(0, again.notesAdded)
        assertFalse(again.progressRestored) // not newer than what is there
        assertEquals(1, withContext(Dispatchers.IO) { dao().getAllBookmarks().first() }.size)
    }

    @Test
    fun `restore merges and keeps the newer reading position`() = runBlocking {
        withContext(Dispatchers.IO) {
            dao().insertBookmark(BookmarkEntity(surahNumber = 1, ayahNumber = 1, surahName = "F", arabicText = "", translationText = ""))
            dao().updateReadingProgress(ReadingProgressEntity(lastSurahNumber = 2, lastReadTimestamp = 1000))
        }
        val old = onBg { BackupManager.export(ctx) }
        withContext(Dispatchers.IO) {
            dao().insertBookmark(BookmarkEntity(surahNumber = 36, ayahNumber = 1, surahName = "Yasin", arabicText = "", translationText = ""))
            dao().updateReadingProgress(ReadingProgressEntity(lastSurahNumber = 67, lastReadTimestamp = 9000))
        }
        val s = onBg { BackupManager.restore(ctx, old) }
        assertEquals(0, s.bookmarksAdded)
        assertFalse(s.progressRestored)
        assertEquals(2, withContext(Dispatchers.IO) { dao().getAllBookmarks().first() }.size)
        assertEquals(67, withContext(Dispatchers.IO) { dao().getReadingProgress().first() }!!.lastSurahNumber)
    }

    @Test(expected = BackupManager.BadBackupException::class)
    fun `a file from somewhere else is refused`() {
        // refused before any database work, so it can run on the test thread
        BackupManager.restore(ctx, """{"app":"other.app","format":1}""")
    }

    @Test
    fun `file name has the date`() {
        val t = java.util.Calendar.getInstance().apply { set(2026, 10, 28) }.timeInMillis
        assertEquals("quran-tafsir-backup-2026-11-28.json", BackupManager.suggestedFileName(t))
    }
}
