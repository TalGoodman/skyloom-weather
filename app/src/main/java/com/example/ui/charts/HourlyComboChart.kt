package com.example.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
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
import com.example.domain.mapper.WmoWeatherMapper
import com.example.domain.model.HourlyWeatherPoint
import com.example.domain.model.UnitSystem
import com.example.domain.util.UnitConverter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryColors
import kotlin.math.roundToInt

private enum class PrecipOverlayMode { PROBABILITY, VOLUME }

/**
 * 24-Hour Temperature & Precipitation Combo Chart usable for Today or any selected Past/Future day.
 * Renders a smooth temperature curve overlaid with semi-transparent vertical precipitation bars
 * and an interactive touch/drag scrubber showing hour, temp, feels-like, and precipitation.
 */
@Composable
fun HourlyComboChart(
    hourlyPoints: List<HourlyWeatherPoint>,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    defaultSelectedHour: Int? = null
) {
    if (hourlyPoints.size < 2) return

    val points = remember(hourlyPoints) { hourlyPoints.take(24) }
    var overlayMode by remember { mutableStateOf(PrecipOverlayMode.PROBABILITY) }
    var selectedIndex by remember(points, defaultSelectedHour) {
        val initial = defaultSelectedHour?.let { target ->
            points.indexOfFirst { it.hourOfDay == target }.takeIf { it >= 0 }
        } ?: (points.size / 2)
        mutableStateOf(initial.coerceIn(0, points.lastIndex))
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(points) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
    }

    val isDark = isSystemInDarkTheme()
    val tempLineColor = if (isDark) TelemetryColors.ForecastWarmDark else TelemetryColors.ForecastWarmLight
    val precipBarColor = if (isDark) TelemetryColors.PrecipForecastDark else TelemetryColors.PrecipForecastLight
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    val textMeasurer = rememberTextMeasurer()
    val axisStyle = remember(labelColor) {
        TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = labelColor)
    }

    val activePoint = points.getOrNull(selectedIndex) ?: points.first()
    val wmoInfo = remember(activePoint.weatherCode, activePoint.isDay) {
        WmoWeatherMapper.map(activePoint.weatherCode, activePoint.isDay)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hourly_combo_chart")
    ) {
        // Mode switcher & scrubbed telemetry card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Temp & Precip (24h)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ModePill(
                    label = "Prob %",
                    selected = overlayMode == PrecipOverlayMode.PROBABILITY,
                    onClick = { overlayMode = PrecipOverlayMode.PROBABILITY }
                )
                ModePill(
                    label = UnitConverter.precipUnitLabel(unitSystem),
                    selected = overlayMode == PrecipOverlayMode.VOLUME,
                    onClick = { overlayMode = PrecipOverlayMode.VOLUME }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Interactive Tooltip Readout
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hourly_chart_tooltip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = wmoInfo.icon,
                        contentDescription = wmoInfo.label,
                        tint = tempLineColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "${UnitConverter.formatHourShort(activePoint.hourOfDay)} • ${wmoInfo.shortLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Feels ${UnitConverter.formatTemp(activePoint.apparentTemperatureC, unitSystem)} • Wind ${UnitConverter.formatWindSpeed(activePoint.windSpeedKmh, unitSystem)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = UnitConverter.formatTemp(activePoint.temperatureC, unitSystem),
                        style = MaterialTheme.typography.titleSmall,
                        color = tempLineColor
                    )
                    Text(
                        text = "${activePoint.precipitationProbability}% • ${UnitConverter.formatPrecip(activePoint.precipitationMm, unitSystem)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = precipBarColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val leftPad = 34.dp.toPx()
                            val rightPad = 10.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((offset.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (points.size - 1)).roundToInt()
                                .coerceIn(0, points.lastIndex)
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val leftPad = 34.dp.toPx()
                            val rightPad = 10.dp.toPx()
                            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val frac = ((change.position.x - leftPad) / chartW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (points.size - 1)).roundToInt()
                                .coerceIn(0, points.lastIndex)
                        }
                    }
            ) {
                val leftPad = 34.dp.toPx()
                val rightPad = 10.dp.toPx()
                val topPad = 12.dp.toPx()
                val bottomPad = 24.dp.toPx()

                val chartWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                val minTemp = points.minOf { it.temperatureC } - 1.5
                val maxTemp = points.maxOf { it.temperatureC } + 1.5
                val tempSpan = (maxTemp - minTemp).coerceAtLeast(3.0)
                val maxVolumeMm = (points.maxOfOrNull { it.precipitationMm } ?: 0.0).coerceAtLeast(2.0)

                fun xFor(idx: Int): Float =
                    leftPad + (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * chartWidth

                fun yForTemp(tempC: Double): Float {
                    val norm = ((tempC - minTemp) / tempSpan).toFloat().coerceIn(0f, 1f)
                    return topPad + chartHeight * (1f - norm)
                }

                // Grid lines + Y-axis labels
                listOf(maxTemp, (maxTemp + minTemp) / 2.0, minTemp).forEach { lvl ->
                    val y = yForTemp(lvl)
                    drawLine(
                        color = gridColor.copy(alpha = 0.55f),
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    val label = UnitConverter.formatTempShort(lvl, unitSystem)
                    val measured = textMeasurer.measure(label, axisStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = (leftPad - measured.size.width - 5.dp.toPx()).coerceAtLeast(0f),
                            y = y - measured.size.height / 2f
                        )
                    )
                }

                // Semi-transparent vertical precipitation bars
                val barSlotWidth = (chartWidth / points.size.coerceAtLeast(1)).coerceAtLeast(4f)
                val barWidth = (barSlotWidth * 0.62f).coerceIn(3.dp.toPx(), 12.dp.toPx())
                val baseY = topPad + chartHeight

                points.forEachIndexed { idx, pt ->
                    val frac = when (overlayMode) {
                        PrecipOverlayMode.PROBABILITY -> (pt.precipitationProbability / 100f).coerceIn(0f, 1f)
                        PrecipOverlayMode.VOLUME -> (pt.precipitationMm / maxVolumeMm).toFloat().coerceIn(0f, 1f)
                    }
                    val barHeight = (chartHeight * 0.58f) * frac * animProgress.value
                    if (barHeight > 1f) {
                        val cx = xFor(idx)
                        val isSelected = idx == selectedIndex
                        drawRoundRect(
                            color = precipBarColor.copy(alpha = if (isSelected) 0.55f else 0.28f),
                            topLeft = Offset(cx - barWidth / 2f, baseY - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }

                // Smooth temperature curve + soft gradient under-fill
                val curveOffsets = points.indices.map { i -> Offset(xFor(i), yForTemp(points[i].temperatureC)) }
                val curvePath = buildSmoothBezierPath(curveOffsets)
                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(curveOffsets.last().x, baseY)
                    lineTo(curveOffsets.first().x, baseY)
                    close()
                }

                val revealRight = leftPad + chartWidth * animProgress.value
                clipRect(left = leftPad, top = 0f, right = revealRight, bottom = size.height) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                tempLineColor.copy(alpha = 0.22f),
                                tempLineColor.copy(alpha = 0.0f)
                            ),
                            startY = topPad,
                            endY = baseY
                        )
                    )
                    drawPath(
                        path = curvePath,
                        color = tempLineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Scrubber crosshair + glowing dot
                if (selectedIndex in curveOffsets.indices) {
                    val activeOffset = curveOffsets[selectedIndex]
                    drawLine(
                        color = labelColor.copy(alpha = 0.45f),
                        start = Offset(activeOffset.x, topPad),
                        end = Offset(activeOffset.x, baseY),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    drawCircle(color = surfaceColor, radius = 6.dp.toPx(), center = activeOffset)
                    drawCircle(color = tempLineColor, radius = 4.2.dp.toPx(), center = activeOffset)
                }

                // X-axis hour ticks (every 6 hours)
                val step = (points.size / 4).coerceAtLeast(1)
                val ticks = (0 until points.size step step).toMutableList().apply {
                    if (lastOrNull() != points.lastIndex) add(points.lastIndex)
                }
                ticks.forEach { idx ->
                    val label = String.format("%02dh", points[idx].hourOfDay)
                    val measured = textMeasurer.measure(label, axisStyle)
                    val x = (xFor(idx) - measured.size.width / 2f)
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
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
