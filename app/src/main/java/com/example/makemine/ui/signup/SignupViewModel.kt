package com.example.makemine.ui.signup

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.makemine.data.FirebaseAuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SignupViewModel : ViewModel() {
    enum class Role { CUSTOMER, PRODUCER }
    data class UiState(
        val username: String = "",
        val email: String = "",
        val password: String = "",
        val confirmPassword: String = "",
        val isPasswordVisible: Boolean = false,
        val isConfirmPasswordVisible: Boolean = false,
        val isLoading: Boolean = false,
        val usernameError: String? = null,
        val emailError: String? = null,
        val passwordError: String? = null,
        val confirmPasswordError: String? = null,
        val errorMessage: String? = null,
        val signupSuccess: Boolean = false,
        val producerSignupSuccess: Boolean = false,
        val selectedRole: Role = Role.CUSTOMER,
    )

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui

    fun onUsername(v: String) { _ui.value = _ui.value.copy(username = v, usernameError = null, errorMessage = null) }
    fun onEmail(v: String) { _ui.value = _ui.value.copy(email = v, emailError = null, errorMessage = null) }
    fun onPassword(v: String) { _ui.value = _ui.value.copy(password = v, passwordError = null, errorMessage = null) }
    fun onConfirmPassword(v: String) { _ui.value = _ui.value.copy(confirmPassword = v, confirmPasswordError = null, errorMessage = null) }

    fun togglePassword() { _ui.value = _ui.value.copy(isPasswordVisible = !_ui.value.isPasswordVisible) }
    fun toggleConfirmPassword() { _ui.value = _ui.value.copy(isConfirmPasswordVisible = !_ui.value.isConfirmPasswordVisible) }
    fun selectRole(role: Role) { _ui.value = _ui.value.copy(selectedRole = role, errorMessage = null) }

    fun submit() {
        val s = _ui.value
        var uErr: String? = null
        var eErr: String? = null
        var pErr: String? = null
        var cErr: String? = null
        var hasErr = false

        if (s.selectedRole == Role.CUSTOMER) {
            if (s.username.length !in 3..30 || !s.username.matches(Regex("^[A-Za-z0-9_]+"))) {
                uErr = "Username: 3–30 letters, numbers or _"
                hasErr = true
            }
        } else {
            if (s.username.isBlank()) {
                uErr = "Producer name required"
                hasErr = true
            }
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(s.email).matches()) {
            eErr = "Invalid email"
            hasErr = true
        }
        if (s.password.length < 8 || !s.password.any { it.isUpperCase() } || !s.password.any { it.isDigit() }) {
            pErr = "Password must be 8+ with uppercase & number"
            hasErr = true
        }
        if (s.confirmPassword != s.password) {
            cErr = "Passwords do not match"
            hasErr = true
        }

        if (hasErr) {
            _ui.value = s.copy(usernameError = uErr, emailError = eErr, passwordError = pErr, confirmPasswordError = cErr)
            return
        }

        viewModelScope.launch {
            _ui.value = _ui.value.copy(isLoading = true, errorMessage = null)
            
            try {
                if (s.selectedRole == Role.CUSTOMER) {
                    val result = FirebaseAuthRepository.registerUser(
                        username = s.username,
                        email = s.email,
                        password = s.password
                    )
                    if (result.isSuccess) {
                        _ui.value = _ui.value.copy(isLoading = false, signupSuccess = true)
                    } else {
                        _ui.value = _ui.value.copy(
                            isLoading = false,
                            errorMessage = result.exceptionOrNull()?.message ?: "Signup failed"
                        )
                    }
                } else {
                    val result = FirebaseAuthRepository.registerProducer(
                        name = s.username,
                        email = s.email,
                        password = s.password
                    )
                    if (result.isSuccess) {
                        _ui.value = _ui.value.copy(isLoading = false, producerSignupSuccess = true)
                    } else {
                        _ui.value = _ui.value.copy(
                            isLoading = false,
                            errorMessage = result.exceptionOrNull()?.message ?: "Producer signup failed"
                        )
                    }
                }
            } catch (e: Exception) {
                _ui.value = _ui.value.copy(
                    isLoading = false,
                    errorMessage = "Signup failed: ${e.message}"
                )
            }
        }
    }
}

