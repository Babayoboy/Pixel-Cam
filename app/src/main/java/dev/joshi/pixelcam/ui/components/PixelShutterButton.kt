package dev.joshi.pixelcam.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.joshi.pixelcam.ui.theme.MatrixBg
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.MatrixGreenBright

@Composable
fun PixelShutterButton(
    modifier: Modifier = Modifier,
    isRecording: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = tween(durationMillis = 80),
        label = "shutterScale"
    )

    Box(
        modifier = modifier
            .size(76.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(76.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = (size.width / 2f) - 3.dp.toPx()
            val innerRadius = outerRadius * 0.72f * scale
            val centerFillRadius = innerRadius * 0.82f

            // Outer ring
            drawCircle(
                color = MatrixGreen,
                center = center,
                radius = outerRadius,
                style = Stroke(width = 3.dp.toPx())
            )

            // Inner dark gap ring
            drawCircle(
                color = MatrixBg,
                center = center,
                radius = outerRadius - 3.dp.toPx()
            )

            // Outer button ring
            drawCircle(
                color = MatrixGreen,
                center = center,
                radius = innerRadius,
                style = Stroke(width = 2.dp.toPx())
            )

            if (isRecording) {
                // Retro stop square in center when recording
                val stopSize = centerFillRadius * 1.1f
                drawRect(
                    color = MatrixGreenBright,
                    topLeft = Offset(center.x - stopSize / 2f, center.y - stopSize / 2f),
                    size = Size(stopSize, stopSize)
                )
            } else {
                // Solid inner shutter circle
                drawCircle(
                    color = if (isPressed) MatrixGreenBright else MatrixGreen,
                    center = center,
                    radius = centerFillRadius
                )
            }
        }
    }
}
