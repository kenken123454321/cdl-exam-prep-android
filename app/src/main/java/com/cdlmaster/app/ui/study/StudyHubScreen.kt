package com.cdlmaster.app.ui.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import com.cdlmaster.app.data.model.Lesson
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.CloudGreen
import com.cdlmaster.app.ui.theme.CloudGreenNight
import com.cdlmaster.app.ui.theme.CloudRed
import com.cdlmaster.app.ui.theme.CloudRedNight
import com.cdlmaster.app.ui.theme.readableAccentColor
import com.cdlmaster.app.ui.theme.readableSectionColor

@Composable
internal fun isDarkThemeSurface(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
internal fun sectionAccentColor(hex: String): Color =
    readableSectionColor(hex, isDarkThemeSurface())

@Composable
internal fun successAccentColor(): Color =
    if (isDarkThemeSurface()) CloudGreenNight else CloudGreen

@Composable
internal fun errorAccentColor(): Color =
    if (isDarkThemeSurface()) CloudRedNight else CloudRed

@Composable
internal fun warningAccentColor(): Color =
    if (isDarkThemeSurface()) Color(0xFFFDD663) else Color(0xFFB06000)

@Composable
internal fun warningContainerColor(): Color =
    if (isDarkThemeSurface()) Color(0xFF3A2D0C) else Color(0xFFFEF3D6)

@Composable
fun StudyHubScreen(
    viewModel: StudyViewModel,
    onOpenLesson: (String) -> Unit,
    onOpenFlashcards: (String?) -> Unit,
    onOpenGlossary: (String?) -> Unit,
    onOpenServiceMatrix: () -> Unit,
    onStartSectionQuiz: (String) -> Unit
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val sections = viewModel.sections
    val allLessons = viewModel.lessons
    val allFlashcards = viewModel.flashcards
    val serviceMatrix = viewModel.serviceMatrix
    val todayEpochDay = viewModel.todayEpochDay()

    val totalLessons = allLessons.size
    val completedLessons = allLessons.count { it.id in progress.completedLessonIds }
    val totalFlashcards = allFlashcards.size
    val masteredFlashcards = allFlashcards.count { it.id in progress.masteredFlashcardIds }
    val dueFlashcardCount = remember(allFlashcards, progress, todayEpochDay) {
        ExamAnalytics.getDueFlashcardIds(allFlashcards, progress, todayEpochDay).size
    }
    val dueIds = remember(allFlashcards, progress, todayEpochDay) {
        ExamAnalytics.getDueFlashcardIds(allFlashcards, progress, todayEpochDay).toSet()
    }
    val matrixCategoryCount = serviceMatrix.categories.size
    val matrixRuleCount = remember(serviceMatrix) {
        serviceMatrix.categories.sumOf { it.decisionRules.size }
    }

    val initialExpandedId = sections.firstOrNull { section ->
        val sectionLessons = viewModel.getLessonsForSection(section.id)
        sectionLessons.any { it.id !in progress.completedLessonIds }
    }?.id ?: sections.firstOrNull()?.id

    var expandedSectionIds by rememberSaveable {
        mutableStateOf(listOfNotNull(initialExpandedId))
    }

    val isDark = isDarkThemeSurface()
    val primaryReadable = readableAccentColor(MaterialTheme.colorScheme.primary, isDark)
    val secondaryReadable = readableAccentColor(MaterialTheme.colorScheme.secondary, isDark)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                StudyHubHeader(
                    completedLessons = completedLessons,
                    totalLessons = totalLessons,
                    masteredFlashcards = masteredFlashcards,
                    totalFlashcards = totalFlashcards,
                    dueFlashcardCount = dueFlashcardCount
                )
            }

            item(key = "service_matrix_featured") {
                ServiceMatrixFeaturedCard(
                    categoryCount = matrixCategoryCount,
                    ruleCount = matrixRuleCount,
                    accentColor = primaryReadable,
                    onClick = onOpenServiceMatrix
                )
            }

            item(key = "quick_entries") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlashcardQuickEntryCard(
                        masteredFlashcards = masteredFlashcards,
                        totalFlashcards = totalFlashcards,
                        dueCount = dueFlashcardCount,
                        accentColor = primaryReadable,
                        onClick = { onOpenFlashcards(null) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    QuickEntryCard(
                        title = "用語・サービス早見表",
                        subtitle = "検索・一覧（全${totalFlashcards}語）",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        accentColor = secondaryReadable,
                        progress = null,
                        badge = null,
                        onClick = { onOpenGlossary(null) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            item(key = "curriculum_title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "試験分野別カリキュラム",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "全${sections.size}分野",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(items = sections, key = { it.id }) { section ->
                val sectionLessons = viewModel.getLessonsForSection(section.id)
                val sectionFlashcards = viewModel.getFlashcardsForSection(section.id)
                val completedInSection = sectionLessons.count { it.id in progress.completedLessonIds }
                val masteredInSection = sectionFlashcards.count { it.id in progress.masteredFlashcardIds }
                val dueInSection = sectionFlashcards.count { it.id in dueIds }
                val isExpanded = section.id in expandedSectionIds

                SectionAccordionCard(
                    section = section,
                    lessons = sectionLessons,
                    completedLessonIds = progress.completedLessonIds,
                    completedInSection = completedInSection,
                    masteredInSection = masteredInSection,
                    dueInSection = dueInSection,
                    totalFlashcardsInSection = sectionFlashcards.size,
                    questionCount = viewModel.getQuestionCountForSection(section.id),
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedSectionIds = if (isExpanded) {
                            expandedSectionIds - section.id
                        } else {
                            expandedSectionIds + section.id
                        }
                    },
                    onOpenLesson = onOpenLesson,
                    onOpenFlashcards = { onOpenFlashcards(section.id) },
                    onOpenGlossary = { onOpenGlossary(section.id) },
                    onStartSectionQuiz = { onStartSectionQuiz(section.id) }
                )
            }
        }
    }
}

@Composable
private fun StudyHubHeader(
    completedLessons: Int,
    totalLessons: Int,
    masteredFlashcards: Int,
    totalFlashcards: Int,
    dueFlashcardCount: Int
) {
    val lessonRatio = if (totalLessons > 0) completedLessons.toFloat() / totalLessons else 0f
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "学ぶ",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "公式試験ガイド（2026年8月改訂）準拠",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "カリキュラム進捗",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "読了 $completedLessons/$totalLessons・暗記 $masteredFlashcards/$totalFlashcards",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { lessonRatio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )
                if (dueFlashcardCount > 0) {
                    Text(
                        text = "今日の復習対象カードが ${dueFlashcardCount}枚 あります",
                        style = MaterialTheme.typography.labelSmall,
                        color = warningAccentColor()
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceMatrixFeaturedCard(
    categoryCount: Int,
    ruleCount: Int,
    accentColor: Color,
    onClick: () -> Unit
) {
    val containerBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "試験頻出",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }
                        if (ruleCount > 0) {
                            Text(
                                text = "全${ruleCount}ルール",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Google Cloud 製品選び分けチートシート",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "全${categoryCount}カテゴリ・要件から即断！",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "チートシートを開く",
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FlashcardQuickEntryCard(
    masteredFlashcards: Int,
    totalFlashcards: Int,
    dueCount: Int,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val warningAccent = warningAccentColor()
    val warningBg = warningContainerColor()
    val successColor = successAccentColor()
    val badgeText = if (dueCount > 0) "今日の復習 ${dueCount}枚" else "復習完了"
    val badgeFg = if (dueCount > 0) warningAccent else successColor
    val badgeBg = if (dueCount > 0) warningBg else successColor.copy(alpha = 0.14f)

    QuickEntryCard(
        title = "暗記カード",
        subtitle = "習得 $masteredFlashcards / $totalFlashcards",
        icon = Icons.Rounded.Style,
        accentColor = accentColor,
        progress = if (totalFlashcards > 0) {
            masteredFlashcards.toFloat() / totalFlashcards
        } else {
            0f
        },
        badge = QuickEntryBadge(
            text = badgeText,
            contentColor = badgeFg,
            containerColor = badgeBg,
            icon = if (dueCount > 0) Icons.Rounded.Today else Icons.Rounded.CheckCircle
        ),
        onClick = onClick,
        modifier = modifier
    )
}

private data class QuickEntryBadge(
    val text: String,
    val contentColor: Color,
    val containerColor: Color,
    val icon: ImageVector
)

@Composable
private fun QuickEntryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    progress: Float?,
    badge: QuickEntryBadge?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (badge != null) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = badge.containerColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = badge.icon,
                                contentDescription = null,
                                tint = badge.contentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = badge.text,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badge.contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (progress != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = accentColor,
                        trackColor = accentColor.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionAccordionCard(
    section: ExamSection,
    lessons: List<Lesson>,
    completedLessonIds: Set<String>,
    completedInSection: Int,
    masteredInSection: Int,
    dueInSection: Int,
    totalFlashcardsInSection: Int,
    questionCount: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenGlossary: () -> Unit,
    onStartSectionQuiz: () -> Unit
) {
    val accent = sectionAccentColor(section.colorHex)
    val successColor = successAccentColor()
    val totalInSection = lessons.size
    val lessonRatio = if (totalInSection > 0) completedInSection.toFloat() / totalInSection else 0f
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "sectionChevron"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) {
                accent.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionBadge(label = section.id, color = accent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = section.shortTitleJa,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "出題比率 ${section.weightPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "折りたたむ" else "展開する",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(chevronRotation)
                    )
                }

                Text(
                    text = section.titleJa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (isExpanded) 3 else 1,
                    overflow = TextOverflow.Ellipsis
                )

                LinearProgressIndicator(
                    progress = { lessonRatio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (completedInSection == totalInSection && totalInSection > 0) {
                        successColor
                    } else {
                        accent
                    },
                    trackColor = accent.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "読了レッスン $completedInSection/$totalInSection",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val flashcardStatus = if (dueInSection > 0) {
                        "暗記 $masteredInSection/$totalFlashcardsInSection・復習 $dueInSection"
                    } else {
                        "暗記カード $masteredInSection/$totalFlashcardsInSection"
                    }
                    Text(
                        text = flashcardStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dueInSection > 0) {
                            warningAccentColor()
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    if (section.summaryJa.isNotBlank()) {
                        Text(
                            text = section.summaryJa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lessons.forEach { lesson ->
                            LessonListRow(
                                lesson = lesson,
                                accent = accent,
                                successColor = successColor,
                                isCompleted = lesson.id in completedLessonIds,
                                onClick = { onOpenLesson(lesson.id) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenFlashcards,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "暗記 $masteredInSection/$totalFlashcardsInSection",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenGlossary,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "用語早見表",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = onStartSectionQuiz,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (questionCount > 0) {
                                "この分野の問題を解く（${questionCount}問）"
                            } else {
                                "この分野の問題を解く"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonListRow(
    lesson: Lesson,
    accent: Color,
    successColor: Color,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isCompleted) {
            successColor.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isCompleted) {
                successColor.copy(alpha = 0.3f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "読了済み",
                    tint = successColor,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lesson.order.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "約${lesson.estimatedMinutes}分",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isCompleted) {
                        Text(
                            text = "読了済み",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = successColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
