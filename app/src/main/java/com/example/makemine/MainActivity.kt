package com.example.makemine

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.makemine.ui.login.LoginScreen
import com.example.makemine.ui.signup.SignupScreen
import com.example.makemine.ui.home.HomeScreen
import com.example.makemine.ui.play.PlayScreen
import com.example.makemine.ui.play.QuizScreen
import com.example.makemine.ui.play.MemoryMatchScreen
import com.example.makemine.ui.play.SpinWheelScreen
import com.example.makemine.ui.play.RewardsScreen
import com.example.makemine.ui.customize.CustomizationScreen
import com.example.makemine.ui.checkout.DeliveryDetailsScreen
import com.example.makemine.data.models.PaymentMethod
import com.example.makemine.data.models.Address
import com.google.firebase.Timestamp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.makemine.viewmodel.OrderViewModel
import com.example.makemine.ui.recommendations.RecommendationsScreen
import com.example.makemine.data.CartRepository
import com.example.makemine.ui.profile.ProfileScreen
import com.example.makemine.ui.data.DataViewScreen
import com.example.makemine.ui.producer.ProducerDashboardScreen
import com.example.makemine.ui.producer.MyProductsScreen
import com.example.makemine.ui.producer.ProducerProfileScreen
import android.widget.Toast
import com.example.makemine.navigation.PdfNavigation
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MakemineTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf("login") }
    var pdfName by remember { mutableStateOf("") }
    var editingCartItem by remember { mutableStateOf<CartRepository.CartItem?>(null) }
    var paymentCartItem by remember { mutableStateOf<CartRepository.CartItem?>(null) }
    val context = LocalContext.current
    val orderViewModel: OrderViewModel = viewModel()
    val coroutineScope = rememberCoroutineScope()
    
    when (currentScreen) {
        "login" -> LoginScreen(
            onLoginSuccess = { currentScreen = "home" },
            onProducerLoginSuccess = { currentScreen = "producer_dashboard" },
            onNavigateToSignup = { currentScreen = "signup" },
            onForgotPassword = { /* Handle forgot password */ },
            onGuest = { currentScreen = "home" }
        )
        "signup" -> SignupScreen(
            onSignupSuccess = { currentScreen = "home" },
            onNavigateBackToLogin = { currentScreen = "login" }
        )
        "home" -> HomeScreen(
            onPlay = { currentScreen = "play" },
            onCustomize = { currentScreen = "customize" },
            onRecommendations = { currentScreen = "recommendations" },
            onWallet = { currentScreen = "rewards" },
            onProfile = { currentScreen = "profile" },
            onViewData = { currentScreen = "data" },
            onLogout = { 
                // Properly logout from Firebase and clear cart
                coroutineScope.launch {
                    try {
                        FirebaseAuth.getInstance().signOut()
                        CartRepository.clear()
                        currentScreen = "login"
                    } catch (e: Exception) {
                        // Even if Firebase logout fails, still navigate to login
                        currentScreen = "login"
                    }
                }
            },
            onCart = { currentScreen = "cart" },
            onMyOrders = { currentScreen = "my_orders" }
        )
        "play" -> PlayScreen(
            onQuiz = { currentScreen = "quiz" },
            onGame1 = { currentScreen = "memory" },
            onWheel = { currentScreen = "wheel" },
            onBack = { currentScreen = "home" }
        )
        "quiz" -> QuizScreen(
            onBack = { currentScreen = "play" }
        )
        "memory" -> MemoryMatchScreen(
            onBack = { currentScreen = "play" }
        )
        "wheel" -> SpinWheelScreen(
            onBack = { currentScreen = "play" }
        )
        "rewards" -> RewardsScreen(
            onBack = { currentScreen = "home" },
            onPlay = { currentScreen = "play" }
        )
        "customize" -> CustomizationScreen(
            onBack = { 
                currentScreen = "home"
                editingCartItem = null // Clear editing state when going back
            },
            editingCartItem = editingCartItem,
            onNavigateToPayment = { cartItem ->
                paymentCartItem = cartItem
                currentScreen = "delivery_details"
            }
        )
        "recommendations" -> RecommendationsScreen(
            onBack = { currentScreen = "home" },
            onProductClick = { /* Handle product click */ }
        )
        "delivery_details" -> paymentCartItem?.let { cartItem ->
            DeliveryDetailsScreen(
                totalPrice = (cartItem.priceInr * cartItem.quantity).toDouble(),
                onNavigateBack = { 
                    currentScreen = "customize"
                    paymentCartItem = null
                },
                onPlaceOrder = { address: com.example.makemine.data.models.Address, deliveryDate: com.google.firebase.Timestamp ->
                    // Get user info for order
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    val customerName = firebaseUser?.displayName ?: "User"
                    val customerPhone = firebaseUser?.phoneNumber ?: ""
                    
                    orderViewModel.createOrderFromCartItem(
                        cartItem = cartItem,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        customerAddress = address,
                        deliveryDate = deliveryDate,
                        notes = cartItem.notes ?: ""
                    )
                    
                    // Clear cart and payment cart item, then navigate to home
                    coroutineScope.launch {
                        try {
                            CartRepository.clear()
                        } catch (e: Exception) {
                            // Handle error silently
                        }
                    }
                    paymentCartItem = null
                    currentScreen = "home"
                    
                    Toast.makeText(context, "Order placed successfully!", Toast.LENGTH_SHORT).show()
                }
            )
        }
        "profile" -> ProfileScreen(
            onLogout = { 
                // Properly logout from Firebase and clear cart
                coroutineScope.launch {
                    try {
                        FirebaseAuth.getInstance().signOut()
                        CartRepository.clear()
                        currentScreen = "login"
                    } catch (e: Exception) {
                        // Even if Firebase logout fails, still navigate to login
                        currentScreen = "login"
                    }
                }
            }
        )
        "data" -> DataViewScreen()
        "producer_dashboard" -> ProducerDashboardScreen(
            onBack = { currentScreen = "login" },
            onLogout = { 
                // Properly logout from Firebase and clear cart
                coroutineScope.launch {
                    try {
                        FirebaseAuth.getInstance().signOut()
                        CartRepository.clear()
                        currentScreen = "login"
                    } catch (e: Exception) {
                        // Even if Firebase logout fails, still navigate to login
                        currentScreen = "login"
                    }
                }
            },
            onCustomizedOrders = { currentScreen = "customized_orders" },
            onMyProducts = { currentScreen = "my_products" },
            onProductOrders = { /* Navigate to product orders */ },
            onProfile = { currentScreen = "producer_profile" }
        )
        "my_products" -> MyProductsScreen(
            onBack = { currentScreen = "producer_dashboard" },
            onNavigateToRecommendations = { currentScreen = "recommendations" }
        )
        "producer_profile" -> ProducerProfileScreen(
            onBack = { currentScreen = "producer_dashboard" }
        )
        "cart" -> {
            // Show cart with back button and place order functionality
            HomeScreen(
                onPlay = { currentScreen = "play" },
                onCustomize = { currentScreen = "customize" },
                onRecommendations = { currentScreen = "recommendations" },
                onWallet = { currentScreen = "rewards" },
                onProfile = { currentScreen = "profile" },
                onViewData = { currentScreen = "data" },
                onLogout = { currentScreen = "login" },
                onCart = { currentScreen = "cart" },
                onMyOrders = { currentScreen = "my_orders" },
                showCartView = true,
                onCartBack = { currentScreen = "home" },
                onPlaceOrder = { 
                    // Get first cart item for payment
                    coroutineScope.launch {
                        try {
                            CartRepository.items.collect { cartItems ->
                                if (cartItems.isNotEmpty()) {
                                    paymentCartItem = cartItems.first()
                                    currentScreen = "delivery_details"
                                } else {
                                    Toast.makeText(context, "Cart is empty", Toast.LENGTH_SHORT).show()
                                }
                                return@collect
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, "Error loading cart", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }
        "my_orders" -> {
            android.util.Log.d("MainActivity", "Navigating to My Orders screen")
            com.example.makemine.ui.customer.MyOrdersScreen(
                onNavigateBack = { 
                    android.util.Log.d("MainActivity", "Navigating back from My Orders")
                    currentScreen = "home" 
                }
            )
        }
        "customized_orders" -> com.example.makemine.ui.producer.CustomizedOrdersScreen(
            orderViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
            onNavigateBack = { currentScreen = "producer_dashboard" }
        )
        "pdf" -> {
            val navController = rememberNavController()
            PdfNavigation(navController = navController)
        }
        else -> LoginScreen(
            onLoginSuccess = { currentScreen = "home" },
            onProducerLoginSuccess = { currentScreen = "producer_dashboard" },
            onNavigateToSignup = { currentScreen = "signup" },
            onForgotPassword = { /* Handle forgot password */ },
            onGuest = { currentScreen = "home" }
        )
    }
}

@Composable
fun MakemineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}