package com.example.makemine.ui.home

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import kotlin.math.abs
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.ImageLoader
import coil.request.ImageRequest
import com.example.makemine.data.CartRepository
import com.example.makemine.data.FakeAuthRepository
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.theme.LightBlueStart
import com.example.makemine.ui.theme.LightBlueEnd
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPlay: () -> Unit,
    onCustomize: () -> Unit,
    onRecommendations: () -> Unit,
    onWallet: () -> Unit,
    onProfile: () -> Unit,
    onViewData: () -> Unit,
    onLogout: () -> Unit,
    onCart: () -> Unit = {},
    onMyOrders: () -> Unit = {},
    showCartView: Boolean = false,
    onCartBack: () -> Unit = {},
    onPlaceOrder: () -> Unit = {}
) {
    val user = FakeAuthRepository.getCurrentUser()

    // Show cart view if showCartView is true
    if (showCartView) {
        SimpleCartView(
            onBack = onCartBack,
            onPlaceOrder = onPlaceOrder
        )
    } else {
        // Show normal home view
        ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Home", style = MaterialTheme.typography.headlineLarge)
                HorizontalDivider()

                if (user != null) {
                    Text(text = "Welcome, ${user.username}")
                    Text(text = "Email: ${user.email}")
                    Text(text = "Coins: ${user.coins}")
                    Text(text = "XP: ${user.xp}")
                    Text(text = "Level: ${user.level}")
                } else {
                    Text(text = "No user session found", color = MaterialTheme.colorScheme.error)
                }

                HorizontalDivider(modifier = Modifier.padding(top = 8.dp))

                // Primary actions
                GradientButton(text = "Play", onClick = onPlay, modifier = Modifier.fillMaxWidth())
                GradientButton(text = "Customization", onClick = onCustomize, modifier = Modifier.fillMaxWidth())
                GradientButton(text = "Recommendations", onClick = onRecommendations, modifier = Modifier.fillMaxWidth())
                GradientButton(text = "Wallet & Rewards", onClick = onWallet, modifier = Modifier.fillMaxWidth())
                GradientButton(text = "Profile & Settings", onClick = onProfile, modifier = Modifier.fillMaxWidth())
                
                // Cart button
                Button(
                    onClick = onCart,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cart")
                }
                
                // My Orders button
                Button(
                    onClick = onMyOrders,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("My Orders")
                }
                
                // Admin section
                HorizontalDivider()
                GradientButton(text = "📊 View All Data (Admin)", onClick = onViewData, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        FakeAuthRepository.logout()
                        onLogout()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Out") }
            }
        }
    }
}

