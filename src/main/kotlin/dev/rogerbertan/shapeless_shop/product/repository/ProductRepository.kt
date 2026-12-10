package dev.rogerbertan.shapeless_shop.product.repository

import dev.rogerbertan.shapeless_shop.product.domain.Product
import org.springframework.data.mongodb.repository.MongoRepository

interface ProductRepository : MongoRepository<Product, String>
