package me.blog.korn123.easydiary.presentation.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.domain.model.WeightAxis
import me.blog.korn123.easydiary.domain.model.WeightChartMode
import me.blog.korn123.easydiary.domain.model.WeightChartSummary
import me.blog.korn123.easydiary.domain.model.WeightEntry
import me.blog.korn123.easydiary.domain.model.WeightPoint
import me.blog.korn123.easydiary.domain.model.WeightSeries
import me.blog.korn123.easydiary.domain.model.WeightStatistics
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.statistics.WeightChartUiState
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The weight chart of the statistics screen: the weights written in the titles of the entries carried by the weight
 * symbol, drawn as one line over the days they were written.
 *
 * The chart used to be an MPAndroidChart line chart, the last screen of the app that still drew with that library. It
 * is now Compose like the other three charts of the screen, and it keeps what that chart stated: a point per entry
 * with its date under the axis, the date and the weight of a point on tapping it, the weight of a point written over
 * it where the room is there, and a y-axis window of ten kilograms around the average weight of the entries. What
 * goes with the library is its 3.x build from a Git tag, the `keep` rule that kept all of it in release builds and
 * the marker layout of its own.
 *
 * [mode] is read the way the chart's two options read the same entries: [WeightChartMode.ENTRY] follows the entries
 * one by one, and [WeightChartMode.MONTHLY] gathers each month of a year into that month's average and draws a line
 * per year. [drawFill] fills the area under each line, the way the chart's `Draw Fill` option did.
 *
 * The chart paints nothing of its own but the grid, the lines and their labels: the card it sits in carries the
 * background, and the colors and the font come from the theme the rest of the app is drawn with, so a theme change or
 * a font setting reaches it as well.
 */
@Composable
fun WeightLineChart(
    uiState: WeightChartUiState,
    mode: WeightChartMode,
    drawFill: Boolean,
    modifier: Modifier = Modifier,
    isDashboardMode: Boolean = false,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val labelFontSize = context.config.settingFontSizeSp
    // The two ways of reading the entries are drawn from the same entries, so switching the option reads the list
    // again instead of the database.
    val summary = remember(uiState.entries, mode) { WeightStatistics.summarize(uiState.entries, mode) }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isDashboardMode) COMPACT_HORIZONTAL_PADDING else HORIZONTAL_PADDING,
                    vertical = if (isDashboardMode) COMPACT_VERTICAL_PADDING else VERTICAL_PADDING,
                ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(PROGRESS_SIZE),
                    color = primaryColor,
                )
            }

            summary.isEmpty -> {
                // A weighed entry is an entry of the weight symbol with its weight in the title, so a chart without
                // one has nothing to draw and leaves the card as blank as the chart always left it.
            }

            else -> {
                WeightChartContent(
                    summary = summary,
                    primaryColor = primaryColor,
                    textColor = textColor,
                    labelFontSize = labelFontSize,
                    drawFill = drawFill,
                )
            }
        }
    }
}

/**
 * The legend of a chart of several lines and the plot under it.
 *
 * The legend is Compose text rather than drawn on the canvas, so a year is written in the app's font at the font
 * setting of the writer. It is left out when the chart has one line: a legend of one entry states what the card's own
 * title already says.
 */
@Composable
private fun WeightChartContent(
    summary: WeightChartSummary,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    drawFill: Boolean,
) {
    // The point a tap holds, kept across a card that leaves the dashboard and comes back. Another option re-reads the
    // entries, so the held point belongs to the option it was chosen in.
    var chosenSeries by rememberSaveable(summary.mode) { mutableStateOf(NO_POINT) }
    var chosenPoint by rememberSaveable(summary.mode) { mutableStateOf(NO_POINT) }
    val onChoose: (Int, Int) -> Unit = { series, point ->
        val isSamePoint = series == chosenSeries && point == chosenPoint
        if (series == NO_POINT || point == NO_POINT || isSamePoint) {
            chosenSeries = NO_POINT
            chosenPoint = NO_POINT
        } else {
            chosenSeries = series
            chosenPoint = point
        }
    }

    // A state animation starts at its target on the first composition, so the lines are opened one frame after the
    // chart is composed instead of appearing already drawn.
    var opened by remember(summary.mode) { mutableStateOf(false) }
    LaunchedEffect(summary.mode) { opened = true }
    val reveal by animateFloatAsState(
        targetValue = if (opened) 1F else 0F,
        animationSpec = tween(durationMillis = REVEAL_ANIMATION_MILLIS),
        label = "weightReveal",
    )
    val colors = remember(summary.series, primaryColor) { seriesColors(summary.series.size, primaryColor) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (summary.series.size > 1) {
            WeightSeriesLegend(
                series = summary.series,
                colors = colors,
                labelFontSize = labelFontSize,
            )
            Spacer(modifier = Modifier.height(LEGEND_GAP))
        }
        WeightPlot(
            summary = summary,
            colors = colors,
            textColor = textColor,
            labelFontSize = labelFontSize,
            drawFill = drawFill,
            reveal = reveal,
            chosenSeries = chosenSeries,
            chosenPoint = chosenPoint,
            onChoose = onChoose,
        )
    }
}

