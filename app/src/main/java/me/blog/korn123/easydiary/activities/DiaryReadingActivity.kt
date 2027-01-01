package me.blog.korn123.easydiary.activities

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.isNotEmpty
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ActivityDiaryReadingBinding
import me.blog.korn123.easydiary.databinding.DialogHighlightKeywordBinding
import me.blog.korn123.easydiary.databinding.FragmentDiaryReadBinding
import me.blog.korn123.easydiary.databinding.PopupEncryptionBinding
import me.blog.korn123.easydiary.databinding.PopupMenuReadBinding
import me.blog.korn123.easydiary.domain.model.DiaryPdfSnapshot
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.clearHoldOrientation
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.holdCurrentOrientation
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.isAccessFromOutside
import me.blog.korn123.easydiary.extensions.isLabFlavor
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.mainActivityIntent
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.pushMarkDown
import me.blog.korn123.easydiary.extensions.shouldShowDDayBadge
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.showPdfExportOptionsDialog
import me.blog.korn123.easydiary.extensions.showPdfExportResultDialog
import me.blog.korn123.easydiary.extensions.startMainActivityWithClearTask
import me.blog.korn123.easydiary.extensions.startPdfSaveLocation
import me.blog.korn123.easydiary.extensions.toPdfSnapshot
import me.blog.korn123.easydiary.extensions.topInScrollContent
import me.blog.korn123.easydiary.extensions.updateAlertDialogWithIcon
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateCardViewPolicy
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.helper.AAF_TEST
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_INDEX
import me.blog.korn123.easydiary.helper.DIARY_CONTENTS_BODY_OFFSET
import me.blog.korn123.easydiary.helper.DIARY_CONTENTS_SCROLL_Y
import me.blog.korn123.easydiary.helper.DIARY_ENCRYPT_PASSWORD
import me.blog.korn123.easydiary.helper.DIARY_EXECUTION_MODE
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.DiaryReadingConstants
import me.blog.korn123.easydiary.helper.EXECUTION_MODE_ACCESS_FROM_OUTSIDE
import me.blog.korn123.easydiary.helper.SELECTED_SEARCH_QUERY
import me.blog.korn123.easydiary.helper.SELECTED_SYMBOL_SEQUENCE
import me.blog.korn123.easydiary.helper.TagPickerConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.helper.TreeConstants.IS_TREE_TIMELINE_LAUNCH_MODE_DEFAULT
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.components.TagChip
import me.blog.korn123.easydiary.presentation.components.TagChipFontState
import me.blog.korn123.easydiary.presentation.diary.DiaryReadViewModel
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.presentation.diary.LinkedDiaryViewModel
import me.blog.korn123.easydiary.presentation.main.components.LegacyDiarySubItemCard
import me.blog.korn123.easydiary.presentation.photoviewer.PhotoViewPagerActivity
import me.blog.korn123.easydiary.presentation.settings.components.CategoryTitleCard
import me.blog.korn123.easydiary.presentation.tag.TagPickerActivity
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.presentation.tree.TreeTimelineActivity
import me.blog.korn123.easydiary.utils.ClickableLinkUtils
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.DiaryLinkUtils
import me.blog.korn123.easydiary.utils.DiaryPdfExporter
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils.createAttachedPhotoViewForFlexBox
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.utils.JasyptUtils
import me.blog.korn123.easydiary.utils.PdfExportUtils
import me.blog.korn123.easydiary.widgets.DiaryMainWidget
import java.util.Locale
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.domain.model.Tag as TagDomain

/**
 * Created by CHO HANJOONG on 2017-03-16.
 */
@AndroidEntryPoint
class DiaryReadingActivity : EasyDiaryActivity() {
    private lateinit var sectionsPagerAdapter: SectionsPagerAdapter
    private lateinit var binding: ActivityDiaryReadingBinding
    private lateinit var popupEncryptionBinding: PopupEncryptionBinding
    private lateinit var dialogHighlightKeywordBinding: DialogHighlightKeywordBinding
    private var textToSpeech: TextToSpeech? = null
    private var isTtsInitialized = false
    private var pendingSpeechText: String? = null
    private val diaryList: ArrayList<DiaryDomain> = arrayListOf()
    private var isDiaryLinkEntry = false

    private fun getFragmentAt(position: Int = binding.diaryViewPager.currentItem): PlaceholderFragment? {
        val sequence = diaryList.getOrNull(position)?.diaryId ?: return null
        return getFragmentOf(sequence)
    }

    /** The fragment showing the entry [sequence], whether or not the pager still draws it. */
    private fun getFragmentOf(sequence: Long): PlaceholderFragment? =
        supportFragmentManager.findFragmentByTag("f$sequence") as? PlaceholderFragment
            ?: supportFragmentManager.fragments.firstOrNull { fragment ->
                fragment is PlaceholderFragment && fragment.isAdded && fragment.getSequence() == sequence
            } as? PlaceholderFragment

    private val selectValueLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val fragment = getFragmentAt() ?: return@registerForActivityResult
                val selectedValue = result.data?.getLongExtra("sequence", 0)

