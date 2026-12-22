package me.blog.korn123.easydiary.helper

import android.content.Context
import me.blog.korn123.easydiary.R

/**
 * The built-in symbols every flavor offers: the empty symbol and the Weather and Task categories.
 *
 * Their labels are string resources in the main `strings.xml` of every locale rather than entries of a flavor's
 * `arrays_symbol.xml`. The flavors used to repeat the English names, and the few translated copies covered only part
 * of the labels, so the picker, the statistics, the PDF export and the filter picker showed a mix of languages.
 * Reading the labels from the main resources gives all four flavors the same localized names from one source.
 *
 * An item is written as `sequence|description`, the form [me.blog.korn123.easydiary.domain.model.DiarySymbol] splits.
 * The numbers are what a diary stores, so they are fixed here and only the text after the separator changes with the
 * locale. The order is the order of the grids the picker showed before the labels moved out of the arrays.
 */
object CommonSymbolItems {
    /** The array name the Weather tab used before its labels moved to the main `strings.xml`. */
    const val WEATHER_ARRAY = "weather_item_array"

    /** The array name the Task tab used before its labels moved to the main `strings.xml`. */
    const val TASKS_ARRAY = "tasks_item_array"

    private val weatherLabels: List<Pair<Int, Int>> =
        listOf(
            0 to R.string.symbol_not_selected,
            WEATHER_SUNNY to R.string.symbol_weather_sunny,
            WEATHER_CLOUD_AND_SUN to R.string.symbol_weather_cloud_and_sun,
            WEATHER_RAIN_DROPS to R.string.symbol_weather_rain_drops,
            WEATHER_SNOWING to R.string.symbol_weather_snowing,
            WEATHER_BOLT to R.string.symbol_weather_bolt,
            WEATHER_MOON to R.string.symbol_weather_moon,
            WEATHER_NIGHT_RAIN to R.string.symbol_weather_night_rain,
            WEATHER_DUST to R.string.symbol_weather_dust,
            WEATHER_DUST_STORM to R.string.symbol_weather_dust_storm,
            WEATHER_TEMPERATURE_L to R.string.symbol_weather_temperature_l,
            WEATHER_TEMPERATURE_M to R.string.symbol_weather_temperature_m,
            WEATHER_TEMPERATURE_H to R.string.symbol_weather_temperature_h,
            WEATHER_UMBRELLA to R.string.symbol_weather_umbrella,
            WEATHER_RAINBOW to R.string.symbol_weather_rainbow,
            WEATHER_STARS to R.string.symbol_weather_stars,
        )

    private val taskLabels: List<Pair<Int, Int>> =
        listOf(
            DAILY_TODO to R.string.symbol_task_todo,
            DAILY_DOING to R.string.symbol_task_doing,
            DAILY_DONE to R.string.symbol_task_done,
            DAILY_CANCEL to R.string.symbol_task_cancel,
        )

    /** The Weather items, the empty symbol first, in the order of the grid. */
    fun weatherItems(context: Context): List<String> = itemsOf(context, weatherLabels)

    /** The Task items in the order of the grid. */
    fun taskItems(context: Context): List<String> = itemsOf(context, taskLabels)

    /** The Weather items followed by the Task items, the list `FlavorUtils.getDiarySymbolMap` reads. */
    fun items(context: Context): List<String> = weatherItems(context) + taskItems(context)

    /** The item of the empty symbol, which the picker puts in front of the tabs other than Weather. */
    fun notSelectedItem(context: Context): String = "0|${context.getString(R.string.symbol_not_selected)}"

    /**
     * The items of a shared category when [resourceName] is one of the array names the picker asks for by name, or
     * `null` when the flavor's own arrays hold the category.
     */
    fun itemsForArray(
        context: Context,
        resourceName: String,
    ): List<String>? =
        when (resourceName) {
            WEATHER_ARRAY -> weatherItems(context)
            TASKS_ARRAY -> taskItems(context)
            else -> null
        }

    private fun itemsOf(
        context: Context,
        labels: List<Pair<Int, Int>>,
    ): List<String> = labels.map { (sequence, label) -> "$sequence|${context.getString(label)}" }
}
