package dev.rogerbertan.shapeless_shop.product.exception

class ProductNotFoundException(productId: String) : RuntimeException("product not found: $productId")
