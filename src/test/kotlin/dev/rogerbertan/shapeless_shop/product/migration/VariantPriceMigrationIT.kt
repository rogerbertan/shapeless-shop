package dev.rogerbertan.shapeless_shop.product.migration

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import org.bson.Document
import org.bson.types.Decimal128
import org.bson.types.ObjectId
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@ActiveProfiles("prod")
class VariantPriceMigrationIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Autowired
    private lateinit var migration: VariantPriceMigration

    @BeforeEach
    fun setUp() {
        mongoTemplate.dropCollection(COLLECTION)
    }

    @Test
    fun `should fill the price of every variant without one and keep the prices that exist`() {
        // Arrange
        val priced = variant("CAM-2", Decimal128(BigDecimal("49.90")))
        val productId = insertProduct(listOf(variant("CAM-1"), priced))
        val withoutVariants = insertProduct(null)

        // Act
        runMigration()

        // Assert
        val variants = storedVariants(productId)
        val generated = assertIs<Decimal128>(variants[0]["price"]).bigDecimalValue()
        assertTrue(generated > BigDecimal.ZERO, "expected a positive price but got $generated")
        assertTrue(generated.stripTrailingZeros().scale() <= 2, "expected at most two decimals but got $generated")
        assertEquals("CAM-1", variants[0].getString("sku"))
        assertEquals(3, variants[0]["stock"])
        assertEquals(priced, variants[1])
        assertFalse(storedProduct(withoutVariants).containsKey("variants"))
    }

    @Test
    fun `should change nothing when it runs again`() {
        // Arrange
        val productId = insertProduct(listOf(variant("CAM-1"), variant("CAM-2")))
        runMigration()
        val afterFirstRun = storedProduct(productId)

        // Act
        runMigration()

        // Assert
        assertEquals(afterFirstRun, storedProduct(productId))
    }

    private fun runMigration() = migration.run(DefaultApplicationArguments())

    private fun insertProduct(variants: List<Document>?): String {
        val id = ObjectId()
        val product = Document(mapOf("_id" to id, "type" to "camiseta", "name" to "Camiseta Básica", "attrs" to emptyList<Document>()))
        if (variants != null) product["variants"] = variants
        mongoTemplate.insert(product, COLLECTION)
        return id.toHexString()
    }

    private fun storedProduct(productId: String): Document =
        mongoTemplate.findById(ObjectId(productId), Document::class.java, COLLECTION)!!

    private fun storedVariants(productId: String): List<Document> =
        storedProduct(productId).getList("variants", Document::class.java)

    private fun variant(sku: String, price: Decimal128? = null): Document {
        val variant = Document(mapOf("sku" to sku, "attrs" to emptyList<Document>(), "stock" to 3))
        if (price != null) variant["price"] = price
        return variant
    }

    companion object {
        private const val COLLECTION = "products"
    }
}
