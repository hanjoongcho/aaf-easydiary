package me.blog.korn123.easydiary.domain.model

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
            in 450..749 -> FLAG
            else -> CUSTOM
        }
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
