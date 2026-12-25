package dev.joshi.pixelcam.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.time.Duration.Companion.minutes

enum class ThemeMode {
    LIGHT,
    DARK,
    SUN
}

@Immutable
data class PixelCamSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val greenTint: Int = 10, // 0..10
    val contrast: Int = 10   // 0..10
)

@Immutable
data class PixelPalette(
    val bg: Color,
    val bgDark: Color,
    val viewfinderBg: Color,
    val gridLine: Color,
    val fg: Color,
    val fgBright: Color,
    val fgDim: Color,
    val onFg: Color,
    val scanline: Color,
    val isLight: Boolean
)

// Default dark phosphor palette constants (exact design values)
val MatrixGreen = Color(0xFF93AD5E)
val MatrixGreenDim = Color(0xFF7D9452)
val MatrixGreenBright = Color(0xFFB6E869)
val MatrixBg = Color(0xFF161C10)
val MatrixBgDark = Color(0xFF1D2115)
val MatrixBoxBg = Color(0x40162A14)
val MatrixGridLine = Color(0xFF38442A)

val PixelMonospaceFont = FontFamily.Monospace

val PixelTextStyle = TextStyle(
    fontFamily = PixelMonospaceFont,
    fontWeight = FontWeight.Bold,
    color = MatrixGreen,
    fontSize = 13.sp,
    letterSpacing = 1.sp
)

/**
 * Resolves whether light mode should be active given the current hour (0..23).
 * Daytime (follow-the-sun): 06:00 through 17:59 -> LIGHT; 18:00 through 05:59 -> DARK.
 */
fun isDaytimeForSun(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
    return hourOfDay in 6..17
}

