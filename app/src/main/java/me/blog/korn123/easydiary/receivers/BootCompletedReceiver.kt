package me.blog.korn123.easydiary.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.rescheduleEnabledAlarmsNow
import me.blog.korn123.easydiary.helper.AlarmConstants

/**
 * Registers the enabled schedules again after a reboot.
 *
 * Android drops every alarm clock alarm on reboot, so the schedules are booked again from here. The work is kept alive
 * with [goAsync] because the platform may end the process as soon as `onReceive` returns, and a rescheduling that is
 * cut off half way would leave the schedules silent until the app is opened by hand.
 *
 * The first run is held back by [AlarmConstants.BOOT_RESCHEDULE_MIN_DELAY_SECONDS] so that it cannot land inside the
 * 20 second foreground-service allowlist window the boot broadcast grants; see `setupAlarmClock`.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            -> {
                val pendingResult = goAsync()
                context.applicationScope.launch {
                    try {
                        context.rescheduleEnabledAlarmsNow(
                            reportWhenBlocked = true,
                            minTriggerSeconds = AlarmConstants.BOOT_RESCHEDULE_MIN_DELAY_SECONDS,
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
