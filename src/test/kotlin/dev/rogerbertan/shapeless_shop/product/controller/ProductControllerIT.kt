package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import io.restassured.response.Response
import org.bson.Document
import org.hamcrest.Matchers.equalTo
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
    fun `should not write the unit field when it is not provided`() {
        // Arrange
        val body = """{ "type": "camiseta", "name": "Camiseta", "attrs": [{ "name": "cor", "value": "azul" }] }"""

        // Act
        val response = post(body)

        // Assert
        response Then { statusCode(201) }
        assertFalse(storedAttrs().single().containsKey("unit"))
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidBodies")
    fun `should respond 400 and save nothing when the request is invalid`(case: String, body: String) {
        // Act
        val response = post(body)

        // Assert
        response Then { statusCode(400) }
        assertEquals(0, mongoTemplate.getCollection(COLLECTION).countDocuments())
    }

    private fun post(body: String): Response =
        Given {
            contentType(ContentType.JSON)
            body(body)
        } When {
            post("/api/v1/products")
        }

    private fun storedProducts(): List<Document> = mongoTemplate.findAll(Document::class.java, COLLECTION)

    private fun storedAttrs(): List<Document> = storedProducts().single().getList("attrs", Document::class.java)

    companion object {
        private const val COLLECTION = "products"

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
        )
    }
}
