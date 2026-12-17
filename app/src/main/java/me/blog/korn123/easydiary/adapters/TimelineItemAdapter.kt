package me.blog.korn123.easydiary.adapters

import android.app.Activity
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ItemTimelineBinding
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateCardViewPolicy
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.text.SimpleDateFormat
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain

/**
 * Created by hanjoong on 2017-07-16.
 * Refactored code on 2019-12-25.
 *
 */

class TimelineItemAdapter(
    private val activity: Activity,
    layoutResourceId: Int,
    private val list: List<DiaryDomain>,
) : ArrayAdapter<DiaryDomain>(activity, layoutResourceId, list) {
    private lateinit var itemTimelineBinding: ItemTimelineBinding
    private var mPrimaryColor = 0
    var currentQuery: String? = null

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup,
    ): View {
        val itemView: View =
            convertView ?: run {
                itemTimelineBinding = ItemTimelineBinding.inflate(activity.layoutInflater)
                itemTimelineBinding.root
            }

        when (itemView.tag is ItemTimelineBinding) {
            true -> {
                itemView.tag as ItemTimelineBinding
            }

            false -> {
                val holder = itemTimelineBinding
                itemView.tag = holder
                holder
            }
        }.run {
            if (mPrimaryColor == 0) {
                mPrimaryColor = context.config.primaryColor
            }
            setFontsTypeface(this)

            val diaryDto = list[position]
            if (position > 0 && diaryDto.dateString == list[position - 1].dateString) {
                titleContainer.visibility = View.GONE
                topLine.visibility = View.GONE
            } else {
                title.text = DateUtils.getDateStringFromTimeMillis(diaryDto.dateAnchorTimeMillis())
                titleContainer.visibility = View.VISIBLE
                topLine.visibility = View.VISIBLE
            }

            FlavorUtils.initWeatherView(context, diarySymbol, diaryDto.symbolSequence, false)
            val lineBreakStrings = arrayListOf<String>()
            when (diaryDto.isAllDay) {
                true -> lineBreakStrings.add(if (context.config.enableDebugOptionVisibleDiarySequence) "[${diaryDto.originDiaryId}] ${context.resources.getString(R.string.all_day)}" else context.resources.getString(R.string.all_day))
                false -> lineBreakStrings.add(if (context.config.enableDebugOptionVisibleDiarySequence) "[${diaryDto.originDiaryId}] ${DateUtils.getTimeStringFromTimeMillis(diaryDto.currentTimeMillis, SimpleDateFormat.MEDIUM, timeFormatMode = context.storedTimeFormat())}" else DateUtils.getTimeStringFromTimeMillis(diaryDto.currentTimeMillis, SimpleDateFormat.MEDIUM, timeFormatMode = context.storedTimeFormat()))
            }
            val previewTitle = diaryDto.previewTitle()
            if (previewTitle.isNotEmpty()) lineBreakStrings.add(previewTitle)
            activity.applyMarkDownPolicy(text1, diaryDto.previewContents(context), true, lineBreakStrings, true)
            itemHolder.let {
                context.updateTextColors(it, 0, 0)
                context.updateAppViews(it)
                context.updateCardViewPolicy(it)
                context.initTextSize(it)
            }

            if (!currentQuery.isNullOrEmpty()) {
                if (context.config.diarySearchQueryCaseSensitive) {
                    EasyDiaryUtils.highlightString(text1, currentQuery)
                } else {
                    EasyDiaryUtils.highlightStringIgnoreCase(text1, currentQuery)
                }
            }

            when (context.config.enableContentsSummary) {
                true -> {
                    text1.maxLines = context.config.summaryMaxLines.plus(1)
                    text1.ellipsize = TextUtils.TruncateAt.valueOf("END")
                }

                false -> {
                    text1.maxLines = Integer.MAX_VALUE
                    text1.ellipsize = null
                }
            }

            if (diaryDto.dateAnchorTimeMillis() > System.currentTimeMillis()) {
                textDDayCount.visibility = View.VISIBLE
                textDDayCount.text = "（${DateUtils.getOnlyDayRemaining(diaryDto.dateAnchorTimeMillis())}）"
            } else {
                textDDayCount.visibility = View.GONE
            }
        }

        return itemView
    }

    private fun setFontsTypeface(itemTimelineBinding: ItemTimelineBinding) {
        FontUtils.setFontsTypeface(context, null, itemTimelineBinding.root)
    }
}
