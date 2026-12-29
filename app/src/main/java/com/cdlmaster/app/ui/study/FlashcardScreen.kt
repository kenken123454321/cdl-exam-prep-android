package com.cdlmaster.app.ui.study

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.FlashcardProgress
import com.cdlmaster.app.data.model.FlashcardRating
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class FlashcardDeckFilter {
    DUE_ONLY,
    UNMASTERED_ONLY,
    ALL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(
    initialSectionId: String?,
    viewModel: StudyViewModel,
    onBack: () -> Unit
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val sections = viewModel.sections
    val allFlashcards = viewModel.flashcards
    val flashcardsById = remember(allFlashcards) { allFlashcards.associateBy { it.id } }
    val todayEpochDay = viewModel.todayEpochDay()

    var selectedSectionId by rememberSaveable(initialSectionId) {
        mutableStateOf(initialSectionId?.takeIf { it.isNotBlank() && viewModel.getSection(it) != null })
    }
    var deckFilter by rememberSaveable { mutableStateOf(FlashcardDeckFilter.DUE_ONLY) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var deckIds by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var hasUserInteracted by rememberSaveable { mutableStateOf(false) }
    var cardInstanceNonce by rememberSaveable { mutableIntStateOf(0) }

    val scopedCards = remember(selectedSectionId, allFlashcards) {
        if (selectedSectionId == null) {
            allFlashcards
        } else {
            viewModel.getFlashcardsForSection(selectedSectionId!!)
        }
    }
    val masteredInScope = remember(scopedCards, progress.masteredFlashcardIds) {
        scopedCards.count { it.id in progress.masteredFlashcardIds }
    }
    val dueIdsInScope = remember(scopedCards, progress, todayEpochDay) {
        ExamAnalytics.getDueFlashcardIds(scopedCards, progress, todayEpochDay).toSet()
    }
    val dueCountInScope = dueIdsInScope.size

    fun computeFilteredIds(
        cards: List<Flashcard>,
        filter: FlashcardDeckFilter,
        currentProgress: UserProgress,
        shuffle: Boolean
    ): List<String> {
        val base = when (filter) {
            FlashcardDeckFilter.DUE_ONLY -> {
                val dueSet = ExamAnalytics.getDueFlashcardIds(cards, currentProgress, todayEpochDay).toSet()
                cards.filter { it.id in dueSet }
            }
            FlashcardDeckFilter.UNMASTERED_ONLY -> {
                cards.filter { it.id !in currentProgress.masteredFlashcardIds }
            }
            FlashcardDeckFilter.ALL -> cards
        }
        return base.map { it.id }.let { if (shuffle) it.shuffled() else it }
    }

    fun applyDeckChange(
        nextSectionId: String?,
        nextFilter: FlashcardDeckFilter,
        shuffle: Boolean
    ) {
        val nextPool = if (nextSectionId == null) {
            allFlashcards
        } else {
            viewModel.getFlashcardsForSection(nextSectionId)
        }
        selectedSectionId = nextSectionId
        deckFilter = nextFilter
        deckIds = computeFilteredIds(nextPool, nextFilter, progress, shuffle)
        currentIndex = 0
        cardInstanceNonce++
    }

    // Keep deck synchronized with asynchronously loaded DataStore progress until the user begins reviewing.
    LaunchedEffect(selectedSectionId, deckFilter, scopedCards, progress.flashcardProgress, progress.masteredFlashcardIds) {
        if (!hasUserInteracted) {
            deckIds = computeFilteredIds(scopedCards, deckFilter, progress, shuffle = false)
            currentIndex = 0
        }
    }

    val activeDeck = remember(deckIds, flashcardsById) {
        deckIds.mapNotNull { flashcardsById[it] }
    }
    val safeIndex = if (activeDeck.isNotEmpty()) {
        currentIndex.coerceIn(0, activeDeck.lastIndex)
    } else {
        0
    }
    val currentCard = activeDeck.getOrNull(safeIndex)
    val selectedSection = selectedSectionId?.let { viewModel.getSection(it) }
    val successColor = successAccentColor()
    val errorColor = errorAccentColor()
    val warningAccent = warningAccentColor()
    val warningBg = warningContainerColor()

    fun handleRateCard(cardId: String, rating: FlashcardRating) {
        hasUserInteracted = true
        viewModel.rateFlashcard(cardId, rating)
        cardInstanceNonce++

        when (deckFilter) {
            FlashcardDeckFilter.DUE_ONLY -> {
                if (rating == FlashcardRating.HARD || rating == FlashcardRating.GOOD) {
                    val remaining = deckIds.filterNot { it == cardId }
                    deckIds = remaining
                    currentIndex = if (remaining.isEmpty()) 0 else safeIndex.coerceAtMost(remaining.lastIndex)
                } else if (deckIds.size > 1) {
                    val reordered = deckIds.toMutableList()
                    val removed = reordered.removeAt(safeIndex)
                    reordered.add(removed)
                    deckIds = reordered
                    currentIndex = safeIndex.coerceAtMost(reordered.lastIndex)
                }
            }
            FlashcardDeckFilter.UNMASTERED_ONLY -> {
                if (rating == FlashcardRating.GOOD) {
                    val remaining = deckIds.filterNot { it == cardId }
                    deckIds = remaining
                    currentIndex = if (remaining.isEmpty()) 0 else safeIndex.coerceAtMost(remaining.lastIndex)
                } else if (deckIds.size > 1) {
                    val reordered = deckIds.toMutableList()
                    val removed = reordered.removeAt(safeIndex)
                    reordered.add(removed)
                    deckIds = reordered
                    currentIndex = safeIndex.coerceAtMost(reordered.lastIndex)
                }
            }
            FlashcardDeckFilter.ALL -> {
                if (activeDeck.size > 1) {
                    currentIndex = (safeIndex + 1) % activeDeck.size
                }
            }
        }
    }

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
                    Column {
                        Text(
                            text = "暗記カード",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1
                        )
                        val subtitle = if (selectedSection != null) {
                            "${selectedSection.id} ${selectedSection.shortTitleJa}"
                        } else {
                            "すべて（全${sections.size}分野）"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (activeDeck.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "${safeIndex + 1} / ${activeDeck.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            hasUserInteracted = true
                            deckIds = deckIds.shuffled()
                            currentIndex = 0
                            cardInstanceNonce++
                        },
                        enabled = activeDeck.size > 1
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "カードをシャッフル"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode filter row (Leitner due / unmastered / all)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = deckFilter == FlashcardDeckFilter.DUE_ONLY,
                    onClick = {
                        hasUserInteracted = true
                        applyDeckChange(selectedSectionId, FlashcardDeckFilter.DUE_ONLY, shuffle = false)
                    },
                    label = { Text("今日の復習のみ ($dueCountInScope)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = warningBg,
                        selectedLabelColor = warningAccent,
                        selectedLeadingIconColor = warningAccent
                    )
                )
                FilterChip(
                    selected = deckFilter == FlashcardDeckFilter.UNMASTERED_ONLY,
                    onClick = {
                        hasUserInteracted = true
                        applyDeckChange(selectedSectionId, FlashcardDeckFilter.UNMASTERED_ONLY, shuffle = false)
                    },
                    label = { Text("未習得のみ") }
                )
                FilterChip(
                    selected = deckFilter == FlashcardDeckFilter.ALL,
                    onClick = {
                        hasUserInteracted = true
                        applyDeckChange(selectedSectionId, FlashcardDeckFilter.ALL, shuffle = false)
                    },
                    label = { Text("すべて") }
                )
            }

            // Section filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedSectionId == null,
                    onClick = {
                        if (selectedSectionId != null) {
                            hasUserInteracted = true
                            applyDeckChange(null, deckFilter, shuffle = false)
                        }
                    },
                    label = { Text("全分野") }
                )
                sections.forEach { section ->
                    val chipAccent = sectionAccentColor(section.colorHex)
                    val isSelected = selectedSectionId == section.id
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                hasUserInteracted = true
                                applyDeckChange(section.id, deckFilter, shuffle = false)
                            }
                        },
                        label = { Text(section.id) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipAccent.copy(alpha = 0.16f),
                            selectedLabelColor = chipAccent
                        )
                    )
                }
            }

            // Progress summary + due count badge
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "習得済み $masteredInScope / ${scopedCards.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (dueCountInScope > 0) warningBg else successColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (dueCountInScope > 0) {
                                "今日の復習 ${dueCountInScope}枚"
                            } else {
                                "今日の復習 完了"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (dueCountInScope > 0) warningAccent else successColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = {
                        if (scopedCards.isNotEmpty()) {
                            (masteredInScope.toFloat() / scopedCards.size).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = successColor,
                    trackColor = successColor.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            if (currentCard == null) {
                when {
                    deckFilter == FlashcardDeckFilter.DUE_ONLY && scopedCards.isNotEmpty() -> {
                        EmptyStateCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "今日の復習が完了しました！",
                            description = if (selectedSection != null) {
                                "${selectedSection.id}「${selectedSection.shortTitleJa}」の本日分の復習カードをすべて確認しました。おつかれさまでした！"
                            } else {
                                "本日復習予定の暗記カードをすべて完了しました。「すべて」から総復習することもできます。"
                            },
                            actionLabel = "すべてのカードを表示",
                            onAction = {
                                hasUserInteracted = true
                                applyDeckChange(selectedSectionId, FlashcardDeckFilter.ALL, shuffle = false)
                            },
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    }
                    deckFilter == FlashcardDeckFilter.UNMASTERED_ONLY && scopedCards.isNotEmpty() -> {
                        EmptyStateCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "すべて習得済みです！",
                            description = if (selectedSection != null) {
                                "${selectedSection.id}「${selectedSection.shortTitleJa}」の暗記カード（全${scopedCards.size}枚）をすべて覚えました。"
                            } else {
                                "全${scopedCards.size}枚の暗記カードをすべて習得済みです。"
                            },
                            actionLabel = "すべてのカードを表示",
                            onAction = {
                                hasUserInteracted = true
                                applyDeckChange(selectedSectionId, FlashcardDeckFilter.ALL, shuffle = false)
                            },
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    }
                    else -> {
                        EmptyStateCard(
                            icon = Icons.Rounded.Style,
                            title = "暗記カードがありません",
                            description = "この分野に登録されている暗記カードが見つかりませんでした。",
                            actionLabel = "すべての分野を表示",
                            onAction = {
                                hasUserInteracted = true
                                applyDeckChange(null, FlashcardDeckFilter.ALL, shuffle = false)
                            },
                            modifier = Modifier.padding(top = 24.dp)
                        )
                    }
                }
            } else {
                val cardSection = viewModel.getSection(currentCard.sectionId)
                val cardProgress = progress.flashcardProgress[currentCard.id]
                val isMastered = currentCard.id in progress.masteredFlashcardIds
                val isDue = currentCard.id in dueIdsInScope
                val cardAccent = sectionAccentColor(cardSection?.colorHex ?: "#1A73E8")

                // Key by card id and rating nonce so each review resets flip & swipe state cleanly.
                key(currentCard.id, cardInstanceNonce) {
                    SwipeableFlippableFlashcard(
                        card = currentCard,
                        section = cardSection,
                        accent = cardAccent,
                        cardProgress = cardProgress,
                        todayEpochDay = todayEpochDay,
                        isMastered = isMastered,
                        isDue = isDue,
                        successColor = successColor,
                        errorColor = errorColor,
                        onSwipeRate = { rating -> handleRateCard(currentCard.id, rating) }
                    )
                }

                // 3-level Leitner SRS rating buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RatingActionButton(
                        title = FlashcardRating.AGAIN.labelJa,
                        subtitle = "今すぐ",
                        containerColor = errorColor.copy(alpha = 0.12f),
                        contentColor = errorColor,
                        borderColor = errorColor.copy(alpha = 0.45f),
                        icon = Icons.Rounded.Replay,
                        onClick = { handleRateCard(currentCard.id, FlashcardRating.AGAIN) },
                        modifier = Modifier.weight(1f)
                    )
                    RatingActionButton(
                        title = FlashcardRating.HARD.labelJa,
                        subtitle = "明日",
                        containerColor = warningBg,
                        contentColor = warningAccent,
                        borderColor = warningAccent.copy(alpha = 0.45f),
                        icon = Icons.Rounded.Refresh,
                        onClick = { handleRateCard(currentCard.id, FlashcardRating.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    val goodButtonContentColor = if (isDarkThemeSurface()) {
                        Color(0xFF073612)
                    } else {
                        Color.White
                    }
                    Button(
                        onClick = { handleRateCard(currentCard.id, FlashcardRating.GOOD) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = successColor,
                            contentColor = goodButtonContentColor
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 11.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = FlashcardRating.GOOD.labelJa,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "7日後習得",
                                style = MaterialTheme.typography.labelSmall,
                                color = goodButtonContentColor.copy(alpha = 0.88f),
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = "← 左スワイプ: もう一度 ／ タップ: 反転 ／ 右スワイプ: 完璧！ →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Prev / Next navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (safeIndex > 0) {
                                currentIndex = safeIndex - 1
                                cardInstanceNonce++
                            }
                        },
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "前へ",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    Text(
                        text = "${safeIndex + 1} / ${activeDeck.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = {
                            if (safeIndex < activeDeck.lastIndex) {
                                currentIndex = safeIndex + 1
                                cardInstanceNonce++
                            }
                        },
                        enabled = safeIndex < activeDeck.lastIndex,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "次へ",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingActionButton(
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = BorderStroke(1.dp, borderColor),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SwipeableFlippableFlashcard(
    card: Flashcard,
    section: ExamSection?,
    accent: Color,
    cardProgress: FlashcardProgress?,
    todayEpochDay: Long,
    isMastered: Boolean,
    isDue: Boolean,
    successColor: Color,
    errorColor: Color,
    onSwipeRate: (FlashcardRating) -> Unit
) {
    var isFlipped by remember { mutableStateOf(false) }
    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "flashcardFlip"
    )
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val localDensity = LocalDensity.current
    val thresholdPx = with(localDensity) { 108.dp.toPx() }
    val exitDistancePx = with(localDensity) { 420.dp.toPx() }
    var crossedThreshold by remember { mutableStateOf(false) }
    val currentOnSwipeRate by rememberUpdatedState(onSwipeRate)
    val interactionSource = remember { MutableInteractionSource() }

    val dragFraction = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
    val swipeBorderColor = when {
        offsetX.value > 24f -> successColor.copy(alpha = (0.3f + 0.65f * dragFraction).coerceIn(0f, 1f))
        offsetX.value < -24f -> errorColor.copy(alpha = (0.3f + 0.65f * dragFraction).coerceIn(0f, 1f))
        isMastered -> successColor.copy(alpha = 0.65f)
        flipRotation > 90f -> accent.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(card.id) {
                var dragTargetX = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragTargetX = offsetX.value
                        crossedThreshold = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragTargetX += dragAmount
                        val snapped = dragTargetX
                        val nowCrossed = abs(snapped) >= thresholdPx
                        if (nowCrossed && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!nowCrossed && crossedThreshold) {
                            crossedThreshold = false
                        }
                        scope.launch {
                            offsetX.snapTo(snapped)
                        }
                    },
                    onDragCancel = {
                        crossedThreshold = false
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    },
                    onDragEnd = {
                        val finalOffset = dragTargetX
                        crossedThreshold = false
                        when {
                            finalOffset >= thresholdPx -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = exitDistancePx,
                                        animationSpec = tween(durationMillis = 170)
                                    )
                                    currentOnSwipeRate(FlashcardRating.GOOD)
                                }
                            }
                            finalOffset <= -thresholdPx -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = -exitDistancePx,
                                        animationSpec = tween(durationMillis = 170)
                                    )
                                    currentOnSwipeRate(FlashcardRating.AGAIN)
                                }
                            }
                            else -> {
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        }
                    }
                )
            }
            .graphicsLayer {
                translationX = offsetX.value
                rotationZ = (offsetX.value / 26f).coerceIn(-12f, 12f)
            }
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp)
                .graphicsLayer {
                    rotationY = flipRotation
                    cameraDistance = 12f * density
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { isFlipped = !isFlipped }
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (flipRotation <= 90f) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            ),
            border = BorderStroke(
                width = if (isMastered || abs(offsetX.value) > 24f) 1.8.dp else 1.dp,
                color = swipeBorderColor
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            if (flipRotation <= 90f) {
                FlashcardFrontContent(
                    card = card,
                    section = section,
                    accent = accent,
                    cardProgress = cardProgress,
                    todayEpochDay = todayEpochDay,
                    isMastered = isMastered,
                    isDue = isDue,
                    successColor = successColor
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationY = 180f }
                ) {
                    FlashcardBackContent(
                        card = card,
                        section = section,
                        accent = accent,
                        cardProgress = cardProgress,
                        todayEpochDay = todayEpochDay,
                        isMastered = isMastered,
                        isDue = isDue,
                        successColor = successColor
                    )
                }
            }
        }

        // Unmirrored swipe feedback stamp overlay
        val isDark = isDarkThemeSurface()
        if (offsetX.value > 24f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(18.dp)
                    .alpha(dragFraction),
                shape = RoundedCornerShape(10.dp),
                color = successColor.copy(alpha = 0.94f)
            ) {
                Text(
                    text = "完璧！ →",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF073612) else Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else if (offsetX.value < -24f) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(18.dp)
                    .alpha(dragFraction),
                shape = RoundedCornerShape(10.dp),
                color = errorColor.copy(alpha = 0.94f)
            ) {
                Text(
                    text = "← もう一度",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF410E0B) else Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun FlashcardFrontContent(
    card: Flashcard,
    section: ExamSection?,
    accent: Color,
    cardProgress: FlashcardProgress?,
    todayEpochDay: Long,
    isMastered: Boolean,
    isDue: Boolean,
    successColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 340.dp)
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionBadge(label = section?.id ?: card.sectionId, color = accent)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = card.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isMastered && !isDue) {
                    MasteredPill(successColor = successColor)
                }
            }
            LeitnerStatusRow(
                cardProgress = cardProgress,
                todayEpochDay = todayEpochDay,
                isDue = isDue,
                isMastered = isMastered,
                successColor = successColor
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = card.front,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (card.subtitle.isNotBlank()) {
                Text(
                    text = card.subtitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "タップして答えを見る",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FlashcardBackContent(
    card: Flashcard,
    section: ExamSection?,
    accent: Color,
    cardProgress: FlashcardProgress?,
    todayEpochDay: Long,
    isMastered: Boolean,
    isDue: Boolean,
    successColor: Color
) {
    val tipAccent = warningAccentColor()
    val tipBg = warningContainerColor()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 340.dp)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionBadge(label = section?.id ?: card.sectionId, color = accent)
                Text(
                    text = card.front,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isMastered && !isDue) {
                    MasteredPill(successColor = successColor)
                }
            }

            LeitnerStatusRow(
                cardProgress = cardProgress,
                todayEpochDay = todayEpochDay,
                isDue = isDue,
                isMastered = isMastered,
                successColor = successColor
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

            Text(
                text = card.back,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (card.examHint.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = tipBg,
                    border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "試験ヒント",
                                style = MaterialTheme.typography.labelMedium,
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

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "タップして表面に戻す",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LeitnerStatusRow(
    cardProgress: FlashcardProgress?,
    todayEpochDay: Long,
    isDue: Boolean,
    isMastered: Boolean,
    successColor: Color
) {
    val boxLabel = if (cardProgress == null) {
        "新規カード"
    } else {
        "Box ${cardProgress.box} ・ 復習 ${cardProgress.reviewCount}回"
    }
    val intervalLabel = when {
        cardProgress == null && isMastered -> "習得済み"
        cardProgress == null -> "今日の復習"
        isDue -> "今日の復習"
        else -> {
            val daysLeft = (cardProgress.dueEpochDay - todayEpochDay).coerceAtLeast(1L)
            if (isMastered) "次回復習 ${daysLeft}日後" else "あと${daysLeft}日"
        }
    }
    val statusColor = when {
        isDue -> warningAccentColor()
        isMastered -> successColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = boxLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = intervalLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = statusColor
        )
    }
}

@Composable
private fun MasteredPill(successColor: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = successColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = successColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "習得済み",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = successColor
            )
        }
    }
}
