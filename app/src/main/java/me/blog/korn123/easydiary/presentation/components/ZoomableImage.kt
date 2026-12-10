package me.blog.korn123.easydiary.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// The photo at its fit scale, which is where every gesture starts and returns to.
private const val MINIMUM_SCALE = 1.0f

// Anything above the fit means the photo is zoomed, which locks paging.
private const val ZOOMED_SCALE_THRESHOLD = 1.01f

// A fixed 1.0 / 1.75 / 3.0 zoom range stops a tall photo before it is even wide enough to fill the
// viewer, so the range is sized from the fit instead: the photo can grow to about three times the
// zoom that fills the shorter edge of the viewer, but never less than 5x or more than 15x of the fit.
private const val DEFAULT_MEDIUM_SCALE = 1.75f
private const val MINIMUM_MAXIMUM_SCALE = 5.0f
private const val MAXIMUM_MAXIMUM_SCALE = 15.0f
private const val DOUBLE_TAP_ANIMATION_MILLIS = 220

/**
 * A bitmap viewer with pinch zoom, clamped dragging and double-tap zoom, drawn with Compose so the
 * photo, gallery and postcard viewers no longer need a `PhotoView` `AndroidView`.
 *
 * Paging: while the photo sits at its fit scale a single-finger drag is left unconsumed, so the
 * surrounding [androidx.compose.foundation.pager.HorizontalPager] keeps paging on its own. Only a
 * two-finger pinch, or a drag while the photo is zoomed in, is consumed — and reported through
 * [onZoomChanged] so the caller can stop paging while the photo is zoomed.
 *
 * [rotationDegrees] rotates the photo a quarter turn at a time (the photo viewer's rotate action)
 * and the fit is recomputed for the rotated bounds, so a rotated photo still fits the viewer.
 * Changing [bitmap] or [rotationDegrees] resets the zoom and pan to the fit.
 */
