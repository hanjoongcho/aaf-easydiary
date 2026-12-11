package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DAILY_SCALE
import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The weights the weight chart reads out of the entries.
 *
 * The chart states the weights written in the titles of the entries that carry the weight symbol, so the tests pin
 * what it reads: the first number of a title, a title without one left out, a draft left out until it is saved, and
 * the order the entries are drawn in. They pin the two ways the chart draws them as well — a point per entry, and the
 * twelve monthly averages of a year — including the average the y-axis window is centred on and the axis that follows
 * from it.
 */
class WeightStatisticsTest {
    private fun diary(
        timeMillis: Long,
        title: String,
        dateString: String? = null,
        originId: Long = DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT,
    ) = Diary(
        currentTimeMillis = timeMillis,
        title = title,
        dateString = dateString,
        symbolSequence = DAILY_SCALE,
        originDiaryId = originId,
    )

    private fun entry(
        timeMillis: Long,
        weightKg: Float,
        dateString: String? = null,
    ) = WeightEntry(timeMillis = timeMillis, dateString = dateString, weightKg = weightKg)

    @Test
    fun `a title is read for its first number`() {
        assertEquals(70.5F, WeightStatistics.weightOf(diary(0L, "70.5"))!!, DELTA)
        assertEquals(70.5F, WeightStatistics.weightOf(diary(0L, "체중 70.5kg"))!!, DELTA)
        assertEquals(68F, WeightStatistics.weightOf(diary(0L, "68"))!!, DELTA)
    }

    @Test
    fun `a title without a number is not a weight`() {
        assertNull(WeightStatistics.weightOf(diary(0L, "오늘은 산책")))
        assertNull(WeightStatistics.weightOf(diary(0L, "")))
    }

    @Test
    fun `entries are read in the order they were written and a draft is left out`() {
        val entries =
            WeightStatistics.entriesOf(
                listOf(
                    diary(3_000L, "70.5", "2026-12-03"),
                    diary(1_000L, "71.2", "2026-12-01"),
                    diary(2_000L, "prose", "2026-12-02"),
                    diary(4_000L, "69.8", "2026-12-04", originId = 7L),
                ),
            )

        assertEquals(listOf(1_000L, 3_000L), entries.map { entry -> entry.timeMillis })
        assertEquals(listOf(71.2F, 70.5F), entries.map { entry -> entry.weightKg })
    }

    @Test
    fun `one point per entry in the order they were written`() {
        val summary =
            WeightStatistics.summarize(
                listOf(entry(1_000L, 71F), entry(2_000L, 70F), entry(3_000L, 72F)),
                WeightChartMode.ENTRY,
            )

        assertEquals(WeightChartMode.ENTRY, summary.mode)
        assertEquals(3, summary.entryCount)
        assertEquals(1, summary.series.size)
        assertEquals(listOf(0, 1, 2), summary.series.first().points.map { point -> point.x })
        assertEquals(listOf(71F, 70F, 72F), summary.series.first().points.map { point -> point.weightKg })
        assertEquals(71F, summary.averageKg!!, DELTA)
        assertEquals(3, summary.pointCount)
        assertTrue(!summary.isEmpty)
    }

    @Test
    fun `the axis is ten kilograms around the average`() {
        val summary = WeightStatistics.summarize(listOf(entry(1_000L, 71F), entry(2_000L, 73F)), WeightChartMode.ENTRY)

        assertEquals(72F, summary.averageKg!!, DELTA)
        assertEquals(62F, summary.axis.minKg, DELTA)
        assertEquals(82F, summary.axis.maxKg, DELTA)
        assertEquals(20F, summary.axis.spanKg, DELTA)
    }

    @Test
    fun `a chart without an entry has nothing to draw`() {
        val summary = WeightStatistics.summarize(emptyList<WeightEntry>(), WeightChartMode.MONTHLY)

        assertTrue(summary.isEmpty)
        assertEquals(WeightChartMode.MONTHLY, summary.mode)
        assertNull(summary.averageKg)
        assertEquals(WeightAxis(0F, 0F), summary.axis)
    }

    @Test
    fun `a year is drawn as the average of each month, the earlier year first`() {
        val summary =
            WeightStatistics.summarize(
                listOf(
                    entry(1_000L, 72F, "2025-01-05"),
                    entry(2_000L, 74F, "2025-01-25"),
                    entry(3_000L, 70F, "2025-03-02"),
                    entry(4_000L, 68F, "2026-03-09"),
                    entry(5_000L, 69F, "2026-11-30"),
                ),
                WeightChartMode.MONTHLY,
            )

        assertEquals(listOf("2025", "2026"), summary.series.map { series -> series.label })
        val first = summary.series.first()
        assertEquals(listOf(1, 3), first.points.map { point -> point.x })
        assertEquals(73F, first.points.first().weightKg, DELTA)
        assertEquals(70F, first.points.last().weightKg, DELTA)
        val second = summary.series.last()
        assertEquals(listOf(3, 11), second.points.map { point -> point.x })
        assertEquals(68F, second.points.first().weightKg, DELTA)
        assertEquals(12, summary.pointCount)
        assertEquals(5, summary.entryCount)
        assertEquals(70.6F, summary.averageKg!!, DELTA)
    }

    @Test
    fun `a month without a weight is not a point of the line`() {
        val summary =
            WeightStatistics.summarize(
                listOf(entry(1_000L, 70F, "2026-02-11"), entry(2_000L, 71F, "2026-08-11")),
                WeightChartMode.MONTHLY,
            )

        // Two points eight months apart: the months between them hold no weight and are not drawn on the baseline.
        assertEquals(listOf(2, 8), summary.series.first().points.map { point -> point.x })
    }

    @Test
    fun `an entry without a day is drawn per entry but left out of the months`() {
        val entries = listOf(entry(1_000L, 70F, "2026-02-11"), entry(2_000L, 72F, null))

        val perEntry = WeightStatistics.summarize(entries, WeightChartMode.ENTRY)
        val perMonth = WeightStatistics.summarize(entries, WeightChartMode.MONTHLY)

        assertEquals(2, perEntry.entryCount)
        assertEquals(71F, perEntry.averageKg!!, DELTA)
        assertEquals(1, perMonth.entryCount)
        assertEquals(70F, perMonth.averageKg!!, DELTA)
    }

    @Test
    fun `a month of the year is written with two digits`() {
        assertEquals("01", WeightStatistics.formatMonth(1))
        assertEquals("09", WeightStatistics.formatMonth(9))
        assertEquals("12", WeightStatistics.formatMonth(12))
    }

    @Test
    fun `a weight is written to its tenth, a whole one without the trailing zero`() {
        assertEquals("70", WeightStatistics.formatWeight(70F))
        assertEquals("70.5", WeightStatistics.formatWeight(70.5F))
        assertEquals("62.5", WeightStatistics.formatWeight(62.5F))
    }

    private companion object {
        const val DELTA = 0.001F
    }
}
