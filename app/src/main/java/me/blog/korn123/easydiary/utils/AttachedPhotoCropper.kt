package me.blog.korn123.easydiary.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import me.blog.korn123.easydiary.domain.model.AttachedPhotoCrop
import me.blog.korn123.easydiary.domain.model.NormalizedCropRect
import me.blog.korn123.easydiary.extensions.applyExifOrientation
import me.blog.korn123.easydiary.helper.MIME_TYPE_JPEG
import me.blog.korn123.easydiary.helper.MIME_TYPE_PNG
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max

/**
 * The bitmap and file work behind the attached photo crop of the photo viewer.
 *
 * The crop arithmetic itself lives in [AttachedPhotoCrop]; this object turns a stored diary photo into the preview
 * the crop dialog shows and cuts the chosen area out of the full resolution picture into a new diary photo file.
 *
 * The saved picture keeps the repository's format rule (`EasyDiaryUtils.writeDownSampledImage`): a GIF is never
 * cropped, a picture whose pixels may be transparent is written as PNG when the cropped area actually has a
 * transparent pixel (so alpha survives and an opaque PNG does not bloat), and everything else is written as JPEG at
 * [EasyDiaryUtils.PHOTO_QUALITY].
 *
 * The manual rotation of the crop dialog (0° / 90° / 180° / 270° clockwise) is applied with the same [rotate] step
 * to the preview shown in the dialog and to the full resolution source before the crop rectangle is measured, so the
 * saved picture is the turned picture the user framed.
 */
object AttachedPhotoCropper {
    /**
     * The longest side the preview decoded for the crop dialog may have.
     *
     * The crop is applied from the full resolution decode, so the preview only has to stay sharp on a phone screen
     * without holding a 12MP bitmap in memory while the user drags the crop box.
     */
    const val PREVIEW_MAX_SIZE: Int = 2048

    /** How often a full resolution decode that ran out of memory is retried, each time at half the resolution. */
    private const val FULL_DECODE_ATTEMPTS: Int = 3

    /** Whether [sourceFile] is a GIF (`GIF87a` / `GIF89a`), which the crop never touches so its animation survives. */
    fun isGif(sourceFile: File): Boolean = CustomSymbolImageFile.isGif(sourceFile)

