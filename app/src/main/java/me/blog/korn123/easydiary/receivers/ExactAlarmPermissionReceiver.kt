package me.blog.korn123.easydiary.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.rescheduleEnabledAlarmsNow

/** The broadcast Android sends when the exact alarm permission of the app changes state. */
private const val ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

/**
 * Gives the schedules back their next run as soon as the user allows exact alarms again.
 *
 * Android deletes every alarm registered with `setAlarmClock` when the `SCHEDULE_EXACT_ALARM` permission is taken away,
 * and sends this broadcast when it is given back. Without it the schedules stay on the rows while nothing wakes the app
 * up until it is started by hand, which is a window of days for a daily backup. The state is read again here rather than
 * taken from the action, so an implementation that reports the revocation the same way is covered too: the schedules
 * are re-registered once the permission is there, and the message that explains the gap is posted once it is not.
 *
 * The work is kept alive with [goAsync] because the platform may end the process as soon as `onReceive` returns, and a
 * rescheduling that is cut off half way would leave the schedules exactly as broken as before the broadcast.
 */
class ExactAlarmPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) return
        val pendingResult = goAsync()
        context.applicationScope.launch {
            try {
                context.rescheduleEnabledAlarmsNow(reportWhenBlocked = true)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
