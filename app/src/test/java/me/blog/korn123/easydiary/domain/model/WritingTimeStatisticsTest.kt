package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * The writing time distribution of the writing time chart.
 *
 * The chart draws a whole day, so the tests pin what the day holds: the hour an entry falls in, the hours nothing
 * was written in that are still part of the line, the peak of a day and the year of a tie, the clock the hour is
 * read on, and that a draft row does not count until it is saved. They pin the empty case as well, which is what
 * lets the chart tell a day without entries from a day of zeros.
 *
 * The four segments under the line are pinned the same way: which hours each of them holds, that the four add up to
 * the day, that their percents add up to 100, the busiest segment and the earlier one of a tie, and the hour a
 * segment opens the line on.
 */
class WritingTimeStatisticsTest {
    private fun diary(
        timeMillis: Long,
        originId: Long = DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT,
    ) = Diary(currentTimeMillis = timeMillis, originDiaryId = originId)

    private fun millisAt(
        hour: Int,
        minute: Int = 0,
        zone: ZoneId = SEOUL,
    ): Long = LocalDateTime.of(2026, 12, 1, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `an entry is counted in the hour it was written in`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(0, 5)),
                    diary(millisAt(9, 12)),
                    diary(millisAt(22, 30)),
                    diary(millisAt(22, 58)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(1, summary.countAt(0))
        assertEquals(1, summary.countAt(9))
        assertEquals(2, summary.countAt(22))
        assertEquals(4, summary.totalDiaryCount)
    }

    @Test
    fun `every hour of the day is listed, the ones nothing was written in included`() {
        val summary = WritingTimeStatistics.summarize(listOf(diary(millisAt(14, 30))), zoneId = SEOUL)

        assertEquals(WritingTimeStatistics.HOURS_PER_DAY, summary.hours.size)
        assertEquals((0 until WritingTimeStatistics.HOURS_PER_DAY).toList(), summary.hours.map { it.hour })
        assertEquals(listOf(14), summary.hours.filter { it.diaryCount > 0 }.map { it.hour })
    }

