package dev.rogerbertan.shapeless_shop.review.domain

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.time.Instant

@Document("reviews")
data class Review(
    @Id
    val id: String? = null,
    val productId: String,
    val author: String,
    val rating: Int,
    val comment: String? = null,
    val createdAt: Instant,
)
