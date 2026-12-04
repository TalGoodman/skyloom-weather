package com.example.domain.mapper

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FilterDrama
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector

enum class AtmosphereStyle {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    OVERCAST,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM
}

data class WmoWeatherInfo(
    val code: Int,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val atmosphere: AtmosphereStyle
)

object WmoWeatherMapper {

    fun map(code: Int, isDay: Boolean): WmoWeatherInfo {
        return when (code) {
            0 -> WmoWeatherInfo(
                code = code,
                label = if (isDay) "Clear Sky" else "Clear Night",
                shortLabel = "Clear",
                icon = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                atmosphere = if (isDay) AtmosphereStyle.CLEAR_DAY else AtmosphereStyle.CLEAR_NIGHT
            )
            1 -> WmoWeatherInfo(
                code = code,
                label = "Mainly Clear",
                shortLabel = "Mostly Clear",
                icon = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                atmosphere = if (isDay) AtmosphereStyle.CLEAR_DAY else AtmosphereStyle.CLEAR_NIGHT
            )
            2 -> WmoWeatherInfo(
                code = code,
                label = "Partly Cloudy",
                shortLabel = "Partly Cloudy",
                icon = if (isDay) Icons.Rounded.FilterDrama else Icons.Rounded.NightsStay,
                atmosphere = if (isDay) AtmosphereStyle.PARTLY_CLOUDY_DAY else AtmosphereStyle.PARTLY_CLOUDY_NIGHT
            )
            3 -> WmoWeatherInfo(
                code = code,
                label = "Overcast",
                shortLabel = "Overcast",
                icon = Icons.Rounded.WbCloudy,
                atmosphere = AtmosphereStyle.OVERCAST
            )
            45 -> WmoWeatherInfo(
                code = code,
                label = "Fog",
                shortLabel = "Fog",
                icon = Icons.Rounded.Air,
                atmosphere = AtmosphereStyle.FOG
            )
            48 -> WmoWeatherInfo(
                code = code,
                label = "Depositing Rime Fog",
                shortLabel = "Rime Fog",
                icon = Icons.Rounded.Air,
                atmosphere = AtmosphereStyle.FOG
            )
            51 -> WmoWeatherInfo(
                code = code,
                label = "Light Drizzle",
                shortLabel = "Light Drizzle",
                icon = Icons.Rounded.Grain,
                atmosphere = AtmosphereStyle.RAIN
            )
            53 -> WmoWeatherInfo(
                code = code,
                label = "Moderate Drizzle",
                shortLabel = "Drizzle",
                icon = Icons.Rounded.Grain,
                atmosphere = AtmosphereStyle.RAIN
            )
            55 -> WmoWeatherInfo(
                code = code,
                label = "Dense Drizzle",
                shortLabel = "Dense Drizzle",
                icon = Icons.Rounded.WaterDrop,
                atmosphere = AtmosphereStyle.RAIN
            )
            56 -> WmoWeatherInfo(
                code = code,
                label = "Light Freezing Drizzle",
                shortLabel = "Freezing Drizzle",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            57 -> WmoWeatherInfo(
                code = code,
                label = "Dense Freezing Drizzle",
                shortLabel = "Freezing Drizzle",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            61 -> WmoWeatherInfo(
                code = code,
                label = "Slight Rain",
                shortLabel = "Light Rain",
                icon = Icons.Rounded.WaterDrop,
                atmosphere = AtmosphereStyle.RAIN
            )
            63 -> WmoWeatherInfo(
                code = code,
                label = "Moderate Rain",
                shortLabel = "Rain",
                icon = Icons.Rounded.Umbrella,
                atmosphere = AtmosphereStyle.RAIN
            )
            65 -> WmoWeatherInfo(
                code = code,
                label = "Heavy Rain",
                shortLabel = "Heavy Rain",
                icon = Icons.Rounded.Umbrella,
                atmosphere = AtmosphereStyle.RAIN
            )
            66 -> WmoWeatherInfo(
                code = code,
                label = "Light Freezing Rain",
                shortLabel = "Freezing Rain",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            67 -> WmoWeatherInfo(
                code = code,
                label = "Heavy Freezing Rain",
                shortLabel = "Freezing Rain",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            71 -> WmoWeatherInfo(
                code = code,
                label = "Slight Snowfall",
                shortLabel = "Light Snow",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            73 -> WmoWeatherInfo(
                code = code,
                label = "Moderate Snowfall",
                shortLabel = "Snow",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            75 -> WmoWeatherInfo(
                code = code,
                label = "Heavy Snowfall",
                shortLabel = "Heavy Snow",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            77 -> WmoWeatherInfo(
                code = code,
                label = "Snow Grains",
                shortLabel = "Snow Grains",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            80 -> WmoWeatherInfo(
                code = code,
                label = "Slight Rain Showers",
                shortLabel = "Showers",
                icon = Icons.Rounded.WaterDrop,
                atmosphere = AtmosphereStyle.RAIN
            )
            81 -> WmoWeatherInfo(
                code = code,
                label = "Moderate Rain Showers",
                shortLabel = "Showers",
                icon = Icons.Rounded.Umbrella,
                atmosphere = AtmosphereStyle.RAIN
            )
            82 -> WmoWeatherInfo(
                code = code,
                label = "Violent Rain Showers",
                shortLabel = "Heavy Showers",
                icon = Icons.Rounded.Umbrella,
                atmosphere = AtmosphereStyle.RAIN
            )
            85 -> WmoWeatherInfo(
                code = code,
                label = "Slight Snow Showers",
                shortLabel = "Snow Showers",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            86 -> WmoWeatherInfo(
                code = code,
                label = "Heavy Snow Showers",
                shortLabel = "Heavy Snow",
                icon = Icons.Rounded.AcUnit,
                atmosphere = AtmosphereStyle.SNOW
            )
            95 -> WmoWeatherInfo(
                code = code,
                label = "Thunderstorm",
                shortLabel = "Storm",
                icon = Icons.Rounded.Thunderstorm,
                atmosphere = AtmosphereStyle.THUNDERSTORM
            )
            96 -> WmoWeatherInfo(
                code = code,
                label = "Thunderstorm with Slight Hail",
                shortLabel = "Storm & Hail",
                icon = Icons.Rounded.Thunderstorm,
                atmosphere = AtmosphereStyle.THUNDERSTORM
            )
            99 -> WmoWeatherInfo(
                code = code,
                label = "Thunderstorm with Heavy Hail",
                shortLabel = "Severe Storm",
                icon = Icons.Rounded.Thunderstorm,
                atmosphere = AtmosphereStyle.THUNDERSTORM
            )
            else -> when {
                code in 4..49 -> WmoWeatherInfo(
                    code = code,
                    label = "Haze & Mist",
                    shortLabel = "Haze",
                    icon = Icons.Rounded.Cloud,
                    atmosphere = AtmosphereStyle.FOG
                )
                code in 50..69 -> WmoWeatherInfo(
                    code = code,
                    label = "Rain & Drizzle",
                    shortLabel = "Rain",
                    icon = Icons.Rounded.WaterDrop,
                    atmosphere = AtmosphereStyle.RAIN
                )
                code in 70..79 -> WmoWeatherInfo(
                    code = code,
                    label = "Snow",
                    shortLabel = "Snow",
                    icon = Icons.Rounded.AcUnit,
                    atmosphere = AtmosphereStyle.SNOW
                )
                code in 80..89 -> WmoWeatherInfo(
                    code = code,
                    label = "Showers",
                    shortLabel = "Showers",
                    icon = Icons.Rounded.Umbrella,
                    atmosphere = AtmosphereStyle.RAIN
                )
                code in 90..99 -> WmoWeatherInfo(
                    code = code,
                    label = "Thunderstorm",
                    shortLabel = "Storm",
                    icon = Icons.Rounded.Thunderstorm,
                    atmosphere = AtmosphereStyle.THUNDERSTORM
                )
                else -> WmoWeatherInfo(
                    code = code,
                    label = "Cloudy",
                    shortLabel = "Cloudy",
                    icon = Icons.Rounded.Cloud,
                    atmosphere = AtmosphereStyle.OVERCAST
                )
            }
        }
    }

    fun europeanAqiCategory(aqi: Int?): String = when {
        aqi == null -> "Unavailable"
        aqi <= 20 -> "Good"
        aqi <= 40 -> "Fair"
        aqi <= 60 -> "Moderate"
        aqi <= 80 -> "Poor"
        aqi <= 100 -> "Very Poor"
        else -> "Extreme"
    }

    fun uvRiskCategory(uv: Double?): String = when {
        uv == null -> "—"
        uv < 3.0 -> "Low"
        uv < 6.0 -> "Moderate"
        uv < 8.0 -> "High"
        uv < 11.0 -> "Very High"
        else -> "Extreme"
    }

    fun cardinalDirection(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val directions = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW"
        )
        val index = ((normalized + 11.25) / 22.5).toInt() % 16
        return directions[index]
    }
}
