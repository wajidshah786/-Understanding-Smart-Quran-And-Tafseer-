package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.QuranAudioPlayer
import com.example.data.local.AppDatabase
import com.example.data.model.Ayah
import com.example.data.model.RevelationType
import com.example.data.model.ScholarType
import com.example.data.model.Surah
import com.example.data.model.TafsirSystemMode
import com.example.data.repository.QuranRepository
import com.example.data.repository.SearchResult
import com.example.data.repository.UserStudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.update

data class SurahListUiState(
    val searchQuery: String = "",
    val selectedRevelation: RevelationType? = null,
    val selectedJuz: Int? = null,
    val favoritesOnly: Boolean = false,
    val filteredSurahs: List<Surah> = emptyList()
)

data class ReaderUiState(
    val currentSurah: Surah? = null,
    val ayahs: List<Ayah> = emptyList(),
    val isLoading: Boolean = false,
    val selectedAyahForTafsir: Ayah? = null,
    val selectedScholar: ScholarType = ScholarType.IBN_KATHIR,
    val tafsirSystemMode: TafsirSystemMode = TafsirSystemMode.ONLINE_FULL,
    val currentTafsirText: String? = null,
    val isTafsirLoading: Boolean = false,
    val isTafsirFromApi: Boolean = false,
    val isAiGenerating: Boolean = false,
    val tafsirLanguageMode: String = "Urdu",
    val showTransliteration: Boolean = true,
    val showKeyLessons: Boolean = true,
    val arabicFontSize: Float = 26f,
    val translationFontSize: Float = 15f,
    val isTafsirSheetOpen: Boolean = false,
    val isNoteDialogOpen: Boolean = false,
    val noteTargetAyah: Ayah? = null
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val quranRepository = QuranRepository(database.quranDao())
    val studyRepository = UserStudyRepository(database.quranDao())
    val audioPlayer = QuranAudioPlayer(application)
    val allJuz = quranRepository.getAllJuz()
    val allSurahs = quranRepository.getAllSurahs()

    private var tafsirJob: kotlinx.coroutines.Job? = null
    private var comparativeJob: kotlinx.coroutines.Job? = null

    private val _searchQuery = MutableStateFlow("")
    private val _selectedRevelation = MutableStateFlow<RevelationType?>(null)
    private val _selectedJuz = MutableStateFlow<Int?>(null)
    private val _favoritesOnly = MutableStateFlow(false)

    val bookmarks = studyRepository.allBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val readingProgress = studyRepository.readingProgress.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val surahListState: StateFlow<SurahListUiState> = combine(
        _searchQuery,
        _selectedRevelation,
        _selectedJuz,
        _favoritesOnly,
        bookmarks
    ) { query, revelation, juz, favsOnly, bookmarkList ->
        val bookmarkedSurahIds = bookmarkList.map { it.surahNumber }.toSet()
        val filtered = quranRepository.filterSurahs(
            query = query,
            revelationFilter = revelation,
            juzFilter = juz,
            bookmarkedSurahIds = bookmarkedSurahIds,
            favoritesOnly = favsOnly
        )
        SurahListUiState(
            searchQuery = query,
            selectedRevelation = revelation,
            selectedJuz = juz,
            favoritesOnly = favsOnly,
            filteredSurahs = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SurahListUiState(filteredSurahs = quranRepository.getAllSurahs())
    )

    private val _readerState = MutableStateFlow(ReaderUiState())
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    private val _comparativeTafsirs = MutableStateFlow<Map<ScholarType, String>>(emptyMap())
    val comparativeTafsirs: StateFlow<Map<ScholarType, String>> = _comparativeTafsirs.asStateFlow()

    private val _isComparativeLoading = MutableStateFlow(false)
    val isComparativeLoading: StateFlow<Boolean> = _isComparativeLoading.asStateFlow()

    private val _fullSurahTafsirs = MutableStateFlow<Map<Int, String>>(emptyMap())
    val fullSurahTafsirs: StateFlow<Map<Int, String>> = _fullSurahTafsirs.asStateFlow()

    private val _isFullSurahTafsirLoading = MutableStateFlow(false)
    val isFullSurahTafsirLoading: StateFlow<Boolean> = _isFullSurahTafsirLoading.asStateFlow()

    private var fullSurahJob: kotlinx.coroutines.Job? = null

    private val _searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    val searchResults: StateFlow<List<SearchResult>> = _searchResults.asStateFlow()

    init {
        viewModelScope.launch {
            com.example.util.NetworkMonitor.reconnected.collect {
                kotlinx.coroutines.delay(1500) // give the new connection a moment to become usable
                reloadTafsirAfterReconnect()
            }
        }
        com.example.data.local.QuranOfflineDataLoader.init(application)
        audioPlayer.setOnAyahCompletedListener { surahNum, completedAyahNum ->
            val surah = quranRepository.getSurahByNumber(surahNum)
            if (surah != null) {
                val nextAyahNum = (completedAyahNum + 1).coerceAtMost(surah.numberOfAyahs)
                viewModelScope.launch {
                    studyRepository.updateReadingPosition(
                        surahNumber = surahNum,
                        ayahNumber = nextAyahNum,
                        surahName = surah.nameEnglish,
                        currentProgress = readingProgress.value
                    )
                }
            }
        }
    }

    private var searchJob: kotlinx.coroutines.Job? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.length >= 2) {
            searchJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
                kotlinx.coroutines.delay(180)
                _searchResults.value = quranRepository.searchQuranAndTafsir(query)
            }
        } else {
            _searchResults.value = emptyList()
        }
    }

    fun setRevelationFilter(revelation: RevelationType?) {
        _selectedRevelation.value = revelation
    }

    fun setJuzFilter(juz: Int?) {
        _selectedJuz.value = juz
    }

    fun toggleFavoritesFilter() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    // Only the latest surah request may write to the reader: an older, slower load must not
    // overwrite the surah the user switched to afterwards.
    private var surahLoadJob: kotlinx.coroutines.Job? = null

    fun loadSurah(surahNumber: Int, targetAyahNumber: Int = 1) {
        surahLoadJob?.cancel()
        val surah = quranRepository.getSurahByNumber(surahNumber)
        val fastPreloadedAyahs = com.example.data.local.QuranOfflineDataLoader.peekSurahAyahs(surahNumber)
        if (!fastPreloadedAyahs.isNullOrEmpty()) {
            val selectedAyah = fastPreloadedAyahs.find { it.ayahNumber == targetAyahNumber } ?: fastPreloadedAyahs.firstOrNull()
            _readerState.update { it.copy(
                currentSurah = surah,
                ayahs = fastPreloadedAyahs,
                selectedAyahForTafsir = selectedAyah,
                isLoading = false
            ) }
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                surah?.let {
                    studyRepository.updateReadingPosition(
                        surahNumber = surahNumber,
                        ayahNumber = targetAyahNumber,
                        surahName = it.nameEnglish,
                        currentProgress = readingProgress.value
                    )
                }
            }
            return
        }

        _readerState.update { it.copy(
            currentSurah = surah,
            isLoading = true
        ) }
        surahLoadJob = viewModelScope.launch {
            val ayahs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                quranRepository.getAyahsForSurah(surahNumber)
            }
            ensureActive()
            val selectedAyah = ayahs.find { it.ayahNumber == targetAyahNumber } ?: ayahs.firstOrNull()
            _readerState.update { it.copy(
                currentSurah = surah,
                ayahs = ayahs,
                selectedAyahForTafsir = selectedAyah,
                isLoading = false
            ) }
            // Update reading progress
            surah?.let {
                studyRepository.updateReadingPosition(
                    surahNumber = surahNumber,
                    ayahNumber = targetAyahNumber,
                    surahName = it.nameEnglish,
                    currentProgress = readingProgress.value
                )
            }
        }
    }

    fun reloadCurrentSurah() {
        val currentSurahNum = _readerState.value.currentSurah?.number ?: return
        loadSurah(currentSurahNum)
    }

    fun reloadSurahFromNetwork() {
        val currentSurah = _readerState.value.currentSurah ?: return
        val currentSurahNum = currentSurah.number
        _readerState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val freshAyahs = quranRepository.reloadSurahFromNetwork(currentSurahNum)
            if (!freshAyahs.isNullOrEmpty()) {
                val selectedAyah = freshAyahs.firstOrNull()
                _readerState.update { it.copy(
                    currentSurah = currentSurah,
                    ayahs = freshAyahs,
                    selectedAyahForTafsir = selectedAyah,
                    isLoading = false
                ) }
            } else {
                _readerState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectAyahForTafsir(ayah: Ayah) {
        _readerState.update { it.copy(
            selectedAyahForTafsir = ayah,
            isTafsirSheetOpen = true
        ) }
        val surahName = _readerState.value.currentSurah?.nameEnglish
            ?: quranRepository.getSurahByNumber(ayah.surahNumber)?.nameEnglish
            ?: "Al-Fatihah"
        viewModelScope.launch {
            studyRepository.updateReadingPosition(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                surahName = surahName,
                currentProgress = readingProgress.value
            )
        }
        loadTafsirForCurrentAyah()
    }

    fun loadTafsirForCurrentAyah(
        language: String = _readerState.value.tafsirLanguageMode,
        forceRefresh: Boolean = false,
        systemMode: TafsirSystemMode = _readerState.value.tafsirSystemMode
    ) {
        val currentAyah = _readerState.value.selectedAyahForTafsir ?: return
        loadTafsir(
            surahNumber = currentAyah.surahNumber,
            ayahNumber = currentAyah.ayahNumber,
            scholar = _readerState.value.selectedScholar,
            language = language,
            forceRefresh = forceRefresh,
            systemMode = systemMode
        )
    }

    fun refreshTafsirForCurrentAyah() {
        loadTafsirForCurrentAyah(forceRefresh = true)
    }

    fun setTafsirSystemMode(mode: TafsirSystemMode) {
        _readerState.update { it.copy(tafsirSystemMode = mode) }
        val currentAyah = _readerState.value.selectedAyahForTafsir
        if (currentAyah != null) {
            loadTafsir(
                surahNumber = currentAyah.surahNumber,
                ayahNumber = currentAyah.ayahNumber,
                scholar = _readerState.value.selectedScholar,
                language = _readerState.value.tafsirLanguageMode,
                forceRefresh = (mode == TafsirSystemMode.ONLINE_FULL),
                systemMode = mode
            )
        }
    }

    fun loadTafsir(
        surahNumber: Int,
        ayahNumber: Int,
        scholar: ScholarType,
        language: String = "Urdu",
        forceRefresh: Boolean = false,
        systemMode: TafsirSystemMode = _readerState.value.tafsirSystemMode
    ) {
        val quickAyah = _readerState.value.ayahs.find { it.surahNumber == surahNumber && it.ayahNumber == ayahNumber }
            ?: com.example.data.local.QuranOfflineDataLoader.peekCachedAyah(surahNumber, ayahNumber)
            ?: com.example.data.dataset.QuranAyahDataset.bundledVersesBySurah[surahNumber]?.find { it.ayahNumber == ayahNumber }

        tafsirJob?.cancel()

        // Fast O(1) memory cache hit check
        val instantLiveCached = if (!forceRefresh && systemMode == TafsirSystemMode.ONLINE_FULL) {
            quranRepository.getTafsirQuick(surahNumber, ayahNumber, scholar, language)
        } else null

        if (instantLiveCached != null && quickAyah != null) {
            _readerState.update { it.copy(
                selectedAyahForTafsir = quickAyah,
                selectedScholar = scholar,
                tafsirSystemMode = TafsirSystemMode.ONLINE_FULL,
                tafsirLanguageMode = language,
                isTafsirLoading = false,
                currentTafsirText = instantLiveCached,
                isTafsirFromApi = true
            ) }
            val totalAyahs = _readerState.value.currentSurah?.numberOfAyahs ?: 30
            quranRepository.prefetchAdjacentTafsirs(surahNumber, ayahNumber, totalAyahs, scholar, language)
            return
        }

        // Update UI state immediately without blocking the main thread
        if (quickAyah != null) {
            _readerState.update { it.copy(
                selectedAyahForTafsir = quickAyah,
                selectedScholar = scholar,
                tafsirSystemMode = systemMode,
                tafsirLanguageMode = language,
                isTafsirLoading = (systemMode == TafsirSystemMode.ONLINE_FULL)
            ) }
        } else {
            _readerState.update { it.copy(
                selectedScholar = scholar,
                tafsirSystemMode = systemMode,
                tafsirLanguageMode = language,
                isTafsirLoading = true
            ) }
        }

        // Perform all disk I/O, WBW resolution, and API calls off the main UI thread
        tafsirJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val resolvedAyah = quickAyah
                ?: com.example.data.local.QuranOfflineDataLoader.getAyahsForSurah(surahNumber).find { it.ayahNumber == ayahNumber }
                ?: com.example.data.dataset.QuranAyahDataset.getAyahsForSurah(surahNumber).find { it.ayahNumber == ayahNumber }
                ?: Ayah(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    textArabic = "",
                    transliteration = "",
                    translation = "",
                    translationUrdu = ""
                )

            if (systemMode == TafsirSystemMode.OFFLINE_MAIN) {
                val offlineMainText = quranRepository.getOfflineMainTafsir(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    scholar = scholar,
                    language = language
                )
                ensureActive() // user already moved to another ayah/scholar
                _readerState.update { it.copy(
                    selectedAyahForTafsir = resolvedAyah,
                    selectedScholar = scholar,
                    tafsirSystemMode = TafsirSystemMode.OFFLINE_MAIN,
                    tafsirLanguageMode = language,
                    isTafsirLoading = false,
                    currentTafsirText = offlineMainText,
                    isTafsirFromApi = false
                ) }
                return@launch
            }

            // Show instant complete offline preview while live Multi-API Tafseer is fetching
            val instantPreview = quranRepository.getOfflineMainTafsir(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                language = language
            )
            ensureActive()
            _readerState.update { it.copy(
                selectedAyahForTafsir = resolvedAyah,
                selectedScholar = scholar,
                tafsirSystemMode = TafsirSystemMode.ONLINE_FULL,
                tafsirLanguageMode = language,
                isTafsirLoading = true,
                currentTafsirText = instantPreview,
                isTafsirFromApi = false
            ) }

            val result = quranRepository.getTafsirWithSource(
                surahNumber = surahNumber,
                ayahNumber = ayahNumber,
                scholar = scholar,
                language = language,
                forceRefresh = forceRefresh,
                systemMode = TafsirSystemMode.ONLINE_FULL
            )
            // The repository catches every Exception (also CancellationException), so a cancelled
            // request still reaches here — without this check an old ayah's tafsir would replace the new one.
            ensureActive()
            _readerState.update { it.copy(
                selectedAyahForTafsir = resolvedAyah,
                currentTafsirText = result.text,
                isTafsirLoading = false,
                isTafsirFromApi = result.isFromLiveApi
            ) }
            val totalAyahs = _readerState.value.currentSurah?.numberOfAyahs ?: 30
            quranRepository.prefetchAdjacentTafsirs(surahNumber, ayahNumber, totalAyahs, scholar, language)
        }
    }

    // Last full-surah / comparative requests, repeated automatically when the internet comes back
    private var lastFullSurahRequest: Triple<Int, ScholarType, String>? = null
    private var lastComparativeRequest: Triple<Int, Int, String>? = null

    /** Internet is back: replace offline text with the full online tafsir, without the user doing anything. */
    private fun reloadTafsirAfterReconnect() {
        val st = _readerState.value
        if (st.selectedAyahForTafsir != null &&
            st.tafsirSystemMode == TafsirSystemMode.ONLINE_FULL &&
            !st.isTafsirFromApi
        ) {
            loadTafsirForCurrentAyah()
        }
        // Only repeat these when they came back empty while offline — otherwise every WiFi/mobile switch
        // would download a whole surah's tafsir again and waste the user's data.
        if (_fullSurahTafsirs.value.isEmpty()) {
            lastFullSurahRequest?.let { (surah, scholar, lang) -> loadFullSurahTafsirs(surah, scholar, lang) }
        }
        if (_comparativeTafsirs.value.isEmpty()) {
            lastComparativeRequest?.let { (surah, ayah, lang) -> loadComparativeTafsirs(surah, ayah, lang) }
        }
    }

    fun loadFullSurahTafsirs(surahNumber: Int, scholar: ScholarType, language: String = "Urdu", forceRefresh: Boolean = false) {
        lastFullSurahRequest = Triple(surahNumber, scholar, language)
        fullSurahJob?.cancel()
        _isFullSurahTafsirLoading.value = true
        fullSurahJob = viewModelScope.launch {
            try {
                val map = quranRepository.getFullSurahTafsirs(surahNumber, scholar, language, forceRefresh)
                _fullSurahTafsirs.value = map
            } catch (e: Exception) {
                Log.w("QuranViewModel", "Error loading full surah tafsirs: ${e.message}")
            } finally {
                if (isActive) _isFullSurahTafsirLoading.value = false
            }
        }
    }

    fun loadComparativeTafsirs(surahNumber: Int, ayahNumber: Int, language: String = "Urdu", forceRefresh: Boolean = false) {
        lastComparativeRequest = Triple(surahNumber, ayahNumber, language)
        comparativeJob?.cancel()
        _isComparativeLoading.value = true
        comparativeJob = viewModelScope.launch {
            try {
                val results = quranRepository.getComparativeTafsirs(surahNumber, ayahNumber, language, forceRefresh)
                _comparativeTafsirs.value = results
            } catch (e: Exception) {
                Log.w("QuranViewModel", "Error loading comparative tafsirs: ${e.message}")
            } finally {
                if (isActive) _isComparativeLoading.value = false
            }
        }
    }

    fun requestAiScholarlyExegesis() {
        val ayah = _readerState.value.selectedAyahForTafsir ?: return
        val scholar = _readerState.value.selectedScholar
        val language = _readerState.value.tafsirLanguageMode
        _readerState.update { it.copy(isAiGenerating = true) }
        viewModelScope.launch {
            val result = quranRepository.fetchAiScholarTafsir(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                scholar = scholar,
                language = language
            )
            if (!result.isNullOrBlank()) {
                _readerState.update { it.copy(
                    currentTafsirText = result,
                    isTafsirFromApi = false, // AI text is not an authentic API source
                    isAiGenerating = false
                ) }
            } else {
                _readerState.update { it.copy(isAiGenerating = false) }
            }
        }
    }

    fun setTafsirLanguageMode(mode: String) {
        val normalized = if (mode == "Both") _readerState.value.tafsirLanguageMode else mode
        _readerState.update { it.copy(tafsirLanguageMode = normalized) }
        loadTafsirForCurrentAyah(normalized)
    }

    fun navigateAyahInTafsir(delta: Int) {
        val currentAyah = _readerState.value.selectedAyahForTafsir ?: return
        val currentAyahs = _readerState.value.ayahs
        val currentIndex = currentAyahs.indexOfFirst { it.ayahNumber == currentAyah.ayahNumber }
        if (currentIndex != -1) {
            val newIndex = currentIndex + delta
            if (newIndex in currentAyahs.indices) {
                _readerState.update { it.copy(
                    selectedAyahForTafsir = currentAyahs[newIndex]
                ) }
                loadTafsirForCurrentAyah()
            } else if (newIndex >= currentAyahs.size) {
                val nextSurahNum = currentAyah.surahNumber + 1
                if (nextSurahNum <= 114) {
                    navigateSurahInTafsir(nextSurahNum)
                }
            } else if (newIndex < 0) {
                val prevSurahNum = currentAyah.surahNumber - 1
                if (prevSurahNum >= 1) {
                    val surah = quranRepository.getSurahByNumber(prevSurahNum)
                    _readerState.update { it.copy(
                        currentSurah = surah,
                        isLoading = true
                    ) }
                    viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val ayahs = quranRepository.getAyahsForSurah(prevSurahNum)
                        val lastAyah = ayahs.lastOrNull()
                        _readerState.update { it.copy(
                            currentSurah = surah,
                            ayahs = ayahs,
                            selectedAyahForTafsir = lastAyah,
                            isLoading = false
                        ) }
                        loadTafsirForCurrentAyah()
                    }
                }
            }
        }
    }

    fun navigateSurahInTafsir(nextSurahNumber: Int) {
        if (nextSurahNumber !in 1..114) return
        val surah = quranRepository.getSurahByNumber(nextSurahNumber)
        _readerState.update { it.copy(
            currentSurah = surah,
            isLoading = true
        ) }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val ayahs = quranRepository.getAyahsForSurah(nextSurahNumber)
            val firstAyah = ayahs.firstOrNull()
            _readerState.update { it.copy(
                currentSurah = surah,
                ayahs = ayahs,
                selectedAyahForTafsir = firstAyah,
                isLoading = false
            ) }
            loadTafsirForCurrentAyah()
        }
    }

    fun selectScholar(scholar: ScholarType) {
        _readerState.update { it.copy(
            selectedScholar = scholar,
            currentTafsirText = null
        ) }
        loadTafsirForCurrentAyah()
    }

    fun setTafsirSheetOpen(open: Boolean) {
        _readerState.update { it.copy(isTafsirSheetOpen = open) }
        if (open) {
            loadTafsirForCurrentAyah()
        }
    }

    fun toggleTransliteration() {
        _readerState.update { it.copy(
            showTransliteration = !it.showTransliteration
        ) }
    }

    fun toggleKeyLessons() {
        _readerState.update { it.copy(
            showKeyLessons = !it.showKeyLessons
        ) }
    }

    fun adjustFontSize(isArabic: Boolean, increase: Boolean) {
        val delta = if (increase) 2f else -2f
        if (isArabic) {
            val current = _readerState.value.arabicFontSize
            val newSize = (current + delta).coerceIn(18f, 38f)
            _readerState.update { it.copy(arabicFontSize = newSize) }
        } else {
            val current = _readerState.value.translationFontSize
            val newSize = (current + delta).coerceIn(12f, 24f)
            _readerState.update { it.copy(translationFontSize = newSize) }
        }
    }

    fun openNoteDialog(ayah: Ayah) {
        _readerState.update { it.copy(
            isNoteDialogOpen = true,
            noteTargetAyah = ayah
        ) }
    }

    fun closeNoteDialog() {
        _readerState.update { it.copy(
            isNoteDialogOpen = false,
            noteTargetAyah = null
        ) }
    }

    fun saveAyahNote(title: String, content: String, scholar: String) {
        val ayah = _readerState.value.noteTargetAyah ?: return
        val surah = _readerState.value.currentSurah ?: return
        viewModelScope.launch {
            studyRepository.saveNote(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                surahName = surah.nameEnglish,
                title = title,
                content = content,
                scholarMentioned = scholar
            )
            closeNoteDialog()
        }
    }

    fun toggleBookmark(ayah: Ayah, currentlyBookmarked: Boolean) {
        val surah = _readerState.value.currentSurah ?: return
        viewModelScope.launch {
            studyRepository.toggleBookmark(
                surahNumber = ayah.surahNumber,
                ayahNumber = ayah.ayahNumber,
                surahName = surah.nameEnglish,
                arabicText = ayah.textArabic,
                translationText = ayah.translation,
                currentlyBookmarked = currentlyBookmarked
            )
        }
    }

    fun playAyahAudio(ayah: Ayah) {
        audioPlayer.playAyah(ayah.surahNumber, ayah.ayahNumber, ayah.audioUrl)
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.release()
    }
}

