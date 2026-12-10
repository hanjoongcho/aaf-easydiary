package me.blog.korn123.easydiary.helper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The postcard photo options of `PhotoAdapter` as plain Glide transformations.
 *
 * These are what the screen needs from the GPU transformation library it used to depend on — no release
 * since 2022, and it had to be excluded from pulling a second copy of Glide into the app — drawn with
 * framework APIs only (`ColorMatrix`, `Canvas`, `Bitmap.createScaledBitmap`, `RadialGradient`).
 *
 * Every transformation names its parameters in [updateDiskCacheKey], [equals] and [hashCode]: Glide keys
 * its memory and disk caches on those, so two filters that disagree there hand back each other's bitmap.
 */
private const val TRANSFORMATION_ID = "me.blog.korn123.easydiary.transformations"
private const val TRANSFORMATION_VERSION = 1

/**
 * Fills [width] x [height] with the photo, centered horizontally, and keeps the side of it named by
 * [cropType] — the same three crops the postcard's `Crop Top` / `Crop Center` / `Crop Bottom` options offer.
 */
class PhotoCropTransformation(
    private val width: Int,
    private val height: Int,
    private val cropType: CropType = CropType.CENTER,
) : BitmapTransformation() {
    enum class CropType { TOP, CENTER, BOTTOM }

    private val cacheKey =
        "$TRANSFORMATION_ID.PhotoCropTransformation.$TRANSFORMATION_VERSION." +
            "w${width}h${height}c${cropType.ordinal}"

    override fun transform(pool: BitmapPool, toTransform: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        // A layout that has not been measured yet reports 0 or MATCH_PARENT; the photo's own size is then
        // the only size there is, which is what the library this replaces did for 0 as well.
        val targetWidth = if (width > 0) width else toTransform.width
        val targetHeight = if (height > 0) height else toTransform.height
        if (targetWidth == toTransform.width && targetHeight == toTransform.height) return toTransform

        val config = if (toTransform.config == Bitmap.Config.HARDWARE) Bitmap.Config.ARGB_8888 else toTransform.config
        val bitmap = pool.get(targetWidth, targetHeight, config ?: Bitmap.Config.ARGB_8888).apply {
            density = toTransform.density
            setHasAlpha(true)
        }

        // Scale so the photo covers the target, then move the overflow out of the way on the vertical axis.
        val scale = max(targetWidth.toFloat() / toTransform.width, targetHeight.toFloat() / toTransform.height)
        val scaledWidth = toTransform.width * scale
        val scaledHeight = toTransform.height * scale
        val left = (targetWidth - scaledWidth) / 2f
        val top = when (cropType) {
            CropType.TOP -> 0f
            CropType.CENTER -> (targetHeight - scaledHeight) / 2f
            CropType.BOTTOM -> targetHeight - scaledHeight
        }

        Canvas(bitmap).drawBitmap(
            toTransform,
            null,
            RectF(left, top, left + scaledWidth, top + scaledHeight),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG),
        )
        return bitmap
    }

    override fun toString(): String = cacheKey

    override fun equals(other: Any?): Boolean = other is PhotoCropTransformation && other.cacheKey == cacheKey

    override fun hashCode(): Int = cacheKey.hashCode()

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        messageDigest.update(cacheKey.toByteArray(Charsets.UTF_8))
    }
}

/**
 * The filters that are a single [ColorMatrix] over the photo. Each subclass names its parameters in
 * [cacheKey], which is what Glide caches and compares by.
 */
abstract class ColorMatrixTransformation(
    private val cacheKey: String,
) : BitmapTransformation() {
    protected abstract fun colorMatrix(): ColorMatrix

    override fun transform(pool: BitmapPool, toTransform: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        val bitmap = pool.get(toTransform.width, toTransform.height, Bitmap.Config.ARGB_8888).apply {
            // Same density as the photo, so the Canvas draws it 1:1 instead of scaling it to the pool default.
            density = toTransform.density
            setHasAlpha(true)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix())
        }
        Canvas(bitmap).drawBitmap(toTransform, 0f, 0f, paint)
        return bitmap
    }

    override fun toString(): String = cacheKey

    override fun equals(other: Any?): Boolean =
        other is ColorMatrixTransformation && other.javaClass == javaClass && other.cacheKey == cacheKey

    override fun hashCode(): Int = cacheKey.hashCode()

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        messageDigest.update(cacheKey.toByteArray(Charsets.UTF_8))
    }
}

