package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AttrFilterTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("acceptedComparisons")
    fun `should build the filter for every accepted comparison`(op: String, expected: Comparison) {
        // Act
        val filter = AttrFilter.of("ram", op, 8)

        // Assert
        assertEquals(AttrFilter(attr = "ram", op = expected, value = 8), filter)
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = ["foo", "ge", "=", ""])
    fun `should reject an unknown comparison`(op: String) {
        // Act
        val result = runCatching { AttrFilter.of("ram", op, 8) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = ["", " ", "   "])
    fun `should reject a blank attribute name`(attr: String) {
        // Act
        val result = runCatching { AttrFilter.of(attr, "gte", 8) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
    }

    companion object {
        @JvmStatic
        fun acceptedComparisons(): List<Arguments> = listOf(
            Arguments.of("eq", Comparison.EQ),
            Arguments.of("gt", Comparison.GT),
            Arguments.of("gte", Comparison.GTE),
            Arguments.of("lt", Comparison.LT),
            Arguments.of("lte", Comparison.LTE),
        )
    }
}
