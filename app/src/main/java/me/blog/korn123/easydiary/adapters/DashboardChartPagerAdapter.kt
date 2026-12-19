package me.blog.korn123.easydiary.adapters

import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zhpan.bannerview.BaseBannerAdapter
import com.zhpan.bannerview.BaseViewHolder
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.FragmentWeightLineChartBinding
import me.blog.korn123.easydiary.domain.model.WeightChartMode
import me.blog.korn123.easydiary.extensions.applyDashboardCardStyle
import me.blog.korn123.easydiary.extensions.fillPagerPage
import me.blog.korn123.easydiary.helper.DAILY_SCALE
import me.blog.korn123.easydiary.helper.StatisticsConstants
import me.blog.korn123.easydiary.presentation.statistics.ChartCardShell
import me.blog.korn123.easydiary.presentation.statistics.SymbolChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.TagTopTenChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.WeightChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.WritingChartViewModel
import me.blog.korn123.easydiary.presentation.statistics.components.SymbolUsageChart
import me.blog.korn123.easydiary.presentation.statistics.components.TagTopTenChart
import me.blog.korn123.easydiary.presentation.statistics.components.WeightLineChart
import me.blog.korn123.easydiary.presentation.statistics.components.WritingTimeChart
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.views.FixedCardView

/**
 * One card of the dashboard's statistics row: the chart it draws, the title the card states, and the chart the icon on
 * the card opens on the whole screen.
 */
sealed class DashboardChartCard(
    val title: String,
    val chartMode: String,
    val layoutId: Int,
) {
    class Writing(title: String) : DashboardChartCard(title, StatisticsConstants.MODE_SINGLE_BAR_CHART_WRITING, R.layout.fragment_writing_barchart)

    class Symbol(title: String) : DashboardChartCard(title, StatisticsConstants.MODE_SINGLE_BAR_CHART_SYMBOL, R.layout.fragment_symbol_barchart)

    class Tags(title: String) : DashboardChartCard(title, StatisticsConstants.MODE_SINGLE_HORIZONTAL_BAR_CHART_TAG, R.layout.fragment_tag_horizontal_barchart)

    class Weight(title: String) : DashboardChartCard(title, StatisticsConstants.MODE_SINGLE_LINE_CHART_WEIGHT, R.layout.fragment_weight_line_chart)
}

/**
 * The two options of the weight card — one point per entry or the monthly averages of a year, and whether the area
 * under the line is filled — held by the dashboard so a card that is paged away and back, or a rotation, does not put
 * the chart back to its defaults. They are Compose state, so the chart is redrawn when either changes.
 */
class WeightChartOptions {
    var mode by mutableStateOf(WeightChartMode.ENTRY)
    var drawFill by mutableStateOf(true)
}

/**
 * The statistics row of the dashboard: the chart cards as pages of one `BannerViewPager`, the way the diary cards
 * above them page.
 *
 * The row used to be a `HorizontalScrollView` of cards side by side, which came to rest wherever a finger left it with
 * two of them half cut off, and every card was a fragment the activity replaced into a container. A card is a page
 * bound by the pager now; the card's own layout, title, expand icon and options are the ones the card always had, the
 * drawing is the same Compose chart the statistics screen shows, and the card styling the activity applies to its own
 * views is applied here as well, because a page bound after `EasyDiaryActivity.onResume()` — or one the pager keeps
 * and binds again — would otherwise fall back to the layout's colors.
 */
