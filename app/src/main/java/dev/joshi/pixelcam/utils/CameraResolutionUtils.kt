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
    val label: String,       // e.g. "8MP", "5MP", "3MP", "2MP"
    val megapixels: Double,  // e.g. 8.0
    val size: Size           // e.g. Size(3264, 2448)
)

object CameraResolutionUtils {

    /**
     * Dynamically queries all camera sensors matching the selected lens (Back or Front)
     * via CameraManager to discover all available JPEG output sizes up to the maximum hardware MP
     * (e.g. 8MP for rear camera, 5MP for front camera).
     */
    fun getSupportedResolutions(context: Context, lensFacing: Int): List<CameraResolutionOption> {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return getDefaultFallbackResolutions(lensFacing)

            val targetLensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }

            val matchingIds = cameraManager.cameraIdList.filter { id ->
                try {
                    val characteristics = cameraManager.getCameraCharacteristics(id)
                    characteristics.get(CameraCharacteristics.LENS_FACING) == targetLensFacing
                } catch (_: Exception) {
                    false
                }
            }

            if (matchingIds.isEmpty()) {
                return getDefaultFallbackResolutions(lensFacing)
            }

            // Collect JPEG sizes & sensor pixel arrays from all sensors matching targetLensFacing
            val allSizes = mutableListOf<Size>()

            for (id in matchingIds) {
                try {
                    val characteristics = cameraManager.getCameraCharacteristics(id)
                    val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)
                    if (jpegSizes != null) {
                        allSizes.addAll(jpegSizes)
                    }

                    // Also check Sensor Info Active & Pixel Array Size if reported by HAL
                    val activeArray = characteristics.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                    if (activeArray != null && activeArray.width() > 0 && activeArray.height() > 0) {
                        allSizes.add(Size(activeArray.width(), activeArray.height()))
                    }
                    val pixelArray = characteristics.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                    if (pixelArray != null && pixelArray.width > 0 && pixelArray.height > 0) {
                        allSizes.add(pixelArray)
                    }
                } catch (e: Exception) {
                    Log.e("CameraResolutionUtils", "Error checking camera $id", e)
                }
            }

            if (allSizes.isEmpty()) {
                return getDefaultFallbackResolutions(lensFacing)
            }

            // Group sizes by rounded Megapixels (e.g. 8.0 -> "8MP", 5.0 -> "5MP")
            val options = allSizes.map { size ->
                val rawMp = (size.width.toLong() * size.height.toLong()) / 1_000_000.0
                val roundedMp = (rawMp * 10).roundToInt() / 10.0
                val mpInt = roundedMp.roundToInt()
                val label = if (roundedMp >= 1.0) {
                    "${mpInt}MP"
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
                // Select the maximum size for each MP bucket
                list.maxByOrNull { it.size.width * it.size.height }!!
            }
            .sortedByDescending { it.megapixels }

            Log.d("CameraResolutionUtils", "Discovered ${options.size} MP options for lensFacing=$lensFacing: ${options.map { it.label }}")
            return if (options.isNotEmpty()) options else getDefaultFallbackResolutions(lensFacing)
        } catch (e: Exception) {
            Log.e("CameraResolutionUtils", "Error fetching camera resolutions", e)
            return getDefaultFallbackResolutions(lensFacing)
        }
    }

    private fun getDefaultFallbackResolutions(lensFacing: Int): List<CameraResolutionOption> {
        return if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
            listOf(
                CameraResolutionOption("5MP", 5.0, Size(2560, 1920)),
                CameraResolutionOption("2MP", 2.0, Size(1920, 1080)),
                CameraResolutionOption("1MP", 1.0, Size(1280, 720))
            )
        } else {
            listOf(
                CameraResolutionOption("8MP", 8.0, Size(3264, 2448)),
                CameraResolutionOption("5MP", 5.0, Size(2560, 1920)),
                CameraResolutionOption("2MP", 2.0, Size(1920, 1080))
            )
        }
    }
}
