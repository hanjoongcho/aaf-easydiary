package me.blog.korn123.easydiary.domain.model

/**
 * One item of a symbol grid, written as `sequence|description`.
 *
 * The description is what the grid shows under the icon: the name of a built-in symbol from its array, or the name
 * the user gave a custom symbol. It is split at the first separator only, so a custom symbol keeps a name that
 * contains the character the item is written with.
 */
data class DiarySymbol(val info: String) {
    private val infoArr = info.split("|", limit = 2)
    val sequence = infoArr[0].toInt()
    val description = infoArr.getOrElse(1) { "" }
}
