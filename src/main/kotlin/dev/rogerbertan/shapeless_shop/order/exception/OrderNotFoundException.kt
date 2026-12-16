package dev.rogerbertan.shapeless_shop.order.exception

class OrderNotFoundException(orderId: String) : RuntimeException("order not found: $orderId")
