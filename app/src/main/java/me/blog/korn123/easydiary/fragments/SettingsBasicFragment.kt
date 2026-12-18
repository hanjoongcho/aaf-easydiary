package me.blog.korn123.easydiary.fragments

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ListView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.CustomizationActivity
import me.blog.korn123.easydiary.activities.EasyDiaryActivity
import me.blog.korn123.easydiary.adapters.OptionItemAdapter
import me.blog.korn123.easydiary.databinding.FragmentSettingsBasicBinding
import me.blog.korn123.easydiary.enums.DateTimeFormat
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.TimeFormatMode
import me.blog.korn123.easydiary.extensions.acquireGPSPermissions
import me.blog.korn123.easydiary.extensions.applyAppLanguage
import me.blog.korn123.easydiary.extensions.canPostNotifications
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.hasGPSPermissions
import me.blog.korn123.easydiary.extensions.isFossFlavor
import me.blog.korn123.easydiary.extensions.isLocationEnabled
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.openAppNotificationSettings
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.photoHighlightManager
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.startMainActivityWithClearTask
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.updateAlertDialogWithIcon
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.helper.CALENDAR_SORTING_ASC
import me.blog.korn123.easydiary.helper.CALENDAR_SORTING_DESC
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_MONDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SATURDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SUNDAY
import me.blog.korn123.easydiary.helper.PERMISSION_POST_NOTIFICATIONS
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.RadioGroupCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCardTodo
import me.blog.korn123.easydiary.presentation.tagmanagement.TagManagementActivity
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.widgets.DiaryMainWidget
import java.text.SimpleDateFormat

class SettingsBasicFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentSettingsBasicBinding
    private lateinit var requestLocationSourceLauncher: ActivityResultLauncher<Intent>
    private val settingsViewModel: SettingsViewModel by activityViewModels()

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestLocationSourceLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                requireActivity().run {
                    pauseLock()
                    when (isLocationEnabled()) {
                        true -> {
                            config.enableLocationInfo = true
                            settingsViewModel.setEnableLocationInfo(true)
                            makeSnackBar("GPS provider setting is activated!!!")
                        }

                        false -> {
                            makeSnackBar("The request operation did not complete normally.")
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
        binding = FragmentSettingsBasicBinding.inflate(layoutInflater)
        return binding.root
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        if (requireActivity().isFossFlavor()) settingsViewModel.setEnableReviewFlowVisible(false)

        updateFragmentUI(binding.root)
        initPreference()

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

                    val enableCardViewPolicy: Boolean by settingsViewModel.enableCardViewPolicy.collectAsState()
                    val enableReviewFlowVisible: Boolean by settingsViewModel.enableReviewFlowVisible.collectAsState()
                    val fontFamily: FontFamily? by settingsViewModel.fontFamily.collectAsState()

                    SimpleCard(
                        title = getString(R.string.setting_primary_color_title),
                        description = getString(R.string.setting_primary_color_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireActivity(), CustomizationActivity::class.java),
                        )
                    }

                    var enableMarkdown by remember { mutableStateOf(requireContext().config.enableMarkdown) }
                    SwitchCard(
                        title = getString(R.string.markdown_setting_title),
                        description = getString(R.string.markdown_setting_summary),
                        modifier = settingCardModifier,
                        isOn = enableMarkdown,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableMarkdown = enableMarkdown.not()
                            config.enableMarkdown = enableMarkdown
                        }
                    }

                    var enableKeyboardIncognito by remember { mutableStateOf(requireContext().config.enableKeyboardIncognito) }
                    SwitchCard(
                        title = getString(R.string.keyboard_incognito_setting_title),
                        description = getString(R.string.keyboard_incognito_setting_summary),
                        modifier = settingCardModifier,
                        isOn = enableKeyboardIncognito,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableKeyboardIncognito = enableKeyboardIncognito.not()
                            config.enableKeyboardIncognito = enableKeyboardIncognito
                        }
                    }

                    val enableShakeDetector: Boolean by settingsViewModel.enableShakeDetector.collectAsState()
                    SwitchCard(
                        title = getString(R.string.quick_setting_title),
                        description = getString(R.string.quick_setting_summary),
                        modifier = settingCardModifier,
                        isOn = enableShakeDetector,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            config.enableShakeDetector = enableShakeDetector.not()
                            settingsViewModel.setEnableShakeDetector(config.enableShakeDetector)
                            // The host activity listens for shakes itself, so start or stop it here instead of waiting
                            // for its next resume.
                            (this as? EasyDiaryActivity)?.updateShakeDetectorState()
                        }
                    }

                    var enablePhotoHighlightInDiaryMain by remember { mutableStateOf(requireContext().config.enablePhotoHighlightInDiaryMain) }
                    SwitchCard(
                        title = getString(R.string.enable_photo_highlight_diary_main_title),
                        description = getString(R.string.enable_photo_highlight_description),
                        modifier = settingCardModifier,
                        isOn = enablePhotoHighlightInDiaryMain,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enablePhotoHighlightInDiaryMain = enablePhotoHighlightInDiaryMain.not()
                            config.enablePhotoHighlightInDiaryMain = enablePhotoHighlightInDiaryMain
                            // The banner draws from a cached scan, so switching it on has to drop that scan: a result
                            // cached while it was off, or before this entry existed, would otherwise stand until the
                            // next process (issue #399).
                            photoHighlightManager.invalidateCache()
                        }
                    }

                    var enablePhotoHighlightInDashboard by remember { mutableStateOf(requireContext().config.enablePhotoHighlightInDashboard) }
                    SwitchCard(
                        title = getString(R.string.enable_photo_highlight_dashboard_title),
                        description = getString(R.string.enable_photo_highlight_description),
                        modifier = settingCardModifier,
                        isOn = enablePhotoHighlightInDashboard,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enablePhotoHighlightInDashboard = enablePhotoHighlightInDashboard.not()
                            config.enablePhotoHighlightInDashboard = enablePhotoHighlightInDashboard
                            photoHighlightManager.invalidateCache()
                        }
                    }

                    var enableTaskSymbolTopOrder by remember { mutableStateOf(requireContext().config.enableTaskSymbolTopOrder) }
                    SwitchCardTodo(
                        title = getString(R.string.task_symbol_top_order_title),
                        description = getString(R.string.task_symbol_top_order_description),
                        modifier = settingCardModifier,
                        isOn = enableTaskSymbolTopOrder,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        enableTaskSymbolTopOrder = enableTaskSymbolTopOrder.not()
                        config.enableTaskSymbolTopOrder = enableTaskSymbolTopOrder
                    }

                    var enableTaskOverdueNotification by remember { mutableStateOf(requireContext().config.enableTaskOverdueNotification) }
                    SwitchCardTodo(
                        title = getString(R.string.task_overdue_notification_title),
                        description = getString(R.string.task_overdue_notification_description),
                        modifier = settingCardModifier,
                        isOn = enableTaskOverdueNotification,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        when (enableTaskOverdueNotification) {
                            true -> {
                                enableTaskOverdueNotification = false
                                config.enableTaskOverdueNotification = false
                            }

                            // The setting is stored once Android lets the app post a notification, because a notice
                            // posted without the permission is dropped by the system without a word: a switch that was
                            // already on would stand for reminders that never arrive.
                            false ->
                                requestNotificationPermission {
                                    enableTaskOverdueNotification = true
                                    config.enableTaskOverdueNotification = true
                                }
                        }
                    }

                    SimpleCard(
                        title = getString(R.string.tag_management_title),
                        description = getString(R.string.tag_management_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireActivity(), TagManagementActivity::class.java),
                        )
                    }

                    val enableLocationInfo: Boolean by settingsViewModel.enableLocationInfo.collectAsState()
                    SwitchCard(
                        title = getString(R.string.location_info_title),
                        description = getString(R.string.location_info_description),
                        modifier = settingCardModifier,
                        isOn = enableLocationInfo,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            settingsViewModel.setEnableLocationInfo(enableLocationInfo.not())
                            when (settingsViewModel.enableLocationInfo.value) {
                                true -> {
                                    when (hasGPSPermissions()) {
                                        true -> {
                                            config.enableLocationInfo = true
                                        }

                                        false -> {
                                            config.enableLocationInfo = false
                                            settingsViewModel.setEnableLocationInfo(false)
                                            requireActivity().run {
                                                if (this is EasyDiaryActivity) {
                                                    acquireGPSPermissions(
                                                        requestLocationSourceLauncher,
                                                    ) {
                                                        config.enableLocationInfo = true
                                                        settingsViewModel.setEnableLocationInfo(
                                                            true,
                                                        )
                                                        makeSnackBar("GPS provider setting is activated!!!")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                false -> {
                                    config.enableLocationInfo = false
                                }
                            }
                        }
                    }

                    val settingAppLanguage: String by settingsViewModel.appLanguageSubDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.language_setting_title),
                        description = getString(R.string.language_setting_summary),
                        subDescription = settingAppLanguage,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        openLanguageSettingDialog()
                    }

                    val settingThumbnailSize: String by settingsViewModel.thumbnailSizeSubDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.thumbnail_setting_title),
                        description = getString(R.string.thumbnail_setting_summary),
                        subDescription = settingThumbnailSize,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        openThumbnailSettingDialog()
                    }

                    val settingDatetimeFormat: String by settingsViewModel.datetimeFormatSubDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.datetime_setting_title),
                        description = getString(R.string.datetime_setting_summary),
                        subDescription = settingDatetimeFormat,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        openDatetimeFormattingSettingDialog()
                    }

                    var enableAllDayDefault by remember { mutableStateOf(requireContext().config.enableAllDayDefault) }
                    SwitchCard(
                        title = getString(R.string.all_day_default_title),
                        description = getString(R.string.all_day_default_summary),
                        modifier = settingCardModifier,
                        isOn = enableAllDayDefault,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableAllDayDefault = enableAllDayDefault.not()
                            config.enableAllDayDefault = enableAllDayDefault
                        }
                    }

                    var timeFormatMode by remember { mutableIntStateOf(requireContext().storedTimeFormat().ordinal) }
                    RadioGroupCard(
                        title = getString(R.string.time_format_setting_title),
                        description = getString(R.string.time_format_setting_summary),
                        modifier = settingCardModifier,
                        options =
                            listOf(
                                mapOf(
                                    "title" to stringResource(R.string.time_format_system_default),
                                    "key" to TimeFormatMode.SYSTEM_DEFAULT.ordinal,
                                ),
                                mapOf(
                                    "title" to stringResource(R.string.time_format_hour_12),
                                    "key" to TimeFormatMode.HOUR_12.ordinal,
                                ),
                                mapOf(
                                    "title" to stringResource(R.string.time_format_hour_24),
                                    "key" to TimeFormatMode.HOUR_24.ordinal,
                                ),
                            ),
                        selectedKey = timeFormatMode,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) { key ->
                        timeFormatMode = key
                        TimeFormatMode.entries.getOrNull(key)?.let { requireContext().config.settingTimeFormat = it.name }
                        // The widget writes the time of a row with this setting, so it is asked to redraw (issue #438).
                        DiaryMainWidget.requestUpdate(requireContext())
                        settingsViewModel.updateDatetimeFormatSubDescription()
                    }

                    var enableContentsSummary by remember { mutableStateOf(requireContext().config.enableContentsSummary) }
                    SwitchCard(
                        title = getString(R.string.contents_summary_title),
                        description = getString(R.string.contents_summary_description),
                        modifier = settingCardModifier,
                        isOn = enableContentsSummary,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableContentsSummary = enableContentsSummary.not()
                            config.enableContentsSummary = enableContentsSummary
                            initPreference()
                        }
                    }

                    if (enableContentsSummary) {
                        val summaryMaxLines: String by settingsViewModel.summaryMaxLinesSubDescription.collectAsState()
                        SimpleCard(
                            title = getString(R.string.max_lines_title),
                            description = getString(R.string.max_lines_summary),
                            subDescription = summaryMaxLines,
                            modifier = settingCardModifier,
                            enableCardViewPolicy = enableCardViewPolicy,
                            fontFamily = fontFamily,
                        ) {
                            openMaxLinesSettingDialog()
                        }
                    }

                    SwitchCard(
                        title = getString(R.string.enable_card_view_policy_title),
                        description = getString(R.string.enable_card_view_policy_summary),
                        modifier = settingCardModifier,
                        isOn = enableCardViewPolicy,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            config.enableCardViewPolicy = enableCardViewPolicy.not()
                            settingsViewModel.setEnableCardViewPolicy(config.enableCardViewPolicy)
                        }
                    }

                    var diarySearchQueryCaseSensitive by remember { mutableStateOf(requireContext().config.diarySearchQueryCaseSensitive) }
                    SwitchCard(
                        title = getString(R.string.diary_search_keyword_case_sensitive_title),
                        description = getString(R.string.diary_search_keyword_case_sensitive_summary),
                        modifier = settingCardModifier,
                        isOn = diarySearchQueryCaseSensitive,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            diarySearchQueryCaseSensitive = diarySearchQueryCaseSensitive.not()
                            config.diarySearchQueryCaseSensitive = diarySearchQueryCaseSensitive
                        }
                    }

                    var calendarStartDay by remember { mutableIntStateOf(requireContext().config.calendarStartDay) }
                    RadioGroupCard(
                        title = getString(R.string.calendar_start_day_title),
                        description = getString(R.string.calendar_start_day_summary),
                        modifier = settingCardModifier,
                        options =
                            listOf(
                                mapOf(
                                    "title" to stringResource(R.string.calendar_start_day_saturday),
                                    "key" to CALENDAR_START_DAY_SATURDAY,
                                ),
                                mapOf(
                                    "title" to stringResource(R.string.calendar_start_day_sunday),
                                    "key" to CALENDAR_START_DAY_SUNDAY,
                                ),
                                mapOf(
                                    "title" to stringResource(R.string.calendar_start_day_monday),
                                    "key" to CALENDAR_START_DAY_MONDAY,
                                ),
                            ),
                        selectedKey = calendarStartDay,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) { key ->
                        calendarStartDay = key
                        config.calendarStartDay = calendarStartDay
                    }

                    var calendarSorting by remember { mutableIntStateOf(requireContext().config.calendarSorting) }
                    RadioGroupCard(
                        title = getString(R.string.calendar_sort_title),
                        description = getString(R.string.calendar_sort_summary),
                        modifier = settingCardModifier,
                        options =
                            listOf(
                                mapOf(
                                    "title" to stringResource(R.string.calendar_sort_ascending),
                                    "key" to CALENDAR_SORTING_ASC,
                                ),
                                mapOf(
                                    "title" to stringResource(R.string.calendar_sort_descending),
                                    "key" to CALENDAR_SORTING_DESC,
                                ),
                            ),
                        selectedKey = calendarSorting,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) { key ->
                        config.calendarSorting = key
                        calendarSorting = key
                    }

                    var enableCountCharacters by remember { mutableStateOf(requireContext().config.enableCountCharacters) }
                    SwitchCard(
                        title = getString(R.string.count_characters_title),
                        description = getString(R.string.count_characters_summary),
                        modifier = settingCardModifier,
                        isOn = enableCountCharacters,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableCountCharacters = enableCountCharacters.not()
                            config.enableCountCharacters = enableCountCharacters
                        }
                    }

                    var enableElapsedDays by remember { mutableStateOf(requireContext().config.enableElapsedDays) }
                    SwitchCard(
                        title = getString(R.string.elapsed_days_title),
                        description = getString(R.string.elapsed_days_summary),
                        modifier = settingCardModifier,
                        isOn = enableElapsedDays,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            enableElapsedDays = enableElapsedDays.not()
                            config.enableElapsedDays = enableElapsedDays
                        }
                    }

                    var holdPositionEnterEditScreen by remember { mutableStateOf(requireContext().config.holdPositionEnterEditScreen) }
                    SwitchCard(
                        title = getString(R.string.hold_position_title),
                        description = getString(R.string.hold_position_summary),
                        modifier = settingCardModifier,
                        isOn = holdPositionEnterEditScreen,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                    ) {
                        requireActivity().run {
                            holdPositionEnterEditScreen = holdPositionEnterEditScreen.not()
                            config.holdPositionEnterEditScreen = holdPositionEnterEditScreen
                        }
                    }

                    if (enableReviewFlowVisible) {
                        var enableReviewFlow by remember { mutableStateOf(requireContext().config.enableReviewFlow) }
                        SwitchCard(
                            title = getString(R.string.enable_review_flow_title),
                            description = getString(R.string.enable_review_flow_summary),
                            modifier = settingCardModifier,
                            isOn = enableReviewFlow,
                            enableCardViewPolicy = enableCardViewPolicy,
                            fontFamily = fontFamily,
                        ) {
                            requireActivity().run {
                                enableReviewFlow = enableReviewFlow.not()
                                config.enableReviewFlow = enableReviewFlow
                            }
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
        initPreference()
        requireActivity().run {
            if (config.isThemeChanged) {
                config.isThemeChanged = false
                startMainActivityWithClearTask()
            }
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    @SuppressLint("SetTextI18n")
    private fun initPreference() {
        requireActivity().run {
            binding.run {
                if (!hasGPSPermissions()) {
                    config.enableLocationInfo = false
                    settingsViewModel.setEnableLocationInfo(false)
                }
            }
        }
        settingsViewModel.updateThumbnailSizeSubDescription()
        settingsViewModel.updateSummaryMaxLinesSubDescription()
    }

    private fun openThumbnailSettingDialog() {
        requireActivity().run {
            var alertDialog: AlertDialog? = null
            val builder = AlertDialog.Builder(this)
            builder.setNegativeButton(getString(android.R.string.cancel), null)
            val inflater = getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val containerView = inflater.inflate(R.layout.dialog_option_item, binding.root, false)
            val listView = containerView.findViewById<ListView>(R.id.listView)

            var selectedIndex = 0
            val listThumbnailSize = ArrayList<Map<String, String>>()
            for (i in 40..200 step 10) {
                listThumbnailSize.add(mapOf("optionTitle" to "${i}dp x ${i}dp", "optionValue" to "$i"))
            }

            listThumbnailSize.mapIndexed { index, map ->
                val size = map["optionValue"] ?: "0"
                if (config.settingThumbnailSize == size.toFloat()) selectedIndex = index
            }

            val arrayAdapter = OptionItemAdapter(this, R.layout.item_check_label, listThumbnailSize, config.settingThumbnailSize)
            listView.adapter = arrayAdapter
            listView.onItemClickListener =
                AdapterView.OnItemClickListener { parent, _, position, _ ->
                    val fontInfo = parent.adapter.getItem(position) as? Map<*, *>
                    (fontInfo?.get("optionValue") as? String)?.let {
                        config.settingThumbnailSize = it.toFloat()
                        settingsViewModel.updateThumbnailSizeSubDescription()
                        initPreference()
                    }
                    alertDialog?.cancel()
                }
            alertDialog =
                builder.create().apply {
                    updateAlertDialogWithIcon(DialogMode.SETTING, this, null, containerView, getString(R.string.thumbnail_setting_title))
                }

            listView.setSelection(selectedIndex)
        }
    }

    private fun openDatetimeFormattingSettingDialog() {
        requireActivity().run {
            var alertDialog: AlertDialog? = null
            val builder = AlertDialog.Builder(this)
            builder.setNegativeButton(getString(android.R.string.cancel), null)
            val inflater = getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val containerView = inflater.inflate(R.layout.dialog_option_item, binding.root, false)
            val listView = containerView.findViewById<ListView>(R.id.listView)

            val listThumbnailSize = ArrayList<Map<String, String>>()
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.FULL,
                            timeFormat = SimpleDateFormat.FULL,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_FULL_AND_TIME_FULL.toString(),
                ),
            )
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.FULL,
                            timeFormat = SimpleDateFormat.SHORT,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_FULL_AND_TIME_SHORT.toString(),
                ),
            )
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.LONG,
                            timeFormat = SimpleDateFormat.LONG,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_LONG_AND_TIME_LONG.toString(),
                ),
            )
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.MEDIUM,
                            timeFormat = SimpleDateFormat.MEDIUM,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_MEDIUM_AND_TIME_MEDIUM.toString(),
                ),
            )
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.MEDIUM,
                            timeFormat = SimpleDateFormat.SHORT,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_MEDIUM_AND_TIME_SHORT.toString(),
                ),
            )
            listThumbnailSize.add(
                mapOf(
                    "optionTitle" to
                        DateUtils.getDateTimeStringFromTimeMillis(
                            timeMillis = System.currentTimeMillis(),
                            dateFormat = SimpleDateFormat.SHORT,
                            timeFormat = SimpleDateFormat.SHORT,
                            timeFormatMode = storedTimeFormat(),
                        ),
                    "optionValue" to DateTimeFormat.DATE_SHORT_AND_TIME_SHORT.toString(),
                ),
            )

            val arrayAdapter = OptionItemAdapter(this, R.layout.item_check_label, listThumbnailSize, null, config.settingDatetimeFormat)
            listView.adapter = arrayAdapter
            listView.onItemClickListener =
                AdapterView.OnItemClickListener { parent, _, position, _ ->
                    val fontInfo = parent.adapter.getItem(position) as? Map<*, *>
                    (fontInfo?.get("optionValue") as? String)?.let {
                        config.settingDatetimeFormat = it
                        // The widget writes the date of a row with this setting, so it is asked to redraw (issue #438).
                        DiaryMainWidget.requestUpdate(requireContext())
                        settingsViewModel.updateDatetimeFormatSubDescription()
                        initPreference()
                    }
                    alertDialog?.cancel()
                }
            alertDialog =
                builder.create().apply {
                    updateAlertDialogWithIcon(DialogMode.SETTING, this, null, containerView, "Datetime formatting")
                }

            var selectedIndex = 0
            listThumbnailSize.mapIndexed { index, map ->
                val optionValue = map["optionValue"] ?: "0"
                if (config.settingDatetimeFormat == optionValue) selectedIndex = index
            }
            listView.setSelection(selectedIndex)
        }
    }

    private fun openMaxLinesSettingDialog() {
        requireActivity().run {
            var alertDialog: AlertDialog? = null
            val builder = AlertDialog.Builder(this)
            builder.setNegativeButton(getString(android.R.string.cancel), null)
            val inflater = getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val containerView = inflater.inflate(R.layout.dialog_option_item, binding.root, false)
            val listView = containerView.findViewById<ListView>(R.id.listView)

            var selectedIndex = 0
            val listMaxLines = ArrayList<Map<String, String>>()
            for (i in 1..20) {
                listMaxLines.add(mapOf("optionTitle" to getString(R.string.max_lines_value, i), "optionValue" to "$i"))
            }

            listMaxLines.mapIndexed { index, map ->
                val size = (map["optionValue"] ?: "0").toIntOrNull() ?: 0
                if (config.summaryMaxLines == size) selectedIndex = index
            }

            val arrayAdapter = OptionItemAdapter(this, R.layout.item_check_label, listMaxLines, config.summaryMaxLines.toFloat())
            listView.adapter = arrayAdapter
            listView.onItemClickListener =
                AdapterView.OnItemClickListener { parent, _, position, _ ->
                    val optionInfo = parent.adapter.getItem(position) as? Map<*, *>
                    (optionInfo?.get("optionValue") as? String)?.let {
                        config.summaryMaxLines = it.toInt()
                        settingsViewModel.updateSummaryMaxLinesSubDescription()
                        initPreference()
                    }
                    alertDialog?.cancel()
                }

            alertDialog =
                builder.create().apply {
                    updateAlertDialogWithIcon(DialogMode.SETTING, this, null, containerView, getString(R.string.max_lines_title))
                }
            listView.setSelection(selectedIndex)
        }
    }

    /**
     * Runs [onGranted] once Android lets the app post a notification, asking for the permission first when it does not.
     *
     * `POST_NOTIFICATIONS` is a runtime permission since Android 13, and a notice posted without it is dropped by the
     * system without a word. The request is the one the schedules make, so a refusal is answered the same way on both
     * screens: a snackbar while Android still puts its dialog up, and the app's own notification settings once it will
     * not, which is the only way left to turn the permission on.
     */
    private fun requestNotificationPermission(onGranted: () -> Unit) {
        val activity = requireActivity()
        if (activity.canPostNotifications()) {
            onGranted()
            return
        }

        val easyDiaryActivity = activity as? EasyDiaryActivity
        if (easyDiaryActivity == null) {
            showNotificationPermissionSettingsDialog()
            return
        }

        easyDiaryActivity.handlePermission(PERMISSION_POST_NOTIFICATIONS) { granted ->
            if (!isAdded) return@handlePermission
            when {
                granted -> onGranted()
                ActivityCompat.shouldShowRequestPermissionRationale(easyDiaryActivity, Manifest.permission.POST_NOTIFICATIONS) ->
                    requireContext().makeSnackBar(requireView(), getString(R.string.guide_message_3))
                else -> showNotificationPermissionSettingsDialog()
            }
        }
    }

    /**
     * Explains that Android is not allowing notifications for this app and offers the screen that allows them.
     *
     * The setting stays off behind the dialog: the switch is the user's to turn on again once the permission is on, and
     * a reminder setting that is on while nothing can be posted would be a promise the app cannot keep.
     */
    private fun showNotificationPermissionSettingsDialog() {
        if (!isAdded) return
        requireActivity().showAlertDialog(
            message = getString(R.string.task_overdue_notification_permission_message),
            positiveListener = { _, _ -> requireContext().openAppNotificationSettings() },
            negativeListener = { _, _ -> },
            dialogMode = DialogMode.WARNING,
            paramTitle = getString(R.string.task_overdue_notification_permission_title),
            positiveButtonLabel = getString(R.string.settings),
            negativeButtonLabel = getString(android.R.string.cancel),
        )
    }

    private fun openLanguageSettingDialog() {
        requireActivity().run {
            var alertDialog: AlertDialog? = null
            val builder = AlertDialog.Builder(this)
            builder.setNegativeButton(getString(android.R.string.cancel), null)
            val inflater = getSystemService(AppCompatActivity.LAYOUT_INFLATER_SERVICE) as LayoutInflater
            val containerView = inflater.inflate(R.layout.dialog_option_item, binding.root, false)
            val listView = containerView.findViewById<ListView>(R.id.listView)

            val listLanguages =
                listOf(
                    mapOf("optionTitle" to getString(R.string.language_system_default), "optionValue" to ""),
                    mapOf("optionTitle" to "Deutsch", "optionValue" to "de"),
                    mapOf("optionTitle" to "English", "optionValue" to "en"),
                    mapOf("optionTitle" to "Español", "optionValue" to "es"),
                    mapOf("optionTitle" to "Français", "optionValue" to "fr"),
                    mapOf("optionTitle" to "हिन्दी", "optionValue" to "hi"),
                    mapOf("optionTitle" to "Italiano", "optionValue" to "it"),
                    mapOf("optionTitle" to "日本語", "optionValue" to "ja"),
                    mapOf("optionTitle" to "한국어", "optionValue" to "ko"),
                    mapOf("optionTitle" to "Русский", "optionValue" to "ru"),
                    mapOf("optionTitle" to "Santali", "optionValue" to "sat"),
                    mapOf("optionTitle" to "简体中文", "optionValue" to "zh-CN"),
                    mapOf("optionTitle" to "繁體中文", "optionValue" to "zh-TW"),
                )

            val arrayAdapter = OptionItemAdapter(this, R.layout.item_check_label, listLanguages, null, config.settingAppLanguage)
            listView.adapter = arrayAdapter
            listView.onItemClickListener =
                AdapterView.OnItemClickListener { parent, _, position, _ ->
                    val optionInfo = parent.adapter.getItem(position) as? Map<*, *>
                    (optionInfo?.get("optionValue") as? String)?.let { languageCode ->
                        config.settingAppLanguage = languageCode
                        applyAppLanguage(languageCode)
                        settingsViewModel.updateAppLanguageSubDescription()
                    }
                    alertDialog?.cancel()
                }

            alertDialog =
                builder.create().apply {
                    updateAlertDialogWithIcon(DialogMode.SETTING, this, null, containerView, getString(R.string.language_setting_title))
                }

            var selectedIndex = 0
            listLanguages.forEachIndexed { index, map ->
                if (config.settingAppLanguage == map["optionValue"]) selectedIndex = index
            }
            listView.setSelection(selectedIndex)
        }
    }
}
