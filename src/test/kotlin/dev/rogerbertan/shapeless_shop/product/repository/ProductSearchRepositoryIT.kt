package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.TestcontainersConfiguration
import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.AttrFilter
import dev.rogerbertan.shapeless_shop.product.domain.Comparison
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.data.mongodb.core.MongoTemplate
import java.math.BigDecimal
import kotlin.test.assertEquals

@Import(TestcontainersConfiguration::class)
@SpringBootTest
class ProductSearchRepositoryIT {

    @Autowired
    private lateinit var mongoTemplate: MongoTemplate

    @Autowired
    private lateinit var searchRepository: ProductSearchRepository

    @BeforeEach
    fun setUp() {
        mongoTemplate.dropCollection(COLLECTION)
    }

    @ParameterizedTest(name = "ram {0} 8")
    @MethodSource("comparisons")
    fun `should return the products whose attribute matches the comparison`(op: Comparison, expected: List<String>) {
        // Arrange
        insert(product("RAM 4", Attr(name = "ram", value = 4, unit = "GB")))
        insert(product("RAM 8", Attr(name = "ram", value = 8, unit = "GB")))
        insert(product("RAM 16", Attr(name = "ram", value = 16, unit = "GB")))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = op, value = 8))

        // Assert
        assertEquals(expected, names(result))
    }

    @Test
    fun `should not return a product whose name and value match in different attributes`() {
        // Arrange
        insert(product("Celular", Attr(name = "ram", value = 4, unit = "GB"), Attr(name = "armazenamento", value = 128, unit = "GB")))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.GTE, value = 8))

        // Assert
        assertEquals(emptyList(), names(result))
    }

    @ParameterizedTest(name = "stored {0}, searched {1}")
    @MethodSource("namesInDifferentCase")
    fun `should match the attribute name ignoring case`(stored: String, searched: String) {
        // Arrange
        insert(product("Notebook", Attr(name = stored, value = 16, unit = "GB")))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = searched, op = Comparison.GTE, value = 8))

        // Assert
        assertEquals(listOf("Notebook"), names(result))
    }

    @Test
    fun `should keep the attribute name as it was stored`() {
        // Arrange
        insert(product("Notebook", Attr(name = "RAM", value = 16, unit = "GB")))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.GTE, value = 8))

        // Assert
        assertEquals(listOf("RAM"), result.single().attrs.map { it.name })
    }

    @Test
    fun `should ignore attributes whose value is text`() {
        // Arrange
        insert(product("Texto", Attr(name = "ram", value = "oito")))
        insert(product("Número como texto", Attr(name = "ram", value = "16")))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.GTE, value = 1))

        // Assert
        assertEquals(emptyList(), names(result))
    }

    @Test
    fun `should ignore attributes that exist only in a variant`() {
        // Arrange
        insert(
            Product(
                type = "notebook",
                name = "Notebook",
                attrs = listOf(Attr(name = "cor", value = "prata")),
                variants = listOf(Variant(sku = "NB-16", attrs = listOf(Attr(name = "ram", value = 16, unit = "GB")), stock = 1, price = BigDecimal("49.90"))),
            ),
        )

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.GTE, value = 8))

        // Assert
        assertEquals(emptyList(), names(result))
    }

    @Test
    fun `should ignore the unit when comparing`() {
        // Arrange
        insert(product("Em GB", Attr(name = "ram", value = 8, unit = "GB")))
        insert(product("Em TB", Attr(name = "ram", value = 8, unit = "TB")))
        insert(product("Sem unidade", Attr(name = "ram", value = 8)))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.EQ, value = 8))

        // Assert
        assertEquals(listOf("Em GB", "Em TB", "Sem unidade"), names(result))
    }

    @Test
    fun `should return an empty list when no product matches`() {
        // Arrange
        insert(product("RAM 4", Attr(name = "ram", value = 4, unit = "GB")))
        insert(product("Livro", Attr(name = "páginas", value = 320)))

        // Act
        val result = searchRepository.findByAttr(AttrFilter(attr = "ram", op = Comparison.GT, value = 4))

        // Assert
        assertEquals(emptyList(), names(result))
    }

    private fun product(name: String, vararg attrs: Attr) = Product(type = "eletrônico", name = name, attrs = attrs.toList())

    private fun insert(product: Product) {
        mongoTemplate.insert(product)
    }

    private fun names(products: List<Product>): List<String> = products.map { it.name }.sorted()

    companion object {
        private const val COLLECTION = "products"

        @JvmStatic
        fun comparisons(): List<Arguments> = listOf(
            Arguments.of(Comparison.EQ, listOf("RAM 8")),
            Arguments.of(Comparison.GT, listOf("RAM 16")),
            Arguments.of(Comparison.GTE, listOf("RAM 16", "RAM 8")),
            Arguments.of(Comparison.LT, listOf("RAM 4")),
            Arguments.of(Comparison.LTE, listOf("RAM 4", "RAM 8")),
        )

        @JvmStatic
        fun namesInDifferentCase(): List<Arguments> = listOf(
            Arguments.of("ram", "ram"),
            Arguments.of("RAM", "ram"),
            Arguments.of("ram", "RAM"),
            Arguments.of("Ram", "rAm"),
        )
    }
}
