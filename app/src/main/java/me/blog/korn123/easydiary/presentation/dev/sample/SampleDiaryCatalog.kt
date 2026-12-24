package me.blog.korn123.easydiary.presentation.dev.sample

import android.content.Context
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.time.ZonedDateTime
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.helper.DAY_MINUTES
import me.blog.korn123.easydiary.helper.FRIDAY_BIT
import me.blog.korn123.easydiary.helper.MONDAY_BIT
import me.blog.korn123.easydiary.helper.SATURDAY_BIT
import me.blog.korn123.easydiary.helper.SUNDAY_BIT
import me.blog.korn123.easydiary.helper.THURSDAY_BIT
import me.blog.korn123.easydiary.helper.TUESDAY_BIT
import me.blog.korn123.easydiary.helper.WEDNESDAY_BIT

/**
 * One entry of a sample diary catalog, the way the JSON assets state it
 * (`app/src/lab/assets/sample_diaries_*.json`, shipped by the `lab` flavor only).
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
 * @property symbol the symbol sequence the entry is stored with. Every catalog uses the Leisure symbols of
 * `GmsProdSymbolItems.LEISURE_ARRAY` (`300`-`335`, `44`), which the `lab` flavor draws because it inherits
 * `gmsProd`, for its thirty Leisure entries and the Task symbols (`80`-`83`) of `CommonSymbolItems` for its eight
 * task entries.
 * @property weather the weather the entry describes, `sunny`/`partly-cloudy`/`rain`/`storm`/`snow` for a weather
 * symbol and an empty string for any other symbol. It is not stored: the screens show the symbol, and this field
 * keeps the catalog readable and lets the test check that the symbol and the weather the text talks about agree.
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
 * One D-Day of a sample diary catalog, the way the JSON assets state it next to the diary entries.
 *
 * The target day is named relative to the day the samples are generated ([daysOffset]) instead of a date, so the
 * D-Day cards of the dashboard show a mix of past (`D+`) and coming (`D-`) days whenever the catalog is generated.
 *
 * @property title the title the D-Day card is shown with.
 * @property daysOffset how many days from the generating day the target day lies: negative for a past day (`D+`),
 * positive for a coming day (`D-`), zero for the generating day itself (`D-Day`).
 */
data class SampleDDaySpec(
    val title: String,
    val daysOffset: Int,
)

/**
 * One schedule of a sample diary catalog, the way the JSON assets state it next to the diary entries.
 *
 * A sample schedule is stored as an ordinary `Alarm` row and shown on the schedule page like a schedule the user
 * made, but every cataloged one is switched off ([isEnabled] is false): writing the samples never registers a live
 * alarm or starts a backup, and the user turns on the one they want after looking at it. [days] is the day bit prefs
 * of a schedule, Monday first (`MONDAY_BIT` to `SUNDAY_BIT`).
 *
 * @property timeInMinutes the time of day the schedule runs at, counted in minutes from midnight (`0` is 12:00 a.m.).
 * @property days the day bitmask the schedule runs on.
 * @property workMode the `AlarmConstants.WORK_MODE_*` value of the schedule.
 * @property label the description the schedule page lists it with.
 * @property isEnabled whether the schedule is on; always false for a sample schedule.
 */
data class SampleScheduleSpec(
    val timeInMinutes: Int,
    val days: Int,
    val workMode: Int,
    val label: String,
    val isEnabled: Boolean = false,
)

