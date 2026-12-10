package dev.rogerbertan.shapeless_shop.product.domain

data class Attr(
    val name: String,
    val value: Any,
    val unit: String? = null,
)
