package com.example.makemine.ui.producer

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.makemine.data.FirebaseAuthRepository
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.theme.LightBlueStart
import com.example.makemine.ui.theme.LightBlueEnd

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProducerDashboardScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onCustomizedOrders: () -> Unit = {},
    onMyProducts: () -> Unit = {},
    onProductOrders: () -> Unit = {},
    onProfile: () -> Unit = {}
) {
    val producer = FirebaseAuthRepository.currentProducer

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Producer Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (producer == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Please log in as Producer to access this page.")
            }
            return@Scaffold
        }

        ScreenGradientBackground(
            colors = listOf(LightBlueStart, LightBlueEnd)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome, ${producer.name}!",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 32.dp)
                    )

                    GradientButton(
                        text = "Customized Orders",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        onClick = onCustomizedOrders
                    )

                    GradientButton(
                        text = "My Products",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        onClick = onMyProducts
                    )

                    GradientButton(
                        text = "Product Orders",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        onClick = onProductOrders
                    )

                    GradientButton(
                        text = "Profile Settings",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        onClick = onProfile
                    )

                    Spacer(Modifier.height(24.dp))

                    GradientButton(
                        text = "Logout",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            FirebaseAuthRepository.logout()
                            onLogout()
                        }
                    )
                }
            }
        }
    }
}
