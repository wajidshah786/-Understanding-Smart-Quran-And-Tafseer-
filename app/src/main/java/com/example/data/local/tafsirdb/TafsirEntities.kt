package com.example.data.local.tafsirdb

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Must match scripts/build_tafsir_db.py exactly (all NOT NULL) or Room's createFromAsset() schema check fails.
 */
@Entity(tableName = "tafsir_books")
data class TafsirBookEntity(
    @PrimaryKey @ColumnInfo(name = "tafsirId") val tafsirId: String,
    @ColumnInfo(name = "nameUrdu") val nameUrdu: String,
    /** Real language of the stored text: "ur" or "en". */
    @ColumnInfo(name = "language") val language: String,
    @ColumnInfo(name = "sortOrder") val sortOrder: Int
)

@Entity(
    tableName = "tafsir_entries",
    primaryKeys = ["tafsirId", "surahNumber", "ayahNumber"]
)
data class TafsirEntryEntity(
    @ColumnInfo(name = "tafsirId") val tafsirId: String,
    @ColumnInfo(name = "surahNumber") val surahNumber: Int,
    @ColumnInfo(name = "ayahNumber") val ayahNumber: Int,
    @ColumnInfo(name = "tafsirText") val tafsirText: String
)
