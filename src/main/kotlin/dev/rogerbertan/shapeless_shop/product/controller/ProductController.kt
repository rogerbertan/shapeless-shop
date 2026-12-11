package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.product.domain.AttrFilter
import dev.rogerbertan.shapeless_shop.product.domain.Product
import dev.rogerbertan.shapeless_shop.product.dto.CreateProductRequest
import dev.rogerbertan.shapeless_shop.product.service.ProductService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/products")
class ProductController(private val service: ProductService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateProductRequest): Product =
        service.create(request.toProduct())

    @GetMapping
    fun search(
        @RequestParam attr: String,
        @RequestParam op: String,
        @RequestParam value: Int,
    ): List<Product> = service.search(AttrFilter.of(attr, op, value))
}
