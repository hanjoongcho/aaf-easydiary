package me.blog.korn123.easydiary.fragments

import android.app.Activity
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.BaseSettingsActivity
import me.blog.korn123.easydiary.activities.SettingsActivity
import me.blog.korn123.easydiary.databinding.FragmentSettingsFontBinding
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.getBaseName
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.helper.TtfFontFiles
import me.blog.korn123.easydiary.helper.USER_CUSTOM_FONTS_DIRECTORY
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.FontSettingDialog
import me.blog.korn123.easydiary.presentation.settings.components.FontSettingItem
import me.blog.korn123.easydiary.presentation.settings.components.FontSize
import me.blog.korn123.easydiary.presentation.settings.components.LineSpacing
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCard
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.io.File

class SettingsFontFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentSettingsFontBinding
    private lateinit var progressContainer: ConstraintLayout
    private lateinit var requestFontPick: ActivityResultLauncher<Array<String>>
    private val settingsViewModel: SettingsViewModel by activityViewModels()

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestFontPick =
            registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                requireActivity().run {
                    pauseLock()
                    uri?.let { selectedUri ->
                        val fileName = EasyDiaryUtils.queryName(contentResolver, selectedUri)
                        if (TtfFontFiles.isTtfFileName(fileName)) {
                            val fontDestDir = File(EasyDiaryUtils.getApplicationDataDirectory(this) + USER_CUSTOM_FONTS_DIRECTORY)
                            val existingNames = TtfFontFiles.findExistingNames(fontDestDir.list()?.toList().orEmpty(), fileName)
                            if (existingNames.isEmpty()) {
                                registerFont(this, selectedUri, fileName, existingNames)
                            } else {
                                showAlertDialog(
                                    getString(R.string.add_ttf_fonts_overwrite_confirm, fileName.getBaseName()),
                                    { _, _ -> registerFont(this, selectedUri, fileName, existingNames) },
                                    { _, _ -> makeToast(getString(R.string.setting_change_canceled)) },
                                    DialogMode.DEFAULT,
                                )
                            }
                        } else {
                            makeToast(getString(R.string.add_ttf_fonts_not_ttf, fileName))
                        }
                    }
                }
            }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSettingsFontBinding.inflate(layoutInflater)
        return binding.root
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        // The cards scroll under the translucent bottom navigation bar and stop above it at the end, the way the diary
        // reading body does; the scroll view keeps clipToPadding="false" for that.
        binding.root.applyBottomNavigationPadding()
        progressContainer = (requireActivity() as BaseSettingsActivity).getProgressContainer()
        updateFragmentUI(binding.root)

        binding.composeView.setContent {
            AppTheme {
                var showFontSettingDialog by remember { mutableStateOf(false) }
                val configuration = LocalConfiguration.current
                FlowRow(
                    maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 1 else 2,
                    modifier = Modifier,
                ) {
                    val settingCardModifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)

                    val enableCardViewPolicy: Boolean by settingsViewModel.enableCardViewPolicy.collectAsState()
                    val fontSize: Float by settingsViewModel.fontSize.collectAsState()
                    val lineSpacingScaleFactor: Float by settingsViewModel.lineSpacingScaleFactor.collectAsState()
                    val fontFamily: FontFamily? by settingsViewModel.fontFamily.collectAsState()
                    val fontSettingDescription: String by settingsViewModel.fontSettingDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.font_setting),
                        description = fontSettingDescription,
                        fontSize = fontSize,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        showFontSettingDialog = true
                    }

                    LineSpacing(
                        title = "${getString(R.string.font_line_spacing)} $lineSpacingScaleFactor",
                        description = getString(R.string.font_line_spacing_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) { progressFloat ->
                        setFontsStyle()
                        settingsViewModel.setLineSpacingScaleFactor(progressFloat)
                    }

                    FontSize(
                        title = getString(R.string.font_size_title),
                        description = getString(R.string.font_size_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                        callback = { fontSizeSp ->
                            setFontsStyle()
                            settingsViewModel.setFontSize(fontSizeSp)
                        },
                    )

                    SimpleCard(
                        title = getString(R.string.add_ttf_fonts_title),
                        description = getString(R.string.add_ttf_fonts_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        performFileSearch()
                    }

                    var boldStyleEnable by remember { mutableStateOf(requireContext().config.boldStyleEnable) }
                    SwitchCard(
                        title = getString(R.string.bold_style_option_title),
                        description = getString(R.string.bold_style_option_summary),
                        modifier = settingCardModifier,
                        isOn = boldStyleEnable,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        requireActivity().run {
                            boldStyleEnable = boldStyleEnable.not()
                            config.boldStyleEnable = boldStyleEnable
                        }
                    }

                    SettingsBottomSpacer()
                }

                if (showFontSettingDialog) {
                    val fontItems = remember { buildFontSettingItems() }
                    FontSettingDialog(
                        fonts = fontItems,
                        selectedFontName = requireActivity().config.settingFontName,
                        onFontSelect = { item ->
                            applyFontSetting(item.fontName)
                            showFontSettingDialog = false
                        },
                        onDismissRequest = { showFontSettingDialog = false },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateFragmentUI(binding.root)
        initPreference()
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/

    /**
     * Opens the SAF document picker (the system file picker) limited to the TTF MIME types and generic binary.
     * A picked file is still checked for a `.ttf` extension in the result callback.
     */
    private fun performFileSearch() {
        requestFontPick.launch(TtfFontFiles.PICKER_MIME_TYPES)
    }

    /**
     * Copies the picked TTF document into the app's font folder on a background thread and reports the result
     * with a toast. [existingNames] holds the folder entries that already spell [fileName] ignoring letter case;
     * when the copy succeeds, entries stored under another spelling (`font.ttf` for `Font.ttf`) are removed too so
     * the font stays listed once.
     *
     * The copy goes to a temporary file in the font folder first (`TEMP_FONT_PREFIX` + `TEMP_FONT_SUFFIX`, which
     * is not `.ttf`, so a leftover is never listed as a font) and then replaces the destination with
     * [File.renameTo]. Both files sit on the same filesystem, so the rename is one atomic POSIX `rename(2)` that
     * swaps the directory entry: a font already loaded and mapped by the runtime keeps its old inode instead of
     * seeing its bytes truncated in place (which could crash with `SIGBUS` or show broken glyphs), and a copy that
     * fails partway never deletes the file already stored under the same name. On any failure only the temporary
     * file is removed.
     */
    private fun registerFont(activity: Activity, selectedUri: Uri, fileName: String, existingNames: List<String>) {
        val registeredMessage = activity.getString(R.string.add_ttf_fonts_registered, fileName.getBaseName())
        val failedMessage = activity.getString(R.string.add_ttf_fonts_register_failed, fileName.getBaseName())
        progressContainer.visibility = View.VISIBLE
        Thread {
            val fontDestDir = File(EasyDiaryUtils.getApplicationDataDirectory(activity) + USER_CUSTOM_FONTS_DIRECTORY)
            val destFile = File(fontDestDir, fileName)
            var tempFile: File? = null
            val replaced =
                try {
                    if (fontDestDir.isDirectory || fontDestDir.mkdirs()) {
                        val temp = File.createTempFile(TEMP_FONT_PREFIX, TEMP_FONT_SUFFIX, fontDestDir)
                        tempFile = temp
                        val copied =
                            activity.contentResolver.openInputStream(selectedUri)?.use { inputStream ->
                                temp.outputStream().use { fos ->
                                    inputStream.copyTo(fos)
                                    fos.flush()
                                }
                                true
                            } == true
                        copied && temp.renameTo(destFile)
                    } else {
                        false
                    }
                } catch (_: Throwable) {
                    false
                }
            if (replaced) {
                existingNames.filter { it != fileName }.forEach { File(fontDestDir, it).delete() }
            } else {
                tempFile?.delete()
            }
            activity.runOnUiThread {
                progressContainer.visibility = View.GONE
                activity.makeToast(if (replaced) registeredMessage else failedMessage)
            }
        }.start()
    }

    private fun initPreference() {
        binding.run {
            settingsViewModel.setLineSpacingScaleFactor(requireActivity().config.lineSpacingScaleFactor)
            settingsViewModel.setFontFamily(FontUtils.getComposeFontFamily(requireContext()))
            settingsViewModel.updateFontSettingDescription()
        }
    }

    private fun buildFontSettingItems(): List<FontSettingItem> {
        val activity = requireActivity()
        EasyDiaryUtils.initWorkingDirectory(activity)
        val fontNameArray = resources.getStringArray(R.array.pref_list_fonts_title)
        val fontPathArray = resources.getStringArray(R.array.pref_list_fonts_values)
        return buildList {
            for (i in fontNameArray.indices) {
                add(FontSettingItem(fontNameArray[i], fontPathArray[i]))
            }
            val fontDir = File(EasyDiaryUtils.getApplicationDataDirectory(activity) + USER_CUSTOM_FONTS_DIRECTORY)
            fontDir.list()?.forEach { fontName ->
                if (TtfFontFiles.isTtfFileName(fontName)) {
                    add(FontSettingItem(fontName.getBaseName(), fontName))
                }
            }
        }
    }

    private fun applyFontSetting(fontName: String) {
        requireActivity().run {
            config.settingFontName = fontName
            FontUtils.setCommonTypeface(this)
            initPreference()
            setFontsStyle()
            (this as SettingsActivity).run {
                pauseLock()
                updateUI()
            }
        }
    }

    private fun setFontsStyle() {
        FontUtils.setFontsTypeface(requireActivity(), null, binding.root)
    }

    companion object {
        private const val TEMP_FONT_PREFIX = ".font_tmp_"
        private const val TEMP_FONT_SUFFIX = ".tmp"
    }
}
