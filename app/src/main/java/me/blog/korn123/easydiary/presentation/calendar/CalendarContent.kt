package me.blog.korn123.easydiary.presentation.calendar

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.activities.DiaryWritingActivity
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.findActivity
import me.blog.korn123.easydiary.extensions.hasResolvableSymbol
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SATURDAY
import me.blog.korn123.easydiary.helper.CALENDAR_START_DAY_SUNDAY
import me.blog.korn123.easydiary.helper.ComposeConstants.CARD_ELEVATION_DP
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.ComposeConstants.VERTICAL_PADDING
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_XS
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.presentation.components.CustomCircleIconButton
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.components.SymbolIcon
import me.blog.korn123.easydiary.presentation.main.components.LegacyDiaryItemCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale

@Composable
internal fun navigationBottomPadding(): Dp =
    if (isVanillaIceCreamPlus()) {
        WindowInsets.navigationBars
            .asPaddingValues()
            .calculateBottomPadding()
    } else {
        0.dp
    }

@Composable
fun CalendarScreen(
    calendarViewModel: CalendarViewModel,
    enableScroll: Boolean = true,
) {
    val context = LocalContext.current
    val bottomPadding = navigationBottomPadding()

    AppTheme {
        Scaffold(
            contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
            containerColor = Color(context.config.screenBackgroundColor),
            floatingActionButton = {
                Box(modifier = Modifier.padding(bottom = bottomPadding)) {
                    FloatingActionButton(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity is CalendarActivity) {
                                activity.finishActivityWithTransition()
                            } else {
                                activity?.finish()
                            }
                        },
                        containerColor = Color(context.config.primaryColor),
                        contentColor = Color.White,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(8.dp),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cross),
                            contentDescription = "Finish Activity",
                        )
                    }
                }
            },
            floatingActionButtonPosition = FabPosition.Center,
        ) { innerPadding ->
            CalendarContent(
                calendarViewModel = calendarViewModel,
                modifier = Modifier.padding(innerPadding),
                enableScroll = enableScroll,
            )
        }
    }
}

