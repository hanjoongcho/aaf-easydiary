package me.blog.korn123.easydiary.views

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FastScrollMathTest {
    private val delta = 0.0001f

    @Test
    fun progressIsZeroAtTheTop() {
        assertEquals(0f, FastScrollMath.progress(offset = 0, range = 10_000, extent = 1_000), delta)
    }

    @Test
    fun progressIsOneAtTheBottom() {
        assertEquals(1f, FastScrollMath.progress(offset = 9_000, range = 10_000, extent = 1_000), delta)
    }

    @Test
    fun progressIsHalfWayInTheMiddle() {
        assertEquals(0.5f, FastScrollMath.progress(offset = 4_500, range = 10_000, extent = 1_000), delta)
    }

    @Test
    fun progressIsZeroWhenTheContentFitsTheViewport() {
        assertEquals(0f, FastScrollMath.progress(offset = 0, range = 800, extent = 800), delta)
        assertEquals(0f, FastScrollMath.progress(offset = 0, range = 0, extent = 0), delta)
    }

    @Test
    fun progressIsClampedToTheScrollableRange() {
        assertEquals(1f, FastScrollMath.progress(offset = 20_000, range = 10_000, extent = 1_000), delta)
        assertEquals(0f, FastScrollMath.progress(offset = -50, range = 10_000, extent = 1_000), delta)
    }

    @Test
    fun thumbTakesTheVisibleShareOfTheTrack() {
        assertEquals(100, FastScrollMath.thumbHeight(trackHeight = 1_000, range = 10_000, extent = 1_000, minThumbHeight = 52))
    }

    @Test
    fun thumbIsNeverShorterThanTheMinimum() {
        // A 1 % share of a 1000 px track would be 10 px; the thumb stays grabbable at 52 px.
        assertEquals(52, FastScrollMath.thumbHeight(trackHeight = 1_000, range = 100_000, extent = 1_000, minThumbHeight = 52))
    }

    @Test
    fun thumbIsNeverTallerThanTheTrack() {
        assertEquals(40, FastScrollMath.thumbHeight(trackHeight = 40, range = 10_000, extent = 1_000, minThumbHeight = 52))
        assertEquals(0, FastScrollMath.thumbHeight(trackHeight = 0, range = 10_000, extent = 1_000, minThumbHeight = 52))
    }

    @Test
    fun thumbFillsTheTrackWhenTheContentFits() {
        // Nothing to scroll means the scroller is not drawn; the thumb would cover the whole track.
        assertEquals(1_000, FastScrollMath.thumbHeight(trackHeight = 1_000, range = 800, extent = 800, minThumbHeight = 52))
    }

    @Test
    fun thumbSitsAtTheTopAndBottomOfTheTrack() {
        assertEquals(10, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 1_000, thumbHeight = 100, progress = 0f))
        assertEquals(910, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 1_000, thumbHeight = 100, progress = 1f))
        assertEquals(460, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 1_000, thumbHeight = 100, progress = 0.5f))
    }

    @Test
    fun thumbTopIsClampedWhenProgressIsOutOfBounds() {
        assertEquals(10, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 1_000, thumbHeight = 100, progress = -1f))
        assertEquals(910, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 1_000, thumbHeight = 100, progress = 2f))
    }

    @Test
    fun thumbTopStaysAtTheTrackTopWhenTheThumbFillsIt() {
        assertEquals(10, FastScrollMath.thumbTop(trackTop = 10, trackHeight = 100, thumbHeight = 100, progress = 0.7f))
    }

    @Test
    fun scrollTargetCoversTheWholeScrollableRange() {
        assertEquals(0, FastScrollMath.scrollTarget(progress = 0f, range = 10_000, extent = 1_000))
        assertEquals(9_000, FastScrollMath.scrollTarget(progress = 1f, range = 10_000, extent = 1_000))
        assertEquals(4_500, FastScrollMath.scrollTarget(progress = 0.5f, range = 10_000, extent = 1_000))
        assertEquals(0, FastScrollMath.scrollTarget(progress = 0.5f, range = 1_000, extent = 1_000))
    }

    @Test
    fun draggingBackToTheSameProgressLandsOnTheSameThumbTop() {
        val trackTop = 24
        val trackHeight = 1_800
        val thumbHeight = 120
        val progress = 0.37f
        val thumbTop = FastScrollMath.thumbTop(trackTop, trackHeight, thumbHeight, progress)
        val draggedBack = (thumbTop - trackTop).toFloat() / (trackHeight - thumbHeight)
        assertEquals(progress, draggedBack, 0.0005f)
    }

    @Test
    fun sectionPositionMapsProgressToAdapterPositions() {
        assertEquals(0, FastScrollMath.sectionPosition(progress = 0f, itemCount = 100))
        assertEquals(99, FastScrollMath.sectionPosition(progress = 1f, itemCount = 100))
        assertEquals(50, FastScrollMath.sectionPosition(progress = 0.5f, itemCount = 101))
        assertEquals(0, FastScrollMath.sectionPosition(progress = 0.8f, itemCount = 1))
        assertEquals(0, FastScrollMath.sectionPosition(progress = 0.8f, itemCount = 0))
    }

    @Test
    fun sectionPositionIsClampedForOutOfRangeProgress() {
        assertEquals(0, FastScrollMath.sectionPosition(progress = -0.5f, itemCount = 10))
        assertEquals(9, FastScrollMath.sectionPosition(progress = 1.5f, itemCount = 10))
    }

    @Test
    fun rowsFollowTheSpanCount() {
        assertEquals(0, FastScrollMath.rowCount(itemCount = 0, spanCount = 2))
        assertEquals(100, FastScrollMath.rowCount(itemCount = 100, spanCount = 1))
        assertEquals(50, FastScrollMath.rowCount(itemCount = 100, spanCount = 2))
        assertEquals(51, FastScrollMath.rowCount(itemCount = 101, spanCount = 2))
        assertEquals(100, FastScrollMath.rowCount(itemCount = 100, spanCount = 0))
    }

    @Test
    fun dragStartsOnTheFirstItemAndEndsOnTheLastRow() {
        assertEquals(FastScrollMath.DragTarget(0, 0), FastScrollMath.dragTarget(0f, 100, 1, 50f))
        // Progress 1 is one row past the last one, which the end of the content brings back into view.
        assertEquals(FastScrollMath.DragTarget(99, -50), FastScrollMath.dragTarget(1f, 100, 1, 50f))
    }

    @Test
    fun dragLandsOnTheRowUnderTheFinger() {
        assertEquals(FastScrollMath.DragTarget(50, 0), FastScrollMath.dragTarget(0.5f, 100, 1, 50f))
        // Half a row past the middle: the row is scrolled 25 px above the top of the viewport.
        assertEquals(FastScrollMath.DragTarget(25, -25), FastScrollMath.dragTarget(0.255f, 100, 1, 50f))
    }

    @Test
    fun dragTargetOfAGridStartsAtTheFirstItemOfTheRow() {
        // 101 items in two columns: 51 rows, row 25 starts at item 50.
        assertEquals(FastScrollMath.DragTarget(50, -25), FastScrollMath.dragTarget(0.5f, 101, 2, 50f))
        // The last row of an odd list starts on the item before the last one.
        assertEquals(FastScrollMath.DragTarget(2, -50), FastScrollMath.dragTarget(1f, 3, 2, 50f))
    }

    @Test
    fun dragTargetIsClampedForOutOfRangeProgressAndUnknownRowHeight() {
        assertEquals(FastScrollMath.DragTarget(0, 0), FastScrollMath.dragTarget(-0.4f, 100, 1, 50f))
        assertEquals(FastScrollMath.DragTarget(99, -50), FastScrollMath.dragTarget(1.6f, 100, 1, 50f))
        assertEquals(FastScrollMath.DragTarget(50, 0), FastScrollMath.dragTarget(0.505f, 100, 1, 0f))
    }

    @Test
    fun dragTargetOfAnEmptyListIsNothing() {
        assertNull(FastScrollMath.dragTarget(0f, 0, 1, 50f))
        assertNull(FastScrollMath.dragTarget(0.5f, 0, 2, 50f))
    }

    @Test
    fun draggingToAnyProgressStaysInsideTheList() {
        listOf(1, 2, 3, 7, 100, 4_321).forEach { itemCount ->
            listOf(1, 2, 3).forEach { spanCount ->
                (0..20).forEach { step ->
                    val target = FastScrollMath.dragTarget(step / 20f, itemCount, spanCount, 120f)!!
                    assertTrue(target.position in 0 until itemCount)
                    assertTrue(target.position % (if (spanCount <= itemCount) spanCount else 1) == 0)
                    assertTrue(target.offset in -120..0)
                }
            }
        }
    }
}
