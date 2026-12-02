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
import me.blog.korn123.easydiary.databinding.FragmentSymbolBarchartBinding
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.statistics.SymbolChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.SymbolUsageChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * The all-symbol chart of the statistics screen, beside the writing time chart and the two top ten charts.
 *
 * The chart used to be an MPAndroidChart bar chart, which pushed one tilted label per symbol onto a single x-axis:
 * with dozens of symbols the labels overlapped and the count of a bar was only readable through the marker
 * balloon. The fragment is now the same shell the tag chart uses, a [FixedCardView] with a ComposeView, and the
 * drawing is [SymbolUsageChart]: one row per symbol with its rank, its icon, its name and the exact number of
 * entries that carry it.
 *
 * It fills the chart area of [StatisticsActivity], or sits in a dashboard card with the chart title the dashboard
 * hands it and an icon that opens the chart on the whole screen. The dashboard card is 500dp high, so there only
 * the rows that fit are listed; the statistics screen opens the chart without a title and scrolls through every
 * symbol.
 */
@AndroidEntryPoint
class SymbolBarChartFragment : Fragment() {
    private lateinit var binding: FragmentSymbolBarchartBinding
    private val symbolChartViewModel: SymbolChartViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentSymbolBarchartBinding.inflate(inflater, container, false)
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
                val uiState by symbolChartViewModel.uiState.collectAsStateWithLifecycle()
                SymbolUsageChart(uiState = uiState, isDashboardMode = isDashboardMode)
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
                                StatisticsConstants.MODE_SINGLE_BAR_CHART_SYMBOL,
                            ),
                    )
                }, 300)
            }
        }
    }
}
