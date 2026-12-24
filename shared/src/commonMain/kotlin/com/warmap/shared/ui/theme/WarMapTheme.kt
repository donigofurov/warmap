package com.warmap.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.warmap.shared.util.currentTime
import com.warmap.shared.util.dayOfYearCompat
import com.warmap.shared.util.todayDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.math.PI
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
    val glassBg: Color,
    val glassBorder: Color,
    val bentoBorder: Color,
    val samYellowBg: Color,
    val samYellowEnd: Color,
    val samYellowBorder: Color,
    val samYellowInk: Color,
    val romanGold: Color,
    val romanClay: Color,
    val romanClayDeep: Color,
    val brandRed: Color = Color(0xFFA8322D),
    val accentSky: Color = Color(0xFF38BDF8),
    val accentGold: Color = Color(0xFFF3C94C),
    val accentGreen: Color = Color(0xFF4E8A47)
)

val DarkWarMapPalette = WarMapPalette(
    isDark = true,
    bg = Color(0xFF12100E),
    paper = Color(0xFF191613),
    surface = Color(0xFF221E1A),
    fg = Color(0xFFF2E9D8),
    muted = Color(0xFF988C7A),
    border = Color(0xFF352E26),
    strongBorder = Color(0xFFF2E9D8),
    ctaBg = Color(0xFFF2E9D8),
    ctaFg = Color(0xFF12100E),
    glassBg = Color(0xDE1C1814),
    glassBorder = Color(0x2EF2E9D8),
    bentoBorder = Color(0x1FF2E9D8),
    samYellowBg = Color(0xFFF0C446),
    samYellowEnd = Color(0xFFB88416),
    samYellowBorder = Color(0xA6FFF5D7),
    samYellowInk = Color(0xFF12100E),
    romanGold = Color(0xFFD4AF37),
    romanClay = Color(0xFFD96B43),
    romanClayDeep = Color(0xFFB84B24)
)

val LightWarMapPalette = WarMapPalette(
    isDark = false,
    bg = Color(0xFFF3EAD3),
    paper = Color(0xFFFAF4E4),
    surface = Color(0xFFEAE0C8),
    fg = Color(0xFF1F1914),
    muted = Color(0xFF706454),
    border = Color(0xFFC8B99B),
    strongBorder = Color(0xFF1F1914),
    ctaBg = Color(0xFF1F1914),
    ctaFg = Color(0xFFFAF4E4),
    glassBg = Color(0xD9FAF4E4),
    glassBorder = Color(0xADFFFFFF),
    bentoBorder = Color(0x1F1F1914),
    samYellowBg = Color(0xFFFCE38A),
    samYellowEnd = Color(0xFFE7B72E),
    samYellowBorder = Color(0x8C1F1914),
    samYellowInk = Color(0xFF1F1914),
    romanGold = Color(0xFFC48A28),
    romanClay = Color(0xFFC85A32),
    romanClayDeep = Color(0xFFA84220)
)

val LocalWarMapPalette = staticCompositionLocalOf { DarkWarMapPalette }

data class SolarWindow(
    val sunriseMinutes: Int,
    val sunsetMinutes: Int
) {
    fun formatSunrise(): String = formatMinutes(sunriseMinutes)
    fun formatSunset(): String = formatMinutes(sunsetMinutes)

    fun isDarkAt(time: LocalTime = currentTime()): Boolean {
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

        fun forDate(date: LocalDate = todayDate(), latitudeDeg: Double = 41.3): SolarWindow {
            val doy = date.dayOfYearCompat()
            val rad = PI / 180.0
            val lat = latitudeDeg * rad
            val decl = -23.44 * rad * cos((2.0 * PI / 365.0) * (doy + 10))
            val cosH = (sin(-0.833 * rad) - sin(lat) * sin(decl)) / (cos(lat) * cos(decl))
            val clamped = cosH.coerceIn(-1.0, 1.0)
            val halfDayMin = ((acos(clamped) / rad) / 15.0) * 60.0
            val b = (2.0 * PI / 365.0) * (doy - 81)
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
