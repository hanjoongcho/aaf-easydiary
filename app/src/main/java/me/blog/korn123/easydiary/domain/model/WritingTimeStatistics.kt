package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import java.time.Instant
import java.time.ZoneId

/**
 * One hour of the day together with the number of saved entries written in it, as the writing time chart draws the
 * day.
 *
 * @property hour the hour of the day the entries were written in, `0`..[WritingTimeStatistics.HOURS_PER_DAY] - 1.
 * @property diaryCount the number of saved entries written in that hour.
 */
data class WritingHourCount(
    val hour: Int,
    val diaryCount: Int,
)

/**
 * A part of the day the writing time chart summarizes the day in: four ranges of six hours each.
 *
 * The ranges are the halves of a day a writer speaks of, and each holds six whole hours, so the four counts add up
 * to the entries of the day and no boundary falls in the middle of an hour. [startHour] and [endHour] are the first
 * and the last hour of the range, so dawn is `0..5` and reads as `00–06` through [endHourExclusive].
 */
enum class WritingDaySegment(
    val startHour: Int,
    val endHour: Int,
) {
    /** `00:00–05:59`. */
    DAWN(0, 5),

    /** `06:00–11:59`. */
    MORNING(6, 11),

    /** `12:00–17:59`. */
    AFTERNOON(12, 17),

    /** `18:00–23:59`. */
    NIGHT(18, 23),
    ;

    /** The hour the range ends past, so the six hours read as `00–06` and not `00–05`. */
    val endHourExclusive: Int get() = endHour + 1

    /** Whether [hour] of the day belongs to this segment. */
    fun contains(hour: Int): Boolean = hour in startHour..endHour
}

/**
 * One segment of the day with how many entries it holds and the share of the day that is.
 *
 * @property segment the part of the day the row states.
 * @property diaryCount the saved entries written in the six hours of [segment].
 * @property percent the share of the day's entries as a whole percent: the four segments of a day add up to 100, so
 * the row reads as the part of the day it is instead of a number to weigh against the others.
 */
data class WritingSegmentShare(
    val segment: WritingDaySegment,
    val diaryCount: Int,
    val percent: Int,
)

/**
 * A day of writing, hour by hour, as the writing time chart reads it.
 *
 * [hours] always holds [WritingTimeStatistics.HOURS_PER_DAY] rows in order, an hour nothing was written in included:
 * the chart draws a day, so an hour of zero is a point of the line like any other and not a row to leave out.
 *
 * @property hours the entries of every hour of the day, `0`..`23` in order.
 * @property totalDiaryCount how many saved entries the day was counted from.
 * @property peakHour the hour the most entries were written in, `null` when no entry was counted. Hours of an equal
 * count keep the earlier one, so the peak of a day does not move between two openings of the screen.
 * @property peakDiaryCount how many entries [peakHour] holds.
 */
data class WritingTimeSummary(
    val hours: List<WritingHourCount>,
    val totalDiaryCount: Int,
    val peakHour: Int?,
    val peakDiaryCount: Int,
) {
    /** How many entries were written in [hour], `0` for a number outside the day. */
    fun countAt(hour: Int): Int = hours.getOrNull(hour)?.diaryCount ?: 0

    /**
     * The four segments of the day, dawn first, each with the entries it holds and its share of the day.
     *
     * It is read off [hours] instead of being handed in beside them, so the two ways of stating a day can never
     * disagree: a summary built from any hour rows still sums the same entries into its segments.
     */
    val segments: List<WritingSegmentShare> by lazy {
        WritingTimeStatistics.summarizeSegments(hours, totalDiaryCount)
    }

    /**
     * The segment the most entries were written in, `null` when no entry was counted. Segments of an equal count
     * keep the earlier one, the rule [peakHour] follows, so a tie does not move the busiest part of the day.
     */
    val peakSegment: WritingDaySegment?
        get() = segments.maxByOrNull { share -> share.diaryCount }?.takeIf { share -> share.diaryCount > 0 }?.segment

    /** Whether [segment] is the part of the day the most entries were written in. */
    fun isPeakSegment(segment: WritingDaySegment): Boolean = peakSegment == segment

    /** How many entries were written in the six hours of [segment], `0` when the day holds none of them. */
    fun countIn(segment: WritingDaySegment): Int =
        hours.filter { row -> segment.contains(row.hour) }.sumOf { row -> row.diaryCount }

    /**
     * The hour of [segment] the most entries were written in, `null` when the segment holds none of them.
     *
     * This is the hour a tap on the segment hands the chart: the busiest hour inside the part of the day that was
     * chosen, and the earlier hour of a tie so the same segment always opens on the same hour of the line.
     */
    fun peakHourIn(segment: WritingDaySegment): Int? =
        hours
            .filter { row -> segment.contains(row.hour) && row.diaryCount > 0 }
            .maxByOrNull { row -> row.diaryCount }
            ?.hour

    companion object {
        /** A day nothing was written in yet, which is what the chart shows until the entries are read. */
        val EMPTY =
            WritingTimeSummary(
                hours = WritingHourCounts.EVERY_HOUR,
                totalDiaryCount = 0,
                peakHour = null,
                peakDiaryCount = 0,
            )
    }
}

