package dev.rogerbertan.shapeless_shop.order.dto

import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank

data class OrderItemRequest(
    @field:NotBlank val productId: String,
    @field:NotBlank val sku: String,
    @field:Min(1) val quantity: Int,
)
