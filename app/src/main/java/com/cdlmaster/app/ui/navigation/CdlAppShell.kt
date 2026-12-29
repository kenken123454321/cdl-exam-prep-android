package com.cdlmaster.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cdlmaster.app.R
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.CdlRepository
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
import com.cdlmaster.app.ui.study.GlossaryScreen
import com.cdlmaster.app.ui.study.LessonDetailScreen
import com.cdlmaster.app.ui.study.ServiceMatrixScreen
import com.cdlmaster.app.ui.study.StudyHubScreen
import com.cdlmaster.app.ui.study.StudyViewModel
import kotlinx.coroutines.launch

private data class BottomNavDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

private val bottomDestinations = listOf(
    BottomNavDestination(Screen.HOME, R.string.nav_home, Icons.Rounded.Home),
    BottomNavDestination(Screen.STUDY, R.string.nav_study, Icons.AutoMirrored.Rounded.MenuBook),
    BottomNavDestination(Screen.QUIZ, R.string.nav_quiz, Icons.Rounded.Quiz),
    BottomNavDestination(Screen.STATS, R.string.nav_stats, Icons.Rounded.Analytics)
)

@Composable
fun CdlAppShell(
    repository: CdlRepository,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.provideFactory(repository)
    )
    val studyViewModel: StudyViewModel = viewModel(
        factory = StudyViewModel.provideFactory(repository)
    )
    val quizViewModel: QuizViewModel = viewModel(
        factory = QuizViewModel.provideFactory(repository)
    )
    val statsViewModel: StatsViewModel = viewModel(
        factory = StatsViewModel.provideFactory(repository)
    )

    val progress by repository.progressFlow.collectAsStateWithLifecycle(
        initialValue = UserProgress()
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in Screen.bottomBarRoutes
    var lastQuizOriginTab by rememberSaveable { mutableStateOf<String?>(null) }

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun resolveQuizOriginTab(): String? = when (currentRoute) {
        in Screen.bottomBarRoutes -> currentRoute
        Screen.SERVICE_MATRIX, Screen.LESSON_ROUTE -> Screen.STUDY
        Screen.QUESTION_BROWSER -> Screen.QUIZ
        else -> lastQuizOriginTab
    }

    fun launchQuiz(
        mode: QuizMode,
        sectionId: String? = null,
        difficulty: QuestionDifficulty? = null
    ) {
        val started = quizViewModel.startQuiz(
            mode = mode,
            sectionId = sectionId,
            difficulty = difficulty
        )
        if (started) {
            lastQuizOriginTab = resolveQuizOriginTab()
            navController.navigate(Screen.QUIZ_SESSION) {
                launchSingleTop = true
            }
        } else {
            val message = when (mode) {
                QuizMode.WEAK_REVIEW -> "現在、苦手問題はありません。まずは演習を解いてみましょう。"
                QuizMode.BOOKMARK_REVIEW -> "ブックマークした問題がまだありません。"
                QuizMode.RETRY_WRONG -> "直近で間違えた問題はありません。"
                QuizMode.UNSEEN_DRILL -> "未解答の問題はありません。すべての問題に挑戦済みです。"
                QuizMode.CUSTOM_DRILL -> "条件に一致する問題が見つかりませんでした。"
                else -> "出題できる問題が見つかりませんでした。"
            }
            showMessage(message)
        }
    }

    fun launchCustomQuiz(label: String, customQuestions: List<Question>) {
        if (quizViewModel.startCustomQuiz(label, customQuestions)) {
            lastQuizOriginTab = resolveQuizOriginTab() ?: Screen.QUIZ
            navController.navigate(Screen.QUIZ_SESSION) {
                launchSingleTop = true
            }
        } else {
            showMessage("出題できる問題が見つかりませんでした。")
        }
    }

    fun resumeSavedQuiz() {
        if (quizViewModel.resumeSavedQuiz()) {
            lastQuizOriginTab = resolveQuizOriginTab()
            navController.navigate(Screen.QUIZ_SESSION) {
                launchSingleTop = true
            }
        } else {
            showMessage("再開できる保存済みセッションが見つかりませんでした。")
        }
    }

    fun openHistoryRecord(record: MockExamRecord) {
        if (quizViewModel.openHistoryRecord(record)) {
            lastQuizOriginTab = resolveQuizOriginTab() ?: Screen.STATS
            navController.navigate(Screen.QUIZ_RESULT) {
                launchSingleTop = true
            }
        } else {
            showMessage("この履歴には詳細な解答データがありません。")
        }
    }

    fun openSectionStudy(sectionId: String) {
        val sectionLessons = repository.getLessonsForSection(sectionId)
        val targetLesson = sectionLessons.firstOrNull { it.id !in progress.completedLessonIds }
            ?: sectionLessons.firstOrNull()
        if (targetLesson != null) {
            navController.navigate(Screen.lesson(targetLesson.id))
        } else {
            navigateToTab(Screen.STUDY)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomDestinations.forEach { destination ->
                        val selected = currentRoute == destination.route
                        val label = stringResource(destination.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = label
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Screen.HOME) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onStartQuick10 = { launchQuiz(QuizMode.QUICK_10) },
                    onStartFullMock = { launchQuiz(QuizMode.FULL_MOCK) },
                    onStartWeakReview = { launchQuiz(QuizMode.WEAK_REVIEW) },
                    onOpenFlashcards = {
                        navController.navigate(Screen.flashcards())
                    },
                    onOpenStudyHub = { navigateToTab(Screen.STUDY) },
                    onOpenSectionStudy = ::openSectionStudy,
                    onOpenSectionQuiz = { sectionId ->
                        launchQuiz(QuizMode.SECTION_DRILL, sectionId)
                    },
                    onResumeSavedQuiz = ::resumeSavedQuiz
                )
            }

            composable(Screen.STUDY) {
                StudyHubScreen(
                    viewModel = studyViewModel,
                    onOpenLesson = { lessonId ->
                        navController.navigate(Screen.lesson(lessonId))
                    },
                    onOpenFlashcards = { sectionId ->
                        navController.navigate(Screen.flashcards(sectionId))
                    },
                    onOpenGlossary = { sectionId ->
                        navController.navigate(Screen.glossary(sectionId))
                    },
                    onOpenServiceMatrix = {
                        navController.navigate(Screen.SERVICE_MATRIX) {
                            launchSingleTop = true
                        }
                    },
                    onStartSectionQuiz = { sectionId ->
                        launchQuiz(QuizMode.SECTION_DRILL, sectionId)
                    }
                )
            }

            composable(Screen.QUIZ) {
                QuizHubScreen(
                    viewModel = quizViewModel,
                    onStartQuiz = { mode, sectionId, difficulty ->
                        launchQuiz(mode, sectionId, difficulty)
                    },
                    onResumeSavedQuiz = ::resumeSavedQuiz,
                    onOpenQuestionBrowser = {
                        navController.navigate(Screen.QUESTION_BROWSER) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.STATS) {
                StatsScreen(
                    viewModel = statsViewModel,
                    onStartMockExam = { launchQuiz(QuizMode.FULL_MOCK) },
                    onOpenHistoryRecord = ::openHistoryRecord,
                    onShowMessage = ::showMessage
                )
            }

            composable(
                route = Screen.LESSON_ROUTE,
                arguments = listOf(
                    navArgument(Screen.ARG_LESSON_ID) {
                        type = NavType.StringType
                    },
                    navArgument(Screen.ARG_FROM_QUIZ) {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val lessonId = backStackEntry.arguments
                    ?.getString(Screen.ARG_LESSON_ID)
                    .orEmpty()
                val fromQuiz = backStackEntry.arguments
                    ?.getBoolean(Screen.ARG_FROM_QUIZ)
                    ?: false
                LessonDetailScreen(
                    lessonId = lessonId,
                    fromQuiz = fromQuiz,
                    viewModel = studyViewModel,
                    onBack = { navController.popBackStack() },
                    onStartSectionQuiz = { sectionId ->
                        launchQuiz(QuizMode.SECTION_DRILL, sectionId)
                    },
                    onOpenLesson = { nextLessonId ->
                        val currentId = navController.currentDestination?.id
                        navController.navigate(Screen.lesson(nextLessonId, fromQuiz = fromQuiz)) {
                            if (currentId != null) {
                                popUpTo(currentId) {
                                    inclusive = true
                                }
                            }
                        }
                    }
                )
            }

            composable(Screen.SERVICE_MATRIX) {
                ServiceMatrixScreen(
                    viewModel = studyViewModel,
                    onBack = { navController.popBackStack() },
                    onStartSectionQuiz = { sectionId ->
                        launchQuiz(QuizMode.SECTION_DRILL, sectionId)
                    }
                )
            }

            composable(Screen.QUESTION_BROWSER) {
                QuestionBrowserScreen(
                    viewModel = quizViewModel,
                    onBack = { navController.popBackStack() },
                    onStartCustomQuiz = ::launchCustomQuiz
                )
            }

            composable(
                route = Screen.FLASHCARDS_ROUTE,
                arguments = listOf(
                    navArgument(Screen.ARG_SECTION_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val sectionId = backStackEntry.arguments
                    ?.getString(Screen.ARG_SECTION_ID)
                    ?.takeIf { it.isNotBlank() }
                FlashcardScreen(
                    initialSectionId = sectionId,
                    viewModel = studyViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.GLOSSARY_ROUTE,
                arguments = listOf(
                    navArgument(Screen.ARG_SECTION_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val sectionId = backStackEntry.arguments
                    ?.getString(Screen.ARG_SECTION_ID)
                    ?.takeIf { it.isNotBlank() }
                GlossaryScreen(
                    initialSectionId = sectionId,
                    viewModel = studyViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.QUIZ_SESSION) {
                QuizSessionScreen(
                    viewModel = quizViewModel,
                    onFinishToResult = {
                        navController.navigate(Screen.QUIZ_RESULT) {
                            popUpTo(Screen.QUIZ_SESSION) {
                                inclusive = true
                            }
                        }
                    },
                    onExitQuiz = {
                        quizViewModel.abandonQuiz()
                        navController.popBackStack()
                    },
                    onOpenLesson = { lessonId ->
                        navController.navigate(Screen.lesson(lessonId, fromQuiz = true))
                    }
                )
            }

            composable(Screen.QUIZ_RESULT) {
                QuizResultScreen(
                    viewModel = quizViewModel,
                    onDone = {
                        val preferredTab = lastQuizOriginTab?.takeIf { it in Screen.bottomBarRoutes }
                        val poppedToPreferred = preferredTab != null && navController.popBackStack(
                            route = preferredTab,
                            inclusive = false
                        )
                        if (!poppedToPreferred) {
                            val poppedAny = listOf(
                                Screen.QUIZ,
                                Screen.STATS,
                                Screen.STUDY,
                                Screen.HOME
                            ).any { tab ->
                                navController.popBackStack(
                                    route = tab,
                                    inclusive = false
                                )
                            }
                            if (!poppedAny) {
                                navigateToTab(Screen.HOME)
                            }
                        }
                        lastQuizOriginTab = null
                    },
                    onRetryWrong = {
                        val started = quizViewModel.startRetryWrong()
                        if (started) {
                            navController.navigate(Screen.QUIZ_SESSION) {
                                popUpTo(Screen.QUIZ_RESULT) {
                                    inclusive = true
                                }
                            }
                        } else {
                            showMessage("解き直す間違い問題はありません。")
                        }
                    },
                    onOpenLesson = { lessonId ->
                        navController.navigate(Screen.lesson(lessonId, fromQuiz = true))
                    }
                )
            }
        }
    }
}
