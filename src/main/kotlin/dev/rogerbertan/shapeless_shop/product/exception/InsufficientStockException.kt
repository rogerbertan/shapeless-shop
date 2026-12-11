package dev.rogerbertan.shapeless_shop.product.exception

class InsufficientStockException(productId: String, sku: String) :
    RuntimeException("insufficient stock for sku $sku of product $productId")
