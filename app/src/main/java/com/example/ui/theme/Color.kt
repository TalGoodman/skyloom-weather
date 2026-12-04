package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.mapper.AtmosphereStyle

// Light Observatory Palette
val CobaltPrimaryLight = Color(0xFF13559E)
val OnCobaltPrimaryLight = Color(0xFFFFFFFF)
val CobaltContainerLight = Color(0xFFD6E6FF)
val OnCobaltContainerLight = Color(0xFF001B3E)

val SlateSecondaryLight = Color(0xFF4A6078)
val OnSlateSecondaryLight = Color(0xFFFFFFFF)
val SlateContainerLight = Color(0xFFD8E4F2)
val OnSlateContainerLight = Color(0xFF0E2338)

val AmberTertiaryLight = Color(0xFFB36200)
val OnAmberTertiaryLight = Color(0xFFFFFFFF)
val AmberContainerLight = Color(0xFFFFE0BA)
val OnAmberContainerLight = Color(0xFF381C00)

val SkyBackgroundLight = Color(0xFFF3F6FB)
val OnSkyBackgroundLight = Color(0xFF111B27)
val SkySurfaceLight = Color(0xFFF8FAFE)
val SkySurfaceVariantLight = Color(0xFFE3EBF5)
val OnSkySurfaceVariantLight = Color(0xFF435366)
val SkyOutlineLight = Color(0xFFBAC7D8)
val SkyOutlineVariantLight = Color(0xFFD7E1EE)

// Dark Observatory Palette
val CobaltPrimaryDark = Color(0xFF8CC4FF)
val OnCobaltPrimaryDark = Color(0xFF002F65)
val CobaltContainerDark = Color(0xFF0E3F79)
val OnCobaltContainerDark = Color(0xFFD6E6FF)

val SlateSecondaryDark = Color(0xFFB1C8E0)
val OnSlateSecondaryDark = Color(0xFF1B3249)
val SlateContainerDark = Color(0xFF283D54)
val OnSlateContainerDark = Color(0xFFD8E4F2)

val AmberTertiaryDark = Color(0xFFFFB961)
val OnAmberTertiaryDark = Color(0xFF4D2700)
val AmberContainerDark = Color(0xFF6E3B00)
val OnAmberContainerDark = Color(0xFFFFE0BA)

val SkyBackgroundDark = Color(0xFF0A121D)
val OnSkyBackgroundDark = Color(0xFFE5EEF8)
val SkySurfaceDark = Color(0xFF101B2A)
val SkySurfaceVariantDark = Color(0xFF1A293D)
val OnSkySurfaceVariantDark = Color(0xFF9FB4CC)
val SkyOutlineDark = Color(0xFF3A4E66)
val SkyOutlineVariantDark = Color(0xFF23344A)

// Semantic Telemetry & Chart Colors
object TelemetryColors {
    val HistorySlateLight = Color(0xFF647A94)
    val HistorySlateDark = Color(0xFF839AB5)
    val HistoryBandLight = Color(0xFF7B93B0)
    val HistoryBandDark = Color(0xFF69819E)

    val ForecastWarmLight = Color(0xFFE07A22)
    val ForecastWarmDark = Color(0xFFFFA94D)
    val ForecastCoolLight = Color(0xFF1B74D8)
    val ForecastCoolDark = Color(0xFF63B3FF)

    val PrecipPastLight = Color(0xFF5D7899)
    val PrecipPastDark = Color(0xFF7594B8)
    val PrecipForecastLight = Color(0xFF0284C7)
    val PrecipForecastDark = Color(0xFF38BDF8)

    val SunGold = Color(0xFFFFB300)
    val SunGlow = Color(0xFFFFD54F)
    val WarmDelta = Color(0xFFEA580C)
    val CoolDelta = Color(0xFF0284C7)

    val AqiGood = Color(0xFF16A34A)
    val AqiFair = Color(0xFF65A30D)
    val AqiModerate = Color(0xFFD97706)
    val AqiPoor = Color(0xFFEA580C)
    val AqiVeryPoor = Color(0xFFDC2626)
}

data class AtmospherePalette(
    val gradientColors: List<Color>,
    val accentGlow: Color,
    val contentColor: Color,
    val secondaryContentColor: Color
)

object WeatherAtmospherePalettes {
    fun forStyle(style: AtmosphereStyle): AtmospherePalette = when (style) {
        AtmosphereStyle.CLEAR_DAY -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF0C3B7A), Color(0xFF1760B0), Color(0xFF2B82C9)),
            accentGlow = Color(0xFFFFCF6E),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFE3F0FF)
        )
        AtmosphereStyle.CLEAR_NIGHT -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF071126), Color(0xFF102247), Color(0xFF1B3364)),
            accentGlow = Color(0xFF9AC5FF),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFD2E2FA)
        )
        AtmosphereStyle.PARTLY_CLOUDY_DAY -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF1A4B7C), Color(0xFF2D6B9E), Color(0xFF4785B4)),
            accentGlow = Color(0xFFFFDF91),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFE5F1FA)
        )
        AtmosphereStyle.PARTLY_CLOUDY_NIGHT -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF0D1B31), Color(0xFF192E4C), Color(0xFF254166)),
            accentGlow = Color(0xFFA7C7E7),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFD5E3F2)
        )
        AtmosphereStyle.OVERCAST -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF263547), Color(0xFF374B61), Color(0xFF4B617A)),
            accentGlow = Color(0xFFC5D6E8),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFDEE8F2)
        )
        AtmosphereStyle.FOG -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF2D3E4D), Color(0xFF435769), Color(0xFF5A6F82)),
            accentGlow = Color(0xFFD6E2EC),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFE4ECF2)
        )
        AtmosphereStyle.RAIN -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF0E2942), Color(0xFF174061), Color(0xFF21587D)),
            accentGlow = Color(0xFF67D1FA),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFD6EEFA)
        )
        AtmosphereStyle.SNOW -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF1E3E5C), Color(0xFF2E587D), Color(0xFF45749C)),
            accentGlow = Color(0xFFE2F4FF),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFE8F4FC)
        )
        AtmosphereStyle.THUNDERSTORM -> AtmospherePalette(
            gradientColors = listOf(Color(0xFF14182D), Color(0xFF242447), Color(0xFF38305E)),
            accentGlow = Color(0xFFFFCA58),
            contentColor = Color(0xFFFFFFFF),
            secondaryContentColor = Color(0xFFE2DCF5)
        )
    }
}
