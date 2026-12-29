package com.cdlmaster.app.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cdlmaster.app.data.model.ExamQuestionSnapshot
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.model.SectionScore
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.repository.SectionMastery
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class QuizSessionUiState(
    val isActive: Boolean = false,
    val isFinished: Boolean = false,
    val mode: QuizMode = QuizMode.QUICK_10,
    val sectionId: String? = null,
    val modeLabel: String = QuizMode.QUICK_10.displayNameJa,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<String, Set<Int>> = emptyMap(),
    val revealedQuestionIds: Set<String> = emptySet(),
    val flaggedQuestionIds: Set<String> = emptySet(),
    val eliminatedOptions: Map<String, Set<Int>> = emptyMap(),
    val remainingSeconds: Int? = null,
    val elapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isAutoSubmitted: Boolean = false
) {
    val currentQuestion: Question?
        get() = questions.getOrNull(currentIndex)

    val totalQuestions: Int
        get() = questions.size

    val answeredCount: Int
        get() = questions.count { answers[it.id]?.isNotEmpty() == true }

    val unansweredCount: Int
        get() = (totalQuestions - answeredCount).coerceAtLeast(0)

    val flaggedCount: Int
        get() = questions.count { it.id in flaggedQuestionIds }

    val currentSelection: Set<Int>
        get() = currentQuestion?.let { answers[it.id] }.orEmpty()

    val currentEliminated: Set<Int>
        get() = currentQuestion?.let { eliminatedOptions[it.id] }.orEmpty()

    val isCurrentRevealed: Boolean
        get() = currentQuestion?.id in revealedQuestionIds

    val isCurrentFlagged: Boolean
        get() = currentQuestion?.id in flaggedQuestionIds

    val isLastQuestion: Boolean
        get() = questions.isNotEmpty() && currentIndex == questions.lastIndex
}

data class QuestionResultItem(
    val index: Int,
    val question: Question,
    val selectedIndices: Set<Int>,
    val isCorrect: Boolean,
    val isFlagged: Boolean,
    val isAnswered: Boolean
)

data class QuizResultUiState(
    val mode: QuizMode,
    val modeLabel: String,
    val sectionId: String?,
    val totalQuestions: Int,
    val correctCount: Int,
    val answeredCount: Int,
    val elapsedSeconds: Int,
    val passed: Boolean,
    val isAutoSubmitted: Boolean,
    val sectionBreakdown: Map<String, SectionScore>,
    val items: List<QuestionResultItem>,
    val isHistoryView: Boolean = false
) {
    val scorePercent: Int
        get() = if (totalQuestions > 0) ((correctCount * 100f) / totalQuestions).toInt() else 0

    val wrongCount: Int
        get() = items.count { !it.isCorrect }

    val flaggedCount: Int
        get() = items.count { it.isFlagged }

    val wrongQuestions: List<Question>
        get() = items.filter { !it.isCorrect }.map { it.question }
}