/**
 * The catalogs the dev console offers, one per language the sample diaries are written in. The eleven languages are
 * the ones the Google Play store listing is localized into.
 *
 * They are assets rather than `strings.xml` resources: the sample bodies are paragraphs of prose, not a UI string
 * any screen looks up, and they are read once when the samples are generated. Every catalog holds the same
 * [SampleDiaryCatalog.ENTRY_COUNT] entries, the same six sample D-Days and the same
 * [SampleDiaryCatalog.SCHEDULE_COUNT] sample schedules, translated into its language, so switching the language
 * keeps the charts identical.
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
 * The symbols a catalog may use, and the weather each weather symbol stands for.
 *
 * [builtInSymbols] are the symbols every flavor ships: the Weather and Tasks symbols of `CommonSymbolItems`, whose
 * labels are in the main `strings.xml`. Every catalog uses the Task symbols for its eight task entries next to its
 * thirty Leisure entries; the weather symbols are no longer named by a catalog, but the parser still accepts one.
 * [leisureSymbols] are the Leisure symbols of `GmsProdSymbolItems.LEISURE_ARRAY` (`300`-`335` and `44`), which the
 * `lab` flavor draws because it inherits `gmsProd`. The catalogs ship in the `lab` flavor only, and a symbol outside
 * both sets (for example the food symbols) is still rejected, because no catalog is written for it.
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

    /** The Leisure tab sequence of the game pad icon, `DAILY_GAME_PAD` in `GmsProdSymbolItems.LEISURE_ARRAY`. */
    const val LEISURE_GAME_PAD = 44

    /** The first and last Leisure sequence: the grid runs from `LEISURE_PICNIC` (300) to `LEISURE_PLAYGROUND` (335). */
    const val LEISURE_FIRST = 300
    const val LEISURE_LAST = 335

    /** The weather of each weather symbol, as a catalog writes it in its `weather` field. */
    val weatherLabels: Map<Int, String> =
        mapOf(
            SUNNY to "sunny",
            PARTLY_CLOUDY to "partly-cloudy",
            RAIN to "rain",
            STORM to "storm",
            SNOW to "snow",
        )

    /** Every Task symbol `CommonSymbolItems` lists (`80`-`83`): Todo, Doing, Done and Cancel. */
    val taskSymbols: Set<Int> = setOf(TASK_TODO, TASK_DOING, TASK_DONE, TASK_CANCEL)

    /** Every symbol the weather and tasks arrays all flavors carry. */
    val builtInSymbols: Set<Int> = weatherLabels.keys + taskSymbols

    /** Every Leisure symbol `GmsProdSymbolItems.LEISURE_ARRAY` lists (`300`-`335`, `44`). */
    val leisureSymbols: Set<Int> = (LEISURE_FIRST..LEISURE_LAST).toSet() + LEISURE_GAME_PAD

    /** Every symbol a catalog may name: the built-in symbols plus the Leisure symbols the `lab` flavor draws. */
    val supportedSymbols: Set<Int> = builtInSymbols + leisureSymbols

    /** True when [symbol] is a weather symbol, the ones a `weather` label belongs to. */
    fun isWeatherSymbol(symbol: Int): Boolean = weatherLabels.containsKey(symbol)

    /** True when [symbol] is one of the Leisure symbols `GmsProdSymbolItems.LEISURE_ARRAY` lists. */
    fun isLeisureSymbol(symbol: Int): Boolean = leisureSymbols.contains(symbol)

    /** True when [symbol] is one of the Task symbols `CommonSymbolItems` lists. */
    fun isTaskSymbol(symbol: Int): Boolean = taskSymbols.contains(symbol)
}

/**
 * Reads the sample diary catalogs of the `lab` flavor's assets and turns them into [SampleDiarySpec]s,
 * [SampleDDaySpec]s and [SampleScheduleSpec]s.
 *
 * The JSON is read field by field with `JsonParser` instead of being bound to a data class by Gson's reflection:
 * the entries reach every build, including the minified one, and a reflection bound class would need keep rules of
 * its own. Reading it by hand also lets a broken catalog say which entry is broken.
 *
 * A catalog is trusted only as far as it is checked here, so a malformed one fails loudly at the moment the dev
 * console reads it and `SampleDiaryCatalogTest` fails in CI, rather than writing half a set of samples.
 */
object SampleDiaryCatalog {
    /** How many entries every catalog holds: its thirty Leisure entries plus eight Task symbol entries. */
    const val ENTRY_COUNT = 38

    /** How many sample schedules every catalog holds. */
    const val SCHEDULE_COUNT = 3

