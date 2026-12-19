package me.blog.korn123.easydiary.presentation.dev.sample

import android.content.Context
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.time.ZonedDateTime
import me.blog.korn123.easydiary.domain.model.TagRules

/**
 * One entry of a sample diary catalog, the way the JSON assets state it (`assets/sample_diaries_*.json`).
 *
 * The catalog says *when* an entry was written relative to the moment the samples are generated ([daysAgo],
 * [hour], [minute]) instead of naming a date, so a catalog never goes stale: generating it again next month still
 * fills today, yesterday and the last two weeks.
 *
 * @property title the title the entry is shown with.
 * @property contents the body, written with the markdown the reading screen renders (`##`, `**`, `>`, `- [ ]`).
 * @property daysAgo how many days before the generating moment the entry belongs.
 * @property hour the hour of the day it was written at, in the device time zone.
 * @property minute the minute of that hour.
 * @property symbol the built-in symbol sequence the entry is stored with. The catalogs use only the symbols every
 * flavor ships (weather `1`-`5` and tasks `80`-`83`), so the icons draw in the FOSS build as well as in the GMS one.
 * @property weather the weather the entry describes, `sunny`/`partly-cloudy`/`rain`/`storm`/`snow` for a weather
 * symbol and an empty string for a task symbol. It is not stored: the screens show the symbol, and this field keeps
 * the catalog readable and lets the test check that the symbol and the weather the text talks about agree.
 * @property tags the tag names the entry carries, cleaned by [TagRules] when it is written like any other tag.
 * @property isAllDay whether the entry is an 'All day' diary, which keeps its date instead of deriving it from the
 * written moment.
 */
data class SampleDiarySpec(
    val title: String,
    val contents: String,
    val daysAgo: Int,
    val hour: Int,
    val minute: Int,
    val symbol: Int,
    val weather: String,
    val tags: List<String>,
    val isAllDay: Boolean = false,
)

/**
 * The catalogs the dev console offers, one per language the sample diaries are written in. The eleven languages are
 * the ones the Google Play store listing is localized into.
 *
 * They are assets rather than `strings.xml` resources: the sample bodies are paragraphs of prose, not a UI string
 * any screen looks up, and they are read once when the samples are generated.
 *
 * @property assetName the file under `assets/` that holds the catalog.
 * @property displayName the language name shown in the dev console card description.
 * @property shortName the language code shown in the dev console card title.
 */
enum class SampleDiaryLocale(
    val assetName: String,
    val displayName: String,
    val shortName: String,
) {
    KOREAN("sample_diaries_ko.json", "Korean", "KO"),
    ENGLISH("sample_diaries_en.json", "English", "EN"),
    JAPANESE("sample_diaries_ja.json", "Japanese", "JA"),
    CHINESE_SIMPLIFIED("sample_diaries_zh_cn.json", "Chinese (Simplified)", "ZH-CN"),
    CHINESE_TRADITIONAL("sample_diaries_zh_tw.json", "Chinese (Traditional)", "ZH-TW"),
    GERMAN("sample_diaries_de.json", "German", "DE"),
    SPANISH("sample_diaries_es.json", "Spanish", "ES"),
    FRENCH("sample_diaries_fr.json", "French", "FR"),
    HINDI("sample_diaries_hi.json", "Hindi", "HI"),
    ITALIAN("sample_diaries_it.json", "Italian", "IT"),
    RUSSIAN("sample_diaries_ru.json", "Russian", "RU"),
}

/**
 * The built-in symbols a catalog may use, and the weather each weather symbol stands for.
 *
 * Only the symbols that every flavor's symbol arrays ship are listed. `app/src/foss/res/values/arrays_symbol.xml`
 * holds the weather array and the tasks array and nothing else, so a catalog written with, say, the food symbols
 * would draw an icon in the GMS build and fail to draw one in the FOSS build.
 */
object SampleDiarySymbols {
    const val SUNNY = 1
    const val PARTLY_CLOUDY = 2
    const val RAIN = 3
    const val STORM = 4
    const val SNOW = 5
    const val TASK_TODO = 80
    const val TASK_DOING = 81
    const val TASK_DONE = 82
    const val TASK_CANCEL = 83

    /** The weather of each weather symbol, as a catalog writes it in its `weather` field. */
    val weatherLabels: Map<Int, String> =
        mapOf(
            SUNNY to "sunny",
            PARTLY_CLOUDY to "partly-cloudy",
            RAIN to "rain",
            STORM to "storm",
            SNOW to "snow",
        )

    /** Every symbol a catalog may name, i.e. the weather and tasks arrays all flavors carry. */
    val builtInSymbols: Set<Int> = weatherLabels.keys + setOf(TASK_TODO, TASK_DOING, TASK_DONE, TASK_CANCEL)

    /** True when [symbol] is a weather symbol, the ones a `weather` label belongs to. */
    fun isWeatherSymbol(symbol: Int): Boolean = weatherLabels.containsKey(symbol)
}

/**
 * Reads the sample diary catalogs of `assets/` and turns them into [SampleDiarySpec]s.
 *
 * The JSON is read field by field with `JsonParser` instead of being bound to a data class by Gson's reflection:
 * the entries reach every build, including the minified one, and a reflection bound class would need keep rules of
 * its own. Reading it by hand also lets a broken catalog say which entry is broken.
 *
 * A catalog is trusted only as far as it is checked here, so a malformed one fails loudly at the moment the dev
 * console reads it and `SampleDiaryCatalogTest` fails in CI, rather than writing half a set of samples.
 */
object SampleDiaryCatalog {
    /** How many entries each catalog holds. */
    const val ENTRY_COUNT = 30

    /** The catalog format this reader understands. */
    const val SUPPORTED_VERSION = 1