                showAlertDialog(
                    getString(R.string.link_entry_confirm),
                    { _, _ ->
                        lifecycleScope.launch {
                            selectedValue?.let {
                                diaryViewModel.findDiaryById(fragment.getSequence())?.let {
                                    if (it.linkedDiaries.contains(selectedValue)) {
                                        makeSnackBar(getString(R.string.link_entry_already_linked))
                                    } else {
                                        it.linkedDiaries.add(selectedValue)
                                        diaryRepository.updateDiaryWithPhotos(it)
                                        fragment.initContents()
                                    }
                                }
                            }
                        }
                    },
                    { _, _ ->
                        lifecycleScope.launch {
                            selectedValue?.let {
                                diaryViewModel.findDiaryById(selectedValue)?.let {
                                    if (it.linkedDiaries.contains(fragment.getSequence())) {
                                        makeSnackBar(getString(R.string.link_entry_already_linked))
                                    } else {
                                        it.linkedDiaries.add(fragment.getSequence())
                                        diaryRepository.updateDiaryWithPhotos(it)
                                        fragment.initContents()
                                    }
                                }
                            }
                        }
                    },
                    { _, _ -> },
                    DialogMode.INFO,
                    true,
                    getString(R.string.link_entry),
                    getString(R.string.link_entry_as_child),
                    getString(R.string.link_entry_as_parent),
                    getString(R.string.link_entry_later),
                )
            }
        }

    /**
     * The entry whose tags the open picker edits. The answer is written to this entry even if the picker
     * comes back to a pager that has moved on.
     */
    private var pendingTagSequence: Long? = null

    /**
     * The tag picker of the entry this screen shows (issue #270). Like the 'Link entry' picker, the answer is
     * stored at once and the screen redraws, so a reader can tag an old entry without opening the editor.
     */
    private val requestTagPicker =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            val sequence = pendingTagSequence ?: return@registerForActivityResult
            pendingTagSequence = null
            if (result.resultCode != RESULT_OK) return@registerForActivityResult
            val selectedNames =
                result.data
                    ?.getStringArrayListExtra(TagPickerConstants.RESULT_SELECTED_TAG_NAMES)
                    .orEmpty()
            lifecycleScope.launch {
                // Only the tags of the entry are written: its contents, photos and links stay as they are, and a
                // name the picker created becomes a stored tag here with the entry that carries it.
                diaryRepository.updateDiaryTags(
                    sequence,
                    selectedNames.map { name -> TagDomain(name = name) },
                )
                getFragmentOf(sequence)?.initContents()
            }
        }

    private var pendingPdfSnapshots: List<DiaryPdfSnapshot> = emptyList()
    private var pendingPdfIncludePhotos = false
    private var pendingPdfDecryptKey: String? = null

    private val requestWritePdfLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.let { uri -> exportPdfTo(uri) }
            }
        }

    @SuppressLint("NotifyDataSetChanged")
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pendingTagSequence = savedInstanceState?.getLong(TagPickerConstants.PENDING_TAG_SEQUENCE)?.takeIf { it > 0L }
        isDiaryLinkEntry = applyDiaryLinkIntent()

        popupEncryptionBinding = PopupEncryptionBinding.inflate(layoutInflater)
        dialogHighlightKeywordBinding = DialogHighlightKeywordBinding.inflate(layoutInflater)
        binding =
            ActivityDiaryReadingBinding.inflate(layoutInflater).apply {
                setContentView(root)
                appBarLayout.applyAppBarSystemBarInsets()
                setSupportActionBar(toolbar)
                supportActionBar?.run {
                    title = String.EMPTY
                    setDisplayHomeAsUpEnabled(true)
                }
                partialComposeLoadingScreen.composeView.setContent {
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

        val query = intent.getStringExtra(SELECTED_SEARCH_QUERY)
        val symbolSequence = intent.getIntExtra(SELECTED_SYMBOL_SEQUENCE, 0)
        // The main screen hands over its tag filter so that swiping here stays inside the same (OR) filter (#270,
        // #463). The single-tag extra is kept readable for callers written before multi-tag filtering.
        val tagIds: Set<Long> =
            intent.getLongArrayExtra(TagPickerConstants.SELECTED_TAG_IDS)?.let { ids ->
                ids.filter { it > 0L }.toSet()
            } ?: intent
                .getLongExtra(TagPickerConstants.SELECTED_TAG_ID, TagPickerConstants.NO_TAG_ID)
                .takeIf { it > 0L }
                ?.let { setOf(it) }
                ?: emptySet()
        sectionsPagerAdapter = SectionsPagerAdapter(this, diaryList, query)
        setupViewPager()

        lifecycleScope.launch {
            diaryViewModel.isLoading = true
            diaryList.run {
                clear()
                addAll(
                    when (intent.getStringExtra(DiaryComponentConstants.MODE_FLAG) == null) {
                        true -> {
                            diaryViewModel.findDiary(
                                query,
                                config.diarySearchQueryCaseSensitive,
                                0,
                                0,
                                symbolSequence,
                                tagIds = tagIds,
                            )
                        }

                        false -> {
                            diaryViewModel.applyFilter(
                                intent.getStringExtra(
                                    DiaryComponentConstants.MODE_FLAG,
                                ),
                            )
                        }
                    },
                )
            }

            val requestedSequence =
                if (savedInstanceState == null) {
                    intent.getLongExtra(DIARY_SEQUENCE, -1)
                } else {
                    savedInstanceState.getLong(DIARY_SEQUENCE, -1)
                }

            if (isDiaryLinkEntry && savedInstanceState == null && !containsDiary(requestedSequence)) {
                diaryViewModel.isLoading = false
                makeToast(getString(R.string.diary_link_not_found))
                startMainActivityWithClearTask()
                return@launch
            }

            sectionsPagerAdapter.notifyDataSetChanged()

            val targetIndex = sectionsPagerAdapter.sequenceToPageIndex(requestedSequence)

            if (targetIndex >= 0) {
                binding.diaryViewPager.post {
                    binding.diaryViewPager.setCurrentItem(targetIndex, false)
                }
            }

            diaryViewModel.isLoading = false
        }
    }

    /**
     * Resolves the diary sequence from the deep link (easydiary://diary/{sequence})
     * so that the linked diary is shown first when the app is opened from outside.
     */
    private fun applyDiaryLinkIntent(): Boolean {
        val diarySequence = DiaryLinkUtils.parseDiarySequence(intent.data) ?: return false
        intent.putExtra(DIARY_SEQUENCE, diarySequence)
        intent.putExtra(DIARY_EXECUTION_MODE, EXECUTION_MODE_ACCESS_FROM_OUTSIDE)
        return true
    }

    private fun containsDiary(sequence: Long): Boolean = diaryList.any { it.diaryId == sequence }

    private fun copyDiaryLink(sequence: Long) {
        val diaryLink = DiaryLinkUtils.createDiaryLinkUrl(sequence)
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), diaryLink))
        makeSnackBar(getString(R.string.copy_diary_link_success))
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onResume() {
        super.onResume()
        if (diaryList.isNotEmpty()) {
            sectionsPagerAdapter.notifyDataSetChanged()
            getFragmentAt()?.run {
                if (isAdded) initContents()
            }
        }
    }

    override fun onPause() {
        super.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        destroyModule()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        getFragmentAt()?.let { fragment ->
            outState.putLong(DIARY_SEQUENCE, fragment.getSequence())
        }
        // A picker the system re-creates this screen under still comes back with an answer for this entry.
        pendingTagSequence?.let { outState.putLong(TagPickerConstants.PENDING_TAG_SEQUENCE, it) }
        super.onSaveInstanceState(outState)
    }

    var dialogSearch: AlertDialog? = null
    var searchIndexes = arrayListOf<Int>()
    var currentIndexesSequence = 0

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val fragment = getFragmentAt()
        if (fragment is PlaceholderFragment) {
            when (item.itemId) {
                android.R.id.home -> {
                    if (isAccessFromOutside()) {
                        startMainActivityWithClearTask()
                    } else {
                        finishActivityWithPauseLock()
                    }
                }

                R.id.edit -> {
                    lifecycleScope.launch {
                        if (fragment.isEncryptContents()) {
                            showEncryptPagePopup(fragment, DiaryReadingConstants.EDITING) { inputPass ->
                                startEditing(fragment, inputPass)
                            }
                        } else {
                            startEditing(fragment)
                        }
                    }
                }

                R.id.speechOutButton -> {
                    initModule(fragment.getDiaryContents())
                }

                R.id.popupMenu -> {
                    createCustomOptionMenu()
                }
            }
        }
        return true
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_diary_reading, menu)
        return true
    }

    private fun startEditing(
        fragment: PlaceholderFragment,
        inputPass: String? = null,
    ) {
        val updateDiaryIntent =
            Intent(this@DiaryReadingActivity, DiaryEditingActivity::class.java).apply {
                putExtra(DIARY_SEQUENCE, fragment.getSequence())
                putExtra(DIARY_CONTENTS_SCROLL_Y, fragment.getContentsPositionY())
                putExtra(DIARY_CONTENTS_BODY_OFFSET, fragment.getContentsBodyOffset())
                inputPass?.let {
                    putExtra(DIARY_ENCRYPT_PASSWORD, it)
                }
            }
        TransitionHelper.startActivityWithTransition(this@DiaryReadingActivity, updateDiaryIntent)
    }

    private fun showEncryptPagePopup(
        fragment: PlaceholderFragment,
        workMode: String,
        callback: ((inputPass: String) -> Unit)? = null,
    ) {
        popupEncryptionBinding.run {
            updateDrawableColorInnerCardView(closePopup)
            var inputPass = String.EMPTY
            var confirmPass = String.EMPTY
            holdCurrentOrientation()
            val popupView =
                root.apply {
                    setBackgroundColor(ColorUtils.setAlphaComponent(config.backgroundColor, 250))
                    decMode1.setTextColor(config.textColor)
                    decMode2.setTextColor(config.textColor)
                }

            val width = LinearLayout.LayoutParams.MATCH_PARENT
            val height = LinearLayout.LayoutParams.MATCH_PARENT
            val popupWindow =
                PopupWindow(popupView, width, height, true).apply {
                    showAtLocation(
                        findViewById<ViewGroup>(android.R.id.content).rootView,
                        Gravity.CENTER,
                        0,
                        0,
                    )
                }

            closePopup.setOnClickListener {
                it.postDelayed({
                    popupWindow.dismiss()
                    clearHoldOrientation()
                }, 300)
            }

            configureEncryptionWorkMode(workMode)

            val onclickListener =
                View.OnClickListener { v ->
                    clearPassView()
                    inputPass = handleKeypadClick(v.id, inputPass)
                    updatePassIndicator(inputPass)

                    if (inputPass.length == 6) {
                        val (newConfirmPass, newInputPass) =
                            handlePinSubmission(
                                inputPass = inputPass,
                                confirmPass = confirmPass,
                                workMode = workMode,
                                fragment = fragment,
                                callback = callback,
                                popupWindow = popupWindow,
                            )
                        confirmPass = newConfirmPass
                        inputPass = newInputPass
                        clearPassView()
                    }
                }

            setupKeypadListeners(onclickListener)

            run {
                initTextSize(this.root)
                updateTextColors(this.root)
                updateAppViews(this.root)
                updateCardViewPolicy(this.root)
            }
            FontUtils.setFontsTypeface(applicationContext, null, popupView, true)
        }
    }

    private fun PopupEncryptionBinding.configureEncryptionWorkMode(workMode: String) {
        when (workMode) {
            DiaryReadingConstants.ENCRYPTION -> {
                description.text = getString(R.string.diary_encryption_title)
                guideMessage.text = getString(R.string.diary_encryption_guide)
                decMode.visibility = View.GONE
            }

            DiaryReadingConstants.DECRYPTION -> {
                description.text = getString(R.string.diary_decryption_title)
                guideMessage.text = getString(R.string.diary_decryption_guide)
                decMode.visibility = View.VISIBLE
            }

            DiaryReadingConstants.EDITING -> {
                description.text = getString(R.string.diary_decryption_title)
                guideMessage.text = getString(R.string.diary_decryption_guide_before_editing)
                decMode.visibility = View.GONE
            }

            DiaryReadingConstants.PDF_EXPORT -> {
                description.text = getString(R.string.pdf_export_title)
                guideMessage.text = getString(R.string.pdf_export_pin_guide)
                decMode.visibility = View.GONE
            }
        }
        EasyDiaryUtils.warningString(guideMessage)
    }

    private fun PopupEncryptionBinding.clearPassView() {
        pass1.text = String.EMPTY
        pass2.text = String.EMPTY
        pass3.text = String.EMPTY
        pass4.text = String.EMPTY
        pass5.text = String.EMPTY
        pass6.text = String.EMPTY
    }

    private fun PopupEncryptionBinding.updatePassIndicator(inputPass: String) {
        if (inputPass.isNotEmpty()) pass1.text = "*"
        if (inputPass.length > 1) pass2.text = "*"
        if (inputPass.length > 2) pass3.text = "*"
        if (inputPass.length > 3) pass4.text = "*"
        if (inputPass.length > 4) pass5.text = "*"
        if (inputPass.length > 5) pass6.text = "*"
    }

    private fun handleKeypadClick(
        viewId: Int,
        currentInput: String,
    ): String {
        var input = currentInput
        when (viewId) {
            R.id.button1 -> {
                input += "1"
            }

            R.id.button2 -> {
                input += "2"
            }

            R.id.button3 -> {
                input += "3"
            }

            R.id.button4 -> {
                input += "4"
            }

            R.id.button5 -> {
                input += "5"
            }

            R.id.button6 -> {
                input += "6"
            }

            R.id.button7 -> {
                input += "7"
            }

            R.id.button8 -> {
                input += "8"
            }

            R.id.button9 -> {
                input += "9"
            }

            R.id.button0 -> {
                input += "0"
            }

            R.id.buttonDel -> {
                if (input.isNotEmpty()) {
                    input = input.substring(0, input.length - 1)
                }
            }
        }
        return input
    }

    private fun PopupEncryptionBinding.handlePinSubmission(
        inputPass: String,
        confirmPass: String,
        workMode: String,
        fragment: PlaceholderFragment,
        callback: ((inputPass: String) -> Unit)?,
        popupWindow: PopupWindow,
    ): Pair<String, String> {
        var newConfirmPass = confirmPass
        var newInputPass = inputPass

        when {
            newConfirmPass.length == 6 -> {
                when (newConfirmPass == newInputPass) {
                    true -> {
                        fragment.encryptData(newInputPass)
                        popupWindow.dismiss()
                        clearHoldOrientation()
                    }

                    false -> {
                        guideMessage.text = getString(R.string.diary_pin_number_confirm_error)
                    }
                }
                newInputPass = String.EMPTY
                newConfirmPass = String.EMPTY
            }

            workMode == DiaryReadingConstants.DECRYPTION -> {
                val submittedPass = newInputPass
                newInputPass = String.EMPTY
                lifecycleScope.launch {
                    when (fragment.isValidPassword(submittedPass)) {
                        true -> {
                            if (decMode1.isChecked) {
                                fragment.decryptDataOnce(submittedPass)
                            } else {
                                fragment.decryptData(submittedPass)
                            }
                            popupWindow.dismiss()
                            clearHoldOrientation()
                        }

                        false -> {
                            guideMessage.text = getString(R.string.diary_pin_number_verification_error)
                        }
                    }
                }
            }

            workMode == DiaryReadingConstants.EDITING -> {
                val submittedPass = newInputPass
                newInputPass = String.EMPTY
                lifecycleScope.launch {
                    when (fragment.isValidPassword(submittedPass)) {
                        true -> {
                            callback?.invoke(submittedPass)
                            popupWindow.dismiss()
                            clearHoldOrientation()
                        }

                        false -> {
                            guideMessage.text = getString(R.string.diary_pin_number_verification_error)
                        }
                    }
                }
            }

            workMode == DiaryReadingConstants.PDF_EXPORT -> {
                val submittedPass = newInputPass
                newInputPass = String.EMPTY
                lifecycleScope.launch {
                    when (fragment.isValidPassword(submittedPass)) {
                        true -> {
                            callback?.invoke(submittedPass)
                            popupWindow.dismiss()
                            clearHoldOrientation()
                        }

                        false -> {
                            guideMessage.text = getString(R.string.diary_pin_number_verification_error)
                        }
                    }
                }
            }

            else -> {
                newConfirmPass = newInputPass
                newInputPass = String.EMPTY
                guideMessage.text = getString(R.string.diary_pin_number_confirm_guide)
            }
        }
        return Pair(newConfirmPass, newInputPass)
    }

    private fun PopupEncryptionBinding.setupKeypadListeners(listener: View.OnClickListener) {
        button1.setOnClickListener(listener)
        button2.setOnClickListener(listener)
        button3.setOnClickListener(listener)
        button4.setOnClickListener(listener)
        button5.setOnClickListener(listener)
        button6.setOnClickListener(listener)
        button7.setOnClickListener(listener)
        button8.setOnClickListener(listener)
        button9.setOnClickListener(listener)
        button0.setOnClickListener(listener)
        buttonDel.setOnClickListener(listener)
    }

    private fun handleFindClick(fragment: PlaceholderFragment) {
        fun highLight() {
            when (
                dialogHighlightKeywordBinding.searchKeywordQuery.text
                    .toString()
                    .isNotEmpty()
            ) {
                true -> {
                    fragment.highlightDiary(
                        dialogHighlightKeywordBinding.searchKeywordQuery.text.toString(),
                        true,
                    )
                }

                false -> {
                    fragment.clearHighLight()
                }
            }
        }

        fun updateLabel() {
            dialogHighlightKeywordBinding.indexes.text =
                getString(R.string.search_index_format, currentIndexesSequence, searchIndexes.size)
        }
        dialogSearch?.show() ?: run {
            val builder =
                AlertDialog.Builder(this@DiaryReadingActivity).apply {
                    setPositiveButton(getString(android.R.string.ok)) { _, _ ->
                    }
                }
            dialogSearch = builder.create()
            dialogHighlightKeywordBinding.run {
                next.setOnClickListener {
                    if (currentIndexesSequence < searchIndexes.size) {
                        currentIndexesSequence++
                        fragment.moveScroll(
                            searchKeywordQuery.text.toString(),
                            searchIndexes[currentIndexesSequence - 1],
                        )
                        updateLabel()
                    }
                }
                previous.setOnClickListener {
                    if (currentIndexesSequence > 1) {
                        currentIndexesSequence--
                        fragment.moveScroll(
                            searchKeywordQuery.text.toString(),
                            searchIndexes[currentIndexesSequence - 1],
                        )
                        updateLabel()
                    }
                }
                searchKeywordQuery.addTextChangedListener(
                    object : TextWatcher {
                        override fun beforeTextChanged(
                            charSequence: CharSequence,
                            i: Int,
                            i1: Int,
                            i2: Int,
                        ) {
                        }

                        override fun onTextChanged(
                            charSequence: CharSequence,
                            i: Int,
                            i1: Int,
                            i2: Int,
                        ) {
                            currentIndexesSequence = 0
                            searchIndexes.clear()
                            searchIndexes.addAll(
                                EasyDiaryUtils.searchWordIndexes(
                                    fragment.getContents(),
                                    charSequence.toString(),
                                ),
                            )
                            highLight()
                            if (searchIndexes.isNotEmpty()) currentIndexesSequence = 1
                            updateLabel()
                        }

                        override fun afterTextChanged(editable: Editable) {}
                    },
                )
                root.run {
                    updateTextColors(this)
                    FontUtils.setFontsTypeface(
                        applicationContext,
                        null,
                        this,
                        customLineSpacing,
                    )
                    dialogSearch?.let { dialog ->
                        updateAlertDialogWithIcon(
                            DialogMode.INFO,
                            dialog,
                            null,
                            this,
                            null,
                            200,
                        )
                    }
                }
                updateLabel()
            }
        }
    }

    private fun setupViewPager() {
        binding.diaryViewPager.adapter = sectionsPagerAdapter
        binding.diaryViewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    getFragmentAt(position)
                }
            },
        )
    }

    private fun initModule(textToSpeak: String? = null) {
        textToSpeak?.let {
            pendingSpeechText = it
        }
        if (textToSpeech == null) {
            textToSpeech =
                TextToSpeech(this@DiaryReadingActivity) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        textToSpeech?.run {
                            language = Locale.getDefault()
                            setPitch(1.3f)
                            setSpeechRate(1f)
                        }
                        isTtsInitialized = true
                        pendingSpeechText?.let { text ->
                            textToSpeech(text)
                            pendingSpeechText = null
                        }
                    } else {
                        isTtsInitialized = false
                    }
                }
        } else if (isTtsInitialized) {
            pendingSpeechText?.let { text ->
                textToSpeech(text)
                pendingSpeechText = null
            }
        }
    }

    private fun destroyModule() {
        textToSpeech?.run {
            stop()
            shutdown()
            textToSpeech = null
        }
        isTtsInitialized = false
        pendingSpeechText = null
    }

    private fun textToSpeech(text: String) {
        ttsGreater21(text)
    }

    private fun ttsGreater21(text: String) {
        val utteranceId = this.hashCode().toString() + ""
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun createCustomOptionMenu() {
        val pmrBinding = PopupMenuReadBinding.inflate(layoutInflater)
        val popupMenuAnchor = findViewById<View>(R.id.popupMenu)
        // Bound the menu to the space left on screen so it scrolls in landscape instead of being cut off.
        pmrBinding.menuScroll.maxContentHeight = EasyDiaryUtils.optionMenuMaxHeight(popupMenuAnchor)
        var popupWindow: PopupWindow? = null
        val popupView =
            pmrBinding.root.apply {
                updateAppViews(this)
                updateTextColors(this)
                // The option menu items read the M step of the font size setting (style `text_popup_menu_item`), and
                // the popup is built each time the menu opens, so the current setting is in effect (issue #615).
                initTextSize(this)
                FontUtils.setFontsTypeface(applicationContext, null, this, true)
                val fragment = getFragmentAt() ?: return
                pmrBinding.run {
                    lifecycleScope.launch {
                        when (fragment.isEncryptContents()) {
                            true -> decryptData.visibility = View.VISIBLE
                            false -> encryptData.visibility = View.VISIBLE
                        }
                    }
                    val itemClickListener =
                        View.OnClickListener { view ->
                            when (view.id) {
                                R.id.delete -> {
                                    val positiveListener =
                                        DialogInterface.OnClickListener { _, _ ->
                                            lifecycleScope.launch {
                                                diaryRepository.deleteDiaryById(fragment.getSequence())
                                                // The row of the deleted entry stays on the home screen until the
                                                // widget is asked to draw itself again (issue #440).
                                                DiaryMainWidget.requestUpdate(this@DiaryReadingActivity)
                                                makeToast(getString(R.string.delete_complete))
                                                TransitionHelper.finishActivityWithTransition(this@DiaryReadingActivity)
                                            }
                                        }
                                    showAlertDialog(
                                        getString(R.string.delete_confirm),
                                        positiveListener,
                                        { _, _ -> },
                                        DialogMode.WARNING,
                                        true,
                                        getString(R.string.delete),
                                        getString(R.string.delete),
                                    )
                                }

                                R.id.postcard -> {
                                    val postCardIntent =
                                        Intent(
                                            this@DiaryReadingActivity,
                                            PostcardActivity::class.java,
                                        )
                                    postCardIntent.putExtra(DIARY_SEQUENCE, fragment.getSequence())
                                    TransitionHelper.startActivityWithTransition(
                                        this@DiaryReadingActivity,
                                        postCardIntent,
                                    )
                                }

                                R.id.pdfExport -> {
                                    handlePdfExportSelected(fragment)
                                }

                                R.id.copyLink -> {
                                    copyDiaryLink(fragment.getSequence())
                                }

                                R.id.encryptData -> {
                                    showEncryptPagePopup(fragment, DiaryReadingConstants.ENCRYPTION)
                                }

                                R.id.decryptData -> {
                                    showEncryptPagePopup(fragment, DiaryReadingConstants.DECRYPTION)
                                }

                                R.id.push -> {
                                    lifecycleScope.launch {
                                        diaryViewModel.findDiaryById(fragment.getSequence())?.let {
                                            // An encrypted entry is pushed as the notice, never as its ciphertext (#430).
                                            pushMarkDown(it.previewTitle(), it.previewContents(this@DiaryReadingActivity))
                                        }
                                    }
                                }

                                R.id.linkEntry -> {
                                    Intent(
                                        this@DiaryReadingActivity,
                                        TreeTimelineActivity::class.java,
                                    ).apply {
                                        putExtra(IS_TREE_TIMELINE_LAUNCH_MODE_DEFAULT, false)
                                        selectValueLauncher.launch(this)
                                    }
                                }

                                R.id.tagSetting -> {
                                    openTagPicker(fragment)
                                }

                                R.id.find -> {
                                    handleFindClick(fragment)
                                }
                            }
                            popupWindow?.dismiss()
                        }

                    postcard.setOnClickListener(itemClickListener)
                    pdfExport.setOnClickListener(itemClickListener)
                    copyLink.setOnClickListener(itemClickListener)
                    encryptData.setOnClickListener(itemClickListener)
                    decryptData.setOnClickListener(itemClickListener)
                    delete.setOnClickListener(itemClickListener)
                    linkEntry.setOnClickListener(itemClickListener)
                    tagSetting.setOnClickListener(itemClickListener)

                    updateDrawableColorInnerCardView(imgPostcard)
                    updateDrawableColorInnerCardView(imgPdfExport)
                    updateDrawableColorInnerCardView(imgCopyLink)
                    updateDrawableColorInnerCardView(imgEncryptData)
                    updateDrawableColorInnerCardView(imgDecryptData)
                    updateDrawableColorInnerCardView(imgDelete)
                    updateDrawableColorInnerCardView(imgLinkEntry)
                    updateDrawableColorInnerCardView(imgTagSetting)

                    if (isLabFlavor()) {
                        push.visibility = View.VISIBLE
                        push.setOnClickListener(itemClickListener)
                        updateDrawableColorInnerCardView(imgPush)

                        find.visibility = View.VISIBLE
                        find.setOnClickListener(itemClickListener)
                        updateDrawableColorInnerCardView(imgFind)
                    }
                }
            }
        popupWindow = EasyDiaryUtils.openCustomOptionMenu(popupView, popupMenuAnchor)
    }

    /**
     * Opens the tag picker on the tags of [fragment]'s entry, offering every stored tag with them.
     *
     * The picker touches no database, so the answer is written here by [requestTagPicker] when the reader
     * confirms it, the way the 'Link entry' picker writes its answer on the spot (issue #270).
     */
    private fun openTagPicker(fragment: PlaceholderFragment) {
        lifecycleScope.launch {
            val sequence = fragment.getSequence()
            val storedNames = diaryViewModel.findAllTags().map { it.name }
            val entryNames = diaryViewModel.findDiaryById(sequence)?.tags?.map { it.name }.orEmpty()
            val intent =
                Intent(this@DiaryReadingActivity, TagPickerActivity::class.java).apply {
                    putStringArrayListExtra(TagPickerConstants.TAG_NAMES, ArrayList(storedNames))
                    putStringArrayListExtra(TagPickerConstants.SELECTED_TAG_NAMES, ArrayList(entryNames))
                }
            pendingTagSequence = sequence
            requestTagPicker.launch(intent)
        }
    }

    private fun handlePdfExportSelected(fragment: PlaceholderFragment) {
        lifecycleScope.launch {
            val diary = diaryViewModel.findDiaryById(fragment.getSequence()) ?: return@launch
            val snapshot = diary.toPdfSnapshot(this@DiaryReadingActivity)
            showPdfExportOptionsDialog(listOf(snapshot), encryptedEntriesWithoutContent = 0) { includePhotos ->
                when (diary.isEncrypt) {
                    true -> {
                        showEncryptPagePopup(fragment, DiaryReadingConstants.PDF_EXPORT) { inputPass ->
                            preparePdfExport(listOf(snapshot), includePhotos, inputPass)
                        }
                    }

                    false -> {
                        preparePdfExport(listOf(snapshot), includePhotos, null)
                    }
                }
            }
        }
    }

    private fun preparePdfExport(
        snapshots: List<DiaryPdfSnapshot>,
        includePhotos: Boolean,
        decryptKey: String?,
    ) {
        pendingPdfSnapshots = snapshots
        pendingPdfIncludePhotos = includePhotos
        pendingPdfDecryptKey = decryptKey
        val fileName =
            PdfExportUtils.buildSingleExportFileName(
                snapshots.first().diaryId,
                System.currentTimeMillis(),
            )
        startPdfSaveLocation(fileName, requestWritePdfLauncher)
    }

    private fun exportPdfTo(uri: Uri) {
        val snapshots = pendingPdfSnapshots
        if (snapshots.isEmpty()) return
        val includePhotos = pendingPdfIncludePhotos
        val decryptKey = pendingPdfDecryptKey
        pendingPdfSnapshots = emptyList()
        pendingPdfDecryptKey = null

        diaryViewModel.loadingMessage = getString(R.string.pdf_export_in_progress)
        diaryViewModel.isLoading = true
        lifecycleScope.launch {
            val pageCount =
                try {
                    withContext(Dispatchers.IO) {
                        contentResolver.openOutputStream(uri)?.use { outputStream ->
                            DiaryPdfExporter.export(
                                this@DiaryReadingActivity,
                                snapshots,
                                includePhotos,
                                decryptKey,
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
                null -> showAlertDialog(getString(R.string.pdf_export_failed))
                else -> showPdfExportResultDialog(uri, pageCount)
            }
        }
    }

    /**
     * A placeholder fragment containing a simple view.
     */
    @AndroidEntryPoint
    class PlaceholderFragment : androidx.fragment.app.Fragment() {
        private lateinit var rootView: ViewGroup
        private lateinit var binding: FragmentDiaryReadBinding
        private val viewModel: DiaryReadViewModel by viewModels()
        private var primaryColor = 0
        private var storedContents: String? = null

        /** The tags of the entry shown, drawn as chips below the contents (issue #270). */
        private var tagsState by mutableStateOf<List<TagDomain>>(emptyList())

        /** The font the tag chips draw with, refreshed on resume so a font changed in Settings reaches them at once. */
        private val tagChipFontState = TagChipFontState()

        private var linkedDiaryViewModel: LinkedDiaryViewModel = LinkedDiaryViewModel()
        private val diaryViewModel: DiaryViewModel by viewModels()

        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?,
        ): View {
            binding = FragmentDiaryReadBinding.inflate(inflater, container, false)
            // The contents-counting card used to be toggled by a data-binding expression on the
            // view model; only view binding is generated now, so it is set here (2.4 of #359).
            binding.cardContentsCounting.visibility =
                if (viewModel.isShowContentsCounting.value) View.VISIBLE else View.GONE
            rootView = binding.mainHolder
            return rootView
        }

        override fun onResume() {
            super.onResume()
            tagChipFontState.update(requireContext())
        }

        override fun onViewCreated(
            view: View,
            savedInstanceState: Bundle?,
        ) {
            super.onViewCreated(view, savedInstanceState)
            rootView.let {
                context?.run {
                    updateTextColors(it, 0, 0)
                    updateAppViews(it)
                    updateCardViewPolicy(it)
                }
            }
            // The diary page is the card that carries the diary background color, so the horizontal insets go on the
            // card itself (its content padding, as CardView ignores setPadding): the color then stays full-bleed behind
            // the display cutout and the side navigation bar in landscape while the diary text moves inward.
            // The bottom navigation padding goes on the scroll view instead (with clipToPadding="false"): the card
            // keeps its color full-bleed behind the translucent navigation bar, and the diary contents scroll under
            // the bar and stop above it at the end, the way DiaryMainActivity's list does, instead of being clipped
            // above a solid-looking strip. main_holder stays edge to edge so the card reaches the bottom of the window.
            binding.diaryCard.applyHorizontalSystemBarInsets()
            binding.scrollDiaryContents.applyBottomNavigationPadding()

            initBottomContainer()
            setFontsTypeface()
            setFontsSize()
            initContents()

            binding.composeView.setContent {
                AppTheme {
                    val chipFontFamily = tagChipFontState.fontFamily
                    val chipFontSize = tagChipFontState.fontSize
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                    ) {
                        if (tagsState.isNotEmpty()) {
                            // The tags wrap onto as many lines as they need instead of scrolling
                            // sideways, the way the main list card lays its tags out (issue #270).
                            FlowRow(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tagsState.forEach { tag ->
                                    TagChip(
                                        name = tag.name,
                                        onClick = { filterMainByTag(tag.tagId) },
                                        fontFamily = chipFontFamily,
                                        fontSize = chipFontSize,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        val parentDiaries by linkedDiaryViewModel.parentDiaries.collectAsState()
                        if (parentDiaries.isNotEmpty()) {
                            CategoryTitleCard(
                                title = getString(R.string.link_entry_category_parent),
                                marginTop = 0,
                            )
                            for (parentDiary in parentDiaries) {
                                LegacyDiarySubItemCard(
                                    diary = parentDiary,
                                    itemClickCallback = {
                                        val intent =
                                            Intent(
                                                requireContext(),
                                                DiaryReadingActivity::class.java,
                                            ).apply {
                                                putExtra(DIARY_SEQUENCE, parentDiary.diaryId)
                                            }
                                        TransitionHelper.startActivityWithTransition(
                                            requireActivity(),
                                            intent,
                                        )
                                    },
                                    itemLongClickCallback = {
                                        requireActivity().showAlertDialog(
                                            "Are you sure you want to unlink this diary?",
                                            { _, _ ->
                                                lifecycleScope.launch {
                                                    diaryViewModel
                                                        .findDiaryById(parentDiary.diaryId)
                                                        ?.run {
                                                            linkedDiaries
                                                                .filter { it != getSequence() }
                                                                .let { newLinkedDiaries ->
                                                                    lifecycleScope.launch {
                                                                        linkedDiaries.clear()
                                                                        linkedDiaries.addAll(
                                                                            newLinkedDiaries,
                                                                        )
                                                                        requireContext().diaryRepository.updateDiaryWithPhotos(this@run)
                                                                        initContents()
                                                                    }
                                                                }
                                                        }
                                                }
                                            },
                                            { _, _ -> },
                                            DialogMode.INFO,
                                        )
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        val childDiaries by linkedDiaryViewModel.childDiaries.collectAsState()
                        if (childDiaries.isNotEmpty()) {
                            CategoryTitleCard(
                                title = getString(R.string.link_entry_category_child),
                                marginTop = 0,
                            )
                            for (childDiary in childDiaries) {
                                LegacyDiarySubItemCard(
                                    diary = childDiary,
                                    itemClickCallback = {
                                        val intent =
                                            Intent(
                                                requireContext(),
                                                DiaryReadingActivity::class.java,
                                            ).apply {
                                                putExtra(DIARY_SEQUENCE, childDiary.diaryId)
                                            }
                                        TransitionHelper.startActivityWithTransition(
                                            requireActivity(),
                                            intent,
                                        )
                                    },
                                    itemLongClickCallback = {
                                        requireActivity().showAlertDialog(
                                            "Are you sure you want to unlink this diary?",
                                            { _, _ ->
                                                lifecycleScope.launch {
                                                    diaryViewModel
                                                        .findDiaryById(getSequence())
                                                        ?.run {
                                                            linkedDiaries
                                                                .filter { it != childDiary.diaryId }
                                                                .let { newLinkedDiaries ->
                                                                    linkedDiaries.clear()
                                                                    linkedDiaries.addAll(
                                                                        newLinkedDiaries,
                                                                    )
                                                                    requireContext().diaryRepository.updateDiaryWithPhotos(
                                                                        this@run,
                                                                    )
                                                                    initContents()
                                                                }
                                                        }
                                                }
                                            },
                                            { _, _ -> },
                                            DialogMode.INFO,
                                        )
                                    },
                                )
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }

        fun getSequence() = arguments?.getLong(DIARY_SEQUENCE) ?: -1L

        /**
         * Tapping a `#tag` chip asks the main screen for the entries of that tag. The main screen is the
         * activity below this one, so CLEAR_TOP|SINGLE_TOP reuses it and hands it the tag (issue #270).
         */
        private fun filterMainByTag(tagId: Long) {
            val intent =
                requireContext().mainActivityIntent().apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(TagPickerConstants.SELECTED_TAG_IDS, longArrayOf(tagId))
                }
            startActivity(intent)
        }

        fun getDiaryContents(): String = binding.diaryContents.text.toString()

        suspend fun isEncryptContents() = diaryViewModel.findDiaryById(getSequence())?.isEncrypt ?: false

        /**
         * Whether [inputPass] opens this entry. The PIN is proven by decrypting the entry, so a new entry keeps
         * no `SHA-256` of it; only an entry saved before #359 4.1 still compares against the hash it carries.
         *
         * Decrypting derives a PBKDF2 key per stored value (100,000 iterations), so the check runs on
         * [Dispatchers.Default] rather than on the caller's main thread.
         */
        suspend fun isValidPassword(inputPass: String): Boolean {
            val diary = diaryViewModel.findDiaryById(getSequence()) ?: return false
            return withContext(Dispatchers.Default) {
                JasyptUtils.isValidPassword(
                    title = diary.title,
                    contents = diary.contents,
                    legacyKeyHash = diary.encryptKeyHash,
                    keyString = inputPass,
                )
            }
        }

        fun highlightDiary(
            query: String,
            moveScroll: Boolean = false,
        ) {
            context?.config?.run {
                if (diarySearchQueryCaseSensitive) {
                    EasyDiaryUtils.highlightString(binding.diaryTitle, query)
                    EasyDiaryUtils.highlightString(binding.diaryContents, query)
                } else {
                    EasyDiaryUtils.highlightStringIgnoreCase(binding.diaryTitle, query)
                    EasyDiaryUtils.highlightStringIgnoreCase(binding.diaryContents, query)
                }
            }

            if (moveScroll) {
                moveScroll(query)
            }
        }

        fun moveScroll(
            query: String,
            startIndex: Int = 0,
        ) {
            val index =
                binding.diaryContents.text
                    .toString()
                    .indexOf(query, startIndex, true)
            if (index > 0) {
                val layout = binding.diaryContents.layout
                binding.scrollDiaryContents.scrollTo(
                    0,
                    layout.getLineTop(layout.getLineForOffset(index)),
                )
            }
        }

        fun getContents() = binding.diaryContents.text.toString()

        fun clearHighLight() {
            binding.diaryTitle.run {
                this.text = SpannableString(this.text).apply { EasyDiaryUtils.removeSpans(this) }
            }
            binding.diaryContents.run {
                this.text = SpannableString(this.text).apply { EasyDiaryUtils.removeSpans(this) }
            }
        }

        fun initContents() {
            lifecycleScope.launch {
                val diaryDto = diaryViewModel.findDiaryById(getSequence()) ?: return@launch
                tagsState = diaryDto.tags
                // The same rule the main screen card follows: a future entry, or the elapsed-days
                // setting turned on, shows the D-Day badge at the top-left.
                val showDDayBadge =
                    diaryDto.shouldShowDDayBadge(enableElapsedDays = context?.config?.enableElapsedDays == true)
                binding.run {
                    cardFutureDiaryBadge.visibility = if (showDDayBadge) View.VISIBLE else View.GONE
                    if (showDDayBadge) {
                        textDDayCount.text = DateUtils.getOnlyDayRemaining(diaryDto.dateAnchorTimeMillis())
                    }

                    diaryTitle.visibility =
                        if (diaryDto.previewTitle().isEmpty()) View.GONE else View.VISIBLE
                    diaryTitle.text = diaryDto.previewTitle()

                    EasyDiaryUtils.boldString(requireContext(), diaryTitle)
                    if (storedContents != diaryDto.contents) {
                        requireActivity().applyMarkDownPolicy(
                            diaryContents,
                            diaryDto.previewContents(requireContext()),
                            applyTextLinks =
                                ClickableLinkUtils.shouldApplyTextLinks(
                                    isEncrypt = diaryDto.isEncrypt,
                                    isRecyclerItem = false,
                                ),
                        )
                        storedContents = diaryDto.contents
                        Handler(Looper.getMainLooper()).post { scrollDiaryContents.scrollY = 0 }
                    }
                    date.text =
                        when (diaryDto.isAllDay) {
                            true -> {
                                DateUtils.getDateStringFromTimeMillis(diaryDto.dateAnchorTimeMillis())
                            }

                            false -> {
                                DateUtils.getDateTimeStringForceFormatting(
                                    diaryDto.currentTimeMillis,
                                    requireContext(),
                                )
                            }
                        }
                    initBottomContainer()

                    arguments?.getString(SELECTED_SEARCH_QUERY)?.let { query ->
                        if (query.isNotEmpty()) {
                            highlightDiary(query)
                        }
                    }

                    val weatherFlag = diaryDto.symbolSequence
                    FlavorUtils.initWeatherView(requireContext(), weather, weatherFlag)

                    val photoCount = diaryDto.photoUris.size
                    binding.run {
                        if (photoCount > 0) {
                            photoContainerFlexBox.visibility = View.VISIBLE
                            if (photoContainerFlexBox.isNotEmpty()) photoContainerFlexBox.removeAllViews()

                            context?.let { _ ->
                                diaryDto
                                    .photoUrisWithEncryptionPolicy()
                                    ?.forEachIndexed { index, item ->
                                        photoContainerFlexBox.addView(
                                            createAttachedPhotoViewForFlexBox(
                                                requireActivity(),
                                                item,
                                                photoCount,
                                            ).apply {
                                                setOnClickListener(
                                                    PhotoClickListener(
                                                        getSequence(),
                                                        index,
                                                    ),
                                                )
                                            },
                                        )
                                    }
                            }
                        } else {
                            photoContainerFlexBox.visibility = View.GONE
                        }
                    }

                    context?.run {
                        // The location card shows the address the entry carries and nothing else. With the
                        // 'Location info' setting on and no location stored, the card used to stay visible over
                        // the layout's placeholder text ('There is no location information. Click to update
                        // location information.'), which describes an action this screen does not offer.
                        val address = diaryDto.location?.address?.takeIf { it.isNotBlank() }
                        val hasAddress = config.enableLocationInfo && address != null
                        locationContainer.visibility = if (hasAddress) View.VISIBLE else View.GONE
                        if (address != null) locationLabel.text = address
                        layoutInfoLabel.visibility =
                            if (hasAddress || config.enableCountCharacters) View.VISIBLE else View.GONE

                        if (config.enableCountCharacters) {
                            contentsLength.run {
                                text =
                                    getString(
                                        R.string.diary_contents_length,
                                        diaryDto.contents.length,
                                    )
                            }
                        }
                    }
                }

                val linkedDiaries = mutableListOf<DiaryDomain>()
                if (diaryDto.linkedDiaries.isNotEmpty()) {
                    for (linkedDiarySequence in diaryDto.linkedDiaries) {
                        diaryViewModel.findDiaryById(linkedDiarySequence)?.let {
                            linkedDiaries.add(it)
                        }
                    }
                }
                linkedDiaryViewModel.updateChildDiaries(linkedDiaries.sortedBy { it.currentTimeMillis })
                linkedDiaryViewModel.updateParentDiaries(
                    diaryViewModel.findParentDiariesOf(
                        diaryDto.diaryId,
                    ),
                )
            }
        }

        private fun initBottomContainer() {
            context?.let {
                primaryColor = it.config.primaryColor
            }
        }

        private fun setFontsTypeface() {
            activity?.let {
                FontUtils.setFontsTypeface(it, "", rootView)
            }
        }

        private fun setFontsSize() {
            requireContext().initTextSize(rootView)
            tagChipFontState.update(requireContext())
        }

        fun encryptData(inputPass: String) {
            lifecycleScope.launch {
                var diary = diaryViewModel.findDiaryById(getSequence())
                diary?.let {
                    diary =
                        diary.copy(
                            isEncrypt = true,
                            title = JasyptUtils.encrypt(it.title, inputPass),
                            contents = JasyptUtils.encrypt(it.contents, inputPass),
                            // No SHA-256 of the PIN is stored: the PIN is proven by decrypting the entry (#359 4.1)
                            encryptKeyHash = null,
                        )
                    requireContext().diaryRepository.updateDiaryWithPhotos(diary)
                    // The row turns into the encrypted notice only when it is drawn again (issue #440).
                    DiaryMainWidget.requestUpdate(requireContext())
                    initContents()
                }
            }
        }

        suspend fun decryptDataOnce(inputPass: String) {
            diaryViewModel.findDiaryById(getSequence())?.let { diaryDto ->
                binding.run {
                    diaryTitle.text = JasyptUtils.decrypt(diaryDto.title, inputPass)
                    requireActivity().applyMarkDownPolicy(
                        diaryContents,
                        JasyptUtils.decrypt(diaryDto.contents, inputPass),
                        // The body is readable while the entered passphrase is in use, so link it
                        applyTextLinks = true,
                    )
                }
            }
        }

        suspend fun decryptData(inputPass: String): Boolean {
            val diary = diaryViewModel.findDiaryById(getSequence()) ?: return false
            if (!isValidPassword(inputPass)) return false

            val decrypted =
                diary.copy(
                    isEncrypt = false,
                    title = JasyptUtils.decrypt(diary.title, inputPass),
                    contents = JasyptUtils.decrypt(diary.contents, inputPass),
                    // A plain entry has no PIN left to verify, so the weak hash an older version stored is dropped
                    encryptKeyHash = null,
                )
            requireContext().diaryRepository.updateDiaryWithPhotos(decrypted)
            // The notice goes back to the title and body of the entry only when the row is drawn again (issue #440).
            DiaryMainWidget.requestUpdate(requireContext())
            initContents()
            return true
        }

        fun getContentsPositionY(): Int = binding.scrollDiaryContents.scrollY

        /** Vertical distance from the top of the body text to the top of the reading viewport (negative over the header). */
        fun getContentsBodyOffset(): Int = binding.scrollDiaryContents.scrollY - binding.diaryContents.topInScrollContent()

        companion object {
            fun newInstance(
                sequence: Long,
                query: String?,
            ): PlaceholderFragment {
                val fragment = PlaceholderFragment()
                val args = Bundle()
                args.putLong(DIARY_SEQUENCE, sequence)
                args.putString(SELECTED_SEARCH_QUERY, query)
                fragment.arguments = args
                return fragment
            }
        }

        inner class PhotoClickListener(
            private var diarySequence: Long,
            var index: Int,
        ) : View.OnClickListener {
            override fun onClick(v: View) {
                val photoViewPager = Intent(context, PhotoViewPagerActivity::class.java)
                photoViewPager.putExtra(DIARY_SEQUENCE, diarySequence)
                photoViewPager.putExtra(DIARY_ATTACH_PHOTO_INDEX, index)
                TransitionHelper.startActivityWithTransition(
                    activity,
                    photoViewPager,
                )
            }
        }
    }

    class SectionsPagerAdapter(
        fragmentActivity: androidx.fragment.app.FragmentActivity,
        private val diaryList: List<DiaryDomain>,
        private val query: String?,
    ) : FragmentStateAdapter(fragmentActivity) {
        override fun getItemCount(): Int = diaryList.size

        override fun createFragment(position: Int): androidx.fragment.app.Fragment = PlaceholderFragment.newInstance(diaryList[position].diaryId, query)

        override fun getItemId(position: Int): Long = diaryList[position].diaryId

        override fun containsItem(itemId: Long): Boolean = diaryList.any { it.diaryId == itemId }

        fun sequenceToPageIndex(sequence: Long): Int = EasyDiaryUtils.sequenceToPageIndex(diaryList, sequence)
    }
}
