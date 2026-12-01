package com.mindful.android.ui.controls

import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.repository.RestrictionGroupsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class RestrictionGroupsUiState(
    val isLoading: Boolean = true,
    val groups: List<RestrictionGroupEntity> = emptyList(),
)

class RestrictionGroupsViewModel(
    private val repository: RestrictionGroupsRepository,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(RestrictionGroupsUiState())
    val uiState: StateFlow<RestrictionGroupsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        execute {
            val loaded = repository.loadGroups()
            _uiState.update { it.copy(isLoading = false, groups = loaded) }
        }
    }

    fun createGroup(
        groupName: String,
        timerSec: Int,
        activePeriodStart: Int,
        activePeriodEnd: Int,
        distractingApps: List<String>,
    ) {
        execute {
            repository.createGroup(
                groupName = groupName,
                timerSec = timerSec,
                activePeriodStart = activePeriodStart,
                activePeriodEnd = activePeriodEnd,
                distractingApps = distractingApps,
            )
            _uiState.update { it.copy(groups = repository.loadGroups()) }
        }
    }

    fun updateGroup(group: RestrictionGroupEntity) {
        execute {
            repository.updateGroup(group)
            _uiState.update { it.copy(groups = repository.loadGroups()) }
        }
    }

    fun deleteGroup(groupId: Int) {
        execute {
            repository.deleteGroup(groupId)
            _uiState.update { it.copy(groups = repository.loadGroups()) }
        }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
