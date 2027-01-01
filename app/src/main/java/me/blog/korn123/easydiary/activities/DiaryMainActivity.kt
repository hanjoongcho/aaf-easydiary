package me.blog.korn123.easydiary.activities

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.PopupWindow
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.core.app.ActivityCompat
import androidx.core.graphics.ColorUtils
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.zhpan.bannerview.constants.PageStyle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DiaryMainItemAdapter
import me.blog.korn123.easydiary.databinding.PopupMenuMainBinding
import me.blog.korn123.easydiary.domain.model.DiaryPdfSnapshot
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.DiaryMode
import me.blog.korn123.easydiary.enums.GridSpanMode
import me.blog.korn123.easydiary.extensions.CustomTypefaceSpan
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyFontToMenuItem
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarMargins
import me.blog.korn123.easydiary.extensions.canPostNotifications
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.diaryMainSpanCount
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.getContrastColor
import me.blog.korn123.easydiary.extensions.getDefaultDisplay
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.isLandScape
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.openFeelingSymbolDialog
import me.blog.korn123.easydiary.extensions.openGridSettingDialog
import me.blog.korn123.easydiary.extensions.openOverDueNotification
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.rescheduleEnabledAlarms
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.showPdfExportOptionsDialog
import me.blog.korn123.easydiary.extensions.showPdfExportResultDialog
import me.blog.korn123.easydiary.extensions.startPdfSaveLocation
import me.blog.korn123.easydiary.extensions.startReviewFlow
import me.blog.korn123.easydiary.extensions.toPdfSnapshot
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.fragments.PhotoHighlightFragment
import me.blog.korn123.easydiary.helper.AAF_TEST
import me.blog.korn123.easydiary.helper.DIARY_MODE
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.GridItemDecorationDiaryMain
import me.blog.korn123.easydiary.helper.NOTIFICATION_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_INFO
import me.blog.korn123.easydiary.helper.PREVIOUS_ACTIVITY_CREATE
import me.blog.korn123.easydiary.helper.PhotoHighlightConstants
import me.blog.korn123.easydiary.helper.REQUEST_CODE_NOTIFICATION
import me.blog.korn123.easydiary.helper.SELECTED_SEARCH_QUERY
import me.blog.korn123.easydiary.helper.SELECTED_SYMBOL_SEQUENCE
import me.blog.korn123.easydiary.helper.SYMBOL_SELECT_ALL
import me.blog.korn123.easydiary.helper.ScrollDirection
import me.blog.korn123.easydiary.helper.TagPickerConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.main.components.COLLAPSED_BUTTON_CLEARANCE
import me.blog.korn123.easydiary.presentation.main.components.CollapsedBottomSheetButton
import me.blog.korn123.easydiary.presentation.main.components.MainBottomSheet
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.DiaryPdfExporter
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.utils.PdfExportUtils
import me.blog.korn123.easydiary.views.FastScrollRecyclerView
import me.blog.korn123.easydiary.widgets.DiaryMainWidget
import java.util.Calendar
import java.util.Locale
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import javax.inject.Inject

/**
 * Created by CHO HANJOONG on 2017-03-16.
 *
 * The main screen. It is open only so that the launcher aliases can point at an activity of their own, each carrying the
 * splash theme of its preset (issue #441): [DiaryMainActivityEasyDiary], [DiaryMainActivityDark],
 * [DiaryMainActivityGreen], [DiaryMainActivityBrown] and [DiaryMainActivityDebug] hold nothing beyond that manifest entry.
 */
