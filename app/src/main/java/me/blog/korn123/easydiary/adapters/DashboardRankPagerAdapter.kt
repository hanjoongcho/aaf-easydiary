package me.blog.korn123.easydiary.adapters

import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.zhpan.bannerview.BaseBannerAdapter
import com.zhpan.bannerview.BaseViewHolder
import kotlinx.coroutines.launch
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.FragmentDashboardRankBinding
import me.blog.korn123.easydiary.extensions.applyDashboardCardStyle
import me.blog.korn123.easydiary.extensions.fillPagerPage
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.helper.DashboardConstants
import me.blog.korn123.easydiary.presentation.diary.DiaryViewModel
import me.blog.korn123.easydiary.utils.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar

/**
 * The ranking row of the dashboard: one card for each period of the symbol ranking, paged one at a time the way the
 * diary cards above them are (`BannerViewPager`).
 *
 * The row used to be a `HorizontalScrollView` of three cards side by side, which came to rest wherever a finger left
 * it with two of them half cut off; the card itself is still the layout the row used to replace `DashBoardRankFragment`
 * into, and the period each page ranks is the page's data. A card is bound by the pager rather than by a fragment, so
 * the card styling the activity applies to its own views is applied here as well — a page built after
 * `EasyDiaryActivity.onResume()`, or one the pager keeps and binds again, then looks like every other card.
 */
class DashboardRankPagerAdapter(
    private val activity: FragmentActivity,
    private val diaryViewModel: DiaryViewModel,
    val modes: List<String>,
) : BaseBannerAdapter<String>() {
    override fun getLayoutId(viewType: Int): Int = R.layout.fragment_dashboard_rank

    /** A ranking card is a page of the row, so it fills the page area rather than its own content. */
    override fun createViewHolder(
        parent: ViewGroup,
        itemView: View,
        viewType: Int,
    ): BaseViewHolder<String> {
        itemView.fillPagerPage()
        return super.createViewHolder(parent, itemView, viewType)
    }

    override fun bindData(
        holder: BaseViewHolder<String>,
        data: String,
        position: Int,
        pageSize: Int,
    ) {
        val binding = FragmentDashboardRankBinding.bind(holder.itemView)
        binding.root.applyDashboardCardStyle()
        // A page the pager binds after the activity's own `initTextSize` walk, or binds again as it comes back,
        // reads the font size setting here so the ranking card never falls back to the layout's fixed sizes (#615).
        activity.initTextSize(binding.root)
        bindPeriod(binding, data)
    }

    /**
     * States the period and fills the four symbols its entries were written with the most, the way the card has always
     * drawn them: the guide card while the period has three symbols or fewer, the ranking grid otherwise.
     */
    private fun bindPeriod(
        binding: FragmentDashboardRankBinding,
        mode: String,
    ) {
        val symbolMap = FlavorUtils.getDiarySymbolMap(activity)
        activity.lifecycleScope.launch {
            val sortedMap =
                when (mode) {
                    DashboardConstants.MODE_LAST_MONTH -> {
                        val calendar = Calendar.getInstance()
                        val endMillis = calendar.timeInMillis
                        calendar.add(Calendar.DATE, -30)
                        val startMillis = calendar.timeInMillis
                        binding.dashboardTitle.text = activity.getString(R.string.dashboard_title_last_month)
                        binding.diaryCount.text = diaryViewModel.findDiary(null, true, startMillis, endMillis).size.toString()
                        binding.period.text = periodInfo(startMillis, endMillis)
                        diaryViewModel.getSymbolUsedCountMap(true, startMillis, endMillis)
                    }

                    DashboardConstants.MODE_LAST_WEEK -> {
                        val calendar = Calendar.getInstance()
                        val endMillis = calendar.timeInMillis
                        calendar.add(Calendar.DATE, -7)
                        val startMillis = calendar.timeInMillis
                        binding.dashboardTitle.text = activity.getString(R.string.dashboard_title_last_week)
                        binding.diaryCount.text = diaryViewModel.findDiary(null, true, startMillis, endMillis).size.toString()
                        binding.period.text = periodInfo(startMillis, endMillis)
                        diaryViewModel.getSymbolUsedCountMap(true, startMillis, endMillis)
                    }

                    else -> {
                        val firstDiary = diaryViewModel.findFirstDiary()
                        val endMillis = System.currentTimeMillis()
                        val startMillis = firstDiary?.currentTimeMillis ?: endMillis
                        binding.dashboardTitle.text = activity.getString(R.string.dashboard_title_lifetime)
                        binding.diaryCount.text = "${diaryViewModel.getDiaryCount()}"
                        binding.period.text = periodInfo(startMillis, endMillis)
                        diaryViewModel.getSymbolUsedCountMap(true)
                    }
                }

            if (sortedMap.entries.size > 3) {
                binding.rankingCard.visibility = View.VISIBLE
                binding.guideCard.visibility = View.GONE
                sortedMap.entries.forEachIndexed { index, entry ->
                    when (index) {
                        0 -> showRank(activity, binding.symbolRank1, binding.descriptionRank1, binding.countRank1, entry.key, entry.value, symbolMap)
                        1 -> showRank(activity, binding.symbolRank2, binding.descriptionRank2, binding.countRank2, entry.key, entry.value, symbolMap)
                        2 -> showRank(activity, binding.symbolRank3, binding.descriptionRank3, binding.countRank3, entry.key, entry.value, symbolMap)
                        3 -> showRank(activity, binding.symbolRank4, binding.descriptionRank4, binding.countRank4, entry.key, entry.value, symbolMap)
                    }
                }
            }
        }
    }

    private fun periodInfo(
        startMillis: Long,
        endMillis: Long,
    ): String {
        val startDate = DateUtils.getDateStringFromTimeMillis(startMillis, SimpleDateFormat.MEDIUM)
        val endDate = DateUtils.getDateStringFromTimeMillis(endMillis, SimpleDateFormat.MEDIUM)
        return "$startDate - $endDate"
    }

    private fun showRank(
        activity: FragmentActivity,
        symbolView: android.widget.ImageView,
        descriptionView: android.widget.TextView,
        countView: android.widget.TextView,
        symbolSequence: Int,
        count: Int,
        symbolMap: Map<Int, String>,
    ) {
        FlavorUtils.initWeatherView(activity, symbolView, symbolSequence)
        descriptionView.text = symbolMap[symbolSequence]
        countView.text = "$count"
    }
}
