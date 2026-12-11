package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException

object VariantRules {

    fun validate(variant: Variant, productAttrs: List<Attr>): Variant {
        if (variant.sku.isBlank()) {
            throw InvalidProductException("blank sku")
        }
        if (variant.stock < 0) {
            throw InvalidProductException("negative stock for sku ${variant.sku}: ${variant.stock}")
        }
        val productNames = productAttrs.map { it.name.lowercase() }.toSet()
        if (variant.attrs.any { it.name.lowercase() in productNames }) {
            throw InvalidProductException("variant ${variant.sku} repeats a product attribute name")
        }
        return variant.copy(attrs = Attrs.normalize(variant.attrs))
    }

    fun requireUniqueSkus(variants: List<Variant>) {
        if (variants.distinctBy { it.sku }.size != variants.size) {
            throw InvalidProductException("duplicate skus")
        }
    }
}
