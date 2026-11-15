package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.CachedAyahEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuizScoreEntity
import com.example.data.local.entity.ReadingProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {

    // Cached Ayahs for 114 Surahs
    @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getCachedAyahs(surahNumber: Int): List<CachedAyahEntity>

    @Query("SELECT COUNT(*) FROM cached_ayahs WHERE surahNumber = :surahNumber")
    suspend fun getCachedAyahsCount(surahNumber: Int): Int

    @Query("SELECT * FROM cached_ayahs WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getCachedAyah(surahNumber: Int, ayahNumber: Int): CachedAyahEntity?

    @Query("UPDATE cached_ayahs SET tafsirIbnKathirUrdu = :tafsirUrdu, tafsirIbnKathir = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateIbnKathirTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirIbnKathir = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateIbnKathirEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirIbnKathirUrdu = :tafsirUrdu WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateIbnKathirUrduTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String)

    @Query("UPDATE cached_ayahs SET tafsirMaarifulQuranUrdu = :tafsirUrdu, tafsirMaarifulQuran = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMaarifulQuranTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirMaarifulQuran = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMaarifulQuranEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirMaarifulQuranUrdu = :tafsirUrdu WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMaarifulQuranUrduTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String)

    @Query("UPDATE cached_ayahs SET tafsirTibyanUlQuran = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateTibyanEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirTibyanUlQuranUrdu = :tafsirUrdu WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateTibyanTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String)

    @Query("UPDATE cached_ayahs SET tafsirZiaUlQuran = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateZiaUlQuranEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirZiaUlQuranUrdu = :tafsirUrdu WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateZiaUlQuranTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String)

    @Query("UPDATE cached_ayahs SET tafsirMazhari = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMazhariEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirMazhariUrdu = :tafsirUrdu WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateMazhariUrduTafsir(surahNumber: Int, ayahNumber: Int, tafsirUrdu: String)

    @Query("UPDATE cached_ayahs SET tafsirAlJalalayn = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateAlJalalaynEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Query("UPDATE cached_ayahs SET tafsirAsSaadi = :tafsirEnglish WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateAsSaadiEnglishTafsir(surahNumber: Int, ayahNumber: Int, tafsirEnglish: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedAyahs(ayahs: List<CachedAyahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedAyah(ayah: CachedAyahEntity)

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber)")
    fun isBookmarked(surahNumber: Int, ayahNumber: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteBookmark(surahNumber: Int, ayahNumber: Int)

    // Notes
    @Query("SELECT * FROM study_notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM study_notes WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    fun getNotesForAyah(surahNumber: Int, ayahNumber: Int): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    // Reading Progress
    @Query("SELECT * FROM reading_progress WHERE id = 1")
    fun getReadingProgress(): Flow<ReadingProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateReadingProgress(progress: ReadingProgressEntity)

    // Quiz Scores
    @Query("SELECT * FROM quiz_scores ORDER BY timestamp DESC")
    fun getQuizScores(): Flow<List<QuizScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizScore(score: QuizScoreEntity)
}