fun resolveIsLight(themeMode: ThemeMode, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Boolean {
    return when (themeMode) {
        ThemeMode.LIGHT -> true
        ThemeMode.DARK -> false
        ThemeMode.SUN -> isDaytimeForSun(hourOfDay)
    }
}

fun computePixelPalette(
    settings: PixelCamSettings,
    hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
): PixelPalette {
    val isLight = resolveIsLight(settings.themeMode, hourOfDay)
    val tintFrac = (settings.greenTint.coerceIn(0, 10)) / 10f
    val contrastFrac = (settings.contrast.coerceIn(0, 10)) / 10f

    // Blend between neutral monochrome LCD and classic GameBoy/Matrix olive-green
    val rawBg: Color
    val rawBgDark: Color
    val rawViewfinderBg: Color
    val rawGridLine: Color
    val rawFg: Color
    val rawFgDim: Color
    val rawFgBright: Color

    if (isLight) {
        val neutralBg = Color(0xFFB7B9B1)
        val greenBg = Color(0xFF91AA59)       // Retro GameBoy LCD light olive
        val neutralBgDark = Color(0xFFA8AAA2)
        val greenBgDark = Color(0xFF869E50)
        val neutralViewfinderBg = Color(0xFFACADAA)
        val greenViewfinderBg = Color(0xFF87A050)
        val neutralGrid = Color(0xFF6B6D67)
        val greenGrid = Color(0xFF536630)
        val neutralFg = Color(0xFF1A1A1A)
        val greenFg = Color(0xFF1A2210)       // Deep olive-black ink
        val neutralFgDim = Color(0xFF555555)
        val greenFgDim = Color(0xFF465529)
        val neutralFgBright = Color(0xFF000000)
        val greenFgBright = Color(0xFF0D1406)

        rawBg = lerp(neutralBg, greenBg, tintFrac)
        rawBgDark = lerp(neutralBgDark, greenBgDark, tintFrac)
        rawViewfinderBg = lerp(neutralViewfinderBg, greenViewfinderBg, tintFrac)
        rawGridLine = lerp(neutralGrid, greenGrid, tintFrac)
        rawFg = lerp(neutralFg, greenFg, tintFrac)
        rawFgDim = lerp(neutralFgDim, greenFgDim, tintFrac)
        rawFgBright = lerp(neutralFgBright, greenFgBright, tintFrac)
    } else {
        val neutralBg = Color(0xFF161616)
        val greenBg = Color(0xFF161C10)       // Exact design background
        val neutralBgDark = Color(0xFF1C1C1C)
        val greenBgDark = Color(0xFF161C10)   // Keep buttons flush with screen bg at 10/10
        val neutralViewfinderBg = Color(0xFF1F1F1F)
        val greenViewfinderBg = Color(0xFF1D2115) // Exact design viewfinder bg
        val neutralGrid = Color(0xFF3A3A3A)
        val greenGrid = Color(0xFF38442A)   // Exact design grid lines
        val neutralFg = Color(0xFFA8A8A8)
        val greenFg = Color(0xFF93AD5E)       // Exact design main green
        val neutralFgDim = Color(0xFF828282)
        val greenFgDim = Color(0xFF7D9452)    // Exact design disabled/secondary
        val neutralFgBright = Color(0xFFE0E0E0)
        val greenFgBright = Color(0xFFB8DA6E)

        rawBg = lerp(neutralBg, greenBg, tintFrac)
        rawBgDark = lerp(neutralBgDark, greenBgDark, tintFrac)
        rawViewfinderBg = lerp(neutralViewfinderBg, greenViewfinderBg, tintFrac)
        rawGridLine = lerp(neutralGrid, greenGrid, tintFrac)
        rawFg = lerp(neutralFg, greenFg, tintFrac)
        rawFgDim = lerp(neutralFgDim, greenFgDim, tintFrac)
        rawFgBright = lerp(neutralFgBright, greenFgBright, tintFrac)
    }

    // Apply contrast: lower contrast pulls bg & fg closer to their midpoint while preserving readability
    val midPoint = lerp(rawBg, rawFg, 0.5f)
    val effectiveContrast = 0.45f + (contrastFrac * 0.55f) // 0.45..1.0 range keeps UI legible at 0/10
    val bg = lerp(midPoint, rawBg, effectiveContrast)
    val bgDark = lerp(midPoint, rawBgDark, effectiveContrast)
    val viewfinderBg = lerp(midPoint, rawViewfinderBg, effectiveContrast)
    val gridLine = lerp(midPoint, rawGridLine, effectiveContrast)
    val fg = lerp(midPoint, rawFg, effectiveContrast)
    val fgBright = lerp(midPoint, rawFgBright, effectiveContrast)
    val fgDim = lerp(midPoint, rawFgDim, effectiveContrast)
    val onFg = bg
    val scanline = if (isLight) {
        fg.copy(alpha = 0.06f + contrastFrac * 0.04f)
    } else {
        Color.Black.copy(alpha = 0.10f + contrastFrac * 0.08f)
    }

    return PixelPalette(
        bg = bg,
        bgDark = bgDark,
        viewfinderBg = viewfinderBg,
        gridLine = gridLine,
        fg = fg,
        fgBright = fgBright,
        fgDim = fgDim,
        onFg = onFg,
        scanline = scanline,
        isLight = isLight
    )
}

private const val PREFS_NAME = "pixelcam_settings"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_GREEN_TINT = "green_tint"
private const val KEY_CONTRAST = "contrast"

object PixelSettingsStore {
    fun load(context: Context): PixelCamSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.DARK
        val greenTint = prefs.getInt(KEY_GREEN_TINT, 10).coerceIn(0, 10)
        val contrast = prefs.getInt(KEY_CONTRAST, 10).coerceIn(0, 10)
        return PixelCamSettings(
            themeMode = mode,
            greenTint = greenTint,
            contrast = contrast
        )
    }

    fun save(context: Context, settings: PixelCamSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putInt(KEY_GREEN_TINT, settings.greenTint.coerceIn(0, 10))
            putInt(KEY_CONTRAST, settings.contrast.coerceIn(0, 10))
        }
    }
}

val LocalPixelPalette = staticCompositionLocalOf {
    computePixelPalette(PixelCamSettings())
}

@Composable
fun PixelCamTheme(
    settings: PixelCamSettings = PixelCamSettings(),
    content: @Composable () -> Unit
) {
    // Re-evaluate local hour every 60s when in SUN mode so transitions happen automatically
    var currentHour by remember {
        mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    LaunchedEffect(settings.themeMode) {
        if (settings.themeMode == ThemeMode.SUN) {
            while (true) {
                currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                delay(1.minutes)
            }
        }
    }

    val palette = remember(settings, currentHour) {
        computePixelPalette(settings, currentHour)
    }

    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.fg,
            onPrimary = palette.onFg,
            background = palette.bg,
            onBackground = palette.fg,
            surface = palette.bgDark,
            onSurface = palette.fg
        )
    } else {
        darkColorScheme(
            primary = palette.fg,
            onPrimary = palette.onFg,
            background = palette.bg,
            onBackground = palette.fg,
            surface = palette.bgDark,
            onSurface = palette.fg
        )
    }

    CompositionLocalProvider(LocalPixelPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