/** The classic sepia weighting: each output channel is a fixed mix of the source channels. */
class SepiaTransformation : ColorMatrixTransformation(
    "$TRANSFORMATION_ID.SepiaTransformation.$TRANSFORMATION_VERSION",
) {
    override fun colorMatrix(): ColorMatrix = ColorMatrix(SEPIA_MATRIX)

    private companion object {
        val SEPIA_MATRIX = floatArrayOf(
            0.393f, 0.769f, 0.189f, 0.0f, 0.0f,
            0.349f, 0.686f, 0.168f, 0.0f, 0.0f,
            0.272f, 0.534f, 0.131f, 0.0f, 0.0f,
            0.0f, 0.0f, 0.0f, 1.0f, 0.0f,
        )
    }
}

/**
 * Pushes each channel away from the middle grey, so flat photo areas separate. 1.0 leaves the photo as it
 * is; the option's name would be a lie at that value, which is why the default is above it.
 */
class ContrastTransformation(
    private val contrast: Float = DEFAULT_CONTRAST,
) : ColorMatrixTransformation(
    "$TRANSFORMATION_ID.ContrastTransformation.$TRANSFORMATION_VERSION.c$contrast",
) {
    override fun colorMatrix(): ColorMatrix {
        // color * contrast + 127.5 * (1 - contrast): the same middle grey stays put, the ends spread out.
        val offset = 127.5f * (1f - contrast)
        return ColorMatrix(
            floatArrayOf(
                contrast, 0.0f, 0.0f, 0.0f, offset,
                0.0f, contrast, 0.0f, 0.0f, offset,
                0.0f, 0.0f, contrast, 0.0f, offset,
                0.0f, 0.0f, 0.0f, 1.0f, 0.0f,
            ),
        )
    }

    companion object {
        const val DEFAULT_CONTRAST = 1.5f
    }
}

/** Photographic negative: every channel is flipped around its maximum. */
class InvertTransformation : ColorMatrixTransformation(
    "$TRANSFORMATION_ID.InvertTransformation.$TRANSFORMATION_VERSION",
) {
    override fun colorMatrix(): ColorMatrix = ColorMatrix(
        floatArrayOf(
            -1.0f, 0.0f, 0.0f, 0.0f, 255.0f,
            0.0f, -1.0f, 0.0f, 0.0f, 255.0f,
            0.0f, 0.0f, -1.0f, 0.0f, 255.0f,
            0.0f, 0.0f, 0.0f, 1.0f, 0.0f,
        ),
    )
}

/**
 * Mosaic: the photo is shrunk to one pixel per [blockSize] pixel block and blown back up without
 * smoothing, so every block shows one colour.
 */
class PixelationTransformation(
    private val blockSize: Int = DEFAULT_BLOCK_SIZE,
) : BitmapTransformation() {
    private val cacheKey = "$TRANSFORMATION_ID.PixelationTransformation.$TRANSFORMATION_VERSION.b$blockSize"

    override fun transform(pool: BitmapPool, toTransform: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        val block = blockSize.coerceAtLeast(1)
        val smallWidth = smallSize(toTransform.width, block)
        val smallHeight = smallSize(toTransform.height, block)
        val small = Bitmap.createScaledBitmap(toTransform, smallWidth, smallHeight, false)
        // No filtering on the way back up: filtered, the blocks would blur into each other and read as a
        // soft photo rather than as pixelation.
        val bitmap = Bitmap.createScaledBitmap(small, toTransform.width, toTransform.height, false)
        if (small !== bitmap && small !== toTransform) small.recycle()
        bitmap.density = toTransform.density
        return bitmap
    }

    private fun smallSize(size: Int, block: Int) = (size / block).coerceAtLeast(1)

    override fun toString(): String = cacheKey

    override fun equals(other: Any?): Boolean = other is PixelationTransformation && other.cacheKey == cacheKey

    override fun hashCode(): Int = cacheKey.hashCode()

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        messageDigest.update(cacheKey.toByteArray(Charsets.UTF_8))
    }

    companion object {
        const val DEFAULT_BLOCK_SIZE = 10
    }
}

