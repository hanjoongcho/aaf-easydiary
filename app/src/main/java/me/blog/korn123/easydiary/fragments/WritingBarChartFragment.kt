package me.blog.korn123.easydiary.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.databinding.FragmentWritingBarchartBinding
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.presentation.statistics.ChartCardShell
import me.blog.korn123.easydiary.presentation.statistics.WritingChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.WritingTimeChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * The writing time chart of the statistics screen, beside the two symbol charts and the tag chart.
 *
 * The chart used to be an MPAndroidChart bar chart of eight three-hour ranges with tilted labels, which read as
 * eight separate numbers instead of the rhythm of a day. The fragment is now the same shell the tag chart uses, a
 * [me.blog.korn123.easydiary.views.FixedCardView] with a ComposeView, and the drawing is [WritingTimeChart]: one line
 * over the twenty-four hours of the day, filled under it, with the hour the most entries were written in stated above
 * it and any hour of the line readable by tapping or dragging it. On a tall card the same chart keeps the line at the
 * proportion its width gives it and states the day in four segments under it, so the line is not stretched down the
 * whole height.
 *
 * It fills the chart area of [me.blog.korn123.easydiary.activities.StatisticsActivity], or sits in a dashboard card
 * with the chart title the dashboard hands it and an icon that opens the chart on the whole screen. The dashboard card
 * is 500dp high, so there the chart keeps a tighter margin around its axis labels; the statistics screen opens the
 * chart without a title.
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
        val shell =
            ChartCardShell(
                requireActivity(),
                view,
                arguments?.getString(ChartConstants.CHART_TITLE),
                StatisticsConstants.MODE_SINGLE_BAR_CHART_WRITING,
            ).apply { bind() }
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            AppTheme {
                val uiState by writingChartViewModel.uiState.collectAsStateWithLifecycle()
                WritingTimeChart(uiState = uiState, isDashboardMode = shell.isOnDashboard)
            }
        }
    }
}
