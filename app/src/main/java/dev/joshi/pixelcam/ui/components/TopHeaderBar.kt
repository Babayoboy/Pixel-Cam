package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.MatrixGreenDim

@Composable
fun TopHeaderBar(
    modifier: Modifier = Modifier,
    currentMode: String = "MODE:PHOTO",
    aspectRatioText: String = "3:4",
    timerText: String = "OFF",
    flashState: FlashState = FlashState.OFF,
    isHdrOn: Boolean = true,
    onModeClick: () -> Unit = {},
    onAspectClick: () -> Unit = {},
    onTimerClick: () -> Unit = {},
    onFlashClick: () -> Unit = {},
    onHdrClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Mode Box: [ MODE:PHOTO ]
        PixelBox(
            onClick = onModeClick
        ) {
            Text(
                text = currentMode,
                color = MatrixGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // Right Group: [ Aspect ], [ Timer ], [ Flash ], [ HDR ]
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Aspect Ratio Box: [ 3:4 ] / [ 1:1 ] / [ 16:9 ]
            PixelBox(
                onClick = onAspectClick
            ) {
                Text(
                    text = aspectRatioText,
                    color = MatrixGreen,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Self Timer Box: [ ⏲ OFF ] / [ 3S ] / [ 5S ] / [ 10S ]
            PixelBox(
                onClick = onTimerClick
            ) {
                Text(
                    text = if (timerText == "OFF") "TIMER" else timerText,
                    color = if (timerText == "OFF") MatrixGreenDim else MatrixGreen,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            // Flash Icon Box
            PixelBox(
                modifier = Modifier.size(32.dp),
                contentPadding = 0.dp,
                onClick = onFlashClick
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val iconColor = if (flashState != FlashState.OFF) MatrixGreen else MatrixGreenDim
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.45f
                    val strokeWidth = 1.6.dp.toPx()

                    drawLine(
                        color = iconColor,
                        start = Offset(cx, cy - r),
                        end = Offset(cx, cy + r),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(cx - r, cy),
                        end = Offset(cx + r, cy),
                        strokeWidth = strokeWidth
                    )
                    val diagOffset = r * 0.65f
                    drawLine(
                        color = iconColor,
                        start = Offset(cx - diagOffset, cy - diagOffset),
                        end = Offset(cx + diagOffset, cy + diagOffset),
                        strokeWidth = strokeWidth
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(cx + diagOffset, cy - diagOffset),
                        end = Offset(cx - diagOffset, cy + diagOffset),
                        strokeWidth = strokeWidth
                    )

                    if (flashState == FlashState.OFF) {
                        drawLine(
                            color = MatrixGreen,
                            start = Offset(cx - r * 0.9f, cy + r * 0.9f),
                            end = Offset(cx + r * 0.9f, cy - r * 0.9f),
                            strokeWidth = 2.0.dp.toPx()
                        )
                    }
                }
            }

            // HDR Button Box
            PixelBox(
                onClick = onHdrClick
            ) {
                Text(
                    text = "HDR",
                    color = if (isHdrOn) MatrixGreen else MatrixGreenDim,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
