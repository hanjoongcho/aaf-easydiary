package me.blog.korn123.easydiary.presentation.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.WritingHourCount
import me.blog.korn123.easydiary.domain.model.WritingTimeStatistics
import me.blog.korn123.easydiary.domain.model.WritingTimeSummary
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.statistics.WritingChartUiState
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.FontUtils
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The writing time chart of the statistics screen: the hours of a day, and how many entries each of them holds.
 *
 * The chart used to be a bar chart of eight three-hour ranges with tilted labels, which read as eight separate
 * numbers instead of the rhythm of a day. Here the day is one continuous line: an area under it, filled from the
 * line down to the baseline, over an x-axis that marks `00:00`, `06:00`, `12:00`, `18:00` and `24:00`, so the hours
 * a writer works in are seen as the shape of the day rather than read off a label.
 *
 * The hour the most entries were written in is stated above the chart and marked on the line. A tap or a sideways
 * drag on the chart holds one hour instead, with a guide down the day and the summary above following the finger;
 * tapping the same hour again, or the hour of the peak, goes back to the peak. The chart sits in the dashboard,
 * which scrolls up and down, so a drag is only taken by the chart once it has gone further sideways than up or
 * down: a vertical drag is left to the scroll and the card moves the way every other card does.
 *
 * [isDashboardMode] draws the chart for the dashboard card, which is 500dp high and loses the title's room off that:
 * the chart keeps a slightly tighter margin there so the axis labels of the narrower card still have their room.
 *
 * The chart paints nothing of its own but the line and its fill: the card it sits in carries the background, and the
 * colors and the font come from the theme the rest of the app is drawn with, so a theme change or a font setting
 * reaches it as well.
 */
@Composable
fun WritingTimeChart(
    uiState: WritingChartUiState,
    modifier: Modifier = Modifier,
    isDashboardMode: Boolean = false,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val labelFontSize = context.config.settingFontSize

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isDashboardMode) COMPACT_CHART_HORIZONTAL_PADDING else CHART_HORIZONTAL_PADDING,
                    vertical = if (isDashboardMode) COMPACT_CHART_VERTICAL_PADDING else CHART_VERTICAL_PADDING,
                ),
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center).size(PROGRESS_SIZE),
                    color = primaryColor,
                )
            }

            uiState.summary.totalDiaryCount == 0 -> {
                SimpleText(
                    text = stringResource(R.string.statistics_writing_time_empty),
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    alpha = EMPTY_STATE_ALPHA,
                    fontSize = labelFontSize,
                    fontColor = textColor,
                    textAlign = TextAlign.Center,
                )
            }

            else -> {
                WritingTimeChartBody(
                    summary = uiState.summary,
                    primaryColor = primaryColor,
                    textColor = textColor,
                    labelFontSize = labelFontSize,
                )
            }
        }
    }
}

/** The summary above the line and the line itself, with the hour the chart is reading. */
@Composable
private fun WritingTimeChartBody(
    summary: WritingTimeSummary,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
) {
    // The hour the writer holds instead of the peak, kept across a card that leaves the dashboard and comes back
    // so the chart does not jump to the peak under the writer's hands.
    var chosenHour by rememberSaveable { mutableStateOf(NO_HOUR) }

    Column(modifier = Modifier.fillMaxSize()) {
        WritingTimeSummaryBar(
            summary = summary,
            chosenHour = chosenHour,
            primaryColor = primaryColor,
            textColor = textColor,
            labelFontSize = labelFontSize,
        )
        Spacer(modifier = Modifier.height(SUMMARY_GAP))
        WritingTimeSeries(
            summary = summary,
            chosenHour = chosenHour,
            primaryColor = primaryColor,
            textColor = textColor,
            labelFontSize = labelFontSize,
            modifier = Modifier.fillMaxWidth().weight(1F),
            onChoose = { hour -> chosenHour = hour },
        )
    }
}

