package me.blog.korn123.easydiary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The crop arithmetic of an attached diary photo: free corners, the fixed 자유/1:1/4:3/16:9 modes, clamping and the
 * pixel rectangle cut from the full resolution decode.
 */
class AttachedPhotoCropTest {
    @Test
    fun clamp_keepsTheRectInsideAndAtLeastTheMinimumSize() {
        val clamped = AttachedPhotoCrop.clamp(NormalizedCropRect(left = -0.2f, top = 0.9f, width = 0.01f, height = 0.4f))

        assertEquals(0f, clamped.left, 0f)
        assertEquals(AttachedPhotoCrop.MIN_SIZE, clamped.width, 0f)
        assertEquals(1f - clamped.height, clamped.top, 0.0001f)
    }

    @Test
    fun clamp_aValueThatIsNotANumber_fallsBackToTheWholePicture() {
        val clamped = AttachedPhotoCrop.clamp(NormalizedCropRect(left = Float.NaN, top = 0.2f, width = Float.NaN, height = 0.5f))

        assertEquals(0f, clamped.left, 0f)
        assertEquals(1f, clamped.width, 0f)
        assertEquals(0.5f, clamped.height, 0f)
        assertEquals(0.2f, clamped.top, 0f)
    }

    @Test
    fun fitAspectRect_squareOnALandscapePhoto_isTheCentredMaximalSquare() {
        val square = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.SQUARE, 4000, 3000)

