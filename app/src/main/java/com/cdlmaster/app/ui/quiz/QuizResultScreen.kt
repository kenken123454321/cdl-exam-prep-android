package com.cdlmaster.app.ui.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.SectionScore
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.CircularScoreRing
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.readableSectionColor

private enum class ResultFilter(val labelJa: String) {
    ALL("すべて"),
    WRONG("不正解"),
    FLAGGED("フラグ")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizResultScreen(
    viewModel: QuizViewModel,
    onDone: () -> Unit,
    onRetryWrong: () -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val result by viewModel.resultState.collectAsStateWithLifecycle()
    val progress by viewModel.progressFlow.collectAsStateWithLifecycle()
    val isDark = rememberIsDarkTheme()
    val haptic = LocalHapticFeedback.current

    var selectedFilterName by rememberSaveable { mutableStateOf(ResultFilter.ALL.name) }
    val selectedFilter = ResultFilter.entries.firstOrNull { it.name == selectedFilterName } ?: ResultFilter.ALL
    var expandedIdsCsv by rememberSaveable { mutableStateOf("") }
    val expandedIds = remember(expandedIdsCsv) {
        if (expandedIdsCsv.isEmpty()) emptySet() else expandedIdsCsv.split('\n').toSet()
    }
    val isHistoryView = result?.isHistoryView == true

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = if (isHistoryView) "受験履歴の詳細" else "演習結果",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(onClick = onDone) {
                        Text(text = if (isHistoryView) "閉じる" else "完了")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        val currentResult = result
        if (currentResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Assessment,
                    title = "表示できる演習結果がありません",
                    description = "模擬試験や分野別演習を終了すると、ここにスコアと解説が表示されます。",
                    actionLabel = "演習トップへ戻る",
                    onAction = onDone
                )
            }
            return@Scaffold
        }

        val orderedSections = remember(currentResult.sectionBreakdown, viewModel.sections) {
            viewModel.sections.mapNotNull { section ->
                currentResult.sectionBreakdown[section.id]?.let { score -> section to score }
            }
        }

