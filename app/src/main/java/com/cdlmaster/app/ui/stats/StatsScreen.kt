package com.cdlmaster.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.model.ThemePreference
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.CircularScoreRing
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.ExamScoreTrendChart
import com.cdlmaster.app.ui.components.MetricChip
import com.cdlmaster.app.ui.components.SectionProgressRow
import com.cdlmaster.app.ui.components.SixSectionRadarChart
import com.cdlmaster.app.ui.components.WeeklyActivityBarChart
import com.cdlmaster.app.ui.theme.CloudAmber
import com.cdlmaster.app.ui.theme.CloudGreen
import com.cdlmaster.app.ui.theme.CloudGreenNight
import com.cdlmaster.app.ui.theme.CloudOrange
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ExamDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.JAPAN)

private val TargetDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.JAPAN)

private val LightReadableAmber = Color(0xFF9A5700)
private val DailyGoalOptions = listOf(10, 15, 20, 30)

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onStartMockExam: () -> Unit,
    onOpenHistoryRecord: (MockExamRecord) -> Unit,
    modifier: Modifier = Modifier,
    onShowMessage: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showExamDateDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "分析・設定",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "学習の進捗・推移グラフ・模試履歴の確認と学習設定",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "overall_readiness") {
            OverallReadinessCard(
                uiState = uiState,
                isDark = isDark
            )
        }

        item(key = "study_summary") {
            StudySummaryCard(uiState = uiState)
        }

        item(key = "radar_chart") {
            RadarBalanceCard(
                sectionStats = uiState.sectionStats,
                isDark = isDark
            )
        }

        item(key = "weekly_activity") {
            WeeklyActivityCard(
                dailyCounts = uiState.last7DaysActivity,
                dailyGoal = uiState.dailyGoalQuestions,
                weeklyTotal = uiState.weeklyTotalAnswered,
                todayAnswered = uiState.todayAnsweredCount,
                isDark = isDark
            )
        }

        item(key = "score_trend") {
            ScoreTrendCard(records = uiState.examHistory)
        }

        item(key = "section_breakdown") {
            SectionBreakdownCard(
                sectionStats = uiState.sectionStats,
                isDark = isDark
            )
        }

        item(key = "exam_history") {
            ExamHistorySection(
                history = uiState.examHistory,
                isDark = isDark,
                onStartMockExam = onStartMockExam,
                onOpenHistoryRecord = onOpenHistoryRecord
            )
        }

        item(key = "settings") {
            StudyAndDisplaySettingsCard(
                uiState = uiState,
                isDark = isDark,
                onSelectTheme = viewModel::setThemePreference,
                onSelectDailyGoal = viewModel::setDailyGoalQuestions,
                onClickEditExamDate = { showExamDateDialog = true },
                onToggleShuffleOptions = viewModel::setShuffleOptionsEnabled
            )
        }

        item(key = "reset_data") {
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = "学習データをリセット")
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showExamDateDialog) {
        StatsExamDateDialog(
            hasTargetDate = uiState.targetExamEpochDay != null,
            onSelectDaysFromToday = { days ->
                viewModel.setTargetExamDaysFromToday(days)
                showExamDateDialog = false
                onShowMessage("目標試験日を${days}日後に設定しました。")
            },
            onClear = {
                viewModel.setTargetExamDaysFromToday(null)
                showExamDateDialog = false
                onShowMessage("目標試験日をクリアしました。")
            },
            onDismiss = { showExamDateDialog = false }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(text = "学習データをリセットしますか？")
            },
            text = {
                Text(
                    text = "読了レッスン、習得フラッシュカード、解答履歴、模試履歴、ブックマーク、中断データ、学習目標・シャッフル設定が初期化されます。表示テーマ設定は保持されます。この操作は取り消せません。"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetProgress()
                        showResetDialog = false
                        onShowMessage("学習データをリセットしました。")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = "リセットする")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(text = "キャンセル")
                }
            }
        )
    }
}

