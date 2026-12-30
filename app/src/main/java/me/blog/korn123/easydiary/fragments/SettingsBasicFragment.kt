package me.blog.korn123.easydiary.fragments

import android.annotation.SuppressLint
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
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.CustomizationActivity
import me.blog.korn123.easydiary.activities.EasyDiaryActivity
import me.blog.korn123.easydiary.databinding.FragmentSettingsBasicBinding
import me.blog.korn123.easydiary.enums.DateTimeFormat
import me.blog.korn123.easydiary.enums.TimeFormatMode
import me.blog.korn123.easydiary.extensions.acquireGPSPermissions
import me.blog.korn123.easydiary.extensions.applyAppLanguage
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.hasGPSPermissions
import me.blog.korn123.easydiary.extensions.isFossFlavor
import me.blog.korn123.easydiary.extensions.isLocationEnabled
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.photoHighlightManager
import me.blog.korn123.easydiary.extensions.runWithNotificationPermission
import me.blog.korn123.easydiary.extensions.startMainActivityWithClearTask
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.updateFragmentUI
import me.blog.korn123.easydiary.helper.CALENDAR_SORTING_ASC
import me.blog.korn123.easydiary.helper.CALENDAR_SORTING_DESC
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_MONDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SATURDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SUNDAY
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.settings.SettingsViewModel
import me.blog.korn123.easydiary.presentation.settings.components.OptionItem
import me.blog.korn123.easydiary.presentation.settings.components.OptionItemDialog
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
        // The cards scroll under the translucent bottom navigation bar and stop above it at the end, the way the diary
        // reading body does; the scroll view keeps clipToPadding="false" for that.
        binding.root.applyBottomNavigationPadding()
        if (requireActivity().isFossFlavor()) settingsViewModel.setEnableReviewFlowVisible(false)

        updateFragmentUI(binding.root)
        initPreference()

        binding.composeView.setContent {
            AppTheme {
                // The option dialogs are opened by the cards inside the FlowRow below and drawn after it, so their
                // open state lives in this scope.
                var showLanguageSettingDialog by remember { mutableStateOf(false) }
                var showThumbnailSizeSettingDialog by remember { mutableStateOf(false) }
                var showDatetimeFormattingSettingDialog by remember { mutableStateOf(false) }
                var showMaxLinesSettingDialog by remember { mutableStateOf(false) }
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
                    val lineSpacingScaleFactor: Float by settingsViewModel.lineSpacingScaleFactor.collectAsState()

                    SimpleCard(
                        title = getString(R.string.setting_primary_color_title),
                        description = getString(R.string.setting_primary_color_summary),
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                                runWithNotificationPermission(
                                    permissionTitle = getString(R.string.task_overdue_notification_permission_title),
                                    permissionMessage = getString(R.string.task_overdue_notification_permission_message),
                                ) {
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        showLanguageSettingDialog = true
                    }

                    val settingThumbnailSize: String by settingsViewModel.thumbnailSizeSubDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.thumbnail_setting_title),
                        description = getString(R.string.thumbnail_setting_summary),
                        subDescription = settingThumbnailSize,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        showThumbnailSizeSettingDialog = true
                    }

                    val settingDatetimeFormat: String by settingsViewModel.datetimeFormatSubDescription.collectAsState()
                    SimpleCard(
                        title = getString(R.string.datetime_setting_title),
                        description = getString(R.string.datetime_setting_summary),
                        subDescription = settingDatetimeFormat,
                        modifier = settingCardModifier,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                    ) {
                        showDatetimeFormattingSettingDialog = true
                    }

                    var enableAllDayDefault by remember { mutableStateOf(requireContext().config.enableAllDayDefault) }
                    SwitchCard(
                        title = getString(R.string.all_day_default_title),
                        description = getString(R.string.all_day_default_summary),
                        modifier = settingCardModifier,
                        isOn = enableAllDayDefault,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                            lineSpacingScaleFactor = lineSpacingScaleFactor,
                        ) {
                            showMaxLinesSettingDialog = true
                        }
                    }

                    SwitchCard(
                        title = getString(R.string.enable_card_view_policy_title),
                        description = getString(R.string.enable_card_view_policy_summary),
                        modifier = settingCardModifier,
                        isOn = enableCardViewPolicy,
                        enableCardViewPolicy = enableCardViewPolicy,
                        fontFamily = fontFamily,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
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
                            lineSpacingScaleFactor = lineSpacingScaleFactor,
                        ) {
                            requireActivity().run {
                                enableReviewFlow = enableReviewFlow.not()
                                config.enableReviewFlow = enableReviewFlow
                            }
                        }
                    }

                    SettingsBottomSpacer()
                }

                if (showLanguageSettingDialog) {
                    val languageItems = remember { buildLanguageSettingItems() }
                    OptionItemDialog(
                        title = getString(R.string.language_setting_title),
                        items = languageItems,
                        selectedValue = requireContext().config.settingAppLanguage,
                        onSelect = { item ->
                            requireActivity().run {
                                config.settingAppLanguage = item.value
                                applyAppLanguage(item.value)
                            }
                            settingsViewModel.updateAppLanguageSubDescription()
                            showLanguageSettingDialog = false
                        },
                        onDismissRequest = { showLanguageSettingDialog = false },
                    )
                }

                if (showThumbnailSizeSettingDialog) {
                    val thumbnailSizeItems = remember { buildThumbnailSizeSettingItems() }
                    OptionItemDialog(
                        title = getString(R.string.thumbnail_setting_title),
                        items = thumbnailSizeItems,
                        selectedValue =
                            thumbnailSizeItems
                                .firstOrNull { it.value.toFloatOrNull() == requireContext().config.settingThumbnailSize }
                                ?.value,
                        onSelect = { item ->
                            requireActivity().run {
                                config.settingThumbnailSize = item.value.toFloat()
                            }
                            settingsViewModel.updateThumbnailSizeSubDescription()
                            initPreference()
                            showThumbnailSizeSettingDialog = false
                        },
                        onDismissRequest = { showThumbnailSizeSettingDialog = false },
                    )
                }

                if (showDatetimeFormattingSettingDialog) {
                    val datetimeFormattingItems = remember { buildDatetimeFormattingItems() }
                    OptionItemDialog(
                        title = "Datetime formatting",
                        items = datetimeFormattingItems,
                        selectedValue = requireContext().config.settingDatetimeFormat,
                        onSelect = { item ->
                            requireActivity().run {
                                config.settingDatetimeFormat = item.value
                            }
                            // The widget writes the date of a row with this setting, so it is asked to redraw (issue #438).
                            DiaryMainWidget.requestUpdate(requireContext())
                            settingsViewModel.updateDatetimeFormatSubDescription()
                            initPreference()
                            showDatetimeFormattingSettingDialog = false
                        },
                        onDismissRequest = { showDatetimeFormattingSettingDialog = false },
                    )
                }

                if (showMaxLinesSettingDialog) {
                    val maxLinesItems = remember { buildMaxLinesSettingItems() }
                    OptionItemDialog(
                        title = getString(R.string.max_lines_title),
                        items = maxLinesItems,
                        selectedValue = requireContext().config.summaryMaxLines.toString(),
                        onSelect = { item ->
                            requireActivity().run {
                                config.summaryMaxLines = item.value.toInt()
                            }
                            settingsViewModel.updateSummaryMaxLinesSubDescription()
                            initPreference()
                            showMaxLinesSettingDialog = false
                        },
                        onDismissRequest = { showMaxLinesSettingDialog = false },
                    )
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

    private fun buildThumbnailSizeSettingItems(): List<OptionItem> =
        (40..200 step 10).map { size -> OptionItem("${size}dp x ${size}dp", "$size") }

    /**
     * The samples of the datetime formatting options, rendered at `System.currentTimeMillis()` each time the dialog
     * opens as the XML dialog did, in the time format mode the setting stores.
     */
    private fun buildDatetimeFormattingItems(): List<OptionItem> {
        val now = System.currentTimeMillis()
        val timeFormatMode = requireContext().storedTimeFormat()

        fun sample(
            dateFormat: Int,
            timeFormat: Int,
        ): String =
            DateUtils.getDateTimeStringFromTimeMillis(
                timeMillis = now,
                dateFormat = dateFormat,
                timeFormat = timeFormat,
                timeFormatMode = timeFormatMode,
            )

        return listOf(
            OptionItem(
                title = sample(SimpleDateFormat.FULL, SimpleDateFormat.FULL),
                value = DateTimeFormat.DATE_FULL_AND_TIME_FULL.toString(),
            ),
            OptionItem(
                title = sample(SimpleDateFormat.FULL, SimpleDateFormat.SHORT),
                value = DateTimeFormat.DATE_FULL_AND_TIME_SHORT.toString(),
            ),
            OptionItem(
                title = sample(SimpleDateFormat.LONG, SimpleDateFormat.LONG),
                value = DateTimeFormat.DATE_LONG_AND_TIME_LONG.toString(),
            ),
            OptionItem(
                title = sample(SimpleDateFormat.MEDIUM, SimpleDateFormat.MEDIUM),
                value = DateTimeFormat.DATE_MEDIUM_AND_TIME_MEDIUM.toString(),
            ),
            OptionItem(
                title = sample(SimpleDateFormat.MEDIUM, SimpleDateFormat.SHORT),
                value = DateTimeFormat.DATE_MEDIUM_AND_TIME_SHORT.toString(),
            ),
            OptionItem(
                title = sample(SimpleDateFormat.SHORT, SimpleDateFormat.SHORT),
                value = DateTimeFormat.DATE_SHORT_AND_TIME_SHORT.toString(),
            ),
        )
    }

    private fun buildMaxLinesSettingItems(): List<OptionItem> =
        (1..20).map { maxLines -> OptionItem(getString(R.string.max_lines_value, maxLines), "$maxLines") }

    private fun buildLanguageSettingItems(): List<OptionItem> =
        listOf(
            OptionItem(getString(R.string.language_system_default), ""),
            OptionItem("Deutsch", "de"),
            OptionItem("English", "en"),
            OptionItem("Español", "es"),
            OptionItem("Français", "fr"),
            OptionItem("हिन्दी", "hi"),
            OptionItem("Italiano", "it"),
            OptionItem("日本語", "ja"),
            OptionItem("한국어", "ko"),
            OptionItem("Русский", "ru"),
            OptionItem("Santali", "sat"),
            OptionItem("简体中文", "zh-CN"),
            OptionItem("繁體中文", "zh-TW"),
        )
}
