package me.blog.korn123.easydiary.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import com.zhpan.bannerview.BannerViewPager
import com.zhpan.bannerview.constants.IndicatorGravity
import com.zhpan.bannerview.constants.PageStyle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DashboardChartCard
import me.blog.korn123.easydiary.adapters.DashboardChartPagerAdapter
import me.blog.korn123.easydiary.adapters.DashboardRankPagerAdapter
import me.blog.korn123.easydiary.adapters.WeightChartOptions
import me.blog.korn123.easydiary.databinding.ActivityDashboardBinding
import me.blog.korn123.easydiary.domain.model.WeightChartMode
import me.blog.korn123.easydiary.extensions.*
import me.blog.korn123.easydiary.fragments.*
import me.blog.korn123.easydiary.helper.DashboardConstants
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.PhotoHighlightConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.statistics.SymbolChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.TagTopTenChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.WeightChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.WritingChartViewModel
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.views.FigureIndicatorView
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * Created by CHO HANJOONG on 2017-03-16.
 */
@AndroidEntryPoint
class DashboardActivity : EasyDiaryActivity() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var dailySymbolFragment: DailySymbolFragment
    private val weightChartOptions = WeightChartOptions()
    private val writingChartViewModel: WritingChartViewModel by viewModels()
    private val symbolChartViewModel: SymbolChartViewModel by viewModels()
    private val tagTopTenChartViewModel: TagTopTenChartViewModel by viewModels()
    private val weightChartViewModel: WeightChartViewModel by viewModels()
    private var isHighLightCallbackDone = false
    private var photoHighlightLoadingTimeout: Job? = null

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null)

        binding =
            ActivityDashboardBinding.inflate(layoutInflater).apply {
                setContentView(root)
                setSupportActionBar(toolbar)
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

        supportActionBar?.run {
            title = getString(R.string.dashboard_title)
            setDisplayHomeAsUpEnabled(true)
        }

        restoreWeightChartOptions(savedInstanceState)

        dailySymbolFragment = DailySymbolFragment()
        binding.close.setOnClickListener { view ->
            view.postDelayed({
                TransitionHelper.finishActivityWithTransition(this)
            }, 300)
        }

        supportFragmentManager.beginTransaction().run {
            // 01. PhotoHighlight
            replace(
                R.id.photoHighlight,
                PhotoHighlightFragment().apply {
                    arguments =
                        Bundle().apply {
                            putInt(PhotoHighlightConstants.PAGE_STYLE, PageStyle.MULTI_PAGE_SCALE)
                            putFloat(PhotoHighlightConstants.REVEAL_WIDTH, 20F)
                            putFloat(PhotoHighlightConstants.PAGE_MARGIN, 5F)
                            putBoolean(PhotoHighlightConstants.IS_DASHBOARD, true)
                        }
                    togglePhotoHighlightCallback = { isVisible: Boolean ->
                        binding.photoHighlight.visibility = if (isVisible) View.VISIBLE else View.GONE
                        isHighLightCallbackDone = true
                        hideProgressContainer()
                    }
                },
            )

            // 02. DDay
            replace(R.id.dDay, DDayFragment())

            // 03. TODO
            replace(
                R.id.fragment_diary_todo,
                DiaryFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_TASK_TODO)
                        }
                },
            )

            // 04. DONE
            replace(
                R.id.fragment_diary_done,
                DiaryFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_TASK_DONE)
                        }
                },
            )

            // 05. Future Diary
            replace(
                R.id.fragment_diary_future,
                DiaryFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_FUTURE)
                        }
                },
            )

            // 05-1. Diary On This Day
            replace(
                R.id.fragment_diary_on_this_day,
                DiaryFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_ON_THIS_DAY)
                        }
                },
            )

            // 06. Diary Previous 100
            replace(
                R.id.fragment_diary_previous100,
                DiaryFragment().apply {
                    arguments =
                        Bundle().apply {
                            putString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_PREVIOUS_100)
                        }
                },
            )

            // 07. DashBoardSummary
            replace(R.id.summary, DashBoardSummaryFragment())

            // 08. Daily Symbol
            replace(R.id.dashboard_daily_symbol, dailySymbolFragment)

            // 08-1. Writing Streak
            replace(R.id.writingStreak, WritingStreakFragment())

            // Commit
            commit()
        }

        // 09~15. The ranking and statistics cards are the pages of their own row, paged the way the diary cards
        // above them are.
        setupRankingPager()
        setupStatisticsPager()

        binding.run {
            if (isLandScape()) {
                // One card fills the screen height in landscape, and the row states on screen which card that is
                // over the card itself, so the height does not need room for an indicator under it.
                statisticsPager.updateLayoutParams {
                    height = getDefaultDisplay().y - statusBarHeight() - actionBarHeight()
                }
            }

            insertDiaryButton.post { insertDiaryButton.visibility = View.VISIBLE }
            insertDiaryButton.setOnClickListener {
                val createDiary = Intent(this@DashboardActivity, DiaryWritingActivity::class.java)
                TransitionHelper.startActivityWithTransition(this@DashboardActivity, createDiary)
            }
        }

        supportFragmentManager.executePendingTransactions()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // The weight card states its options on the card; a rotation recreates the card, so the dashboard keeps them.
        outState.putString(KEY_WEIGHT_CHART_MODE, weightChartOptions.mode.name)
        outState.putBoolean(KEY_WEIGHT_DRAW_FILL, weightChartOptions.drawFill)
    }

    /**
     * The three periods of the symbol ranking as the pages of one row. A swipe lands on a card instead of leaving two
     * of them half cut off the way the row's horizontal scroll did, the card after the one on screen shows at its
     * edge, and the figure indicator states which of the three periods is on screen.
     */
    private fun setupRankingPager() {
        val modes =
            listOf(
                DashboardConstants.MODE_LIFETIME,
                DashboardConstants.MODE_LAST_MONTH,
                DashboardConstants.MODE_LAST_WEEK,
            )
        val adapter = DashboardRankPagerAdapter(this, diaryViewModel, modes)
        @Suppress("UNCHECKED_CAST")
        (binding.rankingPager as BannerViewPager<String>).apply {
            applyDashboardRowStyle(lifecycle)
            this.adapter = adapter
            create(modes)
            // A page fills the row, so the row keeps the room of the tallest card once it knows the width a page gets.
            doOnLayout { keepTallestRankPageHeight() }
        }
    }

    /**
     * Keeps the ranking row as tall as its tallest card.
     *
     * A ranking card is a page that fills the row, so the height the row is given is the height of every card in it.
     * The cards are not all the same height — a period with four symbols or more shows the ranking grid and a thinner
     * period shows only the guide card — so the row keeps the room of the tallest card instead of growing and shrinking
     * as it is paged and moving everything under it. The room is measured from the card layout at the width the row
     * gives a page, because its height follows the font setting the writer chose.
     */
    private fun keepTallestRankPageHeight() {
        val pager = binding.rankingPager
        val pageWidth =
            pager.width - pager.paddingStart - pager.paddingEnd -
                resources.getDimensionPixelSize(R.dimen.dashboard_pager_reveal_width)
        if (pageWidth <= 0) return

        val inflater = LayoutInflater.from(this)
        val tallest =
            listOf(true, false).maxOf { showRanking ->
                val card = inflater.inflate(R.layout.fragment_dashboard_rank, pager, false) as ViewGroup
                // A page is styled by its adapter when it is bound; the measured copy takes the same styling so it is
                // asked for the room the card takes on screen.
                (card as? FixedCardView)?.useCompatPadding = true
                card.applyDashboardCardStyle()
                card.findViewById<View>(R.id.rankingCard).visibility = if (showRanking) View.VISIBLE else View.GONE
                card.findViewById<View>(R.id.guideCard).visibility = if (showRanking) View.GONE else View.VISIBLE
                card.measure(
                    View.MeasureSpec.makeMeasureSpec(pageWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
                val margins =
                    (card.layoutParams as? ViewGroup.MarginLayoutParams)?.let { it.topMargin + it.bottomMargin } ?: 0
                card.measuredHeight + margins
            }
        if (tallest > 0 && tallest != pager.layoutParams.height) {
            pager.updateLayoutParams { height = tallest }
        }
    }

    /**
     * The chart cards as the pages of one row, in the order the statistics screen lists them, with the weight chart
     * only while the debug option shows it.
     *
     * The row pages the way the photo highlight banner above it does — both neighbouring cards show at the edges at
     * 20dp each, the pages scale with the swipe, the row loops and the same figure indicator states the position —
     * and only its height stays the 500dp the layout fixes. So the pager takes the settings `PhotoHighlightFragment`
     * gives its banner instead of `applyDashboardRowStyle()`, which keeps one neighbouring card and no loop for the
     * rows below.
     */
    private fun setupStatisticsPager() {
        val cards =
            mutableListOf(
                DashboardChartCard.Writing(getString(R.string.statistics_creation_time)),
                DashboardChartCard.Symbol(getString(R.string.statistics_symbol_all)),
                DashboardChartCard.Tags(getString(R.string.statistics_tag_top_ten)),
            )
        if (config.enableDebugOptionVisibleChartWeight) {
            cards += DashboardChartCard.Weight(getString(R.string.dashboard_chart_weight))
        }

        val adapter =
            DashboardChartPagerAdapter(
                activity = this,
                writingChartViewModel = writingChartViewModel,
                symbolChartViewModel = symbolChartViewModel,
                tagTopTenChartViewModel = tagTopTenChartViewModel,
                weightChartViewModel = weightChartViewModel,
                weightChartOptions = weightChartOptions,
                cards = cards,
            )
        @Suppress("UNCHECKED_CAST")
        (binding.statisticsPager as BannerViewPager<DashboardChartCard>).apply {
            registerLifecycleObserver(lifecycle)
            this.adapter = adapter
            setAutoPlay(false)
            // The banner adapter loops only when there is more than one page to loop over.
            setCanLoop(true)
            setInterval(3000)
            setScrollDuration(1000)
            setPageMargin(dpToPixel(5F))
            setPageStyle(PageStyle.MULTI_PAGE_SCALE)
            // Both sides reveal the same 20dp, the way the dashboard's photo highlight banner passes its reveal width.
            setRevealWidth(dpToPixel(20F))
            FigureIndicatorView(this@DashboardActivity).apply {
                setRadius(resources.getDimensionPixelOffset(R.dimen.dp_18))
                setTextSize(spToPixelFloatValue(12F).toInt())
                setBackgroundColor(config.primaryColor)
                setIndicatorGravity(IndicatorGravity.END)
                setIndicatorView(this)
            }
            create(cards)
        }
    }

    /** Reads back the options the weight card was drawn with when the screen was rotated. */
    private fun restoreWeightChartOptions(savedInstanceState: Bundle?) {
        savedInstanceState?.run {
            getString(KEY_WEIGHT_CHART_MODE)
                ?.let { name -> WeightChartMode.entries.firstOrNull { mode -> mode.name == name } }
                ?.let { mode -> weightChartOptions.mode = mode }
            if (containsKey(KEY_WEIGHT_DRAW_FILL)) {
                weightChartOptions.drawFill = getBoolean(KEY_WEIGHT_DRAW_FILL, true)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.run {
        }

        photoHighlightLoadingTimeout?.cancel()
        lifecycleScope.launch {
            showProgressContainer()
            binding.run {
                dailySymbolFragment.updateDailySymbol()

                if (isHighLightCallbackDone) hideProgressContainer()
            }

            // The banner reports through `togglePhotoHighlightCallback` when its scan ends, and a finished scan with
            // no photo day reports too (issue #399). The loading screen does not wait on it beyond this, though: a
            // scan that is slow, fails or never starts must not hold the whole dashboard, and the banner can still
            // come up after the loading screen is gone.
            photoHighlightLoadingTimeout =
                launch {
                    delay(PHOTO_HIGHLIGHT_LOADING_TIMEOUT_MILLIS)
                    hideProgressContainer()
                }
        }

        if (!isLandScape()) applyFullScreenStatusBarTheme()

        if (isVanillaIceCreamPlus()) {
            if (!isLandScape()) {
                ViewCompat.setOnApplyWindowInsetsListener(binding.contentsContainer) { v, insets ->
                    val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
                    val navigationBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                    val layoutParams = v.layoutParams
                    if (layoutParams is ViewGroup.MarginLayoutParams) {
                        layoutParams.topMargin = statusBars.top
                        layoutParams.bottomMargin = navigationBars.bottom
                        v.layoutParams = layoutParams
                    }
                    insets
                }

                ViewCompat.setOnApplyWindowInsetsListener(binding.close as View) { v, insets ->
                    val systemBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                    val layoutParams = v.layoutParams
                    if (layoutParams is ViewGroup.MarginLayoutParams) {
                        layoutParams.bottomMargin = dpToPixel(16F).plus(systemBars.bottom)
                        v.layoutParams = layoutParams
                    }
                    insets
                }
            }
        } else {
            if (!isLandScape()) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                binding.contentsContainer.run {
                    val tempLayoutParams = layoutParams as ViewGroup.MarginLayoutParams
                    tempLayoutParams.topMargin = statusBarHeight()
                    tempLayoutParams.bottomMargin = navigationBarHeight()
                    layoutParams = tempLayoutParams
                }

                binding.close.run {
                    val tempLayoutParams = layoutParams as ViewGroup.MarginLayoutParams
                    tempLayoutParams.bottomMargin = dpToPixel(16F).plus(navigationBarHeight())
                    layoutParams = tempLayoutParams
                }
            }
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    fun showProgressContainer() {
        diaryViewModel.isLoading = true
    }

    fun hideProgressContainer() {
        Handler(Looper.getMainLooper()).postDelayed({
            diaryViewModel.isLoading = false
        }, 300)
    }

    private companion object {
        /**
         * How long the dashboard keeps its loading screen while the photo highlight banner scans every entry. A scan
         * over a long diary takes a while, but the screen shows everything else it has long before that.
         */
        private const val PHOTO_HIGHLIGHT_LOADING_TIMEOUT_MILLIS = 3_000L
        private const val KEY_WEIGHT_CHART_MODE = "weight_chart_mode"
        private const val KEY_WEIGHT_DRAW_FILL = "weight_draw_fill"
    }
}
