package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.darkenColor
import me.blog.korn123.easydiary.extensions.innerCardDarkenFactor
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE

/**
 * One tag of an entry (issue #270).
 *
 * One chip is drawn the same way on every screen that shows tags: a rounded rectangle of `card_radius` (8dp)
 * with a 2dp shadow, a 12sp label and no outline. The active filter is filled with the primary color and white
 * text; every other chip takes the inner card tone of the theme, so it stays apart from the surface behind it in
 * both the light and the dark theme.
 *
 * A chip is a label, not an edit control: the tags of an entry are picked in the tag picker the reading screen
 * opens, so no screen draws a chip that removes itself (issue #270).
 */
@Composable
fun TagChip(
    name: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    showMarker: Boolean = true,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryColor = Color(context.config.primaryColor)
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    val chipBackground =
        if (selected) {
            primaryColor
        } else {
            Color(context.config.backgroundColor.darkenColor(context.innerCardDarkenFactor()))
        }
    Box(
        modifier =
            modifier
                .shadow(elevation = TAG_CHIP_ELEVATION, shape = shape, clip = true)
                .background(chipBackground, shape)
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = if (showMarker) TagRules.label(name) else name,
            color = if (selected) Color.White else Color(context.config.textColor),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The tag filter of the main screen (issue #270): every tag at least one entry carries, with an 'All' chip
 * that clears the filter. Hidden while no entry is tagged, so the screen keeps its usual height.
 *
 * The row keeps the height of one line of chips: the chips scroll sideways and [onShowAllTagsClick], when given,
 * draws a search chip at the end of the row that holds its own place, so a chip is cut off at the edge of the
 * scrolling row a chip spacing before it instead of passing under it. That chip opens the dialog that lists every
 * tag at once, which is how a tag is found among many without swiping the row.
 *
 * A filter that comes from somewhere else than this row (the dialog, the chips of an entry) is brought into view:
 * whenever the selected tag is not on screen the row scrolls to it, so the sheet shows which filter is on.
 */
@Composable
fun TagFilterBar(
    tags: List<Tag>,
    selectedTagId: Long?,
    modifier: Modifier = Modifier,
    onTagSelected: (Tag?) -> Unit = {},
    onShowAllTagsClick: (() -> Unit)? = null,
) {
    if (tags.isEmpty()) return

    val listState = rememberLazyListState()
    val selectedIndex = tags.indexOfFirst { tag -> tag.tagId == selectedTagId }
    LaunchedEffect(selectedIndex, tags.size) {
        if (selectedIndex < 0) return@LaunchedEffect
        // The 'All' chip stands before the tags, so it is item 0.
        val itemIndex = selectedIndex + 1
        val layoutInfo = listState.layoutInfo
        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { item -> item.index == itemIndex }
        // Offsets are measured from the start of the row, so an item is on screen when both of its edges are inside
        // the viewport the row reports.
        val fullyVisible =
            visibleItem != null &&
                visibleItem.offset >= 0 &&
                visibleItem.offset + visibleItem.size <= layoutInfo.viewportSize.width
        if (!fullyVisible) {
            // One chip before the selected one is kept on screen as well, so the row still shows where the tag
            // sits in the list after scrolling.
            listState.animateScrollToItem((itemIndex - 1).coerceAtLeast(0))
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
        LazyRow(
            modifier = Modifier.weight(1f),
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(TAG_FILTER_BAR_CHIP_SPACING),
            contentPadding =
                PaddingValues(
                    start = TAG_FILTER_BAR_HORIZONTAL_PADDING,
                    top = TAG_FILTER_BAR_VERTICAL_PADDING,
                    // The row stops at the spacing the two children above keep, so a chip that runs past the edge
                    // is cut off there and the search chip keeps its own 6dp of room on the left.
                    end = if (onShowAllTagsClick != null) 0.dp else TAG_FILTER_BAR_HORIZONTAL_PADDING,
                    bottom = TAG_FILTER_BAR_VERTICAL_PADDING,
                ),
        ) {
            item(key = FILTER_ALL_KEY) {
                TagChip(
                    name = stringResource(R.string.tag_filter_all),
                    selected = selectedTagId == null,
                    showMarker = false,
                    modifier =
                        Modifier.onGloballyPositioned { coordinates ->
                            if (chipHeight != coordinates.size.height) chipHeight = coordinates.size.height
                        },
                    onClick = { onTagSelected(null) },
                )
            }
            items(tags, key = { it.tagId }) { tag ->
                TagChip(
                    name = tag.name,
                    selected = selectedTagId == tag.tagId,
                    onClick = { onTagSelected(tag) },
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
 * It is a sibling of the chips rather than one of them: same corner, same shadow and the same inner card tone, so
 * it reads as part of the row, but it is a control and takes the primary color for its icon. The row is one line
 * high, so the chip is sized to the height of a tag chip instead of the 48dp a standalone button would take: it is
 * given that height ([height]) as it was measured on a chip, because a chip grows with the font size and a fixed
 * icon and padding would leave it shorter than the chips beside it.
 */
@Composable
private fun TagFilterAllChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp? = null,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    Box(
        modifier =
            modifier
                .then(if (height != null) Modifier.height(height) else Modifier)
                .shadow(elevation = TAG_CHIP_ELEVATION, shape = shape, clip = true)
                .background(
                    Color(context.config.backgroundColor.darkenColor(context.innerCardDarkenFactor())),
                    shape,
                ).clickable { onClick() }
                .padding(horizontal = TAG_FILTER_ALL_CHIP_HORIZONTAL_PADDING, vertical = TAG_FILTER_ALL_CHIP_VERTICAL_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = stringResource(R.string.tag_filter_show_all),
            tint = Color(context.config.primaryColor),
            modifier = Modifier.size(TAG_FILTER_ALL_CHIP_ICON_SIZE),
        )
    }
}

private const val FILTER_ALL_KEY = "tag_filter_all"

/** The soft shadow of a card under every chip, so the chip row reads as the cards the app already draws. */
private val TAG_CHIP_ELEVATION = 2.dp

/** The room between two chips, and between the last chip and the search chip. */
private val TAG_FILTER_BAR_CHIP_SPACING = 6.dp

/** The row lines up with the 20dp padding the sheet gives its other rows. */
private val TAG_FILTER_BAR_HORIZONTAL_PADDING = 20.dp

/**
 * The blank band above and below the chip row. It keeps the 2dp shadow of the chips from being cut off at the
 * edge of the row and gives the row the same breathing space on both sides. The padding inside a chip
 * ([TagChip]) is unaffected.
 */
private val TAG_FILTER_BAR_VERTICAL_PADDING = 6.dp

/**
 * The search chip takes a 16dp icon with 3dp above and below it, the padding of a tag chip around its 12sp label,
 * inside the height a chip of the row measured ([TagFilterAllChip]'s `height`), so both chips stand the same height
 * in the one-line row whatever the font size.
 */
private val TAG_FILTER_ALL_CHIP_ICON_SIZE = 16.dp
private val TAG_FILTER_ALL_CHIP_VERTICAL_PADDING = 3.dp
private val TAG_FILTER_ALL_CHIP_HORIZONTAL_PADDING = 6.dp

@Preview(showBackground = true)
@Composable
private fun TagChipPreview() {
    TagChip(name = "travel", selected = true)
}
