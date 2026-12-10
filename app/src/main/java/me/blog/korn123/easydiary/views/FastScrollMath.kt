package me.blog.korn123.easydiary.views

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Geometry of the fast scroller without any Android types, so the thumb position and the section
 * mapping can be unit tested on the JVM.
 *
 * The values are the ones `RecyclerView` reports through `computeVerticalScrollOffset()` /
 * `computeVerticalScrollRange()` / `computeVerticalScrollExtent()`, which every layout manager
 * (the diary list and the gallery/postcard grids) already implements.
 */
internal object FastScrollMath {
    /**
     * How far the list is scrolled, from `0f` (top) to `1f` (bottom).
     *
     * A list whose content fits into the viewport has nothing to scroll, so it stays at `0f` and the
     * scroller stays hidden.
     */
    fun progress(
        offset: Int,
        range: Int,
        extent: Int,
    ): Float {
        val scrollable = range - extent
        if (scrollable <= 0) return 0f
        return (offset.toFloat() / scrollable).coerceIn(0f, 1f)
    }

    /**
     * Height of the thumb inside [trackHeight]: the visible share of the content, but never shorter
     * than [minThumbHeight] (so a long list still leaves a grabbable thumb) and never taller than
     * the track itself.
     */
    fun thumbHeight(
        trackHeight: Int,
        range: Int,
        extent: Int,
        minThumbHeight: Int,
    ): Int {
        if (trackHeight <= 0) return 0
        val shortest = minThumbHeight.coerceIn(0, trackHeight)
        if (range <= 0 || extent <= 0) return shortest
        val proportional = (trackHeight * (extent.toFloat() / range)).roundToInt()
        return proportional.coerceIn(shortest, trackHeight)
    }

    /** Offset of the thumb from the top of the track for [progress]. */
    fun thumbTop(
        trackTop: Int,
        trackHeight: Int,
        thumbHeight: Int,
        progress: Float,
    ): Int {
        val travel = max(trackHeight - thumbHeight, 0)
        return trackTop + (travel * progress.coerceIn(0f, 1f)).roundToInt()
    }

    /** Scroll offset that puts the list at [progress]. */
    fun scrollTarget(
        progress: Float,
        range: Int,
        extent: Int,
    ): Int {
        val scrollable = max(range - extent, 0)
        return (scrollable * progress.coerceIn(0f, 1f)).roundToInt()
    }

    /** Adapter position shown in the popup for [progress]. */
    fun sectionPosition(
        progress: Float,
        itemCount: Int,
    ): Int {
        if (itemCount <= 1) return 0
        return ((itemCount - 1) * progress.coerceIn(0f, 1f)).roundToInt().coerceIn(0, itemCount - 1)
    }
}
