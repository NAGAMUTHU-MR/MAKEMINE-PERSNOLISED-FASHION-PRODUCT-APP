package com.example.makemine.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.makemine.data.models.Order
import com.example.makemine.data.models.OrderStatus
import com.example.makemine.data.models.PaymentStatus
import com.example.makemine.data.repository.OrderRepository
import com.example.makemine.data.repository.PaymentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OrderViewModel : ViewModel() {
    private val orderRepository = OrderRepository.getInstance()
    private val paymentRepository = PaymentRepository.getInstance()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<Order>>(emptyList())
    val customerOrders: StateFlow<List<Order>> = _customerOrders.asStateFlow()

    private val _producerOrders = MutableStateFlow<List<Order>>(emptyList())
    val producerOrders: StateFlow<List<Order>> = _producerOrders.asStateFlow()

    private val _producerCustomizedOrders = MutableStateFlow<List<Order>>(emptyList())
    val producerCustomizedOrders: StateFlow<List<Order>> = _producerCustomizedOrders.asStateFlow()

    private val _orderCreationResult = MutableStateFlow<Result<String>?>(null)
    val orderCreationResult: StateFlow<Result<String>?> = _orderCreationResult.asStateFlow()

    private val _orderStatusUpdateResult = MutableStateFlow<Result<Unit>?>(null)
    val orderStatusUpdateResult: StateFlow<Result<Unit>?> = _orderStatusUpdateResult.asStateFlow()

    private val _orderUpdates = MutableStateFlow<Order?>(null)
    val orderUpdates: StateFlow<Order?> = _orderUpdates.asStateFlow()

    fun loadCustomerOrders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                android.util.Log.d("OrderViewModel", "Loading customer orders for user: ${firebaseUser?.email}, UID: ${firebaseUser?.uid}")
                if (firebaseUser?.uid == null) {
                    android.util.Log.e("OrderViewModel", "User not authenticated")
                    _customerOrders.value = emptyList()
                    _isLoading.value = false
                    return@launch
                }
                orderRepository.getCustomerOrders().collect { orders ->
                    android.util.Log.d("OrderViewModel", "Customer orders loaded: ${orders.size} orders")
                    android.util.Log.d("OrderViewModel", "Customer orders: ${orders.map { "Order ${it.id} status ${it.status}" }}")
                    _customerOrders.value = orders
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                android.util.Log.e("OrderViewModel", "Error loading customer orders: ${e.message}", e)
                _customerOrders.value = emptyList()
                _isLoading.value = false
            }
        }
    }

    fun loadProducerOrders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                orderRepository.getProducerOrders().collect { orders ->
                    _producerOrders.value = orders
                }
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadProducerCustomizedOrders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                orderRepository.getProducerCustomizedOrders().collect { orders ->
                    _producerCustomizedOrders.value = orders
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                android.util.Log.e("OrderViewModel", "Error loading producer customized orders: ${e.message}", e)
                _producerCustomizedOrders.value = emptyList()
                _isLoading.value = false
            }
        }
    }

    fun createOrder(order: Order) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Create order first - payment will be processed after acceptance
                val orderResult = orderRepository.createOrder(order)
                
                if (orderResult.isSuccess) {
                    val orderId = orderResult.getOrNull()!!
                    _orderCreationResult.value = Result.success(orderId)
                } else {
                    _orderCreationResult.value = orderResult
                }
            } catch (e: Exception) {
                _orderCreationResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun acceptOrder(orderId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("OrderViewModel", "Accepting order: $orderId")
                val result = orderRepository.updateOrderStatus(orderId, OrderStatus.ACCEPTED)
                android.util.Log.d("OrderViewModel", "Order acceptance result: $result")
                _orderStatusUpdateResult.value = result
            } catch (e: Exception) {
                android.util.Log.e("OrderViewModel", "Error accepting order: ${e.message}", e)
                _orderStatusUpdateResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun rejectOrder(orderId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("OrderViewModel", "Rejecting order: $orderId")
                val result = orderRepository.updateOrderStatus(orderId, OrderStatus.REJECTED)
                android.util.Log.d("OrderViewModel", "Order rejection result: $result")
                _orderStatusUpdateResult.value = result
            } catch (e: Exception) {
                android.util.Log.e("OrderViewModel", "Error rejecting order: ${e.message}", e)
                _orderStatusUpdateResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = orderRepository.updateOrderStatus(orderId, status)
                _orderStatusUpdateResult.value = result
            } catch (e: Exception) {
                _orderStatusUpdateResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun createOrderFromCartItem(
        cartItem: com.example.makemine.data.CartRepository.CartItem,
        customerName: String,
        customerPhone: String,
        customerAddress: com.example.makemine.data.models.Address,
        deliveryDate: com.google.firebase.Timestamp? = null,
        notes: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val currentUserId = firebaseUser?.uid ?: ""
                android.util.Log.d("OrderViewModel", "Creating order - Firebase user: ${firebaseUser?.email}, UID: $currentUserId")
                
                if (currentUserId.isEmpty()) {
                    android.util.Log.e("OrderViewModel", "Cannot create order - user not authenticated")
                    _orderCreationResult.value = Result.failure(Exception("User not authenticated"))
                    return@launch
                }
                
                val order = com.example.makemine.data.models.Order(
                    customerId = currentUserId,
                    producerId = "custom_producer", // Use fixed producer ID for custom items so all producers can see them
                    productId = cartItem.id.toString(),
                    customizationId = if (cartItem.customizations.isNotEmpty()) cartItem.id.toString() else null,
                    quantity = cartItem.quantity,
                    totalPrice = cartItem.priceInr.toDouble() * cartItem.quantity,
                    status = com.example.makemine.data.models.OrderStatus.REQUESTED,
                    paymentStatus = com.example.makemine.data.models.PaymentStatus.PENDING,
                    paymentMethod = com.example.makemine.data.models.PaymentMethod.CASH_ON_DELIVERY, // Default, will be updated after acceptance
                    deliveryDate = deliveryDate,
                    notes = notes,
                    customerAddress = customerAddress,
                    customerPhone = customerPhone,
                    customerName = customerName,
                    productSnapshot = com.example.makemine.data.models.ProductSnapshot(
                        id = cartItem.id.toString(),
                        name = cartItem.name,
                        description = cartItem.notes ?: "",
                        price = cartItem.priceInr.toDouble(),
                        imageUrl = if (cartItem.imageUrl.startsWith("http")) cartItem.imageUrl else null,
                        imageBase64 = if (!cartItem.imageUrl.startsWith("http")) cartItem.imageUrl else null
                    ),
                    customizationSnapshot = if (cartItem.customizations.isNotEmpty()) {
                        com.example.makemine.data.models.CustomizationSnapshot(
                            id = cartItem.id.toString(),
                            name = "Custom Design",
                            options = cartItem.customizations,
                            additionalPrice = 0.0
                        )
                    } else null
                )
                
                createOrder(order)
            } catch (e: Exception) {
                _orderCreationResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearOrderCreationResult() {
        _orderCreationResult.value = null
    }

    fun clearOrderStatusUpdateResult() {
        _orderStatusUpdateResult.value = null
    }

    fun processPaymentAfterAcceptance(
        orderId: String,
        paymentMethod: com.example.makemine.data.models.PaymentMethod
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                android.util.Log.d("OrderViewModel", "Processing payment for accepted order: $orderId")
                
                // Get the order to determine amount and customerId
                val order = orderRepository.getOrderById(orderId)
                if (order == null) {
                    _orderStatusUpdateResult.value = Result.failure(Exception("Order not found"))
                    return@launch
                }
                
                val paymentResult = paymentRepository.processPayment(
                    amount = order.totalPrice,
                    customerId = order.customerId,
                    orderId = orderId
                )
                
                if (paymentResult.isSuccess) {
                    val paymentInfo = paymentResult.getOrNull()!!
                    
                    // Update order with payment info
                    orderRepository.updatePaymentStatus(
                        orderId = orderId,
                        paymentStatus = PaymentStatus.COMPLETED,
                        paymentId = paymentInfo.paymentId
                    )
                    
                    _orderStatusUpdateResult.value = Result.success(Unit)
                    android.util.Log.d("OrderViewModel", "Payment processed successfully for order: $orderId")
                } else {
                    // Payment failed
                    orderRepository.updatePaymentStatus(
                        orderId = orderId,
                        paymentStatus = PaymentStatus.FAILED
                    )
                    _orderStatusUpdateResult.value = Result.failure(
                        Exception("Payment processing failed")
                    )
                    android.util.Log.e("OrderViewModel", "Payment failed for order: $orderId")
                }
            } catch (e: Exception) {
                android.util.Log.e("OrderViewModel", "Error processing payment: ${e.message}", e)
                _orderStatusUpdateResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun startOrderUpdates(orderId: String) {
        viewModelScope.launch {
            try {
                orderRepository.getOrderUpdates(orderId).collect { order ->
                    _orderUpdates.value = order
                }
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun stopOrderUpdates() {
        _orderUpdates.value = null
    }

    fun createOrderWithPayment(
        cartItem: com.example.makemine.data.CartRepository.CartItem,
        customerName: String,
        customerPhone: String,
        customerAddress: com.example.makemine.data.models.Address,
        paymentMethod: com.example.makemine.data.models.PaymentMethod,
        deliveryDate: com.google.firebase.Timestamp,
        notes: String = ""
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val currentUserId = firebaseUser?.uid ?: ""
                android.util.Log.d("OrderViewModel", "Creating order with payment - Firebase user: ${firebaseUser?.email}, UID: $currentUserId")
                
                if (currentUserId.isEmpty()) {
                    android.util.Log.e("OrderViewModel", "Cannot create order - user not authenticated")
                    _orderCreationResult.value = Result.failure(Exception("User not authenticated"))
                    return@launch
                }
                
                val order = com.example.makemine.data.models.Order(
                    customerId = currentUserId,
                    producerId = currentUserId, // Use current user as producer for custom items
                    productId = cartItem.id.toString(),
                    customizationId = if (cartItem.customizations.isNotEmpty()) cartItem.id.toString() else null,
                    quantity = cartItem.quantity,
                    totalPrice = cartItem.priceInr.toDouble() * cartItem.quantity,
                    status = com.example.makemine.data.models.OrderStatus.REQUESTED,
                    paymentStatus = com.example.makemine.data.models.PaymentStatus.PENDING,
                    paymentMethod = paymentMethod,
                    deliveryDate = deliveryDate,
                    notes = notes,
                    customerAddress = customerAddress,
                    customerPhone = customerPhone,
                    customerName = customerName,
                    productSnapshot = com.example.makemine.data.models.ProductSnapshot(
                        id = cartItem.id.toString(),
                        name = cartItem.name,
                        description = cartItem.notes ?: "",
                        price = cartItem.priceInr.toDouble(),
                        imageUrl = if (cartItem.imageUrl.startsWith("http")) cartItem.imageUrl else null,
                        imageBase64 = if (!cartItem.imageUrl.startsWith("http")) cartItem.imageUrl else null
                    ),
                    customizationSnapshot = if (cartItem.customizations.isNotEmpty()) {
                        com.example.makemine.data.models.CustomizationSnapshot(
                            id = cartItem.id.toString(),
                            name = "Custom Design",
                            options = cartItem.customizations,
                            additionalPrice = 0.0
                        )
                    } else null
                )
                
                createOrder(order)
            } catch (e: Exception) {
                _orderCreationResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
