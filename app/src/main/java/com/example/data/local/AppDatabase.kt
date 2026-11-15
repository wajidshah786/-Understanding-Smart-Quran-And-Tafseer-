package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.example.data.local.dao.QuranDao
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.CachedAyahEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuizScoreEntity
import com.example.data.local.entity.ReadingProgressEntity

@Database(
    entities = [
        BookmarkEntity::class,
        NoteEntity::class,
        ReadingProgressEntity::class,
        QuizScoreEntity::class,
        CachedAyahEntity::class
    ],
    version = 5,
    // Schema JSON is written to app/schemas/ so every future version can be diffed and migrated safely
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * HOW TO CHANGE THE SCHEMA (so users never lose bookmarks / notes / quiz scores):
         *  1. Change the entity, bump `version` above (5 -> 6).
         *  2. Add a migration here, e.g.
         *       val MIGRATION_5_6 = object : Migration(5, 6) {
         *           override fun migrate(db: SupportSQLiteDatabase) {
         *               db.execSQL("ALTER TABLE study_notes ADD COLUMN color TEXT NOT NULL DEFAULT ''")
         *           }
         *       }
         *     and list it in ALL_MIGRATIONS.
         *  3. Build: Room writes app/schemas/com.example.data.local.AppDatabase/6.json — commit it.
         * Without a migration Room throws on upgrade instead of silently wiping user data.
         */
        val ALL_MIGRATIONS: Array<Migration> = arrayOf()

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_quran_app.db"
                ).addMigrations(*ALL_MIGRATIONS)
                 // Only a downgrade (installing an older APK over a newer one) may reset the DB
                 .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                 .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
