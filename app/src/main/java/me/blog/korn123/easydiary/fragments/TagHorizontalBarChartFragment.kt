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
import me.blog.korn123.easydiary.databinding.FragmentTagHorizontalBarchartBinding
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.presentation.statistics.ChartCardShell
import me.blog.korn123.easydiary.presentation.statistics.TagTopTenChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.TagTopTenChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * The tag chart of the statistics screen (issue #270), the fourth chart next to the writing time and the two
 * symbol charts.
 *
 * The fragment is the shell the other charts use: it fills the chart area of
 * [me.blog.korn123.easydiary.activities.StatisticsActivity], or sits in a dashboard card with the chart title the
 * dashboard hands it and an icon that opens the chart on the whole screen. The drawing itself is [TagTopTenChart],
 * Compose as new UI of this app is, so a long tag name is shortened inside its own row instead of being pushed into an
 * axis label.
 *
 * A card of the dashboard is 500dp high and loses the title's room off that, which is not enough for the ring and
 * ten full rows under it, so the title the dashboard passes is also how the chart is told to draw its compact
 * legend: the statistics screen itself opens the chart without a title and keeps the full rows.
 */
@AndroidEntryPoint
class TagHorizontalBarChartFragment : Fragment() {
    private lateinit var binding: FragmentTagHorizontalBarchartBinding
    private val tagTopTenChartViewModel: TagTopTenChartViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentTagHorizontalBarchartBinding.inflate(inflater, container, false)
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
                StatisticsConstants.MODE_SINGLE_HORIZONTAL_BAR_CHART_TAG,
            ).apply { bind() }
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            AppTheme {
                val uiState by tagTopTenChartViewModel.uiState.collectAsStateWithLifecycle()
                TagTopTenChart(uiState = uiState, isDashboardMode = shell.isOnDashboard)
            }
        }
    }
}
