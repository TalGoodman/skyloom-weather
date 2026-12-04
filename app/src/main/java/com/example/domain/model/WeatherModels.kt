package com.example.domain.model

enum class UnitSystem {
    METRIC,
    IMPERIAL
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

enum class WeatherHorizonTab {
    PAST_7_DAYS,
    NEXT_7_DAYS,
    COMPARE_15_DAYS
}

enum class PressureTrend {
    RISING,
    FALLING,
    STEADY
}

data class UserPreferences(
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val activeLocationId: Long? = null,
    val autoRefreshOnOpen: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.SYSTEM
)

data class SavedLocation(
    val id: Long = 0L,
    val name: String,
    val adminRegion: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double? = null,
    val timezoneId: String = "UTC",
    val sortOrder: Int = 0,
    val isPrimary: Boolean = false,
    val isGps: Boolean = false
) {
    val subtitle: String
        get() = listOfNotNull(
            adminRegion?.takeIf { it.isNotBlank() && it != name },
            country?.takeIf { it.isNotBlank() }
        ).joinToString(", ")
}

data class GeocodingResult(
    val id: Long,
    val name: String,
    val adminRegion: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
    val elevationMeters: Double?,
    val timezoneId: String?
) {
    val subtitle: String
        get() = listOfNotNull(
            adminRegion?.takeIf { it.isNotBlank() && it != name },
            country?.takeIf { it.isNotBlank() }
        ).joinToString(", ")
}

data class CurrentWeather(
    val timeIso: String,
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val relativeHumidity: Int,
    val isDay: Boolean,
    val precipitationMm: Double,
    val weatherCode: Int,
    val cloudCover: Int,
    val surfacePressureHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double,
    val dewPointC: Double?,
    val uvIndex: Double?,
    val pressureTrend: PressureTrend
)

data class HourlyWeatherPoint(
    val timeIso: String,
    val dateIso: String,
    val hourOfDay: Int,
    val temperatureC: Double,
    val relativeHumidity: Int,
    val dewPointC: Double,
    val apparentTemperatureC: Double,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val surfacePressureHpa: Double,
    val cloudCover: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val uvIndex: Double,
    val isDay: Boolean
)

data class DailyWeatherPoint(
    val dateIso: String,
    val dayOffsetFromToday: Int,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val tempMeanC: Double,
    val apparentTempMaxC: Double,
    val apparentTempMinC: Double,
    val sunriseIso: String?,
    val sunsetIso: String?,
    val sunshineDurationSec: Double,
    val uvIndexMax: Double,
    val precipitationSumMm: Double,
    val precipitationProbMax: Int,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val windDirectionDominantDeg: Int
) {
    val isToday: Boolean get() = dayOffsetFromToday == 0
    val isPast: Boolean get() = dayOffsetFromToday < 0
    val isFuture: Boolean get() = dayOffsetFromToday > 0
}

data class AirQualitySnapshot(
    val europeanAqi: Int?,
    val pm25: Double?,
    val pm10: Double?,
    val uvIndex: Double?,
    val category: String
)

data class HistoricalComparison(
    val past7DayMeanC: Double,
    val next7DayMeanC: Double,
    val todayMeanC: Double,
    val todayVsPast7DeltaC: Double,
    val nextVsPast7DeltaC: Double,
    val past7PrecipTotalMm: Double,
    val next7PrecipTotalMm: Double,
    val past7MaxWindKmh: Double,
    val next7MaxWindKmh: Double,
    val past7SunshineHours: Double,
    val next7SunshineHours: Double,
    val past7MaxTempC: Double,
    val past7MinTempC: Double,
    val next7MaxTempC: Double,
    val next7MinTempC: Double
)

data class WeatherBundle(
    val locationId: Long,
    val timezoneId: String,
    val utcOffsetSeconds: Int,
    val fetchedAtMillis: Long,
    val current: CurrentWeather,
    val hourly: List<HourlyWeatherPoint>,
    val daily: List<DailyWeatherPoint>,
    val airQuality: AirQualitySnapshot?,
    val comparison: HistoricalComparison
) {
    val past7Days: List<DailyWeatherPoint>
        get() = daily.filter { it.dayOffsetFromToday < 0 }.sortedByDescending { it.dayOffsetFromToday }

    val next7Days: List<DailyWeatherPoint>
        get() = daily.filter { it.dayOffsetFromToday >= 0 }.sortedBy { it.dayOffsetFromToday }

    val todayDaily: DailyWeatherPoint?
        get() = daily.firstOrNull { it.isToday }

    fun hourlyForDate(dateIso: String): List<HourlyWeatherPoint> =
        hourly.filter { it.dateIso == dateIso }
}

data class LocationSummary(
    val location: SavedLocation,
    val currentTempC: Double?,
    val weatherCode: Int?,
    val isDay: Boolean,
    val todayHighC: Double?,
    val todayLowC: Double?,
    val timezoneId: String,
    val lastUpdatedMillis: Long?
)
