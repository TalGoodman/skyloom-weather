package com.example.domain.util

import com.example.domain.model.UnitSystem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object UnitConverter {

    fun convertTemp(celsius: Double, unit: UnitSystem): Double = when (unit) {
        UnitSystem.METRIC -> celsius
        UnitSystem.IMPERIAL -> celsius * 9.0 / 5.0 + 32.0
    }

    fun convertTempDelta(deltaCelsius: Double, unit: UnitSystem): Double = when (unit) {
        UnitSystem.METRIC -> deltaCelsius
        UnitSystem.IMPERIAL -> deltaCelsius * 9.0 / 5.0
    }

    fun formatTemp(celsius: Double, unit: UnitSystem, includeSymbol: Boolean = true): String {
        val value = convertTemp(celsius, unit).roundToInt()
        return if (includeSymbol) {
            val suffix = if (unit == UnitSystem.METRIC) "°C" else "°F"
            "$value$suffix"
        } else {
            "$value°"
        }
    }

    fun formatTempShort(celsius: Double, unit: UnitSystem): String {
        val value = convertTemp(celsius, unit).roundToInt()
        return "$value°"
    }

    fun formatTempDelta(deltaCelsius: Double, unit: UnitSystem): String {
        val converted = convertTempDelta(deltaCelsius, unit)
        val sign = if (converted >= 0.05) "+" else if (converted <= -0.05) "-" else ""
        val suffix = if (unit == UnitSystem.METRIC) "°C" else "°F"
        return String.format(Locale.US, "%s%.1f%s", sign, abs(converted), suffix)
    }

    fun convertWindSpeed(kmh: Double, unit: UnitSystem): Double = when (unit) {
        UnitSystem.METRIC -> kmh
        UnitSystem.IMPERIAL -> kmh * 0.621371
    }

    fun windUnitLabel(unit: UnitSystem): String = when (unit) {
        UnitSystem.METRIC -> "km/h"
        UnitSystem.IMPERIAL -> "mph"
    }

    fun formatWindSpeed(kmh: Double, unit: UnitSystem): String {
        val speed = convertWindSpeed(kmh, unit).roundToInt()
        return "$speed ${windUnitLabel(unit)}"
    }

    fun convertPrecip(mm: Double, unit: UnitSystem): Double = when (unit) {
        UnitSystem.METRIC -> mm
        UnitSystem.IMPERIAL -> mm / 25.4
    }

    fun precipUnitLabel(unit: UnitSystem): String = when (unit) {
        UnitSystem.METRIC -> "mm"
        UnitSystem.IMPERIAL -> "in"
    }

    fun formatPrecip(mm: Double, unit: UnitSystem): String {
        val value = convertPrecip(mm, unit)
        return when (unit) {
            UnitSystem.METRIC -> if (value < 0.05) "0 mm" else String.format(Locale.US, "%.1f mm", value)
            UnitSystem.IMPERIAL -> if (value < 0.005) "0 in" else String.format(Locale.US, "%.2f in", value)
        }
    }

    fun convertPressure(hpa: Double, unit: UnitSystem): Double = when (unit) {
        UnitSystem.METRIC -> hpa
        UnitSystem.IMPERIAL -> hpa * 0.02953
    }

    fun formatPressure(hpa: Double, unit: UnitSystem): String = when (unit) {
        UnitSystem.METRIC -> "${hpa.roundToInt()} hPa"
        UnitSystem.IMPERIAL -> String.format(Locale.US, "%.2f inHg", convertPressure(hpa, unit))
    }

    fun formatSunshineHours(seconds: Double): String {
        val hours = (seconds / 3600.0).coerceAtLeast(0.0)
        return String.format(Locale.US, "%.1f h", hours)
    }

    fun safeZoneId(timezoneId: String?): ZoneId {
        if (timezoneId.isNullOrBlank()) return ZoneId.systemDefault()
        return runCatching { ZoneId.of(timezoneId) }.getOrElse { ZoneId.systemDefault() }
    }

    fun formatCurrentCityClock(timezoneId: String, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = safeZoneId(timezoneId)
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        return zdt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
    }

    fun formatUpdatedTimestamp(fetchedAtMillis: Long, timezoneId: String): String {
        val zone = safeZoneId(timezoneId)
        val zdt = Instant.ofEpochMilli(fetchedAtMillis).atZone(zone)
        return zdt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
    }

    fun formatIsoClockTime(isoDateTime: String?): String {
        if (isoDateTime.isNullOrBlank()) return "—"
        return runCatching {
            val ldt = LocalDateTime.parse(isoDateTime)
            ldt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        }.getOrElse {
            isoDateTime.substringAfter("T", "—").take(5)
        }
    }

    fun formatHourShort(hourOfDay: Int): String = String.format(Locale.US, "%02d:00", hourOfDay)

    fun formatDayTitle(dateIso: String, offsetFromToday: Int): String {
        return when (offsetFromToday) {
            0 -> "Today"
            -1 -> "Yesterday"
            1 -> "Tomorrow"
            else -> runCatching {
                LocalDate.parse(dateIso).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
            }.getOrDefault(dateIso)
        }
    }

    fun formatShortDate(dateIso: String): String {
        return runCatching {
            LocalDate.parse(dateIso).format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
        }.getOrDefault(dateIso)
    }

    fun formatShortWeekday(dateIso: String): String {
        return runCatching {
            LocalDate.parse(dateIso).format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
        }.getOrDefault(dateIso.takeLast(2))
    }

    fun computeDaylightProgress(
        sunriseIso: String?,
        sunsetIso: String?,
        timezoneId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Float {
        if (sunriseIso.isNullOrBlank() || sunsetIso.isNullOrBlank()) return 0.5f
        return runCatching {
            val zone = safeZoneId(timezoneId)
            val sunrise = LocalDateTime.parse(sunriseIso).atZone(zone).toEpochSecond()
            val sunset = LocalDateTime.parse(sunsetIso).atZone(zone).toEpochSecond()
            val nowSec = Instant.ofEpochMilli(nowMillis).atZone(zone).toEpochSecond()
            val span = (sunset - sunrise).coerceAtLeast(1L)
            ((nowSec - sunrise).toDouble() / span.toDouble()).toFloat().coerceIn(0f, 1f)
        }.getOrDefault(0.5f)
    }

    fun computeDaylightDurationLabel(sunriseIso: String?, sunsetIso: String?): String {
        if (sunriseIso.isNullOrBlank() || sunsetIso.isNullOrBlank()) return "—"
        return runCatching {
            val sunrise = LocalDateTime.parse(sunriseIso)
            val sunset = LocalDateTime.parse(sunsetIso)
            val totalMinutes = java.time.Duration.between(sunrise, sunset).toMinutes().coerceAtLeast(0L)
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            "${h}h ${m}m"
        }.getOrDefault("—")
    }
}
