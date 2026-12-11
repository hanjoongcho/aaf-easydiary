package me.blog.korn123.easydiary.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.StatisticsActivity
import me.blog.korn123.easydiary.databinding.FragmentWeightLineChartBinding
import me.blog.korn123.easydiary.domain.model.WeightChartMode
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.updateDrawableColorInnerCardView
import me.blog.korn123.easydiary.helper.ChartConstants
import me.blog.korn123.easydiary.helper.DAILY_SCALE
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.statistics.WeightChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.WeightLineChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * The weight chart of the statistics screen, which is opened as a developer option.
 *
 * The chart used to be an MPAndroidChart line chart hosted in this fragment; it is now [WeightLineChart], Compose as
 * the other three charts of the screen, and the fragment is the same shell they use: a [FixedCardView] with a
 * ComposeView. The card's two options — one point per entry or the monthly averages of a year, and whether the area
 * under the line is filled — stay on the card as the radio buttons and the checkbox they have always been, and they
 * are handed to the chart as its state, so choosing one redraws the same entries instead of reading the database
 * again.
 *
 * It fills the chart area of [StatisticsActivity], or sits in a dashboard card with the chart title the dashboard
 * hands it, the weight symbol as today's weather and an icon that opens the chart on the whole screen.
 */
@AndroidEntryPoint
class WeightLineChartFragment : Fragment() {
    private lateinit var binding: FragmentWeightLineChartBinding
    private val weightChartViewModel: WeightChartViewModel by viewModels()

    /** The way the card's options read the entries, which the chart is drawn with. */
    private var chartMode by mutableStateOf(WeightChartMode.ENTRY)

    /** Whether the area under the line is filled, which the card's `Draw Fill` checkbox asks for. */
    private var drawFill by mutableStateOf(true)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentWeightLineChartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        restoreOptions(savedInstanceState)
        applyChartTitle(view)
        bindOptions()

        val isDashboardMode = arguments?.getString(ChartConstants.CHART_TITLE) != null
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            AppTheme {
                val uiState by weightChartViewModel.uiState.collectAsStateWithLifecycle()
                WeightLineChart(
                    uiState = uiState,
                    mode = chartMode,
                    drawFill = drawFill,
                    isDashboardMode = isDashboardMode,
                )
            }
        }
    }

    /**
     * The two options survive a rotation with the fragment instead of falling back to `Option A`: the radio group and
     * the checkbox restore what they were checked with, and the chart has to be told the same values it draws.
     */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_CHART_MODE, chartMode.name)
        outState.putBoolean(KEY_DRAW_FILL, drawFill)
    }

    private fun restoreOptions(savedInstanceState: Bundle?) {
        chartMode =
            savedInstanceState
                ?.getString(KEY_CHART_MODE)
                ?.let { name -> WeightChartMode.entries.firstOrNull { mode -> mode.name == name } }
                ?: WeightChartMode.ENTRY
        drawFill = savedInstanceState?.getBoolean(KEY_DRAW_FILL, true) ?: true
    }

    /**
     * Shows the title a dashboard card passes in, the weight symbol as today's weather and the icon that opens the
     * chart on the whole screen. A chart opened from the statistics screen itself passes no title and fills the chart
     * area without the card's padding, the way the other charts do.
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
        view.findViewById<ImageView>(R.id.image_weight_symbol)?.run {
            visibility = View.VISIBLE
            FlavorUtils.initWeatherView(requireActivity(), this, DAILY_SCALE)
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
                                StatisticsConstants.MODE_SINGLE_LINE_CHART_WEIGHT,
                            ),
                    )
                }, 300)
            }
        }
    }

    /** Wires the card's radio group and checkbox to the state the chart is drawn with. */
    private fun bindOptions() {
        binding.radioGroupChartOption.check(
            if (chartMode == WeightChartMode.MONTHLY) R.id.radio_button_option_b else R.id.radio_button_option_a,
        )
        binding.radioGroupChartOption.setOnCheckedChangeListener { _, checkedId ->
            chartMode = if (checkedId == R.id.radio_button_option_b) WeightChartMode.MONTHLY else WeightChartMode.ENTRY
        }

        binding.checkOptionsFill.run {
            isChecked = drawFill
            setTextColor(requireContext().config.textColor)
            setOnCheckedChangeListener { _, checked -> drawFill = checked }
        }
    }

    companion object {
        private const val KEY_CHART_MODE = "chart_mode"
        private const val KEY_DRAW_FILL = "draw_fill"
    }
}
