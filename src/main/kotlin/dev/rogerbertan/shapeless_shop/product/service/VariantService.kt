package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.domain.VariantRules
import dev.rogerbertan.shapeless_shop.product.exception.DuplicateSkuException
import dev.rogerbertan.shapeless_shop.product.exception.InsufficientStockException
import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.exception.VariantNotFoundException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.repository.VariantRepository
import org.springframework.stereotype.Service

@Service
class VariantService(
    private val products: ProductRepository,
    private val variants: VariantRepository,
) {

    fun add(productId: String, variant: Variant): Variant {
        val product = products.findById(productId).orElseThrow { ProductNotFoundException(productId) }
        val validated = VariantRules.validate(variant, product.attrs)
        if (!variants.pushIfSkuAbsent(productId, validated)) {
            throw DuplicateSkuException(productId, validated.sku)
        }
        return validated
    }

    fun adjustStock(productId: String, sku: String, quantity: Int): Variant =
        variants.incrementStockIfEnough(productId, sku, quantity) ?: throw stockFailure(productId, sku)

    private fun stockFailure(productId: String, sku: String): RuntimeException {
        val product = products.findById(productId).orElse(null) ?: return ProductNotFoundException(productId)
        return if (product.variants.any { it.sku == sku }) {
            InsufficientStockException(productId, sku)
        } else {
            VariantNotFoundException(productId, sku)
        }
    }
}
