package dev.rogerbertan.shapeless_shop.report.domain

import java.math.BigDecimal

data class TypeAveragePrice(
    val type: String,
    val averagePrice: BigDecimal,
    val productCount: Int,
)
