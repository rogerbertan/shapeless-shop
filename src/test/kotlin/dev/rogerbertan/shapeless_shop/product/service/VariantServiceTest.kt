package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.Attr
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.exception.DuplicateSkuException
import dev.rogerbertan.shapeless_shop.product.exception.InsufficientStockException
import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.exception.VariantNotFoundException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.repository.VariantRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertIs

class VariantServiceTest {

    private lateinit var products: ProductRepository
    private lateinit var variants: VariantRepository
    private lateinit var service: VariantService

    @BeforeEach
    fun setUp() {
        products = mockk()
        variants = mockk()
        service = VariantService(products, variants)
    }

    @Test
    fun `should push the validated variant and return it`() {
        // Arrange
        every { products.findById(PRODUCT_ID) } returns Optional.of(product())
        every { variants.pushIfSkuAbsent(PRODUCT_ID, any()) } returns true
        val variant = Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180L, unit = "g")), stock = 3, price = BigDecimal("49.90"))

        // Act
        val result = service.add(PRODUCT_ID, variant)

        // Assert
        val expected = Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180, unit = "g")), stock = 3, price = BigDecimal("49.90"))
        assertEquals(expected, result)
        verify(exactly = 1) { variants.pushIfSkuAbsent(PRODUCT_ID, expected) }
    }

    @Test
    fun `should throw product not found and push nothing when adding to a product that does not exist`() {
        // Arrange
        every { products.findById(PRODUCT_ID) } returns Optional.empty()

        // Act
        val result = runCatching { service.add(PRODUCT_ID, Variant(sku = "CAM-1", stock = 1, price = BigDecimal("49.90"))) }

        // Assert
        assertIs<ProductNotFoundException>(result.exceptionOrNull())
        verify(exactly = 0) { variants.pushIfSkuAbsent(any(), any()) }
    }

    @Test
    fun `should push nothing when the variant repeats a product attribute name`() {
        // Arrange
        every { products.findById(PRODUCT_ID) } returns Optional.of(product(attrs = listOf(Attr(name = "material", value = "algodão"))))
        val variant = Variant(sku = "CAM-1", attrs = listOf(Attr(name = "Material", value = "poliéster")), stock = 1, price = BigDecimal("49.90"))

        // Act
        val result = runCatching { service.add(PRODUCT_ID, variant) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { variants.pushIfSkuAbsent(any(), any()) }
    }

    @Test
    fun `should throw duplicate sku when the push changes nothing`() {
        // Arrange
        every { products.findById(PRODUCT_ID) } returns Optional.of(product())
        every { variants.pushIfSkuAbsent(PRODUCT_ID, any()) } returns false

        // Act
        val result = runCatching { service.add(PRODUCT_ID, Variant(sku = "CAM-1", stock = 1, price = BigDecimal("49.90"))) }

        // Assert
        assertIs<DuplicateSkuException>(result.exceptionOrNull())
    }

    @Test
    fun `should return the updated variant without reading the product`() {
        // Arrange
        val updated = Variant(sku = "CAM-1", stock = 8, price = BigDecimal("49.90"))
        every { variants.incrementStockIfEnough(PRODUCT_ID, "CAM-1", 5) } returns product(variants = listOf(updated))

        // Act
        val result = service.adjustStock(PRODUCT_ID, "CAM-1", 5)

        // Assert
        assertEquals(updated, result)
        verify(exactly = 0) { products.findById(any()) }
    }

    @Test
    fun `should throw product not found when the stock update changes nothing and the product does not exist`() {
        // Arrange
        every { variants.incrementStockIfEnough(PRODUCT_ID, "CAM-1", -3) } returns null
        every { products.findById(PRODUCT_ID) } returns Optional.empty()

        // Act
        val result = runCatching { service.adjustStock(PRODUCT_ID, "CAM-1", -3) }

        // Assert
        assertIs<ProductNotFoundException>(result.exceptionOrNull())
    }

    @Test
    fun `should throw variant not found when the stock update changes nothing and the product has no such sku`() {
        // Arrange
        every { variants.incrementStockIfEnough(PRODUCT_ID, "CAM-1", -3) } returns null
        every { products.findById(PRODUCT_ID) } returns Optional.of(product(variants = listOf(Variant(sku = "CAM-2", stock = 5, price = BigDecimal("49.90")))))

        // Act
        val result = runCatching { service.adjustStock(PRODUCT_ID, "CAM-1", -3) }

        // Assert
        assertIs<VariantNotFoundException>(result.exceptionOrNull())
    }

    @Test
    fun `should throw insufficient stock when the stock update changes nothing and the sku exists`() {
        // Arrange
        every { variants.incrementStockIfEnough(PRODUCT_ID, "CAM-1", -3) } returns null
        every { products.findById(PRODUCT_ID) } returns Optional.of(product(variants = listOf(Variant(sku = "CAM-1", stock = 2, price = BigDecimal("49.90")))))

        // Act
        val result = runCatching { service.adjustStock(PRODUCT_ID, "CAM-1", -3) }

        // Assert
        assertIs<InsufficientStockException>(result.exceptionOrNull())
    }

    @Test
    fun `should set the price with exactly two decimals and return the updated variant`() {
        // Arrange
        val updated = Variant(sku = "CAM-1", stock = 8, price = BigDecimal("39.90"))
        every { variants.setPrice(PRODUCT_ID, "CAM-1", BigDecimal("39.90")) } returns product(variants = listOf(updated))

        // Act
        val result = service.updatePrice(PRODUCT_ID, "CAM-1", BigDecimal("39.9"))

        // Assert
        assertEquals(updated, result)
        verify(exactly = 1) { variants.setPrice(PRODUCT_ID, "CAM-1", BigDecimal("39.90")) }
    }

    @Test
    fun `should reject an invalid price and update nothing`() {
        // Act
        val result = runCatching { service.updatePrice(PRODUCT_ID, "CAM-1", BigDecimal("10.999")) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
        verify(exactly = 0) { variants.setPrice(any(), any(), any()) }
    }

    private fun product(attrs: List<Attr> = emptyList(), variants: List<Variant> = emptyList()) =
        Product(id = PRODUCT_ID, type = "camiseta", name = "Camiseta Básica", attrs = attrs, variants = variants)

    companion object {
        private const val PRODUCT_ID = "product-1"
    }
}
