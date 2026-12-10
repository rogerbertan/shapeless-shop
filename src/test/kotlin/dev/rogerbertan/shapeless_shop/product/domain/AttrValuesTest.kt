package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AttrValuesTest {

    @ParameterizedTest
    @ValueSource(ints = [0, 128, -5, Int.MAX_VALUE, Int.MIN_VALUE])
    fun `should keep integer inside Int32 range as Int`(raw: Int) {
        // Act
        val result = AttrValues.normalize(raw)

        // Assert
        assertEquals(raw, result)
        assertEquals(Int::class, result::class)
    }

    @Test
    fun `should convert long inside Int32 range to Int`() {
        // Act
        val result = AttrValues.normalize(4000L)

        // Assert
        assertEquals(4000, result)
        assertEquals(Int::class, result::class)
    }

    @ParameterizedTest
    @ValueSource(strings = ["128", "-5", "0", "99999999999", " 128", "007", "+5", "12abc", "preto", "", "1.5"])
    fun `should keep any text as text`(raw: String) {
        // Act
        val result = AttrValues.normalize(raw)

        // Assert
        assertEquals(raw, result)
        assertEquals(String::class, result::class)
    }

    @ParameterizedTest
    @MethodSource("rejectedValues")
    fun `should reject value that is neither text nor integer inside Int32 range`(raw: Any) {
        // Act
        val result = runCatching { AttrValues.normalize(raw) }

        // Assert
        assertIs<InvalidProductException>(result.exceptionOrNull())
    }

    companion object {
        @JvmStatic
        fun rejectedValues() = listOf(
            2_147_483_648L,
            -2_147_483_649L,
            BigInteger("99999999999999999999"),
            6.1,
            6.0,
            6.1f,
            BigDecimal("6.1"),
            true,
            listOf(1),
            mapOf("a" to 1),
        )
    }
}
