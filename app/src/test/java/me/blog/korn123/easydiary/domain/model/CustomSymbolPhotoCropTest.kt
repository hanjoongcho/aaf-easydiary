package me.blog.korn123.easydiary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.min

/**
 * The move, zoom and crop arithmetic of a custom symbol picture (issue #352).
 *
 * It checks the relative values the crop dialog hands to the repository: the same transform has to cut the same part
 * of the picture whatever size the dialog showed it at. A single 1200×900 photo pins the position rules, and the
 * drawn viewport formula is compared with `cropRect` so the viewport and the stored icon cannot show different parts.
 */
class CustomSymbolPhotoCropTest {
    @Test
    fun storedSymbolSize_is512AndTheCropSourceHoldsItEvenAtTheMaxZoom() {
        assertEquals(512, CustomSymbolPhotoCrop.OUTPUT_SIZE)
        assertEquals(2048, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE)
        // The source is read at SOURCE_MAX_SIZE, so a 4x zoomed crop still holds OUTPUT_SIZE native pixels.
        assertEquals(CustomSymbolPhotoCrop.OUTPUT_SIZE, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE / CustomSymbolPhotoCrop.MAX_ZOOM.toInt())
        assertTrue(CustomSymbolPhotoCrop.SOURCE_MAX_SIZE / CustomSymbolPhotoCrop.MAX_ZOOM >= CustomSymbolPhotoCrop.OUTPUT_SIZE)
    }

    @Test
    fun cropRect_atDefaultZoom_takesTheCenteredSquare() {
        val rect = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform())

