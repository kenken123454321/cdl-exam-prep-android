package com.cdlmaster.app.ui.quiz

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ManageSearch
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionAttempt
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.CloudOrange
import com.cdlmaster.app.ui.theme.CloudPurple
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor

private enum class QuestionStatusFilter(val labelJa: String) {
    ALL("すべて"),
    UNSEEN("未解答"),
    WRONG("不正解"),
    BOOKMARKED("ブックマーク"),
    MULTI_SELECT("複数選択")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBrowserScreen(
    viewModel: QuizViewModel,
    onBack: () -> Unit,
    onStartCustomQuiz: (String, List<Question>) -> Unit
) {
    val progress by viewModel.progressFlow.collectAsStateWithLifecycle()
    val isDark = rememberIsDarkTheme()
    val haptic = LocalHapticFeedback.current

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSectionId by rememberSaveable { mutableStateOf("") }
    var selectedDifficultyName by rememberSaveable { mutableStateOf("") }
    var selectedStatusName by rememberSaveable { mutableStateOf(QuestionStatusFilter.ALL.name) }
    var expandedIdsCsv by rememberSaveable { mutableStateOf("") }

    val selectedDifficulty = QuestionDifficulty.entries.firstOrNull { it.name == selectedDifficultyName }
    val selectedStatus = QuestionStatusFilter.entries.firstOrNull { it.name == selectedStatusName }
        ?: QuestionStatusFilter.ALL
    val expandedIds = remember(expandedIdsCsv) {
        if (expandedIdsCsv.isEmpty()) emptySet() else expandedIdsCsv.split('\n').toSet()
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedSectionId.isNotEmpty() ||
        selectedDifficulty != null ||
        selectedStatus != QuestionStatusFilter.ALL

    val filteredQuestions = remember(
        viewModel.questions,
        progress.questionAttempts,
        progress.bookmarkedQuestionIds,
        searchQuery,
        selectedSectionId,
        selectedDifficulty,
        selectedStatus
    ) {
        val tokens = searchQuery
            .trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        viewModel.questions.filter { q ->
            if (selectedSectionId.isNotEmpty() && q.sectionId != selectedSectionId) return@filter false
            if (selectedDifficulty != null && q.difficulty != selectedDifficulty) return@filter false

            val attempt = progress.questionAttempts[q.id]
            val matchesStatus = when (selectedStatus) {
                QuestionStatusFilter.ALL -> true
                QuestionStatusFilter.UNSEEN -> attempt == null || attempt.totalAttempts <= 0
                QuestionStatusFilter.WRONG -> attempt != null && attempt.totalAttempts > 0 && !attempt.lastWasCorrect
                QuestionStatusFilter.BOOKMARKED -> q.id in progress.bookmarkedQuestionIds
                QuestionStatusFilter.MULTI_SELECT -> q.isMultiSelect
            }
            if (!matchesStatus) return@filter false

            if (tokens.isEmpty()) return@filter true
            val haystack = buildString {
                append(q.id).append(' ')
                append(q.topicTag).append(' ')
                append(q.questionText).append(' ')
                append(q.explanation).append(' ')
                q.options.forEach { append(it).append(' ') }
            }.lowercase()
            tokens.all { it in haystack }
        }
    }

    val customDrillLabel = remember(selectedSectionId, selectedDifficulty, selectedStatus, filteredQuestions.size) {
        val parts = buildList {
            if (selectedSectionId.isNotEmpty()) add(selectedSectionId)
            if (selectedDifficulty != null) add(selectedDifficulty.labelJa)
            if (selectedStatus != QuestionStatusFilter.ALL) add(selectedStatus.labelJa)
        }
        val prefix = if (parts.isEmpty()) "カスタム演習" else parts.joinToString("・")
        "$prefix（${filteredQuestions.size}問）"
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "戻る"
                        )
                    }
                },
                title = {
                    Text(
                        text = "問題ブラウザ・検索",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (hasActiveFilter) {
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedSectionId = ""
                                selectedDifficultyName = ""
                                selectedStatusName = QuestionStatusFilter.ALL.name
                            }
                        ) {
                            Text(text = "リセット")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    placeholder = {
                        Text(
                            text = "問題文・選択肢・タグ・解説で検索",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "検索語をクリア"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "filter_chips") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipGroupRow(label = "分野") {
                            FilterChip(
                                selected = selectedSectionId.isEmpty(),
                                onClick = { selectedSectionId = "" },
                                label = { Text(text = "すべて") }
                            )
                            viewModel.sections.forEach { section ->
                                FilterChip(
                                    selected = selectedSectionId == section.id,
                                    onClick = {
                                        selectedSectionId = if (selectedSectionId == section.id) "" else section.id
                                    },
                                    label = { Text(text = section.id) }
                                )
                            }
                        }

                        FilterChipGroupRow(label = "難易度") {
                            FilterChip(
                                selected = selectedDifficulty == null,
                                onClick = { selectedDifficultyName = "" },
                                label = { Text(text = "すべて") }
                            )
                            QuestionDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = selectedDifficulty == diff,
                                    onClick = {
                                        selectedDifficultyName = if (selectedDifficulty == diff) "" else diff.name
                                    },
                                    label = { Text(text = diff.labelJa) }
                                )
                            }
                        }

                        FilterChipGroupRow(label = "状態") {
                            QuestionStatusFilter.entries.forEach { status ->
                                FilterChip(
                                    selected = selectedStatus == status,
                                    onClick = { selectedStatusName = status.name },
                                    label = { Text(text = status.labelJa) }
                                )
                            }
                        }
                    }
                }

                item(key = "summary_cta") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                                Text(
                                    text = "${filteredQuestions.size}件ヒット",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "全${viewModel.questions.size}問中",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    if (filteredQuestions.isNotEmpty()) {
                                        onStartCustomQuiz(customDrillLabel, filteredQuestions)
                                    }
                                },
                                enabled = filteredQuestions.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "絞り込んだ${filteredQuestions.size}問で演習する")
                            }
                        }
                    }
                }

                if (filteredQuestions.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Rounded.ManageSearch,
                            title = "一致する問題が見つかりません",
                            description = "検索キーワードやフィルタ条件を変更してお試しください。",
                            actionLabel = if (hasActiveFilter) "フィルタをリセット" else null,
                            onAction = if (hasActiveFilter) {
                                {
                                    searchQuery = ""
                                    selectedSectionId = ""
                                    selectedDifficultyName = ""
                                    selectedStatusName = QuestionStatusFilter.ALL.name
                                }
                            } else {
                                null
                            }
                        )
                    }
                } else {
                    items(items = filteredQuestions, key = { it.id }) { question ->
                        val section = viewModel.getSection(question.sectionId)
                        val attempt = progress.questionAttempts[question.id]
                        val isBookmarked = question.id in progress.bookmarkedQuestionIds
                        val isExpanded = question.id in expandedIds
                        QuestionBrowserCard(
                            question = question,
                            section = section,
                            attempt = attempt,
                            isBookmarked = isBookmarked,
                            isExpanded = isExpanded,
                            isDark = isDark,
                            onToggleExpand = {
                                val next = if (isExpanded) expandedIds - question.id else expandedIds + question.id
                                expandedIdsCsv = next.joinToString("\n")
                            },
                            onToggleBookmark = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleBookmark(question.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipGroupRow(
    label: String,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuestionBrowserCard(
    question: Question,
    section: ExamSection?,
    attempt: QuestionAttempt?,
    isBookmarked: Boolean,
    isExpanded: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val sectionAccent = readableSectionColor(section?.colorHex ?: "#1A73E8", isDark)
    val difficultyColor = when (question.difficulty) {
        QuestionDifficulty.BASIC -> quizSuccessColor(isDark)
        QuestionDifficulty.STANDARD -> MaterialTheme.colorScheme.primary
        QuestionDifficulty.EXAM -> readableAccentColor(CloudOrange, isDark)
    }
    val statusPair = when {
        attempt == null || attempt.totalAttempts <= 0 -> "未解答" to MaterialTheme.colorScheme.onSurfaceVariant
        attempt.lastWasCorrect -> "正解済" to quizSuccessColor(isDark)
        else -> "要復習" to quizErrorColor(isDark)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) sectionAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SectionBadge(label = question.sectionId, color = sectionAccent)

                    Surface(
                        color = difficultyColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = question.difficulty.labelJa,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = difficultyColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    Surface(
                        color = statusPair.second.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusPair.first,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusPair.second,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (question.isMultiSelect) {
                        val multiAccent = readableAccentColor(CloudPurple, isDark)
                        Surface(
                            color = multiAccent.copy(alpha = if (isDark) 0.20f else 0.12f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckBox,
                                    contentDescription = null,
                                    tint = multiAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "複数選択",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = multiAccent
                                )
                            }
                        }
                    }

                    if (question.topicTag.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = question.topicTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.size(34.dp)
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
                    contentDescription = if (isExpanded) "折りたたむ" else "解答・解説を表示",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isExpanded) FontWeight.Medium else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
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

                    val success = quizSuccessColor(isDark)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        question.options.forEachIndexed { idx, optText ->
                            val isCorrect = idx in question.correctIndices
                            Surface(
                                color = if (isCorrect) {
                                    success.copy(alpha = if (isDark) 0.16f else 0.09f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = if (isCorrect) BorderStroke(1.dp, success.copy(alpha = 0.55f)) else null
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
                                        color = if (isCorrect) success else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCorrect) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "正解",
                                            tint = success,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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
                                text = "各選択肢のポイント",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            question.optionExplanations.forEachIndexed { idx, exp ->
                                val isCorrectOpt = idx in question.correctIndices
                                val letterTint = if (isCorrectOpt) success else MaterialTheme.colorScheme.onSurfaceVariant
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
                }
            }
        }
    }
}
