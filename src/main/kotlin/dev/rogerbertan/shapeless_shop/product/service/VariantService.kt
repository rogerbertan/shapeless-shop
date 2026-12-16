package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.domain.VariantRules
import dev.rogerbertan.shapeless_shop.product.exception.DuplicateSkuException
import dev.rogerbertan.shapeless_shop.product.exception.InsufficientStockException
import dev.rogerbertan.shapeless_shop.product.exception.ProductNotFoundException
import dev.rogerbertan.shapeless_shop.product.exception.VariantNotFoundException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import dev.rogerbertan.shapeless_shop.product.repository.VariantRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal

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
        changeStock(productId, sku, quantity).variant(sku)

    fun changeStock(productId: String, sku: String, quantity: Int): Product =
        variants.incrementStockIfEnough(productId, sku, quantity) ?: throw stockFailure(productId, sku)

    fun updatePrice(productId: String, sku: String, price: BigDecimal): Variant {
        val product = variants.setPrice(productId, sku, VariantRules.validPrice(price, sku)) ?: throw notFound(productId, sku)
        return product.variant(sku)
    }

    private fun stockFailure(productId: String, sku: String): RuntimeException {
        val product = products.findById(productId).orElse(null)
        return when {
            product == null -> ProductNotFoundException(productId)
            product.variants.none { it.sku == sku } -> VariantNotFoundException(productId, sku)
            else -> InsufficientStockException(productId, sku)
        }
    }

    private fun notFound(productId: String, sku: String): RuntimeException =
        if (products.existsById(productId)) VariantNotFoundException(productId, sku) else ProductNotFoundException(productId)
}
