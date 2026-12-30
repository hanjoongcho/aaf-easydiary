package me.blog.korn123.easydiary.presentation.timeline.components

import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ItemTimelineBinding
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.findActivity
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.shouldShowDDayBadge
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateCardViewPolicy
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.text.SimpleDateFormat

@Composable
fun TimelineItemCard(
    diary: DiaryDomain,
    isFirstInGroup: Boolean,
    currentQuery: String?,
    onDiaryClick: (DiaryDomain) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            ItemTimelineBinding.inflate(LayoutInflater.from(ctx)).root
        },
        update = { view ->
            val binding = ItemTimelineBinding.bind(view)
            val ctx = view.context
            val activity = ctx.findActivity()

            if (isFirstInGroup) {
                binding.title.text = DateUtils.getDateStringFromTimeMillis(diary.dateAnchorTimeMillis())
                binding.titleContainer.visibility = View.VISIBLE
                binding.topLine.visibility = View.VISIBLE
            } else {
                binding.titleContainer.visibility = View.GONE
                binding.topLine.visibility = View.GONE
            }

            FlavorUtils.initWeatherView(ctx, binding.diarySymbol, diary.symbolSequence, false)

            val lineBreakStrings = arrayListOf<String>()
            when (diary.isAllDay) {
                true -> {
                    lineBreakStrings.add(
                        if (ctx.config.enableDebugOptionVisibleDiarySequence) {
                            "[${diary.originDiaryId}] ${ctx.resources.getString(R.string.all_day)}"
                        } else {
                            ctx.resources.getString(R.string.all_day)
                        },
                    )
                }

                false -> {
                    lineBreakStrings.add(
                        if (ctx.config.enableDebugOptionVisibleDiarySequence) {
                            "[${diary.originDiaryId}] ${DateUtils.getTimeStringFromTimeMillis(diary.currentTimeMillis, SimpleDateFormat.MEDIUM, timeFormatMode = ctx.storedTimeFormat())}"
                        } else {
                            DateUtils.getTimeStringFromTimeMillis(diary.currentTimeMillis, SimpleDateFormat.MEDIUM, timeFormatMode = ctx.storedTimeFormat())
                        },
                    )
                }
            }
            val previewTitle = diary.previewTitle()
            if (previewTitle.isNotEmpty()) lineBreakStrings.add(previewTitle)

            activity?.applyMarkDownPolicy(binding.text1, diary.previewContents(ctx), true, lineBreakStrings, true)

            ctx.updateTextColors(binding.itemHolder, 0, 0)
            ctx.updateAppViews(binding.itemHolder)
            ctx.updateCardViewPolicy(binding.itemHolder)
            ctx.initTextSize(binding.itemHolder)
            FontUtils.setFontsTypeface(ctx, null, binding.root)

            if (!currentQuery.isNullOrEmpty()) {
                if (ctx.config.diarySearchQueryCaseSensitive) {
                    EasyDiaryUtils.highlightString(binding.text1, currentQuery)
                } else {
                    EasyDiaryUtils.highlightStringIgnoreCase(binding.text1, currentQuery)
                }
            }

            if (ctx.config.enableContentsSummary) {
                binding.text1.maxLines = ctx.config.summaryMaxLines + 1
                binding.text1.ellipsize = TextUtils.TruncateAt.valueOf("END")
            } else {
                binding.text1.maxLines = Integer.MAX_VALUE
                binding.text1.ellipsize = null
            }

            if (diary.shouldShowDDayBadge()) {
                binding.textDDayCount.visibility = View.VISIBLE
                binding.textDDayCount.text = "（${DateUtils.getOnlyDayRemaining(diary.dateAnchorTimeMillis())}）"
            } else {
                binding.textDDayCount.visibility = View.GONE
            }

            // The diary card carries the `?attr/selectableItemBackground` foreground, so the click goes on the card
            // itself and the ripple is drawn inside its rounded corners (issue #572). The rest of the row (the date
            // header and the timeline lines) has no ripple and still opens the entry through the root, as before.
            binding.diaryCard.setOnClickListener { onDiaryClick(diary) }
            binding.root.setOnClickListener { onDiaryClick(diary) }
        },
    )
}
