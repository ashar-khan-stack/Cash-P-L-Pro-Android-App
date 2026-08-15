package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.entities.UserEntity
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val currentUser: UserEntity? = null,
    val isAuthenticated: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isBiometricPromptRequired: Boolean = false,
    val hasRegisteredUser: Boolean = false
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var sessionMonitorJob: Job? = null

    init {
        checkRegistrationStatus()
        checkAutoLogin()
    }

    fun checkRegistrationStatus() {
        viewModelScope.launch {
            val registered = authRepository.hasRegisteredUser()
            _uiState.value = _uiState.value.copy(hasRegisteredUser = registered)
        }
    }

    private fun startSessionMonitor() {
        sessionMonitorJob?.cancel()
        sessionMonitorJob = viewModelScope.launch {
            if (authRepository.isSessionValid()) {
                val expireTime = authRepository.getExpirationTimestamp()
                val now = System.currentTimeMillis()
                val timeUntilExpiry = expireTime - now
                if (timeUntilExpiry > 0) {
                    delay(timeUntilExpiry)
                    // Session expired while app is open
                    authRepository.clearSession()
                    _uiState.value = _uiState.value.copy(
                        isAuthenticated = false,
                        currentUser = null,
                        errorMessage = "Your session has expired. Please log in again."
                    )
                }
            }
        }
    }

    fun checkAutoLogin(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            if (authRepository.hasExpiredSession()) {
                authRepository.clearSession()
                _uiState.value = _uiState.value.copy(
                    isAuthenticated = false,
                    errorMessage = "Your session has expired. Please log in again."
                )
            } else if (authRepository.isSessionValid()) {
                if (authRepository.isBiometricsEnabled()) {
                    _uiState.value = _uiState.value.copy(
                        isBiometricPromptRequired = true,
                        isLoading = false
                    )
                } else {
                    performAutoLogin(onSuccess)
                }
            } else {
                authRepository.clearSession()
            }
        }
    }

    private suspend fun performAutoLogin(onSuccess: () -> Unit = {}) {
        val result = authRepository.restoreSession()
        result.fold(
            onSuccess = { user ->
                _uiState.value = _uiState.value.copy(
                    currentUser = user,
                    isAuthenticated = true,
                    isLoading = false,
                    isBiometricPromptRequired = false,
                    successMessage = "Welcome back, ${user.fullName}!"
                )
                startSessionMonitor()
                onSuccess()
            },
            onFailure = {
                authRepository.clearSession()
                _uiState.value = _uiState.value.copy(
                    isBiometricPromptRequired = false
                )
            }
        )
    }

    fun onBiometricSuccess(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            performAutoLogin(onSuccess)
        }
    }

    fun cancelBiometricPrompt() {
        _uiState.value = _uiState.value.copy(
            isBiometricPromptRequired = false,
            isLoading = false
        )
    }

    fun login(email: String, passwordRaw: String, rememberMe: Boolean = false, biometricsEnabled: Boolean = false, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.loginUser(email, passwordRaw)
            result.fold(
                onSuccess = { user ->
                    authRepository.saveSession(email, passwordRaw, rememberMe, biometricsEnabled)
                    _uiState.value = _uiState.value.copy(
                        currentUser = user,
                        isAuthenticated = true,
                        isLoading = false,
                        successMessage = "Welcome back, ${user.fullName}!"
                    )
                    startSessionMonitor()
                    onSuccess()
                },
                onFailure = { ex ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = ex.message ?: "Login failed"
                    )
                }
            )
        }
    }

    fun isBiometricsEnabled(): Boolean {
        return authRepository.isBiometricsEnabled()
    }

    fun setBiometricsEnabled(enabled: Boolean) {
        authRepository.setBiometricsEnabled(enabled)
    }

    fun register(email: String, passwordRaw: String, fullName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.registerUser(email, passwordRaw, fullName)
            result.fold(
                onSuccess = { user ->
                    _uiState.value = _uiState.value.copy(
                        currentUser = user,
                        isAuthenticated = false,
                        isLoading = false,
                        hasRegisteredUser = true,
                        successMessage = "Account created successfully! Please login."
                    )
                    onSuccess()
                },
                onFailure = { ex ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = ex.message ?: "Registration failed"
                    )
                }
            )
        }
    }

    fun logout() {
        sessionMonitorJob?.cancel()
        authRepository.clearSession()
        _uiState.value = AuthUiState(hasRegisteredUser = true)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }
}

class AuthViewModelFactory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
