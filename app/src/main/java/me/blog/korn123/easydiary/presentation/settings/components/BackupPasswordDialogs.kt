package me.blog.korn123.easydiary.presentation.settings.components

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ZipHelper
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.EasyDiaryTextField
import me.blog.korn123.easydiary.presentation.components.SimpleText

/**
 * One pending request of [BackupPasswordDialog]: what the host runs with the password the dialog confirmed, or with
 * null for the pair of blank fields that keeps the plain archive.
 *
 * The prompt is opened from callbacks outside composition (a card tap, a recovery popup and the result of a file
 * picker), so the host keeps this request in Compose state while the dialog is up and hands the dialog the answer.
 */
internal class BackupPasswordRequest(
    val onConfirmed: (String?) -> Unit,
)

/**
 * One pending request of [RecoveryPasswordDialog]: the archive whose password is asked for, what the host has to give
 * back when the prompt is given up (such as the temporary file of a Drive download and the orientation it held), and
 * what it runs with the password the archive accepted.
 */
internal class RecoveryPasswordRequest(
    val uri: Uri,
    val onCancelled: (() -> Unit)? = null,
    val onConfirmed: (String) -> Unit,
)

/**
 * Asks for the optional zip password of a backup before the destination is chosen (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_backup_password.xml`: the description, the password field with its show and
 * hide eye, the confirmation field, and the mismatch message that appears under them. An empty pair of fields is
 * handed over as null through [onConfirmed], which keeps the plain archive the app has always produced. A password
 * has to be typed twice the same, because an archive whose password nobody knows can never be opened again: two
 * different values keep the dialog open, show the mismatch message and write nothing. Cancelling the dialog, tapping
 * outside it or the back key writes nothing at all.
 *
 * The password lives in plain `remember` state (not `rememberSaveable`), so it is never kept in the saved instance
 * state, and the field opts out of autofill, as `android:saveEnabled="false"` and
 * `android:importantForAutofill="no"` kept it out of both while the dialog was an XML view. Next on the first field
 * moves the focus to the confirmation field and Done on the confirmation field confirms, as the
 * `imeOptions="actionNext"` and `imeOptions="actionDone"` editor actions did.
 *
 * Shared by every backup that can be written encrypted through the device storage settings and the Google Drive
 * settings: the host shows it while its request is up and closes it before it runs [onConfirmed].
 *
 * @param onDismissRequest Invoked on a tap outside the dialog, on the back key, and by the Cancel button.
 * @param onConfirmed Invoked with the password to encrypt with, or null when both fields are empty.
 */
@Composable
fun BackupPasswordDialog(
    onDismissRequest: () -> Unit,
    onConfirmed: (String?) -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isConfirmPasswordVisible by remember { mutableStateOf(false) }
    var showMismatch by remember { mutableStateOf(false) }
    val confirmFocusRequester = remember { FocusRequester() }

    fun confirm() {
        when {
            password.isEmpty() && confirmPassword.isEmpty() -> onConfirmed(null)
            password == confirmPassword -> onConfirmed(password)
            else -> showMismatch = true
        }
    }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.backup_full_password_title),
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.backup_full_password_continue),
                onClick = { confirm() },
            )
        },
    ) {
        // The body scrolls itself for a small screen or a large text size setting, the way `dialog_backup_password`
        // was wrapped in a `ScrollView`; `EasyDiaryAlertDialog` keeps the title and the buttons on screen.
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            // `SettingsSummary`: the description of the XML dialog, at 0.7 alpha with the title's 5dp top margin and
            // 1dp bottom margin, both of `SettingsTitle`.
            SimpleText(
                modifier =
                    Modifier
                        .padding(top = SUMMARY_TOP_MARGIN_DP.dp, bottom = SUMMARY_BOTTOM_MARGIN_DP.dp),
                text = stringResource(R.string.backup_full_password_description),
                alpha = SETTINGS_SUMMARY_ALPHA,
                fontColor = textColor,
            )
            PasswordFieldRow(
                modifier = Modifier.padding(top = FIELD_TOP_MARGIN_DP.dp),
                value = password,
                onValueChange = { typed ->
                    password = typed
                    showMismatch = false
                },
                hint = stringResource(R.string.backup_full_password_hint),
                visible = isPasswordVisible,
                onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { confirmFocusRequester.requestFocus() }),
            )
            PasswordFieldRow(
                modifier = Modifier.padding(top = FIELD_TOP_MARGIN_DP.dp),
                fieldModifier = Modifier.focusRequester(confirmFocusRequester),
                value = confirmPassword,
                onValueChange = { typed ->
                    confirmPassword = typed
                    showMismatch = false
                },
                hint = stringResource(R.string.backup_full_password_confirm_hint),
                visible = isConfirmPasswordVisible,
                onToggleVisibility = { isConfirmPasswordVisible = !isConfirmPasswordVisible },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { confirm() }),
            )
            if (showMismatch) {
                // `BackupPasswordDialogs` painted the mismatch message of the XML dialog in the primary color, and
                // typing in either field cleared it through its text watchers.
                SimpleText(
                    modifier = Modifier.padding(top = FIELD_TOP_MARGIN_DP.dp),
                    text = stringResource(R.string.backup_full_password_mismatch),
                    fontColor = primaryColor,
                )
            }
        }
    }
}

