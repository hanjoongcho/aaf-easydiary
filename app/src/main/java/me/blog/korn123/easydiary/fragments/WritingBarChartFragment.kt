package me.blog.korn123.easydiary.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.StatisticsActivity
import me.blog.korn123.easydiary.databinding.FragmentWritingBarchartBinding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.statistics.WritingChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.WritingTimeChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * The writing time chart of the statistics screen, beside the two symbol charts and the tag chart.
 *
 * The chart used to be an MPAndroidChart bar chart of eight three-hour ranges with tilted labels, which read as
 * eight separate numbers instead of the rhythm of a day. The fragment is now the same shell the tag chart uses, a
 * [FixedCardView] with a ComposeView, and the drawing is [WritingTimeChart]: one line over the twenty-four hours of
 * the day, filled under it, with the hour the most entries were written in stated above it and any hour of the line
 * readable by tapping or dragging it. On a tall card the same chart keeps the line at the proportion its width
 * gives it and states the day in four segments under it, so the line is not stretched down the whole height.
 *
 * It fills the chart area of [StatisticsActivity], or sits in a dashboard card with the chart title the dashboard
 * hands it and an icon that opens the chart on the whole screen. The dashboard card is 500dp high, so there the
 * chart keeps a tighter margin around its axis labels; the statistics screen opens the chart without a title.
 */
@AndroidEntryPoint
class WritingBarChartFragment : Fragment() {
    private lateinit var binding: FragmentWritingBarchartBinding
    private val writingChartViewModel: WritingChartViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentWritingBarchartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        applyChartTitle(view)
        val isDashboardMode = arguments?.getString(ChartConstants.CHART_TITLE) != null
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            AppTheme {
                val uiState by writingChartViewModel.uiState.collectAsStateWithLifecycle()
                WritingTimeChart(uiState = uiState, isDashboardMode = isDashboardMode)
            }
        }
    }

    /**
     * Shows the title a dashboard card passes in and the icon that opens the chart on the whole screen. A chart
     * opened from the statistics screen itself passes no title and fills the chart area without the card's
     * padding, the way the other charts do.
     */
    private fun applyChartTitle(view: View) {
        val title = arguments?.getString(ChartConstants.CHART_TITLE)
        if (title == null) {
            (view as? FixedCardView)?.run {
                fixedAppcompatPadding = false
                radius = 0f
            }
            return
        }

        binding.chartTitle.run {
            text = title
            visibility = View.VISIBLE
        }
        view.findViewById<ImageView>(R.id.image_expend_chart)?.run {
            visibility = View.VISIBLE
            requireActivity().updateDrawableColorInnerCardView(this, requireContext().config.textColor)
            setOnClickListener { expandIcon ->
                expandIcon.postDelayed({
                    TransitionHelper.startActivityWithTransition(
                        requireActivity(),
                        Intent(requireActivity(), StatisticsActivity::class.java)
                            .putExtra(
                                StatisticsConstants.CHART_MODE,
                                StatisticsConstants.MODE_SINGLE_BAR_CHART_WRITING,
                            ),
                    )
                }, 300)
            }
        }
    }
}