/**
 * The line above the chart: the hour being read as `22:00–22:59` with the number of its entries, and beside it how
 * many entries the whole day holds.
 *
 * The peak is written in the primary color and an hour the writer holds in the text color, so the chart tells at a
 * glance whether what it states is its own finding or the hour under the finger. The two are set apart at the two
 * ends of the line instead of running together, so neither the hour nor the total has to be picked out of one run
 * of numbers.
 *
 * A font setting large enough that the two do not fit side by side (a narrow card, or the largest text the app
 * offers) puts the total under the hour instead of cutting one of them off: the two are measured with the font of the
 * chart, so the line states both numbers at any setting.
 */
@Composable
private fun WritingTimeSummaryBar(
    summary: WritingTimeSummary,
    chosenHour: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val shownHour = if (chosenHour == NO_HOUR) summary.peakHour ?: 0 else chosenHour
    val isPeak = chosenHour == NO_HOUR
    val hourText = hourRangeLabel(shownHour) + " · " + summary.countAt(shownHour)
    val totalText = stringResource(R.string.statistics_tag_total) + " " + summary.totalDiaryCount
    val hourStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = with(density) { (labelFontSize * SUMMARY_FONT_SCALE).toDp().toSp() },
        )
    val totalStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontSize = with(density) { (labelFontSize * TOTAL_FONT_SCALE).toDp().toSp() },
        )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // No margin of its own: the summary starts on the inset the axis labels and the plot end on, so the
        // bar reads as the top of the same chart and not as an indented line of its own.
        val room = constraints.maxWidth.toFloat()
        val hourWidth = textMeasurer.measure(AnnotatedString(hourText), hourStyle).size.width
        val totalWidth = textMeasurer.measure(AnnotatedString(totalText), totalStyle).size.width
        val gap = with(density) { SUMMARY_HORIZONTAL_GAP.toPx() }

        if (hourWidth + totalWidth + gap <= room) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SimpleText(
                    text = hourText,
                    modifier = Modifier.weight(1F),
                    fontSize = labelFontSize * SUMMARY_FONT_SCALE,
                    fontWeight = FontWeight.SemiBold,
                    fontColor = if (isPeak) primaryColor else textColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(SUMMARY_HORIZONTAL_GAP))
                SimpleText(
                    text = totalText,
                    fontSize = labelFontSize * TOTAL_FONT_SCALE,
                    fontColor = textColor,
                    alpha = TOTAL_ALPHA,
                    maxLines = 1,
                )
            }
        } else {
            // Stacked, each line still has to fit the width the card leaves it: a line wider than the card is
            // measured against it and drawn a little smaller rather than cut off at its end.
            val stackedHourFontSize =
                labelFontSize * SUMMARY_FONT_SCALE * (room / hourWidth).coerceAtMost(1F)
            val stackedTotalFontSize =
                labelFontSize * TOTAL_FONT_SCALE * (room / totalWidth).coerceAtMost(1F)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                SimpleText(
                    text = hourText,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = stackedHourFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontColor = if (isPeak) primaryColor else textColor,
                    maxLines = 1,
                )
                SimpleText(
                    text = totalText,
                    fontSize = stackedTotalFontSize,
                    fontColor = textColor,
                    alpha = TOTAL_ALPHA,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The day as one line over its hours.
 *
 * The line runs through the middle of every hour, the day from `00:00` to `24:00` spread over the width the axis
 * leaves, and is joined with a monotone cubic curve: the curve keeps the shape the counts give it and never dips
 * under the baseline or over the value between two hours, which a plain spline does on a day of quiet and busy
 * hours. The area under it is filled from the primary color to nothing, so the line stays the strongest part of the
 * chart.
 *
 * A tap or a sideways drag holds an hour, and the tap of the hour already held lets it go again. The chart measures
 * its own axis labels, so the room for them follows the font setting instead of being a padding that clips a wide
 * number at a large font.
 */
@Composable
private fun WritingTimeSeries(
    summary: WritingTimeSummary,
    chosenHour: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    modifier: Modifier = Modifier,
    onChoose: (Int) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    // The previews are drawn without the device font files the app loads, the way SimpleText guards its own font.
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val (step, axisMax) = axisScale(summary.hours.maxOf { it.diaryCount })
    val gridValues = remember(step, axisMax) { (0..axisMax / step).map { index -> index * step } }

    // A state animation starts at its target on the first composition, so the line is opened one frame after the
    // chart is composed instead of appearing already drawn.
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { opened = true }
    val reveal by animateFloatAsState(
        targetValue = if (opened) 1F else 0F,
        animationSpec = tween(durationMillis = REVEAL_ANIMATION_MILLIS),
        label = "writingTimeReveal",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx =
            if (constraints.hasBoundedHeight) {
                constraints.maxHeight.toFloat()
            } else {
                with(density) { FALLBACK_CHART_HEIGHT.toPx() }
            }
        val axisGapPx = with(density) { AXIS_GAP.toPx() }
        // The marks are read at the font setting, but never so large that two of them meet: five characters of
        // `00:00` have their room between two marks, whatever the setting is.
        val axisFontPx = minOf(labelFontSize * AXIS_FONT_SCALE, widthPx / AXIS_LABEL_WIDTH_DIVISOR)
        val axisLabelStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = with(density) { axisFontPx.toDp().toSp() },
                color = textColor.copy(alpha = AXIS_LABEL_ALPHA),
            )
        val yLabelLayouts = gridValues.map { value -> textMeasurer.measure(AnnotatedString(value.toString()), axisLabelStyle) }
        val xLabelLayouts = X_AXIS_MARKS.map { hour -> textMeasurer.measure(AnnotatedString(hourMarkLabel(hour)), axisLabelStyle) }
        val gutter = (yLabelLayouts.maxOfOrNull { layout -> layout.size.width } ?: 0).toFloat() + axisGapPx
        val xLabelHeight = (xLabelLayouts.firstOrNull()?.size?.height ?: 0).toFloat()
        val geometry =
            WritingTimeGeometry(
                left = gutter,
                top = with(density) { CHART_TOP_PADDING.toPx() },
                right = widthPx,
                bottom = heightPx - xLabelHeight - axisGapPx,
            )

        // The gesture reads these through the state, so a changed hour or a re-measured axis does not restart the
        // detector in the middle of a drag.
        val latestGeometry by rememberUpdatedState(geometry)
        val latestChosenHour by rememberUpdatedState(chosenHour)
        val latestOnChoose by rememberUpdatedState(onChoose)

        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var scrubbing = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val movedX = change.position.x - down.position.x
                                val movedY = change.position.y - down.position.y
                                // The card sits in the dashboard's own scroll: a drag belongs to the chart only once
                                // it has gone further sideways than up or down, and a vertical drag is left alone.
                                if (!scrubbing && abs(movedX) > touchSlop && abs(movedX) > abs(movedY)) {
                                    scrubbing = true
                                }
                                if (scrubbing) {
                                    latestOnChoose(latestGeometry.hourAt(change.position.x))
                                    change.consume()
                                }
                                if (!change.pressed) {
                                    // A finger that travelled further than the touch slop without being taken by
                                    // the chart was scrolling the dashboard, not choosing an hour.
                                    val wasTap = abs(movedX) <= touchSlop && abs(movedY) <= touchSlop
                                    if (!scrubbing && wasTap) {
                                        val geometry = latestGeometry
                                        if (geometry.isUsable && down.position.x in geometry.left..geometry.right) {
                                            val hour = geometry.hourAt(down.position.x)
                                            latestOnChoose(if (hour == latestChosenHour) NO_HOUR else hour)
                                        }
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
                gridValues = gridValues,
                axisMax = axisMax,
                yLabelLayouts = yLabelLayouts,
                textColor = textColor,
                axisGapPx = axisGapPx,
            )

            val values = summary.hours.map { it.diaryCount }
            val points =
                buildList {
                    // The day is drawn from its edges, so the fill reaches the ends of the axis instead of
                    // stopping half an hour in: the hour at each end holds for its own half hour.
                    add(Offset(geometry.xOfDayEdge(0F), geometry.yOf(values.first() * reveal, axisMax)))
                    values.forEachIndexed { hour, count ->
                        add(Offset(geometry.xOfHour(hour), geometry.yOf(count * reveal, axisMax)))
                    }
                    add(Offset(geometry.xOfDayEdge(1F), geometry.yOf(values.last() * reveal, axisMax)))
                }
            val line = monotoneCubicPath(points)
            val area =
                Path().apply {
                    addPath(line)
                    lineTo(points.last().x, geometry.bottom)
                    lineTo(points.first().x, geometry.bottom)
                    close()
                }
            drawPath(
                path = area,
                brush =
                    Brush.verticalGradient(
                        colors = listOf(primaryColor.copy(alpha = AREA_ALPHA_TOP), primaryColor.copy(alpha = AREA_ALPHA_BOTTOM)),
                        startY = geometry.top,
                        endY = geometry.bottom,
                    ),
            )
            drawPath(
                path = line,
                color = primaryColor,
                style = Stroke(width = LINE_WIDTH.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            drawXAxis(
                geometry = geometry,
                xLabelLayouts = xLabelLayouts,
                canvasHeight = size.height.toFloat(),
                canvasWidth = size.width.toFloat(),
            )

            summary.peakHour?.let { peak ->
                drawCircle(
                    color = primaryColor.copy(alpha = PEAK_DOT_ALPHA),
                    radius = PEAK_DOT_RADIUS.toPx(),
                    center = Offset(geometry.xOfHour(peak), geometry.yOf(values[peak] * reveal, axisMax)),
                )
            }

            if (chosenHour != NO_HOUR) {
                val x = geometry.xOfHour(chosenHour)
                drawLine(
                    color = textColor.copy(alpha = GUIDE_ALPHA),
                    start = Offset(x, geometry.top),
                    end = Offset(x, geometry.bottom),
                    strokeWidth = GUIDE_WIDTH.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(GUIDE_DASH.toPx(), GUIDE_DASH.toPx())),
                )
                val center = Offset(x, geometry.yOf(values[chosenHour] * reveal, axisMax))
                drawCircle(color = primaryColor.copy(alpha = HALO_ALPHA), radius = HALO_RADIUS.toPx(), center = center)
                drawCircle(color = primaryColor, radius = SELECTED_DOT_RADIUS.toPx(), center = center)
            }
        }
    }
}

/** The baseline, the guides above it and the counts they stand for, written at the left of the plot. */
private fun DrawScope.drawGrid(
    geometry: WritingTimeGeometry,
    gridValues: List<Int>,
    axisMax: Int,
    yLabelLayouts: List<TextLayoutResult>,
    textColor: Color,
    axisGapPx: Float,
) {
    val canvasHeight = size.height.toFloat()
    gridValues.forEachIndexed { index, value ->
        val y = geometry.yOf(value.toFloat(), axisMax)
        drawLine(
            color = textColor.copy(alpha = if (index == 0) BASELINE_ALPHA else GRID_ALPHA),
            start = Offset(geometry.left, y),
            end = Offset(geometry.right, y),
            strokeWidth = (if (index == 0) BASELINE_WIDTH else GRID_WIDTH).toPx(),
        )
        val layout = yLabelLayouts[index]
        val top = (y - layout.size.height / 2F).coerceIn(0F, (canvasHeight - layout.size.height).coerceAtLeast(0F))
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(geometry.left - axisGapPx - layout.size.width, top),
        )
    }
}

/**
 * The marks of the day: `00:00`, `06:00`, `12:00`, `18:00` and `24:00` under the plot, at the hour boundaries the
 * line is drawn between.
 *
 * The first and the last mark are kept inside the chart instead of being centred on the ends of the axis, where half
 * a label would be cut off by the edge of the card.
 */
private fun DrawScope.drawXAxis(
    geometry: WritingTimeGeometry,
    xLabelLayouts: List<TextLayoutResult>,
    canvasHeight: Float,
    canvasWidth: Float,
) {
    xLabelLayouts.forEachIndexed { index, layout ->
        val fraction = index.toFloat() / (xLabelLayouts.lastIndex.coerceAtLeast(1))
        val center = geometry.xOfDayEdge(fraction)
        val x =
            when (index) {
                0 -> center
                xLabelLayouts.lastIndex -> center - layout.size.width
                else -> center - layout.size.width / 2F
            }
        drawText(
            textLayoutResult = layout,
            topLeft =
                Offset(
                    x.coerceIn(0F, (canvasWidth - layout.size.width).coerceAtLeast(0F)),
                    (canvasHeight - layout.size.height).coerceAtLeast(0F),
                ),
        )
    }
}

/**
 * The room the plot has: the day runs across it from [left] to [right] and the counts rise from [bottom] to [top].
 *
 * An hour sits in the middle of its own stretch of the axis, so the line of `00:00` is drawn half an hour in and the
 * mark at `00:00` stays where the hour starts, the way the day is read.
 */
private class WritingTimeGeometry(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    private val plotWidth: Float get() = (right - left).coerceAtLeast(1F)
    private val plotHeight: Float get() = (bottom - top).coerceAtLeast(1F)

    val isUsable: Boolean get() = right > left && bottom > top

    fun xOfHour(hour: Int): Float = left + (hour + 0.5F) / WritingTimeStatistics.HOURS_PER_DAY * plotWidth

    fun xOfDayEdge(fractionOfDay: Float): Float = left + fractionOfDay * plotWidth

    fun yOf(
        value: Float,
        axisMax: Int,
    ): Float = bottom - (value / axisMax.coerceAtLeast(1)).coerceAtLeast(0F) * plotHeight

    /** The hour a point of the plot belongs to, the hour of the tap that lands past the last mark included. */
    fun hourAt(x: Float): Int =
        (((x - left) / plotWidth) * WritingTimeStatistics.HOURS_PER_DAY).toInt()
            .coerceIn(0, WritingTimeStatistics.HOURS_PER_DAY - 1)
}

/**
 * The path through [points] as a monotone cubic curve (Fritsch–Carlson): every segment is a cubic that starts and
 * ends on its two hours with the slope the neighbours give it, and the slopes are pulled back where they would make
 * the curve overshoot. That is what keeps a day of one busy hour and nothing else from dipping under the baseline
 * between two quiet hours, which a plain spline does.
 */
private fun monotoneCubicPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path

    val widths = FloatArray(points.size - 1) { index -> points[index + 1].x - points[index].x }
    val slopes = FloatArray(points.size - 1) { index -> (points[index + 1].y - points[index].y) / widths[index] }
    val tangents = FloatArray(points.size)
    tangents[0] = slopes[0]
    tangents[points.lastIndex] = slopes[slopes.lastIndex]
    for (index in 1 until points.lastIndex) {
        tangents[index] =
            if (slopes[index - 1] * slopes[index] <= 0F) 0F else (slopes[index - 1] + slopes[index]) / 2F
    }
    for (index in slopes.indices) {
        if (slopes[index] == 0F) {
            tangents[index] = 0F
            tangents[index + 1] = 0F
        } else {
            val first = tangents[index] / slopes[index]
            val second = tangents[index + 1] / slopes[index]
            val tension = first * first + second * second
            if (tension > MONOTONE_TENSION_LIMIT) {
                val scale = MONOTONE_TENSION_LIMIT / sqrt(tension)
                tangents[index] = scale * first * slopes[index]
                tangents[index + 1] = scale * second * slopes[index]
            }
        }
    }

    for (index in slopes.indices) {
        val third = widths[index] / 3F
        path.cubicTo(
            points[index].x + third,
            points[index].y + tangents[index] * third,
            points[index + 1].x - third,
            points[index + 1].y - tangents[index + 1] * third,
            points[index + 1].x,
            points[index + 1].y,
        )
    }
    return path
}

