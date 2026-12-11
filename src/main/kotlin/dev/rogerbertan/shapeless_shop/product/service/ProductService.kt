package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.Attrs
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.VariantRules
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import org.springframework.stereotype.Service

@Service
class ProductService(private val repository: ProductRepository) {

    fun create(product: Product): Product {
        val attrs = Attrs.normalize(product.attrs)
        VariantRules.requireUniqueSkus(product.variants)
        val variants = product.variants.map { VariantRules.validate(it, attrs) }
        return repository.save(product.copy(attrs = attrs, variants = variants))
    }
}
