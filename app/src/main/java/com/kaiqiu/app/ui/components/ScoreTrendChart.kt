package com.kaiqiu.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaiqiu.app.data.ScorePoint
import com.kaiqiu.app.ui.formatScoreDate
import com.kaiqiu.app.ui.kaiqiuColors
import kotlin.math.ceil
import kotlin.math.max

/**
 * Dependency-free Compose line chart for the player's last 40 rated matches.
 * It mirrors the web ECharts view: a branded line, soft area fill, focused
 * y-axis, highlighted maximum and clearly labelled latest point.
 */
@Composable
fun ScoreTrendChart(
    points: List<ScorePoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val extra = MaterialTheme.kaiqiuColors
    val lineColor = extra.brand
    val textColor = extra.textMuted
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = textColor)
    val scores = points.map { it.postScore }
    val minScore = scores.minOrNull() ?: 0
    val maxScore = scores.maxOrNull() ?: 0
    val latest = scores.last()
    val description = "积分趋势图，最近 ${points.size} 场，最低 ${minScore} 分，最高 ${maxScore} 分，最新 ${latest} 分"

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp)
            .semantics { contentDescription = description },
    ) {
        val left = 42.dp.toPx()
        val right = 10.dp.toPx()
        val top = 24.dp.toPx()
        val bottom = 26.dp.toPx()
        val chartWidth = (size.width - left - right).coerceAtLeast(1f)
        val chartHeight = (size.height - top - bottom).coerceAtLeast(1f)

        val rawRange = maxScore - minScore
        val padding = max(10, ceil(rawRange * 0.15).toInt())
        var yMin = ((minScore - padding).coerceAtLeast(0) / 10) * 10
        var yMax = ((maxScore + padding + 9) / 10) * 10
        if (yMax <= yMin) yMax = yMin + 10
        val yRange = (yMax - yMin).toFloat()

        fun xFor(index: Int): Float =
            if (points.size == 1) left + chartWidth / 2f
            else left + chartWidth * index.toFloat() / (points.size - 1).toFloat()

        fun yFor(value: Int): Float =
            top + chartHeight * (yMax - value).toFloat() / yRange

        // Horizontal grid lines and y-axis labels.
        val gridLevels = listOf(yMax, (yMax + yMin) / 2, yMin)
        gridLevels.forEachIndexed { index, value ->
            val y = top + chartHeight * index / (gridLevels.size - 1).toFloat()
            drawLine(
                color = gridColor,
                start = Offset(left, y),
                end = Offset(size.width - right, y),
                strokeWidth = 1.dp.toPx(),
            )
            val label = value.toString()
            val layout = textMeasurer.measure(label, axisStyle)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(left - 7.dp.toPx() - layout.size.width, y - layout.size.height / 2f),
            )
        }

        if (points.size > 1) {
            val linePath = Path()
            val fillPath = Path()
            points.forEachIndexed { index, point ->
                val x = xFor(index)
                val y = yFor(point.postScore)
                if (index == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, top + chartHeight)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(xFor(points.lastIndex), top + chartHeight)
            fillPath.close()
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                    startY = top,
                    endY = top + chartHeight,
                ),
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        // Data points.
        points.forEachIndexed { index, point ->
            drawCircle(
                color = lineColor,
                radius = if (index == points.lastIndex) 4.5.dp.toPx() else 2.7.dp.toPx(),
                center = Offset(xFor(index), yFor(point.postScore)),
            )
            if (index == points.lastIndex) {
                drawCircle(
                    color = surfaceColor,
                    radius = 2.dp.toPx(),
                    center = Offset(xFor(index), yFor(point.postScore)),
                )
            }
        }

        // Chip helper for the highest point and latest value.
        fun drawValueChip(text: String, anchor: Offset, colored: Boolean) {
            val style: TextStyle = axisStyle.copy(
                color = if (colored) lineColor else onSurfaceColor,
                fontWeight = FontWeight.SemiBold,
            )
            val layout = textMeasurer.measure(text, style)
            val padX = 7.dp.toPx()
            val padY = 3.dp.toPx()
            val chipWidth = layout.size.width + padX * 2
            val chipHeight = layout.size.height + padY * 2
            val leftX = (anchor.x - chipWidth / 2f).coerceIn(left, (size.width - right - chipWidth).coerceAtLeast(left))
            val preferAbove = anchor.y - chipHeight - 11.dp.toPx()
            val topY = if (preferAbove >= 0f) preferAbove else anchor.y + 11.dp.toPx()
            drawRoundRect(
                color = if (colored) extra.brandSoft else extra.softCard,
                topLeft = Offset(leftX, topY),
                size = Size(chipWidth, chipHeight),
                cornerRadius = CornerRadius(chipHeight / 2f),
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(leftX + padX, topY + padY),
            )
        }

        val maxIndex = scores.indexOf(maxScore)
        if (maxIndex != points.lastIndex && maxIndex >= 0) {
            drawValueChip(
                text = maxScore.toString(),
                anchor = Offset(xFor(maxIndex), yFor(maxScore)),
                colored = false,
            )
        }
        drawValueChip(
            text = latest.toString(),
            anchor = Offset(xFor(points.lastIndex), yFor(latest)),
            colored = true,
        )

        // X axis: first and last dates. Middle date is added on wider charts.
        val startLabel = formatScoreDate(points.first().date)
        val endLabel = formatScoreDate(points.last().date)
        val startLayout = textMeasurer.measure(startLabel, axisStyle)
        val endLayout = textMeasurer.measure(endLabel, axisStyle)
        drawText(
            textLayoutResult = startLayout,
            topLeft = Offset(left, size.height - startLayout.size.height),
        )
        drawText(
            textLayoutResult = endLayout,
            topLeft = Offset((size.width - right - endLayout.size.width).coerceAtLeast(left), size.height - endLayout.size.height),
        )
        if (points.size >= 3 && chartWidth > 280.dp.toPx()) {
            val middleLabel = formatScoreDate(points[points.size / 2].date)
            val middleLayout = textMeasurer.measure(middleLabel, axisStyle)
            drawText(
                textLayoutResult = middleLayout,
                topLeft = Offset(
                    xFor(points.size / 2) - middleLayout.size.width / 2f,
                    size.height - middleLayout.size.height,
                ),
            )
        }
    }
}
