package com.nctb.learn.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nctb.learn.core.i18n.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Interface language and theme.
 *
 * darkMode is null until the student chooses one, which means "follow the
 * system", the same default as the reference demo.
 */
@HiltViewModel
class PrefsViewModel @Inject constructor(
    private val store: SettingsStore
) : ViewModel() {

    val language: StateFlow<String> = store.language.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        "en"
    )

    val darkMode: StateFlow<Boolean?> = store.darkMode.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null
    )

    fun setLanguage(tag: String) {
        viewModelScope.launch { store.setLanguage(tag) }
    }

    fun toggleLanguage() {
        setLanguage(if (language.value == "bn") "en" else "bn")
    }

    fun setDarkMode(dark: Boolean) {
        viewModelScope.launch { store.setDarkMode(dark) }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        setDarkMode(!currentlyDark)
    }
}
