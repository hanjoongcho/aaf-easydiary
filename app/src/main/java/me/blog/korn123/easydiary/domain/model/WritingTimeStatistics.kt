package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import java.time.Instant
import java.time.ZoneId

/**
 * One half hour of the day together with the number of saved entries written in it, as the writing time chart draws
 * the day.
 *
 * The day is cut in half hours instead of hours because the line of the chart is read for the shape of a day, and a
 * day of two half hours that differ (a long entry started at `08:00` and a second one at `08:40`) reads differently
 * at that resolution than a day of one busy hour.
 *
 * @property slot the half hour of the day the entries were written in, `0`..[WritingTimeStatistics.SLOTS_PER_DAY] -
 * 1: `0` is `00:00–00:29`, `1` is `00:30–00:59`, and `47` is `23:30–23:59`.
 * @property diaryCount the number of saved entries written in that half hour.
 */
data class WritingSlotCount(
    val slot: Int,
    val diaryCount: Int,
)

/**
 * A part of the day the writing time chart summarizes the day in: four ranges of six hours each.
 *
 * The ranges are the halves of a day a writer speaks of, and each holds twelve whole half hours, so the four counts
 * add up to the entries of the day. [startHour] and [endHour] are the first and the last hour of the range, so dawn is
 * `0..5` and reads as `00–06` through [endHourExclusive]; [startSlot] and [endSlot] are the first and the last half
 * hour of it, which is what [containsSlot] reads.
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

    /** The first half hour of the range: `0`, `12`, `24` and `36`. */
    val startSlot: Int get() = startHour * WritingTimeStatistics.SLOTS_PER_HOUR

    /** The last half hour of the range: `11`, `23`, `35` and `47`. */
    val endSlot: Int get() = endHourExclusive * WritingTimeStatistics.SLOTS_PER_HOUR - 1

    /** Whether half hour [slot] of the day belongs to this segment. */
    fun containsSlot(slot: Int): Boolean = slot in startSlot..endSlot
}

/**
 * One segment of the day with how many entries it holds and the share of the day that is.
 *
 * @property segment the part of the day the row states.
 * @property diaryCount the saved entries written in the twelve half hours of [segment].
 * @property percent the share of the day's entries as a whole percent: the four segments of a day add up to 100, so
 * the row reads as the part of the day it is instead of a number to weigh against the others.
 */
data class WritingSegmentShare(
    val segment: WritingDaySegment,
    val diaryCount: Int,
    val percent: Int,
)

/**
 * A day of writing, half hour by half hour, as the writing time chart reads it.
 *
 * [slots] always holds [WritingTimeStatistics.SLOTS_PER_DAY] rows in order, a half hour nothing was written in
 * included: the chart draws a day, so a half hour of zero is a point of the line like any other and not a row to
 * leave out.
 *
 * @property slots the entries of every half hour of the day, `0`..`47` in order.
 * @property totalDiaryCount how many saved entries the day was counted from.
 * @property peakSlot the half hour the most entries were written in, `null` when no entry was counted. Half hours of
 * an equal count keep the earlier one, so the peak of a day does not move between two openings of the screen.
 * @property peakDiaryCount how many entries [peakSlot] holds.
 */
data class WritingTimeSummary(
    val slots: List<WritingSlotCount>,
    val totalDiaryCount: Int,
    val peakSlot: Int?,
    val peakDiaryCount: Int,
) {
    /** How many entries were written in [slot], `0` for a number outside the day. */
    fun countAt(slot: Int): Int = slots.getOrNull(slot)?.diaryCount ?: 0

    /**
     * The four segments of the day, dawn first, each with the entries it holds and its share of the day.
     *
     * It is read off [slots] instead of being handed in beside them, so the two ways of stating a day can never
     * disagree: a summary built from any half hour rows still sums the same entries into its segments.
     */
    val segments: List<WritingSegmentShare> by lazy {
        WritingTimeStatistics.summarizeSegments(slots, totalDiaryCount)
    }

    /**
     * The segment the most entries were written in, `null` when no entry was counted. Segments of an equal count
     * keep the earlier one, the rule [peakSlot] follows, so a tie does not move the busiest part of the day.
     */
    val peakSegment: WritingDaySegment?
        get() = segments.maxByOrNull { share -> share.diaryCount }?.takeIf { share -> share.diaryCount > 0 }?.segment

    /** Whether [segment] is the part of the day the most entries were written in. */
    fun isPeakSegment(segment: WritingDaySegment): Boolean = peakSegment == segment

    /** How many entries were written in the twelve half hours of [segment], `0` when the day holds none of them. */
    fun countIn(segment: WritingDaySegment): Int =
        slots.filter { row -> segment.containsSlot(row.slot) }.sumOf { row -> row.diaryCount }

    /**
     * The half hour of [segment] the most entries were written in, `null` when the segment holds none of them.
     *
     * This is the half hour a tap on the segment hands the chart: the busiest half hour inside the part of the day
     * that was chosen, and the earlier half hour of a tie so the same segment always opens on the same point of the
     * line.
     */
    fun peakSlotIn(segment: WritingDaySegment): Int? =
        slots
            .filter { row -> segment.containsSlot(row.slot) && row.diaryCount > 0 }
            .maxByOrNull { row -> row.diaryCount }
            ?.slot

    companion object {
        /** A day nothing was written in yet, which is what the chart shows until the entries are read. */
        val EMPTY =
            WritingTimeSummary(
                slots = WritingSlotCounts.EVERY_SLOT,
                totalDiaryCount = 0,
                peakSlot = null,
                peakDiaryCount = 0,
            )
    }
}

