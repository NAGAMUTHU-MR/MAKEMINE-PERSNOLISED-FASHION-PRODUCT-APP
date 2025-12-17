package com.example.makemine.ui.producer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.makemine.data.FakeAuthRepository
import com.example.makemine.data.FirebaseAuthRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProducerProfileScreen(
    onBack: () -> Unit,
    authRepository: FakeAuthRepository = FakeAuthRepository
) {
    val currentProducer = FirebaseAuthRepository.currentProducer
    var isLoading by remember { mutableStateOf(false) }
    var showSuccessMessage by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    
    // Editable fields
    var producerName by remember { mutableStateOf(currentProducer?.name ?: "") }
    var producerPhone by remember { mutableStateOf(currentProducer?.phone ?: "") }
    var producerCompany by remember { mutableStateOf(currentProducer?.companyName ?: "") }
    var upiId by remember { mutableStateOf(currentProducer?.upiId ?: "") }
    
    // Update fields when producer data changes
    LaunchedEffect(currentProducer) {
        currentProducer?.let {
            producerName = it.name
            producerPhone = it.phone ?: ""
            producerCompany = it.companyName ?: ""
            upiId = it.upiId ?: ""
        }
    }
    
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Producer Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isEditMode) {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    isLoading = true
                                    val result = FirebaseAuthRepository.updateProducer(
                                        name = producerName.trim().takeIf { it.isNotEmpty() },
                                        phone = producerPhone.trim().takeIf { it.isNotEmpty() },
                                        companyName = producerCompany.trim().takeIf { it.isNotEmpty() },
                                        upiId = upiId.trim().takeIf { it.isNotEmpty() }
                                    )
                                    
                                    if (result.isSuccess) {
                                        showSuccessMessage = true
                                        isEditMode = false
                                    } else {
                                        // Handle error - could show error message
                                        android.util.Log.e("ProducerProfile", "Update failed: ${result.exceptionOrNull()?.message}")
                                    }
                                    isLoading = false
                                }
                            },
                            enabled = !isLoading
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Producer Info Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Producer Information",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        
                        Button(
                            onClick = { isEditMode = !isEditMode },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEditMode) MaterialTheme.colorScheme.secondary 
                                else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(if (isEditMode) "Cancel" else "Edit")
                        }
                    }
                    
                    HorizontalDivider()
                    
                    // Name Field
                    if (isEditMode) {
                        OutlinedTextField(
                            value = producerName,
                            onValueChange = { producerName = it },
                            label = { Text("Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        OutlinedTextField(
                            value = producerPhone,
                            onValueChange = { producerPhone = it },
                            label = { Text("Phone") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        OutlinedTextField(
                            value = producerCompany,
                            onValueChange = { producerCompany = it },
                            label = { Text("Company Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    } else {
                        Text("Name: ${producerName.ifEmpty { "Not set" }}")
                        Text("Email: ${currentProducer?.email ?: "N/A"}")
                        Text("Phone: ${producerPhone.ifEmpty { "Not set" }}")
                        Text("Company: ${producerCompany.ifEmpty { "Not set" }}")
                    }
                }
            }
            
            // UPI ID Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "UPI Payment Information",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    
                    Text(
                        text = "Set your UPI ID to receive payments from customers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID") },
                        placeholder = { Text("example@upi") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        singleLine = true,
                        enabled = isEditMode
                    )
                    
                    Text(
                        text = "Customers will see this UPI ID when they need to make payment for accepted orders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            // Success Message
            if (showSuccessMessage) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profile updated successfully!",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // Hide success message after 3 seconds
    LaunchedEffect(showSuccessMessage) {
        if (showSuccessMessage) {
            kotlinx.coroutines.delay(3000)
            showSuccessMessage = false
        }
    }
}
