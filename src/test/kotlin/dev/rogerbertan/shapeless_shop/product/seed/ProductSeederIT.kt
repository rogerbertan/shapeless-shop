package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import org.bson.Document
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.test.context.ActiveProfiles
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
        assertEquals(listOf("camiseta", "celular", "livro"), storedTypes().sorted())
    }

    @Test
    fun `should not duplicate the examples when it runs again`() {
        // Arrange
        runSeeder()

        // Act
        runSeeder()

        // Assert
        assertEquals(3, storedTypes().size)
    }

    @Test
    fun `should not seed when the collection already has a document`() {
        // Arrange
        mongoTemplate.insert(Document(mapOf("type" to "caneca", "name" to "Caneca", "attrs" to emptyList<Any>())), COLLECTION)

        // Act
        runSeeder()

        // Assert
        assertEquals(listOf("caneca"), storedTypes())
    }

    @Test
    fun `should seed the t-shirt with at least two variants`() {
        // Act
        runSeeder()

        // Assert
        val tshirt = mongoTemplate.findAll(Document::class.java, COLLECTION).single { it.getString("type") == "camiseta" }
        val variants = tshirt.getList("variants", Document::class.java).orEmpty()
        assertTrue(variants.size >= 2, "expected at least two variants but got ${variants.size}")
    }

    private fun runSeeder() = seeder.run(DefaultApplicationArguments())

    private fun storedTypes(): List<String> =
        mongoTemplate.findAll(Document::class.java, COLLECTION).map { it.getString("type") }

    companion object {
        private const val COLLECTION = "products"
    }
}
