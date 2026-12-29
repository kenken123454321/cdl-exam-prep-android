package com.cdlmaster.app.ui.study

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardProgress
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.readableAccentColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlossaryScreen(
    initialSectionId: String?,
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val sections = viewModel.sections
    val allFlashcards = viewModel.flashcards
    val todayEpochDay = viewModel.todayEpochDay()

    var query by rememberSaveable { mutableStateOf("") }
    var selectedSectionId by rememberSaveable(initialSectionId) {
        mutableStateOf(initialSectionId?.takeIf { it.isNotBlank() && viewModel.getSection(it) != null })
    }
    var expandedIds by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

    val dueIds = remember(allFlashcards, progress, todayEpochDay) {
        ExamAnalytics.getDueFlashcardIds(allFlashcards, progress, todayEpochDay).toSet()
    }

    val scopedCards = remember(selectedSectionId, allFlashcards) {
        if (selectedSectionId == null) {
            allFlashcards
        } else {
            viewModel.getFlashcardsForSection(selectedSectionId!!)
        }
    }

    val filteredCards = remember(scopedCards, query) {
        val tokens = query.trim()
            .lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) {
            scopedCards
        } else {
            scopedCards.filter { card ->
                val searchable = buildString {
                    append(card.front).append(' ')
                    append(card.subtitle).append(' ')
                    append(card.back).append(' ')
                    append(card.examHint).append(' ')
                    append(card.category)
                }.lowercase(Locale.ROOT)
                tokens.all { token -> searchable.contains(token) }
            }
        }
    }

    val successColor = successAccentColor()
    val allVisibleExpanded = filteredCards.isNotEmpty() && filteredCards.all { it.id in expandedIds }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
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
                        text = "用語・サービス早見表",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "用語・サービス名・試験ヒントを検索",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "検索をクリア"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSectionId == null,
                        onClick = { selectedSectionId = null },
                        label = { Text("すべて") }
                    )
                    sections.forEach { section ->
                        val chipAccent = sectionAccentColor(section.colorHex)
                        val isSelected = selectedSectionId == section.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedSectionId = if (isSelected) null else section.id
                            },
                            label = { Text(section.id) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipAccent.copy(alpha = 0.16f),
                                selectedLabelColor = chipAccent
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countText = if (query.isNotBlank()) {
                        "${filteredCards.size} 件該当（対象 ${scopedCards.size} 件中）"
                    } else {
                        "全 ${filteredCards.size} 件"
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (filteredCards.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                expandedIds = if (allVisibleExpanded) {
                                    emptyList()
                                } else {
                                    filteredCards.map { it.id }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (allVisibleExpanded) "すべて折りたたむ" else "すべて展開",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (filteredCards.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = "該当する用語が見つかりません",
                        description = "検索キーワードや分野フィルターを変更してお試しください。",
                        actionLabel = "条件をリセット",
                        onAction = {
                            query = ""
                            selectedSectionId = null
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = filteredCards, key = { it.id }) { card ->
                        val section = viewModel.getSection(card.sectionId)
                        val accent = sectionAccentColor(section?.colorHex ?: "#1A73E8")
                        val isExpanded = card.id in expandedIds
                        val isMastered = card.id in progress.masteredFlashcardIds
                        val isDue = card.id in dueIds
                        val cardProgress = progress.flashcardProgress[card.id]

                        GlossaryTermCard(
                            card = card,
                            sectionIdLabel = section?.id ?: card.sectionId,
                            accent = accent,
                            successColor = successColor,
                            cardProgress = cardProgress,
                            todayEpochDay = todayEpochDay,
                            isExpanded = isExpanded,
                            isMastered = isMastered,
                            isDue = isDue,
                            onToggleExpand = {
                                expandedIds = if (isExpanded) {
                                    expandedIds - card.id
                                } else {
                                    expandedIds + card.id
                                }
                            },
                            onToggleMastered = {
                                viewModel.toggleFlashcardMastered(card.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossaryTermCard(
    card: Flashcard,
    sectionIdLabel: String,
    accent: Color,
    successColor: Color,
    cardProgress: FlashcardProgress?,
    todayEpochDay: Long,
    isExpanded: Boolean,
    isMastered: Boolean,
    isDue: Boolean,
    onToggleExpand: () -> Unit,
    onToggleMastered: () -> Unit
) {
    val isDark = isDarkThemeSurface()
    val tipAccent = warningAccentColor()
    val tipBg = warningContainerColor()
    val primaryReadable = readableAccentColor(MaterialTheme.colorScheme.primary, isDark)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "glossaryChevron"
    )

    val (leitnerLabel, leitnerFg, leitnerBg) = when {
        isMastered && !isDue -> Triple(
            "習得済み",
            successColor,
            successColor.copy(alpha = 0.14f)
        )
        isDue -> Triple(
            if (cardProgress != null && cardProgress.reviewCount > 0) "復習対象" else "今日の復習",
            tipAccent,
            tipBg
        )
        cardProgress != null -> {
            val daysLeft = (cardProgress.dueEpochDay - todayEpochDay).coerceAtLeast(1L)
            Triple(
                "あと${daysLeft}日",
                primaryReadable,
                primaryReadable.copy(alpha = 0.14f)
            )
        }
        else -> Triple(
            "未学習",
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 200)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) {
                accent.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBadge(label = sectionIdLabel, color = accent)
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = leitnerBg
                ) {
                    Text(
                        text = leitnerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = leitnerFg,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = card.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleMastered,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isMastered) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.CheckCircleOutline
                        },
                        contentDescription = if (isMastered) "習得済みを解除" else "習得済みにする",
                        tint = if (isMastered) {
                            successColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "折りたたむ" else "展開する",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (card.subtitle.isNotBlank()) {
                    Text(
                        text = card.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent
                    )
                }
            }

            if (!isExpanded) {
                Text(
                    text = card.back,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = card.back,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (card.examHint.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = tipBg,
                        border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = tipAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "試験ヒント",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tipAccent
                                )
                            }
                            Text(
                                text = card.examHint,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
