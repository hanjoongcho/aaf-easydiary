package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.shouldShowDDayBadge
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Unit tests for when a card, a timeline row or the reading screen shows the D-Day badge.
 *
 * An 'All day' diary is anchored to 00:00 of its day, so comparing that instant with the current time hid
 * the `D-Day` badge for the whole day the entry fell on. It is compared by day now: today and later show the
 * badge, yesterday and earlier do not. A diary with a time keeps the millisecond comparison, and the
 * elapsed-days setting still shows the badge on every diary.
 */
class DiaryDDayBadgeTest {
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)
    private val todayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    private val noon = todayStart + 12 * 60 * 60 * 1000L

    private fun allDay(daysFromToday: Long) =
        Diary(
            // An all-day entry stores 00:00 of its day; the anchor is read from the date string.
            currentTimeMillis = today.plusDays(daysFromToday).atStartOfDay(zone).toInstant().toEpochMilli(),
            dateString = today.plusDays(daysFromToday).toString(),
            isAllDay = true,
        )

    private fun timed(atMillis: Long) = Diary(currentTimeMillis = atMillis, isAllDay = false)

    @Test
    fun `an all day diary of today shows the D-Day badge`() {
        assertTrue(allDay(0).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
    }

    @Test
    fun `an all day diary of a later day shows the D-Day badge`() {
        assertTrue(allDay(1).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertTrue(allDay(30).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
    }

    @Test
    fun `an all day diary of an earlier day hides the D-Day badge`() {
        assertFalse(allDay(-1).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertFalse(allDay(-30).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
    }

    @Test
    fun `an all day diary without a readable date falls back to its stored instant`() {
        val beforeToday = timed(noon - 24 * 60 * 60 * 1000L).copy(isAllDay = true, dateString = null)
        val laterToday = timed(noon + 60_000L).copy(isAllDay = true, dateString = "not a date")

        assertFalse(beforeToday.shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertTrue(laterToday.shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
    }

    @Test
    fun `a timed diary keeps the millisecond comparison`() {
        assertTrue(timed(noon + 1).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertTrue(timed(noon + 60 * 60 * 1000L).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))

        // The same instant as now, and anything before it, stays hidden as before.
        assertFalse(timed(noon).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertFalse(timed(noon - 1).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
        assertFalse(timed(noon - 60 * 60 * 1000L).shouldShowDDayBadge(nowMillis = noon, todayStartMillis = todayStart))
    }

    @Test
    fun `the elapsed days setting shows the D-Day badge on every diary`() {
        assertTrue(
            allDay(-1).shouldShowDDayBadge(
                enableElapsedDays = true,
                nowMillis = noon,
                todayStartMillis = todayStart,
            ),
        )
        assertTrue(
            timed(noon - 24 * 60 * 60 * 1000L).shouldShowDDayBadge(
                enableElapsedDays = true,
                nowMillis = noon,
                todayStartMillis = todayStart,
            ),
        )
        assertTrue(
            allDay(0).shouldShowDDayBadge(
                enableElapsedDays = true,
                nowMillis = noon,
                todayStartMillis = todayStart,
            ),
        )
    }
}
