package me.blog.korn123.easydiary.activities

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.text.Editable
import android.text.TextWatcher
import android.text.format.DateFormat
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ActivityBaseDiaryEditingBinding
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.extensions.EditorDiaryText
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyBottomImePadding
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyTextCursorColor
import me.blog.korn123.easydiary.extensions.changeDrawableIconColor
import me.blog.korn123.easydiary.extensions.checkPermission
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.createTemporaryPhotoFile
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.diaryRepository
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.editorText
import me.blog.korn123.easydiary.extensions.fullAddress
import me.blog.korn123.easydiary.extensions.getFromLocation
import me.blog.korn123.easydiary.extensions.getLastKnownLocation
import me.blog.korn123.easydiary.extensions.getUriForFile
import me.blog.korn123.easydiary.extensions.isAccessFromOutside
import me.blog.korn123.easydiary.extensions.isLandScape
import me.blog.korn123.easydiary.extensions.isRTLLayout
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.pauseLock
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.startMainActivityWithClearTask
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.topInScrollContent
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_MONDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SATURDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SUNDAY
import me.blog.korn123.easydiary.helper.CAPTURE_CAMERA_FILE_NAME
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_INDEX
import me.blog.korn123.easydiary.helper.DIARY_CONTENTS_BODY_OFFSET
import me.blog.korn123.easydiary.helper.DIARY_CONTENTS_SCROLL_Y
import me.blog.korn123.easydiary.helper.DIARY_ENCRYPT_PASSWORD
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import me.blog.korn123.easydiary.helper.FILE_URI_PREFIX
import me.blog.korn123.easydiary.helper.KeyboardIncognitoHelper
import me.blog.korn123.easydiary.helper.LIST_URI_STRING
import me.blog.korn123.easydiary.helper.PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL
import me.blog.korn123.easydiary.helper.SELECTED_DAY
import me.blog.korn123.easydiary.helper.SELECTED_HOUR
import me.blog.korn123.easydiary.helper.SELECTED_MINUTE
import me.blog.korn123.easydiary.helper.SELECTED_MONTH
import me.blog.korn123.easydiary.helper.SELECTED_SECOND
import me.blog.korn123.easydiary.helper.SELECTED_YEAR
import me.blog.korn123.easydiary.helper.SYMBOL_SEQUENCE
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.helper.THUMBNAIL_BACKGROUND_ALPHA
import me.blog.korn123.easydiary.presentation.photoviewer.PhotoViewPagerActivity
import me.blog.korn123.easydiary.presentation.photoviewer.PhotoViewerExtras
import me.blog.korn123.easydiary.presentation.sketchpad.SketchpadActivity
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.DiaryAutoSavePolicy
import me.blog.korn123.easydiary.utils.DiaryDraftSnapshot
import me.blog.korn123.easydiary.utils.DiaryDraftTracker
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils.createBackgroundGradientDrawable
import java.io.File
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.domain.model.Location as LocationDomain
import me.blog.korn123.easydiary.domain.model.PhotoUri as PhotoUriDomain

