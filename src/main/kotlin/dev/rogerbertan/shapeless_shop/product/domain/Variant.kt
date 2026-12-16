package dev.rogerbertan.shapeless_shop.product.domain

import java.math.BigDecimal

data class Variant(
    val sku: String,
    val attrs: List<Attr> = emptyList(),
    val stock: Int,
    val price: BigDecimal,
)
