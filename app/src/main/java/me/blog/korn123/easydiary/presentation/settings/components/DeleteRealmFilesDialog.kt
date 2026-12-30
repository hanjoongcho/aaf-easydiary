package me.blog.korn123.easydiary.presentation.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import java.util.Date

/**
 * One backup file of `Backup/Database/` as the delete dialog lists it: the file name and the time the list shows
 * under it.
 */
data class RealmBackupFile(
    val name: String,
    val lastModifiedTimeMillis: Long,
)

/**
 * The dialog that deletes database backup files, opened by the delete card of `SettingsLocalBackupFragment`
 * (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_delete_realm_files.xml` and `item_simple_checkbox.xml`: the files with a
 * check box each, the Delete and Cancel buttons, and a warning dialog that asks once more before anything is
 * removed. The dialog cannot be dismissed by a tap outside or the back key, as the XML dialog that was not
 * cancelable; the warning that follows can, and closing it leaves the list as it was, still open.
 *
 * The dialog removes nothing itself: a confirmed Delete reports the checked file names through [onConfirmDelete]
 * and the host deletes them and closes the dialog.
 *
 * @param files The backup files to offer, in the order the list shows them.
 * @param onDismissRequest Invoked by the Cancel button. A tap outside and the back key do not dismiss the dialog.
 * @param onConfirmDelete Invoked with the checked file names once the warning dialog is confirmed.
 */
@Composable
fun DeleteRealmFilesDialog(
    files: List<RealmBackupFile>,
    onDismissRequest: () -> Unit,
    onConfirmDelete: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val backgroundColor = Color(context.config.backgroundColor)
    val configuration = LocalConfiguration.current
    val textLineHeight = context.config.settingFontSizeSp * context.config.lineSpacingScaleFactor
    val listMaxHeight =
        (configuration.screenHeightDp - (DELETE_LIST_CHROME_HEIGHT_DP + 2 * textLineHeight))
            .dp
            .coerceAtLeast(DELETE_LIST_MIN_HEIGHT_DP.dp)
    var checkedNames by remember { mutableStateOf(emptySet<String>()) }
    var showConfirmation by remember { mutableStateOf(false) }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = "${stringResource(R.string.delete_realm_title)} (Total: ${files.size})",
        dismissible = false,
        // `updateAlertDialog` set `dialog_delete_realm_files.xml` as a custom view with no padding of its own; the rows
        // carry the 15dp and 20dp padding of `item_simple_checkbox.xml`.
        contentPadding = 0.dp,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.delete),
                onClick = { showConfirmation = true },
            )
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = DELETE_LIST_MIN_HEIGHT_DP.dp, max = listMaxHeight)
                    .verticalScroll(rememberScrollState()),
        ) {
            files.forEach { file ->
                val checked = file.name in checkedNames
                val onCheckedChange: (Boolean) -> Unit = { isChecked ->
                    checkedNames = if (isChecked) checkedNames + file.name else checkedNames - file.name
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onCheckedChange(checked.not()) }
                            .padding(
                                start = DELETE_ROW_START_PADDING_DP.dp,
                                end = DELETE_ROW_END_PADDING_DP.dp,
                                top = DELETE_ROW_VERTICAL_PADDING_DP.dp,
                                bottom = DELETE_ROW_VERTICAL_PADDING_DP.dp,
                            ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // `updateAppViews` tinted the check box of every row with the text color in both states.
                    Checkbox(
                        modifier = Modifier.size(DELETE_CHECKBOX_SIZE_DP.dp),
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        colors =
                            CheckboxDefaults.colors(
                                checkedColor = textColor,
                                uncheckedColor = textColor,
                                checkmarkColor = backgroundColor,
                            ),
                    )
                    Column(modifier = Modifier.padding(start = DELETE_CHECKBOX_MARGIN_END_DP.dp).weight(1F)) {
                        SimpleText(
                            text = file.name,
                            fontColor = textColor,
                            maxLines = 1,
                        )
                        // `fillMaxWidth` lets `TextAlign.End` put the date at the end of the row as the match_parent,
                        // gravity="end" label of `item_simple_checkbox.xml` did; a wrap-content label stays at the
                        // start.
                        SimpleText(
                            modifier = Modifier.fillMaxWidth(),
                            text = Date(file.lastModifiedTimeMillis).toString(),
                            fontColor = textColor,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }

    if (showConfirmation) {
        // The warning the XML screen opened on Delete: the icon of DialogMode.WARNING, the title and the positive
        // label of the delete action, and the confirmation message.
        EasyDiaryAlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = stringResource(R.string.delete),
            titleIconResId = R.drawable.ic_warning,
            buttons = {
                EasyDiaryDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showConfirmation = false },
                )
                EasyDiaryDialogButton(
                    text = stringResource(R.string.delete),
                    onClick = {
                        showConfirmation = false
                        onConfirmDelete(files.filter { it.name in checkedNames }.map { it.name })
                    },
                )
            },
        ) {
            SimpleText(text = stringResource(R.string.delete_confirm))
        }
    }
}

/** `dialog_delete_realm_files.xml` kept the list at least 150dp tall. */
private const val DELETE_LIST_MIN_HEIGHT_DP = 150

/**
 * The room the dialog spends around the file list: the title bar paddings (30dp) and the 24dp title icon, the button
 * panel paddings (8dp) and the button's own vertical padding (24dp), the system bars when the window runs edge to
 * edge (48dp) and 8dp of margin, 128dp; the title and the button each add one line of the text size setting, which
 * the caller adds too.
 *
 * `dialog_delete_realm_files.xml` let its `RecyclerView` (`match_parent`) take every height the dialog window left
 * after the title and the buttons, so the XML dialog filled the screen and showed nine rows on a phone. A fixed
 * share of the screen (0.5) cut that to five rows on the same screen, so the list is given the height the window has
 * left instead.
 */
private const val DELETE_LIST_CHROME_HEIGHT_DP = 128

/** `item_simple_checkbox.xml` pads a row 15dp at the start and 20dp at the end, 15dp above and below. */
private const val DELETE_ROW_START_PADDING_DP = 15
private const val DELETE_ROW_END_PADDING_DP = 20
private const val DELETE_ROW_VERTICAL_PADDING_DP = 15

/** `item_simple_checkbox.xml` keeps the labels 5dp after the check box. */
private const val DELETE_CHECKBOX_MARGIN_END_DP = 5

/**
 * `item_simple_checkbox.xml` kept its `AppCompatCheckBox` at the XML width: the labels began 60dp into the window
 * (the 15dp row start padding, the check box and the 5dp gap), so the box took 40dp. The Material 3 `Checkbox`
 * reserves 48dp for touch, which pushed the labels right and made every row taller than the XML one; the box keeps
 * the XML width and the whole row stays a tap target.
 */
private const val DELETE_CHECKBOX_SIZE_DP = 40
