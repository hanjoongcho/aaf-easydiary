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
    /** Adapter position and offset that show the row a dragged thumb points at. */
    data class DragTarget(
        val position: Int,
        val offset: Int,
    )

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
     * Height of the thumb inside [trackHeight]: always the same [fixedThumbHeight] (52 dp), so the
     * thumb reads as a handle of one size instead of growing with the visible share of the content.
     *
     * Growing it with the content made a list of a few items show a thumb that covered most of the
     * track and looked like a second scrollbar; the size the finger grabs is not a measure of how
     * much there is to scroll. A track shorter than the thumb clamps it, and a track without height
     * gets no thumb at all. Whether there is anything to scroll is the view's business: with nothing
     * to scroll it keeps the whole scroller hidden instead of asking for a size here.
     */
    fun thumbHeight(
        trackHeight: Int,
        fixedThumbHeight: Int,
    ): Int {
        if (trackHeight <= 0) return 0
        return fixedThumbHeight.coerceIn(0, trackHeight)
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

    /**
     * Rows a list of [itemCount] items makes up when the layout shows [spanCount] items side by side.
     */
    fun rowCount(
        itemCount: Int,
        spanCount: Int,
    ): Int {
        if (itemCount <= 0) return 0
        val span = spanCount.coerceAtLeast(1)
        return (itemCount + span - 1) / span
    }

    /**
     * Row to show when the thumb is dragged to [progress], as the pair
     * `LinearLayoutManager.scrollToPositionWithOffset()` takes: the first item of the row and how
     * far that row is scrolled above the top of the viewport (a negative offset, at most one
     * [rowHeight]).
     *
     * The rows are spread evenly over the whole list instead of following the real (and possibly
     * uneven) item heights, which is what lets one jump reach any position: dragging then lands
     * close to the finger and never walks the list through every item in between.
     */
    fun dragTarget(
        progress: Float,
        itemCount: Int,
        spanCount: Int,
        rowHeight: Float,
    ): DragTarget? {
        if (itemCount <= 0) return null
        val span = spanCount.coerceAtLeast(1)
        val rows = rowCount(itemCount, span)
        val row = progress.coerceIn(0f, 1f) * rows
        val rowIndex = row.toInt().coerceIn(0, rows - 1)
        val rowFraction = (row - rowIndex).coerceIn(0f, 1f)
        val position = (rowIndex * span).coerceIn(0, itemCount - 1)
        val offset = if (rowHeight > 0f) -(rowFraction * rowHeight) else 0f
        return DragTarget(position = position, offset = offset.roundToInt())
    }
}
