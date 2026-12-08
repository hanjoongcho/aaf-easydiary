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
 * The chart draws a whole day in its half hours, so the tests pin what the day holds: the half hour an entry falls in,
 * the half hours nothing was written in that are still part of the line, the peak of a day and the year of a tie, the
 * clock the half hour is read on, and that a draft row does not count until it is saved. They pin the empty case as
 * well, which is what lets the chart tell a day without entries from a day of zeros.
 *
 * The four segments under the line are pinned the same way: which half hours each of them holds, that the four add up
 * to the day, that their percents add up to 100, the busiest segment and the earlier one of a tie, and the half hour a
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

    /** The half hour `hour:minute` of a day is counted in. */
    private fun slotOf(
        hour: Int,
        minute: Int,
    ): Int = hour * WritingTimeStatistics.SLOTS_PER_HOUR + minute / MINUTES_PER_SLOT

    @Test
    fun `an entry is counted in the half hour it was written in`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(0, 5)),
                    diary(millisAt(9, 12)),
                    diary(millisAt(9, 29)),
                    diary(millisAt(22, 30)),
                    diary(millisAt(22, 58)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(1, summary.countAt(slotOf(0, 5)))
        assertEquals(2, summary.countAt(slotOf(9, 12)))
        assertEquals(2, summary.countAt(slotOf(22, 30)))
        assertEquals(5, summary.totalDiaryCount)
    }

    @Test
    fun `the minute an hour turns on starts the next half hour`() {
        val summary =
            WritingTimeStatistics.summarize(
                listOf(
                    diary(millisAt(9, 29)),
                    diary(millisAt(9, 30)),
                    diary(millisAt(23, 59)),
                ),
                zoneId = SEOUL,
            )

        assertEquals(1, summary.countAt(18))
        assertEquals(1, summary.countAt(19))
        // The last half hour of the day is slot 47, and no entry is counted past it.
        assertEquals(1, summary.countAt(WritingTimeStatistics.SLOTS_PER_DAY - 1))
        assertEquals(3, summary.totalDiaryCount)
    }

    @Test
    fun `every half hour of the day is listed, the ones nothing was written in included`() {
        val summary = WritingTimeStatistics.summarize(listOf(diary(millisAt(14, 30))), zoneId = SEOUL)

        assertEquals(WritingTimeStatistics.SLOTS_PER_DAY, summary.slots.size)
        assertEquals((0 until WritingTimeStatistics.SLOTS_PER_DAY).toList(), summary.slots.map { it.slot })
        assertEquals(listOf(slotOf(14, 30)), summary.slots.filter { it.diaryCount > 0 }.map { it.slot })
    }

    @Test
    fun `the half hour with the most entries is the peak`() {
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

        // 21:05 and 21:25 are the first half hour of 21:00 and 21:45 is the second.
        assertEquals(slotOf(21, 0), summary.peakSlot)
        assertEquals(2, summary.peakDiaryCount)
        assertEquals(1, summary.countAt(slotOf(21, 30)))
    }

    @Test
    fun `a half hour that ties with the peak keeps the earlier one`() {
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

        assertEquals(slotOf(6, 30), summary.peakSlot)
        assertEquals(2, summary.peakDiaryCount)
        assertEquals(2, summary.countAt(slotOf(19, 0)))
    }

    @Test
    fun `the half hour is read on the writer's clock`() {
        val written = millisAt(hour = 23, minute = 30, zone = ZoneId.of("UTC"))

        val summary = WritingTimeStatistics.summarize(listOf(diary(written)), zoneId = SEOUL)

        // 23:30 UTC is 08:30 of the next day in Seoul, which is the half hour the writer saw when it was written.
        assertEquals(slotOf(8, 30), summary.peakSlot)
        assertEquals(0, summary.countAt(slotOf(23, 30)))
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
        assertEquals(1, summary.countAt(slotOf(10, 45)))
        assertEquals(0, summary.countAt(slotOf(10, 15)))
    }

    @Test
    fun `a day without entries has no peak and counts every half hour as zero`() {
        val empty = WritingTimeStatistics.summarize(emptyList(), zoneId = SEOUL)
        val draftsOnly = WritingTimeStatistics.summarize(listOf(diary(millisAt(12), originId = 3L)), zoneId = SEOUL)

        listOf(empty, draftsOnly).forEach { summary ->
            assertEquals(0, summary.totalDiaryCount)
            assertNull(summary.peakSlot)
            assertEquals(0, summary.peakDiaryCount)
            assertEquals(WritingTimeStatistics.SLOTS_PER_DAY, summary.slots.size)
            assertEquals(0, summary.slots.sumOf { it.diaryCount })
        }
    }

    @Test
    fun `a half hour written twice is counted twice whatever the entry order is`() {
        val entries = listOf(diary(millisAt(4, 10)), diary(millisAt(16, 10)), diary(millisAt(4, 15)))

        val summary = WritingTimeStatistics.summarize(entries, zoneId = SEOUL)
        val reversed = WritingTimeStatistics.summarize(entries.reversed(), zoneId = SEOUL)

        assertEquals(2, summary.countAt(slotOf(4, 0)))
        assertEquals(1, summary.countAt(slotOf(16, 0)))
        assertEquals(0, summary.countAt(slotOf(4, 30)))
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
    fun `a segment holds twelve half hours, six hours of the day`() {
        WritingDaySegment.entries.forEach { segment ->
            val slots = segment.endSlot - segment.startSlot + 1
            assertEquals(WritingTimeStatistics.HOURS_PER_SEGMENT * WritingTimeStatistics.SLOTS_PER_HOUR, slots)
        }

        // Every half hour of the day is in exactly one segment, and no half hour is in two.
        (0 until WritingTimeStatistics.SLOTS_PER_DAY).forEach { slot ->
            assertEquals(1, WritingDaySegment.entries.count { segment -> segment.containsSlot(slot) })
        }
    }

    @Test
    fun `a half hour on a boundary belongs to the segment that starts there`() {
        // One entry in every half hour the boundaries touch: 05:59 stays in dawn, 06:00 opens the morning, and so on.
        val boundaryMinutes = listOf(5 to 59, 6 to 0, 11 to 59, 12 to 0, 17 to 59, 18 to 0, 23 to 30, 23 to 59)
        val summary =
            WritingTimeStatistics.summarize(
                boundaryMinutes.map { (hour, minute) -> diary(millisAt(hour, minute)) },
                zoneId = SEOUL,
            )

        assertEquals(1, summary.countIn(WritingDaySegment.DAWN))
        assertEquals(2, summary.countIn(WritingDaySegment.MORNING))
        assertEquals(2, summary.countIn(WritingDaySegment.AFTERNOON))
        assertEquals(3, summary.countIn(WritingDaySegment.NIGHT))
        assertEquals(0, WritingDaySegment.DAWN.startSlot)
        assertEquals(11, WritingDaySegment.DAWN.endSlot)
        assertEquals(12, WritingDaySegment.MORNING.startSlot)
        assertEquals(23, WritingDaySegment.MORNING.endSlot)
        assertEquals(24, WritingDaySegment.AFTERNOON.startSlot)
        assertEquals(35, WritingDaySegment.AFTERNOON.endSlot)
        assertEquals(36, WritingDaySegment.NIGHT.startSlot)
        assertEquals(WritingTimeStatistics.SLOTS_PER_DAY - 1, WritingDaySegment.NIGHT.endSlot)
        assertEquals(6, WritingDaySegment.DAWN.endHourExclusive)
        assertEquals(12, WritingDaySegment.MORNING.endHourExclusive)
        assertEquals(18, WritingDaySegment.AFTERNOON.endHourExclusive)
        assertEquals(24, WritingDaySegment.NIGHT.endHourExclusive)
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
    fun `a segment opens the chart on its busiest half hour`() {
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

        // The earlier half hour of a tie, and nothing for a segment the day holds no entry in.
        assertEquals(slotOf(3, 0), summary.peakSlotIn(WritingDaySegment.DAWN))
        assertEquals(slotOf(21, 0), summary.peakSlotIn(WritingDaySegment.NIGHT))
        assertNull(summary.peakSlotIn(WritingDaySegment.MORNING))
        assertNull(summary.peakSlotIn(WritingDaySegment.AFTERNOON))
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
        const val MINUTES_PER_SLOT = 30
    }
}
