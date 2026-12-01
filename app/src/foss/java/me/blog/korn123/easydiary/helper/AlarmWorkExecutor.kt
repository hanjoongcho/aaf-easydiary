package me.blog.korn123.easydiary.helper

import android.content.Context
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.disableUnsupportedSchedule

/**
 * The executor of this build, which has no Google integration: the schedule types of [BaseAlarmWorkExecutor] are all
 * it can carry out.
 *
 * The calendar sync and the Google Drive backup schedules can still reach it, because a database export or the
 * platform backup of the Google Play build can be restored into this one. Left to fall through, their runs would fire,
 * do nothing and never book the next one. They are turned off with a message that names the type instead, so the row
 * does not sit in the list looking scheduled.
 */
class AlarmWorkExecutor(
    context: Context,
) : BaseAlarmWorkExecutor(context) {
    override fun executeWork(alarm: AlarmDomain) {
        when (alarm.workMode) {
            AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> {
                context.applicationScope.launch {
                    context.disableUnsupportedSchedule(
                        alarm = alarm,
                        titleResId = R.string.schedule_gms_backup_unsupported_title,
                        messageResId = R.string.schedule_gms_backup_unsupported_message,
                    )
                }
            }

            AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> {
                context.applicationScope.launch {
                    context.disableUnsupportedSchedule(
                        alarm = alarm,
                        titleResId = R.string.schedule_calendar_sync_unsupported_title,
                        messageResId = R.string.schedule_calendar_sync_unsupported_message,
                    )
                }
            }

            else -> {
                super.executeWork(alarm)
            }
        }
    }
}
