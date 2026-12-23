package me.blog.korn123.easydiary.extensions

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.ExifInterface
import me.blog.korn123.easydiary.domain.model.CustomSymbolPhotoCrop
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import java.io.File
import java.io.FileOutputStream

fun Bitmap.cropCenter(): Bitmap =
    when (width >= height) {
        true -> {
            Bitmap.createBitmap(
                this,
                width / 2 - height / 2,
                0,
                height,
                height,
            )
        }

        false -> {
            Bitmap.createBitmap(
                this,
                0,
                height / 2 - width / 2,
                width,
                width,
            )
        }
    }

/**
 * Returns [this] turned the way a camera held it, as the EXIF tag of [exifPath] records it.
 *
 * A camera writes the picture pixels the way its sensor read them and notes in the EXIF orientation tag how the phone
 * was held, so a picture decoded with [android.graphics.BitmapFactory] alone comes out sideways or upside down. All
 * eight values the tag can hold are applied here, the four flips included: a selfie from a front camera and a scan
 * come mirrored as well (`TRANSPOSE` and `TRANSVERSE` are a rotation and a flip at once).
 *
 * A file without a readable EXIF tag - a PNG, a screenshot, a picture that was already saved upright - is returned as
 * it is, and so is a picture whose value is the ordinary `ORIENTATION_NORMAL`. When a new bitmap is returned the
 * caller still owns [this] and has to recycle it.
 */
fun Bitmap.applyExifOrientation(exifPath: String): Bitmap {
    val orientation =
        try {
            ExifInterface(exifPath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.setRotate(90f)
            matrix.postScale(-1f, 1f)
        }

        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.setRotate(-90f)
            matrix.postScale(-1f, 1f)
        }

        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
        else -> return this
    }

    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

/**
 * Cuts the square [transform] names out of this picture and scales it to [outputSize]×[outputSize].
 *
 * It is the bitmap step of the custom symbol crop (issue #352): the square is measured by
 * [CustomSymbolPhotoCrop.cropRect], the same relative rule the crop dialog shows the picture with, so the icon the
 * repository stores is the part the dialog showed. A picture that already is that square is returned as it is instead
 * of being copied, and the caller still owns the original when a new bitmap is returned.
 */
fun Bitmap.cropToSymbolSquare(
    transform: SymbolPhotoCropTransform,
    outputSize: Int = CustomSymbolPhotoCrop.OUTPUT_SIZE,
): Bitmap {
    val rect = CustomSymbolPhotoCrop.cropRect(width, height, transform)
    val square =
        if (rect.size == width && rect.size == height) {
            this
        } else {
            Bitmap.createBitmap(this, rect.left, rect.top, rect.size, rect.size)
        }
    if (outputSize <= 0 || rect.size == outputSize) return square
    return Bitmap.createScaledBitmap(square, outputSize, outputSize, true)
}

fun Bitmap.saveBitmapToFileCache(strFilePath: String) {
    val fileCacheItem = File(strFilePath)
    try {
        fileCacheItem.createNewFile()
        FileOutputStream(fileCacheItem).use { out ->
            this.compress(Bitmap.CompressFormat.JPEG, 80, out)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
