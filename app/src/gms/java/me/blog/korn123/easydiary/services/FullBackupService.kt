package me.blog.korn123.easydiary.services

import GoogleAuthManager
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.text.HtmlCompat
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryMainActivity
import me.blog.korn123.easydiary.enums.ActionLogKey
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.actionLogRepository
import me.blog.korn123.easydiary.extensions.alarmRepository
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.createBackupContentText
import me.blog.korn123.easydiary.extensions.deleteTemporaryRoomFile
import me.blog.korn123.easydiary.extensions.disableScheduleWithUnreadableBackupPassword
import me.blog.korn123.easydiary.extensions.exportRoomData
import me.blog.korn123.easydiary.extensions.pendingIntentFlag
import me.blog.korn123.easydiary.extensions.reExecuteGmsBackup
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DriveServiceHelper
import me.blog.korn123.easydiary.helper.GDriveConstants
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_DESCRIPTION
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_FOREGROUND_FULL_BACKUP_GMS_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_INFO
import me.blog.korn123.easydiary.helper.NotificationConstants
import me.blog.korn123.easydiary.helper.RoomConstants
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.helper.ScheduledBackupPassword
import me.blog.korn123.easydiary.helper.resolveScheduledBackupPassword
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.Collections
import me.blog.korn123.easydiary.domain.model.ActionLog as ActionLogDomain
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain

class FullBackupService : Service() {
    private lateinit var mPhotoPath: String
    private lateinit var mWorkingFolderId: String
    private lateinit var mNotificationBuilder: NotificationCompat.Builder
    private lateinit var mNotificationManager: NotificationManager
    private lateinit var mDriveServiceHelper: DriveServiceHelper
    private var mInProcessJob = true
    private var workStatusList = arrayListOf<WorkStatus>()
    private val authManager by lazy { GoogleAuthManager(this) }

    data class WorkStatus(
        var localDeviceFileCount: Int = 0,
        var duplicateFileCount: Int = 0,
        var successCount: Int = 0,
        var failCount: Int = 0,
        var targetFilenamesCursor: Int = 0,
        var remoteDriveFileNames: ArrayList<String> = arrayListOf(),
        var targetFilenames: ArrayList<String> = arrayListOf(),
        var isDone: Boolean = false,
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "onCreate",
                    key = ActionLogKey.INFO,
                    value = "start",
                ),
            )
        }

        val credential: GoogleAccountCredential =
            GoogleAccountCredential.usingOAuth2(this, Collections.singleton(DriveScopes.DRIVE_FILE))
        credential.selectedAccount = authManager.getLastSignedInAccount()
        val googleDriveService: com.google.api.services.drive.Drive =
            com.google.api.services.drive.Drive
                .Builder(
                    NetHttpTransport(),
                    GsonFactory(),
                    credential,
                ).setApplicationName(getString(R.string.app_name))
                .build()
        mDriveServiceHelper = DriveServiceHelper(applicationContext, googleDriveService)
        mNotificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        mNotificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
        mPhotoPath = "${EasyDiaryUtils.getApplicationDataDirectory(this)}$DIARY_PHOTO_DIRECTORY"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Create the NotificationChannel
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val mChannel =
                NotificationChannel(
                    "${NOTIFICATION_CHANNEL_ID}_alarm",
                    getString(R.string.notification_channel_name_alarm),
                    importance,
                )
            mChannel.description = NOTIFICATION_CHANNEL_DESCRIPTION
            // Register the channel with the system; you can't change the importance
            // or other notification behaviors after this
            val notificationManager =
                getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(mChannel)
        }
        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "onCreate",
                    key = ActionLogKey.INFO,
                    value = "end",
                ),
            )
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "onStartCommand",
                    key = ActionLogKey.INFO,
                    value = "start",
                ),
            )
        }
        mWorkingFolderId = intent?.getStringExtra(GDriveConstants.WORKING_FOLDER_ID) ?: String.EMPTY

        // test alarm sequence is 5
        val alarmId = intent?.getIntExtra(SettingConstants.ALARM_ID, 5) ?: 5
        applicationScope.launch {
            applicationContext.alarmRepository.getAlarmById(alarmId)?.let {
                val workStatus = WorkStatus()
                workStatusList.add(workStatus)
                backupPhoto(it, workStatus)
            }
        }

        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "onStartCommand",
                    key = ActionLogKey.INFO,
                    value = "end",
                ),
            )
        }

        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        super.onDestroy()
        mInProcessJob = false
    }

    @SuppressLint("RestrictedApi")
    private fun backupPhoto(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "backupPhoto",
                    key = ActionLogKey.INFO,
                    value = "start",
                ),
            )
        }
        mNotificationBuilder.mActions.clear()
        mNotificationBuilder
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .setStyle(NotificationCompat.InboxStyle())
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_googledrive_upload))
            .setOnlyAlertOnce(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_FOREGROUND_FULL_BACKUP_GMS_ID] ${
                        getString(
                            R.string.task_progress_message,
                        )
                    }"
                } else {
                    getString(R.string.task_progress_message)
                },
            )
