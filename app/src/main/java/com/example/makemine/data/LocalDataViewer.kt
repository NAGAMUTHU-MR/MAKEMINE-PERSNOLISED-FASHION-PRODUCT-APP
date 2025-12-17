package com.example.makemine.data

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalDataViewer() {
    val scope = rememberCoroutineScope()
    
    // Local in-memory data (no Firebase required)
    val localProducts = remember {
        mutableStateListOf(
            LocalProduct("1", 1, "Sample T-Shirt", "Comfortable cotton t-shirt", 599, 50, "tshirt.jpg", "Cotton", "Solid", "Regular", "Short", "Round", "Regular"),
            LocalProduct("2", 1, "Denim Jeans", "Classic blue denim jeans", 1299, 30, "jeans.jpg", "Denim", "Solid", "Slim", "Full", "Regular", "Long", "Durable denim")
        )
    }
    
    val localCartItems = remember {
        mutableStateListOf(
            LocalCartItem("1", 1, "Sample T-Shirt", 599, "tshirt.jpg", "Producer A", 2, "user123"),
            LocalCartItem("2", 2, "Denim Jeans", 1299, "jeans.jpg", "Producer B", 1, "user123")
        )
    }
    
    var selectedTab by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "📊 Local Data Viewer (No Firebase)",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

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
                    text = "💡 Local Storage Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("• Data stored in app memory only")
                Text("• No Firebase billing required")
                Text("• Data resets when app closes")
                Text("• Perfect for testing and viewing")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Products (${localProducts.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Cart Items (${localCartItems.size})") }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (selectedTab) {
            0 -> LocalProductsView(products = localProducts)
            1 -> LocalCartView(cartItems = localCartItems)
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        // Simulate adding a product
                        val newProduct = LocalProduct(
                            id = (localProducts.size + 1).toString(),
                            producerId = 1,
                            name = "New Product ${localProducts.size + 1}",
                            description = "Sample description",
                            priceInr = 999,
                            stock = 25,
                            imageUrl = "product.jpg"
                        )
                        localProducts.add(newProduct)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Add Sample Product")
            }
            
            Button(
                onClick = {
                    localCartItems.clear()
                    localProducts.clear()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear All")
            }
        }
    }
}

data class LocalProduct(
    val id: String,
    val producerId: Int,
    val name: String,
    val description: String,
    val priceInr: Int,
    val stock: Int,
    val imageUrl: String,
    val material: String? = null,
    val pattern: String? = null,
    val fitType: String? = null,
    val sleeveType: String? = null,
    val collarStyle: String? = null,
    val length: String? = null,
    val about: String? = null
)

data class LocalCartItem(
    val id: String,
    val productId: Int,
    val name: String,
    val priceInr: Int,
    val imageUrl: String,
    val sellerName: String? = null,
    var quantity: Int = 1,
    val userId: String = "default_user"
)

@Composable
fun LocalProductsView(products: List<LocalProduct>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                        text = "🔑 Local ID: ${product.id}",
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
                }
            }
        }
    }
}

@Composable
fun LocalCartView(cartItems: List<LocalCartItem>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
        
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Cart Total",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "₹${cartItems.sumOf { it.priceInr * it.quantity }}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
