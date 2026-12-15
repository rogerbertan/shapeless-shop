package dev.rogerbertan.shapeless_shop.review.repository

import dev.rogerbertan.shapeless_shop.review.domain.Review
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.repository.MongoRepository

interface ReviewRepository : MongoRepository<Review, String> {

    fun findByProductId(productId: String, sort: Sort): List<Review>
}
