package dev.joshi.pixelcam.utils

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import java.util.Locale
import kotlin.math.roundToInt

data class CameraResolutionOption(
    val label: String,       // e.g. "48MP", "24MP", "12MP", "8MP", "5MP", "2MP"
    val megapixels: Double,  // e.g. 12.0
    val size: Size           // e.g. Size(4000, 3000)
)

object CameraResolutionUtils {

    /**
     * Dynamically queries the device hardware via CameraManager to fetch all JPEG photo resolution
     * options supported by the active camera lens (Back or Front), formatted as MP labels (e.g., 48MP, 12MP, 8MP).
     */
    fun getSupportedResolutions(context: Context, lensFacing: Int): List<CameraResolutionOption> {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return getDefaultFallbackResolutions()

            val targetLensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }

            // Find matching camera ID for selected facing lens
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(CameraCharacteristics.LENS_FACING) == targetLensFacing
            } ?: cameraManager.cameraIdList.firstOrNull() ?: return getDefaultFallbackResolutions()

            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val sizes = map?.getOutputSizes(ImageFormat.JPEG) ?: return getDefaultFallbackResolutions()

            // Group sizes by rounded Megapixels (e.g. 12.0 -> "12MP", 48.0 -> "48MP")
            val options = sizes.map { size ->
                val rawMp = (size.width.toLong() * size.height.toLong()) / 1_000_000.0
                val roundedMp = (rawMp * 10).roundToInt() / 10.0
                val label = if (roundedMp >= 1.0) {
                    "${roundedMp.roundToInt()}MP"
                } else {
                    "${String.format(Locale.US, "%.1f", roundedMp)}MP"
                }
                CameraResolutionOption(
                    label = label,
                    megapixels = roundedMp,
                    size = size
                )
            }
            .groupBy { it.label }
            .map { (_, list) ->
                // Pick the maximum resolution size in each MP bucket
                list.maxByOrNull { it.size.width * it.size.height }!!
            }
            .sortedByDescending { it.megapixels }

            Log.d("CameraResolutionUtils", "Discovered ${options.size} hardware MP resolutions for camera $cameraId: ${options.map { it.label }}")
            return if (options.isNotEmpty()) options else getDefaultFallbackResolutions()
        } catch (e: Exception) {
            Log.e("CameraResolutionUtils", "Error fetching camera resolutions", e)
            return getDefaultFallbackResolutions()
        }
    }

    private fun getDefaultFallbackResolutions(): List<CameraResolutionOption> {
        return listOf(
            CameraResolutionOption("12MP", 12.0, Size(4000, 3000)),
            CameraResolutionOption("8MP", 8.0, Size(3264, 2448)),
            CameraResolutionOption("5MP", 5.0, Size(2560, 1920)),
            CameraResolutionOption("2MP", 2.0, Size(1920, 1080))
        )
    }
}
