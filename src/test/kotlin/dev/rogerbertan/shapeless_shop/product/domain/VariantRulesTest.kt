package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.CsvSource
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VariantRulesTest {

    @Test
    fun `should accept a variant with zero stock and normalize its attribute values`() {
        // Arrange
        val variant = Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180L, unit = "g")), stock = 0, price = BigDecimal("49.90"))

        // Act
        val result = VariantRules.validate(variant, PRODUCT_ATTRS)

        // Assert
        assertEquals(Variant(sku = "CAM-1", attrs = listOf(Attr(name = "peso", value = 180, unit = "g")), stock = 0, price = BigDecimal("49.90")), result)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidVariants")
    fun `should reject an invalid variant`(case: String, variant: Variant) {
        // Act
        val result = runCatching { VariantRules.validate(variant, PRODUCT_ATTRS) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
    }

    @ParameterizedTest(name = "price {0}")
    @CsvSource("49.9, 49.90", "10, 10.00", "10.500, 10.50", "0.01, 0.01")
    fun `should accept a price with up to two decimals and keep it with exactly two`(price: String, expected: String) {
        // Arrange
        val variant = Variant(sku = "CAM-1", stock = 1, price = BigDecimal(price))

        // Act
        val result = VariantRules.validate(variant, PRODUCT_ATTRS)

        // Assert
        assertEquals(BigDecimal(expected), result.price)
    }

    @Test
    fun `should accept variants with distinct skus`() {
        // Arrange
        val variants = listOf(Variant(sku = "CAM-1", stock = 1, price = BigDecimal("49.90")), Variant(sku = "CAM-2", stock = 1, price = BigDecimal("49.90")))

        // Act
        val result = runCatching { VariantRules.requireUniqueSkus(variants) }

        // Assert
        assertTrue(result.isSuccess, "expected distinct skus to be accepted but got ${result.exceptionOrNull()}")
    }

    @Test
    fun `should reject variants with the same sku`() {
        // Arrange
        val variants = listOf(Variant(sku = "CAM-1", stock = 1, price = BigDecimal("49.90")), Variant(sku = "CAM-1", stock = 2, price = BigDecimal("49.90")))

        // Act
        val result = runCatching { VariantRules.requireUniqueSkus(variants) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
    }

    companion object {
        private val PRODUCT_ATTRS = listOf(Attr(name = "material", value = "algodão"))

        @JvmStatic
        fun invalidVariants(): List<Arguments> = listOf(
            Arguments.of("blank sku", Variant(sku = " ", stock = 1, price = BigDecimal("49.90"))),
            Arguments.of("negative stock", Variant(sku = "CAM-1", stock = -1, price = BigDecimal("49.90"))),
            Arguments.of("zero price", Variant(sku = "CAM-1", stock = 1, price = BigDecimal("0.00"))),
            Arguments.of("price with three decimals", Variant(sku = "CAM-1", stock = 1, price = BigDecimal("10.999"))),
            Arguments.of(
                "attributes with the same name ignoring case",
                Variant(sku = "CAM-1", attrs = listOf(Attr(name = "cor", value = "azul"), Attr(name = "Cor", value = "preto")), stock = 1, price = BigDecimal("49.90")),
            ),
            Arguments.of(
                "attribute repeating a product attribute name ignoring case",
                Variant(sku = "CAM-1", attrs = listOf(Attr(name = "Material", value = "poliéster")), stock = 1, price = BigDecimal("49.90")),
            ),
        )
    }
}
