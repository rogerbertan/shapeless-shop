package dev.rogerbertan.shapeless_shop.order.service

import dev.rogerbertan.shapeless_shop.RetryOnTransientTransactionError
import dev.rogerbertan.shapeless_shop.order.domain.Order
import dev.rogerbertan.shapeless_shop.order.domain.OrderItem
import dev.rogerbertan.shapeless_shop.order.dto.OrderItemRequest
import dev.rogerbertan.shapeless_shop.order.exception.OrderNotFoundException
import dev.rogerbertan.shapeless_shop.order.repository.OrderRepository
import dev.rogerbertan.shapeless_shop.product.service.VariantService
import org.springframework.data.domain.Sort
import org.springframework.resilience.annotation.Retryable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class OrderService(
    private val variants: VariantService,
    private val orders: OrderRepository,
) {

    @Retryable(predicate = RetryOnTransientTransactionError::class, maxRetries = 10, delay = 10, jitter = 10)
    @Transactional
    fun create(requested: List<OrderItemRequest>): Order {
        val items = requested.map(::reserve)
        val order = Order(
            items = items,
            total = items.sumOf { it.subtotal },
            createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS),
        )
        return orders.insert(order)
    }

    fun find(orderId: String): Order = orders.findById(orderId).orElseThrow { OrderNotFoundException(orderId) }

    fun list(): List<Order> = orders.findAll(NEWEST_FIRST)

    private fun reserve(item: OrderItemRequest): OrderItem {
        val product = variants.changeStock(item.productId, item.sku, -item.quantity)
        val price = product.variant(item.sku).price
        return OrderItem(
            productId = item.productId,
            productName = product.name,
            sku = item.sku,
            unitPrice = price,
            quantity = item.quantity,
            subtotal = price * item.quantity.toBigDecimal(),
        )
    }

    companion object {
        private val NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
    }
}