/**
 * The counts the y-axis is drawn with: the step between two guides and the value of the top one.
 *
 * A day of four entries or fewer is drawn on one guide per entry, so a chart of one entry is not a flat day under a
 * tall empty axis. Above that the axis keeps four guides with the step rounded up, so the top guide is a whole number
 * a reader can divide by and the busiest hour of the day sits a little under the top of the plot instead of on it.
 */
private fun axisScale(peakDiaryCount: Int): Pair<Int, Int> {
    val peak = peakDiaryCount.coerceAtLeast(1)
    if (peak <= AXIS_GRID_COUNT) return 1 to peak
    val step = (peak + AXIS_GRID_COUNT - 1) / AXIS_GRID_COUNT
    return step to step * AXIS_GRID_COUNT
}

private fun hourText(hour: Int): String = hour.toString().padStart(2, '0')

private fun hourMarkLabel(hour: Int): String = hourText(hour) + ":00"

private fun hourRangeLabel(hour: Int): String = hourText(hour) + ":00–" + hourText(hour) + ":59"

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 500)
@Composable
private fun WritingTimeChartDashboardPreview() {
    AppTheme {
        // The 500dp dashboard card, with the title's room taken off it, which is the height the chart really gets.
        WritingTimeChart(
            uiState = WritingChartUiState(summary = previewSummary(), isLoading = false),
            isDashboardMode = true,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, heightDp = 640)
@Composable
private fun WritingTimeChartPreview() {
    AppTheme {
        WritingTimeChart(uiState = WritingChartUiState(summary = previewSummary(), isLoading = false))
    }
}

/** A day that falls off the way a writer's day does, for the previews only. */
private fun previewSummary(): WritingTimeSummary {
    val counts =
        listOf(1, 0, 0, 0, 0, 1, 2, 5, 12, 9, 6, 4, 3, 5, 7, 6, 4, 3, 5, 8, 11, 16, 9, 3)
    val hours = counts.mapIndexed { hour, count -> WritingHourCount(hour = hour, diaryCount = count) }
    val peak = hours.maxByOrNull { it.diaryCount }
    return WritingTimeSummary(
        hours = hours,
        totalDiaryCount = counts.sum(),
        peakHour = peak?.hour,
        peakDiaryCount = peak?.diaryCount ?: 0,
    )
}

private const val NO_HOUR = -1
private val X_AXIS_MARKS = listOf(0, 6, 12, 18, 24)
private const val AXIS_GRID_COUNT = 4
private const val AXIS_LABEL_WIDTH_DIVISOR = 12F
private const val MONOTONE_TENSION_LIMIT = 9F
private const val AXIS_FONT_SCALE = 0.78F
private const val SUMMARY_FONT_SCALE = 0.95F
private const val TOTAL_FONT_SCALE = 0.85F
private const val AXIS_LABEL_ALPHA = 0.62F
private const val GRID_ALPHA = 0.10F
private const val BASELINE_ALPHA = 0.26F
private const val TOTAL_ALPHA = 0.62F
private const val EMPTY_STATE_ALPHA = 0.7F
private const val PEAK_DOT_ALPHA = 0.55F
private const val GUIDE_ALPHA = 0.38F
private const val HALO_ALPHA = 0.16F
private const val AREA_ALPHA_TOP = 0.34F
private const val AREA_ALPHA_BOTTOM = 0.02F
private const val REVEAL_ANIMATION_MILLIS = 700
private val CHART_TOP_PADDING = 6.dp
private val AXIS_GAP = 6.dp
private val GRID_WIDTH = 1.dp
private val BASELINE_WIDTH = 1.dp
private val LINE_WIDTH = 2.5.dp
private val GUIDE_WIDTH = 1.dp
private val GUIDE_DASH = 4.dp
private val PEAK_DOT_RADIUS = 3.dp
private val SELECTED_DOT_RADIUS = 4.5.dp
private val HALO_RADIUS = 9.dp
private val SUMMARY_GAP = 6.dp
private val SUMMARY_HORIZONTAL_GAP = 10.dp
private val PROGRESS_SIZE = 28.dp
private val CHART_HORIZONTAL_PADDING = 12.dp
private val CHART_VERTICAL_PADDING = 12.dp
private val COMPACT_CHART_HORIZONTAL_PADDING = 8.dp
private val COMPACT_CHART_VERTICAL_PADDING = 8.dp
private val FALLBACK_CHART_HEIGHT = 200.dp
