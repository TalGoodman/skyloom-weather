package com.example.domain.util

import com.example.domain.model.DailyWeatherPoint
import com.example.domain.model.HistoricalComparison
import com.example.domain.model.HourlyWeatherPoint
import com.example.domain.model.PressureTrend
import com.example.domain.model.UnitSystem

object HistoricalComparisonCalculator {

    fun calculate(daily: List<DailyWeatherPoint>): HistoricalComparison {
        val past7 = daily.filter { it.dayOffsetFromToday < 0 }
        val today = daily.firstOrNull { it.isToday }
        val forward7 = daily.filter { it.dayOffsetFromToday > 0 }
        val nextWindow = forward7.ifEmpty { daily.filter { it.dayOffsetFromToday >= 0 } }

        val pastMean = past7.map { it.tempMeanC }.averageOrZero()
        val nextMean = nextWindow.map { it.tempMeanC }.averageOrZero()
        val todayMean = today?.tempMeanC ?: nextMean

        val pastPrecip = past7.sumOf { it.precipitationSumMm }
        val nextPrecip = nextWindow.sumOf { it.precipitationSumMm }

        val pastWind = past7.maxOfOrNull { it.windSpeedMaxKmh } ?: 0.0
        val nextWind = nextWindow.maxOfOrNull { it.windSpeedMaxKmh } ?: 0.0

        val pastSunshine = past7.sumOf { it.sunshineDurationSec } / 3600.0
        val nextSunshine = nextWindow.sumOf { it.sunshineDurationSec } / 3600.0

        return HistoricalComparison(
            past7DayMeanC = pastMean,
            next7DayMeanC = nextMean,
            todayMeanC = todayMean,
            todayVsPast7DeltaC = todayMean - pastMean,
            nextVsPast7DeltaC = nextMean - pastMean,
            past7PrecipTotalMm = pastPrecip,
            next7PrecipTotalMm = nextPrecip,
            past7MaxWindKmh = pastWind,
            next7MaxWindKmh = nextWind,
            past7SunshineHours = pastSunshine,
            next7SunshineHours = nextSunshine,
            past7MaxTempC = past7.maxOfOrNull { it.tempMaxC } ?: todayMean,
            past7MinTempC = past7.minOfOrNull { it.tempMinC } ?: todayMean,
            next7MaxTempC = nextWindow.maxOfOrNull { it.tempMaxC } ?: todayMean,
            next7MinTempC = nextWindow.minOfOrNull { it.tempMinC } ?: todayMean
        )
    }

    fun formatTemperatureHeadline(comparison: HistoricalComparison, unit: UnitSystem): String {
        val delta = comparison.todayVsPast7DeltaC
        val formatted = UnitConverter.formatTempDelta(delta, unit)
        return when {
            delta >= 0.4 -> "Today is $formatted warmer than the 7-day historical average"
            delta <= -0.4 -> "Today is $formatted cooler than the 7-day historical average"
            else -> "Today is right on pace ($formatted) with the 7-day historical average"
        }
    }

    fun formatPrecipitationSummary(comparison: HistoricalComparison, unit: UnitSystem): String {
        val pastStr = UnitConverter.formatPrecip(comparison.past7PrecipTotalMm, unit)
        val nextStr = UnitConverter.formatPrecip(comparison.next7PrecipTotalMm, unit)
        return "Past 7 days precipitation: $pastStr vs. Next 7 days forecast: $nextStr"
    }

    fun computePressureTrend(
        hourly: List<HourlyWeatherPoint>,
        currentTimeIso: String
    ): PressureTrend {
        if (hourly.size < 4) return PressureTrend.STEADY
        val currentIdx = hourly.indexOfLast { it.timeIso <= currentTimeIso }
            .takeIf { it >= 3 } ?: return PressureTrend.STEADY
        val nowPressure = hourly[currentIdx].surfacePressureHpa
        val threeHoursAgo = hourly[currentIdx - 3].surfacePressureHpa
        val delta = nowPressure - threeHoursAgo
        return when {
            delta >= 1.2 -> PressureTrend.RISING
            delta <= -1.2 -> PressureTrend.FALLING
            else -> PressureTrend.STEADY
        }
    }

    private fun List<Double>.averageOrZero(): Double =
        if (isEmpty()) 0.0 else sum() / size
}
