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
}