/** One colored square and the year it draws, in a row above the plot. */
@Composable
private fun WeightSeriesLegend(
    series: List<WeightSeries>,
    colors: List<Color>,
    labelFontSize: Float,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LEGEND_ITEM_GAP),
    ) {
        series.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(LEGEND_SWATCH_SIZE)
                            .clip(RoundedCornerShape(LEGEND_SWATCH_CORNER))
                            .background(colors[index % colors.size]),
                )
                Spacer(modifier = Modifier.width(LEGEND_SWATCH_GAP))
                SimpleText(
                    text = item.label,
                    fontSize = labelFontSize * LEGEND_FONT_SCALE,
                    fontWeight = FontWeight.SemiBold,
                    alpha = LEGEND_ALPHA,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The plot: the weights as gridlines with their kilogram values at the left, the lines of the chart, the date or the
 * month of a point under the axis, and the date and weight of the point a tap holds.
 *
 * The chart measures its own labels, so the room the axis takes follows the font setting instead of being a padding
 * that cuts a value off at a large font, and a plot too narrow for every date states fewer of them instead of drawing
 * them over each other. A tap holds the nearest point — again on the same point lets it go — and a sideways drag moves
 * the held point along the line, while a vertical drag is left to the dashboard's own scroll: the card is a page of
 * the dashboard's pager, so the plot holds the gesture from it and hands it back once the drag turns vertical.
 */
@Composable
@Suppress("LongMethod")
private fun WeightPlot(
    summary: WeightChartSummary,
    colors: List<Color>,
    textColor: Color,
    labelFontSize: Float,
    drawFill: Boolean,
    reveal: Float,
    chosenSeries: Int,
    chosenPoint: Int,
    onChoose: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    // The view the plot is drawn in, which is how a drag is kept from the dashboard's pager while the finger is here.
    val hostView = LocalView.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    // The previews are drawn without the device font files the app loads, the way SimpleText guards its own font.
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val axis = summary.axis
    val xMin = xMinOf(summary)
    val xMax = xMaxOf(summary)
    val pointCount = summary.pointCount
    val axisGapPx = with(density) { AXIS_GAP.toPx() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx =
            if (constraints.hasBoundedHeight) {
                constraints.maxHeight.toFloat()
            } else {
                with(density) { FALLBACK_CHART_HEIGHT.toPx() }
            }
        // The marks are read at the font setting, but never so large that a weight leaves the plot no room. The cap
        // comes from the plot width in px, so it is turned into sp before it is compared with the sp font setting.
        val axisWidthCapSp = with(density) { (widthPx / AXIS_LABEL_WIDTH_DIVISOR).toSp().value }
        val axisFontSizeSp = minOf(labelFontSize * AXIS_FONT_SCALE, axisWidthCapSp)
        val axisStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = axisFontSizeSp.sp,
                color = textColor.copy(alpha = AXIS_LABEL_ALPHA),
            )
        val sampleLabel = textMeasurer.measure(AnnotatedString(SAMPLE_AXIS_LABEL), axisStyle)
        val labelHeightPx = sampleLabel.size.height.toFloat()
        val tickCount = WeightChartMath.tickCount(heightPx, labelHeightPx, axisGapPx)
        val ticks = axis.ticks(tickCount)
        val yLabelLayouts =
            ticks.map { value ->
                textMeasurer.measure(AnnotatedString(WeightStatistics.formatWeight(value) + WEIGHT_UNIT), axisStyle)
            }
        val gutter = (yLabelLayouts.maxOfOrNull { layout -> layout.size.width } ?: 0).toFloat() + axisGapPx
        val plotWidth = (widthPx - gutter).coerceAtLeast(1F)

        // The dates of a long line are measured from a few of them: a chart of a hundred entries would otherwise
        // measure a hundred dates that are all written in the same length.
        val xLabelWidth =
            (
                sampledIndices(pointCount)
                    .maxOfOrNull { index -> textMeasurer.measure(AnnotatedString(xLabelOf(summary, index)), axisStyle).size.width }
                    ?: 0
            ).toFloat()
        val labelledIndices = WeightChartMath.labelledIndices(pointCount, plotWidth, xLabelWidth, axisGapPx)
        val xLabelLayouts =
            labelledIndices.associateWith { index ->
                textMeasurer.measure(AnnotatedString(xLabelOf(summary, index)), axisStyle)
            }

        val valueStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = (labelFontSize * VALUE_FONT_SCALE).sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor.copy(alpha = VALUE_ALPHA),
            )
        // The unit is stated on the axis, so the value over a point is the number alone: `70.5` leaves the room that
        // `70.5kg` would take from the next month of a line.
        val valueLabelWidth =
            (
                summary.series.maxOfOrNull { series ->
                    series.points.maxOfOrNull { point ->
                        textMeasurer.measure(AnnotatedString(WeightStatistics.formatWeight(point.weightKg)), valueStyle).size.width
                    } ?: 0
                } ?: 0
            ).toFloat()
        val valuesFit = WeightChartMath.valuesFit(pointCount, plotWidth, valueLabelWidth, axisGapPx)
        val valueLayouts =
            if (valuesFit) {
                summary.series.map { series ->
                    series.points.map { point ->
                        textMeasurer.measure(AnnotatedString(WeightStatistics.formatWeight(point.weightKg)), valueStyle)
                    }
                }
            } else {
                emptyList()
            }

        val geometry =
            WeightChartGeometry(
                left = gutter,
                top = with(density) { CHART_TOP_PADDING.toPx() },
                right = widthPx,
                bottom = heightPx - labelHeightPx - axisGapPx,
            )

        val heldPoint =
            chosenPoint
                .takeIf { point -> point != NO_POINT && chosenSeries != NO_POINT }
                ?.let { point -> summary.series.getOrNull(chosenSeries)?.points?.getOrNull(point)?.let { chosenSeries to it } }
        val tooltipLayouts = measureTooltip(textMeasurer, fontFamily, summary, heldPoint, labelFontSize)

        // The gesture reads these through the state, so a changed point or a re-measured axis does not restart the
        // detector in the middle of a drag.
        val latestGeometry by rememberUpdatedState(geometry)
        val latestSummary by rememberUpdatedState(summary)
        val latestOnChoose by rememberUpdatedState(onChoose)
        val hitRadiusPx = with(density) { HIT_RADIUS.toPx() }

        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(summary.mode) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // The card is a page of the dashboard's pager, which would take a sideways drag for the
                            // next card before the plot could read it. The plot holds the gesture from the pager
                            // while the finger is on it and gives it back as soon as the drag turns vertical, which
                            // is the dashboard's own scroll.
                            var handedBack = false
                            hostView.parent?.requestDisallowInterceptTouchEvent(true)
                            var scrubbing = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val movedX = change.position.x - down.position.x
                                val movedY = change.position.y - down.position.y
                                if (!handedBack && abs(movedY) > touchSlop && abs(movedY) > abs(movedX)) {
                                    hostView.parent?.requestDisallowInterceptTouchEvent(false)
                                    handedBack = true
                                }
                                // The card sits in the dashboard's own scroll: a drag belongs to the chart only once
                                // it has gone further sideways than up or down.
                                if (!scrubbing && abs(movedX) > touchSlop && abs(movedX) > abs(movedY)) {
                                    scrubbing = true
                                }
                                if (scrubbing) {
                                    choosePoint(latestSummary, latestGeometry, change.position, Float.MAX_VALUE, latestOnChoose)
                                    change.consume()
                                }
                                if (!change.pressed) {
                                    val wasTap = abs(movedX) <= touchSlop && abs(movedY) <= touchSlop
                                    if (!scrubbing && wasTap) {
                                        choosePoint(latestSummary, latestGeometry, down.position, hitRadiusPx, latestOnChoose)
                                    }
                                    break
                                }
                            }
                        }
                    },
        ) {
            if (!geometry.isUsable) return@Canvas

            drawGrid(
                geometry = geometry,
                axis = axis,
                ticks = ticks,
                yLabelLayouts = yLabelLayouts,
                textColor = textColor,
                axisGapPx = axisGapPx,
                canvasHeight = size.height,
            )

            summary.series.forEachIndexed { index, series ->
                drawWeightSeries(
                    geometry = geometry,
                    series = series,
                    color = colors[index % colors.size],
                    axis = axis,
                    xMin = xMin,
                    xMax = xMax,
                    drawFill = drawFill,
                    reveal = reveal,
                )
            }

            summary.series.forEachIndexed { index, series ->
                drawSeriesPoints(
                    geometry = geometry,
                    series = series,
                    color = colors[index % colors.size],
                    axis = axis,
                    xMin = xMin,
                    xMax = xMax,
                    reveal = reveal,
                )
            }

            if (valuesFit) {
                drawValues(
                    geometry = geometry,
                    summary = summary,
                    valueLayouts = valueLayouts,
                    axis = axis,
                    xMin = xMin,
                    xMax = xMax,
                    reveal = reveal,
                )
            }

            drawXAxis(
                geometry = geometry,
                summary = summary,
                labelledIndices = labelledIndices,
                xLabelLayouts = xLabelLayouts,
                canvasHeight = size.height,
                canvasWidth = size.width,
            )

            if (heldPoint != null && tooltipLayouts != null) {
                drawHeldPoint(
                    geometry = geometry,
                    summary = summary,
                    point = heldPoint.second,
                    color = colors[heldPoint.first % colors.size],
                    axis = axis,
                    xMin = xMin,
                    xMax = xMax,
                    reveal = reveal,
                    textColor = textColor,
                )
                drawTooltip(
                    geometry = geometry,
                    summary = summary,
                    point = heldPoint.second,
                    axis = axis,
                    xMin = xMin,
                    xMax = xMax,
                    reveal = reveal,
                    titleLayout = tooltipLayouts.title,
                    valueLayout = tooltipLayouts.value,
                    canvasWidth = size.width,
                    textColor = textColor,
                    backgroundColor = Color(context.config.backgroundColor).copy(alpha = 1f),
                )
            }
        }
    }
}

