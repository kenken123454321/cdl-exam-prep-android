package com.cdlmaster.app.ui.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.model.QuizMode
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.repository.SectionMastery
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.CloudGreen
import com.cdlmaster.app.ui.theme.CloudGreenNight
import com.cdlmaster.app.ui.theme.CloudOrange
import com.cdlmaster.app.ui.theme.CloudRed
import com.cdlmaster.app.ui.theme.CloudRedNight
import com.cdlmaster.app.ui.theme.CloudTeal
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizHubScreen(
    viewModel: QuizViewModel,
    onStartQuiz: (QuizMode, String?, QuestionDifficulty?) -> Unit,
    onResumeSavedQuiz: () -> Unit,
    onOpenQuestionBrowser: () -> Unit
) {
    val progress by viewModel.progressFlow.collectAsStateWithLifecycle()
    val isDark = rememberIsDarkTheme()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedDifficultyName by rememberSaveable { mutableStateOf("") }
    val selectedDifficulty = QuestionDifficulty.entries.firstOrNull { it.name == selectedDifficultyName }
    var showDiscardSavedDialog by remember { mutableStateOf(false) }

    val weakCount = remember(progress, viewModel.questions) {
        viewModel.weakCountFor(progress)
    }
    val bookmarkCount = remember(progress, viewModel.questions) {
        viewModel.bookmarkCountFor(progress)
    }
    val unseenCount = remember(progress, viewModel.questions) {
        viewModel.unseenCountFor(progress)
    }
    val sections = viewModel.sections
    val savedSession = progress.savedQuizSession

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = "演習",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DisclaimerNoteCard()
            }

            if (savedSession != null) {
                item(key = "saved_session_banner") {
                    SavedQuizBannerCard(
                        saved = savedSession,
                        isDark = isDark,
                        onResume = onResumeSavedQuiz,
                        onDiscard = { showDiscardSavedDialog = true }
                    )
                }
            }

            item {
                FullMockHeroCard(
                    isDark = isDark,
                    onClick = { onStartQuiz(QuizMode.FULL_MOCK, null, null) }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactModeCard(
                        title = "ハーフ模試",
                        subtitle = "25問・45分・一括採点",
                        badgeText = "短縮模試",
                        icon = Icons.Rounded.Timer,
                        accentColor = readableAccentColor(MaterialTheme.colorScheme.secondary, isDark),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onStartQuiz(QuizMode.HALF_MOCK, null, null) }
                    )
                    CompactModeCard(
                        title = "クイック10問",
                        subtitle = "ランダム・即時解説",
                        badgeText = "スキマ時間",
                        icon = Icons.Rounded.Bolt,
                        accentColor = readableAccentColor(CloudOrange, isDark),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onStartQuiz(QuizMode.QUICK_10, null, null) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "集中復習",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReviewModeCard(
                        title = "未解答集中演習",
                        subtitle = if (unseenCount > 0) {
                            "まだ解いていない問題だけを優先出題・即時解説"
                        } else {
                            "全問題に一度チャレンジ済みです！"
                        },
                        badgeText = "未解答 ${unseenCount}問",
                        icon = Icons.Rounded.AutoAwesome,
                        accentColor = readableAccentColor(CloudTeal, isDark),
                        enabled = unseenCount > 0,
                        onClick = {
                            if (unseenCount > 0) {
                                onStartQuiz(QuizMode.UNSEEN_DRILL, null, null)
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("未解答の問題はありません。苦手克服や模擬試験で定着させましょう。")
                                }
                            }
                        }
                    )
                    ReviewModeCard(
                        title = "苦手問題克服",
                        subtitle = if (weakCount > 0) {
                            "正答率の低い問題を優先出題・即時解説"
                        } else {
                            "間違えた問題や正答率70%未満の問題がここに集まります"
                        },
                        badgeText = "${weakCount}問",
                        icon = Icons.Rounded.Psychology,
                        accentColor = quizErrorColor(isDark),
                        enabled = weakCount > 0,
                        onClick = {
                            if (weakCount > 0) {
                                onStartQuiz(QuizMode.WEAK_REVIEW, null, null)
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("苦手問題はまだありません。まずは演習に挑戦しましょう。")
                                }
                            }
                        }
                    )
                    ReviewModeCard(
                        title = "ブックマーク復習",
                        subtitle = if (bookmarkCount > 0) {
                            "保存した問題をまとめて再確認・即時解説"
                        } else {
                            "演習中に保存アイコンを押すとここに追加されます"
                        },
                        badgeText = "${bookmarkCount}問",
                        icon = Icons.Rounded.Bookmark,
                        accentColor = MaterialTheme.colorScheme.primary,
                        enabled = bookmarkCount > 0,
                        onClick = {
                            if (bookmarkCount > 0) {
                                onStartQuiz(QuizMode.BOOKMARK_REVIEW, null, null)
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar("ブックマークした問題はまだありません。")
                                }
                            }
                        }
                    )
                    QuestionBrowserEntryCard(
                        totalQuestions = viewModel.questions.size,
                        onClick = onOpenQuestionBrowser
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "分野別一問一答",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "全${sections.size}分野・${viewModel.questions.size}問",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedDifficulty == null,
                            onClick = { selectedDifficultyName = "" },
                            label = { Text(text = "すべて") }
                        )
                        QuestionDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficultyName = diff.name },
                                label = { Text(text = diff.labelJa) }
                            )
                        }
                    }
                }
            }

            items(items = sections, key = { it.id }) { section ->
                val mastery = remember(progress, section.id) {
                    viewModel.getSectionMastery(section.id, progress)
                }
                val filteredCount = remember(viewModel.questions, section.id, selectedDifficulty) {
                    viewModel.questions.count { q ->
                        q.sectionId == section.id &&
                            (selectedDifficulty == null || q.difficulty == selectedDifficulty)
                    }
                }
                SectionDrillCard(
                    section = section,
                    mastery = mastery,
                    selectedDifficulty = selectedDifficulty,
                    filteredQuestionCount = filteredCount,
                    isDark = isDark,
                    onClick = {
                        if (filteredCount > 0) {
                            onStartQuiz(QuizMode.SECTION_DRILL, section.id, selectedDifficulty)
                        } else {
                            scope.launch {
                                snackbarHostState.showSnackbar("この分野には「${selectedDifficulty?.labelJa.orEmpty()}」の問題がありません。")
                            }
                        }
                    }
                )
            }
        }
    }

    if (showDiscardSavedDialog && savedSession != null) {
        AlertDialog(
            onDismissRequest = { showDiscardSavedDialog = false },
            title = { Text(text = "中断中の模試を破棄しますか？") },
            text = {
                Text(
                    text = "保存されている「${savedSession.modeLabel}」の解答状況（${savedSession.answers.count { it.value.isNotEmpty() }}/${savedSession.questionIds.size}問）が削除されます。"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardSavedDialog = false
                        viewModel.discardSavedQuiz()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = quizErrorColor(isDark))
                ) {
                    Text(text = "破棄する")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardSavedDialog = false }) {
                    Text(text = "キャンセル")
                }
            }
        )
    }
}

