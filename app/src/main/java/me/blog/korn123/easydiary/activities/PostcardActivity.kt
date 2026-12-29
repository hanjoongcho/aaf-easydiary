package me.blog.korn123.easydiary.activities

import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.content.res.Configuration.ORIENTATION_PORTRAIT
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.lifecycle.lifecycleScope
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.PhotoAdapter
import me.blog.korn123.easydiary.databinding.ActivityPostcardBinding
import me.blog.korn123.easydiary.dialogs.ColorPickerDialog
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.actionBarHeight
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarMargins
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.getDefaultDisplay
import me.blog.korn123.easydiary.extensions.getUriForFile
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.saveBitmapToFileCache
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.statusBarHeight
import me.blog.korn123.easydiary.extensions.updateTextSize
import me.blog.korn123.easydiary.helper.DIARY_POSTCARD_DIRECTORY
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DateUtilConstants
import me.blog.korn123.easydiary.helper.POSTCARD_BG_COLOR
import me.blog.korn123.easydiary.helper.POSTCARD_BG_COLOR_VALUE
import me.blog.korn123.easydiary.helper.POSTCARD_TEXT_COLOR
import me.blog.korn123.easydiary.helper.POSTCARD_TEXT_COLOR_VALUE
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.PostcardPhotoUtils
import java.io.File

