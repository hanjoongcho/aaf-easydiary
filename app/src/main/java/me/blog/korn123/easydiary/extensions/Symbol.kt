package me.blog.korn123.easydiary.extensions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.utils.EasyDiaryUtils

/**
 * Creates the icon of a user custom symbol by decoding the photo that backs the symbol.
 *
 * A custom symbol stores its image as an attached photo of the easter egg diary, so the file path is
 * resolved the same way as `FlavorUtils.initWeatherView` resolves it.
 * Call this from a worker thread: it reads the photo from disk and decodes a bitmap.
 *
 * @return the icon sized [width] x [height], or null when the sequence is not a custom symbol,
 * the custom symbol feature is turned off, the sequence has no matching photo,
 * or the photo cannot be decoded.
 */
fun Context.customSymbolDrawable(
    sequence: Int,
    width: Int,
    height: Int,
): Drawable? {
    if (sequence < SYMBOL_USER_CUSTOM_START || width < 1 || height < 1) return null
    if (!config.enableDebugMode) return null

    val targetIndex = sequence - SYMBOL_USER_CUSTOM_START
    val photoUris = config.customSymbolPaths
    if (photoUris.size <= targetIndex) return null

    val filePath = EasyDiaryUtils.getApplicationDataDirectory(this) + photoUris[targetIndex].getFilePath()
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        if (bounds.outWidth < 1 || bounds.outHeight < 1) return null

        val options = BitmapFactory.Options().apply { inSampleSize = bounds.sampleSizeFor(width, height) }
        val decoded = BitmapFactory.decodeFile(filePath, options) ?: return null
        val scaled = Bitmap.createScaledBitmap(decoded.cropCenter(), width, height, true)
        if (scaled !== decoded) decoded.recycle()
        // A decoded file keeps the density stored in its metadata, which would make BitmapDrawable
        // scale the icon again. Pin it to the screen density so the icon keeps the requested px size.
        scaled.density = resources.displayMetrics.densityDpi
        BitmapDrawable(resources, scaled)
    } catch (e: OutOfMemoryError) {
        null
    } catch (e: Exception) {
        null
    }
}

private fun BitmapFactory.Options.sampleSizeFor(
    width: Int,
    height: Int,
): Int {
    var sampleSize = 1
    while (outWidth / (sampleSize * 2) >= width && outHeight / (sampleSize * 2) >= height) {
        sampleSize *= 2
    }
    return sampleSize
}
