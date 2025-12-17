package com.example.makemine.data.models

import com.google.firebase.Timestamp

enum class PaymentMethod {
    GOOGLE_PAY,
    CASH_ON_DELIVERY
}

data class Order(
    val id: String = "",
    val customerId: String = "",
    val producerId: String = "",
    val productId: String = "",
    val customizationId: String? = null,
    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val status: OrderStatus = OrderStatus.REQUESTED,
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val paymentId: String? = null,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH_ON_DELIVERY,
    val orderDate: Timestamp = Timestamp.now(),
    val acceptedDate: Timestamp? = null,
    val completedDate: Timestamp? = null,
    val deliveryDate: Timestamp? = null,
    val notes: String = "",
    val customerAddress: Address? = null,
    val customerPhone: String = "",
    val customerName: String = "",
    val productSnapshot: ProductSnapshot? = null,
    val customizationSnapshot: CustomizationSnapshot? = null
) {
    // No-argument constructor for Firebase deserialization
    constructor() : this(
        id = "",
        customerId = "",
        producerId = "",
        productId = "",
        customizationId = null,
        quantity = 1,
        totalPrice = 0.0,
        status = OrderStatus.REQUESTED,
        paymentStatus = PaymentStatus.PENDING,
        paymentId = null,
        paymentMethod = PaymentMethod.CASH_ON_DELIVERY,
        orderDate = com.google.firebase.Timestamp.now(),
        acceptedDate = null,
        completedDate = null,
        deliveryDate = null,
        notes = "",
        customerAddress = null,
        customerPhone = "",
        customerName = "",
        productSnapshot = null,
        customizationSnapshot = null
    )
}

enum class OrderStatus {
    REQUESTED,    // Customer placed order, waiting for producer acceptance
    ACCEPTED,    // Producer accepted the order
    REJECTED,    // Producer rejected the order
    PROCESSING,  // Order is being prepared
    SHIPPED,     // Order has been shipped
    DELIVERED,   // Order has been delivered
    CANCELLED    // Order was cancelled
}

enum class PaymentStatus {
    PENDING,     // Payment not yet processed
    PROCESSING,  // Payment being processed
    COMPLETED,   // Payment completed successfully
    FAILED,      // Payment failed
    REFUNDED     // Payment was refunded
}

data class Address(
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = ""
) {
    constructor() : this(
        street = "",
        city = "",
        state = "",
        postalCode = "",
        country = ""
    )
}

data class ProductSnapshot(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageUrl: String? = null,
    val imageBase64: String? = null
) {
    constructor() : this(
        id = "",
        name = "",
        description = "",
        price = 0.0,
        imageUrl = null,
        imageBase64 = null
    )
}

data class CustomizationSnapshot(
    val id: String = "",
    val name: String = "",
    val options: Map<String, String> = emptyMap(),
    val additionalPrice: Double = 0.0
) {
    constructor() : this(
        id = "",
        name = "",
        options = emptyMap(),
        additionalPrice = 0.0
    )
}
