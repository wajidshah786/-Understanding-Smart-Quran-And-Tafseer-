package com.example.data.repository

import com.example.data.local.tafsirdb.TafsirBookEntity
import com.example.data.local.tafsirdb.TafsirDao
import com.example.data.local.tafsirdb.TafsirEntryEntity
import kotlinx.coroutines.flow.Flow

/** Offline access to the 7 bundled tafsir books (tafsir_database.db). */
class TafsirBookRepository(private val dao: TafsirDao) {
    fun books(): Flow<List<TafsirBookEntity>> = dao.getAllBooks()

    fun entry(tafsirId: String, surah: Int, ayah: Int): Flow<TafsirEntryEntity?> =
        dao.getTafsirEntry(tafsirId, surah, ayah)
}
