package me.blog.korn123.easydiary.presentation.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.WritingDaySegment
import me.blog.korn123.easydiary.domain.model.WritingSegmentShare
import me.blog.korn123.easydiary.domain.model.WritingSlotCount
import me.blog.korn123.easydiary.domain.model.WritingTimeStatistics
import me.blog.korn123.easydiary.domain.model.WritingTimeSummary
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.DashboardInnerCardStyle
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.statistics.WritingChartUiState
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.FontUtils
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The writing time chart of the statistics screen: the half hours of a day, and how many entries each of them holds.
 *
 * The chart used to be a bar chart of eight three-hour ranges with tilted labels, which read as eight separate
 * numbers instead of the rhythm of a day. Here the day is one continuous line: an area under it, filled from the
 * line down to the baseline, over an x-axis that marks `00:00`, `06:00`, `12:00`, `18:00` and `23:30`, so the hours
 * a writer works in are seen as the shape of the day rather than read off a label. The line runs through the
 * forty-eight half hours of the day, so two entries an hour apart lean their own way instead of being run into one
 * hour of reading.
 *
 * The half hour the most entries were written in is stated above the chart and marked on the line. A tap or a
 * sideways drag on the chart holds one half hour instead, with a guide down the day and the summary above following
 * the finger; tapping the same half hour again, or the half hour of the peak, goes back to the peak. The chart sits
 * in the dashboard, which scrolls up and down and pages its cards one at a time sideways, so a drag is only taken by
 * the chart once it has gone further sideways than up or down: a vertical drag is left to the scroll and the card
 * moves the way every other card does, and a sideways one reads the day instead of turning the page.
 *
 * [isDashboardMode] draws the chart for the dashboard card, which is 500dp high and loses the title's room off that:
 * the chart keeps a slightly tighter margin there so the axis labels of the narrower card still have their room.
 *
 * The chart reads the shape of the room it is given as well as its size. A wide chart — a landscape phone, or the
 * statistics screen on its side — draws just the line, which over that width is a natural shape for a day. A tall
 * chart gives the line the height its width asks for and states the same day in four segments under it, because a
 * day drawn down the whole height of a phone turns into 24 needles. See [WritingTimeChartBody].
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
    val labelFontSize = context.config.settingFontSizeSp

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
                    isDashboardMode = isDashboardMode,
                )
            }
        }
    }
}

/**
 * The summary above the line and the line itself, with the half hour the chart is reading: the two alone on a wide
 * chart, and under each other with the four segments of the day on a tall one.
 *
 * The line the chart had took the whole height the card left it, which reads well over a landscape phone where that
 * height is a little over the width and the forty-eight half hours spread out sideways. Stand the same chart up and
 * the same height is several times the width: the day stretches into a day of needles, thin and hard to read, which
 * is what the tall chart here fixes. There the line keeps the proportion the width gives it ([TALL_SERIES_ASPECT]) and
 * the room under it states the day in its four segments, so neither the line nor the card is left stretched.
 */
@Composable
private fun WritingTimeChartBody(
    summary: WritingTimeSummary,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    isDashboardMode: Boolean,
) {
    // The half hour the writer holds instead of the peak, kept across a card that leaves the dashboard and comes
    // back so the chart does not jump to the peak under the writer's hands.
    var chosenSlot by rememberSaveable { mutableStateOf(NO_SLOT) }
    val onChoose: (Int) -> Unit = { slot -> chosenSlot = slot }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Column(modifier = Modifier.fillMaxSize()) {
                WritingTimeSummaryBar(
                    summary = summary,
                    chosenSlot = chosenSlot,
                    primaryColor = primaryColor,
                    textColor = textColor,
                    labelFontSize = labelFontSize,
                )
                Spacer(modifier = Modifier.height(SUMMARY_GAP))
                WritingTimeSeries(
                    summary = summary,
                    chosenSlot = chosenSlot,
                    primaryColor = primaryColor,
                    textColor = textColor,
                    labelFontSize = labelFontSize,
                    modifier = Modifier.fillMaxWidth().weight(1F),
                    onChoose = onChoose,
                )
            }
        } else {
            WritingTimeTallChart(
                summary = summary,
                chosenSlot = chosenSlot,
                primaryColor = primaryColor,
                textColor = textColor,
                labelFontSize = labelFontSize,
                isDashboardMode = isDashboardMode,
                onChoose = onChoose,
            )
        }
    }
}

