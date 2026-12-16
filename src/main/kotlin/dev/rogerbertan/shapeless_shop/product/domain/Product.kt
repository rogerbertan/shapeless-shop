package dev.rogerbertan.shapeless_shop.product.domain

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document

@Document("products")
data class Product(
    @Id
    val id: String? = null,
    val type: String,
    val name: String,
    val attrs: List<Attr>,
    val variants: List<Variant> = emptyList(),
    val rating: Rating? = null,
) {
    fun variant(sku: String): Variant = variants.first { it.sku == sku }
}
