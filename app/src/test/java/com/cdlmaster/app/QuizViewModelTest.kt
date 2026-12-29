package com.cdlmaster.app

import com.cdlmaster.app.data.model.ExamQuestionSnapshot
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.QuestionAttempt
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SectionScore
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.store.InMemoryProgressStorage
import com.cdlmaster.app.ui.quiz.QuizViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var storage: InMemoryProgressStorage
    private var currentClockMs: Long = 1_700_000_100_000L
    private lateinit var repo: CdlRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val bundles = ContentIntegrityTest.loadBundlesFromAssets()
        storage = InMemoryProgressStorage()
        currentClockMs = 1_700_000_100_000L
        repo = CdlRepository(
            bundles = bundles,
            storage = storage,
            epochDayProvider = { 200L },
            clockMsProvider = { currentClockMs },
            random = Random(123)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun drillModeImmediateFeedbackNoDoubleCountAndDailyActivityIncrement() = runTest {
        val vm = QuizViewModel(repo, autoStartTimer = false)
        assertTrue(vm.startQuiz(QuizMode.SECTION_DRILL, "S1"))

        val session = vm.sessionState.value
        assertTrue(session.isActive)
        assertEquals(30, session.totalQuestions)
        assertTrue(session.questions.all { it.sectionId == "S1" })

        val singleIdx = session.questions.indexOfFirst { !it.isMultiSelect }
        val multiIdx = session.questions.indexOfFirst { it.isMultiSelect }
        assertTrue(singleIdx >= 0 && multiIdx >= 0)

        // Single-select answer, submit inline, verify locked & persisted once
        vm.jumpToQuestion(singleIdx)
        val singleQ = vm.sessionState.value.currentQuestion!!
        vm.selectOption(singleQ.correctIndices.first())
        assertEquals(setOf(singleQ.correctIndices.first()), vm.sessionState.value.currentSelection)

        vm.submitCurrentAnswer()
        advanceUntilIdle()
        assertTrue(vm.sessionState.value.isCurrentRevealed)
        val altOption = (singleQ.options.indices).first { it != singleQ.correctIndices.first() }
        vm.selectOption(altOption)
        assertEquals(setOf(singleQ.correctIndices.first()), vm.sessionState.value.currentSelection)
        assertEquals(1, storage.read().questionAttempts[singleQ.id]?.totalAttempts)
        assertEquals(1, storage.read().dailyActivityCounts[200L])

        // Multi-select toggling + cap at selectCount (2)
        vm.jumpToQuestion(multiIdx)
        val multiQ = vm.sessionState.value.currentQuestion!!
        val c0 = multiQ.correctIndices[0]
        val c1 = multiQ.correctIndices[1]
        val wrongOpt = (multiQ.options.indices).first { it !in multiQ.correctIndices }

        vm.selectOption(c0)
        assertEquals(setOf(c0), vm.sessionState.value.currentSelection)
        vm.selectOption(c0) // toggle off
        assertTrue(vm.sessionState.value.currentSelection.isEmpty())
        vm.selectOption(c0)
        vm.selectOption(c1)
        assertEquals(setOf(c0, c1), vm.sessionState.value.currentSelection)
        vm.selectOption(wrongOpt) // 3rd selection ignored because selectCount == 2
        assertEquals(setOf(c0, c1), vm.sessionState.value.currentSelection)

        vm.submitCurrentAnswer()
        advanceUntilIdle()
        assertTrue(vm.sessionState.value.isCurrentRevealed)
        assertEquals(1, storage.read().questionAttempts[multiQ.id]?.totalAttempts)
        assertEquals(2, storage.read().dailyActivityCounts[200L])

        // Answer one additional question without pressing submit, then finishQuiz
        val extraIdx = session.questions.indices.first { it != singleIdx && it != multiIdx }
        vm.jumpToQuestion(extraIdx)
        val extraQ = vm.sessionState.value.currentQuestion!!
        extraQ.correctIndices.forEach { vm.selectOption(it) }

        vm.finishQuiz()
        advanceUntilIdle()

        val afterProgress = storage.read()
        assertEquals(1, afterProgress.questionAttempts[singleQ.id]?.totalAttempts)
        assertEquals(1, afterProgress.questionAttempts[multiQ.id]?.totalAttempts)
        assertEquals(1, afterProgress.questionAttempts[extraQ.id]?.totalAttempts)
        assertEquals(3, afterProgress.dailyActivityCounts[200L])
        assertEquals(1, afterProgress.examHistory.size)
        assertEquals(QuizMode.SECTION_DRILL, afterProgress.examHistory.first().mode)
        assertEquals("S1", afterProgress.examHistory.first().sectionId)

        val result = vm.resultState.value
        assertNotNull(result)
        assertEquals(30, result!!.totalQuestions)
        assertEquals(3, result.correctCount)
        assertEquals(3, result.answeredCount)
        assertFalse(result.isHistoryView)
        assertTrue(vm.sessionState.value.isFinished)
        assertFalse(vm.sessionState.value.isActive)
    }

    @Test
    fun drillShufflesOptionsAndGradesMatchesDisplayedWhileFullMockKeepsCanonicalOrder() = runTest {
        repo.setShuffleOptionsEnabled(true)
        advanceUntilIdle()
        val vm = QuizViewModel(repo, autoStartTimer = false)
        advanceUntilIdle()

        // Drill mode should shuffle options AND grade against shuffled selection,
        // while canonicalizing snapshots so history replay matches the canonical question.
        assertTrue(vm.startQuiz(QuizMode.SECTION_DRILL, "S2"))
        val drillQuestions = vm.sessionState.value.questions
        val shuffledCount = drillQuestions.count { displayed ->
            displayed.options != repo.getQuestion(displayed.id)!!.options
        }
        assertTrue("Expected shuffled drill options with shuffleOptionsEnabled=true", shuffledCount > 0)

        drillQuestions.forEachIndexed { idx, displayed ->
            val canonical = repo.getQuestion(displayed.id)!!
            val canonicalCorrectTexts = canonical.correctIndices.map { canonical.options[it] }.toSet()
            val displayedCorrectIndices = displayed.options.indices
                .filter { displayed.options[it] in canonicalCorrectTexts }
            assertEquals(displayedCorrectIndices.sorted(), displayed.correctIndices)

            vm.jumpToQuestion(idx)
            displayedCorrectIndices.forEach { vm.selectOption(it) }
        }
        vm.finishQuiz()
        advanceUntilIdle()

        val drillResult = vm.resultState.value!!
        assertEquals(drillQuestions.size, drillResult.correctCount)
        assertTrue(drillResult.passed)
        val drillRecord = storage.read().examHistory.first()
        assertEquals(drillQuestions.size, drillRecord.questionSnapshots.size)
        drillRecord.questionSnapshots.forEach { snap ->
            val canonical = repo.getQuestion(snap.questionId)!!
            assertEquals(canonical.correctIndices.toSet(), snap.selectedIndices)
            assertTrue(snap.isCorrect)
        }

        // FULL_MOCK must preserve canonical option order even when shuffleOptionsEnabled = true.
        assertTrue(vm.startQuiz(QuizMode.FULL_MOCK))
        val mockQuestions = vm.sessionState.value.questions
        mockQuestions.forEach { q ->
            val canonical = repo.getQuestion(q.id)!!
            assertEquals(canonical.options, q.options)
            assertEquals(canonical.correctIndices, q.correctIndices)
        }
        vm.abandonQuiz()
    }

    @Test
    fun mockExamSupportsPauseEliminateSaveResumeAndClearsOnFinishWithSnapshots() = runTest {
        val vm = QuizViewModel(repo, autoStartTimer = true)
        assertTrue(vm.startQuiz(QuizMode.FULL_MOCK))

        val session = vm.sessionState.value
        assertEquals(50, session.totalQuestions)
        assertEquals(5400, session.remainingSeconds)

        // Eliminate an option that is currently selected -> must unselect cleanly.
        val q0 = session.questions[0]
        val c0 = q0.correctIndices.first()
        val wrongQ0 = q0.options.indices.first { it !in q0.correctIndices }
        vm.selectOption(c0)
        assertEquals(setOf(c0), vm.sessionState.value.currentSelection)
        vm.toggleEliminateOption(c0)
        assertTrue(c0 in vm.sessionState.value.currentEliminated)
        assertTrue(vm.sessionState.value.currentSelection.isEmpty())

        // Re-selecting clears elimination.
        q0.correctIndices.forEach { vm.selectOption(it) }
        assertFalse(c0 in vm.sessionState.value.currentEliminated)
        vm.toggleEliminateOption(wrongQ0)
        assertTrue(wrongQ0 in vm.sessionState.value.currentEliminated)
        vm.toggleFlagCurrent()
        assertTrue(vm.sessionState.value.isCurrentFlagged)

        // Advance timer by 3 seconds, then pause timer and verify ticks/edits are blocked.
        advanceTimeBy(3000L)
        runCurrent()
        assertEquals(5397, vm.sessionState.value.remainingSeconds)
        assertEquals(3, vm.sessionState.value.elapsedSeconds)

        vm.togglePauseTimer()
        assertTrue(vm.sessionState.value.isPaused)
        advanceTimeBy(5000L)
        runCurrent()
        assertEquals(5397, vm.sessionState.value.remainingSeconds)
        assertEquals(3, vm.sessionState.value.elapsedSeconds)
        vm.selectOption(wrongQ0) // ignored while paused
        assertEquals(q0.correctIndices.toSet(), vm.sessionState.value.currentSelection)

        vm.togglePauseTimer()
        assertFalse(vm.sessionState.value.isPaused)
        vm.nextQuestion()
        val q1 = vm.sessionState.value.currentQuestion!!
        val wrongQ1 = q1.options.indices.first { it !in q1.correctIndices }
        vm.selectOption(wrongQ1)

        // Save and pause mock exam; subsequent abandonQuiz must NOT clear saved session.
        currentClockMs = 1_700_000_222_000L
        vm.saveAndPauseMockExam()
        advanceUntilIdle()
        assertFalse(vm.sessionState.value.isActive)
        vm.abandonQuiz()
        advanceUntilIdle()

        val saved = storage.read().savedQuizSession
        assertNotNull(saved)
        assertEquals(1, saved!!.currentIndex)
        assertEquals(5397, saved.remainingSeconds)
        assertEquals(3, saved.elapsedSeconds)
        assertEquals(1_700_000_222_000L, saved.savedAtEpochMs)
        assertEquals(setOf(q0.id), saved.flaggedQuestionIds)
        assertEquals(setOf(wrongQ0), saved.eliminatedOptions[q0.id])
        assertEquals(q0.correctIndices.toSet(), saved.answers[q0.id])
        assertEquals(setOf(wrongQ1), saved.answers[q1.id])

        // Resume into a fresh ViewModel instance and verify exact restoration.
        val resumedVm = QuizViewModel(repo, autoStartTimer = false)
        advanceUntilIdle()
        assertTrue(resumedVm.resumeSavedQuiz())
        val resumed = resumedVm.sessionState.value
        assertTrue(resumed.isActive)
        assertEquals(1, resumed.currentIndex)
        assertEquals(5397, resumed.remainingSeconds)
        assertEquals(3, resumed.elapsedSeconds)
        assertEquals(setOf(q0.id), resumed.flaggedQuestionIds)
        assertEquals(setOf(wrongQ0), resumed.eliminatedOptions[q0.id])
        assertEquals(q0.correctIndices.toSet(), resumed.answers[q0.id])
        assertEquals(setOf(wrongQ1), resumed.answers[q1.id])

        // Finish clears saved quiz and records questionSnapshots.
        resumedVm.finishQuiz()
        advanceUntilIdle()
        assertNull(storage.read().savedQuizSession)

        val record = storage.read().examHistory.first()
        assertEquals(50, record.questionSnapshots.size)
        assertEquals(q0.correctIndices.toSet(), record.questionSnapshots[0].selectedIndices)
        assertTrue(record.questionSnapshots[0].isCorrect)
        assertTrue(record.questionSnapshots[0].isFlagged)
        assertEquals(setOf(wrongQ1), record.questionSnapshots[1].selectedIndices)
        assertFalse(record.questionSnapshots[1].isCorrect)
        assertFalse(record.questionSnapshots[1].isFlagged)

        // openHistoryRecord reconstructs QuizResultUiState with isHistoryView = true.
        val historyVm = QuizViewModel(repo, autoStartTimer = false)
        advanceUntilIdle()
        assertTrue(historyVm.openHistoryRecord(record))
        val historyResult = historyVm.resultState.value
        assertNotNull(historyResult)
        assertTrue(historyResult!!.isHistoryView)
        assertEquals(50, historyResult.totalQuestions)
        assertEquals(1, historyResult.correctCount)
        assertEquals(2, historyResult.answeredCount)
        assertEquals(1, historyResult.flaggedCount)

        val emptyHistoryRecord = record.copy(questionSnapshots = emptyList())
        assertFalse(historyVm.openHistoryRecord(emptyHistoryRecord))
    }

    @Test
    fun unseenDrillCustomQuizRetryWrongAndEmptyGuardsWork() = runTest {
        val vm = QuizViewModel(repo, autoStartTimer = false)
        assertFalse(vm.startQuiz(QuizMode.BOOKMARK_REVIEW))
        assertFalse(vm.startQuiz(QuizMode.WEAK_REVIEW))
        assertFalse(vm.startRetryWrong())
        assertFalse(vm.startCustomQuiz("空", emptyList()))

        // Custom quiz with explicit subset
        val subset = repo.getQuestionsForSection("S5")
            .filter { it.difficulty == QuestionDifficulty.EXAM }
            .take(3)
        assertTrue(vm.startCustomQuiz("S5本番カスタム", subset))
        assertEquals(QuizMode.CUSTOM_DRILL, vm.sessionState.value.mode)
        assertEquals("S5本番カスタム", vm.sessionState.value.modeLabel)
        assertEquals(3, vm.sessionState.value.totalQuestions)
        vm.abandonQuiz()

        // UNSEEN_DRILL picks only unseen questions and returns false when all are seen
        val s6All = repo.getQuestionsForSection("S6")
        val remainingUnseen = s6All.take(2).map { it.id }.toSet()
        repo.recordQuestionAnswers(s6All.drop(2).map { it.id to true })
        advanceUntilIdle()

        assertTrue(vm.startQuiz(QuizMode.UNSEEN_DRILL, sectionId = "S6"))
        assertEquals(remainingUnseen, vm.sessionState.value.questions.map { it.id }.toSet())
        vm.finishQuiz()
        advanceUntilIdle()

        val allRemaining = repo.questions.filter { it.id !in storage.read().questionAttempts.keys }
        repo.recordQuestionAnswers(allRemaining.map { it.id to true })
        advanceUntilIdle()
        assertFalse(vm.startQuiz(QuizMode.UNSEEN_DRILL))

        // Retry wrong flow
        assertTrue(vm.startQuiz(QuizMode.QUICK_10))
        val qs = vm.sessionState.value.questions
        qs.forEachIndexed { idx, q ->
            vm.jumpToQuestion(idx)
            if (idx < 7) {
                q.correctIndices.forEach { vm.selectOption(it) }
            } else {
                val wrongIdx = q.options.indices.first { it !in q.correctIndices }
                vm.selectOption(wrongIdx)
            }
        }
        val expectedWrongIds = qs.drop(7).map { it.id }.toSet()
        vm.finishQuiz()
        advanceUntilIdle()
        assertEquals(7, vm.resultState.value!!.correctCount)
        assertTrue(vm.resultState.value!!.passed)

        assertTrue(vm.startRetryWrong())
        assertEquals(QuizMode.RETRY_WRONG, vm.sessionState.value.mode)
        assertEquals(expectedWrongIds, vm.sessionState.value.questions.map { it.id }.toSet())
        assertNull(vm.resultState.value)

        // discardSavedQuiz clears saved quiz session
        val mockVm = QuizViewModel(repo, autoStartTimer = false)
        assertTrue(mockVm.startQuiz(QuizMode.HALF_MOCK))
        mockVm.saveAndPauseMockExam()
        advanceUntilIdle()
        assertNotNull(storage.read().savedQuizSession)
        mockVm.discardSavedQuiz()
        advanceUntilIdle()
        assertNull(storage.read().savedQuizSession)
    }

    @Test
    fun bookmarkReviewAndTimerCountdownWork() = runTest {
        val targetQ = repo.questions.first()
        repo.setQuestionBookmarked(targetQ.id, true)
        advanceUntilIdle()

        val vm = QuizViewModel(repo, autoStartTimer = false)
        advanceUntilIdle()
        assertTrue(vm.startQuiz(QuizMode.BOOKMARK_REVIEW))
        assertEquals(listOf(targetQ.id), vm.sessionState.value.questions.map { it.id })
        vm.abandonQuiz()
        assertFalse(vm.sessionState.value.isActive)
        assertTrue(storage.read().examHistory.isEmpty())

        val timedVm = QuizViewModel(repo, autoStartTimer = true)
        assertTrue(timedVm.startQuiz(QuizMode.HALF_MOCK))
        assertEquals(2700, timedVm.sessionState.value.remainingSeconds)
        advanceTimeBy(3000L)
        runCurrent()
        assertEquals(2697, timedVm.sessionState.value.remainingSeconds)
        assertEquals(3, timedVm.sessionState.value.elapsedSeconds)
        timedVm.abandonQuiz()
    }
}
