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

    private companion object {
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
