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
    flashState: FlashState = FlashState.OFF,
    isHdrOn: Boolean = true,
    onModeClick: () -> Unit = {},
    onFlashClick: () -> Unit = {},
    onHdrClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                fontSize = 13.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // Right Group: [ Flash Icon Box ] and [ HDR ]
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Square Flash Icon Box (Matching exact screenshot icon!)
            PixelBox(
                modifier = Modifier.size(36.dp),
                contentPadding = 0.dp,
                onClick = onFlashClick
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val iconColor = if (flashState != FlashState.OFF) MatrixGreen else MatrixGreenDim
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.45f
                    val strokeWidth = 1.8.dp.toPx()

                    // Vertical line
                    drawLine(
                        color = iconColor,
                        start = Offset(cx, cy - r),
                        end = Offset(cx, cy + r),
                        strokeWidth = strokeWidth
                    )
                    // Horizontal line
                    drawLine(
                        color = iconColor,
                        start = Offset(cx - r, cy),
                        end = Offset(cx + r, cy),
                        strokeWidth = strokeWidth
                    )
                    // Diagonal 1 (top-left to bottom-right)
                    val diagOffset = r * 0.65f
                    drawLine(
                        color = iconColor,
                        start = Offset(cx - diagOffset, cy - diagOffset),
                        end = Offset(cx + diagOffset, cy + diagOffset),
                        strokeWidth = strokeWidth
                    )
                    // Diagonal 2 (top-right to bottom-left)
                    drawLine(
                        color = iconColor,
                        start = Offset(cx + diagOffset, cy - diagOffset),
                        end = Offset(cx - diagOffset, cy + diagOffset),
                        strokeWidth = strokeWidth
                    )

                    // If flash is OFF, draw diagonal slash line across the icon
                    if (flashState == FlashState.OFF) {
                        drawLine(
                            color = MatrixGreen,
                            start = Offset(cx - r * 0.9f, cy + r * 0.9f),
                            end = Offset(cx + r * 0.9f, cy - r * 0.9f),
                            strokeWidth = 2.2.dp.toPx()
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
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
