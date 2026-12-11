package dev.rogerbertan.shapeless_shop.product.seed

import dev.rogerbertan.shapeless_shop.product.domain.Product
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BulkProductsTest {

    @Test
    fun `should generate the requested number of products`() {
        // Act
        val products = BulkProducts.generate(COUNT)

        // Assert
        assertEquals(COUNT, products.size)
    }

    @Test
    fun `should generate ram values between 1 and 64`() {
        // Act
        val values = ramValues(BulkProducts.generate(COUNT))

        // Assert
        assertTrue(values.isNotEmpty(), "expected products with ram")
        assertTrue(values.all { it in 1..64 }, "ram outside 1..64: ${values.filter { it !in 1..64 }.distinct()}")
    }

    @Test
    fun `should generate products both matching and not matching ram greater or equal to 8`() {
        // Act
        val values = ramValues(BulkProducts.generate(COUNT))

        // Assert
        assertTrue(values.any { it >= 8 }, "expected some products with ram >= 8")
        assertTrue(values.any { it < 8 }, "expected some products with ram < 8")
    }

    @Test
    fun `should generate some products without ram`() {
        // Act
        val products = BulkProducts.generate(COUNT)

        // Assert
        assertTrue(products.any { product -> product.attrs.none { it.name.equals(RAM, ignoreCase = true) } })
    }

    @Test
    fun `should fill type, name and attributes of every product`() {
        // Act
        val products = BulkProducts.generate(COUNT)

        // Assert
        assertTrue(products.all { it.type.isNotBlank() && it.name.isNotBlank() && it.attrs.isNotEmpty() })
    }

    @Test
    fun `should only use Int or String attribute values`() {
        // Act
        val values = BulkProducts.generate(COUNT).flatMap { product -> product.attrs.map { it.value } }

        // Assert
        assertTrue(values.all { it is Int || it is String }, "unexpected value types: ${values.map { it::class }.distinct()}")
    }

    @Test
    fun `should not repeat an attribute name in the same product ignoring case`() {
        // Act
        val products = BulkProducts.generate(COUNT)

        // Assert
        assertTrue(products.all { product -> product.attrs.distinctBy { it.name.lowercase() }.size == product.attrs.size })
    }

    private fun ramValues(products: List<Product>): List<Int> =
        products.flatMap { product -> product.attrs.filter { it.name.equals(RAM, ignoreCase = true) } }.map { it.value as Int }

    companion object {
        private const val COUNT = 1_000
        private const val RAM = "ram"
    }
}
