package dev.rogerbertan.shapeless_shop.review.service

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRatingRepository
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.review.domain.Review
import dev.rogerbertan.shapeless_shop.review.exception.DuplicateReviewException
import dev.rogerbertan.shapeless_shop.review.repository.ReviewRepository
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import org.springframework.dao.DuplicateKeyException
import org.springframework.data.domain.Sort
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ReviewServiceTest {

    private lateinit var products: ProductRepository
    private lateinit var reviews: ReviewRepository
    private lateinit var ratings: ProductRatingRepository
    private lateinit var service: ReviewService
    private lateinit var appender: ListAppender<ILoggingEvent>
    private val rootLogger = LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME) as Logger

    @BeforeEach
    fun setUp() {
        products = mockk()
        reviews = mockk()
        ratings = mockk()
        service = ReviewService(products, reviews, ratings)
        appender = ListAppender()
        appender.start()
        rootLogger.addAppender(appender)
    }

    @AfterEach
    fun tearDown() {
        rootLogger.detachAppender(appender)
        appender.stop()
    }

    @Test
    fun `should save the review with the trimmed author and a creation time in milliseconds, then add its rating to the product`() {
        // Arrange
        val saved = slot<Review>()
        every { products.existsById(PRODUCT_ID) } returns true
        every { reviews.insert(capture(saved)) } answers { saved.captured }
        every { ratings.addRating(PRODUCT_ID, 4) } just Runs
        val before = Instant.now().truncatedTo(ChronoUnit.MILLIS)

        // Act
        val result = service.create(PRODUCT_ID, "  Aná ", 4, "Great shirt")

        // Assert
        val after = Instant.now()
        assertEquals(saved.captured, result)
        assertEquals(PRODUCT_ID, result.productId)
        assertEquals("Aná", result.author)
        assertEquals(4, result.rating)
        assertEquals("Great shirt", result.comment)
        assertEquals(true, result.createdAt in before..after)
        assertEquals(result.createdAt.truncatedTo(ChronoUnit.MILLIS), result.createdAt)
        verifyOrder {
            reviews.insert(any<Review>())
            ratings.addRating(PRODUCT_ID, 4)
        }
    }

    @Test
    fun `should throw product not found and save nothing when the product does not exist`() {
        // Arrange
        every { products.existsById(PRODUCT_ID) } returns false

        // Act
        val result = runCatching { service.create(PRODUCT_ID, "ana", 4, null) }

        // Assert
        assertIs<ProductNotFoundException>(result.exceptionOrNull())
        verify(exactly = 0) { reviews.insert(any<Review>()) }
        verify(exactly = 0) { ratings.addRating(any(), any()) }
    }

    @Test
    fun `should throw duplicate review and leave the rating untouched when saving hits a duplicate key`() {
        // Arrange
        every { products.existsById(PRODUCT_ID) } returns true
        every { reviews.insert(any<Review>()) } throws DuplicateKeyException("duplicate key")

        // Act
        val result = runCatching { service.create(PRODUCT_ID, "ana", 4, null) }

        // Assert
        assertIs<DuplicateReviewException>(result.exceptionOrNull())
        verify(exactly = 0) { ratings.addRating(any(), any()) }
    }

    @Test
    fun `should return the saved review and log the error when the rating update fails`() {
        // Arrange
        val saved = slot<Review>()
        every { products.existsById(PRODUCT_ID) } returns true
        every { reviews.insert(capture(saved)) } answers { saved.captured }
        every { ratings.addRating(PRODUCT_ID, 4) } throws RuntimeException("mongo is down")

        // Act
        val result = service.create(PRODUCT_ID, "ana", 4, null)

        // Assert
        assertEquals(saved.captured, result)
        assertEquals(1, appender.list.count { it.level == Level.ERROR })
    }

    @Test
    fun `should list the reviews of an existing product newest first`() {
        // Arrange
        val newer = review("bia", Instant.parse("2026-01-02T00:00:00Z"))
        val older = review("ana", Instant.parse("2026-01-01T00:00:00Z"))
        val newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        every { products.existsById(PRODUCT_ID) } returns true
        every { reviews.findByProductId(PRODUCT_ID, newestFirst) } returns listOf(newer, older)

        // Act
        val result = service.list(PRODUCT_ID)

        // Assert
        assertEquals(listOf(newer, older), result)
    }

    @Test
    fun `should throw product not found when listing the reviews of a missing product`() {
        // Arrange
        every { products.existsById(PRODUCT_ID) } returns false

        // Act
        val result = runCatching { service.list(PRODUCT_ID) }

        // Assert
        assertIs<ProductNotFoundException>(result.exceptionOrNull())
        verify(exactly = 0) { reviews.findByProductId(any(), any()) }
    }

    private fun review(author: String, createdAt: Instant) = Review(
        id = "review-$author",
        productId = PRODUCT_ID,
        author = author,
        rating = 4,
        createdAt = createdAt,
    )

    companion object {
        private const val PRODUCT_ID = "product-1"
    }
}
