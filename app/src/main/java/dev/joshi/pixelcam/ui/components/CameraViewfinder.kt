package dev.joshi.pixelcam.ui.components

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.joshi.pixelcam.ui.theme.MatrixBg
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

enum class FlashState { OFF, ON, AUTO }
enum class CameraMode { PHOTO, VIDEO, RETRO }

@Composable
fun CameraViewfinder(
    modifier: Modifier = Modifier,
    lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    flashState: FlashState = FlashState.OFF,
    zoomRatio: Float = 1.0f,
    exposureIndex: Int = 0,
    isRetroMatrixEnabled: Boolean = true,
    isVideoMode: Boolean = false,
    targetResolutionSize: Size? = null,
    onCameraReady: (Camera, ImageCapture?, VideoCapture<Recorder>?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    // Bind Camera Lifecycle dynamically based on photo vs video mode & resolution
    LaunchedEffect(lensFacing, isVideoMode, targetResolutionSize) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                previewView?.let { pv ->
                    preview.setSurfaceProvider(pv.surfaceProvider)
                }

                if (isVideoMode) {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HIGHEST))
                        .build()
                    val vCapture = VideoCapture.withOutput(recorder)

                    val boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        vCapture
                    )
                    camera = boundCamera
                    imageCapture = null
                    videoCapture = vCapture
                    onCameraReady(boundCamera, null, vCapture)
                } else {
                    val captureBuilder = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)

                    if (targetResolutionSize != null) {
                        @Suppress("DEPRECATION")
                        captureBuilder.setTargetResolution(targetResolutionSize)
                    }

                    val capture = captureBuilder.build()

                    val boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        capture
                    )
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

    // Update Exposure Compensation
    LaunchedEffect(exposureIndex, camera) {
        camera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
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

        if (isRetroMatrixEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Matrix phosphor green overlay layer
                drawRect(
                    color = MatrixBg.copy(alpha = 0.35f)
                )
                drawRect(
                    color = MatrixGreen.copy(alpha = 0.22f),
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
        pendingRecording.withAudioEnabled()
    } else {
        pendingRecording
    }

    return recordingWithAudio.start(ContextCompat.getMainExecutor(context)) { recordEvent ->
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
}
