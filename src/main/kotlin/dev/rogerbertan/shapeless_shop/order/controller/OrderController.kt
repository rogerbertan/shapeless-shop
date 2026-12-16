package dev.rogerbertan.shapeless_shop.order.controller

import dev.rogerbertan.shapeless_shop.order.domain.Order
import dev.rogerbertan.shapeless_shop.order.dto.CreateOrderRequest
import dev.rogerbertan.shapeless_shop.order.service.OrderService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/orders")
class OrderController(private val service: OrderService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateOrderRequest): Order = service.create(request.items)

    @GetMapping("/{orderId}")
    fun find(@PathVariable orderId: String): Order = service.find(orderId)

    @GetMapping
    fun list(): List<Order> = service.list()
}