        // The shortest side (900) is the side of the square, and the remaining 300 of width is split evenly.
        assertEquals(900, rect.size)
        assertEquals(150, rect.left)
        assertEquals(0, rect.top)
    }

    @Test
    fun cropRect_atDefaultZoom_takesTheWholeSquarePhoto() {
        val rect = CustomSymbolPhotoCrop.cropRect(800, 800, SymbolPhotoCropTransform())

        assertEquals(800, rect.size)
        assertEquals(0, rect.left)
        assertEquals(0, rect.top)
    }

    @Test
    fun cropRect_zoomingIn_shrinksTheSquareAroundTheCenter() {
        val rect = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = 2f))

        assertEquals(450, rect.size)
        assertEquals(375, rect.left)
        assertEquals(225, rect.top)
    }

    @Test
    fun cropRect_pushingThePhotoToItsEdges_movesTheSquareToBothEnds() {
        val left = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(offsetX = 1f))
        val right = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(offsetX = -1f))

        // offsetX = 1 moves the picture to its right end, so the left part of the picture is visible.
        assertEquals(0, left.left)
        assertEquals(300, right.left)
        // At 1x there is no room to move vertically.
        assertEquals(0, left.top)
        assertEquals(0, CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(offsetY = -1f)).top)
    }

    @Test
    fun cropRect_zoomedAndPushed_staysInsideThePhoto() {
        val right = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = 2f, offsetX = -1f))
        val top = CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = 2f, offsetY = -1f))

        assertEquals(450, right.size)
        assertEquals(750, right.left)
        assertEquals(450, top.size)
        assertEquals(450, top.top)
    }

    @Test
    fun cropRect_clampsZoomAndOffsetsOutOfRange() {
        // A zoom below the filled scale is raised to 1x, and a zoom above the limit is cut to 4x.
        assertEquals(900, CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = 0.25f)).size)
        assertEquals(225, CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = 12f)).size)
        // An out of range position is clamped to the end.
        assertEquals(0, CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(offsetX = 3f)).left)
        // A value that is not a number falls back to the default.
        assertEquals(900, CustomSymbolPhotoCrop.cropRect(1200, 900, SymbolPhotoCropTransform(zoom = Float.NaN)).size)
        assertEquals(0f, CustomSymbolPhotoCrop.clampOffset(Float.NaN), 0f)
    }

    @Test
    fun applyGesture_pannedFarToTheRight_stopsAtThePhotoEdge() {
        val panned =
            CustomSymbolPhotoCrop.applyGesture(
                current = SymbolPhotoCropTransform(),
                sourceWidth = 1200,
                sourceHeight = 900,
                viewportPx = 900f,
                panX = 450f,
            )

        // At 1x the picture can move only (1200 - 900) / 2 = 150px horizontally.
        assertEquals(1f, panned.offsetX, 0.001f)
        assertEquals(0f, panned.offsetY, 0f)
        assertEquals(0, CustomSymbolPhotoCrop.cropRect(1200, 900, panned).left)
    }

    @Test
    fun applyGesture_onASquarePhotoAtDefaultZoom_ignoresPanning() {
        // A square photo has no room to move at 1x, so dragging leaves it centred.
        val panned =
            CustomSymbolPhotoCrop.applyGesture(
                current = SymbolPhotoCropTransform(),
                sourceWidth = 800,
                sourceHeight = 800,
                viewportPx = 900f,
                panX = 300f,
                panY = -300f,
            )

        assertEquals(SymbolPhotoCropTransform(), panned)
    }

    @Test
    fun applyGesture_zoomKeepsThePointUnderTheFingers() {
        // Zooming twice around the right edge (+450px from the centre) has to leave that point in place.
        val zoomed =
            CustomSymbolPhotoCrop.applyGesture(
                current = SymbolPhotoCropTransform(),
                sourceWidth = 1200,
                sourceHeight = 900,
                viewportPx = 900f,
                zoomChange = 2f,
                focusX = 450f,
            )

        assertEquals(2f, zoomed.zoom, 0.001f)
        // After zooming, the room is (1200 * 2 - 900) / 2 = 750px and the picture is moved 450px to the left.
        assertEquals(-0.6f, zoomed.offsetX, 0.001f)
    }

    @Test
    fun applyGesture_clampsTheZoomToTheAllowedRange() {
        val tooFar =
            CustomSymbolPhotoCrop.applyGesture(
                current = SymbolPhotoCropTransform(),
                sourceWidth = 1200,
                sourceHeight = 900,
                viewportPx = 900f,
                zoomChange = 10f,
            )
        val tooSmall =
            CustomSymbolPhotoCrop.applyGesture(
                current = SymbolPhotoCropTransform(zoom = 2f),
                sourceWidth = 1200,
                sourceHeight = 900,
                viewportPx = 900f,
                zoomChange = 0.1f,
            )

        assertEquals(CustomSymbolPhotoCrop.MAX_ZOOM, tooFar.zoom, 0f)
        assertEquals(CustomSymbolPhotoCrop.MIN_ZOOM, tooSmall.zoom, 0f)
        // Back at 1x the moved position returns to the centre.
        assertEquals(0f, tooSmall.offsetX, 0f)
        assertEquals(0f, tooSmall.offsetY, 0f)
    }

    @Test
    fun theDrawnViewportAndTheCropRect_showTheSamePartOfThePhoto() {
        // The crop viewport draws the picture with the same formula as applyGesture, and the stored icon is cut with
        // cropRect: if the two differed, the viewport and the saved icon would show different parts.
        val sourceWidth = 1200
        val sourceHeight = 900
        val viewport = 900f
        val transforms =
            listOf(
                SymbolPhotoCropTransform(),
                SymbolPhotoCropTransform(zoom = 2f),
                SymbolPhotoCropTransform(zoom = 2f, offsetX = -1f),
                SymbolPhotoCropTransform(zoom = 3.5f, offsetX = 0.4f, offsetY = -0.7f),
                SymbolPhotoCropTransform(zoom = 4f, offsetX = 1f, offsetY = 1f),
            )

        transforms.forEach { crop ->
            val baseScale = viewport / min(sourceWidth, sourceHeight)
            val displayScale = baseScale * crop.zoom
            val displayWidth = sourceWidth * displayScale
            val displayHeight = sourceHeight * displayScale
            val centerX = viewport / 2f + crop.offsetX * (displayWidth - viewport) / 2f
            val centerY = viewport / 2f + crop.offsetY * (displayHeight - viewport) / 2f
            // The original coordinate of the viewport's top left corner and the visible size in px.
            val drawnLeft = (displayWidth / 2f - centerX) / displayScale
            val drawnTop = (displayHeight / 2f - centerY) / displayScale
            val drawnSize = viewport / displayScale

            val rect = CustomSymbolPhotoCrop.cropRect(sourceWidth, sourceHeight, crop)
            assertEquals("$crop 의 left", drawnLeft, rect.left.toFloat(), 1f)
            assertEquals("$crop 의 top", drawnTop, rect.top.toFloat(), 1f)
            assertEquals("$crop 의 size", drawnSize, rect.size.toFloat(), 1f)
        }
    }
}
