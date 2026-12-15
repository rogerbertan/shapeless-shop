package dev.rogerbertan.shapeless_shop.review

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.review.repository.ReviewIndexesIT
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.test.context.ActiveProfiles
import kotlin.test.assertEquals

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@ActiveProfiles("prod")
class ReviewStartupIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Test
    fun `should create the review index when the application starts`() {
        // Act
        val indexes = ReviewIndexesIT.productAuthorIndexes(mongoTemplate)

        // Assert
        assertEquals(1, indexes.size)
    }
}
