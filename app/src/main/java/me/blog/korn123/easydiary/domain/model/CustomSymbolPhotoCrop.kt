package me.blog.korn123.easydiary.domain.model

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The place and zoom of a picture in the square of a custom symbol (issue #352).
 *
 * The values are relative so that the same part of the picture is cut whatever the screen size or the resolution of
 * the photo is:
 * - [zoom]: how much the picture is enlarged over the scale that fills the square (1 = filled, 4 = four times).
 * - [offsetX]·[offsetY]: the part of the distance the picture can be moved that it is moved by (-1 = left/top end,
 *   0 = centre, 1 = right/bottom end).
 *
 * The crop dialog measures its preview in these relative values, so the transform it returns cuts the same square out
 * of the full picture that the repository reads when the symbol is saved.
 */
data class SymbolPhotoCropTransform(
    /** Zoom over the filled scale. Values outside [CustomSymbolPhotoCrop.MIN_ZOOM]..[MAX_ZOOM] are clamped. */
    val zoom: Float = CustomSymbolPhotoCrop.MIN_ZOOM,
    /** Horizontal position: 1 moves the picture to the right end, showing its left part. */
    val offsetX: Float = 0f,
    /** Vertical position: 1 moves the picture to the bottom end, showing its top part. */
    val offsetY: Float = 0f,
)

/** The square cut out of the original picture. [size] is the length of its side in pixels. */
data class SymbolPhotoCropRect(
    val left: Int,
    val top: Int,
    val size: Int,
)

/**
 * The move, zoom and crop arithmetic of a custom symbol picture (issue #352).
 *
 * It is plain Kotlin without any Android view, so the rules can be checked on the JVM. It follows the crop of
 * `vocabook` (`LearnerPhotoCrop`), which is the same drag-1x..4x pinch-square crop that is checked on a device.
 *
 * The crop is a **square**: a symbol is drawn as a square icon (rounded at the corners by the views that draw it), so
 * the dialog shows a square with its corners rounded, the shape a tile gives the picture.
 */
object CustomSymbolPhotoCrop {
    /** The scale at which the picture fills the square. Smaller would leave an empty side. */
    const val MIN_ZOOM: Float = 1f

    /** The largest zoom allowed: beyond it the cropped picture would be too small to stay sharp at icon size. */
    const val MAX_ZOOM: Float = 4f

    /** The side of the stored symbol picture in pixels, the size the repository writes. */
    const val OUTPUT_SIZE: Int = 512

    /**
     * The longest side a picture is decoded at before it is cropped.
     *
     * It is kept well above [OUTPUT_SIZE] so that even a 4x zoomed crop still holds enough pixels for the 512 pixel
     * icon (2048 / 4 = 512), while a 12MP camera photo (4032×3024) is read at about 2048×1536 instead of its full
     * size.
     */
    const val SOURCE_MAX_SIZE: Int = 2048

    /** The space left on an axis is ignored as movement below this many pixels. */
    private const val NO_ROOM_EPSILON: Float = 0.5f

    /** Clamps [zoom] into [MIN_ZOOM]..[MAX_ZOOM]. A value that is not a number falls back to the filled scale. */
    fun clampZoom(zoom: Float): Float = if (zoom.isFinite()) zoom.coerceIn(MIN_ZOOM, MAX_ZOOM) else MIN_ZOOM

    /** Clamps [offset] into -1f..1f. A value that is not a number falls back to the centre. */
    fun clampOffset(offset: Float): Float = if (offset.isFinite()) offset.coerceIn(-1f, 1f) else 0f

    /** [transform] with its zoom and position clamped into the allowed range. */
    fun normalize(transform: SymbolPhotoCropTransform): SymbolPhotoCropTransform =
        SymbolPhotoCropTransform(
            zoom = clampZoom(transform.zoom),
            offsetX = clampOffset(transform.offsetX),
            offsetY = clampOffset(transform.offsetY),
        )

    /**
     * Applies one screen gesture to [current] and returns the new transform.
     *
     * - [viewportPx]: side of the square crop viewport in pixels.
     * - [focusX]·[focusY]: centre of the two fingers or the drag point, in pixels from the centre of the viewport.
     *
     * While zooming the picture part under the fingers stays in place, and the picture can never be lifted off the
     * viewport to leave an empty side.
     */
    fun applyGesture(
        current: SymbolPhotoCropTransform,
        sourceWidth: Int,
        sourceHeight: Int,
        viewportPx: Float,
        zoomChange: Float = 1f,
        panX: Float = 0f,
        panY: Float = 0f,
        focusX: Float = 0f,
        focusY: Float = 0f,
    ): SymbolPhotoCropTransform {
        if (sourceWidth <= 0 || sourceHeight <= 0 || viewportPx <= 0f) return normalize(current)
        val previous = normalize(current)
        val zoomFactor = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
        val zoom = clampZoom(previous.zoom * zoomFactor)
        val shortest = min(sourceWidth, sourceHeight)
        val previousScale = viewportPx / shortest * previous.zoom
        val scale = viewportPx / shortest * zoom
        // How far the centre of the picture is from the centre of the viewport on screen, in pixels.
        val previousCenterX = previous.offsetX * (sourceWidth * previousScale - viewportPx) / 2f
        val previousCenterY = previous.offsetY * (sourceHeight * previousScale - viewportPx) / 2f
        val ratio = zoom / previous.zoom
        // Move the centre so the picture under the fingers stays there, then add the finger movement.
        val centerX = focusX - (focusX - previousCenterX) * ratio + safe(panX)
        val centerY = focusY - (focusY - previousCenterY) * ratio + safe(panY)
        val roomX = (sourceWidth * scale - viewportPx) / 2f
        val roomY = (sourceHeight * scale - viewportPx) / 2f
        return SymbolPhotoCropTransform(
            zoom = zoom,
            offsetX = if (roomX <= NO_ROOM_EPSILON) 0f else clampOffset(centerX / roomX),
            offsetY = if (roomY <= NO_ROOM_EPSILON) 0f else clampOffset(centerY / roomY),
        )
    }

    /**
     * The square of the original picture [sourceWidth]×[sourceHeight] that the crop viewport shows with [transform].
     *
     * The square is clamped inside the picture even when it is larger than a side or the position is out of range, so
     * `Bitmap.createBitmap()` never throws.
     */
    fun cropRect(
        sourceWidth: Int,
        sourceHeight: Int,
        transform: SymbolPhotoCropTransform,
    ): SymbolPhotoCropRect {
        val width = sourceWidth.coerceAtLeast(1)
        val height = sourceHeight.coerceAtLeast(1)
        val shortest = min(width, height)
        val zoom = clampZoom(transform.zoom)
        // The visible square shrinks as the picture is zoomed in: at 1x it is the whole shortest side.
        val visible = shortest / zoom
        val size = visible.roundToInt().coerceIn(1, shortest)
        val left = (width - visible) / 2f * (1f - clampOffset(transform.offsetX))
        val top = (height - visible) / 2f * (1f - clampOffset(transform.offsetY))
        return SymbolPhotoCropRect(
            // offsetX = 1 puts the picture at its right end, so left = 0 (the left end of the picture) is visible.
            left = left.roundToInt().coerceIn(0, width - size),
            top = top.roundToInt().coerceIn(0, height - size),
            size = size,
        )
    }

    private fun safe(value: Float): Float = if (value.isFinite()) value else 0f
}
