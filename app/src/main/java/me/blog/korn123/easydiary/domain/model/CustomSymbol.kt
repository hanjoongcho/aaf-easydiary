package me.blog.korn123.easydiary.domain.model

import me.blog.korn123.easydiary.helper.SYMBOL_EASTER_EGG
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START

/**
 * A picture the user added as a diary symbol (issue #352).
 *
 * [sequence] is what a diary stores (`diary.symbolSequence`), so it is the identity of the symbol: it is never
 * renumbered, and deleting a symbol leaves its number unused. [category] is one of [CustomSymbolCategory], which is
 * what the symbol tabs of the picker are built from. [imagePath] is relative to the application data directory.
 */
data class CustomSymbol(
    val sequence: Int = 0,
    val category: String = CustomSymbolCategory.CUSTOM,
    val description: String = "",
    val imagePath: String = "",
    val createdAt: Long = 0L,
)

/**
 * The tab a custom symbol is shown in (issue #352).
 *
 * The keys are stored in the `category` column, so they are part of the database: they stay as they are even if a
 * tab is renamed in the UI. [ALL] is the order of the symbol pager, with [CUSTOM] last, after `Flag`.
 */
object CustomSymbolCategory {
    const val WEATHER = "weather"
    const val EMOTION = "emotion"
    const val DAILY = "daily"
    const val TASKS = "tasks"
    const val FOOD = "food"
    const val LEISURE = "leisure"
    const val LANDSCAPE = "landscape"
    const val SYMBOL = "symbol"
    const val FLAG = "flag"
    const val CUSTOM = "custom"

    val ALL =
        listOf(
            WEATHER,
            EMOTION,
            DAILY,
            TASKS,
            FOOD,
            LEISURE,
            LANDSCAPE,
            SYMBOL,
            FLAG,
            CUSTOM,
        )

    /** The tab a stored key belongs to, or [CUSTOM] for a key this version does not know. */
    fun of(key: String?): String = ALL.firstOrNull { it == key } ?: CUSTOM

    /**
     * The tab the built-in symbol [sequence] is shown in, which is the tab the picker opens for a diary.
     *
     * The numbers are handed out in blocks by [me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START] and the
     * constants above it: `1`–`39` weather, `40`–`99` daily life with `80`–`83` kept for tasks, `100`–`199` emotion,
     * `200`–`249` landscape, `250`–`299` food, `300`–`349` leisure, `350`–`449` symbols and `450`–`749` flags. Every
     * other number (the easter egg and the custom symbols) is a stored picture, so it belongs to [CUSTOM].
     */
    fun ofSequence(sequence: Int): String =
        when (sequence) {
            in 1..39 -> WEATHER
            in 80..83 -> TASKS
            in 40..99 -> DAILY
            in 100..199 -> EMOTION
            in 200..249 -> LANDSCAPE
            in 250..299 -> FOOD
            in 300..349 -> LEISURE
            in 350..449 -> SYMBOL
            in 450..LAST_BUILT_IN_SEQUENCE -> FLAG
            else -> CUSTOM
        }

    /**
     * The tab a picker opens on for [sequence], or `null` for a number that names no symbol and so chooses no tab.
     *
     * [ofSequence] answers "which tab holds this picture", and everything it does not know is [CUSTOM], because a
     * stored picture is the only other thing a sequence can be. That is the wrong answer for the two numbers that
     * mean "nothing is chosen": the empty symbol `0` and [me.blog.korn123.easydiary.helper.SYMBOL_SELECT_ALL]
     * `9999`, which the main screen and the timeline carry while they are not filtered. Both used to open the picker
     * on the last `Custom` tab instead of `Recently used` (issue #353).
     *
     * The answer comes from the number alone, so a stored picture is `Custom` here whatever tab the user added it to:
     * the picker of a diary reads [ofSymbolOrNull], which asks the table.
     */
    fun ofSequenceOrNull(sequence: Int): String? =
        when (sequence) {
            in 1..LAST_BUILT_IN_SEQUENCE -> ofSequence(sequence)
            in SYMBOL_USER_CUSTOM_START..Int.MAX_VALUE -> CUSTOM
            // The easter egg symbol is the photo of that diary, so it is a picture of the `Custom` tab as well. The
            // symbol is not offered any more (issue #353), but a diary written before that carries `10000` and has to
            // open on the tab where its picture is drawn, which is why the number is still answered here.
            SYMBOL_EASTER_EGG -> CUSTOM
            else -> null
        }

    /**
     * The tab the picker opens for [sequence] when it is the symbol a diary already carries, or `null` for a number
     * that names no symbol.
     *
     * A built-in symbol is answered by the number, because every block of numbers belongs to one tab ([ofSequenceOrNull]).
     * A stored picture is not: it is numbered above [SYMBOL_USER_CUSTOM_START] whichever tab the user added it to, so
     * [customSymbols] is asked for the entry of that sequence and its own `category` is the answer. Reading the number
     * instead opened the last `Custom` tab for a picture of `Weather` or `Emotion` as well, where its tile is not drawn
     * at all (issue #352).
     *
     * Two numbers keep the answer they had: the easter egg symbol, which is the photo of its diary and not a picture of
     * any tab, is `Custom`, and a number that names nothing (the empty symbol, [me.blog.korn123.easydiary.helper.SYMBOL_SELECT_ALL])
     * is `null`. The easter egg symbol is kept for the diaries that still carry it: no screen hands out the number any
     * more (issue #353), and it has no row in the table to ask, so the number itself has to say `Custom` or the picker
     * of such a diary would open on its first page. A picture the table no longer holds is `null` for the same reason:
     * its diary was left without a symbol when it was deleted, so the picker has no tab to open for it and shows its
     * first page.
     */
    fun ofSymbolOrNull(
        sequence: Int,
        customSymbols: List<CustomSymbol>,
    ): String? {
        // The table is the only place that knows the tab of a stored picture.
        customSymbols.firstOrNull { it.sequence == sequence }?.let { return it.category }
        // A picture the table no longer holds names no tab, like the numbers that name nothing at all.
        return if (sequence >= SYMBOL_USER_CUSTOM_START) null else ofSequenceOrNull(sequence)
    }

    /** The number of the last built-in symbol, the end of the `Flag` block. */
    private const val LAST_BUILT_IN_SEQUENCE = 749
}

/**
 * The rules an added custom symbol follows (issue #352).
 *
 * They are pure Kotlin so the numbering is decided in one place and can be checked on the JVM: the number a symbol
 * gets, and the number a diary keeps pointing at once a symbol is deleted.
 */
object CustomSymbolRules {
    /**
     * The number a newly added symbol takes.
     *
     * `10000` stays reserved for the easter egg symbol, so the count starts at [SYMBOL_USER_CUSTOM_START] even when
     * the table is empty, and a number of a deleted symbol is never handed out again: reusing it would change the
     * picture of the diaries that still carry it.
     */
    fun nextSequence(maxSequence: Int?): Int =
        maxOf(SYMBOL_USER_CUSTOM_START, (maxSequence ?: (SYMBOL_USER_CUSTOM_START - 1)) + 1)
}
