package me.blog.korn123.easydiary.fragments

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context.INPUT_METHOD_SERVICE
import android.content.DialogInterface
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.DialogAlarmBinding
import me.blog.korn123.easydiary.databinding.FragmentSettingsScheduleBinding
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.addBit
import me.blog.korn123.easydiary.extensions.alarmRepository
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.applyColorFilter
import me.blog.korn123.easydiary.extensions.attachPasswordVisibilityToggle
import me.blog.korn123.easydiary.extensions.canPostNotifications
import me.blog.korn123.easydiary.extensions.canScheduleExactAlarms
import me.blog.korn123.easydiary.extensions.cancelAlarmClock
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.getFormattedTime
import me.blog.korn123.easydiary.extensions.getSelectedDaysString
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.isFossFlavor
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.moveLastItemToFront
import me.blog.korn123.easydiary.extensions.openAppNotificationSettings
import me.blog.korn123.easydiary.extensions.removeBit
import me.blog.korn123.easydiary.extensions.rescheduleEnabledAlarms
import me.blog.korn123.easydiary.extensions.scheduleNextAlarm
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.toast
import me.blog.korn123.easydiary.extensions.updateAlertDialog
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.helper.AlarmBackupPasswordCipher
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.presentation.alarm.AlarmViewModel
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.AlarmCard
import me.blog.korn123.easydiary.presentation.settings.components.AlarmPermissionWarningCard
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.ExternalBackupFolder
import me.blog.korn123.easydiary.utils.FontUtils
import kotlin.math.pow
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain

