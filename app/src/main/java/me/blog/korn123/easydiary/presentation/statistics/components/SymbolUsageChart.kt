package me.blog.korn123.easydiary.presentation.statistics.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.components.SymbolIcon
import me.blog.korn123.easydiary.domain.model.SymbolUsageCount
import me.blog.korn123.easydiary.presentation.statistics.SymbolChartUiState
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * The all-symbol statistics of the statistics screen, drawn as one row per symbol.
 *
 * The chart used to be a bar chart that squeezed every symbol onto one x-axis, so a diary set with more than a
 * handful of symbols ended up with tilted, overlapping labels and counts that were only readable through the
 * marker balloon. Here every symbol takes a line of its own: its rank, its icon, its name and the exact number of
 * entries that carry it, and the bar under the name is measured against the most used symbol, so the order and the
 * counts are read at a glance, without tapping a bar.
 *
 * [isDashboardMode] draws the same rows for the dashboard card, which is 500dp high and loses the title's room off
 * that: there only the rows that fit the card are listed and the rest is summed up in one line under them, because
 * the card sits inside the dashboard's own scroll and a list that scrolls on its own would fight it. The expand
 * icon of the card opens the statistics screen, which draws every symbol in a [LazyColumn].
 *
 * The chart is read as a block inside its card: the rank column is only as wide as the widest rank it writes, so
 * the numbers do not sit at the end of a column of empty space and push the rows to the right, and the room the
 * rows leave over is spent on the gaps between them (the card) or on centring them (the screen) instead of being
 * left under the last row. In the card the line that states the rest keeps the bottom right corner, on the same
 * right edge as the counts above it.
 *
 * The chart paints nothing of its own: the card it sits in carries the background, and the colors and the font come
 * from the theme the rest of the app is drawn with, so a theme change or a font setting reaches it as well.
 */
@Composable
fun SymbolUsageChart(
    uiState: SymbolChartUiState,
    modifier: Modifier = Modifier,
    isDashboardMode: Boolean = false,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val labelFontSize = context.config.settingFontSizeSp
    // Read once per chart instead of once per row: the map is built from the symbol name arrays of the flavor.
    val symbolNames = remember(context) { FlavorUtils.getDiarySymbolMap(context) }
    val textLineHeight = with(LocalDensity.current) { labelFontSize.sp.toDp() } * context.config.lineSpacingScaleFactor
    val rowHeight = textLineHeight + ROW_BAR_ROOM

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

            uiState.symbols.isEmpty() -> {
                SimpleText(
                    text = stringResource(R.string.statistics_symbol_empty),
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    alpha = EMPTY_STATE_ALPHA,
                    fontSize = labelFontSize,
                    fontColor = textColor,
                    textAlign = TextAlign.Center,
                )
            }

            isDashboardMode -> {
                SymbolSummary(
                    symbols = uiState.symbols,
                    symbolNames = symbolNames,
                    rowHeight = rowHeight,
                    rankDigitWidth = textLineHeight * RANK_DIGIT_WIDTH_FONT_SCALE,
                    iconSize = textLineHeight * ICON_FONT_SCALE,
                    labelFontSize = labelFontSize,
                    textColor = textColor,
                    barColor = primaryColor,
                )
            }

            else -> {
                SymbolRanking(
                    symbols = uiState.symbols,
                    symbolNames = symbolNames,
                    rowHeight = rowHeight,
                    rankDigitWidth = textLineHeight * RANK_DIGIT_WIDTH_FONT_SCALE,
                    iconSize = textLineHeight * ICON_FONT_SCALE,
                    labelFontSize = labelFontSize,
                    textColor = textColor,
                    barColor = primaryColor,
                )
            }
        }
    }
}

/**
 * Every symbol in a list that scrolls, for the statistics screen itself: the rows are taller than the screen at a
 * large font setting, and a diary set can carry dozens of symbols.
 *
 * A ranking shorter than the screen is placed in the middle of it instead of hanging from its top edge: the room
 * the rows do not fill is kept off the list's content padding in equal parts, so the space above the first row and
 * the space under the last one are the same and the chart does not look like it is pushing out of the top of the
 * screen. A ranking taller than the screen takes the base padding back and scrolls the way it always did.
 */
@Composable
private fun SymbolRanking(
    symbols: List<SymbolUsageCount>,
    symbolNames: Map<Int, String>,
    rowHeight: Dp,
    rankDigitWidth: Dp,
    iconSize: Dp,
    labelFontSize: Float,
    textColor: Color,
    barColor: Color,
) {
    val maxCount = symbols.maxOf { it.diaryCount }
    // The widest rank the list writes: a ranking of nine symbols keeps a one-digit column instead of the room a
    // tenth would have needed.
    val rankWidth = rankDigitWidth * symbols.size.toString().length
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val spare = (maxHeight - rowHeight * symbols.size - LIST_VERTICAL_PADDING * 2).coerceAtLeast(0.dp)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = LIST_VERTICAL_PADDING + spare / 2),
        ) {
            itemsIndexed(
                items = symbols,
                key = { _, usage -> usage.symbolSequence },
            ) { index, usage ->
                SymbolUsageRow(
                    rank = index + 1,
                    usage = usage,
                    name = symbolNames[usage.symbolSequence].orEmpty(),
                    maxCount = maxCount,
                    rowHeight = rowHeight,
                    rankWidth = rankWidth,
                    iconSize = iconSize,
                    labelFontSize = labelFontSize,
                    textColor = textColor,
                    barColor = barColor,
                )
            }
        }
    }
}