@AndroidEntryPoint
open class DiaryMainActivity : ToolbarControlBaseActivity<FastScrollRecyclerView>() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var popupMenuBinding: PopupMenuMainBinding
    private lateinit var gridLayoutManager: GridLayoutManager
    private var diaryMainItemAdapter: DiaryMainItemAdapter? = null
    private var diaryList: ArrayList<DiaryDomain> = arrayListOf()
    private var popupWindow: PopupWindow? = null
    private var lastHistoryCheckMillis = System.currentTimeMillis()
    private var bottomSheetHeightPx = 0

    /**
     * The bounds the bottom sheet or its collapsed button last reported, in px. Both pad themselves by the navigation
     * bar, so this height reaches down to the edge of the screen while the list is padded for that bar as well: the
     * room the list adds on top of its own padding is this height minus that padding (see
     * [updateListBottomClearance]).
     */
    private var lastBottomOverlayHeightPx = 0

    /**
     * Whether the bottom sheet of this screen is put away, with only the floating button that brings it back showing
     * (issue #414). The value lives on the activity rather than inside the Compose content so that opening the screen
     * can seed it from the setting and returning to the screen can bring it back in step with that setting; the Compose
     * content still reads it as state, so a tap on either the arrow of the sheet or the button recomposes the pair.
     */
    private var isBottomSheetCollapsed by mutableStateOf(false)

    /**
     * Whether diaries dated ahead of today are hidden (the `미래일정` toggle of the bottom sheet). Kept on the activity
     * like [isBottomSheetCollapsed] so opening the screen seeds it from the setting and returning from another screen
     * brings it back in step with the setting, while Compose reads it as state and follows each tap on the toggle.
     */
    private var isDisableFutureDiary by mutableStateOf(false)

    /**
     * The font size (sp) the main screen draws its bottom sheet with. Kept on the activity like
     * [isBottomSheetCollapsed] so opening the screen seeds it from the setting and returning from Settings → Font
     * brings the already-composed sheet (and the collapsed button when the sheet is put away) to the new size instead
     * of leaving it at the size it was composed with (issue #480).
     */
    private var mainFontSize by mutableStateOf(0f)

    /**
     * The font family the main screen draws its bottom sheet and the tag chips of its cards with, held the same
     * way as [mainFontSize] so a font style changed in Settings reaches the chips already on screen (issue #480).
     */
    private var mainFontFamily by mutableStateOf<FontFamily?>(null)

    /** The name of the font in [mainFontFamily], kept to tell a real font change from a resume with the same font. */
    private var mainFontName: String? = null
    private var pendingPdfSnapshots: List<DiaryPdfSnapshot> = emptyList()
    private var pendingPdfIncludePhotos = false

    @Inject
    lateinit var customSymbolRepository: CustomSymbolRepository

    private val requestSpeechInputLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.let {
                    diaryViewModel.query.value = it[0]
                }
            }
            pauseLock()
        }

    private val requestWritePdfLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri -> exportPdfTo(uri) }
            }
        }

    private var lastTaskTodoCount: Int = 0

    var diaryMode = DiaryMode.READ
        set(value) {
            field = value
            updateSubtitle()
        }

    /**
     * The toolbar reports the unfinished tasks either as the chip below or, when there is no task left
     * to open, as its own subtitle: a count without a task behind it keeps the plain text of a chip
     * that no longer opens anything, while the subtitle reads as the state of the list.
     */
    private fun updateSubtitle() {
        supportActionBar?.subtitle =
            if (diaryMode != DiaryMode.DELETE && lastTaskTodoCount == 0) noOpenTaskSubtitle() else null
        updateTaskTodoChip()
    }

    /**
     * The subtitle is built here instead of being left to the theme: the toolbar is painted with the
     * primary colour the user chose, and the theme's own subtitle colour would fade out on a light one.
     * The common typeface is applied as well, because the toolbar creates its subtitle view the first
     * time a subtitle is set and the font pass of the app never reaches that late view.
     */
    private fun noOpenTaskSubtitle(): CharSequence =
        SpannableString(getString(R.string.task_todo_none)).apply {
            setSpan(
                CustomTypefaceSpan("", FontUtils.getCommonTypeface(this@DiaryMainActivity)),
                0,
                length,
                Spanned.SPAN_INCLUSIVE_INCLUSIVE,
            )
            setSpan(
                ForegroundColorSpan(ColorUtils.setAlphaComponent(config.primaryColor.getContrastColor(), 200)),
                0,
                length,
                Spanned.SPAN_INCLUSIVE_INCLUSIVE,
            )
        }

    /**
     * The unfinished task count is a chip inside the toolbar rather than the action bar subtitle, so
     * only the chip takes a touch and the toolbar around it keeps no click behaviour of its own.
     * The colours are derived from the primary colour the toolbar is painted with, so the label stays
     * readable on a dark, light or custom coloured toolbar. A list without unfinished tasks leaves the
     * toolbar to the subtitle, and a delete selection hides the count altogether.
     */
    private fun updateTaskTodoChip() {
        // Whether the count is reported and whether it can be opened are two decisions: a selection mode
        // still reports the count, but only the reading screen makes the chip a touch target.
        val hasOpenTasks = diaryMode != DiaryMode.DELETE && lastTaskTodoCount > 0
        val canOpenTaskTodo = diaryMode == DiaryMode.READ && lastTaskTodoCount > 0
        val contrastColor = config.primaryColor.getContrastColor()
        val cornerRadiusPx = dpToPixel(12F).toFloat()

        binding.layoutTaskTodoChip.run {
            visibility = if (hasOpenTasks) View.VISIBLE else View.GONE
            isClickable = canOpenTaskTodo
            isFocusable = canOpenTaskTodo
            background =
                if (canOpenTaskTodo) {
                    val pill =
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = cornerRadiusPx
                            setColor(ColorUtils.setAlphaComponent(contrastColor, 38))
                            setStroke(dpToPixel(1F), ColorUtils.setAlphaComponent(contrastColor, 96))
                        }
                    val mask =
                        GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = cornerRadiusPx
                            setColor(Color.WHITE)
                        }
                    RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(contrastColor, 64)), pill, mask)
                } else {
                    null
                }
        }

        binding.textTaskTodoChip.run {
            text = getString(R.string.task_todo_count_format, lastTaskTodoCount)
            setTextColor(ColorUtils.setAlphaComponent(contrastColor, if (canOpenTaskTodo) 255 else 200))
        }

        binding.imageTaskTodoChipArrow.run {
            visibility = if (canOpenTaskTodo) View.VISIBLE else View.GONE
            imageTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(contrastColor, 200))
        }
    }

    /**
     * The chip of the toolbar reports the unfinished tasks, so tapping it opens them the same way the
     * dashboard TODO card does: the reading screen lists only unfinished diaries and starts from the
     * first one because no diary sequence is handed over.
     */
    private fun openTaskTodoDiaries() {
        // A delete selection or a list without unfinished tasks has nothing to open.
        if (diaryMode != DiaryMode.READ || lastTaskTodoCount <= 0) return

        TransitionHelper.startActivityWithTransition(
            this,
            Intent(this, DiaryReadingActivity::class.java).apply {
                putExtra(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_TASK_TODO)
            },
        )
    }

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun createScrollable(): FastScrollRecyclerView = binding.diaryListView

    public override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // System bar insets for the main screen (issue #547). The app bar keeps its primary background full-bleed
        // behind the status bar and, in landscape, behind the display cutout and the side navigation bar while the
        // toolbar content moves inward. main_holder carries the screen background color, so its horizontal padding
        // keeps that color full-bleed behind them while the list and the banner stay inside the safe area. The
        // ComposeView of the bottom sheet and the collapsed button takes the horizontal insets as margins so the
        // sheet stays between the cutout and the navigation bar; the margins are applied from the CoordinatorLayout's
        // insets listener because Compose replaces the insets listener of the ComposeView itself when it attaches.
        // The app bar listener is installed here once; it must not be replaced in onResume.
        binding.appBar.applyAppBarSystemBarInsets()
        binding.mainHolder.applyHorizontalSystemBarInsets()
        binding.composeView.applyHorizontalSystemBarMargins()

        supportActionBar?.run {
            setDisplayShowTitleEnabled(true)
        }

        // Only the chip opens the unfinished tasks: the rest of the toolbar takes no touch, so a tap
        // next to it does nothing and the menu items keep their own behaviour.
        binding.layoutTaskTodoChip.setOnClickListener { openTaskTodoDiaries() }

        setupDiaryListBottomInset()

        binding.root.viewTreeObserver.addOnPreDrawListener(
            object :
                ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean =
                    if (viewModel.isReady.value) {
                        binding.root.viewTreeObserver.removeOnPreDrawListener(this)
                        true
                    } else {
                        false
                    }
            },
        )

        lifecycleScope.launch {
            diaryViewModel.isLoading = true
            // The first-run font defaults are stored before the font settings are read below, so the first frame
            // already uses the stored default (Default typeface, 15.0 sp) instead of the getter fallback.
            FontUtils.checkFontSetting(this@DiaryMainActivity)
            // The sheet opens the way the last session left it, the state being a setting of its own (issue #414).
            isBottomSheetCollapsed = config.isMainBottomSheetCollapsed
            isDisableFutureDiary = config.disableFutureDiary
            mainFontSize = config.settingFontSizeSp
            mainFontFamily = FontUtils.getComposeFontFamily(this@DiaryMainActivity)
            mainFontName = config.settingFontName
            setupComposeView()
            popupMenuBinding = PopupMenuMainBinding.inflate(layoutInflater)
            rescheduleEnabledAlarms()
            EasyDiaryUtils.initWorkingDirectory(this@DiaryMainActivity)
            // The symbols of the easter egg diary become rows of `custom_symbols` once, and the table is then read into
            // the copy the icons of the list, the picker and the widget resolve a sequence from (issue #352). Both run
            // before the grid is drawn, so a diary written with a custom symbol shows it from the first frame.
            customSymbolRepository.migrateLegacyCustomSymbolsIfNeeded()
            customSymbolRepository.warmUpCache()
            initDiaryGrid()
            confirmPrePermissions()
            setupPopupMenu()
            checkBundle(savedInstanceState)
            applyTagFilterFromIntent(intent)
            setupReviewFlow()
            setupPhotoHighlight()
            showDebugNotificationInfo()
            setupDiaryListScrollListener()

            if (config.enableTaskOverdueNotification) {
                // Only a task the user has not finished and whose day has passed: today's task still has the day left
                // and one dated ahead is not behind, so both are left out and the notice means what it says.
                val todayStartMillis = DateUtils.startOfTodayTimeMillis()
                openOverDueNotification(
                    diaryViewModel
                        .findDiary(
                            null,
                            false,
                            0,
                            0,
                            0,
                        ).filter { item -> item.symbolSequence in 80..81 && item.dateAnchorTimeMillis() < todayStartMillis },
                )
            }

            diaryViewModel.isLoading = false
        }
        observeDataStreams()
    }

    /**
     * Keeps the bottom of the list above the system navigation bar the app draws into on Android 15 and up. The list
     * is padded rather than shortened, so the cards still scroll under the sheet that covers the bar; what the
     * padding moves is the end of the track of the fast scroller, its thumb and the bubble that names the section
     * while dragging ([FastScrollRecyclerView] takes `paddingBottom` as the bottom of its track).
     */
    private fun setupDiaryListBottomInset() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.diaryListView) { v, insets ->
            val navigationBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            // Only the bottom is taken from the insets: the left, top and right padding of the list stay as they are.
            v.updatePadding(bottom = navigationBars)
            updateListBottomClearance()
            insets
        }
        ViewCompat.requestApplyInsets(binding.diaryListView)
    }

    /**
     * Keeps the last row of the list clear of the bottom sheet and of the button of its collapsed state without
     * leaving the navigation bar's worth of room twice: the sheet and the button report the bounds they draw in with
     * their own navigation bar padding, so the room the list adds on top of the padding it holds for that bar is the
     * reported height minus the padding. The last card then comes to rest where it rested before the list was padded,
     * and only the fast scroller moves up.
     */
    private fun updateListBottomClearance() {
        bottomSheetHeightPx = (lastBottomOverlayHeightPx - binding.diaryListView.paddingBottom).coerceAtLeast(0)
        binding.diaryListView.invalidateItemDecorations()
    }

    /**
     * Puts the bottom sheet away or brings it back, and keeps the setting in step with it so the screen opens the same
     * way the next time (issue #414). Only a tap on the arrow of the sheet or on the collapsed button comes here: the
     * copies of the state the screen takes while opening and returning do not go back into the setting.
     */
    private fun updateBottomSheetCollapsed(collapsed: Boolean) {
        isBottomSheetCollapsed = collapsed
        config.isMainBottomSheetCollapsed = collapsed
    }

    /**
     * Brings the font size and style of the main screen in step with the setting and, when either changed, rebinds
     * the diary cards already laid out in the list so they take the new font at once (issue #480). The bottom sheet
     * and the collapsed button read [mainFontSize] as Compose state and recompose on their own; each card's tag
     * chip row reads its `TagChipFontState` written on the rebind.
     */
    @SuppressLint("NotifyDataSetChanged")
    private fun refreshMainFont() {
        var changed = false
        val fontSize = config.settingFontSizeSp
        if (fontSize != mainFontSize) {
            mainFontSize = fontSize
            changed = true
        }
        val fontName = config.settingFontName
        if (fontName != mainFontName) {
            mainFontName = fontName
            mainFontFamily = FontUtils.getComposeFontFamily(this)
            changed = true
        }
        if (!changed) return
        // Each bound card applies the font size in initTextSize and the typeface in FontUtils when it is bound, so a
        // rebind is what puts the new font on the cards on screen without waiting for them to scroll out and back in.
        diaryMainItemAdapter?.notifyDataSetChanged()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putSerializable(DIARY_MODE, diaryMode)
        super.onSaveInstanceState(outState)
    }

    /**
     * A reading screen that tapped one of its `#tag` chips comes back to this existing main screen
     * (CLEAR_TOP|SINGLE_TOP), so the tag filter it asked for arrives here (issue #270).
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyTagFilterFromIntent(intent)
    }

    private fun applyTagFilterFromIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.hasExtra(TagPickerConstants.SELECTED_TAG_IDS)) {
            // The reading screen asks for the tags it was sent (or the one `#tag` chip it tapped) as a LongArray
            // (issue #463). NO_TAG_ID only marks an empty legacy value and never names a stored tag.
            val tagIds =
                (intent.getLongArrayExtra(TagPickerConstants.SELECTED_TAG_IDS) ?: longArrayOf())
                    .filter { it != TagPickerConstants.NO_TAG_ID }
                    .toSet()
            diaryViewModel.setTagFilters(tagIds)
            intent.removeExtra(TagPickerConstants.SELECTED_TAG_IDS)
        } else if (intent.hasExtra(TagPickerConstants.SELECTED_TAG_ID)) {
            // Single-tag extra kept readable for callers written before multi-tag filtering (issue #463).
            val tagId = intent.getLongExtra(TagPickerConstants.SELECTED_TAG_ID, TagPickerConstants.NO_TAG_ID)
            diaryViewModel.setTagFilters(
                tagId.takeIf { it != TagPickerConstants.NO_TAG_ID }?.let { setOf(it) } ?: emptySet(),
            )
            intent.removeExtra(TagPickerConstants.SELECTED_TAG_ID)
        }
    }

    override fun onResume() {
        super.onResume()
        // A settings backup restored or changed in another screen reaches this screen without a restart: the sheet
        // takes the state the setting now holds each time the screen comes back (issue #414).
        isBottomSheetCollapsed = config.isMainBottomSheetCollapsed
        isDisableFutureDiary = config.disableFutureDiary
        // A font size changed in Settings → Font reaches this existing screen the same way as the settings above
        // (issue #480).
        refreshMainFont()
        // The toolbar is repainted with the primary colour of the current theme in onResume of the base
        // activity, so the chip and the subtitle have to pick up that colour again here.
        updateSubtitle()
        // Keep ADJUST_RESIZE explicitly: below API 30 the window is not edge-to-edge, so the IME resizes the window
        // itself and the bottom sheet relies on that instead of imePadding (see MainBottomSheet).
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
        )
        // The ComposeView can still hold the IME inset of the screen we came back from (e.g. the keyboard was open
        // before this screen went to the background on API < 30), which leaves the bottom sheet floating in the middle
        // of the screen. Ask the view tree for the current insets again so the sheet is laid out against this window.
        ViewCompat.requestApplyInsets(binding.root)
        invalidateOptionsMenu()
        applyBannerContainerMargin()
        diaryViewModel.refreshDiaries()

        if (config.previousActivity == PREVIOUS_ACTIVITY_CREATE) {
            lifecycleScope.launch {
                val maxSequence = diaryViewModel.getMaxDiarySequence()
                binding.diaryListView.layoutManager?.scrollToPosition(
                    getIndexBySequence(
                        maxSequence,
                    ),
                )
                config.previousActivity = -1
            }
        }

        binding.composeView.visibility = View.VISIBLE
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> return handleHomeSelected()
            R.id.checkAll -> handleCheckAllSelected()
            R.id.delete -> handleDeleteSelected()
            R.id.duplication -> handleDuplicationSelected()
            R.id.pdfExport -> handlePdfExportSelected()
            R.id.planner -> handlePlannerSelected()
            R.id.microphone -> handleMicrophoneSelected()
            R.id.openDashboard -> handleOpenDashboardSelected()
            R.id.popupMenu -> handlePopupMenuSelected()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun handleHomeSelected(): Boolean {
        diaryMainItemAdapter?.setDiaryMode(DiaryMode.READ)
        invalidateOptionsMenu()
        return true
    }

    private fun handleCheckAllSelected() {
        diaryMainItemAdapter?.toggleCheckBoxAll()
    }

    private fun handleDeleteSelected() {
        diaryMainItemAdapter?.getSelectedItems()?.run {
            val selectedCount = size
            val selectedIds = map { it.diaryId }
            when (this.isNotEmpty()) {
                true -> {
                    showAlertDialog(
                        getString(
                            R.string.delete_selected_items_confirm,
                            size,
                        ),
                        { _, _ ->
                            lifecycleScope.launch {
                                // The whole selection is deleted in one transaction instead of one write per row.
                                diaryRepository.deleteDiariesByIds(selectedIds)
                                // The selection is one change to the list, so the widget is asked to redraw once after
                                // the last row is deleted instead of once per row (issue #440).
                                DiaryMainWidget.requestUpdate(this@DiaryMainActivity)
                                makeToast(getString(R.string.delete_selected_items_complete, selectedCount))
                            }
                        },
                        { _, _ -> },
                        DialogMode.WARNING,
                        true,
                        getString(R.string.delete),
                        getString(R.string.delete),
                    )
                }

                false -> {
                    showAlertDialog(getString(R.string.no_items_warning))
                }
            }
        }
    }

    private fun handleDuplicationSelected() {
        diaryMainItemAdapter?.getSelectedItems()?.run {
            when (this.isNotEmpty()) {
                true -> {
                    showAlertDialog(
                        getString(
                            R.string.duplicate_selected_items_confirm,
                            size,
                        ),
                        { _, _ ->
                            lifecycleScope.launch {
                                reversed().forEach {
                                    it.isSelected = false
                                    diaryRepository.duplicateDiary(it)
                                }
                                // One redraw for the whole selection, as in the delete above (issue #440).
                                DiaryMainWidget.requestUpdate(this@DiaryMainActivity)
                                Handler(Looper.getMainLooper()).post {
                                    binding.diaryListView.layoutManager?.scrollToPosition(
                                        0,
                                    )
                                }
                            }
                        },
                        { _, _ -> },
                        DialogMode.INFO,
                        true,
                    )
                }

                false -> {
                    showAlertDialog(getString(R.string.no_items_warning))
                }
            }
        }
    }

    private fun handlePdfExportSelected() {
        val selectedItems = diaryMainItemAdapter?.getSelectedItems().orEmpty()
        when {
            selectedItems.isEmpty() -> {
                showAlertDialog(getString(R.string.no_items_warning))
            }

            !PdfExportUtils.isWithinExportLimit(selectedItems.size) -> {
                showAlertDialog(
                    getString(R.string.pdf_export_limit_exceeded, PdfExportUtils.MAX_EXPORT_COUNT),
                )
            }

            else -> {
                // Copy the fields the renderer needs on the main thread before leaving the list model behind.
                val snapshots = selectedItems.map { it.toPdfSnapshot(this@DiaryMainActivity) }
                val encryptedCount = snapshots.count { it.isEncrypt }
                showPdfExportOptionsDialog(snapshots, encryptedEntriesWithoutContent = encryptedCount) { includePhotos ->
                    pendingPdfSnapshots = snapshots
                    pendingPdfIncludePhotos = includePhotos
                    startPdfSaveLocation(
                        PdfExportUtils.buildMultiExportFileName(System.currentTimeMillis()),
                        requestWritePdfLauncher,
                    )
                }
            }
        }
    }

    private fun exportPdfTo(uri: Uri) {
        val snapshots = pendingPdfSnapshots
        if (snapshots.isEmpty()) return
        val includePhotos = pendingPdfIncludePhotos
        pendingPdfSnapshots = emptyList()

        diaryViewModel.loadingMessage = getString(R.string.pdf_export_in_progress)
        diaryViewModel.isLoading = true
        lifecycleScope.launch {
            val pageCount =
                try {
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(uri)?.use { outputStream ->
                            DiaryPdfExporter.export(
                                this@DiaryMainActivity,
                                snapshots,
                                includePhotos,
                                null,
                                outputStream,
                            )
                        } ?: throw IllegalStateException("Could not open the selected PDF file")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(AAF_TEST, "Failed to export PDF", e)
                    null
                } finally {
                    diaryViewModel.isLoading = false
                    diaryViewModel.loadingMessage = null
                }

            if (isFinishing || isDestroyed) return@launch
            when (pageCount) {
                null -> {
                    showAlertDialog(getString(R.string.pdf_export_failed))
                }

                else -> {
                    diaryMainItemAdapter?.setDiaryMode(DiaryMode.READ)
                    invalidateOptionsMenu()
                    showPdfExportResultDialog(uri, pageCount)
                }
            }
        }
    }

    private fun handlePlannerSelected() {
        val calendarIntent = Intent(this@DiaryMainActivity, me.blog.korn123.easydiary.presentation.calendar.CalendarActivity::class.java)
        TransitionHelper.startActivityWithTransition(this@DiaryMainActivity, calendarIntent)
    }

    private fun handleMicrophoneSelected() {
        showSpeechDialog()
    }

    private fun handleOpenDashboardSelected() {
        TransitionHelper.startActivityWithTransition(
            this@DiaryMainActivity,
            Intent(this@DiaryMainActivity, DashboardActivity::class.java),
        )
    }

    private fun handlePopupMenuSelected() {
        openCustomOptionMenu()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        when (diaryMode) {
            DiaryMode.READ -> {
                supportActionBar?.setDisplayHomeAsUpEnabled(false)
                menuInflater.inflate(R.menu.activity_diary_main, menu)
            }

            DiaryMode.DELETE -> {
                supportActionBar?.setDisplayHomeAsUpEnabled(true)
                supportActionBar?.setHomeAsUpIndicator(R.drawable.ic_cross)
                menuInflater.inflate(R.menu.activity_diary_main_delete, menu)
                applyFontToMenuItem(menu.findItem(R.id.pdfExport))
                applyFontToMenuItem(menu.findItem(R.id.delete))
            }
        }
        return true
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private fun checkBundle(savedInstanceState: Bundle?) {
        when (savedInstanceState == null) {
            true -> {
                checkWhatsNewDialog()
            }

            false -> {
                diaryMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // API 33 이상: Class를 직접 넘겨서 타입 안전하게 꺼냄
                    savedInstanceState.getSerializable(DIARY_MODE, DiaryMode::class.java)
                } else {
                    // `Bundle.getSerializable(String)` is deprecated from API 33, which has the typed overload the
                    // branch above uses; this one is the signature Android 12L and below need.
                    @Suppress("DEPRECATION")
                    savedInstanceState.getSerializable(DIARY_MODE) as? DiaryMode
                } ?: DiaryMode.READ
            }
        }
    }

    private suspend fun setupReviewFlow() {
        if (config.enableReviewFlow) {
            config.appExecutionCount += 1
            if (config.appExecutionCount > 30 && diaryViewModel.getDiaryCount() > 300) startReviewFlow()
            if (config.enableDebugOptionToastReviewFlowInfo) makeToast("appExecutionCount: ${config.appExecutionCount}")
        }
    }

    private fun setupPhotoHighlight() {
        // Called from the onCreate coroutine after suspending repository calls, so the screen may already be
        // finishing or have saved its state (the user left the app) by the time it runs. The banner is decorative
        // and is added again on the next onCreate, so this transaction is allowed to be lost with the state
        // instead of throwing IllegalStateException from commit() (issue #490).
        if (isFinishing || isDestroyed) return
        supportFragmentManager.beginTransaction().run {
            replace(
                R.id.layout_banner_container,
                PhotoHighlightFragment().apply {
                    arguments =
                        Bundle().apply {
                            putInt(PhotoHighlightConstants.PAGE_STYLE, PageStyle.MULTI_PAGE_SCALE)
                            putFloat(PhotoHighlightConstants.REVEAL_WIDTH, 20F)
                            putFloat(PhotoHighlightConstants.PAGE_MARGIN, 5F)
                            putBoolean(PhotoHighlightConstants.AUTO_PLAY, true)
                        }
                    togglePhotoHighlightCallback =
                        { isVisible: Boolean -> togglePhotoHighlight(isVisible) }
                },
            )
            commitAllowingStateLoss()
        }
    }

    private fun togglePhotoHighlight(isVisible: Boolean) {
        if (config.enableDebugOptionToastPhotoHighlightUpdateTime) {
            makeToast(
                "History Highlight Last updated time: ${
                    System.currentTimeMillis().minus(lastHistoryCheckMillis) / 1000
                }seconds ago",
            )
        }

        when (isVisible) {
            true -> {
                binding.layoutBannerContainer.visibility = View.VISIBLE
                if (isLandScape()) {
                    val point = getDefaultDisplay()
                    val historyWidth = (point.x / 2.5).toInt()
                    binding.layoutBannerContainer.layoutParams.width = historyWidth

                    // 1. Android 15(Vanilla Ice Cream) 이상일 때만 좌우 인셋 합산. 시스템 바(가로 3버튼 내비게이션의
                    //    측면 바)와 디스플레이 컷아웃을 함께 읽어 main_holder 의 좌우 패딩과 compose_view 의 좌우
                    //    마진과 같은 값을 뺀다.
                    val horizontalInsets =
                        if (isVanillaIceCreamPlus()) {
                            val insets =
                                ViewCompat.getRootWindowInsets(binding.root)?.getInsets(
                                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
                                )
                            (insets?.left ?: 0) + (insets?.right ?: 0)
                        } else {
                            0
                        }

                    // 2. 최종 너비 계산
                    val calculatedWidth = point.x - historyWidth - horizontalInsets

                    // 3. 중복되는 layoutParams 설정 단일화
                    listOf(binding.diaryListView, binding.composeView).forEach { view ->
                        view.layoutParams = view.layoutParams.apply { width = calculatedWidth }
                    }
                }
            }

            false -> {
                binding.run {
                    layoutBannerContainer.visibility = View.GONE
                    if (isLandScape()) {
                        diaryListView.layoutParams.width = RecyclerView.LayoutParams.MATCH_PARENT
                        // The sheet got the narrowed width while the banner was shown; give it back its wrap_content
                        // width so it fills the safe area between compose_view's horizontal margins again.
                        composeView.layoutParams.width = ViewGroup.LayoutParams.WRAP_CONTENT
                    }
                }
            }
        }
    }

    private fun applyBannerContainerMargin() {
        binding.layoutBannerContainer.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = if (config.enableCardViewPolicy) dpToPixel(3f) else dpToPixel(1f)
        }
    }

    private fun setupPopupMenu() {
        val customItemClickListener =
            View.OnClickListener {
                when (it.id) {
                    R.id.postCard -> {
                        openPostcardViewer()
                    }

                    R.id.attachedPhotoGallery -> {
                        Intent(this@DiaryMainActivity, GalleryActivity::class.java).run {
                            TransitionHelper.startActivityWithTransition(
                                this@DiaryMainActivity,
                                this,
                            )
                        }
                    }

                    R.id.chart -> {
                        TransitionHelper.startActivityWithTransition(
                            this@DiaryMainActivity,
                            Intent(this@DiaryMainActivity, StatisticsActivity::class.java),
                        )
                    }

                    R.id.settings -> {
                        TransitionHelper.startActivityWithTransition(
                            this@DiaryMainActivity,
                            Intent(this@DiaryMainActivity, SettingsActivity::class.java),
                        )
                    }

                    R.id.gridLayout -> {
                        openGridSettingDialog(
                            binding.mainHolder,
                            GridSpanMode.DIARY_MAIN,
                        ) { spanCount ->
                            gridLayoutManager.spanCount = spanCount
                            binding.diaryListView.invalidateItemDecorations()
                        }
                    }
                }
                Handler(Looper.getMainLooper()).post { popupWindow?.dismiss() }
            }

        popupMenuBinding.run {
            updateAppViews(this.root)
            updateTextColors(this.root)
            FontUtils.setFontsTypeface(this@DiaryMainActivity, null, this.root, true)
            postCard.setOnClickListener(customItemClickListener)
            attachedPhotoGallery.setOnClickListener(customItemClickListener)
            chart.setOnClickListener(customItemClickListener)
            settings.setOnClickListener(customItemClickListener)
            gridLayout.setOnClickListener(customItemClickListener)
        }
    }

    /**
     * Asks for the notification permission once on the first launch where it is still off.
     *
     * Notifications are behind more than the schedules: a backup or recovery reports its progress and result through
     * one, and the overdue-task reminder posts one too. The request therefore no longer waits for a schedule to be
     * turned on. It is asked once, so a refusal is not brought up on every launch and no dialog follows the answer;
     * the screens whose feature needs a notification (schedules, the overdue-task setting, backup and recovery)
     * explain the state and offer the app's notification settings when that feature is run.
     *
     * A user who declined the request in an earlier version keeps that answer, and Android will not put its dialog up
     * again once notifications were turned off in the settings.
     */
    private fun confirmPrePermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (canPostNotifications()) return
        if (config.postNotificationsRequested) return
        config.postNotificationsRequested = true
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) return
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_CODE_NOTIFICATION,
        )
    }

    private fun openCustomOptionMenu() {
        // The option menu items read the M step of the font size setting (style `text_popup_menu_item`), applied each
        // time the menu opens so a font size change in the settings is in effect (issue #615).
        initTextSize(popupMenuBinding.root)
        FontUtils.setFontsTypeface(this@DiaryMainActivity, null, popupMenuBinding.root, true)

        popupWindow =
            EasyDiaryUtils.openCustomOptionMenu(
                popupMenuBinding.root,
                findViewById(R.id.compose_view),
            )
        popupMenuBinding.run {
            updateDrawableColorInnerCardView(imgPostcard)
            updateDrawableColorInnerCardView(imgAttachedPhotoGallery)
            updateDrawableColorInnerCardView(imgStatistics)
            updateDrawableColorInnerCardView(imgGridLayout)
            updateDrawableColorInnerCardView(imgSettings)
        }
    }

    private fun openPostcardViewer() {
        val postCardViewer = Intent(this@DiaryMainActivity, PostcardViewerActivity::class.java)
        TransitionHelper.startActivityWithTransition(this@DiaryMainActivity, postCardViewer)
    }

    private fun moveToday() {
        var position: Int
        val tomorrowTimeMillis =
            EasyDiaryUtils.getCalendarInstance(false, Calendar.DAY_OF_MONTH, 1).timeInMillis
        val filteredDiary =
            diaryList.filter { diary -> diary.currentTimeMillis < tomorrowTimeMillis }
        val target = filteredDiary.maxByOrNull { diary -> diary.currentTimeMillis }
        target?.let {
            position = getIndexBySequence(target.diaryId)
            if (position != -1) {
                (binding.diaryListView.layoutManager as GridLayoutManager).scrollToPositionWithOffset(
                    position,
                    0,
                )
            }
        }
    }

    private fun getIndexBySequence(sequence: Long): Int {
        var targetIndex = -1
        diaryList.forEachIndexed { index, diary ->
            if (diary.diaryId == sequence) {
                targetIndex = index
                return@forEachIndexed
            }
        }
        return targetIndex
    }

    private fun selectFeelingSymbol(index: Int = SYMBOL_SELECT_ALL) {
        val targetSymbol = if (index == 0) SYMBOL_SELECT_ALL else index
        updateSymbolSequence(targetSymbol)
        diaryViewModel.symbolSequence.value = targetSymbol
    }

    private fun showSpeechDialog() {
        try {
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                }.run { requestSpeechInputLauncher.launch(this) }
        } catch (_: ActivityNotFoundException) {
            showAlertDialog(getString(R.string.recognizer_intent_not_found_message))
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun observeDataStreams() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    diaryViewModel.diaries.collect { items ->
                        diaryList.clear()
                        diaryList.addAll(items)
                        diaryMainItemAdapter?.currentQuery = diaryViewModel.query.value
                        diaryMainItemAdapter?.notifyDataSetChanged()

                        binding.run {
                            if (diaryList.isEmpty()) {
                                diaryListView.visibility = View.GONE
                                textNoDiary.visibility = View.VISIBLE
                                if (diaryMode == DiaryMode.DELETE) {
                                    diaryMainItemAdapter?.setDiaryMode(DiaryMode.READ)
                                    invalidateOptionsMenu()
                                }
                            } else {
                                diaryListView.visibility = View.VISIBLE
                                textNoDiary.visibility = View.GONE
                            }
                        }

                        supportActionBar?.run {
                            title = String.EMPTY
                        }
                    }
                }

                launch {
                    diaryViewModel.taskTodoCount.collect { count ->
                        lastTaskTodoCount = count
                        updateSubtitle()
                    }
                }

                launch {
                    diaryViewModel.query.collect { query ->
                        diaryMainItemAdapter?.currentQuery = query
                    }
                }
            }
        }
    }

    private fun initDiaryGrid() {
        diaryMainItemAdapter =
            DiaryMainItemAdapter(
                this,
                lifecycleScope,
                diaryList,
                itemClickCallback = {
                    val detailIntent = Intent(this@DiaryMainActivity, DiaryReadingActivity::class.java)
                    detailIntent.putExtra(DIARY_SEQUENCE, it.diaryId)
                    detailIntent.putExtra(SELECTED_SEARCH_QUERY, diaryViewModel.query.value)
                    detailIntent.putExtra(SELECTED_SYMBOL_SEQUENCE, viewModel.symbol.value)
                    // Keeps swiping in the reading screen inside the tags the main screen is filtered by (#270, #463).
                    detailIntent.putExtra(
                        TagPickerConstants.SELECTED_TAG_IDS,
                        diaryViewModel.selectedTagIds.value.toLongArray(),
                    )
                    TransitionHelper.startActivityWithTransition(this@DiaryMainActivity, detailIntent)
                },
                itemLongClickCallback = {
                    diaryMainItemAdapter?.setDiaryMode(DiaryMode.DELETE)
                    invalidateOptionsMenu()
                },
                itemTagClickCallback = { tag ->
                    diaryViewModel.toggleTagFilter(tag.tagId)
                },
            )

        gridLayoutManager = GridLayoutManager(this@DiaryMainActivity, diaryMainSpanCount())
        binding.diaryListView.run {
            adapter = diaryMainItemAdapter
            layoutManager = gridLayoutManager
            // The room of the last row changes while the sheet is put away and brought back, so the decoration reads it
            // from the field the inset callbacks keep up to date.
            addItemDecoration(
                GridItemDecorationDiaryMain(
                    resources.getDimensionPixelSize(R.dimen.component_margin_small),
                    this@DiaryMainActivity,
                ) { bottomSheetHeightPx },
            )
            setPopUpTypeface(FontUtils.getCommonTypeface(this@DiaryMainActivity))
        }
    }

    private fun setupComposeView() {
        binding.composeView.setContent {
            val currentQuery by diaryViewModel.query.collectAsState()
            val items by diaryViewModel.diaries.collectAsStateWithLifecycle()
            val currentSymbol by viewModel.symbol.collectAsState()
            val tags by diaryViewModel.tagsInUse.collectAsStateWithLifecycle()
            val selectedTagIds by diaryViewModel.selectedTagIds.collectAsStateWithLifecycle()
            val density = LocalDensity.current
            // How much room the list keeps at its bottom for whatever stands over it there, in px: the sheet while
            // it is open, the button of its collapsed state while it is put away. Both report the bounds they draw in
            // down to the edge of the screen, navigation bar included, so the room is settled against the padding of
            // the list rather than taken as it is.
            val setListBottomInset: (Dp) -> Unit = { inset ->
                lastBottomOverlayHeightPx = with(density) { inset.roundToPx() }
                updateListBottomClearance()
            }

            AppTheme {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            // The ComposeView sits inside the horizontal safe area through its view margins
                            // (applyHorizontalSystemBarMargins -> the listener on the CoordinatorLayout, since Compose
                            // keeps its own insets listener on the ComposeView). Compose still receives the full
                            // window insets, so the side navigation bar of landscape 3-button navigation is consumed
                            // here: the sheet's and the collapsed button's navigationBarsPadding() then keeps only
                            // the bottom bar instead of padding for the side bar a second time.
                            .consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    // The sheet and the button of its collapsed state change places with a transition instead of
                    // being swapped at once: the sheet leaves downward while the button fades in over it.
                    AnimatedVisibility(
                        visible = !isBottomSheetCollapsed,
                        enter = slideInVertically(animationSpec = tween(300)) { it } + fadeIn(animationSpec = tween(300)),
                        exit = slideOutVertically(animationSpec = tween(300)) { it } + fadeOut(animationSpec = tween(300)),
                    ) {
                        MainBottomSheet(
                            title = "[Total: ${getString(R.string.diary_count_format, items.size)}] ${stringResource(id = R.string.guide_message_2)}",
                            currentQuery = currentQuery,
                            symbolSequence = currentSymbol,
                            fontSize = mainFontSize,
                            fontFamily = mainFontFamily,
                            tags = tags,
                            selectedTagIds = selectedTagIds,
                            onTagFilterClick = { tag ->
                                // A tag chip toggles its tag in the filter, and the 'All' chip clears every selected
                                // tag, so the row needs no separate clear control besides its 'All' chip (#270, #463).
                                when (tag) {
                                    null -> diaryViewModel.clearTagFilter()
                                    else -> diaryViewModel.toggleTagFilter(tag.tagId)
                                }
                            },
                            onMicrophoneClick = { showSpeechDialog() },
                            onMoveToday = { moveToday() },
                            disableFutureDiary = isDisableFutureDiary,
                            onToggleFutureDiary = {
                                val next = !isDisableFutureDiary
                                isDisableFutureDiary = next
                                config.disableFutureDiary = next
                                diaryViewModel.refreshDiaries()
                                DiaryMainWidget.requestUpdate(this@DiaryMainActivity)
                            },
                            onFeelingSymbolClick = {
                                lifecycleScope.launch {
                                    openFeelingSymbolDialog(
                                        getString(R.string.diary_symbol_search_message),
                                        viewModel.symbol.value,
                                        diaryViewModel.getSymbolUsedCountMap(true),
                                    ) { symbolSequence ->
                                        selectFeelingSymbol(symbolSequence)
                                    }
                                }
                            },
                            clearFilter = {
                                selectFeelingSymbol()
                                diaryViewModel.query.value = String.EMPTY
                            },
                            callbackQuery = { query ->
                                diaryViewModel.query.value = query
                            },
                            onMenuClick = {
                                openCustomOptionMenu()
                            },
                            onMoveTop = {
                                binding.diaryListView.layoutManager?.scrollToPosition(0)
                            },
                            onMoveBottom = {
                                binding.diaryListView.adapter?.itemCount?.let { count ->
                                    if (count > 0) {
                                        binding.diaryListView.layoutManager?.scrollToPosition(count - 1)
                                    }
                                }
                            },
                            onCollapseClick = { updateBottomSheetCollapsed(true) },
                            onHeightChanged = { height ->
                                // The sheet keeps reporting its bounds while it slides out, and those are stale
                                // for a list that is already making room for the collapsed button only.
                                if (!isBottomSheetCollapsed) setListBottomInset(height)
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = isBottomSheetCollapsed,
                        enter = fadeIn(animationSpec = tween(250, delayMillis = 50)),
                        exit = fadeOut(animationSpec = tween(200)),
                    ) {
                        CollapsedBottomSheetButton(
                            onExpandClick = { updateBottomSheetCollapsed(false) },
                            fontSize = mainFontSize,
                            onHeightChanged = { height ->
                                // Likewise, the button keeps its bounds while it fades out to the sheet's return.
                                // Its bounds stop at the button itself, so the last card of the list would come to
                                // rest right against it; the list adds a little air above the button for that.
                                if (isBottomSheetCollapsed) setListBottomInset(height + COLLAPSED_BUTTON_CLEARANCE)
                            },
                        )
                    }
                }
            }
        }

        binding.partialComposeLoadingScreen.composeView.setContent {
            AppTheme {
                AnimatedVisibility(
                    visible = diaryViewModel.isLoading,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    LoadingScreen(message = diaryViewModel.loadingMessage)
                }
            }
        }
    }

    private fun showDebugNotificationInfo() {
        if (config.enableDebugOptionToastNotificationInfo) {
            makeToast(
                "Notification id is ${
                    intent.getIntExtra(
                        NOTIFICATION_ID,
                        -1,
                    )
                }",
            )
            intent.getStringExtra(NOTIFICATION_INFO)?.let { makeToast("Notification info is $it") }
        }
    }

    private fun setupDiaryListScrollListener() {
        binding.diaryListView.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(
                    recyclerView: RecyclerView,
                    newState: Int,
                ) {
                    super.onScrollStateChanged(recyclerView, newState)
                    Log.d(AAF_TEST, "onScrollStateChanged: newState-$newState")
                    when (newState) {
                        RecyclerView.SCROLL_STATE_IDLE -> {
                            showBottomToolbar()
                        }

                        else -> {
                            if (recyclerView.canScrollVertically(
                                    ScrollDirection.UP,
                                )
                            ) {
                                hideBottomToolbar()
                            }
                        }
                    }
                }
            },
        )
    }
}
