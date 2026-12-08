package me.blog.korn123.easydiary.utils

import android.view.View
import com.github.chrisbanes.photoview.PhotoView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * PhotoView keeps a fixed 1.0 / 1.75 / 3.0 zoom range whatever the photo's shape is, so a tall
 * photo stops zooming before it is even wide enough to fill the viewer. The helpers below size the
 * range from the fit itself: the photo can grow to about three times the zoom that fills the
 * shorter edge of the viewer, but never less than 5x or more than 15x of the fit.
 */
private const val FIT_SCALE = 1.0f
private const val DEFAULT_MID_SCALE = 1.75f
private const val MIN_MAXIMUM_SCALE = 5.0f
private const val MAX_MAXIMUM_SCALE = 15.0f
private const val SCALE_EPSILON = 0.01f

// PhotoView is the only view that installs this listener, so one shared instance is enough.
private val dynamicScaleLayoutListener =
    View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
        (view as? PhotoView)?.applyDynamicScaleLevels()
    }

/**
 * Keeps the zoom range in step with the viewer size, applying it once the view has been laid out.
 * Call it from the `factory` of the [PhotoView] and [disableDynamicScaleLevels] from `onRelease`.
 */
internal fun PhotoView.enableDynamicScaleLevels() {
    addOnLayoutChangeListener(dynamicScaleLayoutListener)
    applyDynamicScaleLevels()
}

internal fun PhotoView.disableDynamicScaleLevels() {
    removeOnLayoutChangeListener(dynamicScaleLayoutListener)
}

/**
 * Recomputes the zoom range for the photo currently shown. It does nothing until both the view and
 * the photo have a size, and only touches the levels when they actually change, so a zoom the user
 * is in the middle of is never reset (PhotoView.setScaleLevels only stores the levels).
 */
internal fun PhotoView.applyDynamicScaleLevels() {
    val photo = drawable ?: return
    val viewWidth = (width - paddingLeft - paddingRight).toFloat()
    val viewHeight = (height - paddingTop - paddingBottom).toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f) return

    val photoWidth = photo.intrinsicWidth.toFloat()
    val photoHeight = photo.intrinsicHeight.toFloat()
    if (photoWidth <= 0f || photoHeight <= 0f) return

    // PhotoView fits the photo with FIT_CENTER and reports the zoom relative to that fit.
    val fitScale = min(viewWidth / photoWidth, viewHeight / photoHeight)
    val fittedWidth = photoWidth * fitScale
    val fittedHeight = photoHeight * fitScale

    // The zoom needed just to fill the shorter edge of the viewer, which is the screen width for
    // a tall photo and the screen height for an ultra-wide one.
    val fillShortEdgeScale = max(viewWidth / fittedWidth, viewHeight / fittedHeight)

    val computedMaxScale = (fillShortEdgeScale * 3.0f).coerceIn(MIN_MAXIMUM_SCALE, MAX_MAXIMUM_SCALE)
    // Stay below the maximum (PhotoView throws unless min < medium < max), and land the first
    // double tap on the scale that fills the screen so the photo keeps going from there.
    val computedMidScale =
        max(DEFAULT_MID_SCALE, fillShortEdgeScale)
            .coerceAtMost(computedMaxScale * 0.6f)
            .coerceIn(DEFAULT_MID_SCALE, computedMaxScale - 0.5f)

    val hasSameLevels =
        isSameScale(minimumScale, FIT_SCALE) &&
            isSameScale(mediumScale, computedMidScale) &&
            isSameScale(maximumScale, computedMaxScale)
    if (hasSameLevels) return

    setScaleLevels(FIT_SCALE, computedMidScale, computedMaxScale)
}

private fun isSameScale(current: Float, target: Float): Boolean = abs(current - target) < SCALE_EPSILON
