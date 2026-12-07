package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.AlarmConstants

data class Alarm(
    val alarmId: Int = 0,
    var timeInMinutes: Int = 0,
    var days: Int = 0,
    var isEnabled: Boolean = false,
    var vibrate: Boolean = false,
    var soundTitle: String? = null,
    var soundUri: String? = null,
    var label: String? = null,
    var workMode: Int = AlarmConstants.WORK_MODE_DIARY_WRITING,
    var retryCount: Int = 0,
    var backupFolderUri: String? = null,
    var backupFolderName: String? = null,

    /**
     * Zip password the scheduled backup is written with, sealed in the `ks1:` envelope of `AlarmBackupPasswordCipher`:
     * the value as stored is never the password the user typed, and the unattended run opens it right before the
     * archive writer sees it. Null or empty writes an unencrypted archive. Read by
     * [AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL], [AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS] and
     * [AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL], and cleared on every other work mode.
     *
     * An envelope this device cannot open never falls back to an unencrypted archive: the run is skipped, the value is
     * cleared, the schedule is turned off and the user is told, because a readable archive where an encrypted one was
     * asked for is worse than no archive at all.
     */
    var backupPassword: String? = null,
    var backupFileNameMode: Int = AlarmConstants.BACKUP_FILE_MODE_OVERWRITE,

    /**
     * How many timestamped archives the folder keeps after a run has written its own,
     * [AlarmConstants.BACKUP_RETENTION_UNLIMITED] to keep every one. Read only with
     * [AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED] and [AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL].
     *
     * It travels with the row in the `ALARM` section of every database export and in the platform backup, so a
     * restored schedule keeps deleting its old archives on the same count. A row saved before the count existed
     * arrives with the default and keeps its archives, which is what it did before.
     */
    var backupRetentionCount: Int = AlarmConstants.BACKUP_RETENTION_UNLIMITED,
)