@Composable
private fun SimpleCartView(onBack: () -> Unit, onPlaceOrder: () -> Unit) {
    val cartItems by CartRepository.items.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val orderViewModel: com.example.makemine.viewmodel.OrderViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    // Show order creation result
    val orderCreationResult by orderViewModel.orderCreationResult.collectAsState()
    val isLoading by orderViewModel.isLoading.collectAsState()

    LaunchedEffect(orderCreationResult) {
        orderCreationResult?.let { result ->
            if (result.isSuccess) {
                Toast.makeText(context, "Order placed successfully!", Toast.LENGTH_SHORT).show()
                // Clear cart after successful order
                scope.launch {
                    CartRepository.clear()
                }
                onPlaceOrder()
                orderViewModel.clearOrderCreationResult()
            } else if (result.isFailure) {
                Toast.makeText(context, "Failed to place order: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                orderViewModel.clearOrderCreationResult()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "My Cart",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(48.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (cartItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = "Empty cart",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Your cart is empty", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = cartItems,
                key = { index: Int, item: CartRepository.CartItem ->
                    // Realtime DB can occasionally yield duplicate ids in a single snapshot.
                    // Include index to guarantee uniqueness and keep key stable for this list.
                    "${item.id.ifBlank { "noid" }}_$index"
                }
            ) { _: Int, item: CartRepository.CartItem ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Show preview image for custom items, regular image for others
                        if (item.customizations.isNotEmpty()) {
                            // Debug: Log the preview image URL
                            android.util.Log.d("CartImage", "Custom item: ${item.name}")
                            android.util.Log.d("CartImage", "Preview image URL: ${item.previewImageUrl}")
                            android.util.Log.d("CartImage", "Customizations: ${item.customizations}")
                            
                            // Show custom preview image (could be Firebase URL or base64)
                            val imageUrl = when {
                                item.previewImageUrl != null && item.previewImageUrl!!.startsWith("data:image/") -> {
                                    android.util.Log.d("CartImage", "Using base64 image")
                                    item.previewImageUrl!!
                                }
                                item.previewImageUrl != null && item.previewImageUrl!!.startsWith("http") -> {
                                    android.util.Log.d("CartImage", "Using Firebase Storage URL")
                                    item.previewImageUrl!!
                                }
                                else -> {
                                    // Fallback to placeholder if URL is invalid
                                    android.util.Log.d("CartImage", "Invalid or null URL format, using placeholder")
                                    "https://via.placeholder.com/72"
                                }
                            }
                            
                            // Use AsyncImage with simplified base64 handling
                            val context = LocalContext.current
                            
                            // Handle base64 images properly by decoding first
                            if (imageUrl.startsWith("data:image/")) {
                                val bitmap = runCatching {
                                    val base64Data = imageUrl.substringAfter("base64,")
                                    val imageBytes = Base64.decode(base64Data, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                }.getOrNull()
                                
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Custom item preview",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(MaterialTheme.shapes.medium),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    // Fallback to placeholder if bitmap decode fails
                                    Image(
                                        painter = painterResource(android.R.drawable.ic_menu_gallery),
                                        contentDescription = "Custom item preview",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(MaterialTheme.shapes.medium),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            } else {
                                // Use AsyncImage for regular URLs
                                AsyncImage(
                                    model = imageUrl,
                                    contentDescription = "Custom item preview",
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(MaterialTheme.shapes.medium),
                                    contentScale = ContentScale.Crop,
                                    error = painterResource(android.R.drawable.ic_menu_gallery),
                                    onError = { error ->
                                        android.util.Log.e("CartImage", "Failed to load image: ${error.result}")
                                    }
                                )
                            }
                        } else {
                            // Show regular product image or placeholder
                            AsyncImage(
                                model = item.imageUrl.takeIf { it.isNotBlank() } 
                                    ?: "https://via.placeholder.com/72",
                                contentDescription = item.name,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(MaterialTheme.shapes.medium),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "₹${item.priceInr}  x  ${item.quantity}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        
                        IconButton(
                            onClick = {
                                scope.launch { CartRepository.updateQuantityById(item.id, (item.quantity - 1).coerceAtLeast(1)) }
                            },
                            enabled = item.quantity > 1
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease")
                        }

                        IconButton(
                            onClick = {
                                android.util.Log.d("CartDelete", "Delete button clicked for item: ${item.id}")
                                android.util.Log.d("CartDelete", "Item details: ${item.name}, quantity: ${item.quantity}")
                                scope.launch { 
                                    try {
                                        android.util.Log.d("CartDelete", "Calling removeItemById for: ${item.id}")
                                        CartRepository.removeItemById(item.id)
                                        android.util.Log.d("CartDelete", "Delete operation completed successfully")
                                    } catch (e: Exception) {
                                        android.util.Log.e("CartDelete", "Delete operation failed: ${e.message}", e)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Total: ₹${CartRepository.totalInr()}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = {
                if (cartItems.isNotEmpty()) {
                    // For now, place order for first item (simplified)
                    // In a real app, you'd want to handle multiple items or show a checkout flow
                    val firstItem = cartItems.first()
                    val address = com.example.makemine.data.models.Address(
                        street = "123 Main St",
                        city = "Bangalore",
                        state = "Karnataka",
                        postalCode = "560001",
                        country = "India"
                    )
                    
                    orderViewModel.createOrderFromCartItem(
                        cartItem = firstItem,
                        customerName = "Customer Name", // In real app, get from user profile
                        customerPhone = "+919876543210", // In real app, get from user profile
                        customerAddress = address,
                        notes = "Order from cart"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = cartItems.isNotEmpty() && !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Placing Order...")
            } else {
                Text("Place Order")
            }
        }
    }
}

