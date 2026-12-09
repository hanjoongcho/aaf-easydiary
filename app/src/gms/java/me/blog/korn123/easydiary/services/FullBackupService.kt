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
import me.blog.korn123.easydiary.helper.NOTIFICATION_SECTION_ATTACHED_PHOTOS
import me.blog.korn123.easydiary.helper.NOTIFICATION_SECTION_CUSTOM_SYMBOLS
import me.blog.korn123.easydiary.helper.NotificationConstants
import me.blog.korn123.easydiary.helper.RoomConstants
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.helper.ScheduledBackupPassword
import me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY
import me.blog.korn123.easydiary.helper.resolveScheduledBackupPassword
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.Collections
import me.blog.korn123.easydiary.domain.model.ActionLog as ActionLogDomain
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain

class FullBackupService : Service() {
    private lateinit var mPhotoPath: String
    private lateinit var mCustomSymbolPath: String
    private lateinit var mWorkingFolderId: String
    private lateinit var mNotificationBuilder: NotificationCompat.Builder
    private lateinit var mNotificationManager: NotificationManager
    private lateinit var mDriveServiceHelper: DriveServiceHelper
    private var mInProcessJob = true
    private var mCustomSymbolFolderId: String = String.EMPTY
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
        // The custom symbol section of the run (issue #357): its own counts, its own targets and its own Drive folder.
        var customSymbolLocalFileCount: Int = 0,
        var customSymbolDuplicateFileCount: Int = 0,
        var customSymbolSuccessCount: Int = 0,
        var customSymbolFailCount: Int = 0,
        var customSymbolTargetFilenamesCursor: Int = 0,
        var remoteCustomSymbolIds: HashMap<String, String> = hashMapOf(),
        var remoteCustomSymbolChecksums: HashMap<String, String> = hashMapOf(),
        var customSymbolTargetFilenames: ArrayList<String> = arrayListOf(),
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
        mCustomSymbolPath = "${EasyDiaryUtils.getApplicationDataDirectory(this)}$USER_CUSTOM_SYMBOL_DIRECTORY"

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
                    // Both file sections are counted before anything is uploaded, so the progress bar and its `n/N` title
                    // run over the targets of the photos and of the symbols together (issue #357).
                    determineRemoteDriveCustomSymbols(null, alarm, workStatus)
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

