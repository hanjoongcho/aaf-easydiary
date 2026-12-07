package me.blog.korn123.easydiary.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import me.blog.korn123.easydiary.helper.AlarmConstants

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    var alarmId: Int = 0,
    var timeInMinutes: Int = 0,
    var days: Int = 0,
    var isEnabled: Boolean = false,
    var vibrate: Boolean = false,
    var soundTitle: String? = null,
    var soundUri: String? = null,
    var label: String? = null,
    var workMode: Int = AlarmConstants.WORK_MODE_DIARY_WRITING,
    var retryCount: Int = 0,

    /**
     * Destination of [AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL], kept as the string of the tree uri the user
     * picked, whose grant is persisted with takePersistableUriPermission. Null on every other work mode.
     */
    var backupFolderUri: String? = null,

    /** Display name of [backupFolderUri] at the time it was picked, so the edit screen can name the folder offline. */
    var backupFolderName: String? = null,

    /**
     * Zip password the scheduled backup is written with, sealed in the `ks1:` envelope of `AlarmBackupPasswordCipher`.
     * Null or empty writes an unencrypted archive.
     *
     * Read by the runs of [AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL], [AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS] and
     * [AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL], and cleared on every other work mode. The sealed value is
     * what lets the row travel off the device - in the `ALARM` section of every database export and in the platform
     * backup - without carrying the password the user typed; a value without the prefix is the plaintext saved before
     * the envelope existed and is still read as it stands.
     */
    var backupPassword: String? = null,

    /** [AlarmConstants.BACKUP_FILE_MODE_OVERWRITE] or [AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED]. */
    @ColumnInfo(defaultValue = "0")
    var backupFileNameMode: Int = AlarmConstants.BACKUP_FILE_MODE_OVERWRITE,

    /**
     * How many of the timestamped archives the folder keeps, [AlarmConstants.BACKUP_RETENTION_UNLIMITED] to keep every
     * one it has collected. Read only with [AlarmConstants.BACKUP_FILE_MODE_TIMESTAMPED] and
     * [AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL], and cleared on no other work mode, so a schedule switched
     * away from a full backup and back keeps the count its user chose. The default of 0 keeps the archives of a
     * schedule saved before the count existed exactly as they were.
     */
    @ColumnInfo(defaultValue = "0")
    var backupRetentionCount: Int = AlarmConstants.BACKUP_RETENTION_UNLIMITED,
)
