package me.blog.korn123.easydiary.activities

import android.content.DialogInterface
import android.content.Intent
import me.blog.korn123.easydiary.presentation.postcard.PostcardViewPagerActivity
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.recyclerview.widget.GridLayoutManager
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.PostcardAdapter
import me.blog.korn123.easydiary.databinding.ActivityPostcardViewerBinding
import me.blog.korn123.easydiary.enums.GridSpanMode
import me.blog.korn123.easydiary.extensions.adjustAlpha
import me.blog.korn123.easydiary.extensions.applyAppBarSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyBottomNavigationInsets
import me.blog.korn123.easydiary.extensions.applyBottomNavigationPadding
import me.blog.korn123.easydiary.extensions.applyCollapsibleHeaderColors
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarInsets
import me.blog.korn123.easydiary.extensions.applyHorizontalSystemBarMargins
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.spToPixelFloatValue
import me.blog.korn123.easydiary.extensions.isLandScape
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.openGridSettingDialog
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.helper.DIARY_POSTCARD_DIRECTORY
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_XL
import me.blog.korn123.easydiary.helper.GridItemDecorationPostcardViewer
import me.blog.korn123.easydiary.helper.POSTCARD_SEQUENCE
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.components.CustomElevatedButton
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.io.File

class PostcardViewerActivity : EasyDiaryActivity() {
    private lateinit var binding: ActivityPostcardViewerBinding
    private lateinit var postcardAdapter: PostcardAdapter
    private lateinit var gridLayoutManager: GridLayoutManager
    private val listPostcard: ArrayList<PostcardAdapter.PostCard> = arrayListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPostcardViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.appBar.applyAppBarSystemBarInsets()
        // main_holder carries the screen background color, so its padding keeps the color full-bleed behind the cutout,
        // the side navigation bar and the bottom navigation bar while the grid stays inward; the floating button takes
        // the insets as margins to stay inside the safe area.
        binding.mainHolder.applyHorizontalSystemBarInsets()
        binding.mainHolder.applyBottomNavigationPadding()
        applyBottomNavigationInsets(binding.composeView)
        binding.composeView.applyHorizontalSystemBarMargins()
        setSupportActionBar(binding.toolbar)
        FontUtils.getTypeface(this, config.settingFontName)?.let {
            binding.toolbarLayout.setCollapsedTitleTypeface(it)
            binding.toolbarLayout.setExpandedTitleTypeface(it)
        }

        val spacesItemDecoration = GridItemDecorationPostcardViewer(resources.getDimensionPixelSize(R.dimen.component_margin_small), this)
        gridLayoutManager = GridLayoutManager(this, if (isLandScape()) config.postcardSpanCountLandscape else config.postcardSpanCountPortrait)

        EasyDiaryUtils.initWorkingDirectory(this@PostcardViewerActivity)
        postcardAdapter =
            PostcardAdapter(
                this@PostcardViewerActivity,
                listPostcard,
                AdapterView.OnItemClickListener { _, _, position, _ ->
                    val intent = Intent(this@PostcardViewerActivity, PostcardViewPagerActivity::class.java)
                    intent.putExtra(POSTCARD_SEQUENCE, position)
                    TransitionHelper.startActivityWithTransition(this@PostcardViewerActivity, intent)
                },
            )

        binding.contentPostCardViewer.root.apply {
            layoutManager = gridLayoutManager
            addItemDecoration(spacesItemDecoration)
            adapter = postcardAdapter
            setPopUpTypeface(FontUtils.getCommonTypeface(this@PostcardViewerActivity))
        }

        initPostCard()
        setupComposeView()
        applyHeaderColors()
    }

    override fun onResume() {
        super.onResume()
        supportActionBar?.setBackgroundDrawable(null)
        applyHeaderColors()
    }

    /**
     * Tints the header image and the app bar with the current theme colors. The screen is kept in the back stack
     * while the theme changes in the settings, so this runs again on every resume.
     */
    private fun applyHeaderColors() {
        binding.toolbarImage.setColorFilter(config.primaryColor.adjustAlpha(0.5F))
        applyCollapsibleHeaderColors(binding.appBar, binding.toolbarLayout)
        // The 25sp expanded title of `CollapsingTextAppearance.Inverse` is a fixed size: the header takes the XL step
        // of the font size setting (issue #615). The setter takes pixels.
        binding.toolbarLayout.setExpandedTitleTextSize(spToPixelFloatValue(config.settingFontSizeSp * FONT_SIZE_RATIO_XL))
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.activity_postcard_viewer, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.layout -> {
                openGridSettingDialog(binding.root, GridSpanMode.POSTCARD) {
                    gridLayoutManager.spanCount = it.toInt()
                    postcardAdapter.notifyDataSetChanged()
                }
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun initPostCard() {
        val postcards =
            File(EasyDiaryUtils.getApplicationDataDirectory(this) + DIARY_POSTCARD_DIRECTORY)
                .listFiles()
                ?.filter { it.extension.equals("jpg", true) }
                ?.sortedDescending()
                ?.map { file -> PostcardAdapter.PostCard(file, false) }
                ?: emptyList()

        listPostcard.clear()
        listPostcard.addAll(postcards)
        postcardAdapter.notifyDataSetChanged()
        if (listPostcard.isEmpty()) {
            binding.infoMessage.visibility = View.VISIBLE
            binding.contentPostCardViewer.root.visibility = View.GONE
            binding.appBar.setExpanded(false)
        }
    }

    private fun setupComposeView() {
        binding.composeView.setContent {
            CustomElevatedButton(
                text = stringResource(R.string.menu_delete),
                iconResourceId = R.drawable.ic_outline_delete_24,
                iconSize = 18.dp,
            ) {
                val selectedItems = arrayListOf<PostcardAdapter.PostCard>()
                listPostcard.forEachIndexed { _, item ->
                    if (item.isItemChecked) selectedItems.add(item)
                }

                when (selectedItems.size) {
                    0 -> {
                        showAlertDialog("No postcard selected.", null, null)
                    }

                    else -> {
                        showAlertDialog(
                            getString(R.string.delete_confirm),
                            { _, _ ->
                                var deletedCount = 0
                                selectedItems.forEach { item ->
                                    if (item.file.exists() && item.file.delete()) deletedCount++
                                }
                                initPostCard()
                                if (deletedCount > 0) makeToast(getString(R.string.postcard_delete_complete, deletedCount))
                            },
                            { _, _ -> },
                        )
                    }
                }
            }
        }
    }
}