/**
 * Asks for the password of an encrypted backup archive before anything is imported or extracted (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_recovery_password.xml`: the description, the password field with its show and
 * hide eye, and the message that says the field is empty or the password is wrong. The password is checked against
 * the archive while the dialog stays open ([ZipHelper.verifyPassword]), so a typo never starts a recovery and the user
 * can simply correct it; a password the archive accepted is handed over through [onConfirmed]. Cancelling the prompt,
 * tapping outside it or the back key leaves the current data untouched and calls [onDismissRequest], where the host
 * gives back what it prepared for the attempt, such as the temporary file of a Drive download. An archive that cannot
 * be read as an encrypted zip closes the prompt through [onInvalidArchive] instead, where the host shows the invalid
 * archive notice the XML dialog showed after it dismissed itself.
 *
 * The password is held in plain `remember` state and the field opts out of autofill, the same way the backup password
 * prompt keeps a secret away from the saved instance state and the password managers.
 *
 * @param uri The archive whose password the dialog checks.
 * @param onDismissRequest Invoked by the Cancel button, a tap outside the dialog and the back key.
 * @param onConfirmed Invoked with the password the archive accepted.
 * @param onInvalidArchive Invoked when the archive is not a readable encrypted zip.
 */
@Composable
fun RecoveryPasswordDialog(
    uri: Uri,
    onDismissRequest: () -> Unit,
    onConfirmed: (String) -> Unit,
    onInvalidArchive: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var errorMessageResId by remember { mutableStateOf<Int?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun submit() {
        when {
            isVerifying -> {}
            password.isEmpty() -> errorMessageResId = R.string.recovery_full_password_empty

            else -> {
                isVerifying = true
                val typed = password
                coroutineScope.launch {
                    val status =
                        withContext(Dispatchers.IO) {
                            ZipHelper(context.applicationContext).verifyPassword(uri, typed)
                        }
                    isVerifying = false
                    when (status) {
                        ZipHelper.PasswordStatus.CORRECT -> onConfirmed(typed)

                        ZipHelper.PasswordStatus.WRONG -> errorMessageResId = R.string.recovery_full_password_wrong

                        ZipHelper.PasswordStatus.INVALID_ARCHIVE -> onInvalidArchive()
                    }
                }
            }
        }
    }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.recovery_full_password_title),
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.recovery_full_password_continue),
                onClick = { submit() },
            )
        },
    ) {
        // The body scrolls itself for a small screen or a large text size setting, the way `dialog_recovery_password`
        // was wrapped in a `ScrollView`; `EasyDiaryAlertDialog` keeps the title and the buttons on screen.
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            // `SettingsSummary`: the description of the XML dialog, at 0.7 alpha with the title's 5dp top margin and
            // 1dp bottom margin, both of `SettingsTitle`.
            SimpleText(
                modifier =
                    Modifier
                        .padding(top = SUMMARY_TOP_MARGIN_DP.dp, bottom = SUMMARY_BOTTOM_MARGIN_DP.dp),
                text = stringResource(R.string.recovery_full_password_description),
                alpha = SETTINGS_SUMMARY_ALPHA,
                fontColor = textColor,
            )
            PasswordFieldRow(
                modifier = Modifier.padding(top = FIELD_TOP_MARGIN_DP.dp),
                value = password,
                onValueChange = { typed ->
                    password = typed
                    errorMessageResId = null
                },
                hint = stringResource(R.string.recovery_full_password_hint),
                visible = isPasswordVisible,
                onToggleVisibility = { isPasswordVisible = !isPasswordVisible },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            errorMessageResId?.let { messageResId ->
                // `BackupPasswordDialogs` painted the message of the XML dialog in the primary color, and typing in the
                // field cleared it through its text watcher.
                SimpleText(
                    modifier = Modifier.padding(top = FIELD_TOP_MARGIN_DP.dp),
                    text = stringResource(messageResId),
                    fontColor = primaryColor,
                )
            }
        }
    }
}

/**
 * One password field of the two prompts above: the [EasyDiaryTextField] masked with bullets (or shown as typed while
 * the eye is on) and the eye beside it that shows and hides the password.
 *
 * The field takes the width the eye leaves in the row, as the `layout_weight="1"` field of the XML dialog did, and
 * the eye is tinted with the theme text color as `attachPasswordVisibilityToggle` tinted the XML one: the crossed eye
 * while the password is hidden and the plain eye while it is shown.
 */
@Composable
private fun PasswordFieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EasyDiaryTextField(
            modifier = fieldModifier.weight(1F),
            value = value,
            onValueChange = onValueChange,
            hint = hint,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
        )
        Box(
            modifier =
                Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleVisibility)
                    .padding(VISIBILITY_TOGGLE_PADDING_DP.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter =
                    painterResource(
                        id = if (visible) R.drawable.ic_visibility else R.drawable.ic_visibility_off,
                    ),
                contentDescription = null,
                tint = textColor,
            )
        }
    }
}

/** `SettingsTitle` keeps its text 5dp off what is above it and `SettingsSummary` 1dp off what is below it. */
private const val SUMMARY_TOP_MARGIN_DP = 5
private const val SUMMARY_BOTTOM_MARGIN_DP = 1

/** `SettingsSummary` drew the description at 0.7 alpha. */
private const val SETTINGS_SUMMARY_ALPHA = 0.7F

/** `dialog_backup_password.xml` and `dialog_recovery_password.xml` kept the password rows `@dimen/medium_margin` apart. */
private const val FIELD_TOP_MARGIN_DP = 8

/** `dialog_backup_password.xml` padded the eye button 8dp around the 24dp icon. */
private const val VISIBILITY_TOGGLE_PADDING_DP = 8
