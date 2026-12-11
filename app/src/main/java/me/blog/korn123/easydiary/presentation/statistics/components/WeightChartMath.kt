package me.blog.korn123.easydiary.presentation.statistics.components

import me.blog.korn123.easydiary.domain.model.WeightAxis
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The room the weight chart draws its plot in: the points of a line run across it from [left] to [right] and the
 * weights rise from [bottom] to [top].
 *
 * The x-axis is read in the units the chart counts in — the place of an entry in the line, or the month of a year —
 * so a point, the date or month under it and the finger that chooses it all sit on the same unit.
 */
internal class WeightChartGeometry(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    private val plotWidth: Float get() = (right - left).coerceAtLeast(1F)
    private val plotHeight: Float get() = (bottom - top).coerceAtLeast(1F)

    /** Whether the card left room to draw a plot at all: a card of no height draws nothing instead of folding. */
    val isUsable: Boolean get() = right > left && bottom > top

    /**
     * Where the point of x-value [x] sits between [xMin] and [xMax].
     *
     * A line of one point (an entry, or a month of a year that holds one) has no span to spread over, so its point is
     * drawn in the middle of the plot instead of on an edge where half of it would be cut off.
     */
    fun xOf(
        x: Int,
        xMin: Int,
        xMax: Int,
    ): Float = if (xMax <= xMin) (left + right) / 2F else left + (x - xMin).toFloat() / (xMax - xMin) * plotWidth

    /** Where the weight [weightKg] sits in [axis]. A weight outside the window is kept on the plot's edge. */
    fun yOf(
        weightKg: Float,
        axis: WeightAxis,
    ): Float {
        if (axis.spanKg <= 0F) return bottom
        return bottom - ((weightKg - axis.minKg) / axis.spanKg).coerceIn(0F, 1F) * plotHeight
    }

    /** The x-value nearest to [positionX], so a tap or a drag chooses the point it is closest to. */
    fun xAt(
        positionX: Float,
        xMin: Int,
        xMax: Int,
    ): Int {
        if (xMax <= xMin) return xMin
        val step = ((positionX - left) / plotWidth * (xMax - xMin)).roundToInt()
        return step.coerceIn(0, xMax - xMin) + xMin
    }

    /** How far apart two neighbouring x-values are drawn, which is what the labels and values have to fit in. */
    fun spacing(
        xMin: Int,
        xMax: Int,
    ): Float = if (xMax <= xMin) plotWidth else plotWidth / (xMax - xMin)
}

/**
 * The measuring the weight chart does before it draws: how many gridlines of weights fit, which points of the line
 * have room for their date, and which have room for their value.
 *
 * All of it is plain arithmetic, so it is pinned by unit tests instead of by looking at a screen: the chart draws at
 * the font setting the writer saved and in cards of very different heights, and the counts of guides and labels have
 * to come out of the room that is actually left rather than out of a constant that fits one of them.
 */
internal object WeightChartMath {
    /**
     * How many gridlines of weights the plot holds: three, five or nine, so the twenty-kilogram window is divided into
     * ten, five or two and a half kilogram steps.
     *
     * A count that is not one of those would state a weight on a guide that is not a round step of the window
     * (`62.9kg`), so a plot with room for seven guides is drawn with five and one with room for four keeps three.
     */
    fun tickCount(
        plotHeightPx: Float,
        labelHeightPx: Float,
        gapPx: Float,
        maxTicks: Int = MAX_TICKS,
    ): Int {
        if (plotHeightPx <= 0F || labelHeightPx <= 0F) return MIN_TICKS
        val fit = ((plotHeightPx + gapPx) / (labelHeightPx + gapPx)).toInt()
        return TICK_STEPS.lastOrNull { step -> step <= fit && step <= maxTicks } ?: MIN_TICKS
    }

    /**
     * Which indices of [count] points keep their label when the labels are [labelWidthPx] wide and the plot is
     * [plotWidthPx] wide.
     *
     * Every point is labelled when the points are far enough apart. Otherwise the labels are thinned to a stride that
     * fits, the first point keeps its label (the line is read from where it starts) and the last point keeps its own
     * when the room is there — that is the entry a writer looks for. A plot too narrow for even two labels states one
     * point in its middle rather than a label cut off at either end.
     */
    fun labelledIndices(
        count: Int,
        plotWidthPx: Float,
        labelWidthPx: Float,
        gapPx: Float,
    ): List<Int> {
        if (count <= 0) return emptyList()
        if (count == 1) return listOf(0)
        val spacingPx = plotWidthPx / (count - 1)
        val neededPx = labelWidthPx + gapPx
        if (spacingPx <= 0F) return listOf(0)
        val stride = ceil(neededPx / spacingPx).toInt().coerceAtLeast(1)
        if (stride >= count) return listOf((count - 1) / 2)

        val indices = (0 until count step stride).toMutableList()
        val last = count - 1
        if (indices.last() != last && (last - indices.last()) * spacingPx >= neededPx) {
            indices.add(last)
        }
        return indices
    }

    /**
     * Whether every point of a line that spreads [count] points over [plotWidthPx] has room for a value label of
     * [labelWidthPx].
     *
     * A value is stated over its point only when all of them fit: stating every second one leaves the reader unable
     * to tell a labelled point from an unlabelled one, so a line of too many points keeps its values to the tap that
     * asks for one.
     */
    fun valuesFit(
        count: Int,
        plotWidthPx: Float,
        labelWidthPx: Float,
        gapPx: Float,
    ): Boolean {
        if (count <= 0) return false
        if (count == 1) return true
        return plotWidthPx / (count - 1) >= labelWidthPx + gapPx
    }

    /** Three, five and nine guides: the counts that divide the twenty-kilogram window into round steps. */
    val TICK_STEPS = listOf(3, 5, 9)
    const val MIN_TICKS = 3
    const val MAX_TICKS = 9
}
