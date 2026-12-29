package com.cdlmaster.app.ui.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardRating
import com.cdlmaster.app.data.model.Lesson
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.ServiceMatrixBundle
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.repository.ExamAnalytics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyViewModel(private val repository: CdlRepository) : ViewModel() {

    val progress: StateFlow<UserProgress> = repository.progressFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProgress()
        )

    val sections: List<ExamSection>
        get() = repository.sections

    val lessons: List<Lesson>
        get() = repository.lessons

    val flashcards: List<Flashcard>
        get() = repository.flashcards

    val serviceMatrix: ServiceMatrixBundle
        get() = repository.serviceMatrix

    fun todayEpochDay(): Long = repository.todayEpochDay()

    fun dueFlashcardCount(progress: UserProgress): Int =
        ExamAnalytics.getDueFlashcardIds(flashcards, progress, todayEpochDay()).size

    fun isFlashcardDue(flashcardId: String, progress: UserProgress): Boolean {
        val today = todayEpochDay()
        val cardProgress = progress.flashcardProgress[flashcardId]
        return when {
            cardProgress != null -> cardProgress.dueEpochDay <= today
            flashcardId in progress.masteredFlashcardIds -> false
            else -> true
        }
    }

    fun getLesson(id: String): Lesson? = repository.getLesson(id)

    fun getSection(id: String): ExamSection? = repository.getSection(id)

    fun getLessonsForSection(id: String): List<Lesson> = repository.getLessonsForSection(id)

    fun getFlashcardsForSection(id: String): List<Flashcard> = repository.getFlashcardsForSection(id)

    fun getQuestionsForLesson(lessonId: String): List<Question> =
        repository.questions.filter { it.relatedLessonId == lessonId }

    fun getQuestionCountForSection(id: String): Int = repository.getQuestionsForSection(id).size

    fun getAdjacentLessons(lessonId: String): Pair<Lesson?, Lesson?> {
        val index = lessons.indexOfFirst { it.id == lessonId }
        if (index == -1) return null to null
        val previous = lessons.getOrNull(index - 1)
        val next = lessons.getOrNull(index + 1)
        return previous to next
    }

    fun toggleLessonCompleted(lessonId: String) {
        viewModelScope.launch {
            repository.toggleLessonCompleted(lessonId)
        }
    }

    fun setLessonCompleted(lessonId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.setLessonCompleted(lessonId, completed)
        }
    }

    fun setFlashcardMastered(flashcardId: String, mastered: Boolean) {
        viewModelScope.launch {
            repository.setFlashcardMastered(flashcardId, mastered)
        }
    }

    fun toggleFlashcardMastered(flashcardId: String) {
        viewModelScope.launch {
            repository.toggleFlashcardMastered(flashcardId)
        }
    }

    fun rateFlashcard(flashcardId: String, rating: FlashcardRating) {
        viewModelScope.launch {
            repository.rateFlashcard(flashcardId, rating)
        }
    }

    fun recordMiniQuizAnswer(questionId: String, isCorrect: Boolean) {
        viewModelScope.launch {
            repository.recordQuestionAnswer(questionId, isCorrect)
        }
    }

    companion object {
        fun provideFactory(repository: CdlRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(StudyViewModel::class.java)) {
                        return StudyViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
