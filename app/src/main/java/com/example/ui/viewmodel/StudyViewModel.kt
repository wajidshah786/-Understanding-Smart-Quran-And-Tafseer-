package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.dataset.LearningDataset
import com.example.data.local.AppDatabase
import com.example.data.local.entity.NoteEntity
import com.example.data.model.QuizQuestion
import com.example.data.model.ThematicTopic
import com.example.data.repository.QuranRepository
import com.example.data.repository.UserStudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuizUiState(
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerSubmitted: Boolean = false,
    val score: Int = 0,
    val isQuizFinished: Boolean = false,
    val selectedCategory: String = "All",
    val quizLength: Int = 8,
    val languageMode: String = "BILINGUAL", // "BILINGUAL", "URDU", "ENGLISH"
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val xpPoints: Int = 0,
    val isHintRevealed: Boolean = false,
    val eliminatedOptions: Set<Int> = emptySet(),
    val fiftyFiftyRemaining: Int = 2,
    val userAnswers: Map<Int, Int> = emptyMap()
)

class StudyViewModel(application: Application) : AndroidViewModel(application) {

    private val quranRepository = QuranRepository()
    private val database = AppDatabase.getInstance(application)
    val studyRepository = UserStudyRepository(database.quranDao())

    val bookmarks = studyRepository.allBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notes = studyRepository.allNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val quizScores = studyRepository.quizScores.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dailyReflection: LearningDataset.DailyReflection = quranRepository.getDailyReflection()
    val thematicTopics: List<ThematicTopic> = quranRepository.getThematicTopics()

    private val _selectedTopic = MutableStateFlow<ThematicTopic?>(null)
    val selectedTopic: StateFlow<ThematicTopic?> = _selectedTopic.asStateFlow()

    private val _quizState = MutableStateFlow(QuizUiState())
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    init {
        startNewQuiz()
    }

    fun selectTopic(topic: ThematicTopic) {
        _selectedTopic.value = topic
    }

    fun clearSelectedTopic() {
        _selectedTopic.value = null
    }

    fun setQuizCategory(category: String) {
        startNewQuiz(category = category, length = _quizState.value.quizLength)
    }

    fun setQuizLength(length: Int) {
        startNewQuiz(category = _quizState.value.selectedCategory, length = length)
    }

    fun setLanguageMode(mode: String) {
        _quizState.value = _quizState.value.copy(languageMode = mode)
    }

    fun revealHint() {
        _quizState.value = _quizState.value.copy(isHintRevealed = true)
    }

    fun useFiftyFiftyLifeline() {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.fiftyFiftyRemaining <= 0 || state.eliminatedOptions.isNotEmpty()) return
        val currentQ = state.questions.getOrNull(state.currentQuestionIndex) ?: return
        val wrongIndices = currentQ.options.indices.filter { it != currentQ.correctIndex }.shuffled().take(2).toSet()
        val clearedSelection = if (state.selectedOptionIndex in wrongIndices) null else state.selectedOptionIndex
        _quizState.value = state.copy(
            eliminatedOptions = wrongIndices,
            fiftyFiftyRemaining = state.fiftyFiftyRemaining - 1,
            selectedOptionIndex = clearedSelection
        )
    }

    fun startNewQuiz(
        category: String = _quizState.value.selectedCategory.ifBlank { "All" },
        length: Int = _quizState.value.quizLength.takeIf { it > 0 } ?: 10
    ) {
        val allQuestions = quranRepository.getQuizQuestions()
        val filtered = if (category == "All") {
            allQuestions
        } else {
            allQuestions.filter {
                it.category.equals(category, ignoreCase = true) ||
                    it.categoryUrdu == category
            }.ifEmpty { allQuestions }
        }
        val questions = filtered
            .shuffled()
            .take(length.coerceAtMost(filtered.size))
            .map { q ->
                if (q.options.size > 1) {
                    val order = q.options.indices.shuffled()
                    val newOptions = order.map { q.options[it] }
                    val newOptionsUrdu = if (q.optionsUrdu.size == q.options.size) {
                        order.map { q.optionsUrdu[it] }
                    } else {
                        q.optionsUrdu
                    }
                    val newCorrect = order.indexOf(q.correctIndex).coerceAtLeast(0)
                    q.copy(
                        options = newOptions,
                        optionsUrdu = newOptionsUrdu,
                        correctIndex = newCorrect
                    )
                } else {
                    q
                }
            }
        _quizState.value = QuizUiState(
            questions = questions,
            currentQuestionIndex = 0,
            selectedOptionIndex = null,
            isAnswerSubmitted = false,
            score = 0,
            isQuizFinished = false,
            selectedCategory = category,
            quizLength = length,
            languageMode = _quizState.value.languageMode,
            currentStreak = 0,
            bestStreak = _quizState.value.bestStreak,
            xpPoints = 0,
            isHintRevealed = false,
            eliminatedOptions = emptySet(),
            fiftyFiftyRemaining = 3,
            userAnswers = emptyMap()
        )
    }

    fun selectQuizOption(optionIndex: Int) {
        val state = _quizState.value
        if (state.isAnswerSubmitted || optionIndex in state.eliminatedOptions) return
        _quizState.value = state.copy(selectedOptionIndex = optionIndex)
    }

    fun submitAnswer() {
        val state = _quizState.value
        if (state.isAnswerSubmitted) return
        val selected = state.selectedOptionIndex ?: return
        val currentQ = state.questions.getOrNull(state.currentQuestionIndex) ?: return

        val isCorrect = selected == currentQ.correctIndex
        val newScore = if (isCorrect) state.score + 1 else state.score
        val newStreak = if (isCorrect) state.currentStreak + 1 else 0
        val newBestStreak = maxOf(state.bestStreak, newStreak)
        val earnedXp = if (isCorrect) {
            val base = if (state.isHintRevealed) 15 else 25
            base + (newStreak * 5)
        } else 5

        _quizState.value = state.copy(
            isAnswerSubmitted = true,
            score = newScore,
            currentStreak = newStreak,
            bestStreak = newBestStreak,
            xpPoints = state.xpPoints + earnedXp,
            userAnswers = state.userAnswers + (state.currentQuestionIndex to selected)
        )
    }

    fun nextQuestion() {
        val state = _quizState.value
        val nextIndex = state.currentQuestionIndex + 1

        if (nextIndex < state.questions.size) {
            _quizState.value = state.copy(
                currentQuestionIndex = nextIndex,
                selectedOptionIndex = null,
                isAnswerSubmitted = false,
                isHintRevealed = false,
                eliminatedOptions = emptySet()
            )
        } else {
            // Finish Quiz
            _quizState.value = state.copy(isQuizFinished = true)
            viewModelScope.launch {
                studyRepository.recordQuizScore(
                    score = state.score,
                    totalQuestions = state.questions.size,
                    category = if (state.selectedCategory == "All") "Comprehensive Tafsir & Quran Quiz" else state.selectedCategory
                )
            }
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            studyRepository.deleteNote(note)
        }
    }
}

