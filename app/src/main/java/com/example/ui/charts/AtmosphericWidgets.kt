package com.example.ui.charts

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.mapper.WmoWeatherMapper
import com.example.domain.model.UnitSystem
import com.example.domain.util.UnitConverter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TelemetryColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Custom semicircular Canvas Daylight Sun-Path Arc showing current solar elevation
 * relative to sunrise and sunset timestamps in the target city's IANA timezone.
 */
@Composable
fun DaylightSunPathArc(
    sunriseIso: String?,
    sunsetIso: String?,
    timezoneId: String,
    isDay: Boolean,
    modifier: Modifier = Modifier
) {
    val rawProgress = remember(sunriseIso, sunsetIso, timezoneId) {
        UnitConverter.computeDaylightProgress(sunriseIso, sunsetIso, timezoneId)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 700),
        label = "sunPathProgress"
    )
    val durationLabel = remember(sunriseIso, sunsetIso) {
        UnitConverter.computeDaylightDurationLabel(sunriseIso, sunsetIso)
    }

    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val horizonColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val sunGold = TelemetryColors.SunGold
    val sunGlow = TelemetryColors.SunGlow

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daylight_sun_path_arc"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
        ) {
            val strokePx = 4.dp.toPx()
            val horizontalPad = 14.dp.toPx()
            val bottomY = size.height - 10.dp.toPx()
            val radius = ((size.width - horizontalPad * 2f) / 2f)
                .coerceAtMost(bottomY - 12.dp.toPx())
                .coerceAtLeast(24.dp.toPx())
            val center = Offset(size.width / 2f, bottomY)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Horizon baseline
            drawLine(
                color = horizonColor,
                start = Offset(center.x - radius - 8.dp.toPx(), bottomY),
                end = Offset(center.x + radius + 8.dp.toPx(), bottomY),
                strokeWidth = 1.2.dp.toPx()
            )

            // Full dashed arc track
            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )

            // Elapsed golden progress arc
            val sweep = 180f * animatedProgress
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(sunGold, sunGlow, primaryColor)
                    ),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Sun position dot along semicircle (angle goes from PI to 0)
            val angleRad = PI * (1.0 - animatedProgress.toDouble())
            val sunX = center.x + (radius * cos(angleRad)).toFloat()
            val sunY = center.y - (radius * sin(angleRad)).toFloat()
            val sunCenter = Offset(sunX, sunY)

            if (isDay) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sunGlow.copy(alpha = 0.65f), sunGold.copy(alpha = 0f)),
                        center = sunCenter,
                        radius = 16.dp.toPx()
                    ),
                    radius = 16.dp.toPx(),
                    center = sunCenter
                )
                drawCircle(color = sunGold, radius = 6.dp.toPx(), center = sunCenter)
                drawCircle(color = sunGlow, radius = 3.dp.toPx(), center = sunCenter)
            } else {
                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = sunCenter)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "RISE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = UnitConverter.formatIsoClockTime(sunriseIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "SET",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = UnitConverter.formatIsoClockTime(sunsetIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Custom Canvas Wind Compass Dial rotating smoothly to current wind direction bearing
 * with center speed readout and cardinal markers.
 */
@Composable
fun WindCompassDial(
    windSpeedKmh: Double,
    windGustsKmh: Double,
    windDirectionDeg: Int,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val animatedBearing by animateFloatAsState(
        targetValue = windDirectionDeg.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "windCompassBearing"
    )

    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val arrowColor = MaterialTheme.colorScheme.primary
    val cardinalColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = remember(cardinalColor) {
        TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = cardinalColor)
    }

    val displaySpeed = UnitConverter.convertWindSpeed(windSpeedKmh, unitSystem).roundToInt()
    val unitLabel = UnitConverter.windUnitLabel(unitSystem)
    val cardinal = remember(windDirectionDeg) { WmoWeatherMapper.cardinalDirection(windDirectionDeg) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wind_compass_dial"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(102.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 4.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                // Outer compass ring
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // 24 radial ticks around dial
                for (i in 0 until 24) {
                    val deg = i * 15.0
                    val rad = Math.toRadians(deg - 90.0)
                    val isCardinal = i % 6 == 0
                    val outerR = radius - 2.dp.toPx()
                    val innerR = radius - (if (isCardinal) 7.dp.toPx() else 4.dp.toPx())
                    drawLine(
                        color = if (isCardinal) arrowColor.copy(alpha = 0.75f) else tickColor,
                        start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerR * cos(rad)).toFloat(),
                            center.y + (outerR * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (isCardinal) 1.6.dp.toPx() else 1.dp.toPx()
                    )
                }

                // N / E / S / W labels
                val cardinals = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
                val labelR = radius - 14.dp.toPx()
                cardinals.forEach { (letter, deg) ->
                    val rad = Math.toRadians(deg - 90.0)
                    val measured = textMeasurer.measure(letter, cardinalStyle)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = center.x + (labelR * cos(rad)).toFloat() - measured.size.width / 2f,
                            y = center.y + (labelR * sin(rad)).toFloat() - measured.size.height / 2f
                        )
                    )
                }

                // Rotating wind direction pointer triangle on outer rim
                rotate(degrees = animatedBearing, pivot = center) {
                    val tipY = center.y - radius + 1.dp.toPx()
                    val arrowPath = Path().apply {
                        moveTo(center.x, tipY)
                        lineTo(center.x - 5.5.dp.toPx(), tipY + 11.dp.toPx())
                        lineTo(center.x + 5.5.dp.toPx(), tipY + 11.dp.toPx())
                        close()
                    }
                    drawPath(path = arrowPath, color = arrowColor)
                }
            }

            // Center speed readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$displaySpeed",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = unitLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$cardinal (${windDirectionDeg}°) • Gusts ${UnitConverter.formatWindSpeed(windGustsKmh, unitSystem)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
