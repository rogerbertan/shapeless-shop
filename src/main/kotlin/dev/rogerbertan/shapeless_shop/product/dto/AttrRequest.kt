package dev.rogerbertan.shapeless_shop.product.dto

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import jakarta.validation.constraints.NotBlank

data class AttrRequest(
    @field:NotBlank val name: String,
    val value: Any,
    val unit: String? = null,
) {
    fun toAttr() = Attr(name = name, value = value, unit = unit)
}
