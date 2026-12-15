package dev.rogerbertan.shapeless_shop.review.controller

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.concurrently
import io.restassured.RestAssured
import io.restassured.http.ContentType
import io.restassured.module.kotlin.extensions.Extract
import io.restassured.module.kotlin.extensions.Given
import io.restassured.module.kotlin.extensions.Then
import io.restassured.module.kotlin.extensions.When
import io.restassured.response.Response
import org.bson.Document
import org.bson.types.ObjectId
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import java.time.Instant
import java.util.Date
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class ReviewControllerIT {

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @BeforeEach
    fun setUp() {
        RestAssured.port = port
        mongoTemplate.dropCollection(PRODUCTS)
        mongoTemplate.getCollection(REVIEWS).deleteMany(Document())
    }

    @Test
    fun `should respond 201 with the created review and store it in the reviews collection`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = postReview(productId, """{ "author": "ana", "rating": 4, "comment": "Great shirt" }""")

        // Assert
        val id: String = response Then {
            statusCode(201)
            body("id", notNullValue())
            body("productId", equalTo(productId))
            body("author", equalTo("ana"))
            body("rating", equalTo(4))
            body("comment", equalTo("Great shirt"))
            body("createdAt", notNullValue())
        } Extract {
            path("id")
        }
        val stored = storedReviews().single()
        assertEquals(id, stored["_id"].toString())
        assertEquals(productId, stored.getString("productId"))
        assertEquals("ana", stored.getString("author"))
        assertEquals(4, stored["rating"])
        assertEquals("Great shirt", stored.getString("comment"))
        assertNotNull(stored["createdAt"])
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("bodiesWithoutComment")
    fun `should respond 201 when the comment is missing or empty`(case: String, body: String) {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = postReview(productId, body)

        // Assert
        response Then { statusCode(201) }
        assertEquals(1, storedReviews().size)
    }

    @Test
    fun `should respond 201 with the review without the rating of the product`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = postReview(productId, """{ "author": "ana", "rating": 4, "comment": "Great shirt" }""")

        // Assert
        response Then {
            statusCode(201)
            body("keySet()", containsInAnyOrder("id", "productId", "author", "rating", "comment", "createdAt"))
            body("rating", equalTo(4))
        }
    }

    @Test
    fun `should respond 201 when the same author reviews a different product`() {
        // Arrange
        val first = insertProduct()
        val second = insertProduct()
        postReview(first, review("ana", 4)) Then { statusCode(201) }

        // Act
        val response = postReview(second, review("ana", 5))

        // Assert
        response Then { statusCode(201) }
        assertEquals(2, storedReviews().size)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidReviewBodies")
    fun `should respond 400 as problem detail and save nothing when the review is invalid`(case: String, body: String) {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = postReview(productId, body)

        // Assert
        response Then {
            statusCode(400)
            contentType("application/problem+json")
            body("status", equalTo(400))
        }
        assertEquals(0, storedReviews().size)
        assertNull(storedProduct(productId)["rating"])
    }

    @Test
    fun `should respond 404 as problem detail and save nothing when the product does not exist`() {
        // Arrange
        val missingId = ObjectId().toHexString()

        // Act
        val response = postReview(missingId, review("ana", 4))

        // Assert
        response Then {
            statusCode(404)
            contentType("application/problem+json")
            body("detail", containsString(missingId))
        }
        assertEquals(0, storedReviews().size)
    }

    @Test
    fun `should respond 409 as problem detail and keep the rating when the author already reviewed the product`() {
        // Arrange
        val productId = insertProduct()
        postReview(productId, review("ana", 4)) Then { statusCode(201) }

        // Act
        val response = postReview(productId, review("ana", 1))

        // Assert
        response Then {
            statusCode(409)
            contentType("application/problem+json")
            body("status", equalTo(409))
        }
        assertEquals(1, storedReviews().size)
        assertEquals(1, storedRating(productId).getInteger("count"))
        assertEquals(4.0, storedRating(productId).getDouble("avg"))
    }

    @ParameterizedTest(name = "[{0}]")
    @ValueSource(strings = [" ANA ", "Aná", "ÁNÀ"])
    fun `should respond 409 when the same author comes back with other case, edge spaces or accent`(author: String) {
        // Arrange
        val productId = insertProduct()
        postReview(productId, review("ana", 4)) Then { statusCode(201) }

        // Act
        val response = postReview(productId, review(author, 5))

        // Assert
        response Then { statusCode(409) }
        assertEquals(1, storedReviews().size)
    }

    @Test
    fun `should set count 1 and avg 4 after the first review`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = postReview(productId, review("ana", 4))

        // Assert
        response Then { statusCode(201) }
        assertEquals(1, storedRating(productId).getInteger("count"))
        assertEquals(4.0, storedRating(productId).getDouble("avg"))
    }

    @Test
    fun `should set count 2 and avg 4_5 after a second review`() {
        // Arrange
        val productId = insertProduct()
        postReview(productId, review("ana", 4)) Then { statusCode(201) }

        // Act
        val response = postReview(productId, review("bia", 5))

        // Assert
        response Then { statusCode(201) }
        assertEquals(2, storedRating(productId).getInteger("count"))
        assertEquals(4.5, storedRating(productId).getDouble("avg"))
    }

    @Test
    fun `should round the average to one decimal place`() {
        // Arrange
        val productId = insertProduct()
        postReview(productId, review("ana", 4)) Then { statusCode(201) }
        postReview(productId, review("bia", 4)) Then { statusCode(201) }

        // Act
        val response = postReview(productId, review("carol", 5))

        // Assert
        response Then { statusCode(201) }
        assertEquals(3, storedRating(productId).getInteger("count"))
        assertEquals(4.3, storedRating(productId).getDouble("avg"))
    }

    @Test
    fun `should keep count and average correct when 20 different authors review at once`() {
        // Arrange
        val productId = insertProduct()
        val ratings = List(CONCURRENT_REQUESTS) { if (it < 12) 5 else 2 }

        // Act
        val statuses = concurrently(CONCURRENT_REQUESTS) { postReview(productId, review("author $it", ratings[it])).statusCode }

        // Assert
        assertEquals(CONCURRENT_REQUESTS, statuses.count { it == 201 })
        assertEquals(CONCURRENT_REQUESTS, storedReviews().size)
        assertEquals(CONCURRENT_REQUESTS, storedRating(productId).getInteger("count"))
        assertEquals(3.8, storedRating(productId).getDouble("avg"))
    }

    @Test
    fun `should accept only one review when the same author sends several at once`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val statuses = concurrently(CONCURRENT_REQUESTS) { postReview(productId, review("ana", 4)).statusCode }

        // Assert
        assertEquals(1, statuses.count { it == 201 })
        assertEquals(CONCURRENT_REQUESTS - 1, statuses.count { it == 409 })
        assertEquals(1, storedReviews().size)
        assertEquals(1, storedRating(productId).getInteger("count"))
    }

    @Test
    fun `should keep the product document free of reviews and with only the rating summary`() {
        // Arrange
        val productId = insertProduct()
        val existing = (1..1000).map { insertableReview(productId, "author $it", 3, Instant.now()) }
        mongoTemplate.getCollection(REVIEWS).insertMany(existing)

        // Act
        val response = postReview(productId, review("ana", 5))

        // Assert
        response Then { statusCode(201) }
        assertEquals(1001, storedReviews().size)
        assertEquals(setOf("_id", "type", "name", "attrs", "variants", "rating"), storedProduct(productId).keys)
        assertEquals(1, storedRating(productId).getInteger("count"))
    }

    @Test
    fun `should list the reviews newest first`() {
        // Arrange
        val productId = insertProduct()
        insertReview(productId, "bia", Instant.parse("2026-01-02T00:00:00Z"))
        insertReview(productId, "carol", Instant.parse("2026-01-03T00:00:00Z"))
        insertReview(productId, "ana", Instant.parse("2026-01-01T00:00:00Z"))

        // Act
        val response = getReviews(productId)

        // Assert
        response Then {
            statusCode(200)
            body("author", contains("carol", "bia", "ana"))
        }
    }

    @Test
    fun `should respond 200 with an empty list when the product has no reviews`() {
        // Arrange
        val productId = insertProduct()

        // Act
        val response = getReviews(productId)

        // Assert
        response Then {
            statusCode(200)
            body("size()", equalTo(0))
        }
    }

    @Test
    fun `should respond 404 as problem detail when listing the reviews of a missing product`() {
        // Arrange
        val missingId = ObjectId().toHexString()

        // Act
        val response = getReviews(missingId)

        // Assert
        response Then {
            statusCode(404)
            contentType("application/problem+json")
            body("detail", containsString(missingId))
        }
    }

    @Test
    fun `should list only the reviews of the requested product`() {
        // Arrange
        val requested = insertProduct()
        val other = insertProduct()
        insertReview(requested, "ana", Instant.parse("2026-01-01T00:00:00Z"))
        insertReview(requested, "bia", Instant.parse("2026-01-02T00:00:00Z"))
        insertReview(other, "carol", Instant.parse("2026-01-03T00:00:00Z"))

        // Act
        val response = getReviews(requested)

        // Assert
        response Then {
            statusCode(200)
            body("author", containsInAnyOrder("ana", "bia"))
        }
    }

    private fun postReview(productId: String, body: String): Response =
        Given {
            contentType(ContentType.JSON)
            body(body)
        } When {
            post("/api/v1/products/$productId/reviews")
        }

    private fun getReviews(productId: String): Response =
        Given {
            accept(ContentType.JSON)
        } When {
            get("/api/v1/products/$productId/reviews")
        }

    private fun review(author: String, rating: Int) = """{ "author": "$author", "rating": $rating }"""

    private fun insertProduct(): String {
        val id = ObjectId()
        val product = Document(
            mapOf("_id" to id, "type" to "camiseta", "name" to "Camiseta Básica", "attrs" to emptyList<Document>(), "variants" to emptyList<Document>()),
        )
        mongoTemplate.insert(product, PRODUCTS)
        return id.toHexString()
    }

    private fun insertReview(productId: String, author: String, createdAt: Instant) {
        mongoTemplate.getCollection(REVIEWS).insertOne(insertableReview(productId, author, 4, createdAt))
    }

    private fun insertableReview(productId: String, author: String, rating: Int, createdAt: Instant) = Document(
        mapOf(
            "productId" to productId,
            "author" to author,
            "rating" to rating,
            "createdAt" to Date.from(createdAt),
        ),
    )

    private fun storedProduct(productId: String): Document =
        mongoTemplate.findById(ObjectId(productId), Document::class.java, PRODUCTS)!!

    private fun storedRating(productId: String): Document =
        storedProduct(productId).get("rating", Document::class.java)

    private fun storedReviews(): List<Document> = mongoTemplate.findAll(Document::class.java, REVIEWS)

    companion object {
        private const val PRODUCTS = "products"
        private const val REVIEWS = "reviews"
        private const val CONCURRENT_REQUESTS = 20

        @JvmStatic
        fun bodiesWithoutComment(): List<Arguments> = listOf(
            Arguments.of("missing comment", """{ "author": "ana", "rating": 4 }"""),
            Arguments.of("null comment", """{ "author": "ana", "rating": 4, "comment": null }"""),
            Arguments.of("empty comment", """{ "author": "ana", "rating": 4, "comment": "" }"""),
        )

        @JvmStatic
        fun invalidReviewBodies(): List<Arguments> = listOf(
            Arguments.of("missing author", """{ "rating": 4 }"""),
            Arguments.of("blank author", """{ "author": "  ", "rating": 4 }"""),
            Arguments.of("rating zero", """{ "author": "ana", "rating": 0 }"""),
            Arguments.of("rating above five", """{ "author": "ana", "rating": 6 }"""),
            Arguments.of("missing rating", """{ "author": "ana" }"""),
            Arguments.of("decimal rating", """{ "author": "ana", "rating": 3.5 }"""),
        )
    }
}
