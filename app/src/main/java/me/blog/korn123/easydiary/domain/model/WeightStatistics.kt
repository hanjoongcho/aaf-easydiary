package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.util.Locale

/**
 * Which way the weight chart reads the entries that carry a weight.
 *
 * [ENTRY] follows the entries one by one on the day each of them was written, in the order they were written: the
 * chart the dashboard used to draw, where every entry is a point of one line. [MONTHLY] gathers the entries of a
 * month into that month's average and draws one line per year, so the weight of a year is read as twelve points.
 */
enum class WeightChartMode {
    ENTRY,
    MONTHLY,
}

/**
 * One saved entry whose title carries a weight, as the weight chart counts it.
 *
 * The number in the title is the weight: the chart reads it the way the rest of the app reads a number out of a
 * title ([EasyDiaryUtils.findNumber]), so an entry written as `70.5` and one written as `체중 70.5kg` are both the
 * weight `70.5`. An entry whose title holds no number never reaches here.
 *
 * @property timeMillis when the entry was written, which is the day [WeightChartMode.ENTRY] places it on.
 * @property dateString the day of the entry (`yyyy-MM-dd`), which is what [WeightChartMode.MONTHLY] groups by.
 * @property weightKg the weight the title states.
 */
data class WeightEntry(
    val timeMillis: Long,
    val dateString: String?,
    val weightKg: Float,
)

/**
 * One point of the chart.
 *
 * @property x where the point sits on the x-axis: the entry's place in the line
 * ([WeightChartMode.ENTRY], `0`..) or the month of the year ([WeightChartMode.MONTHLY], `1`..`12`).
 * @property timeMillis when the entry was written, `0` for a month whose point is an average of several entries.
 * @property weightKg the weight of the point.
 */
data class WeightPoint(
    val x: Int,
    val timeMillis: Long,
    val weightKg: Float,
)

/**
 * One line of the chart: the entries of [WeightChartMode.ENTRY] under the label `Weight`, or the twelve months of a
 * year under the year itself.
 */
data class WeightSeries(
    val label: String,
    val points: List<WeightPoint>,
)

/**
 * The weights the y-axis of the chart covers: ten kilograms under the average of the entries and ten over it.
 *
 * The window is what the chart has always shown: a chart of weights is read for how the weight moves, and a window
 * around the average keeps that movement in view instead of drawing every entry as a nearly flat line over the six
 * kilograms between them.
 */
data class WeightAxis(
    val minKg: Float,
    val maxKg: Float,
) {
    /** How many kilograms the window covers. */
    val spanKg: Float get() = maxKg - minKg

    /**
     * [count] values across the window, the first on [minKg] and the last on [maxKg].
     *
     * The window is always twenty kilograms wide, so the counts the chart asks for divide it evenly: five values are
     * five kilograms apart and nine are two and a half, which is why the guides are stated rather than rounded to a
     * step of their own.
     */
    fun ticks(count: Int): List<Float> {
        if (count <= 1 || spanKg <= 0F) return listOf(minKg)
        val step = spanKg / (count - 1)
        return (0 until count).map { index -> minKg + step * index }
    }

    companion object {
        /** How far the window reaches under and over the average. */
        const val WINDOW_KG = 10F

        /** The window around [averageKg], `0`..`0` when nothing was weighed. */
        fun around(averageKg: Float?): WeightAxis =
            if (averageKg == null) {
                WeightAxis(0F, 0F)
            } else {
                WeightAxis(averageKg - WINDOW_KG, averageKg + WINDOW_KG)
            }
    }
}

/**
 * What the weight chart draws.
 *
 * @property mode the way the entries were read, which is the way the chart draws them.
 * @property series the lines of the chart: one under `Weight` in [WeightChartMode.ENTRY], one per year in
 * [WeightChartMode.MONTHLY], the earlier year first.
 * @property entryCount how many weighed entries the chart was counted from.
 * @property averageKg the average weight of those entries, which is what the y-axis window is centred on, `null`
 * when nothing was weighed.
 */
data class WeightChartSummary(
    val mode: WeightChartMode = WeightChartMode.ENTRY,
    val series: List<WeightSeries> = emptyList(),
    val entryCount: Int = 0,
    val averageKg: Float? = null,
) {
    /** Whether the chart has a line to draw. */
    val isEmpty: Boolean get() = entryCount <= 0 || series.none { series -> series.points.isNotEmpty() }

    /** The y-axis of the chart: the average weight with ten kilograms of room on either side. */
    val axis: WeightAxis get() = WeightAxis.around(averageKg)

    /** How many points the x-axis spans, which is what the date labels are spread over. */
    val pointCount: Int
        get() =
            when (mode) {
                WeightChartMode.ENTRY -> series.firstOrNull()?.points?.size ?: 0
                WeightChartMode.MONTHLY -> WeightStatistics.MONTHS_PER_YEAR
            }
}

/**
 * The weight chart of the statistics screen.
 *
 * The chart is opened as a developer option, and it reads the entries that carry the weight (`DAILY_SCALE`) symbol:
 * a weight is written in the title of an entry with that symbol, the way the app has always recorded one. Nothing
 * here touches the database or the framework — the view model hands the entries over and the screen draws what this
 * returns, which keeps the reading, the monthly averages and the axis window testable on their own.
 */
object WeightStatistics {
    /** How many months a year of [WeightChartMode.MONTHLY] is drawn in. */
    const val MONTHS_PER_YEAR = 12

