package com.example.makemine.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.makemine.data.FirebaseAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Simple LoginViewModel with client-side validation and a mocked backend call.
 */
class LoginViewModel : ViewModel() {
    enum class Role { CUSTOMER, PRODUCER }
    data class UiState(
        val identifier: String = "",
        val password: String = "",
        val isPasswordVisible: Boolean = false,
        val isLoading: Boolean = false,
        val identifierError: String? = null,
        val passwordError: String? = null,
        val errorMessage: String? = null,
        val loginSuccess: Boolean = false,
        val producerLoginSuccess: Boolean = false,
        val selectedRole: Role = Role.CUSTOMER,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState

    fun onIdentifierChange(value: String) {
        _uiState.value = _uiState.value.copy(identifier = value, identifierError = null, errorMessage = null)
    }

    fun onPasswordChange(value: String) {
        _uiState.value = _uiState.value.copy(password = value, passwordError = null, errorMessage = null)
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(isPasswordVisible = !_uiState.value.isPasswordVisible)
    }

    fun selectRole(role: Role) {
        _uiState.value = _uiState.value.copy(selectedRole = role, errorMessage = null)
    }

    fun submit() {
        val current = _uiState.value
        var hasError = false
        var idErr: String? = null
        var passErr: String? = null

        if (current.identifier.isBlank()) {
            idErr = "Email/Username required"
            hasError = true
        }
        if (current.password.length < 8) {
            passErr = "Password must be at least 8 characters"
            hasError = true
        }

        if (hasError) {
            _uiState.value = current.copy(identifierError = idErr, passwordError = passErr)
            return
        }

        // Perform Firebase authentication
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            
            try {
                // Ensure Firebase Auth is initialized
                android.util.Log.d("LoginViewModel", "Starting login attempt")
                
                if (current.selectedRole == Role.CUSTOMER) {
                    val result = FirebaseAuthRepository.loginUser(current.identifier, current.password)
                    if (result.isSuccess) {
                        _uiState.value = _uiState.value.copy(isLoading = false, loginSuccess = true)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = result.exceptionOrNull()?.message ?: "Invalid email or password"
                        )
                    }
                } else {
                    val result = FirebaseAuthRepository.loginProducer(current.identifier, current.password)
                    if (result.isSuccess) {
                        _uiState.value = _uiState.value.copy(isLoading = false, producerLoginSuccess = true)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = result.exceptionOrNull()?.message ?: "Invalid producer credentials"
                        )
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("LoginViewModel", "Login failed: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Login failed: ${e.message}"
                )
            }
        }
    }
}

