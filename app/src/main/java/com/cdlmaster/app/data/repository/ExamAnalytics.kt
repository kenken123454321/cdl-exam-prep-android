package com.cdlmaster.app.data.repository

import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardProgress
import com.cdlmaster.app.data.model.FlashcardRating
import com.cdlmaster.app.data.model.Lesson
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.UserProgress
import java.util.Locale
import kotlin.random.Random

data class SectionMastery(
    val sectionId: String,
    val completedLessons: Int,
    val totalLessons: Int,
    val masteredFlashcards: Int,
    val totalFlashcards: Int,
    val attemptedQuestions: Int,
    val masteredQuestions: Int,
    val totalQuestions: Int,
    val correctAttempts: Int,
    val totalAttempts: Int,
    val questionAccuracy: Float,
    val lessonCompletionRatio: Float,
    val flashcardMasteryRatio: Float,
    val questionMasteryRatio: Float,
    val masteryScore: Float
) {
    val masteryPercent: Int
        get() = (masteryScore.coerceIn(0f, 1f) * 100f).toInt()
}

object ExamAnalytics {
    const val PASSING_SCORE_PERCENT = 70
    const val PASSING_RATIO = 0.70f

    private const val WEIGHT_LESSONS = 0.25f
    private const val WEIGHT_FLASHCARDS = 0.15f
    private const val WEIGHT_QUESTIONS = 0.60f

    fun calculateSectionMastery(
        sectionId: String,
        lessons: List<Lesson>,
        flashcards: List<Flashcard>,
        questions: List<Question>,
        progress: UserProgress
    ): SectionMastery {
        val sectionLessons = lessons.filter { it.sectionId == sectionId }
        val sectionFlashcards = flashcards.filter { it.sectionId == sectionId }
        val sectionQuestions = questions.filter { it.sectionId == sectionId }

        val completedLessons = sectionLessons.count { it.id in progress.completedLessonIds }
        val masteredFlashcards = sectionFlashcards.count { it.id in progress.masteredFlashcardIds }

        var attemptedQuestions = 0
        var masteredQuestions = 0
        var correctAttempts = 0
        var totalAttempts = 0
        for (question in sectionQuestions) {
            val attempt = progress.questionAttempts[question.id] ?: continue
            if (attempt.totalAttempts > 0) {
                attemptedQuestions++
                if (attempt.lastWasCorrect) {
                    masteredQuestions++
                }
                correctAttempts += attempt.correctAttempts
                totalAttempts += attempt.totalAttempts
            }
        }

        val lessonRatio = ratioOf(completedLessons, sectionLessons.size)
        val flashcardRatio = ratioOf(masteredFlashcards, sectionFlashcards.size)
        val questionMasteryRatio = ratioOf(masteredQuestions, sectionQuestions.size)
        val questionAccuracy = ratioOf(correctAttempts, totalAttempts)

        var weightedSum = 0f
        var weightTotal = 0f
        if (sectionLessons.isNotEmpty()) {
            weightedSum += lessonRatio * WEIGHT_LESSONS
            weightTotal += WEIGHT_LESSONS
        }
        if (sectionFlashcards.isNotEmpty()) {
            weightedSum += flashcardRatio * WEIGHT_FLASHCARDS
            weightTotal += WEIGHT_FLASHCARDS
        }
        if (sectionQuestions.isNotEmpty()) {
            weightedSum += questionMasteryRatio * WEIGHT_QUESTIONS
            weightTotal += WEIGHT_QUESTIONS
        }
        val masteryScore = if (weightTotal > 0f) (weightedSum / weightTotal).coerceIn(0f, 1f) else 0f

        return SectionMastery(
            sectionId = sectionId,
            completedLessons = completedLessons,
            totalLessons = sectionLessons.size,
            masteredFlashcards = masteredFlashcards,
            totalFlashcards = sectionFlashcards.size,
            attemptedQuestions = attemptedQuestions,
            masteredQuestions = masteredQuestions,
            totalQuestions = sectionQuestions.size,
            correctAttempts = correctAttempts,
            totalAttempts = totalAttempts,
            questionAccuracy = questionAccuracy,
            lessonCompletionRatio = lessonRatio,
            flashcardMasteryRatio = flashcardRatio,
            questionMasteryRatio = questionMasteryRatio,
            masteryScore = masteryScore
        )
    }

    fun calculateWeightedReadiness(
        sections: List<ExamSection>,
        lessons: List<Lesson>,
        flashcards: List<Flashcard>,
        questions: List<Question>,
        progress: UserProgress
    ): Int {
        if (sections.isEmpty()) return 0
        val totalWeight = sections.sumOf { it.weightPercent.coerceAtLeast(0) }
        if (totalWeight <= 0) return 0

        var weightedScore = 0f
        for (section in sections) {
            val weight = section.weightPercent.coerceAtLeast(0)
            if (weight == 0) continue
            val mastery = calculateSectionMastery(
                sectionId = section.id,
                lessons = lessons,
                flashcards = flashcards,
                questions = questions,
                progress = progress
            )
            weightedScore += mastery.masteryScore * weight
        }
        return ((weightedScore / totalWeight) * 100f).toInt().coerceIn(0, 100)
    }

    fun gradeQuestion(question: Question, selectedIndices: Set<Int>): Boolean {
        if (selectedIndices.isEmpty() || question.correctIndices.isEmpty()) return false
        return selectedIndices == question.correctIndices.toSet()
    }