@Composable
private fun OverallReadinessCard(
    uiState: StatsUiState,
    isDark: Boolean
) {
    val ringColor = when {
        uiState.readinessScore >= ExamAnalytics.PASSING_SCORE_PERCENT ->
            if (isDark) CloudGreenNight else CloudGreen
        uiState.readinessScore >= 40 ->
            if (isDark) CloudAmber else LightReadableAmber
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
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
            Text(
                text = "総合パフォーマンス",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                CircularScoreRing(
                    progress = uiState.readinessScore / 100f,
                    centerText = "${uiState.readinessScore}%",
                    subtitle = "準備度",
                    size = 114.dp,
                    strokeWidth = 11.dp,
                    color = ringColor,
                    trackColor = ringColor.copy(alpha = 0.16f)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricChip(
                        label = "累計正答率",
                        value = if (uiState.totalAttempts > 0) {
                            "${uiState.totalAccuracyPercent}%"
                        } else {
                            "—"
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    MetricChip(
                        label = "累計解答数",
                        value = "${uiState.totalAttempts}回",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Text(
                text = "問題カバー率: ${uiState.attemptedQuestions}/${uiState.totalQuestions}問に挑戦済み",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudySummaryCard(uiState: StatsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "学習サマリー",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "連続学習 ${uiState.studyStreakDays}日",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChip(
                    label = "読了レッスン",
                    value = "${uiState.completedLessons}/${uiState.totalLessons}",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "習得カード",
                    value = "${uiState.masteredFlashcards}/${uiState.totalFlashcards}",
                    icon = Icons.Rounded.Style,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricChip(
                    label = "ブックマーク",
                    value = "${uiState.bookmarkedCount}件",
                    icon = Icons.Rounded.Bookmark,
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "苦手問題",
                    value = "${uiState.weakQuestionCount}件",
                    icon = Icons.Rounded.WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RadarBalanceCard(
    sectionStats: List<SectionStatsUi>,
    isDark: Boolean
) {
    val passColor = if (isDark) CloudGreenNight else CloudGreen

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    imageVector = Icons.Rounded.Radar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "分野別バランス（6軸レーダー）",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "S1〜S6の習得バランス。緑の破線は合格目安（70%）です。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SixSectionRadarChart(
                sections = sectionStats.map { it.section },
                masteries = sectionStats.map { it.mastery }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(
                    color = MaterialTheme.colorScheme.primary,
                    label = "現在スコア"
                )
                Spacer(modifier = Modifier.width(16.dp))
                LegendDot(
                    color = passColor,
                    label = "合格目安 70%"
                )
            }
        }
    }
}

@Composable
private fun WeeklyActivityCard(
    dailyCounts: List<Pair<Long, Int>>,
    dailyGoal: Int,
    weeklyTotal: Int,
    todayAnswered: Int,
    isDark: Boolean
) {
    val passColor = if (isDark) CloudGreenNight else CloudGreen

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "直近7日間の演習数",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "合計 ${weeklyTotal}問",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "1日目標 ${dailyGoal}問・本日は ${todayAnswered}問解答済み",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            WeeklyActivityBarChart(
                dailyCounts = dailyCounts,
                dailyGoal = dailyGoal
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(
                    color = MaterialTheme.colorScheme.primary,
                    label = "今日"
                )
                Spacer(modifier = Modifier.width(14.dp))
                LegendDot(
                    color = passColor,
                    label = "目標達成"
                )
            }
        }
    }
}

@Composable
private fun ScoreTrendCard(records: List<MockExamRecord>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "模試スコア推移",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = "直近最大10件の正答率推移。緑の破線は合格基準（70%）です。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ExamScoreTrendChart(records = records)
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionBreakdownCard(
    sectionStats: List<SectionStatsUi>,
    isDark: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "分野別の正答率・カバー率",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "6分野ごとの問題演習カバー率と累計正答率",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            sectionStats.forEachIndexed { index, item ->
                val accent = readableSectionColor(item.section.colorHex, isDark)
                val accuracyLabel = if (item.mastery.totalAttempts > 0) {
                    "問題正答率 ${(item.mastery.questionAccuracy * 100f).toInt()}%（${item.mastery.correctAttempts}/${item.mastery.totalAttempts}）"
                } else {
                    "問題正答率 —（未演習）"
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionProgressRow(
                        section = item.section,
                        mastery = item.mastery
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "演習カバー ${item.mastery.attemptedQuestions}/${item.mastery.totalQuestions}問",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = accent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = accuracyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (index < sectionStats.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamHistorySection(
    history: List<MockExamRecord>,
    isDark: Boolean,
    onStartMockExam: () -> Unit,
    onOpenHistoryRecord: (MockExamRecord) -> Unit
) {
    val hasDetailRecords = history.any { it.questionSnapshots.isNotEmpty() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "模試・演習履歴",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (hasDetailRecords) {
                Text(
                    text = "詳細データがある履歴をタップすると、全問の解答と解説を振り返れます。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (history.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.History,
                title = "まだ受験履歴がありません",
                description = "模擬試験や演習を完了すると、日時・スコア・合否判定・所要時間がここに表示されます。",
                actionLabel = "本番模擬試験に挑戦",
                onAction = onStartMockExam
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    history.forEachIndexed { index, record ->
                        ExamHistoryRow(
                            record = record,
                            isDark = isDark,
                            onClick = if (record.questionSnapshots.isNotEmpty()) {
                                { onOpenHistoryRecord(record) }
                            } else {
                                null
                            }
                        )
                        if (index < history.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamHistoryRow(
    record: MockExamRecord,
    isDark: Boolean,
    onClick: (() -> Unit)?
) {
    val badgeColor = if (record.passed) {
        if (isDark) CloudGreenNight else CloudGreen
    } else {
        MaterialTheme.colorScheme.error
    }
    val formattedDate = Instant.ofEpochMilli(record.timestampEpochMs)
        .atZone(ZoneId.systemDefault())
        .format(ExamDateTimeFormatter)

    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = record.modeLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = ExamAnalytics.formatDurationSeconds(record.durationSeconds),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (record.passed) "合格基準達成" else "要復習",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (onClick != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "詳細を見る",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${record.scorePercent}%",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
            Text(
                text = "${record.correctCount}/${record.totalQuestions}問",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "詳細を見る",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyAndDisplaySettingsCard(
    uiState: StatsUiState,
    isDark: Boolean,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectDailyGoal: (Int) -> Unit,
    onClickEditExamDate: () -> Unit,
    onToggleShuffleOptions: (Boolean) -> Unit
) {
    val themeOptions = listOf(
        ThemePreference.SYSTEM to "システム連動",
        ThemePreference.LIGHT to "ライト",
        ThemePreference.DARK to "ダーク"
    )
    val passColor = if (isDark) CloudGreenNight else CloudGreen
    val urgentColor = readableAccentColor(CloudOrange, isDark)

    val examDateText = uiState.targetExamEpochDay?.let { epochDay ->
        LocalDate.ofEpochDay(epochDay).format(TargetDateFormatter)
    } ?: "未設定"
    val countdownLabel = when (val days = uiState.daysUntilExam) {
        null -> null
        0 -> "当日！"
        in 1..Int.MAX_VALUE -> "あと${days}日"
        else -> "${-days}日経過"
    }
    val countdownColor = when (val days = uiState.daysUntilExam) {
        null -> MaterialTheme.colorScheme.onSurfaceVariant
        0 -> passColor
        in 1..7 -> urgentColor
        in 8..Int.MAX_VALUE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "学習・表示設定",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingLabelRow(
                    icon = Icons.Rounded.Palette,
                    title = "表示テーマ"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    themeOptions.forEachIndexed { index, (preference, label) ->
                        SegmentedButton(
                            selected = uiState.themePreference == preference,
                            onClick = { onSelectTheme(preference) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = themeOptions.size
                            ),
                            icon = {},
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            // Daily goal selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingLabelRow(
                    icon = Icons.Rounded.Flag,
                    title = "1日の目標問題数"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DailyGoalOptions.forEach { goal ->
                        FilterChip(
                            selected = uiState.dailyGoalQuestions == goal,
                            onClick = { onSelectDailyGoal(goal) },
                            label = {
                                Text(
                                    text = "${goal}問",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            // Target exam date row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingLabelRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "目標試験日"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = examDateText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (countdownLabel != null) {
                            Surface(
                                color = countdownColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = countdownLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = countdownColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedButton(onClick = onClickEditExamDate) {
                    Text(
                        text = if (uiState.targetExamEpochDay != null) "変更" else "設定",
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )

            // Shuffle options toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleShuffleOptions(!uiState.shuffleOptionsEnabled) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingLabelRow(
                        icon = Icons.Rounded.Shuffle,
                        title = "選択肢シャッフル"
                    )
                    Text(
                        text = "一問一答・ドリルの選択肢順を毎回シャッフル",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.shuffleOptionsEnabled,
                    onCheckedChange = onToggleShuffleOptions
                )
            }
        }
    }
}

@Composable
private fun SettingLabelRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StatsExamDateDialog(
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
                    text = "今日から何日後を目標試験日にしますか？ホームのカウントダウンと連動します。",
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