    private const val KEY_VERSION = "version"
    private const val KEY_LOCALE = "locale"
    private const val KEY_DIARIES = "diaries"
    private const val KEY_TITLE = "title"
    private const val KEY_CONTENTS = "contents"
    private const val KEY_DAYS_AGO = "daysAgo"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_SYMBOL = "symbol"
    private const val KEY_WEATHER = "weather"
    private const val KEY_TAGS = "tags"
    private const val KEY_ALL_DAY = "allDay"

    /** The catalog of [locale], read from the application assets. Call this from a worker thread. */
    fun load(
        context: Context,
        locale: SampleDiaryLocale,
    ): List<SampleDiarySpec> =
        context.assets.open(locale.assetName).bufferedReader(Charsets.UTF_8).use { reader ->
            parse(reader.readText(), locale.assetName)
        }

    /**
     * Reads [json] into the entries it lists.
     *
     * @param source the name the catalog is reported by when it is malformed.
     * @throws IllegalArgumentException when the catalog is not the supported format, when an entry misses a
     * required field or holds a value the app cannot store, or when it does not list [ENTRY_COUNT] entries.
     */
    fun parse(
        json: String,
        source: String = "sample_diaries",
    ): List<SampleDiarySpec> {
        val root = JsonParser.parseString(json)
        require(root.isJsonObject) { "$source: the catalog is not a JSON object" }
        val catalog = root.asJsonObject

        val version = catalog.intOrNull(KEY_VERSION)
        require(version == SUPPORTED_VERSION) { "$source: unsupported catalog version $version" }
        catalog.stringOrNull(KEY_LOCALE) ?: throw IllegalArgumentException("$source: missing locale")

        val diaries = catalog.get(KEY_DIARIES)
        require(diaries != null && diaries.isJsonArray) { "$source: missing diaries array" }

        val specs =
            diaries.asJsonArray.mapIndexed { index, element ->
                parseEntry(element, source, index)
            }

        require(specs.size == ENTRY_COUNT) { "$source: expected $ENTRY_COUNT entries but found ${specs.size}" }
        require(specs.map { it.title }.toSet().size == specs.size) { "$source: entry titles are not unique" }

        return specs
    }

    private fun parseEntry(
        element: JsonElement,
        source: String,
        index: Int,
    ): SampleDiarySpec {
        val where = "$source entry #${index + 1}"
        require(element.isJsonObject) { "$where: not a JSON object" }
        val entry = element.asJsonObject

        val title = entry.stringOrNull(KEY_TITLE)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("$where: missing title")
        val contents = entry.stringOrNull(KEY_CONTENTS)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("$where: missing contents")
        val daysAgo = entry.intOrNull(KEY_DAYS_AGO) ?: throw IllegalArgumentException("$where: missing daysAgo")
        val hour = entry.intOrNull(KEY_HOUR) ?: throw IllegalArgumentException("$where: missing hour")
        val minute = entry.intOrNull(KEY_MINUTE) ?: throw IllegalArgumentException("$where: missing minute")
        val symbol = entry.intOrNull(KEY_SYMBOL) ?: throw IllegalArgumentException("$where: missing symbol")
        // The weather of a task symbol is an empty string, so the field may be empty but must be there.
        val weather = entry.stringOrNull(KEY_WEATHER) ?: throw IllegalArgumentException("$where: missing weather")
        val tags = entry.get(KEY_TAGS) ?: throw IllegalArgumentException("$where: missing tags")
        require(tags.isJsonArray) { "$where: tags is not an array" }

        require(daysAgo >= 0) { "$where: daysAgo must not be negative" }
        require(hour in 0..23) { "$where: hour $hour is out of range" }
        require(minute in 0..59) { "$where: minute $minute is out of range" }
        require(symbol in SampleDiarySymbols.builtInSymbols) { "$where: symbol $symbol is not a built-in symbol" }
        require(SampleDiarySymbols.weatherLabels[symbol].orEmpty() == weather) {
            "$where: symbol $symbol is not the weather '$weather'"
        }

        val tagNames =
            TagRules
                .sanitizeAll(tags.asJsonArray.map { tag -> tag.asString })
        require(tagNames.isNotEmpty()) { "$where: tags are empty" }

        return SampleDiarySpec(
            title = title,
            contents = contents,
            daysAgo = daysAgo,
            hour = hour,
            minute = minute,
            symbol = symbol,
            weather = weather,
            tags = tagNames,
            isAllDay = entry.get(KEY_ALL_DAY)?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false,
        )
    }

    /**
     * The moment [spec] was written, counted back from [now].
     *
     * An entry of today that names an hour [now] has already passed is moved a few minutes earlier per [order], so a
     * run before that hour still writes today's entries with a past moment instead of a future one.
     */
    fun timeMillis(
        spec: SampleDiarySpec,
        now: ZonedDateTime,
        order: Int,
    ): Long {
        val writtenAt = now.toLocalDate().minusDays(spec.daysAgo.toLong()).atTime(spec.hour, spec.minute).atZone(now.zone)
        if (writtenAt.isBefore(now)) return writtenAt.toInstant().toEpochMilli()

        // today's entry whose hour has not come yet: step back from now, one step per entry so they keep an order
        return now.minusMinutes(5L * (order + 1)).toInstant().toEpochMilli()
    }

    private fun com.google.gson.JsonObject.intOrNull(key: String): Int? {
        val element = get(key)?.takeIf { it.isJsonPrimitive }
        return element?.asInt
    }

    private fun com.google.gson.JsonObject.stringOrNull(key: String): String? {
        val element = get(key) ?: return null
        require(element.isJsonPrimitive) { "$key is not a string" }
        return element.asString
    }
}