//                .setContentText(getString(R.string.task_progress_message))
            .setProgress(0, 0, true)
            .addAction(
                R.drawable.ic_easydiary,
                getString(R.string.cancel),
                PendingIntent.getService(
                    this,
                    alarm.alarmId,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_FULL_BACKUP_GMS_CANCEL
                    },
                    pendingIntentFlag(),
                ),
            )
        startForeground(NOTIFICATION_FOREGROUND_FULL_BACKUP_GMS_ID, mNotificationBuilder.build())

        applicationScope.launch { determineRemoteDrivePhotos(null, alarm, workStatus) }

        applicationScope.launch {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "backupPhoto",
                    key = ActionLogKey.INFO,
                    value = "end",
                ),
            )
        }
    }

    private suspend fun determineRemoteDrivePhotos(
        nextPageToken: String?,
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        actionLogRepository.insertActionLog(
            ActionLogDomain(
                className = this::class.java.name,
                signature = "determineRemoteDrivePhotos",
                key = ActionLogKey.INFO,
                value = "start",
            ),
        )

        runCatching {
            mDriveServiceHelper
                .queryFiles(
                    "mimeType = '${GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_PHOTO}' and trashed = false",
                    1000,
                    nextPageToken,
                )
        }.onSuccess { photoFileList ->
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "determineRemoteDrivePhotos",
                    key = ActionLogKey.INFO,
                    value = "progress-1",
                ),
            )
            photoFileList.files.map { photoFile ->
                workStatus.remoteDriveFileNames.add(photoFile.name)
            }
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "determineRemoteDrivePhotos",
                    key = ActionLogKey.INFO,
                    value = "progress-2",
                ),
            )
            when (photoFileList.nextPageToken == null) {
                true -> {
                    actionLogRepository.insertActionLog(
                        ActionLogDomain(
                            className = this::class.java.name,
                            signature = "determineRemoteDrivePhotos",
                            key = ActionLogKey.INFO,
                            value = "progress-3",
                        ),
                    )
                    val localPhotos = File(mPhotoPath).listFiles()
                    localPhotos?.map { photo ->
                        if (!workStatus.remoteDriveFileNames.contains(photo.name)) {
                            workStatus.targetFilenames.add(photo.name)
                        }
                    }
                    workStatus.localDeviceFileCount = localPhotos?.size ?: 0
                    workStatus.duplicateFileCount =
                        workStatus.localDeviceFileCount - workStatus.targetFilenames.size
                    if (workStatus.targetFilenames.isEmpty()) {
                        updateNotification(alarm, workStatus)
                    } else {
                        uploadDiaryPhoto(alarm, workStatus)
                    }
                }

                false -> {
                    actionLogRepository.insertActionLog(
                        ActionLogDomain(
                            className = this::class.java.name,
                            signature = "determineRemoteDrivePhotos",
                            key = ActionLogKey.INFO,
                            value = "progress-4",
                        ),
                    )
                    determineRemoteDrivePhotos(photoFileList.nextPageToken, alarm, workStatus)
                }
            }
        }.onFailure { exception ->
            reExecuteGmsBackup(
                alarm,
                "${exception.message ?: String.EMPTY} (determineRemoteDrivePhotos)",
                FullBackupService::class.java.name,
            )
            stopSelf()
        }

        actionLogRepository.insertActionLog(
            ActionLogDomain(
                className = this::class.java.name,
                signature = "determineRemoteDrivePhotos",
                key = ActionLogKey.INFO,
                value = "end",
            ),
        )
    }

    private fun uploadDiaryPhoto(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        val fileName = workStatus.targetFilenames[workStatus.targetFilenamesCursor]
        applicationScope.launch {
            runCatching {
                mDriveServiceHelper
                    .createFile(
                        mWorkingFolderId,
                        mPhotoPath + fileName,
                        fileName,
                        GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_PHOTO,
                    )
            }.onSuccess {
                workStatus.targetFilenamesCursor++
                workStatus.successCount++
                updateNotification(alarm, workStatus)
            }.onFailure { exception ->
                workStatus.targetFilenamesCursor++
                workStatus.failCount++
                updateNotification(alarm, workStatus)
                reExecuteGmsBackup(
                    alarm,
                    "${exception.message ?: String.EMPTY} (uploadDiaryPhoto)",
                    FullBackupService::class.java.name,
                )
                stopSelf()
            }
        }
    }

    private fun updateNotification(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        if (mInProcessJob) {
            if (workStatus.targetFilenames.isEmpty()) {
                applicationScope.launch { backupDiaryRoom(alarm, workStatus) }
            } else {
                val stringBuilder =
                    createBackupContentText(
                        workStatus.localDeviceFileCount,
                        workStatus.duplicateFileCount,
                        workStatus.successCount,
                        workStatus.failCount,
                    )
                mNotificationBuilder
                    .setStyle(
                        NotificationCompat
                            .BigTextStyle()
                            .bigText(
                                HtmlCompat.fromHtml(
                                    stringBuilder.toString(),
                                    HtmlCompat.FROM_HTML_MODE_LEGACY,
                                ),
                            ).setSummaryText(alarm.label),
                    ).setContentTitle(
                        if (config.enableDebugOptionVisibleAlarmSequence) {
                            "[${alarm.alarmId}] ${
                                getString(
                                    R.string.notification_msg_upload_progress,
                                )
                            } ${workStatus.successCount + workStatus.failCount}/${workStatus.targetFilenames.size}"
                        } else {
                            "${
                                getString(
                                    R.string.notification_msg_upload_progress,
                                )
                            } ${workStatus.successCount + workStatus.failCount}/${workStatus.targetFilenames.size}"
                        },
                    ).setProgress(
                        workStatus.targetFilenames.size,
                        workStatus.successCount + workStatus.failCount,
                        false,
                    )
                mNotificationManager.notify(alarm.alarmId, mNotificationBuilder.build())

                if (workStatus.successCount + workStatus.failCount < workStatus.targetFilenames.size) {
                    if (mInProcessJob) uploadDiaryPhoto(alarm, workStatus)
                } else {
                    config.photoBackupGoogle = System.currentTimeMillis()
                    applicationScope.launch { backupDiaryRoom(alarm, workStatus) }
                }
            }
        }
    }

    private suspend fun backupDiaryRoom(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        // A scheduled run has no way to ask for a password, so the schedule carries it: a password writes the archive
        // encrypted, and an empty value keeps the plain zip every earlier schedule uploads. The row holds the sealed
        // value, so it is opened here, right before the writer sees it.
        val resolved = applicationContext.resolveScheduledBackupPassword(alarm)
        if (resolved is ScheduledBackupPassword.Unavailable) {
            // Fail closed: this device cannot open the password, so no archive is written or uploaded - a plain one
            // would be exactly what the user asked not to have in their Drive. The photos this run synced stay, and
            // the schedule is turned off with a notification that explains it.
            applicationContext.disableScheduleWithUnreadableBackupPassword(alarm)
            stopSelf()
            return
        }
        val roomPath = applicationContext.exportRoomData(password = (resolved as ScheduledBackupPassword.Opened).password)
        authManager.getLastSignedInAccount()?.let { account ->
            val dbFileName =
                RoomConstants.DIARY_DB_NAME + "_" + DateUtils.getCurrentDateTime("yyyyMMdd_HHmmss") + ".zip"
            val driveServiceHelper = DriveServiceHelper(applicationContext, account)
            runCatching {
                val realmFolderId =
                    driveServiceHelper.initDriveWorkingDirectory(GDriveConstants.AAF_EASY_DIARY_REALM_FOLDER_NAME)
                driveServiceHelper
                    .createFile(
                        realmFolderId,
                        roomPath,
                        dbFileName,
                        EasyDiaryUtils.easyDiaryRoomMimeType,
                    )
            }.onSuccess {
                config.diaryBackupGoogle = System.currentTimeMillis()
                launchCompleteNotification(alarm, dbFileName, workStatus)
            }.onFailure { exception ->
                reExecuteGmsBackup(
                    alarm,
                    "${exception.message ?: String.EMPTY} (backupDiaryRealm)",
                    FullBackupService::class.java.name,
                )
                stopSelf()
            }
        }

        applicationContext.deleteTemporaryRoomFile(roomPath)
    }

    private fun launchCompleteNotification(
        alarm: AlarmDomain,
        savedFileName: String,
        workStatus: WorkStatus,
    ) {
        if (mInProcessJob) {
//            stopForeground(true)

            val stringBuilder =
                createBackupContentText(
                    workStatus.localDeviceFileCount,
                    workStatus.duplicateFileCount,
                    workStatus.successCount,
                    workStatus.failCount,
                ).insert(0, getString(R.string.schedule_backup_gms_complete, "<br>"))
                    .append("<b>\uD83D\uDCC1 Database</b><br>")
                    .append("* Saved file name: $savedFileName")

            val resultNotificationBuilder =
                NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            resultNotificationBuilder
                .setDefaults(Notification.DEFAULT_ALL)
                .setWhen(System.currentTimeMillis())
                .setSmallIcon(R.drawable.ic_easydiary)
                .setLargeIcon(
                    BitmapFactory.decodeResource(
                        resources,
                        R.drawable.ic_googledrive_upload,
                    ),
                ).setOngoing(false)
                .setAutoCancel(true)
                .setContentTitle(if (config.enableDebugOptionVisibleAlarmSequence) "[$NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID] ${alarm.label}" else alarm.label)
//                .setContentText(getString(R.string.schedule_backup_gms_complete))
                .setStyle(
                    NotificationCompat
                        .BigTextStyle()
                        .bigText(
                            HtmlCompat.fromHtml(
                                stringBuilder.toString(),
                                HtmlCompat.FROM_HTML_MODE_LEGACY,
                            ),
                        ),
                ).setContentIntent(
                    PendingIntent.getActivity(
                        this,
                        alarm.alarmId,
                        Intent(this, DiaryMainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            putExtra(NOTIFICATION_INFO, this@FullBackupService::class.java.name)
                        },
                        pendingIntentFlag(),
                    ),
                ).addAction(
                    R.drawable.ic_easydiary,
                    getString(R.string.dismiss),
                    PendingIntent.getService(
                        this,
                        alarm.alarmId,
                        Intent(this, NotificationService::class.java).apply {
                            action = NotificationConstants.ACTION_FULL_BACKUP_GMS_DISMISS
                            putExtra(SettingConstants.ALARM_ID, alarm.alarmId)
                        },
                        pendingIntentFlag(),
                    ),
                )
            mNotificationManager.notify(alarm.alarmId, resultNotificationBuilder.build())
            workStatus.isDone = true
            if (workStatusList.filter { item -> item.isDone }.size == workStatusList.size) stopSelf()
        }
    }
}
