package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette

@Composable
fun CrtScanlines(
    modifier: Modifier = Modifier,
    lineSpacingDp: Float = 3f,
    lineColor: Color = LocalPixelPalette.current.scanline,
    drawGrid: Boolean = true
) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val spacingPx = lineSpacingDp.dp.toPx().coerceAtLeast(1f)
                val width = size.width
                val height = size.height

                val horizontalPath = Path().apply {
                    var y = 0f
                    while (y < height) {
                        moveTo(0f, y)
                        lineTo(width, y)
                        y += spacingPx
                    }
                }

                val verticalPath = if (drawGrid) {
                    Path().apply {
                        var x = 0f
                        while (x < width) {
                            moveTo(x, 0f)
                            lineTo(x, height)
                            x += spacingPx
                        }
                    }
                } else {
                    null
                }

                val verticalColor = lineColor.copy(alpha = lineColor.alpha * 0.55f)
                val stroke = Stroke(width = 1f)

                onDrawBehind {
                    drawPath(path = horizontalPath, color = lineColor, style = stroke)
                    if (verticalPath != null) {
                        drawPath(path = verticalPath, color = verticalColor, style = stroke)
                    }
                }
            }
    )
}
