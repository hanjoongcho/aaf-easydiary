package me.blog.korn123.easydiary.helper

import android.content.Context
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.disableUnsupportedCalendarSchedule

/**
 * The executor of this build, which has no Google integration: the schedule types of [BaseAlarmWorkExecutor] are all
 * it can carry out.
 *
 * A calendar sync schedule can still reach it, because a database export or the platform backup of the Google Play
 * build can be restored into this one. Left to fall through, its runs would fire, do nothing and never book the next
 * one. It is turned off with a message instead, so the row does not sit in the list looking scheduled.
 */
class AlarmWorkExecutor(
    context: Context,
) : BaseAlarmWorkExecutor(context) {
    override fun executeWork(alarm: AlarmDomain) {
        if (alarm.workMode != AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC) {
            super.executeWork(alarm)
            return
        }
        context.applicationScope.launch { context.disableUnsupportedCalendarSchedule(alarm) }
    }
}
