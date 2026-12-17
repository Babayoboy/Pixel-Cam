package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.MatrixGreen

@Composable
fun MiddleParamsBar(
    modifier: Modifier = Modifier,
    shutterSpeedText: String = "1/125",
    isoText: String = "ISO 100",
    evText: String = "EV +0.0",
    wbText: String = "WB AUTO",
    onShutterClick: () -> Unit = {},
    onIsoClick: () -> Unit = {},
    onEvClick: () -> Unit = {},
    onWbClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shutter Speed Box
        PixelBox(
            modifier = Modifier.weight(1f),
            onClick = onShutterClick
        ) {
            Text(
                text = shutterSpeedText,
                color = MatrixGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // ISO Box
        PixelBox(
            modifier = Modifier.weight(1f),
            onClick = onIsoClick
        ) {
            Text(
                text = isoText,
                color = MatrixGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // EV Box
        PixelBox(
            modifier = Modifier.weight(1f),
            onClick = onEvClick
        ) {
            Text(
                text = evText,
                color = MatrixGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // White Balance Box
        PixelBox(
            modifier = Modifier.weight(1f),
            onClick = onWbClick
        ) {
            Text(
                text = wbText,
                color = MatrixGreen,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
