package com.example.data.local.tafsirdb

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Read-only, pre-populated tafsir content shipped in assets/databases/tafsir_database.db
 * (built by scripts/build_tafsir_db.py).
 *
 * Kept separate from AppDatabase on purpose: this DB holds only bundled book text, so it is safe to throw
 * away and re-copy from the APK — user data (bookmarks, notes) in AppDatabase is never touched.
 *
 * To ship new tafsir content: bump [VERSION] here AND DB_VERSION in build_tafsir_db.py, rebuild the DB.
 * Room then sees a version change, drops the old copy and re-copies the new asset.
 */
@Database(
    entities = [TafsirBookEntity::class, TafsirEntryEntity::class],
    version = TafsirDatabase.VERSION,
    exportSchema = true
)
abstract class TafsirDatabase : RoomDatabase() {
    abstract fun tafsirDao(): TafsirDao

    companion object {
        const val VERSION = 1
        private const val ASSET_PATH = "databases/tafsir_database.db"
        private const val DB_NAME = "tafsir_database.db"

        @Volatile
        private var INSTANCE: TafsirDatabase? = null

        fun getInstance(context: Context): TafsirDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(context.applicationContext, TafsirDatabase::class.java, DB_NAME)
                    .createFromAsset(ASSET_PATH)
                    // Content-only DB: re-copy from the APK on any version change
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