class QuizViewModel(
    private val repository: CdlRepository,
    private val autoStartTimer: Boolean = true
) : ViewModel() {

    private val initialProgress: UserProgress = run {
        val sourceFlow = repository.progressFlow
        if (sourceFlow is StateFlow<*>) {
            (sourceFlow.value as? UserProgress) ?: UserProgress()
        } else {
            UserProgress()
        }
    }

    val progressFlow: StateFlow<UserProgress> = repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = initialProgress
    )

    private val _sessionState = MutableStateFlow(QuizSessionUiState())
    val sessionState: StateFlow<QuizSessionUiState> = _sessionState.asStateFlow()

    private val _resultState = MutableStateFlow<QuizResultUiState?>(null)
    val resultState: StateFlow<QuizResultUiState?> = _resultState.asStateFlow()

    val sections: List<ExamSection>
        get() = repository.sections

    val questions: List<Question>
        get() = repository.questions

    val weakCount: Int
        get() = weakCountFor(progressFlow.value)

    val bookmarkCount: Int
        get() = bookmarkCountFor(progressFlow.value)

    val unseenCount: Int
        get() = unseenCountFor(progressFlow.value)

    private var timerJob: Job? = null
    private val recordedQuestionIds = mutableSetOf<String>()
    private var resumedFromSavedSession: Boolean = false

    fun getSection(sectionId: String): ExamSection? = repository.getSection(sectionId)

    fun weakCountFor(progress: UserProgress): Int =
        ExamAnalytics.getWeakQuestionIds(repository.questions, progress).size

    fun bookmarkCountFor(progress: UserProgress): Int =
        repository.questions.count { it.id in progress.bookmarkedQuestionIds }

    fun unseenCountFor(progress: UserProgress): Int =
        ExamAnalytics.getUnseenQuestionIds(repository.questions, progress).size

    fun getSectionMastery(sectionId: String, progress: UserProgress): SectionMastery =
        ExamAnalytics.calculateSectionMastery(
            sectionId = sectionId,
            lessons = repository.lessons,
            flashcards = repository.flashcards,
            questions = repository.questions,
            progress = progress
        )

    fun startQuiz(
        mode: QuizMode,
        sectionId: String? = null,
        difficulty: QuestionDifficulty? = null
    ): Boolean {
        val latestProgress = progressFlow.value
        val generated = repository.generateQuizQuestions(
            mode = mode,
            progress = latestProgress,
            sectionId = sectionId,
            difficulty = difficulty
        )
        if (generated.isEmpty()) return false

        // Keep canonical option order for mock exams so saved-session resume and
        // ExamQuestionSnapshot history replay always match exact option indices.
        val prepared = if (latestProgress.shuffleOptionsEnabled && !mode.isMockExam) {
            generated.map { ExamAnalytics.shuffleQuestionOptions(it) }
        } else {
            generated
        }

        val label = when {
            mode == QuizMode.SECTION_DRILL && sectionId != null -> {
                val section = repository.getSection(sectionId)
                val base = if (section != null) "${section.id} ${section.shortTitleJa}" else mode.displayNameJa
                if (difficulty != null) "$base・${difficulty.labelJa}" else base
            }
            difficulty != null && !mode.isMockExam -> "${mode.displayNameJa}・${difficulty.labelJa}"
            else -> mode.displayNameJa
        }

        resumedFromSavedSession = false
        beginSession(
            mode = mode,
            sectionId = sectionId,
            modeLabel = label,
            quizQuestions = prepared
        )
        return true
    }

    fun startCustomQuiz(label: String, customQuestions: List<Question>): Boolean {
        if (customQuestions.isEmpty()) return false
        val latestProgress = progressFlow.value
        val prepared = if (latestProgress.shuffleOptionsEnabled) {
            customQuestions.map { ExamAnalytics.shuffleQuestionOptions(it) }
        } else {
            customQuestions
        }

        resumedFromSavedSession = false
        beginSession(
            mode = QuizMode.CUSTOM_DRILL,
            sectionId = null,
            modeLabel = label.ifBlank { QuizMode.CUSTOM_DRILL.displayNameJa },
            quizQuestions = prepared
        )
        return true
    }

    fun startRetryWrong(): Boolean {
        val wrong = _resultState.value?.wrongQuestions.orEmpty()
        if (wrong.isEmpty()) return false
        val latestProgress = progressFlow.value
        val prepared = if (latestProgress.shuffleOptionsEnabled) {
            wrong.map { ExamAnalytics.shuffleQuestionOptions(it) }
        } else {
            wrong
        }

        resumedFromSavedSession = false
        beginSession(
            mode = QuizMode.RETRY_WRONG,
            sectionId = _resultState.value?.sectionId,
            modeLabel = QuizMode.RETRY_WRONG.displayNameJa,
            quizQuestions = prepared
        )
        return true
    }

    fun resumeSavedQuiz(): Boolean {
        val saved = progressFlow.value.savedQuizSession ?: return false
        val restoredQuestions = saved.questionIds.mapNotNull { repository.getQuestion(it) }
        if (restoredQuestions.isEmpty()) return false

        val questionById = restoredQuestions.associateBy { it.id }
        val restoredAnswers = saved.answers.mapNotNull { (questionId, indices) ->
            val question = questionById[questionId] ?: return@mapNotNull null
            val validIndices = indices.filter { it in question.options.indices }.toSet()
            if (validIndices.isEmpty()) null else questionId to validIndices
        }.toMap()
        val restoredEliminated = saved.eliminatedOptions.mapNotNull { (questionId, indices) ->
            val question = questionById[questionId] ?: return@mapNotNull null
            val validIndices = indices.filter { it in question.options.indices }.toSet()
            if (validIndices.isEmpty()) null else questionId to validIndices
        }.toMap()
        val restoredFlags = saved.flaggedQuestionIds.filter { it in questionById }.toSet()

        cancelTimer()
        recordedQuestionIds.clear()
        _resultState.value = null
        resumedFromSavedSession = true
        _sessionState.value = QuizSessionUiState(
            isActive = true,
            isFinished = false,
            mode = saved.mode,
            sectionId = saved.sectionId,
            modeLabel = saved.modeLabel,
            questions = restoredQuestions,
            currentIndex = saved.currentIndex.coerceIn(0, restoredQuestions.lastIndex),
            answers = restoredAnswers,
            revealedQuestionIds = emptySet(),
            flaggedQuestionIds = restoredFlags,
            eliminatedOptions = restoredEliminated,
            remainingSeconds = saved.remainingSeconds?.coerceAtLeast(0),
            elapsedSeconds = saved.elapsedSeconds.coerceAtLeast(0),
            isPaused = false,
            isAutoSubmitted = false
        )
        if (autoStartTimer) {
            startTimer()
        }
        return true
    }

    fun discardSavedQuiz() {
        viewModelScope.launch {
            repository.clearSavedQuiz()
        }
    }

    fun saveAndPauseMockExam() {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished) return

        val saved = SavedQuizSession(
            mode = snapshot.mode,
            sectionId = snapshot.sectionId,
            modeLabel = snapshot.modeLabel,
            questionIds = snapshot.questions.map { it.id },
            currentIndex = snapshot.currentIndex,
            answers = snapshot.answers.filterValues { it.isNotEmpty() },
            flaggedQuestionIds = snapshot.flaggedQuestionIds,
            eliminatedOptions = snapshot.eliminatedOptions.filterValues { it.isNotEmpty() },
            remainingSeconds = snapshot.remainingSeconds,
            elapsedSeconds = snapshot.elapsedSeconds,
            savedAtEpochMs = repository.currentTimeMs()
        )

        cancelTimer()
        recordedQuestionIds.clear()
        resumedFromSavedSession = false
        _sessionState.value = QuizSessionUiState()

        viewModelScope.launch {
            repository.saveInProgressQuiz(saved)
        }
    }

    fun togglePauseTimer() {
        _sessionState.update { state ->
            if (!state.isActive || state.isFinished) state else state.copy(isPaused = !state.isPaused)
        }
    }

    fun selectOption(optionIndex: Int) {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished || snapshot.isPaused) return
        val question = snapshot.currentQuestion ?: return
        if (optionIndex !in question.options.indices) return
        if (question.id in snapshot.revealedQuestionIds) return

        val current = snapshot.answers[question.id].orEmpty()
        val updated = if (!question.isMultiSelect || question.selectCount <= 1) {
            setOf(optionIndex)
        } else {
            when {
                optionIndex in current -> current - optionIndex
                current.size < question.selectCount -> current + optionIndex
                else -> current
            }
        }

        val currentEliminated = snapshot.eliminatedOptions[question.id].orEmpty()
        val updatedEliminatedMap = if (optionIndex in updated && optionIndex in currentEliminated) {
            val nextEliminated = currentEliminated - optionIndex
            if (nextEliminated.isEmpty()) {
                snapshot.eliminatedOptions - question.id
            } else {
                snapshot.eliminatedOptions + (question.id to nextEliminated)
            }
        } else {
            snapshot.eliminatedOptions
        }

        _sessionState.update { state ->
            state.copy(
                answers = state.answers + (question.id to updated),
                eliminatedOptions = updatedEliminatedMap
            )
        }
    }

    fun toggleEliminateOption(optionIndex: Int) {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished || snapshot.isPaused) return
        val question = snapshot.currentQuestion ?: return
        if (optionIndex !in question.options.indices) return
        if (question.id in snapshot.revealedQuestionIds) return

        _sessionState.update { state ->
            val currentEliminated = state.eliminatedOptions[question.id].orEmpty()
            val eliminating = optionIndex !in currentEliminated
            val nextEliminated = if (eliminating) {
                currentEliminated + optionIndex
            } else {
                currentEliminated - optionIndex
            }
            val nextEliminatedMap = if (nextEliminated.isEmpty()) {
                state.eliminatedOptions - question.id
            } else {
                state.eliminatedOptions + (question.id to nextEliminated)
            }

            // If eliminating an option that is currently selected, unselect it cleanly.
            val nextAnswersMap = if (eliminating) {
                val currentSelection = state.answers[question.id].orEmpty()
                if (optionIndex in currentSelection) {
                    val trimmed = currentSelection - optionIndex
                    if (trimmed.isEmpty()) {
                        state.answers - question.id
                    } else {
                        state.answers + (question.id to trimmed)
                    }
                } else {
                    state.answers
                }
            } else {
                state.answers
            }

            state.copy(
                answers = nextAnswersMap,
                eliminatedOptions = nextEliminatedMap
            )
        }
    }

    fun submitCurrentAnswer() {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished || snapshot.isPaused) return
        if (!snapshot.mode.immediateFeedback) return
        val question = snapshot.currentQuestion ?: return
        if (question.id in snapshot.revealedQuestionIds) return

        val selected = snapshot.answers[question.id].orEmpty()
        if (selected.isEmpty()) return

        val isCorrect = ExamAnalytics.gradeQuestion(question, selected)
        _sessionState.update { state ->
            state.copy(revealedQuestionIds = state.revealedQuestionIds + question.id)
        }

        if (recordedQuestionIds.add(question.id)) {
            viewModelScope.launch {
                repository.recordQuestionAnswer(question.id, isCorrect)
            }
        }
    }

    fun toggleFlagCurrent() {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished) return
        val question = snapshot.currentQuestion ?: return

        _sessionState.update { state ->
            val updated = if (question.id in state.flaggedQuestionIds) {
                state.flaggedQuestionIds - question.id
            } else {
                state.flaggedQuestionIds + question.id
            }
            state.copy(flaggedQuestionIds = updated)
        }
    }

    fun toggleBookmarkCurrent() {
        val questionId = _sessionState.value.currentQuestion?.id ?: return
        toggleBookmark(questionId)
    }

    fun toggleBookmark(questionId: String) {
        viewModelScope.launch {
            repository.toggleBookmark(questionId)
        }
    }

    fun nextQuestion() {
        _sessionState.update { state ->
            if (!state.isActive || state.isFinished || state.isPaused || state.questions.isEmpty()) {
                state
            } else {
                val nextIndex = (state.currentIndex + 1).coerceAtMost(state.questions.lastIndex)
                state.copy(currentIndex = nextIndex)
            }
        }
    }

    fun previousQuestion() {
        _sessionState.update { state ->
            if (!state.isActive || state.isFinished || state.isPaused || state.questions.isEmpty()) {
                state
            } else {
                val prevIndex = (state.currentIndex - 1).coerceAtLeast(0)
                state.copy(currentIndex = prevIndex)
            }
        }
    }

    fun jumpToQuestion(index: Int) {
        _sessionState.update { state ->
            if (!state.isActive || state.isFinished || state.isPaused || state.questions.isEmpty()) {
                state
            } else {
                state.copy(currentIndex = index.coerceIn(0, state.questions.lastIndex))
            }
        }
    }

    fun openHistoryRecord(record: MockExamRecord): Boolean {
        if (record.questionSnapshots.isEmpty()) return false
        val items = mutableListOf<QuestionResultItem>()
        for (snapshot in record.questionSnapshots) {
            val question = repository.getQuestion(snapshot.questionId) ?: continue
            val validSelected = snapshot.selectedIndices
                .filter { it in question.options.indices }
                .toSet()
            items.add(
                QuestionResultItem(
                    index = items.size,
                    question = question,
                    selectedIndices = validSelected,
                    isCorrect = snapshot.isCorrect,
                    isFlagged = snapshot.isFlagged,
                    isAnswered = validSelected.isNotEmpty()
                )
            )
        }
        if (items.isEmpty()) return false

        val breakdown = record.sectionBreakdown.ifEmpty {
            items.groupBy { it.question.sectionId }
                .mapValues { (_, sectionItems) ->
                    SectionScore(
                        correct = sectionItems.count { it.isCorrect },
                        total = sectionItems.size
                    )
                }
        }

        _resultState.value = QuizResultUiState(
            mode = record.mode,
            modeLabel = record.modeLabel,
            sectionId = record.sectionId,
            totalQuestions = items.size,
            correctCount = items.count { it.isCorrect },
            answeredCount = items.count { it.isAnswered },
            elapsedSeconds = record.durationSeconds,
            passed = record.passed,
            isAutoSubmitted = false,
            sectionBreakdown = breakdown,
            items = items,
            isHistoryView = true
        )
        return true
    }

    fun finishQuiz() {
        finishQuizInternal(isAutoSubmitted = false)
    }

    fun abandonQuiz() {
        val shouldClearSaved = resumedFromSavedSession
        cancelTimer()
        recordedQuestionIds.clear()
        resumedFromSavedSession = false
        _sessionState.value = QuizSessionUiState()
        if (shouldClearSaved) {
            viewModelScope.launch {
                repository.clearSavedQuiz()
            }
        }
    }

    fun clearResult() {
        _resultState.value = null
    }

    override fun onCleared() {
        cancelTimer()
        super.onCleared()
    }

    private fun beginSession(
        mode: QuizMode,
        sectionId: String?,
        modeLabel: String,
        quizQuestions: List<Question>
    ) {
        cancelTimer()
        recordedQuestionIds.clear()
        _resultState.value = null
        _sessionState.value = QuizSessionUiState(
            isActive = true,
            isFinished = false,
            mode = mode,
            sectionId = sectionId,
            modeLabel = modeLabel,
            questions = quizQuestions,
            currentIndex = 0,
            answers = emptyMap(),
            revealedQuestionIds = emptySet(),
            flaggedQuestionIds = emptySet(),
            eliminatedOptions = emptyMap(),
            remainingSeconds = mode.timeLimitSeconds,
            elapsedSeconds = 0,
            isPaused = false,
            isAutoSubmitted = false
        )
        if (autoStartTimer) {
            startTimer()
        }
    }

    private fun startTimer() {
        cancelTimer()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val snapshot = _sessionState.value
                if (!snapshot.isActive || snapshot.isFinished) break
                if (snapshot.isPaused) continue

                val nextElapsed = snapshot.elapsedSeconds + 1
                val remaining = snapshot.remainingSeconds
                if (remaining != null) {
                    val nextRemaining = (remaining - 1).coerceAtLeast(0)
                    _sessionState.update { state ->
                        if (state.isPaused) state else state.copy(
                            elapsedSeconds = nextElapsed,
                            remainingSeconds = nextRemaining
                        )
                    }
                    if (nextRemaining == 0) {
                        finishQuizInternal(isAutoSubmitted = true)
                        break
                    }
                } else {
                    _sessionState.update { state ->
                        if (state.isPaused) state else state.copy(elapsedSeconds = nextElapsed)
                    }
                }
            }
        }
    }

    private fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun canonicalizeSelectedIndices(
        question: Question,
        displayedSelected: Set<Int>
    ): Set<Int>? {
        val canonical = repository.getQuestion(question.id) ?: return null
        if (canonical.options == question.options) return displayedSelected
        // Map unique shuffled option texts back to canonical indices for history replay.
        if (canonical.options.distinct().size != canonical.options.size) return null
        val indexByText = canonical.options.withIndex().associate { (idx, text) -> text to idx }
        val mapped = displayedSelected.mapNotNull { selectedIdx ->
            question.options.getOrNull(selectedIdx)?.let { indexByText[it] }
        }.toSet()
        return if (mapped.size == displayedSelected.size) mapped else null
    }

    private fun finishQuizInternal(isAutoSubmitted: Boolean) {
        val snapshot = _sessionState.value
        if (!snapshot.isActive || snapshot.isFinished) return

        cancelTimer()
        val clearSavedAfterFinish = snapshot.mode.isMockExam || resumedFromSavedSession
        resumedFromSavedSession = false

        val items = snapshot.questions.mapIndexed { index, question ->
            val selected = snapshot.answers[question.id].orEmpty()
            val isAnswered = selected.isNotEmpty()
            val isCorrect = ExamAnalytics.gradeQuestion(question, selected)
            QuestionResultItem(
                index = index,
                question = question,
                selectedIndices = selected,
                isCorrect = isCorrect,
                isFlagged = question.id in snapshot.flaggedQuestionIds,
                isAnswered = isAnswered
            )
        }

        val totalQuestions = items.size
        val correctCount = items.count { it.isCorrect }
        val answeredCount = items.count { it.isAnswered }
        val scorePercent = if (totalQuestions > 0) {
            ((correctCount * 100f) / totalQuestions).toInt()
        } else {
            0
        }
        val passed = totalQuestions > 0 && scorePercent >= ExamAnalytics.PASSING_SCORE_PERCENT

        val sectionBreakdown = items
            .groupBy { it.question.sectionId }
            .mapValues { (_, sectionItems) ->
                SectionScore(
                    correct = sectionItems.count { it.isCorrect },
                    total = sectionItems.size
                )
            }

        // Only record answers not already saved during immediate-feedback drill submission.
        val unrecordedResults = items
            .filter { it.isAnswered && recordedQuestionIds.add(it.question.id) }
            .map { it.question.id to it.isCorrect }

        val questionSnapshots = buildList {
            for (item in items) {
                val canonicalSelected = canonicalizeSelectedIndices(item.question, item.selectedIndices)
                    ?: run {
                        clear()
                        return@buildList
                    }
                add(
                    ExamQuestionSnapshot(
                        questionId = item.question.id,
                        selectedIndices = canonicalSelected,
                        isCorrect = item.isCorrect,
                        isFlagged = item.isFlagged
                    )
                )
            }
        }

        val result = QuizResultUiState(
            mode = snapshot.mode,
            modeLabel = snapshot.modeLabel,
            sectionId = snapshot.sectionId,
            totalQuestions = totalQuestions,
            correctCount = correctCount,
            answeredCount = answeredCount,
            elapsedSeconds = snapshot.elapsedSeconds,
            passed = passed,
            isAutoSubmitted = isAutoSubmitted,
            sectionBreakdown = sectionBreakdown,
            items = items,
            isHistoryView = false
        )

        _resultState.value = result
        _sessionState.update { state ->
            state.copy(
                isActive = false,
                isFinished = true,
                isPaused = false,
                isAutoSubmitted = isAutoSubmitted
            )
        }

        val shouldSaveRecord = totalQuestions > 0 && (snapshot.mode.isMockExam || answeredCount > 0)
        if (unrecordedResults.isNotEmpty() || shouldSaveRecord || clearSavedAfterFinish) {
            val timestamp = repository.currentTimeMs()
            val record = if (shouldSaveRecord) {
                MockExamRecord(
                    id = UUID.randomUUID().toString(),
                    modeLabel = snapshot.modeLabel,
                    mode = snapshot.mode,
                    sectionId = snapshot.sectionId,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    durationSeconds = snapshot.elapsedSeconds,
                    timestampEpochMs = timestamp,
                    passed = passed,
                    sectionBreakdown = sectionBreakdown,
                    questionSnapshots = questionSnapshots
                )
            } else {
                null
            }
            viewModelScope.launch {
                if (unrecordedResults.isNotEmpty()) {
                    repository.recordQuestionAnswers(unrecordedResults)
                }
                if (record != null) {
                    repository.recordMockExamResult(record)
                }
                if (clearSavedAfterFinish) {
                    repository.clearSavedQuiz()
                }
            }
        }
    }

    companion object {
        fun provideFactory(repository: CdlRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(QuizViewModel::class.java)) {
                        return QuizViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
