package com.example.makemine.data

import com.google.firebase.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object RealtimeDatabaseHelper {
    private val database = FirebaseDatabase.getInstance()
    private val productsRef = database.getReference("products")
    private fun getCartItemsRef(userId: String) = database.getReference("cart_items").child(userId)
    
    init {
        android.util.Log.d("RealtimeDatabaseHelper", "RealtimeDatabaseHelper initialized")
        android.util.Log.d("RealtimeDatabaseHelper", "Database URL: ${database.reference.toString()}")
        android.util.Log.d("RealtimeDatabaseHelper", "Products ref path: ${productsRef.path}")
    }
    
    // ID mapping for products (Int ID <-> Firebase String ID)
    private val productFirebaseIdMap = mutableMapOf<Int, String>()
    private val firebaseProductIdMap = mutableMapOf<String, Int>()
    
    // Helper functions for ID conversion
    private fun intToFirebaseId(intId: Int): String? = productFirebaseIdMap[intId]
    private fun firebaseToIntId(firebaseId: String): Int? = firebaseProductIdMap[firebaseId]

    // Products
    suspend fun addProduct(product: NewProduct): String {
        return try {
            // Check authentication
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (currentUser == null) {
                android.util.Log.e("RealtimeDatabaseHelper", "No authenticated user - cannot add product")
                throw Exception("User not authenticated")
            }
            android.util.Log.d("RealtimeDatabaseHelper", "User authenticated: ${currentUser.uid}")
            
            val newRef = productsRef.push()
            val firebaseId = newRef.key ?: ""
            val intId = firebaseId.hashCode()
            product.id = intId
            
            // Store mapping
            productFirebaseIdMap[intId] = firebaseId
            firebaseProductIdMap[firebaseId] = intId
            
            android.util.Log.d("RealtimeDatabaseHelper", "Adding product: ${product.name}, Firebase ID: $firebaseId, Int ID: $intId")
            
            newRef.setValue(product).await()
            android.util.Log.d("RealtimeDatabaseHelper", "Product successfully written to database")
            return firebaseId
        } catch (e: Exception) {
            android.util.Log.e("RealtimeDatabaseHelper", "Failed to add product to database: ${e.message}", e)
            throw e
        }
    }

    suspend fun deleteProduct(productId: Int) {
        val firebaseId = intToFirebaseId(productId)
        firebaseId?.let {
            productsRef.child(it).removeValue().await()
            // Remove from mapping
            productFirebaseIdMap.remove(productId)
            firebaseProductIdMap.remove(it)
        }
    }

    suspend fun updateProduct(productId: Int, product: NewProduct) {
        val firebaseId = intToFirebaseId(productId)
        firebaseId?.let {
            productsRef.child(it).setValue(product).await()
        }
    }

    fun getProducts(): Flow<List<NewProduct>> = callbackFlow {
        android.util.Log.d("RealtimeDatabaseHelper", "Setting up products listener at path: ${productsRef.path}")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                try {
                    android.util.Log.d("RealtimeDatabaseHelper", "Database snapshot received, children count: ${snapshot.childrenCount}")
                    val products = mutableListOf<NewProduct>()
                    for (child in snapshot.children) {
                        val product = child.getValue(NewProduct::class.java)
                        product?.let { 
                            android.util.Log.d("RealtimeDatabaseHelper", "Loaded product: ${it.name}, key: ${child.key}")
                            // Update mapping when loading from Firebase
                            val firebaseId = child.key ?: ""
                            productFirebaseIdMap[it.id] = firebaseId
                            firebaseProductIdMap[firebaseId] = it.id
                            products.add(it) 
                        }
                    }
                    android.util.Log.d("RealtimeDatabaseHelper", "Sending ${products.size} products to ProductRepository")
                    trySend(products)
                } catch (e: Exception) {
                    android.util.Log.e("RealtimeDatabaseHelper", "Error processing products snapshot: ${e.message}", e)
                    // Send empty list on error to prevent crashes
                    trySend(emptyList())
                }
            }

            override fun onCancelled(error: DatabaseError) {
                android.util.Log.e("RealtimeDatabaseHelper", "Database error: ${error.message}", error.toException())
                // Send empty list on error to prevent crashes
                trySend(emptyList())
            }
        }
        productsRef.addValueEventListener(listener)
        android.util.Log.d("RealtimeDatabaseHelper", "Products listener added successfully")
        awaitClose { 
            android.util.Log.d("RealtimeDatabaseHelper", "Removing products listener")
            productsRef.removeEventListener(listener) 
        }
    }

    // Cart Items
    suspend fun addCartItem(cartItem: CartRepository.CartItem, userId: String): String {
        return try {
            val newRef = getCartItemsRef(userId).push()
            val itemWithId = cartItem.copy(id = newRef.key ?: "")
            newRef.setValue(itemWithId).await()
            newRef.key ?: ""
        } catch (e: Exception) {
            // Return empty string on error to prevent crashes
            ""
        }
    }

    suspend fun removeCartItem(cartItemId: String, userId: String) {
        try {
            getCartItemsRef(userId).child(cartItemId).removeValue().await()
        } catch (e: Exception) {
            // Ignore errors to prevent crashes
        }
    }

    suspend fun clearCart(userId: String) {
        try {
            getCartItemsRef(userId).removeValue().await()
        } catch (e: Exception) {
            // Ignore errors to prevent crashes
        }
    }

    suspend fun updateCartItemQuantity(cartItemId: String, quantity: Int, userId: String) {
        try {
            getCartItemsRef(userId).child(cartItemId).child("quantity").setValue(quantity).await()
        } catch (e: Exception) {
            // Ignore errors to prevent crashes
        }
    }

    fun getCartItems(userId: String): Flow<List<CartRepository.CartItem>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                try {
                    val cartItems = mutableListOf<CartRepository.CartItem>()
                    for (child in snapshot.children) {
                        val cartItem = child.getValue(CartRepository.CartItem::class.java)
                        cartItem?.let { cartItems.add(it) }
                    }
                    trySend(cartItems)
                } catch (e: Exception) {
                    // Send empty list on error to prevent crashes
                    trySend(emptyList())
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Send empty list on error to prevent crashes
                trySend(emptyList())
            }
        }
        getCartItemsRef(userId).addValueEventListener(listener)
        awaitClose { getCartItemsRef(userId).removeEventListener(listener) }
    }

    suspend fun getCartItemsOnce(userId: String): List<CartRepository.CartItem> {
        return withContext(Dispatchers.IO) {
            try {
                val snapshot = database.getReference("cart").child(userId).get().await()
                snapshot.children.mapNotNull { child ->
                    child.getValue(CartRepository.CartItem::class.java)?.copy(id = child.key ?: "")
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}
