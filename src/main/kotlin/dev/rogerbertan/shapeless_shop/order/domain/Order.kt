package dev.rogerbertan.shapeless_shop.order.domain

import org.springframework.data.annotation.Id
import org.springframework.data.mongodb.core.mapping.Document
import java.math.BigDecimal
import java.time.Instant

@Document("orders")
data class Order(
    @Id
    val id: String? = null,
    val items: List<OrderItem>,
    val total: BigDecimal,
    val createdAt: Instant,
)