    /** The catalog format this reader understands. */
    const val SUPPORTED_VERSION = 1

    /** Every day bit a schedule may select: Monday through Sunday (`MONDAY_BIT` to `SUNDAY_BIT`). */
    val ALL_DAYS_BITS: Int =
        MONDAY_BIT or TUESDAY_BIT or WEDNESDAY_BIT or THURSDAY_BIT or FRIDAY_BIT or SATURDAY_BIT or SUNDAY_BIT

    /** Every work mode a schedule may name: the `AlarmConstants.WORK_MODE_*` values. */
    val SUPPORTED_WORK_MODES: Set<Int> =
        setOf(
            AlarmConstants.WORK_MODE_DIARY_WRITING,
            AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS,
            AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL,
            AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC,
            AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL,
        )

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
    private const val KEY_DDAYS = "ddays"
    private const val KEY_DAYS_OFFSET = "daysOffset"
    private const val KEY_SCHEDULES = "schedules"
    private const val KEY_TIME_IN_MINUTES = "timeInMinutes"
    private const val KEY_DAYS = "days"
    private const val KEY_WORK_MODE = "workMode"
    private const val KEY_LABEL = "label"
    private const val KEY_IS_ENABLED = "isEnabled"

    /** How far a sample D-Day may sit from the generating day, in days: ten years either way. */
    private const val MAX_DAYS_OFFSET = 3650

    /** The catalog of [locale], read from the application assets. Call this from a worker thread. */
    fun load(
        context: Context,
        locale: SampleDiaryLocale,
    ): List<SampleDiarySpec> =
        context.assets.open(locale.assetName).bufferedReader(Charsets.UTF_8).use { reader ->
            parse(reader.readText(), locale.assetName)
        }

    /**
     * The sample D-Days of [locale], read from the application assets. Call this from a worker thread.
     *
     * Every shipped catalog carries six sample D-Days. The `ddays` array stays optional to the reader so a catalog
     * without it lists no D-Days.
     */
    fun loadDDays(
        context: Context,
        locale: SampleDiaryLocale,
    ): List<SampleDDaySpec> =
        context.assets.open(locale.assetName).bufferedReader(Charsets.UTF_8).use { reader ->
            parseDDays(reader.readText(), locale.assetName)
        }

    /**
     * The sample schedules of [locale], read from the application assets. Call this from a worker thread.
     *
     * Every shipped catalog carries three sample schedules. The `schedules` array stays optional to the reader so a
     * catalog without it lists no schedules.
     */
    fun loadSchedules(
        context: Context,
        locale: SampleDiaryLocale,
    ): List<SampleScheduleSpec> =
        context.assets.open(locale.assetName).bufferedReader(Charsets.UTF_8).use { reader ->
            parseSchedules(reader.readText(), locale.assetName)
        }

