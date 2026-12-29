package me.blog.korn123.easydiary.presentation.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.CHIP_FONT_SIZE_RATIO
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.DashboardInnerCardStyle
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * The font a row of [TagChip]s is drawn with, held as Compose state by a host that sets the content of its
 * `ComposeView` once — a recycled diary card of the main list or the dashboard, and the Compose main card. The host
 * calls [update] on every bind, so a font style or size changed in Settings reaches the chips already on screen
 * without rebuilding the composition. The Compose screens hold [fontFamily] and [fontSize] as their own state and
 * pass them to [TagChip] directly (issue #480).
 */
class TagChipFontState {
    /** The font family of the setting; null draws the device font. */
    var fontFamily by mutableStateOf<FontFamily?>(null)
        private set

    /** The global font size setting in sp; [TagChip] scales it by [CHIP_FONT_SIZE_RATIO]. */
    var fontSize by mutableStateOf(0F)
        private set

    private var fontName: String? = null

    /**
     * Reads the current font setting into the state. A bind with the same font writes nothing, so a recycled card
     * showing the same font does not recompose its chip row.
     */
    fun update(context: Context) {
        val settingFontName = context.config.settingFontName
        if (fontName != settingFontName) {
            fontName = settingFontName
            fontFamily = FontUtils.getComposeFontFamily(context)
        }
        val settingFontSizeSp = context.config.settingFontSizeSp
        if (fontSize != settingFontSizeSp) fontSize = settingFontSizeSp
    }

    /** Puts values already held as state by a Compose host into the state. */
    fun update(
        fontFamily: FontFamily?,
        fontSize: Float,
    ) {
        if (this.fontFamily != fontFamily) this.fontFamily = fontFamily
        if (this.fontSize != fontSize) this.fontSize = fontSize
    }
}

/**
 * One tag of an entry (issue #270).
 *
 * One chip is drawn the same way on every screen that shows tags: a flat rounded rectangle of `card_radius` (8dp)
 * with a label at 85% of the global font size setting ([CHIP_FONT_SIZE_RATIO]). The label is drawn with [SimpleText]
 * so it takes the font the writer chose in the settings; [fontFamily] and [fontSize] are parameters so a screen that
 * holds the setting as state passes it down and the chips follow at once, and the line height stays the font size
 * whatever the body line spacing is set to, so the chip keeps its compact one-line height.
 *
 * An unselected chip follows the dashboard inner card policy of issues #454 and #488 through
 * [DashboardInnerCardStyle]: the primary color at 6% alpha as the background (the text color tint on the Dark
 * preset) and no elevation. A chip that applies a filter ([onClick] given) is a clickable inner card: it carries the
 * faint 1dp border at 18% alpha and a ripple. A read-only chip (no [onClick]) is only a label: it draws no border
 * and no ripple, and still holds the tap that lands on it so the tap does not fall through to the card behind it
 * (the dashboard diary card opens the entry through the page click listener of the pager). The active filter
 * takes no tint: it is filled with the primary color and white text, as before, with no border so the selected state
 * stays one solid, high-contrast chip in every theme.
 *
 * A chip is a label, not an edit control: the tags of an entry are picked in the tag picker the reading screen
 * opens, so no screen draws a chip that removes itself (issue #270).
 *
 * @param onClick The action a tap applies (a tag filter toggle); null (the default) makes the chip a read-only
 * label without border or ripple.
 * @param fontFamily The font family of the label; the default is the font chosen in Settings, and a host that
 * holds the setting as state passes it so a change reaches the chip at once.
 * @param fontSize The global font size setting in sp; the label is drawn at [CHIP_FONT_SIZE_RATIO] of it.
 */
@Composable
fun TagChip(
    name: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showMarker: Boolean = true,
    onClick: (() -> Unit)? = null,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
) {
    val context = LocalContext.current
    val backgroundColor = Color(context.config.backgroundColor)
    val primaryColor = Color(context.config.primaryColor)
    val textColor = Color(context.config.textColor)
    val chipFontSize = fontSize * CHIP_FONT_SIZE_RATIO
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    val readOnlyInteractionSource = remember { MutableInteractionSource() }
    val chipBackground =
        if (selected) {
            primaryColor
        } else {
            DashboardInnerCardStyle.tint(backgroundColor, primaryColor, textColor)
        }
    // Only a clickable filter chip carries the faint border of a clickable inner card (issue #488): a read-only
    // label draws none, and the selected chip is already one solid primary pill, so it draws no border either: the
    // faint border color would blend into the fill on the light presets but show as a light ring around the black
    // chip of the Dark preset.
    val chipBorder =
        if (selected) {
            Color.Transparent
        } else {
            DashboardInnerCardStyle.border(backgroundColor, primaryColor, textColor)
        }
    val clickModifier =
        if (onClick != null) {
            Modifier
                .border(DashboardInnerCardStyle.BORDER_WIDTH_DP.dp, chipBorder, shape)
                .clickable { onClick() }
        } else {
            // A read-only chip is a label that still has to swallow the tap that lands on it: without a pointer
            // handler on the chip the tap would reach the card behind it (the dashboard diary card opens the entry
            // through the page click listener of the pager). indication = null drops the ripple.
            Modifier.clickable(
                interactionSource = readOnlyInteractionSource,
                indication = null,
                onClick = {},
            )
        }
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(chipBackground)
                .then(clickModifier)
                .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        SimpleText(
            text = if (showMarker) TagRules.label(name) else name,
            fontSize = chipFontSize,
            fontColor = if (selected) Color.White else textColor,
            fontFamily = fontFamily,
            maxLines = 1,
            lineSpacingScaleFactor = 1F,
        )
    }
}

