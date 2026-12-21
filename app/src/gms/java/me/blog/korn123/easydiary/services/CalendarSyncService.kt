package me.blog.korn123.easydiary.services

import GoogleAuthManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.extensions.alarmRepository
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.createCalendarSyncProgressNotification
import me.blog.korn123.easydiary.extensions.isScreenOn
import me.blog.korn123.easydiary.extensions.openNotification
import me.blog.korn123.easydiary.extensions.openScheduleSignInRequiredNotification
import me.blog.korn123.easydiary.extensions.scheduleNextAlarm
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.helper.SettingConstants

/**
 * Runs a Google Calendar sync inside a foreground service.
 *
 * The schedule used to run this sync in a plain `applicationScope` coroutine started by the alarm broadcast receiver.
 * That path had no foreground state behind it, so once the device went to the background or the screen went off the OS
 * restricted the app's network access and the connection ended with `Software caused connection abort`. Declared with
 * `foregroundServiceType="dataSync"` like [FullBackupService], this service keeps the process foreground while the
 * calendar list and its events are fetched.
 *
 * `onStartCommand` calls `startForeground` straight away with the schedule's own progress notification (the same
 * notification id and channel the result uses), so the platform never waits on the work before seeing the foreground
 * state. When the run ends - added diaries, nothing new, or an error - the foreground notification is removed first and
 * the result is posted with [openNotification], which keeps `stopForeground(STOP_FOREGROUND_REMOVE)` from taking the
 * result notification down with the foreground one. [openNotification] also books the next run and wakes the screen as
 * before.
 */
class CalendarSyncService : Service() {
    private val authManager by lazy { GoogleAuthManager(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val alarmId = intent?.getIntExtra(SettingConstants.ALARM_ID, -1) ?: -1
        val alarmLabel = intent?.getStringExtra(EXTRA_ALARM_LABEL)

        // Built from the extras alone so startForeground runs without waiting on any database lookup.
        val progressAlarm =
            AlarmDomain(
                alarmId = alarmId,
                workMode = AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC,
                label = alarmLabel,
            )
        startForeground(alarmId, createCalendarSyncProgressNotification(progressAlarm))

        applicationScope.launch {
            var resultPosted = false
            try {
                resultPosted = syncCalendar(alarmId, alarmLabel)
            } finally {
                // A cancelled or unexpectedly failed run still leaves the foreground state and stops the service.
                if (!resultPosted) stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    /**
     * Fetches every calendar of the connected account into diaries and posts the run's result notification.
     *
     * Returns whether the result was posted. A signed-out run that reaches the service anyway books the next run and
     * posts the sign-in-required notification, the same way `AlarmWorkExecutor` does before starting the service.
     */
    private suspend fun syncCalendar(
        alarmId: Int,
        alarmLabel: String?,
    ): Boolean {
        // The Quick Settings card runs with a transient alarm that has no database row; the extras carry its id/label.
        val alarm =
            alarmRepository.getAlarmById(alarmId)
                ?: AlarmDomain(
                    alarmId = alarmId,
                    workMode = AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC,
                    label = alarmLabel,
                )

        val credential = authManager.getCalendarCredential()
        if (credential == null || !authManager.isLoggedInLocal()) {
            scheduleNextAlarm(alarm, isScreenOn())
            stopForeground(STOP_FOREGROUND_REMOVE)
            openScheduleSignInRequiredNotification(
                notificationId = alarm.alarmId,
                scheduleLabel = alarm.label,
                titleResId = R.string.schedule_calendar_sync_sign_in_required_title,
                messageResId = R.string.schedule_calendar_sync_sign_in_required_message,
            )
            return true
        }

        val calendarService = authManager.getCalendarService(this, credential)
        val message =
            try {
                val totalInserted =
                    withContext(Dispatchers.IO) {
                        var inserted = 0
                        val calendars =
                            calendarService
                                .calendarList()
                                .list()
                                .execute()
                                .items
                                .orEmpty()
                        for (calendar in calendars) {
                            inserted +=
                                authManager.fetchCalendarEvents(
                                    calendarService,
                                    calendar.id,
                                )
                        }
                        inserted
                    }
                if (totalInserted > 0) {
                    getString(R.string.schedule_calendar_sync_complete_count, totalInserted)
                } else {
                    getString(R.string.schedule_calendar_sync_complete_none)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                getString(
                    R.string.schedule_calendar_sync_failed,
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName,
                )
            }

        // The foreground notification goes first so removing it cannot cancel the result posted under the same id.
        stopForeground(STOP_FOREGROUND_REMOVE)
        openNotification(alarm, message)
        return true
    }

    companion object {
        /** Label of the schedule that started the service; the transient Quick Settings run is not in the database. */
        const val EXTRA_ALARM_LABEL = "calendar_sync_alarm_label"
    }
}
