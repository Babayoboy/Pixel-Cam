package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette

@Composable
fun CrtScanlines(
    modifier: Modifier = Modifier,
    lineSpacingDp: Float = 3f,
    lineColor: Color = LocalPixelPalette.current.scanline,
    drawGrid: Boolean = true
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val spacingPx = lineSpacingDp.dp.toPx()
        val height = size.height
        val width = size.width
        var y = 0f
        while (y < height) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
            y += spacingPx
        }
        if (drawGrid) {
            val gridAlpha = (lineColor.alpha * 0.55f)
            val verticalColor = lineColor.copy(alpha = gridAlpha)
            var x = 0f
            while (x < width) {
                drawLine(
                    color = verticalColor,
                    start = Offset(x, 0f),
                    end = Offset(x, height),
                    strokeWidth = 1f
                )
                x += spacingPx
            }
        }
    }
}
