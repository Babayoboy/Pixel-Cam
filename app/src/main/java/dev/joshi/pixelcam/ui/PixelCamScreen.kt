package dev.joshi.pixelcam.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.joshi.pixelcam.ui.components.CameraViewfinder
import dev.joshi.pixelcam.ui.components.CameraViewfinderOverlay
import dev.joshi.pixelcam.ui.components.CrtScanlines
import dev.joshi.pixelcam.ui.components.FlashState
import dev.joshi.pixelcam.ui.components.MiddleParamsBar
import dev.joshi.pixelcam.ui.components.PixelBox
import dev.joshi.pixelcam.ui.components.PixelShutterButton
import dev.joshi.pixelcam.ui.components.TopHeaderBar
import dev.joshi.pixelcam.ui.components.ZoomArcDial
import dev.joshi.pixelcam.ui.components.capturePhoto
import dev.joshi.pixelcam.ui.theme.MatrixBg
import dev.joshi.pixelcam.ui.theme.MatrixBgDark
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.PixelCamTheme
import dev.joshi.pixelcam.utils.PixelArtProcessor

@Composable
fun PixelCamScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Camera & UI State
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashState by remember { mutableStateOf(FlashState.OFF) }
    var isHdrOn by remember { mutableStateOf(value = true) }
    var currentModeIndex by remember { mutableIntStateOf(0) }
    val modes = listOf("MODE:RETRO", "MODE:PIXEL", "MODE:GAMEBOY", "MODE:PHOTO")

    var resolutionIndex by remember { mutableIntStateOf(0) }
    val resolutions = listOf("12MP", "48MP", "8MP", "24MP")

    var shutterSpeedIndex by remember { mutableIntStateOf(0) }
    val shutterSpeeds = listOf("1/125", "1/250", "1/500", "1/60", "1/30")

    var isoIndex by remember { mutableIntStateOf(0) }
    val isos = listOf("ISO 100", "ISO 200", "ISO 400", "ISO 800", "ISO AUTO")

    var evIndex by remember { mutableIntStateOf(2) } // default +0.0
    val evValues = listOf("EV -1.0", "EV -0.5", "EV +0.0", "EV +0.5", "EV +1.0")
    val evIndexes = listOf(-2, -1, 0, 1, 2)

    var wbIndex by remember { mutableIntStateOf(0) }
    val wbValues = listOf("WB AUTO", "WB DAY", "WB CLOUD", "WB TUNG")

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var showPhotoModal by remember { mutableStateOf(false) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    // Shutter Flash Effect State
    var isShutterFlashing by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MatrixBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Gap above Top Header Bar
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Top Header Bar
            TopHeaderBar(
                currentMode = modes[currentModeIndex],
                flashState = flashState,
                isHdrOn = isHdrOn,
                onModeClick = {
                    currentModeIndex = (currentModeIndex + 1) % modes.size
                },
                onFlashClick = {
                    flashState = when (flashState) {
                        FlashState.OFF -> FlashState.ON
                        FlashState.ON -> FlashState.AUTO
                        FlashState.AUTO -> FlashState.OFF
                    }
                },
                onHdrClick = {
                    isHdrOn = !isHdrOn
                }
            )

            // 2. Viewfinder Main Area (Centered with 3:4 Aspect Ratio)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .aspectRatio(3f / 4f)
                        .border(1.5.dp, MatrixGreen)
                        .clipToBounds()
                ) {
                    CameraViewfinder(
                        lensFacing = lensFacing,
                        flashState = flashState,
                        zoomRatio = zoomRatio,
                        exposureIndex = evIndexes[evIndex],
                        isRetroMatrixEnabled = (modes[currentModeIndex] != "MODE:PHOTO"),
                        onCameraReady = { camera, capture ->
                            cameraRef = camera
                            imageCaptureRef = capture
                        }
                    )

                    CameraViewfinderOverlay(
                        resolutionText = resolutions[resolutionIndex],
                        thumbnailBitmap = capturedPhoto,
                        onResolutionClick = {
                            resolutionIndex = (resolutionIndex + 1) % resolutions.size
                        },
                        onThumbnailClick = {
                            if (capturedPhoto != null) {
                                showPhotoModal = true
                            } else {
                                Toast.makeText(context, "No photos taken yet", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onFlipCameraClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        }
                    )

                    // Shutter White Flash overlay inside Viewfinder
                    if (isShutterFlashing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MatrixGreen.copy(alpha = 0.85f))
                        )
                    }
                }
            }

            // 3. Middle Parameters Bar
            MiddleParamsBar(
                shutterSpeedText = shutterSpeeds[shutterSpeedIndex],
                isoText = isos[isoIndex],
                evText = evValues[evIndex],
                wbText = wbValues[wbIndex],
                onShutterClick = {
                    shutterSpeedIndex = (shutterSpeedIndex + 1) % shutterSpeeds.size
                },
                onIsoClick = {
                    isoIndex = (isoIndex + 1) % isos.size
                },
                onEvClick = {
                    evIndex = (evIndex + 1) % evValues.size
                },
                onWbClick = {
                    wbIndex = (wbIndex + 1) % wbValues.size
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 4. Bottom Arc Zoom & Shutter Control
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                ZoomArcDial(
                    currentZoom = zoomRatio,
                    minZoom = 0.5f,
                    maxZoom = 5.0f,
                    onZoomChanged = { newZoom ->
                        zoomRatio = newZoom
                    }
                )

                PixelShutterButton(
                    modifier = Modifier.padding(bottom = 14.dp),
                    onClick = {
                        isShutterFlashing = true
                        capturePhoto(context, imageCaptureRef) { rawBitmap ->
                            val currentMode = modes[currentModeIndex]
                            val pixelWidth = when (currentMode) {
                                "MODE:GAMEBOY" -> 140
                                "MODE:PIXEL" -> 200
                                "MODE:RETRO" -> 260
                                else -> 360
                            }
                            val isMatrixPalette = currentMode != "MODE:PHOTO"
                            val processedBitmap = PixelArtProcessor.processRetroLcdPhoto(
                                source = rawBitmap,
                                pixelWidth = pixelWidth,
                                applyMatrixPalette = isMatrixPalette
                            )
                            PixelArtProcessor.saveBitmapToStorage(context, processedBitmap)
                            capturedPhoto = processedBitmap
                            isShutterFlashing = false
                            Toast.makeText(context, "Retro LCD Photo saved!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        // 5. Retro CRT Scanline Overlay across screen
        CrtScanlines(
            lineSpacingDp = 3f,
            lineColor = MatrixBgDark.copy(alpha = 0.28f)
        )

        // 6. Photo Preview Modal
        if ((showPhotoModal) && (capturedPhoto != null)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MatrixBgDark.copy(alpha = 0.94f))
                    .clickable { showPhotoModal = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    PixelBox {
                        Text(
                            text = "RETRO LCD PHOTO PREVIEW",
                            color = MatrixGreen,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    PixelBox(
                        contentPadding = 4.dp
                    ) {
                        Image(
                            bitmap = capturedPhoto!!.asImageBitmap(),
                            contentDescription = "Captured Photo",
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .size(340.dp),
                            filterQuality = FilterQuality.None
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    PixelBox(
                        onClick = { showPhotoModal = false }
                    ) {
                        Text(
                            text = "[ CLOSE ]",
                            color = MatrixGreen,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 760)
@Composable
fun PixelCamScreenPreview() {
    PixelCamTheme {
        PixelCamScreen()
    }
}
