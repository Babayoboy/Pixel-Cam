package dev.joshi.pixelcam.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.MatrixGreenBright
import dev.joshi.pixelcam.ui.theme.MatrixGreenDim

@Composable
fun CameraViewfinderOverlay(
    modifier: Modifier = Modifier,
    resolutionText: String = "12MP",
    thumbnailBitmap: Bitmap? = null,
    isRecording: Boolean = false,
    recordingTimeText: String = "00:00",
    timerCountdownText: String? = null,
    onTapToFocus: (Offset) -> Unit = {},
    onResolutionClick: () -> Unit = {},
    onThumbnailClick: () -> Unit = {},
    onFlipCameraClick: () -> Unit = {}
) {
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    val focusAnimScale = remember { Animatable(1.4f) }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            focusAnimScale.snapTo(1.5f)
            focusAnimScale.animateTo(1.0f, tween(250))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    focusPoint = offset
                    onTapToFocus(offset)
                }
            }
    ) {
        // 3x3 Grid & Focus Box Drawing
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Vertical grid lines
            drawLine(
                color = MatrixGreenDim.copy(alpha = 0.5f),
                start = Offset(width / 3f, 0f),
                end = Offset(width / 3f, height),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = MatrixGreenDim.copy(alpha = 0.5f),
                start = Offset((2 * width) / 3f, 0f),
                end = Offset((2 * width) / 3f, height),
                strokeWidth = 1.dp.toPx()
            )

            // Horizontal grid lines
            drawLine(
                color = MatrixGreenDim.copy(alpha = 0.5f),
                start = Offset(0f, height / 3f),
                end = Offset(width, height / 3f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = MatrixGreenDim.copy(alpha = 0.5f),
                start = Offset(0f, (2 * height) / 3f),
                end = Offset(width, (2 * height) / 3f),
                strokeWidth = 1.dp.toPx()
            )

            // Center / Custom Focus Reticle Box
            val centerOffset = focusPoint ?: Offset(width / 2f, height / 2f)
            val boxSize = 64.dp.toPx() * focusAnimScale.value

            drawRect(
                color = MatrixGreen,
                topLeft = Offset(centerOffset.x - boxSize / 2f, centerOffset.y - boxSize / 2f),
                size = Size(boxSize, boxSize),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Center Countdown Display Box for Self-Timer
        if (!timerCountdownText.isNullOrEmpty()) {
            PixelBox(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(90.dp),
                contentPadding = 0.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = timerCountdownText,
                        color = MatrixGreenBright,
                        fontSize = 48.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top-Center Video Recording Indicator
        if (isRecording) {
            PixelBox(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        drawCircle(color = MatrixGreenBright)
                    }
                    Text(
                        text = "REC $recordingTimeText",
                        color = MatrixGreenBright,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top-Right Resolution Badge: [ 12MP ]
        PixelBox(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            onClick = onResolutionClick
        ) {
            Text(
                text = resolutionText,
                color = MatrixGreen,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // Bottom-Left Gallery / Thumbnail Box: [ ⏹ ]
        PixelBox(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .size(42.dp),
            contentPadding = 0.dp,
            onClick = onThumbnailClick
        ) {
            if (thumbnailBitmap != null) {
                Image(
                    bitmap = thumbnailBitmap.asImageBitmap(),
                    contentDescription = "Gallery preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // Retro solid square inside square
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawRect(
                        color = MatrixGreen,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawRect(
                        color = MatrixGreen,
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx())
                    )
                }
            }
        }

        // Bottom-Right Flip Camera Box: [ 🔄 ]
        PixelBox(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .size(42.dp),
            contentPadding = 0.dp,
            onClick = onFlipCameraClick
        ) {
            // Retro 2-arrow circle flip icon drawn on Canvas
            Canvas(modifier = Modifier.size(22.dp)) {
                val strokePx = 2.dp.toPx()
                val radius = (size.width / 2f) - 3.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                // Top arc arrow
                drawArc(
                    color = MatrixGreen,
                    startAngle = 200f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokePx)
                )

                // Bottom arc arrow
                drawArc(
                    color = MatrixGreen,
                    startAngle = 20f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}
