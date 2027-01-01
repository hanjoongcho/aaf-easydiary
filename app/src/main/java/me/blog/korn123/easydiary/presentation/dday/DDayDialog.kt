package me.blog.korn123.easydiary.presentation.dday

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.DDay
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dDayRepository
import me.blog.korn123.easydiary.extensions.findActivity
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.toast
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_L
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_S
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.EasyDiaryTextField
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.util.Calendar
import java.util.Locale

/**
 * One request to open [DDayDialog]: the D-Day the dialog edits ([temporaryDDay]), the stored D-Day it came from
 * ([storedDDay]), or null when the dialog adds a new one.
 *
 * The D-Day cards of `DDayFragment` open the dialog from the Compose list, so the fragment keeps this request in
 * Compose state while the dialog is up and clears it when the dialog closes or [DDayDialog] reports a change.
 */
data class DDayDialogRequest(
    val temporaryDDay: DDay,
    val storedDDay: DDay? = null,
)

/**
 * The dialog a card of the D-Day list opens: the name and the target date of a D-Day, its remaining days, and the
 * delete icon of a stored one (issue #599 Phase 2).
 *
 * It is the Compose version of `dialog_dday.xml` and `Activity.showDDayDialog`. [storedDDay] decides what the dialog
 * is for: given, the dialog edits that D-Day and can delete it after the warning confirmation; without it, the dialog
 * adds the [temporaryDDay] the card handed over - the `New D-Day` cards do that - and carries no delete icon.
 *
 * The date and the time of the target are the same platform pickers the XML dialog opened: a tap on the date opens
 * `DatePickerDialog` and a tap on the time opens `TimePickerDialog`, and the remaining days follow every change. OK
 * stores the D-Day (an empty name only shows the name hint, as the XML dialog toasted it) and Cancel, a tap outside
 * or the back key close the dialog without changing anything, as the dialog that was not cancelable had it.
 *
 * The body keeps the XML look: the underlined name field, the date and the time at [FONT_SIZE_RATIO_M], the
 * remaining days at [FONT_SIZE_RATIO_L] and the year/day and time left at [FONT_SIZE_RATIO_S] of the app font size
 * setting (`config.settingFontSizeSp`, in sp) - the steps that replace the fixed sizes `applyGlobalSize="false"`
 * kept in `dialog_dday.xml` - and the delete icon in the theme text color.
 *
 * @param temporaryDDay The D-Day the dialog edits: the stored one copied, or the `New D-Day` template.
 * @param storedDDay The stored D-Day being edited, or null when the dialog adds a new one.
 * @param onDismissRequest Invoked by the Cancel button.
 * @param onChanged Invoked once the D-Day was stored or deleted, so the host closes the dialog and reloads the list.
 */
