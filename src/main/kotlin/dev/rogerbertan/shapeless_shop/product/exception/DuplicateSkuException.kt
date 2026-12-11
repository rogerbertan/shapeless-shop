package dev.rogerbertan.shapeless_shop.product.exception

class DuplicateSkuException(productId: String, sku: String) :
    RuntimeException("product $productId already has a variant with sku $sku")
