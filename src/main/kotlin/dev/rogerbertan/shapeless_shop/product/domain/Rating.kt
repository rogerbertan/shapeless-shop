package dev.rogerbertan.shapeless_shop.product.domain

import com.fasterxml.jackson.annotation.JsonIgnore

data class Rating(
    val avg: Double,
    val count: Int,
    @get:JsonIgnore
    val sum: Int,
)
