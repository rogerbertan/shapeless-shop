package dev.rogerbertan.shapeless_shop.review.repository

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import kotlin.test.assertEquals

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class ReviewIndexesIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Autowired
    private lateinit var indexes: ReviewIndexes

    @BeforeEach
    fun setUp() {
        mongoTemplate.dropCollection(COLLECTION)
    }

    @Test
    fun `should create the unique productId and author index ignoring case and accents`() {
        // Act
        indexes.ensure()

        // Assert
        assertEquals(1, productAuthorIndexes(mongoTemplate).size)
    }

    @Test
    fun `should keep the same index when it runs again`() {
        // Arrange
        indexes.ensure()

        // Act
        indexes.ensure()

        // Assert
        assertEquals(1, productAuthorIndexes(mongoTemplate).size)
    }

    companion object {
        private const val COLLECTION = "reviews"

        fun productAuthorIndexes(mongoTemplate: MongoTemplate): List<Document> =
            mongoTemplate.getCollection(COLLECTION).listIndexes().toList()
                .filter { it.getString("name") == ReviewIndexes.PRODUCT_AUTHOR_INDEX }
                .filter { it.get("key", Document::class.java).keys.toList() == listOf("productId", "author") }
                .filter { it["unique"] == true }
                .filter {
                    val collation = it.get("collation", Document::class.java)
                    collation?.getString("locale") == "pt" && collation.getInteger("strength") == 1
                }
    }
}
