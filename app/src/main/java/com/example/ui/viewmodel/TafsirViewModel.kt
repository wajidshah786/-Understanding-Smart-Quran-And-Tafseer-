package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.tafsirdb.TafsirBookEntity
import com.example.data.local.tafsirdb.TafsirDatabase
import com.example.data.model.ScholarType
import com.example.data.remote.QuranApiService
import com.example.data.repository.TafsirBookRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** Where the text on screen came from. */
enum class TafsirSource { BUNDLED, ONLINE, NONE }

data class TafsirUiState(
    val books: List<TafsirBookEntity> = emptyList(),
    val selectedTafsirId: String = TafsirViewModel.DEFAULT_TAFSIR_ID,
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val fontSizeSp: Float = TafsirViewModel.DEFAULT_FONT_SP,
    /** null while loading; "" when there is no entry for this ayah. */
    val tafsirText: String? = null,
    val source: TafsirSource = TafsirSource.NONE,
    /** Set when an online book could not be fetched (e.g. no internet). */
    val errorMessage: String? = null
) {
    val isLoading: Boolean get() = tafsirText == null
    val selectedBook: TafsirBookEntity? get() = books.firstOrNull { it.tafsirId == selectedTafsirId }
    val isEnglishText: Boolean get() = selectedBook?.language == "en"
}

/**
 * Bundled books (asbab, tibyan, mazhari, zia, and any book you add Urdu JSON for) are read from
 * tafsir_database.db. Books that the APIs host (mukhtasar, maarif, tanwir) are fetched online and kept in an
 * in-memory cache. Manual DI like the rest of the app.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TafsirViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val DEFAULT_TAFSIR_ID = "mukhtasar"
        const val DEFAULT_FONT_SP = 18f
        val FONT_RANGE = 14f..30f
        private const val FONT_STEP = 2f
        const val OFFLINE_ERROR = "یہ تفسیر انٹرنیٹ سے آتی ہے — براہِ کرم انٹرنیٹ کنکشن چیک کریں۔"
    }

    private val repository = TafsirBookRepository(TafsirDatabase.getInstance(application).tafsirDao())
    private val api = QuranApiService()
    private val onlineCache = ConcurrentHashMap<String, String>()

    private data class Selection(val tafsirId: String, val surah: Int, val ayah: Int)
    private data class Content(val text: String?, val source: TafsirSource, val error: String? = null)

    private val selection = MutableStateFlow(Selection(DEFAULT_TAFSIR_ID, 1, 1))
    private val fontSp = MutableStateFlow(DEFAULT_FONT_SP)
    private val retryTick = MutableStateFlow(0)

    private val content = combine(selection, retryTick) { s, _ -> s }
        .flatMapLatest { s ->
            repository.entry(s.tafsirId, s.surah, s.ayah).transformLatest { entry ->
                val bundled = entry?.tafsirText.orEmpty()
                if (bundled.isNotBlank()) {
                    emit(Content(bundled, TafsirSource.BUNDLED))
                    return@transformLatest
                }
                val scholar = ScholarType.fromTafsirDbId(s.tafsirId)
                val hostedOnline = scholar != null &&
                    (scholar.cdnEnglishSlug != null || scholar.quranComEnglishId != null)
                if (!hostedOnline) {
                    emit(Content("", TafsirSource.NONE)) // e.g. tibyan / mazhari / zia before JSON is added
                    return@transformLatest
                }
                val key = "${s.tafsirId}:${s.surah}:${s.ayah}"
                (onlineCache[key] ?: com.example.data.local.TafsirDiskCache.get("book-$key"))?.let {
                    onlineCache[key] = it
                    emit(Content(it, TafsirSource.ONLINE))
                    return@transformLatest
                }
                emit(Content(null, TafsirSource.ONLINE)) // loading
                val fetched = try {
                    api.fetchAuthenticTafsir(s.surah, s.ayah, scholar!!, language = "English")
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (!fetched.isNullOrBlank()) {
                    onlineCache[key] = fetched
                    com.example.data.local.TafsirDiskCache.put("book-$key", fetched) // readable offline next time
                    emit(Content(fetched, TafsirSource.ONLINE))
                } else {
                    emit(Content("", TafsirSource.ONLINE, OFFLINE_ERROR))
                }
            }
        }

    val uiState: StateFlow<TafsirUiState> =
        combine(repository.books(), selection, fontSp, content) { books, s, font, c ->
            TafsirUiState(
                books = books,
                selectedTafsirId = s.tafsirId,
                currentSurah = s.surah,
                currentAyah = s.ayah,
                fontSizeSp = font,
                tafsirText = c.text,
                source = c.source,
                errorMessage = c.error
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TafsirUiState())

    init {
        // Internet came back: an online book that failed loads again by itself
        viewModelScope.launch {
            com.example.util.NetworkMonitor.reconnected.collect {
                kotlinx.coroutines.delay(1500)
                if (uiState.value.errorMessage != null) retry()
            }
        }
    }

    fun selectTafsir(tafsirId: String) = selection.update { it.copy(tafsirId = tafsirId) }

    fun setAyah(surah: Int, ayah: Int) {
        require(surah in 1..114 && ayah >= 1) { "Invalid ayah $surah:$ayah" }
        selection.update { it.copy(surah = surah, ayah = ayah) }
    }

    /** Try an online book again (after the user turns internet on). */
    fun retry() = retryTick.update { it + 1 }

    fun increaseFont() = fontSp.update { (it + FONT_STEP).coerceIn(FONT_RANGE.start, FONT_RANGE.endInclusive) }

    fun decreaseFont() = fontSp.update { (it - FONT_STEP).coerceIn(FONT_RANGE.start, FONT_RANGE.endInclusive) }
}
