package me.blog.korn123.easydiary.domain.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The aspect ratio choices of the attached photo crop: 자유 · 1:1 · 4:3 · 16:9.
 *
 * [ratioWidth] and [ratioHeight] are the two sides of the ratio in pixels; both are 0 for [FREE], which keeps
 * whatever rectangle the user drags.
 */
enum class PhotoCropAspect(
    val ratioWidth: Int,
    val ratioHeight: Int,
) {
    FREE(0, 0),
    SQUARE(1, 1),
    RATIO_4_3(4, 3),
    RATIO_16_9(16, 9),
    ;

    val isFixedRatio: Boolean get() = ratioWidth > 0 && ratioHeight > 0

    /** Width divided by height in pixels for a fixed ratio, 0 for [FREE]. */
    val ratio: Float get() = if (isFixedRatio) ratioWidth.toFloat() / ratioHeight else 0f
}

/**
 * A crop area as fractions of the upright picture: [left] and [top] are the position of its top-left corner and
 * [width] and [height] its size, all in 0..1 of the picture's width and height.
 *
 * The values are relative so that the same part is cut whatever the screen size or the resolution of the picture is:
 * the dialog measures its preview in these values and the saved picture is cut with the same rectangle from the full
 * resolution decode.
 */
data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

/** The crop area in pixels of the upright source picture. */
data class PhotoCropPixelRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

/** Which part of the crop box a drag started on. */
enum class CropHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    INSIDE,
}

/**
 * The crop arithmetic of an attached diary photo (free and fixed aspect ratios).
 *
 * It is plain Kotlin without any Android view, so the rules can be checked on the JVM. The dialog and the saver both
 * call this object: the box the user drags on the preview and the pixels cut out of the full picture are computed by
 * the same rules, so they cannot show different parts.
 *
 * A fixed aspect ratio is a ratio of the picture's pixels, not of the normalized fractions: on a landscape picture
 * normalized width and height cover the same number of pixels, while on a portrait one a normalized height is longer
 * than a normalized width. [normalizedRatio] converts the pixel ratio into the fraction ratio the drag functions use.
 */
object AttachedPhotoCrop {
    /** The smallest crop box, as a share of the picture's width or height. */
    const val MIN_SIZE: Float = 0.05f

    /** How far one tap of the rotate button turns the picture clockwise. */
    const val ROTATION_STEP: Int = 90

    /**
     * Brings [rotationDegrees] into 0..359, so a negative or out-of-range angle still names one of the four
     * quarter-turn steps (0°, 90°, 180°, 270°).
     */
    fun normalizeRotation(rotationDegrees: Int): Int = ((rotationDegrees % 360) + 360) % 360

    /** The rotation after one more tap of the rotate button: 0° → 90° → 180° → 270° → 0°. */
    fun nextRotation(rotationDegrees: Int): Int = (normalizeRotation(rotationDegrees) + ROTATION_STEP) % 360

    /** Whether a clockwise rotation of [rotationDegrees] turns the picture on its side, swapping width and height. */
    fun rotationSwapsAxes(rotationDegrees: Int): Boolean = normalizeRotation(rotationDegrees) % 180 != 0

    /** The width of a [sourceWidth]×[sourceHeight] picture after turning it clockwise by [rotationDegrees]. */
    fun rotatedWidth(
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
    ): Int = if (rotationSwapsAxes(rotationDegrees)) sourceHeight else sourceWidth

    /** The height of a [sourceWidth]×[sourceHeight] picture after turning it clockwise by [rotationDegrees]. */
    fun rotatedHeight(
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
    ): Int = if (rotationSwapsAxes(rotationDegrees)) sourceWidth else sourceHeight

    /**
     * Clamps [rect] inside the picture (0..1 on both axes) and keeps both sides at least [MIN_SIZE].
     *
     * A value that is not a number falls back to the whole picture on that axis, so a broken gesture or a restored
     * state can never hand a rectangle to `Bitmap.createBitmap()` that lies outside the picture.
     */
    fun clamp(rect: NormalizedCropRect): NormalizedCropRect {
        val width = if (rect.width.isFinite()) rect.width.coerceIn(MIN_SIZE, 1f) else 1f
        val height = if (rect.height.isFinite()) rect.height.coerceIn(MIN_SIZE, 1f) else 1f
        val left = (if (rect.left.isFinite()) rect.left else 0f).coerceIn(0f, 1f - width)
        val top = (if (rect.top.isFinite()) rect.top else 0f).coerceIn(0f, 1f - height)
        return NormalizedCropRect(left, top, width, height)
    }

