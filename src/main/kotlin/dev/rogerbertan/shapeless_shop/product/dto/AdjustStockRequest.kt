package dev.rogerbertan.shapeless_shop.product.dto

import jakarta.validation.constraints.AssertTrue
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

data class AdjustStockRequest(
    @field:Min(-100) @field:Max(100) val quantity: Int,
) {
    @get:AssertTrue(message = "quantity must not be zero")
    val isNonZero: Boolean
        get() = quantity != 0
}