    /** The label of the single line of [WeightChartMode.ENTRY], which the screen states in its own language. */
    const val ENTRY_SERIES_LABEL = ""

    private const val YEAR_LENGTH = 4
    private const val MONTH_START = 5
    private const val MONTH_END = 7

    /**
     * The weighed entries of [diaries], in the order they were written.
     *
     * A title is read for the first number in it, and only an entry whose title holds a number is weighed: the
     * weight is written in the title of an entry with the weight symbol, so a diary of that symbol without a number
     * in its title is prose and not a weight. A draft row is left out, the way the chart's siblings leave it out: a
     * draft only counts once it is saved.
     */
    fun entriesOf(diaries: List<Diary>): List<WeightEntry> =
        diaries
            .asSequence()
            .filter { diary -> diary.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT }
            .mapNotNull { diary ->
                weightOf(diary)?.let { weight ->
                    WeightEntry(
                        timeMillis = diary.currentTimeMillis,
                        dateString = diary.dateString,
                        weightKg = weight,
                    )
                }
            }
            .sortedBy { entry -> entry.timeMillis }
            .toList()

    /** The weight a diary's title states, `null` when its title holds no number. */
    fun weightOf(diary: Diary): Float? =
        if (EasyDiaryUtils.isContainNumber(diary.title)) {
            EasyDiaryUtils.findNumber(diary.title)
        } else {
            null
        }

    /** What the chart draws from [entries] read [mode]'s way. */
    fun summarize(
        entries: List<WeightEntry>,
        mode: WeightChartMode,
    ): WeightChartSummary {
        if (entries.isEmpty()) return WeightChartSummary(mode = mode)
        return when (mode) {
            WeightChartMode.ENTRY -> summarizeEntries(entries)
            WeightChartMode.MONTHLY -> summarizeMonths(entries)
        }
    }

    /** What the chart draws from [diaries] read [mode]'s way. */
    fun summarizeDiaries(
        diaries: List<Diary>,
        mode: WeightChartMode,
    ): WeightChartSummary = summarize(entriesOf(diaries), mode)

    /**
     * A weight as the chart writes it: `70kg` and `70.5kg`.
     *
     * The tenths are kept because a weight is written in them (`70.5`), and a whole weight is stated without a
     * trailing `.0` so the axis of a round window is read as the numbers it stands for.
     */
    fun formatWeight(weightKg: Float): String {
        val text = String.format(Locale.US, "%.1f", weightKg)
        return if (text.endsWith(".0")) text.dropLast(2) else text
    }

    /** A month of the year as the x-axis writes it: `01` through `12`. */
    fun formatMonth(month: Int): String = month.toString().padStart(2, '0')

    private fun summarizeEntries(entries: List<WeightEntry>): WeightChartSummary {
        val points =
            entries.mapIndexed { index, entry ->
                WeightPoint(x = index, timeMillis = entry.timeMillis, weightKg = entry.weightKg)
            }
        return WeightChartSummary(
            mode = WeightChartMode.ENTRY,
            series = listOf(WeightSeries(label = ENTRY_SERIES_LABEL, points = points)),
            entryCount = entries.size,
            averageKg = averageOf(entries),
        )
    }

    /**
     * The twelve monthly averages of each year, the earlier year first.
     *
     * A month nothing was written in is not a point of the line: a month without a weight is not a weight of zero,
     * and drawing it on the baseline would state a loss the writer never had. The line therefore runs through the
     * months that hold an entry, and a year of one weighed month is a single point.
     */
    private fun summarizeMonths(entries: List<WeightEntry>): WeightChartSummary {
        val dated = entries.mapNotNull { entry -> dateOf(entry.dateString)?.let { date -> date to entry } }
        if (dated.isEmpty()) return WeightChartSummary(mode = WeightChartMode.MONTHLY)

        val series =
            dated
                .groupBy { (date, _) -> date.year }
                .toSortedMap()
                .map { (year, rows) ->
                    val points =
                        rows
                            .groupBy { (date, _) -> date.month }
                            .toSortedMap()
                            .map { (month, monthRows) ->
                                WeightPoint(
                                    x = month,
                                    timeMillis = 0L,
                                    weightKg = averageOf(monthRows.map { (_, entry) -> entry }) ?: 0F,
                                )
                            }
                    WeightSeries(label = year.toString(), points = points)
                }

        return WeightChartSummary(
            mode = WeightChartMode.MONTHLY,
            series = series,
            entryCount = dated.size,
            averageKg = averageOf(dated.map { (_, entry) -> entry }),
        )
    }

    /** The year and the month of a `yyyy-MM-dd` day, `null` for a day that is not written that way. */
    private fun dateOf(dateString: String?): WeightDate? {
        if (dateString == null || dateString.length < MONTH_END) return null
        val year = dateString.substring(0, YEAR_LENGTH).toIntOrNull() ?: return null
        val month = dateString.substring(MONTH_START, MONTH_END).toIntOrNull() ?: return null
        if (month !in 1..MONTHS_PER_YEAR) return null
        return WeightDate(year = year, month = month)
    }

    private fun averageOf(entries: List<WeightEntry>): Float? {
        if (entries.isEmpty()) return null
        return (entries.sumOf { entry -> entry.weightKg.toDouble() } / entries.size).toFloat()
    }

    private data class WeightDate(
        val year: Int,
        val month: Int,
    )
}
