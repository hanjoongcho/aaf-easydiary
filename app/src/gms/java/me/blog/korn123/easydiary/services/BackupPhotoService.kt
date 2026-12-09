package me.blog.korn123.easydiary.services

import GoogleAuthManager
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
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.createBackupContentText
import me.blog.korn123.easydiary.extensions.pendingIntentFlag
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DriveServiceHelper
import me.blog.korn123.easydiary.helper.GDriveConstants
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_DESCRIPTION
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_GMS_BACKUP_COMPLETE_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_INFO
import me.blog.korn123.easydiary.helper.NOTIFICATION_SECTION_ATTACHED_PHOTOS
import me.blog.korn123.easydiary.helper.NOTIFICATION_SECTION_CUSTOM_SYMBOLS
import me.blog.korn123.easydiary.helper.NotificationConstants
import me.blog.korn123.easydiary.helper.USER_CUSTOM_SYMBOL_DIRECTORY
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.Collections
import me.blog.korn123.easydiary.domain.model.ActionLog as ActionLogDomain

/**
 * Uploads the folders of the working directory that Google Drive keeps a copy of: the attached photos of `Photos/` and,
 * since issue #357, the pictures of the custom symbols in `CustomSymbols/`.
 *
 * The two folders are two sections of one run: the photos are copied first and the symbols after them, each into its own
 * Drive folder and with its own four counters, and the progress bar and its `n/N` title count every target of both. A
 * run where only the symbols are new therefore still uploads them, and only a run where neither folder has anything left
 * to copy reports that the target files already exist.
 */
class BackupPhotoService : Service() {
    private lateinit var notificationBuilder: NotificationCompat.Builder
    private lateinit var notificationManager: NotificationManager
    private lateinit var mDriveServiceHelper: DriveServiceHelper
    private var localDeviceFileCount = 0
    private var duplicateFileCount = 0
    private var successCount = 0
    private var failCount = 0
    private var targetFilenamesCursor = 0
    private var mInProcessJob = true
    private val remoteDriveFileNames = mutableListOf<String>()
    private val targetFilenames = mutableListOf<String>()

    // The custom symbol section of the run (issue #357): its own counts, its own targets and its own Drive folder.
    private var customSymbolLocalFileCount = 0
    private var customSymbolDuplicateFileCount = 0
    private var customSymbolSuccessCount = 0
    private var customSymbolFailCount = 0
    private var customSymbolTargetFilenamesCursor = 0
    private val remoteCustomSymbolIds = mutableMapOf<String, String>()
    private val remoteCustomSymbolChecksums = mutableMapOf<String, String>()
    private val customSymbolTargetFilenames = mutableListOf<String>()

