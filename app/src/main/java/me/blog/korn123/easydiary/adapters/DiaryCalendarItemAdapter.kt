package me.blog.korn123.easydiary.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dpToPixelFloatValue
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain

/**
 * Created by CHO HANJOONG on 2017-03-16.
 * Refactored code on 2019-12-26.
 *
 */

class DiaryCalendarItemAdapter(
    context: Context,
    private val layoutResourceId: Int,
    private val list: List<DiaryDomain>,
) : ArrayAdapter<DiaryDomain>(context, layoutResourceId, list) {
    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup,
    ): View {
        val itemView: View = convertView ?: LayoutInflater.from(parent.context).inflate(this.layoutResourceId, parent, false)

        when (itemView.tag is ViewHolder) {
            true -> {
                itemView.tag as ViewHolder
            }

            false -> {
                val viewHolder = ViewHolder(itemView.findViewById(R.id.text1), itemView.findViewById(R.id.weather), itemView.findViewById(R.id.item_holder))
                itemView.tag = viewHolder
                viewHolder
            }
        }.run {
            FontUtils.setFontsTypeface(context, null, item_holder)
            val diaryDto = list[position]
            textView1.run {
                val previewTitle = diaryDto.previewTitle()
                when (previewTitle.isNotEmpty()) {
                    true -> context.applyMarkDownPolicy(this, "$previewTitle\n${diaryDto.previewContents(context)}", false, arrayListOf(), true)
                    false -> context.applyMarkDownPolicy(this, "${diaryDto.previewContents(context)}", false, arrayListOf(), true)
                }

                if (layoutResourceId != R.layout.item_diary_dashboard_calendar) {
                    maxLines =
                        when (context.config.enableContentsSummary) {
                            true -> {
                                context.config.summaryMaxLines
                                //                        ellipsize = TextUtils.TruncateAt.valueOf("END")
                            }

                            false -> {
                                Integer.MAX_VALUE
                                //                        ellipsize = null
                            }
                        }
                }

                if (context.config.enableMarkdown) {
                    textView1.tag = diaryDto.diaryId
                    EasyDiaryUtils.applyMarkDownEllipsize(textView1, diaryDto.diaryId, 0)
                }
            }

            FlavorUtils.initWeatherView(context, imageView, diaryDto.symbolSequence)
            item_holder.let {
                context.updateTextColors(it, 0, 0)
                context.updateAppViews(it)
                context.initTextSize(it)
            }

            val cardView = item_holder.getChildAt(0)
            if (cardView is androidx.cardview.widget.CardView) {
                if (context.config.enableCardViewPolicy) {
                    cardView.useCompatPadding = true
                    cardView.cardElevation = context.dpToPixelFloatValue(2F)
                } else {
                    cardView.useCompatPadding = false
                    cardView.cardElevation = 0F
                }
            }
        }

        return itemView
    }

    private class ViewHolder(
        val textView1: TextView,
        val imageView: ImageView,
        val item_holder: RelativeLayout,
    )
}
