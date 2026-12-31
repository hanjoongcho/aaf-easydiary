package me.blog.korn123.easydiary.fragments

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import me.blog.korn123.easydiary.presentation.settings.components.BackupPasswordDialog
import me.blog.korn123.easydiary.presentation.settings.components.BackupPasswordRequest
import me.blog.korn123.easydiary.presentation.settings.components.DeleteRealmFilesDialog
import me.blog.korn123.easydiary.presentation.settings.components.RealmBackupFile
import me.blog.korn123.easydiary.presentation.settings.components.RealmFileEntry
import me.blog.korn123.easydiary.presentation.settings.components.RealmFilesDialog
import me.blog.korn123.easydiary.presentation.settings.components.RecoveryPasswordDialog
import me.blog.korn123.easydiary.presentation.settings.components.RecoveryPasswordRequest
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.FragmentSettingsBackupLocalBinding
import me.blog.korn123.easydiary.databinding.PopupLocationSelectorBinding
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.UriFileType
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.classifyUriByExtension
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.exportLegacyRealmFile
import me.blog.korn123.easydiary.extensions.exportRoomData
import me.blog.korn123.easydiary.extensions.exportRoomDataWithSAF
import me.blog.korn123.easydiary.extensions.importRoomData
import me.blog.korn123.easydiary.extensions.importRoomDataWithSAF
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.refreshApp
import me.blog.korn123.easydiary.extensions.runWithNotificationPermission
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.updateAlertDialogWithIcon
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.helper.BACKUP_DB_DIRECTORY
import me.blog.korn123.easydiary.helper.DateUtilConstants
import me.blog.korn123.easydiary.helper.MIME_TYPE_XLS
import me.blog.korn123.easydiary.helper.MIME_TYPE_ZIP
import me.blog.korn123.easydiary.helper.REQUEST_CODE_SAF_READ_ROOM
import me.blog.korn123.easydiary.helper.REQUEST_CODE_SAF_READ_ZIP
import me.blog.korn123.easydiary.helper.REQUEST_CODE_SAF_WRITE_ROOM
import me.blog.korn123.easydiary.helper.REQUEST_CODE_SAF_WRITE_XLS
import me.blog.korn123.easydiary.helper.REQUEST_CODE_SAF_WRITE_ZIP
import me.blog.korn123.easydiary.helper.RoomConstants
import me.blog.korn123.easydiary.helper.SettingLocalConstants
import me.blog.korn123.easydiary.helper.WorkerConstants
import me.blog.korn123.easydiary.helper.ZipHelper
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.workers.BackupOperations
import java.io.File
import java.util.Date

