package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.joshi.pixelcam.ui.theme.MatrixBgDark
import dev.joshi.pixelcam.ui.theme.MatrixGreen

@Composable
fun PixelBox(
    modifier: Modifier = Modifier,
    borderColor: Color = MatrixGreen,
    borderWidth: Dp = 1.5.dp,
    backgroundColor: Color = MatrixBgDark.copy(alpha = 0.7f),
    contentPadding: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    var boxModifier = modifier
        .background(backgroundColor, RectangleShape)
        .border(borderWidth, borderColor, RectangleShape)
        .padding(contentPadding)

    if (onClick != null) {
        boxModifier = boxModifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    }

    Box(
        modifier = boxModifier,
        contentAlignment = Alignment.Center,
        content = content
    )
}
