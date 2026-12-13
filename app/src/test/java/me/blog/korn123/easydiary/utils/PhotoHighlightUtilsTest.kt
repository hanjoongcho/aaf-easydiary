package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.PhotoUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Unit tests for the day each photo highlight period shows (issue #408).
 *
 * The bug they stand for: the days were worked out in milliseconds from the moment the scan ran, so an
 * entry of exactly one month or one year ago could be skipped depending on the hour of the day and on
 * how old the oldest entry was, and the search only ever looked forward from the anniversary. Every
 * period now names a calendar day, the day itself wins when it holds a photo, and the nearest day
 * within three days is the only fallback.
 */
class PhotoHighlightUtilsTest {
    private val today = LocalDate.of(2026, 12, 13)

    @Test
    fun `the anniversary day is shown when the oldest entry is that day`() {
        // The entry is the whole database: 365 days and a few hours old when 2026-12-13 is the day.
        val anniversary = diaryAt(LocalDate.of(2025, 12, 13))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2025, 12, 13), listOf(anniversary))

        assertEquals(
            listOf(PhotoHighlightUtils.Highlight(PhotoHighlightUtils.Period(LocalDate.of(2025, 12, 13), yearsAgo = 1), listOf(anniversary))),
            highlights,
        )
    }

    @Test
    fun `a morning entry of the anniversary day is found`() {
        val morning = diaryAt(LocalDate.of(2025, 12, 13), hour = 9)
        val oldest = diaryAt(LocalDate.of(2025, 12, 13), hour = 9, minute = 30)

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2025, 12, 13), listOf(morning, oldest))

        assertEquals(listOf(morning, oldest), highlights.single().diaries)
        assertEquals(1, highlights.single().period.yearsAgo)
    }

    @Test
    fun `the whole target day counts from its first minute to its last`() {
        val afterMidnight = diaryAt(LocalDate.of(2026, 11, 13), hour = 0, minute = 5)
        val beforeMidnight = diaryAt(LocalDate.of(2026, 11, 13), hour = 23, minute = 55)

        val highlights =
            PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 11, 13), listOf(afterMidnight, beforeMidnight))

        assertEquals(listOf(afterMidnight, beforeMidnight), highlights.single().diaries)
        assertEquals(1, highlights.single().period.monthsAgo)
    }

    @Test
    fun `the exact day wins over an entry next to it`() {
        val exact = diaryAt(LocalDate.of(2026, 11, 13))
        val nextDay = diaryAt(LocalDate.of(2026, 11, 14))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 11, 13), listOf(exact, nextDay))

        assertEquals(listOf(exact), highlights.single().diaries)
    }

    @Test
    fun `an entry the day before the anniversary is used as one year ago`() {
        // 366 days before 2026-12-13: the leap year case the millisecond window dropped.
        val dayBefore = diaryAt(LocalDate.of(2025, 12, 12))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2025, 12, 12), listOf(dayBefore))

        assertEquals(LocalDate.of(2025, 12, 13), highlights.single().period.targetDate)
        assertEquals(1, highlights.single().period.yearsAgo)
        assertEquals(listOf(dayBefore), highlights.single().diaries)
    }

    @Test
    fun `without an entry on the target day the nearest day within three days is used`() {
        val threeDaysBefore = diaryAt(LocalDate.of(2026, 11, 10))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 11, 10), listOf(threeDaysBefore))

        assertEquals(listOf(threeDaysBefore), highlights.single().diaries)
        assertEquals(1, highlights.single().period.monthsAgo)
    }

    @Test
    fun `a day beyond the three day buffer is not used`() {
        val fourDaysBefore = diaryAt(LocalDate.of(2026, 11, 9))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 11, 9), listOf(fourDaysBefore))

        assertTrue(highlights.isEmpty())
    }

    @Test
    fun `of two days equally close the earlier one wins`() {
        val twoDaysBefore = diaryAt(LocalDate.of(2026, 11, 11))
        val twoDaysAfter = diaryAt(LocalDate.of(2026, 11, 15))

        val nearest = PhotoHighlightUtils.nearestPhotoDay(today.minusMonths(1), listOf(twoDaysAfter, twoDaysBefore))

        assertEquals(twoDaysBefore, nearest)
    }

    @Test
    fun `a day without a photo is not a photo day`() {
        val textOnly = diaryAt(LocalDate.of(2026, 11, 13), photos = 0)
        val withPhoto = diaryAt(LocalDate.of(2026, 11, 14))

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 11, 13), listOf(textOnly, withPhoto))

        assertEquals(listOf(withPhoto), highlights.single().diaries)
    }

    @Test
    fun `every entry of the chosen day keeps its photos`() {
        val morning = diaryAt(LocalDate.of(2026, 11, 13), hour = 8, photos = 2)
        val evening = diaryAt(LocalDate.of(2026, 11, 13), hour = 21)
        val previousMonth = diaryAt(LocalDate.of(2026, 10, 13))

        val highlights =
            PhotoHighlightUtils.highlights(today, LocalDate.of(2026, 10, 13), listOf(evening, previousMonth, morning))

        assertEquals(2, highlights.size)
        assertEquals(listOf(morning, evening), highlights[0].diaries)
        assertEquals(listOf(previousMonth), highlights[1].diaries)
        assertEquals(2, morning.photoUrisWithEncryptionPolicy()?.size)
    }

    @Test
    fun `an all day entry is found on the date it reports`() {
        // Saved on 14 December in a time zone that was a day ahead; the entry belongs to 13 December.
        val allDay = diaryAt(LocalDate.of(2025, 12, 14), isAllDay = true, dateString = "2025-12-13")

        val highlights = PhotoHighlightUtils.highlights(today, LocalDate.of(2025, 12, 14), listOf(allDay))

        assertEquals(LocalDate.of(2025, 12, 13), highlights.single().period.targetDate)
        assertEquals(listOf(allDay), highlights.single().diaries)
    }

    @Test
    fun `the yearly periods stop at the year that holds the oldest entry`() {
        val oldest = LocalDate.of(2024, 6, 1)

        val periods = PhotoHighlightUtils.periods(today, oldest)

        assertEquals(listOf(1, 2), periods.filter { it.isYearly }.map { it.yearsAgo })
        assertEquals((1..PhotoHighlightUtils.MONTHLY_PERIOD_COUNT).toList(), periods.filter { !it.isYearly }.map { it.monthsAgo })
    }

    @Test
    fun `a month that cannot reach the oldest entry is left out`() {
        val oldest = LocalDate.of(2026, 11, 9)

        val periods = PhotoHighlightUtils.periods(today, oldest)

        assertEquals(listOf(1), periods.map { it.monthsAgo })
        assertTrue(periods.none { it.isYearly })
    }

    @Test
    fun `a leap day anniversary is counted by the calendar`() {
        val leapDayToday = LocalDate.of(2024, 2, 29)
        val entry = diaryAt(LocalDate.of(2023, 2, 28))

        val highlights = PhotoHighlightUtils.highlights(leapDayToday, LocalDate.of(2023, 2, 28), listOf(entry))

        assertEquals(listOf(PhotoHighlightUtils.Highlight(PhotoHighlightUtils.Period(LocalDate.of(2023, 2, 28), yearsAgo = 1), listOf(entry))), highlights)
        assertTrue(PhotoHighlightUtils.periods(leapDayToday, LocalDate.of(2023, 2, 28)).any { it.targetDate == LocalDate.of(2024, 1, 29) })
    }

    @Test
    fun `periods start one month back and end with the oldest year`() {
        val periods = PhotoHighlightUtils.periods(today, LocalDate.of(2017, 5, 5))

        assertEquals(LocalDate.of(2026, 11, 13), periods.first().targetDate)
        assertEquals(1, periods.first().monthsAgo)
        assertTrue(periods.last().isYearly)
        assertEquals(LocalDate.of(2017, 12, 13), periods.last().targetDate)
        assertEquals(9, periods.last().yearsAgo)
    }

    @Test
    fun `an all day entry without a readable date falls back to its written moment`() {
        val noDateString = diaryAt(LocalDate.of(2025, 12, 13), isAllDay = true, dateString = null)
        val unreadable = diaryAt(LocalDate.of(2025, 12, 13), isAllDay = true, dateString = "not a date")

        assertEquals(LocalDate.of(2025, 12, 13), PhotoHighlightUtils.dateOf(noDateString))
        assertEquals(LocalDate.of(2025, 12, 13), PhotoHighlightUtils.dateOf(unreadable))
    }

    private fun diaryAt(
        date: LocalDate,
        hour: Int = 9,
        minute: Int = 0,
        isAllDay: Boolean = false,
        dateString: String? = null,
        photos: Int = 1,
    ): Diary =
        Diary(
            diaryId = date.toEpochDay() * 100 + hour * 10 + minute / 10,
            currentTimeMillis =
                date
                    .atTime(hour, minute)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli(),
            title = date.toString(),
            photoUris = (1..photos).map { PhotoUri("photo_${date}_$it.jpg") },
            isAllDay = isAllDay,
            dateString = dateString,
        )
}