    /**
     * The ratio of a normalized width to a normalized height for [aspect] on a [sourceWidth]×[sourceHeight] picture:
     * `normalizedWidth / normalizedHeight`. Returns 0 when [aspect] is [PhotoCropAspect.FREE] or the size is invalid.
     */
    fun normalizedRatio(
        aspect: PhotoCropAspect,
        sourceWidth: Int,
        sourceHeight: Int,
    ): Float {
        if (!aspect.isFixedRatio || sourceWidth <= 0 || sourceHeight <= 0) return 0f
        return aspect.ratio * sourceHeight / sourceWidth
    }

    /**
     * The largest rectangle of [aspect] centred inside a [sourceWidth]×[sourceHeight] picture, in normalized values.
     *
     * [PhotoCropAspect.FREE] starts on the whole picture; a fixed ratio starts on the centred box of that ratio that
     * covers as much of the picture as it can, the square or widescreen frame a crop tool opens on.
     */
    fun fitAspectRect(
        aspect: PhotoCropAspect,
        sourceWidth: Int,
        sourceHeight: Int,
    ): NormalizedCropRect {
        if (!aspect.isFixedRatio || sourceWidth <= 0 || sourceHeight <= 0) return NormalizedCropRect(0f, 0f, 1f, 1f)
        val sourceAspect = sourceWidth.toFloat() / sourceHeight
        val width: Float
        val height: Float
        if (sourceAspect > aspect.ratio) {
            // The picture is wider than the frame: the frame takes the full height and the width the ratio asks for.
            height = 1f
            width = aspect.ratio / sourceAspect
        } else {
            width = 1f
            height = sourceAspect / aspect.ratio
        }
        return NormalizedCropRect(
            left = (1f - width) / 2f,
            top = (1f - height) / 2f,
            width = width,
            height = height,
        )
    }

    /**
     * Moves [rect] by [deltaX] and [deltaY] (normalized fractions of the picture) and keeps it inside the picture.
     * A rectangle that already reaches an edge stops there.
     */
    fun translate(
        rect: NormalizedCropRect,
        deltaX: Float,
        deltaY: Float,
    ): NormalizedCropRect {
        val current = clamp(rect)
        val dx = if (deltaX.isFinite()) deltaX else 0f
        val dy = if (deltaY.isFinite()) deltaY else 0f
        return NormalizedCropRect(
            left = (current.left + dx).coerceIn(0f, 1f - current.width),
            top = (current.top + dy).coerceIn(0f, 1f - current.height),
            width = current.width,
            height = current.height,
        )
    }

    /**
     * Drags the corner [handle] of [rect] to the pointer at ([pointerX], [pointerY]) (normalized picture coordinates),
     * keeping the opposite corner fixed.
     *
     * The dragged corner stays inside the picture and the box never gets smaller than [minSize] on either axis.
     * [CropHandle.INSIDE] returns the clamped rectangle unchanged, so a caller may pass the handle it hit without
     * branching.
     */
    fun resizeFree(
        rect: NormalizedCropRect,
        handle: CropHandle,
        pointerX: Float,
        pointerY: Float,
        minSize: Float = MIN_SIZE,
    ): NormalizedCropRect {
        if (handle == CropHandle.INSIDE) return clamp(rect)
        val current = clamp(rect)
        val minimum = minSize.coerceIn(0f, 1f)
        val x = if (pointerX.isFinite()) pointerX.coerceIn(0f, 1f) else current.left
        val y = if (pointerY.isFinite()) pointerY.coerceIn(0f, 1f) else current.top
        var left = current.left
        var top = current.top
        var right = current.left + current.width
        var bottom = current.top + current.height
        when (handle) {
            CropHandle.TOP_LEFT -> {
                left = x.coerceIn(0f, max(0f, right - minimum))
                top = y.coerceIn(0f, max(0f, bottom - minimum))
            }

            CropHandle.TOP_RIGHT -> {
                right = x.coerceIn(min(1f, left + minimum), 1f)
                top = y.coerceIn(0f, max(0f, bottom - minimum))
            }

            CropHandle.BOTTOM_LEFT -> {
                left = x.coerceIn(0f, max(0f, right - minimum))
                bottom = y.coerceIn(min(1f, top + minimum), 1f)
            }

            CropHandle.BOTTOM_RIGHT -> {
                right = x.coerceIn(min(1f, left + minimum), 1f)
                bottom = y.coerceIn(min(1f, top + minimum), 1f)
            }

            CropHandle.INSIDE -> Unit
        }
        return NormalizedCropRect(left, top, right - left, bottom - top)
    }

