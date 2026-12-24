package dev.joshi.pixelcam.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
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
        applyMatrixPalette: Boolean = true,
        targetWidth: Int = source.width,
        targetHeight: Int = source.height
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
                    lum < 0.18f -> darkBg
                    lum < 0.38f -> darkGreen
                    lum < 0.62f -> midGreen
                    else -> brightGreen
                }
            }

            paletteBitmap.setPixels(pixels, 0, pixelWidth, 0, 0, pixelWidth, pixelHeight)
            paletteBitmap
        } else {
            lowRes
        }

        // 2. Upscale back to target output resolution with nearest-neighbor scaling for sharp pixel blocks
        val scaledBack = Bitmap.createScaledBitmap(processedLowRes, targetWidth, targetHeight, false)

        // 3. Bake LCD subpixel grid lines onto the image
        val finalBitmap = scaledBack.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(finalBitmap)
        val linePaint = Paint().apply {
            color = Color.argb(28, 0, 0, 0)
            strokeWidth = 1.5f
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

    /**
     * Saves the processed photo into the device's public MediaStore Pictures/PixelCam directory,
     * making it immediately visible in the phone's Gallery / Photos app.
     */
    fun saveBitmapToGallery(context: Context, bitmap: Bitmap): Uri? {
        val filename = "PIXELCAM_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PixelCam")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        return try {
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

            uri?.let { u ->
                resolver.openOutputStream(u)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(u, contentValues, null, null)
                }
                // Notify MediaScanner so gallery updates instantly
                try {
                    val projection = arrayOf(MediaStore.Images.Media.DATA)
                    resolver.query(u, projection, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val colIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                            if (colIdx != -1) {
                                val path = cursor.getString(colIdx)
                                if (!path.isNullOrEmpty()) {
                                    MediaScannerConnection.scanFile(context.applicationContext, arrayOf(path), null, null)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("PixelArtProcessor", "MediaScanner scan failed", e)
                }
            }
            Log.d("PixelArtProcessor", "Photo successfully saved to MediaStore: $uri")
            uri
        } catch (e: Exception) {
            Log.e("PixelArtProcessor", "Error saving photo to gallery", e)
            null
        }
    }
}
