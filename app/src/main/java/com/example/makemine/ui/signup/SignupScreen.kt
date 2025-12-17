package com.example.makemine.ui.signup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.theme.LightBlueStart
import com.example.makemine.ui.theme.LightBlueEnd
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun SignupScreen(
    onSignupSuccess: () -> Unit,
    onProducerSignupSuccess: () -> Unit = onSignupSuccess,
    onNavigateBackToLogin: () -> Unit,
    vm: SignupViewModel = viewModel()
) {
    val state by vm.ui.collectAsState()
    val focus = LocalFocusManager.current

    LaunchedEffect(state.signupSuccess) {
        if (state.signupSuccess) onSignupSuccess()
    }
    LaunchedEffect(state.producerSignupSuccess) {
        if (state.producerSignupSuccess) onProducerSignupSuccess()
    }

    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Text(text = "Create Account", style = MaterialTheme.typography.headlineMedium)

        // Role toggle
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            SegmentedButton(
                selected = state.selectedRole == SignupViewModel.Role.CUSTOMER,
                onClick = { vm.selectRole(SignupViewModel.Role.CUSTOMER) },
                label = { Text("Customer") },
                shape = RoundedCornerShape(8.dp)
            )
            SegmentedButton(
                selected = state.selectedRole == SignupViewModel.Role.PRODUCER,
                onClick = { vm.selectRole(SignupViewModel.Role.PRODUCER) },
                label = { Text("Producer") },
                shape = RoundedCornerShape(8.dp)
            )
        }

        OutlinedTextField(
            value = state.username,
            onValueChange = vm::onUsername,
            label = { Text(if (state.selectedRole == SignupViewModel.Role.PRODUCER) "Producer Name" else "Username") },
            isError = state.usernameError != null,
            supportingText = { state.usernameError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        OutlinedTextField(
            value = state.email,
            onValueChange = vm::onEmail,
            label = { Text("Email") },
            isError = state.emailError != null,
            supportingText = { state.emailError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next, keyboardType = KeyboardType.Email)
        )

        OutlinedTextField(
            value = state.password,
            onValueChange = vm::onPassword,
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
                Icon(imageVector = icon, contentDescription = desc, modifier = Modifier.clickable { vm.togglePassword() })
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next, keyboardType = KeyboardType.Password)
        )

        OutlinedTextField(
            value = state.confirmPassword,
            onValueChange = vm::onConfirmPassword,
            label = { Text("Confirm Password") },
            isError = state.confirmPasswordError != null,
            supportingText = { state.confirmPasswordError?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            singleLine = true,
            visualTransformation = if (state.isConfirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                val icon = if (state.isConfirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility
                val desc = if (state.isConfirmPasswordVisible) "Hide password" else "Show password"
                Icon(imageVector = icon, contentDescription = desc, modifier = Modifier.clickable { vm.toggleConfirmPassword() })
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Password),
            keyboardActions = KeyboardActions(onDone = {
                focus.clearFocus()
                vm.submit()
            })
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
            text = if (state.isLoading) "Please wait..." else "Sign Up",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            onClick = {
                focus.clearFocus()
                vm.submit()
            }
        )

        TextButton(onClick = onNavigateBackToLogin, modifier = Modifier.padding(top = 8.dp)) {
            Text("Already have an account? Log in")
        }
    }
    }
}

