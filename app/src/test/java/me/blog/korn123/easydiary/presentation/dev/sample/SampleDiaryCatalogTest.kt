package me.blog.korn123.easydiary.presentation.dev.sample

import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import me.blog.korn123.easydiary.domain.model.TagRules
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.helper.FRIDAY_BIT
import me.blog.korn123.easydiary.helper.MONDAY_BIT
import me.blog.korn123.easydiary.helper.SATURDAY_BIT
import me.blog.korn123.easydiary.helper.SUNDAY_BIT
import me.blog.korn123.easydiary.helper.THURSDAY_BIT
import me.blog.korn123.easydiary.helper.TUESDAY_BIT
import me.blog.korn123.easydiary.helper.WEDNESDAY_BIT
import me.blog.korn123.easydiary.utils.PhotoHighlightUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * All eleven catalogs hold the same thirty-eight entries, six D-Days and three schedules on the same schedule,
 * translated into their language: thirty entries use the Leisure symbols (two to four each) and eight use the Task
 * symbols (two each of Todo, Doing, Done and Cancel) so the dashboard's open and closed task cards have entries to
 * show, and the dates are chosen to fill the photo highlight periods, the writing streak and 'On This Day'. The
 * sample schedules are all switched off, so writing the samples never registers a live alarm or starts a backup.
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
    fun `every catalog uses leisure symbols and the eight task entries`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val symbols = catalogOf(locale).map { it.symbol }
            val where = locale.assetName
            symbols.forEach { symbol ->
                assertTrue(
                    "$where symbol $symbol is a Leisure or Task symbol",
                    SampleDiarySymbols.isLeisureSymbol(symbol) || SampleDiarySymbols.isTaskSymbol(symbol),
                )
            }
            assertEquals("$where leisure entries", 30, symbols.count { SampleDiarySymbols.isLeisureSymbol(it) })
            assertEquals("$where task entries", 8, symbols.count { SampleDiarySymbols.isTaskSymbol(it) })

            val taskUse = symbols.filter { SampleDiarySymbols.isTaskSymbol(it) }.groupingBy { it }.eachCount()
            assertEquals("$where task symbols in use", SampleDiarySymbols.taskSymbols, taskUse.keys)
            taskUse.forEach { (symbol, count) ->
                assertEquals("$where task symbol $symbol is used twice", 2, count)
            }
        }
    }

    @Test
    fun `every catalog's task entries fill both the open and the closed task cards`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val symbols = catalogOf(locale).map { it.symbol }
            val open = setOf(SampleDiarySymbols.TASK_TODO, SampleDiarySymbols.TASK_DOING)
            val closed = setOf(SampleDiarySymbols.TASK_DONE, SampleDiarySymbols.TASK_CANCEL)

            assertEquals("${locale.assetName} open task entries (Todo and Doing)", 4, symbols.count { it in open })
            assertEquals("${locale.assetName} closed task entries (Done and Cancel)", 4, symbols.count { it in closed })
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
            assertTrue("$where keeps a writing streak of twelve consecutive days", (0..12).all { daysAgo.contains(it) })
            assertTrue("$where has a day from about a month ago", daysAgo.any { it in 28..31 })
            assertEquals("$where has two diaries of one year ago today (365 days)", 2, daysAgo.count { it == 365 })
            assertEquals("$where has two diaries of one year ago today (366 days)", 2, daysAgo.count { it == 366 })
        }
    }

    @Test
    fun `every catalog fills every photo highlight period for any generation day`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val daysAgo = catalogOf(locale).map { it.daysAgo }
            var today = LocalDate.of(2027, 1, 1)
            val lastDay = LocalDate.of(2029, 12, 31)
            while (!today.isAfter(lastDay)) {
                val photoDays = daysAgo.map { days -> today.minusDays(days.toLong()) }.toSet()
                val oldestDate = photoDays.minByOrNull { it.toEpochDay() }!!
                PhotoHighlightUtils.periods(today, oldestDate).forEach { period ->
                    assertNotNull(
                        "${locale.assetName} $today has no photo day for the ${if (period.isYearly) "${period.yearsAgo}y" else "${period.monthsAgo}m"} highlight",
                        PhotoHighlightUtils.nearestPhotoDay(period.targetDate, photoDays),
                    )
                }
                today = today.plusDays(1)
            }
        }
    }

    @Test
    fun `every catalog gives On This Day entries on every day of the year`() {
        SampleDiaryLocale.entries.forEach { locale ->
            val daysAgo = catalogOf(locale).map { it.daysAgo }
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
                    assertTrue("${locale.assetName} $today has $pastSameDay On This Day entries", pastSameDay >= 2)
                }
                today = today.plusDays(1)
            }
        }
    }

    @Test
    fun `every catalog lists the six sample D-Days with past, today and coming days`() {
        val koreanOffsets = ddaysOf(SampleDiaryLocale.KOREAN).map { it.daysOffset }
        SampleDiaryLocale.entries.forEach { locale ->
            val ddays = ddaysOf(locale)
            val where = locale.assetName
            assertEquals("$where sample D-Days", 6, ddays.size)
            assertEquals("$where sample D-Day titles are unique", ddays.size, ddays.map { it.title }.toSet().size)
            assertTrue("$where every sample D-Day has a title", ddays.all { it.title.isNotBlank() })
            assertTrue("$where has a past D-Day (D+)", ddays.any { it.daysOffset < 0 })
            assertTrue("$where has a D-Day today", ddays.any { it.daysOffset == 0 })
            assertTrue("$where has a coming D-Day (D-)", ddays.any { it.daysOffset > 0 })
            assertEquals("$where sample D-Day daysOffset", koreanOffsets, ddays.map { it.daysOffset })
        }
    }

    @Test
    fun `a catalog without a ddays array lists no D-Days`() {
        val withoutDDays =
            """
            {
              "version": 1,
              "locale": "en",
              "diaries": []
            }
            """.trimIndent()
        assertTrue(SampleDiaryCatalog.parseDDays(withoutDDays, "without-ddays").isEmpty())
    }

    @Test
    fun `every catalog lists the three sample schedules switched off with the expected days times and work modes`() {
        // Monday is bit 0 … Sunday is bit 6 (MONDAY_BIT=1 … SUNDAY_BIT=64).
        val sundayToWednesday = SUNDAY_BIT or MONDAY_BIT or TUESDAY_BIT or WEDNESDAY_BIT
        val everyDay = MONDAY_BIT or TUESDAY_BIT or WEDNESDAY_BIT or THURSDAY_BIT or FRIDAY_BIT or SATURDAY_BIT or SUNDAY_BIT
        val expectedDays = listOf(sundayToWednesday, everyDay, SATURDAY_BIT)
        val expectedTimes = listOf(0, 1320, 0) // 12:00 a.m., 10:00 p.m., 12:00 a.m.
        val expectedWorkModes =
            listOf(
                AlarmConstants.WORK_MODE_DIARY_WRITING,
                AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS,
                AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL,
            )
        assertEquals("bit constants", listOf(71, 127, 32), expectedDays)

        SampleDiaryLocale.entries.forEach { locale ->
            val schedules = schedulesOf(locale)
            val where = locale.assetName
            assertEquals("$where sample schedules", SampleDiaryCatalog.SCHEDULE_COUNT, schedules.size)
            assertEquals("$where schedule days", expectedDays, schedules.map { it.days })
            assertEquals("$where schedule times", expectedTimes, schedules.map { it.timeInMinutes })
            assertEquals("$where schedule work modes", expectedWorkModes, schedules.map { it.workMode })
            assertTrue("$where schedule labels are unique", schedules.map { it.label }.toSet().size == schedules.size)
            schedules.forEachIndexed { index, spec ->
                val at = "$where schedule #${index + 1}"
                assertTrue("$at label", spec.label.isNotBlank())
                assertTrue("$at timeInMinutes", spec.timeInMinutes in 0 until 1440)
                assertTrue("$at days is a day bitmask", spec.days != 0 && spec.days and SampleDiaryCatalog.ALL_DAYS_BITS.inv() == 0)
                assertTrue("$at workMode", spec.workMode in SampleDiaryCatalog.SUPPORTED_WORK_MODES)
                assertFalse("$at is switched off", spec.isEnabled)
            }
        }
    }

    @Test
    fun `every schedule label keeps its emoji and the non-Korean catalogs carry no Korean`() {
        val korean = schedulesOf(SampleDiaryLocale.KOREAN).map { it.label }
        assertEquals(
            "Korean schedule labels",
            listOf("📒 다이어리 쓰기", "💾 구글드라이브 자동백업", "🔐 토요일마다 전체파일 암호화해서 백업하기"),
            korean,
        )
        val hangul = Regex("[\uAC00-\uD7A3\u1100-\u11FF\u3130-\u318F]")
        SampleDiaryLocale.entries.forEach { locale ->
            val labels = schedulesOf(locale).map { it.label }
            val where = locale.assetName
            assertTrue("$where first label emoji", labels[0].startsWith("📒 "))
            assertTrue("$where second label emoji", labels[1].startsWith("💾 "))
            assertTrue("$where third label emoji", labels[2].startsWith("🔐 "))
            assertTrue("$where labels have text after the emoji", labels.all { it.substringAfter(' ').isNotBlank() })
            if (locale == SampleDiaryLocale.KOREAN) {
                assertTrue("$where labels are Korean", labels.all { hangul.containsMatchIn(it) })
            } else {
                assertFalse("$where labels carry no Korean", labels.any { hangul.containsMatchIn(it) })
            }
        }
    }

    @Test
    fun `a catalog without a schedules array lists no schedules`() {
        val withoutSchedules =
            """
            {
              "version": 1,
              "locale": "en",
              "diaries": []
            }
            """.trimIndent()
        assertTrue(SampleDiaryCatalog.parseSchedules(withoutSchedules, "without-schedules").isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a sample schedule that is switched on is rejected`() {
        SampleDiaryCatalog.parseSchedules(
            """
            {
              "schedules": [
                {"timeInMinutes": 0, "days": 71, "workMode": 0, "label": "x", "isEnabled": true}
              ]
            }
            """.trimIndent(),
            "enabled",
            expectedCount = 1,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a sample schedule whose days are not a day bitmask is rejected`() {
        SampleDiaryCatalog.parseSchedules(
            """
            {
              "schedules": [
                {"timeInMinutes": 0, "days": 128, "workMode": 0, "label": "x", "isEnabled": false}
              ]
            }
            """.trimIndent(),
            "bad-days",
            expectedCount = 1,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a sample schedule with an unknown work mode is rejected`() {
        SampleDiaryCatalog.parseSchedules(
            """
            {
              "schedules": [
                {"timeInMinutes": 0, "days": 1, "workMode": 9, "label": "x", "isEnabled": false}
              ]
            }
            """.trimIndent(),
            "bad-work-mode",
            expectedCount = 1,
        )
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
                SampleDiaryLocale.ENGLISH to setOf("Travel", "Workout", "Reading", "Family", "Daily", "Hobby"),
                SampleDiaryLocale.JAPANESE to setOf("旅行", "運動", "読書", "家族", "日常", "趣味"),
                SampleDiaryLocale.CHINESE_SIMPLIFIED to setOf("旅行", "运动", "阅读", "家庭", "日常", "爱好"),
                SampleDiaryLocale.CHINESE_TRADITIONAL to setOf("旅行", "運動", "閱讀", "家庭", "日常", "愛好"),
                SampleDiaryLocale.GERMAN to setOf("Reisen", "Sport", "Lesen", "Familie", "Alltag", "Hobby"),
                SampleDiaryLocale.SPANISH to setOf("Viajes", "Deporte", "Lectura", "Familia", "Cotidiano", "Aficiones"),
                SampleDiaryLocale.FRENCH to setOf("Voyage", "Sport", "Lecture", "Famille", "Quotidien", "Loisirs"),
                SampleDiaryLocale.HINDI to setOf("यात्रा", "व्यायाम", "पढ़ना", "परिवार", "दैनिक", "शौक"),
                SampleDiaryLocale.ITALIAN to setOf("Viaggi", "Sport", "Lettura", "Famiglia", "Quotidiano", "Hobby"),
                SampleDiaryLocale.RUSSIAN to setOf("Путешествия", "Спорт", "Чтение", "Семья", "Повседневность", "Хобби"),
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
    fun `every catalog writes the same schedule so switching the language keeps the charts`() {
        val schedule = { locale: SampleDiaryLocale ->
            catalogOf(locale).map { spec -> listOf(spec.daysAgo, spec.hour, spec.minute, spec.symbol, spec.weather, spec.isAllDay) }
        }
        val korean = schedule(SampleDiaryLocale.KOREAN)
        SampleDiaryLocale.entries
            .filter { locale -> locale != SampleDiaryLocale.KOREAN }
            .forEach { locale ->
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

    private fun catalogOf(locale: SampleDiaryLocale): List<SampleDiarySpec> =
        SampleDiaryCatalog.parse(asset(locale).readText(), locale.assetName)

    private fun ddaysOf(locale: SampleDiaryLocale): List<SampleDDaySpec> =
        SampleDiaryCatalog.parseDDays(asset(locale).readText(), locale.assetName)

    private fun schedulesOf(locale: SampleDiaryLocale): List<SampleScheduleSpec> =
        SampleDiaryCatalog.parseSchedules(asset(locale).readText(), locale.assetName)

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
