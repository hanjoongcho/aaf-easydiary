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
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.text.HtmlCompat
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryMainActivity
import me.blog.korn123.easydiary.enums.ActionLogKey
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.actionLogRepository
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.createRecoveryContentText
import me.blog.korn123.easydiary.extensions.pendingIntentFlag
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DriveServiceHelper
import me.blog.korn123.easydiary.helper.GDriveConstants
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_DESCRIPTION
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_GMS_RECOVERY_COMPLETE_ID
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
 * Downloads the folders of the working directory that Google Drive keeps a copy of: the attached photos of `Photos/` and,
 * since issue #357, the pictures of the custom symbols in `CustomSymbols/`.
 *
 * The two folders are two sections of one run: the photos are copied first and the symbols after them, each from its own
 * Drive folder and with its own four counters, and the progress bar and its `n/N` title count every target of both. A
 * run where only the symbols are missing therefore still downloads them, and only a run where neither folder has anything
 * left to copy reports that the target files already exist.
 *
 * The rows of the symbols are not part of this service: they come from the database archive of a restore, whose import
 * ([me.blog.korn123.easydiary.extensions.importRoomData]) replaces
 * [me.blog.korn123.easydiary.domain.model.CustomSymbolCache] through
 * [me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository.restoreCustomSymbols]. This service only puts the
 * pictures on the device, under the paths those rows name.
 */
class RecoverPhotoService : Service() {
    private lateinit var notificationBuilder: NotificationCompat.Builder
    private lateinit var notificationManager: NotificationManager
    private var remoteDriveFileCount = 0
    private var duplicateFileCount = 0
    private var successCount = 0
    private var failCount = 0
    private var mInProcessJob = true
    private var targetIndexesCursor = 0
    private val targetItems = arrayListOf<HashMap<String, String>>()

    // The custom symbol section of the run (issue #357): its own counts, its own targets and its own Drive folder.
    private var remoteCustomSymbolCount = 0
    private var customSymbolDuplicateFileCount = 0
    private var customSymbolSuccessCount = 0
    private var customSymbolFailCount = 0
    private var customSymbolTargetIndexesCursor = 0
    private val customSymbolTargetItems = arrayListOf<HashMap<String, String>>()

