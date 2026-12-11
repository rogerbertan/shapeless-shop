package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.AttrFilter
import dev.rogerbertan.shapeless_shop.product.domain.Comparison
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.repository.ProductSearchRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProductServiceTest {

    private lateinit var repository: ProductRepository
    private lateinit var searchRepository: ProductSearchRepository
    private lateinit var service: ProductService
    private val saved = slot<Product>()

    @BeforeEach
    fun setUp() {
        repository = mockk()
        every { repository.save(capture(saved)) } answers { saved.captured.copy(id = "generated-id") }
        searchRepository = mockk()
        service = ProductService(repository, searchRepository)
    }

    @Test
    fun `should save product and return it with the generated id`() {
        // Arrange
        val product = Product(
            type = "celular",
            name = "Celular X",
            attrs = listOf(Attr(name = "memória", value = 128, unit = "GB")),
        )

        // Act
        val result = service.create(product)

        // Assert
        assertEquals("generated-id", result.id)
        assertEquals("celular", saved.captured.type)
        assertEquals("Celular X", saved.captured.name)
        assertEquals(listOf(Attr(name = "memória", value = 128, unit = "GB")), saved.captured.attrs)
        verify(exactly = 1) { repository.save(any()) }
    }

    @Test
    fun `should normalize every attribute value before saving`() {
        // Arrange
        val product = Product(
            type = "livro",
            name = "Livro",
            attrs = listOf(Attr(name = "ano", value = 2020L), Attr(name = "edição", value = "007")),
        )

        // Act
        service.create(product)

        // Assert
        val values = saved.captured.attrs.map { it.value }
        assertEquals(listOf<Any>(2020, "007"), values)
        assertEquals(listOf(Int::class, String::class), values.map { it::class })
    }

    @Test
    fun `should accept an empty attribute list`() {
        // Arrange
        val product = Product(type = "livro", name = "Livro sem atributos", attrs = emptyList())

        // Act
        service.create(product)

        // Assert
        assertEquals(emptyList(), saved.captured.attrs)
    }

    @Test
    fun `should reject attributes with the same name ignoring case and save nothing`() {
        // Arrange
        val product = Product(
            type = "camiseta",
            name = "Camiseta",
            attrs = listOf(Attr(name = "cor", value = "azul"), Attr(name = "Cor", value = "preto")),
        )

        // Act
        val result = runCatching { service.create(product) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `should reject attributes with exactly the same name and save nothing`() {
        // Arrange
        val product = Product(
            type = "camiseta",
            name = "Camiseta",
            attrs = listOf(Attr(name = "cor", value = "azul"), Attr(name = "cor", value = "preto")),
        )

        // Act
        val result = runCatching { service.create(product) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `should save the variants with normalized attribute values`() {
        // Arrange
        val product = Product(
            type = "camiseta",
            name = "Camiseta",
            attrs = emptyList(),
            variants = listOf(Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180L, unit = "g")), stock = 2)),
        )

        // Act
        service.create(product)

        // Assert
        assertEquals(
            listOf(Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180, unit = "g")), stock = 2)),
            saved.captured.variants,
        )
    }

    @Test
    fun `should reject variants with the same sku and save nothing`() {
        // Arrange
        val product = Product(
            type = "camiseta",
            name = "Camiseta",
            attrs = emptyList(),
            variants = listOf(Variant(sku = "CAM-1", stock = 1), Variant(sku = "CAM-1", stock = 2)),
        )

        // Act
        val result = runCatching { service.create(product) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `should reject product with an invalid attribute value and save nothing`() {
        // Arrange
        val product = Product(
            type = "celular",
            name = "Celular",
            attrs = listOf(Attr(name = "cor", value = "preto"), Attr(name = "tela", value = 6.1)),
        )

        // Act
        val result = runCatching { service.create(product) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { repository.save(any()) }
    }

    @Test
    fun `should return the products found by the search repository for the filter`() {
        // Arrange
        val filter = AttrFilter(attr = "ram", op = Comparison.GTE, value = 8)
        val found = listOf(Product(id = "1", type = "celular", name = "Celular", attrs = listOf(Attr(name = "ram", value = 8, unit = "GB"))))
        every { searchRepository.findByAttr(filter) } returns found

        // Act
        val result = service.search(filter)

        // Assert
        assertEquals(found, result)
        verify(exactly = 1) { searchRepository.findByAttr(filter) }
    }
}