/**
 * The chart stood up: the line at the height its width asks for, the four segments of the day under it, and the
 * room left over split evenly above, between and under the three.
 *
 * The line is measured from the width (`width / 1.55`, the proportion a landscape phone draws the day in) and is
 * never taller than [TALL_SERIES_MAX_HEIGHT], so a wide tablet does not stretch it again. The segments keep at
 * least [SEGMENT_MIN_HEIGHT] of the card, the smallest that holds two rows of two, and the line gives that room
 * back on a short card rather than pushing the segments under the card's edge.
 *
 * The three sections are placed here instead of in a column with a weight because the two gaps between them and
 * the room above and below them all have to come out of the same leftover: a fixed gap under the segments leaves
 * the card's lower part empty and crowds its top, which is the balance [TagTopTenChart] measures out the same way.
 */
@Composable
private fun WritingTimeTallChart(
    summary: WritingTimeSummary,
    chosenSlot: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    isDashboardMode: Boolean,
    onChoose: (Int) -> Unit,
) {
    val sectionGap = if (isDashboardMode) COMPACT_SECTION_GAP else SECTION_GAP
    val sectionGapMax = if (isDashboardMode) COMPACT_SECTION_GAP_MAX else SECTION_GAP_MAX
    val segmentMinHeight = if (isDashboardMode) COMPACT_SEGMENT_MIN_HEIGHT else SEGMENT_MIN_HEIGHT
    val segmentMaxHeight = if (isDashboardMode) COMPACT_SEGMENT_MAX_HEIGHT else SEGMENT_MAX_HEIGHT

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            // The order the measure below reads: the line's summary, the line, the segments of the day.
            WritingTimeSummaryBar(
                summary = summary,
                chosenSlot = chosenSlot,
                primaryColor = primaryColor,
                textColor = textColor,
                labelFontSize = labelFontSize,
            )
            WritingTimeSeries(
                summary = summary,
                chosenSlot = chosenSlot,
                primaryColor = primaryColor,
                textColor = textColor,
                labelFontSize = labelFontSize,
                modifier = Modifier.fillMaxWidth(),
                onChoose = onChoose,
            )
            WritingSegmentSummary(
                summary = summary,
                chosenSlot = chosenSlot,
                primaryColor = primaryColor,
                textColor = textColor,
                labelFontSize = labelFontSize,
                onChoose = onChoose,
                modifier = Modifier.fillMaxSize(),
            )
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height =
            if (constraints.hasBoundedHeight) {
                constraints.maxHeight
            } else {
                FALLBACK_TALL_CHART_HEIGHT.roundToPx()
            }
        val summaryPlaceable = measurables[SUMMARY_SECTION].measure(Constraints(maxWidth = width))
        val gapMin = sectionGap.roundToPx()
        val gapMax = sectionGapMax.roundToPx()
        val segmentMin = segmentMinHeight.roundToPx()
        val segmentMax = segmentMaxHeight.roundToPx()
        val seriesMin = TALL_SERIES_MIN_HEIGHT.roundToPx()
        val seriesMax = TALL_SERIES_MAX_HEIGHT.roundToPx()

        val room = (height - summaryPlaceable.height).coerceAtLeast(0)
        val seriesByWidth = (width / TALL_SERIES_ASPECT).roundToInt().coerceAtMost(seriesMax)
        val seriesHeight =
            seriesByWidth
                .coerceAtMost((room - gapMin * 2 - segmentMin).coerceAtLeast(seriesMin))
                .coerceAtLeast(minOf(seriesMin, room / 2))
        val segmentRoom = (room - seriesHeight - gapMin * 2).coerceAtLeast(0)
        val segmentHeight = segmentRoom.coerceAtMost(segmentMax)

        // Four gaps: above the summary, between the summary and the line, between the line and the segments,
        // and under the segments. The two at the ends are equal so the chart sits centred in the card.
        val leftover = (room - seriesHeight - segmentHeight).coerceAtLeast(0)
        val gap = minOf(gapMax, maxOf(gapMin, leftover / 4))
        val outerGap = ((leftover - gap * 2) / 2).coerceAtLeast(0)

        val seriesPlaceable = measurables[SERIES_SECTION].measure(Constraints.fixed(width, seriesHeight))
        val segmentPlaceable = measurables[SEGMENT_SECTION].measure(Constraints.fixed(width, segmentHeight))

        layout(width, height) {
            var top = outerGap
            summaryPlaceable.placeRelative(0, top)
            top += summaryPlaceable.height + gap
            seriesPlaceable.placeRelative(0, top)
            top += seriesHeight + gap
            segmentPlaceable.placeRelative(0, top)
        }
    }
}

