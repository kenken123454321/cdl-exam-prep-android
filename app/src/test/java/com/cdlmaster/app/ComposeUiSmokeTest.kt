package com.cdlmaster.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.cdlmaster.app.data.model.ExamQuestionSnapshot
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.QuestionAttempt
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SectionScore
import com.cdlmaster.app.data.model.ThemePreference
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
import com.cdlmaster.app.data.store.InMemoryProgressStorage
import com.cdlmaster.app.ui.home.HomeScreen
import com.cdlmaster.app.ui.home.HomeViewModel
import com.cdlmaster.app.ui.quiz.QuestionBrowserScreen
import com.cdlmaster.app.ui.quiz.QuizHubScreen
import com.cdlmaster.app.ui.quiz.QuizResultScreen
import com.cdlmaster.app.ui.quiz.QuizSessionScreen
import com.cdlmaster.app.ui.quiz.QuizViewModel
import com.cdlmaster.app.ui.stats.StatsScreen
import com.cdlmaster.app.ui.stats.StatsViewModel
import com.cdlmaster.app.ui.study.FlashcardScreen
import com.cdlmaster.app.ui.study.LessonDetailScreen
import com.cdlmaster.app.ui.study.ServiceMatrixScreen
import com.cdlmaster.app.ui.study.StudyHubScreen
import com.cdlmaster.app.ui.study.StudyViewModel
import com.cdlmaster.app.ui.theme.CdlTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComposeUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun createRepo(initialProgress: UserProgress = UserProgress()): CdlRepository {
        val bundles = ContentIntegrityTest.loadBundlesFromAssets()
        val matrix = ContentIntegrityTest.loadServiceMatrixFromAssets()
        val storage = InMemoryProgressStorage(initialProgress)
        return CdlRepository(
            bundles = bundles,
            storage = storage,
            epochDayProvider = { 200L },
            clockMsProvider = { 1_700_000_000_000L },
            random = Random(42),
            serviceMatrix = matrix
        )
    }

    @Test
    fun homeScreenRendersInLightAndDarkTheme() {
        val repo = createRepo(
            UserProgress(
                dailyActivityCounts = mapOf(200L to 5),
                dailyGoalQuestions = 15,
                studyStreakDays = 3,
                lastStudyDateEpochDay = 200L
            )
        )
        val vm = HomeViewModel(repo)

        composeRule.setContent {
            CdlTheme(darkTheme = false) {
                HomeScreen(
                    viewModel = vm,
                    onStartQuick10 = {},
                    onStartFullMock = {},
                    onStartWeakReview = {},
                    onOpenFlashcards = {},
                    onOpenStudyHub = {},
                    onOpenSectionStudy = {},
                    onOpenSectionQuiz = {},
                    onResumeSavedQuiz = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("CDL試験対策").assertIsDisplayed()
        composeRule.onNodeWithText("合格準備度スコア", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("今日の目標", substring = true).assertIsDisplayed()
    }

    @Test
    fun studyHubAndServiceMatrixRenderAndFilterInDarkTheme() {
        val repo = createRepo()
        val studyVm = StudyViewModel(repo)

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                StudyHubScreen(
                    viewModel = studyVm,
                    onOpenLesson = {},
                    onOpenFlashcards = {},
                    onOpenGlossary = {},
                    onOpenServiceMatrix = {},
                    onStartSectionQuiz = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Google Cloud 製品選び分けチートシート").assertIsDisplayed()
        composeRule.onNodeWithText("今日の復習対象カードが 96枚 あります").assertIsDisplayed()
        composeRule.onNodeWithText("今日の復習 96枚").assertIsDisplayed()
    }

    @Test
    fun serviceMatrixShowsCategoriesAndFiltersByKeyword() {
        val repo = createRepo()
        val studyVm = StudyViewModel(repo)

        composeRule.setContent {
            CdlTheme(darkTheme = false) {
                ServiceMatrixScreen(
                    viewModel = studyVm,
                    onBack = {},
                    onStartSectionQuiz = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("M1").assertIsDisplayed()
        composeRule.onNodeWithText("M6 運用・SRE").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("要件・製品名・引っ掛け・比較表を検索", substring = true)
            .performTextInput("Spanner")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("M1").assertIsDisplayed()
        composeRule.onAllNodes(hasText("Spanner", substring = true)).onFirst().assertIsDisplayed()
    }

    @Test
    fun lessonDetailSupportsFromQuizKeyTermSheetAndInlineMiniQuiz() {
        val repo = createRepo()
        val studyVm = StudyViewModel(repo)
        val lesson = repo.getLesson("S1_L1")!!
        var backClicked = false

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                LessonDetailScreen(
                    lessonId = lesson.id,
                    fromQuiz = true,
                    viewModel = studyVm,
                    onBack = { backClicked = true },
                    onStartSectionQuiz = {},
                    onOpenLesson = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("演習から解説レッスンを参照中・タップで演習に戻る").assertIsDisplayed()
        composeRule.onNodeWithText("演習に戻る").performScrollTo().assertIsDisplayed()

        // Tap first keyTerm chip to open bottom sheet
        val firstTerm = lesson.keyTerms.first()
        composeRule.onNodeWithText(firstTerm).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("閉じる").performClick()
        composeRule.waitForIdle()

        // Scroll to inline understanding check section and tap an option
        composeRule.onNodeWithText("理解度チェック", substring = true).performScrollTo().assertIsDisplayed()
        val firstMiniQ = studyVm.getQuestionsForLesson(lesson.id)
            .sortedWith(
                compareBy<com.cdlmaster.app.data.model.Question> { it.isMultiSelect }
                    .thenBy {
                        when (it.difficulty) {
                            com.cdlmaster.app.data.model.QuestionDifficulty.BASIC -> 0
                            com.cdlmaster.app.data.model.QuestionDifficulty.STANDARD -> 1
                            com.cdlmaster.app.data.model.QuestionDifficulty.EXAM -> 2
                        }
                    }
                    .thenBy { it.id }
            )
            .first()
        val correctOptText = firstMiniQ.options[firstMiniQ.correctIndices.first()]
        composeRule.onNodeWithText(correctOptText).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(firstMiniQ.explanation).performScrollTo().assertIsDisplayed()

        // Tap footer / banner return action
        composeRule.onNodeWithText("演習から解説レッスンを参照中", substring = true).performScrollTo().performClick()
        assertTrue(backClicked)
    }

    @Test
    fun lessonDetailRendersNormalModeInLightTheme() {
        val repo = createRepo()
        val studyVm = StudyViewModel(repo)

        composeRule.setContent {
            CdlTheme(darkTheme = false) {
                LessonDetailScreen(
                    lessonId = "S2_L1",
                    fromQuiz = false,
                    viewModel = studyVm,
                    onBack = {},
                    onStartSectionQuiz = {},
                    onOpenLesson = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("理解度チェック", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun flashcardScreenFlipsToBackShowingPerfectRating() {
        val repo = createRepo()
        val studyVm = StudyViewModel(repo)
        val firstCard = repo.getFlashcardsForSection("S1").first()

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                FlashcardScreen(
                    initialSectionId = "S1",
                    viewModel = studyVm,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("タップして答えを見る").assertIsDisplayed()
        composeRule.onNodeWithText(firstCard.front).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(firstCard.back).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("完璧！").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quizHubRendersCoreV2CardsInLightTheme() {
        val repo = createRepo()
        val quizVm = QuizViewModel(repo, autoStartTimer = false)

        composeRule.setContent {
            CdlTheme(darkTheme = false) {
                QuizHubScreen(
                    viewModel = quizVm,
                    onStartQuiz = { _, _, _ -> },
                    onResumeSavedQuiz = {},
                    onOpenQuestionBrowser = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("本番模擬試験", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("未解答集中演習", substring = true))
        composeRule.onNodeWithText("未解答集中演習", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("問題ブラウザ・検索", substring = true))
        composeRule.onNodeWithText("問題ブラウザ・検索", substring = true).assertIsDisplayed()
    }

    @Test
    fun questionBrowserRendersSearchAndFilteredStartButton() {
        val repo = createRepo()
        val quizVm = QuizViewModel(repo, autoStartTimer = false)

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                QuestionBrowserScreen(
                    viewModel = quizVm,
                    onBack = {},
                    onStartCustomQuiz = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("問題ブラウザ・検索").assertIsDisplayed()
        composeRule.onNodeWithText("絞り込んだ", substring = true).assertIsDisplayed()
    }

    @Test
    fun quizSessionRendersOptionsEliminationAndDrillSubmit() {
        val repo = createRepo(UserProgress(shuffleOptionsEnabled = false))
        val quizVm = QuizViewModel(repo, autoStartTimer = false)
        assertTrue(quizVm.startQuiz(QuizMode.SECTION_DRILL, "S1"))
        val currentQ = quizVm.sessionState.value.currentQuestion!!

        composeRule.setContent {
            CdlTheme(darkTheme = false) {
                QuizSessionScreen(
                    viewModel = quizVm,
                    onFinishToResult = {},
                    onExitQuiz = {},
                    onOpenLesson = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(currentQ.options.first()).assertIsDisplayed()
        composeRule.onAllNodes(
            androidx.compose.ui.test.hasContentDescription("この選択肢を除外（消去法）")
        ).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("選択肢の除外を解除").assertIsDisplayed()

        // Select correct option(s) and submit inline feedback
        currentQ.correctIndices.forEach { idx ->
            composeRule.onNodeWithText(currentQ.options[idx]).performScrollTo().performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("解答を確認").performClick()
        composeRule.waitForIdle()
        assertTrue(quizVm.sessionState.value.isCurrentRevealed)
    }

    @Test
    fun quizResultRendersPassScoreRingInDarkTheme() {
        val repo = createRepo()
        val quizVm = QuizViewModel(repo, autoStartTimer = false)
        val q1 = repo.questions[0]
        val record = MockExamRecord(
            id = "mock-1",
            modeLabel = "本番模擬試験",
            mode = QuizMode.FULL_MOCK,
            totalQuestions = 1,
            correctCount = 1,
            durationSeconds = 120,
            timestampEpochMs = 1_700_000_000_000L,
            passed = true,
            sectionBreakdown = mapOf(q1.sectionId to SectionScore(1, 1)),
            questionSnapshots = listOf(
                ExamQuestionSnapshot(
                    questionId = q1.id,
                    selectedIndices = q1.correctIndices.toSet(),
                    isCorrect = true,
                    isFlagged = false
                )
            )
        )
        assertTrue(quizVm.openHistoryRecord(record))

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                QuizResultScreen(
                    viewModel = quizVm,
                    onDone = {},
                    onRetryWrong = {},
                    onOpenLesson = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("合格ライン達成！").assertIsDisplayed()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
    }

    @Test
    fun statsScreenRendersChartsAndThemeControls() {
        val q1 = ContentIntegrityTest.loadBundlesFromAssets().first().questions.first()
        val repo = createRepo(
            UserProgress(
                themePreference = ThemePreference.DARK,
                dailyActivityCounts = mapOf(198L to 6, 199L to 10, 200L to 15),
                questionAttempts = mapOf(
                    q1.id to QuestionAttempt(totalAttempts = 1, correctAttempts = 1, lastWasCorrect = true)
                ),
                examHistory = listOf(
                    MockExamRecord(
                        id = "h1",
                        modeLabel = "本番模擬試験",
                        mode = QuizMode.FULL_MOCK,
                        totalQuestions = 50,
                        correctCount = 38,
                        durationSeconds = 2400,
                        timestampEpochMs = 1_700_000_000_000L,
                        passed = true,
                        sectionBreakdown = mapOf("S1" to SectionScore(7, 9))
                    )
                )
            )
        )
        val statsVm = StatsViewModel(repo)

        composeRule.setContent {
            CdlTheme(darkTheme = true) {
                StatsScreen(
                    viewModel = statsVm,
                    onStartMockExam = {},
                    onOpenHistoryRecord = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("6軸レーダー", substring = true))
        composeRule.onNodeWithText("6軸レーダー", substring = true).assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("直近7日間の演習数", substring = true))
        composeRule.onNodeWithText("直近7日間の演習数", substring = true).assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("模試スコア推移", substring = true))
        composeRule.onNodeWithText("模試スコア推移", substring = true).assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("学習・表示設定", substring = true))
        composeRule.onNodeWithText("システム連動").assertIsDisplayed()
        composeRule.onNodeWithText("ライト").assertIsDisplayed()
        composeRule.onNodeWithText("ダーク").assertIsDisplayed()
    }
}