@Composable
fun ZoomableImage(
    bitmap: Bitmap,
    rotationDegrees: Float = 0f,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    onZoomChanged: (Boolean) -> Unit = {},
) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }

    var scale by remember(bitmap, rotationDegrees) { mutableFloatStateOf(MINIMUM_SCALE) }
    var offset by remember(bitmap, rotationDegrees) { mutableStateOf(Offset.Zero) }
    // A double tap starts an animation; a new pinch or double tap replaces it and the previous one
    // is cancelled because the key of the LaunchedEffect below changes.
    var zoomTarget by remember(bitmap, rotationDegrees) { mutableStateOf<Float?>(null) }
    val currentOnTap by rememberUpdatedState(onTap)

    val isZoomed = scale > ZOOMED_SCALE_THRESHOLD
    LaunchedEffect(isZoomed) {
        onZoomChanged(isZoomed)
    }

    LaunchedEffect(zoomTarget) {
        val target = zoomTarget ?: return@LaunchedEffect
        val startScale = scale
        val startOffset = offset
        animate(
            initialValue = startScale,
            targetValue = target,
            animationSpec =
                tween(
                    durationMillis = DOUBLE_TAP_ANIMATION_MILLIS,
                    easing = FastOutSlowInEasing,
                ),
        ) { value, _ ->
            scale = value
            // A double tap zooms around the viewer centre, so the pan is drawn back in with it.
            offset =
                if (startScale == target) {
                    startOffset
                } else {
                    startOffset * ((value - target) / (startScale - target))
                }
        }
        offset = Offset.Zero
        zoomTarget = null
    }

    Canvas(
        modifier =
            modifier
                .clipToBounds()
                .pointerInput(bitmap, rotationDegrees) {
                    detectTapGestures(
                        onTap = { currentOnTap?.invoke() },
                        onDoubleTap = {
                            val fit =
                                viewFit(
                                    viewWidth = size.width.toFloat(),
                                    viewHeight = size.height.toFloat(),
                                    photoWidth = bitmap.width,
                                    photoHeight = bitmap.height,
                                    rotationDegrees = rotationDegrees,
                                )
                            zoomTarget =
                                if (scale > ZOOMED_SCALE_THRESHOLD) fit.minimumScale else fit.mediumScale
                        },
                    )
                }
                .pointerInput(bitmap, rotationDegrees) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount == 0) break
                            // Leaving a single-finger drag unconsumed is what lets the pager page.
                            if (pressedCount < 2 && scale <= ZOOMED_SCALE_THRESHOLD) continue

                            val fit =
                                viewFit(
                                    viewWidth = size.width.toFloat(),
                                    viewHeight = size.height.toFloat(),
                                    photoWidth = bitmap.width,
                                    photoHeight = bitmap.height,
                                    rotationDegrees = rotationDegrees,
                                )
                            val currentScale = scale
                            val nextScale =
                                (currentScale * event.calculateZoom())
                                    .coerceIn(fit.minimumScale, fit.maximumScale)
                            val appliedZoom = nextScale / currentScale
                            // Keep the content under the pinch centroid while it zooms and pans.
                            val centroid = event.averagePointerPosition(useCurrent = false)
                            val center = Offset(fit.viewWidth / 2f, fit.viewHeight / 2f)
                            val nextOffset =
                                centroid - center - (centroid - center - offset) * appliedZoom +
                                    event.calculatePan()

                            zoomTarget = null
                            scale = nextScale
                            offset = clampOffset(nextOffset, nextScale, fit)
                            event.changes.forEach { change ->
                                if (change.positionChanged()) change.consume()
                            }
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
    ) {
        val fit =
            viewFit(
                viewWidth = size.width,
                viewHeight = size.height,
                photoWidth = bitmap.width,
                photoHeight = bitmap.height,
                rotationDegrees = rotationDegrees,
            )
        withTransform({ rotate(degrees = rotationDegrees, pivot = center) }) {
            drawImage(
                image = image,
                dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()),
                dstSize = IntSize(fit.drawWidth.roundToInt(), fit.drawHeight.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/**
 * Where the bitmap is drawn and how far it may be zoomed for one viewer size.
 *
 * [drawWidth] and [drawHeight] are the fitted size of the unrotated bitmap, [footprintWidth] and
 * [footprintHeight] the size it covers once [rotationDegrees] is applied — the numbers the pan
 * limits and the zoom range are measured against.
 */
private data class ViewFit(
    val viewWidth: Float,
    val viewHeight: Float,
    val left: Float,
    val top: Float,
    val drawWidth: Float,
    val drawHeight: Float,
    val footprintWidth: Float,
    val footprintHeight: Float,
    val minimumScale: Float,
    val mediumScale: Float,
    val maximumScale: Float,
)

private fun viewFit(
    viewWidth: Float,
    viewHeight: Float,
    photoWidth: Int,
    photoHeight: Int,
    rotationDegrees: Float,
): ViewFit {
    // The bounding box of the rotated photo, from the absolute cosine and sine of the angle.
    val radians = Math.toRadians(rotationDegrees.toDouble())
    val cosine = abs(cos(radians)).toFloat()
    val sine = abs(sin(radians)).toFloat()
    val rotatedWidth = photoWidth * cosine + photoHeight * sine
    val rotatedHeight = photoWidth * sine + photoHeight * cosine

    if (viewWidth <= 0f || viewHeight <= 0f || photoWidth <= 0 || photoHeight <= 0) {
        return ViewFit(
            viewWidth = viewWidth,
            viewHeight = viewHeight,
            left = 0f,
            top = 0f,
            drawWidth = 0f,
            drawHeight = 0f,
            footprintWidth = 0f,
            footprintHeight = 0f,
            minimumScale = MINIMUM_SCALE,
            mediumScale = DEFAULT_MEDIUM_SCALE,
            maximumScale = MINIMUM_MAXIMUM_SCALE,
        )
    }

    // FIT_CENTER: the rotated photo covers as much of the viewer as it can without cropping.
    val fitScale = min(viewWidth / rotatedWidth, viewHeight / rotatedHeight)
    val drawWidth = photoWidth * fitScale
    val drawHeight = photoHeight * fitScale
    val footprintWidth = rotatedWidth * fitScale
    val footprintHeight = rotatedHeight * fitScale

    // The zoom needed just to fill the shorter edge of the viewer, which is the screen width for a
    // tall photo and the screen height for an ultra-wide one.
    val fillShortEdgeScale = max(viewWidth / footprintWidth, viewHeight / footprintHeight)
    val maximumScale = (fillShortEdgeScale * 3f).coerceIn(MINIMUM_MAXIMUM_SCALE, MAXIMUM_MAXIMUM_SCALE)
    // Stay below the maximum, and land the first double tap on the scale that fills the screen so
    // the photo keeps going from there.
    val mediumScale =
        max(DEFAULT_MEDIUM_SCALE, fillShortEdgeScale)
            .coerceAtMost(maximumScale * 0.6f)
            .coerceIn(DEFAULT_MEDIUM_SCALE, maximumScale - 0.5f)

    return ViewFit(
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        left = (viewWidth - drawWidth) / 2f,
        top = (viewHeight - drawHeight) / 2f,
        drawWidth = drawWidth,
        drawHeight = drawHeight,
        footprintWidth = footprintWidth,
        footprintHeight = footprintHeight,
        minimumScale = MINIMUM_SCALE,
        mediumScale = mediumScale,
        maximumScale = maximumScale,
    )
}

/**
 * The middle of the fingers that are touching the viewer. A pinch zooms around this point, and a
 * single-finger drag reports the finger itself, so the same expression pans while zoomed in.
 */
private fun PointerEvent.averagePointerPosition(useCurrent: Boolean): Offset {
    val pressed = changes.filter { it.pressed }
    if (pressed.isEmpty()) return Offset.Zero
    val sum = pressed.fold(Offset.Zero) { total, change ->
        val position = if (useCurrent) change.position else change.previousPosition
        total + position
    }
    return sum / pressed.size.toFloat()
}

/**
 * Keeps the photo filling the viewer: a letterboxed edge cannot be dragged inside the viewer, and
 * no edge can be pulled away from it while zoomed.
 */
private fun clampOffset(
    offset: Offset,
    scale: Float,
    fit: ViewFit,
): Offset {
    val maxX = ((fit.footprintWidth * scale - fit.viewWidth) / 2f).coerceAtLeast(0f)
    val maxY = ((fit.footprintHeight * scale - fit.viewHeight) / 2f).coerceAtLeast(0f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY),
    )
}
