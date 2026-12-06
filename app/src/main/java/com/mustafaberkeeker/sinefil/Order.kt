package com.mustafaberkeeker.sinefil

import com.google.firebase.Timestamp

data class Order(
    val orderId: String,
    val status: String,
    val createdAt: Timestamp?,
    val totalAmount: Double,
    val items: List<OrderItem>
)

data class OrderItem(
    val movieId: String,
    val title: String,
    val quantity: Int,
    val unitPrice: Double,
    val subtotal: Double
)
