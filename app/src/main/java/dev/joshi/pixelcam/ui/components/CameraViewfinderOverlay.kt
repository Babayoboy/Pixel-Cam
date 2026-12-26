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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette

@Composable
fun CameraViewfinderOverlay(
    modifier: Modifier = Modifier,
    flashState: FlashState = FlashState.OFF,
    pixelSizeText: String = "MAX",
    thumbnailBitmap: Bitmap? = null,
    isRecording: Boolean = false,
    recordingTimeText: String = "00:00",
    timerCountdownText: String? = null,
    showGrid: Boolean = false,
    onTapToFocus: (Offset) -> Unit = {},
    onFlashClick: () -> Unit = {},
    onPixelSizeClick: () -> Unit = {},
    onThumbnailClick: () -> Unit = {},
    onFlipCameraClick: () -> Unit = {}
) {
    val palette = LocalPixelPalette.current
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    val focusAnimScale = remember { Animatable(1.0f) }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            focusAnimScale.snapTo(1.25f)
            focusAnimScale.animateTo(1.0f, tween(220))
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
        // Rule-of-thirds grid & centered 90dp focus square
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            if (showGrid) {
                val gridStroke = 1.dp.toPx()

                // Vertical rule-of-thirds lines
                drawLine(
                    color = palette.gridLine,
                    start = Offset(width / 3f, 0f),
                    end = Offset(width / 3f, height),
                    strokeWidth = gridStroke
                )
                drawLine(
                    color = palette.gridLine,
                    start = Offset((2f * width) / 3f, 0f),
                    end = Offset((2f * width) / 3f, height),
                    strokeWidth = gridStroke
                )

                // Horizontal rule-of-thirds lines
                drawLine(
                    color = palette.gridLine,
                    start = Offset(0f, height / 3f),
                    end = Offset(width, height / 3f),
                    strokeWidth = gridStroke
                )
                drawLine(
                    color = palette.gridLine,
                    start = Offset(0f, (2f * height) / 3f),
                    end = Offset(width, (2f * height) / 3f),
                    strokeWidth = gridStroke
                )
            }

            // Centered / tapped 90dp focus square
            val centerOffset = focusPoint ?: Offset(width / 2f, height / 2f)
            val boxSize = 90.dp.toPx() * focusAnimScale.value

            drawRect(
                color = palette.fg,
                topLeft = Offset(centerOffset.x - boxSize / 2f, centerOffset.y - boxSize / 2f),
                size = Size(boxSize, boxSize),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Center Countdown Display Box for Self-Timer
        if (!timerCountdownText.isNullOrEmpty()) {
            PixelBox(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(90.dp),
                borderColor = palette.fg,
                borderWidth = 1.5.dp,
                backgroundColor = palette.bg.copy(alpha = 0.85f),
                contentPadding = 0.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = timerCountdownText,
                        color = palette.fgBright,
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
                    .padding(top = 12.dp),
                borderColor = palette.fg,
                borderWidth = 1.5.dp,
                backgroundColor = palette.viewfinderBg.copy(alpha = 0.9f),
                contentPadding = 6.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        drawCircle(color = palette.fgBright)
                    }
                    Text(
                        text = "REC $recordingTimeText",
                        color = palette.fgBright,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top-Left Flash Button — 48x48dp, inset 12dp
        PixelBox(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.viewfinderBg.copy(alpha = 0.82f),
            contentPadding = 0.dp,
            onClick = onFlashClick
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val iconColor = if (flashState != FlashState.OFF) palette.fgBright else palette.fg
                val cx = size.width / 2f
                val cy = size.height / 2f
                val r = size.width * 0.44f
                val diag = r * 0.7f
                val strokeWidth = 2.dp.toPx()

                // 8-ray starburst / asterisk matching design
                drawLine(
                    color = iconColor,
                    start = Offset(cx, cy - r),
                    end = Offset(cx, cy + r),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square
                )
                drawLine(
                    color = iconColor,
                    start = Offset(cx - r, cy),
                    end = Offset(cx + r, cy),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square
                )
                drawLine(
                    color = iconColor,
                    start = Offset(cx - diag, cy - diag),
                    end = Offset(cx + diag, cy + diag),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square
                )
                drawLine(
                    color = iconColor,
                    start = Offset(cx + diag, cy - diag),
                    end = Offset(cx - diag, cy + diag),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Square
                )

                if (flashState == FlashState.OFF) {
                    // Subtle diagonal strike line indicating flash OFF
                    drawLine(
                        color = palette.viewfinderBg,
                        start = Offset(cx - r * 0.95f, cy + r * 0.95f),
                        end = Offset(cx + r * 0.95f, cy - r * 0.95f),
                        strokeWidth = 3.6.dp.toPx()
                    )
                    drawLine(
                        color = palette.fgDim,
                        start = Offset(cx - r * 0.95f, cy + r * 0.95f),
                        end = Offset(cx + r * 0.95f, cy - r * 0.95f),
                        strokeWidth = 1.6.dp.toPx()
                    )
                }
            }
            if (flashState == FlashState.AUTO) {
                Text(
                    text = "A",
                    color = palette.fgBright,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                )
            }
        }

        // Top-Right Pixel Size Badge (MAX / PX:1..5) — 48x48dp, inset 12dp
        PixelBox(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .size(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.viewfinderBg.copy(alpha = 0.82f),
            contentPadding = 0.dp,
            onClick = onPixelSizeClick
        ) {
            Text(
                text = pixelSizeText,
                color = palette.fg,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        // Bottom-Left Gallery / Thumbnail Box — 48x48dp, inset 12dp
        PixelBox(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
                .size(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.viewfinderBg.copy(alpha = 0.82f),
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
                // Retro solid square inside square frame
                Canvas(modifier = Modifier.size(26.dp)) {
                    val stroke = 2.dp.toPx()
                    drawRect(
                        color = palette.fg,
                        style = Stroke(width = stroke)
                    )
                    val inset = 5.dp.toPx()
                    drawRect(
                        color = palette.fg,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f)
                    )
                }
            }
        }

        // Bottom-Right Switch Camera Box — 48x48dp, inset 12dp
        PixelBox(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .size(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.viewfinderBg.copy(alpha = 0.82f),
            contentPadding = 0.dp,
            onClick = onFlipCameraClick
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                val strokePx = 2.dp.toPx()
                val radius = (size.width / 2f) - 2.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)

                // Top arc arrow
                drawArc(
                    color = palette.fg,
                    startAngle = 215f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Square)
                )

                // Bottom arc arrow
                drawArc(
                    color = palette.fg,
                    startAngle = 35f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Square)
                )
            }
        }
    }
}