@Composable
fun CalendarContent(
    calendarViewModel: CalendarViewModel,
    modifier: Modifier = Modifier,
    enableScroll: Boolean = true,
) {
    val context = LocalContext.current
    val startMonth = calendarViewModel.startMonth
    val endMonth = calendarViewModel.endMonth
    val anchorMonth = calendarViewModel.anchorMonth
    val selection = calendarViewModel.selection
    val eventsMap = calendarViewModel.eventsMap

    // The dashboard day whose entries the tap asked about. A day that already holds diaries opens this choice
    // instead of jumping straight to the list; null keeps the dialog closed.
    var dashboardDayChoice by remember { mutableStateOf<LocalDate?>(null) }

    // The settings and today are read once here instead of once per day cell and per diary row (a month used to
    // re-read context.config and the font for every visible label). They are refreshed when the screen resumes so
    // a font or theme changed in Settings still reaches the grid.
    // The diary labels, the day numbers and the "+N" count share the XS step of the app font size setting.
    var xsFontSizeSp by remember { mutableStateOf(context.config.settingFontSizeSp * FONT_SIZE_RATIO_XS) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var fontFamily by remember { mutableStateOf(FontUtils.getComposeFontFamily(context)) }
    var textColor by remember { mutableStateOf(Color(context.config.textColor)) }
    var backgroundColor by remember { mutableStateOf(Color(context.config.backgroundColor)) }
    var lineSpacingScaleFactor by remember { mutableStateOf(context.config.lineSpacingScaleFactor) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        xsFontSizeSp = context.config.settingFontSizeSp * FONT_SIZE_RATIO_XS
        today = LocalDate.now()
        fontFamily = FontUtils.getComposeFontFamily(context)
        textColor = Color(context.config.textColor)
        backgroundColor = Color(context.config.backgroundColor)
        lineSpacingScaleFactor = context.config.lineSpacingScaleFactor
    }

    val daysOfWeek =
        remember {
            when (context.config.calendarStartDay) {
                CALENDAR_START_DAY_SUNDAY -> {
                    arrayOf(
                        DayOfWeek.SUNDAY,
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SATURDAY,
                    )
                }

                CALENDAR_START_DAY_SATURDAY -> {
                    arrayOf(
                        DayOfWeek.SATURDAY,
                        DayOfWeek.SUNDAY,
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                    )
                }

                else -> {
                    arrayOf(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY,
                        DayOfWeek.SATURDAY,
                        DayOfWeek.SUNDAY,
                    )
                }
            }
        }

    val state =
        rememberCalendarState(
            startMonth = startMonth,
            endMonth = endMonth,
            firstDayOfWeek = daysOfWeek.first(),
            // The state is rebuilt whenever the range changes and starts at the month it is given,
            // so it must be the month on screen rather than the current month (see anchorMonth).
            firstVisibleMonth = anchorMonth,
        )

    val visibleMonth = state.firstVisibleMonth.yearMonth
    val pendingScrollMonth = calendarViewModel.pendingScrollMonth

    LaunchedEffect(visibleMonth, enableScroll) {
        calendarViewModel.observeEventsForMonth(visibleMonth, includeDiaryDetails = enableScroll)
    }

    // rememberCalendarState keys its saved state on startMonth/endMonth, so widening the range
    // replaces the state with a new instance whose range contains the month we asked to jump to.
    // That new instance already starts at the requested month; this scroll covers the jump that
    // rebuilds nothing, because the requested month is also the anchor and the range already holds
    // it. Keying on the state instance lets it run again with that new range instead of scrolling
    // on a state that would ignore the request as out of range.
    LaunchedEffect(state, pendingScrollMonth) {
        val targetMonth = pendingScrollMonth ?: return@LaunchedEffect
        if (!targetMonth.isBefore(state.startMonth) && !targetMonth.isAfter(state.endMonth)) {
            state.scrollToMonth(targetMonth)
            calendarViewModel.clearPendingScrollMonth()
        }
    }

    val bottomPadding = navigationBottomPadding()

    Box(modifier = modifier) {
        val columnModifier =
            Modifier
                .fillMaxSize()
                .let {
                    if (enableScroll) it.verticalScroll(rememberScrollState()) else it
                }
        Column(
            modifier = columnModifier,
        ) {
            MonthHeader(
                daysOfWeek = daysOfWeek,
                month = visibleMonth,
                onHeaderClick = {
                    val calendar =
                        Calendar.getInstance().apply {
                            selection?.let {
                                set(it.year, it.monthValue - 1, it.dayOfMonth)
                            }
                        }
                    DatePickerDialog(
                        context.findActivity() ?: context,
                        { _, year, month, dayOfMonth ->
                            val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                            calendarViewModel.setSelectedDate(selectedDate)
                            calendarViewModel.jumpToMonth(YearMonth.of(year, month + 1))
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH),
                    ).show()
                },
            ) {
                // Open the editor on the selected date (the first of the visible month until one is picked),
                // keeping the current hour, minute and second.
                startDiaryWriting(context, selection ?: visibleMonth.atDay(1))
            }

            // The day cells read the selection through this lambda, so Compose recomposes just the cells when
            // the selection changes and the border moves to the newly selected day. The calendar used to sit
            // inside key(selection), which disposed and rebuilt every cell on each tap and made all the
            // symbol icons on the grid blink.
            HorizontalCalendar(
                modifier = Modifier.background(backgroundColor).padding(horizontal = 4.dp),
                state = state,
                dayContent = { day ->
                    val events = eventsMap[day.date] ?: emptyList()
                    DayContent(
                        day = day,
                        isSelected = selection == day.date,
                        events = events,
                        today = today,
                        fontFamily = fontFamily,
                        textColor = textColor,
                        backgroundColor = backgroundColor,
                        lineSpacingScaleFactor = lineSpacingScaleFactor,
                        xsFontSizeSp = xsFontSizeSp,
                    ) { clicked ->
                        if (enableScroll) {
                            calendarViewModel.setSelectedDate(clicked)
                        } else {
                            // The dashboard calendar keeps the tapped day selected so its outline is still there
                            // while the dialog or the detail screen is open. A day that already holds diaries
                            // asks first whether to open their list or to write a new diary on the day; an empty
                            // day opens the editor at once.
                            calendarViewModel.setSelectedDate(clicked)
                            if (eventsMap[clicked].isNullOrEmpty()) {
                                startDiaryWriting(context, clicked)
                            } else {
                                dashboardDayChoice = clicked
                            }
                        }
                    }
                },
            )

            if (enableScroll) {
                Spacer(modifier = Modifier.height(VERTICAL_PADDING.dp))

                SelectedDateEventsSection(
                    events = selection?.let { eventsMap[it] } ?: emptyList(),
                    enableScroll = enableScroll,
                    bottomPadding = bottomPadding,
                )
            }
        }
    }

    dashboardDayChoice?.let { date ->
        DashboardDayChoiceDialog(
            date = date,
            diaryCount = eventsMap[date].orEmpty().size,
            onDismissRequest = { dashboardDayChoice = null },
            onViewList = {
                dashboardDayChoice = null
                openSelectedDateEvents(context, date)
            },
            onWriteDiary = {
                dashboardDayChoice = null
                startDiaryWriting(context, date)
            },
        )
    }
}

/**
 * Asks what to do with a day of the dashboard calendar that already holds diaries: open the list of the day's
 * entries, or write a new diary on that day.
 *
 * The title bar carries [date] in the locale's medium date with its weekday, the label the selected-date screen
 * uses, and the app's default dialog icon (the launcher icon, as every default alert dialog draws). The two
 * choices sit at the bottom of the app dialog, and a tap outside it or the back key closes it with the day
 * still selected.
 */
@Composable
private fun DashboardDayChoiceDialog(
    date: LocalDate,
    diaryCount: Int,
    onDismissRequest: () -> Unit,
    onViewList: () -> Unit,
    onWriteDiary: () -> Unit,
) {
    val dateLabel =
        remember(date) {
            DateUtils.getDateStringWithWeekdayFromTimeMillis(
                date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            )
        }
    EasyDiaryAlertDialog(
        onDismissRequest = onDismissRequest,
        title = dateLabel,
        titleIconResId = R.drawable.ic_easydiary,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(R.string.calendar_day_view_list),
                onClick = onViewList,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.write_diary),
                onClick = onWriteDiary,
            )
        },
    ) {
        SimpleText(text = stringResource(R.string.calendar_day_choice_message, diaryCount))
    }
}

