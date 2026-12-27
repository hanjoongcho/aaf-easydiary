package me.blog.korn123.easydiary.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.zhpan.bannerview.BannerViewPager
import com.zhpan.bannerview.constants.IndicatorGravity
import com.zhpan.bannerview.constants.PageStyle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.adapters.HistoryAdapter
import me.blog.korn123.easydiary.databinding.FragmentPhotoHighlightBinding
import me.blog.korn123.easydiary.domain.model.History
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.spToPixelFloatValue
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.PhotoHighlightConstants
import me.blog.korn123.easydiary.helper.PhotoHighlightState
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.views.FigureIndicatorView

@AndroidEntryPoint
class PhotoHighlightFragment : Fragment() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private lateinit var binding: FragmentPhotoHighlightBinding
    private lateinit var bannerHistory: BannerViewPager<History>
    var togglePhotoHighlightCallback: ((isVisible: Boolean) -> Unit)? = null
        set(value) {
            field = value
            // The Compose card attaches this callback in onUpdate, which can land after the first observePhotoHighlight()
            // emission (showHistory()/initDefaultSettings()). photoHighlightState is a StateFlow that does not re-emit
            // the same value, so a dropped invoke would leave the main screen's banner visibility stale (issue #497).
            // context is null while the callback is assigned before attach (DiaryMainActivity, DashboardActivity);
            // those fragments still report through their first emission.
            if (value != null && context != null) {
                value(isEnabledPhotoHighlight && historyItems.isNotEmpty())
            }
        }

    /** The items on screen, read by the page listeners so a list that was replaced cannot be indexed out of range. */
    private var historyItems: List<History> = emptyList()

    /** The page listeners are registered once for the lifetime of this view, not once per emission. */
    private var pageCallbacksRegistered = false

    /** The banner already holds [historyItems]; re-creating it for the same items would reset the page to 0 on resume. */
    private var isBannerCreated = false

    // Use viewModels() to scoping ViewModel for diary operations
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
        binding = FragmentPhotoHighlightBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        setupHistory()
        observePhotoHighlight()
    }

    private val isEnabledPhotoHighlight: Boolean
        get() {
            val isDashboard = arguments?.getBoolean(PhotoHighlightConstants.IS_DASHBOARD) ?: false
            return if (isDashboard) config.enablePhotoHighlightInDashboard else config.enablePhotoHighlightInDiaryMain
        }

    override fun onResume() {
        super.onResume()
        if (isEnabledPhotoHighlight) {
            diaryViewModel.updatePhotoHighlightIfNeeded()
        } else {
            initDefaultSettings()
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
    private fun setupHistory() {
        // A new banner view starts without listeners, whatever an earlier view of this fragment registered.
        pageCallbacksRegistered = false
        isBannerCreated = false
        bannerHistory =
            (binding.bannerHistory as BannerViewPager<History>).apply {
                registerLifecycleObserver(lifecycle)
                adapter = HistoryAdapter()
                setAutoPlay(arguments?.getBoolean(PhotoHighlightConstants.AUTO_PLAY) ?: false)
                setInterval(3000)
                setScrollDuration(1000)
                setPageMargin(requireContext().dpToPixel(arguments?.getFloat(PhotoHighlightConstants.PAGE_MARGIN) ?: 10F))
                setPageStyle(arguments?.getInt(PhotoHighlightConstants.PAGE_STYLE) ?: PageStyle.MULTI_PAGE_SCALE)
                setRevealWidth(requireContext().dpToPixel(arguments?.getFloat(PhotoHighlightConstants.REVEAL_WIDTH) ?: 10F))
                FigureIndicatorView(requireContext()).apply {
                    setRadius(resources.getDimensionPixelOffset(R.dimen.dp_18))
                    setTextSize(requireContext().spToPixelFloatValue(12F).toInt())
                    setBackgroundColor(config.primaryColor)
                    setIndicatorGravity(IndicatorGravity.END)
                    setIndicatorView(this)
                }
            }
    }

    private fun observePhotoHighlight() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                diaryViewModel.photoHighlightState.collect { state ->
                    if (!isEnabledPhotoHighlight) {
                        initDefaultSettings()
                        return@collect
                    }

                    // Only a finished scan speaks for the banner: a running one leaves what is on screen alone, and an
                    // empty result is a result — it closes the banner instead of leaving the dashboard's loading
                    // screen and the main screen's banner band waiting for a scan that already ended (issue #399).
                    val items = (state as? PhotoHighlightState.Ready)?.items ?: return@collect
                    if (items.isEmpty()) {
                        initDefaultSettings()
                    } else {
                        showHistory(items)
                    }
                }
            }
        }
    }

    private fun showHistory(items: List<History>) {
        val isSameItems = isBannerCreated && historyItems == items
        historyItems = items
        togglePhotoHighlightCallback?.invoke(true)
        binding.layoutBannerContainer.visibility = View.VISIBLE
        if (isSameItems) return
        bannerHistory.run {
            if (!pageCallbacksRegistered) {
                // A page that is no longer in the list — the banner was refreshed while it was showing — opens
                // nothing rather than throwing on a list it does not belong to.
                setOnPageClickListener { _, position ->
                    historyItems.getOrNull(position)?.let { historyItem ->
                        TransitionHelper.startActivityWithTransition(
                            requireActivity(),
                            Intent(requireContext(), DiaryReadingActivity::class.java).apply {
                                putExtra(DIARY_SEQUENCE, historyItem.sequence)
                            },
                        )
                    }
                }
                registerOnPageChangeCallback(
                    object : ViewPager2.OnPageChangeCallback() {
                        override fun onPageSelected(position: Int) {
                            super.onPageSelected(position)
                            historyItems.getOrNull(position)?.let { binding.textDescription.text = it.historyTag }
                        }
                    },
                )
                pageCallbacksRegistered = true
            }
            create(items)
        }
        isBannerCreated = true
        binding.textDescription.text = items.first().historyTag
    }

    private fun initDefaultSettings() {
        historyItems = emptyList()
        isBannerCreated = false
        togglePhotoHighlightCallback?.invoke(false)
        binding.run {
            layoutBannerContainer.visibility = View.GONE
            bannerHistory.refreshData(mutableListOf<History>())
        }
    }
}
