package me.blog.korn123.easydiary.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.style.BulletSpan
import android.text.style.StyleSpan
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import dagger.hilt.android.EntryPointAccessors
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.RenderProps
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import kotlinx.coroutines.runBlocking
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.CustomSymbolRepositoryEntryPoint
import me.blog.korn123.easydiary.extensions.DiaryRepositoryEntryPoint
import me.blog.korn123.easydiary.extensions.customSymbolImagePath
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewIsEncrypted
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.setVisibleIf
import me.blog.korn123.easydiary.extensions.storedDatetimeFormat
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import org.commonmark.node.Emphasis
import org.commonmark.node.ListItem
import org.commonmark.node.StrongEmphasis
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain

class DiaryMainWidgetFactory(
    private val context: Context,
) : RemoteViewsService.RemoteViewsFactory {
    private val diaryItems: ArrayList<DiaryDomain> = arrayListOf()
    private val bulletGapWidth = (8 * context.resources.displayMetrics.density + 0.5f).toInt()
    private val mMarkwon =
        Markwon
            .builder(context)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(
                object : AbstractMarkwonPlugin() {
                    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
                        builder
                            .setFactory<StrongEmphasis>(
                                StrongEmphasis::class.java,
                            ) { _: MarkwonConfiguration?, _: RenderProps? ->
                                StyleSpan(
                                    Typeface.BOLD,
                                )
                            }.setFactory<Emphasis>(
                                Emphasis::class.java,
                            ) { _: MarkwonConfiguration?, _: RenderProps? ->
                                StyleSpan(
                                    Typeface.ITALIC,
                                )
                            }.setFactory(ListItem::class.java) { _, _ ->
                                BulletSpan(bulletGapWidth)
                            }
                    }
                },
            ).build()

    override fun onCreate() {
        runBlocking { setData() }
    }

    override fun getLoadingView() = null

    override fun getItemId(position: Int) = position.toLong()

    override fun onDataSetChanged() {
        runBlocking { setData() }
    }

    override fun hasStableIds() = true

    override fun getViewAt(position: Int): RemoteViews {
        val widgetItem = RemoteViews(context.packageName, R.layout.widget_item_diary_main)
        val diaryDto = diaryItems[position]
        // An encrypted entry keeps only its ciphertext in title and contents, so the widget draws the notice the
        // app-wide preview policy returns instead (issue #430).
        val previewTitle = diaryDto.previewTitle()

        widgetItem.run {
            // The widget draws outside the app theme, so the colour of every line is set here from the night-aware
            // widget colours instead of the layout alone (issue #431).
            setTextColor(R.id.text1, ContextCompat.getColor(context, R.color.widget_text_primary))
            setTextColor(R.id.text2, ContextCompat.getColor(context, R.color.widget_text_secondary))
            setTextColor(R.id.text3, ContextCompat.getColor(context, R.color.widget_text_meta))
            // One write for the title and one for the body: the title is the preview title and the body is drawn
            // through widgetItemContents, so the later writes that #433 and #435 left side by side here no longer
            // overwrite both of them (issue #436).
            setTextViewText(R.id.text1, previewTitle)
            setTextViewText(R.id.text2, widgetItemContents(diaryDto))
            setTextViewText(
                R.id.text3,
                when (diaryDto.isAllDay) {
                    true -> {
                        // An all-day entry writes its day alone, in the date format the user stored instead of the
                        // month and day #431 pinned here (issue #438).
                        DateUtils.getDateStringFromTimeMillis(
                            diaryDto.dateAnchorTimeMillis(),
                            context.storedDatetimeFormat().getDateKey(),
                        )
                    }

                    false -> {
                        DateUtils.getDateTimeStringForceFormatting(
                            diaryDto.currentTimeMillis,
                            context,
                        )
                    }
                },
            )

            if (diaryDto.symbolSequence < SYMBOL_USER_CUSTOM_START) {
                setImageViewResource(R.id.diarySymbol, FlavorUtils.sequenceToSymbolResourceId(diaryDto.symbolSequence))
            } else {
                // The picture of a stored custom symbol (issue #352). The table is read into the cache before the
                // widget draws, so a sequence whose symbol was deleted has no path and the symbol stays empty.
                val imagePath = context.customSymbolImagePath(diaryDto.symbolSequence)
                if (imagePath.isNotEmpty()) {
                    val futureBitmap =
                        Glide
                            .with(context)
                            .asBitmap()
                            .load(EasyDiaryUtils.getApplicationDataDirectory(context) + imagePath)
                            .transform(CenterCrop(), RoundedCorners(context.dpToPixel(5F)))
                            .submit(300, 300)
                    setImageViewBitmap(R.id.diarySymbol, futureBitmap.get())
                }
            }

            setVisibleIf(R.id.text1, previewTitle.isNullOrEmpty().not())
            setVisibleIf(R.id.diarySymbol, diaryDto.symbolSequence > 0)
        }

        Intent().apply {
            putExtra(DIARY_SEQUENCE, diaryDto.diaryId)
            widgetItem.setOnClickFillInIntent(R.id.widgetItem, this)
        }

        return widgetItem
    }

    override fun getCount(): Int = diaryItems.size

    override fun getViewTypeCount(): Int = 1

    override fun onDestroy() { }

    /**
     * The body a widget row draws (issues #432 and #436).
     *
     * The row follows the Markdown setting of the app, the way the lists of the app do
     * (`Context.applyMarkDownPolicy`): with the setting off the body is the plain text the app draws, and with it
     * on it is rendered as Markdown.
     *
     * The stored value is read through [previewContents], so an encrypted entry draws the localized notice of
     * issue #430 instead of its ciphertext. That notice is the app's own sentence rather than entry text, so it is
     * returned as it is: the rewrite below belongs to what the user wrote, not to a line the app puts on the
     * screen.
     *
     * Markdown is not a checklist on its own, so a task marker is turned into its box before rendering: `- [x]`,
     * `* [ ]`, `[x]` and `[ ]` become `☑` / `☐` instead of a bullet with a literal `[x]` in it. `markwon:ext-tasklist`
     * is not a dependency of the app, and two symbols are not worth a library in a FOSS build. The blank lines of
     * the entry are dropped as well, because a widget row has room for two lines and the gaps only made the rows
     * of the list uneven.
     */
    private fun widgetItemContents(diary: DiaryDomain): CharSequence {
        val contents = diary.previewContents(context)
        if (diary.previewIsEncrypted) return contents
        if (!context.config.enableMarkdown) return contents

        val compact =
            contents
                .replace(TASK_MARKER_REGEX) { marker ->
                    val indent = marker.groupValues[1]
                    val box = if (marker.groupValues[2].isBlank()) "☐" else "☑"
                    "$indent$box"
                }.replace(BLANK_LINES_REGEX, "\n")
                .trim()
        return mMarkwon.toMarkdown(compact)
    }

    companion object {
        /** A Markdown task marker at the head of a line: `- [x]`, `* [ ]`, `+ [X]` or a bare `[x]`. */
        private val TASK_MARKER_REGEX = Regex("""^([ \t]*)(?:[-*+][ \t]+)?\[( |x|X)]""", RegexOption.MULTILINE)

        /** Two or more line breaks in a row, with any spaces or tabs left on the empty lines between them. */
        private val BLANK_LINES_REGEX = Regex("""\n[ \t]*(\n[ \t]*)+\n?""")
    }

    private suspend fun setData() {
        diaryItems.clear()
        if (!context.config.aafPinLockEnable && !context.config.fingerprintLockEnable) {
            // The widget is drawn by a process that may not have been started through the main screen, so the copy of
            // the custom symbols the renderers read is filled here, before any icon is resolved (issue #352).
            EntryPointAccessors
                .fromApplication(
                    context,
                    CustomSymbolRepositoryEntryPoint::class.java,
                ).customSymbolRepository()
                .warmUpCache()
            val realmList =
                EntryPointAccessors
                    .fromApplication(
                        context,
                        DiaryRepositoryEntryPoint::class.java,
                    ).diaryRepository()
                    .getDiariesWithPhotos(null)
            // The widget draws the same list the main screen does, so it goes through the same filter (issue #438):
            // with "Disable future diary" on, an entry dated ahead is hidden here too and the rows are ordered newest
            // first; a draft row follows `enableDebugOptionVisibleTemporaryDiary`, and `enableTaskSymbolTopOrder` moves
            // the task symbols up as it does on the main list. The helper reads `context.config`, the same preferences
            // file the settings screen writes, so it gives the same answer in the widget's process.
            val filteredList = EasyDiaryUtils.resolveDiaryFilter(realmList, context, checkFutureDiaryOption = true)
            val limit = if (filteredList.size > 100) 100 else filteredList.size
            diaryItems.addAll(filteredList.subList(0, limit))
        }
    }
}
