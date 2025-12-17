package com.example.makemine.ui.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager

import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.Icon
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.theme.LightBlueStart
import com.example.makemine.ui.theme.LightBlueEnd
import com.example.makemine.ui.theme.HeadingPurple
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow

/**
 * Login Screen Composable wired to [LoginViewModel].
 */
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onProducerLoginSuccess: (() -> Unit)? = null,
    onNavigateToSignup: () -> Unit,
    onForgotPassword: () -> Unit,
    onGuest: () -> Unit,
    vm: LoginViewModel = viewModel()
) {
    val state by vm.uiState.collectAsState()
    val focus = LocalFocusManager.current

    // Navigate when login success becomes true
    LaunchedEffect(state.loginSuccess) {
        if (state.loginSuccess) onLoginSuccess()
    }
    LaunchedEffect(state.producerLoginSuccess) {
        if (state.producerLoginSuccess) {
            onProducerLoginSuccess?.invoke()
        }
    }

    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Text(
            text = "Welcome back",
            style = MaterialTheme.typography.headlineMedium,
            color = HeadingPurple
        )

        // Role toggle: Customer / Producer
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            SegmentedButton(
                selected = state.selectedRole == LoginViewModel.Role.CUSTOMER,
                onClick = { vm.selectRole(LoginViewModel.Role.CUSTOMER) },
                label = { Text("Customer") },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
            SegmentedButton(
                selected = state.selectedRole == LoginViewModel.Role.PRODUCER,
                onClick = { vm.selectRole(LoginViewModel.Role.PRODUCER) },
                label = { Text("Producer") },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
        }

        OutlinedTextField(
            value = state.identifier,
            onValueChange = vm::onIdentifierChange,
            label = { Text(if (state.selectedRole == LoginViewModel.Role.PRODUCER) "Producer Email" else "Email or Username") },
            isError = state.identifierError != null,
            supportingText = { state.identifierError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        OutlinedTextField(
            value = state.password,
            onValueChange = vm::onPasswordChange,
            label = { Text("Password") },
            isError = state.passwordError != null,
            supportingText = { state.passwordError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            singleLine = true,
            visualTransformation = if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val icon = if (state.isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility
                val desc = if (state.isPasswordVisible) "Hide password" else "Show password"
                Icon(imageVector = icon, contentDescription = desc, modifier = Modifier.clickable { vm.togglePasswordVisibility() })
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Password),
            keyboardActions = KeyboardActions(onDone = {
                focus.clearFocus()
                vm.submit()
            })
        )

        Text(
            text = "Forgot password?",
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 8.dp)
                .clickable { onForgotPassword() }
        )

        state.errorMessage?.let { msg ->
            Text(
                text = msg,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }

        GradientButton(
            text = if (state.isLoading) "Please wait..." else if (state.selectedRole == LoginViewModel.Role.PRODUCER) "Producer Login" else "Log In",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            enabled = !state.isLoading,
            onClick = {
                focus.clearFocus()
                vm.submit()
            }
        )

        GradientButton(
            text = "Create Account",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            onClick = onNavigateToSignup
        )

        TextButton(
            onClick = onGuest,
            modifier = Modifier.padding(top = 4.dp)
        ) { Text("Play as Guest") }
    }
}
}

