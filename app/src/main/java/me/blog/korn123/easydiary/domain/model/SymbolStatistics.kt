package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.DiaryEditingConstants

/**
 * One symbol together with the number of saved entries that carry it, as the all-symbol statistics lists it.
 *
 * @property symbolSequence the symbol the entries point at. It is what a flavor turns into an icon and, where the
 * flavor knows the symbol, into a name.
 * @property diaryCount the number of saved entries that carry the symbol.
 */
data class SymbolUsageCount(
    val symbolSequence: Int,
    val diaryCount: Int,
)

/**
 * The ranking the all-symbol statistics draws from the entries of the writer.
 *
 * A symbol no entry carries is left out, and so is an entry without a symbol: a chart of what the entries are
 * tagged with has nothing to draw for them, and leaving them out is what lets the screen tell an empty chart from
 * a chart of empty rows. A draft row (a temporary entry) is not counted either, the way the tag statistics count
 * saved entries only: the symbol a draft will carry is chosen when the entry is saved, not while it is being
 * written.
 *
 * The ranking is ordered by the number of entries that carry a symbol, and a tie by the symbol sequence, so the
 * same counts always come out in the same order instead of moving between two openings of the screen.
 *
 * Nothing here touches the database or the framework: the view model hands the entries over and the screen draws
 * what this returns, which keeps the rule testable on its own.
 */
object SymbolStatistics {
    private const val NO_SYMBOL = 0

    private val RANK_ORDER: Comparator<SymbolUsageCount> =
        compareByDescending<SymbolUsageCount> { it.diaryCount }
            .thenBy { it.symbolSequence }

    /** How many saved entries carry each symbol, the symbol used the most first. */
    fun ranked(diaries: List<Diary>): List<SymbolUsageCount> =
        diaries.asSequence()
            .filter { it.originDiaryId == DiaryEditingConstants.DIARY_ORIGIN_SEQUENCE_INIT }
            .filter { it.symbolSequence != NO_SYMBOL }
            .groupingBy { it.symbolSequence }
            .eachCount()
            .map { (sequence, count) -> SymbolUsageCount(symbolSequence = sequence, diaryCount = count) }
            .sortedWith(RANK_ORDER)
}