/**
 * The rows of the dashboard card: as many as the card has room for, and a line that states how many symbols were
 * left out, so the card never scrolls against the dashboard's own scroll and never claims to list them all.
 *
 * The room is counted from [rowHeight], which is the height every row is given, so the number of rows follows the
 * card's height and the writer's font setting instead of being a fixed count that overflows at a large font.
 *
 * The room the rows leave over is given to the gaps between them rather than being left under the last row: the
 * rows sit in the space above the line that states the rest with an even gap between them and the same room above
 * the first and under the last, so the card is read the same at its top and its bottom. The gap stops at
 * [ROW_GAP_MAX], where a card with only a few symbols keeps them together and centres them instead of spreading
 * them apart. The line itself keeps the card's bottom right corner, on the right edge the counts of the rows end on.
 */
@Composable
private fun SymbolSummary(
    symbols: List<SymbolUsageCount>,
    symbolNames: Map<Int, String>,
    rowHeight: Dp,
    rankDigitWidth: Dp,
    iconSize: Dp,
    labelFontSize: Float,
    textColor: Color,
    barColor: Color,
) {
    val maxCount = symbols.maxOf { it.diaryCount }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val rowsThatFit = (maxHeight / rowHeight).toInt().coerceAtLeast(1)
        // The line under the rows needs room of its own, so it is only promised when one row can be given up for it.
        val showsMoreLine = symbols.size > rowsThatFit && rowsThatFit > 1
        val shownRows = minOf(symbols.size, rowsThatFit - if (showsMoreLine) 1 else 0)
        // The line is shorter than a row, so counting its room as a row keeps the gaps from overshooting the card.
        val rowsRoom = if (showsMoreLine) (maxHeight - rowHeight).coerceAtLeast(0.dp) else maxHeight
        val rowGap =
            if (shownRows > 0) {
                ((rowsRoom - rowHeight * shownRows) / (shownRows + 1)).coerceIn(0.dp, ROW_GAP_MAX)
            } else {
                0.dp
            }
        val rankWidth = rankDigitWidth * shownRows.toString().length
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1F),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(rowGap),
                ) {
                    symbols.take(shownRows).forEachIndexed { index, usage ->
                        SymbolUsageRow(
                            rank = index + 1,
                            usage = usage,
                            name = symbolNames[usage.symbolSequence].orEmpty(),
                            maxCount = maxCount,
                            rowHeight = rowHeight,
                            rankWidth = rankWidth,
                            iconSize = iconSize,
                            labelFontSize = labelFontSize,
                            textColor = textColor,
                            barColor = barColor,
                        )
                    }
                }
            }
            // The row's own horizontal padding on a text that fills the width puts the end of this line exactly on
            // the right edge the counts above it end on, so the corner reads as one column.
            if (showsMoreLine) {
                SimpleText(
                    text = stringResource(R.string.statistics_symbol_more, symbols.size - shownRows),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = ROW_HORIZONTAL_PADDING),
                    alpha = MORE_LINE_ALPHA,
                    fontSize = labelFontSize * MORE_LINE_FONT_SCALE,
                    fontColor = textColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

/**
 * One symbol of the ranking: its rank, its icon, its name with the exact number of entries that carry it, and the
 * bar under the name.
 *
 * The bar is measured against [maxCount], the most used symbol of the chart, so the row of the most used symbol is
 * full and the others are read as a share of it. The row keeps the height [rowHeight] the chart measured it with, so
 * the card can count how many of them fit instead of cutting the last one off at its edge.
 */
@Composable
private fun SymbolUsageRow(
    rank: Int,
    usage: SymbolUsageCount,
    name: String,
    maxCount: Int,
    rowHeight: Dp,
    rankWidth: Dp,
    iconSize: Dp,
    labelFontSize: Float,
    textColor: Color,
    barColor: Color,
) {
    // A state animation starts at its target on the first composition, so the bar is opened one frame after the
    // row is composed instead of appearing already filled, the way the tag ring of the statistics screen opens.
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { opened = true }
    val barFraction by animateFloatAsState(
        targetValue = if (opened && maxCount > 0) usage.diaryCount.toFloat() / maxCount else 0F,
        animationSpec = tween(durationMillis = BAR_ANIMATION_MILLIS),
        label = "symbolUsageBar",
    )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .padding(horizontal = ROW_HORIZONTAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SimpleText(
            text = rank.toString(),
            modifier = Modifier.widthIn(min = rankWidth),
            fontSize = labelFontSize * RANK_FONT_SCALE,
            fontColor = textColor,
            alpha = RANK_ALPHA,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(RANK_GAP))
        // The row states the symbol's name right beside the icon, so the icon itself adds nothing for a reader
        // who uses a screen reader.
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center,
        ) {
            SymbolIcon(
                symbolSequence = usage.symbolSequence,
                symbolSize = iconSize,
                contentDescription = null,
                showPlaceholderWhenMissing = false,
            )
        }
        Spacer(modifier = Modifier.width(ICON_GAP))
        Column(modifier = Modifier.weight(1F)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // A symbol the flavor has no name for (a custom symbol, or a sequence of another build) keeps its
                // icon and number and simply writes nothing here instead of a placeholder word.
                SimpleText(
                    text = name,
                    modifier = Modifier.weight(1F),
                    fontSize = labelFontSize,
                    fontColor = textColor,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(COUNT_GAP))
                SimpleText(
                    text = usage.diaryCount.toString(),
                    fontSize = labelFontSize,
                    fontWeight = FontWeight.SemiBold,
                    fontColor = textColor,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                )
            }
            Spacer(modifier = Modifier.height(BAR_GAP))
            SymbolUsageBar(fraction = barFraction, barColor = barColor, trackColor = textColor)
        }
    }
}

