package com.warmap.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AppearanceMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class WarMapPalette(
    val isDark: Boolean,
    val bg: Color,
    val paper: Color,
    val surface: Color,
    val fg: Color,
    val muted: Color,
    val border: Color,
    val strongBorder: Color,
    val ctaBg: Color,
    val ctaFg: Color,
    val samYellowBg: Color,
    val samYellowBorder: Color,
    val samYellowInk: Color,
    val brandRed: Color = Color(0xFFEF4444),
    val accentSky: Color = Color(0xFF38BDF8),
    val accentGold: Color = Color(0xFFFACC15),
    val accentGreen: Color = Color(0xFF22C55E)
)

val DarkWarMapPalette = WarMapPalette(
    isDark = true,
    bg = Color(0xFF111115),
    paper = Color(0xFF16161C),
    surface = Color(0xFF1D1D25),
    fg = Color(0xFFF5F5F7),
    muted = Color(0xFF80808C),
    border = Color(0xFF282833),
    strongBorder = Color(0xFFF5F5F7),
    ctaBg = Color(0xFFFFFFFF),
    ctaFg = Color(0xFF111115),
    samYellowBg = Color(0xFFFACC15),
    samYellowBorder = Color(0xFFFEF08A),
    samYellowInk = Color(0xFF111115)
)

val LightWarMapPalette = WarMapPalette(
    isDark = false,
    bg = Color(0xFFFFFFFF),
    paper = Color(0xFFFAF9F5),
    surface = Color(0xFFF4F4F7),
    fg = Color(0xFF121215),
    muted = Color(0xFF82828C),
    border = Color(0xFFE4E4EC),
    strongBorder = Color(0xFF141416),
    ctaBg = Color(0xFF141416),
    ctaFg = Color(0xFFFFFFFF),
    samYellowBg = Color(0xFFFEF08A),
    samYellowBorder = Color(0xFFCA8A04),
    samYellowInk = Color(0xFF111115)
)

val LocalWarMapPalette = staticCompositionLocalOf { DarkWarMapPalette }

data class SolarWindow(
    val sunriseMinutes: Int,
    val sunsetMinutes: Int
) {
    fun formatSunrise(): String = formatMinutes(sunriseMinutes)
    fun formatSunset(): String = formatMinutes(sunsetMinutes)

    fun isDarkAt(time: LocalTime = LocalTime.now()): Boolean {
        val cur = time.hour * 60 + time.minute
        return cur < sunriseMinutes || cur >= sunsetMinutes
    }

    companion object {
        private fun formatMinutes(totalMin: Int): String {
            val m = ((totalMin % 1440) + 1440) % 1440
            val hh = (m / 60).toString().padStart(2, '0')
            val mm = (m % 60).toString().padStart(2, '0')
            return "$hh:$mm"
        }

        /**
         * Seasonal NOAA Astronomical Sunrise & Sunset Calculator (Light at Sunrise -> Dark at Sunset).
         */
        fun forDate(date: LocalDate = LocalDate.now(), latitudeDeg: Double = 41.3): SolarWindow {
            val doy = date.dayOfYear
            val rad = Math.PI / 180.0
            val lat = latitudeDeg * rad
            val decl = -23.44 * rad * cos((2.0 * Math.PI / 365.0) * (doy + 10))
            val cosH = (sin(-0.833 * rad) - sin(lat) * sin(decl)) / (cos(lat) * cos(decl))
            val clamped = cosH.coerceIn(-1.0, 1.0)
            val halfDayMin = ((acos(clamped) / rad) / 15.0) * 60.0
            val b = (2.0 * Math.PI / 365.0) * (doy - 81)
            val eotMin = 9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)
            val solarNoonMin = 12 * 60 + 23 - eotMin
            return SolarWindow(
                sunriseMinutes = (solarNoonMin - halfDayMin).roundToInt(),
                sunsetMinutes = (solarNoonMin + halfDayMin).roundToInt()
            )
        }
    }
}

@Composable
fun WarMapTheme(
    mode: AppearanceMode,
    solarWindow: SolarWindow = SolarWindow.forDate(),
    content: @Composable () -> Unit
) {
    val useDark = when (mode) {
        AppearanceMode.AUTO -> solarWindow.isDarkAt()
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
    }
    val palette = if (useDark) DarkWarMapPalette else LightWarMapPalette
    val m3Scheme = if (useDark) {
        darkColorScheme(
            background = palette.bg,
            surface = palette.surface,
            primary = palette.ctaBg,
            onPrimary = palette.ctaFg,
            onBackground = palette.fg,
            onSurface = palette.fg
        )
    } else {
        lightColorScheme(
            background = palette.bg,
            surface = palette.surface,
            primary = palette.ctaBg,
            onPrimary = palette.ctaFg,
            onBackground = palette.fg,
            onSurface = palette.fg
        )
    }

    CompositionLocalProvider(LocalWarMapPalette provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