/** The date and the weight of the held point, measured once per selection instead of once per frame. */
private data class TooltipLayouts(
    val title: TextLayoutResult,
    val value: TextLayoutResult,
)

private fun measureTooltip(
    textMeasurer: TextMeasurer,
    fontFamily: FontFamily?,
    summary: WeightChartSummary,
    heldPoint: Pair<Int, WeightPoint>?,
    labelFontSize: Float,
): TooltipLayouts? {
    if (heldPoint == null) return null
    val titleStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (labelFontSize * TOOLTIP_FONT_SCALE).sp,
        )
    val valueStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontSize = (labelFontSize * TOOLTIP_FONT_SCALE).sp,
        )
    return TooltipLayouts(
        title = textMeasurer.measure(AnnotatedString(tooltipTitle(summary, heldPoint.first, heldPoint.second)), titleStyle),
        value =
            textMeasurer.measure(
                AnnotatedString(WeightStatistics.formatWeight(heldPoint.second.weightKg) + WEIGHT_UNIT),
                valueStyle,
            ),
    )
}

/** The gridlines of the weights and the value each of them stands for, written at the left of the plot. */
private fun DrawScope.drawGrid(
    geometry: WeightChartGeometry,
    axis: WeightAxis,
    ticks: List<Float>,
    yLabelLayouts: List<TextLayoutResult>,
    textColor: Color,
    axisGapPx: Float,
    canvasHeight: Float,
) {
    ticks.forEachIndexed { index, value ->
        val y = geometry.yOf(value, axis)
        drawLine(
            color = textColor.copy(alpha = if (index == 0) BASELINE_ALPHA else GRID_ALPHA),
            start = Offset(geometry.left, y),
            end = Offset(geometry.right, y),
            strokeWidth = (if (index == 0) BASELINE_WIDTH else GRID_WIDTH).toPx(),
        )
        val layout = yLabelLayouts.getOrNull(index) ?: return@forEachIndexed
        val top = (y - layout.size.height / 2F).coerceIn(0F, (canvasHeight - layout.size.height).coerceAtLeast(0F))
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(geometry.left - axisGapPx - layout.size.width, top),
        )
    }
}

