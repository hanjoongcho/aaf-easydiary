package me.blog.korn123.easydiary.presentation.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.helper.ColorConstants
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * One row of the font setting dialog: the name the font is listed under and the font file name the setting stores.
 */
data class FontSettingItem(
    val displayName: String,
    val fontName: String,
)

/**
 * The dialog that picks the font of the app, opened by the font card of `SettingsFontFragment` (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_fonts.xml`: the list of the fonts shipped with the app followed by the ttf
 * files the writer added, the font that is pending marked with the check icon, and the Cancel and Save buttons. A row
 * is drawn in its own font, so the list is a preview of every font at once as it was; the typeface of a row is read
 * off the main thread as the XML adapter did, so opening the dialog does not wait for every font file.
 *
 * A tap on a row only moves the check mark (`pendingFontName`); [onFontSelect] is called with that row when Save is
 * tapped, and the dialog shows `setting_save_complete` after it. The Cancel button closes the dialog with
 * `setting_change_canceled`; a tap outside the dialog or the back key closes it without a toast. The host applies
 * the font and closes the dialog in [onFontSelect].
 *
 * @param fonts The fonts to offer in the order they are listed (the app fonts, then the custom ones).
 * @param selectedFontName The font file name of the setting right now; its row is marked and is the first row shown.
 * @param onFontSelect Invoked with the pending row when the Save button is tapped.
 * @param onDismissRequest Invoked on a tap outside the dialog, on the back key, and by the Cancel button.
 */
@Composable
fun FontSettingDialog(
    fonts: List<FontSettingItem>,
    selectedFontName: String,
    onFontSelect: (FontSettingItem) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val selectedIndex = fonts.indexOfFirst { it.fontName == selectedFontName }.coerceAtLeast(0)
    // The font whose check mark is lit. A tap on a row moves the mark only; the font changes when Save is tapped.
    var pendingFontName by remember(selectedFontName) { mutableStateOf(selectedFontName) }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.font_setting),
        // Same frame as `OptionItemDialog`: no body padding of its own, the list carries the 10dp top and bottom
        // padding and the rows the 20dp side padding of `item_check_label.xml`.
        contentPadding = 0.dp,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = {
                    context.makeToast(context.getString(R.string.setting_change_canceled))
                    onDismissRequest()
                },
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.save),
                onClick = {
                    fonts.firstOrNull { it.fontName == pendingFontName }?.let { font ->
                        onFontSelect(font)
                        context.makeToast(context.getString(R.string.setting_save_complete))
                    }
                },
            )
        },
    ) {
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = FONT_LIST_VERTICAL_PADDING_DP.dp),
        ) {
            items(fonts) { font ->
                FontSettingRow(
                    font = font,
                    selected = font.fontName == pendingFontName,
                    textColor = Color(context.config.textColor),
                    onClick = { pendingFontName = font.fontName },
                )
            }
        }
    }
}

@Composable
private fun FontSettingRow(
    font: FontSettingItem,
    selected: Boolean,
    textColor: Color,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    // The XML adapter loaded the typeface of each row on a background coroutine and set it when it was ready, so a
    // long list of fonts would not block the dialog. The row starts in the app font and takes its own when loaded.
    val fontFamily by
        produceState<FontFamily?>(initialValue = null, key1 = font.fontName) {
            value =
                withContext(Dispatchers.IO) {
                    runCatching {
                        FontFamily(FontUtils.getTypeface(context.applicationContext, font.fontName))
                    }.getOrNull()
                }
        }
    val previewEmoji = context.config.enableDebugOptionVisibleFontPreviewEmoji
    val label = if (previewEmoji) "\uD83C\uDF0E\uD83D\uDCF1${font.displayName}" else font.displayName

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = FONT_ROW_HORIZONTAL_PADDING_DP.dp)
                .heightIn(min = FONT_ROW_MIN_HEIGHT_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Same check mark as `OptionItemRow`: tinted with the theme text color in both states, full for the row that
        // is set now and at 0.2 alpha for the others.
        Image(
            painter = painterResource(id = R.drawable.ic_check_mark),
            contentDescription = null,
            alpha = if (selected) 1F else FONT_CHECK_ICON_UNSELECTED_ALPHA,
            colorFilter = ColorFilter.tint(textColor),
            modifier = Modifier.padding(end = FONT_CHECK_ICON_MARGIN_END_DP.dp),
        )
        if (previewEmoji) {
            // The debug option highlights the preview label of every font as `EasyDiaryUtils.highlightString` did.
            SimpleText(
                modifier = Modifier.weight(1F).padding(vertical = FONT_ROW_TEXT_VERTICAL_PADDING_DP.dp),
                text =
                    buildAnnotatedString {
                        append(label)
                        addStyle(
                            style =
                                SpanStyle(
                                    color = Color.Black,
                                    background = Color(ColorConstants.HIGHLIGHT_COLOR),
                                ),
                            start = 0,
                            end = label.length,
                        )
                    },
                fontColor = textColor,
                fontFamily = fontFamily,
            )
        } else {
            SimpleText(
                modifier = Modifier.weight(1F).padding(vertical = FONT_ROW_TEXT_VERTICAL_PADDING_DP.dp),
                text = label,
                fontColor = textColor,
                fontFamily = fontFamily,
            )
        }
    }
}

/** `dialog_option_item.xml` padded its list 10dp above and below the rows. */
private const val FONT_LIST_VERTICAL_PADDING_DP = 10

/** `item_check_label.xml` pads each row 20dp from both sides and keeps it at least 50dp tall. */
private const val FONT_ROW_HORIZONTAL_PADDING_DP = 20
private const val FONT_ROW_MIN_HEIGHT_DP = 50

/** `item_check_label.xml` keeps the check mark 10dp before the label. */
private const val FONT_CHECK_ICON_MARGIN_END_DP = 10

/** The check mark of every row that is not set now is drawn at alpha 0.2, as in `OptionItemRow`. */
private const val FONT_CHECK_ICON_UNSELECTED_ALPHA = 0.2F

/** The 3sp top and bottom padding of the label in `item_check_label.xml`. */
private const val FONT_ROW_TEXT_VERTICAL_PADDING_DP = 3
