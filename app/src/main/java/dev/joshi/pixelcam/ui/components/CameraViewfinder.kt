package dev.joshi.pixelcam.ui.components

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.joshi.pixelcam.ui.theme.LocalPixelPalette
import dev.joshi.pixelcam.utils.PixelArtProcessor
import dev.joshi.pixelcam.utils.RetroCameraEffect
import dev.joshi.pixelcam.utils.RetroSurfaceProcessor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class FlashState { OFF, ON, AUTO }
enum class CameraMode { PHOTO, VIDEO, RETRO }

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun CameraViewfinder(
    modifier: Modifier = Modifier,
    lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    flashState: FlashState = FlashState.OFF,
    zoomRatio: Float = 1.0f,
    exposureIndex: Int = 0,
    isHdrOn: Boolean = true,
    shutterSpeedNs: Long? = null,
    isoValue: Int? = null,
    wbModeLabel: String = "WB AUTO",
    isRetroMatrixEnabled: Boolean = true,
    isVideoMode: Boolean = false,
    livePixelWidth: Int? = 140,
    focusRequest: Pair<Offset, Int>? = null,
    greenTintLevel: Int = 10,
    onCameraReady: (Camera, ImageCapture?, VideoCapture<Recorder>?) -> Unit = { _, _, _ -> },
    onHardwareHdrSupportChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalPixelPalette.current

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    var liveRetroBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var retroProcessor by remember { mutableStateOf<RetroSurfaceProcessor?>(null) }

    val executor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            retroProcessor?.release()
            retroProcessor = null
            executor.shutdown()
            analysisExecutor.shutdown()
        }
    }

    // Keep live GPU video shader params in sync without rebinding camera
    LaunchedEffect(isRetroMatrixEnabled, livePixelWidth, greenTintLevel, retroProcessor) {
        retroProcessor?.apply {
            applyMatrixPalette = isRetroMatrixEnabled
            pixelColumns = (livePixelWidth ?: 0).toFloat()
            greenTintStrength = greenTintLevel.coerceIn(0, 10) / 10f
        }
    }

    // Bind Camera Lifecycle dynamically based on previewView, photo vs video mode, live retro filter, and pixel size
    LaunchedEffect(previewView, lensFacing, isVideoMode, isRetroMatrixEnabled, livePixelWidth) {
        if (!isRetroMatrixEnabled && livePixelWidth == null) {
            liveRetroBitmap = null
        }
        val pv = previewView ?: return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                retroProcessor?.release()
                retroProcessor = null
                preview.setSurfaceProvider(pv.surfaceProvider)

                val useGpuVideoEffect = isVideoMode && (isRetroMatrixEnabled || livePixelWidth != null)

                // ImageAnalysis for Real-Time Live Pixelated / Retro Matrix Viewfinder Preview (photo modes)
                val shouldAnalyzeLive = !useGpuVideoEffect && (isRetroMatrixEnabled || livePixelWidth != null)
                val imageAnalysis = if (shouldAnalyzeLive) {
                    ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build().also { analysis ->
                            var isProcessing = false
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                if (isProcessing) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                isProcessing = true
                                try {
                                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                    val bmp = imageProxy.toBitmap()
                                    val matrix = Matrix().apply {
                                        postRotate(rotationDegrees.toFloat())
                                        if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                            postScale(-1f, 1f)
                                        }
                                    }
                                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                                    if (rotated !== bmp) bmp.recycle()
                                    val targetLiveWidth = livePixelWidth ?: rotated.width.coerceAtMost(240)
                                    val liveAspect = rotated.height.toFloat() / rotated.width.coerceAtLeast(1).toFloat()
                                    val targetLiveHeight = (targetLiveWidth * liveAspect).toInt().coerceAtLeast(1)
                                    val retroFrame = PixelArtProcessor.processRetroLcdPhoto(
                                        source = rotated,
                                        pixelWidth = targetLiveWidth,
                                        applyMatrixPalette = isRetroMatrixEnabled,
                                        targetWidth = targetLiveWidth,
                                        targetHeight = targetLiveHeight,
                                        bakeGridLines = false
                                    )
                                    if (retroFrame !== rotated) rotated.recycle()
                                    ContextCompat.getMainExecutor(context).execute {
                                        liveRetroBitmap = retroFrame
                                    }
                                } catch (e: Exception) {
                                    Log.e("CameraViewfinder", "Error analyzing live frame", e)
                                } finally {
                                    imageProxy.close()
                                    isProcessing = false
                                }
                            }
                        }
                } else {
                    liveRetroBitmap = null
                    null
                }

                if (isVideoMode) {
                    val qualitySelector = QualitySelector.from(
                        Quality.HIGHEST,
                        FallbackStrategy.higherQualityOrLowerThan(Quality.SD)
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .build()
                    val vCapture = VideoCapture.withOutput(recorder)

                    val boundCamera = if (useGpuVideoEffect) {
                        val processor = RetroSurfaceProcessor(
                            applyMatrixPalette = isRetroMatrixEnabled,
                            pixelColumns = (livePixelWidth ?: 0).toFloat(),
                            greenTintStrength = greenTintLevel.coerceIn(0, 10) / 10f
                        )
                        retroProcessor = processor
                        val effect = RetroCameraEffect(processor)
                        val useCaseGroup = UseCaseGroup.Builder()
                            .addUseCase(preview)
                            .addUseCase(vCapture)
                            .addEffect(effect)
                            .build()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            useCaseGroup
                        )
                    } else {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            vCapture
                        )
                    }
                    camera = boundCamera
                    imageCapture = null
                    videoCapture = vCapture
                    onCameraReady(boundCamera, null, vCapture)
                } else {
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val boundCamera = if (imageAnalysis != null) {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            capture,
                            imageAnalysis
                        )
                    } else {
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview,
                            capture
                        )
                    }
                    camera = boundCamera
                    imageCapture = capture
                    videoCapture = null
                    onCameraReady(boundCamera, capture, null)
                }
            } catch (e: Exception) {
                Log.e("CameraViewfinder", "Use case binding failed for isVideoMode=$isVideoMode", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Update Flash State & Torch
    LaunchedEffect(flashState, camera, imageCapture) {
        imageCapture?.flashMode = when (flashState) {
            FlashState.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashState.ON -> ImageCapture.FLASH_MODE_ON
            FlashState.AUTO -> ImageCapture.FLASH_MODE_AUTO
        }
        val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
        if (hasFlash) {
            try {
                when (flashState) {
                    FlashState.ON -> camera?.cameraControl?.enableTorch(true)
                    FlashState.OFF -> camera?.cameraControl?.enableTorch(false)
                    FlashState.AUTO -> camera?.cameraControl?.enableTorch(false)
                }
            } catch (e: Exception) {
                Log.e("CameraViewfinder", "Failed to set torch mode", e)
            }
        }
    }

    // Update Zoom Ratio
    LaunchedEffect(zoomRatio, camera) {
        camera?.cameraControl?.setZoomRatio(zoomRatio)
    }

    // Trigger Tap-to-Focus & Metering
    LaunchedEffect(focusRequest, camera, previewView) {
        val request = focusRequest ?: return@LaunchedEffect
        val cam = camera ?: return@LaunchedEffect
        val pv = previewView ?: return@LaunchedEffect
        try {
            val offset = request.first
            val meteringPoint = pv.meteringPointFactory.createPoint(offset.x, offset.y)
            val action = FocusMeteringAction.Builder(
                meteringPoint,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
            )
                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                .build()
            cam.cameraControl.startFocusAndMetering(action)
        } catch (e: Exception) {
            Log.e("CameraViewfinder", "Tap-to-focus failed", e)
        }
    }

    // Update Exposure Compensation with hardware step conversion (active in AE auto mode)
    LaunchedEffect(exposureIndex, shutterSpeedNs, isoValue, camera) {
        val isManualExposure = shutterSpeedNs != null || isoValue != null
        if (isManualExposure) return@LaunchedEffect
        camera?.let { cam ->
            try {
                val exposureState = cam.cameraInfo.exposureState
                if (exposureState.isExposureCompensationSupported) {
                    val range = exposureState.exposureCompensationRange
                    val step = exposureState.exposureCompensationStep
                    val stepValue = if (step.denominator != 0) {
                        step.numerator.toFloat() / step.denominator.toFloat()
                    } else {
                        1.0f
                    }
                    val targetIndex = (exposureIndex.toFloat() / stepValue).toInt()
                        .coerceIn(range.lower, range.upper)
                    cam.cameraControl.setExposureCompensationIndex(targetIndex)
                }
            } catch (e: Exception) {
                Log.e("CameraViewfinder", "Failed to set exposure compensation", e)
            }
        }
    }

    // Apply Camera2 manual controls: HDR, Shutter Speed, ISO, and White Balance
    LaunchedEffect(isHdrOn, shutterSpeedNs, isoValue, wbModeLabel, camera) {
        val cam = camera ?: return@LaunchedEffect
        try {
            val c2Info = Camera2CameraInfo.from(cam.cameraInfo)
            val c2Control = Camera2CameraControl.from(cam.cameraControl)

            val capabilities = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            val supportsManualSensor = capabilities?.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            ) == true

            val sceneModes = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_SCENE_MODES)
            val supportsHdrScene = sceneModes?.contains(CameraCharacteristics.CONTROL_SCENE_MODE_HDR) == true
            onHardwareHdrSupportChanged(supportsHdrScene)

            val awbModes = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
            val exposureRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            val isoRange = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val tonemapModes = c2Info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)

            val optionsBuilder = CaptureRequestOptions.Builder()

            // 1. White Balance
            val requestedAwb = when (wbModeLabel) {
                "WB DAY" -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                "WB CLOUD" -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                "WB TUNG" -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                else -> CaptureRequest.CONTROL_AWB_MODE_AUTO
            }
            val effectiveAwb = if (awbModes != null && awbModes.contains(requestedAwb)) {
                requestedAwb
            } else {
                CaptureRequest.CONTROL_AWB_MODE_AUTO
            }
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, effectiveAwb)

            // 2. Shutter Speed & ISO (requires CONTROL_AE_MODE_OFF + MANUAL_SENSOR)
            val wantsManualExposure = shutterSpeedNs != null || isoValue != null
            if (wantsManualExposure && supportsManualSensor) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_OFF
                )
                val targetExposureNs = shutterSpeedNs ?: 8_000_000L // default 1/125s if only ISO is manual
                val clampedExposure = if (exposureRange != null) {
                    targetExposureNs.coerceIn(exposureRange.lower, exposureRange.upper)
                } else {
                    targetExposureNs
                }
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_EXPOSURE_TIME,
                    clampedExposure
                )

                val targetIso = isoValue ?: 400 // sensible mid ISO if only shutter is manual
                val clampedIso = if (isoRange != null) {
                    targetIso.coerceIn(isoRange.lower, isoRange.upper)
                } else {
                    targetIso
                }
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.SENSOR_SENSITIVITY,
                    clampedIso
                )
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON
                )
            }

            // 3. HDR (scene mode + tone mapping when not overriding AE manually)
            if (isHdrOn && supportsHdrScene && !(wantsManualExposure && supportsManualSensor)) {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_MODE,
                    CaptureRequest.CONTROL_MODE_USE_SCENE_MODE
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_SCENE_MODE,
                    CaptureRequest.CONTROL_SCENE_MODE_HDR
                )
                if (tonemapModes?.contains(CaptureRequest.TONEMAP_MODE_HIGH_QUALITY) == true) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.TONEMAP_MODE,
                        CaptureRequest.TONEMAP_MODE_HIGH_QUALITY
                    )
                }
            } else {
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_MODE,
                    CaptureRequest.CONTROL_MODE_AUTO
                )
                optionsBuilder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_SCENE_MODE,
                    CaptureRequest.CONTROL_SCENE_MODE_DISABLED
                )
                if (tonemapModes?.contains(CaptureRequest.TONEMAP_MODE_FAST) == true && !isHdrOn) {
                    optionsBuilder.setCaptureRequestOption(
                        CaptureRequest.TONEMAP_MODE,
                        CaptureRequest.TONEMAP_MODE_FAST
                    )
                }
            }

            c2Control.setCaptureRequestOptions(optionsBuilder.build())
            Log.d(
                "CameraViewfinder",
                "Applied Camera2 options: hdr=$isHdrOn(hw=$supportsHdrScene) shutter=$shutterSpeedNs iso=$isoValue manual=$supportsManualSensor wb=$wbModeLabel"
            )
        } catch (e: Exception) {
            Log.e("CameraViewfinder", "Failed to apply Camera2 capture request options", e)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).also { pv ->
                    pv.scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = pv
                }
            }
        )

        // REAL-TIME LIVE PIXELATED / RETRO MATRIX PREVIEW LAYER (photo modes; video modes use GPU CameraEffect)
        if (!isVideoMode && (isRetroMatrixEnabled || livePixelWidth != null) && liveRetroBitmap != null) {
            Image(
                bitmap = liveRetroBitmap!!.asImageBitmap(),
                contentDescription = "Live Retro Matrix Preview",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.None
            )
        }

        if (isRetroMatrixEnabled && !isVideoMode) {
            val tintAlpha = 0.04f + (greenTintLevel.coerceIn(0, 10) / 10f) * 0.14f
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = palette.fg.copy(alpha = tintAlpha),
                    blendMode = BlendMode.Screen
                )
            }
        }
    }
}