    /**
     * Reads the custom symbol folder of Drive and works out which local pictures the run has to copy (issue #357).
     *
     * A device without a custom symbol has nothing to sync, so the folder is neither read nor created for it, and the
     * run goes on to the archive with the photo section alone.
     */
    private suspend fun determineRemoteDriveCustomSymbols(
        nextPageToken: String?,
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        if (nextPageToken == null && File(mCustomSymbolPath).listFiles().orEmpty().isEmpty()) {
            workStatus.customSymbolLocalFileCount = 0
            updateNotification(alarm, workStatus)
            return
        }

        runCatching {
            if (mCustomSymbolFolderId.isEmpty()) {
                mCustomSymbolFolderId =
                    mDriveServiceHelper
                        .initDriveWorkingDirectory(GDriveConstants.AAF_EASY_DIARY_CUSTOM_SYMBOL_FOLDER_NAME)
            }
            mDriveServiceHelper
                .queryFiles(
                    "'$mCustomSymbolFolderId' in parents and trashed = false",
                    1000,
                    nextPageToken,
                )
        }.onSuccess { symbolFileList ->
            symbolFileList.files.map { symbolFile ->
                workStatus.remoteCustomSymbolIds[symbolFile.name] = symbolFile.id
                symbolFile.md5Checksum?.let { checksum ->
                    workStatus.remoteCustomSymbolChecksums[symbolFile.name] = checksum
                }
            }

            when (symbolFileList.nextPageToken == null) {
                true -> {
                    val localSymbols = File(mCustomSymbolPath).listFiles().orEmpty()
                    localSymbols.map { symbol ->
                        if (isUploadTarget(symbol, workStatus)) {
                            workStatus.customSymbolTargetFilenames.add(symbol.name)
                        }
                    }
                    workStatus.customSymbolLocalFileCount = localSymbols.size
                    workStatus.customSymbolDuplicateFileCount =
                        workStatus.customSymbolLocalFileCount - workStatus.customSymbolTargetFilenames.size
                    updateNotification(alarm, workStatus)
                }

                false -> {
                    determineRemoteDriveCustomSymbols(symbolFileList.nextPageToken, alarm, workStatus)
                }
            }
        }.onFailure { exception ->
            // The archive is written whatever happens to a symbol picture: a folder that cannot be read is logged, the
            // notification shows the photo section alone, and the next run tries the symbols again.
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "determineRemoteDriveCustomSymbols",
                    key = ActionLogKey.ERROR,
                    value = exception.message,
                ),
            )
            workStatus.customSymbolTargetFilenames.clear()
            workStatus.customSymbolLocalFileCount = 0
            updateNotification(alarm, workStatus)
        }
    }

    /**
     * Whether the local picture [symbol] has to be copied.
     *
     * A name that Drive does not have is a target, and so is a name whose copy holds other bytes - the picture of a
     * migrated easter egg photo is written again under its `legacy_<n>` name when a restore brings other photos. A copy
     * whose checksum is missing is taken as the same picture, and a local file that cannot be read (`null`) counts as a
     * target only when Drive has no copy of its name.
     */
    private fun isUploadTarget(
        symbol: File,
        workStatus: WorkStatus,
    ): Boolean {
        val remoteChecksum = workStatus.remoteCustomSymbolChecksums[symbol.name]
        if (remoteChecksum == null) return !workStatus.remoteCustomSymbolIds.containsKey(symbol.name)
        val localChecksum = mDriveServiceHelper.md5ChecksumOf(symbol) ?: return false
        return remoteChecksum != localChecksum
    }

    /** Copies the next target of the run: the photos first, the custom symbols after them. */
    private fun uploadNext(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        if (workStatus.successCount + workStatus.failCount < workStatus.targetFilenames.size) {
            uploadDiaryPhoto(alarm, workStatus)
        } else if (workStatus.customSymbolSuccessCount + workStatus.customSymbolFailCount <
            workStatus.customSymbolTargetFilenames.size
        ) {
            uploadCustomSymbol(alarm, workStatus)
        }
    }

    /**
     * The body of the notification: the photo section, and the symbol section under it when the device has custom
     * symbols.
     *
     * The symbol section is left out for a device without custom symbols, so its body is exactly the one of a photo-only
     * run (issue #357).
     */
    private fun createUploadContentText(workStatus: WorkStatus): StringBuilder {
        val contentText =
            createBackupContentText(
                workStatus.localDeviceFileCount,
                workStatus.duplicateFileCount,
                workStatus.successCount,
                workStatus.failCount,
                NOTIFICATION_SECTION_ATTACHED_PHOTOS,
            )
        if (workStatus.customSymbolLocalFileCount > 0) {
            contentText.append(
                createBackupContentText(
                    workStatus.customSymbolLocalFileCount,
                    workStatus.customSymbolDuplicateFileCount,
                    workStatus.customSymbolSuccessCount,
                    workStatus.customSymbolFailCount,
                    NOTIFICATION_SECTION_CUSTOM_SYMBOLS,
                ),
            )
        }
        return contentText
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

    /**
     * Copies the picture of [WorkStatus.customSymbolTargetFilenames] at the cursor into the custom symbol folder of Drive.
     *
     * A picture whose name is already there is written over the copy instead of being created again, so a replaced
     * picture of the same name lands in `Upload Success` and never leaves a second file behind. A failure is counted and
     * the run goes on: the archive of the diary is what this service is for, and the picture is uploaded by the next run.
     */
    private fun uploadCustomSymbol(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        val fileName = workStatus.customSymbolTargetFilenames[workStatus.customSymbolTargetFilenamesCursor]
        applicationScope.launch {
            val filePath = mCustomSymbolPath + fileName
            runCatching {
                when (val remoteFileId = workStatus.remoteCustomSymbolIds[fileName]) {
                    null -> {
                        mDriveServiceHelper
                            .createFile(
                                mCustomSymbolFolderId,
                                filePath,
                                fileName,
                                GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_CUSTOM_SYMBOL,
                            )
                    }

                    else -> {
                        mDriveServiceHelper
                            .updateFile(
                                remoteFileId,
                                filePath,
                                GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_CUSTOM_SYMBOL,
                            )
                    }
                }
            }.onSuccess {
                workStatus.customSymbolTargetFilenamesCursor++
                workStatus.customSymbolSuccessCount++
                updateNotification(alarm, workStatus)
            }.onFailure {
                workStatus.customSymbolTargetFilenamesCursor++
                workStatus.customSymbolFailCount++
                updateNotification(alarm, workStatus)
            }
        }
    }

    private fun updateNotification(
        alarm: AlarmDomain,
        workStatus: WorkStatus,
    ) {
        if (!mInProcessJob) return

        val totalTargetCount = workStatus.targetFilenames.size + workStatus.customSymbolTargetFilenames.size
        val finishedCount =
            workStatus.successCount + workStatus.failCount +
                workStatus.customSymbolSuccessCount + workStatus.customSymbolFailCount

        if (totalTargetCount == 0) {
            // Neither folder has anything to copy, so there is no line to show and the archive is written right away,
            // which is what this service did before issue #357.
            applicationScope.launch { backupDiaryRoom(alarm, workStatus) }
            return
        }

        val stringBuilder = createUploadContentText(workStatus)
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
                    } $finishedCount/$totalTargetCount"
                } else {
                    "${
                        getString(
                            R.string.notification_msg_upload_progress,
                        )
                    } $finishedCount/$totalTargetCount"
                },
            ).setProgress(
                totalTargetCount,
                finishedCount,
                false,
            )
        mNotificationManager.notify(alarm.alarmId, mNotificationBuilder.build())

        if (finishedCount < totalTargetCount) {
            if (mInProcessJob) uploadNext(alarm, workStatus)
        } else {
            // A run that had only custom symbols to copy moves the attached-photo backup time as well, so the dashboard
            // date is not left behind by a backup that succeeded (issue #357).
            config.photoBackupGoogle = System.currentTimeMillis()
            applicationScope.launch { backupDiaryRoom(alarm, workStatus) }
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
                createUploadContentText(workStatus).insert(0, getString(R.string.schedule_backup_gms_complete, "<br>"))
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
