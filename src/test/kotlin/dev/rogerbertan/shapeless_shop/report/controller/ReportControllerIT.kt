package dev.rogerbertan.shapeless_shop.report.controller

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.bigDecimalJson
import io.restassured.RestAssured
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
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

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ReportControllerIT {

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @BeforeEach
    fun setUp() {
        RestAssured.port = port
        mongoTemplate.dropCollection(PRODUCTS)
        mongoTemplate.dropCollection(ORDERS)
    }

    @Test
    fun `should average the variants of each product first and then the products of the type`() {
        // Arrange
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-P", "10.00"), variant("CAM-G", "20.00")))
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-U", "40.00")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].type", equalTo("Camiseta"))
            body("[0].averagePrice", comparesEqualTo(BigDecimal("27.50")))
            body("[0].productCount", equalTo(2))
        }
    }

    @Test
    fun `should include variants without stock in the product price`() {
        // Arrange
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-P", "100.00", stock = 0), variant("CAM-G", "50.00", stock = 5)))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("[0].averagePrice", comparesEqualTo(BigDecimal("75.00")))
        }
    }

    @Test
    fun `should leave out a type whose products have no variants`() {
        // Arrange
        insertProduct(type = "livro", variants = emptyList())
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-P", "49.90")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("type", contains("Camiseta"))
        }
    }

    @Test
    fun `should leave products without variants out of the average and the count`() {
        // Arrange
        insertProduct(type = "caneca", variants = emptyList())
        insertProduct(type = "caneca", variants = listOf(variant("CAN-U", "30.00")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].type", equalTo("Caneca"))
            body("[0].averagePrice", comparesEqualTo(BigDecimal("30.00")))
            body("[0].productCount", equalTo(1))
        }
    }

    @Test
    fun `should round the average price to 2 places after both averages`() {
        // Arrange
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-A", "10.00")))
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-B", "10.00")))
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-C", "10.01")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        val averagePrice: BigDecimal = response Then {
            statusCode(200)
        } Extract {
            path("[0].averagePrice")
        }
        assertEquals(BigDecimal("10.00"), averagePrice)
    }

    @Test
    fun `should group types ignoring case and return them capitalized`() {
        // Arrange
        insertProduct(type = "camiseta", variants = listOf(variant("CAM-A", "10.00")))
        insertProduct(type = "Camiseta", variants = listOf(variant("CAM-B", "20.00")))
        insertProduct(type = "CAMISETA", variants = listOf(variant("CAM-C", "30.00")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].type", equalTo("Camiseta"))
            body("[0].averagePrice", comparesEqualTo(BigDecimal("20.00")))
            body("[0].productCount", equalTo(3))
        }
    }

    @Test
    fun `should group accented types ignoring case`() {
        // Arrange
        insertProduct(type = "água", variants = listOf(variant("AGU-A", "2.00")))
        insertProduct(type = "ÁGUA", variants = listOf(variant("AGU-B", "4.00")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].type", equalTo("Água"))
            body("[0].averagePrice", comparesEqualTo(BigDecimal("3.00")))
            body("[0].productCount", equalTo(2))
        }
    }

    @Test
    fun `should sort the types alphabetically`() {
        // Arrange
        insertProduct(type = "celular", variants = listOf(variant("CEL-U", "999.90")))
        insertProduct(type = "livro", variants = listOf(variant("LIV-U", "59.90")))
        insertProduct(type = "caneca", variants = listOf(variant("CAN-U", "29.90")))

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("type", contains("Caneca", "Celular", "Livro"))
        }
    }

    @Test
    fun `should respond 200 with an empty list when no product has variants`() {
        // Arrange
        insertProduct(type = "livro", variants = emptyList())

        // Act
        val response = getAveragePriceByType()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(0))
        }
    }

    @Test
    fun `should sum units, revenue and distinct orders across the skus of the product`() {
        // Arrange
        val now = Instant.now()
        insertOrder(now.minusSeconds(60), item(P1, "Camiseta", "CAM-AZ-M", "50.00", 2), item(P1, "Camiseta", "CAM-VM-G", "55.00", 1))
        insertOrder(now, item(P1, "Camiseta", "CAM-AZ-M", "50.00", 3))

        // Act
        val response = getSalesByProduct()

        // Assert
        val revenue: BigDecimal = response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].productId", equalTo(P1))
            body("[0].productName", equalTo("Camiseta"))
            body("[0].unitsSold", equalTo(6))
            body("[0].orderCount", equalTo(2))
        } Extract {
            path("[0].revenue")
        }
        assertEquals(BigDecimal("305.00"), revenue)
    }

    @Test
    fun `should report the prices paid even after the product price and name change`() {
        // Arrange
        val productId = insertProduct(type = "camiseta", name = "Camiseta Básica", variants = listOf(variant("CAM-P", "50.00")))
        insertOrder(Instant.now(), item(productId, "Camiseta Básica", "CAM-P", "50.00", 2))
        mongoTemplate.updateFirst(
            byId(productId),
            Update().set("name", "Camiseta Premium").set("variants.0.price", Decimal128(BigDecimal("80.00"))),
            PRODUCTS,
        )

        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("[0].productName", equalTo("Camiseta Básica"))
            body("[0].revenue", comparesEqualTo(BigDecimal("100.00")))
        }
    }

    @Test
    fun `should keep a deleted product in the sales report`() {
        // Arrange
        val productId = insertProduct(type = "camiseta", variants = listOf(variant("CAM-P", "49.90")))
        insertOrder(Instant.now(), item(productId, "Camiseta Básica", "CAM-P", "49.90", 1))
        mongoTemplate.remove(byId(productId), PRODUCTS)

        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].productId", equalTo(productId))
            body("[0].productName", equalTo("Camiseta Básica"))
            body("[0].unitsSold", equalTo(1))
            body("[0].revenue", comparesEqualTo(BigDecimal("49.90")))
        }
    }

    @Test
    fun `should use the product name from the most recent order`() {
        // Arrange
        val now = Instant.now()
        insertOrder(now, item(P1, "Camiseta Básica Azul", "CAM-P", "49.90", 1))
        insertOrder(now.minusSeconds(3600), item(P1, "Camiseta Azul", "CAM-P", "49.90", 1))

        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(1))
            body("[0].productName", equalTo("Camiseta Básica Azul"))
        }
    }

    @Test
    fun `should use the product name from the newest order id when orders share the creation time`() {
        // Arrange
        val now = Instant.now()
        val olderId = ObjectId()
        val newerId = ObjectId()
        insertOrder(now, item(P1, "Camiseta Azul", "CAM-P", "49.90", 1), id = olderId)
        insertOrder(now, item(P1, "Camiseta Básica Azul", "CAM-P", "49.90", 1), id = newerId)

        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("[0].productName", equalTo("Camiseta Básica Azul"))
        }
    }

    @Test
    fun `should sort by units sold descending and then by product id`() {
        // Arrange
        val now = Instant.now()
        insertOrder(now, item(P3, "Livro", "LIV-U", "59.90", 5))
        insertOrder(now, item(P1, "Camiseta", "CAM-P", "49.90", 5))
        insertOrder(now, item(P2, "Caneca", "CAN-U", "29.90", 8))

        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("productId", contains(P2, P1, P3))
        }
    }

    @Test
    fun `should respond 200 with an empty list when there are no orders`() {
        // Act
        val response = getSalesByProduct()

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(0))
        }
    }

    private fun getAveragePriceByType(): Response =
        Given {
            config(bigDecimalJson)
        } When {
            get("/api/v1/reports/average-price-by-type")
        }

    private fun getSalesByProduct(): Response =
        Given {
            config(bigDecimalJson)
        } When {
            get("/api/v1/reports/sales-by-product")
        }

    private fun insertProduct(type: String, name: String = "Produto", variants: List<Document>): String {
        val id = ObjectId()
        val product = Document(mapOf("_id" to id, "type" to type, "name" to name, "attrs" to emptyList<Document>(), "variants" to variants))
        mongoTemplate.insert(product, PRODUCTS)
        return id.toHexString()
    }

    private fun insertOrder(createdAt: Instant, vararg items: Document, id: ObjectId = ObjectId()): String {
        val total = items.map { (it["subtotal"] as Decimal128).bigDecimalValue() }.reduce(BigDecimal::add)
        val order = Document(
            mapOf("_id" to id, "items" to items.toList(), "total" to Decimal128(total), "createdAt" to Date.from(createdAt)),
        )
        mongoTemplate.insert(order, ORDERS)
        return id.toHexString()
    }

    private fun item(productId: String, productName: String, sku: String, unitPrice: String, quantity: Int): Document {
        val price = BigDecimal(unitPrice)
        return Document(
            mapOf(
                "productId" to productId,
                "productName" to productName,
                "sku" to sku,
                "unitPrice" to Decimal128(price),
                "quantity" to quantity,
                "subtotal" to Decimal128(price.multiply(BigDecimal(quantity))),
            ),
        )
    }

    private fun variant(sku: String, price: String, stock: Int = 10) =
        Document(mapOf("sku" to sku, "attrs" to emptyList<Document>(), "stock" to stock, "price" to Decimal128(BigDecimal(price))))

    private fun byId(productId: String) = Query(Criteria.where("_id").isEqualTo(ObjectId(productId)))

    companion object {
        private const val PRODUCTS = "products"
        private const val ORDERS = "orders"
        private const val P1 = "product-1"
        private const val P2 = "product-2"
        private const val P3 = "product-3"
    }
}
