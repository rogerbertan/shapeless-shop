package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException

data class AttrFilter(
    val attr: String,
    val op: Comparison,
    val value: Int,
) {
    companion object {
        fun of(attr: String, op: String, value: Int): AttrFilter {
            if (attr.isBlank()) throw InvalidProductException("attribute name must not be blank")
            val comparison = Comparison.from(op)
                ?: throw InvalidProductException("unknown comparison: $op (use eq, gt, gte, lt or lte)")
            return AttrFilter(attr = attr, op = comparison, value = value)
        }
    }
}
