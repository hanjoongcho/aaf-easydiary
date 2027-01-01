package me.blog.korn123.easydiary.adapters

import android.app.Activity
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ItemDailySymbolBinding
import me.blog.korn123.easydiary.databinding.PartialDailySymbolBinding
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateCardViewPolicy
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.utils.FontUtils
import java.util.Calendar
import java.util.Locale

class DailySymbolAdapter(
    val activity: Activity,
    private val items: List<DailySymbol>,
) : RecyclerView.Adapter<DailySymbolAdapter.DailySymbolViewHolder>() {
    val map: MutableMap<String, Pair<List<Diary>, List<Diary>>> = mutableMapOf()

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): DailySymbolViewHolder = DailySymbolViewHolder(ItemDailySymbolBinding.inflate(activity.layoutInflater), activity, map)

    override fun onBindViewHolder(
        holder: DailySymbolViewHolder,
        position: Int,
    ) {
        holder.bindTo(items[position])
    }

    override fun getItemCount() = items.size

    class DailySymbolViewHolder(
        private val binding: ItemDailySymbolBinding,
        val activity: Activity,
        val map: Map<String, Pair<List<Diary>, List<Diary>>>,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            if (itemView is ViewGroup) {
                activity.run {
                    initTextSize(itemView as ViewGroup)
                    updateTextColors(itemView as ViewGroup)
                    updateAppViews(itemView as ViewGroup)
                    updateCardViewPolicy(itemView as ViewGroup)
                    FontUtils.setFontsTypeface(this, null, itemView as ViewGroup)
                }
            }
        }

        fun bindTo(dailySymbol: DailySymbol) {
            binding.dayOfMonth.text = dailySymbol.dayOfMonth
            binding.dayOfMonth.setTextColor(activity.config.textColor)
            binding.dayOfWeek.text = dailySymbol.dayOfWeekStr.uppercase(Locale.getDefault())
            binding.dayOfWeek.setTextColor(
                when (dailySymbol.dayOfWeekNum) {
                    Calendar.SATURDAY -> Color.rgb(0, 0, 139)
                    Calendar.SUNDAY -> Color.RED
                    else -> activity.config.textColor
                },
            )
            val pair = map[dailySymbol.dateString] ?: Pair(emptyList(), emptyList())

            // Group the day's diaries by symbol so a symbol used several times is drawn once with its
            // count, then order the kinds by how often they appear. Ties fall back to the earliest
            // entry of each kind so the order stays stable instead of following the query result.
            // Symbols below 1 have no drawable (FlavorUtils.initWeatherView hides them), so they are
            // left out rather than taking up a place among the five kinds.
            val symbolGroups =
                pair.first
                    .filter { it.symbolSequence > 0 }
                    .groupBy { it.symbolSequence }
                    .map { (symbolSequence, diaries) -> symbolSequence to diaries }
                    .sortedWith(
                        compareByDescending<Pair<Int, List<Diary>>> { it.second.size }
                            .thenBy { it.second.minOf { diary -> diary.currentTimeMillis } },
                    )

            when (symbolGroups.isEmpty()) {
                true -> binding.noItemMessage.visibility = View.VISIBLE
                false -> binding.noItemMessage.visibility = View.GONE
            }

            binding.symbolFlexbox.removeAllViews()
            symbolGroups.take(MAX_SYMBOL_KIND_COUNT).forEach { (symbolSequence, diaries) ->
                // Inflated against the flexbox so the chip keeps its own margin (dashboard_inner_card_margin); an
                // inner card has no compat padding or card policy margin of its own any more (issue #454).
                val partialDailySymbolBinding = PartialDailySymbolBinding.inflate(activity.layoutInflater, binding.symbolFlexbox, false)
                FlavorUtils.initWeatherView(activity, partialDailySymbolBinding.dailySymbol, symbolSequence)
                when (diaries.size > 1) {
                    true -> {
                        partialDailySymbolBinding.symbolCount.text =
                            activity.getString(R.string.dashboard_daily_symbol_count, diaries.size)
                        partialDailySymbolBinding.symbolCount.visibility = View.VISIBLE
                    }

                    false -> partialDailySymbolBinding.symbolCount.visibility = View.GONE
                }
                binding.symbolFlexbox.addView(partialDailySymbolBinding.root)
            }

            val overflowCount = symbolGroups.size - MAX_SYMBOL_KIND_COUNT
            when (overflowCount > 0) {
                true -> {
                    binding.symbolOverflow.text =
                        activity.getString(R.string.dashboard_daily_symbol_overflow, overflowCount)
                    binding.symbolOverflow.visibility = View.VISIBLE
                }

                false -> binding.symbolOverflow.visibility = View.GONE
            }

            // The symbol count cards are inflated into the flex box on every bind, so they are walked here as well
            // to read the font size setting (S step, issue #615).
            activity.initTextSize(binding.symbolFlexbox)
            activity.updateAppViews(binding.symbolFlexbox)
            activity.updateTextColors(binding.symbolFlexbox)
            activity.updateCardViewPolicy(binding.symbolFlexbox)
            FontUtils.setFontsTypeface(activity, null, binding.symbolFlexbox)
        }
    }

    companion object {
        /** Kinds of symbol drawn on a day card before the rest are folded into "+N". */
        const val MAX_SYMBOL_KIND_COUNT = 5
    }

    data class DailySymbol(
        var dateString: String,
        var dayOfWeekNum: Int,
        var dayOfWeekStr: String,
        var dayOfMonth: String,
        var date: String,
    )
}
