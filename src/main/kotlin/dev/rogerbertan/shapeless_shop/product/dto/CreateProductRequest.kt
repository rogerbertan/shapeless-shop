package dev.rogerbertan.shapeless_shop.product.dto

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank

data class CreateProductRequest(
    @field:NotBlank val type: String,
    @field:NotBlank val name: String,
    @field:Valid val attrs: List<AttrRequest> = emptyList(),
) {
    fun toProduct() = Product(type = type, name = name, attrs = attrs.map { it.toAttr() })
}

data class AttrRequest(
    @field:NotBlank val name: String,
    val value: Any,
    val unit: String? = null,
) {
    fun toAttr() = Attr(name = name, value = value, unit = unit)
}
