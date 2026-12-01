package com.mindful.android.ui.routines

import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.repository.NotificationsRepository
import com.mindful.android.enums.RecapType
import com.mindful.android.models.NotificationSchedule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.Executors

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val settings: NotificationSettingsEntity = NotificationSettingsEntity(),
    val notifications: List<NotificationEntity> = emptyList(),
    val searchQuery: String = "",
)

class NotificationsViewModel(
    private val repository: NotificationsRepository,
    private val runImmediately: Boolean = false,
) {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh(nowMs: Long = System.currentTimeMillis()) {
        execute {
            val settings = repository.loadSettings()
            val query = _uiState.value.searchQuery.trim()
            val list = loadList(query, nowMs)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    settings = settings,
                    notifications = list,
                )
            }
        }
    }

    fun updateSearchQuery(query: String, nowMs: Long = System.currentTimeMillis()) {
        _uiState.update { it.copy(searchQuery = query) }
        execute {
            val list = loadList(query.trim(), nowMs)
            _uiState.update { it.copy(notifications = list) }
        }
    }

    fun setRecapType(recapType: RecapType) {
        execute {
            val updated = repository.setRecapType(recapType)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun toggleStoreNonBatched() {
        execute {
            val updated = repository.toggleStoreNonBatched()
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun setHistoryWeeks(weeks: Int) {
        execute {
            val updated = repository.setHistoryWeeks(weeks)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun toggleBatchedApp(appPackage: String) {
        execute {
            val updated = repository.toggleBatchedApp(appPackage)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun addSchedule(label: String, todMinutes: Int, isActive: Boolean) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        execute {
            val updated = repository.addSchedule(
                NotificationSchedule(label = trimmed, todMinutes = todMinutes, isActive = isActive)
            )
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun toggleSchedule(index: Int) {
        val current = _uiState.value.settings.schedules.getOrNull(index) ?: return
        execute {
            val updated = repository.updateSchedule(index, current.copy(isActive = !current.isActive))
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun removeSchedule(index: Int) {
        execute {
            val updated = repository.removeSchedule(index)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun markAllRead() {
        val ids = _uiState.value.notifications.filter { !it.isRead }.map { it.id }
        if (ids.isEmpty()) return
        execute {
            repository.markAsRead(ids)
            _uiState.update { state ->
                state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
            }
        }
    }

    fun deleteNotification(id: Int) {
        execute {
            if (repository.deleteNotification(id) > 0) {
                _uiState.update { state ->
                    state.copy(notifications = state.notifications.filterNot { it.id == id })
                }
            }
        }
    }

    fun dispose() {
        ioExecutor.shutdown()
    }

    private fun loadList(query: String, nowMs: Long): List<NotificationEntity> {
        return if (query.isEmpty()) {
            val dayAgo = nowMs - 24L * 60L * 60L * 1000L
            repository.fetchNotifications(dayAgo, nowMs)
        } else {
            repository.searchNotifications(query)
        }
    }

    private fun execute(block: () -> Unit) {
        if (runImmediately) block() else ioExecutor.execute(block)
    }
}