    /**
     * Reads [json] into the entries it lists.
     *
     * @param source the name the catalog is reported by when it is malformed.
     * @param expectedCount how many entries the catalog must list; every shipped catalog lists [ENTRY_COUNT].
     * @throws IllegalArgumentException when the catalog is not the supported format, when an entry misses a
     * required field or holds a value the app cannot store, or when it does not list [expectedCount] entries.
     */
    fun parse(
        json: String,
        source: String = "sample_diaries",
        expectedCount: Int = ENTRY_COUNT,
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

        require(specs.size == expectedCount) { "$source: expected $expectedCount entries but found ${specs.size}" }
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
        require(symbol in SampleDiarySymbols.supportedSymbols) { "$where: symbol $symbol is not a supported symbol" }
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
     * Reads the sample D-Days [json] lists under `ddays`.
     *
     * @param source the name the catalog is reported by when it is malformed.
     * @return the D-Days in catalog order, empty when the catalog has no `ddays` array (no shipped catalog omits it).
     * @throws IllegalArgumentException when `ddays` is present but is not an array, when a D-Day misses a field or
     * holds a value the app cannot store, or when two D-Days share a title.
     */
    fun parseDDays(
        json: String,
        source: String = "sample_diaries",
    ): List<SampleDDaySpec> {
        val root = JsonParser.parseString(json)
        require(root.isJsonObject) { "$source: the catalog is not a JSON object" }
        val ddays = root.asJsonObject.get(KEY_DDAYS) ?: return emptyList()
        require(ddays.isJsonArray) { "$source: ddays is not an array" }

        val specs =
            ddays.asJsonArray.mapIndexed { index, element ->
                val where = "$source dday #${index + 1}"
                require(element.isJsonObject) { "$where: not a JSON object" }
                val entry = element.asJsonObject
                val title = entry.stringOrNull(KEY_TITLE)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("$where: missing title")
                val daysOffset = entry.intOrNull(KEY_DAYS_OFFSET) ?: throw IllegalArgumentException("$where: missing daysOffset")
                require(daysOffset in -MAX_DAYS_OFFSET..MAX_DAYS_OFFSET) { "$where: daysOffset $daysOffset is out of range" }
                SampleDDaySpec(title = title, daysOffset = daysOffset)
            }

        require(specs.map { it.title }.toSet().size == specs.size) { "$source: dday titles are not unique" }
        return specs
    }

    /**
     * Reads the sample schedules [json] lists under `schedules`.
     *
     * A sample schedule is only ever stored switched off, so a catalog that asks for an enabled one is rejected here
     * instead of registering a live alarm the moment the samples are written.
     *
     * @param source the name the catalog is reported by when it is malformed.
     * @param expectedCount how many schedules the catalog must list; every shipped catalog lists [SCHEDULE_COUNT].
     * @return the schedules in catalog order, empty when the catalog has no `schedules` array (no shipped catalog
     * omits it).
     * @throws IllegalArgumentException when `schedules` is present but is not an array, when a schedule misses a
     * field or holds a value the app cannot store, when it is switched on, when labels are duplicated, or when the
     * catalog does not list [expectedCount] schedules.
     */
    fun parseSchedules(
        json: String,
        source: String = "sample_diaries",
        expectedCount: Int = SCHEDULE_COUNT,
    ): List<SampleScheduleSpec> {
        val root = JsonParser.parseString(json)
        require(root.isJsonObject) { "$source: the catalog is not a JSON object" }
        val schedules = root.asJsonObject.get(KEY_SCHEDULES) ?: return emptyList()
        require(schedules.isJsonArray) { "$source: schedules is not an array" }

        val specs =
            schedules.asJsonArray.mapIndexed { index, element ->
                val where = "$source schedule #${index + 1}"
                require(element.isJsonObject) { "$where: not a JSON object" }
                val entry = element.asJsonObject
                val timeInMinutes = entry.intOrNull(KEY_TIME_IN_MINUTES) ?: throw IllegalArgumentException("$where: missing timeInMinutes")
                val days = entry.intOrNull(KEY_DAYS) ?: throw IllegalArgumentException("$where: missing days")
                val workMode = entry.intOrNull(KEY_WORK_MODE) ?: throw IllegalArgumentException("$where: missing workMode")
                val label = entry.stringOrNull(KEY_LABEL)?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("$where: missing label")
                val isEnabled = entry.get(KEY_IS_ENABLED)?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false

                require(timeInMinutes in 0 until DAY_MINUTES) { "$where: timeInMinutes $timeInMinutes is out of range" }
                require(days != 0 && days and ALL_DAYS_BITS.inv() == 0) { "$where: days $days is not a day bitmask" }
                require(workMode in SUPPORTED_WORK_MODES) { "$where: workMode $workMode is not a supported work mode" }
                require(!isEnabled) { "$where: a sample schedule must stay switched off" }

                SampleScheduleSpec(
                    timeInMinutes = timeInMinutes,
                    days = days,
                    workMode = workMode,
                    label = label,
                    isEnabled = false,
                )
            }

        require(specs.size == expectedCount) { "$source: expected $expectedCount schedules but found ${specs.size}" }
        require(specs.map { it.label }.toSet().size == specs.size) { "$source: schedule labels are not unique" }
        return specs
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
