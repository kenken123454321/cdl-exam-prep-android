package com.cdlmaster.app.ui.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WarningAmber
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
import com.cdlmaster.app.data.model.ComparisonTable
import com.cdlmaster.app.data.model.ServiceDecisionRow
import com.cdlmaster.app.data.model.ServiceMatrixCategory
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import java.util.Locale

private data class FilteredMatrixCategory(
    val category: ServiceMatrixCategory,
    val rules: List<IndexedDecisionRule>,
    val comparisonTable: ComparisonTable?
)

private data class IndexedDecisionRule(
    val key: String,
    val rule: ServiceDecisionRow
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceMatrixScreen(
    viewModel: StudyViewModel,
    onBack: () -> Unit,
    onStartSectionQuiz: (String) -> Unit
) {
    val categories = viewModel.serviceMatrix.categories
    val totalRuleCount = remember(categories) {
        categories.sumOf { it.decisionRules.size }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var expandedRuleKeys by rememberSaveable {
        mutableStateOf(
            categories.mapNotNull { cat ->
                cat.decisionRules.firstOrNull()?.let { "${cat.id}_0" }
            }
        )
    }

    val tokens = remember(query) {
        query.trim()
            .lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    val filteredCategories = remember(categories, selectedCategoryId, tokens) {
        val scoped = if (selectedCategoryId == null) {
            categories
        } else {
            categories.filter { it.id == selectedCategoryId }
        }
        scoped.mapNotNull { category ->
            if (tokens.isEmpty()) {
                FilteredMatrixCategory(
                    category = category,
                    rules = category.decisionRules.mapIndexed { idx, row ->
                        IndexedDecisionRule("${category.id}_$idx", row)
                    },
                    comparisonTable = category.comparisonTable.takeIf { it.headers.isNotEmpty() }
                )
            } else {
                val categoryMetaText = "${category.id} ${category.sectionId} ${category.titleJa} ${category.subtitleJa}"
                    .lowercase(Locale.ROOT)
                val categoryMetaMatches = tokens.all { categoryMetaText.contains(it) }

                val matchingRules = category.decisionRules.mapIndexedNotNull { idx, row ->
                    val ruleText = "${row.scenarioKeyword} ${row.recommendedService} ${row.reasonJa} ${row.examTrapJa}"
                        .lowercase(Locale.ROOT)
                    if (tokens.all { ruleText.contains(it) }) {
                        IndexedDecisionRule("${category.id}_$idx", row)
                    } else {
                        null
                    }
                }

                val table = category.comparisonTable
                val tableHeaderText = "${table.title} ${table.headers.joinToString(" ")}".lowercase(Locale.ROOT)
                val tableHeaderMatches = tokens.all { tableHeaderText.contains(it) }
                val matchingRows = table.rows.filter { cells ->
                    val rowText = cells.joinToString(" ").lowercase(Locale.ROOT)
                    tokens.all { rowText.contains(it) }
                }

                val resolvedRules = when {
                    matchingRules.isNotEmpty() -> matchingRules
                    categoryMetaMatches -> category.decisionRules.mapIndexed { idx, row ->
                        IndexedDecisionRule("${category.id}_$idx", row)
                    }
                    else -> emptyList()
                }
                val resolvedTable = when {
                    matchingRows.isNotEmpty() -> table.copy(rows = matchingRows)
                    tableHeaderMatches || categoryMetaMatches -> table.takeIf { it.headers.isNotEmpty() }
                    else -> null
                }

                if (resolvedRules.isEmpty() && resolvedTable == null) {
                    null
                } else {
                    FilteredMatrixCategory(
                        category = category,
                        rules = resolvedRules,
                        comparisonTable = resolvedTable
                    )
                }
            }
        }
    }

    val allVisibleRuleKeys = remember(filteredCategories) {
        filteredCategories.flatMap { cat -> cat.rules.map { it.key } }
    }
    val allVisibleExpanded = allVisibleRuleKeys.isNotEmpty() &&
        allVisibleRuleKeys.all { it in expandedRuleKeys }
    val matchingRuleCount = allVisibleRuleKeys.size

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
                            text = "製品選び分けチートシート",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "全${categories.size}カテゴリ・${totalRuleCount}の即断ルール",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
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
                            text = "要件・製品名・引っ掛け・比較表を検索",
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
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("すべて") }
                    )
                    categories.forEach { category ->
                        val chipAccent = sectionAccentColor(category.colorHex)
                        val isSelected = selectedCategoryId == category.id
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategoryId = if (isSelected) null else category.id
                            },
                            label = { Text(shortCategoryLabel(category)) },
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
                    val statusText = if (tokens.isNotEmpty()) {
                        "${filteredCategories.size}カテゴリ・${matchingRuleCount}ルール該当"
                    } else {
                        "全 ${matchingRuleCount} ルール（タップで理由・引っ掛けを表示）"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (allVisibleRuleKeys.isNotEmpty() && tokens.isEmpty()) {
                        TextButton(
                            onClick = {
                                expandedRuleKeys = if (allVisibleExpanded) {
                                    emptyList()
                                } else {
                                    allVisibleRuleKeys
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

            if (filteredCategories.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 24.dp)
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = "該当する選び分けルールがありません",
                        description = "検索キーワードやカテゴリフィルターを変更してもう一度お試しください。",
                        actionLabel = "条件をリセット",
                        onAction = {
                            query = ""
                            selectedCategoryId = null
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(
                        items = filteredCategories,
                        key = { it.category.id }
                    ) { entry ->
                        val category = entry.category
                        val accent = sectionAccentColor(category.colorHex)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MatrixCategoryHeaderCard(
                                category = category,
                                accent = accent,
                                onStartSectionQuiz = { onStartSectionQuiz(category.sectionId) }
                            )

                            entry.rules.forEach { indexedRule ->
                                val isExpanded = tokens.isNotEmpty() || indexedRule.key in expandedRuleKeys
                                DecisionRuleCard(
                                    rule = indexedRule.rule,
                                    accent = accent,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        if (tokens.isEmpty()) {
                                            expandedRuleKeys = if (indexedRule.key in expandedRuleKeys) {
                                                expandedRuleKeys - indexedRule.key
                                            } else {
                                                expandedRuleKeys + indexedRule.key
                                            }
                                        }
                                    }
                                )
                            }

                            entry.comparisonTable?.let { table ->
                                ComparisonTableSection(table = table, accent = accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun shortCategoryLabel(category: ServiceMatrixCategory): String = when (category.id) {
    "M1" -> "M1 DB・ストレージ"
    "M2" -> "M2 コンピュート・移行"
    "M3" -> "M3 AI・生成AI"
    "M4" -> "M4 分析・BI"
    "M5" -> "M5 セキュリティ"
    "M6" -> "M6 運用・SRE"
    else -> category.id
}

@Composable
private fun MatrixCategoryHeaderCard(
    category: ServiceMatrixCategory,
    accent: Color,
    onStartSectionQuiz: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = accent.copy(alpha = 0.09f)
        ),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionBadge(label = category.id, color = accent)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "関連分野 ${category.sectionId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${category.decisionRules.size}ルール",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = category.titleJa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (category.subtitleJa.isNotBlank()) {
                    Text(
                        text = category.subtitleJa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalButton(
                onClick = onStartSectionQuiz,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = accent
                ),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Quiz,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "この分野を演習する",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DecisionRuleCard(
    rule: ServiceDecisionRow,
    accent: Color,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val trapAccent = warningAccentColor()
    val trapBg = warningContainerColor()
    val cleanedTrap = remember(rule.examTrapJa) {
        rule.examTrapJa
            .removePrefix("引っ掛け：")
            .removePrefix("引っ掛け:")
            .trim()
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "matrixRuleChevron"
    )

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "要件",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = rule.scenarioKeyword,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 21.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = rule.recommendedService,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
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

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                exit = shrinkVertically(tween(150)) + fadeOut(tween(100))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "理由",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Text(
                            text = rule.reasonJa,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (cleanedTrap.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = trapBg,
                            border = BorderStroke(1.dp, trapAccent.copy(alpha = 0.45f))
                        ) {
                            Column(
                                modifier = Modifier.padding(11.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = trapAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "試験の引っ掛け",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = trapAccent
                                    )
                                }
                                Text(
                                    text = cleanedTrap,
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
}
