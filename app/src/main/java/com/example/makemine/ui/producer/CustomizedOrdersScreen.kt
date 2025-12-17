package com.example.makemine.ui.producer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.makemine.data.models.Order
import com.example.makemine.data.models.OrderStatus
import com.example.makemine.data.models.PaymentStatus
import com.example.makemine.data.models.PaymentMethod
import com.example.makemine.ui.components.ProductImage
import com.example.makemine.viewmodel.OrderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizedOrdersScreen(
    orderViewModel: OrderViewModel,
    onNavigateBack: () -> Unit
) {
    val orders by orderViewModel.producerCustomizedOrders.collectAsState()
    val isLoading by orderViewModel.isLoading.collectAsState()
    val orderStatusUpdateResult by orderViewModel.orderStatusUpdateResult.collectAsState()

    LaunchedEffect(Unit) {
        android.util.Log.d("CustomizedOrdersScreen", "Loading producer customized orders...")
        orderViewModel.loadProducerCustomizedOrders()
    }

    LaunchedEffect(orderStatusUpdateResult) {
        if (orderStatusUpdateResult?.isSuccess == true) {
            orderViewModel.loadProducerCustomizedOrders()
            orderViewModel.clearOrderStatusUpdateResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customized Orders") },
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
                    Text(
                        text = "No customized orders",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Customized orders will appear here",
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
                        android.util.Log.d("CustomizedOrdersScreen", "Rendering order card for order: ${order.id}")
                        CustomizedOrderCard(
                            order = order,
                            onAcceptOrder = { 
                                android.util.Log.d("CustomizedOrdersScreen", "Accept button clicked for order: ${order.id}")
                                orderViewModel.acceptOrder(order.id) 
                            },
                            onRejectOrder = { 
                                android.util.Log.d("CustomizedOrdersScreen", "Reject button clicked for order: ${order.id}")
                                orderViewModel.rejectOrder(order.id) 
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomizedOrderCard(
    order: Order,
    onAcceptOrder: () -> Unit,
    onRejectOrder: () -> Unit
) {
    android.util.Log.d("CustomizedOrderCard", "Rendering card for order: ${order.id}, status: ${order.status}")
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
                Row(modifier = Modifier.weight(1f)) {
                    order.productSnapshot?.let { product ->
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
                                text = "Quantity: ${order.quantity}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            order.customizationSnapshot?.let { customization ->
                                Text(
                                    text = "Customization: ${customization.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                customization.options.forEach { (key, value) ->
                                    Text(
                                        text = "$key: $value",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    OrderStatusBadge(status = order.status)
                    Spacer(modifier = Modifier.height(4.dp))
                    PaymentStatusBadge(status = order.paymentStatus)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Total: ₹${"%.2f".format(order.totalPrice)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = formatDate(order.orderDate.toDate()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (order.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Customer Notes: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            CustomerInfoSection(order)

            Spacer(modifier = Modifier.height(12.dp))

            // Payment and Delivery Details
            PaymentAndDeliverySection(order)

            Spacer(modifier = Modifier.height(12.dp))

            if (order.status == OrderStatus.REQUESTED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRejectOrder,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.Red
                        )
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Reject")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject")
                    }
                    
                    Button(
                        onClick = onAcceptOrder,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Green
                        )
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Accept")
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerInfoSection(order: Order) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "Customer Information",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Name: ${order.customerName}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Phone: ${order.customerPhone}",
                style = MaterialTheme.typography.bodySmall
            )
            order.customerAddress?.let { address ->
                Text(
                    text = "Address: ${address.street}, ${address.city}, ${address.state} ${address.postalCode}",
                    style = MaterialTheme.typography.bodySmall
                )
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
        PaymentStatus.PENDING -> Color(0xFFFF9800) to "Payment Pending"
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

@Composable
fun PaymentAndDeliverySection(order: Order) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "Payment & Delivery Details",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            // Payment Method - show "Waiting" for requested orders
            val paymentText = if (order.status == OrderStatus.REQUESTED) {
                "Waiting for acceptance"
            } else {
                when (order.paymentMethod) {
                    PaymentMethod.GOOGLE_PAY -> "Google Pay"
                    PaymentMethod.CASH_ON_DELIVERY -> "Cash on Delivery"
                }
            }
            Text(
                text = "Payment Method: $paymentText",
                style = MaterialTheme.typography.bodySmall
            )
            
            // Delivery Date
            order.deliveryDate?.let { deliveryDate ->
                Text(
                    text = "Delivery Date: ${formatDate(deliveryDate.toDate())}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            
            // Payment Status
            val paymentStatusText = when (order.paymentStatus) {
                PaymentStatus.PENDING -> "Pending"
                PaymentStatus.PROCESSING -> "Processing"
                PaymentStatus.COMPLETED -> "Completed"
                PaymentStatus.FAILED -> "Failed"
                PaymentStatus.REFUNDED -> "Refunded"
            }
            Text(
                text = "Payment Status: $paymentStatusText",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun formatDate(date: java.util.Date): String {
    val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
    return formatter.format(date)
}
