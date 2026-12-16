package dev.rogerbertan.shapeless_shop.product.dto

import java.math.BigDecimal

data class UpdatePriceRequest(
    val price: BigDecimal,
)