        assertEquals(1f, square.height, 0f)
        assertEquals(0.75f, square.width, 0.0001f)
        assertEquals(0.125f, square.left, 0.0001f)
        assertEquals(0f, square.top, 0f)
    }

    @Test
    fun fitAspectRect_4_3OnA4_3Photo_coversTheWholePicture() {
        val rect = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.RATIO_4_3, 1600, 1200)

        assertEquals(0f, rect.left, 0.0001f)
        assertEquals(0f, rect.top, 0.0001f)
        assertEquals(1f, rect.width, 0.0001f)
        assertEquals(1f, rect.height, 0.0001f)
    }

    @Test
    fun fitAspectRect_16_9OnAPortraitPhoto_spansTheWidthAndIsCentredVertically() {
        // A 3000×4000 picture has an aspect of 0.75; 16:9 takes the full width and 0.75 / (16/9) of the height.
        val rect = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.RATIO_16_9, 3000, 4000)

        assertEquals(1f, rect.width, 0.0001f)
        assertEquals(0.421875f, rect.height, 0.0001f)
        assertEquals(0f, rect.left, 0f)
        assertEquals((1f - 0.421875f) / 2f, rect.top, 0.0001f)
    }

    @Test
    fun fitAspectRect_free_startsOnTheWholePicture() {
        assertEquals(
            NormalizedCropRect(0f, 0f, 1f, 1f),
            AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.FREE, 1200, 900),
        )
    }

    @Test
    fun normalizedRatio_convertsThePixelRatioToTheFractionRatio() {
        // On a 1200×900 photo a 4:3 box has the same ratio in fractions (normW/normH = 1).
        assertEquals(1f, AttachedPhotoCrop.normalizedRatio(PhotoCropAspect.RATIO_4_3, 1200, 900), 0.0001f)
        // On a portrait 3000×4000 photo a 16:9 box is 16/9 * 4/3 times wider than high in fractions.
        assertEquals(
            16f / 9f * 4000f / 3000f,
            AttachedPhotoCrop.normalizedRatio(PhotoCropAspect.RATIO_16_9, 3000, 4000),
            0.0001f,
        )
        assertEquals(0f, AttachedPhotoCrop.normalizedRatio(PhotoCropAspect.FREE, 1200, 900), 0f)
    }

    @Test
    fun translate_movesTheRectAndStopsAtTheEdges() {
        val rect = NormalizedCropRect(0.2f, 0.2f, 0.5f, 0.5f)

        val moved = AttachedPhotoCrop.translate(rect, 0.1f, -0.1f)
        assertEquals(0.3f, moved.left, 0.0001f)
        assertEquals(0.1f, moved.top, 0.0001f)
        assertEquals(0.5f, moved.width, 0.0001f)
        assertEquals(0.5f, moved.height, 0.0001f)

        val atEdge = AttachedPhotoCrop.translate(rect, 0.8f, 0.8f)
        assertEquals(0.5f, atEdge.left, 0.0001f)
        assertEquals(0.5f, atEdge.top, 0.0001f)
    }

    @Test
    fun resizeFree_bottomRightDragsTheCornerToThePointer() {
        val rect = NormalizedCropRect(0.1f, 0.2f, 0.5f, 0.5f)

        val resized = AttachedPhotoCrop.resizeFree(rect, CropHandle.BOTTOM_RIGHT, 0.8f, 0.9f)

        assertEquals(0.1f, resized.left, 0.0001f)
        assertEquals(0.2f, resized.top, 0.0001f)
        assertEquals(0.7f, resized.width, 0.0001f)
        assertEquals(0.7f, resized.height, 0.0001f)
    }

    @Test
    fun resizeFree_topLeft_keepsTheOppositeCornerAndTheMinimumSize() {
        val rect = NormalizedCropRect(0.2f, 0.2f, 0.5f, 0.5f)

        val resized = AttachedPhotoCrop.resizeFree(rect, CropHandle.TOP_LEFT, 0.9f, 0.9f)

        // The top-left corner stops one minimum size before the fixed bottom-right corner (0.7, 0.7).
        assertEquals(0.7f - AttachedPhotoCrop.MIN_SIZE, resized.left, 0.0001f)
        assertEquals(0.7f - AttachedPhotoCrop.MIN_SIZE, resized.top, 0.0001f)
        assertEquals(AttachedPhotoCrop.MIN_SIZE, resized.width, 0.0001f)
        assertEquals(AttachedPhotoCrop.MIN_SIZE, resized.height, 0.0001f)
    }

    @Test
    fun resizeFree_pointerOutsideThePicture_isClampedToTheEdge() {
        val rect = NormalizedCropRect(0.2f, 0.2f, 0.5f, 0.5f)

        val resized = AttachedPhotoCrop.resizeFree(rect, CropHandle.TOP_RIGHT, 1.4f, -0.3f)

        assertEquals(0.2f, resized.left, 0.0001f)
        assertEquals(0f, resized.top, 0.0001f)
        assertEquals(0.8f, resized.width, 0.0001f)
        assertEquals(0.7f, resized.height, 0.0001f)
    }

    @Test
    fun resizeAspectLocked_4_3OnA4_3Photo_keepsThePixelRatio() {
        val start = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.RATIO_4_3, 1200, 900)
        val ratio = AttachedPhotoCrop.normalizedRatio(PhotoCropAspect.RATIO_4_3, 1200, 900)

        val resized = AttachedPhotoCrop.resizeAspectLocked(start, CropHandle.BOTTOM_RIGHT, 0.5f, 0.5f, ratio)

        // The top-left corner (0, 0) stays fixed while the bottom-right corner follows the finger.
        assertEquals(0f, resized.left, 0.0001f)
        assertEquals(0f, resized.top, 0.0001f)
        assertEquals(0.5f, resized.width, 0.0001f)
        assertEquals(0.5f, resized.height, 0.0001f)
        assertPixelRatio(4f / 3f, resized, 1200, 900)
    }

    @Test
    fun resizeAspectLocked_16_9OnASquarePhoto_staysInsideWhenTheFingerOvershoots() {
        val start = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.RATIO_16_9, 1000, 1000)

        val resized = AttachedPhotoCrop.resizeAspectLocked(start, CropHandle.BOTTOM_RIGHT, 0.9f, 0.9f, 16f / 9f)

        // The box can only grow to the full width, anchored at its top-left corner; the height follows at 9/16.
        assertEquals(0f, resized.left, 0.0001f)
        assertEquals(start.top, resized.top, 0.0001f)
        assertEquals(1f, resized.width, 0.0001f)
        assertEquals(9f / 16f, resized.height, 0.0001f)
        assertPixelRatio(16f / 9f, resized, 1000, 1000)
    }

    @Test
    fun resizeAspectLocked_topLeft_keepsTheOppositeCornerFixed() {
        val start = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.RATIO_16_9, 1000, 1000)
        val ratio = 16f / 9f

        val resized = AttachedPhotoCrop.resizeAspectLocked(start, CropHandle.TOP_LEFT, 0.4f, 0.3f, ratio)

        // The bottom-right corner of the starting box stayed at (1, start.top + start.height).
        assertEquals(1f, resized.left + resized.width, 0.0001f)
        assertEquals(start.top + start.height, resized.top + resized.height, 0.0001f)
        assertEquals(0.3f, resized.top, 0.0001f)
        assertPixelRatio(ratio, resized, 1000, 1000)
    }

    @Test
    fun resizeAspectLocked_neverGetsSmallerThanTheMinimumSize() {
        val start = AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.SQUARE, 800, 800)

        val resized = AttachedPhotoCrop.resizeAspectLocked(start, CropHandle.BOTTOM_RIGHT, 0.01f, 0.01f, 1f)

        assertEquals(AttachedPhotoCrop.MIN_SIZE, resized.width, 0.0001f)
        assertEquals(AttachedPhotoCrop.MIN_SIZE, resized.height, 0.0001f)
    }

    @Test
    fun resizeAspectLocked_insideDragLeavesTheBoxAsItIs() {
        val rect = NormalizedCropRect(0.1f, 0.1f, 0.5f, 0.4f)

        assertEquals(
            rect,
            AttachedPhotoCrop.resizeAspectLocked(rect, CropHandle.INSIDE, 0.9f, 0.9f, 16f / 9f),
        )
    }

    @Test
    fun toPixelRect_mapsTheFractionsToPixels() {
        val rect = NormalizedCropRect(0.25f, 0.25f, 0.5f, 0.5f)

        val pixels = AttachedPhotoCrop.toPixelRect(400, 300, rect)

        assertEquals(100, pixels.left)
        assertEquals(75, pixels.top)
        assertEquals(200, pixels.width)
        assertEquals(150, pixels.height)
    }

    @Test
    fun toPixelRect_theWholePicture_returnsEveryPixel() {
        val pixels = AttachedPhotoCrop.toPixelRect(4001, 3001, NormalizedCropRect(0f, 0f, 1f, 1f))

        assertEquals(0, pixels.left)
        assertEquals(0, pixels.top)
        assertEquals(4001, pixels.width)
        assertEquals(3001, pixels.height)
    }

    @Test
    fun toPixelRect_aRectOutsideThePicture_staysInsideAndIsAtLeastOnePixel() {
        val pixels = AttachedPhotoCrop.toPixelRect(500, 500, NormalizedCropRect(left = 2f, top = -1f, width = 0.01f, height = 0.01f))

        assertTrue(pixels.left >= 0)
        assertTrue(pixels.top >= 0)
        assertTrue(pixels.left + pixels.width <= 500)
        assertTrue(pixels.top + pixels.height <= 500)
        assertTrue(pixels.width >= 1)
        assertTrue(pixels.height >= 1)
    }

    @Test
    fun nextRotation_stepsThroughQuarterTurnsAndWrapsBackToZero() {
        assertEquals(90, AttachedPhotoCrop.nextRotation(0))
        assertEquals(180, AttachedPhotoCrop.nextRotation(90))
        assertEquals(270, AttachedPhotoCrop.nextRotation(180))
        assertEquals(0, AttachedPhotoCrop.nextRotation(270))
    }

    @Test
    fun normalizeRotation_wrapsNegativeAndOutOfRangeAnglesIntoTheFourSteps() {
        assertEquals(0, AttachedPhotoCrop.normalizeRotation(360))
        assertEquals(270, AttachedPhotoCrop.normalizeRotation(-90))
        assertEquals(90, AttachedPhotoCrop.normalizeRotation(450))
    }

    @Test
    fun rotatedSize_swapsWidthAndHeightOnlyAt90And270() {
        assertEquals(4000, AttachedPhotoCrop.rotatedWidth(4000, 3000, 0))
        assertEquals(3000, AttachedPhotoCrop.rotatedHeight(4000, 3000, 0))

        assertEquals(3000, AttachedPhotoCrop.rotatedWidth(4000, 3000, 90))
        assertEquals(4000, AttachedPhotoCrop.rotatedHeight(4000, 3000, 90))

        assertEquals(4000, AttachedPhotoCrop.rotatedWidth(4000, 3000, 180))
        assertEquals(3000, AttachedPhotoCrop.rotatedHeight(4000, 3000, 180))

        assertEquals(3000, AttachedPhotoCrop.rotatedWidth(4000, 3000, 270))
        assertEquals(4000, AttachedPhotoCrop.rotatedHeight(4000, 3000, 270))
    }

    @Test
    fun fitRotatedAspectRect_usesTheSwappedSizeAfterAQuarterTurn() {
        // A 4000×3000 landscape photo turned 90° is 3000×4000: a 4:3 box spans the width and is centred vertically.
        val rect = AttachedPhotoCrop.fitRotatedAspectRect(PhotoCropAspect.RATIO_4_3, 4000, 3000, 90)

        assertEquals(1f, rect.width, 0.0001f)
        assertEquals(0.5625f, rect.height, 0.0001f)
        assertEquals(0f, rect.left, 0f)
        assertEquals((1f - 0.5625f) / 2f, rect.top, 0.0001f)

        val pixels = AttachedPhotoCrop.toPixelRect(3000, 4000, rect)
        assertEquals(3000, pixels.width)
        assertEquals(2250, pixels.height)
        assertEquals(4f / 3f, pixels.width.toFloat() / pixels.height.toFloat(), 0.001f)
    }

    @Test
    fun fitRotatedAspectRect_90_180_270_stayInsideTheRotatedPicture() {
        listOf(90, 180, 270).forEach { degrees ->
            val width = AttachedPhotoCrop.rotatedWidth(4000, 3000, degrees)
            val height = AttachedPhotoCrop.rotatedHeight(4000, 3000, degrees)
            val rect = AttachedPhotoCrop.fitRotatedAspectRect(PhotoCropAspect.RATIO_16_9, 4000, 3000, degrees)
            val pixels = AttachedPhotoCrop.toPixelRect(width, height, rect)

            assertTrue(pixels.left >= 0 && pixels.top >= 0)
            assertTrue(pixels.left + pixels.width <= width && pixels.top + pixels.height <= height)
            assertEquals(16f / 9f, pixels.width.toFloat() / pixels.height.toFloat(), 0.01f)
        }
    }

    @Test
    fun reset_returnsToRotationZeroAndTheWholePicture() {
        // Four taps bring the rotation back to 0°, and 초기화 resets the picture to that same 0° default.
        val afterFullTurn = AttachedPhotoCrop.nextRotation(270)
        assertEquals(0, afterFullTurn)
        assertEquals(4000, AttachedPhotoCrop.rotatedWidth(4000, 3000, afterFullTurn))
        assertEquals(3000, AttachedPhotoCrop.rotatedHeight(4000, 3000, afterFullTurn))
        assertEquals(
            NormalizedCropRect(0f, 0f, 1f, 1f),
            AttachedPhotoCrop.fitRotatedAspectRect(PhotoCropAspect.FREE, 4000, 3000, afterFullTurn),
        )
    }

    private fun assertPixelRatio(
        expected: Float,
        rect: NormalizedCropRect,
        sourceWidth: Int,
        sourceHeight: Int,
    ) {
        val pixelWidth = rect.width * sourceWidth
        val pixelHeight = rect.height * sourceHeight
        assertEquals(expected, pixelWidth / pixelHeight, 0.001f)
    }
}
