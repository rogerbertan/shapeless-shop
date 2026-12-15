package dev.rogerbertan.shapeless_shop.review.service

import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRatingRepository
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.review.domain.Review
import dev.rogerbertan.shapeless_shop.review.exception.DuplicateReviewException
import dev.rogerbertan.shapeless_shop.review.repository.ReviewRepository
import org.slf4j.LoggerFactory
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class ReviewService(
    private val products: ProductRepository,
    private val reviews: ReviewRepository,
    private val ratings: ProductRatingRepository,
) {

    fun create(productId: String, author: String, rating: Int, comment: String?): Review {
        requireProduct(productId)
        val review = Review(
            productId = productId,
            author = author.trim(),
            rating = rating,
            comment = comment,
            createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS),
        )
        val saved = try {
            reviews.insert(review)
        } catch (e: DuplicateKeyException) {
            throw DuplicateReviewException(productId, review.author)
        }
        updateRating(productId, rating)
        return saved
    }

    fun list(productId: String): List<Review> {
        requireProduct(productId)
        return reviews.findByProductId(productId, NEWEST_FIRST)
    }

    private fun requireProduct(productId: String) {
        if (!products.existsById(productId)) throw ProductNotFoundException(productId)
    }

    private fun updateRating(productId: String, rating: Int) {
        try {
            ratings.addRating(productId, rating)
        } catch (e: Exception) {
            log.error("review saved but the rating of product {} was not updated", productId, e)
        }
    }

    companion object {
        private val log = LoggerFactory.getLogger(ReviewService::class.java)
        private val NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
    }
}
