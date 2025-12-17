package com.example.makemine.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.net.Uri
import android.content.Intent
import android.util.Log
import android.widget.Toast
import com.example.makemine.data.models.Order
import com.example.makemine.data.models.OrderStatus
import com.example.makemine.data.models.PaymentStatus
import com.example.makemine.ui.components.ProductImage
import com.example.makemine.viewmodel.OrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOrdersScreen(
    onNavigateBack: () -> Unit,
    orderViewModel: OrderViewModel = viewModel()
) {
    android.util.Log.d("MyOrdersScreen", "My Orders Screen opened")
    val orders by orderViewModel.customerOrders.collectAsState()
    val isLoading by orderViewModel.isLoading.collectAsState()

    LaunchedEffect(Unit) {
        android.util.Log.d("MyOrdersScreen", "Loading customer orders...")
        orderViewModel.loadCustomerOrders()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Orders") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (orders.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = "No orders",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No orders yet",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Your orders will appear here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(orders) { order ->
                        OrderCard(order = order, orderViewModel = orderViewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun OrderCard(order: Order, orderViewModel: OrderViewModel) {
    val orderUpdates by orderViewModel.orderUpdates.collectAsState()
    val currentOrder = orderUpdates?.takeIf { it.id == order.id } ?: order
    
    // Start real-time updates for this order
    LaunchedEffect(order.id) {
        orderViewModel.startOrderUpdates(order.id)
    }
    
    // Cleanup when leaving
    DisposableEffect(Unit) {
        onDispose {
            orderViewModel.stopOrderUpdates()
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Product image and details
                Row(modifier = Modifier.weight(1f)) {
                    currentOrder.productSnapshot?.let { product ->
                        ProductImage(
                            imageUrl = product.imageUrl,
                            imageBase64 = product.imageBase64,
                            contentDescription = product.name,
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Quantity: ${currentOrder.quantity}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            currentOrder.customizationSnapshot?.let { customization ->
                                Text(
                                    text = "Customized: ${customization.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Status badges with real-time updates
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    OrderStatusBadge(status = currentOrder.status)
                    Spacer(modifier = Modifier.height(4.dp))
                    PaymentStatusBadge(status = currentOrder.paymentStatus)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Order details with real-time updates
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total: ₹${"%.2f".format(currentOrder.totalPrice)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = formatDate(currentOrder.orderDate.toDate()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Customer notes
            if (currentOrder.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Notes: ${currentOrder.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Shipping address
            currentOrder.customerAddress?.let { address ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Delivery: ${address.street}, ${address.city}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Payment button - show only when order is accepted but not paid
            if (currentOrder.status == OrderStatus.ACCEPTED && currentOrder.paymentStatus == PaymentStatus.PENDING) {
                var showPaymentDialog by remember { mutableStateOf(false) }
                var showQRCodeDialog by remember { mutableStateOf(false) }
                var qrCodeContent by remember { mutableStateOf("") }
                val context = LocalContext.current
                
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { 
                        showPaymentDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pay Now")
                }
                
                // Payment Options Dialog
                if (showPaymentDialog) {
                    AlertDialog(
                        onDismissRequest = { showPaymentDialog = false },
                        title = { Text("Select Payment Method") },
                        text = {
                            Column {
                                Text("Choose how you'd like to pay:")
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // GPay Option
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            // Open GPay with UPI payment
                                            try {
                                                val upiId = "nagamuthu373@oksbi"
                                                val amount = currentOrder.totalPrice.toString()
                                                val transactionNote = "Payment for ${currentOrder.productSnapshot?.name}"
                                                
                                                // Generate UPI QR code string
                                                val upiString = "upi://pay?pa=$upiId&pn=Makmine&am=$amount&cu=INR&tn=$transactionNote"
                                                
                                                // Show QR code dialog instead of opening UPI app
                                                showQRCodeDialog = true
                                                qrCodeContent = upiString
                                                
                                                // Don't mark payment as processing yet - wait for user to click "Paid" button
                                                
                                                showPaymentDialog = false
                                            } catch (e: Exception) {
                                                Log.e("Payment", "Error opening GPay: ${e.message}")
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Payment,
                                            contentDescription = "GPay",
                                            tint = Color(0xFF4285F4)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Google Pay",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Pay with UPI apps",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                // Cash on Delivery Option
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            orderViewModel.processPaymentAfterAcceptance(
                                                orderId = currentOrder.id,
                                                paymentMethod = com.example.makemine.data.models.PaymentMethod.CASH_ON_DELIVERY
                                            )
                                            showPaymentDialog = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.LocalAtm,
                                            contentDescription = "Cash on Delivery",
                                            tint = Color(0xFF4CAF50)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Cash on Delivery",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Pay when you receive the order",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showPaymentDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
                
                // QR Code Dialog
                if (showQRCodeDialog) {
                    AlertDialog(
                        onDismissRequest = { showQRCodeDialog = false },
                        title = { Text("Scan QR Code to Pay") },
                        text = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Scan this QR code with any UPI app:")
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // QR Code Scanner Interface
                                Card(
                                    modifier = Modifier
                                        .size(250.dp)
                                        .padding(8.dp),
                                    border = BorderStroke(3.dp, MaterialTheme.colorScheme.primary),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Default.QrCodeScanner,
                                                contentDescription = "QR Scanner",
                                                modifier = Modifier.size(80.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "Scanning QR Code",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Place QR code in frame",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Text(
                                    text = "Amount: ₹${"%.2f".format(currentOrder.totalPrice)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                
                                Text(
                                    text = "UPI ID: nagamuthu373@oksbi",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                Text(
                                    text = "Open any UPI app (GPay, PhonePe, Paytm) and scan this QR code",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    // Mark payment as processing when user clicks "Paid"
                                    orderViewModel.processPaymentAfterAcceptance(
                                        orderId = currentOrder.id,
                                        paymentMethod = com.example.makemine.data.models.PaymentMethod.GOOGLE_PAY
                                    )
                                    showQRCodeDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Paid")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showQRCodeDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val (color, text) = when (status) {
        OrderStatus.REQUESTED -> Color(0xFFFF9800) to "Requested"
        OrderStatus.ACCEPTED -> Color(0xFF4CAF50) to "Accepted"
        OrderStatus.REJECTED -> Color(0xFFF44336) to "Rejected"
        OrderStatus.PROCESSING -> Color(0xFF2196F3) to "Processing"
        OrderStatus.SHIPPED -> Color(0xFF9C27B0) to "Shipped"
        OrderStatus.DELIVERED -> Color(0xFF4CAF50) to "Delivered"
        OrderStatus.CANCELLED -> Color(0xFFF44336) to "Cancelled"
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun PaymentStatusBadge(status: PaymentStatus) {
    val (color, text) = when (status) {
        PaymentStatus.PENDING -> Color(0xFFFF9800) to "Not Paid"
        PaymentStatus.PROCESSING -> Color(0xFF2196F3) to "Processing"
        PaymentStatus.COMPLETED -> Color(0xFF4CAF50) to "Paid"
        PaymentStatus.FAILED -> Color(0xFFF44336) to "Payment Failed"
        PaymentStatus.REFUNDED -> Color(0xFF9C27B0) to "Refunded"
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun formatDate(date: java.util.Date): String {
    val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
    return formatter.format(date)
}
