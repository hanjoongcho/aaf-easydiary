package me.blog.korn123.easydiary.presentation.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText

/** One row of an [OptionItemDialog]: the label it reads and the value the setting stores when it is chosen. */
data class OptionItem(
    val title: String,
    val value: String,
)

/**
 * The dialog that picks one value from a list, opened by the language, thumbnail size, datetime formatting and
 * maximum summary lines cards of `SettingsBasicFragment` (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_option_item.xml` and `item_check_label.xml`: the check mark of every row, lit
 * for the value that is pending, the Cancel and Save buttons, and the list scrolled to the row that is set now when
 * it is longer than the dialog body. A tap on a row only moves the check mark (`pendingSelectedValue`); [onSelect] is
 * called with that row when Save is tapped, and the dialog shows `setting_save_complete` after it. The Cancel button
 * closes the dialog with `setting_change_canceled`; a tap outside the dialog or the back key closes it without a
 * toast. The host stores the value and closes the dialog in [onSelect].
 *
 * @param title The text of the title bar.
 * @param items The values to offer in the order they are listed.
 * @param selectedValue The value of the row that is set now, or null when none of [items] is the current setting.
 * @param onSelect Invoked with the pending row when the Save button is tapped.
 * @param onDismissRequest Invoked on a tap outside the dialog, on the back key, and by the Cancel button.
 */
@Composable
fun OptionItemDialog(
    title: String,
    items: List<OptionItem>,
    selectedValue: String?,
    onSelect: (OptionItem) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val selectedRequester = BringIntoViewRequester()
    // The row whose check mark is lit. A tap on a row moves the mark only; the setting changes when Save is tapped.
    var pendingSelectedValue by remember(selectedValue) { mutableStateOf(selectedValue) }

    // `ListView.setSelection(selectedIndex)` showed the row that is set now when the list was longer than the
    // dialog body; once the row is laid out, the scroll brings it into view the same way.
    LaunchedEffect(selectedValue) {
        if (selectedValue != null) selectedRequester.bringIntoView()
    }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        // `updateAlertDialogWithIcon` set `dialog_option_item.xml` as a custom view with no body padding of its own;
        // the list carries the 10dp top and bottom padding and the rows the 20dp side padding of `item_check_label.xml`.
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
                    items.firstOrNull { it.value == pendingSelectedValue }?.let { item ->
                        onSelect(item)
                        context.makeToast(context.getString(R.string.setting_save_complete))
                    }
                },
            )
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = OPTION_LIST_VERTICAL_PADDING_DP.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            items.forEach { item ->
                OptionItemRow(
                    item = item,
                    selected = item.value == pendingSelectedValue,
                    textColor = textColor,
                    onClick = { pendingSelectedValue = item.value },
                    // The request belongs to the row that was set when the dialog opened, so a tap on another row
                    // does not move the requester the initial scroll is waiting on.
                    modifier =
                        if (item.value == selectedValue) {
                            Modifier.bringIntoViewRequester(selectedRequester)
                        } else {
                            Modifier
                        },
                )
            }
        }
    }
}

@Composable
private fun OptionItemRow(
    item: OptionItem,
    selected: Boolean,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = OPTION_ROW_HORIZONTAL_PADDING_DP.dp)
                .heightIn(min = OPTION_ROW_MIN_HEIGHT_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // `OptionItemAdapter` tinted the check mark with the theme text color in both states: full for the row that
        // is set now, at 0.2 alpha for the others.
        Image(
            painter = painterResource(id = R.drawable.ic_check_mark),
            contentDescription = null,
            alpha = if (selected) 1F else OPTION_CHECK_ICON_UNSELECTED_ALPHA,
            colorFilter = ColorFilter.tint(textColor),
            modifier = Modifier.padding(end = OPTION_CHECK_ICON_MARGIN_END_DP.dp),
        )
        SimpleText(
            modifier =
                Modifier
                    .weight(1F)
                    .padding(vertical = OPTION_ROW_TEXT_VERTICAL_PADDING_DP.dp),
            text = item.title,
            fontColor = textColor,
        )
    }
}

/** `dialog_option_item.xml` padded its list 10dp above and below the rows. */
private const val OPTION_LIST_VERTICAL_PADDING_DP = 10

/** `item_check_label.xml` padded each row 20dp from both sides and kept its label at least 50dp tall. */
private const val OPTION_ROW_HORIZONTAL_PADDING_DP = 20
private const val OPTION_ROW_MIN_HEIGHT_DP = 50

/** The 3dp top and bottom padding of the label in `item_check_label.xml` (`diary_card_text_padding`). */
private const val OPTION_ROW_TEXT_VERTICAL_PADDING_DP = 3

/** `item_check_label.xml` kept the check mark 10dp before the label. */
private const val OPTION_CHECK_ICON_MARGIN_END_DP = 10

/** `OptionItemAdapter` drew the check mark of every row that is not set now at alpha 0.2. */
private const val OPTION_CHECK_ICON_UNSELECTED_ALPHA = 0.2F