        val filteredItems = remember(currentResult.items, selectedFilter) {
            when (selectedFilter) {
                ResultFilter.ALL -> currentResult.items
                ResultFilter.WRONG -> currentResult.items.filter { !it.isCorrect }
                ResultFilter.FLAGGED -> currentResult.items.filter { it.isFlagged }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ResultHeroCard(
                    result = currentResult,
                    isDark = isDark
                )
            }

            if (orderedSections.isNotEmpty()) {
                item {
                    SectionBreakdownCard(
                        entries = orderedSections,
                        isDark = isDark
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (currentResult.wrongCount > 0) {
                        Button(
                            onClick = onRetryWrong,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "間違えた問題だけ解き直す（${currentResult.wrongCount}問）")
                        }
                    }
                    OutlinedButton(
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text(text = if (currentResult.isHistoryView) "閉じる" else "演習トップへ戻る")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "問題振り返り",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedFilter == ResultFilter.ALL,
                            onClick = { selectedFilterName = ResultFilter.ALL.name },
                            label = { Text(text = "${ResultFilter.ALL.labelJa} (${currentResult.items.size})") }
                        )
                        FilterChip(
                            selected = selectedFilter == ResultFilter.WRONG,
                            onClick = { selectedFilterName = ResultFilter.WRONG.name },
                            label = { Text(text = "${ResultFilter.WRONG.labelJa} (${currentResult.wrongCount})") }
                        )
                        FilterChip(
                            selected = selectedFilter == ResultFilter.FLAGGED,
                            onClick = { selectedFilterName = ResultFilter.FLAGGED.name },
                            label = { Text(text = "${ResultFilter.FLAGGED.labelJa} (${currentResult.flaggedCount})") }
                        )
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    val (title, description) = when (selectedFilter) {
                        ResultFilter.WRONG -> "不正解の問題はありません" to "すべての問題に正解しました。素晴らしい成績です！"
                        ResultFilter.FLAGGED -> "フラグ付きの問題はありません" to "演習中に気になる問題へフラグを付けるとここで確認できます。"
                        ResultFilter.ALL -> "問題がありません" to "表示できる問題がありません。"
                    }
                    EmptyStateCard(
                        icon = if (selectedFilter == ResultFilter.WRONG) Icons.Rounded.EmojiEvents else Icons.Rounded.Flag,
                        title = title,
                        description = description
                    )
                }
            } else {
                items(items = filteredItems, key = { "${it.question.id}_${it.index}" }) { item ->
                    val section = viewModel.getSection(item.question.sectionId)
                    val isExpanded = item.question.id in expandedIds
                    val isBookmarked = item.question.id in progress.bookmarkedQuestionIds
                    ReviewQuestionCard(
                        item = item,
                        section = section,
                        isExpanded = isExpanded,
                        isBookmarked = isBookmarked,
                        isDark = isDark,
                        onToggleExpand = {
                            val next = if (isExpanded) {
                                expandedIds - item.question.id
                            } else {
                                expandedIds + item.question.id
                            }
                            expandedIdsCsv = next.joinToString("\n")
                        },
                        onToggleBookmark = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleBookmark(item.question.id)
                        },
                        onOpenLesson = onOpenLesson
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultHeroCard(
    result: QuizResultUiState,
    isDark: Boolean
) {
    val statusColor = if (result.passed) quizSuccessColor(isDark) else quizWarningColor(isDark)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (result.isHistoryView) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "過去の受験履歴",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = result.modeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = statusColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (result.passed) Icons.Rounded.EmojiEvents else Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (result.passed) "合格ライン達成！" else "あともう少し！",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            if (result.isAutoSubmitted) {
                Surface(
                    color = quizWarningColor(isDark).copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, quizWarningColor(isDark).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = quizWarningColor(isDark),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "制限時間に達したため自動で採点されました",
                            style = MaterialTheme.typography.labelSmall,
                            color = quizWarningColor(isDark),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            CircularScoreRing(
                progress = result.scorePercent / 100f,
                centerText = "${result.scorePercent}%",
                subtitle = "${result.correctCount} / ${result.totalQuestions} 問",
                size = 144.dp,
                strokeWidth = 14.dp,
                color = statusColor,
                trackColor = statusColor.copy(alpha = 0.16f)
            )

            Text(
                text = "合格基準: ${ExamAnalytics.PASSING_SCORE_PERCENT}%以上",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResultStatTile(
                    label = "正解",
                    value = "${result.correctCount}問",
                    valueColor = quizSuccessColor(isDark),
                    modifier = Modifier.weight(1f)
                )
                ResultStatTile(
                    label = "不正解",
                    value = "${result.wrongCount}問",
                    valueColor = if (result.wrongCount > 0) quizErrorColor(isDark) else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                ResultStatTile(
                    label = "所要時間",
                    value = ExamAnalytics.formatDurationSeconds(result.elapsedSeconds),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionBreakdownCard(
    entries: List<Pair<ExamSection, SectionScore>>,
    isDark: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "分野別スコア",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            entries.forEach { (section, score) ->
                val ratio = score.accuracy.coerceIn(0f, 1f)
                val percent = (ratio * 100f).toInt()
                val scoreColor = when {
                    ratio >= ExamAnalytics.PASSING_RATIO -> quizSuccessColor(isDark)
                    ratio >= 0.50f -> quizWarningColor(isDark)
                    else -> quizErrorColor(isDark)
                }
                val badgeAccent = readableSectionColor(section.colorHex, isDark)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionBadge(label = section.id, color = badgeAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = section.shortTitleJa,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${score.correct}/${score.total}問",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = scoreColor,
                        trackColor = scoreColor.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }

            Text(
                text = "※色分け目安: 緑 70%以上 / 黄 50〜69% / 赤 50%未満",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewQuestionCard(
    item: QuestionResultItem,
    section: ExamSection?,
    isExpanded: Boolean,
    isBookmarked: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val question = item.question
    val statusColor = if (item.isCorrect) quizSuccessColor(isDark) else quizErrorColor(isDark)
    val badgeAccent = readableSectionColor(section?.colorHex ?: "#1A73E8", isDark)
    val userLetters = if (item.selectedIndices.isEmpty()) {
        "未解答"
    } else {
        item.selectedIndices.sorted().joinToString(", ") { optionLetter(it) }
    }
    val correctLetters = question.correctIndices.sorted().joinToString(", ") { optionLetter(it) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isCorrect) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                statusColor.copy(alpha = 0.4f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Q${item.index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    SectionBadge(label = question.sectionId, color = badgeAccent)
                    Surface(
                        color = statusColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = when {
                                    item.isCorrect -> "正解"
                                    !item.isAnswered -> "未解答"
                                    else -> "不正解"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                    if (item.isFlagged) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "フラグ付き",
                            tint = quizWarningColor(isDark),
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.CenterVertically)
                        )
                    }
                }
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "ブックマーク解除" else "ブックマーク保存",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "折りたたむ" else "解説を展開",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isExpanded) FontWeight.Medium else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "あなたの解答: $userLetters　/　正解: $correctLetters",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.options.forEachIndexed { idx, optText ->
                            val isCorrectOpt = idx in question.correctIndices
                            val isUserOpt = idx in item.selectedIndices
                            val optColor = when {
                                isCorrectOpt -> quizSuccessColor(isDark)
                                isUserOpt -> quizErrorColor(isDark)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = when {
                                    isCorrectOpt -> quizSuccessColor(isDark).copy(alpha = if (isDark) 0.16f else 0.09f)
                                    isUserOpt -> quizErrorColor(isDark).copy(alpha = if (isDark) 0.16f else 0.09f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = if (isCorrectOpt || isUserOpt) {
                                    BorderStroke(1.dp, optColor.copy(alpha = 0.55f))
                                } else {
                                    null
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = optionLetter(idx),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = optColor
                                    )
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "解説",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (question.optionExplanations.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "各選択肢の解説",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            question.optionExplanations.forEachIndexed { idx, exp ->
                                val isCorrectOpt = idx in question.correctIndices
                                val letterTint = if (isCorrectOpt) {
                                    quizSuccessColor(isDark)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = letterTint.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier.padding(top = 1.dp)
                                    ) {
                                        Text(
                                            text = optionLetter(idx),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = letterTint,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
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
                            Text(text = "関連レッスンで復習")
                        }
                    }
                }
            }
        }
    }
}
