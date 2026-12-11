package dev.rogerbertan.shapeless_shop.product.exception

class VariantNotFoundException(productId: String, sku: String) :
    RuntimeException("variant not found: product $productId has no sku $sku")
