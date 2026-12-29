package com.cdlmaster.app.data.repository

import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardProgress
import com.cdlmaster.app.data.model.FlashcardRating
import com.cdlmaster.app.data.model.Lesson
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionAttempt
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.model.SectionContentBundle
import com.cdlmaster.app.data.model.ServiceMatrixBundle
import com.cdlmaster.app.data.model.ThemePreference
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.store.ProgressStorage
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import kotlin.random.Random

class CdlRepository(
    val bundles: List<SectionContentBundle>,
    private val storage: ProgressStorage,
    private val epochDayProvider: () -> Long = { LocalDate.now().toEpochDay() },
    private val clockMsProvider: () -> Long = { System.currentTimeMillis() },
    private val random: Random = Random.Default,
    val serviceMatrix: ServiceMatrixBundle = ServiceMatrixBundle(emptyList())
) {
    private val sortedBundles: List<SectionContentBundle> = bundles.sortedBy { it.section.number }

    val sections: List<ExamSection> = sortedBundles.map { it.section }
    val lessons: List<Lesson> = sortedBundles.flatMap { bundle ->
        bundle.lessons.sortedBy { it.order }
    }
    val flashcards: List<Flashcard> = sortedBundles.flatMap { it.flashcards }
    val questions: List<Question> = sortedBundles.flatMap { it.questions }

    private val sectionsById: Map<String, ExamSection> = sections.associateBy { it.id }
    private val lessonsById: Map<String, Lesson> = lessons.associateBy { it.id }
    private val questionsById: Map<String, Question> = questions.associateBy { it.id }
    private val lessonsBySection: Map<String, List<Lesson>> = lessons.groupBy { it.sectionId }
    private val flashcardsBySection: Map<String, List<Flashcard>> = flashcards.groupBy { it.sectionId }
    private val questionsBySection: Map<String, List<Question>> = questions.groupBy { it.sectionId }

    val progressFlow: Flow<UserProgress> = storage.progressFlow

    fun currentTimeMs(): Long = clockMsProvider()

    fun todayEpochDay(): Long = epochDayProvider()

    fun getSection(sectionId: String): ExamSection? = sectionsById[sectionId]

    fun getLesson(lessonId: String): Lesson? = lessonsById[lessonId]

    fun getQuestion(questionId: String): Question? = questionsById[questionId]

    fun getLessonsForSection(sectionId: String): List<Lesson> =
        lessonsBySection[sectionId].orEmpty()

    fun getFlashcardsForSection(sectionId: String): List<Flashcard> =
        flashcardsBySection[sectionId].orEmpty()

    fun getQuestionsForSection(sectionId: String): List<Question> =
        questionsBySection[sectionId].orEmpty()

    fun generateQuizQuestions(
        mode: QuizMode,
        progress: UserProgress,
        sectionId: String? = null,
        requestedCount: Int? = null,
        difficulty: QuestionDifficulty? = null
    ): List<Question> {
        if (questions.isEmpty()) return emptyList()
        return when (mode) {
            QuizMode.FULL_MOCK -> generateProportionalMock(
                targetCount = requestedCount ?: mode.defaultQuestionCount ?: 50,
                progress = progress
            )
            QuizMode.HALF_MOCK -> generateProportionalMock(
                targetCount = requestedCount ?: mode.defaultQuestionCount ?: 25,
                progress = progress
            )
            QuizMode.QUICK_10 -> generateBalancedQuick(
                targetCount = requestedCount ?: mode.defaultQuestionCount ?: 10,
                progress = progress,
                sectionId = sectionId,
                difficulty = difficulty
            )
            QuizMode.SECTION_DRILL -> {
                val pool = filteredPool(sectionId, difficulty)
                val prioritized = prioritizePool(pool, progress)
                if (requestedCount != null) {
                    prioritized.take(requestedCount.coerceAtLeast(0))
                } else {
                    prioritized
                }
            }
            QuizMode.WEAK_REVIEW -> {
                val pool = if (sectionId != null) getQuestionsForSection(sectionId) else questions
                val limit = requestedCount ?: mode.defaultQuestionCount ?: 15
                val weakIds = ExamAnalytics.getWeakQuestionIds(pool, progress, limit = limit)
                weakIds.mapNotNull { questionsById[it] }
            }
            QuizMode.BOOKMARK_REVIEW -> {
                val pool = if (sectionId != null) getQuestionsForSection(sectionId) else questions
                val bookmarked = pool.filter { it.id in progress.bookmarkedQuestionIds }
                    .shuffled(random)
                if (requestedCount != null) bookmarked.take(requestedCount.coerceAtLeast(0)) else bookmarked
            }
            QuizMode.RETRY_WRONG -> {
                val pool = if (sectionId != null) getQuestionsForSection(sectionId) else questions
                val wrongIds = ExamAnalytics.getWrongQuestionIds(pool, progress).toSet()
                val wrongQuestions = pool.filter { it.id in wrongIds }.shuffled(random)
                if (requestedCount != null) wrongQuestions.take(requestedCount.coerceAtLeast(0)) else wrongQuestions
            }
            QuizMode.UNSEEN_DRILL -> {
                val pool = filteredPool(sectionId, difficulty)
                val unseenIds = ExamAnalytics.getUnseenQuestionIds(pool, progress).toSet()
                val unseen = pool.filter { it.id in unseenIds }.shuffled(random)
                val limit = requestedCount ?: mode.defaultQuestionCount ?: 15
                unseen.take(limit.coerceAtLeast(0))
            }
            QuizMode.CUSTOM_DRILL -> {
                val pool = filteredPool(sectionId, difficulty).shuffled(random)
                if (requestedCount != null) pool.take(requestedCount.coerceAtLeast(0)) else pool
            }
        }
    }

    suspend fun setLessonCompleted(lessonId: String, completed: Boolean): UserProgress {
        return storage.update { current ->
            val updatedIds = if (completed) {
                current.completedLessonIds + lessonId
            } else {
                current.completedLessonIds - lessonId
            }
            if (completed) {
                val (streak, day) = nextStreak(current)
                current.copy(
                    completedLessonIds = updatedIds,
                    studyStreakDays = streak,
                    lastStudyDateEpochDay = day
                )
            } else {
                current.copy(completedLessonIds = updatedIds)
            }
        }
    }

    suspend fun toggleLessonCompleted(lessonId: String): UserProgress {
        val current = storage.read()
        return setLessonCompleted(lessonId, lessonId !in current.completedLessonIds)
    }

    suspend fun setFlashcardMastered(flashcardId: String, mastered: Boolean): UserProgress {
        val today = epochDayProvider()
        return storage.update { current ->
            val updatedProgressMap = current.flashcardProgress.toMutableMap()
            val previous = updatedProgressMap[flashcardId]
            if (mastered) {
                updatedProgressMap[flashcardId] = FlashcardProgress(
                    box = 3,
                    dueEpochDay = today + 7L,
                    reviewCount = (previous?.reviewCount ?: 0) + 1
                )
                val (streak, day) = nextStreak(current, today)
                current.copy(
                    masteredFlashcardIds = current.masteredFlashcardIds + flashcardId,
                    flashcardProgress = updatedProgressMap,
                    studyStreakDays = streak,
                    lastStudyDateEpochDay = day
                )
            } else {
                updatedProgressMap[flashcardId] = FlashcardProgress(
                    box = 0,
                    dueEpochDay = today,
                    reviewCount = previous?.reviewCount ?: 0
                )
                current.copy(
                    masteredFlashcardIds = current.masteredFlashcardIds - flashcardId,
                    flashcardProgress = updatedProgressMap
                )
            }
        }
    }

    suspend fun toggleFlashcardMastered(flashcardId: String): UserProgress {
        val current = storage.read()
        return setFlashcardMastered(flashcardId, flashcardId !in current.masteredFlashcardIds)
    }

    suspend fun rateFlashcard(flashcardId: String, rating: FlashcardRating): UserProgress {
        val today = epochDayProvider()
        return storage.update { current ->
            val updatedCard = ExamAnalytics.applyFlashcardRating(
                current = current.flashcardProgress[flashcardId],
                rating = rating,
                todayEpochDay = today
            )
            val updatedMap = current.flashcardProgress.toMutableMap()
            updatedMap[flashcardId] = updatedCard
            val updatedMastered = if (updatedCard.box >= 2) {
                current.masteredFlashcardIds + flashcardId
            } else {
                current.masteredFlashcardIds - flashcardId
            }
            if (rating == FlashcardRating.HARD || rating == FlashcardRating.GOOD) {
                val (streak, day) = nextStreak(current, today)
                current.copy(
                    flashcardProgress = updatedMap,
                    masteredFlashcardIds = updatedMastered,
                    studyStreakDays = streak,
                    lastStudyDateEpochDay = day
                )
            } else {
                current.copy(
                    flashcardProgress = updatedMap,
                    masteredFlashcardIds = updatedMastered
                )
            }
        }
    }

    suspend fun recordQuestionAnswer(questionId: String, isCorrect: Boolean): UserProgress {
        return recordQuestionAnswers(listOf(questionId to isCorrect))
    }

    suspend fun recordQuestionAnswers(results: List<Pair<String, Boolean>>): UserProgress {
        if (results.isEmpty()) return storage.read()
        val nowMs = clockMsProvider()
        val today = epochDayProvider()
        return storage.update { current ->
            val attempts = current.questionAttempts.toMutableMap()
            for ((questionId, isCorrect) in results) {
                val previous = attempts[questionId] ?: QuestionAttempt()
                attempts[questionId] = QuestionAttempt(
                    totalAttempts = previous.totalAttempts + 1,
                    correctAttempts = previous.correctAttempts + if (isCorrect) 1 else 0,
                    lastWasCorrect = isCorrect,
                    lastAnsweredEpochMs = nowMs
                )
            }
            val activityCounts = current.dailyActivityCounts.toMutableMap()
            activityCounts[today] = (activityCounts[today] ?: 0) + results.size
            val (streak, day) = nextStreak(current, today)
            current.copy(
                questionAttempts = attempts,
                dailyActivityCounts = activityCounts,
                studyStreakDays = streak,
                lastStudyDateEpochDay = day
            )
        }
    }

    suspend fun setQuestionBookmarked(questionId: String, bookmarked: Boolean): UserProgress {
        return storage.update { current ->
            val updatedIds = if (bookmarked) {
                current.bookmarkedQuestionIds + questionId
            } else {
                current.bookmarkedQuestionIds - questionId
            }
            current.copy(bookmarkedQuestionIds = updatedIds)
        }
    }

    suspend fun toggleBookmark(questionId: String): UserProgress {
        val current = storage.read()
        return setQuestionBookmarked(questionId, questionId !in current.bookmarkedQuestionIds)
    }

    /**
     * Prepends [record] to [UserProgress.examHistory] so the most recent attempt is at index 0.
     */
    suspend fun recordMockExamResult(record: MockExamRecord): UserProgress {
        return storage.update { current ->
            val (streak, day) = nextStreak(current)
            current.copy(
                examHistory = listOf(record) + current.examHistory,
                studyStreakDays = streak,
                lastStudyDateEpochDay = day
            )
        }
    }

    suspend fun saveInProgressQuiz(session: SavedQuizSession): UserProgress {
        return storage.update { current ->
            current.copy(savedQuizSession = session)
        }
    }

    suspend fun clearSavedQuiz(): UserProgress {
        return storage.update { current ->
            current.copy(savedQuizSession = null)
        }
    }

    suspend fun setShuffleOptionsEnabled(enabled: Boolean): UserProgress {
        return storage.update { current ->
            current.copy(shuffleOptionsEnabled = enabled)
        }
    }

    suspend fun setDailyGoalQuestions(goal: Int): UserProgress {
        return storage.update { current ->
            current.copy(dailyGoalQuestions = goal.coerceAtLeast(1))
        }
    }

    suspend fun setTargetExamEpochDay(epochDay: Long?): UserProgress {
        return storage.update { current ->
            current.copy(targetExamEpochDay = epochDay)
        }
    }

    suspend fun setThemePreference(preference: ThemePreference): UserProgress {
        return storage.update { current ->
            current.copy(themePreference = preference)
        }
    }

    suspend fun resetProgress(preserveTheme: Boolean = true): UserProgress {
        return storage.update { current ->
            UserProgress(
                themePreference = if (preserveTheme) current.themePreference else ThemePreference.SYSTEM
            )
        }
    }

    private fun nextStreak(
        current: UserProgress,
        todayEpochDay: Long = epochDayProvider()
    ): Pair<Int, Long> {
        return ExamAnalytics.updateStreak(
            currentStreak = current.studyStreakDays,
            lastStudyDateEpochDay = current.lastStudyDateEpochDay,
            todayEpochDay = todayEpochDay
        )
    }

    private fun filteredPool(
        sectionId: String?,
        difficulty: QuestionDifficulty?
    ): List<Question> {
        val base = if (sectionId != null) getQuestionsForSection(sectionId) else questions
        return if (difficulty != null) {
            base.filter { it.difficulty == difficulty }
        } else {
            base
        }
    }

    /**
     * Prioritizes unseen questions first, then weak/incorrect questions, and finally mastered ones,
     * shuffling randomly inside each tier.
     */
    private fun prioritizePool(
        pool: List<Question>,
        progress: UserProgress
    ): List<Question> {
        if (pool.size <= 1) return pool
        val unseen = mutableListOf<Question>()
        val weak = mutableListOf<Question>()
        val mastered = mutableListOf<Question>()

        for (question in pool) {
            val attempt = progress.questionAttempts[question.id]
            when {
                attempt == null || attempt.totalAttempts <= 0 -> unseen.add(question)
                !attempt.lastWasCorrect || attempt.accuracy < ExamAnalytics.PASSING_RATIO -> weak.add(question)
                else -> mastered.add(question)
            }
        }

        return unseen.shuffled(random) + weak.shuffled(random) + mastered.shuffled(random)
    }

    private fun generateProportionalMock(
        targetCount: Int,
        progress: UserProgress
    ): List<Question> {
        val clampedTarget = targetCount.coerceIn(0, questions.size)
        if (clampedTarget == 0) return emptyList()

        val quotas = allocateSectionQuotas(sections, clampedTarget)
        val selected = mutableListOf<Question>()
        val selectedIds = mutableSetOf<String>()

        for (section in sections) {
            val quota = quotas[section.id] ?: 0
            if (quota <= 0) continue
            val picked = prioritizePool(getQuestionsForSection(section.id), progress)
                .take(quota)
            for (question in picked) {
                if (selectedIds.add(question.id)) {
                    selected.add(question)
                }
            }
        }

        if (selected.size < clampedTarget) {
            val remaining = prioritizePool(
                questions.filter { it.id !in selectedIds },
                progress
            )
            selected.addAll(remaining.take(clampedTarget - selected.size))
        }

        return selected.shuffled(random)
    }

    private fun generateBalancedQuick(
        targetCount: Int,
        progress: UserProgress,
        sectionId: String?,
        difficulty: QuestionDifficulty?
    ): List<Question> {
        val candidateSections = if (sectionId != null) {
            sections.filter { it.id == sectionId }
        } else {
            sections
        }
        val sectionQueues = candidateSections.shuffled(random).mapNotNull { section ->
            val filtered = getQuestionsForSection(section.id).let { list ->
                if (difficulty != null) list.filter { it.difficulty == difficulty } else list
            }
            if (filtered.isEmpty()) null else ArrayDeque(prioritizePool(filtered, progress))
        }
        val totalAvailable = sectionQueues.sumOf { it.size }
        val clampedTarget = targetCount.coerceIn(0, totalAvailable)
        if (clampedTarget == 0) return emptyList()

        val selected = mutableListOf<Question>()
        var addedInRound = true
        while (selected.size < clampedTarget && addedInRound) {
            addedInRound = false
            for (queue in sectionQueues) {
                if (selected.size >= clampedTarget) break
                val next = queue.removeFirstOrNull()
                if (next != null) {
                    selected.add(next)
                    addedInRound = true
                }
            }
        }
        return selected.shuffled(random)
    }

    private fun allocateSectionQuotas(
        availableSections: List<ExamSection>,
        targetCount: Int
    ): Map<String, Int> {
        if (availableSections.isEmpty() || targetCount <= 0) return emptyMap()
        val totalMock = availableSections.sumOf { it.mockQuestionCount.coerceAtLeast(0) }
        val weights = if (totalMock > 0) {
            availableSections.associate { it.id to it.mockQuestionCount.toDouble() / totalMock }
        } else {
            val totalPercent = availableSections.sumOf { it.weightPercent.coerceAtLeast(0) }
            if (totalPercent > 0) {
                availableSections.associate { it.id to it.weightPercent.toDouble() / totalPercent }
            } else {
                val equal = 1.0 / availableSections.size
                availableSections.associate { it.id to equal }
            }
        }

        val quotas = mutableMapOf<String, Int>()
        val remainders = mutableListOf<Pair<String, Double>>()
        var assigned = 0
        for (section in availableSections) {
            val exact = (weights[section.id] ?: 0.0) * targetCount
            val floor = exact.toInt()
            quotas[section.id] = floor
            remainders.add(section.id to (exact - floor))
            assigned += floor
        }

        var leftover = targetCount - assigned
        val sortedRemainders = remainders
            .shuffled(random)
            .sortedByDescending { it.second }
        var index = 0
        while (leftover > 0 && sortedRemainders.isNotEmpty()) {
            val sectionId = sortedRemainders[index % sortedRemainders.size].first
            quotas[sectionId] = (quotas[sectionId] ?: 0) + 1
            leftover--
            index++
        }
        return quotas
    }
}
