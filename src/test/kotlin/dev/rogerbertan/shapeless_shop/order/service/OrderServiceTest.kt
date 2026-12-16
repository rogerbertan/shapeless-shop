package dev.rogerbertan.shapeless_shop.order.service

import dev.rogerbertan.shapeless_shop.order.domain.Order
import dev.rogerbertan.shapeless_shop.order.domain.OrderItem
import dev.rogerbertan.shapeless_shop.order.dto.OrderItemRequest
import dev.rogerbertan.shapeless_shop.order.repository.OrderRepository
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.exception.InsufficientStockException
import dev.rogerbertan.shapeless_shop.product.service.VariantService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class OrderServiceTest {

    private lateinit var variants: VariantService
    private lateinit var orders: OrderRepository
    private lateinit var service: OrderService

    @BeforeEach
    fun setUp() {
        variants = mockk()
        orders = mockk()
        service = OrderService(variants, orders)
    }

    @Test
    fun `should decrement the stock of each item and save the order with the copied name, price and exact totals`() {
        // Arrange
        every { variants.changeStock("p1", "CAM-P", -3) } returns product("p1", "Camiseta Básica", variant("CAM-P", "19.90", 7))
        every { variants.changeStock("p2", "TEN-40", -1) } returns product("p2", "Tênis", variant("TEN-40", "100.00", 1))
        val saved = slot<Order>()
        every { orders.insert(capture(saved)) } answers { saved.captured.copy(id = "order-1") }
        val before = Instant.now()

        // Act
        val result = service.create(listOf(OrderItemRequest("p1", "CAM-P", 3), OrderItemRequest("p2", "TEN-40", 1)))

        // Assert
        val expectedItems = listOf(
            OrderItem("p1", "Camiseta Básica", "CAM-P", BigDecimal("19.90"), 3, BigDecimal("59.70")),
            OrderItem("p2", "Tênis", "TEN-40", BigDecimal("100.00"), 1, BigDecimal("100.00")),
        )
        assertEquals(expectedItems, saved.captured.items)
        assertEquals(BigDecimal("159.70"), saved.captured.total)
        assertTrue(!saved.captured.createdAt.isBefore(before.minusMillis(1)), "expected createdAt set by the server")
        assertEquals("order-1", result.id)
        verify(exactly = 1) { variants.changeStock("p1", "CAM-P", -3) }
        verify(exactly = 1) { variants.changeStock("p2", "TEN-40", -1) }
    }

    @Test
    fun `should propagate the stock failure of an item and save nothing`() {
        // Arrange
        val failure = InsufficientStockException("p2", "X")
        every { variants.changeStock("p1", "CAM-P", -1) } returns product("p1", "Camiseta", variant("CAM-P", "49.90", 9))
        every { variants.changeStock("p2", "X", -1) } throws failure

        // Act
        val result = runCatching { service.create(listOf(OrderItemRequest("p1", "CAM-P", 1), OrderItemRequest("p2", "X", 1))) }

        // Assert
        assertSame(failure, result.exceptionOrNull())
        verify(exactly = 0) { orders.insert(any<Order>()) }
    }

    private fun product(id: String, name: String, variant: Variant) =
        Product(id = id, type = "loja", name = name, attrs = emptyList(), variants = listOf(variant))

    private fun variant(sku: String, price: String, stock: Int) = Variant(sku = sku, stock = stock, price = BigDecimal(price))
}
