package com.cdlmaster.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemePreference(val labelJa: String) {
    SYSTEM("システム設定"),
    LIGHT("ライト"),
    DARK("ダーク")
}

@Serializable
data class QuestionAttempt(
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    val lastWasCorrect: Boolean = false,
    val lastAnsweredEpochMs: Long = 0L
) {
    val accuracy: Float
        get() = if (totalAttempts > 0) correctAttempts.toFloat() / totalAttempts else 0f
}

@Serializable
data class SectionScore(
    val correct: Int,
    val total: Int
) {
    val accuracy: Float
        get() = if (total > 0) correct.toFloat() / total else 0f
}

@Serializable
data class FlashcardProgress(
    val box: Int = 0,
    val dueEpochDay: Long = 0L,
    val reviewCount: Int = 0
)

@Serializable
enum class FlashcardRating(val labelJa: String) {
    AGAIN("もう一度"),
    HARD("あやしい"),
    GOOD("完璧！")
}

@Serializable
data class SavedQuizSession(
    val mode: QuizMode,
    val sectionId: String? = null,
    val modeLabel: String,
    val questionIds: List<String>,
    val currentIndex: Int = 0,
    val answers: Map<String, Set<Int>> = emptyMap(),
    val flaggedQuestionIds: Set<String> = emptySet(),
    val eliminatedOptions: Map<String, Set<Int>> = emptyMap(),
    val remainingSeconds: Int? = null,
    val elapsedSeconds: Int = 0,
    val savedAtEpochMs: Long = 0L
)

@Serializable
data class ExamQuestionSnapshot(
    val questionId: String,
    val selectedIndices: Set<Int>,
    val isCorrect: Boolean,
    val isFlagged: Boolean
)

@Serializable
data class MockExamRecord(
    val id: String,
    val modeLabel: String,
    val mode: QuizMode,
    val sectionId: String? = null,
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val timestampEpochMs: Long,
    val passed: Boolean,
    val sectionBreakdown: Map<String, SectionScore> = emptyMap(),
    val questionSnapshots: List<ExamQuestionSnapshot> = emptyList()
) {
    val scorePercent: Int
        get() = if (totalQuestions > 0) ((correctCount * 100f) / totalQuestions).toInt() else 0
}

@Serializable
data class UserProgress(
    val completedLessonIds: Set<String> = emptySet(),
    val masteredFlashcardIds: Set<String> = emptySet(),
    val bookmarkedQuestionIds: Set<String> = emptySet(),
    val questionAttempts: Map<String, QuestionAttempt> = emptyMap(),
    val examHistory: List<MockExamRecord> = emptyList(),
    val studyStreakDays: Int = 0,
    val lastStudyDateEpochDay: Long? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val flashcardProgress: Map<String, FlashcardProgress> = emptyMap(),
    val savedQuizSession: SavedQuizSession? = null,
    val shuffleOptionsEnabled: Boolean = true,
    val dailyGoalQuestions: Int = 15,
    val targetExamEpochDay: Long? = null,
    val dailyActivityCounts: Map<Long, Int> = emptyMap()
)
