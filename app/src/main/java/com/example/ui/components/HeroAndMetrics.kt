package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.mapper.WmoWeatherMapper
import com.example.domain.model.PressureTrend
import com.example.domain.model.SavedLocation
import com.example.domain.model.UnitSystem
import com.example.domain.model.WeatherBundle
import com.example.domain.util.UnitConverter
import com.example.ui.charts.DaylightSunPathArc
import com.example.ui.charts.WindCompassDial
import com.example.ui.theme.TelemetryColors
import com.example.ui.theme.WeatherAtmospherePalettes
import java.util.Locale

@Composable
fun CurrentConditionsHeroCard(
    location: SavedLocation,
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val current = bundle.current
    val today = bundle.todayDaily
    val wmoInfo = remember(current.weatherCode, current.isDay) {
        WmoWeatherMapper.map(current.weatherCode, current.isDay)
    }
    val palette = remember(wmoInfo.atmosphere) {
        WeatherAtmospherePalettes.forStyle(wmoInfo.atmosphere)
    }
    val cityClock = remember(bundle.timezoneId, bundle.fetchedAtMillis) {
        UnitConverter.formatCurrentCityClock(bundle.timezoneId)
    }
    val updatedClock = remember(bundle.fetchedAtMillis, bundle.timezoneId) {
        UnitConverter.formatUpdatedTimestamp(bundle.fetchedAtMillis, bundle.timezoneId)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                brush = Brush.linearGradient(
                    colors = palette.gradientColors,
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1000f)
                )
            )
            .testTag("hero_weather_card")
    ) {
        // Subtle atmospheric radial glow & horizon arcs
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentGlow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.84f, size.height * 0.22f),
                    radius = size.maxDimension * 0.52f
                ),
                radius = size.maxDimension * 0.52f,
                center = Offset(size.width * 0.84f, size.height * 0.22f)
            )
            // Subtle dark scrim near bottom to guarantee WCAG AA contrast
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f)),
                    startY = size.height * 0.45f,
                    endY = size.height
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Top row: city + local time + updated badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (location.isGps) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "GPS Location",
                                tint = palette.accentGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = location.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val subtitle = buildString {
                        if (location.subtitle.isNotBlank()) {
                            append(location.subtitle)
                            append(" • ")
                        }
                        append("Local $cityClock")
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = Color.Black.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = palette.secondaryContentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.updated_at_format, updatedClock),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.contentColor,
                            modifier = Modifier.testTag("updated_timestamp_text")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Hero temperature + condition icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = UnitConverter.formatTempShort(current.temperatureC, unitSystem),
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.contentColor,
                        modifier = Modifier.testTag("hero_temperature_text")
                    )
                    Text(
                        text = wmoInfo.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.contentColor
                    )
                }

                Icon(
                    imageVector = wmoInfo.icon,
                    contentDescription = wmoInfo.label,
                    tint = palette.accentGlow,
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom telemetry strip: Feels like + High/Low
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.feels_like_format,
                        UnitConverter.formatTemp(current.apparentTemperatureC, unitSystem)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryContentColor
                )

                if (today != null) {
                    Text(
                        text = stringResource(
                            R.string.high_low_format,
                            UnitConverter.formatTempShort(today.tempMaxC, unitSystem),
                            UnitConverter.formatTempShort(today.tempMinC, unitSystem)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun AtmosphericBentoGrid(
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val current = bundle.current
    val today = bundle.todayDaily
    val aqi = bundle.airQuality

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("atmospheric_bento_grid"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.section_metrics),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Row 1: Wind Compass + Daylight Sun-Path Arc
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoCard(
                title = stringResource(R.string.metric_wind),
                icon = Icons.Rounded.Air,
                modifier = Modifier.weight(1f)
            ) {
                WindCompassDial(
                    windSpeedKmh = current.windSpeedKmh,
                    windGustsKmh = current.windGustsKmh,
                    windDirectionDeg = current.windDirectionDeg,
                    unitSystem = unitSystem
                )
            }

            BentoCard(
                title = stringResource(R.string.metric_daylight),
                icon = Icons.Rounded.WbSunny,
                modifier = Modifier.weight(1f)
            ) {
                DaylightSunPathArc(
                    sunriseIso = today?.sunriseIso,
                    sunsetIso = today?.sunsetIso,
                    timezoneId = bundle.timezoneId,
                    isDay = current.isDay
                )
            }
        }

        // Row 2: Humidity & Dew Point + UV Index
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoCard(
                title = stringResource(R.string.metric_humidity),
                icon = Icons.Rounded.WaterDrop,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${current.relativeHumidity}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                val dewLabel = current.dewPointC?.let {
                    stringResource(
                        R.string.metric_dew_point_format,
                        UnitConverter.formatTemp(it, unitSystem)
                    )
                } ?: "Dew point —"
                Text(
                    text = dewLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val uvValue = current.uvIndex ?: today?.uvIndexMax ?: 0.0
            val uvRisk = WmoWeatherMapper.uvRiskCategory(uvValue)
            BentoCard(
                title = stringResource(R.string.metric_uv),
                icon = Icons.Rounded.WbSunny,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", uvValue),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = uvRisk,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (uvValue / 11.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Row 3: Surface Pressure + Cloud Cover
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val (trendIcon, trendLabel) = when (current.pressureTrend) {
                PressureTrend.RISING -> Icons.Rounded.NorthEast to "Rising"
                PressureTrend.FALLING -> Icons.Rounded.SouthEast to "Falling"
                PressureTrend.STEADY -> Icons.AutoMirrored.Rounded.TrendingFlat to "Steady"
            }
            BentoCard(
                title = stringResource(R.string.metric_pressure),
                icon = Icons.Rounded.Compress,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = UnitConverter.formatPressure(current.surfacePressureHpa, unitSystem),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = trendIcon,
                        contentDescription = trendLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = trendLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            BentoCard(
                title = stringResource(R.string.metric_cloud_cover),
                icon = Icons.Rounded.Cloud,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${current.cloudCover}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (current.cloudCover / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }
        }

        // Row 4: Full-width Air Quality Card
        BentoCard(
            title = stringResource(R.string.metric_air_quality),
            icon = Icons.Rounded.Air,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (aqi != null && aqi.europeanAqi != null) {
                val aqiDotColor = when {
                    aqi.europeanAqi <= 20 -> TelemetryColors.AqiGood
                    aqi.europeanAqi <= 40 -> TelemetryColors.AqiFair
                    aqi.europeanAqi <= 60 -> TelemetryColors.AqiModerate
                    aqi.europeanAqi <= 80 -> TelemetryColors.AqiPoor
                    else -> TelemetryColors.AqiVeryPoor
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(aqiDotColor)
                        )
                        Text(
                            text = "${aqi.europeanAqi}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column {
                            Text(
                                text = aqi.category,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "European AQI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        aqi.pm25?.let { pm25 ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "PM2.5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", pm25),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        aqi.pm10?.let { pm10 ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "PM10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", pm10),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.metric_aqi_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BentoCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
