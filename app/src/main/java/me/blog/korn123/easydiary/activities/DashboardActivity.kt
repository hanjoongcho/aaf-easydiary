package me.blog.korn123.easydiary.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.zhpan.bannerview.constants.PageStyle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DashboardCardPagerAdapter
import me.blog.korn123.easydiary.databinding.ActivityDashboardBinding
import me.blog.korn123.easydiary.extensions.*
import me.blog.korn123.easydiary.fragments.*
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.DashboardConstants
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.PhotoHighlightConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.components.PagerDotsIndicator
import me.blog.korn123.easydiary.presentation.theme.AppTheme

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
    private var isHighLightCallbackDone = false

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

        // 09~15. The ranking and statistics cards are pages of their own row now, not fragments replaced into a
        // container of a HorizontalScrollView.
        setupRankingPager()
        setupStatisticsPager()

        binding.run {
            if (isLandScape()) {
                // One card fills the screen height in landscape, so the dots under the cards take their own room
                // from it instead of pushing the row into the dashboard's scroll.
                statisticsPager.updateLayoutParams {
                    height = getDefaultDisplay().y - statusBarHeight() - actionBarHeight() - dpToPixel(INDICATOR_HEIGHT)
                }
            }
            rankingPager.keepTallestPageHeight()

            insertDiaryButton.post { insertDiaryButton.visibility = View.VISIBLE }
            insertDiaryButton.setOnClickListener {
                val createDiary = Intent(this@DashboardActivity, DiaryWritingActivity::class.java)
                TransitionHelper.startActivityWithTransition(this@DashboardActivity, createDiary)
            }
        }

        supportFragmentManager.executePendingTransactions()
    }

    /**
     * The three periods of the symbol ranking, each a page of one pager: a swipe lands on a card instead of leaving
     * two of them half cut off the way the row's free horizontal scroll did.
     */
    private fun setupRankingPager() {
        val cards: List<() -> Fragment> =
            listOf(
                { rankCard(DashboardConstants.MODE_LIFETIME) },
                { rankCard(DashboardConstants.MODE_LAST_MONTH) },
                { rankCard(DashboardConstants.MODE_LAST_WEEK) },
            )
        binding.rankingPager.adapter = DashboardCardPagerAdapter(this, cards)
        // All three periods stay alive so the row can be measured against the tallest of them, whichever page is on
        // screen, instead of growing and shrinking as the row is paged.
        binding.rankingPager.offscreenPageLimit = cards.size - 1
        bindPageIndicator(binding.rankingPagerIndicator, binding.rankingPager)
    }

    /**
     * The chart cards in the order the statistics screen lists them, plus the weight chart when the debug option shows
     * it, each a page of the row's pager with the title the card draws.
     */
    private fun setupStatisticsPager() {
        val creationTimeTitle = getString(R.string.statistics_creation_time)
        val symbolAllTitle = getString(R.string.statistics_symbol_all)
        val tagTopTenTitle = getString(R.string.statistics_tag_top_ten)
        val weightChartTitle = getString(R.string.dashboard_chart_weight)
        val cards: MutableList<() -> Fragment> =
            mutableListOf(
                { chartCard(WritingBarChartFragment(), creationTimeTitle) },
                { chartCard(SymbolBarChartFragment(), symbolAllTitle) },
                { chartCard(TagHorizontalBarChartFragment(), tagTopTenTitle) },
            )
        if (config.enableDebugOptionVisibleChartWeight) {
            cards += { chartCard(WeightLineChartFragment(), weightChartTitle) }
        }
        binding.statisticsPager.adapter = DashboardCardPagerAdapter(this, cards)
        bindPageIndicator(binding.statisticsPagerIndicator, binding.statisticsPager)
    }

    private fun rankCard(mode: String): Fragment =
        DashBoardRankFragment().apply {
            arguments = Bundle().apply { putString(DashboardConstants.MODE_FLAG, mode) }
        }

    private fun chartCard(fragment: Fragment, title: String): Fragment =
        fragment.apply {
            arguments = Bundle().apply { putString(ChartConstants.CHART_TITLE, title) }
        }

    /**
     * Draws the dots of [pager] under it. The pager reports the page it settled on, so the dots follow a swipe and a
     * restored page alike.
     */
    private fun bindPageIndicator(indicator: ComposeView, pager: ViewPager2) {
        val pageCount = pager.adapter?.itemCount ?: 0
        val selectedPage = mutableIntStateOf(pager.currentItem)
        pager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    selectedPage.intValue = position
                }
            },
        )
        indicator.setContent {
            AppTheme {
                PagerDotsIndicator(
                    pageCount = pageCount,
                    selectedPage = selectedPage.intValue,
                    onPageClick = { page -> pager.setCurrentItem(page, true) },
                )
            }
        }
    }

    /**
     * Keeps the ranking row as tall as its tallest card.
     *
     * The ranking cards are not the same height: a period with four symbols or more shows the ranking grid and a
     * thinner period shows only the guide card. A row that followed the page on screen would move everything under it
     * every time it was paged, so the row keeps the room of the tallest card its pages need — measured from the cards
     * themselves, because their height follows the font setting.
     */
    private fun ViewPager2.keepTallestPageHeight() {
        viewTreeObserver.addOnGlobalLayoutListener(
            object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    val tallest = tallestPageHeight()
                    if (tallest <= 0 || tallest == layoutParams.height) return
                    post { updateLayoutParams { height = tallest } }
                }
            },
        )
    }

    private fun ViewPager2.tallestPageHeight(): Int {
        val pageWidth = width - paddingStart - paddingEnd
        val pages = getChildAt(0) as? RecyclerView ?: return 0
        if (pageWidth <= 0 || pages.childCount == 0) return 0
        val widthSpec = View.MeasureSpec.makeMeasureSpec(pageWidth, View.MeasureSpec.EXACTLY)
        return (0 until pages.childCount).maxOf { index ->
            pages.getChildAt(index).run {
                // The pager's own height would cap a card that grew, so each page is asked for its natural height.
                measure(widthSpec, View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
                measuredHeight
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.run {
        }

        lifecycleScope.launch {
            showProgressContainer()
            binding.run {
                dailySymbolFragment.updateDailySymbol()

                if (isHighLightCallbackDone) hideProgressContainer()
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
}

/** The room the dots under a card take: their 24dp touch target and 4dp of padding above and below it. */
private const val INDICATOR_HEIGHT = 32F
