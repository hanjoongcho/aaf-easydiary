package me.blog.korn123.easydiary.presentation.main.components

import android.animation.ArgbEvaluator
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.compose.AndroidFragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.zhpan.bannerview.constants.PageStyle
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.ItemDiaryMainMigBinding
import me.blog.korn123.easydiary.databinding.ItemDiarySubBinding
import me.blog.korn123.easydiary.extensions.applyMarkDownPolicy
import me.blog.korn123.easydiary.extensions.changeDrawableIconColor
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.extensions.findActivity
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.previewContents
import me.blog.korn123.easydiary.extensions.previewIsEncrypted
import me.blog.korn123.easydiary.extensions.previewTitle
import me.blog.korn123.easydiary.extensions.updateAppViews
import me.blog.korn123.easydiary.extensions.updateCardViewPolicy
import me.blog.korn123.easydiary.extensions.updateDashboardInnerCard
import me.blog.korn123.easydiary.extensions.updateTextColors
import me.blog.korn123.easydiary.fragments.PhotoHighlightFragment
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.ComposeConstants.VERTICAL_PADDING
import me.blog.korn123.easydiary.helper.DashboardInnerCardStyle
import me.blog.korn123.easydiary.helper.PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL
import me.blog.korn123.easydiary.helper.PhotoHighlightConstants
import me.blog.korn123.easydiary.presentation.components.TagChip
import me.blog.korn123.easydiary.presentation.components.TagChipFontState
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils.createThumbnailGlideOptions
import me.blog.korn123.easydiary.utils.FontUtils
import java.util.WeakHashMap
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.domain.model.Tag as TagDomain

/**
 * The tag chip state of each inflated card (issue #270). [LegacyDiaryItemCard] is one Android view per entry and
 * is rebound when the entry changes, so the Compose content of the chip row is set once per view and a rebind
 * only puts a new list in the state instead of rebuilding the composition.
 */
private val legacyTagChipStates = WeakHashMap<ComposeView, MutableState<List<TagDomain>>>()

/** The font each card's chip row draws with, kept as Compose state for the same reason as [legacyTagChipStates]. */
private val legacyTagChipFontStates = WeakHashMap<ComposeView, TagChipFontState>()

