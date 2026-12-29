package com.cdlmaster.app

import com.cdlmaster.app.data.model.ExamQuestionSnapshot
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardProgress
import com.cdlmaster.app.data.model.FlashcardRating
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionAttempt
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.model.SectionContentBundle
import com.cdlmaster.app.data.model.SectionScore
import com.cdlmaster.app.data.model.ServiceMatrixBundle
import com.cdlmaster.app.data.model.ThemePreference
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.store.InMemoryProgressStorage
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class ExamAnalyticsAndRepoTest {

    private lateinit var bundles: List<SectionContentBundle>
    private lateinit var serviceMatrix: ServiceMatrixBundle
    private lateinit var storage: InMemoryProgressStorage
    private var currentEpochDay: Long = 100L
    private var currentClockMs: Long = 1_700_000_000_000L
    private lateinit var repo: CdlRepository

    @Before
    fun setUp() {
        bundles = ContentIntegrityTest.loadBundlesFromAssets()
        serviceMatrix = ContentIntegrityTest.loadServiceMatrixFromAssets()
        storage = InMemoryProgressStorage()
        currentEpochDay = 100L
        currentClockMs = 1_700_000_000_000L
        repo = CdlRepository(
            bundles = bundles,
            storage = storage,
            epochDayProvider = { currentEpochDay },
            clockMsProvider = { currentClockMs },
            random = Random(42),
            serviceMatrix = serviceMatrix
        )
    }

    private fun makeQuestion(
        id: String,
        sectionId: String = "S1",
        isMulti: Boolean = false,
        correctIndices: List<Int> = if (isMulti) listOf(1, 3) else listOf(2),
        optionCount: Int = if (isMulti) 5 else 4,
        difficulty: QuestionDifficulty = QuestionDifficulty.STANDARD
    ): Question = Question(
        id = id,
        sectionId = sectionId,
        topicTag = "tag",
        difficulty = difficulty,
        isMultiSelect = isMulti,
        selectCount = correctIndices.size,
        questionText = "text",
        options = List(optionCount) { "opt$it" },
        correctIndices = correctIndices,
        explanation = "exp",
        optionExplanations = List(optionCount) { i ->
            if (i in correctIndices) "正解：reason-$i" else "不正解：reason-$i"
        },
        relatedLessonId = "${sectionId}_L1"
    )

    private fun makeFlashcard(id: String, sectionId: String = "S1"): Flashcard = Flashcard(
        id = id,
        sectionId = sectionId,
        category = "cat",
        front = "front-$id",
        subtitle = "sub-$id",
        back = "back-$id",
        examHint = "hint-$id"
    )

    @Test
    fun gradeQuestionHandlesSingleAndMultiSelectCases() {
        val single = makeQuestion("Q1", isMulti = false, correctIndices = listOf(2))
        assertTrue(ExamAnalytics.gradeQuestion(single, setOf(2)))
        assertFalse(ExamAnalytics.gradeQuestion(single, setOf(0)))
        assertFalse(ExamAnalytics.gradeQuestion(single, emptySet()))
        assertFalse(ExamAnalytics.gradeQuestion(single, setOf(2, 3)))

        val multi = makeQuestion("Q2", isMulti = true, correctIndices = listOf(1, 3))
        assertTrue(ExamAnalytics.gradeQuestion(multi, setOf(1, 3)))
        assertTrue(ExamAnalytics.gradeQuestion(multi, setOf(3, 1)))
        assertFalse(ExamAnalytics.gradeQuestion(multi, setOf(1)))
        assertFalse(ExamAnalytics.gradeQuestion(multi, setOf(3)))
        assertFalse(ExamAnalytics.gradeQuestion(multi, setOf(1, 2, 3)))
        assertFalse(ExamAnalytics.gradeQuestion(multi, setOf(0, 4)))
        assertFalse(ExamAnalytics.gradeQuestion(multi, emptySet()))
    }

    @Test
    fun shuffleQuestionOptionsPreservesExactMappingsAcrossSeeds() {
        val multi = makeQuestion("QM", isMulti = true, correctIndices = listOf(1, 4), optionCount = 5)
        val originalCorrectTexts = multi.correctIndices.map { multi.options[it] }.toSet()
        val originalOptionExpByText = multi.options.zip(multi.optionExplanations).toMap()

        var observedNonIdentity = false
        for (seed in 0..25) {
            val shuffled = ExamAnalytics.shuffleQuestionOptions(multi, Random(seed))
            assertEquals(multi.options.toSet(), shuffled.options.toSet())
            assertEquals(shuffled.correctIndices.sorted(), shuffled.correctIndices)
            assertEquals(shuffled.correctIndices.size, shuffled.correctIndices.toSet().size)

            val shuffledCorrectTexts = shuffled.correctIndices.map { shuffled.options[it] }.toSet()
            assertEquals(originalCorrectTexts, shuffledCorrectTexts)

            shuffled.options.forEachIndexed { idx, optText ->
                assertEquals(originalOptionExpByText[optText], shuffled.optionExplanations[idx])
                val expectedPrefix = if (idx in shuffled.correctIndices) "正解：" else "不正解："
                assertTrue(shuffled.optionExplanations[idx].startsWith(expectedPrefix))
            }
            if (shuffled.options != multi.options) {
                observedNonIdentity = true
            }
        }
        assertTrue("Expected at least one non-identity permutation", observedNonIdentity)

        val singleOpt = makeQuestion("QS1", isMulti = false, correctIndices = listOf(0), optionCount = 1)
        assertEquals(singleOpt, ExamAnalytics.shuffleQuestionOptions(singleOpt, Random(7)))
    }

    @Test
    fun flashcardLeitnerRatingAndDueIdsWorkCorrectly() {
        val again = ExamAnalytics.applyFlashcardRating(null, FlashcardRating.AGAIN, todayEpochDay = 100L)
        assertEquals(FlashcardProgress(box = 0, dueEpochDay = 100L, reviewCount = 1), again)

        val hard = ExamAnalytics.applyFlashcardRating(again, FlashcardRating.HARD, todayEpochDay = 100L)
        assertEquals(FlashcardProgress(box = 1, dueEpochDay = 101L, reviewCount = 2), hard)

        val good = ExamAnalytics.applyFlashcardRating(hard, FlashcardRating.GOOD, todayEpochDay = 101L)
        assertEquals(FlashcardProgress(box = 3, dueEpochDay = 108L, reviewCount = 3), good)

        val cards = listOf(
            makeFlashcard("F_NEW"),
            makeFlashcard("F_LEGACY_MASTERED"),
            makeFlashcard("F_OVERDUE"),
            makeFlashcard("F_DUE_TODAY"),
            makeFlashcard("F_DUE_FUTURE")
        )
        val progress = UserProgress(
            masteredFlashcardIds = setOf("F_LEGACY_MASTERED", "F_OVERDUE"),
            flashcardProgress = mapOf(
                "F_OVERDUE" to FlashcardProgress(box = 3, dueEpochDay = 99L, reviewCount = 2),
                "F_DUE_TODAY" to FlashcardProgress(box = 1, dueEpochDay = 100L, reviewCount = 1),
                "F_DUE_FUTURE" to FlashcardProgress(box = 3, dueEpochDay = 105L, reviewCount = 1)
            )
        )
        assertEquals(
            listOf("F_NEW", "F_OVERDUE", "F_DUE_TODAY"),
            ExamAnalytics.getDueFlashcardIds(cards, progress, todayEpochDay = 100L)
        )
    }

    @Test
    fun unseenTodayActivityWeeklyAndDaysUntilExamAnalyticsWork() {
        val qs = listOf(
            makeQuestion("Q1"),
            makeQuestion("Q2"),
            makeQuestion("Q3"),
            makeQuestion("Q4")
        )
        val progress = UserProgress(
            questionAttempts = mapOf(
                "Q1" to QuestionAttempt(totalAttempts = 1, correctAttempts = 1, lastWasCorrect = true),
                "Q3" to QuestionAttempt(totalAttempts = 0, correctAttempts = 0, lastWasCorrect = false)
            ),
            dailyActivityCounts = mapOf(
                94L to 5,
                97L to -3,
                99L to 12,
                100L to 8,
                93L to 99 // outside 7-day window
            )
        )
        assertEquals(listOf("Q2", "Q3", "Q4"), ExamAnalytics.getUnseenQuestionIds(qs, progress))
        assertEquals(8, ExamAnalytics.getTodayAnsweredCount(progress, todayEpochDay = 100L))
        assertEquals(0, ExamAnalytics.getTodayAnsweredCount(progress, todayEpochDay = 101L))
        assertEquals(0, ExamAnalytics.getTodayAnsweredCount(progress, todayEpochDay = 97L))

        val last7 = ExamAnalytics.getLast7DaysActivity(progress, todayEpochDay = 100L)
        assertEquals(
            listOf(
                94L to 5,
                95L to 0,
                96L to 0,
                97L to 0,
                98L to 0,
                99L to 12,
                100L to 8
            ),
            last7
        )

        assertNull(ExamAnalytics.daysUntilExam(null, todayEpochDay = 100L))
        assertEquals(14, ExamAnalytics.daysUntilExam(114L, todayEpochDay = 100L))
        assertEquals(0, ExamAnalytics.daysUntilExam(100L, todayEpochDay = 100L))
        assertEquals(-3, ExamAnalytics.daysUntilExam(97L, todayEpochDay = 100L))
    }

    @Test
    fun sectionMasteryAndWeightedReadinessCoverEmptyPartialAndFull() {
        val emptyProgress = UserProgress()
        val s1Empty = ExamAnalytics.calculateSectionMastery(
            sectionId = "S1",
            lessons = repo.lessons,
            flashcards = repo.flashcards,
            questions = repo.questions,
            progress = emptyProgress
        )
        assertEquals(0, s1Empty.masteryPercent)
        assertEquals(0f, s1Empty.masteryScore, 0.0001f)
        assertEquals(
            0,
            ExamAnalytics.calculateWeightedReadiness(
                repo.sections,
                repo.lessons,
                repo.flashcards,
                repo.questions,
                emptyProgress
            )
        )

        // Complete all 3 lessons (0.25) and half of 16 flashcards (0.15 * 0.5 = 0.075),
        // master 10/30 questions (0.60 * 1/3 = 0.20) => expected 0.525 (52%).
        val s1Lessons = repo.getLessonsForSection("S1")
        val s1Cards = repo.getFlashcardsForSection("S1")
        val s1Questions = repo.getQuestionsForSection("S1")
        val partialProgress = UserProgress(
            completedLessonIds = s1Lessons.map { it.id }.toSet(),
            masteredFlashcardIds = s1Cards.take(s1Cards.size / 2).map { it.id }.toSet(),
            questionAttempts = s1Questions.take(10).associate {
                it.id to QuestionAttempt(totalAttempts = 2, correctAttempts = 1, lastWasCorrect = true)
            } + mapOf(
                s1Questions[10].id to QuestionAttempt(totalAttempts = 1, correctAttempts = 0, lastWasCorrect = false)
            )
        )
        val s1Partial = ExamAnalytics.calculateSectionMastery(
            sectionId = "S1",
            lessons = repo.lessons,
            flashcards = repo.flashcards,
            questions = repo.questions,
            progress = partialProgress
        )
        assertEquals(3, s1Partial.completedLessons)
        assertEquals(8, s1Partial.masteredFlashcards)
        assertEquals(11, s1Partial.attemptedQuestions)
        assertEquals(10, s1Partial.masteredQuestions)
        assertEquals(0.525f, s1Partial.masteryScore, 0.001f)
        assertEquals(52, s1Partial.masteryPercent)

        val partialReadiness = ExamAnalytics.calculateWeightedReadiness(
            repo.sections,
            repo.lessons,
            repo.flashcards,
            repo.questions,
            partialProgress
        )
        val s1Weight = repo.getSection("S1")!!.weightPercent
        assertEquals((0.525f * s1Weight).toInt(), partialReadiness)

        val fullProgress = UserProgress(
            completedLessonIds = repo.lessons.map { it.id }.toSet(),
            masteredFlashcardIds = repo.flashcards.map { it.id }.toSet(),
            questionAttempts = repo.questions.associate {
                it.id to QuestionAttempt(totalAttempts = 1, correctAttempts = 1, lastWasCorrect = true)
            }
        )
        assertEquals(
            100,
            ExamAnalytics.calculateWeightedReadiness(
                repo.sections,
                repo.lessons,
                repo.flashcards,
                repo.questions,
                fullProgress
            )
        )
    }

    @Test
    fun weakAndWrongQuestionSelectionAndOrderingWork() {
        val qs = listOf(
            makeQuestion("Q_UNATTEMPTED"),
            makeQuestion("Q_STRONG"),
            makeQuestion("Q_LOW_ACC_CORRECT"),
            makeQuestion("Q_HIGH_ACC_WRONG"),
            makeQuestion("Q_ZERO_ACC_WRONG_2"),
            makeQuestion("Q_ZERO_ACC_WRONG_1")
        )
        val progress = UserProgress(
            questionAttempts = mapOf(
                "Q_STRONG" to QuestionAttempt(totalAttempts = 4, correctAttempts = 3, lastWasCorrect = true),
                "Q_LOW_ACC_CORRECT" to QuestionAttempt(totalAttempts = 2, correctAttempts = 1, lastWasCorrect = true),
                "Q_HIGH_ACC_WRONG" to QuestionAttempt(totalAttempts = 4, correctAttempts = 3, lastWasCorrect = false),
                "Q_ZERO_ACC_WRONG_2" to QuestionAttempt(totalAttempts = 2, correctAttempts = 0, lastWasCorrect = false),
                "Q_ZERO_ACC_WRONG_1" to QuestionAttempt(totalAttempts = 1, correctAttempts = 0, lastWasCorrect = false)
            )
        )

        assertEquals(
            listOf("Q_ZERO_ACC_WRONG_2", "Q_ZERO_ACC_WRONG_1", "Q_HIGH_ACC_WRONG", "Q_LOW_ACC_CORRECT"),
            ExamAnalytics.getWeakQuestionIds(qs, progress)
        )
        assertEquals(
            listOf("Q_ZERO_ACC_WRONG_2", "Q_ZERO_ACC_WRONG_1"),
            ExamAnalytics.getWeakQuestionIds(qs, progress, limit = 2)
        )
        assertEquals(
            listOf("Q_HIGH_ACC_WRONG", "Q_ZERO_ACC_WRONG_2", "Q_ZERO_ACC_WRONG_1"),
            ExamAnalytics.getWrongQuestionIds(qs, progress)
        )
    }

    @Test
    fun updateStreakCoversInitialSameDayConsecutiveAndGap() {
        assertEquals(1 to 50L, ExamAnalytics.updateStreak(0, null, 50L))
        assertEquals(3 to 50L, ExamAnalytics.updateStreak(3, 50L, 50L))
        assertEquals(1 to 50L, ExamAnalytics.updateStreak(0, 50L, 50L))
        assertEquals(4 to 51L, ExamAnalytics.updateStreak(3, 50L, 51L))
        assertEquals(1 to 52L, ExamAnalytics.updateStreak(3, 50L, 52L))
        assertEquals(5 to 50L, ExamAnalytics.updateStreak(5, 50L, 49L))
    }

    @Test
    fun formatDurationSecondsFormatsCorrectly() {
        assertEquals("00:00", ExamAnalytics.formatDurationSeconds(0))
        assertEquals("00:59", ExamAnalytics.formatDurationSeconds(59))
        assertEquals("01:00", ExamAnalytics.formatDurationSeconds(60))
        assertEquals("45:00", ExamAnalytics.formatDurationSeconds(2700))
        assertEquals("1:30:00", ExamAnalytics.formatDurationSeconds(5400))
        assertEquals("00:00", ExamAnalytics.formatDurationSeconds(-10))
    }

    @Test
    fun generateQuizQuestionsMatchesV2ModesPrioritizationAndFilters() {
        assertEquals(6, repo.serviceMatrix.categories.size)
        assertEquals(180, repo.questions.size)
        assertEquals(96, repo.flashcards.size)

        val fullMock = repo.generateQuizQuestions(QuizMode.FULL_MOCK, UserProgress())
        assertEquals(50, fullMock.size)
        assertEquals(50, fullMock.map { it.id }.toSet().size)
        assertEquals(
            mapOf("S1" to 9, "S2" to 9, "S3" to 9, "S4" to 9, "S5" to 9, "S6" to 5),
            fullMock.groupingBy { it.sectionId }.eachCount()
        )

        val halfMock = repo.generateQuizQuestions(QuizMode.HALF_MOCK, UserProgress())
        assertEquals(25, halfMock.size)
        assertEquals(25, halfMock.map { it.id }.toSet().size)

        val quick10 = repo.generateQuizQuestions(QuizMode.QUICK_10, UserProgress())
        assertEquals(10, quick10.size)
        assertEquals(10, quick10.map { it.id }.toSet().size)
        assertEquals(6, quick10.map { it.sectionId }.toSet().size)

        val s3Drill = repo.generateQuizQuestions(QuizMode.SECTION_DRILL, UserProgress(), sectionId = "S3")
        assertEquals(30, s3Drill.size)
        assertTrue(s3Drill.all { it.sectionId == "S3" })

        val s3ExamOnly = repo.generateQuizQuestions(
            mode = QuizMode.SECTION_DRILL,
            progress = UserProgress(),
            sectionId = "S3",
            difficulty = QuestionDifficulty.EXAM
        )
        assertTrue(s3ExamOnly.isNotEmpty())
        assertTrue(s3ExamOnly.all { it.sectionId == "S3" && it.difficulty == QuestionDifficulty.EXAM })

        // Unseen-first prioritization across FULL_MOCK / SECTION_DRILL:
        // mark all but 9 questions in S1 as mastered, and verify FULL_MOCK picks those 9 unseen in S1.
        val s1All = repo.getQuestionsForSection("S1")
        val s1RemainingUnseen = s1All.take(9).map { it.id }.toSet()
        val s1Mastered = s1All.drop(9).associate {
            it.id to QuestionAttempt(totalAttempts = 2, correctAttempts = 2, lastWasCorrect = true)
        }
        val unseenFirstProgress = UserProgress(questionAttempts = s1Mastered)

        val prioritizedMock = repo.generateQuizQuestions(QuizMode.FULL_MOCK, unseenFirstProgress)
        val pickedS1 = prioritizedMock.filter { it.sectionId == "S1" }.map { it.id }.toSet()
        assertEquals(s1RemainingUnseen, pickedS1)

        val prioritizedDrill = repo.generateQuizQuestions(
            mode = QuizMode.SECTION_DRILL,
            progress = unseenFirstProgress,
            sectionId = "S1"
        )
        assertEquals(s1RemainingUnseen, prioritizedDrill.take(9).map { it.id }.toSet())

        // UNSEEN_DRILL returns strictly unseen questions
        val s1UnseenDrill = repo.generateQuizQuestions(
            mode = QuizMode.UNSEEN_DRILL,
            progress = unseenFirstProgress,
            sectionId = "S1"
        )
        assertEquals(s1RemainingUnseen, s1UnseenDrill.map { it.id }.toSet())

        val allSeenProgress = UserProgress(
            questionAttempts = repo.questions.associate {
                it.id to QuestionAttempt(totalAttempts = 1, correctAttempts = 1, lastWasCorrect = true)
            }
        )
        assertTrue(repo.generateQuizQuestions(QuizMode.UNSEEN_DRILL, allSeenProgress).isEmpty())

        // CUSTOM_DRILL difficulty + requestedCount
        val customBasic = repo.generateQuizQuestions(
            mode = QuizMode.CUSTOM_DRILL,
            progress = UserProgress(),
            sectionId = "S2",
            requestedCount = 4,
            difficulty = QuestionDifficulty.BASIC
        )
        assertEquals(4, customBasic.size)
        assertTrue(customBasic.all { it.sectionId == "S2" && it.difficulty == QuestionDifficulty.BASIC })

        // WEAK_REVIEW & BOOKMARK_REVIEW
        val s2Questions = repo.getQuestionsForSection("S2")
        val s4Questions = repo.getQuestionsForSection("S4")
        val progress = UserProgress(
            questionAttempts = mapOf(
                s2Questions[0].id to QuestionAttempt(totalAttempts = 2, correctAttempts = 0, lastWasCorrect = false),
                s2Questions[1].id to QuestionAttempt(totalAttempts = 2, correctAttempts = 1, lastWasCorrect = true),
                s4Questions[0].id to QuestionAttempt(totalAttempts = 1, correctAttempts = 1, lastWasCorrect = true)
            ),
            bookmarkedQuestionIds = setOf(s2Questions[2].id, s4Questions[1].id)
        )
        val weak = repo.generateQuizQuestions(QuizMode.WEAK_REVIEW, progress)
        assertEquals(setOf(s2Questions[0].id, s2Questions[1].id), weak.map { it.id }.toSet())
        assertEquals(s2Questions[0].id, weak.first().id)

        val bookmarks = repo.generateQuizQuestions(QuizMode.BOOKMARK_REVIEW, progress)
        assertEquals(setOf(s2Questions[2].id, s4Questions[1].id), bookmarks.map { it.id }.toSet())
        assertEquals(
            listOf(s2Questions[2].id),
            repo.generateQuizQuestions(QuizMode.BOOKMARK_REVIEW, progress, sectionId = "S2").map { it.id }
        )
        assertTrue(repo.generateQuizQuestions(QuizMode.BOOKMARK_REVIEW, UserProgress()).isEmpty())
    }

    @Test
    fun repositoryV2MutationsAndSerializationRoundTripWork() = runTest {
        assertEquals(100L, repo.todayEpochDay())
        assertEquals(1_700_000_000_000L, repo.currentTimeMs())

        val l1 = repo.getLessonsForSection("S1").first().id
        val f1 = repo.getFlashcardsForSection("S1")[0].id
        val f2 = repo.getFlashcardsForSection("S1")[1].id
        val q1 = repo.getQuestionsForSection("S1")[0].id
        val q2 = repo.getQuestionsForSection("S1")[1].id
        val q3 = repo.getQuestionsForSection("S2")[0].id

        repo.toggleLessonCompleted(l1)
        assertTrue(l1 in storage.read().completedLessonIds)
        assertEquals(1, storage.read().studyStreakDays)

        // rateFlashcard syncs masteredFlashcardIds & streak rules
        currentEpochDay = 101L
        repo.rateFlashcard(f2, FlashcardRating.AGAIN)
        assertFalse(f2 in storage.read().masteredFlashcardIds)
        assertEquals(0, storage.read().flashcardProgress[f2]?.box)
        assertEquals(101L, storage.read().flashcardProgress[f2]?.dueEpochDay)
        assertEquals(1, storage.read().studyStreakDays) // AGAIN doesn't bump streak

        repo.rateFlashcard(f2, FlashcardRating.HARD)
        assertFalse(f2 in storage.read().masteredFlashcardIds)
        assertEquals(1, storage.read().flashcardProgress[f2]?.box)
        assertEquals(102L, storage.read().flashcardProgress[f2]?.dueEpochDay)
        assertEquals(2, storage.read().studyStreakDays)

        repo.rateFlashcard(f2, FlashcardRating.GOOD)
        assertTrue(f2 in storage.read().masteredFlashcardIds)
        assertEquals(3, storage.read().flashcardProgress[f2]?.box)
        assertEquals(108L, storage.read().flashcardProgress[f2]?.dueEpochDay)

        repo.toggleFlashcardMastered(f1)
        assertTrue(f1 in storage.read().masteredFlashcardIds)
        assertEquals(3, storage.read().flashcardProgress[f1]?.box)
        repo.setFlashcardMastered(f1, false)
        assertFalse(f1 in storage.read().masteredFlashcardIds)
        assertEquals(0, storage.read().flashcardProgress[f1]?.box)

        // recordQuestionAnswers increments dailyActivityCounts
        currentClockMs = 1_700_000_001_000L
        repo.recordQuestionAnswer(q1, isCorrect = false)
        currentClockMs = 1_700_000_002_000L
        repo.recordQuestionAnswer(q1, isCorrect = true)
        assertEquals(2, storage.read().dailyActivityCounts[101L])

        repo.recordQuestionAnswers(emptyList())
        assertEquals(2, storage.read().dailyActivityCounts[101L])

        repo.recordQuestionAnswers(listOf(q2 to true, q3 to false))
        assertEquals(4, storage.read().dailyActivityCounts[101L])
        val q1Attempt = storage.read().questionAttempts[q1]!!
        assertEquals(2, q1Attempt.totalAttempts)
        assertEquals(1, q1Attempt.correctAttempts)
        assertTrue(q1Attempt.lastWasCorrect)
        assertEquals(1_700_000_002_000L, q1Attempt.lastAnsweredEpochMs)

        // Saved quiz session & settings
        val saved = SavedQuizSession(
            mode = QuizMode.FULL_MOCK,
            modeLabel = "本番模擬試験",
            questionIds = listOf(q1, q2, q3),
            currentIndex = 1,
            answers = mapOf(q1 to setOf(0)),
            flaggedQuestionIds = setOf(q2),
            eliminatedOptions = mapOf(q1 to setOf(2, 3)),
            remainingSeconds = 5100,
            elapsedSeconds = 300,
            savedAtEpochMs = 1_700_000_005_000L
        )
        repo.saveInProgressQuiz(saved)
        assertEquals(saved, storage.read().savedQuizSession)

        repo.setShuffleOptionsEnabled(false)
        assertFalse(storage.read().shuffleOptionsEnabled)
        repo.setDailyGoalQuestions(25)
        assertEquals(25, storage.read().dailyGoalQuestions)
        repo.setDailyGoalQuestions(0)
        assertEquals(1, storage.read().dailyGoalQuestions)
        repo.setTargetExamEpochDay(130L)
        assertEquals(130L, storage.read().targetExamEpochDay)
        repo.setThemePreference(ThemePreference.DARK)
        assertEquals(ThemePreference.DARK, storage.read().themePreference)

        // MockExamRecord with questionSnapshots
        val newer = MockExamRecord(
            id = "exam-2",
            modeLabel = "本番模擬試験",
            mode = QuizMode.FULL_MOCK,
            totalQuestions = 50,
            correctCount = 40,
            durationSeconds = 2700,
            timestampEpochMs = 2000L,
            passed = true,
            sectionBreakdown = mapOf("S1" to SectionScore(8, 9)),
            questionSnapshots = listOf(
                ExamQuestionSnapshot(q1, setOf(0), isCorrect = true, isFlagged = true),
                ExamQuestionSnapshot(q2, setOf(1, 3), isCorrect = false, isFlagged = false)
            )
        )
        val older = MockExamRecord(
            id = "exam-1",
            modeLabel = "ハーフ模試",
            mode = QuizMode.HALF_MOCK,
            totalQuestions = 25,
            correctCount = 15,
            durationSeconds = 1200,
            timestampEpochMs = 1000L,
            passed = false,
            sectionBreakdown = mapOf("S1" to SectionScore(3, 5))
        )
        repo.recordMockExamResult(older)
        repo.recordMockExamResult(newer)
        assertEquals(listOf("exam-2", "exam-1"), storage.read().examHistory.map { it.id })

        // Verify JSON serialization round-trip matches DataStoreProgressStorage behavior
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val raw = json.encodeToString(UserProgress.serializer(), storage.read())
        val decoded = json.decodeFromString(UserProgress.serializer(), raw)
        assertEquals(storage.read(), decoded)
        assertEquals(newer.questionSnapshots, decoded.examHistory.first().questionSnapshots)

        repo.clearSavedQuiz()
        assertNull(storage.read().savedQuizSession)

        repo.setTargetExamEpochDay(null)
        assertNull(storage.read().targetExamEpochDay)

        repo.resetProgress(preserveTheme = true)
        val afterPreserveReset = storage.read()
        assertEquals(ThemePreference.DARK, afterPreserveReset.themePreference)
        assertTrue(afterPreserveReset.completedLessonIds.isEmpty())
        assertTrue(afterPreserveReset.masteredFlashcardIds.isEmpty())
        assertTrue(afterPreserveReset.flashcardProgress.isEmpty())
        assertTrue(afterPreserveReset.bookmarkedQuestionIds.isEmpty())
        assertTrue(afterPreserveReset.questionAttempts.isEmpty())
        assertTrue(afterPreserveReset.dailyActivityCounts.isEmpty())
        assertTrue(afterPreserveReset.examHistory.isEmpty())
        assertNull(afterPreserveReset.savedQuizSession)
        assertEquals(0, afterPreserveReset.studyStreakDays)
        assertNotEquals(130L, afterPreserveReset.targetExamEpochDay)

        repo.resetProgress(preserveTheme = false)
        assertEquals(ThemePreference.SYSTEM, storage.read().themePreference)
    }
}
