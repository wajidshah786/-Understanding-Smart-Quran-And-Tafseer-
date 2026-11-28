package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

/**
 * Feature #29: one JSON file with everything the user created — bookmarks, notes, reading
 * progress, quiz scores (Room) and the app's own settings / records (SharedPreferences) — so
 * it can be moved to a new phone or kept safe. The file is written where the user chooses
 * (Downloads, Google Drive …); nothing is uploaded by the app.
 *
 * Never included: the Gemini API key (islamic_agent_settings), GPS coordinates, debug switches,
 * the onboarding flag, and cached Quran / tafsir data (that is downloaded again).
 * Restoring MERGES: existing bookmarks / notes stay, only missing ones are added.
 */
object BackupManager {
    const val FORMAT = 1
    private const val APP_ID = "com.qurantafseer.app"

    /** SharedPreferences files that hold the user's own settings and records. */
    val PREF_FILES = listOf(
        "quran_app_settings", "quran_qibla_prayer_prefs", "daily_reminder_prefs", "hijri_prefs",
        "ramadan_prefs", "qaza_prefs", "tasbeeh_prefs", "tasbeeh_history", "hifz_prefs", "mushaf_prefs",
        "quranic_rabbana_duas_prefs", "asma_ul_husna_wird_prefs", "quran_sajdah_tracker_prefs",
        "quran_advanced_stats_prefs", "six_kalmas_studio_prefs", "wbw_audio_studio_prefs",
        "islamic_personal_assistant_prefs"
    )

    /** Keys that must never leave the phone or come back from a file. */
    internal fun isExcludedKey(file: String, key: String): Boolean {
        val k = key.lowercase()
        return k.contains("api_key") || k.contains("apikey") || k.contains("token") || k.contains("secret") ||
            k.startsWith("last_gps_") || k == "force_ramadan_debug"
    }

    /** Table → columns that identify the same row (used to skip duplicates when merging). */
    private val TABLES = linkedMapOf(
        "bookmarks" to listOf("surahNumber", "ayahNumber"),
        "study_notes" to listOf("surahNumber", "ayahNumber", "title", "content"),
        "quiz_scores" to listOf("timestamp", "category", "score"),
        "reading_progress" to listOf("id")
    )

    // ── export ──────────────────────────────────────────────────────────────────

