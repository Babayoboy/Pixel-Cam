package dev.joshi.pixelcam.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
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
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.joshi.pixelcam.ui.theme.MatrixBg
import dev.joshi.pixelcam.ui.theme.MatrixGreen
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executors

enum class FlashState { OFF, ON, AUTO }
enum class CameraMode { PHOTO, VIDEO, RETRO, PORTRAIT }

@Composable
fun CameraViewfinder(
    modifier: Modifier = Modifier,
    lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    flashState: FlashState = FlashState.OFF,
    zoomRatio: Float = 1.0f,
    exposureIndex: Int = 0,
    isRetroMatrixEnabled: Boolean = true,
    onCameraReady: (Camera, ImageCapture) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
        }
    }

    // Bind Camera Lifecycle
    LaunchedEffect(lensFacing) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build()
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                previewView?.let { pv ->
                    preview.setSurfaceProvider(pv.surfaceProvider)
                }

                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    capture
                )

                camera = boundCamera
                imageCapture = capture
                onCameraReady(boundCamera, capture)
            } catch (e: Exception) {
                Log.e("CameraViewfinder", "Use case binding failed", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    // Update Flash State
    LaunchedEffect(flashState, imageCapture) {
        imageCapture?.flashMode = when (flashState) {
            FlashState.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashState.ON -> ImageCapture.FLASH_MODE_ON
            FlashState.AUTO -> ImageCapture.FLASH_MODE_AUTO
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
    imageCapture: ImageCapture?,
    onPhotoCaptured: (Bitmap) -> Unit
) {
    if (imageCapture == null) return

    val photoFile = File(
        context.cacheDir,
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(System.currentTimeMillis()) + ".jpg"
    )

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                if (bitmap != null) {
                    val rotatedBitmap = fixImageOrientation(bitmap, photoFile.absolutePath)
                    onPhotoCaptured(rotatedBitmap)
                }
            }

            override fun onError(exc: ImageCaptureException) {
                Log.e("CameraViewfinder", "Photo capture failed: ${exc.message}", exc)
            }
        }
    )
}

private fun fixImageOrientation(bitmap: Bitmap, path: String): Bitmap {
    return try {
        val exif = ExifInterface(path)
        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees != 0f) {
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
    } catch (e: Exception) {
        bitmap
    }
}
