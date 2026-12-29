package com.cdlmaster.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.ThemePreference
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.repository.SectionMastery
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SectionStatsUi(
    val section: ExamSection,
    val mastery: SectionMastery
)

data class StatsUiState(
    val readinessScore: Int = 0,
    val totalAttempts: Int = 0,
    val totalCorrectAttempts: Int = 0,
    val totalAccuracyPercent: Int = 0,
    val attemptedQuestions: Int = 0,
    val totalQuestions: Int = 0,
    val completedLessons: Int = 0,
    val totalLessons: Int = 0,
    val masteredFlashcards: Int = 0,
    val totalFlashcards: Int = 0,
    val bookmarkedCount: Int = 0,
    val weakQuestionCount: Int = 0,
    val studyStreakDays: Int = 0,
    val todayAnsweredCount: Int = 0,
    val weeklyTotalAnswered: Int = 0,
    val last7DaysActivity: List<Pair<Long, Int>> = emptyList(),
    val dailyGoalQuestions: Int = 15,
    val shuffleOptionsEnabled: Boolean = true,
    val targetExamEpochDay: Long? = null,
    val daysUntilExam: Int? = null,
    val sectionStats: List<SectionStatsUi> = emptyList(),
    val examHistory: List<MockExamRecord> = emptyList(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM
)

class StatsViewModel(
    private val repository: CdlRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = repository.progressFlow
        .map(::buildUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = buildUiState(UserProgress())
        )

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            repository.setThemePreference(preference)
        }
    }

    fun setDailyGoalQuestions(goal: Int) {
        viewModelScope.launch {
            repository.setDailyGoalQuestions(goal)
        }
    }

    fun setShuffleOptionsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShuffleOptionsEnabled(enabled)
        }
    }

    fun setTargetExamDaysFromToday(daysFromToday: Int?) {
        viewModelScope.launch {
            val epochDay = daysFromToday?.let { repository.todayEpochDay() + it.toLong() }
            repository.setTargetExamEpochDay(epochDay)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress(preserveTheme = true)
        }
    }

    private fun buildUiState(progress: UserProgress): StatsUiState {
        val today = repository.todayEpochDay()
        val sectionStats = repository.sections.map { section ->
            SectionStatsUi(
                section = section,
                mastery = ExamAnalytics.calculateSectionMastery(
                    sectionId = section.id,
                    lessons = repository.lessons,
                    flashcards = repository.flashcards,
                    questions = repository.questions,
                    progress = progress
                )
            )
        }

        val readinessScore = ExamAnalytics.calculateWeightedReadiness(
            sections = repository.sections,
            lessons = repository.lessons,
            flashcards = repository.flashcards,
            questions = repository.questions,
            progress = progress
        )

        val totalAttempts = progress.questionAttempts.values.sumOf { it.totalAttempts }
        val totalCorrectAttempts = progress.questionAttempts.values.sumOf { it.correctAttempts }
        val totalAccuracyPercent = if (totalAttempts > 0) {
            ((totalCorrectAttempts * 100f) / totalAttempts).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val validLessonIds = repository.lessons.map { it.id }.toSet()
        val validFlashcardIds = repository.flashcards.map { it.id }.toSet()
        val validQuestionIds = repository.questions.map { it.id }.toSet()

        val completedLessons = progress.completedLessonIds.count { it in validLessonIds }
        val masteredFlashcards = progress.masteredFlashcardIds.count { it in validFlashcardIds }
        val bookmarkedCount = progress.bookmarkedQuestionIds.count { it in validQuestionIds }
        val attemptedQuestions = sectionStats.sumOf { it.mastery.attemptedQuestions }
        val weakQuestionCount = ExamAnalytics.getWeakQuestionIds(
            questions = repository.questions,
            progress = progress
        ).size
        val last7DaysActivity = ExamAnalytics.getLast7DaysActivity(
            progress = progress,
            todayEpochDay = today
        )
        val todayAnsweredCount = ExamAnalytics.getTodayAnsweredCount(
            progress = progress,
            todayEpochDay = today
        )
        val daysUntilExam = ExamAnalytics.daysUntilExam(
            targetExamEpochDay = progress.targetExamEpochDay,
            todayEpochDay = today
        )

        return StatsUiState(
            readinessScore = readinessScore,
            totalAttempts = totalAttempts,
            totalCorrectAttempts = totalCorrectAttempts,
            totalAccuracyPercent = totalAccuracyPercent,
            attemptedQuestions = attemptedQuestions,
            totalQuestions = repository.questions.size,
            completedLessons = completedLessons,
            totalLessons = repository.lessons.size,
            masteredFlashcards = masteredFlashcards,
            totalFlashcards = repository.flashcards.size,
            bookmarkedCount = bookmarkedCount,
            weakQuestionCount = weakQuestionCount,
            studyStreakDays = progress.studyStreakDays,
            todayAnsweredCount = todayAnsweredCount,
            weeklyTotalAnswered = last7DaysActivity.sumOf { it.second },
            last7DaysActivity = last7DaysActivity,
            dailyGoalQuestions = progress.dailyGoalQuestions.coerceAtLeast(1),
            shuffleOptionsEnabled = progress.shuffleOptionsEnabled,
            targetExamEpochDay = progress.targetExamEpochDay,
            daysUntilExam = daysUntilExam,
            sectionStats = sectionStats,
            examHistory = progress.examHistory.sortedByDescending { it.timestampEpochMs },
            themePreference = progress.themePreference
        )
    }

    companion object {
        fun provideFactory(repository: CdlRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(StatsViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return StatsViewModel(repository) as T
                }
            }
        }
    }
}
