package dev.joshi.pixelcam.ui

import android.graphics.Bitmap
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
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
import dev.joshi.pixelcam.ui.components.startVideoRecording
import dev.joshi.pixelcam.ui.theme.MatrixBg
import dev.joshi.pixelcam.ui.theme.MatrixBgDark
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import dev.joshi.pixelcam.ui.theme.PixelCamTheme
import dev.joshi.pixelcam.utils.PixelArtProcessor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun PixelCamScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Camera & UI State
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashState by remember { mutableStateOf(FlashState.OFF) }
    var isHdrOn by remember { mutableStateOf(value = true) }

    // Aspect Ratio State
    var aspectRatioIndex by remember { mutableIntStateOf(0) }
    val aspectRatios = listOf("3:4", "1:1", "16:9")
    val currentAspectRatio = aspectRatios[aspectRatioIndex]
    val aspectFloat = when (currentAspectRatio) {
        "3:4" -> 3f / 4f
        "1:1" -> 1f / 1f
        "16:9" -> 16f / 9f
        else -> 3f / 4f
    }

    // Self-Timer State
    var timerIndex by remember { mutableIntStateOf(0) }
    val timerOptions = listOf("OFF", "3S", "5S", "10S")
    val timerSecondsList = listOf(0, 3, 5, 10)
    val currentTimerOption = timerOptions[timerIndex]
    var countdownValue by remember { mutableStateOf<Int?>(null) }
    var isTimerRunning by remember { mutableStateOf(false) }

    // Modes: RETRO, PHOTO, VIDEO, and RETRO VIDEO
    var currentModeIndex by remember { mutableIntStateOf(0) }
    val modes = listOf("MODE:RETRO", "MODE:PHOTO", "MODE:VIDEO", "MODE:RETRO VIDEO")
    val currentMode = modes[currentModeIndex]
    val isVideoMode = currentMode.contains("VIDEO")

    // Pixel size options: null captureWidth/liveWidth = camera's full max resolution (no pixelation)
    data class PixelSizeOption(val label: String, val captureWidth: Int?, val liveWidth: Int?)
    val pixelSizeOptions = remember {
        listOf(
            PixelSizeOption("MAX", captureWidth = null, liveWidth = null),
            PixelSizeOption("PX:1", captureWidth = 320, liveWidth = 200),
            PixelSizeOption("PX:2", captureWidth = 240, liveWidth = 140),
            PixelSizeOption("PX:3", captureWidth = 160, liveWidth = 100),
            PixelSizeOption("PX:4", captureWidth = 100, liveWidth = 64),
            PixelSizeOption("PX:5", captureWidth = 64, liveWidth = 40)
        )
    }

    var pixelSizeIndex by remember { mutableIntStateOf(0) } // default MAX (full camera resolution)
    val currentPixelSize = pixelSizeOptions[pixelSizeIndex % pixelSizeOptions.size]

    var shutterSpeedIndex by remember { mutableIntStateOf(0) }
    val shutterSpeeds = listOf("1/125", "1/250", "1/500", "1/60", "1/30")

    var isoIndex by remember { mutableIntStateOf(0) }
    val isos = listOf("ISO 100", "ISO 200", "ISO 400", "ISO 800", "ISO AUTO")

    var evIndex by remember { mutableIntStateOf(2) } // default +0.0
    val evValues = listOf("EV -2.0", "EV -1.0", "EV +0.0", "EV +1.0", "EV +2.0")
    val evIndexes = listOf(-2, -1, 0, 1, 2)

    var wbIndex by remember { mutableIntStateOf(0) }
    val wbValues = listOf("WB AUTO", "WB DAY", "WB CLOUD", "WB TUNG")

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var showPhotoModal by remember { mutableStateOf(false) }

    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    // Video Recording State
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    // Shutter Flash Effect State
    var isShutterFlashing by remember { mutableStateOf(false) }

    // Tap-to-Focus Request State
    var focusRequest by remember { mutableStateOf<Pair<Offset, Int>?>(null) }

    // Recording timer tick
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (true) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    val recordingTimeText = String.format(
        Locale.US,
        "%02d:%02d",
        recordingSeconds / 60,
        recordingSeconds % 60
    )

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
                currentMode = currentMode,
                aspectRatioText = currentAspectRatio,
                timerText = currentTimerOption,
                flashState = flashState,
                isHdrOn = isHdrOn,
                onModeClick = {
                    if (isRecording) {
                        activeRecording?.stop()
                        activeRecording = null
                        isRecording = false
                    }
                    currentModeIndex = (currentModeIndex + 1) % modes.size
                },
                onAspectClick = {
                    aspectRatioIndex = (aspectRatioIndex + 1) % aspectRatios.size
                },
                onTimerClick = {
                    timerIndex = (timerIndex + 1) % timerOptions.size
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

            // 2. Viewfinder Main Area (Centered with Dynamic Aspect Ratio)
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
                        .aspectRatio(aspectFloat)
                        .border(1.5.dp, MatrixGreen)
                        .clipToBounds()
                ) {
                    CameraViewfinder(
                        lensFacing = lensFacing,
                        flashState = flashState,
                        zoomRatio = zoomRatio,
                        exposureIndex = evIndexes[evIndex],
                        isRetroMatrixEnabled = currentMode.contains("RETRO"),
                        isVideoMode = isVideoMode,
                        livePixelWidth = currentPixelSize.liveWidth,
                        focusRequest = focusRequest,
                        onCameraReady = { camera, capture, video ->
                            cameraRef = camera
                            imageCaptureRef = capture
                            videoCaptureRef = video
                        }
                    )

                    CameraViewfinderOverlay(
                        pixelSizeText = currentPixelSize.label,
                        thumbnailBitmap = capturedPhoto,
                        isRecording = isRecording,
                        recordingTimeText = recordingTimeText,
                        timerCountdownText = countdownValue?.toString(),
                        onTapToFocus = { offset ->
                            focusRequest = offset to ((focusRequest?.second ?: 0) + 1)
                        },
                        onPixelSizeClick = {
                            pixelSizeIndex = (pixelSizeIndex + 1) % pixelSizeOptions.size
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
                    isRecording = isRecording,
                    onClick = {
                        if (isVideoMode) {
                            if (isRecording) {
                                activeRecording?.stop()
                                activeRecording = null
                                isRecording = false
                                Toast.makeText(context, "Video recording stopped", Toast.LENGTH_SHORT).show()
                            } else {
                                val rec = startVideoRecording(
                                    context = context,
                                    videoCapture = videoCaptureRef,
                                    onRecordingFinished = { videoUri ->
                                        if (videoUri != null) {
                                            Toast.makeText(context, "Video saved to Gallery!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Failed to save video", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                if (rec != null) {
                                    activeRecording = rec
                                    isRecording = true
                                    Toast.makeText(context, "Video recording started...", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Camera not ready for video", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            val triggerPhotoCapture = {
                                isShutterFlashing = true
                                capturePhoto(context, lensFacing, imageCaptureRef) { rawBitmap ->
                                    val isRetroMode = currentMode.contains("RETRO")
                                    val capturePixelWidth = currentPixelSize.captureWidth
                                    val processedBitmap = when {
                                        // Lowest setting (MAX): full camera resolution (still apply matrix palette if in RETRO mode)
                                        capturePixelWidth == null && !isRetroMode -> rawBitmap
                                        capturePixelWidth == null && isRetroMode -> {
                                            PixelArtProcessor.processRetroLcdPhoto(
                                                source = rawBitmap,
                                                pixelWidth = rawBitmap.width,
                                                applyMatrixPalette = true
                                            )
                                        }
                                        else -> {
                                            PixelArtProcessor.processRetroLcdPhoto(
                                                source = rawBitmap,
                                                pixelWidth = capturePixelWidth!!,
                                                applyMatrixPalette = isRetroMode
                                            )
                                        }
                                    }
                                    val savedUri = PixelArtProcessor.saveBitmapToGallery(context, processedBitmap)
                                    capturedPhoto = processedBitmap
                                    isShutterFlashing = false
                                    if (savedUri != null) {
                                        Toast.makeText(context, "Photo saved to Gallery!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Photo saved!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            val timerSecs = timerSecondsList[timerIndex]
                            if (timerSecs > 0 && !isTimerRunning) {
                                isTimerRunning = true
                                coroutineScope.launch {
                                    for (sec in timerSecs downTo 1) {
                                        countdownValue = sec
                                        delay(1000)
                                    }
                                    countdownValue = null
                                    isTimerRunning = false
                                    triggerPhotoCapture()
                                }
                            } else if (!isTimerRunning) {
                                triggerPhotoCapture()
                            }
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
                            text = if (currentMode.contains("RETRO")) "RETRO LCD PHOTO PREVIEW" else "PHOTO PREVIEW",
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
