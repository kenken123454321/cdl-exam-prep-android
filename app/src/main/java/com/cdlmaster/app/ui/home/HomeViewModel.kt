package com.cdlmaster.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.repository.SectionMastery
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReadinessStatus(val labelJa: String, val messageJa: String) {
    PASS_READY(
        labelJa = "合格圏内！",
        messageJa = "合格目安に到達しています。模擬試験で時間配分まで仕上げましょう。"
    ),
    CLOSE(
        labelJa = "あと一歩",
        messageJa = "基礎が定着してきました。苦手分野を重点的に補強しましょう。"
    ),
    FOUNDATION(
        labelJa = "基礎固め中",
        messageJa = "まずは主要レッスンと今日の10問で着実に土台を作りましょう。"
    )
}

data class SectionOverviewUi(
    val section: ExamSection,
    val mastery: SectionMastery
)

data class HomeUiState(
    val readinessScore: Int = 0,
    val readinessStatus: ReadinessStatus = ReadinessStatus.FOUNDATION,
    val streakDays: Int = 0,
    val attemptedQuestions: Int = 0,
    val totalQuestions: Int = 0,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val masteredFlashcards: Int = 0,
    val totalFlashcards: Int = 0,
    val dueFlashcardCount: Int = 0,
    val weakQuestionCount: Int = 0,
    val todayAnsweredCount: Int = 0,
    val dailyGoalQuestions: Int = 15,
    val targetExamEpochDay: Long? = null,
    val daysUntilExam: Int? = null,
    val savedQuizSession: SavedQuizSession? = null,
    val sectionOverviews: List<SectionOverviewUi> = emptyList(),
    val recommendedSection: SectionOverviewUi? = null,
    val allSectionsStrong: Boolean = false
)

class HomeViewModel(
    private val repository: CdlRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = repository.progressFlow
        .map(::buildUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = buildUiState(UserProgress())
        )

    fun setTargetExamDaysFromToday(daysFromToday: Int?) {
        viewModelScope.launch {
            val epochDay = daysFromToday?.let { repository.todayEpochDay() + it.toLong() }
            repository.setTargetExamEpochDay(epochDay)
        }
    }

    fun discardSavedQuiz() {
        viewModelScope.launch {
            repository.clearSavedQuiz()
        }
    }

    private fun buildUiState(progress: UserProgress): HomeUiState {
        val today = repository.todayEpochDay()
        val sectionOverviews = repository.sections.map { section ->
            val mastery = ExamAnalytics.calculateSectionMastery(
                sectionId = section.id,
                lessons = repository.lessons,
                flashcards = repository.flashcards,
                questions = repository.questions,
                progress = progress
            )
            SectionOverviewUi(section = section, mastery = mastery)
        }

        val readinessScore = ExamAnalytics.calculateWeightedReadiness(
            sections = repository.sections,
            lessons = repository.lessons,
            flashcards = repository.flashcards,
            questions = repository.questions,
            progress = progress
        )

        val readinessStatus = when {
            readinessScore >= ExamAnalytics.PASSING_SCORE_PERCENT -> ReadinessStatus.PASS_READY
            readinessScore >= 40 -> ReadinessStatus.CLOSE
            else -> ReadinessStatus.FOUNDATION
        }

        val allSectionsStrong = sectionOverviews.isNotEmpty() &&
            sectionOverviews.all { it.mastery.masteryPercent >= STRONG_SECTION_THRESHOLD }

        val recommendedSection = if (allSectionsStrong) {
            null
        } else {
            sectionOverviews.minWithOrNull(
                compareBy<SectionOverviewUi> { it.mastery.masteryScore }
                    .thenByDescending { it.section.weightPercent }
                    .thenBy { it.section.number }
            )
        }

        val attemptedQuestions = sectionOverviews.sumOf { it.mastery.attemptedQuestions }
        val completedLessons = sectionOverviews.sumOf { it.mastery.completedLessons }
        val masteredFlashcards = sectionOverviews.sumOf { it.mastery.masteredFlashcards }
        val dueFlashcardCount = ExamAnalytics.getDueFlashcardIds(
            flashcards = repository.flashcards,
            progress = progress,
            todayEpochDay = today
        ).size
        val weakQuestionCount = ExamAnalytics.getWeakQuestionIds(
            questions = repository.questions,
            progress = progress
        ).size
        val todayAnsweredCount = ExamAnalytics.getTodayAnsweredCount(
            progress = progress,
            todayEpochDay = today
        )
        val daysUntilExam = ExamAnalytics.daysUntilExam(
            targetExamEpochDay = progress.targetExamEpochDay,
            todayEpochDay = today
        )

        return HomeUiState(
            readinessScore = readinessScore,
            readinessStatus = readinessStatus,
            streakDays = progress.studyStreakDays,
            attemptedQuestions = attemptedQuestions,
            totalQuestions = repository.questions.size,
            completedLessons = completedLessons,
            totalLessons = repository.lessons.size,
            masteredFlashcards = masteredFlashcards,
            totalFlashcards = repository.flashcards.size,
            dueFlashcardCount = dueFlashcardCount,
            weakQuestionCount = weakQuestionCount,
            todayAnsweredCount = todayAnsweredCount,
            dailyGoalQuestions = progress.dailyGoalQuestions.coerceAtLeast(1),
            targetExamEpochDay = progress.targetExamEpochDay,
            daysUntilExam = daysUntilExam,
            savedQuizSession = progress.savedQuizSession,
            sectionOverviews = sectionOverviews,
            recommendedSection = recommendedSection,
            allSectionsStrong = allSectionsStrong
        )
    }

    companion object {
        private const val STRONG_SECTION_THRESHOLD = 80

        fun provideFactory(repository: CdlRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return HomeViewModel(repository) as T
                }
            }
        }
    }
}
