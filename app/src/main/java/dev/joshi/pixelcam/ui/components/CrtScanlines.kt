package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun CrtScanlines(
    modifier: Modifier = Modifier,
    lineSpacingDp: Float = 3f,
    lineColor: Color = Color.Black.copy(alpha = 0.25f)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val spacingPx = lineSpacingDp.dp.toPx()
        val height = size.height
        var y = 0f
        while (y < height) {
            drawLine(
                color = lineColor,
                start = androidx.compose.ui.geometry.Offset(0f, y),
                end = androidx.compose.ui.geometry.Offset(size.width, y),
                strokeWidth = 1f
            )
            y += spacingPx
        }
    }
}
