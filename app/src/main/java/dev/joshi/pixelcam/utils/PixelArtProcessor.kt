package dev.joshi.pixelcam.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

object PixelArtProcessor {

    // 4 Matrix Phosphor Green Shades (precomputed constants)
    private val DARK_BG = Color.rgb(14, 23, 13)        // #0E170D
    private val DARK_GREEN = Color.rgb(51, 82, 30)     // #33521E
    private val MID_GREEN = Color.rgb(110, 156, 52)    // #6E9C34
    private val BRIGHT_GREEN = Color.rgb(158, 200, 92) // #9EC85C

    // Integer luminance thresholds matching 0.18, 0.38, 0.62 on a 0..255 scale
    private const val LUM_T1 = 46
    private const val LUM_T2 = 97
    private const val LUM_T3 = 158

    // Precomputed shadow-lift / highlight-compression LUT for software HDR
    private val HDR_LUT = IntArray(256) { v ->
        val norm = v / 255.0
        val lifted = norm.pow(0.86).toFloat()
        val rolled = if (lifted > 0.72f) 0.72f + (lifted - 0.72f) * 0.78f else lifted
        (rolled * 255f).toInt().coerceIn(0, 255)
    }

    private val gridLinePaint = Paint().apply {
        color = Color.argb(28, 0, 0, 0)
        strokeWidth = 1.5f
    }

    /**
     * Converts a captured photo into a pixelated retro LCD image.
     * Optimized to minimize bitmap allocations, use integer luminance math,
     * batch grid line drawing, and recycle intermediate bitmaps immediately.
     */
    fun processRetroLcdPhoto(
        source: Bitmap,
        pixelWidth: Int = 240,
        applyMatrixPalette: Boolean = true,
        targetWidth: Int = source.width,
        targetHeight: Int = source.height,
        bakeGridLines: Boolean = true
    ): Bitmap {
        val safePixelWidth = pixelWidth.coerceAtLeast(1)
        val aspect = source.height.toFloat() / source.width.coerceAtLeast(1).toFloat()
        val pixelHeight = (safePixelWidth * aspect).toInt().coerceAtLeast(1)

        // 1. Downscale with nearest-neighbor interpolation
        val lowRes = source.scale(safePixelWidth, pixelHeight, false)

        // Ensure mutable bitmap for in-place palette mapping (avoid unnecessary copy)
        val processedLowRes = if (applyMatrixPalette) {
            val mutable = if (lowRes.isMutable && lowRes.config == Bitmap.Config.ARGB_8888) {
                lowRes
            } else {
                lowRes.copy(Bitmap.Config.ARGB_8888, true).also {
                    if (lowRes !== source) lowRes.recycle()
                }
            }

            val pixels = IntArray(safePixelWidth * pixelHeight)
            mutable.getPixels(pixels, 0, safePixelWidth, 0, 0, safePixelWidth, pixelHeight)

            for (i in pixels.indices) {
                val p = pixels[i]
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                // Fast fixed-point luminance: (0.299*256 ≈ 77, 0.587*256 ≈ 150, 0.114*256 ≈ 29)
                val lum = (77 * r + 150 * g + 29 * b) shr 8

                pixels[i] = when {
                    lum < LUM_T1 -> DARK_BG
                    lum < LUM_T2 -> DARK_GREEN
                    lum < LUM_T3 -> MID_GREEN
                    else -> BRIGHT_GREEN
                }
            }

            mutable.setPixels(pixels, 0, safePixelWidth, 0, 0, safePixelWidth, pixelHeight)
            mutable
        } else {
            lowRes
        }

        // Fast path for live preview: let GPU handle nearest-neighbor upscaling
        if (targetWidth == safePixelWidth && targetHeight == pixelHeight && !bakeGridLines) {
            return processedLowRes
        }

        // 2. Upscale back to target resolution with nearest-neighbor scaling
        val scaledBack = if (processedLowRes.width != targetWidth || processedLowRes.height != targetHeight) {
            processedLowRes.scale(targetWidth, targetHeight, false).also {
                if (processedLowRes !== source && processedLowRes !== it) {
                    processedLowRes.recycle()
                }
            }
        } else {
            processedLowRes
        }

        if (!bakeGridLines) {
            return scaledBack
        }

        // 3. Bake LCD subpixel grid lines onto the image in a single batched drawLines call
        val finalBitmap = if (scaledBack.isMutable && scaledBack.config == Bitmap.Config.ARGB_8888) {
            scaledBack
        } else {
            scaledBack.copy(Bitmap.Config.ARGB_8888, true).also {
                if (scaledBack !== source && scaledBack !== it) {
                    scaledBack.recycle()
                }
            }
        }

        val canvas = Canvas(finalBitmap)
        val totalLines = safePixelWidth + pixelHeight
        val lines = FloatArray(totalLines * 4)
        var idx = 0

        val blockSizeX = targetWidth.toFloat() / safePixelWidth
        val hFloat = targetHeight.toFloat()
        for (x in 0 until safePixelWidth) {
            val posX = x * blockSizeX
            lines[idx++] = posX
            lines[idx++] = 0f
            lines[idx++] = posX
            lines[idx++] = hFloat
        }

        val blockSizeY = targetHeight.toFloat() / pixelHeight
        val wFloat = targetWidth.toFloat()
        for (y in 0 until pixelHeight) {
            val posY = y * blockSizeY
            lines[idx++] = 0f
            lines[idx++] = posY
            lines[idx++] = wFloat
            lines[idx++] = posY
        }

        canvas.drawLines(lines, gridLinePaint)
        return finalBitmap
    }

    /**
     * Subtle software HDR tone-mapping fallback for devices whose Camera2 HAL
     * does not advertise CONTROL_SCENE_MODE_HDR.
     */
    fun applySoftwareHdr(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val output = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = p and 0xFF000000.toInt()
            val r = HDR_LUT[(p shr 16) and 0xFF]
            val g = HDR_LUT[(p shr 8) and 0xFF]
            val b = HDR_LUT[p and 0xFF]
            pixels[i] = a or (r shl 16) or (g shl 8) or b
        }

        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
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
                try {
                    val projection = arrayOf(MediaStore.Images.Media.DATA)
                    resolver.query(u, projection, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val colIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                            if (colIdx != -1) {
                                val path = cursor.getString(colIdx)
                                if (!path.isNullOrEmpty()) {
                                    MediaScannerConnection.scanFile(
                                        context.applicationContext,
                                        arrayOf(path),
                                        null,
                                        null
                                    )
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