/**
 * The four parts of the day under the line: how many entries each of them holds, the share of the day it is, and a
 * bar that compares the four at a glance. The busiest part of the day is written in the primary color, the way the
 * summary above the line states the busiest half hour.
 *
 * A tap on a segment takes the chart into that part of the day: the line holds the half hour inside the segment the
 * most entries were written in (its first half hour when the segment holds none), the summary above the line states
 * that half hour, and the segment's cell takes a border in the primary color so the two are read as one. A tap on the
 * same segment again lets it go and the chart goes back to the peak of the day. The cells that are not chosen are
 * clickable too, so they carry the faint 1dp border of a clickable inner card (issue #488).
 *
 * A cell is measured from the room the card leaves it. Two lines of the chart's font and the bar under them are what
 * it holds, so a card that is shorter than that — the 500dp dashboard card at the largest font setting, or a phone
 * split across two apps — draws the same cell a little smaller ([segmentFontScale]) instead of cutting its numbers
 * off, and the bar is what stays when the room is at its tightest.
 */
@Composable
private fun WritingSegmentSummary(
    summary: WritingTimeSummary,
    chosenSlot: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lineSpacingScaleFactor = context.config.lineSpacingScaleFactor
    val segments = summary.segments
    val busiestSegmentCount = segments.maxOfOrNull { share -> share.diaryCount } ?: 0

    BoxWithConstraints(modifier = modifier) {
        // One row per pair of segments, and the rows share the room the card leaves them.
        val rowCount = (WritingDaySegment.entries.size + SEGMENTS_PER_ROW - 1) / SEGMENTS_PER_ROW
        val rowHeight =
            ((maxHeight - SEGMENT_ROW_GAP * (rowCount - 1)) / rowCount.coerceAtLeast(1)).coerceAtLeast(0.dp)
        val fontScale = segmentFontScale(rowHeight, with(density) { labelFontSize.sp.toDp() }, lineSpacingScaleFactor)
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(SEGMENT_ROW_GAP),
        ) {
            WritingDaySegment.entries.chunked(SEGMENTS_PER_ROW).forEach { rowSegments ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1F),
                    horizontalArrangement = Arrangement.spacedBy(SEGMENT_COLUMN_GAP),
                ) {
                    rowSegments.forEach { segment ->
                        val share =
                            segments.firstOrNull { row -> row.segment == segment }
                                ?: WritingSegmentShare(segment = segment, diaryCount = 0, percent = 0)
                        val isChosen = chosenSlot != NO_SLOT && segment.containsSlot(chosenSlot)
                        WritingSegmentCell(
                            share = share,
                            isBusiest = summary.isPeakSegment(segment),
                            isChosen = isChosen,
                            barFraction =
                                if (busiestSegmentCount <= 0) {
                                    0F
                                } else {
                                    share.diaryCount.toFloat() / busiestSegmentCount
                                },
                            primaryColor = primaryColor,
                            textColor = textColor,
                            labelFontSize = labelFontSize * fontScale,
                            modifier = Modifier.weight(1F).fillMaxHeight(),
                            onClick = {
                                onChoose(
                                    if (isChosen) {
                                        NO_SLOT
                                    } else {
                                        summary.peakSlotIn(segment) ?: segment.startSlot
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

/**
 * One of the four segments: its name and its hours, the entries it holds with their share, and its mini bar.
 *
 * The two lines of the cell are measured against the width it was given, so a long name ("Nachmittag", or a card
 * narrowed by the largest font setting) draws both lines a little smaller instead of ending the name in an ellipsis
 * beside an hours range the name no longer has room for. The height the cell has is the second limit, applied by
 * [segmentFontScale] where the four cells are placed.
 */
@Composable
private fun WritingSegmentCell(
    share: WritingSegmentShare,
    isBusiest: Boolean,
    isChosen: Boolean,
    barFraction: Float,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    val barShape = RoundedCornerShape(SEGMENT_BAR_HEIGHT)
    val valueColor = if (isBusiest) primaryColor else textColor
    // A clickable card carries the faint border of an inner card; the chosen cell keeps the primary color border.
    val borderColor =
        if (isChosen) {
            primaryColor
        } else {
            DashboardInnerCardStyle.border(Color(context.config.backgroundColor), primaryColor, textColor)
        }
    val labelText = segmentLabel(share.segment)
    val rangeText = segmentRangeLabel(share.segment)
    val countText = share.diaryCount.toString()
    val percentText = share.percent.toString() + PERCENT_SUFFIX

    BoxWithConstraints(
        modifier =
            modifier
                .clip(shape)
                .background(
                    primaryColor.copy(
                        alpha = if (isChosen) SEGMENT_CELL_CHOSEN_TINT_ALPHA else SEGMENT_CELL_TINT_ALPHA,
                    ),
                )
                .border(SEGMENT_CELL_BORDER_WIDTH, borderColor, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = SEGMENT_CELL_HORIZONTAL_PADDING, vertical = SEGMENT_CELL_VERTICAL_PADDING),
    ) {
        val roomPx = constraints.maxWidth.toFloat()
        val labelWidth = measuredWidth(textMeasurer, labelText, labelFontSize * SEGMENT_LABEL_FONT_SCALE, fontFamily)
        val rangeWidth = measuredWidth(textMeasurer, rangeText, labelFontSize * SEGMENT_RANGE_FONT_SCALE, fontFamily)
        val countWidth = measuredWidth(textMeasurer, countText, labelFontSize * SEGMENT_COUNT_FONT_SCALE, fontFamily)
        val percentWidth = measuredWidth(textMeasurer, percentText, labelFontSize * SEGMENT_PERCENT_FONT_SCALE, fontFamily)
        val gapPx = with(density) { SEGMENT_TEXT_GAP.toPx() }
        // Both lines share one scale, so the name and its hours are drawn at the same size: whichever line is
        // tighter decides it, and a cell that has the room keeps the font it was given. The gap between the two
        // texts keeps its size, so the texts are fitted into the room the gap leaves them.
        val textRoom = (roomPx - gapPx).coerceAtLeast(0F)
        val textScale =
            minOf(
                fitScale(labelWidth + rangeWidth, textRoom),
                fitScale(countWidth + percentWidth, textRoom),
            )
        val fontSize = labelFontSize * textScale

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SimpleText(
                    text = labelText,
                    modifier = Modifier.weight(1F),
                    fontSize = fontSize * SEGMENT_LABEL_FONT_SCALE,
                    fontWeight = FontWeight.SemiBold,
                    fontColor = valueColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(SEGMENT_TEXT_GAP))
                SimpleText(
                    text = rangeText,
                    fontSize = fontSize * SEGMENT_RANGE_FONT_SCALE,
                    fontColor = textColor,
                    alpha = SEGMENT_RANGE_ALPHA,
                    maxLines = 1,
                )
            }
            // The count sits at the foot of the cell, on the bar it is drawn as, so the cells of a taller card grow
            // their empty middle instead of spacing the two lines apart from each other.
            Spacer(modifier = Modifier.weight(1F))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                SimpleText(
                    text = countText,
                    modifier = Modifier.weight(1F),
                    fontSize = fontSize * SEGMENT_COUNT_FONT_SCALE,
                    fontWeight = FontWeight.SemiBold,
                    fontColor = valueColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(SEGMENT_TEXT_GAP))
                SimpleText(
                    text = percentText,
                    fontSize = fontSize * SEGMENT_PERCENT_FONT_SCALE,
                    fontColor = textColor,
                    alpha = SEGMENT_PERCENT_ALPHA,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(SEGMENT_BAR_GAP))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(SEGMENT_BAR_HEIGHT)
                        .clip(barShape)
                        .background(textColor.copy(alpha = SEGMENT_BAR_TRACK_ALPHA)),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(barFraction.coerceIn(0F, 1F))
                            .fillMaxHeight()
                            .clip(barShape)
                            .background(primaryColor),
                )
            }
        }
    }
}

/** The width [text] takes at [fontSize], which is a sp value the way [SimpleText] reads one. */
private fun measuredWidth(
    textMeasurer: TextMeasurer,
    text: String,
    fontSize: Float,
    fontFamily: FontFamily?,
): Float =
    textMeasurer
        .measure(AnnotatedString(text), TextStyle(fontFamily = fontFamily, fontSize = fontSize.sp))
        .size
        .width
        .toFloat()

/** How much of [width] a line that needs [needed] keeps, down to a size the numbers are still read at. */
private fun fitScale(
    needed: Float,
    width: Float,
): Float {
    if (needed <= 0F || width <= 0F) return 1F
    return (width / needed).coerceIn(SEGMENT_TEXT_SCALE_MIN, 1F)
}

/**
 * How much of the chart's font the segment cells get out of the room one row of them has.
 *
 * A cell holds two lines of the chart's font at the app's line spacing ([lineSpacingScaleFactor]), the gap between
 * them and the bar under them, and the card's own padding around all of it. A row shorter than that draws the same
 * cell smaller rather than cutting its numbers off, and [SEGMENT_FONT_SCALE_MIN] keeps the numbers readable on a
 * card that is far too short for them instead of shrinking them to nothing.
 */
private fun segmentFontScale(
    rowHeight: Dp,
    fontHeight: Dp,
    lineSpacingScaleFactor: Float,
): Float {
    val needed =
        fontHeight * lineSpacingScaleFactor * (SEGMENT_LABEL_FONT_SCALE + SEGMENT_COUNT_FONT_SCALE) +
            SEGMENT_LINE_GAP +
            SEGMENT_BAR_GAP +
            SEGMENT_BAR_HEIGHT +
            SEGMENT_CELL_VERTICAL_PADDING * 2
    if (needed <= 0.dp) return 1F
    return (rowHeight.value / needed.value).coerceIn(SEGMENT_FONT_SCALE_MIN, 1F)
}

/**
 * The line above the chart: the half hour being read as `22:00–22:29` with the number of its entries, and beside it
 * how many entries the whole day holds.
 *
 * The peak is written in the primary color and a half hour the writer holds in the text color, so the chart tells at
 * a glance whether what it states is its own finding or the half hour under the finger. The two are set apart at the
 * two ends of the line instead of running together, so neither the half hour nor the total has to be picked out of
 * one run of numbers.
 *
 * A font setting large enough that the two do not fit side by side (a narrow card, or the largest text the app
 * offers) puts the total under the half hour instead of cutting one of them off: the two are measured with the font
 * of the chart, so the line states both numbers at any setting.
 */
@Composable
private fun WritingTimeSummaryBar(
    summary: WritingTimeSummary,
    chosenSlot: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val shownSlot = if (chosenSlot == NO_SLOT) summary.peakSlot ?: 0 else chosenSlot
    val isPeak = chosenSlot == NO_SLOT
    val slotText = slotRangeLabel(shownSlot) + " · " + summary.countAt(shownSlot)
    val totalText = stringResource(R.string.statistics_tag_total) + " " + summary.totalDiaryCount
    val slotStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (labelFontSize * SUMMARY_FONT_SCALE).sp,
        )
    val totalStyle =
        TextStyle(
            fontFamily = fontFamily,
            fontSize = (labelFontSize * TOTAL_FONT_SCALE).sp,
        )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // No margin of its own: the summary starts on the inset the axis labels and the plot end on, so the
        // bar reads as the top of the same chart and not as an indented line of its own.
        val room = constraints.maxWidth.toFloat()
        val slotWidth = textMeasurer.measure(AnnotatedString(slotText), slotStyle).size.width
        val totalWidth = textMeasurer.measure(AnnotatedString(totalText), totalStyle).size.width
        val gap = with(density) { SUMMARY_HORIZONTAL_GAP.toPx() }

        if (slotWidth + totalWidth + gap <= room) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SimpleText(
                    text = slotText,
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
            val stackedSlotFontSize =
                labelFontSize * SUMMARY_FONT_SCALE * (room / slotWidth).coerceAtMost(1F)
            val stackedTotalFontSize =
                labelFontSize * TOTAL_FONT_SCALE * (room / totalWidth).coerceAtMost(1F)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                SimpleText(
                    text = slotText,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = stackedSlotFontSize,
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
 * The day as one line over its half hours.
 *
 * The line runs through every half hour of the day, `00:00` on the left end of the axis and `23:30` on its right end,
 * and is joined with a monotone cubic curve: the curve keeps the shape the counts give it and never dips under the
 * baseline or over the value between two half hours, which a plain spline does on a day of quiet and busy half
 * hours. The area under it is filled from the primary color to nothing, so the line stays the strongest part of the
 * chart.
 *
 * A tap or a sideways drag holds a half hour, and the tap of the half hour already held lets it go again. The chart
 * measures its own axis labels, so the room for them follows the font setting instead of being a padding that clips a
 * wide number at a large font.
 */
@Composable
private fun WritingTimeSeries(
    summary: WritingTimeSummary,
    chosenSlot: Int,
    primaryColor: Color,
    textColor: Color,
    labelFontSize: Float,
    modifier: Modifier = Modifier,
    onChoose: (Int) -> Unit,
) {
    val context = LocalContext.current
    // The view the plot is drawn in, which is how a drag is kept from the dashboard's pager while the finger is here.
    val hostView = LocalView.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    // The previews are drawn without the device font files the app loads, the way SimpleText guards its own font.
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val (step, axisMax) = axisScale(summary.slots.maxOf { it.diaryCount })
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
        // `00:00` have their room between two marks, whatever the setting is. The cap comes from the plot width in
        // px, so it is turned into sp before it is compared with the sp font setting.
        val axisWidthCapSp = with(density) { (widthPx / AXIS_LABEL_WIDTH_DIVISOR).toSp().value }
        val axisFontSizeSp = minOf(labelFontSize * AXIS_FONT_SCALE, axisWidthCapSp)
        val axisLabelStyle =
            TextStyle(
                fontFamily = fontFamily,
                fontSize = axisFontSizeSp.sp,
                color = textColor.copy(alpha = AXIS_LABEL_ALPHA),
            )
        val yLabelLayouts = gridValues.map { value -> textMeasurer.measure(AnnotatedString(value.toString()), axisLabelStyle) }
        val xLabelLayouts =
            X_AXIS_MARKS.map { slot -> textMeasurer.measure(AnnotatedString(slotTimeLabel(slot)), axisLabelStyle) }
        val gutter = (yLabelLayouts.maxOfOrNull { layout -> layout.size.width } ?: 0).toFloat() + axisGapPx
        val xLabelHeight = (xLabelLayouts.firstOrNull()?.size?.height ?: 0).toFloat()
        val geometry =
            WritingTimeGeometry(
                left = gutter,
                top = with(density) { CHART_TOP_PADDING.toPx() },
                right = widthPx,
                bottom = heightPx - xLabelHeight - axisGapPx,
            )

        // The gesture reads these through the state, so a changed half hour or a re-measured axis does not restart
        // the detector in the middle of a drag.
        val latestGeometry by rememberUpdatedState(geometry)
        val latestChosenSlot by rememberUpdatedState(chosenSlot)
        val latestOnChoose by rememberUpdatedState(onChoose)

        Canvas(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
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
                                // it has gone further sideways than up or down, and a vertical drag is left alone.
                                if (!scrubbing && abs(movedX) > touchSlop && abs(movedX) > abs(movedY)) {
                                    scrubbing = true
                                }
                                if (scrubbing) {
                                    latestOnChoose(latestGeometry.slotAt(change.position.x))
                                    change.consume()
                                }
                                if (!change.pressed) {
                                    // A finger that travelled further than the touch slop without being taken by
                                    // the chart was scrolling the dashboard, not choosing a half hour.
                                    val wasTap = abs(movedX) <= touchSlop && abs(movedY) <= touchSlop
                                    if (!scrubbing && wasTap) {
                                        val geometry = latestGeometry
                                        if (geometry.isUsable && down.position.x in geometry.left..geometry.right) {
                                            val slot = geometry.slotAt(down.position.x)
                                            latestOnChoose(if (slot == latestChosenSlot) NO_SLOT else slot)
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

            val values = summary.slots.map { it.diaryCount }
            // One point per half hour, and no point of its own at either end: `00:00` and `23:30` are the two ends of
            // the axis, so the line and the fill under it close on the axis itself.
            val points =
                values.mapIndexed { slot, count ->
                    Offset(geometry.xOfSlot(slot), geometry.yOf(count * reveal, axisMax))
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

            summary.peakSlot?.let { peak ->
                val radius = PEAK_DOT_RADIUS.toPx()
                drawCircle(
                    color = primaryColor.copy(alpha = PEAK_DOT_ALPHA),
                    radius = radius,
                    center = markedPoint(geometry.xOfSlot(peak), geometry.yOf(values[peak] * reveal, axisMax), radius),
                )
            }

            if (chosenSlot != NO_SLOT) {
                val haloRadius = HALO_RADIUS.toPx()
                val center = markedPoint(geometry.xOfSlot(chosenSlot), geometry.yOf(values[chosenSlot] * reveal, axisMax), haloRadius)
                drawLine(
                    color = textColor.copy(alpha = GUIDE_ALPHA),
                    start = Offset(center.x, geometry.top),
                    end = Offset(center.x, geometry.bottom),
                    strokeWidth = GUIDE_WIDTH.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(GUIDE_DASH.toPx(), GUIDE_DASH.toPx())),
                )
                drawCircle(color = primaryColor.copy(alpha = HALO_ALPHA), radius = haloRadius, center = center)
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
 * The marks of the day: `00:00`, `06:00`, `12:00`, `18:00` and `23:30` under the plot, each one over the half hour of
 * the line it names.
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
        val center = geometry.xOfSlot(X_AXIS_MARKS[index])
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
 * The forty-eight half hours are spread over the whole plot, `00:00` on [left] and `23:30` on [right], so a point of
 * the line, the guide of a chosen half hour and the mark under it all sit on the same half hour.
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

    /** Where half hour [slot] of the day sits: slot `0` on [left] and slot `47` on [right]. */
    fun xOfSlot(slot: Int): Float =
        left + slot.toFloat() / (WritingTimeStatistics.SLOTS_PER_DAY - 1).coerceAtLeast(1) * plotWidth

    fun yOf(
        value: Float,
        axisMax: Int,
    ): Float = bottom - (value / axisMax.coerceAtLeast(1)).coerceAtLeast(0F) * plotHeight

    /** The half hour of the plot nearest to [x], so a tap or a drag picks the vertex it is closest to. */
    fun slotAt(x: Float): Int =
        (((x - left) / plotWidth) * (WritingTimeStatistics.SLOTS_PER_DAY - 1)).roundToInt()
            .coerceIn(0, WritingTimeStatistics.SLOTS_PER_DAY - 1)
}

/**
 * The path through [points] as a monotone cubic curve (Fritsch–Carlson): every segment is a cubic that starts and
 * ends on its two half hours with the slope the neighbours give it, and the slopes are pulled back where they would
 * make the curve overshoot. That is what keeps a day of one busy half hour and nothing else from dipping under the
 * baseline between two quiet half hours, which a plain spline does.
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
 * a reader can divide by and the busiest half hour of the day sits a little under the top of the plot instead of on
 * it.
 */
private fun axisScale(peakDiaryCount: Int): Pair<Int, Int> {
    val peak = peakDiaryCount.coerceAtLeast(1)
    if (peak <= AXIS_GRID_COUNT) return 1 to peak
    val step = (peak + AXIS_GRID_COUNT - 1) / AXIS_GRID_COUNT
    return step to step * AXIS_GRID_COUNT
}

/**
 * The point a dot is drawn on, kept whole inside the plot: the half hours at either end of the day sit on the edges
 * of the chart, where half of a dot would be painted outside the canvas.
 */
private fun DrawScope.markedPoint(
    x: Float,
    y: Float,
    radiusPx: Float,
): Offset {
    val minX = radiusPx
    val maxX = (size.width - radiusPx).coerceAtLeast(minX)
    return Offset(x.coerceIn(minX, maxX), y)
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

/** A minute of the day as `00:00` through `23:59`. */
private fun minuteOfDayLabel(minuteOfDay: Int): String =
    twoDigits(minuteOfDay / MINUTES_PER_HOUR) + ":" + twoDigits(minuteOfDay % MINUTES_PER_HOUR)

/** The half hour [slot] starts at: `00:00` for slot `0` through `23:30` for slot `47`. */
private fun slotTimeLabel(slot: Int): String = minuteOfDayLabel(slot * MINUTES_PER_SLOT)

/** The half hour [slot] as it was written in: `00:00–00:29` through `23:30–23:59`. */
private fun slotRangeLabel(slot: Int): String {
    val startMinute = slot * MINUTES_PER_SLOT
    return minuteOfDayLabel(startMinute) + "–" + minuteOfDayLabel(startMinute + MINUTES_PER_SLOT - 1)
}

/** The name of a segment of the day in the language the app is read in. */
@Composable
private fun segmentLabel(segment: WritingDaySegment): String =
    stringResource(
        when (segment) {
            WritingDaySegment.DAWN -> R.string.statistics_writing_time_segment_dawn
            WritingDaySegment.MORNING -> R.string.statistics_writing_time_segment_morning
            WritingDaySegment.AFTERNOON -> R.string.statistics_writing_time_segment_afternoon
            WritingDaySegment.NIGHT -> R.string.statistics_writing_time_segment_night
        },
    )

/** The six hours of a segment as `00–06`, built from numbers so no locale needs a string for it. */
private fun segmentRangeLabel(segment: WritingDaySegment): String =
    twoDigits(segment.startHour) + "–" + twoDigits(segment.endHourExclusive)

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

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 640, heightDp = 360)
@Composable
private fun WritingTimeChartLandscapePreview() {
    AppTheme {
        // A landscape phone keeps the chart the screen had: the line alone, over the whole height it is given.
        WritingTimeChart(uiState = WritingChartUiState(summary = previewSummary(), isLoading = false))
    }
}

/** A day that falls off the way a writer's day does, for the previews only. */
private fun previewSummary(): WritingTimeSummary {
    // A quiet night, a morning that starts at `07:00` and peaks at `08:00`, a dip over lunch and an evening that
    // climbs to `21:00`: the shape the half hour line is there to show.
    val counts =
        listOf(
            1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 2, 3, 6, 6, 8, 4, 5, 4, 3, 3, 2, 2,
            1, 2, 2, 3, 4, 3, 3, 3, 2, 2, 1, 2, 3, 2, 3, 5, 5, 6, 8, 8, 4, 5, 2, 1,
        )
    val slots = counts.mapIndexed { slot, count -> WritingSlotCount(slot = slot, diaryCount = count) }
    val peak = slots.maxByOrNull { it.diaryCount }
    return WritingTimeSummary(
        slots = slots,
        totalDiaryCount = counts.sum(),
        peakSlot = peak?.slot,
        peakDiaryCount = peak?.diaryCount ?: 0,
    )
}

private const val NO_SLOT = -1
private val X_AXIS_MARKS = listOf(0, 12, 24, 36, 47)
private const val MINUTES_PER_SLOT = 30
private const val MINUTES_PER_HOUR = 60
private const val AXIS_GRID_COUNT = 4
private const val AXIS_LABEL_WIDTH_DIVISOR = 12F
private const val MONOTONE_TENSION_LIMIT = 9F
private const val AXIS_FONT_SCALE = 0.78F
private const val SUMMARY_FONT_SCALE = 0.95F
private const val TOTAL_FONT_SCALE = 0.85F
private const val TALL_SERIES_ASPECT = 1.55F
private const val SEGMENTS_PER_ROW = 2
private const val SEGMENT_LABEL_FONT_SCALE = 0.95F
private const val SEGMENT_RANGE_FONT_SCALE = 0.78F
private const val SEGMENT_COUNT_FONT_SCALE = 0.9F
private const val SEGMENT_PERCENT_FONT_SCALE = 0.78F
private const val SEGMENT_FONT_SCALE_MIN = 0.6F
private const val SEGMENT_TEXT_SCALE_MIN = 0.55F
private const val PERCENT_SUFFIX = "%"
private const val SEGMENT_RANGE_ALPHA = 0.6F
private const val SEGMENT_PERCENT_ALPHA = 0.7F
private const val SEGMENT_BAR_TRACK_ALPHA = 0.12F
private const val SEGMENT_CELL_TINT_ALPHA = 0.06F
private const val SEGMENT_CELL_CHOSEN_TINT_ALPHA = 0.14F
private const val SUMMARY_SECTION = 0
private const val SERIES_SECTION = 1
private const val SEGMENT_SECTION = 2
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
private val SECTION_GAP = 12.dp
private val SECTION_GAP_MAX = 24.dp
private val COMPACT_SECTION_GAP = 8.dp
private val COMPACT_SECTION_GAP_MAX = 16.dp
private val TALL_SERIES_MIN_HEIGHT = 96.dp
private val TALL_SERIES_MAX_HEIGHT = 300.dp
private val SEGMENT_MIN_HEIGHT = 132.dp
private val SEGMENT_MAX_HEIGHT = 320.dp
private val COMPACT_SEGMENT_MIN_HEIGHT = 104.dp
private val COMPACT_SEGMENT_MAX_HEIGHT = 200.dp
private val SEGMENT_ROW_GAP = 8.dp
private val SEGMENT_COLUMN_GAP = 8.dp
private val SEGMENT_CELL_HORIZONTAL_PADDING = 8.dp
private val SEGMENT_CELL_VERTICAL_PADDING = 6.dp
private val SEGMENT_LINE_GAP = 2.dp
private val SEGMENT_TEXT_GAP = 4.dp
private val SEGMENT_BAR_GAP = 4.dp
private val SEGMENT_BAR_HEIGHT = 4.dp
private val SEGMENT_CELL_BORDER_WIDTH = DashboardInnerCardStyle.BORDER_WIDTH_DP.dp
private val PROGRESS_SIZE = 28.dp
private val CHART_HORIZONTAL_PADDING = 12.dp
private val CHART_VERTICAL_PADDING = 12.dp
private val COMPACT_CHART_HORIZONTAL_PADDING = 8.dp
private val COMPACT_CHART_VERTICAL_PADDING = 8.dp
private val FALLBACK_CHART_HEIGHT = 200.dp
private val FALLBACK_TALL_CHART_HEIGHT = 420.dp
