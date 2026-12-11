package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import io.restassured.response.Response
import org.bson.Document
import org.bson.types.ObjectId
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertIs

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class VariantControllerIT {

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @BeforeEach
    fun setUp() {
        RestAssured.port = port
        mongoTemplate.dropCollection(COLLECTION)
    }

    @Test
    fun `should respond 201 with the created variant and append it to the existing ones`() {
        // Arrange
        val existing = variant("CAM-AZ-M", 10, listOf(attr("cor", "azul")))
        val productId = insertProduct(attrs = listOf(attr("material", "algodão")), variants = listOf(existing))
        val body = """
            {
              "sku": "CAM-PT-G",
              "attrs": [{ "name": "cor", "value": "preto" }, { "name": "peso", "value": 180, "unit": "g" }],
              "stock": 4
            }
        """.trimIndent()

        // Act
        val response = postVariant(productId, body)

        // Assert
        response Then {
            statusCode(201)
            body("sku", equalTo("CAM-PT-G"))
            body("attrs.name", contains("cor", "peso"))
            body("stock", equalTo(4))
        }
        val product = storedProduct(productId)
        assertEquals("Camiseta Básica", product.getString("name"))
        assertEquals(listOf(attr("material", "algodão")), product.getList("attrs", Document::class.java))
        val variants = product.getList("variants", Document::class.java)
        assertEquals(listOf("CAM-AZ-M", "CAM-PT-G"), variants.map { it.getString("sku") })
        assertEquals(existing, variants[0])
        assertIs<Int>(variants[1]["stock"])
    }

    @Test
    fun `should add a variant without attributes to a product stored without the variants field`() {
        // Arrange
        val productId = insertProduct(variants = null)

        // Act
        val response = postVariant(productId, """{ "sku": "CAM-1", "stock": 1 }""")

        // Assert
        response Then { statusCode(201) }
        val variant = storedVariants(productId).single()
        assertEquals("CAM-1", variant.getString("sku"))
        assertEquals(emptyList<Any>(), variant["attrs"])
    }

    @Test
    fun `should respond 404 when adding a variant to a product that does not exist`() {
        // Arrange
        val missingId = ObjectId().toHexString()

        // Act
        val response = postVariant(missingId, """{ "sku": "CAM-1", "stock": 1 }""")

        // Assert
        response Then {
            statusCode(404)
            body("detail", containsString(missingId))
        }
    }

    @Test
    fun `should respond 409 and keep the product unchanged when the sku already exists`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 5)))

        // Act
        val response = postVariant(productId, """{ "sku": "CAM-1", "stock": 9 }""")

        // Assert
        response Then { statusCode(409) }
        assertEquals(listOf(variant("CAM-1", 5)), storedVariants(productId))
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidVariantBodies")
    fun `should respond 400 as problem detail and keep the product unchanged when the variant is invalid`(case: String, body: String) {
        // Arrange
        val productId = insertProduct(attrs = listOf(attr("material", "algodão")), variants = listOf(variant("CAM-1", 5)))

        // Act
        val response = postVariant(productId, body)

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
        }
        assertEquals(listOf(variant("CAM-1", 5)), storedVariants(productId))
    }

    @Test
    fun `should keep a single variant when the same sku is added concurrently`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val statuses = concurrently { postVariant(productId, """{ "sku": "CAM-1", "stock": 1 }""") }

        // Assert
        assertEquals(1, statuses.count { it == 201 })
        assertEquals(CONCURRENT_REQUESTS - 1, statuses.count { it == 409 })
        assertEquals(1, storedVariants(productId).count { it.getString("sku") == "CAM-1" })
    }

    @Test
    fun `should add the quantity to the stock and change nothing else`() {
        // Arrange
        val untouched = variant("CAM-AZ-M", 3, listOf(attr("cor", "azul")))
        val target = variant("CAM-PT-G", 10, listOf(attr("cor", "preto")))
        val productId = insertProduct(attrs = listOf(attr("material", "algodão")), variants = listOf(untouched, target))

        // Act
        val response = patchStock(productId, "CAM-PT-G", """{ "quantity": 5 }""")

        // Assert
        response Then {
            statusCode(200)
            body("sku", equalTo("CAM-PT-G"))
            body("attrs[0].value", equalTo("preto"))
            body("stock", equalTo(15))
        }
        val product = storedProduct(productId)
        assertEquals("Camiseta Básica", product.getString("name"))
        assertEquals(listOf(attr("material", "algodão")), product.getList("attrs", Document::class.java))
        assertEquals(
            listOf(untouched, variant("CAM-PT-G", 15, listOf(attr("cor", "preto")))),
            product.getList("variants", Document::class.java),
        )
    }

    @Test
    fun `should subtract the quantity down to zero`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 3)))

        // Act
        val response = patchStock(productId, "CAM-1", """{ "quantity": -3 }""")

        // Assert
        response Then {
            statusCode(200)
            body("stock", equalTo(0))
        }
        assertEquals(0, storedVariants(productId).single()["stock"])
    }

    @ParameterizedTest(name = "quantity {0}")
    @CsvSource("100, 200", "-100, 0")
    fun `should accept the quantity at the limits`(quantity: Int, expectedStock: Int) {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 100)))

        // Act
        val response = patchStock(productId, "CAM-1", """{ "quantity": $quantity }""")

        // Assert
        response Then { statusCode(200) }
        assertEquals(expectedStock, storedVariants(productId).single()["stock"])
    }

    @Test
    fun `should respond 409 and keep the stock when the subtraction would make it negative`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 2)))

        // Act
        val response = patchStock(productId, "CAM-1", """{ "quantity": -3 }""")

        // Assert
        response Then { statusCode(409) }
        assertEquals(2, storedVariants(productId).single()["stock"])
    }

    @Test
    fun `should respond 404 when adjusting the stock of a product that does not exist`() {
        // Arrange
        val missingId = ObjectId().toHexString()

        // Act
        val response = patchStock(missingId, "CAM-1", """{ "quantity": 1 }""")

        // Assert
        response Then {
            statusCode(404)
            body("detail", containsString(missingId))
        }
    }

    @Test
    fun `should respond 404 when the product has no variant with the sku`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 5)))

        // Act
        val response = patchStock(productId, "CAM-X", """{ "quantity": 1 }""")

        // Assert
        response Then {
            statusCode(404)
            body("detail", containsString("CAM-X"))
        }
        assertEquals(5, storedVariants(productId).single()["stock"])
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidStockBodies")
    fun `should respond 400 as problem detail and keep the stock when the quantity is invalid`(case: String, body: String) {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-1", 50)))

        // Act
        val response = patchStock(productId, "CAM-1", body)

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
        }
        assertEquals(50, storedVariants(productId).single()["stock"])
    }

    @Test
    fun `should never make the stock negative under concurrent subtractions`() {
        // Arrange
        val initialStock = CONCURRENT_REQUESTS / 2
        val productId = insertProduct(variants = listOf(variant("CAM-1", initialStock)))

        // Act
        val statuses = concurrently { patchStock(productId, "CAM-1", """{ "quantity": -1 }""") }

        // Assert
        assertEquals(initialStock, statuses.count { it == 200 })
        assertEquals(CONCURRENT_REQUESTS - initialStock, statuses.count { it == 409 })
        assertEquals(0, storedVariants(productId).single()["stock"])
    }

    private fun postVariant(productId: String, body: String): Response =
        Given {
            contentType(ContentType.JSON)
            body(body)
        } When {
            post("/api/v1/products/$productId/variants")
        }

    private fun patchStock(productId: String, sku: String, body: String): Response =
        Given {
            contentType(ContentType.JSON)
            body(body)
        } When {
            patch("/api/v1/products/$productId/variants/$sku/stock")
        }

    private fun concurrently(request: () -> Response): List<Int> {
        val executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS)
        val start = CountDownLatch(1)
        try {
            val futures = List(CONCURRENT_REQUESTS) {
                executor.submit<Int> {
                    start.await()
                    request().statusCode
                }
            }
            start.countDown()
            return futures.map { it.get(30, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun insertProduct(attrs: List<Document> = emptyList(), variants: List<Document>? = emptyList()): String {
        val id = ObjectId()
        val product = Document(mapOf("_id" to id, "type" to "camiseta", "name" to "Camiseta Básica", "attrs" to attrs))
        if (variants != null) product["variants"] = variants
        mongoTemplate.insert(product, COLLECTION)
        return id.toHexString()
    }

    private fun storedProduct(productId: String): Document =
        mongoTemplate.findById(ObjectId(productId), Document::class.java, COLLECTION)!!

    private fun storedVariants(productId: String): List<Document> =
        storedProduct(productId).getList("variants", Document::class.java)

    private fun variant(sku: String, stock: Int, attrs: List<Document> = emptyList()) =
        Document(mapOf("sku" to sku, "attrs" to attrs, "stock" to stock))

    private fun attr(name: String, value: Any) = Document(mapOf("name" to name, "value" to value))

    companion object {
        private const val COLLECTION = "products"
        private const val CONCURRENT_REQUESTS = 20

        @JvmStatic
        fun invalidVariantBodies(): List<Arguments> = listOf(
            Arguments.of("missing sku", """{ "stock": 1 }"""),
            Arguments.of("blank sku", """{ "sku": " ", "stock": 1 }"""),
            Arguments.of("missing stock", """{ "sku": "CAM-2" }"""),
            Arguments.of("negative stock", """{ "sku": "CAM-2", "stock": -1 }"""),
            Arguments.of("decimal stock", """{ "sku": "CAM-2", "stock": 1.5 }"""),
            Arguments.of("duplicate attribute names ignoring case", """{ "sku": "CAM-2", "stock": 1, "attrs": [{ "name": "cor", "value": "azul" }, { "name": "Cor", "value": "preto" }] }"""),
            Arguments.of("attribute repeating a product attribute name", """{ "sku": "CAM-2", "stock": 1, "attrs": [{ "name": "Material", "value": "poliéster" }] }"""),
            Arguments.of("unsupported attribute value", """{ "sku": "CAM-2", "stock": 1, "attrs": [{ "name": "estampa", "value": true }] }"""),
        )

        @JvmStatic
        fun invalidStockBodies(): List<Arguments> = listOf(
            Arguments.of("missing quantity", """{}"""),
            Arguments.of("null quantity", """{ "quantity": null }"""),
            Arguments.of("zero quantity", """{ "quantity": 0 }"""),
            Arguments.of("decimal quantity", """{ "quantity": 1.5 }"""),
            Arguments.of("quantity below -100", """{ "quantity": -101 }"""),
            Arguments.of("quantity above 100", """{ "quantity": 101 }"""),
        )
    }
}
