package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.DailyWeatherPoint
import com.example.domain.model.UnitSystem
import com.example.domain.util.UnitConverter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryColors
import kotlin.math.roundToInt

/**
 * 15-Day Continuous Temperature Ribbon Chart (Day -7 through Day +7) built natively on Compose Canvas.
 * Visually separates historical days (muted slate/blue) from forecast days (warm/cool vibrant accent)
 * with a vertical dashed "Today" divider and interactive tap/drag scrubbing tooltip.
 */
@Composable
fun TemperatureRibbonChart(
    dailyPoints: List<DailyWeatherPoint>,
    past7DayMeanC: Double,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    if (dailyPoints.size < 2) return

    val ordered = remember(dailyPoints) { dailyPoints.sortedBy { it.dayOffsetFromToday } }
    val todayIndex = remember(ordered) {
        ordered.indexOfFirst { it.isToday }.takeIf { it >= 0 } ?: (ordered.size / 2)
    }

    var selectedIndex by remember(ordered) { mutableStateOf<Int?>(todayIndex) }
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(ordered) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val isDark = isSystemInDarkTheme()
    val historyHighColor = if (isDark) TelemetryColors.HistorySlateDark else TelemetryColors.HistorySlateLight
    val historyLowColor = historyHighColor.copy(alpha = 0.65f)
    val forecastHighColor = if (isDark) TelemetryColors.ForecastWarmDark else TelemetryColors.ForecastWarmLight
    val forecastLowColor = if (isDark) TelemetryColors.ForecastCoolDark else TelemetryColors.ForecastCoolLight
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface

    val textMeasurer = rememberTextMeasurer()
    val axisTextStyle = remember(labelColor) {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = labelColor
        )
    }
    val todayTagStyle = remember(primaryColor) {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = primaryColor
        )
    }

    val selectedPoint = selectedIndex?.let { ordered.getOrNull(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("temperature_ribbon_chart")
    ) {
        // Legend & interactive tooltip readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = historyHighColor, label = "Past 7d")
                LegendChip(color = forecastHighColor, label = "Forecast High")
                LegendChip(color = forecastLowColor, label = "Low")
            }
            Text(
                text = "Drag to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Floating Tooltip Readout Card
        selectedPoint?.let { day ->
            val deltaFromPastAvg = day.tempMeanC - past7DayMeanC
            val badgeLabel = when {
                day.isToday -> "TODAY"
                day.isPast -> "HISTORY"
                else -> "FORECAST"
            }
            val badgeColor = when {
                day.isToday -> primaryColor
                day.isPast -> historyHighColor
                else -> forecastHighColor
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ribbon_chart_tooltip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = UnitConverter.formatDayTitle(day.dateIso, day.dayOffsetFromToday),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "vs 7d avg: ${UnitConverter.formatTempDelta(deltaFromPastAvg, unitSystem)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricMiniStat(
                            label = "HIGH",
                            value = UnitConverter.formatTempShort(day.tempMaxC, unitSystem),
                            valueColor = if (day.isPast) historyHighColor else forecastHighColor
                        )
                        MetricMiniStat(
                            label = "MEAN",
                            value = UnitConverter.formatTempShort(day.tempMeanC, unitSystem),
                            valueColor = MaterialTheme.colorScheme.onSurface
                        )
                        MetricMiniStat(
                            label = "LOW",
                            value = UnitConverter.formatTempShort(day.tempMinC, unitSystem),
                            valueColor = if (day.isPast) historyLowColor else forecastLowColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .pointerInput(ordered) {
                        detectTapGestures { offset ->
                            val leftPad = 36.dp.toPx()
                            val rightPad = 14.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (ordered.size - 1)).roundToInt()
                                .coerceIn(0, ordered.lastIndex)
                        }
                    }
                    .pointerInput(ordered) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftPad = 36.dp.toPx()
                            val rightPad = 14.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((change.position.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (ordered.size - 1)).roundToInt()
                                .coerceIn(0, ordered.lastIndex)
                        }
                    }
            ) {
                val leftPad = 36.dp.toPx()
                val rightPad = 14.dp.toPx()
                val topPad = 22.dp.toPx()
                val bottomPad = 28.dp.toPx()

                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val minTemp = ordered.minOf { it.tempMinC } - 2.0
                val maxTemp = ordered.maxOf { it.tempMaxC } + 2.0
                val tempSpan = (maxTemp - minTemp).coerceAtLeast(4.0)

                fun xFor(index: Int): Float =
                    leftPad + (index.toFloat() / (ordered.size - 1).coerceAtLeast(1)) * chartWidth

                fun yFor(tempC: Double): Float {
                    val norm = ((tempC - minTemp) / tempSpan).toFloat().coerceIn(0f, 1f)
                    return topPad + chartHeight * (1f - norm)
                }

                // Horizontal grid lines + Y axis labels (3 ticks: min, mid, max)
                val gridLevels = listOf(maxTemp, (maxTemp + minTemp) / 2.0, minTemp)
                gridLevels.forEach { level ->
                    val y = yFor(level)
                    drawLine(
                        color = gridColor.copy(alpha = 0.65f),
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    val label = UnitConverter.formatTempShort(level, unitSystem)
                    val measured = textMeasurer.measure(label, axisTextStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                            y = y - measured.size.height / 2f
                        )
                    )
                }

                val highPoints = ordered.indices.map { i -> Offset(xFor(i), yFor(ordered[i].tempMaxC)) }
                val lowPoints = ordered.indices.map { i -> Offset(xFor(i), yFor(ordered[i].tempMinC)) }

                val fullHighPath = buildSmoothBezierPath(highPoints)
                val fullLowPath = buildSmoothBezierPath(lowPoints)
                val ribbonPath = buildRibbonFillPath(highPoints, lowPoints)

                val todayX = xFor(todayIndex)
                val revealRight = leftPad + chartWidth * animProgress.value

                // Draw historical half (left of Today) with muted slate aesthetic
                clipRect(
                    left = leftPad,
                    top = 0f,
                    right = todayX.coerceAtMost(revealRight),
                    bottom = size.height
                ) {
                    drawPath(
                        path = ribbonPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                historyHighColor.copy(alpha = 0.24f),
                                historyLowColor.copy(alpha = 0.10f)
                            ),
                            startY = topPad,
                            endY = topPad + chartHeight
                        )
                    )
                    drawPath(
                        path = fullHighPath,
                        color = historyHighColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = fullLowPath,
                        color = historyLowColor,
                        style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw forecast half (right of Today) with vibrant warm/cool aesthetic
                if (revealRight > todayX) {
                    clipRect(
                        left = todayX,
                        top = 0f,
                        right = revealRight,
                        bottom = size.height
                    ) {
                        drawPath(
                            path = ribbonPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    forecastHighColor.copy(alpha = 0.30f),
                                    forecastLowColor.copy(alpha = 0.16f)
                                ),
                                startY = topPad,
                                endY = topPad + chartHeight
                            )
                        )
                        drawPath(
                            path = fullHighPath,
                            color = forecastHighColor,
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = fullLowPath,
                            color = forecastLowColor,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Vertical dashed "Today" divider
                drawLine(
                    color = primaryColor.copy(alpha = 0.85f),
                    start = Offset(todayX, topPad - 4.dp.toPx()),
                    end = Offset(todayX, topPad + chartHeight),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
                val todayLabel = textMeasurer.measure("Today", todayTagStyle)
                drawText(
                    textLayoutResult = todayLabel,
                    topLeft = Offset(
                        x = (todayX - todayLabel.size.width / 2f).coerceIn(
                            leftPad,
                            size.width - rightPad - todayLabel.size.width
                        ),
                        y = 2.dp.toPx()
                    )
                )

                // Active scrubber indicator
                selectedIndex?.let { sel ->
                    if (sel in ordered.indices) {
                        val sx = xFor(sel)
                        val highY = highPoints[sel].y
                        val lowY = lowPoints[sel].y
                        val isPastDay = ordered[sel].isPast
                        val dotHighColor = if (isPastDay) historyHighColor else forecastHighColor
                        val dotLowColor = if (isPastDay) historyLowColor else forecastLowColor

                        drawLine(
                            color = labelColor.copy(alpha = 0.45f),
                            start = Offset(sx, topPad),
                            end = Offset(sx, topPad + chartHeight),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        // High dot
                        drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = Offset(sx, highY))
                        drawCircle(color = dotHighColor, radius = 4.2.dp.toPx(), center = Offset(sx, highY))
                        // Low dot
                        drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = Offset(sx, lowY))
                        drawCircle(color = dotLowColor, radius = 3.8.dp.toPx(), center = Offset(sx, lowY))
                    }
                }

                // X-axis date ticks (Start, -3d, Today, +3d, End)
                val tickIndices = listOf(0, todayIndex / 2, todayIndex, (todayIndex + ordered.lastIndex) / 2, ordered.lastIndex)
                    .distinct()
                    .filter { it in ordered.indices }

                tickIndices.forEach { idx ->
                    val label = if (idx == todayIndex) "Today" else UnitConverter.formatShortDate(ordered[idx].dateIso)
                    val measured = textMeasurer.measure(label, axisTextStyle)
                    val x = (xFor(idx) - measured.size.width / 2f)
                        .coerceIn(leftPad, size.width - rightPad - measured.size.width)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(x, size.height - bottomPad + 8.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricMiniStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor
        )
    }
}

internal fun buildSmoothBezierPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path

    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(
            midX, p0.y,
            midX, p1.y,
            p1.x, p1.y
        )
    }
    return path
}

private fun buildRibbonFillPath(highPoints: List<Offset>, lowPoints: List<Offset>): Path {
    val path = Path()
    if (highPoints.isEmpty() || lowPoints.isEmpty()) return path
    path.moveTo(highPoints.first().x, highPoints.first().y)
    for (i in 0 until highPoints.lastIndex) {
        val p0 = highPoints[i]
        val p1 = highPoints[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    path.lineTo(lowPoints.last().x, lowPoints.last().y)
    for (i in lowPoints.lastIndex downTo 1) {
        val p0 = lowPoints[i]
        val p1 = lowPoints[i - 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    path.close()
    return path
}
