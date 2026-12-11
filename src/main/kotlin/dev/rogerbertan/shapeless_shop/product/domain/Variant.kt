package dev.rogerbertan.shapeless_shop.product.domain

data class Variant(
    val sku: String,
    val attrs: List<Attr> = emptyList(),
    val stock: Int,
)
