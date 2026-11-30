package me.blog.korn123.easydiary.helper

import GoogleAuthManager
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.disableScheduleWithUnreadableBackupPassword
import me.blog.korn123.easydiary.extensions.isScreenOn
import me.blog.korn123.easydiary.extensions.openNotification
import me.blog.korn123.easydiary.extensions.reExecuteGmsBackup
import me.blog.korn123.easydiary.extensions.scheduleNextAlarm
import me.blog.korn123.easydiary.services.FullBackupService
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain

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
                    authManager.getLastSignedInAccount()?.let { account ->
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
                }

                AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> {
                    authManager.getCalendarCredential()?.let {
                        val calendarService =
                            authManager.getCalendarService(
                                context,
                                it,
                            )
                        applicationScope.launch {
                            val result = calendarService.calendarList().list().execute()
                            result.items.forEach { calendar ->
                                authManager.fetchData(context, calendarService, calendar.id, null)
                            }
                        }
                        openNotification(alarm)
                    }
                }

                else -> {}
            }
        }
    }
}
