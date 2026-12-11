package dev.rogerbertan.shapeless_shop.product.dto

import dev.rogerbertan.shapeless_shop.product.domain.Variant
import jakarta.validation.Valid

data class VariantRequest(
    val sku: String,
    @field:Valid val attrs: List<AttrRequest> = emptyList(),
    val stock: Int,
) {
    fun toVariant() = Variant(sku = sku, attrs = attrs.map { it.toAttr() }, stock = stock)
}
