package me.blog.korn123.easydiary.fragments

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ListView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.RealmFileItemAdapter
import me.blog.korn123.easydiary.adapters.SimpleCheckboxAdapter
import me.blog.korn123.easydiary.databinding.DialogBackupPasswordBinding
import me.blog.korn123.easydiary.databinding.DialogRecoveryPasswordBinding
import me.blog.korn123.easydiary.databinding.FragmentSettingsBackupLocalBinding
import me.blog.korn123.easydiary.databinding.PopupLocationSelectorBinding
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.UriFileType
import me.blog.korn123.easydiary.extensions.checkPermission
import me.blog.korn123.easydiary.extensions.classifyUriByExtension
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.confirmExternalStoragePermission
import me.blog.korn123.easydiary.extensions.exportLegacyRealmFile
import me.blog.korn123.easydiary.extensions.exportRoomData
import me.blog.korn123.easydiary.extensions.exportRoomDataWithSAF
import me.blog.korn123.easydiary.extensions.importRoomData
import me.blog.korn123.easydiary.extensions.importRoomDataWithSAF
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.refreshApp
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.updateAlertDialog
import me.blog.korn123.easydiary.extensions.updateAlertDialogWithIcon
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.helper.BACKUP_DB_DIRECTORY
import me.blog.korn123.easydiary.helper.DateUtilConstants
import me.blog.korn123.easydiary.helper.EXTERNAL_STORAGE_PERMISSIONS
import me.blog.korn123.easydiary.helper.MIME_TYPE_XLS
import me.blog.korn123.easydiary.helper.MIME_TYPE_ZIP
import me.blog.korn123.easydiary.helper.REQUEST_CODE_EXTERNAL_STORAGE_WITH_DELETE_REALM
import me.blog.korn123.easydiary.helper.REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_FULL_BACKUP
import me.blog.korn123.easydiary.helper.REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_REALM
import me.blog.korn123.easydiary.helper.REQUEST_CODE_EXTERNAL_STORAGE_WITH_IMPORT_REALM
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
    private lateinit var requestExternalStoragePermissionLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var requestWriteFileWithSAF: ActivityResultLauncher<Intent>
    private lateinit var requestReadFileWithSAF: ActivityResultLauncher<Intent>
    private var taskFlag = 0
    private var pendingBackupPassword: String? = null
    private val diaryViewModel: DiaryViewModel by activityViewModels()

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
                    if (it.resultCode == Activity.RESULT_OK && it.data != null &&
                        checkPermission(
                            EXTERNAL_STORAGE_PERMISSIONS,
                        )
                    ) {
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

        requestExternalStoragePermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                requireActivity().run {
                    pauseLock()
                    if (checkPermission(EXTERNAL_STORAGE_PERMISSIONS)) {
                        when (taskFlag) {
                            REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_REALM -> {
                                showDatabaseBackupPasswordDialog()
                            }

                            REQUEST_CODE_EXTERNAL_STORAGE_WITH_IMPORT_REALM -> {
                                showLocationSelectionPopup(
                                    SettingLocalConstants.MODE_RECOVERY,
                                    getString(R.string.recovery_internal_title),
                                    getString(R.string.recovery_internal_description),
                                    getString(R.string.recovery_external_title),
                                    getString(R.string.recovery_external_description),
                                )
                            }

                            REQUEST_CODE_EXTERNAL_STORAGE_WITH_DELETE_REALM -> {
                                deleteRealmFile()
                            }

                            REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_FULL_BACKUP -> {
                                showBackupPasswordDialog { password -> launchFullBackupDestination(password) }
                            }
                        }
                    } else {
                        makeSnackBar(
                            requireActivity().findViewById(android.R.id.content),
                            getString(R.string.guide_message_3),
                        )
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
        updateFragmentUI(binding.root)

        binding.composeView.setContent {
            AppTheme {
                val configuration = LocalConfiguration.current
                FlowRow(
                    maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 1 else 2,
                    modifier = Modifier,
                ) {
                    val settingCardModifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)

                    SimpleCard(
                        title = getString(R.string.export_realm_title),
                        description = getString(R.string.export_realm_description),
                        modifier = settingCardModifier,
                    ) {
                        when (requireActivity().checkPermission(EXTERNAL_STORAGE_PERMISSIONS)) {
                            true -> {
                                showDatabaseBackupPasswordDialog()
                            }

                            false -> {
                                setupLauncher(REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_REALM) {
                                    requireActivity().confirmExternalStoragePermission(
                                        EXTERNAL_STORAGE_PERMISSIONS,
                                        requestExternalStoragePermissionLauncher,
                                    )
                                }
                            }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.import_realm_title),
                        description = getString(R.string.import_realm_description),
                        modifier = settingCardModifier,
                    ) {
                        when (requireActivity().checkPermission(EXTERNAL_STORAGE_PERMISSIONS)) {
                            true -> {
                                showLocationSelectionPopup(
                                    SettingLocalConstants.MODE_RECOVERY,
                                    getString(R.string.recovery_internal_title),
                                    getString(R.string.recovery_internal_description),
                                    getString(R.string.recovery_external_title),
                                    getString(R.string.recovery_external_description),
                                )
                            }

                            false -> {
                                setupLauncher(REQUEST_CODE_EXTERNAL_STORAGE_WITH_IMPORT_REALM) {
                                    requireActivity().confirmExternalStoragePermission(
                                        EXTERNAL_STORAGE_PERMISSIONS,
                                        requestExternalStoragePermissionLauncher,
                                    )
                                }
                            }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.delete_realm_title),
                        description = getString(R.string.delete_realm_description),
                        modifier = settingCardModifier,
                    ) {
                        when (requireActivity().checkPermission(EXTERNAL_STORAGE_PERMISSIONS)) {
                            true -> {
                                deleteRealmFile()
                            }

                            false -> {
                                setupLauncher(REQUEST_CODE_EXTERNAL_STORAGE_WITH_DELETE_REALM) {
                                    requireActivity().confirmExternalStoragePermission(
                                        EXTERNAL_STORAGE_PERMISSIONS,
                                        requestExternalStoragePermissionLauncher,
                                    )
                                }
                            }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.export_full_backup_title),
                        description = getString(R.string.export_full_backup_description),
                        modifier = settingCardModifier,
                    ) {
                        when (requireActivity().checkPermission(EXTERNAL_STORAGE_PERMISSIONS)) {
                            true -> {
                                showBackupPasswordDialog { password -> launchFullBackupDestination(password) }
                            }

                            false -> {
                                setupLauncher(REQUEST_CODE_EXTERNAL_STORAGE_WITH_EXPORT_FULL_BACKUP) {
                                    requireActivity().confirmExternalStoragePermission(
                                        EXTERNAL_STORAGE_PERMISSIONS,
                                        requestExternalStoragePermissionLauncher,
                                    )
                                }
                            }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.import_full_backup_title),
                        description = getString(R.string.import_full_backup_description),
                        modifier = settingCardModifier,
                    ) {
                        setupLauncher(REQUEST_CODE_SAF_READ_ZIP) {
                            EasyDiaryUtils.readFileWithSAF(MIME_TYPE_ZIP, requestReadFileWithSAF)
                        }
                    }

                    SettingsBottomSpacer()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFragmentUI(binding.root)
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
        files?.let {
            when (it.isNotEmpty()) {
                true -> {
                    var alertDialog: AlertDialog? = null
                    val builder = AlertDialog.Builder(requireActivity())
                    builder.setNegativeButton(getString(android.R.string.cancel), null)

                    val realmFiles: ArrayList<HashMap<String, String>> = arrayListOf()
                    it.sortDescending()
                    it.forEach { file ->
                        val itemInfo =
                            hashMapOf(
                                "name" to file.name,
                                "createdTime" to Date(file.lastModified()).toString(),
                            )
                        realmFiles.add(itemInfo)
                    }

                    val inflater =
                        requireActivity().getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
                    val rootView = inflater.inflate(R.layout.dialog_realm_files, null)
                    val listView = rootView.findViewById<ListView>(R.id.files)
                    val adapter =
                        RealmFileItemAdapter(
                            requireActivity(),
                            R.layout.item_realm_file,
                            realmFiles,
                        )
                    listView.adapter = adapter
                    listView.onItemClickListener =
                        AdapterView.OnItemClickListener { parent, _, position, _ ->
                            val itemInfo =
                                parent.adapter.getItem(position) as? Map<*, *>

                            val fileName = (itemInfo?.get("name") as? String) ?: String.EMPTY
                            when (classifyUriByExtension(fileName)) {
                                UriFileType.ROOM -> {
                                    val srcFile =
                                        File(
                                            EasyDiaryUtils.getApplicationDataDirectory(
                                                requireActivity(),
                                            ) + BACKUP_DB_DIRECTORY + fileName,
                                        )
                                    // The list is closed here so the password prompt of an encrypted archive is
                                    // not left behind a dialog that no longer applies to the file being restored.
                                    alertDialog?.cancel()
                                    importDatabaseArchive(Uri.fromFile(srcFile), srcFile)
                                }

                                UriFileType.UNKNOWN -> {
                                    alertDialog?.cancel()
                                    requireActivity().makeSnackBar("Unknown file type.")
                                }
                            }
                        }

                    alertDialog =
                        builder.create().apply {
                            requireActivity().updateAlertDialogWithIcon(
                                DialogMode.SETTING,
                                this,
                                null,
                                rootView,
                                "${getString(R.string.open_realm_file_title)} (Total: ${it.size})",
                            )
                        }
                }

                false -> {}
            }
        }
    }

    private fun deleteRealmFile() {
        val files =
            File(EasyDiaryUtils.getApplicationDataDirectory(requireActivity()) + BACKUP_DB_DIRECTORY).listFiles()
        files?.let {
            when (it.isNotEmpty()) {
                true -> {
                    val realmInfoList: ArrayList<SimpleCheckboxAdapter.SimpleCheckbox> =
                        arrayListOf()
                    val builder = AlertDialog.Builder(requireActivity())
                    builder.setCancelable(false)
                    builder.setPositiveButton(getString(R.string.delete)) { _, _ -> }
                    builder.setNegativeButton(getString(android.R.string.cancel), null)

                    it.sortDescending()
                    it.forEach { file ->
                        realmInfoList.add(
                            SimpleCheckboxAdapter.SimpleCheckbox(
                                file.name,
                                Date(file.lastModified()).toString(),
                            ),
                        )
                    }

                    val inflater =
                        requireActivity().getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
                    val rootView = inflater.inflate(R.layout.dialog_delete_realm_files, null)
                    val recyclerView = rootView.findViewById<RecyclerView>(R.id.files)

                    val gridLayoutManager =
                        androidx.recyclerview.widget.GridLayoutManager(requireActivity(), 1)

                    recyclerView.apply {
                        adapter = SimpleCheckboxAdapter(requireActivity(), realmInfoList)
                        layoutManager = gridLayoutManager
                    }

                    builder.create().apply {
                        requireActivity().updateAlertDialog(
                            this,
                            null,
                            rootView,
                            "${getString(R.string.delete_realm_title)} (Total: ${it.size})",
                        )
                        getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                            val checkedList = mutableListOf<String>()
                            realmInfoList.forEach { item ->
                                if (item.isChecked) checkedList.add(item.title)
                            }
                            requireActivity().showAlertDialog(
                                getString(R.string.delete_confirm),
                                { _, _ ->
                                    checkedList.map { filename ->
                                        File(
                                            EasyDiaryUtils.getApplicationDataDirectory(
                                                requireActivity(),
                                            ) + BACKUP_DB_DIRECTORY + filename,
                                        ).delete()
                                    }
                                    this.dismiss()
                                },
                                { _, _ -> },
                                DialogMode.WARNING,
                                true,
                                getString(R.string.delete),
                                getString(R.string.delete),
                            )
                        }
                    }
                }

                false -> {}
            }
        }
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
     * Asks for the optional zip password of a backup before the destination is chosen, and hands the answer to
     * [onConfirmed].
     *
     * An empty pair of fields is handed over as null, which keeps the plain archive the app has always produced. A
     * password has to be typed twice the same, because an archive whose password nobody knows can never be opened
     * again: two different values keep the dialog open and write nothing. Cancelling the dialog writes nothing at all.
     */
    private fun showBackupPasswordDialog(onConfirmed: (String?) -> Unit) {
        var alertDialog: AlertDialog? = null
        val dialogBinding = DialogBackupPasswordBinding.inflate(layoutInflater)

        val confirm =
            {
                val password = dialogBinding.editPassword.text?.toString().orEmpty()
                val confirmPassword = dialogBinding.editPasswordConfirm.text?.toString().orEmpty()
                when {
                    password.isEmpty() && confirmPassword.isEmpty() -> {
                        alertDialog?.dismiss()
                        onConfirmed(null)
                    }

                    password == confirmPassword -> {
                        alertDialog?.dismiss()
                        onConfirmed(password)
                    }

                    else -> {
                        dialogBinding.textMismatch.visibility = View.VISIBLE
                    }
                }
            }

        val clearMismatchMessage =
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int,
                ) {}

                override fun afterTextChanged(s: Editable?) {
                    dialogBinding.textMismatch.visibility = View.GONE
                }
            }

        dialogBinding.root.run {
            setBackgroundColor(requireActivity().config.backgroundColor)
            requireActivity().initTextSize(this)
            requireActivity().updateTextColors(this)
            requireActivity().updateAppViews(this)
            FontUtils.setFontsTypeface(requireActivity(), null, this, true)
        }
        dialogBinding.textMismatch.setTextColor(requireActivity().config.primaryColor)
        dialogBinding.editPassword.addTextChangedListener(clearMismatchMessage)
        dialogBinding.editPasswordConfirm.addTextChangedListener(clearMismatchMessage)
        dialogBinding.editPassword.setOnEditorActionListener { _, actionId, _ ->
            when (actionId) {
                EditorInfo.IME_ACTION_NEXT -> {
                    dialogBinding.editPasswordConfirm.requestFocus()
                    true
                }

                else -> false
            }
        }
        dialogBinding.editPasswordConfirm.setOnEditorActionListener { _, actionId, _ ->
            when (actionId) {
                EditorInfo.IME_ACTION_DONE -> {
                    confirm()
                    true
                }

                else -> false
            }
        }

        val builder =
            AlertDialog.Builder(requireActivity()).apply {
                setPositiveButton(getString(R.string.backup_full_password_continue), null)
                setNegativeButton(getString(android.R.string.cancel), null)
            }
        alertDialog =
            builder.create().apply {
                requireActivity().updateAlertDialog(
                    this,
                    null,
                    dialogBinding.root,
                    getString(R.string.backup_full_password_title),
                )
                getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { confirm() }
            }
    }

    /**
     * Asks for the optional zip password of the database backup (`Backup diary`) before its destination is chosen.
     *
     * The value is kept in [pendingBackupPassword] until the write happens, because the location popup and the SAF
     * picker sit in between. A blank password is kept as null and produces the plain archive of previous versions.
     */
    private fun showDatabaseBackupPasswordDialog() {
        showBackupPasswordDialog { password ->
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
     * Routes a chosen backup archive by what it holds, before any extraction starts.
     *
     * An archive without a password is imported exactly as before. An encrypted one asks for its password first, so a
     * prompt that is cancelled or never answered cannot reach the recovery worker. A file that cannot be read as a zip
     * is reported as such instead of starting a recovery that would fail later.
     */
    private fun importFullBackupFile(uri: Uri?) {
        if (uri == null) return
        val zipHelper = ZipHelper(requireContext())
        lifecycleScope.launch {
            val status =
                withContext(Dispatchers.IO) {
                    zipHelper.inspectArchive(uri)
                }
            if (!isAdded) return@launch
            when (status) {
                ZipHelper.ArchiveStatus.PLAIN -> enqueueFullRecovery(uri, null)
                ZipHelper.ArchiveStatus.ENCRYPTED -> showRecoveryPasswordDialog(uri) { password -> enqueueFullRecovery(uri, password) }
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
                    showRecoveryPasswordDialog(uri) { password ->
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
     * Asks for the password of an encrypted backup archive before anything is imported or extracted.
     *
     * The password is checked against the archive while the dialog stays open, so a typo never starts a recovery and
     * the user can simply correct it. Cancelling the prompt leaves the current data untouched, because [onConfirmed]
     * is reached only with a password the archive accepted.
     *
     * The dialog is shared by `[BETA] Recover full data` and `Recover diary`, whose archives are written with the same
     * AES-256 entry and read by the same [ZipHelper], so the wording of the existing strings fits both.
     */
    private fun showRecoveryPasswordDialog(
        uri: Uri,
        onConfirmed: (String) -> Unit,
    ) {
        var alertDialog: AlertDialog? = null
        val dialogBinding = DialogRecoveryPasswordBinding.inflate(layoutInflater)
        var isVerifying = false
        var isCancelled = false

        fun showError(messageResId: Int) {
            dialogBinding.textInvalidPassword.setText(messageResId)
            dialogBinding.textInvalidPassword.visibility = View.VISIBLE
        }

        val submit: () -> Unit =
            {
                val password = dialogBinding.editPassword.text?.toString().orEmpty()
                when {
                    isVerifying -> {}

                    password.isEmpty() -> {
                        showError(R.string.recovery_full_password_empty)
                    }

                    else -> {
                        isVerifying = true
                        val currentDialog = alertDialog
                        currentDialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = false
                        val zipHelper = ZipHelper(requireContext())
                        lifecycleScope.launch {
                            val status =
                                withContext(Dispatchers.IO) {
                                    zipHelper.verifyPassword(uri, password)
                                }
                            isVerifying = false
                            if (isCancelled) return@launch
                            currentDialog?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
                            when (status) {
                                ZipHelper.PasswordStatus.CORRECT -> {
                                    currentDialog?.dismiss()
                                    if (isAdded) onConfirmed(password)
                                }

                                ZipHelper.PasswordStatus.WRONG -> {
                                    showError(R.string.recovery_full_password_wrong)
                                }

                                ZipHelper.PasswordStatus.INVALID_ARCHIVE -> {
                                    currentDialog?.dismiss()
                                    activity?.let { it.makeSnackBar(it.getString(R.string.recovery_full_invalid_archive)) }
                                }
                            }
                        }
                    }
                }
            }

        val clearErrorMessage =
            object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int,
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int,
                ) {}

                override fun afterTextChanged(s: Editable?) {
                    dialogBinding.textInvalidPassword.visibility = View.GONE
                }
            }

        dialogBinding.root.run {
            setBackgroundColor(requireActivity().config.backgroundColor)
            requireActivity().initTextSize(this)
            requireActivity().updateTextColors(this)
            requireActivity().updateAppViews(this)
            FontUtils.setFontsTypeface(requireActivity(), null, this, true)
        }
        dialogBinding.textInvalidPassword.setTextColor(requireActivity().config.primaryColor)
        dialogBinding.editPassword.addTextChangedListener(clearErrorMessage)
        dialogBinding.editPassword.setOnEditorActionListener { _, actionId, _ ->
            when (actionId) {
                EditorInfo.IME_ACTION_DONE -> {
                    submit()
                    true
                }

                else -> false
            }
        }

        val builder =
            AlertDialog.Builder(requireActivity()).apply {
                setPositiveButton(getString(R.string.recovery_full_password_continue), null)
                setNegativeButton(getString(android.R.string.cancel), null)
            }
        alertDialog =
            builder.create().apply {
                requireActivity().updateAlertDialog(
                    this,
                    null,
                    dialogBinding.root,
                    getString(R.string.recovery_full_password_title),
                )
                getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { submit() }
                getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                    isCancelled = true
                    dismiss()
                }
                setOnCancelListener { isCancelled = true }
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