@Composable
private fun DisclaimerNoteCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "※公式試験ガイド（2026年8月改訂）準拠のオリジナル対策問題です",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SavedQuizBannerCard(
    saved: SavedQuizSession,
    isDark: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val accent = quizWarningColor(isDark)
    val answeredCount = saved.answers.count { it.value.isNotEmpty() }
    val savedAtText = remember(saved.savedAtEpochMs) {
        if (saved.savedAtEpochMs > 0L) {
            SimpleDateFormat("M/d HH:mm", Locale.JAPAN).format(Date(saved.savedAtEpochMs))
        } else {
            null
        }
    }
    val remainingText = saved.remainingSeconds?.let { "残り ${ExamAnalytics.formatDurationSeconds(it)}" }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = accent.copy(alpha = if (isDark) 0.16f else 0.10f)
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "中断中の模試を再開",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = saved.modeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val metaParts = buildList {
                add("解答済 $answeredCount/${saved.questionIds.size}問")
                if (remainingText != null) add(remainingText)
                if (savedAtText != null) add("$savedAtText 保存")
            }
            Text(
                text = metaParts.joinToString(" ・ "),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "続きから再開")
                }
                OutlinedButton(
                    onClick = onDiscard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, quizErrorColor(isDark).copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = quizErrorColor(isDark)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "破棄")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullMockHeroCard(
    isDark: Boolean,
    onClick: () -> Unit
) {
    val startColor = if (isDark) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
    }
    val endColor = if (isDark) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "本番形式",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "本番模擬試験",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "50問・90分・公式配点比率・一括採点",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HeroSpecPill(label = "50問出題")
                HeroSpecPill(label = "制限時間 90分")
                HeroSpecPill(label = "合格目安 ${ExamAnalytics.PASSING_SCORE_PERCENT}%")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Text(
                    text = "模擬試験を開始する",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroSpecPill(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CompactModeCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReviewModeCard(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val contentAlpha = if (enabled) 1f else 0.72f
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                accentColor.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (enabled) accentColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                    )
                    Surface(
                        color = if (enabled) accentColor.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
            )
        }
    }
}

@Composable
private fun QuestionBrowserEntryCard(
    totalQuestions: Int,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ManageSearch,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "問題ブラウザ・検索",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "全${totalQuestions}問をキーワード・難易度・分野で絞り込み",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionDrillCard(
    section: ExamSection,
    mastery: SectionMastery,
    selectedDifficulty: QuestionDifficulty?,
    filteredQuestionCount: Int,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val accent = readableSectionColor(section.colorHex, isDark)
    val enabled = filteredQuestionCount > 0
    val contentAlpha = if (enabled) 1f else 0.58f
    val coverageRatio = if (mastery.totalQuestions > 0) {
        (mastery.attemptedQuestions.toFloat() / mastery.totalQuestions).coerceIn(0f, 1f)
    } else {
        0f
    }
    val accuracyPercent = (mastery.questionAccuracy * 100f).toInt()
    val accuracyLabel = if (mastery.totalAttempts > 0) {
        "正答率 $accuracyPercent%"
    } else {
        "正答率 —"
    }
    val accuracyColor = when {
        mastery.totalAttempts == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        accuracyPercent >= ExamAnalytics.PASSING_SCORE_PERCENT -> quizSuccessColor(isDark)
        accuracyPercent >= 50 -> quizWarningColor(isDark)
        else -> quizErrorColor(isDark)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadge(label = section.id, color = accent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = section.shortTitleJa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (selectedDifficulty != null) {
                            "${selectedDifficulty.labelJa} ${filteredQuestionCount}問"
                        } else {
                            "配点 ${section.weightPercent}%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = section.titleJa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { coverageRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = accent.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = accuracyLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accuracyColor
                )
                Text(
                    text = "解答済 ${mastery.attemptedQuestions}/${mastery.totalQuestions}問",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun rememberIsDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

internal fun quizSuccessColor(isDark: Boolean): Color = if (isDark) CloudGreenNight else CloudGreen

internal fun quizErrorColor(isDark: Boolean): Color = if (isDark) CloudRedNight else CloudRed

internal fun quizWarningColor(isDark: Boolean): Color =
    if (isDark) Color(0xFFFDD663) else Color(0xFFB06000)

internal fun optionLetter(index: Int): String =
    if (index in 0..25) ('A' + index).toString() else (index + 1).toString()