/**
 * The editor's time stamp for [date]: the day picked with the current hour, minute and second, as the legacy
 * calendar passed Calendar.getInstance() with its date set to the selection. Starting the day at 00:00 would
 * stamp a diary written now at midnight whenever 'All day' is off.
 */
private fun initializeTimeMillisFor(date: LocalDate): Long =
    Calendar.getInstance().apply {
        set(date.year, date.monthValue - 1, date.dayOfMonth)
    }.timeInMillis

/** Opens the diary editor on [date], keeping the current time of day, from either calendar screen. */
private fun startDiaryWriting(context: Context, date: LocalDate) {
    TransitionHelper.startActivityWithTransition(
        context.findActivity(),
        Intent(context, DiaryWritingActivity::class.java).apply {
            putExtra(SettingConstants.INITIALIZE_TIME_MILLIS, initializeTimeMillisFor(date))
        },
    )
}

/** Opens the screen listing the diaries written on [date]. */
private fun openSelectedDateEvents(context: Context, date: LocalDate) {
    val intent =
        Intent(context, SelectedDateEventsActivity::class.java).apply {
            putExtra("SELECTED_DATE", date.toString())
        }
    TransitionHelper.startActivityWithTransition(context.findActivity(), intent)
}

@Composable
internal fun SelectedDateEventsSection(
    events: List<Diary>,
    enableScroll: Boolean,
    bottomPadding: Dp,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    // The font setting held as Compose state so the tag, location and character-count chips of a card already on
    // screen take a font changed in Settings when this screen resumes (issue #480).
    var fontSize by remember { mutableStateOf(context.config.settingFontSizeSp) }
    var fontFamily by remember { mutableStateOf(FontUtils.getComposeFontFamily(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        fontSize = context.config.settingFontSizeSp
        fontFamily = FontUtils.getComposeFontFamily(context)
    }
    if (events.isEmpty()) {
        SimpleCard(
            title = stringResource(R.string.guide_message_4),
            description = null,
            modifier = Modifier.fillMaxWidth(),
            isBoldTitle = false,
        )
    } else {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (enableScroll) 72.dp.plus(bottomPadding) else 0.dp),
        ) {
            events.forEach { event ->
                key(event.diaryId) {
                    Card(
                        shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp),
                        colors = CardDefaults.cardColors(Color(context.config.backgroundColor)),
                        modifier =
                            (
                                if (context.config.enableCardViewPolicy) {
                                    Modifier.padding(
                                        HORIZONTAL_PADDING.dp,
                                        VERTICAL_PADDING.dp,
                                    )
                                } else {
                                    Modifier
                                        .padding(1.dp, 1.dp)
                                }
                            ).combinedClickable(
                                onClick = {
                                    TransitionHelper.startActivityWithTransition(
                                        activity,
                                        Intent(context, DiaryReadingActivity::class.java).apply {
                                            putExtra(DIARY_SEQUENCE, event.diaryId)
                                        },
                                    )
                                },
                                onLongClick = { context.makeToast(EasyDiaryUtils.summaryDiaryLabel(context, event)) },
                            ),
                        elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION_DP.dp),
                    ) {
                        LegacyDiaryItemCard(
                            diary = event,
                            fontSize = fontSize,
                            fontFamily = fontFamily,
                            itemClickCallback = {
                                TransitionHelper.startActivityWithTransition(
                                    activity,
                                    Intent(context, DiaryReadingActivity::class.java).apply {
                                        putExtra(DIARY_SEQUENCE, event.diaryId)
                                    },
                                )
                            },
                            itemLongClickCallback = { context.makeToast(EasyDiaryUtils.summaryDiaryLabel(context, event)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DaysOfWeekTitle(daysOfWeek: Array<DayOfWeek>) {
    val context = LocalContext.current
    val backgroundColor = Color(context.config.backgroundColor)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .background(Color(context.config.backgroundColor)),
    ) {
        Spacer(modifier = Modifier.height(VERTICAL_PADDING.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            daysOfWeek.forEach { dayOfWeek ->
                val title = dayOfWeek.getDisplayName(TextStyle.SHORT, LocalLocale.current.platformLocale)
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color =
                        when (dayOfWeek) {
                            DayOfWeek.SUNDAY -> sundayColor(backgroundColor)
                            DayOfWeek.SATURDAY -> saturdayColor(backgroundColor)
                            else -> Color(context.config.textColor)
                        },
                )
            }
        }
    }
}

@Composable
fun MonthHeader(
    daysOfWeek: Array<DayOfWeek>,
    month: YearMonth,
    onHeaderClick: () -> Unit,
    onWriteClick: () -> Unit,
) {
    val context = LocalContext.current
    val formatter =
        remember {
            DateTimeFormatter.ofPattern(
                android.text.format.DateFormat
                    .getBestDateTimePattern(Locale.getDefault(), "yyyyMMMM"),
                Locale.getDefault(),
            )
        }
    val topPadding =
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(Color(context.config.backgroundColor))
                .padding(top = topPadding),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(bottom = 8.dp, end = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onHeaderClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .align(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = month.format(formatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(context.config.textColor),
                )
            }

            CustomCircleIconButton(
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd),
                iconResourceId = R.drawable.ic_outline_list_alt_add,
                contentDescription = "Write Diary",
                iconPadding = 1.dp,
                elevation = 3.dp,
                onClick = { onWriteClick() },
            )
        }
        DaysOfWeekTitle(daysOfWeek = daysOfWeek)
    }
}

@Composable
fun DayContent(
    day: CalendarDay,
    isSelected: Boolean,
    events: List<Diary>,
    today: LocalDate,
    fontFamily: FontFamily?,
    textColor: Color,
    backgroundColor: Color,
    lineSpacingScaleFactor: Float,
    xsFontSizeSp: Float,
    onClick: (LocalDate) -> Unit,
) {
    val isCurrentMonth = day.position == DayPosition.MonthDate
    val displayEvents = events.take(3)
    val context = LocalContext.current

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(80.dp)
                .padding(0.dp)
                .clip(RoundedCornerShape(1.dp))
                .then(
                    if (isSelected) {
                        Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(1.dp),
                        )
                    } else {
                        Modifier.background(Color.Transparent)
                    },
                ).clickable(enabled = true) { onClick(day.date) }
                .padding(1.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 1.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 0.dp),
            ) {
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center,
                ) {
                    val isToday = day.date == today
                    val dayColor =
                        when {
                            events.any { it.isHoliday } -> sundayColor(backgroundColor)
                            day.date.dayOfWeek == DayOfWeek.SUNDAY -> sundayColor(backgroundColor)
                            day.date.dayOfWeek == DayOfWeek.SATURDAY -> saturdayColor(backgroundColor)
                            else -> textColor
                        }
                    Box(
                        modifier =
                            Modifier
                                .then(
                                    if (isToday) {
                                        Modifier
                                            .size(18.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                                CircleShape,
                                            )
                                    } else {
                                        Modifier
                                    },
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = day.date.dayOfMonth.toString(),
                            modifier = Modifier.offset(y = (-1).dp),
                            color = if (isCurrentMonth) dayColor else dayColor.copy(alpha = 0.3f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Normal,
                            fontSize = xsFontSizeSp.sp,
                        )
                    }
                }

                val extraCount = events.size - 3
                if (extraCount > 0) {
                    Text(
                        text = "+$extraCount",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = xsFontSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }

            if (displayEvents.isNotEmpty()) {
                displayEvents.forEach { diary ->
                    val summaryLabel = remember(diary) { EasyDiaryUtils.summaryDiaryLabel(context, diary) }
                    // Only a symbol this build can draw gets the 10dp icon spot and the 2dp gap after it. A diary
                    // with no symbol, a number this flavor has no drawable for, or a deleted custom symbol leaves
                    // no gap at all, so its title starts at the cell's left edge and takes the whole row width.
                    val hasSymbol = remember(diary.symbolSequence) { context.hasResolvableSymbol(diary.symbolSequence) }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(2.dp))
//                                .background(Color.Yellow.copy(alpha = 0.4f))
                                .padding(horizontal = 1.dp, vertical = 2.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasSymbol) {
                                Box(
                                    modifier = Modifier.size(10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SymbolIcon(
                                        symbolSequence = diary.symbolSequence,
                                        symbolSize = 10.dp,
                                        contentDescription = null,
                                        showPlaceholderWhenMissing = false,
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                            SimpleText(
                                text = summaryLabel,
                                maxLines = 1,
                                fontSize = xsFontSizeSp,
                                fontColor = textColor,
                                fontFamily = fontFamily,
                                lineSpacingScaleFactor = lineSpacingScaleFactor,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The red a Sunday and a public holiday are painted with.
 *
 * The pure red of the app is hard to read once the theme's background is dark (the dark theme saves #464646), so
 * on a dark background the number takes a softer coral red that keeps the red meaning of the day. A light
 * background keeps the red it has always used.
 */
private fun sundayColor(backgroundColor: Color): Color =
    if (backgroundColor.isDarkBackground()) DARK_BACKGROUND_SUNDAY_COLOR else Color.Red

/**
 * The blue a Saturday is painted with, lifted to a sky blue on a dark background for the same reason as
 * [sundayColor]: pure blue is the darkest of the two and disappears first.
 */
private fun saturdayColor(backgroundColor: Color): Color =
    if (backgroundColor.isDarkBackground()) DARK_BACKGROUND_SATURDAY_COLOR else Color.Blue

/** A background this dark would swallow the pure red and blue the calendar has always used. */
private fun Color.isDarkBackground(): Boolean = luminance() < DARK_BACKGROUND_LUMINANCE

/** The luminance the calendar reads as a dark background, the threshold the statistics charts use as well. */
private const val DARK_BACKGROUND_LUMINANCE = 0.35F

/** Material's red A100, the coral red a day number takes on a dark background. */
private val DARK_BACKGROUND_SUNDAY_COLOR = Color(0xFFFF8A80)

/** Material's blue A100, the sky blue a day number takes on a dark background. */
private val DARK_BACKGROUND_SATURDAY_COLOR = Color(0xFF82B1FF)
