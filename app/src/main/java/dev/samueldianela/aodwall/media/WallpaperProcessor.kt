package dev.samueldianela.aodwall.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import dev.samueldianela.aodwall.data.FitMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Keeps a high-quality source copy of the chosen photo and bakes the exact portrait bitmap the
 * AOD overlay draws, so the in-app preview and the hooked Always On Display match.
 */
object WallpaperProcessor {
    const val OUT_WIDTH = 1080
    const val OUT_HEIGHT = 2400

    /** Decodes the picked image, downsampled to a memory-friendly source copy. */
    fun decodeSource(context: Context, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE)
            decoder.setMutableRequired(false)
            val longestSide = max(info.size.width, info.size.height)
            decoder.setTargetSampleSize(max(1, longestSide / 2048))
        }
    }

    /** Bakes the 1080x2400 JPEG content: full bleed for Cover, letterboxed for Fit. */
    fun bake(source: Bitmap, mode: FitMode): Bitmap {
        val output = Bitmap.createBitmap(OUT_WIDTH, OUT_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.BLACK)

        val scale = when (mode) {
            FitMode.Cover -> max(
                OUT_WIDTH.toFloat() / source.width,
                OUT_HEIGHT.toFloat() / source.height,
            )
            FitMode.Fit -> min(
                OUT_WIDTH.toFloat() / source.width,
                OUT_HEIGHT.toFloat() / source.height,
            )
        }
        val width = source.width * scale
        val height = source.height * scale
        val left = (OUT_WIDTH - width) / 2f
        val top = (OUT_HEIGHT - height) / 2f
        val destination = Rect(
            left.roundToInt(),
            top.roundToInt(),
            (left + width).roundToInt(),
            (top + height).roundToInt(),
        )
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(source, null, destination, paint)
        return output
    }
}
