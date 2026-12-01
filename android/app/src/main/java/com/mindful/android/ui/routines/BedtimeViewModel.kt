package com.mindful.android.ui.routines

import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.repository.BedtimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class BedtimeUiState(
    val isLoading: Boolean = true,
    val schedule: BedtimeScheduleEntity = BedtimeScheduleEntity(),
    val validationHint: String? = null,
)

class BedtimeViewModel(
    private val repository: BedtimeRepository,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(BedtimeUiState())
    val uiState: StateFlow<BedtimeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        execute {
            val schedule = repository.loadSchedule()
            _uiState.update {
                it.copy(isLoading = false, schedule = schedule, validationHint = null)
            }
        }
    }

    fun setStartTime(minutesFromMidnight: Int) {
        execute {
            val updated = repository.setStartMinutes(minutesFromMidnight)
            _uiState.update { it.copy(schedule = updated, validationHint = null) }
        }
    }

    fun setEndTime(minutesFromMidnight: Int) {
        execute {
            val updated = repository.setEndMinutes(minutesFromMidnight)
            _uiState.update { it.copy(schedule = updated, validationHint = null) }
        }
    }

    fun toggleDay(dayIndex: Int) {
        execute {
            val updated = repository.toggleDay(dayIndex)
            _uiState.update { it.copy(schedule = updated) }
        }
    }

    fun setShouldStartDnd(shouldStartDnd: Boolean) {
        execute {
            val updated = repository.setShouldStartDnd(shouldStartDnd)
            _uiState.update { it.copy(schedule = updated) }
        }
    }

    fun toggleDistractingApp(appPackage: String) {
        execute {
            val updated = repository.toggleDistractingApp(appPackage)
            _uiState.update { it.copy(schedule = updated, validationHint = null) }
        }
    }

    fun setScheduleEnabled(enabled: Boolean) {
        execute {
            val updated = repository.setScheduleEnabled(enabled)
            val hint = if (enabled && !updated.isScheduleOn) {
                "Select at least 1 distracting app and set duration ≥ 30m."
            } else {
                null
            }
            _uiState.update { it.copy(schedule = updated, validationHint = hint) }
        }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
