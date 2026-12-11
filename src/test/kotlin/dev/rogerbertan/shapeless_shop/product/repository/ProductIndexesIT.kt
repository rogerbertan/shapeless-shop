package dev.rogerbertan.shapeless_shop.product.repository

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
class ProductIndexesIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Autowired
    private lateinit var indexes: ProductIndexes

    @BeforeEach
    fun setUp() {
        mongoTemplate.dropCollection(COLLECTION)
    }

    @Test
    fun `should create an index on attribute name and value`() {
        // Act
        indexes.ensure()

        // Assert
        assertEquals(1, attrIndexes(mongoTemplate).size)
    }

    @Test
    fun `should keep a single index when it runs again`() {
        // Arrange
        indexes.ensure()

        // Act
        indexes.ensure()

        // Assert
        assertEquals(1, attrIndexes(mongoTemplate).size)
    }

    companion object {
        private const val COLLECTION = "products"

        fun attrIndexes(mongoTemplate: MongoTemplate): List<Document> =
            mongoTemplate.getCollection(COLLECTION).listIndexes().toList()
                .filter { it.get("key", Document::class.java).keys.toList() == listOf("attrs.name", "attrs.value") }
                .filter { it.getString("name") == "attrs_name_value" }
                .filter {
                    val collation = it.get("collation", Document::class.java)
                    collation?.getString("locale") == "pt" && collation.getInteger("strength") == 2
                }
    }
}