    private lateinit var mPhotoPath: String
    private lateinit var mCustomSymbolPath: String
    private lateinit var mWorkingFolderId: String
    private var mCustomSymbolFolderId: String = String.EMPTY
    private val authManager by lazy { GoogleAuthManager(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        val credential: GoogleAccountCredential =
            GoogleAccountCredential.usingOAuth2(
                this@BackupPhotoService,
                Collections.singleton(DriveScopes.DRIVE_FILE),
            )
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
        notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_upload")
        mPhotoPath =
            "${EasyDiaryUtils.getApplicationDataDirectory(this@BackupPhotoService)}$DIARY_PHOTO_DIRECTORY"
        mCustomSymbolPath =
            "${EasyDiaryUtils.getApplicationDataDirectory(this@BackupPhotoService)}$USER_CUSTOM_SYMBOL_DIRECTORY"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Create the NotificationChannel
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val mChannel =
                NotificationChannel(
                    "${NOTIFICATION_CHANNEL_ID}_upload",
                    getString(R.string.notification_channel_name_upload),
                    importance,
                )
            mChannel.description = NOTIFICATION_CHANNEL_DESCRIPTION
            // Register the channel with the system; you can't change the importance
            // or other notification behaviors after this
            val notificationManager =
                getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(mChannel)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        mWorkingFolderId = intent?.getStringExtra(GDriveConstants.WORKING_FOLDER_ID) ?: String.EMPTY
        backupPhoto()
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        super.onDestroy()
        mInProcessJob = false
    }

    private fun backupPhoto() {
        notificationBuilder
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .setStyle(NotificationCompat.InboxStyle())
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_googledrive_upload))
            .setOnlyAlertOnce(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID] ${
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
                    NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_PHOTO_BACKUP_GMS_CANCEL
                    },
                    pendingIntentFlag(),
                ),
            )
        startForeground(NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID, notificationBuilder.build())

        determineRemoteDrivePhotos(null)
    }

    private fun determineRemoteDrivePhotos(nextPageToken: String?) {
        applicationScope.launch {
            runCatching {
                mDriveServiceHelper
                    .queryFiles(
                        "mimeType = '${GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_PHOTO}' and trashed = false",
                        1000,
                        nextPageToken,
                    )
            }.onSuccess { photoFileList ->

                photoFileList.files.map { photoFile ->
                    remoteDriveFileNames.add(photoFile.name)
                }

                when (photoFileList.nextPageToken == null) {
                    true -> {
                        val localPhotos = File(mPhotoPath).listFiles().orEmpty()
                        localPhotos.map { photo ->
                            if (!remoteDriveFileNames.contains(photo.name)) {
                                targetFilenames.add(photo.name)
                            }
                        }
                        localDeviceFileCount = localPhotos.size
                        duplicateFileCount = localDeviceFileCount - targetFilenames.size
                        // The symbol section is counted before anything is uploaded, so the progress bar and its `n/N`
                        // title can count the targets of both folders for the whole run (issue #357).
                        determineRemoteDriveCustomSymbols(null)
                    }

                    false -> {
                        determineRemoteDrivePhotos(photoFileList.nextPageToken)
                    }
                }
            }.onFailure { e ->
                actionLogRepository.insertActionLog(
                    ActionLogDomain(
                        className = this::class.java.name,
                        signature = "determineRemoteDrivePhotos",
                        key = ActionLogKey.ERROR,
                        value = e.message,
                    ),
                )
            }
        }
    }

    /**
     * Reads the custom symbol folder of Drive and works out which local pictures the run has to copy (issue #357).
     *
     * A device without a custom symbol has nothing to sync, so the folder is neither read nor created for it: a user who
     * never added a symbol keeps exactly the photo-only backup and the notification it posted before.
     */
    private fun determineRemoteDriveCustomSymbols(nextPageToken: String?) {
        if (nextPageToken == null && File(mCustomSymbolPath).listFiles().orEmpty().isEmpty()) {
            customSymbolLocalFileCount = 0
            uploadNext()
            return
        }

        applicationScope.launch {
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
                    remoteCustomSymbolIds[symbolFile.name] = symbolFile.id
                    symbolFile.md5Checksum?.let { checksum ->
                        remoteCustomSymbolChecksums[symbolFile.name] = checksum
                    }
                }

                when (symbolFileList.nextPageToken == null) {
                    true -> {
                        val localSymbols = File(mCustomSymbolPath).listFiles().orEmpty()
                        localSymbols.map { symbol ->
                            if (isUploadTarget(symbol)) {
                                customSymbolTargetFilenames.add(symbol.name)
                            }
                        }
                        customSymbolLocalFileCount = localSymbols.size
                        customSymbolDuplicateFileCount =
                            customSymbolLocalFileCount - customSymbolTargetFilenames.size
                        uploadNext()
                    }

                    false -> {
                        determineRemoteDriveCustomSymbols(symbolFileList.nextPageToken)
                    }
                }
            }.onFailure { e ->
                actionLogRepository.insertActionLog(
                    ActionLogDomain(
                        className = this::class.java.name,
                        signature = "determineRemoteDriveCustomSymbols",
                        key = ActionLogKey.ERROR,
                        value = e.message,
                    ),
                )
                // A symbol folder that cannot be read must not hold up the photos: the run goes on with the photo
                // section, and the next run tries the symbols again.
                uploadNext()
            }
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
    private fun isUploadTarget(symbol: File): Boolean {
        val remoteChecksum = remoteCustomSymbolChecksums[symbol.name]
        if (remoteChecksum == null) return !remoteCustomSymbolIds.containsKey(symbol.name)
        val localChecksum = mDriveServiceHelper.md5ChecksumOf(symbol) ?: return false
        return remoteChecksum != localChecksum
    }

    /** Starts the upload of the run, or reports that both folders were already up to date. */
    private fun uploadNext() {
        if (!mInProcessJob) {
            notificationManager.cancel(NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID)
            return
        }
        if (targetFilenames.isEmpty() && customSymbolTargetFilenames.isEmpty()) {
            updateNotification()
        } else if (successCount + failCount < targetFilenames.size) {
            uploadDiaryPhoto()
        } else if (customSymbolSuccessCount + customSymbolFailCount < customSymbolTargetFilenames.size) {
            uploadCustomSymbol()
        }
    }

    private fun uploadDiaryPhoto() {
        val fileName = targetFilenames[targetFilenamesCursor]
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
                targetFilenamesCursor++
                successCount++
                updateNotification()
            }.onFailure {
                targetFilenamesCursor++
                failCount++
                updateNotification()
            }
        }
    }

    /**
     * Copies the picture of [customSymbolTargetFilenames] at the cursor into the custom symbol folder of Drive.
     *
     * A picture whose name is already there is written over the copy instead of being created again, so a replaced
     * picture of the same name lands in `Upload Success` and never leaves a second file behind.
     */
    private fun uploadCustomSymbol() {
        val fileName = customSymbolTargetFilenames[customSymbolTargetFilenamesCursor]
        applicationScope.launch {
            val filePath = mCustomSymbolPath + fileName
            runCatching {
                when (val remoteFileId = remoteCustomSymbolIds[fileName]) {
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
                customSymbolTargetFilenamesCursor++
                customSymbolSuccessCount++
                updateNotification()
            }.onFailure {
                customSymbolTargetFilenamesCursor++
                customSymbolFailCount++
                updateNotification()
            }
        }
    }

    private fun updateNotification() {
        val totalTargetCount = targetFilenames.size + customSymbolTargetFilenames.size
        val finishedCount = successCount + failCount + customSymbolSuccessCount + customSymbolFailCount

        if (totalTargetCount == 0) {
            // Both folders are up to date, which is the only case that says so (issue #357).
            launchCompleteNotification(getString(R.string.notification_msg_upload_invalid))
            return
        }

        val stringBuilder = createUploadContentText()
        notificationBuilder
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(
                        HtmlCompat.fromHtml(
                            stringBuilder.toString(),
                            HtmlCompat.FROM_HTML_MODE_LEGACY,
                        ),
                    ),
            ).setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID] ${
                        getString(
                            R.string.notification_msg_upload_progress,
                        )
                    }  $finishedCount/$totalTargetCount"
                } else {
                    "${getString(R.string.notification_msg_upload_progress)}  $finishedCount/$totalTargetCount"
                },
            ).setProgress(totalTargetCount, finishedCount, false)
        notificationManager.notify(
            NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID,
            notificationBuilder.build(),
        )

        if (finishedCount < totalTargetCount) {
            when (mInProcessJob) {
                true -> uploadNext()
                false -> notificationManager.cancel(NOTIFICATION_FOREGROUND_PHOTO_BACKUP_GMS_ID)
            }
        } else {
            config.photoBackupGoogle = System.currentTimeMillis()
            launchCompleteNotification(getString(R.string.notification_msg_upload_complete))
        }
    }

    /**
     * The body of the notification: the photo section, and the symbol section under it when the device has custom
     * symbols.
     *
     * The symbol section is left out for a device without custom symbols, so its body is exactly the one of a photo-only
     * backup (issue #357).
     */
    private fun createUploadContentText(): StringBuilder {
        val contentText =
            createBackupContentText(
                localDeviceFileCount,
                duplicateFileCount,
                successCount,
                failCount,
                NOTIFICATION_SECTION_ATTACHED_PHOTOS,
            )
        if (customSymbolLocalFileCount > 0) {
            contentText.append(
                createBackupContentText(
                    customSymbolLocalFileCount,
                    customSymbolDuplicateFileCount,
                    customSymbolSuccessCount,
                    customSymbolFailCount,
                    NOTIFICATION_SECTION_CUSTOM_SYMBOLS,
                ),
            )
        }
        return contentText
    }

    private fun launchCompleteNotification(contentText: String) {
        val stringBuilder = createUploadContentText().insert(0, "$contentText<br>")

        val resultNotificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_upload")
        resultNotificationBuilder
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_googledrive_upload))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_GMS_BACKUP_COMPLETE_ID] ${
                        getString(
                            R.string.backup_attach_photo_title,
                        )
                    }"
                } else {
                    getString(R.string.backup_attach_photo_title)
                },
            ).setStyle(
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
                    NOTIFICATION_GMS_BACKUP_COMPLETE_ID,
                    Intent(this, DiaryMainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        putExtra(NOTIFICATION_INFO, this@BackupPhotoService::class.java.name)
                    },
                    pendingIntentFlag(),
                ),
            ).addAction(
                R.drawable.ic_easydiary,
                getString(R.string.dismiss),
                PendingIntent.getService(
                    this,
                    NOTIFICATION_GMS_BACKUP_COMPLETE_ID,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_PHOTO_BACKUP_GMS_DISMISS
                    },
                    pendingIntentFlag(),
                ),
            )
        notificationManager.notify(
            NOTIFICATION_GMS_BACKUP_COMPLETE_ID,
            resultNotificationBuilder.build(),
        )
        localDeviceFileCount = 0
        duplicateFileCount = 0
        successCount = 0
        failCount = 0
        targetFilenames.clear()
        customSymbolLocalFileCount = 0
        customSymbolDuplicateFileCount = 0
        customSymbolSuccessCount = 0
        customSymbolFailCount = 0
        customSymbolTargetFilenames.clear()
//        stopForeground(true)
        stopSelf()
    }
}
