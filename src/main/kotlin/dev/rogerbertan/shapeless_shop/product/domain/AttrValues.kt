package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import java.math.BigInteger

object AttrValues {

    fun normalize(raw: Any): Any = when (raw) {
        is Int, is String -> raw
        is Long, is BigInteger -> raw.toString().toIntOrNull()
            ?: throw InvalidProductException("integer outside the Int32 range: $raw")
        else -> throw InvalidProductException("unsupported value: $raw")
    }
}