/**
 * The tag filter of the main screen (issue #270): every tag at least one entry carries, with an 'All' chip
 * that clears the filter. Hidden while no entry is tagged, so the screen keeps its usual height.
 *
 * Each tag chip toggles its tag in or out of [selectedTagIds], and an entry matches when it carries any one of
 * the selected tags (OR, issue #463). The 'All' chip stands for the empty set, so it is highlighted while no tag
 * is selected and tapping it clears every selected tag.
 *
 * The row keeps the height of one line of chips, and only the tags scroll between its two fixed ends: the 'All'
 * chip stands at the start and [onShowAllTagsClick], when given, draws a search chip at the end, both inset by
 * [TAG_FILTER_BAR_HORIZONTAL_PADDING] so they line up with the sheet's other rows and with each other. The tags
 * are cut off at the edge of the scrolling row, a chip spacing before either chip, instead of passing under it, so
 * the sheet never shows half a chip against its border. The search chip opens the dialog that lists every tag at
 * once, which is how a tag is found among many without swiping the row.
 *
 * A filter that comes from somewhere else than this row (the dialog, the chips of an entry, the reading screen) is
 * brought into view: whenever a tag has just been added to the selection and its chip is not on screen, the row
 * scrolls to it, so the sheet shows which filter is on.
 */
@Composable
fun TagFilterBar(
    tags: List<Tag>,
    selectedTagIds: Set<Long>,
    modifier: Modifier = Modifier,
    onTagSelected: (Tag?) -> Unit = {},
    onShowAllTagsClick: (() -> Unit)? = null,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
) {
    if (tags.isEmpty()) return

    val listState = rememberLazyListState()
    // Remembers the selection the row was last drawn with, so only a tag that has just been added (from the dialog,
    // a diary card chip or the reading screen) is scrolled into view: deselecting a chip never moves the row. On the
    // first frame every selected tag counts as new, so a restored selection is brought into view as well.
    var previousSelection by remember { mutableStateOf<Set<Long>?>(null) }
    LaunchedEffect(selectedTagIds, tags) {
        val previous = previousSelection
        previousSelection = selectedTagIds
        val newlySelected = if (previous == null) selectedTagIds else selectedTagIds - previous
        if (newlySelected.isEmpty()) return@LaunchedEffect
        // Only the tags scroll, so the index of a selected one is its place in [tags].
        val targetIndex =
            newlySelected
                .mapNotNull { tagId -> tags.indexOfFirst { tag -> tag.tagId == tagId }.takeIf { it >= 0 } }
                .minOrNull()
                ?: return@LaunchedEffect
        val layoutInfo = listState.layoutInfo
        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { item -> item.index == targetIndex }
        // Offsets are measured from the start of the scrolling area, so an item is on screen when both of its edges
        // are inside the viewport the row reports.
        val fullyVisible =
            visibleItem != null &&
                visibleItem.offset >= layoutInfo.viewportStartOffset &&
                visibleItem.offset + visibleItem.size <= layoutInfo.viewportEndOffset
        if (!fullyVisible) {
            // One chip before the selected one is kept on screen as well, so the row still shows where the tag
            // sits in the list after scrolling.
            listState.animateScrollToItem((targetIndex - 1).coerceAtLeast(0))
        }
    }

    // A chip takes the height of its label, which is a different number of pixels for every font size, so the
    // search chip is given the height the chips of this row were actually drawn with rather than a guessed one.
    var chipHeight by remember { mutableIntStateOf(0) }
    val chipHeightDp = with(LocalDensity.current) { chipHeight.toDp() }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(TAG_FILTER_BAR_CHIP_SPACING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The 'All' chip stands outside the scrolling row, so it keeps the start of the bar whatever the tags are
        // scrolled to and reads as the mirror image of the search chip at the other end.
        TagChip(
            name = stringResource(R.string.tag_filter_all),
            selected = selectedTagIds.isEmpty(),
            showMarker = false,
            modifier =
                Modifier
                    .padding(start = TAG_FILTER_BAR_HORIZONTAL_PADDING)
                    .onGloballyPositioned { coordinates ->
                        if (chipHeight != coordinates.size.height) chipHeight = coordinates.size.height
                    },
            onClick = { onTagSelected(null) },
            fontFamily = fontFamily,
            fontSize = fontSize,
        )

        LazyRow(
            modifier = Modifier.weight(1f),
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(TAG_FILTER_BAR_CHIP_SPACING),
            // The tags carry no padding of their own at the start: the spacing of the row above holds them 6dp
            // from the 'All' chip, and a chip that runs past this row is cut off at its edge, 6dp before the
            // search chip. Without a search chip the row keeps the sheet's 20dp at the end itself.
            contentPadding =
                PaddingValues(
                    top = TAG_FILTER_BAR_VERTICAL_PADDING,
                    end = if (onShowAllTagsClick != null) 0.dp else TAG_FILTER_BAR_HORIZONTAL_PADDING,
                    bottom = TAG_FILTER_BAR_VERTICAL_PADDING,
                ),
        ) {
            items(tags, key = { it.tagId }) { tag ->
                TagChip(
                    name = tag.name,
                    selected = tag.tagId in selectedTagIds,
                    onClick = { onTagSelected(tag) },
                    fontFamily = fontFamily,
                    fontSize = fontSize,
                )
            }
        }

        if (onShowAllTagsClick != null) {
            TagFilterAllChip(
                onClick = onShowAllTagsClick,
                modifier = Modifier.padding(end = TAG_FILTER_BAR_HORIZONTAL_PADDING),
                height = if (chipHeight > 0) chipHeightDp else null,
            )
        }
    }
}

