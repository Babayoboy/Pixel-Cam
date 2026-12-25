package dev.joshi.pixelcam.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette
import dev.joshi.pixelcam.ui.theme.PixelCamSettings
import dev.joshi.pixelcam.ui.theme.PixelCamTheme
import dev.joshi.pixelcam.ui.theme.ThemeMode
import dev.joshi.pixelcam.ui.theme.isDaytimeForSun

@Composable
fun SettingsPanel(
    settings: PixelCamSettings,
    onSettingsChanged: (PixelCamSettings) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPixelPalette.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bg.copy(alpha = 0.96f), RectangleShape)
            .border(1.5.dp, palette.fg, RectangleShape)
            .padding(16.dp)
    ) {
        // Section Header: THEME
        Text(
            text = "THEME",
            color = palette.fg,
            fontSize = 15.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Theme Mode Toggle Row: LIGHT | DARK | SUN
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeModeOptionButton(
                label = "LIGHT",
                selected = settings.themeMode == ThemeMode.LIGHT,
                modifier = Modifier.weight(1f),
                onClick = {
                    onSettingsChanged(settings.copy(themeMode = ThemeMode.LIGHT))
                }
            )
            ThemeModeOptionButton(
                label = "DARK",
                selected = settings.themeMode == ThemeMode.DARK,
                modifier = Modifier.weight(1f),
                onClick = {
                    onSettingsChanged(settings.copy(themeMode = ThemeMode.DARK))
                }
            )
            ThemeModeOptionButton(
                label = "SUN",
                selected = settings.themeMode == ThemeMode.SUN,
                modifier = Modifier.weight(1f),
                onClick = {
                    onSettingsChanged(settings.copy(themeMode = ThemeMode.SUN))
                }
            )
        }

        if (settings.themeMode == ThemeMode.SUN) {
            Spacer(modifier = Modifier.height(6.dp))
            val dayLabel = if (isDaytimeForSun()) "DAY -> LIGHT (06:00-18:00)" else "NIGHT -> DARK (18:00-06:00)"
            Text(
                text = "AUTO: $dayLabel",
                color = palette.fgDim,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // GREEN TINT Control (0..10)
        SegmentedLevelControl(
            label = "GREEN TINT",
            value = settings.greenTint,
            onValueChange = { newValue ->
                onSettingsChanged(settings.copy(greenTint = newValue.coerceIn(0, 10)))
            }
        )

        Spacer(modifier = Modifier.height(22.dp))

        // CONTRAST Control (0..10)
        SegmentedLevelControl(
            label = "CONTRAST",
            value = settings.contrast,
            onValueChange = { newValue ->
                onSettingsChanged(settings.copy(contrast = newValue.coerceIn(0, 10)))
            }
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Full-width CLOSE Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(palette.bgDark.copy(alpha = 0.7f), RectangleShape)
                .border(1.5.dp, palette.fg, RectangleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "CLOSE",
                color = palette.fg,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
private fun ThemeModeOptionButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalPixelPalette.current
    val bgColor = if (selected) palette.fg else palette.bgDark.copy(alpha = 0.65f)
    val textColor = if (selected) palette.onFg else palette.fg

    Box(
        modifier = modifier
            .height(44.dp)
            .background(bgColor, RectangleShape)
            .border(1.5.dp, palette.fg, RectangleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun SegmentedLevelControl(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val maxValue = 10
    val palette = LocalPixelPalette.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = label,
                color = palette.fg,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Text(
                text = "$value/$maxValue",
                color = palette.fg,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Decrement [-] button
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp)
                    .background(palette.bgDark.copy(alpha = 0.7f), RectangleShape)
                    .border(1.5.dp, palette.fg, RectangleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onValueChange(value - 1) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "-",
                    color = palette.fg,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            // 10 discrete block segments (tappable to jump straight to that level)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..maxValue) {
                    val isFilled = i <= value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .background(
                                color = if (isFilled) palette.fg else palette.bgDark.copy(alpha = 0.45f),
                                shape = RectangleShape
                            )
                            .border(
                                width = 1.dp,
                                color = if (isFilled) palette.fg else palette.fgDim,
                                shape = RectangleShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    // Clicking segment 1 when already at 1 toggles to 0
                                    if (i == 1 && value == 1) onValueChange(0) else onValueChange(i)
                                }
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            // Increment [+] button
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp)
                    .background(palette.bgDark.copy(alpha = 0.7f), RectangleShape)
                    .border(1.5.dp, palette.fg, RectangleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onValueChange(value + 1) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+",
                    color = palette.fg,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF182012, widthDp = 360)
@Composable
private fun SettingsPanelDarkPreview() {
    PixelCamTheme(PixelCamSettings(ThemeMode.DARK, 10, 10)) {
        Box(modifier = Modifier.padding(12.dp)) {
            SettingsPanel(
                settings = PixelCamSettings(ThemeMode.DARK, 10, 10),
                onSettingsChanged = {},
                onClose = {}
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF91AA59, widthDp = 360)
@Composable
private fun SettingsPanelLightPreview() {
    PixelCamTheme(PixelCamSettings(ThemeMode.LIGHT, 10, 10)) {
        Box(modifier = Modifier.padding(12.dp)) {
            SettingsPanel(
                settings = PixelCamSettings(ThemeMode.LIGHT, 10, 10),
                onSettingsChanged = {},
                onClose = {}
            )
        }
    }
}
