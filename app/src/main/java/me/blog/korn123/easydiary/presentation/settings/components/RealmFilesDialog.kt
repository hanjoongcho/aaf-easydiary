package me.blog.korn123.easydiary.presentation.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText

/**
 * One database backup file the open dialog lists: the file name, the time shown under it, and the identifier the
 * host gets back when the row is tapped.
 *
 * The identifier [key] is the file name itself for the backup directory on the device, and the Drive file id for the
 * Drive backup list of `SettingsGMSBackupFragment`.
 */
data class RealmFileEntry(
    val name: String,
    val createdTime: String,
    val key: String = name,
)

/**
 * The dialog that picks one database backup file to restore, opened by the internal recovery card of
 * `SettingsLocalBackupFragment` and the Drive recovery card of `SettingsGMSBackupFragment` (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_realm_files.xml` and `item_realm_file.xml`: a file icon with the file name and
 * the time under it for every file, the total in the title, and the Cancel button. The dialog only reports the row
 * through [onSelect]; the host closes it and imports that file, as the XML list canceled the dialog before opening
 * the import.
 *
 * @param files The backup files to offer, in the order the list shows them.
 * @param onSelect Invoked with the row that was tapped.
 * @param onDismissRequest Invoked on a tap outside the dialog, on the back key, and by the Cancel button.
 */
@Composable
fun RealmFilesDialog(
    files: List<RealmFileEntry>,
    onSelect: (RealmFileEntry) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = "${stringResource(R.string.open_realm_file_title)} (Total: ${files.size})",
        // `updateAlertDialog` (the local list) and `updateAlertDialogWithIcon` (the Drive list) set the file list as a
        // custom view with no padding of its own; the rows carry the padding of `item_realm_file.xml`.
        contentPadding = 0.dp,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
            )
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = REALM_FILE_LIST_MIN_HEIGHT_DP.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            files.forEach { file ->
                RealmFileRow(
                    file = file,
                    textColor = textColor,
                    onClick = { onSelect(file) },
                )
            }
        }
    }
}

@Composable
private fun RealmFileRow(
    file: RealmFileEntry,
    textColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(
                    start = REALM_FILE_ROW_HORIZONTAL_PADDING_DP.dp,
                    end = REALM_FILE_ROW_HORIZONTAL_PADDING_DP.dp,
                    top = REALM_FILE_ROW_VERTICAL_PADDING_DP.dp,
                    bottom = REALM_FILE_ROW_VERTICAL_PADDING_DP.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // `item_realm_file.xml` draws the bundled file image at its own size, without a tint.
        Image(
            painter = painterResource(id = R.drawable.ic_text_file_5),
            contentDescription = null,
        )
        Column(modifier = Modifier.padding(start = REALM_FILE_TEXT_MARGIN_START_DP.dp).weight(1F)) {
            SimpleText(
                text = file.name,
                fontColor = textColor,
            )
            // `fillMaxWidth` lets `TextAlign.End` put the time at the end of the row as the match_parent,
            // gravity="end" label of `item_realm_file.xml` did; a wrap-content label stays at the start.
            SimpleText(
                modifier = Modifier.fillMaxWidth(),
                text = file.createdTime,
                fontColor = textColor,
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * `dialog_realm_files.xml` kept its list at least 150dp tall. The height above that comes from the dialog body: it
 * takes what the title and the buttons leave on screen and scrolls once the rows outgrow it.
 */
private const val REALM_FILE_LIST_MIN_HEIGHT_DP = 150

/** `item_realm_file.xml` pads a row 25dp from both sides and 15dp above and below. */
private const val REALM_FILE_ROW_HORIZONTAL_PADDING_DP = 25
private const val REALM_FILE_ROW_VERTICAL_PADDING_DP = 15

/** `item_realm_file.xml` keeps the labels 10dp after the file icon. */
private const val REALM_FILE_TEXT_MARGIN_START_DP = 10
