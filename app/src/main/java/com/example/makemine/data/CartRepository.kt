package com.example.makemine.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.IgnoreExtraProperties
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

object CartRepository {
    // Helper function to get current user ID
    private fun getCurrentUserId(): String {
        return FirebaseAuth.getInstance().currentUser?.uid ?: "default_user"
    }
    @IgnoreExtraProperties
    data class CartItem(
        var id: String = "", // Realtime Database push ID
        var productId: Int = 0,
        var name: String = "",
        var priceInr: Int = 0,
        var imageUrl: String = "",
        var sellerName: String? = null,
        var quantity: Int = 1,
        var userId: String = "default_user", // Will be replaced with actual user ID after auth
        // Preview and customization fields
        var previewImageUrl: String? = null, // Customized preview image
        var customizations: Map<String, String> = emptyMap(), // Customization options
        var notes: String? = null // User notes for the item
    )

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val items: Flow<List<CartItem>> = _cartItems.asStateFlow() // Fix: Use items instead of cartItems to match usage

    private val scope = CoroutineScope(Dispatchers.IO)

    init {
        // Load cart items from Realtime Database
        scope.launch {
            try {
                RealtimeDatabaseHelper.getCartItems(getCurrentUserId()).collect { firebaseCartItems ->
                    val localByKey = _cartItems.value.associateBy { it.id.ifBlank { it.productId.toString() } }
                    val mergedFromRemote = firebaseCartItems.map { remote ->
                        val key = remote.id.ifBlank { remote.productId.toString() }
                        val local = localByKey[key]
                        if (local == null) {
                            remote
                        } else {
                            remote.copy(
                                imageUrl = remote.imageUrl.takeIf { it.isNotBlank() } ?: local.imageUrl,
                                previewImageUrl = remote.previewImageUrl?.takeIf { it.isNotBlank() } ?: local.previewImageUrl,
                                customizations = if (remote.customizations.isEmpty()) local.customizations else remote.customizations,
                                notes = remote.notes?.takeIf { it.isNotBlank() } ?: local.notes
                            )
                        }
                    }

                    // Preserve local-only items (e.g., when Firebase write fails due to size/permissions)
                    val remoteKeys = firebaseCartItems.map { it.id.ifBlank { it.productId.toString() } }.toSet()
                    val localOnly = _cartItems.value.filter { it.id.ifBlank { it.productId.toString() } !in remoteKeys }

                    _cartItems.value = mergedFromRemote + localOnly
                }
            } catch (_: Exception) {
                // Keep in-memory cart if Firebase is unavailable (e.g., permission denied)
            }
        }
    }

    suspend fun addItem(
        productId: Int, 
        name: String, 
        priceInr: Int, 
        imageUrl: String, 
        sellerName: String? = null, 
        quantity: Int = 1,
        previewImageUrl: String? = null,
        customizations: Map<String, String> = emptyMap(),
        notes: String? = null
    ) {
        android.util.Log.d("CartRepository", "Adding item: $name")
        android.util.Log.d("CartRepository", "PreviewImageUrl: ${if (previewImageUrl.isNullOrEmpty()) "NULL_OR_EMPTY" else previewImageUrl.take(100)}...")
        android.util.Log.d("CartRepository", "Customizations count: ${customizations.size}")
        
        // Check if item already exists to prevent doubling
        android.util.Log.d("CartRepository", "Checking for duplicate item with productId: $productId")
        android.util.Log.d("CartRepository", "Current cart items count: ${_cartItems.value.size}")
        
        // For custom items, also check Firebase directly to prevent race conditions
        if (customizations.isNotEmpty()) {
            try {
                val firebaseItems = RealtimeDatabaseHelper.getCartItemsOnce(getCurrentUserId())
                val existingFirebaseItem = firebaseItems.find { item ->
                    val isCustom = item.customizations.isNotEmpty()
                    val sameProduct = item.productId == productId
                    val sameCustoms = item.customizations.entries.all { (key, value) ->
                        customizations[key] == value
                    }
                    
                    android.util.Log.d("CartRepository", "Firebase comparing with item ${item.id}: isCustom=$isCustom, sameProduct=$sameProduct, sameCustoms=$sameCustoms")
                    
                    isCustom && sameProduct && sameCustoms
                }
                
                if (existingFirebaseItem != null) {
                    android.util.Log.d("CartRepository", "Found duplicate in Firebase, updating quantity: ${existingFirebaseItem.id}")
                    updateQuantityById(existingFirebaseItem.id, existingFirebaseItem.quantity + quantity)
                    return
                }
            } catch (e: Exception) {
                android.util.Log.e("CartRepository", "Failed to check Firebase for duplicates: ${e.message}")
                // Fall back to local check only
            }
        }
        
        val existingItem = if (customizations.isNotEmpty()) {
            // For custom items, check if same customizations already exist
            _cartItems.value.find { item ->
                val isCustom = item.customizations.isNotEmpty()
                val sameProduct = item.productId == productId
                val sameCustoms = item.customizations.entries.all { (key, value) ->
                    customizations[key] == value
                }
                
                android.util.Log.d("CartRepository", "Local comparing with item ${item.id}: isCustom=$isCustom, sameProduct=$sameProduct, sameCustoms=$sameCustoms")
                android.util.Log.d("CartRepository", "Existing customs: ${item.customizations}")
                android.util.Log.d("CartRepository", "New customs: $customizations")
                
                isCustom && sameProduct && sameCustoms
            }
        } else {
            // For regular items, check if same productId exists
            _cartItems.value.find { it.productId == productId && it.customizations.isEmpty() }
        }
        
        if (existingItem != null) {
            android.util.Log.d("CartRepository", "Item already exists, updating quantity: ${existingItem.id}")
            // Item already exists, just update quantity
            updateQuantityById(existingItem.id, existingItem.quantity + quantity)
            return
        }
        
        val cartItem = CartItem(
            id = "", // Will be set by RealtimeDatabaseHelper
            productId = productId,
            name = name,
            priceInr = priceInr,
            imageUrl = imageUrl,
            sellerName = sellerName,
            quantity = quantity,
            userId = getCurrentUserId(), // Set current user ID
            previewImageUrl = previewImageUrl,
            customizations = customizations,
            notes = notes
        )
        android.util.Log.d("CartRepository", "Created CartItem with preview URL: ${cartItem.previewImageUrl}")
        
        try {
            val id = RealtimeDatabaseHelper.addCartItem(cartItem, getCurrentUserId())
            val finalItem = cartItem.copy(id = id)
            _cartItems.value = _cartItems.value + finalItem
            android.util.Log.d("CartRepository", "Item added successfully with ID: $id")
        } catch (e: Exception) {
            android.util.Log.e("CartRepository", "Firebase add failed, using local fallback: ${e.message}", e)
            // Fallback: still add locally so UI isn't empty when Firebase fails
            val localItem = cartItem.copy(id = "local_${System.currentTimeMillis()}")
            _cartItems.value = _cartItems.value + localItem
            android.util.Log.d("CartRepository", "Local fallback item added with ID: ${localItem.id}")
        }
    }