    /**
     * The width and height of [sourceFile] as it is shown upright (EXIF orientation applied), or null when the file
     * is not a readable picture.
     */
    fun readUprightSize(sourceFile: File): Pair<Int, Int>? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        if (bounds.outWidth < 1 || bounds.outHeight < 1) return null
        return if (exifOrientationSwapsAxes(sourceFile)) {
            bounds.outHeight to bounds.outWidth
        } else {
            bounds.outWidth to bounds.outHeight
        }
    }

    /**
     * Decodes [sourceFile] upright (EXIF orientation applied) at most [PREVIEW_MAX_SIZE] on its longest side, for the
     * crop dialog to draw.
     *
     * @throws IOException when the picture cannot be decoded.
     */
    fun decodePreviewUpright(sourceFile: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        if (bounds.outWidth < 1 || bounds.outHeight < 1) throw IOException("Not a picture: ${sourceFile.name}")
        var sampleSize = 1
        var longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / sampleSize > PREVIEW_MAX_SIZE) sampleSize *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
            BitmapFactory.decodeFile(sourceFile.absolutePath, options)
                ?: throw IOException("Cannot decode ${sourceFile.name}")
        val upright = decoded.applyExifOrientation(sourceFile.absolutePath)
        if (upright !== decoded) decoded.recycle()
        return upright
    }

    /**
     * Turns [bitmap] clockwise by [rotationDegrees] (a multiple of 90°, wrapped by
     * [AttachedPhotoCrop.normalizeRotation]).
     *
     * A rotation of 0° returns [bitmap] itself; any other turn returns a new bitmap of the swapped width and height
     * and leaves [bitmap] to the caller. The crop dialog turns its preview with this call and [cropAndSave] turns
     * the full resolution source with the same call, so the preview and the saved file have the same orientation.
     */
    fun rotate(
        bitmap: Bitmap,
        rotationDegrees: Int,
    ): Bitmap {
        val degrees = AttachedPhotoCrop.normalizeRotation(rotationDegrees)
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Turns [sourceFile] upright and then clockwise by [rotationDegrees], cuts [crop] (normalized on the turned
     * picture) out of its full resolution decode and writes the result to the new file [destFile].
     *
     * The source file is never modified: the crop is written to its own file so canceling the diary edit leaves the
     * stored entry and its original photo untouched.
     *
     * @return the mime type of the file that was written: [MIME_TYPE_PNG] when the cropped area keeps transparency,
     * [MIME_TYPE_JPEG] otherwise.
     * @throws IOException when the picture cannot be decoded or written.
     */
    fun cropAndSave(
        sourceFile: File,
        destFile: File,
        crop: NormalizedCropRect,
        rotationDegrees: Int = 0,
    ): String {
        val rotated = decodeFullUpright(sourceFile, rotationDegrees)
        try {
            val pixelRect = AttachedPhotoCrop.toPixelRect(rotated.width, rotated.height, crop)
            val cropped =
                if (pixelRect.width == rotated.width && pixelRect.height == rotated.height) {
                    rotated
                } else {
                    Bitmap.createBitmap(rotated, pixelRect.left, pixelRect.top, pixelRect.width, pixelRect.height)
                }
            try {
                // The alpha flag of the decode says whether the source could be transparent at all, and a JPEG
                // decode is opaque; only then is the crop worth scanning for a transparent pixel.
                val mayBeTransparent = rotated.hasAlpha()
                val hasTransparentPixel = mayBeTransparent && with(EasyDiaryUtils) { cropped.hasTransparentPixel() }
                val format =
                    when {
                        hasTransparentPixel -> Bitmap.CompressFormat.PNG
                        else -> Bitmap.CompressFormat.JPEG
                    }
                try {
                    destFile.parentFile?.mkdirs()
                    val written =
                        FileOutputStream(destFile).use { output ->
                            cropped.compress(format, EasyDiaryUtils.PHOTO_QUALITY, output)
                        }
                    if (!written) throw IOException("Cannot encode ${destFile.name}")
                } catch (e: Throwable) {
                    // A half written picture would be a file without the photo entry that names it.
                    destFile.delete()
                    throw e
                }
                return if (format == Bitmap.CompressFormat.PNG) MIME_TYPE_PNG else MIME_TYPE_JPEG
            } finally {
                if (cropped !== rotated) cropped.recycle()
            }
        } finally {
            rotated.recycle()
        }
    }

    /**
     * Decodes [sourceFile] at its full resolution, upright and turned clockwise by [rotationDegrees], and retries at
     * half the resolution when the decode or the rotation runs out of memory, so one very large photo cannot take the
     * app down while leaving every other photo at full quality.
     */
    private fun decodeFullUpright(
        sourceFile: File,
        rotationDegrees: Int,
    ): Bitmap {
        var sampleSize = 1
        var attempt = 0
        var lastOutOfMemory: OutOfMemoryError? = null
        while (attempt < FULL_DECODE_ATTEMPTS) {
            attempt++
            try {
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded =
                    BitmapFactory.decodeFile(sourceFile.absolutePath, options)
                        ?: throw IOException("Cannot decode ${sourceFile.name}")
                val upright = decoded.applyExifOrientation(sourceFile.absolutePath)
                if (upright !== decoded) decoded.recycle()
                // The quarter turn allocates a second bitmap of the same size, so it shares the half-resolution retry.
                val rotated =
                    try {
                        rotate(upright, rotationDegrees)
                    } catch (e: OutOfMemoryError) {
                        upright.recycle()
                        throw e
                    }
                if (rotated !== upright) upright.recycle()
                return rotated
            } catch (e: OutOfMemoryError) {
                lastOutOfMemory = e
                sampleSize *= 2
            }
        }
        throw IOException("Out of memory decoding ${sourceFile.name}", lastOutOfMemory)
    }

    private fun exifOrientationSwapsAxes(sourceFile: File): Boolean {
        val orientation =
            try {
                ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } catch (e: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
        return orientation in
            setOf(
                ExifInterface.ORIENTATION_ROTATE_90,
                ExifInterface.ORIENTATION_ROTATE_270,
                ExifInterface.ORIENTATION_TRANSPOSE,
                ExifInterface.ORIENTATION_TRANSVERSE,
            )
    }
}
