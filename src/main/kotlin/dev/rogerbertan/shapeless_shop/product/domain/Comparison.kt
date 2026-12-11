package dev.rogerbertan.shapeless_shop.product.domain

enum class Comparison {
    EQ, GT, GTE, LT, LTE;

    companion object {
        fun from(raw: String): Comparison? = entries.firstOrNull { it.name.lowercase() == raw }
    }
}
