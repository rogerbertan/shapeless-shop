package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.bigDecimalJson
import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Rating
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import io.restassured.response.Response
import org.bson.Document
import org.bson.types.Decimal128
import org.hamcrest.Matchers.comparesEqualTo
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.empty
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasKey
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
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
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ProductControllerIT {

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
    fun `should respond 201 with the saved product and its generated id`() {
        // Arrange
        val body = """
            {
              "type": "celular",
              "name": "Celular X",
              "attrs": [{ "name": "memória", "value": 128, "unit": "GB" }]
            }
        """.trimIndent()

        // Act
        val response = post(body)

        // Assert
        val id: String = response Then {
            statusCode(201)
            body("id", notNullValue())
            body("type", equalTo("celular"))
            body("name", equalTo("Celular X"))
            body("attrs[0].name", equalTo("memória"))
            body("attrs[0].value", equalTo(128))
            body("attrs[0].unit", equalTo("GB"))
        } Extract {
            path("id")
        }
        assertEquals(id, storedProducts().single()["_id"].toString())
    }

    @Test
    fun `should store products of different types in the same products collection`() {
        // Arrange
        val bodies = listOf(
            """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "memória", "value": 128, "unit": "GB" }] }""",
            """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "tamanho", "value": "M" }] }""",
            """{ "type": "livro", "name": "Livro", "attrs": [{ "name": "páginas", "value": 320 }] }""",
        )

        // Act
        val statuses = bodies.map { post(it).statusCode }

        // Assert
        assertEquals(listOf(201, 201, 201), statuses)
        assertEquals(setOf("celular", "camiseta", "livro"), storedProducts().map { it.getString("type") }.toSet())
    }

    @Test
    fun `should store integer value as Int32`() {
        // Arrange
        val body = """{ "type": "livro", "name": "Livro", "attrs": [{ "name": "páginas", "value": 320 }] }"""

        // Act
        val response = post(body)

        // Assert
        response Then { statusCode(201) }
        val value = storedAttrs().single()["value"]
        assertIs<Int>(value)
        assertEquals(320, value)
    }

    @Test
    fun `should store numeric text as string`() {
        // Arrange
        val body = """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "código", "value": "128" }] }"""

        // Act
        val response = post(body)

        // Assert
        response Then { statusCode(201) }
        assertEquals("128", storedAttrs().single()["value"])
    }

    @Test
    fun `should leave the unit field out of the stored document and the response when it is not provided`() {
        // Arrange
        val body = """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "cor", "value": "azul" }] }"""

        // Act
        val response = post(body)

        // Assert
        response Then {
            statusCode(201)
            body("attrs[0]", not(hasKey("unit")))
        }
        assertFalse(storedAttrs().single().containsKey("unit"))
    }

    @Test
    fun `should respond 201 with the variants as they were saved`() {
        // Arrange
        val body = """
            {
              "type": "camiseta",
              "name": "Camiseta Básica",
              "attrs": [{ "name": "material", "value": "algodão" }],
              "variants": [
                { "sku": "CAM-AZ-M", "attrs": [{ "name": "cor", "value": "azul" }], "stock": 10, "price": 49.90 },
                { "sku": "CAM-PT-G", "attrs": [{ "name": "peso", "value": 180, "unit": "g" }], "stock": 0, "price": 120.50 }
              ]
            }
        """.trimIndent()

        // Act
        val response = post(body)

        // Assert
        response Then {
            statusCode(201)
            body("variants.sku", contains("CAM-AZ-M", "CAM-PT-G"))
            body("variants[0].attrs[0].value", equalTo("azul"))
            body("variants.stock", contains(10, 0))
            body("variants[0].price", comparesEqualTo(BigDecimal("49.90")))
            body("variants[1].price", comparesEqualTo(BigDecimal("120.50")))
        }
        val variants = storedVariants()
        assertEquals(listOf("CAM-AZ-M", "CAM-PT-G"), variants.map { it.getString("sku") })
        assertEquals(listOf<Any>(10, 0), variants.map { it["stock"] })
        assertEquals(listOf<Any>(Decimal128(BigDecimal("49.90")), Decimal128(BigDecimal("120.50"))), variants.map { it["price"] })
        assertIs<Int>(variants[1].getList("attrs", Document::class.java).single()["value"])
    }

    @Test
    fun `should store an empty variant list when variants are not provided`() {
        // Arrange
        val body = """{ "type": "livro", "name": "Livro", "attrs": [] }"""

        // Act
        val response = post(body)

        // Assert
        response Then {
            statusCode(201)
            body("variants", empty<Any>())
        }
        assertEquals(emptyList<Any>(), storedProducts().single()["variants"])
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidBodies")
    fun `should respond 400 as problem detail and save nothing when the request is invalid`(case: String, body: String) {
        // Act
        val response = post(body)

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
            body("status", equalTo(400))
        }
        assertEquals(0, mongoTemplate.getCollection(COLLECTION).countDocuments())
    }

    @Test
    fun `should respond 200 with only the products whose attribute matches the filter`() {
        // Arrange
        insert(product("RAM 4", Attr(name = "ram", value = 4, unit = "GB")))
        insert(product("RAM 8", Attr(name = "ram", value = 8, unit = "GB")))
        insert(product("RAM 16", Attr(name = "ram", value = 16, unit = "GB")))
        insert(product("Livro", Attr(name = "páginas", value = 320)))

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("name", containsInAnyOrder("RAM 8", "RAM 16"))
        }
    }

    @Test
    fun `should respond with the products in the same format as the create endpoint`() {
        // Arrange
        insert(
            Product(
                type = "notebook",
                name = "Notebook",
                attrs = listOf(Attr(name = "ram", value = 16, unit = "GB"), Attr(name = "cor", value = "prata")),
                variants = listOf(Variant(sku = "NB-1", attrs = listOf(Attr(name = "teclado", value = "ABNT2")), stock = 3, price = BigDecimal("49.90"))),
            ),
        )

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "eq", "value" to "16"))

        // Assert
        response Then {
            statusCode(200)
            body("[0].id", notNullValue())
            body("[0].type", equalTo("notebook"))
            body("[0].name", equalTo("Notebook"))
            body("[0].attrs[0].name", equalTo("ram"))
            body("[0].attrs[0].value", equalTo(16))
            body("[0].attrs[0].unit", equalTo("GB"))
            body("[0].attrs[1]", not(hasKey("unit")))
            body("[0].variants[0].sku", equalTo("NB-1"))
            body("[0].variants[0].stock", equalTo(3))
        }
    }

    @Test
    fun `should respond 200 with an empty list when no product matches`() {
        // Arrange
        insert(product("RAM 4", Attr(name = "ram", value = 4, unit = "GB")))

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("", empty<Any>())
        }
    }

    @Test
    fun `should respond with every matching product without pagination`() {
        // Arrange
        mongoTemplate.insertAll((1..150).map { product("Celular $it", Attr(name = "ram", value = 8, unit = "GB")) })

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("", hasSize<Any>(150))
        }
    }

    @Test
    fun `should match the attribute name ignoring case through the endpoint`() {
        // Arrange
        insert(product("Notebook", Attr(name = "RAM", value = 16, unit = "GB")))

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("name", contains("Notebook"))
        }
    }

    @Test
    fun `should leave the rating out of the search response for a product without reviews`() {
        // Arrange
        insert(product("Celular", Attr(name = "ram", value = 8, unit = "GB")))

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("[0]", not(hasKey("rating")))
        }
    }

    @Test
    fun `should respond with the rating average and count but not its sum`() {
        // Arrange
        insert(
            Product(
                type = "celular",
                name = "Celular",
                attrs = listOf(Attr(name = "ram", value = 8, unit = "GB")),
                rating = Rating(avg = 4.3, count = 3, sum = 13),
            ),
        )

        // Act
        val response = search(mapOf("attr" to "ram", "op" to "gte", "value" to "8"))

        // Assert
        response Then {
            statusCode(200)
            body("[0].rating.avg", equalTo(4.3f))
            body("[0].rating.count", equalTo(3))
            body("[0].rating", not(hasKey("sum")))
        }
    }

    @Test
    fun `should ignore a rating sent when creating a product`() {
        // Arrange
        val body = """
            {
              "type": "celular",
              "name": "Celular X",
              "attrs": [{ "name": "ram", "value": 8, "unit": "GB" }],
              "rating": { "avg": 5, "count": 100 }
            }
        """.trimIndent()

        // Act
        val response = post(body)

        // Assert
        response Then {
            statusCode(201)
            body("", not(hasKey("rating")))
        }
        assertFalse(storedProducts().single().containsKey("rating"))
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidSearches")
    fun `should respond 400 as problem detail when the search is invalid`(case: String, params: Map<String, String>) {
        // Act
        val response = search(params)

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
            body("status", equalTo(400))
        }
    }

    private fun product(name: String, vararg attrs: Attr) = Product(type = "eletrônico", name = name, attrs = attrs.toList())

    private fun insert(product: Product) {
        mongoTemplate.insert(product)
    }

    private fun search(params: Map<String, String>): Response =
        Given {
            queryParams(params)
        } When {
            get("/api/v1/products")
        }

    private fun post(body: String): Response =
        Given {
            config(bigDecimalJson)
            contentType(ContentType.JSON)
            body(body)
        } When {
            post("/api/v1/products")
        }

    private fun storedProducts(): List<Document> = mongoTemplate.findAll(Document::class.java, COLLECTION)

    private fun storedAttrs(): List<Document> = storedProducts().single().getList("attrs", Document::class.java)

    private fun storedVariants(): List<Document> = storedProducts().single().getList("variants", Document::class.java)

    companion object {
        private const val COLLECTION = "products"

        @JvmStatic
        fun invalidSearches(): List<Arguments> = listOf(
            Arguments.of("missing attr", mapOf("op" to "gte", "value" to "8")),
            Arguments.of("missing op", mapOf("attr" to "ram", "value" to "8")),
            Arguments.of("missing value", mapOf("attr" to "ram", "op" to "gte")),
            Arguments.of("empty attr", mapOf("attr" to "", "op" to "gte", "value" to "8")),
            Arguments.of("blank attr", mapOf("attr" to "   ", "op" to "gte", "value" to "8")),
            Arguments.of("unknown op", mapOf("attr" to "ram", "op" to "foo", "value" to "8")),
            Arguments.of("text value", mapOf("attr" to "ram", "op" to "gte", "value" to "oito")),
            Arguments.of("decimal value", mapOf("attr" to "ram", "op" to "gte", "value" to "8.5")),
            Arguments.of("value above Int32", mapOf("attr" to "ram", "op" to "gte", "value" to "3000000000")),
            Arguments.of("value below Int32", mapOf("attr" to "ram", "op" to "gte", "value" to "-2147483649")),
        )

        @JvmStatic
        fun invalidBodies(): List<Arguments> = listOf(
            Arguments.of("missing type", """{ "name": "Celular", "attrs": [] }"""),
            Arguments.of("blank type", """{ "type": "  ", "name": "Celular", "attrs": [] }"""),
            Arguments.of("missing name", """{ "type": "celular", "attrs": [] }"""),
            Arguments.of("blank name", """{ "type": "celular", "name": "", "attrs": [] }"""),
            Arguments.of("attribute without name", """{ "type": "celular", "name": "Celular", "attrs": [{ "value": "preto" }] }"""),
            Arguments.of("attribute with blank name", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": " ", "value": "preto" }] }"""),
            Arguments.of("attribute without value", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "cor" }] }"""),
            Arguments.of("value null", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "cor", "value": null }] }"""),
            Arguments.of("boolean value", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "dual_chip", "value": true }] }"""),
            Arguments.of("decimal value", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "tela", "value": 6.1 }] }"""),
            Arguments.of("list value", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "cores", "value": [1] }] }"""),
            Arguments.of("object value", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "dim", "value": { "a": 1 } }] }"""),
            Arguments.of("integer above Int32", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "x", "value": 3000000000 }] }"""),
            Arguments.of("integer below Int32", """{ "type": "celular", "name": "Celular", "attrs": [{ "name": "x", "value": -2147483649 }] }"""),
            Arguments.of("duplicate names with different case", """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "cor", "value": "azul" }, { "name": "Cor", "value": "preto" }] }"""),
            Arguments.of("exactly duplicate names", """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "cor", "value": "azul" }, { "name": "cor", "value": "preto" }] }"""),
            Arguments.of("variant without sku", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "stock": 1, "price": 49.90 }] }"""),
            Arguments.of("variant with blank sku", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": " ", "stock": 1, "price": 49.90 }] }"""),
            Arguments.of("duplicate sku", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": 1, "price": 49.90 }, { "sku": "CAM-1", "stock": 2, "price": 49.90 }] }"""),
            Arguments.of("variant without stock", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "price": 49.90 }] }"""),
            Arguments.of("variant with null stock", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": null, "price": 49.90 }] }"""),
            Arguments.of("variant with negative stock", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": -1, "price": 49.90 }] }"""),
            Arguments.of("second variant without price", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": 1, "price": 49.90 }, { "sku": "CAM-2", "stock": 1 }] }"""),
            Arguments.of("variant with decimal stock", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": 1.5, "price": 49.90 }] }"""),
            Arguments.of("variant attributes with the same name ignoring case", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": 1, "price": 49.90, "attrs": [{ "name": "cor", "value": "azul" }, { "name": "Cor", "value": "preto" }] }] }"""),
            Arguments.of("variant attribute repeating a product attribute name", """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "cor", "value": "azul" }], "variants": [{ "sku": "CAM-1", "stock": 1, "price": 49.90, "attrs": [{ "name": "Cor", "value": "preto" }] }] }"""),
            Arguments.of("variant attribute with unsupported value", """{ "type": "camiseta", "name": "Camiseta", "variants": [{ "sku": "CAM-1", "stock": 1, "price": 49.90, "attrs": [{ "name": "estampa", "value": true }] }] }"""),
        )
    }
}
