package dev.rogerbertan.shapeless_shop.review.dto

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank

data class CreateReviewRequest(
    @field:NotBlank val author: String,
    @field:Min(1) @field:Max(5) val rating: Int,
    val comment: String? = null,
)
