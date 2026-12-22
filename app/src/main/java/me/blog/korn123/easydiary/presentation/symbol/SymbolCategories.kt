package me.blog.korn123.easydiary.presentation.symbol

import android.content.Context
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.commons.utils.FlavorUtils.getDiarySymbolMap
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbol
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.extensions.getUncheckedSymbolItem
import me.blog.korn123.easydiary.helper.CommonSymbolItems
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START

/**
 * One tab of the symbol picker: its title and the symbols shown in its grid (issue #352).
 *
 * [category] is the key of [CustomSymbolCategory] the page belongs to, or `null` for the `Recently used` page, which
 * is a view of symbols other tabs own. The `+` tile and the long press that edits a symbol are drawn from it, so a
 * page that has no key is a page the user cannot add to.
 */
data class SymbolCategoryPage(
    val category: String?,
    val title: String,
    val symbols: List<DiarySymbol>,
)

/**
 * Builds the pages of the symbol picker and of the symbol filter picker (issue #352).
 *
 * Both screens show the same tabs, so they are built here once: the ten category tabs of
 * [CustomSymbolCategory], each with the built-in symbols of its array followed by the custom symbols stored under it,
 * and the `Recently used` page the editor builds from the symbols its diary list already carries.
 *
 * The built-in symbols of the Weather and Task tabs come from [CommonSymbolItems], whose labels are string resources
 * in the main `strings.xml` of every locale. The Emotion, Daily, Food, Leisure and Landscape tabs of `gmsProd` and
 * `lab` read the items the flavor's `FlavorUtils.symbolItemsForArray` builds from the `gmsProd` `strings.xml`. The
 * other built-in symbols come from the symbol arrays of the flavor (`symbol_item_array` and `flag_item_array`), which
 * are looked up by name rather than through `R.array`, the way the rest of the symbol code reads them. Every tab
 * except `Weather` gets the empty symbol in front of its own items, because its list has the empty entry inside it;
 * and the `Custom` tab holds the empty symbol and nothing else until the user adds a picture.
 *
 * @param customSymbols every stored custom symbol in sequence order, from the repository.
 * @param usedSymbolCountMap how often each symbol is used, for the `Recently used` page; an empty map leaves the page
 * out, as the picker did before.
 * @param includeAddTile whether each category tab ends with the `+` tile. The editor and the writing screen show it;
 * the filter picker reads the same tabs without it, because filtering cannot add a symbol to the diary being edited.
 */
object SymbolCategories {
    /**
     * The sequence the `+` tile carries.
     *
     * The tile is an item of the same grid as the symbols, so it needs a number that no symbol can have: the built-in
     * symbols are `0` and up, `9999` is "every symbol", `10000` is reserved for the easter egg and the custom ones
     * start at `10001`.
     */
    const val ADD_SYMBOL_SEQUENCE = -2

    /** The item the grid draws as the `+` tile, in the `sequence|description` form every symbol item has. */
    const val ADD_SYMBOL_INFO = "-2|+"

    /** The resource name and the title of each tab, in the order of the pager. */
    private val CATEGORY_TABS =
        listOf(
            Tab(CustomSymbolCategory.WEATHER, CommonSymbolItems.WEATHER_ARRAY, R.string.category_weather),
            Tab(CustomSymbolCategory.EMOTION, "emotion_item_array", R.string.category_emotion),
            Tab(CustomSymbolCategory.DAILY, "daily_item_array", R.string.category_daily),
            Tab(CustomSymbolCategory.TASKS, CommonSymbolItems.TASKS_ARRAY, R.string.category_tasks),
            Tab(CustomSymbolCategory.FOOD, "food_item_array", R.string.category_food),
            Tab(CustomSymbolCategory.LEISURE, "leisure_item_array", R.string.category_leisure),
            Tab(CustomSymbolCategory.LANDSCAPE, "landscape_item_array", R.string.category_landscape),
            Tab(CustomSymbolCategory.SYMBOL, "symbol_item_array", R.string.category_symbol),
            Tab(CustomSymbolCategory.FLAG, "flag_item_array", R.string.category_flag),
            Tab(CustomSymbolCategory.CUSTOM, null, R.string.category_custom),
        )

