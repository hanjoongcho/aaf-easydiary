package me.blog.korn123.easydiary.presentation.dev.sample

import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import me.blog.korn123.easydiary.domain.model.TagRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the sample diary catalogs the dev console ships in `app/src/main/assets`.
 *
 * The catalogs are the data behind the screenshots and screen recordings of the app, so a broken one is not caught by
 * compiling: a missing field, an unknown symbol or a set that no longer fills today, yesterday, the last two weeks or
 * 'On This Day' would only show up in a picture. These tests read the assets themselves, so CI fails here instead.
 */
class SampleDiaryCatalogTest {
    @Test
    fun `every catalog parses into the documented number of entries`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val specs = catalogOf(locale)
            assertEquals("${locale.assetName} entry count", SampleDiaryCatalog.ENTRY_COUNT, specs.size)
            assertEquals("${locale.assetName} titles are unique", specs.size, specs.map { it.title }.toSet().size)
            assertEquals("${locale.assetName} bodies are unique", specs.size, specs.map { it.contents }.toSet().size)
        }
    }

    @Test
    fun `every entry carries the fields a diary needs and a symbol both flavors draw`() {
        SampleDiaryLocale.entries.forEach { locale ->
            catalogOf(locale).forEachIndexed { index, spec ->
                val where = "${locale.assetName} #${index + 1}"
                assertTrue("$where title", spec.title.isNotBlank())
                assertTrue("$where contents", spec.contents.length >= 40)
                assertTrue("$where daysAgo", spec.daysAgo >= 0)
                assertTrue("$where hour", spec.hour in 0..23)
                assertTrue("$where minute", spec.minute in 0..59)
                assertTrue("$where symbol", spec.symbol in SampleDiarySymbols.builtInSymbols)
                assertTrue("$where tags", spec.tags.isNotEmpty())
                assertEquals("$where tags are cleaned", spec.tags, TagRules.sanitizeAll(spec.tags))
                assertTrue("$where is not all-day", !spec.isAllDay)
            }
        }
    }

    @Test
    fun `the weather label belongs to the symbol the entry is stored with`() {
        SampleDiaryLocale.entries.forEach { locale ->
            catalogOf(locale).forEachIndexed { index, spec ->
                val where = "${locale.assetName} #${index + 1}"
                if (SampleDiarySymbols.isWeatherSymbol(spec.symbol)) {
                    assertEquals("$where weather", SampleDiarySymbols.weatherLabels[spec.symbol], spec.weather)
                } else {
                    assertEquals("$where weather is empty for a task symbol", "", spec.weather)
                }
            }
        }
    }

    @Test
    fun `the dates fill today, yesterday, the last two weeks, last month and a year ago today`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val daysAgo = catalogOf(locale).map { it.daysAgo }
            val where = locale.assetName

            assertTrue("$where has entries written today", daysAgo.count { it == 0 } >= 2)
            assertTrue("$where has entries written yesterday", daysAgo.contains(1))
            assertTrue("$where fills the last two weeks", (0..13).count { daysAgo.contains(it) } >= 12)
            assertTrue("$where has entries from last month", daysAgo.count { it in 20..45 } >= 4)
            assertEquals("$where has a diary of one year ago today, twice", 2, daysAgo.count { it == 365 })
            assertTrue("$where spreads over the past year", daysAgo.count { it > 45 } >= 4)
        }
    }

    @Test
    fun `the times fill every part of the day`() {
        val buckets =
            mapOf(
                "morning" to 6..10,
                "midday" to 11..16,
                "evening" to 17..21,
                "night" to setOf(22, 23, 0, 1, 2, 3, 4, 5),
            )
        SampleDiaryLocale.entries.forEach { locale ->
            val hours = catalogOf(locale).map { it.hour }.toSet()
            buckets.forEach { (name, range) ->
                assertTrue(
                    "${locale.assetName} has an entry in the $name",
                    hours.any { hour -> hour in range },
                )
            }
        }
    }

    @Test
    fun `the symbols and the tags are spread so the dashboard charts have something to draw`() {
        val expectedTags =
            mapOf(
                SampleDiaryLocale.KOREAN to setOf("여행", "개발", "가족", "독서", "운동", "일상"),
                SampleDiaryLocale.ENGLISH to setOf("Travel", "Dev", "Family", "Reading", "Workout", "Daily"),
                SampleDiaryLocale.JAPANESE to setOf("旅行", "開発", "家族", "読書", "運動", "日常"),
                SampleDiaryLocale.CHINESE_SIMPLIFIED to setOf("旅行", "开发", "家庭", "阅读", "运动", "日常"),
                SampleDiaryLocale.CHINESE_TRADITIONAL to setOf("旅行", "開發", "家庭", "閱讀", "運動", "日常"),
                SampleDiaryLocale.GERMAN to setOf("Reisen", "Entwicklung", "Familie", "Lesen", "Sport", "Alltag"),
                SampleDiaryLocale.SPANISH to setOf("Viajes", "Desarrollo", "Familia", "Lectura", "Deporte", "Cotidiano"),
                SampleDiaryLocale.FRENCH to setOf("Voyage", "Développement", "Famille", "Lecture", "Sport", "Quotidien"),
                SampleDiaryLocale.HINDI to setOf("यात्रा", "विकास", "परिवार", "पढ़ना", "व्यायाम", "दैनिक"),
                SampleDiaryLocale.ITALIAN to setOf("Viaggi", "Sviluppo", "Famiglia", "Lettura", "Sport", "Quotidiano"),
                SampleDiaryLocale.RUSSIAN to setOf("Путешествия", "Разработка", "Семья", "Чтение", "Спорт", "Повседневность"),
            )
        assertEquals("every locale has an expected tag set", SampleDiaryLocale.entries.toSet(), expectedTags.keys)

        SampleDiaryLocale.entries.forEach { locale ->
            val specs = catalogOf(locale)
            val where = locale.assetName

            val symbolUse = specs.groupingBy { it.symbol }.eachCount()
            assertEquals("$where uses at least four symbols", true, symbolUse.size >= 4)
            symbolUse.forEach { (symbol, count) ->
                assertTrue("$where symbol $symbol is used $count times", count >= 2)
            }

            val tagUse = specs.flatMap { it.tags }.groupingBy { it }.eachCount()
            assertEquals("$where tag set", expectedTags.getValue(locale), tagUse.keys)
            tagUse.forEach { (tag, count) ->
                assertTrue("$where tag $tag is used $count times", count >= 4)
            }
        }
    }

    @Test
    fun `some entries are written with the markdown the reading screen renders`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val contents = catalogOf(locale).map { it.contents }
            val markdown = contents.count { body -> body.contains("## ") || body.contains("**") || body.startsWith(">") || body.contains("\n> ") }
            assertTrue("${locale.assetName} has markdown entries", markdown >= 3)
            assertTrue("${locale.assetName} has a checklist", contents.any { body -> body.contains("- [ ]") })
            assertTrue("${locale.assetName} has a checked checklist item", contents.any { body -> body.contains("- [x]") })
        }
    }

    @Test
    fun `every catalog writes the same days so switching the language keeps the charts`() {
        val schedule = { locale: SampleDiaryLocale -> catalogOf(locale).map { spec -> Triple(spec.daysAgo, spec.hour, spec.symbol) } }
        val korean = schedule(SampleDiaryLocale.KOREAN)
        SampleDiaryLocale.entries.forEach { locale ->
            assertEquals("${locale.assetName} schedule", korean, schedule(locale))
        }
    }

    @Test
    fun `an entry of today is dated in the past even when its hour has not come yet`() {
        val now = ZonedDateTime.of(2026, 12, 10, 9, 0, 0, 0, ZoneId.systemDefault())
        val morning = SampleDiarySpec("t", "c", 0, 7, 30, 1, "sunny", emptyList())
        val evening = SampleDiarySpec("t", "c", 0, 21, 30, 1, "sunny", emptyList())

        val writtenMorning = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(SampleDiaryCatalog.timeMillis(morning, now, 0)), now.zone)
        val writtenEvening = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(SampleDiaryCatalog.timeMillis(evening, now, 1)), now.zone)

        assertEquals(7, writtenMorning.hour)
        assertEquals(30, writtenMorning.minute)
        assertTrue(writtenEvening.isBefore(now))
        assertTrue(writtenEvening.toLocalDate() == now.toLocalDate())
    }

    @Test
    fun `an entry of an earlier day keeps the hour the catalog names`() {
        val now = ZonedDateTime.of(2026, 12, 10, 9, 0, 0, 0, ZoneId.systemDefault())
        val spec = SampleDiarySpec("t", "c", 365, 21, 55, 2, "partly-cloudy", emptyList())
        val written = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(SampleDiaryCatalog.timeMillis(spec, now, 0)), now.zone)

        assertEquals(now.toLocalDate().minusDays(365), written.toLocalDate())
        assertEquals(21, written.hour)
        assertEquals(55, written.minute)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a catalog that names a symbol only one flavor draws is rejected`() {
        SampleDiaryCatalog.parse(
            """
            {
              "version": 1,
              "locale": "en",
              "diaries": [
                {"title": "t", "contents": "c", "daysAgo": 0, "hour": 1, "minute": 0, "symbol": 250, "weather": "", "tags": ["Daily"]}
              ]
            }
            """.trimIndent(),
            "broken",
        )
    }

    private fun catalogOf(locale: SampleDiaryLocale): List<SampleDiarySpec> = SampleDiaryCatalog.parse(asset(locale).readText(), locale.assetName)

    /**
     * The catalog file of [locale].
     *
     * A unit test runs with the module directory as its working directory, but that is a detail of the build rather
     * than something this test should depend on, so the assets directory is looked for upward from where the test
     * starts.
     */
    private fun asset(locale: SampleDiaryLocale): File {
        var directory: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (directory != null) {
            listOf(
                File(directory, "app/src/main/assets/${locale.assetName}"),
                File(directory, "src/main/assets/${locale.assetName}"),
            ).firstOrNull { it.isFile }
                ?.let { return it }
            directory = directory.parentFile
        }
        throw AssertionError("cannot find app/src/main/assets/${locale.assetName} from ${System.getProperty("user.dir")}")
    }
}
