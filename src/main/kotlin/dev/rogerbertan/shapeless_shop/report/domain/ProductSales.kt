package dev.rogerbertan.shapeless_shop.report.domain

import java.math.BigDecimal

data class ProductSales(
    val productId: String,
    val productName: String,
    val unitsSold: Int,
    val revenue: BigDecimal,
    val orderCount: Int,
)
