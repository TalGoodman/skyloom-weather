package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.mapper.WmoWeatherMapper
import com.example.domain.model.DailyWeatherPoint
import com.example.domain.model.HourlyWeatherPoint
import com.example.domain.model.UnitSystem
import com.example.domain.model.WeatherBundle
import com.example.domain.model.WeatherHorizonTab
import com.example.domain.util.HistoricalComparisonCalculator
import com.example.domain.util.UnitConverter
import com.example.ui.charts.HourlyComboChart
import com.example.ui.charts.PrecipitationBarChart
import com.example.ui.charts.TemperatureRibbonChart
import com.example.ui.theme.TelemetryColors
import java.util.Locale

@Composable
fun HourlyForecastStrip(
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier
) {
    val upcomingHours = remember(bundle.hourly, bundle.current.timeIso) {
        val currentHourPrefix = bundle.current.timeIso.take(13)
        val startIndex = bundle.hourly.indexOfFirst { it.timeIso.take(13) >= currentHourPrefix }
            .takeIf { it >= 0 } ?: 0
        bundle.hourly.drop(startIndex).take(36)
    }

    if (upcomingHours.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hourly_forecast_strip"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.section_hourly),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Next ${upcomingHours.size}h",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            itemsIndexed(upcomingHours, key = { _, pt -> pt.timeIso }) { index, hour ->
                HourlyPillCard(
                    point = hour,
                    isNow = index == 0,
                    unitSystem = unitSystem
                )
            }
        }

        // 24-Hour Temperature & Precipitation Combo Chart for Today
        val todayHours = remember(bundle.hourly, bundle.todayDaily) {
            val todayDate = bundle.todayDaily?.dateIso
            val dayList = if (todayDate != null) bundle.hourlyForDate(todayDate) else emptyList()
            if (dayList.size >= 12) dayList else upcomingHours.take(24)
        }
        val currentHour = remember(bundle.current.timeIso) {
            bundle.current.timeIso.substringAfter("T", "12:00").take(2).toIntOrNull()
        }
        if (todayHours.size >= 2) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HourlyComboChart(
                    hourlyPoints = todayHours,
                    unitSystem = unitSystem,
                    defaultSelectedHour = currentHour,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HourlyPillCard(
    point: HourlyWeatherPoint,
    isNow: Boolean,
    unitSystem: UnitSystem
) {
    val wmo = remember(point.weatherCode, point.isDay) {
        WmoWeatherMapper.map(point.weatherCode, point.isDay)
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isNow) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isNow) 3.dp else 1.dp,
        modifier = Modifier.width(68.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isNow) "Now" else UnitConverter.formatHourShort(point.hourOfDay),
                style = MaterialTheme.typography.labelSmall,
                color = if (isNow) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = wmo.icon,
                contentDescription = wmo.label,
                tint = if (isNow) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = UnitConverter.formatTempShort(point.temperatureC, unitSystem),
                style = MaterialTheme.typography.titleSmall,
                color = if (isNow) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (point.precipitationProbability > 0) "${point.precipitationProbability}%" else "—",
                style = MaterialTheme.typography.labelSmall,
                color = if (point.precipitationProbability >= 30) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UnifiedTimeHorizonSection(
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    selectedTab: WeatherHorizonTab,
    expandedDayIso: String?,
    onSelectTab: (WeatherHorizonTab) -> Unit,
    onToggleDayExpand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("time_horizon_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val tabs = listOf(
            WeatherHorizonTab.PAST_7_DAYS to stringResource(R.string.tab_past_7_days),
            WeatherHorizonTab.NEXT_7_DAYS to stringResource(R.string.tab_next_7_days),
            WeatherHorizonTab.COMPARE_15_DAYS to stringResource(R.string.tab_compare_15_days)
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("horizon_segmented_switcher")
        ) {
            tabs.forEachIndexed { index, (tab, label) ->
                SegmentedButton(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    modifier = Modifier.testTag("horizon_tab_${tab.name.lowercase(Locale.US)}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Always surface concise Historical Comparison Card right beneath the switcher in Compare,
        // and as a compact insight card in Past/Next tabs
        HistoricalComparisonCard(
            bundle = bundle,
            unitSystem = unitSystem,
            expandedMetrics = selectedTab == WeatherHorizonTab.COMPARE_15_DAYS
        )

        when (selectedTab) {
            WeatherHorizonTab.NEXT_7_DAYS -> {
                val days = bundle.next7Days
                DailyListSection(
                    days = days,
                    bundle = bundle,
                    unitSystem = unitSystem,
                    expandedDayIso = expandedDayIso,
                    onToggleDayExpand = onToggleDayExpand,
                    isHistorical = false
                )
            }
            WeatherHorizonTab.PAST_7_DAYS -> {
                val days = bundle.past7Days
                DailyListSection(
                    days = days,
                    bundle = bundle,
                    unitSystem = unitSystem,
                    expandedDayIso = expandedDayIso,
                    onToggleDayExpand = onToggleDayExpand,
                    isHistorical = true
                )
            }
            WeatherHorizonTab.COMPARE_15_DAYS -> {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.section_temp_ribbon),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TemperatureRibbonChart(
                            dailyPoints = bundle.daily,
                            past7DayMeanC = bundle.comparison.past7DayMeanC,
                            unitSystem = unitSystem
                        )
                    }
                }

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.section_precip_bars),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PrecipitationBarChart(
                            dailyPoints = bundle.daily,
                            unitSystem = unitSystem
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoricalComparisonCard(
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    expandedMetrics: Boolean
) {
    val comp = bundle.comparison
    val headline = remember(comp, unitSystem) {
        HistoricalComparisonCalculator.formatTemperatureHeadline(comp, unitSystem)
    }
    val precipText = remember(comp, unitSystem) {
        HistoricalComparisonCalculator.formatPrecipitationSummary(comp, unitSystem)
    }
    val deltaColor = if (comp.todayVsPast7DeltaC >= 0) TelemetryColors.WarmDelta else TelemetryColors.CoolDelta

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("historical_comparison_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_comparison).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    color = deltaColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = UnitConverter.formatTempDelta(comp.todayVsPast7DeltaC, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        color = deltaColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = headline,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = precipText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (expandedMetrics) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ComparisonStatColumn(
                        label = "7d Mean Temp",
                        pastValue = UnitConverter.formatTemp(comp.past7DayMeanC, unitSystem),
                        nextValue = UnitConverter.formatTemp(comp.next7DayMeanC, unitSystem)
                    )
                    ComparisonStatColumn(
                        label = "Max Wind",
                        pastValue = UnitConverter.formatWindSpeed(comp.past7MaxWindKmh, unitSystem),
                        nextValue = UnitConverter.formatWindSpeed(comp.next7MaxWindKmh, unitSystem)
                    )
                    ComparisonStatColumn(
                        label = "Sunshine",
                        pastValue = String.format(Locale.US, "%.0fh", comp.past7SunshineHours),
                        nextValue = String.format(Locale.US, "%.0fh", comp.next7SunshineHours)
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonStatColumn(label: String, pastValue: String, nextValue: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Past: $pastValue",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Next: $nextValue",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DailyListSection(
    days: List<DailyWeatherPoint>,
    bundle: WeatherBundle,
    unitSystem: UnitSystem,
    expandedDayIso: String?,
    onToggleDayExpand: (String) -> Unit,
    isHistorical: Boolean
) {
    if (days.isEmpty()) return
    val rangeMinC = remember(days) { days.minOf { it.tempMinC } }
    val rangeMaxC = remember(days) { days.maxOf { it.tempMaxC } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        days.forEach { day ->
            val isExpanded = expandedDayIso == day.dateIso
            val dayHours = remember(bundle.hourly, day.dateIso) {
                bundle.hourlyForDate(day.dateIso)
            }
            ExpandableDailyCard(
                day = day,
                hourlyForDay = dayHours,
                weekMinC = rangeMinC,
                weekMaxC = rangeMaxC,
                unitSystem = unitSystem,
                isExpanded = isExpanded,
                isHistorical = isHistorical,
                onClick = { onToggleDayExpand(day.dateIso) }
            )
        }
    }
}

@Composable
private fun ExpandableDailyCard(
    day: DailyWeatherPoint,
    hourlyForDay: List<HourlyWeatherPoint>,
    weekMinC: Double,
    weekMaxC: Double,
    unitSystem: UnitSystem,
    isExpanded: Boolean,
    isHistorical: Boolean,
    onClick: () -> Unit
) {
    val wmo = remember(day.weatherCode) { WmoWeatherMapper.map(day.weatherCode, isDay = true) }
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val span = (weekMaxC - weekMinC).coerceAtLeast(1.0)
    val startFrac = ((day.tempMinC - weekMinC) / span).toFloat().coerceIn(0f, 1f)
    val endFrac = ((day.tempMaxC - weekMinC) / span).toFloat().coerceIn(startFrac + 0.08f, 1f)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.dp else 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("daily_row_${day.dateIso}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Day title + condition
                Column(modifier = Modifier.width(104.dp)) {
                    Text(
                        text = UnitConverter.formatDayTitle(day.dateIso, day.dayOffsetFromToday),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = wmo.shortLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Icon + precip pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(44.dp)
                ) {
                    Icon(
                        imageVector = wmo.icon,
                        contentDescription = wmo.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    val precipLabel = if (isHistorical) {
                        if (day.precipitationSumMm > 0.05) UnitConverter.formatPrecip(day.precipitationSumMm, unitSystem) else "0"
                    } else {
                        if (day.precipitationProbMax > 0) "${day.precipitationProbMax}%" else "—"
                    }
                    Text(
                        text = precipLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }

                // Low temp + scaled range bar + High temp
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = UnitConverter.formatTempShort(day.tempMinC, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(30.dp)
                    )
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                    ) {
                        val radius = size.height / 2f
                        drawRoundRect(
                            color = surfaceVariantColor,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                        )
                        val barLeft = size.width * startFrac
                        val barRight = (size.width * endFrac).coerceAtLeast(barLeft + size.height)
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = if (isHistorical) {
                                    listOf(
                                        TelemetryColors.HistorySlateLight.copy(alpha = 0.7f),
                                        TelemetryColors.HistorySlateLight
                                    )
                                } else {
                                    listOf(
                                        TelemetryColors.ForecastCoolLight,
                                        TelemetryColors.ForecastWarmLight
                                    )
                                },
                                startX = barLeft,
                                endX = barRight
                            ),
                            topLeft = Offset(barLeft, 0f),
                            size = androidx.compose.ui.geometry.Size(
                                width = (barRight - barLeft).coerceAtMost(size.width - barLeft),
                                height = size.height
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                        )
                    }
                    Text(
                        text = UnitConverter.formatTempShort(day.tempMaxC, unitSystem),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(30.dp)
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse day details" else "Expand day details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(240)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Day stats grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayStatPill(
                            label = "Mean",
                            value = UnitConverter.formatTemp(day.tempMeanC, unitSystem)
                        )
                        DayStatPill(
                            label = "Precip",
                            value = UnitConverter.formatPrecip(day.precipitationSumMm, unitSystem)
                        )
                        DayStatPill(
                            label = "Max Wind",
                            value = UnitConverter.formatWindSpeed(day.windSpeedMaxKmh, unitSystem)
                        )
                        DayStatPill(
                            label = "Sunshine",
                            value = UnitConverter.formatSunshineHours(day.sunshineDurationSec)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayStatPill(
                            label = "Feels Hi/Lo",
                            value = "${UnitConverter.formatTempShort(day.apparentTempMaxC, unitSystem)} / ${UnitConverter.formatTempShort(day.apparentTempMinC, unitSystem)}"
                        )
                        DayStatPill(
                            label = "UV Max",
                            value = String.format(Locale.US, "%.1f", day.uvIndexMax)
                        )
                        DayStatPill(
                            label = "Rise / Set",
                            value = "${UnitConverter.formatIsoClockTime(day.sunriseIso)}–${UnitConverter.formatIsoClockTime(day.sunsetIso)}"
                        )
                    }

                    if (hourlyForDay.size >= 2) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        HourlyComboChart(
                            hourlyPoints = hourlyForDay,
                            unitSystem = unitSystem
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayStatPill(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun OfflineStatusBanner(
    lastUpdatedText: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "Offline",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (lastUpdatedText != null) {
                        stringResource(R.string.offline_banner_format, lastUpdatedText)
                    } else {
                        "Offline — unable to reach Open-Meteo"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("offline_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.action_retry),
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
fun DashboardSkeletonShimmer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate, 0f),
        end = Offset(translate + 280f, 180f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("skeleton_shimmer"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(MaterialTheme.shapes.large)
                .background(brush)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            repeat(5) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(brush)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(brush)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(brush)
            )
        }
    }
}
