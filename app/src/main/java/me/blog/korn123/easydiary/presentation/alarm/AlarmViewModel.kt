package me.blog.korn123.easydiary.presentation.alarm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import me.blog.korn123.easydiary.domain.model.Alarm
import me.blog.korn123.easydiary.domain.repository.AlarmRepository
import me.blog.korn123.easydiary.helper.AlarmConstants
import javax.inject.Inject

@HiltViewModel
class AlarmViewModel
    @Inject
    constructor(
        application: Application,
        private val alarmRepository: AlarmRepository,
    ) : AndroidViewModel(application) {
        val alarmList: StateFlow<List<Alarm>> =
            alarmRepository.getAllAlarmsFlow()
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = emptyList(),
                )
        /**
         * An alarm that is not stored yet, carrying the id a new one takes.
         *
         * The id is the smallest one the stored alarms leave free (or one past the highest one when none is
         * free), so it is read here in the caller's coroutine instead of blocking one: reading on the main thread
         * would freeze the screen that opened the schedule until the database answered.
         */
        suspend fun makeTemporaryAlarm(workMode: Int = AlarmConstants.WORK_MODE_DIARY_WRITING): Alarm {
            val alarms = alarmRepository.getAllAlarms().sortedBy { it.alarmId }
            val maxId = alarms.maxOfOrNull { it.alarmId } ?: 0
            val count = alarms.size
            val sequence =
                if (maxId == count) {
                    maxId + 1
                } else {
                    var targetId = maxId + 1
                    for ((index, item) in alarms.withIndex()) {
                        val validSequence = index + 1
                        if (item.alarmId != validSequence) {
                            targetId = validSequence
                            break
                        }
                    }
                    targetId
                }
            return Alarm(alarmId = sequence, workMode = workMode)
        }

        suspend fun findAllAlarms(): List<Alarm> =
            alarmRepository
                .getAllAlarms()

        suspend fun findAlarmById(id: Int) =
            alarmRepository.getAlarmById(
                id,
            )

        suspend fun deleteAlarmById(id: Int) = alarmRepository.deleteAlarmById(id)
    }
