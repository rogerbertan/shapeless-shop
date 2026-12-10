package dev.rogerbertan.shapeless_shop.product.service

import dev.rogerbertan.shapeless_shop.product.domain.AttrValues
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.exception.InvalidProductException
import dev.rogerbertan.shapeless_shop.product.repository.ProductRepository
import org.springframework.stereotype.Service

@Service
class ProductService(private val repository: ProductRepository) {

    fun create(product: Product): Product {
        if (product.attrs.distinctBy { it.name.lowercase() }.size != product.attrs.size) {
            throw InvalidProductException("duplicate attribute names")
        }
        val attrs = product.attrs.map { it.copy(value = AttrValues.normalize(it.value)) }
        return repository.save(product.copy(attrs = attrs))
    }
}
