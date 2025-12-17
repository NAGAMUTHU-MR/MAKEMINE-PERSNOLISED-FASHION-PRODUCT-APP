package com.example.makemine.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * Product data class for Firebase serialization
 */
data class NewProduct(
    var id: Int = 0,
    var producerId: Int = 0,
    var name: String = "",
    var description: String = "",
    var priceInr: Int = 0,
    var stock: Int = 0,
    var imageUrl: String = "", // Can be URL or base64 string
    var imageBase64: String? = null, // Store base64 image data directly
    var material: String? = null,
    var pattern: String? = null,
    var fitType: String? = null,
    var sleeveType: String? = null,
    var collarStyle: String? = null,
    var length: String? = null,
    var about: String? = null
) {
    // Explicit no-argument constructor for Firebase deserialization
    constructor() : this(0, 0, "", "", 0, 0, "", null, null, null, null, null, null, null)
}

/**
 * Firebase-backed product repository to store products persistently
 * and support producer-added products across app sessions.
 */
object ProductRepository {

    private val _products = MutableStateFlow<List<NewProduct>>(emptyList())
    val products: Flow<List<NewProduct>> = _products.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)
    
    init {
        // Load products from Realtime Database
        scope.launch {
            RealtimeDatabaseHelper.getProducts().collect { firebaseProducts ->
                android.util.Log.d("ProductRepository", "Products updated: ${firebaseProducts.size} products")
                firebaseProducts.forEach { product ->
                    android.util.Log.d("ProductRepository", "Product: ${product.name}, ID: ${product.id}, Producer: ${product.producerId}, hasBase64: ${product.imageBase64 != null}")
                }
                _products.value = firebaseProducts
                android.util.Log.d("ProductRepository", "Updated _products.value with ${firebaseProducts.size} items")
            }
        }
    }

    suspend fun addProduct(
        producerId: Int,
        name: String,
        description: String,
        priceInr: Int,
        stock: Int,
        imageUrl: String,
        imageBase64: String? = null,
        material: String? = null,
        pattern: String? = null,
        fitType: String? = null,
        sleeveType: String? = null,
        collarStyle: String? = null,
        length: String? = null,
        about: String? = null
    ) {
        val product = NewProduct(
            id = 0, // Will be set by Firebase
            producerId = producerId,
            name = name.trim(),
            description = description.trim(),
            priceInr = priceInr,
            stock = stock,
            imageUrl = imageUrl,
            imageBase64 = imageBase64,
            material = material?.trim().takeUnless { it.isNullOrBlank() },
            pattern = pattern?.trim().takeUnless { it.isNullOrBlank() },
            fitType = fitType?.trim().takeUnless { it.isNullOrBlank() },
            sleeveType = sleeveType?.trim().takeUnless { it.isNullOrBlank() },
            collarStyle = collarStyle?.trim().takeUnless { it.isNullOrBlank() },
            length = length?.trim().takeUnless { it.isNullOrBlank() },
            about = about?.trim().takeUnless { it.isNullOrBlank() }
        )
        RealtimeDatabaseHelper.addProduct(product)
        android.util.Log.d("ProductRepository", "Product added to database: ${product.name}")
    }

    suspend fun deleteProduct(productId: Int) {
        RealtimeDatabaseHelper.deleteProduct(productId)
    }

    suspend fun updateProduct(productId: Int, product: NewProduct) {
        RealtimeDatabaseHelper.updateProduct(productId, product)
    }

    suspend fun updateProductStock(productId: Int, newStock: Int) {
        val product = _products.value.find { it.id == productId }
        product?.let {
            val updatedProduct = it.copy(stock = newStock)
            RealtimeDatabaseHelper.updateProduct(productId, updatedProduct)
        }
    }
}