@Composable
fun LegacyDiaryItemCard(
    diary: DiaryDomain,
    // Passed as the font size setting held as state by the hosting layout so a card already on screen is rebound at
    // the new size when the setting changes (issue #480); the default reads the setting for callers without one.
    fontSize: Float = LocalContext.current.config.settingFontSize,
    // Passed the same way, so a font style changed in Settings reaches the chip row of this card's AndroidView.
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    @Suppress("UNUSED_PARAMETER") itemClickCallback: (diary: DiaryDomain) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") itemLongClickCallback: () -> Unit = {},
) {
    AndroidView(
        modifier =
            Modifier
                .fillMaxWidth(),
        factory = { ctx ->
            ItemDiaryMainMigBinding.inflate(LayoutInflater.from(ctx)).root
        },
        update = { view ->
            val binding = ItemDiaryMainMigBinding.bind(view)
            val ctx = view.context
            val activity = ctx.findActivity()
            val currentQuery = ""
            if (diary.dateAnchorTimeMillis() > System.currentTimeMillis() || ctx.config.enableElapsedDays) {
                binding.viewFutureDiaryBadge.visibility = View.VISIBLE
                binding.cardFutureDiaryBadge.visibility = View.VISIBLE
                binding.textDDayCount.text = DateUtils.getOnlyDayRemaining(diary.dateAnchorTimeMillis())
            } else {
                binding.viewFutureDiaryBadge.visibility = View.GONE
                binding.cardFutureDiaryBadge.visibility = View.GONE
            }

            ctx.applicationContext.run {
                binding.root.run {
//                    setOnClickListener { itemClickCallback(diary) }
//                    setOnLongClickListener {
//                        itemLongClickCallback()
//                        true
//                    }
                    updateTextColors(this, 0, 0)
                    updateAppViews(this)
                    initTextSize(this, fontSize)
                    updateCardViewPolicy(this)
                    FontUtils.setFontsTypeface(context, null, this)
                }

                if (config.enableLocationInfo) {
                    diary.location?.let {
                        changeDrawableIconColor(
                            config.primaryColor,
                            R.drawable.ic_map_marker_2,
                        )

                        binding.locationLabel.text = it.address
                        binding.locationContainer.visibility = View.VISIBLE
                    } ?: run {
                        binding.locationContainer.visibility = View.GONE
                    }
                } else {
                    binding.locationContainer.visibility = View.GONE
                }

                if (config.enableCountCharacters && !diary.previewIsEncrypted) {
                    binding.contentsLength.run {
                        text =
                            context.getString(
                                R.string.diary_contents_length,
                                diary.contents?.length ?: 0,
                            )
                    }
                    binding.contentsLengthContainer.visibility = View.VISIBLE
                } else {
                    binding.contentsLengthContainer.visibility = View.GONE
                }

//                        selection.setOnCheckedChangeListener { _, isChecked ->
//                            diary.also {
//                                it.isSelected = isChecked
//                                EasyDiaryDbHelper.updateDiaryBy(it)
//                            }
//                        }

//                                            when ((activity as DiaryMainActivity).mDiaryMode) {
//                                                DiaryMode.READ -> selection.visibility = View.GONE
//                                                DiaryMode.DELETE -> {
//                                                    selection.visibility = View.VISIBLE
//                                                    selection.isChecked = diary.isSelected
//                                                }
//                                            }
                binding.selection.visibility = View.GONE

                if (diary.previewTitle().isEmpty()) {
                    binding.textTitle.visibility = View.GONE
                } else {
                    binding.textTitle.visibility = View.VISIBLE
                }
                binding.textTitle.text = diary.previewTitle()

                applyMarkDownPolicy(
                    binding.textContents,
                    diary.previewContents(ctx),
                    false,
                    arrayListOf(),
                    true,
                )
                if (config.enableMarkdown) {
                    binding.textContents.tag = diary.diaryId
                    EasyDiaryUtils.applyMarkDownEllipsize(binding.textContents, diary.diaryId, 500)
                }

                // highlight current query
                if (currentQuery?.isNotEmpty() == true) {
                    val color = ArgbEvaluator().evaluate(0.75F, 0x000000, 0xffffff) as Int
                    if (config.diarySearchQueryCaseSensitive) {
                        EasyDiaryUtils.highlightString(binding.textTitle, currentQuery)
                        EasyDiaryUtils.highlightString(binding.textContents, currentQuery)
                    } else {
                        EasyDiaryUtils.highlightStringIgnoreCase(binding.textTitle, currentQuery)
                        EasyDiaryUtils.highlightStringIgnoreCase(binding.textContents, currentQuery)
                    }
                }
                EasyDiaryUtils.boldString(ctx, binding.textTitle)

                binding.textDateTime.text =
                    when (diary.isAllDay) {
                        true -> {
                            DateUtils.getDateStringFromTimeMillis(diary.dateAnchorTimeMillis())
                        }

                        false -> {
                            DateUtils.getDateTimeStringForceFormatting(
                                diary.currentTimeMillis,
                                ctx.applicationContext,
                            )
                        }
                    }
                if (config.enableDebugOptionVisibleDiarySequence) {
                    binding.textDateTime.text =
                        "[${diary.diaryId}, ${diary.originDiaryId}] ${binding.textDateTime.text}"
                }
                FlavorUtils.initWeatherView(ctx.applicationContext, binding.imageSymbol, diary.symbolSequence)

                when ((diary.photoUris?.size ?: 0) > 0) {
                    true -> {
                        binding.photoViews.visibility = View.VISIBLE
                    }

                    false -> {
                        binding.photoViews.visibility = View.GONE
                    }
                }

                binding.photoViews.removeAllViews()
                if ((diary.photoUris?.size ?: 0) > 0) {
                    diary.photoUrisWithEncryptionPolicy()?.map {
                        val imageXY = dpToPixel(32F)
                        val imageView = ImageView(activity ?: ctx)
                        val layoutParams = LinearLayout.LayoutParams(imageXY, imageXY)
                        imageView.layoutParams = layoutParams
                        imageView.scaleType = ImageView.ScaleType.CENTER
                        val listener =
                            object : RequestListener<Drawable> {
                                override fun onLoadFailed(
                                    e: GlideException?,
                                    model: Any?,
                                    target: Target<Drawable?>,
                                    isFirstResource: Boolean,
                                ): Boolean = false

                                override fun onResourceReady(
                                    resource: Drawable,
                                    model: Any,
                                    target: Target<Drawable?>?,
                                    dataSource: DataSource,
                                    isFirstResource: Boolean,
                                ): Boolean = false
                            }
                        Glide
                            .with(ctx.applicationContext)
                            .load(EasyDiaryUtils.getApplicationDataDirectory(ctx.applicationContext) + it.getFilePath())
                            .listener(listener)
                            .apply(
                                createThumbnailGlideOptions(
                                    imageXY * PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL,
                                    it.isEncrypt(),
                                ),
                            ).into(imageView)

                        val margin = dpToPixel(3F)
                        val contentPadding = dpToPixel(1F)
                        val cardView =
                            me.blog.korn123.easydiary.views
                                .FixedCardView(ctx.applicationContext)
                                .apply {
                                    updateDashboardInnerCard(this)
                                    setLayoutParams(
                                        ViewGroup
                                            .MarginLayoutParams(
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                            ).apply {
                                            },
                                    )

                                    radius = imageXY * PHOTO_CORNER_RADIUS_SCALE_FACTOR_NORMAL
                                    fixedAppcompatPadding = true
                                    setContentPadding(
                                        contentPadding,
                                        contentPadding,
                                        contentPadding,
                                        contentPadding,
                                    )
                                    addView(imageView)
                                }
                        binding.photoViews.addView(cardView)
                    }
                }
                binding.bindTags(diary, fontFamily, fontSize)
                binding.textContents.maxLines =
                    when (config.enableContentsSummary) {
                        true -> config.summaryMaxLines
                        false -> Integer.MAX_VALUE
                    }
            }
        },
    )
}