    /**
     * Drags the corner [handle] of [rect] to the pointer at ([pointerX], [pointerY]) keeping the opposite corner fixed
     * and the pixel aspect ratio [normalizedRatio] (from [normalizedRatio]).
     *
     * The corner follows whichever axis the finger moved farther in ratio terms, is clamped so the box stays inside
     * the picture, and the box never gets smaller than [minSize] on either axis. [CropHandle.INSIDE] returns the
     * clamped rectangle unchanged. A ratio that is not a positive number leaves the box as it is.
     */
    fun resizeAspectLocked(
        rect: NormalizedCropRect,
        handle: CropHandle,
        pointerX: Float,
        pointerY: Float,
        normalizedRatio: Float,
        minSize: Float = MIN_SIZE,
    ): NormalizedCropRect {
        val current = clamp(rect)
        if (handle == CropHandle.INSIDE) return current
        if (!normalizedRatio.isFinite() || normalizedRatio <= 0f) return current
        val x = if (pointerX.isFinite()) pointerX.coerceIn(0f, 1f) else current.left
        val y = if (pointerY.isFinite()) pointerY.coerceIn(0f, 1f) else current.top

        // The corner opposite the dragged one stays where it is.
        val anchorX = if (handle == CropHandle.TOP_LEFT || handle == CropHandle.BOTTOM_LEFT) current.left + current.width else current.left
        val anchorY = if (handle == CropHandle.TOP_LEFT || handle == CropHandle.TOP_RIGHT) current.top + current.height else current.top
        val growsRight = handle == CropHandle.TOP_RIGHT || handle == CropHandle.BOTTOM_RIGHT
        val growsDown = handle == CropHandle.BOTTOM_LEFT || handle == CropHandle.BOTTOM_RIGHT

        // A pointer dragged past the anchor stays at the anchor instead of flipping the box around it.
        val dragX = if (growsRight) x.coerceIn(anchorX, 1f) else x.coerceIn(0f, anchorX)
        val dragY = if (growsDown) y.coerceIn(anchorY, 1f) else y.coerceIn(0f, anchorY)
        val wantedWidth = max(abs(dragX - anchorX), abs(dragY - anchorY) * normalizedRatio)

        val roomX = if (growsRight) 1f - anchorX else anchorX
        val roomY = if (growsDown) 1f - anchorY else anchorY
        val maxWidth = min(roomX, roomY * normalizedRatio)
        if (maxWidth <= 0f) return current
        val minimum = minSize.coerceIn(0f, 1f)
        val minWidth = min(maxWidth, max(minimum, minimum * normalizedRatio))
        val width = wantedWidth.coerceIn(minWidth, maxWidth)
        val height = width / normalizedRatio
        val left = if (growsRight) anchorX else anchorX - width
        val top = if (growsDown) anchorY else anchorY - height
        return NormalizedCropRect(
            left = left.coerceIn(0f, 1f - width),
            top = top.coerceIn(0f, 1f - height),
            width = width,
            height = height,
        )
    }

    /**
     * The crop box the dialog starts on after the picture is turned by [rotationDegrees]: the centred maximal box of
     * [aspect] measured on the rotated picture ([rotatedWidth]×[rotatedHeight]), so no part of the old box can point
     * outside the turned picture.
     */
    fun fitRotatedAspectRect(
        aspect: PhotoCropAspect,
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
    ): NormalizedCropRect =
        fitAspectRect(
            aspect,
            rotatedWidth(sourceWidth, sourceHeight, rotationDegrees),
            rotatedHeight(sourceWidth, sourceHeight, rotationDegrees),
        )

    /**
     * The pixels of a [sourceWidth]×[sourceHeight] picture that [rect] covers.
     *
     * The rectangle is clamped inside the picture and always at least one pixel wide and tall, so the result can be
     * passed straight to `Bitmap.createBitmap()`. The right and bottom edges are rounded separately from the left and
     * top ones, so a rectangle covering the whole picture gives back the whole picture exactly.
     */
    fun toPixelRect(
        sourceWidth: Int,
        sourceHeight: Int,
        rect: NormalizedCropRect,
    ): PhotoCropPixelRect {
        val width = sourceWidth.coerceAtLeast(1)
        val height = sourceHeight.coerceAtLeast(1)
        val current = clamp(rect)
        val left = (current.left * width).roundToInt().coerceIn(0, width - 1)
        val top = (current.top * height).roundToInt().coerceIn(0, height - 1)
        val right = ((current.left + current.width) * width).roundToInt().coerceIn(left + 1, width)
        val bottom = ((current.top + current.height) * height).roundToInt().coerceIn(top + 1, height)
        return PhotoCropPixelRect(
            left = left,
            top = top,
            width = right - left,
            height = bottom - top,
        )
    }
}