@AndroidEntryPoint
class SettingsLocalBackupFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentSettingsBackupLocalBinding
    private lateinit var requestWriteFileWithSAF: ActivityResultLauncher<Intent>
    private lateinit var requestReadFileWithSAF: ActivityResultLauncher<Intent>
    private var taskFlag = 0
    private var pendingBackupPassword: String? = null

    /**
     * The backup files the open dialog lists while it is up, or null when it is closed. The recovery popup opens it
     * from a View click listener, so the open state lives on the fragment and the Compose content reads it.
     */
    private var openRealmFiles by mutableStateOf<List<RealmFileEntry>?>(null)

    /**
     * The backup password prompt while it is up, or null when it is closed. The cards and the recovery popup open it
     * from callbacks outside composition, so the open state lives on the fragment and the Compose content reads it.
     */
    private var backupPasswordRequest by mutableStateOf<BackupPasswordRequest?>(null)

    /** The recovery password prompt of an encrypted archive while it is up, or null when it is closed. */
    private var recoveryPasswordRequest by mutableStateOf<RecoveryPasswordRequest?>(null)
    private val diaryViewModel: DiaryViewModel by activityViewModels()
    private val settingsViewModel: SettingsViewModel by activityViewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestReadFileWithSAF =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                requireActivity().run {
                    pauseLock()
                    if (it.resultCode == Activity.RESULT_OK && it.data != null) {
                        when (taskFlag) {
                            REQUEST_CODE_SAF_READ_ZIP -> {
                                it.data?.data?.let { uri ->
                                    importFullBackupFile(uri)
                                }
                            }

                            REQUEST_CODE_SAF_READ_ROOM -> {
                                fun getFileNameFromUri(uri: Uri): String {
                                    if (uri.scheme == "content") {
                                        applicationContext.contentResolver
                                            .query(
                                                uri,
                                                arrayOf(OpenableColumns.DISPLAY_NAME),
                                                null,
                                                null,
                                                null,
                                            )?.use { cursor ->
                                                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                                if (nameIndex != -1 && cursor.moveToFirst()) {
                                                    return cursor.getString(nameIndex)
                                                }
                                            }
                                    }
                                    return String.EMPTY
                                }
                                it.data?.data?.let { uri ->
                                    when (classifyUriByExtension(getFileNameFromUri(uri))) {
                                        UriFileType.ROOM -> importDatabaseArchive(uri)

                                        UriFileType.UNKNOWN -> {
                                            makeSnackBar("Unknown file type.")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

        requestWriteFileWithSAF =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                requireActivity().run {
                    pauseLock()
                    if (it.resultCode == Activity.RESULT_OK && it.data != null) {
                        when (taskFlag) {
                            REQUEST_CODE_SAF_WRITE_ZIP -> {
                                it.data?.data?.let { uri ->
                                    exportFullBackupFile(uri)
                                }
                            }

                            REQUEST_CODE_SAF_WRITE_ROOM -> {
                                it.data?.data?.let { uri ->
                                    // The password typed for this run is used once and dropped, whatever the write does.
                                    val password = pendingBackupPassword
                                    pendingBackupPassword = null
                                    lifecycleScope.launch {
                                        exportRoomDataWithSAF(uri, password)
                                        makeSnackBar("Operation completed.")
                                    }
                                }
                            }
                        }
                    } else if (taskFlag == REQUEST_CODE_SAF_WRITE_ZIP || taskFlag == REQUEST_CODE_SAF_WRITE_ROOM) {
                        // The destination was not chosen, so the password typed for this run is dropped.
                        pendingBackupPassword = null
                    }
                }
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSettingsBackupLocalBinding.inflate(layoutInflater)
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

        binding.composeView.setContent {
            AppTheme {
                var deleteBackupFiles by remember { mutableStateOf<List<RealmBackupFile>>(emptyList()) }
                val configuration = LocalConfiguration.current
                FlowRow(
                    maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 1 else 2,
                    modifier = Modifier,
                ) {
                    val settingCardModifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    val lineSpacingScaleFactor: Float by settingsViewModel.lineSpacingScaleFactor.collectAsState()

                    SimpleCard(
                        title = getString(R.string.export_realm_title),
                        description = getString(R.string.export_realm_description),
                        modifier = settingCardModifier,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        withNotificationPermission {
                            showDatabaseBackupPasswordDialog()
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.import_realm_title),
                        description = getString(R.string.import_realm_description),
                        modifier = settingCardModifier,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        withNotificationPermission {
                            showLocationSelectionPopup(
                                SettingLocalConstants.MODE_RECOVERY,
                                getString(R.string.recovery_internal_title),
                                getString(R.string.recovery_internal_description),
                                getString(R.string.recovery_external_title),
                                getString(R.string.recovery_external_description),
                            )
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.delete_realm_title),
                        description = getString(R.string.delete_realm_description),
                        modifier = settingCardModifier,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        deleteBackupFiles = loadRealmBackupFiles()
                    }

                    SimpleCard(
                        title = getString(R.string.export_full_backup_title),
                        description = getString(R.string.export_full_backup_description),
                        modifier = settingCardModifier,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        withNotificationPermission {
                            backupPasswordRequest =
                                BackupPasswordRequest { password -> launchFullBackupDestination(password) }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.import_full_backup_title),
                        description = getString(R.string.import_full_backup_description),
                        modifier = settingCardModifier,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        withNotificationPermission {
                            setupLauncher(REQUEST_CODE_SAF_READ_ZIP) {
                                EasyDiaryUtils.readFileWithSAF(MIME_TYPE_ZIP, requestReadFileWithSAF)
                            }
                        }
                    }

                    SettingsBottomSpacer()
                }

                if (deleteBackupFiles.isNotEmpty()) {
                    DeleteRealmFilesDialog(
                        files = deleteBackupFiles,
                        onDismissRequest = { deleteBackupFiles = emptyList() },
                        onConfirmDelete = { checkedNames ->
                            val deletedCount = deleteRealmBackupFiles(checkedNames)
                            deleteBackupFiles = emptyList()
                            if (deletedCount > 0) requireActivity().makeToast(getString(R.string.backup_file_delete_complete, deletedCount))
                        },
                    )
                }

                openRealmFiles?.let { realmFiles ->
                    RealmFilesDialog(
                        files = realmFiles,
                        onSelect = { file ->
                            // The list is closed here so the password prompt of an encrypted archive is not left
                            // behind a dialog that no longer applies to the file being restored.
                            openRealmFiles = null
                            openRealmDatabaseFile(file)
                        },
                        onDismissRequest = { openRealmFiles = null },
                    )
                }

                backupPasswordRequest?.let { request ->
                    BackupPasswordDialog(
                        onDismissRequest = { backupPasswordRequest = null },
                        onConfirmed = { password ->
                            backupPasswordRequest = null
                            request.onConfirmed(password)
                        },
                    )
                }

                recoveryPasswordRequest?.let { request ->
                    RecoveryPasswordDialog(
                        uri = request.uri,
                        // The Cancel button, a tap outside and the back key all call this, where the XML dialog
                        // cancelled the prompt and the host gave back what it prepared for the attempt.
                        onDismissRequest = {
                            recoveryPasswordRequest = null
                            request.onCancelled?.invoke()
                        },
                        onConfirmed = { password ->
                            recoveryPasswordRequest = null
                            request.onConfirmed(password)
                        },
                        onInvalidArchive = {
                            recoveryPasswordRequest = null
                            activity?.makeSnackBar(getString(R.string.recovery_full_invalid_archive))
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFragmentUI(binding.root)
    }

    /**
     * Runs [action] once Android lets the app post a notification, asking for the permission first when it does not.
     *
     * A backup and a recovery report their progress and result through a notification (the foreground notice of the
     * full backup and recovery workers, and the notices a restore posts about schedules it could not bring back), and
     * a notice posted without `POST_NOTIFICATIONS` is dropped by the system without a word. With the permission on or
     * below Android 13 the action starts straight away, as it always did.
     */
    private fun withNotificationPermission(action: () -> Unit) {
        runWithNotificationPermission(
            permissionTitle = getString(R.string.schedule_notification_permission_required_title),
            permissionMessage = getString(R.string.backup_notification_permission_message),
            onGranted = action,
        )
    }

    /***************************************************************************************************
     *   backup and recovery
     *
     ***************************************************************************************************/
    private suspend fun exportRoomData(password: String? = null) {
        requireActivity().run {
            exportRoomData(updateLocalBackupTime = true, password = password)
            makeSnackBar("Operation completed.")
        }
    }

    private fun importRoomFile() {
        val files =
            File(EasyDiaryUtils.getApplicationDataDirectory(requireActivity()) + BACKUP_DB_DIRECTORY).listFiles()
        // The backup directory is missing or holds no backup file yet, so there is nothing to list for the user.
        if (files == null || files.isEmpty()) {
            requireActivity().showAlertDialog(getString(R.string.recovery_internal_empty_message))
            return
        }
        openRealmFiles =
            files
                .sortedDescending()
                .map { file ->
                    RealmFileEntry(
                        name = file.name,
                        createdTime = Date(file.lastModified()).toString(),
                    )
                }
    }

    /**
     * Opens the backup file picked in [RealmFilesDialog]. A database archive goes on to the import, which inspects it
     * and asks for the password of an encrypted one; any other file is reported as unknown as before.
     */
    private fun openRealmDatabaseFile(file: RealmFileEntry) {
        when (classifyUriByExtension(file.name)) {
            UriFileType.ROOM -> {
                val srcFile =
                    File(
                        EasyDiaryUtils.getApplicationDataDirectory(requireActivity()) + BACKUP_DB_DIRECTORY + file.name,
                    )
                importDatabaseArchive(Uri.fromFile(srcFile), srcFile)
            }

            UriFileType.UNKNOWN -> {
                requireActivity().makeSnackBar("Unknown file type.")
            }
        }
    }

    /**
     * The database backup files the delete card offers, newest name first, the order `Array.sortDescending()` gave
     * the XML dialog. An empty list when the backup directory is missing or holds no file, where the card opened
     * no dialog.
     */
    private fun loadRealmBackupFiles(): List<RealmBackupFile> =
        File(EasyDiaryUtils.getApplicationDataDirectory(requireActivity()) + BACKUP_DB_DIRECTORY)
            .listFiles()
            ?.takeIf { it.isNotEmpty() }
            ?.sortedDescending()
            ?.map { file -> RealmBackupFile(file.name, file.lastModified()) }
            ?: emptyList()

    private fun deleteRealmBackupFiles(filenames: List<String>): Int =
        filenames.count { filename ->
            File(
                EasyDiaryUtils.getApplicationDataDirectory(
                    requireActivity(),
                ) + BACKUP_DB_DIRECTORY + filename,
            ).delete()
        }

    private fun createExportExcelUri() {
        setupLauncher(REQUEST_CODE_SAF_WRITE_XLS) {
            EasyDiaryUtils.writeFileWithSAF(
                DateUtils.getCurrentDateTime(DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH) + ".xls",
                MIME_TYPE_XLS,
                requestWriteFileWithSAF,
            )
        }
    }

    /**
     * Asks for the optional zip password of the database backup (`Backup diary`) before its destination is chosen.
     *
     * The value is kept in [pendingBackupPassword] until the write happens, because the location popup and the SAF
     * picker sit in between. A blank password is kept as null and produces the plain archive of previous versions.
     */
    private fun showDatabaseBackupPasswordDialog() {
        backupPasswordRequest =
            BackupPasswordRequest { password ->
                pendingBackupPassword = password
                showLocationSelectionPopup(
                    SettingLocalConstants.MODE_BACKUP,
                    getString(R.string.backup_internal_title),
                    getString(R.string.backup_internal_description),
                    getString(R.string.backup_external_title),
                    getString(R.string.backup_external_description),
                )
            }
    }

    /**
     * Opens the SAF destination picker of the full backup, carrying the password the dialog collected.
     * A null [password] backs up exactly as before, without encryption.
     */
    private fun launchFullBackupDestination(password: String?) {
        pendingBackupPassword = password
        setupLauncher(REQUEST_CODE_SAF_WRITE_ZIP) {
            EasyDiaryUtils.writeFileWithSAF(
                DateUtils.getCurrentDateTime(DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH) + ".zip",
                MIME_TYPE_ZIP,
                requestWriteFileWithSAF,
            )
        }
    }

    private fun exportFullBackupFile(uri: Uri?) {
        val password = pendingBackupPassword
        pendingBackupPassword = null
        lifecycleScope.launch {
            requireActivity().exportLegacyRealmFile()
            exportRoomData()
            BackupOperations
                .Builder(
                    requireActivity(),
                    uri.toString(),
                    WorkerConstants.WORK_MODE_BACKUP,
                    password,
                ).build()
                .apply {
                    continuation.enqueue()
                }
        }
    }

    /**
     * Routes a chosen full backup archive by what it holds, before any extraction starts.
     *
     * An archive without a password is recovered exactly as before. An encrypted one asks for its password first, so a
     * prompt that is cancelled or never answered cannot reach the recovery worker. A file that is not a full backup -
     * a broken zip, an unrelated archive, or the database-only archive of `Backup diary` - is reported as such instead
     * of starting a recovery that cannot restore anything.
     */
    private fun importFullBackupFile(uri: Uri?) {
        if (uri == null) return
        val zipHelper = ZipHelper(requireContext())
        lifecycleScope.launch {
            val status =
                withContext(Dispatchers.IO) {
                    zipHelper.inspectFullBackupArchive(uri)
                }
            if (!isAdded) return@launch
            when (status) {
                ZipHelper.ArchiveStatus.PLAIN -> enqueueFullRecovery(uri, null)
                ZipHelper.ArchiveStatus.ENCRYPTED ->
                    recoveryPasswordRequest =
                        RecoveryPasswordRequest(uri) { password ->
                            enqueueFullRecovery(uri, password)
                        }

                ZipHelper.ArchiveStatus.INVALID ->
                    requireActivity().makeSnackBar(getString(R.string.recovery_full_invalid_archive))
            }
        }
    }

    /**
     * Routes a chosen database backup by what it holds, before anything is imported.
     *
     * An archive without a password is imported exactly as before. An encrypted one asks for its password first, so a
     * prompt that is cancelled or never answered cannot touch the current data. A file that cannot be read as a zip is
     * reported as such instead of starting an import that would fail later.
     *
     * [file] is the archive of `Restore from internal storage`, which the importer reads from the file system; the
     * external entry point hands over the SAF [uri] alone.
     */
    private fun importDatabaseArchive(
        uri: Uri,
        file: File? = null,
    ) {
        val zipHelper = ZipHelper(requireContext())
        lifecycleScope.launch {
            val status =
                withContext(Dispatchers.IO) {
                    zipHelper.inspectArchive(uri)
                }
            if (!isAdded) return@launch
            when (status) {
                ZipHelper.ArchiveStatus.PLAIN -> executeDatabaseImport(uri, file, null)
                ZipHelper.ArchiveStatus.ENCRYPTED ->
                    recoveryPasswordRequest =
                        RecoveryPasswordRequest(uri) { password ->
                            executeDatabaseImport(uri, file, password)
                        }

                ZipHelper.ArchiveStatus.INVALID ->
                    requireActivity().makeSnackBar(getString(R.string.recovery_full_invalid_archive))
            }
        }
    }

    /**
     * Imports the database export of an archive [importDatabaseArchive] accepted, carrying the password that unlocked
     * it. A null [password] imports a plain archive, exactly as before.
     */
    private fun executeDatabaseImport(
        uri: Uri,
        file: File?,
        password: String?,
    ) {
        val activity = requireActivity()
        val successCallback: (String) -> Unit = { message ->
            activity.makeSnackBar(message)
            activity.refreshApp()
        }
        val failCallback: (String) -> Unit = { message -> activity.makeSnackBar(message) }
        // The import runs in the activity scope, as it did before this change, so leaving the settings screen does
        // not cancel a restore half way through.
        activity.lifecycleScope.launch {
            when (file) {
                null ->
                    activity.importRoomDataWithSAF(
                        uri = uri,
                        isMergeData = false,
                        successCallback = successCallback,
                        failCallback = failCallback,
                        password = password,
                    )

                else ->
                    activity.importRoomData(
                        file = file,
                        deleteImportedFile = false,
                        isMergeData = false,
                        successCallback = successCallback,
                        failCallback = failCallback,
                        password = password,
                    )
            }
        }
    }

    /**
     * Hands a chosen backup archive to the recovery worker, carrying the password that unlocked it.
     * A null [password] recovers a plain archive exactly as before.
     */
    private fun enqueueFullRecovery(
        uri: Uri,
        password: String?,
    ) {
        BackupOperations
            .Builder(
                requireActivity(),
                uri.toString(),
                WorkerConstants.WORK_MODE_RECOVERY,
                password,
            ).build()
            .apply {
                continuation.enqueue()
            }
    }

    private fun setupLauncher(
        taskFlag: Int,
        callback: () -> Unit,
    ) {
        this.taskFlag = taskFlag
        callback()
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private fun showLocationSelectionPopup(
        popupMode: Int,
        internalTitle: String,
        internalDescription: String,
        externalTitle: String,
        externalDescription: String,
    ) {
        var dialog: AlertDialog? = null
        val builder =
            AlertDialog.Builder(requireActivity()).apply {
                setNegativeButton(getString(android.R.string.cancel)) { _, _ ->
                    // Nothing is written when the destination is dismissed, so the typed password is dropped here.
                    pendingBackupPassword = null
                }
            }

        val popupView =
            PopupLocationSelectorBinding.inflate(layoutInflater).apply {
                modeInternalTitle.text = internalTitle
                modeInternalDescription.text = internalDescription
                modeExternalTitle.text = externalTitle
                modeExternalDescription.text = externalDescription

                root.setBackgroundColor(requireActivity().config.backgroundColor)
                modeInternal.setOnClickListener {
                    // The internal write consumes the password here; the external one keeps it until the SAF result.
                    val backupPassword = pendingBackupPassword
                    pendingBackupPassword = null
                    lifecycleScope.launch {
                        when (popupMode) {
                            SettingLocalConstants.MODE_BACKUP -> {
                                exportRoomData(password = backupPassword)
                            }

                            SettingLocalConstants.MODE_RECOVERY -> {
                                importRoomFile()
                            }
                        }
                        dialog?.dismiss()
                    }
                }
                modeExternal.setOnClickListener {
                    when (popupMode) {
                        SettingLocalConstants.MODE_BACKUP -> {
                            setupLauncher(REQUEST_CODE_SAF_WRITE_ROOM) {
                                EasyDiaryUtils.writeFileWithSAF(
                                    RoomConstants.DIARY_DB_NAME + "_" +
                                        DateUtils.getCurrentDateTime(
                                            "yyyyMMdd_HHmmss",
                                        ),
                                    MIME_TYPE_ZIP,
                                    requestWriteFileWithSAF,
                                )
                            }
                        }

                        SettingLocalConstants.MODE_RECOVERY -> {
                            setupLauncher(REQUEST_CODE_SAF_READ_ROOM) {
                                EasyDiaryUtils.readFileWithSAF(
                                    arrayOf(MIME_TYPE_ZIP),
                                    requestReadFileWithSAF,
                                )
                            }
                        }
                    }
                    dialog?.dismiss()
                }
            }
        requireActivity().run {
            updateDrawableColorInnerCardView(R.drawable.ic_delete)
            updateTextColors(popupView.root)
            initTextSize(popupView.root)
        }

        FontUtils.setFontsTypeface(requireActivity(), null, popupView.root, true)
        builder.setView(popupView.root)
        dialog =
            builder.create().apply {
                setOnCancelListener { pendingBackupPassword = null }
                requireActivity().updateAlertDialogWithIcon(
                    DialogMode.SETTING,
                    this,
                    null,
                    popupView.root,
                )
            }
    }
}
