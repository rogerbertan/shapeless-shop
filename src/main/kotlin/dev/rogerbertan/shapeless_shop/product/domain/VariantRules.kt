package dev.rogerbertan.shapeless_shop.product.domain

import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import java.math.BigDecimal

object VariantRules {

    fun validate(variant: Variant, productAttrs: List<Attr>): Variant {
        if (variant.sku.isBlank()) {
            throw InvalidProductException("blank sku")
        }
        if (variant.stock < 0) {
            throw InvalidProductException("negative stock for sku ${variant.sku}: ${variant.stock}")
        }
        val price = validPrice(variant.price, variant.sku)
        val productNames = productAttrs.map { it.name.lowercase() }.toSet()
        if (variant.attrs.any { it.name.lowercase() in productNames }) {
            throw InvalidProductException("variant ${variant.sku} repeats a product attribute name")
        }
        return variant.copy(attrs = Attrs.normalize(variant.attrs), price = price)
    }

    fun validPrice(price: BigDecimal, sku: String): BigDecimal {
        if (price <= BigDecimal.ZERO) {
            throw InvalidProductException("price must be greater than zero for sku $sku: $price")
        }
        if (price.stripTrailingZeros().scale() > MAX_PRICE_DECIMALS) {
            throw InvalidProductException("price must have at most $MAX_PRICE_DECIMALS decimal places for sku $sku: $price")
        }
        return price.setScale(MAX_PRICE_DECIMALS)
    }

    fun requireUniqueSkus(variants: List<Variant>) {
        if (variants.distinctBy { it.sku }.size != variants.size) {
            throw InvalidProductException("duplicate skus")
        }
    }

    private const val MAX_PRICE_DECIMALS = 2
}
