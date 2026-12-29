package com.cdlmaster.app.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.CloudOrange
import com.cdlmaster.app.ui.theme.CloudPurple
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSessionScreen(
    viewModel: QuizViewModel,
    onFinishToResult: () -> Unit,
    onExitQuiz: () -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val progress by viewModel.progressFlow.collectAsStateWithLifecycle()
    val isDark = rememberIsDarkTheme()
    val haptic = LocalHapticFeedback.current

    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showNavigatorSheet by remember { mutableStateOf(false) }

    LaunchedEffect(session.isFinished) {
        if (session.isFinished) {
            onFinishToResult()
        }
    }

    BackHandler(enabled = session.isActive && !session.isFinished) {
        showExitDialog = true
    }

    val currentQuestion = session.currentQuestion
    if (!session.isActive && !session.isFinished || currentQuestion == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Quiz,
                    title = "演習セッションがありません",
                    description = "演習トップから模擬試験または分野別演習を開始してください。",
                    actionLabel = "演習トップへ戻る",
                    onAction = onExitQuiz
                )
            }
        }
        return
    }

    val section = remember(currentQuestion.sectionId) {
        viewModel.getSection(currentQuestion.sectionId)
    }
    val sectionAccent = readableSectionColor(section?.colorHex ?: "#1A73E8", isDark)
    val selectedIndices = session.currentSelection
    val isFlagged = session.isCurrentFlagged
    val isBookmarked = currentQuestion.id in progress.bookmarkedQuestionIds
    val progressFraction = if (session.totalQuestions > 0) {
        ((session.currentIndex + 1).toFloat() / session.totalQuestions).coerceIn(0f, 1f)
    } else {
        0f
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                SessionTopBar(
                    modeLabel = session.modeLabel,
                    currentIndex = session.currentIndex,
                    totalQuestions = session.totalQuestions,
                    remainingSeconds = session.remainingSeconds,
                    showPauseButton = session.mode.isMockExam && session.remainingSeconds != null,
                    isPaused = session.isPaused,
                    isFlagged = isFlagged,
                    isBookmarked = isBookmarked,
                    isDark = isDark,
                    onClose = { showExitDialog = true },
                    onTogglePause = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.togglePauseTimer()
                    },
                    onToggleFlag = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleFlagCurrent()
                    },
                    onToggleBookmark = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleBookmarkCurrent()
                    }
                )
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = sectionAccent,
                    trackColor = sectionAccent.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Butt
                )
            }
        },
        bottomBar = {
            SessionBottomBar(
                isMockExam = session.mode.isMockExam,
                isPaused = session.isPaused,
                isFirstQuestion = session.currentIndex == 0,
                isLastQuestion = session.isLastQuestion,
                isRevealed = session.isCurrentRevealed,
                canSubmitCurrent = selectedIndices.size == currentQuestion.selectCount,
                flaggedCount = session.flaggedCount,
                isDark = isDark,
                onPrevious = { viewModel.previousQuestion() },
                onNext = { viewModel.nextQuestion() },
                onOpenNavigator = { showNavigatorSheet = true },
                onSubmitDrillAnswer = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.submitCurrentAnswer()
                },
                onFinishDrill = { viewModel.finishQuiz() },
                onRequestFinishMock = { showSubmitDialog = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (session.isPaused) {
                PausedSessionOverlay(
                    modeLabel = session.modeLabel,
                    answeredCount = session.answeredCount,
                    totalQuestions = session.totalQuestions,
                    remainingSeconds = session.remainingSeconds,
                    isDark = isDark,
                    onResume = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.togglePauseTimer()
                    },
                    onSaveAndPause = {
                        viewModel.saveAndPauseMockExam()
                        onExitQuiz()
                    }
                )
            } else {
                AnimatedContent(
                    targetState = session.currentIndex,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(animationSpec = tween(220)) { width -> direction * (width / 6) } +
                            fadeIn(animationSpec = tween(180))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(180)) { width -> -direction * (width / 8) } +
                                fadeOut(animationSpec = tween(140)))
                    },
                    label = "questionTransition"
                ) { targetIndex ->
                    val targetQuestion = session.questions.getOrNull(targetIndex)
                        ?: return@AnimatedContent
                    val targetSection = remember(targetQuestion.sectionId) {
                        viewModel.getSection(targetQuestion.sectionId)
                    }
                    val targetAccent = readableSectionColor(targetSection?.colorHex ?: "#1A73E8", isDark)
                    val targetSelected = session.answers[targetQuestion.id].orEmpty()
                    val targetEliminated = session.eliminatedOptions[targetQuestion.id].orEmpty()
                    val targetRevealed = targetQuestion.id in session.revealedQuestionIds
                    val targetCorrect = remember(targetQuestion, targetSelected, targetRevealed) {
                        targetRevealed && ExamAnalytics.gradeQuestion(targetQuestion, targetSelected)
                    }
                    val questionScrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(questionScrollState)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuestionMetadataRow(
                            sectionId = targetQuestion.sectionId,
                            sectionAccent = targetAccent,
                            topicTag = targetQuestion.topicTag,
                            difficulty = targetQuestion.difficulty,
                            isMultiSelect = targetQuestion.isMultiSelect,
                            selectCount = targetQuestion.selectCount,
                            isDark = isDark
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = targetQuestion.questionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (targetQuestion.isMultiSelect) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    val exactSelected = targetSelected.size == targetQuestion.selectCount
                                    Text(
                                        text = "選択中: ${targetSelected.size} / ${targetQuestion.selectCount}（${targetQuestion.selectCount}つ選んでください）",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (exactSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            quizWarningColor(isDark)
                                        }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            targetQuestion.options.forEachIndexed { index, optionText ->
                                val isSelectedOption = index in targetSelected
                                val isEliminatedOption = index in targetEliminated
                                val isCorrectOption = index in targetQuestion.correctIndices
                                QuizOptionCard(
                                    letter = optionLetter(index),
                                    text = optionText,
                                    isMultiSelect = targetQuestion.isMultiSelect,
                                    isSelected = isSelectedOption,
                                    isEliminated = isEliminatedOption,
                                    isRevealed = targetRevealed,
                                    isCorrectOption = isCorrectOption,
                                    isDark = isDark,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.selectOption(index)
                                    },
                                    onToggleEliminate = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleEliminateOption(index)
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = targetRevealed,
                            enter = fadeIn() + expandVertically()
                        ) {
                            DrillFeedbackPanel(
                                question = targetQuestion,
                                isCorrect = targetCorrect,
                                isDark = isDark,
                                onOpenLesson = onOpenLesson
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (showNavigatorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNavigatorSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            QuestionNavigatorSheetContent(
                session = session,
                isDark = isDark,
                onSelectQuestion = { index ->
                    viewModel.jumpToQuestion(index)
                    showNavigatorSheet = false
                },
                onRequestSubmit = {
                    showNavigatorSheet = false
                    showSubmitDialog = true
                }
            )
        }
    }

    if (showExitDialog) {
        val isMock = session.mode.isMockExam
        if (isMock) {
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                title = { Text(text = "模擬試験を中断しますか？") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "現在の解答状況（${session.answeredCount}/${session.totalQuestions}問）を保存して後で再開するか、破棄して終了できます。"
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    showExitDialog = false
                                    viewModel.saveAndPauseMockExam()
                                    onExitQuiz()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "保存して中断")
                            }
                            OutlinedButton(
                                onClick = {
                                    showExitDialog = false
                                    viewModel.abandonQuiz()
                                    onExitQuiz()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, quizErrorColor(isDark).copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = quizErrorColor(isDark)
                                )
                            ) {
                                Text(text = "破棄して終了")
                            }
                            TextButton(
                                onClick = { showExitDialog = false },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = "試験に戻る")
                            }
                        }
                    }
                },
                confirmButton = {}
            )
        } else {
            AlertDialog(
                onDismissRequest = { showExitDialog = false },
                title = { Text(text = "演習を中断しますか？") },
                text = {
                    Text(
                        text = "演習を終了して前の画面に戻ります。すでに解説を確認した問題の履歴は保存されています。"
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            viewModel.abandonQuiz()
                            onExitQuiz()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = quizErrorColor(isDark)
                        )
                    ) {
                        Text(text = "中断する")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitDialog = false }) {
                        Text(text = "続ける")
                    }
                }
            )
        }
    }

    if (showSubmitDialog) {
        val unanswered = session.unansweredCount
        val flagged = session.flaggedCount
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text(text = "採点して終了しますか？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "解答済: ${session.answeredCount} / ${session.totalQuestions} 問")
                    if (unanswered > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = quizWarningColor(isDark),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "未解答の問題が ${unanswered} 問あります。",
                                color = quizWarningColor(isDark),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (flagged > 0) {
                        Text(
                            text = "見直しフラグ付き: ${flagged} 問",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        viewModel.finishQuiz()
                    }
                ) {
                    Text(text = "採点して終了")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text(text = "試験に戻る")
                }
            }
        )
    }
}

