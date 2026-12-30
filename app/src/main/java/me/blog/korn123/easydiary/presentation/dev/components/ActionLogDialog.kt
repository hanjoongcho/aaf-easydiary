package me.blog.korn123.easydiary.presentation.dev.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText

/**
 * The dialog that lists the recorded action logs, opened by the Action Log card of the dev screen (issue #599
 * Phase 2).
 *
 * It is the Compose version of `dialog_action_log.xml` and `ActionLogDialog`: one `className-signature-key: value`
 * line per entry under the app name title, followed by the Clear and OK buttons. Clear reports through [onClear] and
 * the host clears the logs and closes the dialog, as the XML dialog was dismissed by the Clear button; OK, a tap
 * outside and the back key only close it.
 *
 * @param actionLogs The action logs to list, in the order the repository returns them.
 * @param onClear Invoked by the Clear button.
 * @param onDismissRequest Invoked by the OK button, a tap outside the dialog, and the back key.
 */
@Composable
fun ActionLogDialog(
    actionLogs: List<ActionLog>,
    onClear: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.app_name),
        buttons = {
            // The XML dialog's negative button label was the English word "Clear", not a string resource.
            EasyDiaryDialogButton(
                text = CLEAR_LABEL,
                onClick = onClear,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.ok),
                onClick = onDismissRequest,
            )
        },
    ) {
        // A long log scrolls inside the body, which the dialog keeps within the room the title and the buttons leave.
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            SimpleText(text = formatActionLogs(actionLogs))
        }
    }
}

private fun formatActionLogs(actionLogs: List<ActionLog>): String {
    val builder = StringBuilder()
    actionLogs.forEach {
        builder.append("${it.className}-${it.signature}-${it.key}: ${it.value}\n")
        builder.append("\n")
    }
    return builder.toString()
}

private const val CLEAR_LABEL = "Clear"