/** Every half hour of a day counted as zero, rebuilt once instead of per empty chart. */
private object WritingSlotCounts {
    val EVERY_SLOT: List<WritingSlotCount> =
        (0 until WritingTimeStatistics.SLOTS_PER_DAY).map { slot -> WritingSlotCount(slot = slot, diaryCount = 0) }
}

/**
 * The distribution of a writer's entries over the half hours of a day.
 *
 * An entry is counted in the half hour its `currentTimeMillis` falls in, on the writer's own clock: the chart asks
 * when the writer wrote, not what the timestamp says in UTC. A draft row (a temporary entry) is not counted, the way
 * the symbol and tag statistics count saved entries only: the time a draft is written in is the time it is still
 * being written, and it only becomes part of the day when the writer saves it.
 *
 * Nothing here touches the database or the framework: the view model hands the entries over and the screen draws
 * what this returns, which keeps the counting and the peak rule testable on their own.
 */
object WritingTimeStatistics {
    /** How many half hours a day is drawn in: `00:00–00:29` through `23:30–23:59`. */
    const val SLOTS_PER_DAY = 48

    /** How many half hours one hour holds, which turns an hour of the day into its first half hour. */
    const val SLOTS_PER_HOUR = 2

    /** How many hours of the day a segment of the day holds, `06:00` to `12:00` for the morning. */
    const val HOURS_PER_SEGMENT = 6

    /**
     * Sums [slots] into the four segments of the day, with each segment's share of [totalDiaryCount].
     *
     * The share is a whole percent and the four of a day add up to 100: rounding every segment on its own leaves a
     * day whose parts state 99% or 101%, so the percent points are first cut down and the points left over go to
     * the segments with the largest cut-off part, the way [TagStatistics.shares] turns counts into a ranking's
     * percents, and a tie keeps the order of the day. A day without an entry has no share to state, so every
     * segment states `0%`.
     */
    fun summarizeSegments(
        slots: List<WritingSlotCount>,
        totalDiaryCount: Int,
    ): List<WritingSegmentShare> {
        val counts =
            WritingDaySegment.entries.map { segment ->
                slots.filter { row -> segment.containsSlot(row.slot) }.sumOf { row -> row.diaryCount }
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
     * Counts [diaries] into the half hours of a day.
     *
     * @param zoneId the clock the half hour is read on, the device's own by default.
     */
    fun summarize(
        diaries: List<Diary>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WritingTimeSummary {
        if (diaries.isEmpty()) return WritingTimeSummary.EMPTY

        val counts = IntArray(SLOTS_PER_DAY)
        var total = 0
        diaries.forEach { diary ->
            if (diary.originDiaryId != DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT) return@forEach
            counts[slotOf(diary.currentTimeMillis, zoneId)]++
            total++
        }
        if (total == 0) return WritingTimeSummary.EMPTY

        var peakSlot = 0
        for (slot in 1 until SLOTS_PER_DAY) {
            // Strictly greater, so a half hour that ties with the peak keeps the earlier one.
            if (counts[slot] > counts[peakSlot]) peakSlot = slot
        }

        return WritingTimeSummary(
            slots = (0 until SLOTS_PER_DAY).map { slot -> WritingSlotCount(slot = slot, diaryCount = counts[slot]) },
            totalDiaryCount = total,
            peakSlot = peakSlot,
            peakDiaryCount = counts[peakSlot],
        )
    }

    /** The half hour of the day [timeMillis] falls in, `0` for `00:00–00:29` and `47` for `23:30–23:59`. */
    private fun slotOf(
        timeMillis: Long,
        zoneId: ZoneId,
    ): Int {
        val time = Instant.ofEpochMilli(timeMillis).atZone(zoneId)
        return time.hour * SLOTS_PER_HOUR + time.minute / MINUTES_PER_SLOT
    }

    private const val MINUTES_PER_SLOT = 30
    private const val PERCENT = 100
}
