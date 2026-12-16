package dev.rogerbertan.shapeless_shop.order.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.NotEmpty

data class CreateOrderRequest(
    @field:NotEmpty @field:Valid val items: List<OrderItemRequest>,
) {
    @get:AssertTrue(message = "items must not repeat the same product and sku")
    val isWithoutRepeatedItems: Boolean
        get() = items.distinctBy { it.productId to it.sku }.size == items.size
}