abstract class BaseDiaryEditingActivity : EasyDiaryActivity() {
    /***************************************************************************************************
     *   Global properties
     ***************************************************************************************************/
    private lateinit var recognizerIntent: Intent
    private lateinit var datePickerDialog: DatePickerDialog
    private lateinit var timePickerDialog: TimePickerDialog
    private lateinit var secondsPickerDialog: AlertDialog
    private val calendarInstance = Calendar.getInstance(Locale.getDefault())
    private val removeIndexes: MutableSet<Int> = LinkedHashSet()
    private val locationManager by lazy { getSystemService(LOCATION_SERVICE) as LocationManager }
    private val networkLocationListener =
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (config.enableDebugOptionToastLocation) makeToast("Network location has been updated")
                locationManager.removeUpdates(this)
            }
        }
    private val gpsLocationListener =
        object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (config.enableDebugOptionToastLocation) makeToast("GPS location has been updated")
                locationManager.removeUpdates(this)
            }
        }
    private val requestSpeechInput =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { activityResult ->
            pauseLock()
            if (activityResult.resultCode == RESULT_OK && activityResult.data != null) {
                binding.partialEditContents.run {
                    activityResult.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.let { results ->
                            if (currentCursor == DiaryEditingConstants.FOCUS_TITLE) {
                                val title = diaryTitle.text.toString()
                                val sb = StringBuilder(title)
                                sb.insert(diaryTitle.selectionStart, results[0])
                                val cursorPosition = diaryTitle.selectionStart + results[0].length
                                diaryTitle.setText(sb.toString())
                                diaryTitle.setSelection(cursorPosition)
                            } else {
                                val contents = diaryContents.text.toString()
                                val sb = StringBuilder(contents)
                                sb.insert(diaryContents.selectionStart, results[0])
                                val cursorPosition = diaryContents.selectionStart + results[0].length
                                diaryContents.setText(sb.toString())
                                diaryContents.setSelection(cursorPosition)
                            }
                        } ?: run {
                        showAlertDialog(getString(R.string.recognizer_intent_not_found_message))
                    }
                }
            }
        }
    private val pickSingleMedia =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            pauseLock()
            if (uri != null) {
                attachPhotos(arrayListOf(uri.toString()), isUriString = true)
            }
        }
    private val pickMultipleMedia =
        registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
            pauseLock()
            if (uris.isNotEmpty()) {
                attachPhotos(ArrayList(uris.map { uri -> uri.toString() }), isUriString = true)
            } else {
                showAlertDialog("No selected photos.")
            }
        }

    val requestCaptureCamera =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            pauseLock()
            if (result.resultCode == RESULT_OK) {
                attachPhotos(
                    arrayListOf(EasyDiaryUtils.getApplicationDataDirectory(this) + DIARY_PHOTO_DIRECTORY + CAPTURE_CAMERA_FILE_NAME),
                    false,
                )
            }
        }

    /**
     * Takes the sketch the built-in sketchpad (issue #260) exported as a PNG content URI and feeds it into the
     * same attachment pipeline as a picked photo, so the sketch is stored with the entry and travels with
     * the diary view, the backups and the PDF export.
     */
    private val requestSketchpad =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            pauseLock()
            if (result.resultCode == RESULT_OK) {
                result.data?.data?.toString()?.let { uriString ->
                    attachPhotos(arrayListOf(uriString), isUriString = true)
                }
            }
        }

    /**
     * Receives the photos the user cropped in the full-size viewer ([openPhotoDetailView]) and puts their new paths
     * into the entry being edited.
     */
    private val photoViewerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            pauseLock()
            if (result.resultCode == RESULT_OK) {
                applyPhotoCropResult(result.data)
            }
        }

    protected lateinit var binding: ActivityBaseDiaryEditingBinding
    protected val photoUris: ArrayList<PhotoUriDomain> = ArrayList()

    protected var currentTimeMillis: Long = 0
    protected var year = calendarInstance[Calendar.YEAR]
    protected var location: LocationDomain? = null
    protected var isDiarySaved = false

    /**
     * True when the diary last loaded into the editor was ciphertext this editor could not open (no PIN, or a
     * PIN that does not decrypt it). The fields then hold none of that entry, so the editor refuses to save
     * instead of writing an empty or plaintext entry over its encrypted content.
     */
    protected var isEditorContentLocked = false
        private set

    private var locationLookupJob: Job? = null
    private var entryScrollLayoutListener: ViewTreeObserver.OnGlobalLayoutListener? = null
    private var entryScrollTimeout: Runnable? = null

    /***************************************************************************************************
     *   Draft autosave (issue #261)
     ***************************************************************************************************/
    private val draftTracker = DiaryDraftTracker()
    private var draftOriginSequence: Long = DiaryEditingConstants.DIARY_SEQUENCE_TEMPORARY
    private var isDraftAutoSaveStarted = false
    private var isDraftFinalized = false
    private var draftGeneration = 0
    private var draftDebounceJob: Job? = null
    private var draftPeriodicJob: Job? = null

    /**
     * Serialises every write and delete of the draft of this editor. A delete queued while an insert is
     * still in flight waits for that insert and then removes what it wrote, so a draft cannot come back
     * after the entry was saved or the draft was discarded.
     */
    private val draftWriteMutex = Mutex()

    protected var linkedDiaries: List<Long> = arrayListOf()

    /**
     * month is not Calendar.MONTH
     * month range is 1 ~ 12
     */
    var month = calendarInstance[Calendar.MONTH] + 1
    var dayOfMonth = calendarInstance[Calendar.DAY_OF_MONTH]
    var hourOfDay = calendarInstance[Calendar.HOUR_OF_DAY]
    var minute = calendarInstance[Calendar.MINUTE]
    var second = calendarInstance[Calendar.SECOND]
    var selectedItemPosition = 0
    var currentCursor = 0

    private var startDateListener: DatePickerDialog.OnDateSetListener =
        DatePickerDialog.OnDateSetListener { _, selectedYear, selectedMonth, selectedDayOfMonth ->
            year = selectedYear
            month = selectedMonth + 1
            dayOfMonth = selectedDayOfMonth
            setDateTime()
        }

    private var timeSetListener: TimePickerDialog.OnTimeSetListener =
        TimePickerDialog.OnTimeSetListener { _, selectedHourOfDay, selectedMinute ->
            hourOfDay = selectedHourOfDay
            minute = selectedMinute
            setDateTime()
        }

    val clickListener =
        View.OnClickListener { view ->
            hideSoftInputFromWindow()

            when (view.id) {
                R.id.photoView -> {
                    callImagePicker()
                }

                R.id.captureCamera -> {
                    val captureFile = createTemporaryPhotoFile()
                    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    intent.putExtra(MediaStore.EXTRA_OUTPUT, getUriForFile(captureFile))
                    requestCaptureCamera.launch(intent)
                }

                R.id.sketchpad -> {
                    requestSketchpad.launch(Intent(this, SketchpadActivity::class.java))
                }

                R.id.locationContainer -> {
                    requestLocationInfo()
                }
            }
        }

    val touchListener =
        View.OnTouchListener { view, motionEvent ->
            when (motionEvent.action) {
                MotionEvent.ACTION_UP -> view.performClick()
            }

            currentCursor = if (view.id == R.id.diaryTitle) DiaryEditingConstants.FOCUS_TITLE else DiaryEditingConstants.FOCUS_CONTENTS
            false
        }

    /***************************************************************************************************
     *   Override functions
     ***************************************************************************************************/
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseDiaryEditingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.appBarLayout.applyAppBarSystemBarInsets()
        // In landscape the editor lays its colored blocks out side by side: the toolbar strip at the left edge and the
        // editor card at the right edge, with the photo strip between them. The two edge blocks take the horizontal
        // inset themselves (padding on the toolbar strip's primary background and the card's content padding), so
        // their backgrounds stay full-bleed behind the cutout/side navigation bar while their content stays inward.
        // Each edge block takes only the side of the screen edge it touches: the blocks are siblings, so giving both
        // the left and the right inset would add the cutout or the side navigation bar to the seam between them too.
        // In portrait the blocks are stacked and span the full width, so both take both sides. In RTL the row mirrors,
        // which puts the toolbar strip at the physical right edge.
        // The photo strip sits between them and needs no inset of its own.
        if (isLandScape()) {
            val rtlInLandscape = isRTLLayout
            binding.partialEditContents.partialBottomToolbar.root.applyHorizontalSystemBarInsets(
                applyLeft = !rtlInLandscape,
                applyRight = rtlInLandscape,
            )
            binding.partialEditContents.editCard.applyHorizontalSystemBarInsets(
                applyLeft = rtlInLandscape,
                applyRight = !rtlInLandscape,
            )
        } else {
            binding.partialEditContents.partialBottomToolbar.root.applyHorizontalSystemBarInsets()
            binding.partialEditContents.editCard.applyHorizontalSystemBarInsets()
        }
        changeDrawableIconColor(Color.WHITE, R.drawable.ic_calendar_4_w)

        if (config.enableLocationInfo &&
            checkPermission(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        ) {
            locationManager.run {
                if (isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0F, gpsLocationListener)
                }
                if (isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0F, networkLocationListener)
                }
            }
        }

        if (isLandScape()) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            // In landscape the transparent editor root runs to the bottom edge and each colored block takes the
            // navigation bar inset as bottom padding, so its background stays full-bleed behind the gesture
            // navigation bar. Giving the bottom margin to the root lifted the brown toolbar
            // strip and the cream editing card too, leaving the white window background showing as a strip under
            // the bar. The toolbar strip's brown background continues behind the bar and its bottom photo button
            // stays above it; the editing body scrolls beneath the bar (contentsContainer has
            // clipToPadding="false") and stops above it at the end, over the cream card that reaches the bottom
            // edge. The photo strip between them has no background of its own, so the padding only keeps its
            // buttons above the bar.
            binding.partialEditContents.partialBottomToolbar.root.applyBottomNavigationPadding()
            binding.partialEditContents.contentsContainer.applyBottomNavigationPadding()
            binding.partialEditContents.partialEditPhotoContainer.photoContainerScrollView
                .applyBottomNavigationPadding()
        } else {
            // Keeps the editor content above the keyboard and the gesture navigation bar in portrait. On Android 15+
            // edge-to-edge the window is no longer resized for the keyboard. A bottom margin on the transparent
            // partial_edit_contents root instead lifted the cream editing card above the gesture bar and left the
            // white window background showing as a strip across the bottom edge; the bottom content padding of
            // editCard keeps the card's cream background full-bleed behind the bar while its content (the editing
            // body and the location and length pills) stops above the bar and above the keyboard when it opens.
            // The bottom inset shares editCard's insets listener with the horizontal padding above.
            binding.partialEditContents.editCard.applyBottomImePadding()
        }
        applyKeyboardIncognitoPolicy()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    confirmFinish()
                }
            },
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // The pending removals are not applied here: the thumbnail views still index into photoUris (see
        // draftPhotoUris), so collapsing the list would leave their positions out of range once the user comes
        // back to this screen. The saved list is what restoreContents() rebuilds photoUris and the views from.
        outState.run {
            val listUriString = ArrayList(draftPhotoUris().mapNotNull { it.photoUri })
            putStringArrayList(LIST_URI_STRING, listUriString)
            putInt(SELECTED_YEAR, year)
            putInt(SELECTED_MONTH, month)
            putInt(SELECTED_DAY, dayOfMonth)
            putInt(SELECTED_HOUR, hourOfDay)
            putInt(SELECTED_MINUTE, minute)
            putInt(SELECTED_SECOND, second)
            putInt(SYMBOL_SEQUENCE, selectedItemPosition)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_base_diary_editing, menu)
        menu.findItem(R.id.timePicker).isVisible = enableTimePicker
        menu.findItem(R.id.secondsPicker).isVisible = enableSecondsPicker
        return true
    }

    abstract fun saveContents()

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> {
                confirmFinish()
            }

            R.id.saveContents -> {
                saveContents()
            }

            R.id.datePicker -> {
                datePickerDialog.show()
            }

            R.id.timePicker -> {
                timePickerDialog.show()
            }

            R.id.secondsPicker -> {
                val itemClickListener =
                    AdapterView.OnItemClickListener { parent, _, position, _ ->
                        (parent.adapter.getItem(position) as? Map<*, *>)?.get("value")?.toString()?.let {
                            second = it.toInt()
                            setDateTime()
                        }
                        secondsPickerDialog.cancel()
                    }
                val builder = EasyDiaryUtils.createSecondsPickerBuilder(this, itemClickListener, second)
                secondsPickerDialog = builder.create()
                secondsPickerDialog.show()
            }

            R.id.microphone -> {
                showSpeechDialog()
            }
        }
        return true
    }

    override fun onResume() {
        super.onResume()
        applyDiaryEditorCursorColor()
        applyKeyboardIncognitoPolicy()
        toggleTimePickerTool()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (config.enableLocationInfo) {
            locationManager.run {
                removeUpdates(gpsLocationListener)
                removeUpdates(networkLocationListener)
            }
        }
    }

    /***************************************************************************************************
     *   Etc functions
     ***************************************************************************************************/

    /**
     * Paints the caret of title and contents with the text color so that the caret stays visible
     * on every customized theme (#156, #224). The text colors of the screen are refreshed in
     * `EasyDiaryActivity.onResume()` before this runs, so the caret follows the current theme.
     */
    private fun applyDiaryEditorCursorColor() {
        val textColor = config.textColor
        binding.partialEditContents.run {
            diaryTitle.applyTextCursorColor(textColor)
            diaryContents.applyTextCursorColor(textColor)
        }
    }

    private fun applyKeyboardIncognitoPolicy() {
        val keyboardIncognitoEnabled = config.enableKeyboardIncognito
        binding.partialEditContents.run {
            KeyboardIncognitoHelper.applyPolicy(diaryTitle, keyboardIncognitoEnabled)
            KeyboardIncognitoHelper.applyPolicy(diaryContents, keyboardIncognitoEnabled)
        }
    }

    private fun showSpeechDialog() {
        try {
            requestSpeechInput.launch(recognizerIntent)
        } catch (_: ActivityNotFoundException) {
            showAlertDialog(getString(R.string.recognizer_intent_not_found_message))
        }
    }

    private fun callImagePicker() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            pickSingleMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            pickMultipleMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    /**
     * Asks before leaving the editor without saving (issue #557).
     *
     * The buttons are passed in the order Android draws them: the neutral one on the left (`Save`), the negative
     * one in the middle (`Cancel`) and the positive one on the right (`Don't save`). `Save` runs the same [saveContents]
     * as the toolbar button, so content validation, photo removals, draft cleanup, encryption and the finishing
     * behaviour stay in one place.
     */
    private fun confirmFinish() {
        showAlertDialog(
            getString(R.string.back_pressed_confirm),
            { _, _ ->
                if (isAccessFromOutside()) {
                    startMainActivityWithClearTask()
                } else {
                    finishActivityWithPauseLock()
                }
            },
            { _, _ -> },
            { _, _ -> saveContents() },
            DialogMode.INFO,
            true,
            null,
            getString(R.string.dont_save),
            getString(R.string.cancel),
            getString(R.string.save),
        )
    }

    /**
     * Starts the autosave of [originSequence] once the editor holds its initial state, so that state becomes
     * the baseline and merely opening and leaving the editor writes nothing to the database (issue #261).
     * The periodic write keeps a draft of at most [DiaryAutoSavePolicy.INTERVAL_MILLIS] of typing when the
     * process dies without ever pausing the editor.
     */
    protected fun startDraftAutoSave(originSequence: Long) {
        draftOriginSequence = originSequence
        draftTracker.markStored(captureDraftSnapshot())
        isDraftAutoSaveStarted = true
        draftPeriodicJob?.cancel()
        draftPeriodicJob =
            lifecycleScope.launch {
                while (isActive) {
                    delay(DiaryAutoSavePolicy.INTERVAL_MILLIS)
                    persistDraftIfDirty()
                }
            }
    }

    /**
     * Takes the editor state the user now sees (a loaded diary or a restored draft) as the baseline, so the
     * next autosave writes only what is edited after this point.
     */
    protected fun resetDraftBaseline() {
        draftTracker.markStored(captureDraftSnapshot())
    }

    /**
     * Restarts the idle debounce. Every editor change calls this: title, contents, feeling symbol,
     * date/time, all day, attached photos and location.
     */
    protected fun onEditorStateChanged() {
        if (isDraftAutoSaveStarted.not() || isDraftFinalized) return
        draftDebounceJob?.cancel()
        draftDebounceJob =
            lifecycleScope.launch {
                delay(DiaryAutoSavePolicy.DEBOUNCE_MILLIS)
                persistDraftIfDirty()
            }
    }

    /**
     * Last chance to keep what was typed when the editor pauses. The write is dispatched on the application
     * scope, so tearing the activity down does not cancel it, and it is skipped when the entry was saved or
     * the editor state did not change.
     */
    protected fun persistDraftOnPause() {
        if (isDiarySaved) return
        persistDraftIfDirty()
    }

    /**
     * The PIN the reading screen passed in for an encrypted entry (`DIARY_ENCRYPT_PASSWORD`), or null while
     * editing a plain entry. Saving (`saveContents()`) and the draft autosave both write through it, so a draft
     * is exactly as protected as the entry it was taken from.
     */
    protected val editorEncryptionPass: String?
        get() = intent.getStringExtra(DIARY_ENCRYPT_PASSWORD)

    private fun persistDraftIfDirty() {
        if (isDraftAutoSaveStarted.not() || isDraftFinalized) return
        val snapshot = captureDraftSnapshot()
        if (draftTracker.isDirty(snapshot).not()) return
        val generation = draftGeneration
        val originSequence = draftOriginSequence
        val encryptionPass = editorEncryptionPass
        applicationScope.launch(Dispatchers.Main.immediate) {
            draftWriteMutex.withLock {
                // A save or discard may have happened while this write was waiting for the lock.
                if (generation != draftGeneration) return@withLock
                try {
                    withContext(Dispatchers.IO) {
                        diaryRepository.insertTemporaryDiary(snapshot.toDiary(originSequence, encryptionPass))
                    }
                    draftTracker.markStored(snapshot)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // A failed draft write must never interrupt the editor; the next autosave retries it.
                    e.printStackTrace()
                }
            }
        }
    }

    /**
     * The editor state as the user sees it: the fields hold plain text, so the snapshot is plain too. The draft
     * row is encrypted on the way to the database when the editor carries a PIN (`DiaryDraftSnapshot.toDiary`).
     */
    private fun captureDraftSnapshot(): DiaryDraftSnapshot =
        DiaryDraftSnapshot(
            title =
                binding.partialEditContents.diaryTitle.text
                    .toString(),
            contents =
                binding.partialEditContents.diaryContents.text
                    .toString(),
            symbolSequence = selectedItemPosition,
            isAllDay = binding.partialEditContents.allDay.isChecked,
            currentTimeMillis = currentTimeMillis,
            photoUris = draftPhotoUris(),
            location = location,
        )

    /**
     * The attached photos without the ones the user removed, computed without touching [photoUris] or
     * [removeIndexes]. The views of the photo container index into [photoUris], so the removals are only
     * applied to [photoUris] for real when the entry is saved (`applyRemoveIndex`); folding them in on every
     * autosave or in onSaveInstanceState would shift the photos left and leave those view indexes behind. The
     * draft autosave, the photo viewer and the saved instance state read this list instead.
     */
    private fun draftPhotoUris(): List<PhotoUriDomain> {
        if (removeIndexes.isEmpty()) return photoUris.toList()
        return photoUris.filterIndexed { index, _ -> index !in removeIndexes }
    }

    /**
     * Removes the draft because the user explicitly saved the entry.
     *
     * The generation is bumped first, so an autosave that is still queued writes nothing, and the write lock
     * is taken afterwards, so an insert already running completes before the delete. This editor writes no
     * further draft (issue #261).
     */
    protected suspend fun clearDraftAfterSave(originSequence: Long) {
        isDraftFinalized = true
        draftGeneration++
        draftDebounceJob?.cancel()
        draftPeriodicJob?.cancel()
        draftTracker.clear()
        draftWriteMutex.withLock {
            deleteDraftWhileLocked(originSequence)
        }
    }

    /**
     * Removes a draft the user explicitly chose not to restore, and keeps tracking the editor so that a new
     * edit still leaves a draft behind.
     */
    protected fun discardDraft(originSequence: Long) {
        draftGeneration++
        draftDebounceJob?.cancel()
        applicationScope.launch(Dispatchers.Main.immediate) {
            draftWriteMutex.withLock {
                deleteDraftWhileLocked(originSequence)
            }
            resetDraftBaseline()
        }
    }

    private suspend fun deleteDraftWhileLocked(originSequence: Long) {
        try {
            withContext(Dispatchers.IO) {
                diaryRepository.deleteTemporaryDiaryByOriginId(originSequence)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    protected fun checkTemporaryDiary(originSequence: Long) {
        lifecycleScope.launch {
            // An entry whose ciphertext this editor could not open keeps its drafts closed as well: an old
            // plaintext draft would otherwise show the entry's text without its PIN.
            if (isEditorContentLocked) return@launch
            val diary = diaryViewModel.findTemporaryDiaryBy(originSequence) ?: return@launch
            // Only a draft this editor can actually read is offered. A draft of an encrypted entry restores only
            // with the PIN that opens it; otherwise (the editor was opened without the PIN, or the draft was left
            // from another PIN) restoring would either draw ciphertext in the fields or replace what the editor
            // already loaded with nothing. The unreadable draft is left as it is: the next autosave of this
            // editor replaces it (insertTemporaryDiary deletes the draft of the same origin first). The check
            // decrypts, so it runs off the main thread like the reading screen's PIN check.
            val readableText = withContext(Dispatchers.Default) { diary.editorText(editorEncryptionPass) }
            if (readableText !is EditorDiaryText.Readable) return@launch
            showAlertDialog(
                getString(R.string.load_auto_save_diary_description),
                { _, _ ->
                    lifecycleScope.launch {
                        initData(diary)
                        initBottomToolbar()
                        // The restored draft stays in the database until the entry is explicitly saved or
                        // discarded, so a process that dies right after the restore still recovers it.
                        resetDraftBaseline()
                    }
                },
                { _, _ ->
                    // The user discarded the draft the dialog offered; remove exactly that draft so the
                    // prompt does not come back on the next visit (issue #261).
                    discardDraft(originSequence)
                },
                DialogMode.INFO,
                false,
                getString(R.string.load_auto_save_diary_title),
            )
        }
    }

    private val draftTextWatcher =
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
                onEditorStateChanged()
            }
        }

    protected fun addTextWatcher() {
        binding.partialEditContents.run {
            diaryTitle.addTextChangedListener(draftTextWatcher)
            diaryContents.addTextChangedListener(draftTextWatcher)
            if (config.enableCountCharacters) {
                contentsLength.run {
                    text = getString(R.string.diary_contents_length, 0)
                }
                diaryContents.addTextChangedListener(
                    object : TextWatcher {
                        override fun afterTextChanged(s: Editable?) {}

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
                        ) {
                            contentsLength.text = getString(R.string.diary_contents_length, s?.length ?: 0)
                        }
                    },
                )
                contentsLengthContainer.visibility = View.VISIBLE
            } else {
                contentsLengthContainer.visibility = View.GONE
            }
        }
    }

    protected fun toggleSimpleLayout() {
        binding.partialEditContents.partialEditPhotoContainer.run {
            when (photoContainerScrollView.visibility) {
                View.VISIBLE -> {
                    photoContainerScrollView.visibility = View.GONE
                    binding.partialEditContents.partialBottomToolbar.togglePhoto.setImageDrawable(
                        ContextCompat.getDrawable(this@BaseDiaryEditingActivity, R.drawable.ic_expand),
                    )
                }

                View.GONE -> {
                    photoContainerScrollView.visibility = View.VISIBLE
                    binding.partialEditContents.partialBottomToolbar.togglePhoto.setImageDrawable(
                        ContextCompat.getDrawable(this@BaseDiaryEditingActivity, R.drawable.ic_collapse),
                    )
                }

                else -> {}
            }
        }
    }

    protected fun requestLocationInfo() {
        if (config.enableLocationInfo.not()) return
        locationLookupJob?.cancel()
        locationLookupJob = lifecycleScope.launch { setLocationInfo() }
    }

    protected suspend fun refreshLocationInfo() {
        locationLookupJob?.cancel()
        setLocationInfo()
    }

    private fun isUiAvailable(): Boolean = !isFinishing && !isDestroyed

    /**
     * Resolves the last known location to an address without blocking the main thread (issue #492). The geocoder
     * lookup is a suspending call (IO on older APIs, the asynchronous Geocoder listener on API 33+), so a slow
     * geocoder backend can no longer freeze the editor. The UI is touched only while the activity is still alive and
     * a cancelled lookup leaves the progress indicator to the request that replaced it.
     */
    private suspend fun setLocationInfo() {
        if (config.enableLocationInfo.not()) return
        val knownLocation = getLastKnownLocation()
        if (knownLocation == null) {
            if (isUiAvailable()) makeToast(getString(R.string.location_info_error_message))
            return
        }

        if (isUiAvailable()) {
            binding.partialEditContents.locationProgress.visibility = View.VISIBLE
        }
        val addressList = getFromLocation(knownLocation.latitude, knownLocation.longitude, 1)
        if (isUiAvailable().not()) return
        binding.partialEditContents.run {
            locationProgress.visibility = View.GONE
            val locationInfo = addressList?.firstOrNull()?.let { fullAddress(it) }
            if (locationInfo != null) {
                location = LocationDomain(locationInfo, knownLocation.latitude, knownLocation.longitude)
                locationLabel.text = locationInfo
                locationContainer.visibility = View.VISIBLE
            } else if (addressList != null) {
                // The geocoder answered without an address: clear the label as before. A null result means the
                // lookup failed or timed out, in which case the label is left as it is.
                locationLabel.text = locationInfo
            }
        }
        onEditorStateChanged()
    }

    protected fun applyRemoveIndex() {
        // Descending, so the removals do not shift the positions of the indexes still to come.
        removeIndexes.sortedDescending().forEach { index ->
            if (index in photoUris.indices) photoUris.removeAt(index)
        }
        removeIndexes.clear()
    }

    var enableTimePicker = true
    var enableSecondsPicker = true

    protected fun toggleTimePickerTool() {
        binding.run {
            when (partialEditContents.allDay.isChecked) {
                true -> {
                    enableTimePicker = false
                    enableSecondsPicker = false
                    hourOfDay = 0
                    minute = 0
                    second = 0
                }

                false -> {
                    enableTimePicker = true
                    enableSecondsPicker = true
                }
            }
            setDateTime()
            invalidateOptionsMenu()
        }
    }

    protected fun setupPhotoView() {
        val thumbnailSize = config.settingThumbnailSize
        val imageXY = applicationContext.dpToPixel(thumbnailSize)
        binding.partialEditContents.partialEditPhotoContainer.run {
            photoView.run {
                resizePhotoContainerIcon(imageXY)
                background =
                    createBackgroundGradientDrawable(
                        config.primaryColor,
                        THUMBNAIL_BACKGROUND_ALPHA,
                        imageXY * PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL,
                    )
            }
            captureCamera.run {
                resizePhotoContainerIcon(imageXY)
                background =
                    createBackgroundGradientDrawable(
                        config.primaryColor,
                        THUMBNAIL_BACKGROUND_ALPHA,
                        imageXY * PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL,
                    )
            }
            sketchpad.run {
                resizePhotoContainerIcon(imageXY)
                background =
                    createBackgroundGradientDrawable(
                        config.primaryColor,
                        THUMBNAIL_BACKGROUND_ALPHA,
                        imageXY * PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL,
                    )
            }
        }
    }

    /**
     * Resizes an icon of the photo container in place, keeping the margins declared in
     * partial_edit_photo_container.xml (marginStart in portrait, marginTop in landscape)
     * that a newly created LinearLayout.LayoutParams would drop.
     */
    private fun View.resizePhotoContainerIcon(imageXY: Int) {
        val updatedParams =
            (layoutParams as? LinearLayout.LayoutParams)?.apply {
                width = imageXY
                height = imageXY
            } ?: LinearLayout.LayoutParams(imageXY, imageXY)
        layoutParams = updatedParams
    }

    protected fun setupRecognizer() {
        recognizerIntent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
    }

    protected fun hideSoftInputFromWindow() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        // The window token of the screen works when no view holds the focus as well, so the keyboard goes down
        // even when the focus was cleared just before.
        val windowToken = (currentFocus ?: window.decorView).windowToken
        imm.hideSoftInputFromWindow(windowToken, 0)
    }

    protected fun setupDialog() {
        datePickerDialog =
            DatePickerDialog(this, startDateListener, year, month - 1, dayOfMonth).apply {
                datePicker.firstDayOfWeek =
                    when (config.calendarStartDay) {
                        CALENDAR_START_DAY_MONDAY -> Calendar.MONDAY
                        CALENDAR_START_DAY_SATURDAY -> Calendar.SATURDAY
                        else -> CALENDAR_START_DAY_SUNDAY
                    }
            }
        timePickerDialog = TimePickerDialog(this, timeSetListener, hourOfDay, minute, DateFormat.is24HourFormat(this))
    }

    protected fun setDateTime() {
        try {
            currentTimeMillis =
                EasyDiaryUtils.datePickerToTimeMillis(
                    dayOfMonth,
                    month - 1,
                    year,
                    false,
                    hourOfDay,
                    minute,
                    second,
                )
            binding.partialEditContents.date.text =
                when (binding.partialEditContents.allDay.isChecked) {
                    true -> DateUtils.getDateStringFromTimeMillis(currentTimeMillis)
                    false -> DateUtils.getDateTimeStringFromTimeMillis(currentTimeMillis, SimpleDateFormat.FULL, SimpleDateFormat.MEDIUM, timeFormatMode = storedTimeFormat())
                }
        } catch (e: ParseException) {
            e.printStackTrace()
        }
        onEditorStateChanged()
    }

    protected fun attachPhotos(
        selectPaths: ArrayList<String>,
        isUriString: Boolean,
    ) {
        setVisiblePhotoProgress(true)
        Thread {
            selectPaths.forEach { item ->
                val photoPath = EasyDiaryUtils.getApplicationDataDirectory(this) + DIARY_PHOTO_DIRECTORY + UUID.randomUUID().toString()
                try {
                    val mimeType: String =
                        when (isUriString) {
                            true -> EasyDiaryUtils.downSamplingImage(this, item.toUri(), File(photoPath))
                            false -> EasyDiaryUtils.downSamplingImage(File(item), File(photoPath))
                        }
                    val photoUriDto = PhotoUriDomain(FILE_URI_PREFIX + photoPath, mimeType)
                    photoUris.add(photoUriDto)
                    val currentIndex = photoUris.size - 1
                    runOnUiThread {
                        val imageView =
                            when (isLandScape()) {
                                true -> EasyDiaryUtils.createAttachedPhotoView(this, photoUriDto, 0F, 0F, 0F, 3F)
                                false -> EasyDiaryUtils.createAttachedPhotoView(this, photoUriDto, 0F, 0F, 3F, 0F)
                            }
                        imageView.setOnClickListener(PhotoClickListener(currentIndex))
                        binding.partialEditContents.partialEditPhotoContainer.run {
                            photoContainer.addView(imageView, photoContainer.childCount - 1)
                        }
                        initBottomToolbar()
                        onEditorStateChanged()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            runOnUiThread {
                binding.partialEditContents.partialEditPhotoContainer.run {
                    when (isLandScape()) {
                        true -> {
                            photoContainer.postDelayed(
                                { (photoContainerScrollView.getChildAt(0) as ScrollView).fullScroll(ScrollView.FOCUS_DOWN) },
                                100L,
                            )
                        }

                        false -> {
                            photoContainer.postDelayed(
                                { (photoContainerScrollView.getChildAt(0) as HorizontalScrollView).fullScroll(HorizontalScrollView.FOCUS_RIGHT) },
                                100L,
                            )
                        }
                    }
                }
                setVisiblePhotoProgress(false)
            }
        }.start()
    }
    protected fun initBottomToolbar() {
        binding.partialEditContents.partialEditPhotoContainer.run {
            binding.partialEditContents.partialBottomToolbar.bottomTitle.text =
                if (isLandScape()) {
                    "x${photoContainer.childCount.minus(1)}"
                } else {
                    getString(R.string.attached_photo_count, photoContainer.childCount.minus(1))
                }
        }
    }

    protected fun selectFeelingSymbol(index: Int) {
        selectedItemPosition = index
        when (selectedItemPosition == 0) {
            true -> binding.partialEditContents.symbolText.visibility = View.VISIBLE
            false -> binding.partialEditContents.symbolText.visibility = View.GONE
        }
        FlavorUtils.initWeatherView(this, binding.partialEditContents.symbol, selectedItemPosition, false)
        onEditorStateChanged()
    }

    protected fun initDateTime() {
        intent?.run {
            if (hasExtra(SettingConstants.INITIALIZE_TIME_MILLIS)) {
                currentTimeMillis = getLongExtra(SettingConstants.INITIALIZE_TIME_MILLIS, 0)
            }
        }

        if (currentTimeMillis > 0) {
            applyCurrentTimeMillis(currentTimeMillis)
        }
    }

    /**
     * Copies [timeMillis] into the year/month/day and hour/minute/second fields the date and time pickers
     * edit, in the current time zone.
     */
    protected fun applyCurrentTimeMillis(timeMillis: Long) {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.timeInMillis = timeMillis
        year = calendar[Calendar.YEAR]
        month = calendar[Calendar.MONTH] + 1
        dayOfMonth = calendar[Calendar.DAY_OF_MONTH]
        hourOfDay = calendar[Calendar.HOUR_OF_DAY]
        minute = calendar[Calendar.MINUTE]
        second = calendar[Calendar.SECOND]
    }

    protected fun restoreContents(savedInstanceState: Bundle?) {
        savedInstanceState?.run {
            binding.partialEditContents.partialEditPhotoContainer.run {
                photoUris.clear()
                val attachView = photoContainer.getChildAt(photoContainer.childCount.minus(1))
                photoContainer.removeAllViews()
                photoContainer.addView(attachView)

                getStringArrayList(LIST_URI_STRING)?.forEach { uriString ->
                    photoUris.add(PhotoUriDomain(uriString))
                }
                year = getInt(SELECTED_YEAR, year)
                month = getInt(SELECTED_MONTH, month)
                dayOfMonth = getInt(SELECTED_DAY, dayOfMonth)
                hourOfDay = getInt(SELECTED_HOUR, hourOfDay)
                minute = getInt(SELECTED_MINUTE, minute)
                second = getInt(SELECTED_SECOND, second)

                photoUris.forEachIndexed { index, photoUriDto ->
                    val imageView =
                        when (isLandScape()) {
                            true -> EasyDiaryUtils.createAttachedPhotoView(this@BaseDiaryEditingActivity, photoUriDto, 0F, 0F, 0F, 3F)
                            false -> EasyDiaryUtils.createAttachedPhotoView(this@BaseDiaryEditingActivity, photoUriDto, 0F, 0F, 3F, 0F)
                        }
                    imageView.setOnClickListener(PhotoClickListener(index))
                    photoContainer.addView(imageView, photoContainer.childCount - 1)
                }

                selectFeelingSymbol(getInt(SYMBOL_SEQUENCE, 0))
            }
        }
    }

    protected fun initData(diary: DiaryDomain) {
        val attachedPhotos = binding.partialEditContents.partialEditPhotoContainer.photoContainer.childCount
        if (config.enableDebugOptionToastAttachedPhoto) makeToast("attachedPhotos: $attachedPhotos, ${photoUris.size}")
        if (attachedPhotos > 1) {
            for (i in attachedPhotos downTo 2) {
                binding.partialEditContents.partialEditPhotoContainer.photoContainer
                    .removeViewAt(i.minus(2))
            }
        }
        photoUris.clear()

        // An 'All day' diary keeps the day it was written on in any time zone: the editor re-anchors the
        // entry to 00:00 of the stored date string (issue #214), so the date picker shows that day and a
        // save in another time zone writes it back instead of the day the zone change moved the entry to.
        currentTimeMillis = diary.dateAnchorTimeMillis()
        applyCurrentTimeMillis(currentTimeMillis)

        // A loaded diary (existing diary or auto-saved temporary diary) always keeps its own all day state,
        // so the 'All day by default' setting never overwrites what the user saved.
        binding.partialEditContents.allDay.isChecked = diary.isAllDay
        toggleTimePickerTool()

        // The fields always hold plain text. A plain diary and a draft written before drafts were encrypted
        // (isEncrypt = false) are shown as stored; an encrypted diary or encrypted draft is decrypted with the PIN
        // the reading screen passed in (editorText). Ciphertext that cannot be read here (no PIN, wrong PIN)
        // leaves the fields as they already were: it is never drawn in the editor and decrypt() cannot crash the
        // screen. The editor stays locked so that the entry cannot be saved over with empty or plain text.
        val editorContent = diary.editorText(editorEncryptionPass)
        isEditorContentLocked = editorContent is EditorDiaryText.Locked
        when (editorContent) {
            is EditorDiaryText.Readable -> {
                binding.partialEditContents.diaryTitle.setText(editorContent.title)
                binding.partialEditContents.diaryContents.setText(editorContent.contents)
            }

            is EditorDiaryText.Locked -> {
                // Nothing of this ciphertext is shown; saveContents() refuses to save while locked.
            }
        }

        if (config.holdPositionEnterEditScreen) {
            holdContentsPositionFromReading()
        } else {
            moveToContentsEnd()
        }

        diary.photoUris.let {
            photoUris.addAll(it)
        }

        photoUris.let {
            it.forEachIndexed { index, photoUriDto ->
                val imageView =
                    when (isLandScape()) {
                        true -> EasyDiaryUtils.createAttachedPhotoView(this, photoUriDto, 0F, 0F, 0F, 3F)
                        false -> EasyDiaryUtils.createAttachedPhotoView(this, photoUriDto, 0F, 0F, 3F, 0F)
                    }

                imageView.setOnClickListener(PhotoClickListener(index))
                binding.partialEditContents.partialEditPhotoContainer.run {
                    photoContainer.addView(imageView, photoContainer.childCount - 1)
                }
            }
        }

        selectFeelingSymbol(diary.symbolSequence)
        // A diary keeps the location it was stored with whatever the 'Location info' setting says: the setting
        // only decides whether this screen shows and picks up a location, while saveContents() and the draft
        // autosave write this field back, so leaving it empty here would drop the stored location.
        location = diary.location
        if (config.enableLocationInfo) {
            diary.location?.let {
                binding.partialEditContents.locationContainer.visibility = View.VISIBLE
                binding.partialEditContents.locationLabel.text = it.address
            } ?: requestLocationInfo()
        }
    }

    /**
     * Holds the reading position the reading screen handed over when 'hold position' is on.
     *
     * The reading screen passes the signed distance from the top of the body text to the top of its viewport
     * ([DIARY_CONTENTS_BODY_OFFSET]); the editor places the body at that offset from its own body top, so the
     * different headers of the two screens (weather icon, photos and info cards vs. symbol, title and date) do not
     * shift the body. The scroll is applied on the first layout in which the body and the viewport are measured:
     * a ScrollView clamps a scroll to 0 while its child has no height yet, which is why the old
     * `contentsContainer.post` always ended at the top. Nothing requests focus here, so the keyboard stays closed.
     */
    private fun holdContentsPositionFromReading() {
        val scrollView = binding.partialEditContents.contentsContainer
        val body = binding.partialEditContents.diaryContents
        val bodyOffset = intent?.getIntExtra(DIARY_CONTENTS_BODY_OFFSET, 0) ?: 0
        val hasBodyOffset = intent?.hasExtra(DIARY_CONTENTS_BODY_OFFSET) == true
        val legacyScrollY = intent?.getIntExtra(DIARY_CONTENTS_SCROLL_Y, 0) ?: 0

        clearEntryScrollCallback()
        val listener =
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    if (body.height == 0 || scrollView.height == 0) return
                    val target =
                        if (hasBodyOffset) {
                            body.topInScrollContent() + bodyOffset
                        } else {
                            // Callers that passed only the reading scrollY (kept for compatibility)
                            legacyScrollY
                        }
                    scrollView.scrollTo(0, target.coerceIn(0, scrollView.maxScrollY()))
                    clearEntryScrollCallback()
                }
            }
        entryScrollLayoutListener = listener
        scrollView.viewTreeObserver.addOnGlobalLayoutListener(listener)
        scheduleEntryScrollTimeout(scrollView)
    }

    /**
     * Opens the editor at the end of the body when 'hold position' is off, as the setting describes.
     *
     * The body takes the focus (so the keyboard opens as before) and the cursor goes to the end of the text. The
     * scroll runs on layout, and again when the viewport changes height for the keyboard, so the end of the body
     * stays at the bottom of the screen once the keyboard is up. It then stops, leaving later scrolling to the user;
     * a short timeout bounds the wait when no keyboard appears (e.g. a hardware keyboard).
     */
    private fun moveToContentsEnd() {
        val scrollView = binding.partialEditContents.contentsContainer
        val body = binding.partialEditContents.diaryContents
        body.requestFocus()
        body.setSelection(body.text?.length ?: 0)

        clearEntryScrollCallback()
        val listener =
            object : ViewTreeObserver.OnGlobalLayoutListener {
                private var firstViewportHeight = 0

                override fun onGlobalLayout() {
                    if (body.height == 0 || scrollView.height == 0) return
                    scrollView.scrollTo(0, scrollView.maxScrollY())
                    if (firstViewportHeight == 0) {
                        firstViewportHeight = scrollView.height
                    } else if (scrollView.height != firstViewportHeight) {
                        clearEntryScrollCallback()
                    }
                }
            }
        entryScrollLayoutListener = listener
        scrollView.viewTreeObserver.addOnGlobalLayoutListener(listener)
        scheduleEntryScrollTimeout(scrollView)
    }

    private fun ScrollView.maxScrollY(): Int {
        val child = getChildAt(0) ?: return 0
        return (child.height - height + paddingTop + paddingBottom).coerceAtLeast(0)
    }

    private fun scheduleEntryScrollTimeout(scrollView: ScrollView) {
        val timeout = Runnable { clearEntryScrollCallback() }
        entryScrollTimeout = timeout
        scrollView.postDelayed(timeout, ENTRY_SCROLL_TIMEOUT_MILLIS)
    }

    private fun clearEntryScrollCallback() {
        val scrollView = binding.partialEditContents.contentsContainer
        entryScrollLayoutListener?.let { scrollView.viewTreeObserver.removeOnGlobalLayoutListener(it) }
        entryScrollLayoutListener = null
        entryScrollTimeout?.let { scrollView.removeCallbacks(it) }
        entryScrollTimeout = null
    }

    /***************************************************************************************************
     *   Abstract functions
     ***************************************************************************************************/
    abstract fun setVisiblePhotoProgress(isVisible: Boolean)

    /***************************************************************************************************
     *   Inner classes
     ***************************************************************************************************/
    inner class PhotoClickListener(
        private val photoIndex: Int,
    ) : View.OnClickListener {
        override fun onClick(v: View) {
            showAttachedPhotoOptions(photoIndex, v)
        }
    }

    /**
     * Asks what the user wants to do with the attached photo at [photoIndex]: look at it in full size, or remove it
     * from the entry.
     *
     * A tap on a thumbnail used to ask for the removal right away, so the editor was the one place where an attached
     * photo could be destroyed but never seen - the viewer was reachable from the reading screen only (issue #417).
     * The removal keeps its own confirmation (`confirmRemovePhoto`), so a tap costs one step more at worst and never
     * fewer: the option dialog itself deletes nothing.
     *
     * The buttons are passed in the order Android draws them: the neutral one on the left, the negative one in the
     * middle and the positive one on the right, which puts `Delete` far from the spot a reflex tap lands on and `View`
     * on the default button.
     */
    private fun showAttachedPhotoOptions(
        photoIndex: Int,
        photoView: View,
    ) {
        showAlertDialog(
            getString(R.string.photo_attached_option_message),
            { _, _ -> openPhotoDetailView(photoIndex) },
            { _, _ -> },
            { _, _ -> confirmRemovePhoto(photoIndex, photoView) },
            DialogMode.INFO,
            true,
            null,
            getString(R.string.view),
            getString(R.string.cancel),
            getString(R.string.delete),
        )
    }

    /**
     * Opens [photoIndex] of this editor in the full-size viewer.
     *
     * The viewer reads the photos of a stored diary by its sequence, and that is not what an editor holds: a photo
     * picked here is not stored yet, and one whose removal the user already asked for is still in [photoUris] until
     * the entry is saved. So the photos the entry would carry right now ([draftPhotoUris], the list the autosave
     * writes) are handed over with the position of the tapped one inside that list.
     */
    private fun openPhotoDetailView(photoIndex: Int) {
        val photos = draftPhotoUris()
        if (photos.isEmpty()) return
        // The thumbnails index into photoUris, while a pending removal only took its view away: the position of a
        // photo in the valid list is lowered by the removals queued before it (the rule the container's views follow).
        val validIndex = photoIndex - removeIndexes.count { it < photoIndex }
        if (validIndex !in photos.indices) return
        val photoViewPager =
            Intent(this, PhotoViewPagerActivity::class.java).apply {
                PhotoViewerExtras.putPhotos(this, photos, validIndex, allowCrop = true)
            }
        // The viewer hands back the photos cropped there, so it is launched for a result. Its opening fade matches
        // what TransitionHelper plays for the read-only viewer: on Android 14+ the animation travels in the launch
        // options, below it in overridePendingTransition.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options =
                ActivityOptionsCompat.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out)
            photoViewerLauncher.launch(photoViewPager, options)
        } else {
            photoViewerLauncher.launch(photoViewPager)
            @Suppress("DEPRECATION")
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    /**
     * Applies the photos the viewer cropped to this editor.
     *
     * The result indexes the list the viewer was handed ([draftPhotoUris]), which skips the removals still pending, so
     * each result position is mapped back to its index in [photoUris] before the path is replaced. The thumbnail views
     * in the container are already in draft order (a removed photo's view left the container), so the new photo
     * replaces the view at the result position. The viewer wrote the crop to a new file and left the original
     * untouched, so the stored entry stays as it was until this editor is saved.
     */
    private fun applyPhotoCropResult(data: Intent?) {
        val edits = PhotoViewerExtras.cropEdits(data)
        if (edits.isEmpty()) return
        val draftIndices = photoUris.indices.filter { it !in removeIndexes }
        var changed = false
        edits.forEach { (draftIndex, cropped) ->
            val originalIndex = draftIndices.getOrNull(draftIndex) ?: return@forEach
            val previous = photoUris[originalIndex]
            val updated = PhotoUriDomain(cropped.photoUri, cropped.mimeType ?: previous.mimeType)
            photoUris[originalIndex] = updated
            replacePhotoThumbnail(draftIndex, originalIndex, updated)
            changed = true
        }
        if (changed) {
            initBottomToolbar()
            onEditorStateChanged()
        }
    }

    /** Swaps the thumbnail view of the photo at [draftIndex] for one drawing [photoUriDto]. */
    private fun replacePhotoThumbnail(
        draftIndex: Int,
        originalIndex: Int,
        photoUriDto: PhotoUriDomain,
    ) {
        binding.partialEditContents.partialEditPhotoContainer.photoContainer.run {
            // The last child is the add-photo button; the photo views before it sit in draft order.
            if (draftIndex !in 0 until childCount - 1) return
            val imageView =
                when (isLandScape()) {
                    true -> EasyDiaryUtils.createAttachedPhotoView(this@BaseDiaryEditingActivity, photoUriDto, 0F, 0F, 0F, 3F)
                    false -> EasyDiaryUtils.createAttachedPhotoView(this@BaseDiaryEditingActivity, photoUriDto, 0F, 0F, 3F, 0F)
                }
            imageView.setOnClickListener(PhotoClickListener(originalIndex))
            removeViewAt(draftIndex)
            addView(imageView, draftIndex)
        }
    }

    /**
     * Takes the attached photo at [photoIndex] out of the entry after the user confirmed it.
     *
     * Only its view leaves the container now: the position is recorded in [removeIndexes] and the photo stays in
     * [photoUris] until the entry is saved (`applyRemoveIndex`), which is what keeps the positions of the photos
     * after it - and of the thumbnails that still point into [photoUris] - correct. The draft autosave, the photo
     * viewer and the saved instance state read [draftPhotoUris], which leaves the pending removals out.
     */
    private fun confirmRemovePhoto(
        photoIndex: Int,
        photoView: View,
    ) {
        showAlertDialog(
            getString(R.string.delete_photo_confirm_message),
            { _, _ ->
                removeIndexes.add(photoIndex)
                binding.partialEditContents.partialEditPhotoContainer.photoContainer
                    .removeView(photoView)
                initBottomToolbar()
                onEditorStateChanged()
                makeToast(getString(R.string.photo_delete_complete))
            },
            { _, _ -> },
            DialogMode.INFO,
        )
    }

    companion object {
        /** How long the entry scroll keeps re-applying while waiting for the viewport to settle. */
        private const val ENTRY_SCROLL_TIMEOUT_MILLIS = 1500L
    }
}
