package com.cdlmaster.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.SavedQuizSession
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.CircularScoreRing
import com.cdlmaster.app.ui.components.MetricChip
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.components.SectionProgressRow
import com.cdlmaster.app.ui.theme.CloudAmber
import com.cdlmaster.app.ui.theme.CloudGreen
import com.cdlmaster.app.ui.theme.CloudGreenNight
import com.cdlmaster.app.ui.theme.CloudOrange
import com.cdlmaster.app.ui.theme.CloudPurple
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor

private val LightReadableAmber = Color(0xFF9A5700)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartQuick10: () -> Unit,
    onStartFullMock: () -> Unit,
    onStartWeakReview: () -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenStudyHub: () -> Unit,
    onOpenSectionStudy: (String) -> Unit,
    onOpenSectionQuiz: (String) -> Unit,
    onResumeSavedQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showExamDateDialog by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            HomeGreetingHeader(
                daysUntilExam = uiState.daysUntilExam,
                isDark = isDark,
                onClickExamCountdown = { showExamDateDialog = true }
            )
        }

        uiState.savedQuizSession?.let { saved ->
            item(key = "resume_saved_quiz") {
                ResumeSavedQuizBanner(
                    saved = saved,
                    onResume = onResumeSavedQuiz,
                    onRequestDiscard = { showDiscardDialog = true }
                )
            }
        }

        item(key = "hero") {
            ReadinessHeroCard(
                uiState = uiState,
                isDark = isDark
            )
        }

        if (uiState.allSectionsStrong || uiState.recommendedSection != null) {
            item(key = "recommendation") {
                if (uiState.allSectionsStrong) {
                    AllStrongBanner(
                        isDark = isDark,
                        onStartFullMock = onStartFullMock
                    )
                } else {
                    uiState.recommendedSection?.let { recommended ->
                        WeakSectionRecommendationBanner(
                            item = recommended,
                            isDark = isDark,
                            onStudy = { onOpenSectionStudy(recommended.section.id) },
                            onQuiz = { onOpenSectionQuiz(recommended.section.id) }
                        )
                    }
                }
            }
        }

        item(key = "quick_actions") {
            QuickActionSection(
                uiState = uiState,
                isDark = isDark,
                onStartQuick10 = onStartQuick10,
                onStartFullMock = onStartFullMock,
                onStartWeakReview = onStartWeakReview,
                onOpenFlashcards = onOpenFlashcards
            )
        }

        item(key = "sections_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "分野別マスタリー",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "全6分野のレッスン・単語帳・演習の習得状況",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenStudyHub) {
                    Text(text = "学習一覧")
                }
            }
        }

        items(
            items = uiState.sectionOverviews,
            key = { it.section.id }
        ) { overview ->
            SectionMasteryCard(
                item = overview,
                onStudy = { onOpenSectionStudy(overview.section.id) },
                onQuiz = { onOpenSectionQuiz(overview.section.id) }
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showExamDateDialog) {
        HomeExamDateDialog(
            hasTargetDate = uiState.targetExamEpochDay != null,
            onSelectDaysFromToday = { days ->
                viewModel.setTargetExamDaysFromToday(days)
                showExamDateDialog = false
            },
            onClear = {
                viewModel.setTargetExamDaysFromToday(null)
                showExamDateDialog = false
            },
            onDismiss = { showExamDateDialog = false }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = {
                Text(text = "中断中の演習を破棄しますか？")
            },
            text = {
                Text(text = "保存されている解答状況や残り時間は元に戻せません。")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.discardSavedQuiz()
                        showDiscardDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = "破棄する")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(text = "キャンセル")
                }
            }
        )
    }
}

