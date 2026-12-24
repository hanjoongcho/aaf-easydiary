package me.blog.korn123.easydiary.presentation.dev.sample

import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.utils.PhotoHighlightUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the sample diary catalogs the dev console ships in `app/src/lab/assets` (the `lab` flavor only).
 *
 * The catalogs are the data behind the screenshots and screen recordings of the app, so a broken one is not caught by
 * compiling: a missing field, an unknown symbol or a set that no longer fills today, yesterday, the last two weeks or
 * 'On This Day' would only show up in a picture. These tests read the assets themselves, so CI fails here instead.
 *
 * The Korean catalog is the first one rewritten for Stage 1 of the redesign: thirty entries use Leisure symbols and
 * eight more use the Task symbols (two each of Todo, Doing, Done and Cancel) so the dashboard's open and closed task
 * cards have entries to show, and the dates are chosen to fill the photo highlight periods, the writing streak and
 * 'On This Day'. The other ten locales still hold the thirty weather/task symbol catalogs and are rewritten in Stage
 * 2, so the tests treat them as they are until then.
 */
class SampleDiaryCatalogTest {
    @Test
    fun `every catalog parses into the documented number of entries`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val specs = catalogOf(locale)
            assertEquals("${locale.assetName} entry count", locale.entryCount, specs.size)
            assertEquals("${locale.assetName} titles are unique", specs.size, specs.map { it.title }.toSet().size)
            assertEquals("${locale.assetName} bodies are unique", specs.size, specs.map { it.contents }.toSet().size)
        }
    }

    @Test
    fun `every entry carries the fields a diary needs and a supported symbol`() {
        SampleDiaryLocale.entries.forEach { locale ->
            catalogOf(locale).forEachIndexed { index, spec ->
                val where = "${locale.assetName} #${index + 1}"
                assertTrue("$where title", spec.title.isNotBlank())
                assertTrue("$where contents", spec.contents.length >= 40)
                assertTrue("$where daysAgo", spec.daysAgo >= 0)
                assertTrue("$where hour", spec.hour in 0..23)
                assertTrue("$where minute", spec.minute in 0..59)
                assertTrue("$where symbol", spec.symbol in SampleDiarySymbols.supportedSymbols)
                assertTrue("$where tags", spec.tags.isNotEmpty())
                assertEquals("$where tags are cleaned", spec.tags, TagRules.sanitizeAll(spec.tags))
                assertTrue("$where is not all-day", !spec.isAllDay)
            }
        }
    }

    @Test
    fun `the korean catalog uses leisure symbols and the eight task entries`() {
        val symbols = catalogOf(SampleDiaryLocale.KOREAN).map { it.symbol }
        symbols.forEach { symbol ->
            assertTrue(
                "symbol $symbol is a Leisure or Task symbol",
                SampleDiarySymbols.isLeisureSymbol(symbol) || SampleDiarySymbols.isTaskSymbol(symbol),
            )
        }
        assertEquals("leisure entries", 30, symbols.count { SampleDiarySymbols.isLeisureSymbol(it) })
        assertEquals("task entries", 8, symbols.count { SampleDiarySymbols.isTaskSymbol(it) })

        val taskUse = symbols.filter { SampleDiarySymbols.isTaskSymbol(it) }.groupingBy { it }.eachCount()
        assertEquals("task symbols in use", SampleDiarySymbols.taskSymbols, taskUse.keys)
        taskUse.forEach { (symbol, count) ->
            assertEquals("task symbol $symbol is used twice", 2, count)
        }
    }

    @Test
    fun `the korean task entries fill both the open and the closed task cards`() {
        val symbols = catalogOf(SampleDiaryLocale.KOREAN).map { it.symbol }
        val open = setOf(SampleDiarySymbols.TASK_TODO, SampleDiarySymbols.TASK_DOING)
        val closed = setOf(SampleDiarySymbols.TASK_DONE, SampleDiarySymbols.TASK_CANCEL)

        assertEquals("open task entries (Todo and Doing)", 4, symbols.count { it in open })
        assertEquals("closed task entries (Done and Cancel)", 4, symbols.count { it in closed })
    }

    @Test
    fun `the weather label belongs to the symbol the entry is stored with`() {
        SampleDiaryLocale.entries.forEach { locale ->
            catalogOf(locale).forEachIndexed { index, spec ->
                val where = "${locale.assetName} #${index + 1}"
                if (SampleDiarySymbols.isWeatherSymbol(spec.symbol)) {
                    assertEquals("$where weather", SampleDiarySymbols.weatherLabels[spec.symbol], spec.weather)
                } else {
                    assertEquals("$where weather is empty for a non-weather symbol", "", spec.weather)
                }
            }
        }
    }

    @Test
    fun `the dates fill today, yesterday, the last two weeks and the past year`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val daysAgo = catalogOf(locale).map { it.daysAgo }
            val where = locale.assetName

            assertTrue("$where has entries written today", daysAgo.count { it == 0 } >= 2)
            assertTrue("$where has entries written yesterday", daysAgo.contains(1))
            assertTrue("$where fills the last two weeks", (0..13).count { daysAgo.contains(it) } >= 12)
            assertTrue("$where spreads over the past year", daysAgo.count { it > 45 } >= 4)

            when (locale) {
                // Stage 1: the Korean catalog fills a two-week writing streak, one photo day a month back for every
                // monthly photo highlight period and two entries for each of 365 / 366 days ago ('On This Day').
                SampleDiaryLocale.KOREAN -> {
                    assertTrue("$where keeps a writing streak of twelve consecutive days", (0..12).all { daysAgo.contains(it) })
                    assertTrue("$where has a day from about a month ago", daysAgo.any { it in 28..31 })
                    assertEquals("$where has two diaries of one year ago today (365 days)", 2, daysAgo.count { it == 365 })
                    assertEquals("$where has two diaries of one year ago today (366 days)", 2, daysAgo.count { it == 366 })
                }

                else -> {
                    assertTrue("$where has entries from last month", daysAgo.count { it in 20..45 } >= 4)
                    assertEquals("$where has a diary of one year ago today, twice", 2, daysAgo.count { it == 365 })
                }
            }
        }
    }

    @Test
    fun `the korean catalog fills every photo highlight period for any generation day`() {
        val daysAgo = catalogOf(SampleDiaryLocale.KOREAN).map { it.daysAgo }
        var today = LocalDate.of(2027, 1, 1)
        val lastDay = LocalDate.of(2029, 12, 31)
        while (!today.isAfter(lastDay)) {
            val photoDays = daysAgo.map { days -> today.minusDays(days.toLong()) }.toSet()
            val oldestDate = photoDays.minByOrNull { it.toEpochDay() }!!
            PhotoHighlightUtils.periods(today, oldestDate).forEach { period ->
                assertNotNull(
                    "$today has no photo day for the ${if (period.isYearly) "${period.yearsAgo}y" else "${period.monthsAgo}m"} highlight",
                    PhotoHighlightUtils.nearestPhotoDay(period.targetDate, photoDays),
                )
            }
            today = today.plusDays(1)
        }
    }

    @Test
    fun `the korean catalog gives On This Day entries on every day of the year`() {
        val daysAgo = catalogOf(SampleDiaryLocale.KOREAN).map { it.daysAgo }
        var today = LocalDate.of(2027, 1, 1)
        val lastDay = LocalDate.of(2029, 12, 31)
        while (!today.isAfter(lastDay)) {
            // No past year has a February 29 except a leap year two or four years back, which no catalog can date.
            if (!(today.monthValue == 2 && today.dayOfMonth == 29)) {
                val pastSameDay =
                    daysAgo.count { days ->
                        val written = today.minusDays(days.toLong())
                        written.year < today.year && written.monthValue == today.monthValue && written.dayOfMonth == today.dayOfMonth
                    }
                assertTrue("$today has $pastSameDay On This Day entries", pastSameDay >= 2)
            }
            today = today.plusDays(1)
        }
    }

    @Test
    fun `the korean catalog lists sample D-Days with past and coming days`() {
        val ddays = SampleDiaryCatalog.parseDDays(asset(SampleDiaryLocale.KOREAN).readText(), SampleDiaryLocale.KOREAN.assetName)
        assertTrue("at least four sample D-Days", ddays.size >= 4)
        assertEquals("sample D-Day titles are unique", ddays.size, ddays.map { it.title }.toSet().size)
        assertTrue("every sample D-Day has a title", ddays.all { it.title.isNotBlank() })
        assertTrue("has a past D-Day (D+)", ddays.any { it.daysOffset < 0 })
        assertTrue("has a coming D-Day (D-)", ddays.any { it.daysOffset > 0 })
    }

    @Test
    fun `a catalog without a ddays array lists no D-Days`() {
        val english = asset(SampleDiaryLocale.ENGLISH).readText()
        assertTrue(SampleDiaryCatalog.parseDDays(english, SampleDiaryLocale.ENGLISH.assetName).isEmpty())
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
                SampleDiaryLocale.KOREAN to setOf("여행", "운동", "독서", "가족", "일상", "취미"),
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
    fun `every catalog not rewritten yet writes the same days so switching the language keeps the charts`() {
        val schedule = { locale: SampleDiaryLocale -> catalogOf(locale).map { spec -> Triple(spec.daysAgo, spec.hour, spec.symbol) } }
        val english = schedule(SampleDiaryLocale.ENGLISH)
        // The Korean catalog was rewritten first (Stage 1); the other ten keep the old schedule until Stage 2 aligns
        // them to the rewritten Korean catalog.
        SampleDiaryLocale.entries
            .filter { locale -> locale != SampleDiaryLocale.KOREAN }
            .forEach { locale ->
                assertEquals("${locale.assetName} schedule", english, schedule(locale))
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

    private fun catalogOf(locale: SampleDiaryLocale): List<SampleDiarySpec> =
        SampleDiaryCatalog.parse(asset(locale).readText(), locale.assetName, locale.entryCount)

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
                File(directory, "app/src/lab/assets/${locale.assetName}"),
                File(directory, "src/lab/assets/${locale.assetName}"),
            ).firstOrNull { it.isFile }
                ?.let { return it }
            directory = directory.parentFile
        }
        throw AssertionError("cannot find app/src/lab/assets/${locale.assetName} from ${System.getProperty("user.dir")}")
    }
}