@AndroidEntryPoint
class PostcardActivity : EasyDiaryActivity() {
    private lateinit var binding: ActivityPostcardBinding
    private lateinit var savedDiaryCardPath: String
    private lateinit var photoAdapter: PhotoAdapter
    private var sequence: Long = 0
    private var bgColor = POSTCARD_BG_COLOR_VALUE
    private var textColor = POSTCARD_TEXT_COLOR_VALUE
    // The postcard font size offset from the global setting, in sp. The SeekBar carries 40 steps (max=40,
    // progress=20), so each step is 0.5 sp and the slider spans ±10.0 sp; progress 20 is no offset (the global size).
    private var addFontSizeSp = 0F

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPostcardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.appBarLayout.applyAppBarSystemBarInsets()
        // The font size strip carries the primary color, so it takes the horizontal inset as padding: its color stays
        // full-bleed behind the cutout and the side navigation bar while the slider stays inward. The postcard page is
        // narrowed with margins instead of padded, because the exported postcard is drawn from this ScrollView and
        // padding inside it would be captured into the exported image.
        binding.seekBarContainer.applyHorizontalSystemBarInsets()
        binding.scrollPostcard.applyHorizontalSystemBarMargins()
        // main_holder carries the screen background color, so its bottom padding keeps that color full-bleed behind the
        // navigation bar; the postcard page itself (scroll_postcard, the export target) is left untouched.
        binding.mainHolder.applyBottomNavigationPadding()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.run {
            title = String.EMPTY
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_cross)
            elevation = 0F
        }
        sequence = intent.getLongExtra(DIARY_SEQUENCE, 0)

        binding.run {
            lifecycleScope.launch {
                val diaryDto = diaryViewModel.findDiaryById(sequence) ?: return@launch
                FlavorUtils.initWeatherView(this@PostcardActivity, weather, diaryDto.symbolSequence)
                when (diaryDto.previewTitle().isEmpty()) {
                    true -> diaryTitle.visibility = View.GONE
                    false -> diaryTitle.text = diaryDto.previewTitle()
                }
                applyMarkDownPolicy(
                    contents,
                    diaryDto.previewContents(this@PostcardActivity),
                    // The postcard is captured as an image, so phone numbers keep their plain look there
                    linkifyPhoneNumbers = false,
                )
                date.text =
                    when (diaryDto.isAllDay) {
                        true -> DateUtils.getDateStringFromTimeMillis(diaryDto.dateAnchorTimeMillis())
                        false -> DateUtils.getDateTimeStringForceFormatting(diaryDto.currentTimeMillis, this@PostcardActivity)
                    }
                EasyDiaryUtils.boldString(applicationContext, diaryTitle)

                setupShowcase()
                savedInstanceState?.let {
                    setBackgroundColor(it.getInt(POSTCARD_BG_COLOR, POSTCARD_BG_COLOR_VALUE))
                    setTextColor(it.getInt(POSTCARD_TEXT_COLOR, POSTCARD_TEXT_COLOR_VALUE))
                }

                val postcardPhotos =
                    PostcardPhotoUtils.buildPhotos(
                        diaryDto,
                        EasyDiaryUtils.getApplicationDataDirectory(this@PostcardActivity),
                    )
                if (postcardPhotos.isNotEmpty()) {
                    photoContainer.visibility = View.VISIBLE

                    val postCardPhotoItems =
                        postcardPhotos.mapIndexed { index, postcardPhoto ->
                            PhotoAdapter.PostCardPhotoItem(
                                photoUri = postcardPhoto.filePath,
                                position = index,
                                viewMode = 2,
                                filterMode = 0,
                                isEncrypt = postcardPhoto.isEncrypt,
                            )
                        }
                    photoAdapter =
                        PhotoAdapter(this@PostcardActivity, postCardPhotoItems) {
                            resizePhotoGrid()
                        }

                    photoGrid.run {
                        layoutManager =
                            FlexboxLayoutManager(this@PostcardActivity).apply {
                                flexWrap = FlexWrap.WRAP
                                flexDirection = FlexDirection.ROW
                            }
                        adapter = photoAdapter
                    }
                    resizePhotoGrid()
                }

                fontSizeSeekBar?.setOnSeekBarChangeListener(
                    object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(
                            seekBar: SeekBar?,
                            progress: Int,
                            fromUser: Boolean,
                        ) {
                            addFontSizeSp = (progress - 20) * POSTCARD_FONT_SIZE_STEP_SP
                            updateTextSize(postContainer, this@PostcardActivity, addFontSizeSp)
                        }

                        override fun onStartTrackingTouch(seekBar: SeekBar?) {}

                        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                    },
                )
            }
        }
    }

    private fun resizePhotoGrid() {
        binding.photoGrid.run {
            when (resources.configuration.orientation == ORIENTATION_PORTRAIT) {
                true -> {
                    if (photoAdapter.postCardPhotoItems.none { item -> item.forceSinglePhotoPosition }) {
                        layoutParams.height = ViewGroup.LayoutParams.WRAP_CONTENT
                    } else {
                        layoutParams.height = getDefaultDisplay().x
                    }
                }

                false -> {
                    val height = calcPhotoGridHeight(this@PostcardActivity)
                    layoutParams.width = height
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(POSTCARD_BG_COLOR, bgColor)
        outState.putInt(POSTCARD_TEXT_COLOR, textColor)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        updateTextSize(binding.postContainer, this@PostcardActivity, addFontSizeSp)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_postcard, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.bgColor -> {
                ColorPickerDialog(this, bgColor) { color ->
                    setBackgroundColor(color)
                }
            }

            R.id.textColor -> {
                ColorPickerDialog(this, textColor) { color ->
                    setTextColor(color)
                }
            }

            R.id.save -> {
                exportDiaryCard(true)
            }

            R.id.share -> {
                exportDiaryCard(false)
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun setBackgroundColor(selectedColor: Int) {
        bgColor = selectedColor
        binding.run {
            postContainer.setBackgroundColor(bgColor)
        }
    }

    private fun setTextColor(selectedColor: Int) {
        textColor = selectedColor
        binding.run {
            diaryTitle.setTextColor(textColor)
            date.setTextColor(textColor)
            contents.setTextColor(textColor)
        }
    }

    private fun setupShowcase() {
        // Showcase setup helper
    }

    private fun exportDiaryCard(showInfoDialog: Boolean) {
        binding.run {
            progressBar.visibility = View.VISIBLE
            applicationScope.launch {
                try {
                    val diaryCardPath = "$DIARY_POSTCARD_DIRECTORY${DateUtils.getCurrentDateTime(DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}_$sequence.jpg"
                    savedDiaryCardPath = EasyDiaryUtils.getApplicationDataDirectory(this@PostcardActivity) + diaryCardPath
                    EasyDiaryUtils.initWorkingDirectory(this@PostcardActivity)
                    createBitmap().saveBitmapToFileCache(savedDiaryCardPath)
                    withContext(Dispatchers.Main) {
                        progressBar.visibility = View.GONE
                        if (showInfoDialog) {
                            val postCardViewer = Intent(this@PostcardActivity, PostcardViewerActivity::class.java)
                            TransitionHelper.startActivityWithTransition(this@PostcardActivity, postCardViewer)
                        } else {
                            shareDiary()
                        }
                    }
                } catch (e: Exception) {
                    val errorMessage = e.message
                    withContext(Dispatchers.Main) {
                        progressBar.visibility = View.GONE
                        val errorInfo = String.format("%s\n\n[ERROR: %s]", getString(R.string.diary_card_export_error_message), errorMessage)
                        showAlertDialog(errorInfo, DialogInterface.OnClickListener { _, _ -> })
                    }
                }
            }
        }
    }

    private fun shareDiary() {
        val file = File(savedDiaryCardPath)
        val shareIntent =
            Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_STREAM, getUriForFile(file))
                type = "image/jpeg"
            }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.diary_card_share_info)))
    }

    private fun createBitmap(): Bitmap {
        val scrollViewBitmap = Bitmap.createBitmap(binding.scrollPostcard.width, binding.scrollPostcard.getChildAt(0).height, Bitmap.Config.ARGB_8888)
        val scrollViewCanvas = Canvas(scrollViewBitmap)
        binding.scrollPostcard.draw(scrollViewCanvas)
        return scrollViewBitmap
    }

    companion object {
        /** One SeekBar step of the postcard font size in sp: 40 steps cover ±10.0 sp. */
        private const val POSTCARD_FONT_SIZE_STEP_SP = 0.5F

        fun calcPhotoGridHeight(activity: Activity): Int {
            val point = activity.getDefaultDisplay()
            return point.y - activity.actionBarHeight() - activity.statusBarHeight() - activity.dpToPixel(30F, me.blog.korn123.easydiary.enums.Calculation.CEIL)
        }
    }
}
