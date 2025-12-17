package com.example.makemine.ui.checkout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.makemine.data.models.Address
import com.example.makemine.data.models.PaymentMethod
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDetailsScreen(
    totalPrice: Double,
    onNavigateBack: () -> Unit,
    onPlaceOrder: (Address, Timestamp) -> Unit
) {
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }
    var deliveryDate by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Generate delivery date options (next 7 days)
    val deliveryOptions = remember {
        val calendar = Calendar.getInstance()
        (0..6).map { daysToAdd ->
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            val date = calendar.time
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date) to Timestamp(date)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Delivery Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order Summary
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Order Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total Amount: ₹${"%.2f".format(totalPrice)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            
            // Delivery Address
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Delivery Address",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedTextField(
                        value = street,
                        onValueChange = { street = it },
                        label = { Text("Street Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text("State") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    
                    OutlinedTextField(
                        value = postalCode,
                        onValueChange = { postalCode = it },
                        label = { Text("Postal Code") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            // Delivery Date Selection
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Preferred Delivery Date",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = deliveryDate,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Select Delivery Date") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            deliveryOptions.forEach { (displayDate, timestamp) ->
                                DropdownMenuItem(
                                    text = { Text(displayDate) },
                                    onClick = {
                                        deliveryDate = displayDate
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Place Order Button
            Button(
                onClick = {
                    if (street.isNotEmpty() && city.isNotEmpty() && state.isNotEmpty() && 
                        postalCode.isNotEmpty() && deliveryDate.isNotEmpty()) {
                        
                        val address = Address(
                            street = street,
                            city = city,
                            state = state,
                            postalCode = postalCode,
                            country = "India"
                        )
                        
                        val selectedTimestamp = deliveryOptions.find { it.first == deliveryDate }?.second
                        selectedTimestamp?.let {
                            onPlaceOrder(address, it)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = street.isNotEmpty() && city.isNotEmpty() && state.isNotEmpty() && 
                         postalCode.isNotEmpty() && deliveryDate.isNotEmpty()
            ) {
                Text(
                    text = "Place Order • ₹${"%.2f".format(totalPrice)}",
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}