@AndroidEntryPoint
class SettingsScheduleFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentSettingsScheduleBinding
    private val alarmViewModel: AlarmViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by activityViewModels()
    private val currentActivity: Activity
        get() = requireActivity()

    /**
     * Receives the folder picked for the schedule that is open in the alarm dialog. The grant of that folder is
     * persisted in [backupFolderPickerLauncher] before this runs, so the dialog only has to show the choice.
     */
    private var backupFolderSelectedCallback: ((folderUri: String, folderName: String?) -> Unit)? = null

    /**
     * Whether Android currently allows the app to schedule exact alarms, read again on every return to this screen.
     *
     * Without it nothing is registered behind a schedule that is on, so the screen says so above the schedules instead
     * of letting a switched-on card look like one that will run.
     */
    private var isExactAlarmPermissionGranted by mutableStateOf(true)

    /**
     * Whether Android currently lets the app post a notification, read again on every return to this screen.
     *
     * A schedule that is on raises its notification when it runs, and the system drops that notification while the
     * permission is off: without this the cards would look like they report their runs when nothing arrives.
     */
    private var isNotificationPermissionGranted by mutableStateOf(true)

    private val backupFolderPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = backupFolderSelectedCallback ?: return@registerForActivityResult
            val folderUri = result.data?.data
            if (result.resultCode != Activity.RESULT_OK || folderUri == null) return@registerForActivityResult
            if (!ExternalBackupFolder.takePersistablePermission(currentActivity, folderUri)) {
                // Without a persistable grant the folder cannot be written by a run that has no UI.
                currentActivity.toast(getString(R.string.schedule_backup_external_folder_not_allowed))
                return@registerForActivityResult
            }
            callback(folderUri.toString(), ExternalBackupFolder.displayName(currentActivity, folderUri.toString()))
        }

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSettingsScheduleBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // The cards scroll under the translucent bottom navigation bar and stop above it at the end, the way the diary
        // reading body does; the scroll view keeps clipToPadding="false" for that.
        binding.root.applyBottomNavigationPadding()
        updateFragmentUI(binding.root)
        isExactAlarmPermissionGranted = currentActivity.canScheduleExactAlarms()
        isNotificationPermissionGranted = currentActivity.canPostNotifications()
        initProperties()

        binding.composeView.setContent {
            AppTheme {
                val configuration = LocalConfiguration.current
                val lineSpacingScaleFactor: Float by settingsViewModel.lineSpacingScaleFactor.collectAsState()
                val alarmList by alarmViewModel.alarmList.collectAsStateWithLifecycle()
                if (alarmList.isEmpty()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = getString(R.string.schedule_empty_message),
                            color = Color(LocalContext.current.config.textColor),
                        )
                    }
                } else {
                    Column {
                        if (!isExactAlarmPermissionGranted && alarmList.any { it.isEnabled }) {
                            AlarmPermissionWarningCard(
                                title = getString(R.string.schedule_exact_alarm_permission_required_title),
                                message = getString(R.string.schedule_exact_alarm_permission_required_message),
                                actionLabel = getString(R.string.settings),
                                modifier = Modifier.fillMaxWidth(),
                                lineSpacingScaleFactor = lineSpacingScaleFactor,
                                onActionClick = { showExactAlarmPermissionDialog() },
                            )
                        }

                        if (!isNotificationPermissionGranted && alarmList.any { it.isEnabled }) {
                            AlarmPermissionWarningCard(
                                title = getString(R.string.schedule_notification_permission_required_title),
                                message = getString(R.string.schedule_notification_permission_required_message),
                                actionLabel = getString(R.string.settings),
                                modifier = Modifier.fillMaxWidth(),
                                lineSpacingScaleFactor = lineSpacingScaleFactor,
                                onActionClick = { currentActivity.openAppNotificationSettings() },
                            )
                        }

                        FlowRow(
                            maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 1 else 2,
                            modifier = Modifier,
                        ) {
                            val settingCardModifier =
                                Modifier
                                    .fillMaxWidth()

                            alarmList.forEach { alarm ->
                                val prefix = if (currentActivity.config.enableDebugOptionVisibleAlarmSequence) "[${alarm.alarmId}] " else ""
                                val alarmTag =
                                    when (alarm.workMode) {
                                        AlarmConstants.WORK_MODE_DIARY_WRITING -> "${prefix}diary-writing"
                                        AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL -> "${prefix}diary-backup-local"
                                        AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> "${prefix}diary-backup-external"
                                        AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> "${prefix}diary-backup-gms"
                                        AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> "${prefix}calendar-schedule-sync"
                                        else -> "${prefix}unclassified"
                                    }

                                var isOn by remember(alarm.alarmId, alarm.isEnabled) { mutableStateOf(alarm.isEnabled) }

                                AlarmCard(
                                    alarmTime = alarm.timeInMinutes,
                                    alarmDays = currentActivity.getSelectedDaysString(alarm.days),
                                    alarmDescription = alarm.label ?: "",
                                    modifier = settingCardModifier,
                                    lineSpacingScaleFactor = lineSpacingScaleFactor,
                                    isOn = isOn,
                                    alarmTag = alarmTag,
                                    checkedChangeCallback = toggle@{
                                        if (isOn) {
                                            isOn = false
                                            alarm.isEnabled = false
                                            currentActivity.cancelAlarmClock(alarm)
                                        } else if (!currentActivity.canScheduleExactAlarms()) {
                                            // Nothing would be registered behind a schedule that is on: Android refuses
                                            // the exact alarm, and the card would promise a run it has no alarm for.
                                            // The switch stays off and the screen that allows exact alarms is offered
                                            // here instead.
                                            showExactAlarmPermissionDialog()
                                            return@toggle
                                        } else {
                                            isOn = true
                                            alarm.isEnabled = true
                                            currentActivity.scheduleNextAlarm(alarm, true)
                                        }
                                        lifecycleScope.launch {
                                            currentActivity.alarmRepository.updateAlarm(alarm)
                                        }
                                    },
                                ) {
                                    openAlarmDialog(alarm.copy(), alarm)
                                }
                            }

                            SettingsBottomSpacer()
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFragmentUI(binding.root)
        // The system screen that allows exact alarms is one press away from this page, so the state is read again on
        // every return: the warning above the schedules goes away with it, and the schedules that could not be
        // registered get the next run they were missing without the app having to be restarted.
        isExactAlarmPermissionGranted = currentActivity.canScheduleExactAlarms()
        // The notification switch is on a system screen the warning card sends the user to, so the card goes away on the
        // return from it without the app being restarted.
        isNotificationPermissionGranted = currentActivity.canPostNotifications()
        if (isExactAlarmPermissionGranted) {
            currentActivity.rescheduleEnabledAlarms()
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private lateinit var temporaryAlarm: AlarmDomain
    private var refreshAlarmsCallback: (() -> Unit)? = null

    /**
     * The numbers of timestamped archives the file handling section offers, in the order its radio buttons show them.
     * [AlarmConstants.BACKUP_RETENTION_UNLIMITED] is the first: keeping every archive is what a schedule did before a
     * count existed, so a schedule that never chose one keeps behaving as before.
     */
    private val retentionCountChoices =
        listOf(AlarmConstants.BACKUP_RETENTION_UNLIMITED, 3, 5, 10)

    /**
     * Explains that Android is not allowing exact alarms and offers the system screen that allows them.
     *
     * The permission is a special access rather than a dialog the app can put up, so the user leaves for the system
     * settings and comes back: [onResume] reads the state again and registers the schedules that were waiting for it.
     */
    private fun showExactAlarmPermissionDialog() {
        if (!isAdded) return
        currentActivity.showAlertDialog(
            message = getString(R.string.schedule_exact_alarm_permission_toggle_message),
            positiveListener = { _, _ -> openExactAlarmPermissionSettings() },
            negativeListener = { _, _ -> },
            dialogMode = DialogMode.WARNING,
            positiveButtonLabel = getString(R.string.settings),
            negativeButtonLabel = getString(android.R.string.cancel),
            paramTitle = getString(R.string.preferences_category_schedule),
        )
    }

    /**
     * Opens the system screen that allows exact alarms, which is where the permission is granted for this app.
     *
     * The screen only exists from Android 12 on, the same version the permission itself belongs to. The intent names this
     * app in its package data, so the screen lands on the app's own entry instead of a list of every app that asks for it.
     */
    private fun openExactAlarmPermissionSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val intent =
            Intent(ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", currentActivity.packageName, null)
            }
        currentActivity.startActivity(intent)
    }

    fun openAlarmDialog(
        targetAlarm: AlarmDomain,
        storedAlarm: AlarmDomain? = null,
        onAlarmChanged: (() -> Unit)? = null,
    ) {
        temporaryAlarm = targetAlarm
        refreshAlarmsCallback = onAlarmChanged

        currentActivity.run activity@{
            if (!currentActivity.canScheduleExactAlarms()) {
                showExactAlarmPermissionDialog()
            } else {
                val dialogAlarmBinding = DialogAlarmBinding.inflate(layoutInflater)
                var alertDialog: AlertDialog? = null
                val builder =
                    AlertDialog.Builder(this).apply {
                        setCancelable(false)
                        setPositiveButton(getString(android.R.string.ok), null)
                        setNegativeButton(getString(android.R.string.cancel)) { _, _ ->
                            // A folder picked in this dialog but never saved is not written by any schedule.
                            targetAlarm.backupFolderUri
                                ?.takeIf { it != storedAlarm?.backupFolderUri }
                                ?.let { ExternalBackupFolder.releasePersistablePermission(currentActivity, it) }
                            alertDialog?.dismiss()
                        }
                    }
                dialogAlarmBinding.run {
                    val dayLetters = resources.getStringArray(R.array.week_day_letters).toMutableList()
                    val dayIndexes = arrayListOf(0, 1, 2, 3, 4, 5, 6)
                    if (config.isSundayFirst) {
                        dayIndexes.moveLastItemToFront()
                    }
                    linearAlarmDaysHolder.removeAllViews()
                    dayIndexes.forEach {
                        val pow = 2.0.pow(it.toDouble()).toInt()
                        val day = layoutInflater.inflate(R.layout.partial_alarm_day, linearAlarmDaysHolder, false) as TextView
                        day.text = dayLetters[it]

                        val isDayChecked = targetAlarm.days and pow != 0
                        day.background = getProperDayDrawable(isDayChecked)

                        day.setTextColor(if (isDayChecked) config.backgroundColor else config.textColor)
                        day.setOnClickListener {
                            val selectDay = targetAlarm.days and pow == 0
                            targetAlarm.days =
                                if (selectDay) {
                                    targetAlarm.days.addBit(pow)
                                } else {
                                    targetAlarm.days.removeBit(pow)
                                }
                            day.background = getProperDayDrawable(selectDay)
                            day.setTextColor(if (selectDay) config.backgroundColor else config.textColor)
                            textAlarmDays.text = getSelectedDaysString(targetAlarm.days)
                        }
                        linearAlarmDaysHolder.addView(day)
                    }
                    textAlarmDays.text = getSelectedDaysString(targetAlarm.days)
                    textAlarmDays.setTextColor(config.textColor)
                    switchAlarm.isChecked = targetAlarm.isEnabled
                    editAlarmDescription.setText(targetAlarm.label)
                    textAlarmTime.text = getFormattedTime(targetAlarm.timeInMinutes * 60, false, true)
                    textAlarmTime.setOnClickListener {
                        TimePickerDialog(
                            this@activity,
                            TimePickerDialog.OnTimeSetListener { _, hourOfDay, minute ->
                                targetAlarm.timeInMinutes = hourOfDay * 60 + minute
                                textAlarmTime.text = getFormattedTime(targetAlarm.timeInMinutes * 60, false, true)
                            },
                            targetAlarm.timeInMinutes / 60,
                            targetAlarm.timeInMinutes % 60,
                            DateFormat.is24HourFormat(this@activity),
                        ).show()
                    }
                    switchAlarm.setOnCheckedChangeListener { _, isChecked ->
                        targetAlarm.isEnabled = isChecked
                    }
                    when (storedAlarm == null) {
                        true -> {
                            imageDeleteAlarm.visibility = View.GONE
                        }

                        false -> {
                            // Tint this dialog's own ImageView, not the shared ic_delete_w drawable: the resource-id
                            // overload changes the drawable other screens show (popup_menu_read, dialog_setting_gallery).
                            imageDeleteAlarm.visibility = View.VISIBLE
                            currentActivity.updateDrawableColorInnerCardView(imageDeleteAlarm)
                            imageDeleteAlarm.setOnClickListener {
                                showAlertDialog(
                                    getString(R.string.schedule_delete_confirm),
                                    DialogInterface.OnClickListener { _, _ ->
                                        lifecycleScope.launch {
                                            cancelAlarmClock(targetAlarm)
                                            alertDialog?.dismiss()
                                            // The folder of a deleted schedule is never written again.
                                            ExternalBackupFolder.releasePersistablePermission(currentActivity, storedAlarm.backupFolderUri)
                                            alarmRepository.deleteAlarmById(storedAlarm.alarmId)
                                            currentActivity.makeToast(getString(R.string.schedule_delete_complete))
                                            onAlarmChanged?.invoke()
                                            refreshAlarmsCallback?.invoke()
                                        }
                                    },
                                    { _, _ -> },
                                    DialogMode.WARNING,
                                )
                            }
                        }
                    }
                    when (targetAlarm.workMode) {
                        AlarmConstants.WORK_MODE_DIARY_WRITING -> radioDiaryWriting.isChecked = true
                        AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL -> radioDiaryBackupLocal.isChecked = true
                        AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> radioDiaryFullBackupExternal.isChecked = true
                        AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> radioDiaryBackupGms.isChecked = true
                        AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> radioCalendarScheduleSync.isChecked = true
                    }

                    /** Shows the folder the schedule writes into, or that none has been picked yet. */
                    fun showBackupFolder() {
                        // A schedule restored from a backup carries the uri only, so the name is read back from it here.
                        val folderName =
                            targetAlarm.backupFolderName?.takeIf { it.isNotBlank() }
                                ?: ExternalBackupFolder.displayName(currentActivity, targetAlarm.backupFolderUri)
                        targetAlarm.backupFolderName = folderName
                        textAlarmBackupFolder.text =
                            folderName ?: getString(R.string.schedule_backup_external_folder_none)
                    }

                    /**
                     * A password is read by every backup type, while the folder, the file handling and the number of
                     * archives to keep only mean something to the full backup into a folder. A fixed file name replaces
                     * itself on every run, so there is nothing to count and the retention row follows the timestamped
                     * name only.
                     */
                    fun updateBackupOptionsVisibility() {
                        val isExternalFullBackup = targetAlarm.workMode == AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL
                        val isTimestampedExternalFullBackup =
                            isExternalFullBackup && targetAlarm.backupFileNameMode == AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED
                        val isPasswordBackup =
                            isExternalFullBackup ||
                                targetAlarm.workMode == AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL ||
                                targetAlarm.workMode == AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS
                        linearBackupPasswordOptions.visibility = if (isPasswordBackup) View.VISIBLE else View.GONE
                        linearBackupExternalFolderOptions.visibility = if (isExternalFullBackup) View.VISIBLE else View.GONE
                        linearBackupExternalFileModeOptions.visibility = if (isExternalFullBackup) View.VISIBLE else View.GONE
                        linearBackupExternalRetentionOptions.visibility = if (isTimestampedExternalFullBackup) View.VISIBLE else View.GONE
                        viewBackupOptionsDivider.visibility = if (isPasswordBackup) View.VISIBLE else View.GONE
                    }

                    when (targetAlarm.backupFileNameMode) {
                        AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED -> radioBackupFileTimestamped.isChecked = true
                        else -> radioBackupFileOverwrite.isChecked = true
                    }
                    radioGroupBackupFileMode.setOnCheckedChangeListener { _, checkedId ->
                        targetAlarm.backupFileNameMode =
                            when (checkedId) {
                                R.id.radio_backup_file_timestamped -> AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED
                                else -> AlarmConstants.BACKUP_FILE_MODE_OVERWRITE
                            }
                        updateBackupOptionsVisibility()
                    }
                    // A count this build does not offer (a row from a later version) falls back to keeping every
                    // archive, rather than pruning by a number the screen cannot show.
                    if (targetAlarm.backupRetentionCount !in retentionCountChoices) {
                        targetAlarm.backupRetentionCount = AlarmConstants.BACKUP_RETENTION_UNLIMITED
                    }
                    radioBackupRetention3.text = getString(R.string.schedule_backup_external_retention_count, 3)
                    radioBackupRetention5.text = getString(R.string.schedule_backup_external_retention_count, 5)
                    radioBackupRetention10.text = getString(R.string.schedule_backup_external_retention_count, 10)
                    when (targetAlarm.backupRetentionCount) {
                        3 -> radioBackupRetention3.isChecked = true
                        5 -> radioBackupRetention5.isChecked = true
                        10 -> radioBackupRetention10.isChecked = true
                        else -> radioBackupRetentionUnlimited.isChecked = true
                    }
                    radioGroupBackupRetention.setOnCheckedChangeListener { _, checkedId ->
                        targetAlarm.backupRetentionCount =
                            when (checkedId) {
                                R.id.radio_backup_retention_3 -> 3
                                R.id.radio_backup_retention_5 -> 5
                                R.id.radio_backup_retention_10 -> 10
                                else -> AlarmConstants.BACKUP_RETENTION_UNLIMITED
                            }
                    }
                    // The row keeps the sealed value of the password, not the password itself, so the field is filled
                    // with the opened value to stay what the user typed. A schedule restored from another device,
                    // or one whose Keystore key is gone, shows an empty field instead of the envelope, and saving it
                    // then stores whatever is typed next - as if the password had been cleared.
                    editAlarmBackupPassword.setText(AlarmBackupPasswordCipher().decrypt(targetAlarm.backupPassword).orEmpty())
                    showBackupFolder()
                    textAlarmBackupFolder.setOnClickListener {
                        backupFolderSelectedCallback = { folderUri, folderName ->
                            targetAlarm.backupFolderUri = folderUri
                            targetAlarm.backupFolderName = folderName
                            showBackupFolder()
                        }
                        backupFolderPickerLauncher.launch(
                            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                                addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
                            },
                        )
                    }
                    updateBackupOptionsVisibility()

                    radioGroupWorkMode.setOnCheckedChangeListener { _, i ->
                        when (i) {
                            R.id.radio_diary_writing -> targetAlarm.workMode = AlarmConstants.WORK_MODE_DIARY_WRITING
                            R.id.radio_diary_backup_local -> targetAlarm.workMode = AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL
                            R.id.radio_diary_full_backup_external -> targetAlarm.workMode = AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL
                            R.id.radio_diary_backup_gms -> targetAlarm.workMode = AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS
                            R.id.radio_calendar_schedule_sync -> targetAlarm.workMode = AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC
                        }
                        updateBackupOptionsVisibility()
                    }

                    root.setBackgroundColor(config.backgroundColor)
                    this@activity.initTextSize(root)
                    updateTextColors(root)
                    updateAppViews(root)
                    FontUtils.setFontsTypeface(this@activity, null, root)
                    editAlarmBackupPassword.attachPasswordVisibilityToggle(
                        buttonAlarmBackupPasswordVisibility,
                        config.textColor,
                    )

                    // This build has no Google integration, so the two types that reach Google are not offered here.
                    // A schedule of one of them can still arrive from a database export or the platform backup of the
                    // Google Play build: the dialog then shows a type this build can run instead, so pressing OK does
                    // not save a schedule whose runs have nothing to do here.
                    if (isFossFlavor()) {
                        radioDiaryBackupGms.visibility = View.GONE
                        radioCalendarScheduleSync.visibility = View.GONE
                        if (targetAlarm.workMode == AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS ||
                            targetAlarm.workMode == AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC
                        ) {
                            targetAlarm.workMode = AlarmConstants.WORK_MODE_DIARY_WRITING
                            radioDiaryWriting.isChecked = true
                        }
                    }
                }

                alertDialog =
                    builder.create().apply {
                        updateAlertDialog(this, null, dialogAlarmBinding.root, getString(R.string.preferences_category_schedule))
                        getButton(AlertDialog.BUTTON_POSITIVE).run {
                            setOnClickListener {
                                when {
                                    dialogAlarmBinding.textAlarmDays.text.isEmpty() -> {
                                        currentActivity.makeToast(getString(R.string.schedule_select_days_required))
                                    }

                                    dialogAlarmBinding.editAlarmDescription.text?.isEmpty() ?: true -> {
                                        dialogAlarmBinding.editAlarmDescription.run {
                                            requestFocus()
                                            currentActivity.makeToast(getString(R.string.schedule_description_required))
                                            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
                                        }
                                    }

                                    // A full backup needs a folder to write into, and only the user can pick it.
                                    targetAlarm.workMode == AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL &&
                                        targetAlarm.backupFolderUri.isNullOrBlank() -> {
                                        toast(getString(R.string.schedule_backup_external_folder_required))
                                    }

                                    else -> {
                                        // update alarm schedule. A schedule that is on announces the time remaining to
                                        // its next run from scheduleNextAlarm; when that notice is not shown (the schedule
                                        // is saved off, or the alarm could not be registered such as without the exact
                                        // alarm permission) the save completion toast below covers it instead.
                                        var remainingTimeShown = false
                                        if (targetAlarm.isEnabled) {
                                            remainingTimeShown = scheduleNextAlarm(targetAlarm, true)
                                        } else {
                                            cancelAlarmClock(targetAlarm)
                                        }

                                        // save alarm
                                        lifecycleScope.launch {
                                            targetAlarm.label = dialogAlarmBinding.editAlarmDescription.text.toString()
                                            applyBackupOptions(targetAlarm, dialogAlarmBinding.editAlarmBackupPassword.text?.toString())
                                            // The folder of the previous choice is of no use to this schedule anymore.
                                            storedAlarm?.backupFolderUri
                                                ?.takeIf { it != targetAlarm.backupFolderUri }
                                                ?.let { ExternalBackupFolder.releasePersistablePermission(currentActivity, it) }
                                            alarmRepository.updateAlarm(targetAlarm)
                                            if (!remainingTimeShown) {
                                                currentActivity.makeToast(getString(R.string.schedule_save_complete))
                                            }
                                            alertDialog?.dismiss()
                                            onAlarmChanged?.invoke()
                                            refreshAlarmsCallback?.invoke()
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
        }
    }

    /**
     * Keeps the settings of a backup on the schedule that runs one, and clears them on every other type: a schedule
     * switched to diary writing or the calendar sync must not carry a folder and a password its runs never read. The
     * folder and the file handling belong to the full backup into a folder, while the password is read by every backup
     * type, so the app-internal database backup and the Drive backup keep it.
     *
     * The password is stored sealed ([AlarmBackupPasswordCipher]): the row travels off the device in every database
     * export and in the platform backup, and only the device that sealed it can open it again. An empty field still
     * means "plain archive", which is why the value is encrypted only once the field has decided it holds one. The
     * sealing talks to the Keystore, so it happens off the main thread.
     */
    private suspend fun applyBackupOptions(
        alarm: AlarmDomain,
        passwordInput: String?,
    ) = withContext(Dispatchers.IO) {
        val cipher = AlarmBackupPasswordCipher()
        when (alarm.workMode) {
            AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> {
                // An empty field writes a plain zip, the same way the manual full backup treats an empty password.
                alarm.backupPassword = cipher.encrypt(passwordInput?.takeIf { it.isNotEmpty() })
            }

            AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL,
            AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> {
                // The run that reads this value has no UI, so an empty field has to mean the plain archive explicitly.
                alarm.backupPassword = cipher.encrypt(passwordInput?.trim()?.takeIf { it.isNotEmpty() })
                alarm.backupFolderUri = null
                alarm.backupFolderName = null
            }

            else -> {
                alarm.backupFolderUri = null
                alarm.backupFolderName = null
                alarm.backupPassword = null
            }
        }
    }

    private fun getProperDayDrawable(selected: Boolean): Drawable {
        val drawableId = if (selected) R.drawable.bg_circle_filled else R.drawable.bg_circle_stroke
        val drawable = ContextCompat.getDrawable(currentActivity, drawableId)
        drawable?.applyColorFilter(currentActivity.config.textColor)
        return requireNotNull(drawable)
    }

    private fun initProperties() {
        currentActivity.config.use24HourFormat = false
    }
}