    fun build(
        context: Context,
        customSymbols: List<CustomSymbol>,
        usedSymbolCountMap: Map<Int, Int> = emptyMap(),
        includeAddTile: Boolean,
    ): List<SymbolCategoryPage> {
        val pages = arrayListOf<SymbolCategoryPage>()
        recentlyUsedPage(context, usedSymbolCountMap, customSymbols)?.let { pages.add(it) }

        CATEGORY_TABS.forEach { tab ->
            val builtInSymbols = tab.arrayResourceName?.let { arrayOfStringSymbols(context, it) } ?: listOf()
            val emptySymbol = if (tab.category == CustomSymbolCategory.WEATHER) listOf() else listOf(DiarySymbol(context.getUncheckedSymbolItem()))
            val customItems = customSymbols.filter { it.category == tab.category }.map { DiarySymbol(itemOf(it)) }
            val addTile = if (includeAddTile) listOf(DiarySymbol(ADD_SYMBOL_INFO)) else listOf()

            pages.add(
                SymbolCategoryPage(
                    category = tab.category,
                    title = context.getString(tab.titleResourceId),
                    symbols = emptySymbol + builtInSymbols + customItems + addTile,
                ),
            )
        }
        return pages
    }

    /**
     * The `sequence|description` item of a stored custom symbol, the form the grid adapter reads.
     *
     * The description is the name the user gave, and nothing else: a symbol saved without a name (the name is
     * optional, issue #353) carries an empty line under its tile, the way the `+` tile carries none.
     */
    fun itemOf(symbol: CustomSymbol): String = "${symbol.sequence}|${symbol.description}"

    /**
     * The `Recently used` page: the symbols the entries already carry, by how often they are used.
     *
     * A custom symbol that is no longer stored is left out (issue #353). The entries that carried it keep its
     * sequence, so it is still in the used map for as long as they exist, but there is no picture left to draw and
     * no editor to open: a tile of it would only look like a symbol that cannot be deleted.
     */
    private fun recentlyUsedPage(
        context: Context,
        usedSymbolCountMap: Map<Int, Int>,
        customSymbols: List<CustomSymbol>,
    ): SymbolCategoryPage? {
        if (usedSymbolCountMap.isEmpty()) return null
        val storedSequences = customSymbols.map { it.sequence }.toSet()
        val usedSymbols =
            usedSymbolCountMap.filterKeys { sequence -> sequence < SYMBOL_USER_CUSTOM_START || sequence in storedSequences }
        if (usedSymbols.isEmpty()) return null

        val symbolMap = getDiarySymbolMap(context)
        val symbols =
            listOf(DiarySymbol(context.getUncheckedSymbolItem())) +
                usedSymbols.entries.map { entry ->
                    DiarySymbol("${entry.key}|${descriptionOf(entry.key, symbolMap)}")
                }
        return SymbolCategoryPage(
            category = null,
            title = context.getString(R.string.recently_used_symbol),
            symbols = symbols,
        )
    }

    /**
     * The name a used symbol is listed under, which is the name the map holds.
     *
     * A built-in symbol whose array this flavor does not read has no name, and is listed under
     * [FALLBACK_SYMBOL_NAME] as the picker always did. A custom symbol has a name the user typed or none at all, and
     * none stays an empty line: filling it with something the user did not write would be a name of our own on their
     * symbol (issue #353).
     */
    private fun descriptionOf(
        sequence: Int,
        symbolMap: Map<Int, String>,
    ): String {
        val description = symbolMap[sequence].orEmpty()
        return if (sequence >= SYMBOL_USER_CUSTOM_START) description else description.ifBlank { FALLBACK_SYMBOL_NAME }
    }

    private fun arrayOfStringSymbols(
        context: Context,
        resourceName: String,
    ): List<DiarySymbol> {
        val commonItems = CommonSymbolItems.itemsForArray(context, resourceName)
        if (commonItems != null) return commonItems.map { DiarySymbol(it) }
        val flavorItems = FlavorUtils.symbolItemsForArray(context, resourceName)
        if (flavorItems != null) return flavorItems.map { DiarySymbol(it) }
        val resourceId = context.resources.getIdentifier(resourceName, "array", context.packageName)
        if (resourceId == 0) return listOf()
        return context.resources.getStringArray(resourceId).map { DiarySymbol(it) }
    }

    private class Tab(
        val category: String,
        val arrayResourceName: String?,
        val titleResourceId: Int,
    )

    /** The name a used symbol without a known description is listed under, as the picker always did. */
    private const val FALLBACK_SYMBOL_NAME = "🎃"
}