/**
 * Draws the `#tag` chips of the card under the photos and above the location and contents length chips, the same
 * place and style the main list and the dashboard use (issue #270). The row is gone while the entry carries no
 * tag, so a card without tags keeps the height it always had. The card is read only: a chip is a label here and
 * only holds the tap that lands on it, the same way [me.blog.korn123.easydiary.adapters.DiaryDashboardItemAdapter]
 * draws it.
 */
private fun ItemDiaryMainMigBinding.bindTags(
    diary: DiaryDomain,
    fontFamily: FontFamily?,
    fontSize: Float,
) {
    val tagViews = tagViews
    tagViews.visibility = if (diary.tags.isEmpty()) View.GONE else View.VISIBLE
    val tagChipFontState =
        legacyTagChipFontStates[tagViews] ?: TagChipFontState().also { state ->
            legacyTagChipFontStates[tagViews] = state
        }
    val tagChipState =
        legacyTagChipStates[tagViews] ?: mutableStateOf<List<TagDomain>>(emptyList()).also { state ->
            tagViews.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            tagViews.setContent {
                AppTheme {
                    val chipFontFamily = tagChipFontState.fontFamily
                    val chipFontSize = tagChipFontState.fontSize
                    FlowRow(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                // A 2dp inset keeps the chips off the ComposeView edge. It used to be the room for
                                // the 2dp chip shadow, which the inner card policy removed (issue #572), and is
                                // kept as breathing room so the chip spacing stays the same (issue #270).
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.value.forEach { tag ->
                            TagChip(
                                name = tag.name,
                                fontFamily = chipFontFamily,
                                fontSize = chipFontSize,
                            )
                        }
                    }
                }
            }
            legacyTagChipStates[tagViews] = state
            state
        }
    tagChipFontState.update(fontFamily, fontSize)
    tagChipState.value = diary.tags.toList()
}

/**
 * The inner card of a linked diary in the reading screen (issue #572). Its only caller is `DiaryReadingActivity`,
 * which draws the parent and child linked diaries with it; the main list uses [LegacyDiaryItemCard] instead.
 *
 * The card follows the dashboard inner card policy of issues #454 and #488 through [DashboardInnerCardStyle]: an 8dp
 * corner, the primary color at 6% alpha as the flat background (the text color tint on the Dark preset), a faint
 * 1dp border at 18% alpha because the card can be tapped, and no elevation. The ripple of the tap and the long
 * press (unlink) is clipped to the rounded shape.
 */
