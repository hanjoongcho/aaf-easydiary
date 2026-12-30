package me.blog.korn123.easydiary.fragments

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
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
import me.blog.korn123.easydiary.extensions.getExtension
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.updateFragmentUI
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
    private lateinit var requestFontPick: ActivityResultLauncher<Intent>
    private val settingsViewModel: SettingsViewModel by activityViewModels()

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestFontPick =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { activityResult ->
                requireActivity().run {
                    pauseLock()
                    if (activityResult.resultCode == Activity.RESULT_OK && activityResult.data != null) {
                        activityResult.data?.data?.let { uri ->
                            val fileName = EasyDiaryUtils.queryName(contentResolver, uri)
                            if (fileName.getExtension().equals("ttf", true)) {
                                Thread {
                                    val fontDestDir = File(EasyDiaryUtils.getApplicationDataDirectory(this) + USER_CUSTOM_FONTS_DIRECTORY)
                                    contentResolver.openInputStream(uri)?.use { inputStream ->
                                        File(fontDestDir, fileName).outputStream().use { fos ->
                                            inputStream.copyTo(fos)
                                        }
                                    }
                                    runOnUiThread {
                                        progressContainer.visibility = View.GONE
                                        showAlertDialog("${fileName.getBaseName()} font file is registered.", null)
                                    }
                                }.start()
                                progressContainer.visibility = View.VISIBLE
                            } else {
                                showAlertDialog(
                                    "$fileName is not ttf file.",
                                    null,
                                    null,
                                    DialogMode.INFO,
                                    false,
                                    getString(R.string.add_ttf_fonts_title),
                                )
                            }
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
     * Fires an intent to spin up the "file chooser" UI and select an image.
     */
    private fun performFileSearch() {
        val intent =
            Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
            }

        requestFontPick.launch(intent)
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
                if (fontName.getExtension().equals("ttf", ignoreCase = true)) {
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
}
