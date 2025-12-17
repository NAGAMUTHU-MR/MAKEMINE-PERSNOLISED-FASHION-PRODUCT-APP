package com.example.makemine.ui.product

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementFlowScreen(
    onBack: () -> Unit,
    onPlaceOrder: () -> Unit
) {
    var mode by remember { mutableStateOf("Manual") }
    var height by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var hips by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Measurements") }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.Top
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text("Mode:", modifier = Modifier.padding(bottom = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { mode = "Manual" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == "Manual") MaterialTheme.colorScheme.primary 
                                          else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text("Manual")
                    }
                    Button(
                        onClick = { mode = "AI" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == "AI") MaterialTheme.colorScheme.primary 
                                          else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text("AI Measurement")
                    }
                }
            }

            if (mode == "Manual") {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = height, onValueChange = { height = it.filter { c -> c.isDigit() } }, label = { Text("Height (cm)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = chest, onValueChange = { chest = it.filter { c -> c.isDigit() } }, label = { Text("Chest (cm)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = waist, onValueChange = { waist = it.filter { c -> c.isDigit() } }, label = { Text("Waist (cm)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = hips, onValueChange = { hips = it.filter { c -> c.isDigit() } }, label = { Text("Hips (cm)") }, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Special requests") }, modifier = Modifier.fillMaxWidth())
            } else {
                Spacer(Modifier.height(12.dp))
                Text("AI measurement coming soon. For now, please use Manual.")
            }

            Spacer(Modifier.height(16.dp))
            Button(onClick = onPlaceOrder, modifier = Modifier.fillMaxWidth()) { Text("Place Order") }
        }
    }
}