class DashboardChartPagerAdapter(
    private val activity: FragmentActivity,
    private val writingChartViewModel: WritingChartViewModel,
    private val symbolChartViewModel: SymbolChartViewModel,
    private val tagTopTenChartViewModel: TagTopTenChartViewModel,
    private val weightChartViewModel: WeightChartViewModel,
    private val weightChartOptions: WeightChartOptions,
    val cards: List<DashboardChartCard>,
) : BaseBannerAdapter<DashboardChartCard>() {
    override fun getViewType(position: Int): Int = position

    override fun getLayoutId(viewType: Int): Int = cards[viewType].layoutId

    /** A chart card is a page of the row, so it fills the page area rather than its own content. */
    override fun createViewHolder(
        parent: ViewGroup,
        itemView: View,
        viewType: Int,
    ): BaseViewHolder<DashboardChartCard> {
        itemView.fillPagerPage()
        return super.createViewHolder(parent, itemView, viewType)
    }

    override fun bindData(
        holder: BaseViewHolder<DashboardChartCard>,
        data: DashboardChartCard,
        position: Int,
        pageSize: Int,
    ) {
        val itemView = holder.itemView
        (itemView as? FixedCardView)?.run {
            // The card fills its page the way a photo highlight page does, so the pager's reveal width and page
            // margin alone set the gap at the card's edges. The dashboard card style's appcompat padding — the room
            // it reserves for the shadow and the 3dp margins it adds — would inset the card inside its page and widen
            // that gap, so the card turns it off before the style is applied.
            fixedAppcompatPadding = false
            useCompatPadding = false
            applyDashboardCardStyle()
        }
        val shell = ChartCardShell(activity, itemView, data.title, data.chartMode)
        when (data) {
            is DashboardChartCard.Weight -> {
                bindWeightOptions(itemView)
                shell.bind(
                    onTitleShown = {
                        itemView.findViewById<android.widget.ImageView>(R.id.image_weight_symbol)?.run {
                            visibility = View.VISIBLE
                            FlavorUtils.initWeatherView(activity, this, DAILY_SCALE)
                        }
                    },
                )
            }

            else -> shell.bind()
        }

        val composeView = itemView.findViewById<ComposeView>(R.id.composeView)
        // A page the pager keeps is bound again as it comes back; its chart keeps the composition it was drawn with
        // instead of being built again for the same card.
        if (composeView.tag == null) {
            composeView.tag = data
            composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            composeView.setContent {
                AppTheme {
                    when (data) {
                        is DashboardChartCard.Writing -> {
                            val uiState by writingChartViewModel.uiState.collectAsStateWithLifecycle()
                            WritingTimeChart(uiState = uiState, isDashboardMode = true)
                        }

                        is DashboardChartCard.Symbol -> {
                            val uiState by symbolChartViewModel.uiState.collectAsStateWithLifecycle()
                            SymbolUsageChart(uiState = uiState, isDashboardMode = true)
                        }

                        is DashboardChartCard.Tags -> {
                            val uiState by tagTopTenChartViewModel.uiState.collectAsStateWithLifecycle()
                            TagTopTenChart(uiState = uiState, isDashboardMode = true)
                        }

                        is DashboardChartCard.Weight -> {
                            val uiState by weightChartViewModel.uiState.collectAsStateWithLifecycle()
                            WeightLineChart(
                                uiState = uiState,
                                mode = weightChartOptions.mode,
                                drawFill = weightChartOptions.drawFill,
                                isDashboardMode = true,
                            )
                        }
                    }
                }
            }
        }
    }

    /** Wires the weight card's radio group and checkbox to the options the chart is drawn with. */
    private fun bindWeightOptions(itemView: View) {
        val binding = FragmentWeightLineChartBinding.bind(itemView)
        binding.radioGroupChartOption.check(
            if (weightChartOptions.mode == WeightChartMode.MONTHLY) R.id.radio_button_option_b else R.id.radio_button_option_a,
        )
        binding.radioGroupChartOption.setOnCheckedChangeListener { _, checkedId ->
            weightChartOptions.mode = if (checkedId == R.id.radio_button_option_b) WeightChartMode.MONTHLY else WeightChartMode.ENTRY
        }

        binding.checkOptionsFill.run {
            isChecked = weightChartOptions.drawFill
            setOnCheckedChangeListener { _, checked -> weightChartOptions.drawFill = checked }
        }
    }
}
