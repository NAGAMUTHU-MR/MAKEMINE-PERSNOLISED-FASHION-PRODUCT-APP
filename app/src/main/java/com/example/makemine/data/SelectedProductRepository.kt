package com.example.makemine.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object SelectedProductRepository {
    data class SelectedProduct(
        val id: Int,
        val name: String,
        val priceInr: Int,
        val imageUrl: String,
        val sellerName: String? = null,
        val description: String? = null,
        val attributes: Map<String, String> = emptyMap()
    )

    private val _current = MutableStateFlow<SelectedProduct?>(null)
    val current: StateFlow<SelectedProduct?> = _current

    fun set(product: SelectedProduct) { _current.value = product }
    fun clear() { _current.value = null }
}
