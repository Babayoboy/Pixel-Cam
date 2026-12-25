package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ZoomArcDial(
    modifier: Modifier = Modifier,
    currentZoom: Float = 1.0f,
    minZoom: Float = 0.5f,
    maxZoom: Float = 5.0f,
    onZoomChanged: (Float) -> Unit = {}
) {
    val palette = LocalPixelPalette.current
    val density = LocalDensity.current

    val cos20 = cos(Math.toRadians(20.0)).toFloat()
    val sin20 = sin(Math.toRadians(20.0)).toFloat()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val apexPaddingPx = with(density) { 8.dp.toPx() }
        val labelReservePx = with(density) { 26.dp.toPx() }
        val sidePadPx = with(density) { 18.dp.toPx() }

        val endYPx = heightPx - labelReservePx
        val radiusByHeight = (endYPx - apexPaddingPx) / (1f - sin20)
        val radiusByWidth = (widthPx - sidePadPx * 2f) / (2f * cos20)
        val radiusPx = min(radiusByHeight, radiusByWidth).coerceAtLeast(1f)

        val centerXPx = widthPx / 2f
        val centerYPx = apexPaddingPx + radiusPx
        val arcEndYPx = centerYPx - radiusPx * sin20
        val leftEndXPx = centerXPx - radiusPx * cos20
        val rightEndXPx = centerXPx + radiusPx * cos20

        val labelWidthDp = 44.dp
        val labelWidthPx = with(density) { labelWidthDp.toPx() }
        val labelTopOffsetPx = (arcEndYPx + with(density) { 8.dp.toPx() }).roundToInt()

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(minZoom, maxZoom, centerXPx, centerYPx) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val angleRad = atan2(centerYPx - change.position.y, change.position.x - centerXPx)
                        var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                        if (angleDeg < 0f) angleDeg += 360f
                        val clampedAngle = angleDeg.coerceIn(20f, 160f)
                        val fraction = (160f - clampedAngle) / 140f
                        val newZoom = minZoom + fraction * (maxZoom - minZoom)
                        onZoomChanged(newZoom.coerceIn(minZoom, maxZoom))
                    }
                }
                .pointerInput(minZoom, maxZoom, centerXPx, centerYPx) {
                    detectTapGestures { position ->
                        val angleRad = atan2(centerYPx - position.y, position.x - centerXPx)
                        var angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                        if (angleDeg < 0f) angleDeg += 360f
                        val clampedAngle = angleDeg.coerceIn(20f, 160f)
                        val fraction = (160f - clampedAngle) / 140f
                        val newZoom = minZoom + fraction * (maxZoom - minZoom)
                        onZoomChanged(newZoom.coerceIn(minZoom, maxZoom))
                    }
                }
        ) {
            // Main 140-degree arc (200° to 340°)
            drawArc(
                color = palette.fg,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(centerXPx - radiusPx, centerYPx - radiusPx),
                size = Size(radiusPx * 2f, radiusPx * 2f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Square)
            )

            // Tick marks inside the arc
            val numTicks = 15
            val currentFraction = ((currentZoom - minZoom) / (maxZoom - minZoom)).coerceIn(0f, 1f)
            val activeTickIndex = (currentFraction * (numTicks - 1)).roundToInt()

            for (i in 0 until numTicks) {
                val fraction = i.toFloat() / (numTicks - 1)
                val angleDeg = 200f + fraction * 140f
                val angleRad = Math.toRadians(angleDeg.toDouble())

                val isSelected = i == activeTickIndex
                val tickLength = if (isSelected) 20.dp.toPx() else 11.dp.toPx()
                val tickWidth = if (isSelected) 3.5.dp.toPx() else 2.dp.toPx()
                val tickColor = if (isSelected) palette.fg else palette.fgDim

                val outerR = radiusPx - 5.dp.toPx()
                val innerR = outerR - tickLength

                drawLine(
                    color = tickColor,
                    start = Offset(
                        centerXPx + (outerR * cos(angleRad)).toFloat(),
                        centerYPx + (outerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        centerXPx + (innerR * cos(angleRad)).toFloat(),
                        centerYPx + (innerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Square
                )
            }
        }

        // "0.5" label aligned directly under left end of the arc
        Text(
            text = "0.5",
            color = palette.fg,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .width(labelWidthDp)
                .offset {
                    IntOffset(
                        x = (leftEndXPx - labelWidthPx / 2f).roundToInt().coerceAtLeast(0),
                        y = labelTopOffsetPx
                    )
                }
        )

        // "5X" label aligned directly under right end of the arc
        Text(
            text = "5X",
            color = palette.fg,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopStart)
                .width(labelWidthDp)
                .offset {
                    IntOffset(
                        x = (rightEndXPx - labelWidthPx / 2f).roundToInt()
                            .coerceAtMost((widthPx - labelWidthPx).roundToInt().coerceAtLeast(0)),
                        y = labelTopOffsetPx
                    )
                }
        )
    }
}
