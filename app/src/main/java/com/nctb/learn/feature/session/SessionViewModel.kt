package com.nctb.learn.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.data.Repo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Everything the shell needs to know about "who is using the app":
 * signed out, pending, approved, rejected, and whether this account is an admin.
 *
 * The status itself always comes from the server (profiles.status); the client
 * only decides what to draw.
 */
data class SessionUiState(
    val loading: Boolean = true,
    val status: String = "signed_out",
    val profile: Profile? = null,
    val isAdmin: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repo: Repo
) : ViewModel() {

    private val _state = MutableStateFlow(SessionUiState(loading = true))
    val state: StateFlow<SessionUiState> = _state.asStateFlow()

    init {
        // A cold start (e.g. after swiping the app off the recent list) restores
        // the saved session asynchronously, so wait for it before deciding that
        // the user is signed out.
        viewModelScope.launch {
            runCatching { repo.awaitAuthReady() }
            if (repo.isSignedIn()) refresh() else _state.value = SessionUiState(loading = false)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            // A dropped request must not throw a signed-in user back to the
            // login screen, so the profile is retried before we conclude
            // anything about the session.
            var profile = fetchProfile()

            // The admin console depends on this call, so a single transient
            // failure must not silently demote an admin to a student.
            var role = runCatching { repo.myRole() }.getOrDefault("student")
            var tries = 0
            while (role != "admin" && tries < 2) {
                delay(500)
                role = runCatching { repo.myRole() }.getOrDefault("student")
                tries++
            }

            // The saved session is still there but the profile could not be
            // loaded (offline / server error). Showing the login form here is
            // what makes a working login look like a sign-out, so say what
            // really happened and offer a retry instead.
            if (profile == null && repo.isSignedIn()) {
                _state.value = SessionUiState(loading = false, status = "unreachable")
                return@launch
            }

            _state.value = SessionUiState(
                loading = false,
                status = profile?.status ?: "signed_out",
                profile = profile,
                isAdmin = profile?.status == "approved" && role == "admin"
            )
        }
    }

    /** Tries the profile a few times; gives up early if the session is gone. */
    private suspend fun fetchProfile(attempts: Int = 3): Profile? {
        repeat(attempts) { attempt ->
            val profile = runCatching { repo.myProfile() }.getOrNull()
            if (profile != null) return profile
            if (!repo.isSignedIn()) return null
            if (attempt < attempts - 1) delay(700L * (attempt + 1))
        }
        return null
    }

    /**
     * Re-reads only the admin role, without flipping the shell back to the
     * loading spinner. Called when the app resumes, so a promotion done in the
     * database shows up without force-stopping the app.
     */
    fun refreshRole() {
        if (_state.value.status != "approved") return
        viewModelScope.launch {
            var role = runCatching { repo.myRole() }.getOrDefault("student")
            var tries = 0
            while (role != "admin" && tries < 2) {
                delay(500)
                role = runCatching { repo.myRole() }.getOrDefault("student")
                tries++
            }
            _state.value = _state.value.copy(isAdmin = role == "admin")
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { repo.signOut() }
            _state.value = SessionUiState(loading = false, status = "signed_out")
        }
    }
}
