package dev.rogerbertan.shapeless_shop.order.repository

import dev.rogerbertan.shapeless_shop.order.domain.Order
import org.springframework.data.mongodb.repository.MongoRepository

interface OrderRepository : MongoRepository<Order, String>
