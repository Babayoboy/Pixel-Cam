package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.MatrixGreenDim
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ZoomArcDial(
    modifier: Modifier = Modifier,
    currentZoom: Float = 1.0f,
    minZoom: Float = 0.5f,
    maxZoom: Float = 5.0f,
    onZoomChanged: (Float) -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(minZoom, maxZoom) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val touchX = change.position.x
                        val touchY = change.position.y
                        val centerX = size.width / 2f
                        val centerY = size.height * 0.95f

                        // Angle from center
                        var angleRad = atan2(centerY - touchY, touchX - centerX)
                        // Angle in degrees from left (180deg) to right (0deg)
                        var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                        if (angleDeg < 0) angleDeg += 360f

                        // Clamp angle between 20 deg and 160 deg
                        val clampedAngle = angleDeg.coerceIn(20f, 160f)
                        val fraction = (160f - clampedAngle) / 140f
                        val newZoom = minZoom + fraction * (maxZoom - minZoom)
                        onZoomChanged(newZoom.coerceIn(minZoom, maxZoom))
                    }
                }
                .pointerInput(minZoom, maxZoom) {
                    detectTapGestures { position ->
                        val touchX = position.x
                        val touchY = position.y
                        val centerX = size.width / 2f
                        val centerY = size.height * 0.95f

                        var angleRad = atan2(centerY - touchY, touchX - centerX)
                        var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                        if (angleDeg < 0) angleDeg += 360f

                        val clampedAngle = angleDeg.coerceIn(20f, 160f)
                        val fraction = (160f - clampedAngle) / 140f
                        val newZoom = minZoom + fraction * (maxZoom - minZoom)
                        onZoomChanged(newZoom.coerceIn(minZoom, maxZoom))
                    }
                }
        ) {
            val centerX = size.width / 2f
            val centerY = size.height * 0.95f
            val radius = size.width * 0.42f

            // Draw main arch line
            drawArc(
                color = MatrixGreen,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(centerX - radius, centerY - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = 2.dp.toPx())
            )

            // Draw ticks along arc from angle 200 deg (left) to 340 deg (right)
            val numTicks = 15
            val currentFraction = ((currentZoom - minZoom) / (maxZoom - minZoom)).coerceIn(0f, 1f)
            val activeTickIndex = (currentFraction * (numTicks - 1)).toInt()

            for (i in 0 until numTicks) {
                val fraction = i.toFloat() / (numTicks - 1)
                val angleDeg = 200f + fraction * 140f
                val angleRad = Math.toRadians(angleDeg.toDouble())

                val isSelected = i == activeTickIndex
                val tickLength = if (isSelected) 18.dp.toPx() else if (i % 3 == 0) 14.dp.toPx() else 8.dp.toPx()
                val tickWidth = if (isSelected) 3.5.dp.toPx() else if (i % 3 == 0) 2.dp.toPx() else 1.5.dp.toPx()
                val tickColor = if (isSelected) MatrixGreen else MatrixGreenDim

                val innerR = radius - 4.dp.toPx()
                val outerR = innerR - tickLength

                val startX = centerX + (innerR * cos(angleRad)).toFloat()
                val startY = centerY + (innerR * sin(angleRad)).toFloat()
                val endX = centerX + (outerR * cos(angleRad)).toFloat()
                val endY = centerY + (outerR * sin(angleRad)).toFloat()

                drawLine(
                    color = tickColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = tickWidth
                )
            }
        }

        // Labels at 0.5 and 5X
        Text(
            text = "0.5",
            color = MatrixGreen,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .height(40.dp)
        )

        Text(
            text = "5X",
            color = MatrixGreen,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .height(40.dp)
        )
    }
}
