package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import java.math.BigInteger

object Attrs {

    fun normalize(attrs: List<Attr>): List<Attr> {
        if (attrs.distinctBy { it.name.lowercase() }.size != attrs.size) {
            throw InvalidProductException("duplicate attribute names")
        }
        return attrs.map { it.copy(value = normalizeValue(it.value)) }
    }

    fun normalizeValue(raw: Any): Any = when (raw) {
        is Int, is String -> raw
        is Long, is BigInteger -> raw.toString().toIntOrNull()
            ?: throw InvalidProductException("integer outside the Int32 range: $raw")
        else -> throw InvalidProductException("unsupported value: $raw")
    }
}