    @Test
    fun `the hour with the most entries is the peak`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(7, 10)),
                    diary(millisAt(21, 5)),
                    diary(millisAt(21, 25)),
                    diary(millisAt(21, 45)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(21, summary.peakHour)
        assertEquals(3, summary.peakDiaryCount)
    }

    @Test
    fun `an hour that ties with the peak keeps the earlier hour`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(6, 40)),
                    diary(millisAt(6, 50)),
                    diary(millisAt(19, 5)),
                    diary(millisAt(19, 15)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(6, summary.peakHour)
        assertEquals(2, summary.peakDiaryCount)
        assertEquals(2, summary.countAt(19))
    }

    @Test
    fun `the hour is read on the writer's clock`() {
        val written = millisAt(hour = 23, minute = 30, zone = ZoneId.of("UTC"))

        val summary = WritingTimeStatistics.summarize(listOf(diary(written)), zoneId = SEOUL)

        // 23:30 UTC is 08:30 of the next day in Seoul, which is the hour the writer saw when the entry was written.
        assertEquals(8, summary.peakHour)
        assertEquals(0, summary.countAt(23))
    }

    @Test
    fun `a draft row is not counted`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(10, 15), originId = 11L),
                    diary(millisAt(10, 45)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(1, summary.totalDiaryCount)
        assertEquals(1, summary.countAt(10))
    }

    @Test
    fun `a day without entries has no peak and counts every hour as zero`() {
        val empty = WritingTimeStatistics.summarize(emptyList(), zoneId = SEOUL)
        val draftsOnly = WritingTimeStatistics.summarize(listOf(diary(millisAt(12), originId = 3L)), zoneId = SEOUL)

        listOf(empty, draftsOnly).forEach { summary ->
            assertEquals(0, summary.totalDiaryCount)
            assertNull(summary.peakHour)
            assertEquals(0, summary.peakDiaryCount)
            assertEquals(WritingTimeStatistics.HOURS_PER_DAY, summary.hours.size)
            assertEquals(0, summary.hours.sumOf { it.diaryCount })
        }
    }

    @Test
    fun `an hour written twice is counted twice whatever the entry order is`() {
        val entries = listOf(diary(millisAt(4, 10)), diary(millisAt(16, 10)), diary(millisAt(4, 40)))

        val summary = WritingTimeStatistics.summarize(entries, zoneId = SEOUL)
        val reversed = WritingTimeStatistics.summarize(entries.reversed(), zoneId = SEOUL)

        assertEquals(2, summary.countAt(4))
        assertEquals(summary, reversed)
    }

    @Test
    fun `the four segments of a day add up to the day`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(1, 10)),
                    diary(millisAt(5, 59)),
                    diary(millisAt(8, 0)),
                    diary(millisAt(9, 30)),
                    diary(millisAt(12, 1)),
                    diary(millisAt(20, 15)),
                    diary(millisAt(23, 55)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(
            listOf(WritingDaySegment.DAWN, WritingDaySegment.MORNING, WritingDaySegment.AFTERNOON, WritingDaySegment.NIGHT),
            summary.segments.map { it.segment },
        )
        assertEquals(listOf(2, 2, 1, 2), summary.segments.map { it.diaryCount })
        assertEquals(summary.totalDiaryCount, summary.segments.sumOf { it.diaryCount })
        assertEquals(2, summary.countIn(WritingDaySegment.MORNING))
    }

    @Test
    fun `an hour on a boundary belongs to the segment that starts there`() {
        // One entry in every hour the boundaries touch: 05 stays in dawn, 06 opens the morning, and so on.
        val summary =
            WritingTimeStatistics.summarize(
                listOf(0, 5, 6, 11, 12, 17, 18, 23).map { hour -> diary(millisAt(hour, 30)) },
                zoneId = SEOUL,
            )

        assertEquals(listOf(2, 2, 2, 2), summary.segments.map { it.diaryCount })
        assertEquals(2, summary.countIn(WritingDaySegment.DAWN))
        assertEquals(6, WritingDaySegment.DAWN.endHourExclusive)
        assertEquals(12, WritingDaySegment.MORNING.endHourExclusive)
        assertEquals(18, WritingDaySegment.AFTERNOON.endHourExclusive)
        assertEquals(24, WritingDaySegment.NIGHT.endHourExclusive)
        // Every hour of the day is in exactly one segment, and no hour is in two.
        (0 until WritingTimeStatistics.HOURS_PER_DAY).forEach { hour ->
            assertEquals(1, WritingDaySegment.entries.count { segment -> segment.contains(hour) })
        }
    }

    @Test
    fun `the segments state the day in percents that add up to 100`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(2, 10)),
                    diary(millisAt(7, 10)),
                    diary(millisAt(8, 10)),
                    diary(millisAt(19, 10)),
                    diary(millisAt(20, 10)),
                    diary(millisAt(21, 10)),
                    diary(millisAt(22, 10)),
                ),
                zoneId = SEOUL,
            )

        // 1 of 7, 2 of 7, none and 4 of 7 cut down are 14 + 28 + 0 + 57 = 99: the point left over goes to the
        // largest cut-off part, which is the morning, and not on the last segment.
        assertEquals(listOf(14, 29, 0, 57), summary.segments.map { it.percent })
        assertEquals(100, summary.segments.sumOf { it.percent })
    }

    @Test
    fun `the busiest segment is stated, the earlier one of a tie`() {
        val tied =
            WritingTimeStatistics.summarize(
                listOf(diary(millisAt(3, 0)), diary(millisAt(4, 0)), diary(millisAt(13, 0)), diary(millisAt(14, 0))),
                zoneId = SEOUL,
            )
        val night =
            WritingTimeStatistics.summarize(
                listOf(diary(millisAt(3, 0)), diary(millisAt(20, 0)), diary(millisAt(21, 0)), diary(millisAt(22, 0))),
                zoneId = SEOUL,
            )

        assertEquals(WritingDaySegment.DAWN, tied.peakSegment)
        assertEquals(WritingDaySegment.NIGHT, night.peakSegment)
        assertEquals(true, night.isPeakSegment(WritingDaySegment.NIGHT))
        assertEquals(false, night.isPeakSegment(WritingDaySegment.MORNING))
    }

    @Test
    fun `a segment opens the chart on its busiest hour`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(3, 10)),
                    diary(millisAt(3, 40)),
                    diary(millisAt(4, 20)),
                    diary(millisAt(21, 5)),
                    diary(millisAt(21, 25)),
                ),
                zoneId = SEOUL,
            )

        // The earlier hour of a tie, and nothing for a segment the day holds no entry in.
        assertEquals(3, summary.peakHourIn(WritingDaySegment.DAWN))
        assertEquals(21, summary.peakHourIn(WritingDaySegment.NIGHT))
        assertNull(summary.peakHourIn(WritingDaySegment.MORNING))
        assertNull(summary.peakHourIn(WritingDaySegment.AFTERNOON))
    }

    @Test
    fun `a day without entries has no share and no busiest segment`() {
        val summary = WritingTimeStatistics.summarize(emptyList(), zoneId = SEOUL)

        assertEquals(WritingDaySegment.entries, summary.segments.map { it.segment })
        assertEquals(listOf(0, 0, 0, 0), summary.segments.map { it.diaryCount })
        assertEquals(listOf(0, 0, 0, 0), summary.segments.map { it.percent })
        assertNull(summary.peakSegment)
    }

    private companion object {
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
