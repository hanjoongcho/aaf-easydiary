package me.blog.korn123.easydiary.helper

import android.content.Context
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.disableScheduleWithUnreadableBackupPassword
import me.blog.korn123.easydiary.extensions.exportLegacyRealmFile
import me.blog.korn123.easydiary.extensions.exportRoomData
import me.blog.korn123.easydiary.extensions.openBackupDestinationUnavailableNotification
import me.blog.korn123.easydiary.extensions.openNotification
import me.blog.korn123.easydiary.extensions.scheduleNextAlarm
import me.blog.korn123.easydiary.utils.ExternalBackupFolder
import me.blog.korn123.easydiary.workers.BackupOperations
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain

open class BaseAlarmWorkExecutor(
    val context: Context,
) {
    open fun executeWork(alarm: AlarmDomain) {
        context.run {
            when (alarm.workMode) {
                AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL -> {
                    applicationScope.launch {
                        // A run has no way to ask for a password, so the schedule carries it: a password writes the
                        // archive encrypted, and an empty value keeps the plain zip every earlier schedule produces.
                        // The row holds the sealed value, so it is opened here, right before the writer sees it.
                        when (val resolved = context.resolveScheduledBackupPassword(alarm)) {
                            is ScheduledBackupPassword.Opened -> {
                                try {
                                    exportRoomData(password = resolved.password)
                                } finally {
                                    // Still the notification and the next run, as before: an export that failed must
                                    // not leave the schedule silent.
                                    openNotification(alarm)
                                }
                            }

                            ScheduledBackupPassword.Unavailable -> {
                                // Fail closed: a password this device cannot open means no archive is written at all,
                                // because a plain one would be exactly what the user asked not to have. The schedule
                                // goes off and the notification says so, instead of a run that keeps handing out a
                                // readable archive.
                                context.disableScheduleWithUnreadableBackupPassword(alarm)
                            }
                        }
                    }
                }

                AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> {
                    applicationScope.launch {
                        executeExternalFullBackup(alarm)
                    }
                }

                AlarmConstants.WORK_MODE_DIARY_WRITING -> {
                    openNotification(alarm)
                }
            }
        }
    }

    /**
     * Runs the full backup of #302 into the folder the schedule keeps.
     *
     * The archive is produced by the same worker the manual `[BETA] Backup full data` uses, so both write the same
     * format and either is restored by `[BETA] Recover full data`; this only prepares the working directory the worker
     * packs and names the destination. A folder whose grant is gone, or that no longer exists, is reported through the
     * schedule's own notification instead of failing quietly, and the schedule keeps its next run either way.
     */
    private suspend fun executeExternalFullBackup(alarm: AlarmDomain) {
        val folderUri = alarm.backupFolderUri

        // The password is decided before the folder is looked at: without it there is nothing to write wherever the
        // folder is, and the schedule has to be turned off rather than left to write a plain archive into a folder
        // the user believes holds encrypted ones.
        val resolved =
            when (val password = context.resolveScheduledBackupPassword(alarm)) {
                is ScheduledBackupPassword.Opened -> password
                ScheduledBackupPassword.Unavailable -> {
                    context.disableScheduleWithUnreadableBackupPassword(alarm)
                    return
                }
            }

        if (ExternalBackupFolder.status(context, folderUri) != ExternalBackupFolder.Status.READY) {
            context.openBackupDestinationUnavailableNotification(alarm.alarmId, alarm.label)
            context.scheduleNextAlarm(alarm, false)
            return
        }

        // The same two exports the manual full backup runs before FullBackupWorker packs the working directory. The
        // archive of the database stays plain here: FullBackupWorker encrypts the packed folder with the schedule's
        // password - opened from its stored envelope, exactly as the database backup above does it.
        context.exportLegacyRealmFile()
        context.exportRoomData()
        BackupOperations
            .Builder(
                context = context,
                uriString = folderUri.orEmpty(),
                workMode = WorkerConstants.WORK_MODE_BACKUP,
                password = resolved.password,
                folderUriString = folderUri,
                fileNameMode = alarm.backupFileNameMode,
                retentionCount = alarm.backupRetentionCount,
                alarmId = alarm.alarmId,
                alarmLabel = alarm.label,
            ).build()
            .apply {
                continuation.enqueue()
            }

        context.openNotification(alarm)
    }
}
