package me.blog.korn123.easydiary.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.alarmRepository
import me.blog.korn123.easydiary.extensions.applicationScope
import me.blog.korn123.easydiary.extensions.executeScheduledTask
import me.blog.korn123.easydiary.extensions.toast
import me.blog.korn123.easydiary.helper.DOZE_SCHEDULE
import me.blog.korn123.easydiary.helper.SettingConstants

/**
 * Launches the schedule that fired, keeping the broadcast alive with [goAsync] until [executeScheduledTask] has started
 * the work.
 *
 * The task used to run in an `applicationScope` coroutine that `onReceive` started and returned from at once. The
 * broadcast's pending result is finished as soon as `onReceive` returns, so the process lost its broadcast priority
 * while the run was still starting; a foreground service started from that run (the calendar sync) could be late to
 * get its foreground state. [goAsync] holds the process until the task has handed its work off.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pendingResult = goAsync()
        context.applicationScope.launch {
            try {
                when (intent.getBooleanExtra(DOZE_SCHEDULE, false)) {
                    true -> {
                        context.run {
                            alarmRepository.getAllAlarms().filter { it.retryCount > 0 }.forEach { alarm ->
                                executeScheduledTask(alarm)
                                alarm.retryCount = 0
                                alarmRepository.updateAlarm(alarm)
                            }
                            toast(getString(R.string.schedule_pending_guide_message))
                        }
                    }

                    false -> {
                        val alarmId = intent.getIntExtra(SettingConstants.ALARM_ID, -1)
                        context.alarmRepository.getAlarmById(alarmId)?.let {
                            context.executeScheduledTask(it)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
