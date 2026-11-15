package com.example.data.repository

import com.example.data.local.dao.QuranDao
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.NoteEntity
import com.example.data.local.entity.QuizScoreEntity
import com.example.data.local.entity.ReadingProgressEntity
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class UserStudyRepository(private val quranDao: QuranDao) {

    val allBookmarks: Flow<List<BookmarkEntity>> = quranDao.getAllBookmarks()
    val allNotes: Flow<List<NoteEntity>> = quranDao.getAllNotes()
    val readingProgress: Flow<ReadingProgressEntity?> = quranDao.getReadingProgress()
    val quizScores: Flow<List<QuizScoreEntity>> = quranDao.getQuizScores()

    fun isAyahBookmarked(surahNumber: Int, ayahNumber: Int): Flow<Boolean> {
        return quranDao.isBookmarked(surahNumber, ayahNumber)
    }

    fun getNotesForAyah(surahNumber: Int, ayahNumber: Int): Flow<List<NoteEntity>> {
        return quranDao.getNotesForAyah(surahNumber, ayahNumber)
    }

    suspend fun toggleBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        arabicText: String,
        translationText: String,
        currentlyBookmarked: Boolean
    ) {
        if (currentlyBookmarked) {
            quranDao.deleteBookmark(surahNumber, ayahNumber)
        } else {
            quranDao.insertBookmark(
                BookmarkEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahName = surahName,
                    arabicText = arabicText,
                    translationText = translationText
                )
            )
        }
    }

    suspend fun saveNote(
        id: Long = 0,
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        title: String,
        content: String,
        scholarMentioned: String = ""
    ) {
        quranDao.insertNote(
            NoteEntity(
                id = id,
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                surahName = surahName,
                title = title,
                content = content,
                scholarMentioned = scholarMentioned,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteNote(note: NoteEntity) {
        quranDao.deleteNote(note)
    }

    suspend fun updateReadingPosition(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        currentProgress: ReadingProgressEntity?
    ) {
        val now = System.currentTimeMillis()
        val calendarNow = Calendar.getInstance().apply { timeInMillis = now }
        val calendarLast = Calendar.getInstance().apply {
            timeInMillis = currentProgress?.lastReadTimestamp ?: 0
        }

        val isDifferentDay = calendarNow.get(Calendar.DAY_OF_YEAR) != calendarLast.get(Calendar.DAY_OF_YEAR)
        val isConsecutiveDay = (calendarNow.get(Calendar.DAY_OF_YEAR) - calendarLast.get(Calendar.DAY_OF_YEAR)) == 1

        val newStreak = when {
            currentProgress == null -> 1
            isConsecutiveDay -> currentProgress.streakDays + 1
            isDifferentDay -> 1
            else -> currentProgress.streakDays
        }

        val totalRead = ((currentProgress?.totalVersesRead ?: 0).coerceAtMost(6235) + 1).coerceIn(1, 6236)

        quranDao.updateReadingProgress(
            ReadingProgressEntity(
                id = 1,
                lastSurahNumber = surahNumber,
                lastAyahNumber = ayahNumber,
                lastSurahName = surahName,
                totalVersesRead = totalRead,
                streakDays = newStreak,
                lastReadTimestamp = now
            )
        )
    }

    suspend fun syncReadingProgress(
        surahNumber: Int,
        ayahNumber: Int,
        surahName: String,
        normalizedVersesRead: Int,
        currentProgress: ReadingProgressEntity?
    ) {
        val now = currentProgress?.lastReadTimestamp?.takeIf { it > 0 } ?: System.currentTimeMillis()
        val streak = (currentProgress?.streakDays ?: 1).coerceAtLeast(1)
        quranDao.updateReadingProgress(
            ReadingProgressEntity(
                id = 1,
                lastSurahNumber = surahNumber,
                lastAyahNumber = ayahNumber,
                lastSurahName = surahName,
                totalVersesRead = normalizedVersesRead.coerceIn(1, 6236),
                streakDays = streak,
                lastReadTimestamp = now
            )
        )
    }

    suspend fun recordQuizScore(score: Int, totalQuestions: Int, category: String) {
        quranDao.insertQuizScore(
            QuizScoreEntity(
                score = score,
                totalQuestions = totalQuestions,
                category = category
            )
        )
    }
}


