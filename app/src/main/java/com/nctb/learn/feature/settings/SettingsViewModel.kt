package com.nctb.learn.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nctb.learn.core.data.NotificationPrefs
import com.nctb.learn.core.data.Repo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val prefs: NotificationPrefs = NotificationPrefs(),
    val loading: Boolean = true,
    val saving: String? = null,
    val error: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: Repo
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val result = runCatching { repo.prefs() }
            _state.value = SettingsUiState(
                prefs = result.getOrDefault(NotificationPrefs()),
                loading = false,
                error = if (result.isFailure) "Could not load your settings." else null
            )
        }
    }

    /**
     * Saves one switch. The server whitelists the key, so an unknown name
     * cannot be written.
     */
    fun setPref(key: String, value: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(saving = key, error = null)
            val result = runCatching { repo.setPref(key, value) }
            _state.value = _state.value.copy(
                prefs = result.getOrDefault(_state.value.prefs),
                saving = null,
                error = if (result.isFailure) "Could not save. Check your connection." else null
            )
        }
    }
}
