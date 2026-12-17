package dev.joshi.pixelcam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val MatrixGreen = Color(0xFF9EC85C)
val MatrixGreenDim = Color(0xFF4A6828)
val MatrixGreenBright = Color(0xFFB6E869)
val MatrixBg = Color(0xFF0E170D)
val MatrixBgDark = Color(0xFF080F08)
val MatrixBoxBg = Color(0x40162A14)
val MatrixGridLine = Color(0x669EC85C)

val PixelMonospaceFont = FontFamily.Monospace

val PixelTextStyle = TextStyle(
    fontFamily = PixelMonospaceFont,
    fontWeight = FontWeight.Bold,
    color = MatrixGreen,
    fontSize = 13.sp,
    letterSpacing = 1.sp
)

private val DarkColorScheme = darkColorScheme(
    primary = MatrixGreen,
    onPrimary = MatrixBg,
    background = MatrixBg,
    onBackground = MatrixGreen,
    surface = MatrixBgDark,
    onSurface = MatrixGreen
)

@Composable
fun PixelCamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