@Composable
private fun PausedSessionOverlay(
    modeLabel: String,
    answeredCount: Int,
    totalQuestions: Int,
    remainingSeconds: Int?,
    isDark: Boolean,
    onResume: () -> Unit,
    onSaveAndPause: () -> Unit
) {
    val accent = quizWarningColor(isDark)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircleOutline,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = "一時停止中",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val statusParts = buildList {
                    add("解答済 $answeredCount/$totalQuestions 問")
                    if (remainingSeconds != null) {
                        add("残り ${ExamAnalytics.formatDurationSeconds(remainingSeconds)}")
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = statusParts.joinToString(" ・ "),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "再開する")
                }
                OutlinedButton(
                    onClick = onSaveAndPause,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "保存して中断")
                }
            }
        }
    }
}

@Composable
private fun SessionTopBar(
    modeLabel: String,
    currentIndex: Int,
    totalQuestions: Int,
    remainingSeconds: Int?,
    showPauseButton: Boolean,
    isPaused: Boolean,
    isFlagged: Boolean,
    isBookmarked: Boolean,
    isDark: Boolean,
    onClose: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleFlag: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "演習を閉じる",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${currentIndex + 1} / $totalQuestions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (remainingSeconds != null) {
                val isCritical = remainingSeconds < 180
                val isLow = remainingSeconds < 600
                val timerAccent = when {
                    isPaused -> quizWarningColor(isDark)
                    isCritical -> quizErrorColor(isDark)
                    isLow -> quizWarningColor(isDark)
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val timerBg = when {
                    isPaused -> quizWarningColor(isDark).copy(alpha = 0.16f)
                    isCritical -> quizErrorColor(isDark).copy(alpha = 0.16f)
                    isLow -> quizWarningColor(isDark).copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    color = timerBg,
                    shape = RoundedCornerShape(10.dp),
                    border = if (isLow || isPaused) BorderStroke(1.dp, timerAccent.copy(alpha = 0.45f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "残り時間",
                            tint = timerAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = ExamAnalytics.formatDurationSeconds(remainingSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = timerAccent
                        )
                    }
                }
            }
            if (showPauseButton) {
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (isPaused) "試験を再開" else "タイマーを一時停止",
                        tint = if (isPaused) quizWarningColor(isDark) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(
                onClick = onToggleFlag,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                    contentDescription = if (isFlagged) "見直しフラグを外す" else "見直しフラグを付ける",
                    tint = if (isFlagged) quizWarningColor(isDark) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isBookmarked) "ブックマーク解除" else "ブックマーク保存",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionMetadataRow(
    sectionId: String,
    sectionAccent: Color,
    topicTag: String,
    difficulty: QuestionDifficulty,
    isMultiSelect: Boolean,
    selectCount: Int,
    isDark: Boolean
) {
    val difficultyColor = when (difficulty) {
        QuestionDifficulty.BASIC -> quizSuccessColor(isDark)
        QuestionDifficulty.STANDARD -> MaterialTheme.colorScheme.primary
        QuestionDifficulty.EXAM -> readableAccentColor(CloudOrange, isDark)
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SectionBadge(label = sectionId, color = sectionAccent)

        if (topicTag.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Text(
                    text = topicTag,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Surface(
            color = difficultyColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = difficulty.labelJa,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = difficultyColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (isMultiSelect) {
            val multiAccent = readableAccentColor(CloudPurple, isDark)
            Surface(
                color = multiAccent.copy(alpha = if (isDark) 0.20f else 0.12f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, multiAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = null,
                        tint = multiAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "複数選択（${selectCount}つ選択）",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = multiAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizOptionCard(
    letter: String,
    text: String,
    isMultiSelect: Boolean,
    isSelected: Boolean,
    isEliminated: Boolean,
    isRevealed: Boolean,
    isCorrectOption: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onToggleEliminate: () -> Unit
) {
    val success = quizSuccessColor(isDark)
    val error = quizErrorColor(isDark)
    val dimmed = isEliminated && !isRevealed

    val targetContainer = when {
        isRevealed && isCorrectOption -> success.copy(alpha = if (isDark) 0.18f else 0.10f)
        isRevealed && isSelected && !isCorrectOption -> error.copy(alpha = if (isDark) 0.18f else 0.10f)
        !isRevealed && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.65f)
        dimmed -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> MaterialTheme.colorScheme.surface
    }
    val targetBorder = when {
        isRevealed && isCorrectOption -> success
        isRevealed && isSelected && !isCorrectOption -> error
        !isRevealed && isSelected -> MaterialTheme.colorScheme.primary
        dimmed -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor by animateColorAsState(targetContainer, label = "optionContainer")
    val borderColor by animateColorAsState(targetBorder, label = "optionBorder")
    val borderWidth = if (isSelected || (isRevealed && isCorrectOption)) 2.dp else 1.dp

    val leadingIcon = when {
        isMultiSelect && isSelected -> Icons.Rounded.CheckBox
        isMultiSelect -> Icons.Rounded.CheckBoxOutlineBlank
        isSelected -> Icons.Rounded.RadioButtonChecked
        else -> Icons.Rounded.RadioButtonUnchecked
    }
    val leadingTint = when {
        isRevealed && isCorrectOption -> success
        isRevealed && isSelected && !isCorrectOption -> error
        !isRevealed && isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val contentAlpha = if (dimmed) 0.45f else 1f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .semantics { selected = isSelected }
            .clickable(enabled = !isRevealed, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
                    .alpha(contentAlpha)
            )
            Surface(
                color = leadingTint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .padding(top = 1.dp)
                    .alpha(contentAlpha)
            ) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = leadingTint,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = if (isRevealed) 8.dp else 0.dp)
                    .alpha(contentAlpha)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (dimmed) TextDecoration.LineThrough else TextDecoration.None
                )
                if (isRevealed && (isCorrectOption || isSelected)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val statusLabel = when {
                        isCorrectOption && isSelected -> "正解（あなたの選択）"
                        isCorrectOption -> "正解"
                        else -> "誤答（あなたの選択）"
                    }
                    val statusColor = if (isCorrectOption) success else error
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isCorrectOption) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }
            if (!isRevealed) {
                IconButton(
                    onClick = onToggleEliminate,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isEliminated) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (isEliminated) "選択肢の除外を解除" else "この選択肢を除外（消去法）",
                        tint = if (isEliminated) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrillFeedbackPanel(
    question: Question,
    isCorrect: Boolean,
    isDark: Boolean,
    onOpenLesson: (String) -> Unit
) {
    val accent = if (isCorrect) quizSuccessColor(isDark) else quizErrorColor(isDark)
    val correctLetters = question.correctIndices.sorted().joinToString(", ") { optionLetter(it) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = if (isDark) 0.20f else 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = if (isCorrect) "正解！" else "不正解",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "正解の選択肢: $correctLetters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "解説",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = question.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (question.optionExplanations.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "各選択肢のポイント",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        question.optionExplanations.forEachIndexed { index, exp ->
                            val isOptionCorrect = index in question.correctIndices
                            val chipColor = if (isOptionCorrect) {
                                quizSuccessColor(isDark)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = chipColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    Text(
                                        text = optionLetter(index),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = chipColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = exp,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (question.relatedLessonId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = { onOpenLesson(question.relatedLessonId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "関連レッスンを見る")
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionBottomBar(
    isMockExam: Boolean,
    isPaused: Boolean,
    isFirstQuestion: Boolean,
    isLastQuestion: Boolean,
    isRevealed: Boolean,
    canSubmitCurrent: Boolean,
    flaggedCount: Int,
    isDark: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenNavigator: () -> Unit,
    onSubmitDrillAnswer: () -> Unit,
    onFinishDrill: () -> Unit,
    onRequestFinishMock: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 4.dp
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = !isFirstQuestion && !isPaused,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(text = "前へ", maxLines = 1)
                }

                if (isMockExam) {
                    FilledTonalButton(
                        onClick = onOpenNavigator,
                        enabled = !isPaused,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "一覧", maxLines = 1)
                        if (flaggedCount > 0) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(quizWarningColor(isDark))
                            )
                        }
                    }

                    Button(
                        onClick = if (isLastQuestion) onRequestFinishMock else onNext,
                        enabled = !isPaused,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isLastQuestion) "採点して終了" else "次の問題へ",
                            maxLines = 1
                        )
                        if (!isLastQuestion) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    when {
                        !isRevealed -> {
                            Button(
                                onClick = onSubmitDrillAnswer,
                                enabled = canSubmitCurrent && !isPaused,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text(text = "解答を確認")
                            }
                        }
                        !isLastQuestion -> {
                            Button(
                                onClick = onNext,
                                enabled = !isPaused,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text(text = "次の問題へ")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        else -> {
                            Button(
                                onClick = onFinishDrill,
                                enabled = !isPaused,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text(text = "結果を見る")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionNavigatorSheetContent(
    session: QuizSessionUiState,
    isDark: Boolean,
    onSelectQuestion: (Int) -> Unit,
    onRequestSubmit: () -> Unit
) {
    val warning = quizWarningColor(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "問題一覧",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "解答済 ${session.answeredCount}/${session.totalQuestions}問・未解答 ${session.unansweredCount}問・フラグ ${session.flaggedCount}問",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavigatorLegendItem(
                label = "現在",
                fillColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.primary
            )
            NavigatorLegendItem(
                label = "解答済",
                fillColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            )
            NavigatorLegendItem(
                label = "未解答",
                fillColor = MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(warning)
                )
                Text(
                    text = "フラグ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 52.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(session.questions, key = { index, q -> "${q.id}_$index" }) { index, question ->
                val isCurrent = index == session.currentIndex
                val isAnswered = session.answers[question.id]?.isNotEmpty() == true
                val isFlagged = question.id in session.flaggedQuestionIds

                val fillColor = when {
                    isAnswered -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val borderColor = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    isAnswered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val borderWidth = if (isCurrent) 2.5.dp else 1.dp

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(fillColor)
                        .clickable { onSelectQuestion(index) }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(borderWidth, borderColor)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isCurrent || isAnswered) FontWeight.Bold else FontWeight.Medium,
                                color = if (isAnswered) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                    if (isFlagged) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(warning)
                        )
                    }
                }
            }
        }

        Button(
            onClick = onRequestSubmit,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(text = "採点して終了")
        }
    }
}

@Composable
private fun NavigatorLegendItem(
    label: String,
    fillColor: Color,
    borderColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.size(12.dp),
            color = fillColor,
            shape = RoundedCornerShape(3.dp),
            border = BorderStroke(1.5.dp, borderColor)
        ) {}
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
