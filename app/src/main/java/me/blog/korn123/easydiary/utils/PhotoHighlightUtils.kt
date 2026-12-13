package me.blog.korn123.easydiary.utils

import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.extensions.dateAnchorTimeMillis
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * The day each photo highlight period answers with (issue #408).
 *
 * The banner lines up one photo day for each of the 11 months back and for each year back to the
 * oldest entry. A period names a target day - the same day N months or N years ago - and the count is
 * made in calendar days rather than milliseconds, so the days a session sees do not depend on the hour
 * it opens: at 3 p.m. and at midnight the target day is the same, and an entry written in the morning
 * of that day is found at both times.
 *
 * The target day itself wins whenever it holds an entry with a photo. Only when it does not is the
 * nearest day within ±DAY_BUFFER days used instead, as an anniversary that falls between two entries
 * is better answered with the closest one than with no memory at all. Two days the same distance away
 * from the target resolve to the earlier one, so the banner shows what was written before the day
 * rather than after it.
 *
 * A day is the one the app shows for an entry, taken from [dateAnchorTimeMillis], so an 'All day'
 * entry is found on the day it reports and not on the moment it happened to be saved.
 */
object PhotoHighlightUtils {
    /** The banner stops at 11 months: the twelfth month back is the first year. */
    const val MONTHLY_PERIOD_COUNT = 11

    /** How far a period may look for the nearest photo day when the target day itself is empty. */
    const val DAY_BUFFER = 3

    /**
     * One line of the banner: the day it looks at and how it is named. [monthsAgo] and [yearsAgo] are
     * both 1-based and exactly one of them is set.
     */
    data class Period(
        val targetDate: LocalDate,
        val monthsAgo: Int = 0,
        val yearsAgo: Int = 0,
    ) {
        val isYearly: Boolean get() = yearsAgo > 0
    }

    /** A period and the entries whose photos it shows. */
    data class Highlight(
        val period: Period,
        val diaries: List<Diary>,
    )

    /**
     * Every period that can reach an entry, the 11 monthly ones first and the yearly ones after them.
     *
     * The yearly periods stop at the year that holds [oldestDate]: a target day older than that has no
     * entry to show, and counting years by the calendar (rather than by 365-day blocks) keeps the day
     * one year after an entry in that entry's year even when a leap day sits between them.
     */
    fun periods(
        today: LocalDate,
        oldestDate: LocalDate,
    ): List<Period> {
        // A period whose ±DAY_BUFFER window cannot reach the oldest entry has nothing to show.
        val windowStart = oldestDate.minusDays(DAY_BUFFER.toLong())
        val monthly =
            (1..MONTHLY_PERIOD_COUNT).map { months ->
                Period(today.minusMonths(months.toLong()), monthsAgo = months)
            }
        val yearly =
            (1..(today.year - oldestDate.year)).map { years ->
                Period(today.minusYears(years.toLong()), yearsAgo = years)
            }

        return (monthly + yearly).filter { !it.targetDate.isBefore(windowStart) }
    }

    /**
     * The day [targetDate] is answered with, or null when no photo day is within [DAY_BUFFER] days of it.
     *
     * The target day itself is returned whenever it carries a photo. Otherwise the closest day before or
     * after it wins, and of two days equally close the earlier one is chosen.
     */
    fun nearestPhotoDay(
        targetDate: LocalDate,
        photoDays: Collection<LocalDate>,
    ): LocalDate? {
        if (photoDays.isEmpty()) return null
        if (targetDate in photoDays) return targetDate

        return photoDays
            .filter { abs(daysBetween(targetDate, it)) <= DAY_BUFFER }
            .minWithOrNull(
                compareBy<LocalDate> { abs(daysBetween(targetDate, it)) }.thenBy { it },
            )
    }

    /**
     * The entries each period shows, empty periods left out. An entry without a photo is not a photo day:
     * the banner draws photos, so a day whose only entries are text does not take the line from a
     * neighbouring day that does carry one.
     */
    fun highlights(
        today: LocalDate,
        oldestDate: LocalDate,
        diaries: List<Diary>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Highlight> {
        val diariesByDay =
            diaries
                .filter { it.photoUris.isNotEmpty() }
                .mapNotNull { diary -> dateOf(diary, zone)?.let { day -> day to diary } }
                .groupBy { (day, _) -> day }
                .mapValues { (_, entries) -> entries.map { (_, diary) -> diary }.sortedBy { it.dateAnchorTimeMillis() } }

        // Two periods can only meet on one day if their target days are within twice the buffer, which a
        // month or a year apart never is; the set keeps an entry from being listed twice should that change.
        val listedDiaryIds = mutableSetOf<Long>()

        return periods(today, oldestDate).mapNotNull { period ->
            val day = nearestPhotoDay(period.targetDate, diariesByDay.keys) ?: return@mapNotNull null
            val dayDiaries = diariesByDay[day].orEmpty().filter { listedDiaryIds.add(it.diaryId) }

            if (dayDiaries.isEmpty()) null else Highlight(period, dayDiaries)
        }
    }

    /** The day [diary] belongs to, or null when its stored date cannot be read. */
    fun dateOf(
        diary: Diary,
        zone: ZoneId = ZoneId.systemDefault(),
    ): LocalDate? =
        runCatching {
            Instant
                .ofEpochMilli(diary.dateAnchorTimeMillis())
                .atZone(zone)
                .toLocalDate()
        }.getOrNull()

    private fun daysBetween(
        from: LocalDate,
        to: LocalDate,
    ): Long = ChronoUnit.DAYS.between(from, to)
}
