package com.cdlmaster.app.ui.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.ComparisonTable
import com.cdlmaster.app.data.model.Flashcard
import com.cdlmaster.app.data.model.Lesson
import com.cdlmaster.app.data.model.Question
import com.cdlmaster.app.data.model.QuestionDifficulty
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.ui.components.EmptyStateCard
import com.cdlmaster.app.ui.components.SectionBadge
import com.cdlmaster.app.ui.theme.readableAccentColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LessonDetailScreen(
    lessonId: String,
    fromQuiz: Boolean,
    viewModel: StudyViewModel,
    onBack: () -> Unit,
    onStartSectionQuiz: (String) -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val lesson = viewModel.getLesson(lessonId)
    val section = lesson?.let { viewModel.getSection(it.sectionId) }
    val sectionLessons = lesson?.let { viewModel.getLessonsForSection(it.sectionId) }.orEmpty()
    val (previousLesson, nextLesson) = viewModel.getAdjacentLessons(lessonId)
    val scrollState = rememberScrollState()
    var selectedKeyTerm by remember(lessonId) { mutableStateOf<String?>(null) }

    val miniQuizQuestions = remember(lessonId) {
        selectMiniQuizQuestions(viewModel.getQuestionsForLesson(lessonId))
    }
    val miniQuizSelections = remember(lessonId) { mutableStateMapOf<String, Set<Int>>() }
    val miniQuizSubmitted = remember(lessonId) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(lessonId) {
        scrollState.scrollTo(0)
    }

    if (lesson == null) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = { Text("レッスン詳細") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "戻る"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "レッスンが見つかりません",
                    description = "指定されたレッスンデータを読み込めませんでした。学習一覧に戻って別のレッスンを選択してください。",
                    actionLabel = if (fromQuiz) "演習に戻る" else "学習一覧へ戻る",
                    onAction = onBack
                )
            }
        }
        return
    }

    val isDark = isDarkThemeSurface()
    val accent = sectionAccentColor(section?.colorHex ?: "#1A73E8")
    val successColor = successAccentColor()
    val errorColor = errorAccentColor()
    val primaryReadable = readableAccentColor(MaterialTheme.colorScheme.primary, isDark)
    val isCompleted = lesson.id in progress.completedLessonIds
    val indexInSection = sectionLessons.indexOfFirst { it.id == lesson.id }
        .takeIf { it >= 0 }
        ?.plus(1)
        ?: lesson.order
    val totalInSection = sectionLessons.size.coerceAtLeast(1)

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
                            contentDescription = if (fromQuiz) "演習に戻る" else "戻る"
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionBadge(label = section?.id ?: lesson.sectionId, color = accent)
                        Text(
                            text = "レッスン $indexInSection / $totalInSection",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (fromQuiz) {
                        TextButton(
                            onClick = onBack,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "演習へ戻る",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = primaryReadable
                            )
                        }
                    }
                    IconButton(
                        onClick = { viewModel.toggleLessonCompleted(lesson.id) }
                    ) {
                        Icon(
                            imageVector = if (isCompleted) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.CheckCircleOutline
                            },
                            contentDescription = if (isCompleted) "未読に戻す" else "読了にする",
                            tint = if (isCompleted) {
                                successColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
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
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (fromQuiz) {
                Surface(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, primaryReadable.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = primaryReadable,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "演習から解説レッスンを参照中・タップで演習に戻る",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            LessonHeroHeader(
                sectionTitle = section?.titleJa.orEmpty(),
                lesson = lesson,
                accent = accent,
                successColor = successColor,
                isCompleted = isCompleted
            )

            LessonOverviewCard(overview = lesson.overview, accent = accent)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "重要ポイント",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                lesson.keyPoints.forEachIndexed { idx, keyPoint ->
                    KeyPointCard(
                        number = idx + 1,
                        heading = keyPoint.heading,
                        body = keyPoint.body,
                        accent = accent
                    )
                }
            }

            lesson.comparisonTable?.let { table ->
                ComparisonTableSection(table = table, accent = accent)
            }

            if (lesson.examTips.isNotEmpty()) {
                ExamTipsCallout(tips = lesson.examTips)
            }

            if (lesson.keyTerms.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "重要キーワード",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "タップして意味を表示",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lesson.keyTerms.forEach { term ->
                            Surface(
                                onClick = { selectedKeyTerm = term },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    accent.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (miniQuizQuestions.isNotEmpty()) {
                InlineMiniQuizSection(
                    questions = miniQuizQuestions,
                    selections = miniQuizSelections,
                    submitted = miniQuizSubmitted,
                    accent = accent,
                    successColor = successColor,
                    errorColor = errorColor,
                    onSelectSingle = { question, optionIndex ->
                        if (miniQuizSubmitted[question.id] == true) return@InlineMiniQuizSection
                        val chosen = setOf(optionIndex)
                        miniQuizSelections[question.id] = chosen
                        miniQuizSubmitted[question.id] = true
                        val isCorrect = ExamAnalytics.gradeQuestion(question, chosen)
                        viewModel.recordMiniQuizAnswer(question.id, isCorrect)
                    },
                    onToggleMulti = { question, optionIndex ->
                        if (miniQuizSubmitted[question.id] == true) return@InlineMiniQuizSection
                        val current = miniQuizSelections[question.id].orEmpty()
                        val updated = if (optionIndex in current) {
                            current - optionIndex
                        } else if (current.size < question.selectCount) {
                            current + optionIndex
                        } else {
                            current
                        }
                        miniQuizSelections[question.id] = updated
                    },
                    onSubmitMulti = { question ->
                        if (miniQuizSubmitted[question.id] == true) return@InlineMiniQuizSection
                        val chosen = miniQuizSelections[question.id].orEmpty()
                        if (chosen.isEmpty()) return@InlineMiniQuizSection
                        miniQuizSubmitted[question.id] = true
                        val isCorrect = ExamAnalytics.gradeQuestion(question, chosen)
                        viewModel.recordMiniQuizAnswer(question.id, isCorrect)
                    }
                )
            }

            LessonActionFooter(
                lesson = lesson,
                fromQuiz = fromQuiz,
                isCompleted = isCompleted,
                successColor = successColor,
                previousLesson = previousLesson,
                nextLesson = nextLesson,
                onToggleCompleted = { viewModel.toggleLessonCompleted(lesson.id) },
                onBackToQuiz = onBack,
                onStartSectionQuiz = { onStartSectionQuiz(lesson.sectionId) },
                onOpenLesson = onOpenLesson
            )
        }
    }

    val activeTerm = selectedKeyTerm
    if (activeTerm != null) {
        val matchedCard = remember(activeTerm, lesson.sectionId, viewModel.flashcards) {
            findBestMatchingFlashcard(
                term = activeTerm,
                preferredSectionId = lesson.sectionId,
                flashcards = viewModel.flashcards
            )
        }
        val matchedSection = matchedCard?.let { viewModel.getSection(it.sectionId) }
        val isMatchedMastered = matchedCard != null && matchedCard.id in progress.masteredFlashcardIds
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { selectedKeyTerm = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            KeyTermBottomSheetContent(
                term = activeTerm,
                matchedCard = matchedCard,
                sectionLabel = matchedSection?.id ?: matchedCard?.sectionId,
                accent = sectionAccentColor(matchedSection?.colorHex ?: section?.colorHex ?: "#1A73E8"),
                successColor = successColor,
                isMastered = isMatchedMastered,
                onToggleMastered = {
                    if (matchedCard != null) {
                        viewModel.toggleFlashcardMastered(matchedCard.id)
                    }
                },
                onClose = { selectedKeyTerm = null }
            )
        }
    }
}

private fun selectMiniQuizQuestions(questions: List<Question>): List<Question> {
    if (questions.isEmpty()) return emptyList()
    val difficultyRank: (QuestionDifficulty) -> Int = { diff ->
        when (diff) {
            QuestionDifficulty.BASIC -> 0
            QuestionDifficulty.STANDARD -> 1
            QuestionDifficulty.EXAM -> 2
        }
    }
    return questions
        .sortedWith(
            compareBy<Question> { it.isMultiSelect }
                .thenBy { difficultyRank(it.difficulty) }
                .thenBy { it.id }
        )
        .take(2)
}

private fun normalizeTerm(raw: String): String =
    raw.lowercase(Locale.ROOT)
        .replace('（', '(')
        .replace('）', ')')
        .replace(Regex("[\\s　・／/]+"), "")

private fun extractTermVariants(raw: String): Pair<String, List<String>> {
    val unified = raw.lowercase(Locale.ROOT)
        .replace('（', '(')
        .replace('）', ')')
    val parenMatches = Regex("\\(([^)]+)\\)").findAll(unified)
        .map { normalizeTerm(it.groupValues[1]) }
        .filter { it.isNotBlank() }
        .toList()
    val core = normalizeTerm(unified.replace(Regex("\\([^)]*\\)"), ""))
    val slashParts = raw.lowercase(Locale.ROOT)
        .split('/', '／')
        .map { normalizeTerm(it.replace(Regex("[()（）]"), "")) }
        .filter { it.length >= 3 }
    return core to (parenMatches + slashParts).distinct()
}

private fun findBestMatchingFlashcard(
    term: String,
    preferredSectionId: String,
    flashcards: List<Flashcard>
): Flashcard? {
    val fullNorm = normalizeTerm(term)
    if (fullNorm.isEmpty()) return null
    val (coreNorm, variants) = extractTermVariants(term)
    val asciiWordRegexes = variants
        .filter { it.length in 2..4 && it.all { ch -> ch in 'a'..'z' || ch in '0'..'9' } }
        .map { Regex("(?<![a-z0-9])${Regex.escape(it)}(?![a-z0-9])") }

    var bestCard: Flashcard? = null
    var bestScore = 0

    for (card in flashcards) {
        val frontRaw = card.front.lowercase(Locale.ROOT)
        val subtitleRaw = card.subtitle.lowercase(Locale.ROOT)
        val backRaw = card.back.lowercase(Locale.ROOT)
        val frontNorm = normalizeTerm(frontRaw)
        val subtitleNorm = normalizeTerm(subtitleRaw)
        val backNorm = normalizeTerm(backRaw)
        val (frontCore, frontVariants) = extractTermVariants(frontRaw)

        var score = 0
        when {
            fullNorm == frontNorm || (subtitleNorm.isNotEmpty() && fullNorm == subtitleNorm) -> {
                score = 1000
            }
            coreNorm.isNotEmpty() && (coreNorm == frontNorm || coreNorm == frontCore || coreNorm == subtitleNorm) -> {
                score = 880
            }
            variants.any { v -> v.length >= 2 && (v == frontNorm || v == frontCore || v == subtitleNorm || v in frontVariants) } -> {
                score = 820
            }
            coreNorm.length >= 3 && (frontNorm.contains(coreNorm) || subtitleNorm.contains(coreNorm)) -> {
                score = 680
            }
            fullNorm.length >= 3 && (frontNorm.contains(fullNorm) || subtitleNorm.contains(fullNorm)) -> {
                score = 650
            }
            frontCore.length >= 3 && fullNorm.contains(frontCore) -> {
                score = 540
            }
            frontNorm.length >= 3 && fullNorm.contains(frontNorm) -> {
                score = 520
            }
            asciiWordRegexes.any { it.containsMatchIn(frontRaw) || it.containsMatchIn(subtitleRaw) } -> {
                score = 460
            }
            coreNorm.length >= 3 && backNorm.contains(coreNorm) -> {
                score = 260
            }
            variants.any { v -> v.length >= 4 && backNorm.contains(v) } -> {
                score = 220
            }
            asciiWordRegexes.any { it.containsMatchIn(backRaw) } -> {
                score = 200
            }
        }

        if (score > 0 && card.sectionId == preferredSectionId) {
            score += 30
        }

        if (score > bestScore) {
            bestScore = score
            bestCard = card
        }
    }

    return bestCard
}

@Composable
private fun KeyTermBottomSheetContent(
    term: String,
    matchedCard: Flashcard?,
    sectionLabel: String?,
    accent: Color,
    successColor: Color,
    isMastered: Boolean,
    onToggleMastered: () -> Unit,
    onClose: () -> Unit
) {
    val tipAccent = warningAccentColor()
    val tipBg = warningContainerColor()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (matchedCard != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionBadge(label = sectionLabel ?: matchedCard.sectionId, color = accent)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = matchedCard.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isMastered) {
                    Text(
                        text = "習得済み",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = successColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = matchedCard.front,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (matchedCard.subtitle.isNotBlank()) {
                    Text(
                        text = matchedCard.subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent
                    )
                }
                if (normalizeTerm(term) != normalizeTerm(matchedCard.front)) {
                    Text(
                        text = "選択キーワード: $term",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Text(
                text = matchedCard.back,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 25.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (matchedCard.examHint.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = tipBg,
                    border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = tipAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "試験ヒント",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tipAccent
                            )
                        }
                        Text(
                            text = matchedCard.examHint,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleMastered,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (isMastered) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.CheckCircleOutline
                        },
                        contentDescription = null,
                        tint = if (isMastered) successColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isMastered) "習得済み" else "習得済みにする",
                        color = if (isMastered) successColor else MaterialTheme.colorScheme.onSurface
                    )
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = "閉じる")
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = term,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "暗記カードに完全一致する項目がありません",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "「$term」に直接対応する暗記カードは未登録です。「学ぶ」タブの「用語・サービス早見表」から関連語句を検索すると、似たサービスや試験ヒントを横断的に確認できます。",
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 23.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(text = "閉じる")
            }
        }
    }
}

@Composable
private fun InlineMiniQuizSection(
    questions: List<Question>,
    selections: Map<String, Set<Int>>,
    submitted: Map<String, Boolean>,
    accent: Color,
    successColor: Color,
    errorColor: Color,
    onSelectSingle: (Question, Int) -> Unit,
    onToggleMulti: (Question, Int) -> Unit,
    onSubmitMulti: (Question) -> Unit
) {
    val answeredCount = questions.count { submitted[it.id] == true }
    val correctCount = questions.count { q ->
        submitted[q.id] == true && ExamAnalytics.gradeQuestion(q, selections[q.id].orEmpty())
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    imageVector = Icons.Rounded.TaskAlt,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "理解度チェック",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (answeredCount == questions.size) {
                    if (correctCount == questions.size) {
                        successColor.copy(alpha = 0.14f)
                    } else {
                        accent.copy(alpha = 0.14f)
                    }
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
            ) {
                Text(
                    text = if (answeredCount > 0) {
                        "$correctCount / $answeredCount 正解（全${questions.size}問）"
                    } else {
                        "サクッと確認・全${questions.size}問"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (answeredCount == questions.size && correctCount == questions.size) {
                        successColor
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        questions.forEachIndexed { index, question ->
            MiniQuizQuestionCard(
                number = index + 1,
                question = question,
                selectedIndices = selections[question.id].orEmpty(),
                isSubmitted = submitted[question.id] == true,
                accent = accent,
                successColor = successColor,
                errorColor = errorColor,
                onOptionTap = { optIdx ->
                    if (question.isMultiSelect) {
                        onToggleMulti(question, optIdx)
                    } else {
                        onSelectSingle(question, optIdx)
                    }
                },
                onSubmitMulti = { onSubmitMulti(question) }
            )
        }
    }
}

@Composable
private fun MiniQuizQuestionCard(
    number: Int,
    question: Question,
    selectedIndices: Set<Int>,
    isSubmitted: Boolean,
    accent: Color,
    successColor: Color,
    errorColor: Color,
    onOptionTap: (Int) -> Unit,
    onSubmitMulti: () -> Unit
) {
    val correctSet = remember(question.id) { question.correctIndices.toSet() }
    val isQuestionCorrect = isSubmitted && selectedIndices == correctSet

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isSubmitted && isQuestionCorrect -> successColor.copy(alpha = 0.5f)
                isSubmitted -> errorColor.copy(alpha = 0.5f)
                else -> accent.copy(alpha = 0.3f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Q$number",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (question.isMultiSelect) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = warningContainerColor()
                    ) {
                        Text(
                            text = "${question.selectCount}つ選択",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = warningAccentColor(),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isSubmitted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isQuestionCorrect) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.Cancel
                            },
                            contentDescription = null,
                            tint = if (isQuestionCorrect) successColor else errorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isQuestionCorrect) "正解！" else "不正解",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isQuestionCorrect) successColor else errorColor
                        )
                    }
                }
            }

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                question.options.forEachIndexed { idx, optionText ->
                    val isSelected = idx in selectedIndices
                    val isCorrectOption = idx in correctSet
                    val letter = ('A' + idx).toString()

                    val containerColor = when {
                        isSubmitted && isCorrectOption -> successColor.copy(alpha = 0.14f)
                        isSubmitted && isSelected && !isCorrectOption -> errorColor.copy(alpha = 0.12f)
                        !isSubmitted && isSelected -> accent.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    val borderColor = when {
                        isSubmitted && isCorrectOption -> successColor.copy(alpha = 0.65f)
                        isSubmitted && isSelected && !isCorrectOption -> errorColor.copy(alpha = 0.6f)
                        !isSubmitted && isSelected -> accent.copy(alpha = 0.65f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    }
                    val badgeColor = when {
                        isSubmitted && isCorrectOption -> successColor
                        isSubmitted && isSelected && !isCorrectOption -> errorColor
                        !isSubmitted && isSelected -> accent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isSubmitted) { onOptionTap(idx) },
                        shape = RoundedCornerShape(12.dp),
                        color = containerColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSubmitted && isCorrectOption) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "正解",
                                    tint = successColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (isSubmitted && isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Cancel,
                                    contentDescription = "不正解の選択",
                                    tint = errorColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (question.isMultiSelect && !isSubmitted) {
                Button(
                    onClick = onSubmitMulti,
                    enabled = selectedIndices.size == question.selectCount,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Text(
                        text = if (selectedIndices.size == question.selectCount) {
                            "回答を確認する"
                        } else {
                            "${question.selectCount}つ選択してください（現在 ${selectedIndices.size}つ）"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedVisibility(visible = isSubmitted, enter = fadeIn()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        (if (isQuestionCorrect) successColor else errorColor).copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "解説",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isQuestionCorrect) successColor else errorColor
                        )
                        Text(
                            text = question.explanation,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonHeroHeader(
    sectionTitle: String,
    lesson: Lesson,
    accent: Color,
    successColor: Color,
    isCompleted: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (sectionTitle.isNotBlank()) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
        }
        Text(
            text = lesson.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "目安 約${lesson.estimatedMinutes}分",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = "ポイント ${lesson.keyPoints.size}項目",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            if (isCompleted) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = successColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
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
                            text = "読了済み",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = successColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonOverviewCard(
    overview: String,
    accent: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "このレッスンの概要",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun KeyPointCard(
    number: Int,
    heading: String,
    body: String,
    accent: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d", number),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 26.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun ComparisonTableSection(
    table: ComparisonTable,
    accent: Color
) {
    val columnCount = table.headers.size
    if (columnCount == 0) return

    val firstColWidth = 128.dp
    val otherColWidth = if (columnCount <= 3) 164.dp else 156.dp
    val totalTableWidth = firstColWidth + otherColWidth * (columnCount - 1) + 1.dp * (columnCount - 1)
    val horizontalScrollState = rememberScrollState()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TableChart,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = table.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (columnCount >= 3) {
                Text(
                    text = "横スクロール →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScrollState)
            ) {
                Column(modifier = Modifier.width(totalTableWidth)) {
                    Row(
                        modifier = Modifier
                            .height(IntrinsicSize.Min)
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        table.headers.forEachIndexed { colIndex, header ->
                            if (colIndex > 0) {
                                VerticalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(if (colIndex == 0) firstColWidth else otherColWidth)
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = header,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }

                    table.rows.forEachIndexed { rowIndex, rowCells ->
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                        val rowBg = if (rowIndex % 2 == 0) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        Row(
                            modifier = Modifier
                                .height(IntrinsicSize.Min)
                                .background(rowBg)
                        ) {
                            for (colIndex in 0 until columnCount) {
                                if (colIndex > 0) {
                                    VerticalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                }
                                val cellText = rowCells.getOrElse(colIndex) { "—" }
                                Box(
                                    modifier = Modifier
                                        .width(if (colIndex == 0) firstColWidth else otherColWidth)
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = cellText,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 19.sp,
                                        fontWeight = if (colIndex == 0) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        },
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
}

@Composable
private fun ExamTipsCallout(tips: List<String>) {
    val tipAccent = warningAccentColor()
    val tipBg = warningContainerColor()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = tipBg,
        border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.45f))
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
                    tint = tipAccent,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "試験のポイント",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tipAccent
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tips.forEach { tip ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(tipAccent)
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 23.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonActionFooter(
    lesson: Lesson,
    fromQuiz: Boolean,
    isCompleted: Boolean,
    successColor: Color,
    previousLesson: Lesson?,
    nextLesson: Lesson?,
    onToggleCompleted: () -> Unit,
    onBackToQuiz: () -> Unit,
    onStartSectionQuiz: () -> Unit,
    onOpenLesson: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isCompleted) {
                    FilledTonalButton(
                        onClick = onToggleCompleted,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = successColor.copy(alpha = 0.16f),
                            contentColor = successColor
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "読了済み",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onToggleCompleted,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "読了にする",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (fromQuiz) {
                    OutlinedButton(
                        onClick = onBackToQuiz,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "演習に戻る",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onStartSectionQuiz,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "この分野を演習する",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (previousLesson != null || nextLesson != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (previousLesson != null) {
                    AdjacentLessonCard(
                        label = if (previousLesson.sectionId == lesson.sectionId) {
                            "前のレッスン"
                        } else {
                            "前の分野 (${previousLesson.sectionId})"
                        },
                        title = previousLesson.title,
                        isNext = false,
                        onClick = { onOpenLesson(previousLesson.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (nextLesson != null) {
                    AdjacentLessonCard(
                        label = if (nextLesson.sectionId == lesson.sectionId) {
                            "次のレッスン"
                        } else {
                            "次の分野 (${nextLesson.sectionId})"
                        },
                        title = nextLesson.title,
                        isNext = true,
                        onClick = { onOpenLesson(nextLesson.id) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AdjacentLessonCard(
    label: String,
    title: String,
    isNext: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = if (isNext) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!isNext) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isNext) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (isNext) TextAlign.End else TextAlign.Start,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
