package com.example.data.local.tafsirdb

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TafsirDao {
    @Query("SELECT * FROM tafsir_books ORDER BY sortOrder ASC")
    fun getAllBooks(): Flow<List<TafsirBookEntity>>

    @Query("SELECT * FROM tafsir_entries WHERE tafsirId = :tafsirId AND surahNumber = :surah AND ayahNumber = :ayah LIMIT 1")
    fun getTafsirEntry(tafsirId: String, surah: Int, ayah: Int): Flow<TafsirEntryEntity?>

    // ---- One-shot reads used by the existing tafsir pipeline (TafsirJsonStore) ----

    @Query("SELECT * FROM tafsir_books WHERE tafsirId = :tafsirId LIMIT 1")
    suspend fun getBook(tafsirId: String): TafsirBookEntity?

    @Query("SELECT * FROM tafsir_entries WHERE tafsirId = :tafsirId AND surahNumber = :surah ORDER BY ayahNumber ASC")
    fun getSurahEntriesBlocking(tafsirId: String, surah: Int): List<TafsirEntryEntity>

    @Query("SELECT language FROM tafsir_books WHERE tafsirId = :tafsirId LIMIT 1")
    fun getLanguageBlocking(tafsirId: String): String?
}