    private lateinit var mPhotoPath: String
    private lateinit var mCustomSymbolPath: String
    private lateinit var mDriveServiceHelper: DriveServiceHelper
    private var mCustomSymbolFolderId: String = String.EMPTY
    private val authManager by lazy { GoogleAuthManager(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        val credential: GoogleAccountCredential =
            GoogleAccountCredential.usingOAuth2(this, Collections.singleton(DriveScopes.DRIVE_FILE))
        credential.selectedAccount = authManager.getLastSignedInAccount()
        val googleDriveService: Drive =
            Drive
                .Builder(NetHttpTransport(), GsonFactory(), credential)
                .setApplicationName(getString(R.string.app_name))
                .build()
        mDriveServiceHelper = DriveServiceHelper(applicationContext, googleDriveService)

        notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_download")
        mPhotoPath = "${EasyDiaryUtils.getApplicationDataDirectory(this)}$DIARY_PHOTO_DIRECTORY"
        mCustomSymbolPath = "${EasyDiaryUtils.getApplicationDataDirectory(this)}$USER_CUSTOM_SYMBOL_DIRECTORY"
        File(mCustomSymbolPath).mkdirs()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager.getNotificationChannel(
                "${NOTIFICATION_CHANNEL_ID}_download",
            ) == null
        ) {
            // Create the NotificationChannel
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val mChannel =
                NotificationChannel(
                    "${NOTIFICATION_CHANNEL_ID}_download",
                    getString(R.string.notification_channel_name_download),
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
        notificationBuilder
            .setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL)
            .setStyle(NotificationCompat.InboxStyle())
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_googledrive_download))
            .setOnlyAlertOnce(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID] ${
                        getString(
                            R.string.task_progress_message,
                        )
                    }"
                } else {
                    getString(R.string.task_progress_message)
                },
            ).setProgress(0, 0, true)
            .addAction(
                R.drawable.ic_easydiary,
                getString(R.string.cancel),
                PendingIntent.getService(
                    this,
                    NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_PHOTO_RECOVER_GMS_CANCEL
                    },
                    pendingIntentFlag(),
                ),
            )
        startForeground(NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID, notificationBuilder.build())

        applicationScope.launch { recoverPhoto() }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDestroy() {
        super.onDestroy()
        mInProcessJob = false
    }

    /** Starts the download of the run, or reports that both folders were already up to date. */
    private fun startDownload() {
        if (!mInProcessJob) {
            notificationManager.cancel(NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID)
            return
        }
        if (targetItems.isEmpty() && customSymbolTargetItems.isEmpty()) {
            updateNotification()
        } else if (targetIndexesCursor < targetItems.size) {
            downloadAttachPhoto()
        } else if (customSymbolTargetIndexesCursor < customSymbolTargetItems.size) {
            downloadCustomSymbol()
        }
    }

    private fun downloadAttachPhoto() {
        if (targetIndexesCursor >= targetItems.size) return
        val item = targetItems[targetIndexesCursor++]
        applicationScope.launch {
            runCatching {
                mDriveServiceHelper.downloadFile(
                    item["id"] ?: "Undefined",
                    "$mPhotoPath${item["name"]}",
                )
            }.onSuccess {
                successCount++
                updateNotification()
            }.onFailure {
                failCount++
                updateNotification()
            }
        }
    }

    /**
     * Copies the picture of [customSymbolTargetItems] at the cursor into `CustomSymbols/`.
     *
     * The picture is downloaded only when the folder does not have a file of that name, which is the rule the photos
     * use: a symbol picture is written once under `<sequence>-<uuid>.png`, so a file of the same name is the same
     * picture.
     */
    private fun downloadCustomSymbol() {
        if (customSymbolTargetIndexesCursor >= customSymbolTargetItems.size) return
        val item = customSymbolTargetItems[customSymbolTargetIndexesCursor++]
        applicationScope.launch {
            runCatching {
                mDriveServiceHelper.downloadFile(
                    item["id"] ?: "Undefined",
                    "$mCustomSymbolPath${item["name"]}",
                )
            }.onSuccess {
                customSymbolSuccessCount++
                updateNotification()
            }.onFailure {
                customSymbolFailCount++
                updateNotification()
            }
        }
    }

    private suspend fun determineAttachPhoto(
        nextPageToken: String?,
        appFolderId: String,
    ) {
        runCatching {
            mDriveServiceHelper.queryFiles(
                "mimeType = '${GDriveConstants.MIME_TYPE_AAF_EASY_DIARY_PHOTO}' and trashed = false",
                1000,
                nextPageToken,
            )
        }.onSuccess { photoFileList ->
            photoFileList.files.map { photoFile ->
                remoteDriveFileCount++
                if (!File("$mPhotoPath${photoFile.name}").exists()) {
                    val item =
                        hashMapOf<String, String>(
                            Pair("id", photoFile.id),
                            Pair("name", photoFile.name),
                        )
                    targetItems.add(item)
                }
            }

            when (photoFileList.nextPageToken == null) {
                true -> {
                    duplicateFileCount = remoteDriveFileCount - targetItems.size
                    // Both sections are counted before anything is downloaded, so the progress bar and its `n/N` title
                    // run over the targets of the photos and of the symbols together (issue #357).
                    determineCustomSymbols(null, appFolderId)
                }

                false -> {
                    determineAttachPhoto(photoFileList.nextPageToken, appFolderId)
                }
            }
        }.onFailure { e ->
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "determineAttachPhoto",
                    key = ActionLogKey.ERROR,
                    value = e.message,
                ),
            )
        }
    }

    /**
     * The Drive folder of the custom symbol copies, or `null` when this Drive has none.
     *
     * A restore never creates it: a Drive that was written before issue #357 has no symbol folder, and that is not an
     * error, it only means the run has no symbol to download.
     */
    private suspend fun findCustomSymbolFolderId(appFolderId: String): String? =
        mDriveServiceHelper
            .queryFiles(
                "'$appFolderId' in parents and name = '${GDriveConstants.AAF_EASY_DIARY_CUSTOM_SYMBOL_FOLDER_NAME}' and trashed = false",
                1,
                null,
            ).files
            .firstOrNull { file -> file.mimeType == GDriveConstants.MIME_TYPE_GOOGLE_APPS_FOLDER }
            ?.id

    /** Reads the custom symbol folder of Drive and works out which pictures the device is missing (issue #357). */
    private suspend fun determineCustomSymbols(
        nextPageToken: String?,
        appFolderId: String,
    ) {
        runCatching {
            if (mCustomSymbolFolderId.isEmpty()) {
                mCustomSymbolFolderId = findCustomSymbolFolderId(appFolderId) ?: String.EMPTY
            }
            when (mCustomSymbolFolderId.isEmpty()) {
                true -> null

                false -> {
                    mDriveServiceHelper.queryFiles(
                        "'$mCustomSymbolFolderId' in parents and trashed = false",
                        1000,
                        nextPageToken,
                    )
                }
            }
        }.onSuccess { symbolFileList ->
            if (symbolFileList == null) {
                // No symbol folder in this Drive, so there is no symbol to restore and the run restores the photos
                // alone, the way it did before issue #357.
                startDownload()
                return@onSuccess
            }

            symbolFileList.files.map { symbolFile ->
                remoteCustomSymbolCount++
                if (!File("$mCustomSymbolPath${symbolFile.name}").exists()) {
                    val item =
                        hashMapOf<String, String>(
                            Pair("id", symbolFile.id),
                            Pair("name", symbolFile.name),
                        )
                    customSymbolTargetItems.add(item)
                }
            }

            when (symbolFileList.nextPageToken == null) {
                true -> {
                    customSymbolDuplicateFileCount = remoteCustomSymbolCount - customSymbolTargetItems.size
                    startDownload()
                }

                false -> {
                    determineCustomSymbols(symbolFileList.nextPageToken, appFolderId)
                }
            }
        }.onFailure { e ->
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "determineCustomSymbols",
                    key = ActionLogKey.ERROR,
                    value = e.message,
                ),
            )
            // A symbol folder that cannot be read must not hold up the photos: the run restores the photo section, and
            // the next run tries the symbols again.
            startDownload()
        }
    }

    private suspend fun recoverPhoto() {
        runCatching {
            val rootFileList =
                mDriveServiceHelper.queryFiles(
                    "'root' in parents and name = '${GDriveConstants.AAF_ROOT_FOLDER_NAME}' and trashed = false",
                    1,
                    null,
                )

            when (rootFileList.files.size) {
                0 -> {
                    val driveFileId =
                        mDriveServiceHelper
                            .createFolder(GDriveConstants.AAF_ROOT_FOLDER_NAME)
                    actionLogRepository.insertActionLog(
                        ActionLogDomain(
                            className = this::class.java.name,
                            signature = "recoverPhoto",
                            key = ActionLogKey.INFO,
                            value = "driveFileId: $driveFileId",
                        ),
                    )
                }

                1 -> {
                    val appFolder = rootFileList.files[0]
                    Log.i("GSuite", "${appFolder.name}, ${appFolder.mimeType}, ${appFolder.id}")
                    // step04. upload attach photo sample
//                        driveServiceHelper.createFile(appFolder.id, "attach-photo-01", AAF_EASY_DIARY_PHOTO).run {
//                            val photoPath = "${Environment.getExternalStorageDirectory().absolutePath}$AAF_EASY_DIARY_PHOTO_DIRECTORY"
//                            addOnSuccessListener { fileId -> driveServiceHelper.uploadFile(fileId, "$photoPath/0ce9591f-ba7b-48f3-b724-1253d590b433", AAF_EASY_DIARY_PHOTO) }
//                        }

                    // step05. determine upload photo sample and download it
                    determineAttachPhoto(null, appFolder.id)
                }

                else -> {}
            }
        }.onSuccess {
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "recoverPhoto",
                    key = ActionLogKey.INFO,
                    value = "Done",
                ),
            )
        }.onFailure { e ->
            actionLogRepository.insertActionLog(
                ActionLogDomain(
                    className = this::class.java.name,
                    signature = "recoverPhoto",
                    key = ActionLogKey.ERROR,
                    value = e.message,
                ),
            )
        }
    }

    private fun updateNotification() {
        val totalTargetCount = targetItems.size + customSymbolTargetItems.size
        val finishedCount = successCount + failCount + customSymbolSuccessCount + customSymbolFailCount

        if (totalTargetCount == 0) {
            // Both folders are up to date, which is the only case that says so (issue #357).
            launchCompleteNotification(getString(R.string.notification_msg_download_invalid))
            return
        }

        val stringBuilder = createDownloadContentText()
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
                    "[$NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID] ${
                        getString(
                            R.string.notification_msg_download_progress,
                        )
                    } $finishedCount/$totalTargetCount"
                } else {
                    "${getString(R.string.notification_msg_download_progress)} $finishedCount/$totalTargetCount"
                },
            ).setProgress(totalTargetCount, finishedCount, false)
        notificationManager.notify(
            NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID,
            notificationBuilder.build(),
        )

        if (finishedCount < totalTargetCount) {
            when (mInProcessJob) {
                true -> startDownload()

                false -> {
                    notificationManager.cancel(
                        NOTIFICATION_FOREGROUND_PHOTO_RECOVERY_GMS_ID,
                    )
                }
            }
        } else {
            launchCompleteNotification(getString(R.string.notification_msg_download_complete))
        }
    }

    /**
     * The body of the notification: the photo section, and the symbol section under it when the Drive has custom symbol
     * pictures.
     *
     * The symbol section is left out for a Drive without them, so its body is exactly the one of a photo-only restore
     * (issue #357).
     */
    private fun createDownloadContentText(): StringBuilder {
        val contentText =
            createRecoveryContentText(
                remoteDriveFileCount,
                duplicateFileCount,
                successCount,
                failCount,
                NOTIFICATION_SECTION_ATTACHED_PHOTOS,
            )
        if (remoteCustomSymbolCount > 0) {
            contentText.append(
                createRecoveryContentText(
                    remoteCustomSymbolCount,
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
        val stringBuilder = createDownloadContentText().insert(0, "$contentText<br>")

        val resultNotificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_download")
        resultNotificationBuilder
            .setDefaults(Notification.DEFAULT_ALL)
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(
                        HtmlCompat.fromHtml(
                            stringBuilder.toString(),
                            HtmlCompat.FROM_HTML_MODE_LEGACY,
                        ),
                    ),
            ).setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(
                BitmapFactory.decodeResource(
                    resources,
                    R.drawable.ic_googledrive_download,
                ),
            ).setOnlyAlertOnce(true)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[$NOTIFICATION_GMS_RECOVERY_COMPLETE_ID] ${
                        getString(
                            R.string.recover_attach_photo_title,
                        )
                    }"
                } else {
                    getString(R.string.recover_attach_photo_title)
                },
            ).setContentIntent(
                PendingIntent.getActivity(
                    this,
                    NOTIFICATION_GMS_RECOVERY_COMPLETE_ID,
                    Intent(this, DiaryMainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        putExtra(NOTIFICATION_INFO, this@RecoverPhotoService::class.java.name)
                    },
                    pendingIntentFlag(),
                ),
            ).addAction(
                R.drawable.ic_easydiary,
                getString(R.string.dismiss),
                PendingIntent.getService(
                    this,
                    NOTIFICATION_GMS_RECOVERY_COMPLETE_ID,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_PHOTO_RECOVER_GMS_DISMISS
                    },
                    pendingIntentFlag(),
                ),
            )
        notificationManager.notify(
            NOTIFICATION_GMS_RECOVERY_COMPLETE_ID,
            resultNotificationBuilder.build(),
        )
        mInProcessJob = false
        remoteDriveFileCount = 0
        duplicateFileCount = 0
        successCount = 0
        failCount = 0
        targetItems.clear()
        remoteCustomSymbolCount = 0
        customSymbolDuplicateFileCount = 0
        customSymbolSuccessCount = 0
        customSymbolFailCount = 0
        customSymbolTargetItems.clear()
        stopSelf()
    }
}