@Composable
fun LegacyDiarySubItemCard(
    diary: DiaryDomain,
    itemClickCallback: (diary: DiaryDomain) -> Unit,
    itemLongClickCallback: () -> Unit,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp)
    val backgroundColor = Color(context.config.backgroundColor)
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)
    val cardTint = DashboardInnerCardStyle.tint(backgroundColor, primaryColor, textColor)
    val cardBorder = DashboardInnerCardStyle.border(backgroundColor, primaryColor, textColor)

    Box(
        modifier =
            Modifier
                .padding(HORIZONTAL_PADDING.dp, VERTICAL_PADDING.dp)
                .clip(shape)
                .background(cardTint)
                .border(DashboardInnerCardStyle.BORDER_WIDTH_DP.dp, cardBorder, shape)
                .combinedClickable(
                    onClick = { itemClickCallback(diary) },
                    onLongClick = itemLongClickCallback,
                ),
    ) {
        AndroidView(
            modifier =
                Modifier
                    .fillMaxWidth(),
            factory = { ctx ->
                val activity = ctx.findActivity()
                val currentQuery = ""
                val binding =
                    ItemDiarySubBinding.inflate(LayoutInflater.from(ctx)).apply {
                        (activity ?: ctx).run {
                            root.run {
//                            setOnClickListener { itemClickCallback(diary) }
//                            setOnLongClickListener {
//                                itemLongClickCallback()
//                                true
//                            }
                                updateTextColors(viewGroup = this, tmpTextColor = 0, tmpAccentColor = 0)
                                updateAppViews(this)
                                initTextSize(this)
                                updateCardViewPolicy(this)
                                FontUtils.setFontsTypeface(context, null, this)
                            }
                        }

                        selection.visibility = View.GONE
                    }

                binding.root
            },
            update = { rootView ->
                val context = rootView.context
                ItemDiarySubBinding.bind(rootView).run {
                    if (diary.dateAnchorTimeMillis() > System.currentTimeMillis() || context.config.enableElapsedDays) {
                        viewFutureDiaryBadge.visibility = View.VISIBLE
                        cardFutureDiaryBadge.visibility = View.VISIBLE
                        textDDayCount.text =
                            DateUtils.getOnlyDayRemaining(diary.dateAnchorTimeMillis())
                    } else {
                        viewFutureDiaryBadge.visibility = View.GONE
                        cardFutureDiaryBadge.visibility = View.GONE
                    }

                    textDateTime.text =
                        when (diary.isAllDay) {
                            true -> {
                                DateUtils.getDateStringFromTimeMillis(diary.dateAnchorTimeMillis())
                            }

                            false -> {
                                DateUtils.getDateTimeStringForceFormatting(
                                    diary.currentTimeMillis,
                                    context,
                                )
                            }
                        }

                    EasyDiaryUtils.boldString(context, textTitle)
                    context.applyMarkDownPolicy(
                        textTitle,
                        EasyDiaryUtils.summaryDiaryLabel(context, diary),
                        false,
                        arrayListOf(),
                        true,
                    )

                    FlavorUtils.initWeatherView(context, imageSymbol, diary.symbolSequence)
                }
            },
        )
    }
}

@Composable
fun PhotoHighlightCard(
    modifier: Modifier = Modifier,
    height: Dp? = null,
    isVisible: Boolean = false,
    onVisibilityChanged: (isVisible: Boolean) -> Unit,
) {
    AndroidFragment<PhotoHighlightFragment>(
        modifier =
            if (isVisible) {
                height?.let {
                    modifier
                        .height(it)
                        .fillMaxWidth()
                } ?: run { modifier.fillMaxSize() }
            } else {
                modifier
                    .size(0.dp)
                    .graphicsLayer(alpha = 0f)
            },
        // 초기 데이터 주입 (Bundle)
        // 화면이 처음 그려질 때 1회만 주입되며, 이후 OS가 알아서 복원 및 유지
        arguments =
            Bundle().apply {
                putInt(PhotoHighlightConstants.PAGE_STYLE, PageStyle.MULTI_PAGE_SCALE)
                putFloat(PhotoHighlightConstants.REVEAL_WIDTH, 20f)
                putFloat(PhotoHighlightConstants.PAGE_MARGIN, 5f)
                putBoolean(PhotoHighlightConstants.AUTO_PLAY, true)
            },
        // ⭐️ 프래그먼트가 화면에 처음 붙었을 때, 그리고 Compose의 상태가 바뀔 때마다 호출
        onUpdate = { fragment ->
            // 여기에 콜백을 달아주면, 화면이 회전하거나 메모리가 복원되어도
            // 람다(Callback)가 증발하지 않고 항상 최신 상태로 튼튼하게 유지 가능
            fragment.togglePhotoHighlightCallback = { isVisible ->
                onVisibilityChanged(isVisible)
            }
        },
    )
}
