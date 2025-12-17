package com.example.makemine.data.repository

import com.example.makemine.data.models.Order
import com.example.makemine.data.models.OrderStatus
import com.example.makemine.data.models.PaymentStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class OrderRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val ordersCollection = firestore.collection("orders")
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    suspend fun createOrder(order: Order): Result<String> {
        return try {
            android.util.Log.d("OrderRepository", "Creating order: ${order.productSnapshot?.name}")
            android.util.Log.d("OrderRepository", "Order customizationId: ${order.customizationId}")
            android.util.Log.d("OrderRepository", "Order producerId: ${order.producerId}")
            android.util.Log.d("OrderRepository", "Order customerId: ${order.customerId}")
            android.util.Log.d("OrderRepository", "Order status: ${order.status}")
            
            val orderWithId = order.copy(id = ordersCollection.document().id)
            android.util.Log.d("OrderRepository", "Order created with ID: ${orderWithId.id}")
            
            ordersCollection.document(orderWithId.id).set(orderWithId).await()
            android.util.Log.d("OrderRepository", "Order successfully saved to Firestore")
            
            Result.success(orderWithId.id)
        } catch (e: Exception) {
            android.util.Log.e("OrderRepository", "Error creating order: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        return try {
            val currentUserId = auth.currentUser?.uid
            android.util.Log.d("OrderRepository", "Updating order status: $orderId to $status")
            android.util.Log.d("OrderRepository", "Current user ID: $currentUserId")
            
            // Get the order first to check permissions
            val orderDoc = ordersCollection.document(orderId).get().await()
            val order = orderDoc.toObject(com.example.makemine.data.models.Order::class.java)
            android.util.Log.d("OrderRepository", "Order producerId: ${order?.producerId}")
            android.util.Log.d("OrderRepository", "Order customerId: ${order?.customerId}")
            
            val updates = mapOf(
                "status" to status,
                "acceptedDate" to if (status == OrderStatus.ACCEPTED) com.google.firebase.Timestamp.now() else null
            )
            android.util.Log.d("OrderRepository", "Updates: $updates")
            ordersCollection.document(orderId).update(updates).await()
            android.util.Log.d("OrderRepository", "Order status updated successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            android.util.Log.e("OrderRepository", "Error updating order status: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getOrderById(orderId: String): Order? {
        return try {
            ordersCollection.document(orderId).get().await().toObject(Order::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updatePaymentStatus(orderId: String, paymentStatus: PaymentStatus, paymentId: String? = null): Result<Unit> {
        return try {
            val updateData = mutableMapOf<String, Any>(
                "paymentStatus" to paymentStatus.name
            )
            
            paymentId?.let {
                updateData["paymentId"] = it
            }
            
            ordersCollection.document(orderId).update(updateData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getCustomerOrders(): Flow<List<Order>> {
        val currentUserId = auth.currentUser?.uid ?: return flowOf(emptyList())
        android.util.Log.d("OrderRepository", "Getting customer orders for userId: $currentUserId")
        android.util.Log.d("OrderRepository", "User email: ${auth.currentUser?.email}")
        
        return ordersCollection
            .whereEqualTo("customerId", currentUserId)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .asFlow()
            .map { snapshot -> 
                android.util.Log.d("OrderRepository", "Customer orders snapshot size: ${snapshot.documents.size}")
                
                // Log all document IDs and data for debugging
                snapshot.documents.forEach { doc ->
                    android.util.Log.d("OrderRepository", "Document ID: ${doc.id}")
                    android.util.Log.d("OrderRepository", "Document data: ${doc.data}")
                }
                
                val orders = snapshot.documents.mapNotNull { doc ->
                    try {
                        val order = doc.toObject(Order::class.java)
                        android.util.Log.d("OrderRepository", "Parsed order: ${order?.id}, status: ${order?.status}")
                        order
                    } catch (e: Exception) {
                        android.util.Log.e("OrderRepository", "Error parsing order from document ${doc.id}: ${e.message}")
                        null
                    }
                }
                
                android.util.Log.d("OrderRepository", "Customer orders parsed: ${orders.size} orders")
                orders
            }
    }

    fun getProducerOrders(): Flow<List<Order>> {
        val currentUserId = auth.currentUser?.uid ?: return flowOf(emptyList())
        return ordersCollection
            .whereEqualTo("producerId", currentUserId)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .asFlow()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toObject(Order::class.java) } }
    }

    fun getProducerCustomizedOrders(): Flow<List<Order>> {
        val currentUserId = auth.currentUser?.uid
        android.util.Log.d("OrderRepository", "Getting all producer customized orders for user: $currentUserId")
        android.util.Log.d("OrderRepository", "Query: whereEqualTo('producerId', 'custom_producer') AND whereNotEqualTo('customizationId', null)")
        
        return ordersCollection
            .whereEqualTo("producerId", "custom_producer")
            .whereNotEqualTo("customizationId", null)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .asFlow()
            .map { snapshot -> 
                android.util.Log.d("OrderRepository", "Producer customized orders snapshot size: ${snapshot.documents.size}")
                
                // Log all document IDs and their customizationId
                snapshot.documents.forEach { doc ->
                    val data = doc.data
                    val customizationId = data?.get("customizationId")
                    val producerId = data?.get("producerId")
                    val customerId = data?.get("customerId")
                    android.util.Log.d("OrderRepository", "Document ${doc.id}: customizationId=$customizationId, producerId=$producerId, customerId=$customerId")
                }
                
                val orders = snapshot.documents.mapNotNull { it.toObject(Order::class.java) }
                android.util.Log.d("OrderRepository", "Producer customized orders parsed: ${orders.size} orders")
                android.util.Log.d("OrderRepository", "Producer orders details: ${orders.map { "Order ${it.id} by ${it.customerId} to ${it.producerId} (status: ${it.status})" }}")
                orders
            }
    }

    suspend fun getOrder(orderId: String): Result<Order?> {
        return try {
            val document = ordersCollection.document(orderId).get().await()
            val order = document.toObject(Order::class.java)
            Result.success(order)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        return try {
            ordersCollection.document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getOrderUpdates(orderId: String): Flow<Order?> {
        return callbackFlow {
            val listener = ordersCollection.document(orderId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val order = snapshot?.toObject(Order::class.java)
                    trySend(order)
                }
            
            awaitClose { listener.remove() }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: OrderRepository? = null

        fun getInstance(): OrderRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: OrderRepository().also { INSTANCE = it }
            }
        }
    }
}

// Extension function to convert QuerySnapshot to Flow
fun com.google.firebase.firestore.Query.asFlow(): Flow<QuerySnapshot> = callbackFlow {
    val listenerRegistration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
            return@addSnapshotListener
        }
        snapshot?.let { trySend(it) }
    }
    
    awaitClose { listenerRegistration.remove() }
}
