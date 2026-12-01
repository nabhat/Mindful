package com.mindful.android.ui.auth

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AuthAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    UNAVAILABLE,
}

data class AuthGateState(
    val isProtected: Boolean = false,
    val isUnlocked: Boolean = true,
    val errorMessage: String? = null,
)

/**
 * Pure state machine coordinating Protected Access lock/unlock and device auth gating when
 * enabling or disabling Protected Access.
 */
class ProtectedAccessController(
    initialProtectedAccess: Boolean = false,
    private val availabilityProvider: () -> AuthAvailability,
    private val promptAction: () -> Unit,
) {
    private val _state = MutableStateFlow(
        AuthGateState(
            isProtected = initialProtectedAccess,
            isUnlocked = !initialProtectedAccess,
        ),
    )
    val state: StateFlow<AuthGateState> = _state.asStateFlow()

    private var pendingAuthorizedAction: (() -> Unit)? = null

    fun requestUnlock() {
        if (availabilityProvider() != AuthAvailability.AVAILABLE) {
            _state.update {
                it.copy(errorMessage = "Set up a device screen lock or biometric first.")
            }
            return
        }
        _state.update { it.copy(errorMessage = null) }
        promptAction()
    }

    fun requestToggleProtectedAccess(
        currentlyProtected: Boolean,
        onAuthorized: () -> Unit,
    ) {
        if (!currentlyProtected && availabilityProvider() != AuthAvailability.AVAILABLE) {
            pendingAuthorizedAction = null
            _state.update {
                it.copy(errorMessage = "Set up a device screen lock or biometric first.")
            }
            return
        }
        pendingAuthorizedAction = onAuthorized
        _state.update { it.copy(errorMessage = null) }
        promptAction()
    }

    fun onAuthSucceeded() {
        val action = pendingAuthorizedAction
        pendingAuthorizedAction = null
        _state.update {
            it.copy(
                isUnlocked = true,
                errorMessage = null,
            )
        }
        action?.invoke()
    }

    fun onAuthError(message: String) {
        pendingAuthorizedAction = null
        _state.update { it.copy(errorMessage = message) }
    }

    fun onProtectedAccessChanged(isProtected: Boolean) {
        _state.update { current ->
            if (!isProtected) {
                current.copy(
                    isProtected = false,
                    isUnlocked = true,
                    errorMessage = null,
                )
            } else {
                current.copy(isProtected = true)
            }
        }
    }
}
