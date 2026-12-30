package me.blog.korn123.easydiary.presentation.main.components

import android.content.Intent
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryWritingActivity
import me.blog.korn123.easydiary.domain.model.Tag
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.darkenColor
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.SYMBOL_SELECT_ALL
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.calendar.CalendarActivity
import me.blog.korn123.easydiary.presentation.components.BottomToolBarContainer
import me.blog.korn123.easydiary.presentation.components.CustomCircleIconButton
import me.blog.korn123.easydiary.presentation.components.CustomElevatedSquareButton
import me.blog.korn123.easydiary.presentation.components.SymbolIconButton
import me.blog.korn123.easydiary.presentation.components.TagFilterAllDialog
import me.blog.korn123.easydiary.presentation.components.TagFilterBar
import me.blog.korn123.easydiary.presentation.dev.DevActivity
import me.blog.korn123.easydiary.presentation.settings.QuickSettingsActivity
import me.blog.korn123.easydiary.presentation.timeline.TimelineActivity
import me.blog.korn123.easydiary.presentation.tree.TreeTimelineActivity
import me.blog.korn123.easydiary.utils.FontUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainBottomSheet(
    title: String,
    currentQuery: String,
    symbolSequence: Int = SYMBOL_SELECT_ALL,
    /** The tags the entries carry, drawn as the filter row at the top of the bottom sheet (issue #270). */
    tags: List<Tag> = emptyList(),
    /** The tags the list is filtered by (OR, issue #463); an empty set shows every entry. */
    selectedTagIds: Set<Long> = emptySet(),
    /** A chip tapped in the row or the all-tags dialog: null for 'All' (clears the filter), or the tag to toggle. */
    onTagFilterClick: (Tag?) -> Unit = {},
    enableCardViewPolicy: Boolean = LocalContext.current.config.enableCardViewPolicy,
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
    fontColor: Color = Color(LocalContext.current.config.textColor),
    alpha: Float = 1.0f,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(
                LocalContext.current,
            )
        },
    lineSpacingScaleFactor: Float = LocalContext.current.config.lineSpacingScaleFactor,
    onMicrophoneClick: () -> Unit = {},
    onMoveToday: () -> Unit = {},
    /** Whether diaries dated ahead of today are hidden; the future toggle button shows this state. */
    disableFutureDiary: Boolean = false,
    onToggleFutureDiary: () -> Unit = {},
    onFeelingSymbolClick: () -> Unit = {},
    clearFilter: () -> Unit = {},
    callbackQuery: (query: String) -> Unit = {},
    onMenuClick: (() -> Unit)? = null,
    onMoveTop: () -> Unit = {},
    onMoveBottom: () -> Unit = {},
    /** Puts the sheet away and leaves only the floating button of [CollapsedBottomSheetButton]; null hides the button. */
    onCollapseClick: (() -> Unit)? = null,
    onHeightChanged: (Dp) -> Unit = {},
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val density = LocalDensity.current
    // While the keyboard is open it takes up much of the screen, so the rows that are no use while typing are left
    // out of the composition to give the room to the search field and the diary list (issue #480).
    val isImeVisible = WindowInsets.isImeVisible
    // Below API 30 the window is not edge-to-edge and ADJUST_RESIZE already shrinks it above the keyboard, so adding
    // the IME inset on top of that pushes the sheet up past the toolbar and leaves it stuck in the middle of the
    // screen after coming back to this screen. Only API 30+ lays the sheet out over the keyboard with imePadding.
    val applyImePadding = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
    var showMenuDialog by remember { mutableStateOf(false) }
    var showTagFilterDialog by remember { mutableStateOf(false) }
    // One shape for the sheet's shadow, background and border: the top corners carry the sheet radius (8dp) and
    // the bottom stays square where the sheet meets the screen edge (issue #572).
    val sheetShape =
        RoundedCornerShape(
            topStart = ROUNDED_CORNER_SHAPE_SIZE.dp,
            topEnd = ROUNDED_CORNER_SHAPE_SIZE.dp,
            bottomStart = 0.dp,
            bottomEnd = 0.dp,
        )

    MainOptionDialog(
        showDialog = showMenuDialog,
        fontFamily = fontFamily,
        onDismiss = { showMenuDialog = false },
    )

    Column {
        var isFocused by remember { mutableStateOf(false) }
        val isHighlighted = isFocused || currentQuery.isNotEmpty()
        val contentColor = if (isHighlighted) Color.White else Color(context.config.textColor)
        Box(
            modifier =
                Modifier
                    .then(if (applyImePadding) Modifier.imePadding() else Modifier)
                    .padding(0.dp, 10.dp, 0.dp, 0.dp)
                    .shadow(
                        elevation = 15.dp,
                        shape = sheetShape,
                        clip = false,
                    ).background(
                        color =
                            if (isHighlighted) {
                                Color(context.config.primaryColor.darkenColor())
                            } else {
                                Color(
                                    context.config.backgroundColor,
                                )
                            },
                        shape = sheetShape,
                    ).border(
                        1.dp,
                        Color(
                            context.config.primaryColor,
                        ),
                        shape = sheetShape,
                    ).clickable(
                        // Swallows taps on the sheet's own background so they do not pass through the ComposeView to the
                        // diary card of the RecyclerView behind it. Buttons, chips, the search input and the scrollers
                        // inside the sheet still take their own touches.
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ).onGloballyPositioned { coordinates ->
                        val heightDp = with(density) { coordinates.size.height.toDp() }
                        onHeightChanged(heightDp)
                    },
        ) {
            Column(
                modifier =
                    Modifier
                        .padding(0.dp, 10.dp, 0.dp, 5.dp)
                        // On API 30+ the outer Box lifts the sheet above the keyboard with imePadding(), and the IME
                        // inset already reaches the bottom of the screen over the navigation bar. Padding for the
                        // navigation bar as well while the keyboard is visible would leave that much empty space
                        // between the sheet and the keyboard, so the bar inset is kept only while the keyboard is
                        // hidden (issue #480). Below API 30 the window is resized above the keyboard instead, so the
                        // inset only covers the bar while the keyboard is hidden there as well.
                        .then(if (isImeVisible) Modifier else Modifier.navigationBarsPadding()),
            ) {
                if (!isImeVisible && tags.isNotEmpty()) {
                    // 6dp of the bar's own bottom padding + 5dp here + 5dp of the button row keeps 16dp under the
                    // chips, the same 16dp the sheet's top padding and the bar's top padding leave above them.
                    TagFilterBar(
                        tags = tags,
                        selectedTagIds = selectedTagIds,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(0.dp, 0.dp, 0.dp, 5.dp),
                        onTagSelected = onTagFilterClick,
                        onShowAllTagsClick = { showTagFilterDialog = true },
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                    )
                }

                // Every tag at once, for a tag that is hard to find by swiping the one-line row (issue #270). Chips
                // toggle several tags in a row while the dialog stays open (issue #463).
                if (showTagFilterDialog && tags.isNotEmpty()) {
                    TagFilterAllDialog(
                        tags = tags,
                        selectedTagIds = selectedTagIds,
                        onTagFilterClick = onTagFilterClick,
                        onDismissRequest = { showTagFilterDialog = false },
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                    )
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(20.dp, 5.dp, 20.dp, 1.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SymbolIconButton(
                        symbolSequence = symbolSequence,
                        onClick = { onFeelingSymbolClick.invoke() },
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    CustomCircleIconButton(
                        iconResourceId = R.drawable.ic_move_top,
                        contentDescription = "Move top",
                        buttonSize = 36.dp,
                        iconPadding = 1.dp,
                        elevation = 3.dp,
                        onClick = { onMoveTop() },
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    CustomCircleIconButton(
                        iconResourceId = R.drawable.ic_move_bottom,
                        contentDescription = "Move bottom",
                        buttonSize = 36.dp,
                        iconPadding = 1.dp,
                        elevation = 3.dp,
                        onClick = { onMoveBottom() },
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    CustomCircleIconButton(
                        iconResourceId = R.drawable.ic_outline_mic,
                        elevation = 3.dp,
                        contentDescription = "Speech input",
                        buttonSize = 36.dp,
                        onClick = { onMicrophoneClick() },
                    )
                    if (onCollapseClick != null) {
                        Spacer(modifier = Modifier.width(12.dp))
                        CustomCircleIconButton(
                            iconResourceId = R.drawable.ic_keyboard_arrow_down,
                            contentDescription = stringResource(R.string.button_collapse_bottom_sheet),
                            buttonSize = 36.dp,
                            iconPadding = 1.dp,
                            elevation = 3.dp,
                            onClick = { onCollapseClick.invoke() },
                        )
                    }
                }

                MainSearchInput(
                    title = title,
                    currentQuery = currentQuery,
                    symbolSequence = symbolSequence,
                    fontSize = fontSize,
                    fontColor = contentColor,
                    fontWeight = fontWeight,
                    fontFamily = fontFamily,
                    onFocusChanged = { isFocused = it },
                    callbackQuery = callbackQuery,
                    clearFilter = clearFilter,
                )
                if (!isImeVisible) {
                    BottomToolBarContainer(
                        isAutoPadding = false,
                    ) {
                        CustomElevatedSquareButton(
                            text = stringResource(R.string.button_new_entry),
                            iconResourceId = R.drawable.ic_outline_list_alt_add,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                        ) {
                            activity?.let {
                                val createDiary = Intent(it, DiaryWritingActivity::class.java)
                                TransitionHelper.startActivityWithTransition(
                                    it,
                                    createDiary,
                                )
                            }
                        }
                        CustomElevatedSquareButton(
                            text = "TODAY",
                            iconResourceId = R.drawable.ic_outline_today,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                        ) {
                            onMoveToday()
                        }
                        CustomElevatedSquareButton(
                            text = stringResource(R.string.button_future_diary),
                            iconResourceId = if (disableFutureDiary) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                            containerColor =
                                if (disableFutureDiary) {
                                    Color(context.config.primaryColor)
                                        .copy(alpha = 0.45f)
                                        .compositeOver(Color(context.config.backgroundColor))
                                } else {
                                    Color(context.config.primaryColor)
                                },
                        ) {
                            onToggleFutureDiary()
                        }
                        // Toolbar order: New Entry, Today, Future, Calendar, Timeline, Tree View, then in debug mode
                        // Debug and Quick Settings. Calendar is available in every mode; the other two keep their
                        // debug-only visibility and DEV badge.
                        CustomElevatedSquareButton(
                            text = stringResource(R.string.button_calendar),
                            iconResourceId = R.drawable.ic_outline_calendar_month,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                        ) {
                            activity?.let {
                                TransitionHelper.startActivityWithTransition(
                                    it,
                                    Intent(it, CalendarActivity::class.java),
                                )
                            }
                        }
                        CustomElevatedSquareButton(
                            text = stringResource(R.string.menu_timeline),
                            iconResourceId = R.drawable.ic_outline_view_timeline,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                        ) {
                            activity?.let {
                                TransitionHelper.startActivityWithTransition(
                                    it,
                                    Intent(it, TimelineActivity::class.java),
                                )
                            }
                        }
                        CustomElevatedSquareButton(
                            text = stringResource(R.string.button_tree_view),
                            iconResourceId = R.drawable.ic_outline_tree,
                            iconSize = 18.dp,
                            fontFamily = fontFamily,
                        ) {
                            activity?.let {
                                TransitionHelper.startActivityWithTransition(
                                    it,
                                    Intent(it, TreeTimelineActivity::class.java),
                                )
                            }
                        }

                        if (context.config.enableDebugMode) {
                            CustomElevatedSquareButton(
                                iconResourceId = R.drawable.ic_bug_2,
                                text = "Debug",
                                iconSize = 18.dp,
                                badgeText = "DEV",
                                fontFamily = fontFamily,
                            ) {
                                activity?.let {
                                    TransitionHelper.startActivityWithTransition(
                                        it,
                                        Intent(it, DevActivity::class.java),
                                    )
                                }
                            }
                            CustomElevatedSquareButton(
                                text = stringResource(R.string.button_quick_settings),
                                iconResourceId = R.drawable.ic_running,
                                iconSize = 18.dp,
                                badgeText = "DEV",
                                fontFamily = fontFamily,
                            ) {
                                activity?.let {
                                    TransitionHelper.startActivityWithTransition(
                                        it,
                                        Intent(it, QuickSettingsActivity::class.java),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
