package me.blog.korn123.easydiary.presentation.dev.components

import androidx.compose.runtime.compositionLocalOf

/**
 * Search keyword typed in the [me.blog.korn123.easydiary.presentation.dev.DevActivity] search bar (issue #508).
 *
 * A blank value shows every dev card, the same as before the search bar existed. Both the `foss` and the `gms`
 * `DevActivity` provide the current value through this local and read it back in each section of
 * `DevComponents.kt`. The search field itself is the app's shared
 * [me.blog.korn123.easydiary.presentation.components.FloatingSearchBar], the same floating bar the Tree View uses.
 */
val LocalDevSearchQuery = compositionLocalOf { "" }

/**
 * Tracks which cards of one dev section stay visible for the search [query].
 *
 * A blank query keeps every card; a query contained in the section title keeps the whole section; otherwise a card
 * stays visible when its title or description contains the query, ignoring case. [matches] is called once per card
 * with the same strings that card shows, and [hasVisibleCard] tells the section whether its title should be drawn
 * at all, so a section with no matching card leaves no empty header behind.
 */
class DevSectionSearch(
    query: String,
    sectionTitle: String,
) {
    private val keyword = query.trim()
    private val sectionMatched = keyword.isEmpty() || sectionTitle.contains(keyword, ignoreCase = true)
    private val cardResults = mutableListOf<Boolean>()

    fun matches(vararg fields: String?): Boolean {
        val matched =
            sectionMatched ||
                fields.any { field -> field?.contains(keyword, ignoreCase = true) == true }
        cardResults += matched
        return matched
    }

    val hasVisibleCard: Boolean get() = cardResults.any { it }
}