    fun export(context: Context, now: Long = System.currentTimeMillis()): String {
        val root = JSONObject()
            .put("app", APP_ID)
            .put("format", FORMAT)
            .put("createdAt", now)

        val prefs = JSONObject()
        for (file in PREF_FILES) {
            val all = context.getSharedPreferences(file, Context.MODE_PRIVATE).all
            if (all.isEmpty()) continue
            val obj = JSONObject()
            for ((key, value) in all) {
                if (isExcludedKey(file, key) || value == null) continue
                obj.put(key, typed(value) ?: continue)
            }
            if (obj.length() > 0) prefs.put(file, obj)
        }
        root.put("prefs", prefs)

        val db = JSONObject()
        val sql = AppDatabase.getInstance(context).openHelper.readableDatabase
        for (table in TABLES.keys) {
            val rows = JSONArray()
            sql.query("SELECT * FROM $table").use { c ->
                while (c.moveToNext()) {
                    val row = JSONObject()
                    for (i in 0 until c.columnCount) {
                        val name = c.getColumnName(i)
                        // auto-generated ids are not kept (they are re-created on restore)
                        if (name == "id" && table != "reading_progress") continue
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i))
                            Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(i))
                            Cursor.FIELD_TYPE_STRING -> row.put(name, c.getString(i))
                            Cursor.FIELD_TYPE_NULL -> row.put(name, JSONObject.NULL)
                            else -> Unit // no blobs in these tables
                        }
                    }
                    rows.put(row)
                }
            }
            db.put(table, rows)
        }
        root.put("db", db)
        return root.toString(1)
    }

    private fun typed(v: Any): JSONObject? = when (v) {
        is Boolean -> JSONObject().put("t", "b").put("v", v)
        is Int -> JSONObject().put("t", "i").put("v", v)
        is Long -> JSONObject().put("t", "l").put("v", v)
        is Float -> JSONObject().put("t", "f").put("v", v.toDouble())
        is String -> JSONObject().put("t", "s").put("v", v)
        is Set<*> -> JSONObject().put("t", "ss").put("v", JSONArray(v.map { it.toString() }))
        else -> null
    }

    // ── restore ─────────────────────────────────────────────────────────────────

    data class Summary(
        val settingFiles: Int,
        val bookmarksAdded: Int,
        val notesAdded: Int,
        val quizAdded: Int,
        val progressRestored: Boolean
    )

    class BadBackupException(message: String) : Exception(message)

    /** Merges a backup into the app. Throws [BadBackupException] for a file that is not ours. */
    fun restore(context: Context, json: String): Summary {
        val root = try { JSONObject(json) } catch (e: Exception) { throw BadBackupException("not JSON") }
        if (root.optString("app") != APP_ID) throw BadBackupException("not a Quran & Tafsir backup")
        if (root.optInt("format", 0) > FORMAT) throw BadBackupException("made by a newer app version")

        // 1) settings and records
        var files = 0
        root.optJSONObject("prefs")?.let { prefs ->
            for (file in PREF_FILES) {
                val obj = prefs.optJSONObject(file) ?: continue
                val e = context.getSharedPreferences(file, Context.MODE_PRIVATE).edit()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (isExcludedKey(file, key)) continue
                    val t = obj.optJSONObject(key) ?: continue
                    when (t.optString("t")) {
                        "b" -> e.putBoolean(key, t.optBoolean("v"))
                        "i" -> e.putInt(key, t.optInt("v"))
                        "l" -> e.putLong(key, t.optLong("v"))
                        "f" -> e.putFloat(key, t.optDouble("v").toFloat())
                        "s" -> e.putString(key, t.optString("v"))
                        "ss" -> {
                            val arr = t.optJSONArray("v") ?: JSONArray()
                            e.putStringSet(key, (0 until arr.length()).map { arr.optString(it) }.toSet())
                        }
                    }
                }
                e.commit()
                files++
            }
        }

        // 2) bookmarks, notes, quiz scores, reading progress (merged, inside one Room transaction
        //    so every screen that shows them refreshes by itself)
        var bookmarks = 0
        var notes = 0
        var quiz = 0
        var progress = false
        val dbJson = root.optJSONObject("db")
        if (dbJson != null) {
            val room = AppDatabase.getInstance(context)
            room.runInTransaction {
                val sql = room.openHelper.writableDatabase
                for ((table, keyCols) in TABLES) {
                    val rows = dbJson.optJSONArray(table) ?: continue
                    val columns = tableColumns(sql, table)
                    for (i in 0 until rows.length()) {
                        val row = rows.optJSONObject(i) ?: continue
                        val values = ContentValues()
                        for (col in columns) {
                            if (col == "id" && table != "reading_progress") continue
                            if (!row.has(col)) continue
                            when (val v = row.get(col)) {
                                JSONObject.NULL -> values.putNull(col)
                                is Int -> values.put(col, v.toLong())
                                is Long -> values.put(col, v)
                                is Double -> values.put(col, v)
                                is Boolean -> values.put(col, if (v) 1L else 0L)
                                else -> values.put(col, v.toString())
                            }
                        }
                        if (values.size() == 0) continue
                        if (table == "reading_progress") {
                            if (newerProgress(sql, values)) {
                                sql.insert(table, SQLiteDatabase.CONFLICT_REPLACE, values)
                                progress = true
                            }
                            continue
                        }
                        if (exists(sql, table, keyCols, values)) continue
                        if (sql.insert(table, SQLiteDatabase.CONFLICT_IGNORE, values) != -1L) {
                            when (table) {
                                "bookmarks" -> bookmarks++
                                "study_notes" -> notes++
                                "quiz_scores" -> quiz++
                            }
                        }
                    }
                }
            }
        }
        // Reminders and the widget depend on the restored prayer / Ramadan settings
        try {
            com.example.notifications.PrayerAlarmScheduler.scheduleAll(context)
            com.example.notifications.DailyReminderScheduler.scheduleAll(context)
        } catch (e: Exception) {
            com.example.util.SafeLog.ignored("BackupManager.reschedule", e)
        }
        return Summary(files, bookmarks, notes, quiz, progress)
    }

    private fun tableColumns(sql: androidx.sqlite.db.SupportSQLiteDatabase, table: String): List<String> =
        sql.query("PRAGMA table_info($table)").use { c ->
            val idx = c.getColumnIndex("name")
            buildList { while (c.moveToNext()) add(c.getString(idx)) }
        }

    private fun exists(sql: androidx.sqlite.db.SupportSQLiteDatabase, table: String, keyCols: List<String>, v: ContentValues): Boolean {
        val cols = keyCols.filter { v.containsKey(it) }
        if (cols.isEmpty()) return false
        val where = cols.joinToString(" AND ") { "$it = ?" }
        val args: Array<Any?> = cols.map { v.get(it) }.toTypedArray()
        return sql.query("SELECT 1 FROM $table WHERE $where LIMIT 1", args).use { it.moveToFirst() }
    }

    /** Keep the reading position that was used most recently. */
    private fun newerProgress(sql: androidx.sqlite.db.SupportSQLiteDatabase, v: ContentValues): Boolean {
        val incoming = v.getAsLong("lastReadTimestamp") ?: return false
        val current = sql.query("SELECT lastReadTimestamp FROM reading_progress WHERE id = 1").use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
        return current == null || incoming > current
    }

    /** "quran-tafsir-backup-2026-11-28.json" */
    fun suggestedFileName(now: Long = System.currentTimeMillis()): String {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = now }
        return String.format(
            java.util.Locale.US, "quran-tafsir-backup-%04d-%02d-%02d.json",
            c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }
}
