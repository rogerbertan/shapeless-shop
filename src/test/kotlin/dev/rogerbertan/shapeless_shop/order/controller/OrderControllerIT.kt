package dev.rogerbertan.shapeless_shop.order.controller

import com.mongodb.client.model.CreateCollectionOptions
import com.mongodb.client.model.ValidationOptions
import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.bigDecimalJson
import dev.rogerbertan.shapeless_shop.concurrently
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import io.restassured.response.Response
import org.bson.Document
import org.bson.types.Decimal128
import org.bson.types.ObjectId
import org.hamcrest.Matchers.comparesEqualTo
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.data.mongodb.core.query.isEqualTo
import java.math.BigDecimal
import java.time.Instant
import java.util.Date
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class OrderControllerIT {

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @BeforeEach
    fun setUp() {
        RestAssured.port = port
        mongoTemplate.dropCollection(PRODUCTS)
        mongoTemplate.dropCollection(ORDERS)
        mongoTemplate.createCollection(ORDERS)
    }

    @Test
    fun `should respond 201 with the copied items, store the order and decrement the stocks`() {
        // Arrange
        val productId = insertProduct(name = "Camiseta Básica", variants = listOf(variant("CAM-P", "49.90", 10), variant("CAM-G", "54.90", 5)))
        val before = Instant.now().minusSeconds(1)

        // Act
        val response = postOrder(order(item(productId, "CAM-P", 2), item(productId, "CAM-G", 1)))

        // Assert
        val id: String = response Then {
            statusCode(201)
            body("items", hasSize<Any>(2))
            body("items[0].productId", equalTo(productId))
            body("items[0].productName", equalTo("Camiseta Básica"))
            body("items[0].sku", equalTo("CAM-P"))
            body("items[0].unitPrice", comparesEqualTo(BigDecimal("49.90")))
            body("items[0].quantity", equalTo(2))
            body("total", comparesEqualTo(BigDecimal("154.70")))
        } Extract {
            path("id")
        }
        val stored = storedOrders().single()
        assertEquals(id, stored["_id"].toString())
        val createdAt = stored.getDate("createdAt").toInstant()
        assertTrue(createdAt.isAfter(before) && !createdAt.isAfter(Instant.now()), "expected a server-set createdAt but got $createdAt")
        assertEquals(listOf(8, 4), storedStocks(productId))
    }

    @Test
    fun `should store the subtotals and the total as exact decimal128 values`() {
        // Arrange
        val shirt = insertProduct(name = "Camiseta", variants = listOf(variant("CAM-P", "19.90", 10)))
        val shoe = insertProduct(name = "Tênis", variants = listOf(variant("TEN-40", "100.00", 10)))

        // Act
        val response = postOrder(order(item(shirt, "CAM-P", 3), item(shoe, "TEN-40", 1)))

        // Assert
        response Then {
            statusCode(201)
            body("items[0].subtotal", comparesEqualTo(BigDecimal("59.70")))
            body("items[1].subtotal", comparesEqualTo(BigDecimal("100.00")))
            body("total", comparesEqualTo(BigDecimal("159.70")))
        }
        val stored = storedOrders().single()
        val subtotals = stored.getList("items", Document::class.java).map { it["subtotal"] }
        assertEquals(listOf<Any>(Decimal128(BigDecimal("59.70")), Decimal128(BigDecimal("100.00"))), subtotals)
        assertEquals(Decimal128(BigDecimal("159.70")), stored["total"])
    }

    @Test
    fun `should ignore the name, price, subtotal and total sent by the client`() {
        // Arrange
        val productId = insertProduct(name = "Camiseta Básica", variants = listOf(variant("CAM-P", "49.90", 10)))
        val body = """
            {
              "total": 1.00,
              "items": [{
                "productId": "$productId", "sku": "CAM-P", "quantity": 1,
                "productName": "Outro", "unitPrice": 1.00, "subtotal": 1.00
              }]
            }
        """.trimIndent()

        // Act
        val response = postOrder(body)

        // Assert
        response Then {
            statusCode(201)
            body("items[0].productName", equalTo("Camiseta Básica"))
            body("items[0].unitPrice", comparesEqualTo(BigDecimal("49.90")))
            body("items[0].subtotal", comparesEqualTo(BigDecimal("49.90")))
            body("total", comparesEqualTo(BigDecimal("49.90")))
        }
        assertEquals(Decimal128(BigDecimal("49.90")), storedOrders().single()["total"])
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidOrders")
    fun `should respond 400 as problem detail when the order is invalid`(case: String, template: String) {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-P", "49.90", 10), variant("CAM-G", "54.90", 10)))

        // Act
        val response = postOrder(template.replace("{id}", productId))

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
        }
        assertEquals(0, storedOrders().size)
        assertEquals(listOf(10, 10), storedStocks(productId))
    }

    @Test
    fun `should respond 404 as problem detail and keep every stock when the second item points to a missing product`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-P", "49.90", 10)))

        // Act
        val response = postOrder(order(item(productId, "CAM-P", 2), item(ObjectId().toHexString(), "CAM-P", 1)))

        // Assert
        response Then {
            statusCode(404)
            contentType("application/problem+json")
        }
        assertEquals(0, storedOrders().size)
        assertEquals(listOf(10), storedStocks(productId))
    }

    @Test
    fun `should respond 409 as problem detail and keep every stock when one item lacks stock`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-P", "49.90", 2), variant("CAM-G", "54.90", 10)))

        // Act
        val response = postOrder(order(item(productId, "CAM-G", 1), item(productId, "CAM-P", 3)))

        // Assert
        response Then {
            statusCode(409)
            contentType("application/problem+json")
        }
        assertEquals(0, storedOrders().size)
        assertEquals(listOf(2, 10), storedStocks(productId))
    }

    @Test
    fun `should keep every stock when saving the order fails`() {
        // Arrange
        val productId = insertProduct(variants = listOf(variant("CAM-P", "49.90", 10)))
        rejectEveryOrder()

        // Act
        val response = postOrder(order(item(productId, "CAM-P", 2)))

        // Assert
        response Then { statusCode(500) }
        assertEquals(0, storedOrders().size)
        assertEquals(listOf(10), storedStocks(productId))
    }

    @Test
    fun `should accept exactly as many orders as the stock allows when they arrive at once`() {
        // Arrange
        val initialStock = CONCURRENT_REQUESTS / 2
        val productId = insertProduct(variants = listOf(variant("CAM-P", "49.90", initialStock)))
        val body = order(item(productId, "CAM-P", 1))

        // Act
        val statuses = concurrently(CONCURRENT_REQUESTS) { postOrder(body).statusCode }

        // Assert
        assertEquals(initialStock, statuses.count { it == 201 }, "statuses: $statuses")
        assertEquals(CONCURRENT_REQUESTS - initialStock, statuses.count { it == 409 }, "statuses: $statuses")
        assertEquals(listOf(0), storedStocks(productId))
        assertEquals(initialStock, storedOrders().size)
    }

    @Test
    fun `should keep the copied name, price and total after the product changes`() {
        // Arrange
        val productId = insertProduct(name = "Camiseta Básica", variants = listOf(variant("CAM-P", "49.90", 10)))
        val orderId = createOrder(order(item(productId, "CAM-P", 2)))
        patchPrice(productId, "CAM-P", """{ "price": 39.90 }""") Then { statusCode(200) }
        mongoTemplate.updateFirst(byId(productId), Update().set("name", "Camiseta Nova"), PRODUCTS)

        // Act
        val response = getOrder(orderId)

        // Assert
        response Then {
            statusCode(200)
            body("items[0].productName", equalTo("Camiseta Básica"))
            body("items[0].unitPrice", comparesEqualTo(BigDecimal("49.90")))
            body("items[0].subtotal", comparesEqualTo(BigDecimal("99.80")))
            body("total", comparesEqualTo(BigDecimal("99.80")))
        }
    }

    @Test
    fun `should return the order with all its data after the product is deleted`() {
        // Arrange
        val productId = insertProduct(name = "Camiseta Básica", variants = listOf(variant("CAM-P", "49.90", 10)))
        val orderId = createOrder(order(item(productId, "CAM-P", 2)))
        mongoTemplate.remove(byId(productId), PRODUCTS)

        // Act
        val response = getOrder(orderId)

        // Assert
        response Then {
            statusCode(200)
            body("id", equalTo(orderId))
            body("items[0].productId", equalTo(productId))
            body("items[0].productName", equalTo("Camiseta Básica"))
            body("items[0].sku", equalTo("CAM-P"))
            body("items[0].unitPrice", comparesEqualTo(BigDecimal("49.90")))
            body("items[0].quantity", equalTo(2))
            body("items[0].subtotal", comparesEqualTo(BigDecimal("99.80")))
            body("total", comparesEqualTo(BigDecimal("99.80")))
            body("createdAt", notNullValue())
        }
    }

    @Test
    fun `should respond 404 as problem detail when the order does not exist`() {
        // Arrange
        val missingId = ObjectId().toHexString()

        // Act
        val response = getOrder(missingId)

        // Assert
        response Then {
            statusCode(404)
            contentType("application/problem+json")
        }
    }

    @Test
    fun `should list the orders newest first`() {
        // Arrange
        val oldest = insertOrder(Instant.parse("2026-12-14T10:00:00Z"))
        val newest = insertOrder(Instant.parse("2026-12-16T10:00:00Z"))
        val middle = insertOrder(Instant.parse("2026-12-15T10:00:00Z"))

        // Act
        val response = listOrders()

        // Assert
        response Then {
            statusCode(200)
            body("id", contains(newest, middle, oldest))
        }
    }

    private fun createOrder(body: String): String =
        postOrder(body) Then { statusCode(201) } Extract { path("id") }

    private fun postOrder(body: String): Response =
        Given {
            config(bigDecimalJson)
            contentType(ContentType.JSON)
            body(body)
        } When {
            post("/api/v1/orders")
        }

    private fun getOrder(orderId: String): Response =
        Given {
            config(bigDecimalJson)
        } When {
            get("/api/v1/orders/$orderId")
        }

    private fun listOrders(): Response =
        Given {
            config(bigDecimalJson)
        } When {
            get("/api/v1/orders")
        }

    private fun patchPrice(productId: String, sku: String, body: String): Response =
        Given {
            contentType(ContentType.JSON)
            body(body)
        } When {
            patch("/api/v1/products/$productId/variants/$sku/price")
        }

    private fun rejectEveryOrder() {
        mongoTemplate.dropCollection(ORDERS)
        val validator = Document("\$jsonSchema", Document("required", listOf("neverPresent")))
        mongoTemplate.db.createCollection(ORDERS, CreateCollectionOptions().validationOptions(ValidationOptions().validator(validator)))
    }

    private fun insertProduct(name: String = "Camiseta Básica", variants: List<Document>): String {
        val id = ObjectId()
        val product = Document(mapOf("_id" to id, "type" to "camiseta", "name" to name, "attrs" to emptyList<Document>(), "variants" to variants))
        mongoTemplate.insert(product, PRODUCTS)
        return id.toHexString()
    }

    private fun insertOrder(createdAt: Instant): String {
        val id = ObjectId()
        val item = Document(
            mapOf(
                "productId" to ObjectId().toHexString(),
                "productName" to "Camiseta",
                "sku" to "CAM-P",
                "unitPrice" to Decimal128(BigDecimal("49.90")),
                "quantity" to 1,
                "subtotal" to Decimal128(BigDecimal("49.90")),
            ),
        )
        val order = Document(
            mapOf("_id" to id, "items" to listOf(item), "total" to Decimal128(BigDecimal("49.90")), "createdAt" to Date.from(createdAt)),
        )
        mongoTemplate.insert(order, ORDERS)
        return id.toHexString()
    }

    private fun byId(productId: String) = Query(Criteria.where("_id").isEqualTo(ObjectId(productId)))

    private fun storedOrders(): List<Document> = mongoTemplate.findAll(Document::class.java, ORDERS)

    private fun storedStocks(productId: String): List<Any?> =
        mongoTemplate.findById(ObjectId(productId), Document::class.java, PRODUCTS)!!
            .getList("variants", Document::class.java)
            .map { it["stock"] }

    private fun variant(sku: String, price: String, stock: Int) =
        Document(mapOf("sku" to sku, "attrs" to emptyList<Document>(), "stock" to stock, "price" to Decimal128(BigDecimal(price))))

    private fun item(productId: String, sku: String, quantity: Int) =
        """{ "productId": "$productId", "sku": "$sku", "quantity": $quantity }"""

    private fun order(vararg items: String) = """{ "items": [${items.joinToString()}] }"""

    companion object {
        private const val PRODUCTS = "products"
        private const val ORDERS = "orders"
        private const val CONCURRENT_REQUESTS = 10

        @JvmStatic
        fun invalidOrders(): List<Arguments> = listOf(
            Arguments.of("empty items", """{ "items": [] }"""),
            Arguments.of("item with blank sku", """{ "items": [{ "productId": "{id}", "sku": "", "quantity": 1 }] }"""),
            Arguments.of("item with zero quantity", """{ "items": [{ "productId": "{id}", "sku": "CAM-P", "quantity": 0 }] }"""),
            Arguments.of(
                "same product and sku in two items",
                """{ "items": [{ "productId": "{id}", "sku": "CAM-P", "quantity": 1 }, { "productId": "{id}", "sku": "CAM-G", "quantity": 1 }, { "productId": "{id}", "sku": "CAM-P", "quantity": 2 }] }""",
            ),
        )
    }
}
