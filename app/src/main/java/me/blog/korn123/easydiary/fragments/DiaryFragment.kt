package me.blog.korn123.easydiary.fragments

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import com.zhpan.bannerview.BannerViewPager
import com.zhpan.bannerview.constants.IndicatorGravity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.adapters.DiaryDashboardItemAdapter
import me.blog.korn123.easydiary.databinding.FragmentDiaryBinding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.requestPageMeasure
import me.blog.korn123.easydiary.extensions.spToPixelFloatValue
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DiaryComponentConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.views.FigureIndicatorView
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain

@AndroidEntryPoint
class DiaryFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentDiaryBinding
    private lateinit var bannerDiary: BannerViewPager<DiaryDomain>
    private var diaryList: ArrayList<DiaryDomain> = arrayListOf()
    private val diaryViewModel: DiaryViewModel by viewModels()

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentDiaryBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)

        binding.textTitle.text =
            when (arguments?.getString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_PREVIOUS_100)) {
                DiaryComponentConstants.MODE_TASK_TODO -> getString(R.string.dashboard_mode_open_task)
                DiaryComponentConstants.MODE_TASK_DOING -> getString(R.string.dashboard_mode_doing)
                DiaryComponentConstants.MODE_TASK_DONE -> getString(R.string.dashboard_mode_closed_task)
                DiaryComponentConstants.MODE_TASK_CANCEL -> getString(R.string.dashboard_mode_cancel)
                DiaryComponentConstants.MODE_FUTURE -> getString(R.string.dashboard_mode_future)
                DiaryComponentConstants.MODE_ON_THIS_DAY -> getString(R.string.dashboard_mode_on_this_day)
                else -> getString(R.string.dashboard_mode_previous_100)
            }
        setupDiary()
    }

    override fun onResume() {
        super.onResume()
        Handler(Looper.getMainLooper()).postDelayed({ updateDiary() }, 300)
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private fun setupDiary() {
        bannerDiary =
            (binding.bannerViewPagerDiary as BannerViewPager<DiaryDomain>).apply {
                registerLifecycleObserver(lifecycle)
                adapter = DiaryDashboardItemAdapter(requireActivity())
                setAutoPlay(false)
                setInterval(3000)
                setScrollDuration(1000)
                // The photo highlight banner at the top of the dashboard shows the cards before and after the one on
                // screen at both edges, so the first and last diary cards can be reached both ways in the loop.
                setPageMargin(requireContext().dpToPixel(5F))
                // No scale transformer: the multi page style shrinks the neighbouring pages to 0.85 and leaves the
                // card on screen shrunk when the page views are rebound. The cards stay full size and only the
                // reveal width narrows them, the way the other rows of the dashboard page.
                removeDefaultPageTransformer()
                setRevealWidth(requireContext().dpToPixel(14F), requireContext().dpToPixel(14F))
                // Keep both neighbouring pages laid out, so the cards before and after the one on screen are drawn at
                // the edges.
                setOffScreenPageLimit(1)

                FigureIndicatorView(requireContext()).apply {
                    setTextSize(requireContext().spToPixelFloatValue(12F).toInt())
                    setBackgroundColor(config.primaryColor)
                    setIndicatorGravity(IndicatorGravity.END)
                    setIndicatorView(this)
                }

                setOnPageClickListener { _, position ->
                    // A page view can still be on screen for a moment after the list it belongs to has been
                    // replaced, so hold the tap instead of reading the position without a bound check.
                    val diary = diaryList.getOrNull(position) ?: return@setOnPageClickListener
                    TransitionHelper.startActivityWithTransition(
                        requireActivity(),
                        Intent(requireContext(), DiaryReadingActivity::class.java).apply {
                            putExtra(DIARY_SEQUENCE, diary.diaryId)
                            putExtra(DiaryComponentConstants.MODE_FLAG, arguments?.getString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_PREVIOUS_100))
                        },
                    )
                }
                // The diary cards differ in height and content size, and ViewPager2 keeps the measured size of the
                // first bound page for the others. Measure the pages again once the swipe settles so the pager takes
                // the height of the newly selected card. Notifying the adapter here instead (notifyDataSetChanged())
                // rebound every page and dropped the neighbouring pages at the loop edges, leaving the left card out
                // and the card on screen shrunk by the scale transformer.
                registerOnPageChangeCallback(
                    object : OnPageChangeCallback() {
                        override fun onPageSelected(position: Int) {
                            super.onPageSelected(position)
                            Handler(Looper.getMainLooper()).postDelayed({
                                if (isAdded && view != null) bannerDiary.requestPageMeasure()
                            }, 300)
                        }
                    },
                )
            }
    }

    private fun updateDiary() {
        // The delayed call from onResume() can land after the view was destroyed, and viewLifecycleOwner is
        // only readable while the view exists.
        if (view == null) return

        viewLifecycleOwner.lifecycleScope.launch {
            // applyFilter() reads the entries from the database, so it suspends. Read the result first and only
            // then replace the list of the dashboard: the page views of the banner stay on screen while the
            // query runs, and clearing diaryList up front left them tappable over an empty list, which threw
            // IndexOutOfBoundsException in the page click listener of setupDiary().
            val filteredDiaries =
                diaryViewModel.applyFilter(
                    arguments?.getString(DiaryComponentConstants.MODE_FLAG, DiaryComponentConstants.MODE_PREVIOUS_100),
                )
            if (!isAdded || view == null) return@launch

            diaryList.clear()
            diaryList.addAll(filteredDiaries)
            binding.layoutDiaryContainer.visibility = if (diaryList.isNotEmpty()) View.VISIBLE else View.GONE
            if (diaryList.isEmpty()) return@launch

            if (bannerDiary.data.isEmpty()) {
                // A pager created without data stays at position 0 where there is no page on its left, and the
                // scale transformer then draws the only page shrunk toward the right. Create the pager with the
                // loaded diaries, as PhotoHighlightFragment does, so the loop starts at a page with both
                // neighbours present.
                bannerDiary.create(diaryList)
            } else {
                // refreshData() replaces the adapter data, resets the current page and refreshes the indicator,
                // so a diary written or edited is shown as soon as the dashboard returns instead of on the next swipe.
                bannerDiary.refreshData(diaryList)
                // In loop mode the visible pages sit around position 5000 (MAX_VALUE / 2), while the adapter's
                // setData() inside refreshData() only notifies positions 0..size-1, so those bound ViewHolders
                // keep the old diary. Posting here runs right after refreshData()'s own post (FIFO), once
                // setData/resetCurrentItem/refreshIndicator have finished, and rebinds the current loop page and
                // its neighbours.
                bannerDiary.post {
                    if (isAdded && view != null) bannerDiary.adapter.notifyDataSetChanged()
                }
            }
        }
    }
}