/**
 * Brightens the photo by [brightness] of the full channel range: 0 leaves it as it is, 1 turns it white.
 */
class BrightnessTransformation(
    private val brightness: Float = DEFAULT_BRIGHTNESS,
) : ColorMatrixTransformation(
    "$TRANSFORMATION_ID.BrightnessTransformation.$TRANSFORMATION_VERSION.b$brightness",
) {
    override fun colorMatrix(): ColorMatrix {
        val offset = brightness * 255f
        return ColorMatrix(
            floatArrayOf(
                1.0f, 0.0f, 0.0f, 0.0f, offset,
                0.0f, 1.0f, 0.0f, 0.0f, offset,
                0.0f, 0.0f, 1.0f, 0.0f, offset,
                0.0f, 0.0f, 0.0f, 1.0f, 0.0f,
            ),
        )
    }

    companion object {
        const val DEFAULT_BRIGHTNESS = 0.1f
    }
}

/**
 * Darkens the photo towards black away from the middle, from [start] to [end] of the distance to the
 * photo's edge: 0 fades straight from the center, 0.75 reaches past the corner of a square photo.
 */
class VignetteTransformation(
    private val start: Float = DEFAULT_START,
    private val end: Float = DEFAULT_END,
) : BitmapTransformation() {
    private val cacheKey = "$TRANSFORMATION_ID.VignetteTransformation.$TRANSFORMATION_VERSION.s${start}e$end"

    init {
        require(start >= 0f && end > start) { "Vignette start $start / end $end cannot fade" }
    }

    override fun transform(pool: BitmapPool, toTransform: Bitmap, outWidth: Int, outHeight: Int): Bitmap {
        val width = toTransform.width
        val height = toTransform.height
        val bitmap = pool.get(width, height, Bitmap.Config.ARGB_8888).apply {
            density = toTransform.density
            setHasAlpha(true)
        }
        val canvas = Canvas(bitmap)
        canvas.drawBitmap(toTransform, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG))

        // The falloff is measured in photo coordinates (0..1 across, 0..1 down) rather than in pixels, so it
        // is drawn in a unit square the canvas scales to the photo. Drawn in pixels it would be a circle on
        // a photo that is not square, and the sides of a landscape photo would stay bright.
        canvas.save()
        canvas.scale(width.toFloat(), height.toFloat())
        canvas.drawRect(0f, 0f, 1f, 1f, Paint(Paint.DITHER_FLAG).apply { shader = vignetteShader() })
        canvas.restore()
        return bitmap
    }

    private fun vignetteShader(): RadialGradient {
        // A gradient interpolates linearly between its stops; smoothstep the fade between them instead, so the
        // middle of the photo is untouched and the darkening arrives at the edge the way it used to.
        val colors = IntArray(FADE_STEPS + 1)
        val positions = FloatArray(FADE_STEPS + 1)
        for (index in 0..FADE_STEPS) {
            val progress = index / FADE_STEPS.toFloat()
            colors[index] = Color.argb((MAX_ALPHA * smoothStep(progress)).roundToInt(), 0, 0, 0)
            positions[index] = (start + progress * (end - start)) / end
        }
        return RadialGradient(CENTER, CENTER, end, colors, positions, Shader.TileMode.CLAMP)
    }

    private fun smoothStep(progress: Float): Float = progress * progress * (3f - 2f * progress)

    override fun toString(): String = cacheKey

    override fun equals(other: Any?): Boolean = other is VignetteTransformation && other.cacheKey == cacheKey

    override fun hashCode(): Int = cacheKey.hashCode()

    override fun updateDiskCacheKey(messageDigest: MessageDigest) {
        messageDigest.update(cacheKey.toByteArray(Charsets.UTF_8))
    }

    companion object {
        const val DEFAULT_START = 0.0f
        const val DEFAULT_END = 0.75f

        private const val CENTER = 0.5f
        private const val FADE_STEPS = 8
        private const val MAX_ALPHA = 255f
    }
}

/** Drops all colour: each pixel takes the brightness its channels add up to, so the photo stays readable. */
class GrayscaleTransformation : ColorMatrixTransformation(
    "$TRANSFORMATION_ID.GrayscaleTransformation.$TRANSFORMATION_VERSION",
) {
    override fun colorMatrix(): ColorMatrix = ColorMatrix().apply { setSaturation(0f) }
}
