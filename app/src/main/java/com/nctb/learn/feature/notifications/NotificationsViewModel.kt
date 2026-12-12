package com.nctb.learn.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nctb.learn.core.data.NotificationItem
import com.nctb.learn.core.data.Repo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val items: List<NotificationItem> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null
) {
    val unread: Int get() = items.count { it.isUnread }
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repo: Repo
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val result = runCatching { repo.notifications() }
            _state.value = NotificationsUiState(
                items = result.getOrDefault(emptyList()),
                loading = false,
                error = if (result.isFailure) "Could not load notifications." else null
            )
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            runCatching { repo.markNotificationsRead(null) }
            refresh()
        }
    }

    fun markRead(id: Long) {
        viewModelScope.launch {
            runCatching { repo.markNotificationsRead(listOf(id)) }
            refresh()
        }
    }
}
