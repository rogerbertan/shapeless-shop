package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import org.bson.Document
import org.junit.jupiter.api.Assertions.assertTimeout
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.isEqualTo
import org.springframework.test.context.ActiveProfiles
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest
@ActiveProfiles("dev")
class ProductSeederIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Autowired
    private lateinit var seeder: ProductSeeder

    @BeforeEach
    fun setUp() {
        mongoTemplate.dropCollection(COLLECTION)
    }

    @Test
    fun `should seed the three examples when the collection is empty`() {
        // Act
        runSeeder()

        // Assert
        assertTrue(storedNames().containsAll(EXAMPLES), "missing examples: ${EXAMPLES - storedNames().toSet()}")
    }

    @Test
    fun `should seed the bulk load along with the three examples`() {
        // Act
        runSeeder()

        // Assert
        assertEquals(3L + ProductSeeder.BULK_SIZE, storedCount())
    }

    @Test
    fun `should not duplicate anything when it runs again`() {
        // Arrange
        runSeeder()

        // Act
        runSeeder()

        // Assert
        assertEquals(3L + ProductSeeder.BULK_SIZE, storedCount())
    }

    @Test
    fun `should not seed when the collection already has a document`() {
        // Arrange
        mongoTemplate.insert(Document(mapOf("type" to "caneca", "name" to "Caneca", "attrs" to emptyList<Any>())), COLLECTION)

        // Act
        runSeeder()

        // Assert
        assertEquals(listOf("Caneca"), storedNames())
    }

    @Test
    fun `should seed the t-shirt with at least two variants`() {
        // Act
        runSeeder()

        // Assert
        val tshirt = mongoTemplate.findOne(nameQuery("Camiseta Básica"), Document::class.java, COLLECTION)!!
        val variants = tshirt.getList("variants", Document::class.java).orEmpty()
        assertTrue(variants.size >= 2, "expected at least two variants but got ${variants.size}")
    }

    @Test
    fun `should seed in at most 30 seconds`() {
        // Act
        assertTimeout(Duration.ofSeconds(30)) { runSeeder() }

        // Assert
        assertEquals(3L + ProductSeeder.BULK_SIZE, storedCount())
    }

    private fun runSeeder() = seeder.run(DefaultApplicationArguments())

    private fun storedCount(): Long = mongoTemplate.getCollection(COLLECTION).countDocuments()

    private fun storedNames(): List<String> =
        mongoTemplate.getCollection(COLLECTION).distinct("name", String::class.java).toList()

    private fun nameQuery(name: String) = Query(Criteria.where("name").isEqualTo(name))

    companion object {
        private const val COLLECTION = "products"
        private val EXAMPLES = listOf("Celular X", "Camiseta Básica", "Dom Casmurro")
    }
}
