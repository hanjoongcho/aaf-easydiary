package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The symbol ranking of the all-symbol statistics.
 *
 * The screen lists every symbol the entries carry, so the tests pin what the ranking holds: the order by count, the
 * order of equal counts, that an entry without a symbol is not counted, and that a draft row does not count until
 * it is saved. They pin the empty case as well, which is what lets the screen tell an empty chart from a chart of
 * empty rows.
 */
class SymbolStatisticsTest {
    private fun diary(
        sequence: Int,
        originId: Long = DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT,
    ) = Diary(symbolSequence = sequence, originDiaryId = originId)

    private fun usage(
        sequence: Int,
        count: Int,
    ) = SymbolUsageCount(symbolSequence = sequence, diaryCount = count)

    @Test
    fun `the symbols the most entries carry come first`() {
        val ranked =
            SymbolStatistics.ranked(
                listOf(
                    diary(3),
                    diary(7),
                    diary(7),
                    diary(7),
                    diary(12),
                    diary(12),
                ),
            )

        assertEquals(listOf(usage(7, 3), usage(12, 2), usage(3, 1)), ranked)
    }

    @Test
    fun `equal counts are ordered by sequence`() {
        val ranked =
            SymbolStatistics.ranked(
                listOf(
                    diary(30),
                    diary(2),
                    diary(14),
                ),
            )

        assertEquals(listOf(2, 14, 30), ranked.map { it.symbolSequence })
    }

    @Test
    fun `equal counts keep one order whatever the entry order is`() {
        val entries = listOf(diary(9), diary(4), diary(9), diary(4))

        assertEquals(
            SymbolStatistics.ranked(entries),
            SymbolStatistics.ranked(entries.reversed()),
        )
    }

    @Test
    fun `an entry without a symbol is not counted`() {
        val ranked = SymbolStatistics.ranked(listOf(diary(0), diary(0), diary(5)))

        assertEquals(listOf(usage(5, 1)), ranked)
    }

    @Test
    fun `a draft row is not counted`() {
        val ranked =
            SymbolStatistics.ranked(
                listOf(
                    diary(5, originId = 11L),
                    diary(5),
                ),
            )

        assertEquals(listOf(usage(5, 1)), ranked)
    }

    @Test
    fun `no entry with a symbol gives an empty ranking`() {
        assertTrue(SymbolStatistics.ranked(listOf(diary(0), diary(0, originId = 3L))).isEmpty())
        assertTrue(SymbolStatistics.ranked(emptyList()).isEmpty())
    }
}
