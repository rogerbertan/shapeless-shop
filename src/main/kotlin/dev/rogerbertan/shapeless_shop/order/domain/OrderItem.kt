package dev.rogerbertan.shapeless_shop.order.domain

import java.math.BigDecimal

data class OrderItem(
    val productId: String,
    val productName: String,
    val sku: String,
    val unitPrice: BigDecimal,
    val quantity: Int,
    val subtotal: BigDecimal,
)