/** Every hour of a day counted as zero, rebuilt once instead of per empty chart. */
private object WritingHourCounts {
    val EVERY_HOUR: List<WritingHourCount> =
        (0 until WritingTimeStatistics.HOURS_PER_DAY).map { hour -> WritingHourCount(hour = hour, diaryCount = 0) }
}

/**
 * The distribution of a writer's entries over the hours of a day.
 *
 * An entry is counted in the hour its `currentTimeMillis` falls in, on the writer's own clock: the chart asks when
 * the writer wrote, not what the timestamp says in UTC. A draft row (a temporary entry) is not counted, the way the
 * symbol and tag statistics count saved entries only: the time a draft is written in is the time it is still being
 * written, and it only becomes part of the day when the writer saves it.
 *
 * Nothing here touches the database or the framework: the view model hands the entries over and the screen draws
 * what this returns, which keeps the counting and the peak rule testable on their own.
 */
object WritingTimeStatistics {
    const val HOURS_PER_DAY = 24

    /**
     * Sums [hours] into the four segments of the day, with each segment's share of [totalDiaryCount].
     *
     * The share is a whole percent and the four of a day add up to 100: rounding every segment on its own leaves a
     * day whose parts state 99% or 101%, so the percent points are first cut down and the points left over go to
     * the segments with the largest cut-off part, the way [TagStatistics.shares] turns counts into a ranking's
     * percents, and a tie keeps the order of the day. A day without an entry has no share to state, so every
     * segment states `0%`.
     */
    fun summarizeSegments(
        hours: List<WritingHourCount>,
        totalDiaryCount: Int,
    ): List<WritingSegmentShare> {
        val counts =
            WritingDaySegment.entries.map { segment ->
                hours.filter { row -> segment.contains(row.hour) }.sumOf { row -> row.diaryCount }
            }
        if (totalDiaryCount <= 0) {
            return WritingDaySegment.entries.mapIndexed { index, segment ->
                WritingSegmentShare(segment = segment, diaryCount = counts[index], percent = 0)
            }
        }

        val floors = counts.map { count -> (count.toLong() * PERCENT / totalDiaryCount).toInt() }
        val remainders = counts.map { count -> count.toLong() * PERCENT % totalDiaryCount }
        val pointsLeft = PERCENT - floors.sum()
        val byRemainder = counts.indices.sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        val percents = floors.toMutableList()
        byRemainder.take(pointsLeft.coerceIn(0, counts.size)).forEach { index -> percents[index] += 1 }

        return WritingDaySegment.entries.mapIndexed { index, segment ->
            WritingSegmentShare(segment = segment, diaryCount = counts[index], percent = percents[index])
        }
    }

    /**
     * Counts [diaries] into the hours of a day.
     *
     * @param zoneId the clock the hour is read on, the device's own by default.
     */
    fun summarize(
        diaries: List<Diary>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WritingTimeSummary {
        if (diaries.isEmpty()) return WritingTimeSummary.EMPTY

        val counts = IntArray(HOURS_PER_DAY)
        var total = 0
        diaries.forEach { diary ->
            if (diary.originDiaryId != DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT) return@forEach
            counts[hourOf(diary.currentTimeMillis, zoneId)]++
            total++
        }
        if (total == 0) return WritingTimeSummary.EMPTY

        var peakHour = 0
        for (hour in 1 until HOURS_PER_DAY) {
            // Strictly greater, so an hour that ties with the peak keeps the earlier one.
            if (counts[hour] > counts[peakHour]) peakHour = hour
        }

        return WritingTimeSummary(
            hours = (0 until HOURS_PER_DAY).map { hour -> WritingHourCount(hour = hour, diaryCount = counts[hour]) },
            totalDiaryCount = total,
            peakHour = peakHour,
            peakDiaryCount = counts[peakHour],
        )
    }

    private fun hourOf(
        timeMillis: Long,
        zoneId: ZoneId,
    ): Int = Instant.ofEpochMilli(timeMillis).atZone(zoneId).hour

    private const val PERCENT = 100
}
