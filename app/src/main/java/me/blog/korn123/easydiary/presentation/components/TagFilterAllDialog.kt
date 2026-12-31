package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * Every tag of the filter row at once (issue #270).
 *
 * The tag row of the bottom sheet is one line high and scrolls sideways, so a tag among many is found there only by
 * swiping through it. This dialog lays the same tags out in wrapping lines with a search field above them: the field
 * narrows the list as the writer types, and a tap on a chip toggles that tag in or out of the filter and keeps the
 * dialog open so several tags can be picked in a row (issue #463). The 'All' chip clears the whole selection. The
 * dialog closes through the Close button, a tap outside it, or the back key.
 *
 * The chips are the [TagChip] of every other screen, so the 'All' option and the highlight of the tags that are
 * filtering the list right now read exactly as they do in the row. The dialog itself is the app's
 * [EasyDiaryAlertDialog], the window every other screen opens, and its grid stops growing at
 * [TAG_GRID_MAX_HEIGHT_DP] so a long list of tags does not run past the screen: the dialog keeps its title and its
 * close button, and the grid scrolls inside them.
 *
 * The search field is the app's shared one-line outlined field ([EasyDiaryOutlinedTextField]), at least 48dp tall,
 * so the dialog keeps its compact shape and the field reads as the same control as the search fields of the other
 * screens.
 *
 * @param tags The tags to offer, in the order the filter row shows them.
 * @param selectedTagIds The tags the list is filtered by, drawn as selected; an empty set means no tag filter and
 * the 'All' chip is highlighted.
 * @param onTagFilterClick The tag whose chip was tapped, to be toggled in or out of the selection, or null for the
 * 'All' chip, which clears every selected tag. The dialog does not close itself after this call.
 * @param onDismissRequest Invoked on a tap outside the dialog, on the back key, and by the close button.
 * @param fontFamily The font family the chips are drawn with; the default is the font chosen in Settings, and the
 * host passes its own state so a change reaches the open dialog at once.
 * @param fontSize The global font size setting in sp; the search field uses it as it is and the chips scale it as [TagChip] does.
 */
@Composable
fun TagFilterAllDialog(
    tags: List<Tag>,
    selectedTagIds: Set<Long>,
    onTagFilterClick: (Tag?) -> Unit,
    onDismissRequest: () -> Unit,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    var query by rememberSaveable { mutableStateOf("") }
    val matchingTags = remember(tags, query) { tags.filter { tag -> TagRules.containsQuery(tag.name, query) } }
    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.tag_filter_all_title),
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(R.string.filter_close),
                onClick = onDismissRequest,
                fontFamily = fontFamily,
            )
        },
        fontFamily = fontFamily,
        // The grid of chips ends in open space rather than in a line of text, so the one button of this dialog keeps
        // more room under it than the other dialogs' buttons do, instead of sitting on the window edge.
        buttonsBottomPadding = TAG_DIALOG_BUTTON_BOTTOM_PADDING_DP.dp,
    ) {
        // The app's shared outlined field (EasyDiaryOutlinedTextField): at least 48dp tall and growing with a larger
        // global font size, as the search fields of the other screens.
        EasyDiaryOutlinedTextField(
            value = query,
            onValueChange = { typed -> query = typed },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = SEARCH_FIELD_BOTTOM_MARGIN_DP.dp),
            placeholder = stringResource(R.string.tag_filter_all_search_hint),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(SEARCH_ICON_SIZE_DP.dp),
                )
            },
            fontFamily = fontFamily,
            fontSize = fontSize,
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = TAG_GRID_MAX_HEIGHT_DP.dp)
                    .verticalScroll(rememberScrollState())
                    // The inset has to be inside the scrolling viewport, not around it: the scroll clips its
                    // content at its own bounds. Inside, the first and last line of chips keep [CHIP_GRID_INSET_DP]
                    // on every side, whether the list is one line or many. The inset was twice the 2dp chip shadow
                    // that the inner card policy removed (issue #572), and is kept so the chip spacing stays the
                    // same.
                    .padding(CHIP_GRID_INSET_DP.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CHIP_SPACING_DP.dp),
                verticalArrangement = Arrangement.spacedBy(CHIP_SPACING_DP.dp),
            ) {
                TagChip(
                    name = stringResource(R.string.tag_filter_all),
                    selected = selectedTagIds.isEmpty(),
                    showMarker = false,
                    onClick = { onTagFilterClick(null) },
                    fontFamily = fontFamily,
                    fontSize = fontSize,
                )
                matchingTags.forEach { tag ->
                    TagChip(
                        name = tag.name,
                        selected = tag.tagId in selectedTagIds,
                        onClick = { onTagFilterClick(tag) },
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                    )
                }
            }

            if (matchingTags.isEmpty()) {
                SimpleText(
                    // The padding of the scrolling column already holds the text off the edge, level with the
                    // first chip.
                    modifier = Modifier.padding(top = EMPTY_MESSAGE_TOP_MARGIN_DP.dp),
                    text = stringResource(R.string.tag_filter_all_empty),
                    alpha = 0.7f,
                    fontColor = textColor,
                )
            }
        }
    }
}

/** Room for several lines of chips; a longer list of tags scrolls inside the dialog, which keeps the title and
 * the close button of the dialog on screen. */
private const val TAG_GRID_MAX_HEIGHT_DP = 240

private const val CHIP_SPACING_DP = 6

/**
 * The inset around the grid of chips inside the scrolling viewport. It was twice the 2dp shadow of a chip, which
 * the inner card policy removed (issue #572), and is kept so the first and last line of chips stay off the clipped
 * edge of the scroll area.
 */
private const val CHIP_GRID_INSET_DP = 4

/** The 18dp search glyph sits in the 48dp field without forcing a taller row than the shared field height. */
private const val SEARCH_ICON_SIZE_DP = 18

private const val SEARCH_FIELD_BOTTOM_MARGIN_DP = 8

private const val EMPTY_MESSAGE_TOP_MARGIN_DP = 12

/**
 * The room under the Close button inside the window, where every other dialog keeps the 4dp of its button panel.
 * This body ends in a grid of chips that leaves open space under it rather than in a line of text, so its one
 * button gets an extra 12dp and stands away from the bottom edge instead of reading as cut off by it, close to
 * the 15dp the dialog body keeps on its sides.
 */
private const val TAG_DIALOG_BUTTON_BOTTOM_PADDING_DP = 16

@Preview(showBackground = true)
@Composable
private fun TagFilterAllDialogPreview() {
    AppTheme {
        TagFilterAllDialog(
            tags = listOf(Tag(1L, "travel"), Tag(2L, "work"), Tag(3L, "family")),
            selectedTagIds = setOf(2L),
            onTagFilterClick = {},
            onDismissRequest = {},
        )
    }
}
