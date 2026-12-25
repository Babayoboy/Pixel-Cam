package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette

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
    val palette = LocalPixelPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ParamButton(
            text = shutterSpeedText,
            textColor = palette.fg,
            borderColor = palette.fg,
            bgColor = palette.bg,
            modifier = Modifier.weight(1f),
            onClick = onShutterClick
        )
        ParamButton(
            text = isoText,
            textColor = palette.fg,
            borderColor = palette.fg,
            bgColor = palette.bg,
            modifier = Modifier.weight(1f),
            onClick = onIsoClick
        )
        ParamButton(
            text = evText,
            textColor = palette.fg,
            borderColor = palette.fg,
            bgColor = palette.bg,
            modifier = Modifier.weight(1f),
            onClick = onEvClick
        )
        ParamButton(
            text = wbText,
            textColor = palette.fg,
            borderColor = palette.fg,
            bgColor = palette.bg,
            modifier = Modifier.weight(1f),
            onClick = onWbClick
        )
    }
}

@Composable
private fun ParamButton(
    text: String,
    textColor: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PixelBox(
        modifier = modifier.height(48.dp),
        borderColor = borderColor,
        borderWidth = 1.5.dp,
        backgroundColor = bgColor,
        contentPadding = 2.dp,
        onClick = onClick
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