    suspend fun updateQuantity(productId: Int, quantity: Int) {
        val cartItem = _cartItems.value.find { it.productId == productId }
        cartItem?.let {
            try {
                RealtimeDatabaseHelper.updateCartItemQuantity(it.id, quantity, getCurrentUserId())
            } catch (_: Exception) {
                val targetId = it.id
                _cartItems.value = _cartItems.value.map { item ->
                    if (item.id == targetId) item.copy(quantity = quantity) else item
                }
            }
        }
    }

    suspend fun updateQuantityById(cartItemId: String, quantity: Int) {
        val cartItem = _cartItems.value.find { it.id == cartItemId }
        cartItem?.let {
            try {
                RealtimeDatabaseHelper.updateCartItemQuantity(it.id, quantity, getCurrentUserId())
            } catch (_: Exception) {
                _cartItems.value = _cartItems.value.map { item ->
                    if (item.id == cartItemId) item.copy(quantity = quantity) else item
                }
            }
        }
    }

    suspend fun removeItem(productId: Int) {
        val cartItem = _cartItems.value.find { it.productId == productId }
        cartItem?.let {
            try {
                RealtimeDatabaseHelper.removeCartItem(it.id, getCurrentUserId())
            } catch (_: Exception) {
                val targetId = it.id
                _cartItems.value = _cartItems.value.filterNot { item -> item.id == targetId }
            }
        }
    }

    suspend fun removeItemById(cartItemId: String) {
        android.util.Log.d("CartRepository", "Attempting to remove item: $cartItemId")
        val cartItem = _cartItems.value.find { it.id == cartItemId }
        if (cartItem != null) {
            android.util.Log.d("CartRepository", "Found item to remove: ${cartItem.name}")
            try {
                RealtimeDatabaseHelper.removeCartItem(cartItem.id, getCurrentUserId())
                // Always update local state regardless of Firebase operation
                _cartItems.value = _cartItems.value.filterNot { item -> item.id == cartItemId }
                android.util.Log.d("CartRepository", "Item removed successfully from local state")
            } catch (e: Exception) {
                android.util.Log.e("CartRepository", "Firebase remove failed, updating local state only: ${e.message}", e)
                _cartItems.value = _cartItems.value.filterNot { item -> item.id == cartItemId }
            }
        } else {
            android.util.Log.w("CartRepository", "Item not found for removal: $cartItemId")
        }
    }

    suspend fun clear() {
        try {
            RealtimeDatabaseHelper.clearCart(getCurrentUserId())
        } catch (_: Exception) {
            _cartItems.value = emptyList()
        }
    }
    
    // Add the missing totalInr() function
    fun totalInr(): Int {
        return _cartItems.value.sumOf { it.priceInr * it.quantity }
    }
}