/** The bar of a row: the track of the whole width and the filled part that holds the symbol's share of the top. */
@Composable
private fun SymbolUsageBar(
    fraction: Float,
    barColor: Color,
    trackColor: Color,
) {
    val shape = RoundedCornerShape(BAR_CORNER_RADIUS)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(BAR_HEIGHT)
                .clip(shape)
                .background(trackColor.copy(alpha = BAR_TRACK_ALPHA)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    // fillMaxWidth refuses a fraction of zero, and the bar starts empty before its animation, so the
                    // filled part is kept a hair wide instead of being asked to fill nothing.
                    .fillMaxWidth(fraction.coerceIn(MIN_BAR_FRACTION, 1F))
                    .clip(shape)
                    .background(barColor),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 392, heightDp = 500)
@Composable
private fun SymbolUsageChartDashboardPreview() {
    AppTheme {
        // The 500dp dashboard card, with more symbols than it has room for, to see the rows that fit and the line
        // that states the rest.
        SymbolUsageChart(
            uiState = SymbolChartUiState(symbols = previewSymbols(24), isLoading = false),
            isDashboardMode = true,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, heightDp = 460)
@Composable
private fun SymbolUsageChartPreview() {
    AppTheme {
        SymbolUsageChart(
            uiState = SymbolChartUiState(symbols = previewSymbols(12), isLoading = false),
        )
    }
}

/** A ranking of [count] symbols that falls off the way real usage does, for the previews only. */
private fun previewSymbols(count: Int): List<SymbolUsageCount> =
    (1..count).map { sequence ->
        SymbolUsageCount(symbolSequence = sequence, diaryCount = (count - sequence + 1) * 3 + (sequence % 4))
    }

private const val RANK_FONT_SCALE = 0.9F
private const val ICON_FONT_SCALE = 1.35F

/**
 * How wide one digit of the rank column is, as a share of the line height. The column is the widest rank of the
 * chart measured per digit instead of a fixed 1.6 lines, and the number starts at the row's own left edge instead
 * of ending on the column's right edge: at 1.6 lines a ranking below ten put its numbers at the end of empty space,
 * which read as the whole chart being pushed to the right while the counts ended at the row's right edge. The 0.56
 * of a line is a little wider than a digit at [RANK_FONT_SCALE], which is what keeps the icons of a one-digit rank
 * and a two-digit one in the same column.
 */
private const val RANK_DIGIT_WIDTH_FONT_SCALE = 0.56F
private const val MORE_LINE_FONT_SCALE = 0.85F
private const val RANK_ALPHA = 0.55F
private const val BAR_TRACK_ALPHA = 0.10F
private const val EMPTY_STATE_ALPHA = 0.7F
private const val MORE_LINE_ALPHA = 0.6F
private const val BAR_ANIMATION_MILLIS = 600
private const val MIN_BAR_FRACTION = 0.0001F
private val ROW_BAR_ROOM = 24.dp
private val BAR_HEIGHT = 6.dp
private val BAR_GAP = 4.dp
private val BAR_CORNER_RADIUS = 3.dp
private val ROW_HORIZONTAL_PADDING = 10.dp
private val RANK_GAP = 6.dp
private val ICON_GAP = 8.dp
private val COUNT_GAP = 8.dp
private val PROGRESS_SIZE = 28.dp

/** The widest the gap between two rows of the dashboard card grows, so a few symbols stay a list and are centred. */
private val ROW_GAP_MAX = 12.dp
private val CHART_HORIZONTAL_PADDING = 12.dp
private val CHART_VERTICAL_PADDING = 12.dp
private val COMPACT_CHART_HORIZONTAL_PADDING = 8.dp
private val COMPACT_CHART_VERTICAL_PADDING = 8.dp
private val LIST_VERTICAL_PADDING = 4.dp
