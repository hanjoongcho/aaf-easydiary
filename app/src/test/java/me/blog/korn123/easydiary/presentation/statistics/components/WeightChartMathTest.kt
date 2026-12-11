package me.blog.korn123.easydiary.presentation.statistics.components

import me.blog.korn123.easydiary.domain.model.WeightAxis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The measuring the weight chart does before it draws.
 *
 * The chart is drawn in a 500dp dashboard card and on the whole screen, at every font setting the app offers, so the
 * number of weight guides and the number of dates it can state come out of the room it is given. The tests pin that
 * arithmetic — the guides divide the twenty-kilogram window into round steps, a date label is dropped rather than
 * written over its neighbour, the last date keeps its place when it has the room, and a value is stated over every
 * point or over none — and the geometry that places a point, a weight and a tap on the same plot.
 */
class WeightChartMathTest {
    private val delta = 0.001F

    @Test
    fun `a tall plot keeps nine guides and a short one five`() {
        assertEquals(9, WeightChartMath.tickCount(plotHeightPx = 400F, labelHeightPx = 20F, gapPx = 6F))
        assertEquals(5, WeightChartMath.tickCount(plotHeightPx = 200F, labelHeightPx = 20F, gapPx = 6F))
        assertEquals(3, WeightChartMath.tickCount(plotHeightPx = 60F, labelHeightPx = 20F, gapPx = 6F))
    }

    @Test
    fun `a plot without room still states three guides`() {
        assertEquals(3, WeightChartMath.tickCount(plotHeightPx = 0F, labelHeightPx = 20F, gapPx = 6F))
        assertEquals(3, WeightChartMath.tickCount(plotHeightPx = 40F, labelHeightPx = 0F, gapPx = 6F))
    }

    @Test
    fun `the guides divide the twenty kilogram window into round steps`() {
        val axis = WeightAxis(minKg = 60F, maxKg = 80F)

        assertEquals(listOf(60F, 70F, 80F), axis.ticks(3))
        assertEquals(listOf(60F, 65F, 70F, 75F, 80F), axis.ticks(5))
        assertEquals(listOf(60F, 62.5F, 65F, 67.5F, 70F, 72.5F, 75F, 77.5F, 80F), axis.ticks(9))
        assertEquals(listOf(60F), axis.ticks(1))
    }

    @Test
    fun `every point keeps its date when the dates are far enough apart`() {
        assertEquals((0..9).toList(), WeightChartMath.labelledIndices(count = 10, plotWidthPx = 900F, labelWidthPx = 90F, gapPx = 8F))
    }

    @Test
    fun `dates are thinned to a stride that fits`() {
        // Forty-eight points over 300 px are 6 px apart; a 90 px date needs a stride of sixteen.
        assertEquals(listOf(0, 16, 32), WeightChartMath.labelledIndices(count = 48, plotWidthPx = 300F, labelWidthPx = 90F, gapPx = 8F))
    }

    @Test
    fun `the last point keeps its date when it has the room`() {
        assertEquals(listOf(0, 1), WeightChartMath.labelledIndices(count = 2, plotWidthPx = 100F, labelWidthPx = 90F, gapPx = 8F))
        assertEquals(listOf(0, 6), WeightChartMath.labelledIndices(count = 12, plotWidthPx = 200F, labelWidthPx = 90F, gapPx = 8F))
    }

    @Test
    fun `a plot too narrow for two dates states one in its middle`() {
        assertEquals(listOf(4), WeightChartMath.labelledIndices(count = 10, plotWidthPx = 50F, labelWidthPx = 90F, gapPx = 8F))
        assertEquals(listOf(0), WeightChartMath.labelledIndices(count = 1, plotWidthPx = 50F, labelWidthPx = 90F, gapPx = 8F))
        assertEquals(emptyList<Int>(), WeightChartMath.labelledIndices(count = 0, plotWidthPx = 50F, labelWidthPx = 90F, gapPx = 8F))
    }

    @Test
    fun `values are stated over every point or over none`() {
        assertTrue(WeightChartMath.valuesFit(count = 12, plotWidthPx = 360F, labelWidthPx = 24F, gapPx = 6F))
        assertFalse(WeightChartMath.valuesFit(count = 30, plotWidthPx = 330F, labelWidthPx = 24F, gapPx = 6F))
        assertTrue(WeightChartMath.valuesFit(count = 1, plotWidthPx = 330F, labelWidthPx = 24F, gapPx = 6F))
        assertFalse(WeightChartMath.valuesFit(count = 0, plotWidthPx = 330F, labelWidthPx = 24F, gapPx = 6F))
    }

    @Test
    fun `a point is placed between the ends of its axis`() {
        val geometry = WeightChartGeometry(left = 100F, top = 0F, right = 500F, bottom = 200F)

        assertTrue(geometry.isUsable)
        assertEquals(100F, geometry.xOf(x = 0, xMin = 0, xMax = 4), delta)
        assertEquals(300F, geometry.xOf(x = 2, xMin = 0, xMax = 4), delta)
        assertEquals(500F, geometry.xOf(x = 4, xMin = 0, xMax = 4), delta)
        assertEquals(172.727F, geometry.xOf(x = 3, xMin = 1, xMax = 12), delta)
    }

    @Test
    fun `a line of one point is drawn in the middle of the plot`() {
        val geometry = WeightChartGeometry(left = 100F, top = 0F, right = 500F, bottom = 200F)

        assertEquals(300F, geometry.xOf(x = 0, xMin = 0, xMax = 0), delta)
        assertEquals(400F, geometry.spacing(xMin = 0, xMax = 0), delta)
    }

    @Test
    fun `a weight is placed in the axis window and kept on the edge outside it`() {
        val geometry = WeightChartGeometry(left = 100F, top = 0F, right = 500F, bottom = 200F)
        val axis = WeightAxis(minKg = 60F, maxKg = 80F)

        assertEquals(200F, geometry.yOf(weightKg = 60F, axis = axis), delta)
        assertEquals(100F, geometry.yOf(weightKg = 70F, axis = axis), delta)
        assertEquals(0F, geometry.yOf(weightKg = 80F, axis = axis), delta)
        assertEquals(0F, geometry.yOf(weightKg = 95F, axis = axis), delta)
        assertEquals(200F, geometry.yOf(weightKg = 40F, axis = axis), delta)
    }

    @Test
    fun `a tap is read as the point it is closest to`() {
        val geometry = WeightChartGeometry(left = 100F, top = 0F, right = 500F, bottom = 200F)

        assertEquals(0, geometry.xAt(positionX = 90F, xMin = 0, xMax = 4))
        assertEquals(2, geometry.xAt(positionX = 300F, xMin = 0, xMax = 4))
        assertEquals(4, geometry.xAt(positionX = 620F, xMin = 0, xMax = 4))
        assertEquals(1, geometry.xAt(positionX = 110F, xMin = 1, xMax = 12))
    }

    @Test
    fun `a plot of no area draws nothing`() {
        assertFalse(WeightChartGeometry(left = 100F, top = 0F, right = 100F, bottom = 200F).isUsable)
        assertFalse(WeightChartGeometry(left = 100F, top = 100F, right = 500F, bottom = 100F).isUsable)
    }
}
