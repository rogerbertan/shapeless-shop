package dev.rogerbertan.shapeless_shop.product

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.product.repository.ProductIndexesIT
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
class ProductStartupIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Test
    fun `should create the attribute index when the application starts outside the dev profile`() {
        // Act
        val indexes = ProductIndexesIT.attrIndexes(mongoTemplate)

        // Assert
        assertEquals(1, indexes.size)
    }

    @Test
    fun `should not seed products outside the dev profile`() {
        // Act
        val count = mongoTemplate.getCollection("products").countDocuments()

        // Assert
        assertEquals(0, count)
    }
}