@Composable
fun DDayDialog(
    temporaryDDay: DDay,
    storedDDay: DDay?,
    onDismissRequest: () -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val targetFontSize = context.config.settingFontSizeSp * FONT_SIZE_RATIO_M
    val dayRemainingFontSize = context.config.settingFontSizeSp * FONT_SIZE_RATIO_L
    val remainingDetailFontSize = context.config.settingFontSizeSp * FONT_SIZE_RATIO_S
    val dDayRepository = context.dDayRepository
    val coroutineScope = rememberCoroutineScope()

    var title by remember { mutableStateOf(if (storedDDay == null) "" else temporaryDDay.title) }
    var targetTimeStamp by remember { mutableStateOf(temporaryDDay.targetTimeStamp) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val yearFormat = stringResource(R.string.year_message_format)
    val dayFormat = stringResource(R.string.day_message_format)

    // The D-Day as it would be stored now: the target time of the state answers the remaining days, refreshed on every
    // date or time the pickers set, the way the XML dialog updated its labels after each pick.
    val previewDDay = temporaryDDay.copy(targetTimeStamp = targetTimeStamp)
    val dateText = DateUtils.getDateStringFromTimeMillis(targetTimeStamp)
    val timeText = DateUtils.getTimeStringFromTimeMillis(targetTimeStamp, timeFormatMode = context.storedTimeFormat())

    fun showDatePicker() {
        val calendar = Calendar.getInstance(Locale.getDefault()).apply { timeInMillis = targetTimeStamp }
        DatePickerDialog(
            context.findActivity() ?: context,
            { _, year, month, dayOfMonth ->
                targetTimeStamp =
                    EasyDiaryUtils.datePickerToTimeMillis(
                        dayOfMonth,
                        month,
                        year,
                        false,
                        calendar.get(Calendar.HOUR_OF_DAY),
                        calendar.get(Calendar.MINUTE),
                    )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun showTimePicker() {
        val calendar = Calendar.getInstance(Locale.getDefault()).apply { timeInMillis = targetTimeStamp }
        TimePickerDialog(
            context.findActivity() ?: context,
            { _, hourOfDay, minute ->
                targetTimeStamp =
                    EasyDiaryUtils.datePickerToTimeMillis(
                        calendar.get(Calendar.DAY_OF_MONTH),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.YEAR),
                        false,
                        hourOfDay,
                        minute,
                    )
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            DateFormat.is24HourFormat(context),
        ).show()
    }

    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        // The XML dialog was built with `setCancelable(false)`: OK and Cancel close it, a tap outside and the back key
        // do not.
        dismissible = false,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.cancel),
                onClick = onDismissRequest,
            )
            EasyDiaryDialogButton(
                text = stringResource(android.R.string.ok),
                onClick = {
                    when {
                        title.isEmpty() -> context.toast(R.string.dashboard_dday_title_hint)

                        else ->
                            coroutineScope.launch {
                                dDayRepository.updateDDay(temporaryDDay.copy(title = title, targetTimeStamp = targetTimeStamp))
                                context.makeToast(context.getString(R.string.dday_save_complete))
                                onChanged()
                            }
                    }
                },
            )
        },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EasyDiaryTextField(
                    modifier = Modifier.weight(1F),
                    value = title,
                    onValueChange = { typed -> title = typed },
                    hint = if (storedDDay == null) stringResource(R.string.dashboard_dday_title_hint) else null,
                )
                // The delete icon of a stored D-Day, in the theme text color as `updateDrawableColorInnerCardView`
                // painted it; a new D-Day has none.
                if (storedDDay != null) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_delete_w),
                        contentDescription = stringResource(R.string.delete),
                        tint = textColor,
                        modifier = Modifier.clickable(role = Role.Button) { showDeleteConfirmation = true },
                    )
                }
            }
            Row(modifier = Modifier.padding(top = TARGET_DATE_MARGIN_TOP_DP.dp)) {
                SimpleText(
                    modifier = Modifier.clickable(role = Role.Button, onClick = { showDatePicker() }),
                    text = dateText,
                    fontSize = targetFontSize,
                    fontColor = textColor,
                )
                SimpleText(
                    modifier =
                        Modifier
                            .padding(start = TARGET_TIME_MARGIN_START_DP.dp)
                            .clickable(role = Role.Button, onClick = { showTimePicker() }),
                    text = timeText,
                    fontSize = targetFontSize,
                    fontColor = textColor,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom,
            ) {
                SimpleText(
                    text = previewDDay.getOnlyDayRemaining(),
                    fontSize = dayRemainingFontSize,
                    fontColor = textColor,
                )
                SimpleText(
                    text = previewDDay.getOnlyDayRemaining(false, yearFormat, dayFormat),
                    fontSize = remainingDetailFontSize,
                    fontColor = textColor,
                )
            }
            SimpleText(
                modifier = Modifier.fillMaxWidth(),
                text = "${previewDDay.getDayRemaining(false, yearFormat, dayFormat)} ${previewDDay.getTimeRemaining()}",
                fontSize = remainingDetailFontSize,
                fontColor = textColor,
                textAlign = TextAlign.End,
            )
        }
    }

    if (showDeleteConfirmation && storedDDay != null) {
        // The warning the XML dialog opened from its delete icon: the icon and the title of `DialogMode.WARNING` with
        // the title and the positive label overridden to Delete, the confirmation message and Cancel on the left.
        EasyDiaryAlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = stringResource(R.string.delete),
            titleIconResId = R.drawable.ic_warning,
            buttons = {
                EasyDiaryDialogButton(
                    text = stringResource(R.string.cancel),
                    onClick = { showDeleteConfirmation = false },
                )
                EasyDiaryDialogButton(
                    text = stringResource(R.string.delete),
                    onClick = {
                        showDeleteConfirmation = false
                        coroutineScope.launch {
                            dDayRepository.deleteDDay(storedDDay)
                            context.makeToast(context.getString(R.string.dday_delete_complete))
                            onChanged()
                        }
                    },
                )
            },
        ) {
            SimpleText(text = stringResource(R.string.dashboard_dday_delete_confirm))
        }
    }
}

/** `dialog_dday.xml` kept the target date 5dp under the name field. */
private const val TARGET_DATE_MARGIN_TOP_DP = 5

/** `dialog_dday.xml` kept the time 10dp after the date. */
private const val TARGET_TIME_MARGIN_START_DP = 10