fun capturePhoto(
    context: Context,
    lensFacing: Int,
    imageCapture: ImageCapture?,
    onPhotoCaptured: (Bitmap) -> Unit
) {
    if (imageCapture == null) {
        Log.e("CameraViewfinder", "capturePhoto failed: imageCapture is null")
        return
    }

    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(imageProxy: ImageProxy) {
                try {
                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                    val bitmap = imageProxy.toBitmap()
                    val matrix = Matrix()
                    matrix.postRotate(rotationDegrees.toFloat())
                    if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        matrix.postScale(-1f, 1f)
                    }
                    val rotatedBitmap = Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                    )
                    onPhotoCaptured(rotatedBitmap)
                } catch (e: Exception) {
                    Log.e("CameraViewfinder", "Error processing captured image", e)
                } finally {
                    imageProxy.close()
                }
            }

            override fun onError(exc: ImageCaptureException) {
                Log.e("CameraViewfinder", "Photo capture failed: ${exc.message}", exc)
            }
        }
    )
}

fun startVideoRecording(
    context: Context,
    videoCapture: VideoCapture<Recorder>?,
    onRecordingFinished: (Uri?) -> Unit
): Recording? {
    if (videoCapture == null) {
        Log.e("CameraViewfinder", "startVideoRecording failed: videoCapture is null")
        return null
    }

    val filename = "PIXELCAM_VID_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.mp4"
    val contentValues = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, filename)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/PixelCam")
        }
    }

    val mediaStoreOutputOptions = MediaStoreOutputOptions.Builder(
        context.contentResolver,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    ).setContentValues(contentValues).build()

    val pendingRecording = videoCapture.output
        .prepareRecording(context, mediaStoreOutputOptions)

    val recordingWithAudio = if (ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    ) {
        try {
            pendingRecording.withAudioEnabled()
        } catch (e: Exception) {
            Log.w("CameraViewfinder", "Could not enable audio recording", e)
            pendingRecording
        }
    } else {
        pendingRecording
    }

    return try {
        recordingWithAudio.start(ContextCompat.getMainExecutor(context)) { recordEvent ->
            when (recordEvent) {
                is VideoRecordEvent.Finalize -> {
                    if (!recordEvent.hasError()) {
                        val uri = recordEvent.outputResults.outputUri
                        Log.d("CameraViewfinder", "Video recorded successfully: $uri")
                        try {
                            val projection = arrayOf(MediaStore.Video.Media.DATA)
                            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                                if (cursor.moveToFirst()) {
                                    val colIdx = cursor.getColumnIndex(MediaStore.Video.Media.DATA)
                                    if (colIdx != -1) {
                                        val path = cursor.getString(colIdx)
                                        if (!path.isNullOrEmpty()) {
                                            MediaScannerConnection.scanFile(context.applicationContext, arrayOf(path), null, null)
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.w("CameraViewfinder", "MediaScanner video scan failed", e)
                        }
                        onRecordingFinished(uri)
                    } else {
                        Log.e("CameraViewfinder", "Video recording failed with error code: ${recordEvent.error}")
                        onRecordingFinished(null)
                    }
                }
            }
        }
    } catch (e: Exception) {
        Log.e("CameraViewfinder", "Failed to start video recording", e)
        null
    }
}