    fun shuffleQuestionOptions(
        question: Question,
        random: Random = Random.Default
    ): Question {
        if (question.options.size <= 1) return question
        val permutation = question.options.indices.shuffled(random)
        val originalCorrect = question.correctIndices.toSet()
        val newOptions = permutation.map { question.options[it] }
        val newCorrectIndices = permutation.indices
            .filter { newIndex -> permutation[newIndex] in originalCorrect }
            .sorted()
        val newExplanations = if (question.optionExplanations.size == question.options.size) {
            permutation.map { question.optionExplanations[it] }
        } else {
            question.optionExplanations
        }
        return question.copy(
            options = newOptions,
            correctIndices = newCorrectIndices,
            optionExplanations = newExplanations
        )
    }

    fun applyFlashcardRating(
        current: FlashcardProgress?,
        rating: FlashcardRating,
        todayEpochDay: Long
    ): FlashcardProgress {
        val nextReviewCount = (current?.reviewCount ?: 0) + 1
        return when (rating) {
            FlashcardRating.AGAIN -> FlashcardProgress(
                box = 0,
                dueEpochDay = todayEpochDay,
                reviewCount = nextReviewCount
            )
            FlashcardRating.HARD -> FlashcardProgress(
                box = 1,
                dueEpochDay = todayEpochDay + 1L,
                reviewCount = nextReviewCount
            )
            FlashcardRating.GOOD -> FlashcardProgress(
                box = 3,
                dueEpochDay = todayEpochDay + 7L,
                reviewCount = nextReviewCount
            )
        }
    }

    fun getDueFlashcardIds(
        flashcards: List<Flashcard>,
        progress: UserProgress,
        todayEpochDay: Long
    ): List<String> {
        return flashcards.filter { card ->
            val cardProgress = progress.flashcardProgress[card.id]
            when {
                cardProgress != null -> cardProgress.dueEpochDay <= todayEpochDay
                card.id in progress.masteredFlashcardIds -> false
                else -> true
            }
        }.map { it.id }
    }

    fun getUnseenQuestionIds(
        questions: List<Question>,
        progress: UserProgress
    ): List<String> {
        return questions.filter { question ->
            val attempt = progress.questionAttempts[question.id]
            attempt == null || attempt.totalAttempts <= 0
        }.map { it.id }
    }

    fun getTodayAnsweredCount(
        progress: UserProgress,
        todayEpochDay: Long
    ): Int = progress.dailyActivityCounts[todayEpochDay]?.coerceAtLeast(0) ?: 0

    fun getLast7DaysActivity(
        progress: UserProgress,
        todayEpochDay: Long
    ): List<Pair<Long, Int>> {
        return (6 downTo 0).map { daysAgo ->
            val day = todayEpochDay - daysAgo.toLong()
            day to (progress.dailyActivityCounts[day]?.coerceAtLeast(0) ?: 0)
        }
    }

    fun daysUntilExam(
        targetExamEpochDay: Long?,
        todayEpochDay: Long
    ): Int? {
        if (targetExamEpochDay == null) return null
        return (targetExamEpochDay - todayEpochDay).toInt()
    }

    fun getWeakQuestionIds(
        questions: List<Question>,
        progress: UserProgress,
        limit: Int? = null
    ): List<String> {
        val ranked = questions.mapNotNull { question ->
            val attempt = progress.questionAttempts[question.id] ?: return@mapNotNull null
            if (attempt.totalAttempts <= 0) return@mapNotNull null
            if (attempt.lastWasCorrect && attempt.accuracy >= PASSING_RATIO) return@mapNotNull null
            question.id to attempt
        }.sortedWith(
            compareBy<Pair<String, com.cdlmaster.app.data.model.QuestionAttempt>> { it.second.lastWasCorrect }
                .thenBy { it.second.accuracy }
                .thenByDescending { it.second.totalAttempts }
                .thenBy { it.first }
        ).map { it.first }

        return if (limit != null) ranked.take(limit.coerceAtLeast(0)) else ranked
    }

    fun getWrongQuestionIds(
        questions: List<Question>,
        progress: UserProgress
    ): List<String> {
        return questions.filter { question ->
            val attempt = progress.questionAttempts[question.id]
            attempt != null && attempt.totalAttempts > 0 && !attempt.lastWasCorrect
        }.map { it.id }
    }

    fun updateStreak(
        currentStreak: Int,
        lastStudyDateEpochDay: Long?,
        todayEpochDay: Long
    ): Pair<Int, Long> = when {
        lastStudyDateEpochDay == null -> 1 to todayEpochDay
        todayEpochDay == lastStudyDateEpochDay -> currentStreak.coerceAtLeast(1) to todayEpochDay
        todayEpochDay == lastStudyDateEpochDay + 1L -> currentStreak.coerceAtLeast(0) + 1 to todayEpochDay
        todayEpochDay > lastStudyDateEpochDay + 1L -> 1 to todayEpochDay
        else -> currentStreak.coerceAtLeast(1) to lastStudyDateEpochDay
    }

    fun formatDurationSeconds(seconds: Int): String {
        val safeSeconds = seconds.coerceAtLeast(0)
        val hours = safeSeconds / 3600
        val minutes = (safeSeconds % 3600) / 60
        val secs = safeSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, secs)
        }
    }

    private fun ratioOf(numerator: Int, denominator: Int): Float {
        if (denominator <= 0) return 0f
        return (numerator.toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
    }
}
