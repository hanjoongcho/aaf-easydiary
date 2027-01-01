package me.blog.korn123.easydiary.extensions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.domain.model.CustomSymbolCache
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File

/**
 * Creates the icon of a user custom symbol by decoding the picture that backs the symbol (issue #352).
 *
 * The picture is resolved from [CustomSymbolCache], the copy of `custom_symbols` the repository keeps up to date, so
 * a caller does not query the database and works the same on the main thread. The path of a row is relative to the
 * application data directory, the way a diary photo is.
 * Call this from a worker thread: it reads the picture from disk and decodes a bitmap.
 *
 * @return the icon sized [width] x [height], or null when the sequence is not a stored custom symbol, its picture is
 * gone, or the picture cannot be decoded.
 */
fun Context.customSymbolDrawable(
    sequence: Int,
    width: Int,
    height: Int,
): Drawable? {
    if (sequence < SYMBOL_USER_CUSTOM_START || width < 1 || height < 1) return null

    val imagePath = CustomSymbolCache.imagePathOf(sequence) ?: return null
    val filePath = EasyDiaryUtils.getApplicationDataDirectory(this) + imagePath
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

/**
 * The path of the picture of a custom symbol, relative to the application data directory, or an empty string when
 * the sequence is not a stored symbol.
 *
 * A renderer that loads the picture itself (Glide, the remote views of the widget) resolves the path here instead of
 * reading `config.customSymbolPaths`, which held the photos of the easter egg diary before the symbols had a table.
 */
fun Context.customSymbolImagePath(sequence: Int): String =
    if (sequence < SYMBOL_USER_CUSTOM_START) "" else CustomSymbolCache.imagePathOf(sequence).orEmpty()

/**
 * Whether this build can draw a picture for [sequence], the question a caller asks before it gives the symbol a spot
 * of its own (the calendar's day rows).
 *
 * A number below 1 is a diary without a symbol, and a built-in number has a picture only when this flavor maps it to a
 * drawable (the weather and task symbols every flavor has, or the full set of `gmsProd` and `lab`). A custom symbol is
 * drawn only while its row is in [CustomSymbolCache] and the picture file that row names is still in the application
 * data directory, so a deleted symbol or one whose picture went missing leaves nothing to draw. A caller that leaves
 * a gap for the symbol asks here first, so a diary with nothing to draw starts its title at the row's left edge.
 */
fun Context.hasResolvableSymbol(sequence: Int): Boolean {
    if (sequence < 1) return false
    if (sequence < SYMBOL_USER_CUSTOM_START) {
        return FlavorUtils.sequenceToSymbolResourceId(sequence) > 0
    }
    val imagePath = customSymbolImagePath(sequence)
    if (imagePath.isEmpty()) return false
    return File(EasyDiaryUtils.getApplicationDataDirectory(this) + imagePath).isFile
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