/**
 * The chip at the end of the tag filter row that opens the dialog listing every tag.
 *
 * It is a sibling of the chips rather than one of them: same corner and the same unselected inner card surface —
 * the primary color at 6% alpha (the text color tint on the Dark preset), flat and with the faint 1dp border of a
 * clickable inner card (issues #454 and #488) — so it reads as part of the row, though it is a control and takes the
 * primary color for its icon. The row is one line high, so the chip is sized to the height of a tag chip instead of
 * the 48dp a standalone button would take: it is given that height ([height]) as it was measured on a chip, because
 * a chip grows with the font size and a fixed icon and padding would leave it shorter than the chips beside it.
 */
@Composable
private fun TagFilterAllChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp? = null,
) {
    val context = LocalContext.current
    val backgroundColor = Color(context.config.backgroundColor)
    val primaryColor = Color(context.config.primaryColor)
    val textColor = Color(context.config.textColor)
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    val chipTint = DashboardInnerCardStyle.tint(backgroundColor, primaryColor, textColor)
    val chipBorder = DashboardInnerCardStyle.border(backgroundColor, primaryColor, textColor)
    Box(
        modifier =
            modifier
                .then(if (height != null) Modifier.height(height) else Modifier)
                .clip(shape)
                .background(chipTint)
                .border(DashboardInnerCardStyle.BORDER_WIDTH_DP.dp, chipBorder, shape)
                .clickable { onClick() }
                .padding(horizontal = TAG_FILTER_ALL_CHIP_HORIZONTAL_PADDING, vertical = TAG_FILTER_ALL_CHIP_VERTICAL_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.tag_filter_show_all),
            tint = primaryColor,
            modifier = Modifier.size(TAG_FILTER_ALL_CHIP_ICON_SIZE),
        )
    }
}

/** The room between two chips, and between the last chip and the search chip. */
private val TAG_FILTER_BAR_CHIP_SPACING = 6.dp

/** The row lines up with the 20dp padding the sheet gives its other rows: the 'All' chip and the search chip keep
 * it at the two ends, and the tags scroll between them. */
private val TAG_FILTER_BAR_HORIZONTAL_PADDING = 20.dp

/**
 * The blank band above and below the chip row that gives the row the same breathing space on both sides. The
 * padding inside a chip ([TagChip]) is unaffected.
 */
private val TAG_FILTER_BAR_VERTICAL_PADDING = 6.dp

/**
 * The search chip takes a 16dp icon with 4dp above and below it, the padding of a tag chip around its label,
 * inside the height a chip of the row measured ([TagFilterAllChip]'s `height`), so both chips stand the same height
 * in the one-line row whatever the font size.
 */
private val TAG_FILTER_ALL_CHIP_ICON_SIZE = 16.dp
private val TAG_FILTER_ALL_CHIP_VERTICAL_PADDING = 4.dp
private val TAG_FILTER_ALL_CHIP_HORIZONTAL_PADDING = 6.dp

@Preview(showBackground = true)
@Composable
private fun TagChipPreview() {
    TagChip(name = "travel", selected = true)
}
