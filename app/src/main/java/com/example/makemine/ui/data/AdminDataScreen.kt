package com.example.makemine.ui.data

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.makemine.data.CartRepository
import com.example.makemine.data.NewProduct
import com.example.makemine.data.ProductRepository
import com.example.makemine.data.FakeAuthRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDataScreen() {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    
    // Fix: Add initial value and specify type for state delegates
    val products by ProductRepository.products.collectAsState(initial = emptyList<NewProduct>())
    val cartItems by CartRepository.items.collectAsState(initial = emptyList<CartRepository.CartItem>())
    val currentUser = FakeAuthRepository.getCurrentUser()
    val currentProducer = FakeAuthRepository.getCurrentProducer()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "📊 Admin Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Current User Info
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Current Session",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                currentUser?.let {
                    Text("Customer: ${it.username} (${it.email})") // Fix: Use username instead of name
                    Text("User ID: ${it.id}")
                }
                currentProducer?.let {
                    Text("Producer: ${it.name} (${it.email})")
                    Text("Producer ID: ${it.id}")
                }
                if (currentUser == null && currentProducer == null) {
                    Text("No active session")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Products (${products.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Cart Items (${cartItems.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Analytics") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> ProductsAdminView(products = products)
            1 -> CartAdminView(cartItems = cartItems)
            2 -> AnalyticsView(products = products, cartItems = cartItems)
        }
    }
}

@Composable
fun ProductsAdminView(products: List<NewProduct>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "📦 Product Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Total Products: ${products.size}")
                    Text("Total Stock: ${products.sumOf { it.stock }}")
                    Text("Total Value: ₹${products.sumOf { it.priceInr * it.stock }}")
                }
            }
        }
        
        items(products) { product ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "🔑 Firebase ID: ${product.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "👤 Producer ID: ${product.producerId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "💰 ₹${product.priceInr}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "📦 Stock: ${product.stock}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    product.material?.let {
                        Text("🧵 Material: $it", style = MaterialTheme.typography.bodySmall)
                    }
                    product.pattern?.let {
                        Text("🎨 Pattern: $it", style = MaterialTheme.typography.bodySmall)
                    }
                    product.fitType?.let {
                        Text("👔 Fit: $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun CartAdminView(cartItems: List<CartRepository.CartItem>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🛒 Cart Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Total Items: ${cartItems.size}")
                    Text("Total Quantity: ${cartItems.sumOf { it.quantity }}")
                    Text("Cart Value: ₹${CartRepository.totalInr()}")
                }
            }
        }
        
        items(cartItems) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "🔑 Cart ID: ${item.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "👤 User ID: ${item.userId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "📦 Product ID: ${item.productId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    item.sellerName?.let {
                        Text("🏪 Seller: $it", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "💰 ₹${item.priceInr}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "📊 Qty: ${item.quantity}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        text = "💳 Item Total: ₹${item.priceInr * item.quantity}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AnalyticsView(
    products: List<NewProduct>,
    cartItems: List<CartRepository.CartItem>
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "📈 Business Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text("📦 Products: ${products.size}", style = MaterialTheme.typography.bodyMedium)
                    Text("💰 Total Inventory Value: ₹${products.sumOf { it.priceInr * it.stock }}", style = MaterialTheme.typography.bodyMedium)
                    Text("🛒 Active Carts: ${cartItems.size}", style = MaterialTheme.typography.bodyMedium)
                    Text("💳 Cart Revenue Potential: ₹${CartRepository.totalInr()}", style = MaterialTheme.typography.bodyMedium)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val avgProductPrice = if (products.isNotEmpty()) products.averageOf { it.priceInr } else 0.0
                    Text("📊 Average Product Price: ₹${avgProductPrice.toInt()}", style = MaterialTheme.typography.bodyMedium)
                    
                    val topProducts = products.groupBy { it.producerId }
                    Text("🏆 Producers: ${topProducts.size}", style = MaterialTheme.typography.bodyMedium)
                    
                    val mostExpensive = products.maxByOrNull { it.priceInr }
                    mostExpensive?.let {
                        Text("💎 Most Expensive: ${it.name} (₹${it.priceInr})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🔍 Data Insights",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text("• All data stored in Firebase Firestore", style = MaterialTheme.typography.bodySmall)
                    Text("• Products collection: ${products.size} documents", style = MaterialTheme.typography.bodySmall)
                    Text("• Cart items collection: ${cartItems.size} documents", style = MaterialTheme.typography.bodySmall)
                    Text("• Real-time synchronization enabled", style = MaterialTheme.typography.bodySmall)
                    Text("• Data persists across app sessions", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// Extension function for average
private fun List<NewProduct>.averageOf(selector: (NewProduct) -> Int): Double {
    return if (isNotEmpty()) map(selector).average() else 0.0
}