@Composable
private fun HomeGreetingHeader(
    daysUntilExam: Int?,
    isDark: Boolean,
    onClickExamCountdown: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f, fill = false),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "2026年8月試験ガイド対応",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            ExamCountdownPill(
                daysUntilExam = daysUntilExam,
                isDark = isDark,
                onClick = onClickExamCountdown
            )
        }

        Text(
            text = "CDL試験対策",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Google Cloud Digital Leader の合格に向けた学習と模擬演習をひとまとめに。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExamCountdownPill(
    daysUntilExam: Int?,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val passColor = if (isDark) CloudGreenNight else CloudGreen
    val urgentColor = readableAccentColor(CloudOrange, isDark)

    val (label, containerColor, contentColor, borderColor) = when {
        daysUntilExam == null -> CountdownStyle(
            label = "試験日を設定",
            container = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = MaterialTheme.colorScheme.onSurfaceVariant,
            border = MaterialTheme.colorScheme.outlineVariant
        )
        daysUntilExam == 0 -> CountdownStyle(
            label = "当日！",
            container = passColor.copy(alpha = 0.16f),
            content = passColor,
            border = passColor.copy(alpha = 0.5f)
        )
        daysUntilExam in 1..7 -> CountdownStyle(
            label = "試験まであと ${daysUntilExam}日",
            container = urgentColor.copy(alpha = 0.16f),
            content = urgentColor,
            border = urgentColor.copy(alpha = 0.5f)
        )
        daysUntilExam > 7 -> CountdownStyle(
            label = "試験まであと ${daysUntilExam}日",
            container = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            content = MaterialTheme.colorScheme.primary,
            border = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
        else -> CountdownStyle(
            label = "試験日から${-daysUntilExam}日経過",
            container = MaterialTheme.colorScheme.errorContainer,
            content = MaterialTheme.colorScheme.onErrorContainer,
            border = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        )
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = containerColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private data class CountdownStyle(
    val label: String,
    val container: Color,
    val content: Color,
    val border: Color
)

@Composable
private fun ResumeSavedQuizBanner(
    saved: SavedQuizSession,
    onResume: () -> Unit,
    onRequestDiscard: () -> Unit
) {
    val totalCount = saved.questionIds.size
    val answeredCount = saved.answers.count { (questionId, selected) ->
        questionId in saved.questionIds && selected.isNotEmpty()
    }
    val progress = if (totalCount > 0) (answeredCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val statusDetail = buildString {
        append("解答済 $answeredCount/${totalCount}問")
        if (saved.remainingSeconds != null) {
            append("・残り ${ExamAnalytics.formatDurationSeconds(saved.remainingSeconds)}")
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (saved.remainingSeconds != null) {
                            Icons.Rounded.Timer
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "中断した演習があります",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (saved.remainingSeconds != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "残り ${ExamAnalytics.formatDurationSeconds(saved.remainingSeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = saved.modeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusDetail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onResume,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "続きから再開", maxLines = 1)
                }
                TextButton(
                    onClick = onRequestDiscard,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(text = "破棄", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ReadinessHeroCard(
    uiState: HomeUiState,
    isDark: Boolean
) {
    val passColor = if (isDark) CloudGreenNight else CloudGreen
    val statusColor = when (uiState.readinessStatus) {
        ReadinessStatus.PASS_READY -> passColor
        ReadinessStatus.CLOSE -> if (isDark) CloudAmber else LightReadableAmber
        ReadinessStatus.FOUNDATION -> MaterialTheme.colorScheme.primary
    }
    val goalReached = uiState.todayAnsweredCount >= uiState.dailyGoalQuestions
    val goalProgress = (uiState.todayAnsweredCount.toFloat() / uiState.dailyGoalQuestions.coerceAtLeast(1))
        .coerceIn(0f, 1f)
    val goalColor = if (goalReached) passColor else MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                CircularScoreRing(
                    progress = uiState.readinessScore / 100f,
                    centerText = "${uiState.readinessScore}%",
                    subtitle = "準備度",
                    size = 118.dp,
                    strokeWidth = 11.dp,
                    color = statusColor,
                    trackColor = statusColor.copy(alpha = 0.16f)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "合格準備度スコア",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = uiState.readinessStatus.labelJa,
                            style = MaterialTheme.typography.labelLarge,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = uiState.readinessStatus.messageJa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip(
                    label = "連続学習",
                    value = "${uiState.streakDays}日",
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "解答済",
                    value = "${uiState.attemptedQuestions}/${uiState.totalQuestions}",
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "読了",
                    value = "${uiState.completedLessons}/${uiState.totalLessons}",
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (goalReached) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Flag
                            },
                            contentDescription = null,
                            tint = goalColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "今日の目標: ${uiState.todayAnsweredCount} / ${uiState.dailyGoalQuestions} 問",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (goalReached) {
                        Surface(
                            color = passColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "達成！",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = passColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        val remaining = (uiState.dailyGoalQuestions - uiState.todayAnsweredCount).coerceAtLeast(1)
                        Text(
                            text = "あと${remaining}問",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = goalColor,
                    trackColor = goalColor.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun WeakSectionRecommendationBanner(
    item: SectionOverviewUi,
    isDark: Boolean,
    onStudy: () -> Unit,
    onQuiz: () -> Unit
) {
    val accent = readableSectionColor(item.section.colorHex, isDark)
    val containerColor = if (isDark) {
        accent.copy(alpha = 0.14f)
    } else {
        accent.copy(alpha = 0.08f)
    }

    val hintText = if (item.mastery.completedLessons < item.mastery.totalLessons) {
        "未読のレッスンが${item.mastery.totalLessons - item.mastery.completedLessons}件あります。配点${item.section.weightPercent}%の分野を優先して強化しましょう。"
    } else {
        "レッスンは読了済みです。演習を解いて正答率をさらに高めましょう（配点${item.section.weightPercent}%）。"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "次のおすすめ分野",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
                SectionBadge(
                    label = "${item.section.id}・${item.mastery.masteryPercent}%",
                    color = accent
                )
            }

            Text(
                text = item.section.titleJa,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStudy,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "レッスンで学ぶ", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onQuiz,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "この分野を解く", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AllStrongBanner(
    isDark: Boolean,
    onStartFullMock: () -> Unit
) {
    val accent = if (isDark) CloudGreenNight else CloudGreen
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "全分野 80% 以上を達成！",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "素晴らしい習熟度です。本番模擬試験で時間配分を確認しましょう。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FilledTonalButton(
                onClick = onStartFullMock,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "本番模擬試験に挑戦", maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickActionSection(
    uiState: HomeUiState,
    isDark: Boolean,
    onStartQuick10: () -> Unit,
    onStartFullMock: () -> Unit,
    onStartWeakReview: () -> Unit,
    onOpenFlashcards: () -> Unit
) {
    val orangeAccent = readableAccentColor(CloudOrange, isDark)
    val purpleAccent = readableAccentColor(CloudPurple, isDark)
    val greenAccent = if (isDark) CloudGreenNight else CloudGreen

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "クイックアクション",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                title = "今日の10問",
                subtitle = "全分野バランス出題",
                icon = Icons.Rounded.Bolt,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onStartQuick10,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                title = "本番模擬試験",
                subtitle = "50問 / 90分",
                icon = Icons.Rounded.Timer,
                accentColor = MaterialTheme.colorScheme.secondary,
                onClick = onStartFullMock,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionCard(
                title = "苦手問題復習",
                subtitle = if (uiState.weakQuestionCount > 0) {
                    "優先的に再演習"
                } else {
                    "現在対象なし"
                },
                icon = Icons.Rounded.Replay,
                accentColor = orangeAccent,
                badgeText = "${uiState.weakQuestionCount}問",
                onClick = onStartWeakReview,
                modifier = Modifier.weight(1f)
            )
            QuickActionCard(
                title = "暗記カード",
                subtitle = "習得 ${uiState.masteredFlashcards}/${uiState.totalFlashcards}",
                icon = Icons.Rounded.Style,
                accentColor = purpleAccent,
                badgeText = if (uiState.dueFlashcardCount > 0) {
                    "復習 ${uiState.dueFlashcardCount}枚"
                } else {
                    "完了"
                },
                badgeColor = if (uiState.dueFlashcardCount > 0) purpleAccent else greenAccent,
                onClick = onOpenFlashcards,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = accentColor
) {
    Card(
        modifier = modifier
            .heightIn(min = 118.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                if (badgeText != null) {
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionMasteryCard(
    item: SectionOverviewUi,
    onStudy: () -> Unit,
    onQuiz: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            SectionProgressRow(
                section = item.section,
                mastery = item.mastery,
                onClick = onStudy
            )

            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onStudy) {
                    Text(text = "学ぶ")
                }
                Spacer(modifier = Modifier.width(6.dp))
                FilledTonalButton(onClick = onQuiz) {
                    Text(text = "解く")
                }
            }
        }
    }
}

@Composable
private fun HomeExamDateDialog(
    hasTargetDate: Boolean,
    onSelectDaysFromToday: (Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(7, 14, 30, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(text = "目標試験日を設定")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "今日から何日後を目標試験日にしますか？カウントダウンがホームに表示されます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                presets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { days ->
                            FilledTonalButton(
                                onClick = { onSelectDaysFromToday(days) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "${days}日後", maxLines = 1)
                            }
                        }
                    }
                }
                if (hasTargetDate) {
                    OutlinedButton(
                        onClick = onClear,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    ) {
                        Text(text = "クリア", maxLines = 1)
                    }
                } else {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = "クリア", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "閉じる")
            }
        }
    )
}
