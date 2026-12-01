package me.blog.korn123.easydiary.helper

import GoogleAuthManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.disableScheduleWithUnreadableBackupPassword
import me.blog.korn123.easydiary.extensions.isScreenOn
import me.blog.korn123.easydiary.extensions.openNotification
import me.blog.korn123.easydiary.extensions.openScheduleSignInRequiredNotification
import me.blog.korn123.easydiary.extensions.reExecuteGmsBackup
import me.blog.korn123.easydiary.extensions.scheduleNextAlarm
import me.blog.korn123.easydiary.services.FullBackupService

class AlarmWorkExecutor(
    context: Context,
) : BaseAlarmWorkExecutor(context) {
    private val authManager by lazy { GoogleAuthManager(context) }

    override fun executeWork(alarm: AlarmDomain) {
        super.executeWork(alarm)

        context.run {
            when (alarm.workMode) {
                AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> {
                    // The database archive this schedule uploads is written with the password it keeps, and a value
                    // this device cannot open has to stop the run before the upload starts - the photos of this run
                    // would otherwise be synced for a schedule that is about to be turned off. The service checks the
                    // same value again before it writes the archive.
                    when (context.resolveScheduledBackupPassword(alarm)) {
                        is ScheduledBackupPassword.Opened -> {}

                        ScheduledBackupPassword.Unavailable -> {
                            applicationScope.launch { context.disableScheduleWithUnreadableBackupPassword(alarm) }
                            return
                        }
                    }

                    scheduleNextAlarm(alarm, isScreenOn())
                    val account = authManager.getLastSignedInAccount()
                    if (account == null) {
                        // Without an account there is nothing to upload. This used to end here without a word, so the
                        // schedule looked like it was working while every run wrote nothing; the next run is already
                        // booked, and this says why this one left no archive in Drive.
                        context.openScheduleSignInRequiredNotification(
                            notificationId = alarm.alarmId,
                            scheduleLabel = alarm.label,
                            titleResId = R.string.schedule_gms_backup_sign_in_required_title,
                            messageResId = R.string.schedule_gms_backup_sign_in_required_message,
                        )
                        return
                    }

                    val alarmId = alarm.alarmId
                    applicationScope.launch {
                        runCatching {
                            DriveServiceHelper(context, account).initDriveWorkingDirectory(
                                GDriveConstants.AAF_EASY_DIARY_PHOTO_FOLDER_NAME,
                            )
                        }.onSuccess { photoFolderId ->
                            Intent(context, FullBackupService::class.java).apply {
                                putExtra(
                                    GDriveConstants.WORKING_FOLDER_ID,
                                    photoFolderId,
                                )
                                putExtra(SettingConstants.ALARM_ID, alarmId)
                                ContextCompat.startForegroundService(context, this)
                            }
                        }.onFailure {
                            reExecuteGmsBackup(
                                alarm,
                                "The photo folder ID not valid.",
                                AlarmWorkExecutor::class.java.name,
                            )
                        }
                    }
                }

                AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> {
                    // The credential is built from the stored e-mail alone, so a signed-out account still yields one;
                    // the sign-in state is checked beside it. A run without either had nothing to sync and ended
                    // inside the `let`, which took the next run with it: the schedule was never called again after a
                    // single missing sign-in. It books its next run first, then says what has to happen for that run
                    // to sync.
                    val credential = authManager.getCalendarCredential()
                    if (credential == null || !authManager.isLoggedInLocal()) {
                        scheduleNextAlarm(alarm, isScreenOn())
                        context.openScheduleSignInRequiredNotification(
                            notificationId = alarm.alarmId,
                            scheduleLabel = alarm.label,
                            titleResId = R.string.schedule_calendar_sync_sign_in_required_title,
                            messageResId = R.string.schedule_calendar_sync_sign_in_required_message,
                        )
                        return
                    }

                    val calendarService =
                        authManager.getCalendarService(
                            context,
                            credential,
                        )
                    applicationScope.launch {
                        val result = calendarService.calendarList().list().execute()
                        result.items.forEach { calendar ->
                            authManager.fetchData(context, calendarService, calendar.id, null)
                        }
                    }
                    // Still the result notification and the next run, as before: a sync that failed inside the
                    // coroutine above must not leave the schedule silent either.
                    openNotification(alarm)
                }

                else -> {}
            }
        }
    }
}
