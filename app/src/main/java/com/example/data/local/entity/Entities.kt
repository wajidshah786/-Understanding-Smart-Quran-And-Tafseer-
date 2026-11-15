package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val arabicText: String,
    val translationText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahName: String,
    val title: String,
    val content: String,
    val scholarMentioned: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey
    val id: Int = 1,
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val lastSurahName: String = "Al-Fatihah",
    val totalVersesRead: Int = 0,
    val streakDays: Int = 1,
    val lastReadTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quiz_scores")
data class QuizScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val score: Int,
    val totalQuestions: Int,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cached_ayahs",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class CachedAyahEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val transliteration: String,
    val translation: String,
    val translationUrdu: String = "",
    val juz: Int,
    val page: Int,
    val audioUrl: String,
    val keyLesson: String,
    val tafsirIbnKathir: String = "",
    val tafsirAlJalalayn: String = "",
    val tafsirAsSaadi: String = "",
    val tafsirMaarifulQuran: String = "",
    val tafsirZiaUlQuran: String = "",
    val tafsirMazhari: String = "",
    val tafsirTibyanUlQuran: String = "",
    val tafsirZiaUlQuranUrdu: String = "",
    val tafsirMazhariUrdu: String = "",
    val tafsirTibyanUlQuranUrdu: String = "",
    val tafsirMaarifulQuranUrdu: String = "",
    val tafsirIbnKathirUrdu: String = ""
)
