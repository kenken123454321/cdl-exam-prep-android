package com.cdlmaster.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cdlmaster.app.data.model.ExamSection
import com.cdlmaster.app.data.model.MockExamRecord
import com.cdlmaster.app.data.repository.ExamAnalytics
import com.cdlmaster.app.data.repository.SectionMastery
import com.cdlmaster.app.ui.theme.CloudGreen
import com.cdlmaster.app.ui.theme.CloudGreenNight
import com.cdlmaster.app.ui.theme.CloudRed
import com.cdlmaster.app.ui.theme.CloudRedNight
import com.cdlmaster.app.ui.theme.readableSectionColor
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun SixSectionRadarChart(
    sections: List<ExamSection>,
    masteries: List<SectionMastery>,
    modifier: Modifier = Modifier
) {
    if (sections.size < 3) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "分野データが不足しています",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val passColor = if (isDark) CloudGreenNight else CloudGreen

    val masteryBySection = remember(masteries) { masteries.associateBy { it.sectionId } }
    val vertexColors = remember(sections, isDark) {
        sections.map { readableSectionColor(it.colorHex, isDark) }
    }
    val textMeasurer = rememberTextMeasurer()
    val codeLabelStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    val percentLabelStyle = MaterialTheme.typography.labelSmall

    val description = remember(sections, masteryBySection) {
        sections.joinToString(separator = "、", prefix = "6分野習熟度レーダー: ") { section ->
            val pct = masteryBySection[section.id]?.masteryPercent ?: 0
            "${section.id} ${pct}%"
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = sections.size
            val angleStep = (2.0 * PI) / count.toDouble()
            val startAngle = -PI / 2.0

            val codeLayouts = sections.mapIndexed { idx, section ->
                textMeasurer.measure(
                    text = AnnotatedString(section.id),
                    style = codeLabelStyle.copy(color = vertexColors[idx])
                )
            }
            val pctLayouts = sections.map { section ->
                val pct = masteryBySection[section.id]?.masteryPercent ?: 0
                textMeasurer.measure(
                    text = AnnotatedString("$pct%"),
                    style = percentLabelStyle.copy(color = onSurfaceVariant)
                )
            }

            val labelGapPx = 10.dp.toPx()
            val maxLabelWidth = sections.indices.maxOf { idx ->
                maxOf(codeLayouts[idx].size.width, pctLayouts[idx].size.width)
            }.toFloat()
            val maxLabelHeight = sections.indices.maxOf { idx ->
                codeLayouts[idx].size.height + pctLayouts[idx].size.height
            }.toFloat()

            val center = Offset(size.width / 2f, size.height / 2f)
            val horizontalAllowance = (size.width / 2f) - maxLabelWidth - labelGapPx - 8.dp.toPx()
            val verticalAllowance = (size.height / 2f) - maxLabelHeight - labelGapPx - 6.dp.toPx()
            val radius = min(horizontalAllowance, verticalAllowance).coerceAtLeast(36f)

            fun pointAt(index: Int, ratio: Float): Offset {
                val angle = startAngle + angleStep * index
                val r = radius * ratio.coerceIn(0f, 1f)
                return Offset(
                    x = center.x + (cos(angle) * r).toFloat(),
                    y = center.y + (sin(angle) * r).toFloat()
                )
            }

            fun polygonPath(ratioForIndex: (Int) -> Float): Path {
                return Path().apply {
                    for (i in 0 until count) {
                        val pt = pointAt(i, ratioForIndex(i))
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
            }

            // Web rings at 33%, 66%, 100%
            val ringStroke = Stroke(width = 1.dp.toPx())
            listOf(0.33f, 0.66f, 1f).forEach { ring ->
                drawPath(
                    path = polygonPath { ring },
                    color = gridColor.copy(alpha = if (ring == 1f) 0.9f else 0.6f),
                    style = ringStroke
                )
            }

            // Spoke axes
            for (i in 0 until count) {
                drawLine(
                    color = gridColor.copy(alpha = 0.7f),
                    start = center,
                    end = pointAt(i, 1f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Dashed 70% passing threshold polygon
            val passPathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            drawPath(
                path = polygonPath { ExamAnalytics.PASSING_RATIO },
                color = passColor.copy(alpha = 0.85f),
                style = Stroke(width = 1.5.dp.toPx(), pathEffect = passPathEffect)
            )

            // Mastery data polygon
            val dataRatios = sections.map { section ->
                (masteryBySection[section.id]?.masteryScore ?: 0f).coerceIn(0f, 1f)
            }
            val dataPath = polygonPath { idx -> dataRatios[idx] }
            drawPath(
                path = dataPath,
                color = primaryColor.copy(alpha = 0.22f)
            )
            drawPath(
                path = dataPath,
                color = primaryColor,
                style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Round)
            )

            // Vertex dots
            for (i in 0 until count) {
                val pt = pointAt(i, dataRatios[i])
                drawCircle(
                    color = surfaceColor,
                    radius = 5.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = vertexColors[i],
                    radius = 4.dp.toPx(),
                    center = pt
                )
            }

            // Section labels (S1..S6 + %) anchored outside ring without clipping
            for (i in 0 until count) {
                val angle = startAngle + angleStep * i
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()
                val codeLayout = codeLayouts[i]
                val pctLayout = pctLayouts[i]
                val blockWidth = maxOf(codeLayout.size.width, pctLayout.size.width).toFloat()
                val blockHeight = (codeLayout.size.height + pctLayout.size.height).toFloat()

                val anchor = pointAt(i, 1f)
                val anchorX = anchor.x + cosA * labelGapPx
                val anchorY = anchor.y + sinA * labelGapPx

                // Shift block outward relative to its direction from center
                val rawLeft = anchorX + (cosA - 1f) * (blockWidth / 2f)
                val rawTop = anchorY + (sinA - 1f) * (blockHeight / 2f)
                val left = rawLeft.coerceIn(2f, (size.width - blockWidth - 2f).coerceAtLeast(2f))
                val top = rawTop.coerceIn(2f, (size.height - blockHeight - 2f).coerceAtLeast(2f))

                drawText(
                    textLayoutResult = codeLayout,
                    topLeft = Offset(
                        x = left + (blockWidth - codeLayout.size.width) / 2f,
                        y = top
                    )
                )
                drawText(
                    textLayoutResult = pctLayout,
                    color = onSurfaceColor.copy(alpha = 0.78f),
                    topLeft = Offset(
                        x = left + (blockWidth - pctLayout.size.width) / 2f,
                        y = top + codeLayout.size.height
                    )
                )
            }
        }
    }
}

@Composable
fun ExamScoreTrendChart(
    records: List<MockExamRecord>,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "まだ模試・演習履歴がありません",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val passColor = if (isDark) CloudGreenNight else CloudGreen
    val failColor = if (isDark) CloudRedNight else CloudRed

    val orderedRecords = remember(records) { records.take(10).reversed() }
    val zoneId = remember { ZoneId.systemDefault() }
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall
    val valueStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)

    val description = remember(orderedRecords) {
        "スコア推移: " + orderedRecords.joinToString(" → ") { "${it.scorePercent}%" }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y100 = textMeasurer.measure(AnnotatedString("100%"), style = axisStyle.copy(color = labelColor))
            val y70 = textMeasurer.measure(AnnotatedString("70%"), style = axisStyle.copy(color = passColor))
            val y0 = textMeasurer.measure(AnnotatedString("0%"), style = axisStyle.copy(color = labelColor))

            val sampleX = textMeasurer.measure(AnnotatedString("12/31"), style = axisStyle.copy(color = labelColor))
            val leftPad = maxOf(y100.size.width, y70.size.width, y0.size.width).toFloat() + 10.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = y100.size.height.toFloat() + 8.dp.toPx()
            val bottomPad = sampleX.size.height.toFloat() + 10.dp.toPx()

            val chartLeft = leftPad
            val chartRight = (size.width - rightPad).coerceAtLeast(chartLeft + 10f)
            val chartTop = topPad
            val chartBottom = (size.height - bottomPad).coerceAtLeast(chartTop + 20f)
            val chartWidth = chartRight - chartLeft
            val chartHeight = chartBottom - chartTop

            fun yForPercent(pct: Float): Float =
                chartBottom - (pct.coerceIn(0f, 100f) / 100f) * chartHeight

            // Grid lines at 0%, 50%, 100%
            listOf(0f, 50f, 100f).forEach { pct ->
                val y = yForPercent(pct)
                drawLine(
                    color = gridColor.copy(alpha = 0.7f),
                    start = Offset(chartLeft, y),
                    end = Offset(chartRight, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawText(
                textLayoutResult = y100,
                topLeft = Offset(chartLeft - y100.size.width - 6.dp.toPx(), yForPercent(100f) - y100.size.height / 2f)
            )
            drawText(
                textLayoutResult = y0,
                topLeft = Offset(chartLeft - y0.size.width - 6.dp.toPx(), yForPercent(0f) - y0.size.height / 2f)
            )

            // Dashed 70% passing line
            val passY = yForPercent(ExamAnalytics.PASSING_SCORE_PERCENT.toFloat())
            drawLine(
                color = passColor.copy(alpha = 0.9f),
                start = Offset(chartLeft, passY),
                end = Offset(chartRight, passY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            drawText(
                textLayoutResult = y70,
                topLeft = Offset(chartLeft - y70.size.width - 6.dp.toPx(), passY - y70.size.height / 2f)
            )

            val pointCount = orderedRecords.size
            val points = orderedRecords.mapIndexed { idx, record ->
                val x = if (pointCount == 1) {
                    chartLeft + chartWidth / 2f
                } else {
                    chartLeft + (chartWidth * idx) / (pointCount - 1)
                }
                Offset(x, yForPercent(record.scorePercent.toFloat()))
            }

            if (points.size >= 2) {
                val areaPath = Path().apply {
                    moveTo(points.first().x, chartBottom)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, chartBottom)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                        startY = chartTop,
                        endY = chartBottom
                    )
                )

                val linePath = Path().apply {
                    points.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = primaryColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            points.forEachIndexed { idx, pt ->
                val record = orderedRecords[idx]
                val dotColor = when {
                    record.passed -> passColor
                    record.scorePercent >= 50 -> primaryColor
                    else -> failColor
                }

                drawCircle(
                    color = surfaceColor,
                    radius = 6.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotColor,
                    radius = 4.2.dp.toPx(),
                    center = pt
                )

                val pctLayout = textMeasurer.measure(
                    text = AnnotatedString("${record.scorePercent}%"),
                    style = valueStyle.copy(color = dotColor)
                )
                val pctLeft = (pt.x - pctLayout.size.width / 2f)
                    .coerceIn(chartLeft, (size.width - pctLayout.size.width).coerceAtLeast(chartLeft))
                val pctTop = (pt.y - pctLayout.size.height - 6.dp.toPx()).coerceAtLeast(0f)
                drawText(
                    textLayoutResult = pctLayout,
                    topLeft = Offset(pctLeft, pctTop)
                )

                val xText = if (record.timestampEpochMs > 0L) {
                    val date = Instant.ofEpochMilli(record.timestampEpochMs).atZone(zoneId).toLocalDate()
                    "${date.monthValue}/${date.dayOfMonth}"
                } else {
                    "#${idx + 1}"
                }
                val xLayout = textMeasurer.measure(
                    text = AnnotatedString(xText),
                    style = axisStyle.copy(color = labelColor)
                )
                val xLeft = (pt.x - xLayout.size.width / 2f)
                    .coerceIn(0f, (size.width - xLayout.size.width).coerceAtLeast(0f))
                drawText(
                    textLayoutResult = xLayout,
                    topLeft = Offset(xLeft, chartBottom + 6.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun WeeklyActivityBarChart(
    dailyCounts: List<Pair<Long, Int>>,
    dailyGoal: Int,
    modifier: Modifier = Modifier
) {
    if (dailyCounts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "まだ学習アクティビティがありません",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val passColor = if (isDark) CloudGreenNight else CloudGreen
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val emptyBarColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val safeGoal = dailyGoal.coerceAtLeast(1)
    val textMeasurer = rememberTextMeasurer()
    val weekdayStyle = MaterialTheme.typography.labelSmall
    val countStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
    val goalStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)

    val description = remember(dailyCounts, safeGoal) {
        val total = dailyCounts.sumOf { it.second.coerceAtLeast(0) }
        "直近7日間の回答数: 合計${total}問（1日目標 ${safeGoal}問）"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val goalLayout = textMeasurer.measure(
                text = AnnotatedString("目標 ${safeGoal}問"),
                style = goalStyle.copy(color = passColor)
            )
            val sampleDay = textMeasurer.measure(
                text = AnnotatedString("月"),
                style = weekdayStyle.copy(color = labelColor)
            )

            val topPad = maxOf(goalLayout.size.height, sampleDay.size.height).toFloat() + 10.dp.toPx()
            val bottomPad = sampleDay.size.height.toFloat() + 10.dp.toPx()
            val chartTop = topPad
            val chartBottom = (size.height - bottomPad).coerceAtLeast(chartTop + 24f)
            val chartHeight = chartBottom - chartTop

            val maxCount = dailyCounts.maxOfOrNull { it.second.coerceAtLeast(0) } ?: 0
            val maxScale = maxOf(safeGoal, maxCount, 5) * 1.15f

            // Baseline
            drawLine(
                color = gridColor,
                start = Offset(0f, chartBottom),
                end = Offset(size.width, chartBottom),
                strokeWidth = 1.dp.toPx()
            )

            // Bars
            val slotWidth = size.width / dailyCounts.size.toFloat()
            val barWidth = (slotWidth * 0.52f).coerceIn(14.dp.toPx(), 34.dp.toPx())
            val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            val todayIndex = dailyCounts.lastIndex

            dailyCounts.forEachIndexed { idx, (epochDay, rawCount) ->
                val count = rawCount.coerceAtLeast(0)
                val isToday = idx == todayIndex
                val centerX = slotWidth * idx + slotWidth / 2f
                val barLeft = centerX - barWidth / 2f

                val barColor = when {
                    count == 0 -> emptyBarColor
                    isToday -> primaryColor
                    count >= safeGoal -> passColor
                    else -> primaryColor.copy(alpha = 0.55f)
                }

                if (count > 0) {
                    val barHeight = ((count / maxScale) * chartHeight).coerceIn(4.dp.toPx(), chartHeight)
                    val barTop = chartBottom - barHeight
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = cornerRadius
                    )

                    val countLayout = textMeasurer.measure(
                        text = AnnotatedString(count.toString()),
                        style = countStyle.copy(
                            color = if (isToday) primaryColor else if (count >= safeGoal) passColor else labelColor
                        )
                    )
                    drawText(
                        textLayoutResult = countLayout,
                        topLeft = Offset(
                            x = (centerX - countLayout.size.width / 2f)
                                .coerceIn(0f, (size.width - countLayout.size.width).coerceAtLeast(0f)),
                            y = (barTop - countLayout.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                        )
                    )
                } else {
                    val stubHeight = 3.dp.toPx()
                    drawRoundRect(
                        color = if (isToday) primaryColor.copy(alpha = 0.35f) else emptyBarColor,
                        topLeft = Offset(barLeft, chartBottom - stubHeight),
                        size = Size(barWidth, stubHeight),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }

                val dayLabel = japaneseShortWeekday(LocalDate.ofEpochDay(epochDay).dayOfWeek)
                val dayLayout = textMeasurer.measure(
                    text = AnnotatedString(dayLabel),
                    style = weekdayStyle.copy(
                        color = if (isToday) primaryColor else labelColor,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                )
                drawText(
                    textLayoutResult = dayLayout,
                    topLeft = Offset(
                        x = centerX - dayLayout.size.width / 2f,
                        y = chartBottom + 6.dp.toPx()
                    )
                )
            }

            // Dashed daily goal line
            val goalY = chartBottom - ((safeGoal / maxScale) * chartHeight).coerceIn(0f, chartHeight)
            drawLine(
                color = passColor.copy(alpha = 0.9f),
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            drawText(
                textLayoutResult = goalLayout,
                topLeft = Offset(
                    x = (size.width - goalLayout.size.width).coerceAtLeast(0f),
                    y = (goalY - goalLayout.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                )
            )
        }
    }
}

private fun japaneseShortWeekday(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "月"
    DayOfWeek.TUESDAY -> "火"
    DayOfWeek.WEDNESDAY -> "水"
    DayOfWeek.THURSDAY -> "木"
    DayOfWeek.FRIDAY -> "金"
    DayOfWeek.SATURDAY -> "土"
    DayOfWeek.SUNDAY -> "日"
}