/** The line of one series and, when the chart fills it, the area between it and the baseline. */
private fun DrawScope.drawWeightSeries(
    geometry: WeightChartGeometry,
    series: WeightSeries,
    color: Color,
    axis: WeightAxis,
    xMin: Int,
    xMax: Int,
    drawFill: Boolean,
    reveal: Float,
) {
    if (series.points.size < 2) return
    val offsets =
        series.points.map { point ->
            Offset(
                x = geometry.xOf(point.x, xMin, xMax),
                y = revealedY(geometry, point.weightKg, axis, reveal),
            )
        }
    if (drawFill) {
        val area =
            Path().apply {
                moveTo(offsets.first().x, geometry.bottom)
                offsets.forEach { offset -> lineTo(offset.x, offset.y) }
                lineTo(offsets.last().x, geometry.bottom)
                close()
            }
        drawPath(
            path = area,
            brush =
                Brush.verticalGradient(
                    colors = listOf(color.copy(alpha = FILL_ALPHA_TOP), color.copy(alpha = FILL_ALPHA_BOTTOM)),
                    startY = geometry.top,
                    endY = geometry.bottom,
                ),
        )
    }
    val line =
        Path().apply {
            moveTo(offsets.first().x, offsets.first().y)
            offsets.drop(1).forEach { offset -> lineTo(offset.x, offset.y) }
        }
    drawPath(
        path = line,
        color = color,
        style = Stroke(width = LINE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** A dot on every point, the way the chart has always stated each weighed entry. */
private fun DrawScope.drawSeriesPoints(
    geometry: WeightChartGeometry,
    series: WeightSeries,
    color: Color,
    axis: WeightAxis,
    xMin: Int,
    xMax: Int,
    reveal: Float,
) {
    val radius = DOT_RADIUS.toPx()
    series.points.forEach { point ->
        drawCircle(
            color = color,
            radius = radius,
            center =
                Offset(
                    x = geometry.xOf(point.x, xMin, xMax),
                    y = revealedY(geometry, point.weightKg, axis, reveal),
                ),
        )
    }
}

/** The weight of every point, stated over it when the points are far enough apart for the numbers to be read. */
private fun DrawScope.drawValues(
    geometry: WeightChartGeometry,
    summary: WeightChartSummary,
    valueLayouts: List<List<TextLayoutResult>>,
    axis: WeightAxis,
    xMin: Int,
    xMax: Int,
    reveal: Float,
) {
    for (seriesIndex in summary.series.indices) {
        val series = summary.series[seriesIndex]
        for (pointIndex in series.points.indices) {
            val layout = valueLayouts.getOrNull(seriesIndex)?.getOrNull(pointIndex) ?: continue
            val point = series.points[pointIndex]
            val center = geometry.xOf(point.x, xMin, xMax)
            val x =
                (center - layout.size.width / 2F)
                    .coerceIn(geometry.left, (geometry.right - layout.size.width).coerceAtLeast(geometry.left))
            val y =
                (revealedY(geometry, point.weightKg, axis, reveal) - DOT_RADIUS.toPx() - VALUE_GAP.toPx() - layout.size.height)
                    .coerceAtLeast(0F)
            drawText(textLayoutResult = layout, topLeft = Offset(x, y))
        }
    }
}

/**
 * The marks of the x-axis under the plot: the day an entry was written, or the month of a year.
 *
 * The first and the last mark are kept inside the chart instead of being centred on the ends of the axis, where half
 * a label would be cut off by the edge of the card.
 */
private fun DrawScope.drawXAxis(
    geometry: WeightChartGeometry,
    summary: WeightChartSummary,
    labelledIndices: List<Int>,
    xLabelLayouts: Map<Int, TextLayoutResult>,
    canvasHeight: Float,
    canvasWidth: Float,
) {
    val xMin = xMinOf(summary)
    val xMax = xMaxOf(summary)
    labelledIndices.forEach { index ->
        val layout = xLabelLayouts[index] ?: return@forEach
        val center = geometry.xOf(xMin + index, xMin, xMax)
        val x =
            (center - layout.size.width / 2F)
                .coerceIn(0F, (canvasWidth - layout.size.width).coerceAtLeast(0F))
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(x, (canvasHeight - layout.size.height).coerceAtLeast(0F)),
        )
    }
}

/** The guide and the halo of the point a tap holds, so the balloon is read as belonging to that point. */
@Suppress("LongParameterList")
private fun DrawScope.drawHeldPoint(
    geometry: WeightChartGeometry,
    summary: WeightChartSummary,
    point: WeightPoint,
    color: Color,
    axis: WeightAxis,
    xMin: Int,
    xMax: Int,
    reveal: Float,
    textColor: Color,
) {
    val center = Offset(geometry.xOf(point.x, xMin, xMax), revealedY(geometry, point.weightKg, axis, reveal))
    drawLine(
        color = textColor.copy(alpha = GUIDE_ALPHA),
        start = Offset(center.x, geometry.top),
        end = Offset(center.x, geometry.bottom),
        strokeWidth = GUIDE_WIDTH.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(GUIDE_DASH.toPx(), GUIDE_DASH.toPx())),
    )
    drawCircle(color = color.copy(alpha = HALO_ALPHA), radius = HALO_RADIUS.toPx(), center = center)
    drawCircle(color = color, radius = HELD_DOT_RADIUS.toPx(), center = center)
}

/**
 * The balloon of the held point: the day of the entry (or the year and month of a monthly point) with its weight under
 * it, set above the point and kept inside the card at the ends of the line.
 *
 * A point near the top of the plot has its balloon under it instead of above it, where it would be cut off.
 */
@Suppress("LongParameterList")
private fun DrawScope.drawTooltip(
    geometry: WeightChartGeometry,
    summary: WeightChartSummary,
    point: WeightPoint,
    axis: WeightAxis,
    xMin: Int,
    xMax: Int,
    reveal: Float,
    titleLayout: TextLayoutResult,
    valueLayout: TextLayoutResult,
    canvasWidth: Float,
    textColor: Color,
    backgroundColor: Color,
) {
    val paddingPx = TOOLTIP_PADDING.toPx()
    val lineGapPx = TOOLTIP_LINE_GAP.toPx()
    val boxWidth = maxOf(titleLayout.size.width, valueLayout.size.width) + paddingPx * 2
    val boxHeight = titleLayout.size.height + valueLayout.size.height + lineGapPx + paddingPx * 2
    val pointX = geometry.xOf(point.x, xMin, xMax)
    val pointY = revealedY(geometry, point.weightKg, axis, reveal)
    val left = (pointX - boxWidth / 2F).coerceIn(0F, (canvasWidth - boxWidth).coerceAtLeast(0F))
    val above = pointY - boxHeight - TOOLTIP_GAP.toPx()
    val top = if (above >= 0F) above else pointY + TOOLTIP_GAP.toPx()
    val corner = CornerRadius(TOOLTIP_CORNER.toPx(), TOOLTIP_CORNER.toPx())

    drawRoundRect(
        color = backgroundColor,
        topLeft = Offset(left, top),
        size = Size(boxWidth, boxHeight),
        cornerRadius = corner,
    )
    drawRoundRect(
        color = textColor.copy(alpha = TOOLTIP_BORDER_ALPHA),
        topLeft = Offset(left, top),
        size = Size(boxWidth, boxHeight),
        cornerRadius = corner,
        style = Stroke(width = TOOLTIP_BORDER_WIDTH.toPx()),
    )
    drawText(
        textLayoutResult = titleLayout,
        topLeft = Offset(left + paddingPx, top + paddingPx),
    )
    drawText(
        textLayoutResult = valueLayout,
        topLeft = Offset(left + paddingPx, top + paddingPx + titleLayout.size.height + lineGapPx),
    )
}

/**
 * The point nearest to [position], handed to [onChoose] as the series and the point of it.
 *
 * A tap takes a point only within [maxDistance] of the finger, so tapping the empty plot lets the held point go; a
 * drag passes the whole plot as its distance and always holds the point it is closest to.
 */
private fun choosePoint(
    summary: WeightChartSummary,
    geometry: WeightChartGeometry,
    position: Offset,
    maxDistance: Float,
    onChoose: (Int, Int) -> Unit,
) {
    if (!geometry.isUsable) return
    val xMin = xMinOf(summary)
    val xMax = xMaxOf(summary)
    var nearest: Pair<Int, Int>? = null
    var nearestDistance = maxDistance
    summary.series.forEachIndexed { seriesIndex, series ->
        series.points.forEachIndexed { pointIndex, point ->
            val dx = geometry.xOf(point.x, xMin, xMax) - position.x
            val dy = geometry.yOf(point.weightKg, summary.axis) - position.y
            val distance = sqrt(dx * dx + dy * dy)
            if (distance <= nearestDistance) {
                nearest = seriesIndex to pointIndex
                nearestDistance = distance
            }
        }
    }
    val chosen = nearest
    if (chosen == null) {
        onChoose(NO_POINT, NO_POINT)
    } else {
        onChoose(chosen.first, chosen.second)
    }
}

/** Where a weight sits on the plot while the lines are drawn in, growing out of the baseline. */
private fun revealedY(
    geometry: WeightChartGeometry,
    weightKg: Float,
    axis: WeightAxis,
    reveal: Float,
): Float = geometry.bottom - (geometry.bottom - geometry.yOf(weightKg, axis)) * reveal

/** The x-value the first point of the chart can take: the place of an entry, or January of a year. */
private fun xMinOf(summary: WeightChartSummary): Int = if (summary.mode == WeightChartMode.ENTRY) 0 else FIRST_MONTH

/** The x-value the last point of the chart can take: the last entry, or December of a year. */
private fun xMaxOf(summary: WeightChartSummary): Int =
    when (summary.mode) {
        WeightChartMode.ENTRY -> (summary.pointCount - 1).coerceAtLeast(0)
        WeightChartMode.MONTHLY -> WeightStatistics.MONTHS_PER_YEAR
    }

/** What the x-axis states at [index] of the points of the chart: the day of the entry, or the month of the year. */
private fun xLabelOf(
    summary: WeightChartSummary,
    index: Int,
): String =
    when (summary.mode) {
        WeightChartMode.ENTRY -> {
            val point = summary.series.firstOrNull()?.points?.getOrNull(index)
            if (point == null) "" else DateUtils.getDateStringFromTimeMillis(point.timeMillis, SimpleDateFormat.MEDIUM)
        }

        WeightChartMode.MONTHLY -> WeightStatistics.formatMonth(index + FIRST_MONTH)
    }

/** What the balloon of [point] states: the day it was written, or its year and month. */
private fun tooltipTitle(
    summary: WeightChartSummary,
    seriesIndex: Int,
    point: WeightPoint,
): String =
    when (summary.mode) {
        WeightChartMode.ENTRY -> DateUtils.getDateStringFromTimeMillis(point.timeMillis, SimpleDateFormat.MEDIUM)
        WeightChartMode.MONTHLY -> {
            val label = summary.series.getOrNull(seriesIndex)?.label.orEmpty()
            label + "-" + WeightStatistics.formatMonth(point.x)
        }
    }

/** A few indices of [count] whose labels are measured, enough to know how wide a date of this chart is. */
private fun sampledIndices(count: Int): List<Int> =
    if (count <= 0) {
        emptyList()
    } else {
        listOf(0, count / 2, count - 1).distinct().filter { index -> index in 0 until count }
    }

/**
 * A color per line, the latest year in the theme's primary color and the years before it in colors of their own.
 *
 * The chart used to hand every year but the latest a random color out of `Random.nextInt(0, 255)` per channel, so a
 * year changed color every time the chart was drawn and the legend no longer matched the line that was read a moment
 * ago. These are fixed and taken in the order of the years, so the same year keeps the same color for the whole life
 * of the chart.
 */
private fun seriesColors(
    count: Int,
    primaryColor: Color,
): List<Color> {
    if (count <= 0) return listOf(primaryColor)
    return (0 until count).map { index ->
        if (index == count - 1) primaryColor else SERIES_COLORS[index % SERIES_COLORS.size]
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 500)
@Composable
private fun WeightLineChartDashboardPreview() {
    AppTheme {
        WeightLineChart(
            uiState = WeightChartUiState(entries = previewEntries(), isLoading = false),
            mode = WeightChartMode.ENTRY,
            drawFill = true,
            isDashboardMode = true,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, heightDp = 640)
@Composable
private fun WeightLineChartPreview() {
    AppTheme {
        WeightLineChart(
            uiState = WeightChartUiState(entries = previewEntries(), isLoading = false),
            mode = WeightChartMode.ENTRY,
            drawFill = true,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, heightDp = 640)
@Composable
private fun WeightLineChartMonthlyPreview() {
    AppTheme {
        WeightLineChart(
            uiState = WeightChartUiState(entries = previewEntries(), isLoading = false),
            mode = WeightChartMode.MONTHLY,
            drawFill = true,
        )
    }
}

/** A year of weighed entries that drift the way a weight does, for the previews only. */
private fun previewEntries(): List<WeightEntry> {
    val zone = ZoneId.systemDefault()
    val weights = listOf(72.4f, 72.1f, 71.8f, 72.3f, 71.5f, 71.2f, 70.9f, 71.4f, 70.6f, 70.2f, 70.5f, 69.8f, 70.1f, 69.6f)
    return weights.mapIndexed { index, weight ->
        val day = LocalDate.of(2026, 10, 1).plusDays(index.toLong() * 5L)
        WeightEntry(
            timeMillis = day.atStartOfDay(zone).toInstant().toEpochMilli(),
            dateString = day.toString(),
            weightKg = weight,
        )
    }
}

private const val NO_POINT = -1
private const val FIRST_MONTH = 1
private const val WEIGHT_UNIT = "kg"
private const val SAMPLE_AXIS_LABEL = "70.5kg"
private const val AXIS_FONT_SCALE = 0.78F
private const val AXIS_LABEL_WIDTH_DIVISOR = 9F
private const val VALUE_FONT_SCALE = 0.72F
private const val LEGEND_FONT_SCALE = 0.72F
private const val TOOLTIP_FONT_SCALE = 0.78F
private const val AXIS_LABEL_ALPHA = 0.62F
private const val VALUE_ALPHA = 0.75F
private const val LEGEND_ALPHA = 0.8F
private const val GRID_ALPHA = 0.10F
private const val BASELINE_ALPHA = 0.26F
private const val FILL_ALPHA_TOP = 0.30F
private const val FILL_ALPHA_BOTTOM = 0.02F
private const val GUIDE_ALPHA = 0.38F
private const val HALO_ALPHA = 0.16F
private const val TOOLTIP_BORDER_ALPHA = 0.35F
private const val REVEAL_ANIMATION_MILLIS = 600
private val SERIES_COLORS =
    listOf(
        Color(0xFF43A047),
        Color(0xFF1E88E5),
        Color(0xFFFB8C00),
        Color(0xFF8E24AA),
        Color(0xFFE53935),
        Color(0xFF00ACC1),
    )
private val CHART_TOP_PADDING = 6.dp
private val AXIS_GAP = 6.dp
private val GRID_WIDTH = 1.dp
private val BASELINE_WIDTH = 1.dp
private val LINE_WIDTH = 2.5.dp
private val DOT_RADIUS = 3.dp
private val HELD_DOT_RADIUS = 4.5.dp
private val HALO_RADIUS = 9.dp
private val GUIDE_WIDTH = 1.dp
private val GUIDE_DASH = 4.dp
private val VALUE_GAP = 2.dp
private val HIT_RADIUS = 24.dp
private val LEGEND_GAP = 4.dp
private val LEGEND_ITEM_GAP = 10.dp
private val LEGEND_SWATCH_SIZE = 8.dp
private val LEGEND_SWATCH_CORNER = 2.dp
private val LEGEND_SWATCH_GAP = 4.dp
private val TOOLTIP_PADDING = 6.dp
private val TOOLTIP_LINE_GAP = 2.dp
private val TOOLTIP_GAP = 8.dp
private val TOOLTIP_CORNER = 4.dp
private val TOOLTIP_BORDER_WIDTH = 1.dp
private val PROGRESS_SIZE = 28.dp
private val HORIZONTAL_PADDING = 12.dp
private val VERTICAL_PADDING = 8.dp
private val COMPACT_HORIZONTAL_PADDING = 8.dp
private val COMPACT_VERTICAL_PADDING = 8.dp
private val FALLBACK_CHART_HEIGHT = 200.dp
