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
import me.blog.korn123.easydiary.databinding.FragmentSymbolBarchartBinding
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.presentation.statistics.ChartCardShell
import me.blog.korn123.easydiary.presentation.statistics.SymbolChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.SymbolUsageChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * The all-symbol chart of the statistics screen, beside the writing time chart and the two top ten charts.
 *
 * The chart used to be an MPAndroidChart bar chart, which pushed one tilted label per symbol onto a single x-axis:
 * with dozens of symbols the labels overlapped and the count of a bar was only readable through the marker
 * balloon. The fragment is now the same shell the tag chart uses, a [me.blog.korn123.easydiary.views.FixedCardView]
 * with a ComposeView, and the drawing is [SymbolUsageChart]: one row per symbol with its rank, its icon, its name and
 * the exact number of entries that carry it.
 *
 * It fills the chart area of [me.blog.korn123.easydiary.activities.StatisticsActivity], or sits in a dashboard card
 * with the chart title the dashboard hands it and an icon that opens the chart on the whole screen. The dashboard card
 * is 500dp high, so there only the rows that fit are listed; the statistics screen opens the chart without a title and
 * scrolls through every symbol.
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
        val shell =
            ChartCardShell(
                requireActivity(),
                view,
                arguments?.getString(ChartConstants.CHART_TITLE),
                StatisticsConstants.MODE_SINGLE_BAR_CHART_SYMBOL,
            ).apply { bind() }
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            AppTheme {
                val uiState by symbolChartViewModel.uiState.collectAsStateWithLifecycle()
                SymbolUsageChart(uiState = uiState, isDashboardMode = shell.isOnDashboard)
            }
        }
    }
}
