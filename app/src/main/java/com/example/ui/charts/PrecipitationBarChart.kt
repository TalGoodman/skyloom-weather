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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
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
 * 15-Day Precipitation Bar Chart separating past recorded rainfall/snowfall totals from
 * forecasted totals, with a dashed daily average reference line and interactive touch scrubber.
 */
@Composable
fun PrecipitationBarChart(
    dailyPoints: List<DailyWeatherPoint>,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    if (dailyPoints.isEmpty()) return

    val ordered = remember(dailyPoints) { dailyPoints.sortedBy { it.dayOffsetFromToday } }
    val todayIndex = remember(ordered) {
        ordered.indexOfFirst { it.isToday }.takeIf { it >= 0 } ?: (ordered.size / 2)
    }
    val dailyAverageMm = remember(ordered) {
        ordered.map { it.precipitationSumMm }.average().takeIf { !it.isNaN() } ?: 0.0
    }

    var selectedIndex by remember(ordered) {
        val peakIdx = ordered.indices.maxByOrNull { ordered[it].precipitationSumMm } ?: todayIndex
        mutableStateOf(peakIdx)
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(ordered) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }

    val isDark = isSystemInDarkTheme()
    val pastBarColor = if (isDark) TelemetryColors.PrecipPastDark else TelemetryColors.PrecipPastLight
    val forecastBarColor = if (isDark) TelemetryColors.PrecipForecastDark else TelemetryColors.PrecipForecastLight
    val avgLineColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    val textMeasurer = rememberTextMeasurer()
    val axisStyle = remember(labelColor) {
        TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = labelColor)
    }
    val avgTagStyle = remember(avgLineColor) {
        TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = avgLineColor)
    }

    val selectedDay = ordered.getOrNull(selectedIndex) ?: ordered.first()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("precipitation_bar_chart")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BarLegendDot(pastBarColor, "Recorded")
                BarLegendDot(forecastBarColor, "Forecast")
                BarLegendDot(avgLineColor, "Avg ${UnitConverter.formatPrecip(dailyAverageMm, unitSystem)}")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("precip_chart_tooltip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = UnitConverter.formatDayTitle(selectedDay.dateIso, selectedDay.dayOffsetFromToday),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (selectedDay.isPast) "Recorded daily total" else "Forecasted daily total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = UnitConverter.formatPrecip(selectedDay.precipitationSumMm, unitSystem),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selectedDay.isPast) pastBarColor else forecastBarColor
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "MAX PROB",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${selectedDay.precipitationProbMax}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(184.dp)
                    .pointerInput(ordered) {
                        detectTapGestures { offset ->
                            val leftPad = 38.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (ordered.size - 1)).roundToInt()
                                .coerceIn(0, ordered.lastIndex)
                        }
                    }
                    .pointerInput(ordered) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftPad = 38.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((change.position.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (ordered.size - 1)).roundToInt()
                                .coerceIn(0, ordered.lastIndex)
                        }
                    }
            ) {
                val leftPad = 38.dp.toPx()
                val rightPad = 12.dp.toPx()
                val topPad = 16.dp.toPx()
                val bottomPad = 26.dp.toPx()

                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baseY = topPad + chartHeight

                val maxPrecipMm = (ordered.maxOfOrNull { it.precipitationSumMm } ?: 0.0)
                    .coerceAtLeast(5.0) * 1.15

                fun yForMm(mm: Double): Float {
                    val norm = (mm / maxPrecipMm).toFloat().coerceIn(0f, 1f)
                    return topPad + chartHeight * (1f - norm)
                }

                // Gridlines
                listOf(maxPrecipMm, maxPrecipMm / 2.0, 0.0).forEach { lvl ->
                    val y = yForMm(lvl)
                    drawLine(
                        color = gridColor.copy(alpha = 0.55f),
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    val labelVal = UnitConverter.convertPrecip(lvl, unitSystem)
                    val label = if (unitSystem == UnitSystem.METRIC) {
                        String.format("%.0f", labelVal)
                    } else {
                        String.format("%.1f", labelVal)
                    }
                    val measured = textMeasurer.measure(label, axisStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                            y = y - measured.size.height / 2f
                        )
                    )
                }

                val slotWidth = chartWidth / ordered.size.coerceAtLeast(1)
                val barWidth = (slotWidth * 0.62f).coerceIn(5.dp.toPx(), 18.dp.toPx())

                fun centerXFor(index: Int): Float = leftPad + slotWidth * index + slotWidth / 2f

                // Draw bars
                ordered.forEachIndexed { idx, day ->
                    val cx = centerXFor(idx)
                    val targetHeight = (baseY - yForMm(day.precipitationSumMm)) * animProgress.value
                    val barHeight = if (day.precipitationSumMm > 0.01) {
                        targetHeight.coerceAtLeast(3.dp.toPx())
                    } else {
                        2.dp.toPx()
                    }
                    val isSelected = idx == selectedIndex
                    val baseColor = if (day.isPast) pastBarColor else forecastBarColor
                    val alpha = when {
                        day.precipitationSumMm <= 0.01 -> 0.22f
                        isSelected -> 1.0f
                        else -> 0.72f
                    }

                    drawRoundRect(
                        color = baseColor.copy(alpha = alpha),
                        topLeft = Offset(cx - barWidth / 2f, baseY - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )

                    if (isSelected) {
                        drawCircle(
                            color = baseColor,
                            radius = 3.dp.toPx(),
                            center = Offset(cx, (baseY - barHeight - 6.dp.toPx()).coerceAtLeast(topPad))
                        )
                    }
                }

                // Vertical Today separator
                val todayX = centerXFor(todayIndex)
                drawLine(
                    color = primaryColor.copy(alpha = 0.7f),
                    start = Offset(todayX, topPad),
                    end = Offset(todayX, baseY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )

                // Horizontal daily average reference line
                if (dailyAverageMm > 0.05) {
                    val avgY = yForMm(dailyAverageMm)
                    drawLine(
                        color = avgLineColor,
                        start = Offset(leftPad, avgY),
                        end = Offset(size.width - rightPad, avgY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    )
                    val avgLabel = textMeasurer.measure("avg", avgTagStyle)
                    drawText(
                        textLayoutResult = avgLabel,
                        topLeft = Offset(
                            x = size.width - rightPad - avgLabel.size.width - 2.dp.toPx(),
                            y = (avgY - avgLabel.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                        )
                    )
                }

                // X-axis ticks
                val tickIndices = listOf(0, todayIndex, ordered.lastIndex).distinct()
                tickIndices.forEach { idx ->
                    val label = if (idx == todayIndex) "Today" else UnitConverter.formatShortDate(ordered[idx].dateIso)
                    val measured = textMeasurer.measure(label, axisStyle)
                    val x = (centerXFor(idx) - measured.size.width / 2f)
                        .coerceIn(leftPad, size.width - rightPad - measured.size.width)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(x, size.height - bottomPad + 6.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun BarLegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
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
