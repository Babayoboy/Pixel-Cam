package dev.joshi.pixelcam.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PixelArtProcessor {

    /**
     * Converts a captured photo into an authentic pixelated retro LCD image.
     * 1. Downscales to low-res pixel grid for blocky pixels.
     * 2. Maps luminance to 4-shade Matrix Phosphor Green palette.
     * 3. Upscales with nearest-neighbor scaling.
     * 4. Bakes retro LCD grid lines directly onto the saved image.
     */
    fun processRetroLcdPhoto(
        source: Bitmap,
        pixelWidth: Int = 240,
        applyMatrixPalette: Boolean = true
    ): Bitmap {
        val aspect = source.height.toFloat() / source.width.toFloat()
        val pixelHeight = (pixelWidth * aspect).toInt().coerceAtLeast(1)

        // 1. Downscale with nearest-neighbor interpolation to create pixel blocks
        val lowRes = Bitmap.createScaledBitmap(source, pixelWidth, pixelHeight, false)

        val processedLowRes = if (applyMatrixPalette) {
            val paletteBitmap = lowRes.copy(Bitmap.Config.ARGB_8888, true)
            val pixels = IntArray(pixelWidth * pixelHeight)
            paletteBitmap.getPixels(pixels, 0, pixelWidth, 0, 0, pixelWidth, pixelHeight)

            // 4 Matrix Phosphor Green Shades (LCD monochrome)
            val darkBg = Color.rgb(14, 23, 13)       // #0E170D
            val darkGreen = Color.rgb(51, 82, 30)     // #33521E
            val midGreen = Color.rgb(110, 156, 52)   // #6E9C34
            val brightGreen = Color.rgb(158, 200, 92) // #9EC85C

            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                // Calculate luminance
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

                pixels[i] = when {
                    lum < 0.25f -> darkBg
                    lum < 0.50f -> darkGreen
                    lum < 0.75f -> midGreen
                    else -> brightGreen
                }
            }

            paletteBitmap.setPixels(pixels, 0, pixelWidth, 0, 0, pixelWidth, pixelHeight)
            paletteBitmap
        } else {
            lowRes
        }

        // 2. Upscale back to target resolution with nearest-neighbor scaling for sharp pixel blocks
        val targetWidth = source.width
        val targetHeight = source.height
        val scaledBack = Bitmap.createScaledBitmap(processedLowRes, targetWidth, targetHeight, false)

        // 3. Bake LCD subpixel grid lines onto the image
        val finalBitmap = scaledBack.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(finalBitmap)
        val linePaint = Paint().apply {
            color = Color.argb(45, 0, 0, 0)
            strokeWidth = 2.5f
        }

        val blockSizeX = targetWidth.toFloat() / pixelWidth
        for (x in 0 until pixelWidth) {
            val posX = x * blockSizeX
            canvas.drawLine(posX, 0f, posX, targetHeight.toFloat(), linePaint)
        }

        val blockSizeY = targetHeight.toFloat() / pixelHeight
        for (y in 0 until pixelHeight) {
            val posY = y * blockSizeY
            canvas.drawLine(0f, posY, targetWidth.toFloat(), posY, linePaint)
        }

        return finalBitmap
    }

    fun saveBitmapToStorage(context: Context, bitmap: Bitmap): File {
        val file = File(
            context.cacheDir,
            "PIXELCAM_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
        )
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }
}
