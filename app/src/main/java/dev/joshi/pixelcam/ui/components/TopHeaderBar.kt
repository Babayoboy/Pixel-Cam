package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette

@Composable
fun TopHeaderBar(
    modifier: Modifier = Modifier,
    currentMode: String = "MODE:RETRO",
    aspectRatioText: String = "3:4",
    timerText: String = "OFF",
    isHdrOn: Boolean = true,
    isGridOn: Boolean = false,
    onModeClick: () -> Unit = {},
    onAspectClick: () -> Unit = {},
    onTimerClick: () -> Unit = {},
    onHdrClick: () -> Unit = {},
    onGridClick: () -> Unit = {}
) {
    val palette = LocalPixelPalette.current
    val isTimerOff = timerText == "OFF"
    val timerColor = if (isTimerOff) palette.fgDim else palette.fg
    val timerBorderColor = if (isTimerOff) palette.fgDim.copy(alpha = 0.6f) else palette.fg
    val hdrColor = if (isHdrOn) palette.fg else palette.fgDim
    val hdrBorderColor = if (isHdrOn) palette.fg else palette.fgDim.copy(alpha = 0.6f)
    val gridColor = if (isGridOn) palette.fg else palette.fgDim
    val gridBorderColor = if (isGridOn) palette.fg else palette.fgDim.copy(alpha = 0.6f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // MODE:RETRO — fills remaining width, 48dp high
        PixelBox(
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.bg,
            contentPadding = 4.dp,
            onClick = onModeClick
        ) {
            Text(
                text = currentMode,
                color = palette.fg,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Aspect Ratio Box — 48x48dp
        PixelBox(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp),
            borderColor = palette.fg,
            borderWidth = 1.5.dp,
            backgroundColor = palette.bg,
            contentPadding = 0.dp,
            onClick = onAspectClick
        ) {
            Text(
                text = aspectRatioText,
                color = palette.fg,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        // Timer Box — 48x48dp (dimmed when OFF)
        PixelBox(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp),
            borderColor = timerBorderColor,
            borderWidth = 1.5.dp,
            backgroundColor = palette.bg,
            contentPadding = 0.dp,
            onClick = onTimerClick
        ) {
            Text(
                text = if (isTimerOff) "TIMER" else timerText,
                color = timerColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                softWrap = false
            )
        }

        // HDR Box — 48x48dp
        PixelBox(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp),
            borderColor = hdrBorderColor,
            borderWidth = 1.5.dp,
            backgroundColor = palette.bg,
            contentPadding = 0.dp,
            onClick = onHdrClick
        ) {
            Text(
                text = "HDR",
                color = hdrColor,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        // GRID Box — 48x48dp (off by default)
        PixelBox(
            modifier = Modifier
                .width(48.dp)
                .height(48.dp),
            borderColor = gridBorderColor,
            borderWidth = 1.5.dp,
            backgroundColor = palette.bg,
            contentPadding = 0.dp,
            onClick = onGridClick
        ) {
            Text(
                text = "GRID",
                color = gridColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
