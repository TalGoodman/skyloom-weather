package com.example.data.mapper

import com.example.data.remote.AirQualityResponseDto
import com.example.data.remote.ForecastResponseDto
import com.example.data.remote.GeocodingResultDto
import com.example.domain.mapper.WmoWeatherMapper
import com.example.domain.model.AirQualitySnapshot
import com.example.domain.model.CurrentWeather
import com.example.domain.model.DailyWeatherPoint
import com.example.domain.model.GeocodingResult
import com.example.domain.model.HourlyWeatherPoint
import com.example.domain.model.WeatherBundle
import com.example.domain.util.HistoricalComparisonCalculator
import com.example.domain.util.UnitConverter
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object OpenMeteoDomainMapper {

    fun mapToWeatherBundle(
        locationId: Long,
        fetchedAtMillis: Long,
        forecast: ForecastResponseDto,
        airQuality: AirQualityResponseDto?
    ): WeatherBundle {
        val timezoneId = forecast.timezone.ifBlank { "UTC" }
        val zoneId = UnitConverter.safeZoneId(timezoneId)

        val hourlyDto = forecast.hourly
        val hourlyTimes = hourlyDto?.time.orEmpty()
        val hourlyPoints = hourlyTimes.indices.map { i ->
            val timeIso = hourlyTimes[i]
            val dateIso = timeIso.substringBefore("T")
            val hour = timeIso.substringAfter("T", "00:00").take(2).toIntOrNull() ?: 0
            val isDayInt = hourlyDto?.isDay?.getOrNull(i)
            val isDay = if (isDayInt != null) isDayInt == 1 else (hour in 6..19)

            HourlyWeatherPoint(
                timeIso = timeIso,
                dateIso = dateIso,
                hourOfDay = hour,
                temperatureC = hourlyDto?.temperature2m?.getOrNull(i) ?: 0.0,
                relativeHumidity = hourlyDto?.relativeHumidity2m?.getOrNull(i) ?: 0,
                dewPointC = hourlyDto?.dewPoint2m?.getOrNull(i) ?: 0.0,
                apparentTemperatureC = hourlyDto?.apparentTemperature?.getOrNull(i)
                    ?: (hourlyDto?.temperature2m?.getOrNull(i) ?: 0.0),
                precipitationProbability = hourlyDto?.precipitationProbability?.getOrNull(i) ?: 0,
                precipitationMm = hourlyDto?.precipitation?.getOrNull(i) ?: 0.0,
                weatherCode = hourlyDto?.weatherCode?.getOrNull(i) ?: 0,
                surfacePressureHpa = hourlyDto?.surfacePressure?.getOrNull(i) ?: 1013.0,
                cloudCover = hourlyDto?.cloudCover?.getOrNull(i) ?: 0,
                windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(i) ?: 0.0,
                windDirectionDeg = hourlyDto?.windDirection10m?.getOrNull(i) ?: 0,
                uvIndex = hourlyDto?.uvIndex?.getOrNull(i) ?: 0.0,
                isDay = isDay
            )
        }

        val currentDto = forecast.current
        val currentTimeIso = currentDto?.time.orEmpty()
        val todayLocalDate = runCatching {
            val datePart = currentTimeIso.substringBefore("T")
            if (datePart.length == 10) LocalDate.parse(datePart) else LocalDate.now(zoneId)
        }.getOrElse { LocalDate.now(zoneId) }

        val dailyDto = forecast.daily
        val dailyDates = dailyDto?.time.orEmpty()
        val dailyPoints = dailyDates.indices.map { i ->
            val dateIso = dailyDates[i]
            val offset = runCatching {
                ChronoUnit.DAYS.between(todayLocalDate, LocalDate.parse(dateIso)).toInt()
            }.getOrDefault(i - 7)

            val maxC = dailyDto?.temperature2mMax?.getOrNull(i) ?: 0.0
            val minC = dailyDto?.temperature2mMin?.getOrNull(i) ?: maxC
            val meanC = dailyDto?.temperature2mMean?.getOrNull(i) ?: ((maxC + minC) / 2.0)

            DailyWeatherPoint(
                dateIso = dateIso,
                dayOffsetFromToday = offset,
                weatherCode = dailyDto?.weatherCode?.getOrNull(i) ?: 0,
                tempMaxC = maxC,
                tempMinC = minC,
                tempMeanC = meanC,
                apparentTempMaxC = dailyDto?.apparentTemperatureMax?.getOrNull(i) ?: maxC,
                apparentTempMinC = dailyDto?.apparentTemperatureMin?.getOrNull(i) ?: minC,
                sunriseIso = dailyDto?.sunrise?.getOrNull(i),
                sunsetIso = dailyDto?.sunset?.getOrNull(i),
                sunshineDurationSec = dailyDto?.sunshineDuration?.getOrNull(i) ?: 0.0,
                uvIndexMax = dailyDto?.uvIndexMax?.getOrNull(i) ?: 0.0,
                precipitationSumMm = dailyDto?.precipitationSum?.getOrNull(i) ?: 0.0,
                precipitationProbMax = dailyDto?.precipitationProbabilityMax?.getOrNull(i) ?: 0,
                windSpeedMaxKmh = dailyDto?.windSpeed10mMax?.getOrNull(i) ?: 0.0,
                windGustsMaxKmh = dailyDto?.windGusts10mMax?.getOrNull(i) ?: 0.0,
                windDirectionDominantDeg = dailyDto?.windDirection10mDominant?.getOrNull(i) ?: 0
            )
        }

        val matchingHour = hourlyPoints.lastOrNull { it.timeIso <= currentTimeIso }
            ?: hourlyPoints.firstOrNull()

        val pressureTrend = HistoricalComparisonCalculator.computePressureTrend(
            hourly = hourlyPoints,
            currentTimeIso = currentTimeIso
        )

        val aqiCurrent = airQuality?.current
        val aqiSnapshot = aqiCurrent?.let {
            if (it.europeanAqi == null && it.pm25 == null && it.pm10 == null) null
            else AirQualitySnapshot(
                europeanAqi = it.europeanAqi,
                pm25 = it.pm25,
                pm10 = it.pm10,
                uvIndex = it.uvIndex,
                category = WmoWeatherMapper.europeanAqiCategory(it.europeanAqi)
            )
        }

        val currentWeather = CurrentWeather(
            timeIso = currentTimeIso,
            temperatureC = currentDto?.temperature2m ?: matchingHour?.temperatureC ?: 0.0,
            apparentTemperatureC = currentDto?.apparentTemperature
                ?: matchingHour?.apparentTemperatureC
                ?: currentDto?.temperature2m
                ?: 0.0,
            relativeHumidity = currentDto?.relativeHumidity2m ?: matchingHour?.relativeHumidity ?: 0,
            isDay = (currentDto?.isDay ?: 1) == 1,
            precipitationMm = currentDto?.precipitation ?: 0.0,
            weatherCode = currentDto?.weatherCode ?: matchingHour?.weatherCode ?: 0,
            cloudCover = currentDto?.cloudCover ?: matchingHour?.cloudCover ?: 0,
            surfacePressureHpa = currentDto?.surfacePressure
                ?: matchingHour?.surfacePressureHpa
                ?: 1013.0,
            windSpeedKmh = currentDto?.windSpeed10m ?: matchingHour?.windSpeedKmh ?: 0.0,
            windDirectionDeg = currentDto?.windDirection10m ?: matchingHour?.windDirectionDeg ?: 0,
            windGustsKmh = currentDto?.windGusts10m ?: currentDto?.windSpeed10m ?: 0.0,
            dewPointC = matchingHour?.dewPointC,
            uvIndex = aqiSnapshot?.uvIndex ?: matchingHour?.uvIndex,
            pressureTrend = pressureTrend
        )

        val comparison = HistoricalComparisonCalculator.calculate(dailyPoints)

        return WeatherBundle(
            locationId = locationId,
            timezoneId = timezoneId,
            utcOffsetSeconds = forecast.utcOffsetSeconds,
            fetchedAtMillis = fetchedAtMillis,
            current = currentWeather,
            hourly = hourlyPoints,
            daily = dailyPoints,
            airQuality = aqiSnapshot,
            comparison = comparison
        )
    }

    fun mapGeocodingResult(dto: GeocodingResultDto): GeocodingResult = GeocodingResult(
        id = dto.id,
        name = dto.name,
        adminRegion = dto.admin1,
        country = dto.country,
        countryCode = dto.countryCode,
        latitude = dto.latitude,
        longitude = dto.longitude,
        elevationMeters = dto.elevation,
        timezoneId = dto.timezone
    )
}
