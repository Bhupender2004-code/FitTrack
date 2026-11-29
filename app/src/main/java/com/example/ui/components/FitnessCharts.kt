package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.ChartDataPoint
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun InteractiveBarChartCard(
    title: String,
    subtitle: String,
    points: List<ChartDataPoint>,
    targetValue: Float?,
    barColor: Color,
    barContainerColor: Color,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val safeIndex = selectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val selectedPoint = points.getOrNull(safeIndex)
    val maxDataValue = max(points.maxOfOrNull { it.value } ?: 0f, targetValue ?: 0f).coerceAtLeast(1f)
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "bar_chart_reveal"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedPoint != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = barContainerColor
                    ) {
                        Text(
                            text = selectedPoint.detailLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = barColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            val targetColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty()) {
                                val slotWidth = size.width.toFloat() / points.size
                                val tapped = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                                selectedIndex = tapped
                            }
                        }
                    }
            ) {
                val chartHeight = size.height
                val chartWidth = size.width

                // Draw 3 subtle horizontal gridlines
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = chartHeight * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Target line if provided
                if (targetValue != null && targetValue > 0f) {
                    val targetY = chartHeight * (1f - (targetValue / maxDataValue).coerceIn(0f, 1f))
                    drawLine(
                        color = targetColor,
                        start = Offset(0f, targetY),
                        end = Offset(chartWidth, targetY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    )
                }

                if (points.isNotEmpty()) {
                    val slotWidth = chartWidth / points.size
                    val barWidth = (slotWidth * 0.58f).coerceIn(6.dp.toPx(), 28.dp.toPx())
                    val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    points.forEachIndexed { idx, point ->
                        val ratio = (point.value / maxDataValue).coerceIn(0f, 1f) * animProgress
                        val barHeight = (chartHeight * ratio).coerceAtLeast(if (point.value > 0f) 4.dp.toPx() else 2.dp.toPx())
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = chartHeight - barHeight
                        val isSelected = idx == safeIndex

                        drawRoundRect(
                            color = when {
                                point.value <= 0f -> barContainerColor.copy(alpha = 0.45f)
                                isSelected -> barColor
                                else -> barColor.copy(alpha = 0.55f)
                            },
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { idx, point ->
                    if (point.label.isNotEmpty()) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == safeIndex) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (points.size <= 8) Modifier.weight(1f) else Modifier
                        )
                    } else if (points.size <= 8) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveAreaLineChartCard(
    title: String,
    subtitle: String,
    points: List<ChartDataPoint>,
    targetValue: Float?,
    lineColor: Color,
    fillContainerColor: Color,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val safeIndex = selectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val selectedPoint = points.getOrNull(safeIndex)
    val maxDataValue = max(points.maxOfOrNull { it.value } ?: 0f, targetValue ?: 0f).coerceAtLeast(1f)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedPoint != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = fillContainerColor
                    ) {
                        Text(
                            text = selectedPoint.detailLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = lineColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            val surfaceColor = MaterialTheme.colorScheme.surface

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.size > 1) {
                                val stepX = size.width.toFloat() / (points.size - 1)
                                val tapped = (offset.x / stepX).roundToInt().coerceIn(0, points.lastIndex)
                                selectedIndex = tapped
                            } else if (points.size == 1) {
                                selectedIndex = 0
                            }
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                val topPad = 10.dp.toPx()
                val usableHeight = (height - topPad * 2f).coerceAtLeast(10f)

                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    val y = topPad + usableHeight * (1f - frac)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (points.isNotEmpty()) {
                    val coords = if (points.size == 1) {
                        val y = topPad + usableHeight * (1f - (points[0].value / maxDataValue).coerceIn(0f, 1f))
                        listOf(Offset(width / 2f, y))
                    } else {
                        val stepX = width / (points.size - 1)
                        points.mapIndexed { idx, p ->
                            val x = idx * stepX
                            val y = topPad + usableHeight * (1f - (p.value / maxDataValue).coerceIn(0f, 1f))
                            Offset(x, y)
                        }
                    }

                    if (coords.size > 1) {
                        val areaPath = Path().apply {
                            moveTo(coords.first().x, height)
                            coords.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().x, height)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.35f),
                                    lineColor.copy(alpha = 0.02f)
                                )
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    coords.forEachIndexed { idx, pt ->
                        val isSelected = idx == safeIndex
                        if (points.size <= 10 || isSelected || points[idx].value > 0f) {
                            drawCircle(
                                color = surfaceColor,
                                radius = if (isSelected) 6.5.dp.toPx() else 4.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = lineColor,
                                radius = if (isSelected) 4.5.dp.toPx() else 2.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                points.forEachIndexed { idx, point ->
                    if (point.label.isNotEmpty()) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == safeIndex) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (points.size <= 8) Modifier.weight(1f) else Modifier
                        )
                    } else if (points.size <= 8) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
