package dev.rogerbertan.shapeless_shop.report.domain

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.assertEquals

class TypeNameTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(
        "camiseta, Camiseta",
        "CAMISETA, Camiseta",
        "cAMISETA, Camiseta",
        "Camiseta, Camiseta",
        "c, C",
        "água, Água",
        "ÁGUA, Água",
    )
    fun `should capitalize the type`(raw: String, expected: String) {
        // Act
        val result = TypeName.capitalize(raw)

        // Assert
        assertEquals(expected, result)
    }
}
